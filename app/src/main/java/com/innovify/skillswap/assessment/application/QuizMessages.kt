package com.innovify.skillswap.assessment.application

import com.innovify.skillswap.R
import com.innovify.skillswap.shared.application.Texts
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** R7: "Podrás reintentar el <fecha y hora local>", with the phone's date format and time zone. */
fun quizRetryMessage(texts: Texts, retryAt: Instant, zone: ZoneId = ZoneId.systemDefault()): String =
    texts.get(
        R.string.quiz_retry_at,
        DateTimeFormatter.ofPattern(texts.get(R.string.format_date_time), Locale.US).withZone(zone).format(retryAt)
    )
