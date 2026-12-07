package com.boardmaster.app

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email

object BoardMasterSupabase {
    val client = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
    ) {
        install(Auth) {
            alwaysAutoRefresh = true
            autoLoadFromStorage = true
            autoSaveToStorage = true
        }
    }
}

class BoardMasterAuthRepository {
    private val auth = BoardMasterSupabase.client.auth

    suspend fun continueAsGuest(): String {
        auth.signInAnonymously()
        return auth.currentUserOrNull()?.id
            ?: error("Guest session was created but no user was returned.")
    }

    suspend fun createAccount(email: String, password: String): AuthResult {
        val currentUser = auth.currentUserOrNull()
        return if (currentUser != null) {
            auth.updateUser {
                this.email = email.trim()
                this.password = password
            }
            AuthResult(
                userId = auth.currentUserOrNull()?.id ?: currentUser.id,
                message = "Account details submitted. Check your email if confirmation is required."
            )
        } else {
            auth.signUpWith(Email) {
                this.email = email.trim()
                this.password = password
            }
            AuthResult(
                userId = auth.currentUserOrNull()?.id,
                message = "Registration submitted. Verify your email if prompted, then sign in."
            )
        }
    }

    suspend fun signIn(email: String, password: String): String {
        auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        return auth.currentUserOrNull()?.id
            ?: error("Sign-in completed but no user session was returned.")
    }

    suspend fun signOut() {
        auth.signOut()
    }

    fun currentUserId(): String? = auth.currentUserOrNull()?.id
}

data class AuthResult(
    val userId: String?,
    val message: String
)
