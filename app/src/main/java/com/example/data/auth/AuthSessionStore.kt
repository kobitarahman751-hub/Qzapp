package com.example.data.auth

import android.content.Context
import com.google.firebase.auth.FirebaseUser

data class LocalAuthSession(
    val isLoggedIn: Boolean,
    val uid: String?,
    val email: String?,
    val displayName: String?
)

object AuthSessionStore {
    private const val PREFS_NAME = "qz_auth_session"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"
    private const val KEY_UID = "uid"
    private const val KEY_EMAIL = "email"
    private const val KEY_DISPLAY_NAME = "display_name"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSession(context: Context, user: FirebaseUser) {
        prefs(context).edit()
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putString(KEY_UID, user.uid)
            .putString(KEY_EMAIL, user.email.orEmpty())
            .putString(KEY_DISPLAY_NAME, user.displayName.orEmpty())
            .apply()
    }

    fun getSession(context: Context): LocalAuthSession {
        val p = prefs(context)
        return LocalAuthSession(
            isLoggedIn = p.getBoolean(KEY_IS_LOGGED_IN, false),
            uid = p.getString(KEY_UID, null),
            email = p.getString(KEY_EMAIL, null),
            displayName = p.getString(KEY_DISPLAY_NAME, null)
        )
    }

    fun isLoggedIn(context: Context): Boolean {
        val p = prefs(context)
        return p.getBoolean(KEY_IS_LOGGED_IN, false) && !p.getString(KEY_UID, null).isNullOrBlank()
    }

    fun clearSession(context: Context) {
        prefs(context).edit()
            .clear()
            .apply()
    }
}
