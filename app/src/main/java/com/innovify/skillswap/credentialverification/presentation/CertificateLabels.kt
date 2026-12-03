package com.innovify.skillswap.credentialverification.presentation

import com.innovify.skillswap.R
import com.innovify.skillswap.credentialverification.domain.CertificateField
import com.innovify.skillswap.shared.application.Texts
import com.innovify.skillswap.shared.presentation.design.StepStatus

// Labels of the backend certificate enums in the phone's language (the UI never shows the raw value of a
// known one).

/** Certificate status ("Pending" | "Unverified" | "Suspicious" | "Verified" | "Rejected"). */
fun certificateStatusLabel(texts: Texts, status: String?): String = when (status) {
    null -> "—"
    "Pending" -> texts.get(R.string.certificate_status_pending)
    "Unverified" -> texts.get(R.string.certificate_status_unverified)
    "Suspicious" -> texts.get(R.string.certificate_status_suspicious)
    "Verified" -> texts.get(R.string.certificate_status_verified)
    "Rejected" -> texts.get(R.string.certificate_status_rejected)
    else -> status
}

/** Document risk level ("LowRisk" | "Review" | "HighRisk"). */
fun riskLevelLabel(texts: Texts, riskLevel: String?): String = when (riskLevel) {
    null -> "—"
    "LowRisk" -> texts.get(R.string.certificate_risk_low)
    "Review" -> texts.get(R.string.certificate_risk_review)
    "HighRisk" -> texts.get(R.string.certificate_risk_high)
    else -> riskLevel
}

/** Message under a certificate field that blocks the send. */
fun certificateFieldMessage(texts: Texts, field: CertificateField): String = when (field) {
    CertificateField.Institution -> texts.get(R.string.certificate_field_institution_missing)
    CertificateField.Course -> texts.get(R.string.certificate_field_course_missing)
    CertificateField.IssueDate -> texts.get(R.string.certificate_field_date_missing)
}

/**
 * What the certificate screen knows so far.
 * [uploadFailed]: the send finished online without registering the certificate (offline sends stay pending).
 * [coversNode]: null until the link to the node was tried; false when it does not cover the node.
 */
data class CertificateProgress(
    val reading: Boolean,
    val extracted: Boolean,
    val sending: Boolean,
    val uploaded: Boolean,
    val uploadFailed: Boolean,
    val coversNode: Boolean?,
    val riskLevel: String?
)

/**
 * Status of the four checklist steps of the certificate screen (Figma 09):
 * data extracted, no duplicates (registered), compared with the node, document risk analysis.
 */
fun certificateSteps(p: CertificateProgress): List<StepStatus> {
    val extracted = when {
        p.reading -> StepStatus.Active
        p.extracted -> StepStatus.Done
        else -> StepStatus.Pending
    }
    val registered = when {
        p.uploaded -> StepStatus.Done
        p.uploadFailed -> StepStatus.Failed
        p.sending -> StepStatus.Active
        else -> StepStatus.Pending
    }
    val node = when {
        p.coversNode == true -> StepStatus.Done
        p.coversNode == false -> StepStatus.Failed
        p.sending && p.uploaded -> StepStatus.Active
        else -> StepStatus.Pending
    }
    val risk = when {
        !p.uploaded || p.riskLevel == null -> StepStatus.Pending
        p.riskLevel == "HighRisk" -> StepStatus.Failed
        else -> StepStatus.Done
    }
    return listOf(extracted, registered, node, risk)
}
