package com.innovify.skillswap.shared.presentation.design

import com.innovify.skillswap.R
import com.innovify.skillswap.shared.application.Texts
import com.innovify.skillswap.subscription.domain.StudentPlan
import com.innovify.skillswap.subscription.domain.isCancelled
import com.innovify.skillswap.subscription.domain.isPremium
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

// Month abbreviations of the string resources ("Aug 14, 2026" in en-US, "14 ago 2026" in es-419), as in the
// Figma mock-ups. Read from the resources instead of DateTimeFormatter so the text does not depend on the
// phone's ICU data.
private val MONTHS = listOf(
    R.string.month_short_1, R.string.month_short_2, R.string.month_short_3, R.string.month_short_4,
    R.string.month_short_5, R.string.month_short_6, R.string.month_short_7, R.string.month_short_8,
    R.string.month_short_9, R.string.month_short_10, R.string.month_short_11, R.string.month_short_12
)

/** "Aug 14" / "Aug 14, 2026" (en-US) or "14 ago" / "14 ago 2026" (es-419). */
fun shortDate(texts: Texts, date: LocalDate, withYear: Boolean = false): String {
    val month = texts.get(MONTHS[date.monthValue - 1])
    return if (withYear) texts.get(R.string.format_short_date_year, date.dayOfMonth, month, date.year)
    else texts.get(R.string.format_short_date, date.dayOfMonth, month)
}

/** Epoch milliseconds (local quiz attempts) in the phone's zone. */
fun shortDate(texts: Texts, epochMillis: Long, withYear: Boolean = false, zone: ZoneId = ZoneId.systemDefault()): String =
    shortDate(texts, Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate(), withYear)

/**
 * Backend date: a plain date ("2026-08-14", issue dates) or a UTC instant ("2026-08-14T10:00:00Z", with or
 * without the "Z"). Null when it is missing or cannot be read.
 */
fun shortDate(texts: Texts, iso: String?, withYear: Boolean = false, zone: ZoneId = ZoneId.systemDefault()): String? {
    val date = localDateOf(iso, zone) ?: return null
    return shortDate(texts, date, withYear)
}

/** Epoch milliseconds of a backend date or instant, or null (used to sort mixed histories). */
fun epochMillisOf(iso: String?): Long? {
    if (iso.isNullOrBlank()) return null
    return try {
        Instant.parse(iso).toEpochMilli()
    } catch (e: Exception) {
        try {
            LocalDateTime.parse(iso).toInstant(ZoneOffset.UTC).toEpochMilli()
        } catch (e: Exception) {
            try {
                LocalDate.parse(iso).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
            } catch (e: Exception) {
                null
            }
        }
    }
}

private fun localDateOf(iso: String?, zone: ZoneId): LocalDate? {
    if (iso.isNullOrBlank()) return null
    if (iso.length == 10) {
        return try {
            LocalDate.parse(iso)
        } catch (e: Exception) {
            null
        }
    }
    val millis = epochMillisOf(iso) ?: return null
    return Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
}

/**
 * One-line summary of the plan for the home header and the profile ("Monthly plan active · renews Oct 28").
 * Null while the plan has not been loaded.
 */
fun planSummary(texts: Texts, plan: StudentPlan?, zone: ZoneId = ZoneId.systemDefault()): String? {
    if (plan == null) return null
    if (!plan.isPremium()) return texts.get(R.string.plan_summary_free)
    val subscription = plan.subscription ?: return texts.get(R.string.plan_summary_active)
    val end = shortDate(texts, subscription.currentPeriodEnd, zone = zone)
    return when {
        subscription.isCancelled() && end != null -> texts.get(R.string.plan_summary_cancelled_until, end)
        subscription.isCancelled() -> texts.get(R.string.plan_summary_cancelled)
        end != null -> texts.get(R.string.plan_summary_active_until, end)
        else -> texts.get(R.string.plan_summary_active)
    }
}
