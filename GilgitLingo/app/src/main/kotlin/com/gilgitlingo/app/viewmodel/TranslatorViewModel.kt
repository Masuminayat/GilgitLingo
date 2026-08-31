package com.gilgitlingo.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gilgitlingo.app.data.local.AppDatabase
import com.gilgitlingo.app.data.model.Phrase
import com.gilgitlingo.app.data.model.Word
import com.gilgitlingo.app.data.repository.LanguageRepository
import com.gilgitlingo.app.utils.AudioPlayer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class TranslationDirection {
    ENGLISH_TO_BURUSHASKI,
    BURUSHASKI_TO_ENGLISH,
    URDU_TO_BURUSHASKI
}

data class TranslationResult(
    val english: String,
    val burushaskiText: String,
    val urdu: String,
    val breakdown: String? = null,
    val audioFileName: String? = null,
    val category: String = ""
)

data class TranslatorUiState(
    val sourceText: String = "",
    val direction: TranslationDirection = TranslationDirection.ENGLISH_TO_BURUSHASKI,
    val result: TranslationResult? = null,
    val recentSuggestions: List<TranslationResult> = emptyList(),
    val isSearching: Boolean = false
)

@HiltViewModel
class TranslatorViewModel @Inject constructor(
    application: Application,
    private val repo: LanguageRepository
) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val audioPlayer = AudioPlayer(application)

    private val _uiState = MutableStateFlow(TranslatorUiState())
    val uiState: StateFlow<TranslatorUiState> = _uiState.asStateFlow()

    private var allWords: List<Word> = emptyList()
    private var allPhrases: List<Phrase> = emptyList()

    init {
        viewModelScope.launch {
            repo.getAllWords().collect { words ->
                allWords = words
                updateSuggestions()
            }
        }
        viewModelScope.launch {
            repo.getAllPhrases().collect { phrases ->
                allPhrases = phrases
                updateSuggestions()
            }
        }
    }

    fun onSourceTextChanged(text: String) {
        _uiState.update { it.copy(sourceText = text) }
        performTranslation(text)
    }

    fun toggleDirection() {
        val next = when (_uiState.value.direction) {
            TranslationDirection.ENGLISH_TO_BURUSHASKI -> TranslationDirection.BURUSHASKI_TO_ENGLISH
            TranslationDirection.BURUSHASKI_TO_ENGLISH -> TranslationDirection.URDU_TO_BURUSHASKI
            TranslationDirection.URDU_TO_BURUSHASKI -> TranslationDirection.ENGLISH_TO_BURUSHASKI
        }
        _uiState.update { it.copy(direction = next) }
        performTranslation(_uiState.value.sourceText)
    }

    private fun performTranslation(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) {
            _uiState.update { it.copy(result = null) }
            return
        }

        val dir = _uiState.value.direction

        // Search phrases first (longer match)
        val matchedPhrase = allPhrases.find { phrase ->
            when (dir) {
                TranslationDirection.ENGLISH_TO_BURUSHASKI -> phrase.english.contains(clean, ignoreCase = true)
                TranslationDirection.BURUSHASKI_TO_ENGLISH -> phrase.burushaskiText.contains(clean, ignoreCase = true)
                TranslationDirection.URDU_TO_BURUSHASKI -> phrase.urdu.contains(clean, ignoreCase = true)
            }
        }

        if (matchedPhrase != null) {
            _uiState.update {
                it.copy(
                    result = TranslationResult(
                        english = matchedPhrase.english,
                        burushaskiText = matchedPhrase.burushaskiText,
                        urdu = matchedPhrase.urdu,
                        breakdown = matchedPhrase.burushaskiBreakdown,
                        audioFileName = matchedPhrase.burushaskiAudioFile,
                        category = matchedPhrase.category
                    )
                )
            }
            return
        }

        // Search words
        val matchedWord = allWords.find { word ->
            when (dir) {
                TranslationDirection.ENGLISH_TO_BURUSHASKI -> word.english.contains(clean, ignoreCase = true)
                TranslationDirection.BURUSHASKI_TO_ENGLISH -> word.burushaskiText.contains(clean, ignoreCase = true)
                TranslationDirection.URDU_TO_BURUSHASKI -> word.urdu.contains(clean, ignoreCase = true)
            }
        }

        if (matchedWord != null) {
            _uiState.update {
                it.copy(
                    result = TranslationResult(
                        english = matchedWord.english,
                        burushaskiText = matchedWord.burushaskiText,
                        urdu = matchedWord.urdu,
                        audioFileName = matchedWord.burushaskiAudioFile,
                        category = matchedWord.category
                    )
                )
            }
        } else {
            _uiState.update { it.copy(result = null) }
        }
    }

    private fun updateSuggestions() {
        val suggestions = (allWords.take(5).map {
            TranslationResult(
                english = it.english,
                burushaskiText = it.burushaskiText,
                urdu = it.urdu,
                audioFileName = it.burushaskiAudioFile,
                category = it.category
            )
        } + allPhrases.take(3).map {
            TranslationResult(
                english = it.english,
                burushaskiText = it.burushaskiText,
                urdu = it.urdu,
                breakdown = it.burushaskiBreakdown,
                audioFileName = it.burushaskiAudioFile,
                category = it.category
            )
        }).shuffled().take(5)

        _uiState.update { it.copy(recentSuggestions = suggestions) }
    }

    fun playAudio(fileName: String) {
        audioPlayer.playWordAudio(fileName)
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}
