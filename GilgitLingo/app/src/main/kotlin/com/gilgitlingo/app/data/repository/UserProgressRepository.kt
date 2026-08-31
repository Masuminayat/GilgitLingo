package com.gilgitlingo.app.data.repository

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.gilgitlingo.app.data.model.QuizResult
import com.gilgitlingo.app.data.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import javax.inject.Inject

val Context.dataStore by preferencesDataStore(name = "user_progress")

class UserProgressRepository @Inject constructor(
    private val context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private object PreferencesKeys {
        val POINTS = intPreferencesKey("learning_points")
        val STREAK = intPreferencesKey("learning_streak")
        val LONGEST_STREAK = intPreferencesKey("longest_streak")
        val LAST_LEARNED_DATE = stringPreferencesKey("last_learned_date")
        val COMPLETED_LESSONS = stringSetPreferencesKey("completed_lessons")
    }

    val pointsFlow: Flow<Int> = context.dataStore.data.map { it[PreferencesKeys.POINTS] ?: 0 }
    val streakFlow: Flow<Int> = context.dataStore.data.map { it[PreferencesKeys.STREAK] ?: 0 }
    val longestStreakFlow: Flow<Int> = context.dataStore.data.map { it[PreferencesKeys.LONGEST_STREAK] ?: 0 }
    val completedLessonsFlow: Flow<Set<String>> = context.dataStore.data.map { it[PreferencesKeys.COMPLETED_LESSONS] ?: emptySet() }

    private var userDocListener: ListenerRegistration? = null

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null) {
                listenToUserDoc(user.uid)
            } else {
                userDocListener?.remove()
                userDocListener = null
            }
        }
        auth.currentUser?.let { listenToUserDoc(it.uid) }
    }

    fun pullFromFirestore() {
        val uid = auth.currentUser?.uid ?: return
        listenToUserDoc(uid)
    }

    private fun listenToUserDoc(uid: String) {
        userDocListener?.remove()
        userDocListener = firestore.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("UserProgress", "Firestore listener error", error)
                    return@addSnapshotListener
                }
                if (snapshot == null || !snapshot.exists()) return@addSnapshotListener

                val remotePoints = snapshot.getLong("totalPoints")?.toInt() ?: 0
                val remoteStreak = snapshot.getLong("currentStreak")?.toInt() ?: 0
                val remoteLongest = snapshot.getLong("longestStreak")?.toInt() ?: 0
                val remoteLastDate = snapshot.getString("lastLearnedDate")
                @Suppress("UNCHECKED_CAST")
                val remoteLessons = (snapshot.get("completedLessons") as? List<String>)?.toSet() ?: emptySet()

                Log.d("UserProgress", "Loaded from Firestore: Points=$remotePoints, Lessons=${remoteLessons.size}, Streak=$remoteStreak")

                CoroutineScope(Dispatchers.IO).launch {
                    context.dataStore.edit { prefs ->
                        val localPoints = prefs[PreferencesKeys.POINTS] ?: 0
                        prefs[PreferencesKeys.POINTS] = maxOf(localPoints, remotePoints)

                        val localStreak = prefs[PreferencesKeys.STREAK] ?: 0
                        prefs[PreferencesKeys.STREAK] = maxOf(localStreak, remoteStreak)

                        val localLongest = prefs[PreferencesKeys.LONGEST_STREAK] ?: 0
                        prefs[PreferencesKeys.LONGEST_STREAK] = maxOf(localLongest, remoteLongest)

                        val localLastDate = prefs[PreferencesKeys.LAST_LEARNED_DATE]
                        if (remoteLastDate != null && (localLastDate == null || remoteLastDate > localLastDate)) {
                            prefs[PreferencesKeys.LAST_LEARNED_DATE] = remoteLastDate
                        }

                        val localLessons = prefs[PreferencesKeys.COMPLETED_LESSONS] ?: emptySet()
                        prefs[PreferencesKeys.COMPLETED_LESSONS] = localLessons + remoteLessons
                    }
                }
            }
    }

    suspend fun markLessonCompleted(lessonId: String, pointsEarned: Int = 50) {
        val uid = auth.currentUser?.uid
        val now = System.currentTimeMillis()
        val today = LocalDate.now().toString()

        var newStreak = 0
        var longest = 0

        context.dataStore.edit { prefs ->
            val curPoints = prefs[PreferencesKeys.POINTS] ?: 0
            prefs[PreferencesKeys.POINTS] = curPoints + pointsEarned

            val currentLessons = prefs[PreferencesKeys.COMPLETED_LESSONS] ?: emptySet()
            prefs[PreferencesKeys.COMPLETED_LESSONS] = currentLessons + lessonId

            val lastDateStr = prefs[PreferencesKeys.LAST_LEARNED_DATE]
            val curStreak = prefs[PreferencesKeys.STREAK] ?: 0
            longest = prefs[PreferencesKeys.LONGEST_STREAK] ?: 0

            newStreak = curStreak
            if (lastDateStr != today) {
                val lastDate = lastDateStr?.let { try { LocalDate.parse(it) } catch (e: Exception) { null } }
                newStreak = if (lastDate != null && lastDate.plusDays(1) == LocalDate.now()) {
                    curStreak + 1
                } else {
                    1
                }
                prefs[PreferencesKeys.STREAK] = newStreak
                prefs[PreferencesKeys.LAST_LEARNED_DATE] = today
            }

            if (newStreak > longest) {
                longest = newStreak
                prefs[PreferencesKeys.LONGEST_STREAK] = newStreak
            }
        }

        Log.d("UserProgress", "Marked lesson complete: $lessonId (+${pointsEarned} XP)")

        // Atomic Firestore update with arrayUnion and increment
        if (uid != null) {
            try {
                firestore.collection("users").document(uid).set(
                    mapOf(
                        "totalPoints" to FieldValue.increment(pointsEarned.toLong()),
                        "completedLessons" to FieldValue.arrayUnion(lessonId),
                        "currentStreak" to newStreak,
                        "longestStreak" to longest,
                        "lastLearnedDate" to today,
                        "lastActiveDate" to now
                    ),
                    SetOptions.merge()
                ).await()
                Log.d("UserProgress", "Synced lesson $lessonId to Firestore successfully for user $uid")
            } catch (e: Exception) {
                Log.e("UserProgress", "Firestore sync error", e)
            }
        }
    }

    suspend fun recordQuizCompletion(
        category: String,
        score: Int,
        totalQuestions: Int,
        pointsEarned: Int
    ) {
        val uid = auth.currentUser?.uid
        val now = System.currentTimeMillis()
        val today = LocalDate.now().toString()

        var newStreak = 0
        var longest = 0

        context.dataStore.edit { prefs ->
            val curPoints = prefs[PreferencesKeys.POINTS] ?: 0
            prefs[PreferencesKeys.POINTS] = curPoints + pointsEarned

            val lastDateStr = prefs[PreferencesKeys.LAST_LEARNED_DATE]
            val curStreak = prefs[PreferencesKeys.STREAK] ?: 0
            longest = prefs[PreferencesKeys.LONGEST_STREAK] ?: 0

            newStreak = curStreak
            if (lastDateStr != today) {
                val lastDate = lastDateStr?.let { try { LocalDate.parse(it) } catch (e: Exception) { null } }
                newStreak = if (lastDate != null && lastDate.plusDays(1) == LocalDate.now()) {
                    curStreak + 1
                } else {
                    1
                }
                prefs[PreferencesKeys.STREAK] = newStreak
                prefs[PreferencesKeys.LAST_LEARNED_DATE] = today
            }

            if (newStreak > longest) {
                longest = newStreak
                prefs[PreferencesKeys.LONGEST_STREAK] = newStreak
            }
        }

        if (uid != null) {
            try {
                firestore.collection("users").document(uid).set(
                    mapOf(
                        "totalPoints" to FieldValue.increment(pointsEarned.toLong()),
                        "currentStreak" to newStreak,
                        "longestStreak" to longest,
                        "lastLearnedDate" to today,
                        "lastActiveDate" to now
                    ),
                    SetOptions.merge()
                ).await()

                val quizResult = QuizResult(
                    quizId = "${category}_${now}",
                    category = category,
                    score = score,
                    totalQuestions = totalQuestions,
                    pointsEarned = pointsEarned,
                    completedAt = now
                )
                firestore.collection("users").document(uid)
                    .collection("quizResults")
                    .add(quizResult)
                    .await()
                Log.d("UserProgress", "Synced quiz completion to Firestore successfully")
            } catch (e: Exception) {
                Log.e("UserProgress", "Firestore quiz sync error", e)
            }
        }
    }

    fun getQuizHistory(uid: String): Flow<List<QuizResult>> = callbackFlow {
        val listener = firestore.collection("users").document(uid)
            .collection("quizResults")
            .orderBy("completedAt", Query.Direction.DESCENDING)
            .limit(20)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val results = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(QuizResult::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(results)
            }
        awaitClose { listener.remove() }
    }

    fun getUserProfile(uid: String): Flow<UserProfile?> = callbackFlow {
        val listener = firestore.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || !snapshot.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                val profile = snapshot.toObject(UserProfile::class.java)?.copy(uid = uid)
                trySend(profile)
            }
        awaitClose { listener.remove() }
    }
}
