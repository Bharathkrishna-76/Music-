package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.domain.model.AudioQuality
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class AuthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun observeAuthUser(): Flow<FirebaseUser?> = auth.authStateFlow()

    fun currentUser(): FirebaseUser? = auth.currentUser

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    /**
     * Checks trusted backend authorization signals:
     * 1. Firebase Custom Claim (`admin == true`) on the verified ID token
     * 2. Verified creator owner email match (`BOOTSTRAP_ADMIN_EMAIL`)
     * Note: Security rules independently enforce all server-side admin boundaries.
     */
    suspend fun resolveIsTrustedAdmin(user: FirebaseUser): Boolean {
        val email = user.email ?: return false
        val tokenResult = try {
            user.getIdToken(false).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to inspect ID token claims: ${e.message}")
            null
        }
        val hasAdminClaim = tokenResult?.claims?.get("admin") == true
        val isEmailVerified = user.isEmailVerified || tokenResult?.claims?.get("email_verified") == true
        val isBootstrapAdmin = isBootstrapAdminEmail(email) && isEmailVerified
        return hasAdminClaim || isBootstrapAdmin
    }

    suspend fun ensureUserProfile(user: FirebaseUser): UserProfile {
        val docRef = db.collection("users").document(user.uid)
        try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                val parsed = existing.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (parsed != null) return parsed
            }
            val displayName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Listener").take(100)
            val email = (user.email?.takeIf { it.isNotBlank() } ?: "listener@resonance.app").take(200)
            val payload = buildMap<String, Any> {
                put("uid", user.uid)
                put("displayName", displayName)
                put("email", email)
                user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.let { put("photoUrl", it) }
                put("role", UserRole.USER.raw)
                put("notificationsEnabled", true)
                put("preferredAudioQuality", AudioQuality.HIGH.raw)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            return docRef.get().await().toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfile(
                id = user.uid,
                uid = user.uid,
                displayName = displayName,
                email = email,
                photoUrl = user.photoUrl?.toString(),
                role = UserRole.USER.raw
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            throw e
        }
    }

    suspend fun getFreshIdToken(): String? {
        val user = auth.currentUser ?: return null
        return try {
            user.getIdToken(false).await().token
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to obtain ID token: ${e.message}")
            null
        }
    }

    suspend fun attemptSilentAutoSignIn(context: Context): Boolean {
        if (auth.currentUser != null) return true
        val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
            ?: return false
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        return try {
            val result = credentialManager.getCredential(context, request)
            val credential = result.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken, null)
                auth.signInWithCredential(firebaseCred).await()
                true
            } else {
                false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Silent auto sign-in skipped: ${e.message}")
            false
        }
    }

    suspend fun signInWithGoogleInteractive(activity: Activity): Result<FirebaseUser> {
        val clientId = try {
            activity.getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            return Result.failure(IllegalStateException("Google Sign-In configuration missing."))
        }
        val credentialManager = CredentialManager.create(activity)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        return try {
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken, null)
                val authResult = auth.signInWithCredential(firebaseCred).await()
                val user = authResult.user
                    ?: return Result.failure(IllegalStateException("Authentication succeeded without user record."))
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("Unexpected credential type received."))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            Result.failure(e)
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                auth.signOut()
            }
        }
    }

    companion object {
        private const val TAG = "AuthRepository"
        const val BOOTSTRAP_ADMIN_EMAIL = "echo.cloud76@gmail.com"
        val BOOTSTRAP_ADMIN_EMAILS = setOf(
            BOOTSTRAP_ADMIN_EMAIL,
            "ksp1983dkpm@gmail.com"
        )

        fun isBootstrapAdminEmail(email: String?): Boolean {
            val clean = email?.trim()?.takeIf { it.isNotEmpty() } ?: return false
            return BOOTSTRAP_ADMIN_EMAILS.any { it.equals(clean, ignoreCase = true) }
        }
    }
}
