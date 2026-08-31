package com.gilgitlingo.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gilgitlingo.app.data.local.AppDatabase
import com.gilgitlingo.app.data.model.Phrase
import com.gilgitlingo.app.data.model.Word
import com.gilgitlingo.app.data.repository.LanguageRepository
import com.gilgitlingo.app.data.repository.UserProgressRepository
import com.gilgitlingo.app.utils.AudioPlayer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class NodeStatus {
    LOCKED,
    CURRENT,
    COMPLETED
}

data class LessonNode(
    val id: String,
    val title: String,
    val category: String,
    val icon: String,
    val horizontalOffset: Float,
    val status: NodeStatus = NodeStatus.LOCKED,
    val xpReward: Int = 50
)

data class LearningUnit(
    val unitNumber: Int,
    val title: String,
    val description: String,
    val colorHex: Long,
    val lessons: List<LessonNode>
)

data class CourseUiState(
    val units: List<LearningUnit> = emptyList(),
    val completedLessonIds: Set<String> = emptySet(),
    val totalPoints: Int = 0,
    val streak: Int = 0,
    val selectedLesson: LessonNode? = null
)

sealed class LessonStep {
    data class IntroStep(
        val word: Word,
        val subtitle: String = "Learn New Vocabulary"
    ) : LessonStep()

    data class ChoiceStep(
        val word: Word,
        val prompt: String,
        val options: List<String>,
        val correctIndex: Int,
        val isAudioQuestion: Boolean = false
    ) : LessonStep()

    data class MatchingStep(
        val pairs: List<Pair<String, String>> // Burushaski to English
    ) : LessonStep()

    data class WordBankStep(
        val englishPrompt: String,
        val burushaskiTarget: String,
        val wordChips: List<String>,
        val correctSequence: List<String>,
        val audioFileName: String? = null
    ) : LessonStep()
}

