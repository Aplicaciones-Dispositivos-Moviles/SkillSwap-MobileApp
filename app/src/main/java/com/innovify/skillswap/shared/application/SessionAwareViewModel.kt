package com.innovify.skillswap.shared.application

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import com.google.gson.Gson
import com.innovify.skillswap.shared.domain.ApiError
import com.innovify.skillswap.shared.infrastructure.connectivity.ConnectivityObserver
import com.innovify.skillswap.shared.infrastructure.db.SkillSwapDbHelper
import retrofit2.Response

// Base of the per-context ViewModels. The error message, the connection state and the database live in the
// shared SessionStore, so a screen reads the same errorMessage whichever ViewModel made the failing call.
abstract class SessionAwareViewModel(protected val session: SessionStore) : ViewModel() {

    val connectivity: ConnectivityObserver get() = session.connectivity

    val showingCache: Boolean get() = session.showingCache

    var errorMessage: String
        get() = session.errorMessage
        set(value) {
            session.errorMessage = value
        }

    protected fun db(context: Context): SkillSwapDbHelper = session.db(context)

    // Message in the phone's language (res/values or res/values-b+es+419).
    protected fun text(@StringRes id: Int, vararg args: Any): String = session.texts.get(id, *args)

    protected val texts: Texts get() = session.texts

    // Texto del error del backend (ProblemDetail.detail) o uno por defecto.
    protected fun messageFrom(response: Response<*>, fallback: String): String {
        return try {
            messageFromBody(response.errorBody()?.string(), fallback)
        } catch (e: Exception) {
            fallback
        }
    }

    // Same, for an error body already read (it can only be read once).
    protected fun messageFromBody(raw: String?, fallback: String): String {
        return try {
            val error = Gson().fromJson(raw, ApiError::class.java)
            error?.detail ?: error?.title ?: fallback
        } catch (e: Exception) {
            fallback
        }
    }
}
