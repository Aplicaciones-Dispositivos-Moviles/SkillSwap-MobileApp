package com.innovify.skillswap

import com.innovify.skillswap.assessment.domain.QuizWait
import com.innovify.skillswap.assessment.domain.quizRetryAtOf
import com.innovify.skillswap.assessment.application.quizRetryMessage
import com.innovify.skillswap.assessment.presentation.quizUnavailableMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

// R7: after a failed attempt the Student waits (24 h free plan, 4 h monthly plan). Generating or submitting a quiz
// during the wait gives 409 QuizRetryNotYetAllowed with retryAt, and the app says when they can try again.
class QuizRetryWaitTest {

    private val retryAt = Instant.parse("2026-12-05T15:30:00Z")
    private val lima = ZoneId.of("America/Lima")

    @Test
    fun readsRetryAtFromTheConflict() {
        val body = """{"type":"about:blank","title":"QuizRetryNotYetAllowed","status":409,
            "detail":"Espera antes de reintentar","retryAt":"2026-12-05T15:30:00Z"}"""
        assertEquals(retryAt, quizRetryAtOf(409, body))
        // Spring may also nest the extension members under "properties"
        assertEquals(
            retryAt,
            quizRetryAtOf(409, """{"title":"QuizRetryNotYetAllowed","properties":{"retryAt":"2026-12-05T15:30:00Z"}}""")
        )
    }

    @Test
    fun otherErrorsAreNotAWait() {
        assertNull(quizRetryAtOf(409, """{"title":"NodeLocked","detail":"x"}"""))
        assertNull(quizRetryAtOf(400, """{"title":"QuizRetryNotYetAllowed","retryAt":"2026-12-05T15:30:00Z"}"""))
        assertNull(quizRetryAtOf(409, """{"title":"QuizRetryNotYetAllowed","retryAt":"not a date"}"""))
        assertNull(quizRetryAtOf(409, "not json"))
        assertNull(quizRetryAtOf(409, null))
    }

    @Test
    fun messageShowsTheLocalDateAndTime() {
        assertEquals("Podrás reintentar el 05/12/2026 10:30", quizRetryMessage(ResourceTexts.spanish, retryAt, lima))
        assertEquals("You can try again on 12/05/2026 10:30 AM", quizRetryMessage(ResourceTexts.english, retryAt, lima))
    }

    @Test
    fun waitAppliesToItsNodeUntilRetryAt() {
        val wait = QuizWait(nodeId = 3, retryAt = retryAt)
        assertTrue(wait.blocks(3, retryAt.minusSeconds(1)))
        assertFalse(wait.blocks(3, retryAt))
        assertFalse(wait.blocks(4, retryAt.minusSeconds(1)))
    }

    @Test
    fun quizEntryPointPrefersTheWaitOverTheGenericMessage() {
        val wait = QuizWait(nodeId = 3, retryAt = retryAt)
        assertEquals(
            "Podrás reintentar el 05/12/2026 10:30",
            quizUnavailableMessage(ResourceTexts.spanish, isOnline = true, wait = wait, nodeId = 3, now = retryAt.minusSeconds(60), zone = lima)
        )
        // Once the wait is over (or for another node) the usual message is back
        assertEquals(
            "No se pudo abrir el quiz de este nodo.",
            quizUnavailableMessage(ResourceTexts.spanish, isOnline = true, wait = wait, nodeId = 3, now = retryAt, zone = lima)
        )
    }
}
