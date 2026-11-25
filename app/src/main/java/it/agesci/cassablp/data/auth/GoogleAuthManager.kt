package it.agesci.cassablp.data.auth

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import it.agesci.cassablp.security.SecurePrefsStore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface AuthTokenResult {
    data class Token(val accessToken: String) : AuthTokenResult
    data class NeedsConsent(val pendingIntent: PendingIntent) : AuthTokenResult
    data class Error(val message: String) : AuthTokenResult
}

class GoogleAuthManager(
    private val context: Context,
    private val securePrefsStore: SecurePrefsStore
) {
    private val sheetsScope = Scope("https://www.googleapis.com/auth/spreadsheets")

    @Volatile
    private var cachedToken: String? = null

    suspend fun authorizeSheets(): AuthTokenResult {
        cachedToken?.let { return AuthTokenResult.Token(it) }
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(sheetsScope))
            .build()

        return suspendCancellableCoroutine { cont ->
            try {
                Identity.getAuthorizationClient(context)
                    .authorize(request)
                    .addOnSuccessListener { result ->
                        if (!cont.isActive) return@addOnSuccessListener
                        if (result.hasResolution()) {
                            val pi = result.pendingIntent
                            if (pi != null) {
                                cont.resume(AuthTokenResult.NeedsConsent(pi))
                            } else {
                                cont.resume(AuthTokenResult.Error("Consenso Google richiesto ma PendingIntent nullo."))
                            }
                        } else {
                            val token = result.accessToken
                            if (!token.isNullOrBlank()) {
                                cachedToken = token
                                securePrefsStore.isGoogleConnected = true
                                cont.resume(AuthTokenResult.Token(token))
                            } else {
                                cont.resume(AuthTokenResult.Error("Token Google non disponibile."))
                            }
                        }
                    }
                    .addOnFailureListener { e ->
                        if (cont.isActive) {
                            cont.resume(AuthTokenResult.Error(e.localizedMessage ?: "Errore autenticazione Google"))
                        }
                    }
            } catch (t: Throwable) {
                if (cont.isActive) {
                    cont.resume(AuthTokenResult.Error(t.localizedMessage ?: "Google Play Services non disponibile"))
                }
            }
        }
    }

    fun handleConsentResult(data: Intent?): AuthTokenResult {
        return try {
            val result = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                cachedToken = token
                securePrefsStore.isGoogleConnected = true
                AuthTokenResult.Token(token)
            } else {
                AuthTokenResult.Error("Autorizzazione non completata.")
            }
        } catch (e: Exception) {
            AuthTokenResult.Error(e.localizedMessage ?: "Errore consenso Google")
        }
    }

    fun invalidateToken() {
        cachedToken = null
    }
}