@HiltViewModel
class CourseViewModel @Inject constructor(
    application: Application,
    private val repo: LanguageRepository,
    private val progressRepo: UserProgressRepository
) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val audioPlayer = AudioPlayer(application)

    private val _uiState = MutableStateFlow(CourseUiState())
    val uiState: StateFlow<CourseUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                progressRepo.completedLessonsFlow,
                progressRepo.pointsFlow,
                progressRepo.streakFlow
            ) { completed, points, streak ->
                val units = generateCurriculum(completed)
                CourseUiState(
                    units = units,
                    completedLessonIds = completed,
                    totalPoints = points,
                    streak = streak
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    private fun generateCurriculum(completedIds: Set<String>): List<LearningUnit> {
        val rawUnits = listOf(
            Triple(1, "Unit 1: Alpine Basics", "Greetings, daily polite words & numbers") to listOf(
                LessonNode("u1_l1", "Hello & Welcome", "Greetings & Basics", "👋", -0.4f),
                LessonNode("u1_l2", "Yes, No & Please", "Greetings & Basics", "🤝", 0.0f),
                LessonNode("u1_l3", "First Numbers 1–5", "Numbers", "🔢", 0.4f),
                LessonNode("u1_l4", "Numbers 6–10", "Numbers", "🔟", 0.2f),
                LessonNode("u1_l5", "Basics Review", "Greetings & Basics", "⭐", -0.3f)
            ),
            Triple(2, "Unit 2: Food & Mountain Dining", "Local tea, bread, apricots & flavors") to listOf(
                LessonNode("u2_l1", "Water, Tea & Bread", "Food & Drink", "☕", -0.4f),
                LessonNode("u2_l2", "Meat & Vegetables", "Food & Drink", "🍲", 0.1f),
                LessonNode("u2_l3", "Mountain Fruits & Apricots", "Food & Drink", "🍑", 0.5f),
                LessonNode("u2_l4", "Sweet & Spicy", "Food & Drink", "🌶️", 0.0f),
                LessonNode("u2_l5", "Dining Checkpoint", "Food & Drink", "🏆", -0.4f)
            ),
            Triple(3, "Unit 3: Exploring the Valleys", "Directions, rivers, bridges & villages") to listOf(
                LessonNode("u3_l1", "Left, Right & Straight", "Directions & Places", "🧭", -0.3f),
                LessonNode("u3_l2", "Rivers & Mountain Peaks", "Nature", "🏔️", 0.2f),
                LessonNode("u3_l3", "Villages & Bridges", "Directions & Places", "🌉", 0.4f),
                LessonNode("u3_l4", "Where is the Bazaar?", "Market / Bargaining", "🛒", -0.1f),
                LessonNode("u3_l5", "Explorer Trophy", "Directions & Places", "👑", -0.4f)
            ),
            Triple(4, "Unit 4: Family, Time & Weather", "Kinship, mountain days & snow") to listOf(
                LessonNode("u4_l1", "Father, Mother & Friends", "Family", "👨‍👩‍👧", -0.4f),
                LessonNode("u4_l2", "Today, Tomorrow & Night", "Time & Days", "🌅", 0.1f),
                LessonNode("u4_l3", "Sun, Rain & Snow", "Weather", "❄️", 0.5f),
                LessonNode("u4_l4", "Days of the Week", "Time & Days", "📅", 0.0f),
                LessonNode("u4_l5", "Mastery Badge", "Greetings & Basics", "🎖️", -0.3f)
            )
        )

        var foundCurrent = false

        return rawUnits.map { (unitHeader, lessons) ->
            val (unitNum, title, desc) = unitHeader
            val processedLessons = lessons.map { lesson ->
                val isCompleted = completedIds.contains(lesson.id)
                val status = when {
                    isCompleted -> NodeStatus.COMPLETED
                    !foundCurrent -> {
                        foundCurrent = true
                        NodeStatus.CURRENT
                    }
                    else -> NodeStatus.LOCKED
                }
                lesson.copy(status = status)
            }
            LearningUnit(
                unitNumber = unitNum,
                title = title,
                description = desc,
                colorHex = if (unitNum % 2 == 1) 0xFF1D4E63 else 0xFFC97B3E,
                lessons = processedLessons
            )
        }
    }

    suspend fun generateLessonSteps(category: String): List<LessonStep> {
        val allWords = repo.getAllWords().first()
        val allPhrases = repo.getAllPhrases().first()

        val catWords = allWords.filter { 
            it.category.contains(category, ignoreCase = true) || category.contains(it.category, ignoreCase = true) 
        }.ifEmpty { allWords }.shuffled()

        val catPhrases = allPhrases.filter { 
            it.category.contains(category, ignoreCase = true) || category.contains(it.category, ignoreCase = true) 
        }.ifEmpty { allPhrases }.shuffled()

        val primaryWords = catWords.take(4)
        val steps = mutableListOf<LessonStep>()

        // 1. Preparation Phase: Introduce the first 2 key words
        primaryWords.take(2).forEach { word ->
            steps.add(LessonStep.IntroStep(word, "Learn New Word"))
        }

        // 2. Practice Step 1: Identification (Burushaski -> English)
        primaryWords.getOrNull(0)?.let { target ->
            val distractors = allWords.filter { it.id != target.id }.shuffled().take(3).map { it.english }
            val options = (distractors + target.english).shuffled()
            steps.add(LessonStep.ChoiceStep(
                word = target,
                prompt = "Select the correct meaning for:",
                options = options,
                correctIndex = options.indexOf(target.english)
            ))
        }

        // 3. Practice Step 2: Listening Challenge (Audio -> English)
        primaryWords.getOrNull(1)?.let { target ->
            val distractors = allWords.filter { it.id != target.id }.shuffled().take(3).map { it.english }
            val options = (distractors + target.english).shuffled()
            steps.add(LessonStep.ChoiceStep(
                word = target,
                prompt = "Listen carefully! What does it mean in English?",
                options = options,
                correctIndex = options.indexOf(target.english),
                isAudioQuestion = true
            ))
        }

        // 4. Preparation Phase 2: Introduce remaining words
        primaryWords.drop(2).take(2).forEach { word ->
            steps.add(LessonStep.IntroStep(word, "Expand Your Vocabulary"))
        }

        // 5. Interactive Tile Matching (4 Pairs)
        if (primaryWords.size >= 4) {
            val matchingPairs = primaryWords.take(4).map { it.burushaskiText to it.english }
            steps.add(LessonStep.MatchingStep(matchingPairs))
        }

        // 6. Word Bank Phrase Assembly (Sentence Builder)
        val targetPhrase = catPhrases.firstOrNull()
        if (targetPhrase != null) {
            val correctWords = targetPhrase.burushaskiText.split(" ").filter { it.isNotBlank() }
            val extraWords = allWords.filter { w -> !correctWords.contains(w.burushaskiText) }.shuffled().take(2).map { it.burushaskiText }
            val chips = (correctWords + extraWords).shuffled()
            steps.add(LessonStep.WordBankStep(
                englishPrompt = targetPhrase.english,
                burushaskiTarget = targetPhrase.burushaskiText,
                wordChips = chips,
                correctSequence = correctWords,
                audioFileName = targetPhrase.burushaskiAudioFile
            ))
        }

        return steps
    }

    fun completeLesson(lessonId: String, pointsEarned: Int = 50) {
        viewModelScope.launch {
            progressRepo.markLessonCompleted(lessonId, pointsEarned)
        }
    }

    fun playAudio(fileName: String) {
        audioPlayer.playWordAudio(fileName)
    }

    fun playPhraseAudio(fileName: String) {
        audioPlayer.playPhraseAudio(fileName)
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}
