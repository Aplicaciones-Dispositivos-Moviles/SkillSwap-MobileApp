package com.innovify.skillswap.assessment.domain

import com.innovify.skillswap.assessment.domain.AssessmentAttempt
import com.innovify.skillswap.assessment.domain.FailedQuestion
import com.innovify.skillswap.assessment.domain.MiniProject

// VerificationCaseResource: un caso de verificación. caseType = "Quiz" | "MiniProject" | "Certificate".
// attemptId solo viene en casos de quiz; submissionId solo en casos de miniproyecto.
// status = "Pending" | "Assigned" | "Resolved"; decision = "Approved" | "Rejected" (null hasta resolverse).
data class VerificationCase(
    var id: Int,
    var attemptId: Int?,
    var submissionId: Int?,
    var studentId: Int,
    var verifierUserId: Int?,
    var pathNodeId: Int,
    var skillTag: String,
    var caseType: String,
    var status: String,
    var decision: String?,
    var rubricNotes: String?,
    var evidenceUrl: String?,
    var appealCount: Int,
    var openedAt: String?,
    var reviewDueAt: String?,
    var assignedAt: String?,
    var resolvedAt: String?,
    // R3: the Student already reported the decision (the backend remembers it, so it survives an app restart)
    var reported: Boolean = false,
    // R4: the certificate under review in a Certificate case; null for the other cases
    var certificateId: Int? = null
) {
    // El Estudiante solo puede apelar un caso rechazado, y una sola vez (el backend responde 409 si no).
    // Un caso de certificado (R4) no se apela: su rechazo ya rechazó el certificado.
    fun canAppeal(): Boolean {
        return status == "Resolved" && decision == "Rejected" && appealCount < MAX_APPEALS && caseType != "Certificate"
    }

    // US26: extra evidence goes on an open quiz or mini-project case. A Certificate case (R4) uses the certificate
    // file as its evidence, so the backend refuses a link with 409 CaseEvidenceNotAccepted.
    fun acceptsEvidence(): Boolean {
        return status != "Resolved" && caseType != "Certificate"
    }

    companion object {
        const val MAX_APPEALS = 1
    }
}

// VerificationCaseDetailResource: el caso con su intento y las preguntas falladas.
// En un caso de miniproyecto attempt es null y failedQuestions viene vacío (la evidencia es evidenceUrl).
data class VerificationCaseDetail(
    var verificationCase: VerificationCase,
    var attempt: AssessmentAttempt?,
    var failedQuestions: List<FailedQuestion>?
)
