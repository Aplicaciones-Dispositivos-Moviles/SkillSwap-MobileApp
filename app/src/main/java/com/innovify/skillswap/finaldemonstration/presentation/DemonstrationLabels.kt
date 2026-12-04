package com.innovify.skillswap.finaldemonstration.presentation

import com.innovify.skillswap.R
import com.innovify.skillswap.shared.application.Texts

/** "AdvancedProject" | "SupervisedExam" in the phone's language. */
fun modalityLabel(texts: Texts, modality: String): String = when (modality) {
    "AdvancedProject" -> texts.get(R.string.demo_modality_project)
    "SupervisedExam" -> texts.get(R.string.demo_modality_exam)
    else -> modality
}

/** What the Student is told before pressing "Start": how long the chosen modality gives them. */
fun startNotice(texts: Texts, modality: String): String =
    texts.get(if (modality == "SupervisedExam") R.string.demo_notice_exam else R.string.demo_notice_project)

/** Status of the final demonstration (Scheduled | VideoSubmitted | Approved | Rejected | Cancelled | Expired). */
fun demonstrationStatusLabel(texts: Texts, status: String): String = when (status) {
    "Scheduled", "InProgress" -> texts.get(R.string.demo_status_in_progress)
    "VideoSubmitted" -> texts.get(R.string.demo_status_in_review)
    "Approved" -> texts.get(R.string.demo_status_approved)
    "Rejected" -> texts.get(R.string.demo_status_rejected)
    "Cancelled" -> texts.get(R.string.demo_status_cancelled)
    "Expired" -> texts.get(R.string.demo_status_expired)
    else -> status
}

/** Who reviews the demonstration: the Verifier's public username, never the internal id. */
fun verifierLabel(texts: Texts, username: String?): String =
    username?.takeIf { it.isNotBlank() }?.let { "@$it" } ?: texts.get(R.string.demo_verifier_assigned)
