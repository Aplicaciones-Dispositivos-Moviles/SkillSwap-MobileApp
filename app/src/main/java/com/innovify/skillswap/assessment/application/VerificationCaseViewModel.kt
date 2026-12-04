package com.innovify.skillswap.assessment.application

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.innovify.skillswap.R
import com.innovify.skillswap.assessment.domain.AttachEvidenceRequest
import com.innovify.skillswap.assessment.domain.ReportVerificationCaseRequest
import com.innovify.skillswap.assessment.domain.reportFailureOf
import com.innovify.skillswap.assessment.domain.ReportFailure
import com.innovify.skillswap.assessment.domain.StudentReevaluation
import com.innovify.skillswap.assessment.domain.VerificationCaseDetail
import com.innovify.skillswap.assessment.infrastructure.assessmentApi
import com.innovify.skillswap.shared.application.SessionAwareViewModel
import com.innovify.skillswap.shared.application.SessionStore

// assessment: the human verification case (status, evidence, appeal). A Student is enabled as a Verifier only by
// passing the final demonstration of a completed path (the backend does it), never from this app.
class VerificationCaseViewModel(session: SessionStore) : SessionAwareViewModel(session) {

    // ------------------------------------------------- CASO DE VERIFICACIÓN (WF-08)
    // Caso que se está viendo y su detalle (null mientras no se haya cargado)
    var selectedCaseId: Int? by mutableStateOf(null)
    var caseDetail: VerificationCaseDetail? by mutableStateOf(null)

    // Estado, decisión, notas del Verificador y, en un quiz, las preguntas falladas. true si lo leyó.
    suspend fun loadCase(caseId: Int): Boolean {
        if (!connectivity.isOnline) {
            errorMessage = text(R.string.case_error_offline)
            return false
        }
        return try {
            val response = assessmentApi.getVerificationCase(caseId)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                caseDetail = body
                true
            } else {
                errorMessage = when (response.code()) {
                    403 -> text(R.string.case_error_not_yours)
                    404 -> text(R.string.case_error_not_found)
                    else -> messageFrom(response, text(R.string.case_error_load_code, response.code()))
                }
                false
            }
        } catch (e: Exception) {
            errorMessage = text(R.string.error_server_unreachable)
            false
        }
    }

    // US26: adjunta (o reemplaza) el enlace de evidencia de un caso abierto. true si se guardó.
    suspend fun attachEvidence(caseId: Int, url: String): Boolean {
        if (!connectivity.isOnline) {
            errorMessage = text(R.string.case_error_evidence_offline)
            return false
        }
        return try {
            val response = assessmentApi.attachEvidence(caseId, AttachEvidenceRequest(url.trim()))
            val body = response.body()
            if (response.isSuccessful) {
                if (body != null) caseDetail = caseDetail?.copy(verificationCase = body)
                true
            } else {
                errorMessage = when (response.code()) {
                    400 -> text(R.string.case_error_evidence_url)
                    403 -> text(R.string.case_error_not_yours)
                    404 -> text(R.string.case_error_not_found)
                    409 -> text(R.string.case_error_evidence_resolved)
                    else -> messageFrom(response, text(R.string.case_error_evidence_code, response.code()))
                }
                false
            }
        } catch (e: Exception) {
            errorMessage = text(R.string.error_server_unreachable)
            false
        }
    }

    // Apela un caso rechazado (una sola vez). El backend lo reabre con otro Verificador. true si se envió.
    suspend fun appealCase(caseId: Int): Boolean {
        if (!connectivity.isOnline) {
            errorMessage = text(R.string.case_error_appeal_offline)
            return false
        }
        return try {
            val response = assessmentApi.appealVerificationCase(caseId)
            val body = response.body()
            if (response.isSuccessful) {
                if (body != null) caseDetail = caseDetail?.copy(verificationCase = body)
                true
            } else {
                errorMessage = when (response.code()) {
                    403 -> text(R.string.case_error_not_yours)
                    404 -> text(R.string.case_error_not_found)
                    else -> messageFrom(response, text(R.string.case_error_appeal_code, response.code()))
                }
                false
            }
        } catch (e: Exception) {
            errorMessage = text(R.string.error_server_unreachable)
            false
        }
    }

    // ------------------------------------------------- REPORTE DE UNA DECISIÓN (R3)
    // Casos que el Estudiante ya reportó en esta sesión (o que el backend dijo que no se pueden reportar)
    var reportedCaseIds: Set<Int> by mutableStateOf(emptySet())

    // Reporta la decisión de un caso resuelto con su motivo. true si el backend abrió la disputa.
    suspend fun reportDecision(caseId: Int, reason: String): Boolean {
        if (!connectivity.isOnline) {
            errorMessage = text(R.string.case_report_offline)
            return false
        }
        return try {
            val response = assessmentApi.reportVerificationCase(caseId, ReportVerificationCaseRequest.of(reason))
            if (response.isSuccessful) {
                reportedCaseIds = reportedCaseIds + caseId
                true
            } else {
                val failure = reportFailureOf(response.code())
                if (failure.hidesAction) reportedCaseIds = reportedCaseIds + caseId
                val ours = reportFailureMessage(texts, failure, response.code())
                // 403: the app's own wording; otherwise the backend explains it (e.g. "already reported")
                errorMessage = if (failure == ReportFailure.NotYours) ours else messageFrom(response, ours)
                false
            }
        } catch (e: Exception) {
            errorMessage = text(R.string.error_server_unreachable)
            false
        }
    }

    // ------------------------------------------------- REEVALUACIONES
    // Reevaluaciones que un Verificador senior ordenó sobre resultados del Estudiante (explican por qué un nodo
    // volvió a "Disponible"). Vacía sin internet o si el backend falla: el aviso simplemente no se muestra.
    var reevaluations: List<StudentReevaluation> by mutableStateOf(emptyList())

    // Silencioso a propósito: no toca errorMessage ni muestra toasts (el endpoint puede no existir aún).
    suspend fun loadReevaluations() {
        if (!connectivity.isOnline) {
            reevaluations = emptyList()
            return
        }
        reevaluations = try {
            val response = assessmentApi.getMyReevaluations()
            val body = response.body()
            if (response.isSuccessful && body != null) body.filterNotNull() else emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
