package com.gilgitlingo.app.data.repository

import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val _currentUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _isGuest = MutableStateFlow(false)
    val isGuest: StateFlow<Boolean> = _isGuest.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            _currentUser.value = user
            if (user != null) {
                _isGuest.value = false
                checkAdminStatus(user.uid)
            } else {
                _isAdmin.value = false
            }
        }
        auth.currentUser?.let { checkAdminStatus(it.uid) }
    }

    private fun checkAdminStatus(uid: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val adminDoc = firestore.collection("admins").document(uid).get().await()
                _isAdmin.value = adminDoc.exists()
            } catch (e: Exception) {
                _isAdmin.value = false
            }
        }
    }

    fun setGuestMode(isGuest: Boolean) {
        _isGuest.value = isGuest
    }

    suspend fun signUp(name: String, email: String, password: String): Result<FirebaseUser?> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = result.user
            if (user != null && name.isNotBlank()) {
                initializeUserInFirestore(user, name)
            }
            _isGuest.value = false
            Result.success(user)
        } catch (e: Exception) {
            val friendly = mapAuthError(e)
            Result.failure(Exception(friendly, e))
        }
    }

    suspend fun signIn(email: String, password: String): Result<FirebaseUser?> {
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            _isGuest.value = false
            result.user?.let { checkAdminStatus(it.uid) }
            Result.success(result.user)
        } catch (e: Exception) {
            val friendly = mapAuthError(e)
            Result.failure(Exception(friendly, e))
        }
    }

    suspend fun signInWithGoogle(idToken: String): Result<FirebaseUser?> {
        return try {
            val credential = com.google.firebase.auth.GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            val user = result.user
            if (user != null && result.additionalUserInfo?.isNewUser == true) {
                initializeUserInFirestore(user, user.displayName ?: "User")
            }
            _isGuest.value = false
            result.user?.let { checkAdminStatus(it.uid) }
            Result.success(user)
        } catch (e: Exception) {
            val friendly = mapAuthError(e)
            Result.failure(Exception(friendly, e))
        }
    }

    suspend fun sendSignInLink(email: String, packageName: String): Result<Unit> {
        return try {
            val actionCodeSettings = ActionCodeSettings.newBuilder()
                .setUrl("https://gilgitlingo.firebaseapp.com/__/auth/links?email=${email}")
                .setHandleCodeInApp(true)
                .setAndroidPackageName(packageName, true, "24")
                .build()
            auth.sendSignInLinkToEmail(email, actionCodeSettings).await()
            Result.success(Unit)
        } catch (e: Exception) {
            val friendly = mapAuthError(e)
            Result.failure(Exception(friendly, e))
        }
    }

    suspend fun signInWithEmailLink(email: String, link: String): Result<FirebaseUser?> {
        return try {
            if (auth.isSignInWithEmailLink(link)) {
                val result = auth.signInWithEmailLink(email, link).await()
                val user = result.user
                if (user != null && result.additionalUserInfo?.isNewUser == true) {
                    initializeUserInFirestore(user, user.displayName ?: "User")
                }
                _isGuest.value = false
                result.user?.let { checkAdminStatus(it.uid) }
                Result.success(user)
            } else {
                Result.failure(Exception("Invalid sign-in link"))
            }
        } catch (e: Exception) {
            val friendly = mapAuthError(e)
            Result.failure(Exception(friendly, e))
        }
    }

    fun isSignInWithEmailLink(link: String): Boolean {
        return auth.isSignInWithEmailLink(link)
    }

    private suspend fun initializeUserInFirestore(user: FirebaseUser, name: String) {
        try {
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(name.trim())
                .build()
            user.updateProfile(profileUpdates).await()

            // Check if document already exists to avoid overwriting existing progress
            val doc = firestore.collection("users").document(user.uid).get().await()
            if (!doc.exists()) {
                val userDoc = mapOf(
                    "email" to (user.email ?: ""),
                    "displayName" to name.trim(),
                    "createdAt" to System.currentTimeMillis(),
                    "currentStreak" to 0,
                    "longestStreak" to 0,
                    "lastActiveDate" to System.currentTimeMillis(),
                    "totalPoints" to 0,
                    "completedLessons" to emptyList<String>()
                )
                firestore.collection("users").document(user.uid).set(userDoc, SetOptions.merge()).await()
            } else {
                firestore.collection("users").document(user.uid).set(
                    mapOf(
                        "email" to (user.email ?: ""),
                        "displayName" to name.trim(),
                        "lastActiveDate" to System.currentTimeMillis()
                    ),
                    SetOptions.merge()
                ).await()
            }
        } catch (e: Exception) {
            // Non-critical
        }
    }

    private fun mapAuthError(e: Throwable): String {
        val msg = e.message ?: ""
        return when {
            msg.contains("CONFIGURATION_NOT_FOUND", true) || msg.contains("An internal error has occurred", true) ->
                "Firebase Authentication Setup Required: Please enable Email/Password and Google providers in your Firebase Console (Authentication > Sign-in method)."
            msg.contains("The email address is already in use", true) ->
                "An account with this email address already exists. Please sign in."
            msg.contains("There is no user record", true) || msg.contains("invalid-credential", true) ->
                "Invalid email address or password. Please verify your credentials."
            msg.contains("The email address is badly formatted", true) ->
                "Please enter a valid email format (e.g. user@example.com)."
            msg.contains("network error", true) ->
                "Network connection error. Please check your internet connection."
            else -> msg
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(mapAuthError(e), e))
        }
    }

    fun signOut() {
        auth.signOut()
        _isGuest.value = false
        _isAdmin.value = false
    }

    suspend fun deleteAccount(): Result<Unit> {
        return try {
            val user = auth.currentUser
            user?.delete()?.await()
            _isGuest.value = false
            _isAdmin.value = false
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(mapAuthError(e), e))
        }
    }

    val isLoggedIn: Boolean
        get() = auth.currentUser != null
}
