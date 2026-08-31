package com.gilgitlingo.app.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gilgitlingo.app.data.local.AppDatabase
import com.gilgitlingo.app.data.model.Contribution
import com.gilgitlingo.app.data.repository.AuthRepository
import com.gilgitlingo.app.data.repository.ContributionRepository
import com.gilgitlingo.app.data.repository.LanguageRepository
import com.gilgitlingo.app.utils.AudioPlayer
import com.gilgitlingo.app.utils.AudioRecorder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class ContributeUiState(
    val approvedCount: Int = 278,
    val isGuest: Boolean = false,
    val userContributions: List<Contribution> = emptyList(),
    val availableCategories: List<String> = emptyList(),
    val isSubmitting: Boolean = false,
    val submissionSuccess: Boolean = false,
    val errorMessage: String? = null,
    val isRecording: Boolean = false,
    val recordingDuration: Int = 0,
    val recordedFile: File? = null,
    val isPlayingPreview: Boolean = false
)

@HiltViewModel
class ContributeViewModel @Inject constructor(
    application: Application,
    private val repo: LanguageRepository,
    private val contribRepo: ContributionRepository,
    private val authRepo: AuthRepository
) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val audioRecorder = AudioRecorder(application)
    val audioPlayer = AudioPlayer(application)

    private val _uiState = MutableStateFlow(ContributeUiState())
    val uiState: StateFlow<ContributeUiState> = _uiState.asStateFlow()

    val availableLanguages = listOf("Burushaski", "Shina", "Balti", "Wakhi", "Khowar", "Domaaki")

    // Form inputs
    var selectedLanguage by mutableStateOf("Burushaski")
    var isPhraseType by mutableStateOf(false)
    var selectedCategory by mutableStateOf("Greetings & Basics")
    var customCategory by mutableStateOf("")
    var english by mutableStateOf("")
    var urdu by mutableStateOf("")
    var burushaskiText by mutableStateOf("")
    var burushaskiBreakdown by mutableStateOf("")
    var notes by mutableStateOf("")

    init {
        audioRecorder.onRecordingProgress = { sec ->
            _uiState.update { it.copy(recordingDuration = sec) }
        }
        audioRecorder.onMaxDurationReached = {
            stopRecording()
        }
        audioPlayer.onPlaybackStateChanged = { playing ->
            _uiState.update { it.copy(isPlayingPreview = playing) }
        }

        viewModelScope.launch {
            authRepo.isGuest.collect { isGuest ->
                _uiState.update { it.copy(isGuest = isGuest && !authRepo.isLoggedIn) }
            }
        }

        viewModelScope.launch {
            contribRepo.getApprovedCount().collect { count ->
                _uiState.update { it.copy(approvedCount = count) }
            }
        }

        viewModelScope.launch {
            repo.getWordCategories().collect { cats ->
                _uiState.update { it.copy(availableCategories = cats) }
            }
        }

        viewModelScope.launch {
            authRepo.currentUser.collect { user ->
                if (user != null) {
                    contribRepo.getUserContributions(user.uid).collect { list ->
                        _uiState.update { it.copy(userContributions = list) }
                    }
                }
            }
        }
    }

    fun setLanguage(language: String) {
        if (availableLanguages.contains(language)) {
            selectedLanguage = language
        }
    }

    fun startRecording() {
        val file = audioRecorder.startRecording()
        _uiState.update {
            it.copy(
                isRecording = true,
                recordedFile = file,
                recordingDuration = 0
            )
        }
    }

    fun stopRecording() {
        val file = audioRecorder.stopRecording()
        _uiState.update {
            it.copy(
                isRecording = false,
                recordedFile = file
            )
        }
    }

    fun deleteRecording() {
        audioRecorder.deleteCurrentRecording()
        audioPlayer.stop()
        _uiState.update {
            it.copy(
                recordedFile = null,
                recordingDuration = 0,
                isPlayingPreview = false
            )
        }
    }

    fun playRecordingPreview() {
        val file = _uiState.value.recordedFile
        if (file != null && file.exists()) {
            audioPlayer.playFile(file)
        }
    }

    fun submitContribution() {
        val user = authRepo.currentUser.value
        if (user == null) {
            _uiState.update { it.copy(errorMessage = "You must be signed in to submit.") }
            return
        }

        if (english.isBlank() || burushaskiText.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please provide English and $selectedLanguage text.") }
            return
        }

        val categoryToUse = if (customCategory.isNotBlank()) customCategory.trim() else selectedCategory

        val contribution = Contribution(
            type = if (isPhraseType) "phrase" else "word",
            submittedByUid = user.uid,
            submittedByName = user.displayName ?: "Contributor",
            language = selectedLanguage,
            category = categoryToUse,
            english = english.trim(),
            urdu = urdu.trim(),
            burushaskiText = burushaskiText.trim(),
            burushaskiBreakdown = if (isPhraseType && burushaskiBreakdown.isNotBlank()) burushaskiBreakdown.trim() else null,
            notes = if (notes.isNotBlank()) notes.trim() else null
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = contribRepo.submitContribution(contribution, _uiState.value.recordedFile)
            _uiState.update { it.copy(isSubmitting = false) }

            result.onSuccess {
                _uiState.update { it.copy(submissionSuccess = true) }
                resetForm()
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.message ?: "Submission failed. Please check internet connection.") }
            }
        }
    }

    private fun resetForm() {
        english = ""
        urdu = ""
        burushaskiText = ""
        burushaskiBreakdown = ""
        notes = ""
        customCategory = ""
        deleteRecording()
    }

    fun dismissSuccessDialog() {
        _uiState.update { it.copy(submissionSuccess = false) }
    }

    override fun onCleared() {
        super.onCleared()
        audioRecorder.stopRecording()
        audioPlayer.release()
    }
}
