package com.example.recipebox.data

import com.example.recipebox.model.AuthUser
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class SessionExpiredException : Exception("Your session expired. Please sign in again.")

class AuthRepository(private val auth: FirebaseAuth) {
    val userFlow: Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toModel()) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun currentUser(): AuthUser? = auth.currentUser?.toModel()

    fun currentUid(): String? = auth.currentUser?.uid

    suspend fun signIn(email: String, password: String): Result<AuthUser> = authCall {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        (result.user ?: throw IllegalStateException("No user returned")).toModel()
    }

    suspend fun signUp(name: String, email: String, password: String): Result<AuthUser> = authCall {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: throw IllegalStateException("No user returned")
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()).await()
        user.reload().await()
        (auth.currentUser ?: user).toModel()
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = authCall {
        auth.sendPasswordResetEmail(email.trim()).await()
        Unit
    }

    suspend fun refreshProfile(): Result<AuthUser> {
        val firebaseUser = auth.currentUser ?: return Result.failure(SessionExpiredException())
        return try {
            firebaseUser.reload().await()
            val refreshed = auth.currentUser ?: return Result.failure(SessionExpiredException())
            Result.success(refreshed.toModel())
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidUserException) {
            auth.signOut()
            Result.failure(SessionExpiredException())
        } catch (e: Exception) {
            Result.failure(Exception(describe(e)))
        }
    }

    suspend fun updateDisplayName(name: String): Result<AuthUser> = authCall {
        val user = auth.currentUser ?: throw SessionExpiredException()
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()).await()
        user.reload().await()
        (auth.currentUser ?: throw SessionExpiredException()).toModel()
    }

    fun signOut() {
        auth.signOut()
    }

    private suspend fun <T> authCall(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: SessionExpiredException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(Exception(describe(e)))
        }

    private fun describe(e: Exception): String = when (e) {
        is FirebaseAuthWeakPasswordException -> "Password is too weak. Use at least 6 characters."
        is FirebaseAuthUserCollisionException -> "An account with this email already exists."
        is FirebaseAuthInvalidUserException -> "No account found for this email, or it was disabled."
        is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password."
        is FirebaseTooManyRequestsException -> "Too many attempts. Try again later."
        is FirebaseNetworkException -> "No internet connection. Check your network and try again."
        is FirebaseAuthException -> "Authentication failed (${e.errorCode})."
        else -> "Something went wrong. Please try again."
    }

    private fun FirebaseUser.toModel(): AuthUser {
        val mail = email.orEmpty()
        return AuthUser(
            uid = uid,
            email = mail,
            displayName = displayName.orEmpty().ifBlank { mail.substringBefore("@") },
            createdAt = metadata?.creationTimestamp,
            lastSignInAt = metadata?.lastSignInTimestamp,
            emailVerified = isEmailVerified
        )
    }
}
