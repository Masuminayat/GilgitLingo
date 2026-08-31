package com.gilgitlingo.app.data.repository

import android.net.Uri
import android.util.Log
import com.gilgitlingo.app.data.local.PhraseDao
import com.gilgitlingo.app.data.local.WordDao
import com.gilgitlingo.app.data.model.Contribution
import com.gilgitlingo.app.data.model.Phrase
import com.gilgitlingo.app.data.model.Word
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.io.File

import javax.inject.Inject

class ContributionRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage
) {

    fun getApprovedCount(): Flow<Int> = callbackFlow {
        val listener = firestore.collection("contributions")
            .whereEqualTo("status", "approved")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(204 + 74) // default base count fallback
                    return@addSnapshotListener
                }
                val communityCount = snapshot?.size() ?: 0
                trySend(204 + 74 + communityCount)
            }
        awaitClose { listener.remove() }
    }

    suspend fun submitContribution(
        contribution: Contribution,
        audioFile: File?
    ): Result<String> {
        return try {
            var audioDownloadUrl: String? = null

            // 1. Upload audio to Firebase Storage if exists
            if (audioFile != null && audioFile.exists()) {
                val storageRef = storage.reference
                    .child("contributions")
                    .child(contribution.submittedByUid)
                    .child("${System.currentTimeMillis()}_${audioFile.name}")

                val uploadTask = storageRef.putFile(Uri.fromFile(audioFile)).await()
                audioDownloadUrl = storageRef.downloadUrl.await().toString()
            }

            // 2. Insert document in contributions collection
            val docRef = firestore.collection("contributions").document()
            val finalContribution = contribution.copy(
                id = docRef.id,
                audioStoragePath = audioDownloadUrl,
                status = "pending",
                submittedAt = System.currentTimeMillis()
            )

            docRef.set(finalContribution).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e("ContributionRepo", "Failed to submit contribution", e)
            Result.failure(e)
        }
    }

    fun getUserContributions(uid: String): Flow<List<Contribution>> = callbackFlow {
        val listener = firestore.collection("contributions")
            .whereEqualTo("submittedByUid", uid)
            .orderBy("submittedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.toObjects(Contribution::class.java) ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun getPendingContributions(): Flow<List<Contribution>> = callbackFlow {
        val listener = firestore.collection("contributions")
            .whereEqualTo("status", "pending")
            .orderBy("submittedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.toObjects(Contribution::class.java) ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun getReviewedHistory(): Flow<List<Contribution>> = callbackFlow {
        val listener = firestore.collection("contributions")
            .whereIn("status", listOf("approved", "rejected"))
            .orderBy("submittedAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.toObjects(Contribution::class.java) ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun approveContribution(
        contribution: Contribution,
        reviewerUid: String,
        wordDao: WordDao,
        phraseDao: PhraseDao
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            // 1. Update contributions doc
            firestore.collection("contributions").document(contribution.id).update(
                mapOf(
                    "status" to "approved",
                    "reviewedAt" to now,
                    "reviewedByUid" to reviewerUid
                )
            ).await()

            // 2. Insert into live community collection & local Room
            val generatedId = (10000 + (now % 89999)).toInt()
            if (contribution.type.equals("phrase", ignoreCase = true)) {
                val phrase = Phrase(
                    id = generatedId,
                    category = contribution.category,
                    english = contribution.english,
                    urdu = contribution.urdu,
                    burushaskiText = contribution.burushaskiText,
                    burushaskiAudioFile = contribution.audioStoragePath,
                    shinaText = null,
                    shinaAudioFile = null,
                    difficulty = "Intermediate",
                    notes = contribution.notes,
                    burushaskiBreakdown = contribution.burushaskiBreakdown,
                    shinaBreakdown = null,
                    isCommunity = true
                )
                firestore.collection("community_phrases").document(contribution.id).set(phrase).await()
                phraseDao.insert(phrase)
            } else {
                val word = Word(
                    id = generatedId,
                    category = contribution.category,
                    english = contribution.english,
                    urdu = contribution.urdu,
                    burushaskiText = contribution.burushaskiText,
                    burushaskiAudioFile = contribution.audioStoragePath,
                    shinaText = null,
                    shinaAudioFile = null,
                    difficulty = "Intermediate",
                    notes = contribution.notes,
                    isCommunity = true
                )
                firestore.collection("community_words").document(contribution.id).set(word).await()
                wordDao.insert(word)
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ContributionRepo", "Error approving contribution", e)
            Result.failure(e)
        }
    }

    suspend fun rejectContribution(
        contributionId: String,
        reason: String?,
        reviewerUid: String
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            firestore.collection("contributions").document(contributionId).update(
                mapOf(
                    "status" to "rejected",
                    "rejectionReason" to reason,
                    "reviewedAt" to now,
                    "reviewedByUid" to reviewerUid
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ContributionRepo", "Error rejecting contribution", e)
            Result.failure(e)
        }
    }
}
