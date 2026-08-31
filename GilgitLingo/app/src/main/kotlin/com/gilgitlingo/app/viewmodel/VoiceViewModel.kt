package com.gilgitlingo.app.viewmodel

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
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
import java.util.*
import javax.inject.Inject

data class VoiceUiState(
    val isListening: Boolean = false,
    val recognizedText: String = "",
    val matchedWord: Word? = null,
    val matchedPhrase: Phrase? = null,
    val statusMessage: String = "Tap the microphone and speak in English or Urdu",
    val error: String? = null
)

@HiltViewModel
class VoiceViewModel @Inject constructor(
    application: Application,
    private val repo: LanguageRepository
) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val audioPlayer = AudioPlayer(application)

    private val _uiState = MutableStateFlow(VoiceUiState())
    val uiState: StateFlow<VoiceUiState> = _uiState.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var allWords: List<Word> = emptyList()
    private var allPhrases: List<Phrase> = emptyList()

    init {
        viewModelScope.launch {
            repo.getAllWords().collect { allWords = it }
        }
        viewModelScope.launch {
            repo.getAllPhrases().collect { allPhrases = it }
        }

        if (SpeechRecognizer.isRecognitionAvailable(application)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(application).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _uiState.update { it.copy(statusMessage = "Listening... Speak now 🎙️") }
                    }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        _uiState.update { it.copy(isListening = false, statusMessage = "Processing speech...") }
                    }
                    override fun onError(error: Int) {
                        _uiState.update { it.copy(isListening = false, statusMessage = "Could not recognize. Tap mic to try again.") }
                    }
                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull() ?: ""
                        _uiState.update { it.copy(isListening = false, recognizedText = text) }
                        matchVoiceQuery(text)
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }
    }

    fun startListening() {
        if (speechRecognizer == null) {
            _uiState.update { it.copy(statusMessage = "Speech recognition not available on this device.") }
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        }

        _uiState.update {
            it.copy(
                isListening = true,
                recognizedText = "",
                matchedWord = null,
                matchedPhrase = null,
                statusMessage = "Listening... Speak now 🎙️"
            )
        }
        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        _uiState.update { it.copy(isListening = false) }
    }

    private fun matchVoiceQuery(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return

        val matchedPhrase = allPhrases.find {
            it.english.contains(clean, ignoreCase = true) || clean.contains(it.english, ignoreCase = true)
        }

        if (matchedPhrase != null) {
            _uiState.update {
                it.copy(
                    matchedPhrase = matchedPhrase,
                    matchedWord = null,
                    statusMessage = "Found matching phrase!"
                )
            }
            if (!matchedPhrase.burushaskiAudioFile.isNullOrBlank()) {
                audioPlayer.playPhraseAudio(matchedPhrase.burushaskiAudioFile!!)
            }
            return
        }

        val matchedWord = allWords.find {
            it.english.contains(clean, ignoreCase = true) || clean.contains(it.english, ignoreCase = true)
        }

        if (matchedWord != null) {
            _uiState.update {
                it.copy(
                    matchedWord = matchedWord,
                    matchedPhrase = null,
                    statusMessage = "Found matching word!"
                )
            }
            if (!matchedWord.burushaskiAudioFile.isNullOrBlank()) {
                audioPlayer.playWordAudio(matchedWord.burushaskiAudioFile!!)
            }
        } else {
            _uiState.update { it.copy(statusMessage = "No direct translation found for \"$query\".") }
        }
    }

    fun playAudio(fileName: String) {
        audioPlayer.playWordAudio(fileName)
    }

    override fun onCleared() {
        super.onCleared()
        speechRecognizer?.destroy()
        audioPlayer.release()
    }
}
