package com.gilgitlingo.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gilgitlingo.app.data.local.AppDatabase
import com.gilgitlingo.app.data.model.Contribution
import com.gilgitlingo.app.data.repository.AuthRepository
import com.gilgitlingo.app.data.repository.ContributionRepository
import com.gilgitlingo.app.utils.AudioPlayer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AdminReviewUiState(
    val pendingContributions: List<Contribution> = emptyList(),
    val reviewedHistory: List<Contribution> = emptyList(),
    val selectedTab: Int = 0, // 0 = Pending, 1 = History
    val currentlyPlayingAudioUrl: String? = null,
    val isActionInProgress: Boolean = false,
    val message: String? = null
)

@HiltViewModel
class AdminReviewViewModel @Inject constructor(
    application: Application,
    private val contribRepo: ContributionRepository,
    private val authRepo: AuthRepository
) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val audioPlayer = AudioPlayer(application)

    private val _uiState = MutableStateFlow(AdminReviewUiState())
    val uiState: StateFlow<AdminReviewUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            contribRepo.getPendingContributions().collect { pending ->
                _uiState.update { it.copy(pendingContributions = pending) }
            }
        }

        viewModelScope.launch {
            contribRepo.getReviewedHistory().collect { history ->
                _uiState.update { it.copy(reviewedHistory = history) }
            }
        }
    }

    fun selectTab(tab: Int) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun playAudio(url: String) {
        _uiState.update { it.copy(currentlyPlayingAudioUrl = url) }
        audioPlayer.playUrl(url)
    }

    fun stopAudio() {
        _uiState.update { it.copy(currentlyPlayingAudioUrl = null) }
        audioPlayer.stop()
    }

    fun approveContribution(contribution: Contribution) {
        val reviewerUid = authRepo.currentUser.value?.uid ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            val result = contribRepo.approveContribution(
                contribution = contribution,
                reviewerUid = reviewerUid,
                wordDao = db.wordDao(),
                phraseDao = db.phraseDao()
            )
            _uiState.update {
                it.copy(
                    isActionInProgress = false,
                    message = if (result.isSuccess) "Contribution approved & live!" else "Failed to approve."
                )
            }
        }
    }

    fun rejectContribution(contribution: Contribution, reason: String?) {
        val reviewerUid = authRepo.currentUser.value?.uid ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            val result = contribRepo.rejectContribution(
                contributionId = contribution.id,
                reason = reason,
                reviewerUid = reviewerUid
            )
            _uiState.update {
                it.copy(
                    isActionInProgress = false,
                    message = if (result.isSuccess) "Contribution rejected." else "Failed to reject."
                )
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}
