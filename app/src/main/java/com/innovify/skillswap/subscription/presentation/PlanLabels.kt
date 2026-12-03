package com.innovify.skillswap.subscription.presentation

import com.innovify.skillswap.R
import com.innovify.skillswap.shared.application.Texts
import com.innovify.skillswap.subscription.domain.PlanLimits
import com.innovify.skillswap.subscription.domain.ReviewDeadline

/** "3" or "No limit" / "Sin límite". */
fun totalRoutesLabel(texts: Texts, limits: PlanLimits): String =
    limits.maxTotalRoutes?.toString() ?: texts.get(R.string.plan_no_limit)

/** "24 hours" / "5 business days" in the phone's language (singular for one). */
fun reviewDeadlineLabel(texts: Texts, deadline: ReviewDeadline): String = when (deadline.unit) {
    "Hours" -> texts.plural(R.plurals.plan_deadline_hours, deadline.amount, deadline.amount)
    "BusinessDays" -> texts.plural(R.plurals.plan_deadline_business_days, deadline.amount, deadline.amount)
    else -> "${deadline.amount} ${deadline.unit}"
}
