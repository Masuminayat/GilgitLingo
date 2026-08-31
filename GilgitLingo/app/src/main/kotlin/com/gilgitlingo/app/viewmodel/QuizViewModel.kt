package com.gilgitlingo.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gilgitlingo.app.data.local.AppDatabase
import com.gilgitlingo.app.data.model.Word
import com.gilgitlingo.app.data.repository.AuthRepository
import com.gilgitlingo.app.data.repository.LanguageRepository
import com.gilgitlingo.app.data.repository.UserProgressRepository
import com.gilgitlingo.app.utils.SoundManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QuizQuestion(
    val word: Word,
    val options: List<String>,
    val correctIndex: Int
)

data class QuizSessionState(
    val category: String = "",
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val isAnswered: Boolean = false,
    val isCorrect: Boolean = false,
    val score: Int = 0,
    val isComplete: Boolean = false,
    val pointsEarned: Int = 0
)

data class QuizUiState(
    val categories: List<String> = emptyList(),
    val isGuest: Boolean = false,
    val session: QuizSessionState? = null,
    val streak: Int = 0,
    val totalPoints: Int = 0
)

@HiltViewModel
class QuizViewModel @Inject constructor(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repo = LanguageRepository(db.wordDao(), db.phraseDao())
    private val progressRepo = UserProgressRepository(application)
    private val authRepo = AuthRepository()

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepo.isGuest.collect { isGuest ->
                _uiState.update { it.copy(isGuest = isGuest && !authRepo.isLoggedIn) }
            }
        }

        viewModelScope.launch {
            repo.getWordCategories().collect { cats ->
                _uiState.update { it.copy(categories = cats) }
            }
        }

        viewModelScope.launch {
            progressRepo.streakFlow.collect { streak ->
                _uiState.update { it.copy(streak = streak) }
            }
        }

        viewModelScope.launch {
            progressRepo.pointsFlow.collect { points ->
                _uiState.update { it.copy(totalPoints = points) }
            }
        }
    }

    fun startQuiz(category: String) {
        viewModelScope.launch {
            val allWords = repo.getAllWords().first()
            val categoryWords = allWords.filter { it.category == category }.shuffled()
            val targetWords = if (categoryWords.size >= 4) categoryWords.take(5) else allWords.shuffled().take(5)

            val questions = targetWords.map { targetWord ->
                val otherWords = allWords.filter { it.id != targetWord.id }.shuffled().take(3)
                val allOptions = (otherWords.map { it.english } + targetWord.english).shuffled()
                val correctIndex = allOptions.indexOf(targetWord.english)

                QuizQuestion(
                    word = targetWord,
                    options = allOptions,
                    correctIndex = correctIndex
                )
            }

            _uiState.update {
                it.copy(
                    session = QuizSessionState(
                        category = category,
                        questions = questions,
                        currentIndex = 0
                    )
                )
            }
        }
    }

    fun selectOption(index: Int) {
        val curSession = _uiState.value.session ?: return
        if (curSession.isAnswered || curSession.isComplete) return

        val question = curSession.questions.getOrNull(curSession.currentIndex) ?: return
        val isCorrect = index == question.correctIndex
        val newScore = if (isCorrect) curSession.score + 1 else curSession.score

        if (isCorrect) {
            SoundManager.playCorrect()
        } else {
            SoundManager.playWrong()
        }

        _uiState.update {
            it.copy(
                session = curSession.copy(
                    selectedOptionIndex = index,
                    isAnswered = true,
                    isCorrect = isCorrect,
                    score = newScore
                )
            )
        }

        // Auto-advance after 1.4 seconds
        viewModelScope.launch {
            delay(1400)
            nextQuestion()
        }
    }

    private fun nextQuestion() {
        val curSession = _uiState.value.session ?: return
        val nextIdx = curSession.currentIndex + 1

        if (nextIdx < curSession.questions.size) {
            _uiState.update {
                it.copy(
                    session = curSession.copy(
                        currentIndex = nextIdx,
                        selectedOptionIndex = null,
                        isAnswered = false,
                        isCorrect = false
                    )
                )
            }
        } else {
            // Quiz Complete
            val points = curSession.score * 10
            SoundManager.playCelebration()

            viewModelScope.launch {
                progressRepo.recordQuizCompletion(
                    category = curSession.category,
                    score = curSession.score,
                    totalQuestions = curSession.questions.size,
                    pointsEarned = points
                )
            }

            _uiState.update {
                it.copy(
                    session = curSession.copy(
                        isComplete = true,
                        pointsEarned = points
                    )
                )
            }
        }
    }

    fun quitQuiz() {
        _uiState.update { it.copy(session = null) }
    }
}
