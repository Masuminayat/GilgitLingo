package com.gilgitlingo.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gilgitlingo.app.data.model.QuizResult
import com.gilgitlingo.app.data.model.UserProfile
import com.gilgitlingo.app.data.repository.AuthRepository
import com.gilgitlingo.app.data.repository.ContributionRepository
import com.gilgitlingo.app.data.repository.UserProgressRepository
import com.google.firebase.auth.FirebaseUser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val user: FirebaseUser? = null,
    val isGuest: Boolean = false,
    val isAdmin: Boolean = false,
    val profile: UserProfile? = null,
    val points: Int = 0,
    val streak: Int = 0,
    val longestStreak: Int = 0,
    val completedLessonsCount: Int = 0,
    val userContributionCount: Int = 0,
    val dailyGoalTarget: Int = 50,
    val quizHistory: List<QuizResult> = emptyList(),
    val pendingReviewCount: Int = 0,
    val isOfflinePackDownloaded: Boolean = true
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepo: AuthRepository,
    private val progressRepo: UserProgressRepository,
    private val contribRepo: ContributionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepo.currentUser.collect { user ->
                _uiState.update { it.copy(user = user, isGuest = user == null) }
                if (user != null) {
                    progressRepo.getQuizHistory(user.uid).collect { history ->
                        _uiState.update { it.copy(quizHistory = history) }
                    }
                }
            }
        }

        viewModelScope.launch {
            authRepo.currentUser.collect { user ->
                if (user != null) {
                    contribRepo.getUserContributions(user.uid).collect { list ->
                        _uiState.update { it.copy(userContributionCount = list.size) }
                    }
                }
            }
        }

        viewModelScope.launch {
            authRepo.isAdmin.collect { isAdmin ->
                _uiState.update { it.copy(isAdmin = isAdmin) }
                if (isAdmin) {
                    contribRepo.getPendingContributions().collect { pending ->
                        _uiState.update { it.copy(pendingReviewCount = pending.size) }
                    }
                }
            }
        }

        viewModelScope.launch {
            progressRepo.pointsFlow.collect { points ->
                _uiState.update { it.copy(points = points) }
            }
        }

        viewModelScope.launch {
            progressRepo.streakFlow.collect { streak ->
                _uiState.update { it.copy(streak = streak) }
            }
        }

        viewModelScope.launch {
            progressRepo.longestStreakFlow.collect { longest ->
                _uiState.update { it.copy(longestStreak = longest) }
            }
        }

        viewModelScope.launch {
            progressRepo.completedLessonsFlow.collect { lessons ->
                _uiState.update { it.copy(completedLessonsCount = lessons.size) }
            }
        }
    }

    fun refreshData() {
        progressRepo.pullFromFirestore()
    }

    fun setDailyGoal(goal: Int) {
        _uiState.update { it.copy(dailyGoalTarget = goal) }
    }

    fun signOut(onSuccess: () -> Unit) {
        authRepo.signOut()
        onSuccess()
    }

    fun deleteAccount(onSuccess: () -> Unit) {
        viewModelScope.launch {
            authRepo.deleteAccount()
            onSuccess()
        }
    }
}
