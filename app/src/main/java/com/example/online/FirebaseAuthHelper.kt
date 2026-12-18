package com.example.online

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface AuthResult {
    data class Success(val user: FirebaseUser) : AuthResult
    data object Cancelled : AuthResult
    data class Error(val message: String) : AuthResult
}

object FirebaseAuthHelper {

    tailrec fun Context?.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    suspend fun signInWithGoogle(context: Context): AuthResult {
        val activity = context.findActivity()
            ?: return AuthResult.Error("Konteks tampilan tidak tersedia untuk login Google.")

        val webClientId = context.getString(R.string.default_web_client_id)
        val credentialManager = CredentialManager.create(activity)

        // Primary explicit Sign-In with Google flow
        val explicitOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val explicitResult = tryCredentialOption(activity, credentialManager, explicitOption)
        if (explicitResult !is InternalCredResult.NoCred) {
            return mapToAuthResult(explicitResult)
        }

        // Fallback Google ID option allowing all saved Google accounts
        val fallbackOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .build()
        return mapToAuthResult(tryCredentialOption(activity, credentialManager, fallbackOption))
    }

    private sealed interface InternalCredResult {
        data class Token(val idToken: String) : InternalCredResult
        data object Cancelled : InternalCredResult
        data object NoCred : InternalCredResult
        data class Failed(val message: String) : InternalCredResult
    }

    private suspend fun tryCredentialOption(
        activity: Activity,
        credentialManager: CredentialManager,
        option: androidx.credentials.CredentialOption
    ): InternalCredResult {
        return try {
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val response = credentialManager.getCredential(activity, request)
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                InternalCredResult.Token(googleCred.idToken)
            } else {
                InternalCredResult.Failed("Kredensial yang dipilih bukan akun Google.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            InternalCredResult.Cancelled
        } catch (_: NoCredentialException) {
            InternalCredResult.NoCred
        } catch (e: GetCredentialException) {
            InternalCredResult.Failed(e.localizedMessage ?: "Gagal masuk dengan Google.")
        } catch (e: Throwable) {
            InternalCredResult.Failed(e.localizedMessage ?: "Terjadi kesalahan saat masuk.")
        }
    }

    private suspend fun mapToAuthResult(res: InternalCredResult): AuthResult {
        return when (res) {
            is InternalCredResult.Token -> {
                try {
                    val firebaseCred = GoogleAuthProvider.getCredential(res.idToken, null)
                    val authRes = FirebaseAuth.getInstance().signInWithCredential(firebaseCred).await()
                    val user = authRes.user
                    if (user != null) {
                        AuthResult.Success(user)
                    } else {
                        AuthResult.Error("Gagal memuat data akun Firebase.")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    AuthResult.Error(e.localizedMessage ?: "Autentikasi Firebase gagal.")
                }
            }
            InternalCredResult.Cancelled -> AuthResult.Cancelled
            InternalCredResult.NoCred -> AuthResult.Error(
                "Tidak ada akun Google yang ditemukan di perangkat. Tambahkan akun Google di Pengaturan perangkat untuk Mabar Online."
            )
            is InternalCredResult.Failed -> AuthResult.Error(res.message)
        }
    }

    suspend fun signOut(context: Context) {
        FirebaseAuth.getInstance().signOut()
        withContext(Dispatchers.Main) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (_: Throwable) {
            }
        }
    }
}
