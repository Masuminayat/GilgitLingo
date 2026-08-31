package com.gilgitlingo.app.data.model

data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastActiveDate: Long = 0L,
    val totalPoints: Int = 0,
    val completedLessons: List<String> = emptyList(),
    val isAdmin: Boolean = false
)

data class QuizResult(
    val id: String = "",
    val quizId: String = "",
    val category: String = "",
    val score: Int = 0,
    val totalQuestions: Int = 0,
    val pointsEarned: Int = 0,
    val completedAt: Long = System.currentTimeMillis()
)
