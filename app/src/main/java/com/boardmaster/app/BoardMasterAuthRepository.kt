package com.boardmaster.app

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.first

object BoardMasterSupabase {
    val client = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
    ) {
        install(Auth) {
            alwaysAutoRefresh = true
            autoLoadFromStorage = true
            autoSaveToStorage = true
            flowType = FlowType.PKCE
            scheme = "boardmaster"
            host = "auth-callback"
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

    /**
     * Starts the email-identity linking step for the currently signed-in guest.
     * Supabase sends a confirmation link; the guest's Auth user ID is preserved.
     */
    suspend fun requestGuestAccountEmail(email: String): String {
        val currentUser = auth.currentUserOrNull()
            ?: error("Continue as a guest before linking an email address.")
        auth.updateUser {
            this.email = email.trim()
        }
        return auth.currentUserOrNull()?.id ?: currentUser.id
    }

    /**
     * Completes guest conversion after the email identity has been verified.
     * Supabase rejects this operation until verification is complete.
     */
    suspend fun setGuestAccountPassword(password: String): String {
        val currentUser = auth.currentUserOrNull()
            ?: error("Your guest session is no longer available. Sign in again.")
        auth.updateUser {
            this.password = password
        }
        // Linking changes the is_anonymous claim; refresh before cloud features use RLS.
        auth.refreshCurrentSession()
        return auth.currentUserOrNull()?.id ?: currentUser.id
    }

    suspend fun createAccount(email: String, password: String): AuthResult {
        auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        return AuthResult(
            userId = auth.currentUserOrNull()?.id,
            message = "Registration submitted. Verify your email if prompted, then sign in."
        )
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

    suspend fun currentAccessToken(): String? {
        val status = auth.sessionStatus.first {
            it is SessionStatus.Authenticated || it is SessionStatus.NotAuthenticated || it is SessionStatus.RefreshFailure
        }
        return (status as? SessionStatus.Authenticated)?.session?.accessToken
    }

    fun currentUserId(): String? = auth.currentUserOrNull()?.id
}

data class AuthResult(
    val userId: String?,
    val message: String
)
