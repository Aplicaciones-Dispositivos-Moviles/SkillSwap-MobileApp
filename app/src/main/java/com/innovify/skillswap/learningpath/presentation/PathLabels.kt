package com.innovify.skillswap.learningpath.presentation

import com.innovify.skillswap.R
import com.innovify.skillswap.shared.application.Texts

/** Status of a learning path in the phone's language (unknown statuses are shown as they come). */
fun pathStatusLabel(texts: Texts, status: String): String = when (status) {
    "Active" -> texts.get(R.string.path_status_active)
    "Paused" -> texts.get(R.string.path_status_paused)
    "Completed" -> texts.get(R.string.path_status_completed)
    else -> status
}
