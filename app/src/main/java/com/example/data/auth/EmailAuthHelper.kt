package com.example.data.auth

import android.content.Context
import android.util.Log
import android.util.Patterns
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

sealed interface AuthResult {
    data object Success : AuthResult
    data class Error(val message: String) : AuthResult
}

suspend fun signUpWithEmail(
    context: Context,
    name: String,
    email: String,
    password: String
): AuthResult {
    val trimmedName = name.trim()
    val trimmedEmail = email.trim()

    if (trimmedName.isEmpty()) {
        return AuthResult.Error("Please enter your name.")
    }
    if (trimmedName.length > 80) {
        return AuthResult.Error("Name must be 80 characters or fewer.")
    }
    if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
        return AuthResult.Error("Please enter a valid email address.")
    }
    if (password.length < 6) {
        return AuthResult.Error("Password must be at least 6 characters.")
    }

    return try {
        val result = Firebase.auth
            .createUserWithEmailAndPassword(trimmedEmail, password)
            .await()
        val user = result.user
        if (user != null) {
            user.updateProfile(
                userProfileChangeRequest {
                    displayName = trimmedName
                }
            ).await()
            user.reload().await()
            AuthSessionStore.saveSession(context, Firebase.auth.currentUser ?: user)
        }
        AuthResult.Success
    } catch (e: FirebaseAuthException) {
        Log.e("Auth", "Email sign-up failed: ${e.errorCode}", e)
        AuthResult.Error(mapFirebaseAuthError(e))
    } catch (e: Exception) {
        Log.e("Auth", "Email sign-up failed", e)
        AuthResult.Error(e.localizedMessage ?: "Sign up failed. Please try again.")
    }
}

suspend fun signInWithEmail(
    context: Context,
    email: String,
    password: String
): AuthResult {
    val trimmedEmail = email.trim()
    if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
        return AuthResult.Error("Please enter a valid email address.")
    }
    if (password.isEmpty()) {
        return AuthResult.Error("Please enter your password.")
    }

    return try {
        val result = Firebase.auth
            .signInWithEmailAndPassword(trimmedEmail, password)
            .await()
        val user = Firebase.auth.currentUser ?: result.user
        if (user != null) {
            AuthSessionStore.saveSession(context, user)
        }
        AuthResult.Success
    } catch (e: FirebaseAuthException) {
        Log.e("Auth", "Email sign-in failed: ${e.errorCode}", e)
        AuthResult.Error(mapFirebaseAuthError(e))
    } catch (e: Exception) {
        Log.e("Auth", "Email sign-in failed", e)
        AuthResult.Error(e.localizedMessage ?: "Sign in failed. Please try again.")
    }
}

fun signOutEmailUser(context: Context) {
    AuthSessionStore.clearSession(context)
    Firebase.auth.signOut()
}

private fun mapFirebaseAuthError(e: FirebaseAuthException): String {
    return when (e.errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Email/Password sign-in is not enabled yet in Firebase Console. Enable it under Authentication > Sign-in method."
        "ERROR_EMAIL_ALREADY_IN_USE" ->
            "An account already exists with this email. Try signing in instead."
        "ERROR_INVALID_EMAIL" ->
            "Please enter a valid email address."
        "ERROR_WEAK_PASSWORD" ->
            "Password is too weak. Please use at least 6 characters."
        "ERROR_USER_NOT_FOUND", "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
            "Incorrect email or password."
        else -> e.localizedMessage ?: "Authentication failed (${e.errorCode})."
    }
}
