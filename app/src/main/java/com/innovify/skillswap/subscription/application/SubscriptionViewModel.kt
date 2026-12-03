package com.innovify.skillswap.subscription.application

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.innovify.skillswap.R
import com.innovify.skillswap.shared.application.SessionAwareViewModel
import com.innovify.skillswap.shared.application.SessionStore
import com.innovify.skillswap.subscription.domain.ReviewDeadlinePolicy
import com.innovify.skillswap.subscription.domain.StudentPlan
import com.innovify.skillswap.subscription.domain.withReviewDeadline
import com.innovify.skillswap.subscription.infrastructure.subscriptionApi

// subscription: the Student's plan, its limits and the Premium subscription (US05).
class SubscriptionViewModel(session: SessionStore) : SessionAwareViewModel(session) {

    // ------------------------------------------------------------- MI PLAN (US05)
    var plan: StudentPlan? by mutableStateOf(null)

    // Mensaje del 409 PlanLimitReached al declarar una meta (null si no ocurrió)
    var planLimitMessage: String? by mutableStateOf(null)

    init {
        session.onSignOut {
            plan = null
            planLimitMessage = null
        }
    }

    // Lee el plan y sus límites. true si llegaron; si no, errorMessage dice por qué.
    suspend fun loadPlan(): Boolean {
        val userId = session.user?.id
        if (userId == null) {
            errorMessage = text(R.string.plan_error_signed_out)
            return false
        }
        if (!connectivity.isOnline) {
            errorMessage = text(R.string.plan_error_offline)
            return false
        }
        return try {
            val response = subscriptionApi.getPlan(userId)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                plan = body.withReviewDeadline(loadReviewDeadlinePolicies())
                true
            } else {
                errorMessage = when (response.code()) {
                    403 -> text(R.string.plan_error_not_yours)
                    else -> messageFrom(response, text(R.string.plan_error_load_code, response.code()))
                }
                false
            }
        } catch (e: Exception) {
            errorMessage = text(R.string.error_server_unreachable)
            false
        }
    }

    // US39: el plazo que definió el senior. null si no se pudo leer (se queda el plazo propio del plan).
    private suspend fun loadReviewDeadlinePolicies(): List<ReviewDeadlinePolicy>? = try {
        val response = subscriptionApi.getReviewDeadlinePolicies()
        if (response.isSuccessful) response.body() else null
    } catch (e: Exception) {
        null
    }

    // Activa Premium (cobro simulado en el servidor) y vuelve a leer el plan. true si quedó activo.
    suspend fun subscribe(): Boolean {
        if (!connectivity.isOnline) {
            errorMessage = text(R.string.plan_error_subscribe_offline)
            return false
        }
        return try {
            val response = subscriptionApi.subscribe()
            if (response.isSuccessful) {
                loadPlan()
                true
            } else {
                errorMessage = when (response.code()) {
                    400 -> text(R.string.plan_error_invalid_product)
                    422 -> text(R.string.plan_error_no_purchase)
                    503 -> text(R.string.plan_error_payments_down)
                    else -> messageFrom(response, text(R.string.plan_error_subscribe_code, response.code()))
                }
                false
            }
        } catch (e: Exception) {
            errorMessage = text(R.string.error_server_unreachable)
            false
        }
    }

    // Cancela la renovación: el plan sigue hasta el fin del periodo pagado. true si se canceló.
    suspend fun cancelSubscription(): Boolean {
        val subscription = plan?.subscription
        if (subscription == null) {
            errorMessage = text(R.string.plan_error_no_subscription)
            return false
        }
        if (!connectivity.isOnline) {
            errorMessage = text(R.string.plan_error_cancel_offline)
            return false
        }
        return try {
            val response = subscriptionApi.cancelSubscription(subscription.id)
            if (response.isSuccessful) {
                loadPlan()
                true
            } else {
                errorMessage = when (response.code()) {
                    403 -> text(R.string.plan_error_subscription_not_yours)
                    404 -> text(R.string.plan_error_subscription_not_found)
                    409 -> text(R.string.plan_error_subscription_expired)
                    503 -> text(R.string.plan_error_payments_down_cancel)
                    else -> messageFrom(response, text(R.string.plan_error_cancel_code, response.code()))
                }
                false
            }
        } catch (e: Exception) {
            errorMessage = text(R.string.error_server_unreachable)
            false
        }
    }
}
