package app.getslots.licencia

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import app.getslots.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

data class Perfil(val uid: String, val email: String?, val conGoogle: Boolean, val nombre: String?, val emailVerificado: Boolean) {
    val inicial: String get() = (nombre ?: email ?: "S").take(1).uppercase()
}

/** Error para mostrar a la persona: el id de un texto, nunca el mensaje técnico. null = canceló. */
class FallaDeCuenta(val texto: Int?) : Exception()

/** Cuenta de Slots (Firebase Auth): Google o email con contraseña. Mismo proyecto y reglas que Mac e iPhone. */
class CuentaFirebase private constructor(private val context: Context) : Cuenta {
    private val auth = FirebaseAuth.getInstance()
    private val _perfil = MutableStateFlow(auth.currentUser?.let(::perfilDe))
    val perfil: StateFlow<Perfil?> = _perfil.asStateFlow()

    init { auth.addAuthStateListener { _perfil.value = it.currentUser?.let(::perfilDe) } }

    override val uid: String? get() = auth.currentUser?.uid

    override suspend fun tokenDeId(): String? = runCatching { auth.currentUser?.getIdToken(false)?.await()?.token }.getOrNull()

    private fun perfilDe(u: FirebaseUser) = Perfil(
        u.uid, u.email, u.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID },
        u.displayName?.trim()?.ifEmpty { null }, u.isEmailVerified,
    )

    suspend fun crear(email: String, clave: String) = intentar {
        val r = auth.createUserWithEmailAndPassword(email, clave).await()
        runCatching { r.user?.sendEmailVerification()?.await() }
    }

    suspend fun entrar(email: String, clave: String) = intentar { auth.signInWithEmailAndPassword(email, clave).await() }

    suspend fun restablecer(email: String) = intentar { auth.sendPasswordResetEmail(email).await() }

    suspend fun entrarConGoogle(actividad: Activity) = intentar { auth.signInWithCredential(credencialDeGoogle(actividad)).await() }

    private suspend fun credencialDeGoogle(actividad: Activity): com.google.firebase.auth.AuthCredential {
        // Lo genera el plugin google-services a partir del cliente web del proyecto.
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (id == 0) throw FallaDeCuenta(R.string.auth_google_failed)
        val pedido = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(context.getString(id)).build())
            .build()
        val credencial = CredentialManager.create(actividad).getCredential(actividad, pedido).credential
        if (credencial !is CustomCredential || credencial.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw FallaDeCuenta(R.string.auth_google_failed)
        }
        return GoogleAuthProvider.getCredential(GoogleIdTokenCredential.createFrom(credencial.data).idToken, null)
    }

    suspend fun cambiarNombre(nombre: String) = intentar {
        val u = auth.currentUser ?: return@intentar
        u.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(nombre.trim()).build()).await()
        _perfil.value = perfilDe(u)
    }

    suspend fun reenviarVerificacion() = intentar { auth.currentUser?.sendEmailVerification()?.await() }

    /** Actualiza «email verificado» y renueva el token para que el servidor lo vea. */
    suspend fun recargar() {
        val u = auth.currentUser ?: return
        runCatching { u.reload().await(); u.getIdToken(true).await() }
        _perfil.value = perfilDe(u)
    }

    suspend fun salir() {
        auth.signOut()
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }

    /** Elimina la cuenta. Firebase exige volver a identificarse antes. */
    suspend fun eliminar(actividad: Activity, clave: String) = intentar {
        val u = auth.currentUser ?: return@intentar
        val credencial = if (perfilDe(u).conGoogle) {
            credencialDeGoogle(actividad)
        } else {
            val email = u.email
            if (email == null || clave.isEmpty()) throw FallaDeCuenta(R.string.auth_need_password)
            EmailAuthProvider.getCredential(email, clave)
        }
        u.reauthenticate(credencial).await()
        u.delete().await()
        salir()
    }

    private suspend fun intentar(trabajo: suspend () -> Unit) {
        try {
            trabajo()
        } catch (e: FallaDeCuenta) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            throw FallaDeCuenta(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw FallaDeCuenta(mensajeDe(e))
        }
    }

    private fun mensajeDe(e: Exception): Int = when {
        e is FirebaseNetworkException -> R.string.auth_no_network
        e is FirebaseTooManyRequestsException -> R.string.auth_too_many
        e is FirebaseAuthException -> when (e.errorCode) {
            "ERROR_INVALID_EMAIL" -> R.string.auth_check_email
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_USER_NOT_FOUND" -> R.string.auth_wrong
            "ERROR_EMAIL_ALREADY_IN_USE" -> R.string.auth_in_use
            "ERROR_WEAK_PASSWORD" -> R.string.auth_weak
            else -> R.string.auth_failed
        }
        e is androidx.credentials.exceptions.GetCredentialException -> R.string.auth_google_failed
        else -> R.string.auth_failed
    }

    companion object {
        /** null si esta compilación no tiene google-services.json. */
        fun crearSiHay(context: Context): CuentaFirebase? =
            if (FirebaseApp.initializeApp(context) == null) null else CuentaFirebase(context.applicationContext)
    }
}
