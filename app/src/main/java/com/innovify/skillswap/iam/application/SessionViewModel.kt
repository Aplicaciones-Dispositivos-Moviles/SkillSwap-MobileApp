package com.innovify.skillswap.iam.application

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.viewModelScope
import com.google.firebase.messaging.FirebaseMessaging
import com.google.gson.Gson
import com.innovify.skillswap.R
import com.innovify.skillswap.assessment.application.VerificationCaseViewModel
import com.innovify.skillswap.finaldemonstration.application.FinalDemonstrationViewModel
import com.innovify.skillswap.iam.domain.AuthUser
import com.innovify.skillswap.iam.domain.DeviceTokenRequest
import com.innovify.skillswap.iam.domain.SignInRequest
import com.innovify.skillswap.iam.domain.SignUpRequest
import com.innovify.skillswap.iam.domain.UserResource
import com.innovify.skillswap.iam.infrastructure.BiometricVault
import com.innovify.skillswap.iam.infrastructure.iamApi
import com.innovify.skillswap.shared.application.SessionAwareViewModel
import com.innovify.skillswap.shared.application.SessionStore
import com.innovify.skillswap.shared.infrastructure.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// iam: sign-up, sign-in and sign-out, biometric access and push notifications. A tapped notification selects
// the case or the demonstration to open, so it receives those two ViewModels.
class SessionViewModel(
    session: SessionStore,
    private val verificationCases: VerificationCaseViewModel,
    private val demonstrations: FinalDemonstrationViewModel
) : SessionAwareViewModel(session) {

    // ------------------------------------------------------------------ SESIÓN
    val user: AuthUser? get() = session.user

    // Se llama al abrir la app (MainActivity): recupera el usuario y el token guardados, si hay.
    fun restoreSession(context: Context) {
        if (session.user != null) return // la app ya estaba abierta (por ejemplo, tras girar la pantalla)
        val raw = session.prefs(context).getString("user", null) ?: return
        try {
            val saved = Gson().fromJson(raw, AuthUser::class.java)
            if (saved != null && saved.token.isNotEmpty()) {
                session.user = saved
                RetrofitClient.token = saved.token
            }
        } catch (e: Exception) {
            session.prefs(context).edit().remove("user").apply()
        }
    }

    // ------------------------------------------------------------------ PERFIL
    // GET api/v1/users/me: real name, description and interests for the home greeting and the profile.
    var profile: UserResource? by mutableStateOf(null)

    init {
        session.onSignOut { profile = null }
    }

    // Name to greet and show: the registered real name, else the one remembered on this phone, else the username.
    fun displayName(context: Context): String {
        val current = session.user ?: return ""
        return profile?.fullName?.trim()?.ifBlank { null }
            ?: session.prefs(context).getString(fullNameKey(current.id), null)
            ?: current.username
    }

    // true when the profile arrived. The real name is remembered per account so the greeting works offline.
    suspend fun loadProfile(context: Context): Boolean {
        val current = session.user ?: return false
        if (!connectivity.isOnline) return false
        return try {
            val response = iamApi.getCurrentUser()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                profile = body
                val name = body.fullName?.trim()?.ifBlank { null }
                session.prefs(context).edit().apply {
                    if (name != null) putString(fullNameKey(current.id), name) else remove(fullNameKey(current.id))
                }.apply()
                true
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun fullNameKey(userId: Int) = "full_name_$userId"

    // Cierra la sesión: borra lo guardado y limpia lo que se ve en pantalla (ver SessionStore.signOut).
    fun signOut(context: Context) {
        session.signOut(context)
    }

    // suspend: la VISTA lo llama dentro de viewModelScope.launch(Dispatchers.IO).
    // Devuelve true si el login fue correcto.
    // Usuario recién registrado: el Login lo muestra ya escrito al volver del registro
    var registeredUsername: String by mutableStateOf("")

    // Registro de un Estudiante nuevo. No inicia sesión: primero debe verificar su correo.
    suspend fun signUp(username: String, email: String, password: String): Boolean {
        return try {
            val response = iamApi.signUp(SignUpRequest(username, email, password))
            if (response.isSuccessful) {
                registeredUsername = username
                true
            } else {
                errorMessage = when (response.code()) {
                    400 -> messageFrom(response, text(R.string.register_error_invalid_data))
                    409 -> messageFrom(response, text(R.string.register_error_taken))
                    else -> text(R.string.register_error_code, response.code())
                }
                false
            }
        } catch (e: Exception) {
            errorMessage = text(R.string.error_server_unreachable)
            false
        }
    }

    suspend fun signIn(username: String, password: String, context: Context): Boolean {
        credentialsRejected = false
        return try {
            val response = iamApi.signIn(SignInRequest(username, password))
            val body = response.body()
            if (response.isSuccessful && body != null) {
                session.user = body
                RetrofitClient.token = body.token
                session.prefs(context).edit().putString("user", Gson().toJson(body)).apply()
                true
            } else {
                errorMessage = when (response.code()) {
                    401 -> {
                        credentialsRejected = true
                        text(R.string.login_error_credentials)
                    }
                    403 -> text(R.string.login_error_unverified)
                    else -> text(R.string.login_error_code, response.code())
                }
                false
            }
        } catch (e: Exception) {
            errorMessage = text(R.string.error_server_unreachable)
            false
        }
    }

    // ------------------------------------------------------ ACCESO BIOMÉTRICO (US03)
    // true si el último signIn fue rechazado por usuario o contraseña (401)
    var credentialsRejected = false

    // true si este usuario tiene el acceso con huella o rostro activado en este teléfono
    var biometricEnabled: Boolean by mutableStateOf(false)

    fun refreshBiometric(context: Context) {
        biometricEnabled = BiometricVault.isEnabled(context, session.user?.username)
    }

    // Comprueba la contraseña del usuario con sesión iniciada, sin cambiar la sesión (al activar la biometría).
    suspend fun checkPassword(password: String): Boolean {
        val username = session.user?.username ?: return false
        return try {
            val response = iamApi.signIn(SignInRequest(username, password))
            if (!response.isSuccessful) {
                errorMessage = if (response.code() == 401) text(R.string.profile_error_wrong_password)
                else text(R.string.profile_error_check_password, response.code())
            }
            response.isSuccessful
        } catch (e: Exception) {
            errorMessage = text(R.string.error_server_unreachable)
            false
        }
    }

    // ------------------------------------------------------ NOTIFICACIONES PUSH
    // Ruta a la que hay que ir porque el Estudiante tocó una notificación (NavSkillSwap la consume y la limpia)
    var pendingRoute: String? by mutableStateOf(null)

    // El permiso se pide una sola vez; si lo niegan, la app sigue funcionando sin avisos.
    fun shouldAskNotificationPermission(context: Context): Boolean =
        !session.prefs(context).getBoolean("notification_permission_asked", false)

    fun markNotificationPermissionAsked(context: Context) {
        session.prefs(context).edit().putBoolean("notification_permission_asked", true).apply()
    }

    // Con el permiso concedido envía el token de este teléfono al backend; sin permiso, lo borra.
    // Se llama tras iniciar sesión, al reabrir la app y al recuperar internet (el PUT se puede repetir).
    fun syncDeviceToken(context: Context) {
        if (session.user == null || !connectivity.isOnline) return
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            session.forgetDeviceToken()
            return
        }
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    iamApi.registerDeviceToken(DeviceTokenRequest(token))
                } catch (e: Exception) {
                    // sin red: se reintenta cuando vuelva internet
                }
            }
        }
    }

    // data.type de la notificación tocada -> pantalla que se abre
    fun openFromNotification(type: String, caseId: Int?, demonstrationId: Int? = null) {
        pendingRoute = when (type) {
            "MiniProjectEscalatedByAi", "VerificationCaseResolved" ->
                if (caseId != null) {
                    verificationCases.selectedCaseId = caseId
                    "CaseStatus"
                } else "Path"
            "MiniProjectApprovedByAi" -> "Path"
            // R4: a Verifier (or a senior) decided on a certificate
            "CertificateVerificationResolved" -> "Certificates"
            "FinalDemonstrationApproved", "FinalDemonstrationRejected" -> {
                demonstrations.selectedDemonstrationId = demonstrationId
                "Demonstration"
            }
            else -> null
        }
    }
}
