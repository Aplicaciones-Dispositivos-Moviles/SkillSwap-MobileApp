package com.innovify.skillswap

import com.google.gson.Gson
import com.innovify.skillswap.subscription.domain.PlanLimits
import com.innovify.skillswap.subscription.domain.ReviewDeadline
import com.innovify.skillswap.subscription.domain.ReviewDeadlinePolicy
import com.innovify.skillswap.subscription.domain.withReviewDeadline
import com.innovify.skillswap.subscription.domain.StudentPlan
import com.innovify.skillswap.subscription.domain.canCancel
import com.innovify.skillswap.iam.domain.cleanInterest
import com.innovify.skillswap.iam.domain.interestError
import com.innovify.skillswap.subscription.domain.isCancelled
import com.innovify.skillswap.assessment.domain.isHttpUrl
import com.innovify.skillswap.subscription.domain.isPremium
import com.innovify.skillswap.iam.domain.InterestProblem
import com.innovify.skillswap.subscription.presentation.reviewDeadlineLabel
import com.innovify.skillswap.subscription.presentation.totalRoutesLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanAndProfileTest {

    private val en = ResourceTexts.english
    private val es = ResourceTexts.spanish

    private fun ReviewDeadline.label(): String = reviewDeadlineLabel(es, this)

    private fun PlanLimits.totalRoutesLabel(): String = totalRoutesLabel(es, this)

    @Test
    fun free_plan_parses_from_backend_json() {
        val raw = """{"plan":"Free","limits":{"maxActiveRoutes":1,"maxTotalRoutes":3,"monthlyEscalations":1,
            "reviewDeadline":{"amount":5,"unit":"BusinessDays"}},"subscription":null}"""
        val plan = Gson().fromJson(raw, StudentPlan::class.java)
        assertFalse(plan.isPremium())
        assertNull(plan.subscription)
        assertEquals("3", plan.limits.totalRoutesLabel())
        assertEquals("5 días hábiles", plan.limits.reviewDeadline?.label())
        assertEquals("5 business days", reviewDeadlineLabel(en, plan.limits.reviewDeadline!!))
    }

    @Test
    fun premium_plan_with_cancelled_subscription_keeps_period() {
        val raw = """{"plan":"Premium","limits":{"maxActiveRoutes":3,"maxTotalRoutes":null,"monthlyEscalations":5,
            "reviewDeadline":{"amount":24,"unit":"Hours"}},"subscription":{"id":8,"studentId":5,
            "planName":"Premium","productId":"skillswap_premium_monthly","price":9.99,"currency":"USD",
            "status":"Cancelled","currentPeriodEnd":"2026-11-26T10:00:00Z","cancelledAt":"2026-10-27T10:00:00Z"}}"""
        val plan = Gson().fromJson(raw, StudentPlan::class.java)
        assertTrue(plan.isPremium())
        assertEquals("Sin límite", plan.limits.totalRoutesLabel())
        assertEquals("24 horas", plan.limits.reviewDeadline?.label())
        assertTrue(plan.subscription!!.isCancelled())
        assertFalse(plan.subscription!!.canCancel())
    }

    @Test
    fun review_deadline_uses_singular_for_one() {
        assertEquals("1 hora", ReviewDeadline(1, "Hours").label())
        assertEquals("1 día hábil", ReviewDeadline(1, "BusinessDays").label())
        assertEquals("Sin límite", PlanLimits(1, null, 1, null).totalRoutesLabel())
        assertEquals("1 hour", reviewDeadlineLabel(en, ReviewDeadline(1, "Hours")))
        assertEquals("24 hours", reviewDeadlineLabel(en, ReviewDeadline(24, "Hours")))
        assertEquals("No limit", totalRoutesLabel(en, PlanLimits(1, null, 1, null)))
    }

    @Test
    fun interests_are_cleaned_and_validated() {
        assertEquals("machine learning", cleanInterest("  machine   learning "))
        assertEquals(InterestProblem.Blank, interestError(emptyList(), "   "))
        assertEquals(InterestProblem.Duplicated, interestError(listOf("Kotlin"), " kotlin "))
        assertEquals(InterestProblem.TooLong, interestError(emptyList(), "a".repeat(61)))
        assertNull(interestError(emptyList(), "a".repeat(60)))
        assertEquals(InterestProblem.TooMany, interestError(List(10) { "tema$it" }, "otro"))
        assertNull(interestError(List(9) { "tema$it" }, "otro"))
    }

    @Test
    fun evidence_link_must_be_http_or_https() {
        assertTrue(isHttpUrl("https://github.com/usuario/proyecto"))
        assertTrue(isHttpUrl("  HTTP://portafolio.dev "))
        assertFalse(isHttpUrl("github.com/usuario/proyecto"))
        assertFalse(isHttpUrl("ftp://servidor/archivo"))
        assertFalse(isHttpUrl("https://con espacios.com"))
        assertFalse(isHttpUrl("https://"))
    }

    @Test
    fun review_deadline_follows_the_senior_policy_of_the_plan() {
        val raw = """[{"plan":"Premium","amount":24,"unit":"Hours","definedBySenior":true,"updatedByUserId":5,
            "updatedAt":"2026-12-02T10:00:00Z"},{"plan":"Free","amount":3,"unit":"BusinessDays",
            "definedBySenior":true,"updatedByUserId":5,"updatedAt":"2026-12-02T10:00:00Z"}]"""
        val policies = Gson().fromJson(raw, Array<ReviewDeadlinePolicy>::class.java).toList()
        val free = StudentPlan("Free", PlanLimits(1, 3, 3, ReviewDeadline(5, "BusinessDays")), null)
        assertEquals("3 días hábiles", free.withReviewDeadline(policies).limits.reviewDeadline?.label())
        // Without policies (the request failed) the plan keeps its own deadline
        assertEquals("5 días hábiles", free.withReviewDeadline(null).limits.reviewDeadline?.label())
        assertEquals("5 días hábiles", free.withReviewDeadline(emptyList()).limits.reviewDeadline?.label())
    }
}
