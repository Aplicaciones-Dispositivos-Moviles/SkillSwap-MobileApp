package com.innovify.skillswap.finaldemonstration.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

// El backend acepta videos de hasta 25 MB. La cámara se limita a 2 minutos en calidad baja para no pasarse.
const val MAX_VIDEO_BYTES = 25L * 1024 * 1024
const val MAX_VIDEO_SECONDS = 120

// Body de POST api/v1/final-demonstrations: la demostración empieza ahora (no se programa).
// modality: "AdvancedProject" (3 días de plazo) | "SupervisedExam" (24 horas de plazo).
data class StartDemonstrationRequest(
    var learningPathId: Int,
    var modality: String
)

// FinalDemonstrationResource del backend.
// status: Scheduled (en curso) | VideoSubmitted | Approved | Rejected | Cancelled | Expired.
// startedAt y dueAt (ISO-8601 UTC) marcan el plazo; instructions es el enunciado fijo de la modalidad.
// score (0 a 100; 70 o más aprueba) y feedback llegan cuando el Verificador revisa el video.
data class FinalDemonstration(
    var id: Int,
    var studentId: Int,
    var learningPathId: Int,
    var skillTag: String,
    var verifierUserId: Int,
    var modality: String,
    var status: String,
    var createdAt: String?,
    var updatedAt: String?,
    var hasVideo: Boolean,
    var videoContentType: String?,
    var videoSubmittedAt: String?,
    var score: Int?,
    var feedback: String?,
    var reviewedAt: String?,
    var startedAt: String? = null,
    var dueAt: String? = null,
    var instructions: String? = null
) {
    // En curso: iniciada y todavía sin revisar (el backend la deja en Scheduled hasta que llega el video)
    fun isInProgress(): Boolean = status in IN_PROGRESS_STATUSES

    // El video se sube (o se reemplaza) hasta que el Verificador lo revisa, y solo mientras no vence el plazo
    fun canUploadVideo(now: Instant = Instant.now()): Boolean {
        if (!isInProgress() && status != "VideoSubmitted") return false
        val due = instantOf(dueAt) ?: return true
        return !now.isAfter(due)
    }

    // Se cancela mientras no se haya enviado un video
    fun canCancel(): Boolean = isInProgress() && !hasVideo

    // Tras un rechazo o un plazo vencido el Estudiante puede iniciar otra
    fun canStartAnother(): Boolean = status == "Rejected" || status == "Expired"

    fun isReviewed(): Boolean = status == "Approved" || status == "Rejected"

    // Tiempo que queda hasta dueAt (nunca negativo); null si el backend no mandó un plazo legible
    fun timeLeft(now: Instant = Instant.now()): Duration? {
        val due = instantOf(dueAt) ?: return null
        val left = Duration.between(now, due)
        return if (left.isNegative) Duration.ZERO else left
    }

    companion object {
        val IN_PROGRESS_STATUSES = setOf("Scheduled", "InProgress")
    }
}

// "2 d 04:05:06" o "04:05:06" cuando queda menos de un día
fun formatCountdown(left: Duration): String {
    val total = if (left.isNegative) 0L else left.seconds
    val days = total / 86_400
    val clock = "%02d:%02d:%02d".format((total % 86_400) / 3600, (total % 3600) / 60, total % 60)
    return if (days > 0) "$days d $clock" else clock
}

// Instante del backend ("2026-09-18T10:00:00Z", con o sin la "Z") o null
internal fun instantOf(iso: String?): Instant? {
    if (iso.isNullOrBlank()) return null
    return try {
        Instant.parse(iso)
    } catch (e: Exception) {
        try {
            LocalDateTime.parse(iso).toInstant(ZoneOffset.UTC)
        } catch (e: Exception) {
            null
        }
    }
}

// The modality, status and verifier labels shown to the Student are in
// finaldemonstration/presentation/DemonstrationLabels.kt.
