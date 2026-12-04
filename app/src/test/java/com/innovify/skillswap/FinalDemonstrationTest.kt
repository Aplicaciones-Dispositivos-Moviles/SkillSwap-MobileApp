package com.innovify.skillswap

import com.google.gson.Gson
import com.innovify.skillswap.finaldemonstration.domain.FinalDemonstration
import com.innovify.skillswap.finaldemonstration.domain.StartDemonstrationRequest
import com.innovify.skillswap.finaldemonstration.domain.formatCountdown
import com.innovify.skillswap.finaldemonstration.presentation.demonstrationStatusLabel
import com.innovify.skillswap.finaldemonstration.presentation.modalityLabel
import com.innovify.skillswap.finaldemonstration.presentation.startNotice
import com.innovify.skillswap.finaldemonstration.presentation.verifierLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class FinalDemonstrationTest {

    private val now = Instant.parse("2026-10-27T15:00:00Z")

    private fun demo(status: String, hasVideo: Boolean = false, dueAt: String? = "2026-10-30T15:00:00Z") = FinalDemonstration(
        id = 1, studentId = 5, learningPathId = 9, skillTag = "rest-api", verifierUserId = 7,
        modality = "AdvancedProject", status = status,
        createdAt = null, updatedAt = null, hasVideo = hasVideo, videoContentType = null,
        videoSubmittedAt = null, score = null, feedback = null, reviewedAt = null,
        startedAt = "2026-10-27T15:00:00Z", dueAt = dueAt, instructions = "Build a REST API"
    )

    @Test
    fun start_request_sends_only_the_path_and_the_modality() {
        val json = Gson().toJson(StartDemonstrationRequest(9, "SupervisedExam"))
        assertEquals("""{"learningPathId":9,"modality":"SupervisedExam"}""", json)
    }

    @Test
    fun video_can_be_uploaded_until_the_verifier_reviews_it() {
        assertTrue(demo("Scheduled").canUploadVideo(now))
        assertTrue(demo("VideoSubmitted", hasVideo = true).canUploadVideo(now))
        assertFalse(demo("Approved").canUploadVideo(now))
        assertFalse(demo("Rejected").canUploadVideo(now))
        assertFalse(demo("Cancelled").canUploadVideo(now))
        assertFalse(demo("Expired").canUploadVideo(now))
    }

    @Test
    fun video_is_accepted_only_until_the_deadline() {
        val due = Instant.parse("2026-10-30T15:00:00Z")
        assertTrue(demo("Scheduled").canUploadVideo(due))
        assertFalse(demo("Scheduled").canUploadVideo(due.plusSeconds(1)))
        assertFalse(demo("VideoSubmitted", hasVideo = true).canUploadVideo(due.plusSeconds(1)))
        // Without a deadline (an older demonstration) only the status decides
        assertTrue(demo("Scheduled", dueAt = null).canUploadVideo(due.plusSeconds(1)))
    }

    @Test
    fun time_left_counts_down_to_the_deadline_and_stops_at_zero() {
        assertEquals(Duration.ofDays(3), demo("Scheduled").timeLeft(now))
        assertEquals(Duration.ZERO, demo("Scheduled").timeLeft(Instant.parse("2026-10-31T00:00:00Z")))
        assertNull(demo("Scheduled", dueAt = null).timeLeft(now))
        assertNull(demo("Scheduled", dueAt = "not a date").timeLeft(now))
    }

    @Test
    fun countdown_shows_days_only_when_there_are_any() {
        assertEquals("2 d 04:05:06", formatCountdown(Duration.ofDays(2).plusHours(4).plusMinutes(5).plusSeconds(6)))
        assertEquals("23:59:59", formatCountdown(Duration.ofHours(24).minusSeconds(1)))
        assertEquals("00:00:00", formatCountdown(Duration.ofSeconds(-5)))
    }

    @Test
    fun cancel_is_allowed_only_while_no_video_was_sent() {
        assertTrue(demo("Scheduled").canCancel())
        assertFalse(demo("VideoSubmitted", hasVideo = true).canCancel())
        assertFalse(demo("Expired").canCancel())
        assertFalse(demo("Approved").canCancel())
    }

    @Test
    fun a_rejected_or_expired_demonstration_lets_the_student_start_another() {
        assertTrue(demo("Rejected").canStartAnother())
        assertTrue(demo("Expired").canStartAnother())
        assertFalse(demo("Scheduled").canStartAnother())
        assertFalse(demo("VideoSubmitted").canStartAnother())
        assertFalse(demo("Approved").canStartAnother())
        assertTrue(demo("Approved").isReviewed())
        assertTrue(demo("Rejected").isReviewed())
        assertFalse(demo("Scheduled").isReviewed())
    }

    @Test
    fun notice_before_starting_says_how_long_each_modality_lasts() {
        val es = ResourceTexts.spanish
        assertTrue(startNotice(es, "AdvancedProject").startsWith("Tendrás 3 días"))
        assertTrue(startNotice(es, "SupervisedExam").startsWith("Tendrás 24 horas"))
        assertTrue(startNotice(ResourceTexts.english, "AdvancedProject").startsWith("You will have 3 days"))
        assertTrue(startNotice(ResourceTexts.english, "SupervisedExam").startsWith("You will have 24 hours"))
    }

    @Test
    fun labels_are_in_spanish() {
        val es = ResourceTexts.spanish
        assertEquals("Proyecto avanzado", modalityLabel(es, "AdvancedProject"))
        assertEquals("Examen supervisado", modalityLabel(es, "SupervisedExam"))
        assertEquals("En curso", demonstrationStatusLabel(es, "Scheduled"))
        assertEquals("Vencida", demonstrationStatusLabel(es, "Expired"))
        assertEquals("En revisión", demonstrationStatusLabel(es, "VideoSubmitted"))
        assertEquals("Aprobada", demonstrationStatusLabel(es, "Approved"))
        assertEquals("Rechazada", demonstrationStatusLabel(es, "Rejected"))
    }

    @Test
    fun labels_are_in_english_by_default() {
        val en = ResourceTexts.english
        assertEquals("Advanced project", modalityLabel(en, "AdvancedProject"))
        assertEquals("Supervised exam", modalityLabel(en, "SupervisedExam"))
        assertEquals("In review", demonstrationStatusLabel(en, "VideoSubmitted"))
        assertEquals("Approved", demonstrationStatusLabel(en, "Approved"))
        assertEquals("Expired", demonstrationStatusLabel(en, "Expired"))
    }

    @Test
    fun demonstration_parses_from_backend_json() {
        val raw = """{"id":3,"studentId":5,"learningPathId":9,"skillTag":"rest-api","verifierUserId":7,
            "modality":"SupervisedExam","startedAt":"2026-10-29T15:00:00Z","dueAt":"2026-10-30T15:00:00Z",
            "instructions":"Resuelve el examen","status":"Approved",
            "createdAt":"2026-10-27T15:00:00Z","updatedAt":"2026-10-30T16:00:00Z","hasVideo":true,
            "videoContentType":"video/mp4","videoSubmittedAt":"2026-10-30T15:30:00Z","score":85,
            "feedback":"Muy bien","reviewedAt":"2026-10-30T16:00:00Z"}"""
        val parsed = Gson().fromJson(raw, FinalDemonstration::class.java)
        assertEquals("Approved", parsed.status)
        assertEquals(85, parsed.score)
        assertTrue(parsed.hasVideo)
        assertEquals("2026-10-30T15:00:00Z", parsed.dueAt)
        assertEquals("Resuelve el examen", parsed.instructions)

        val scheduled = Gson().fromJson(
            """{"id":4,"studentId":5,"learningPathId":9,"skillTag":"x","verifierUserId":7,"modality":"AdvancedProject",
            "status":"Expired","hasVideo":false}""",
            FinalDemonstration::class.java
        )
        assertNull(scheduled.score)
        assertNull(scheduled.feedback)
        assertNull(scheduled.dueAt)
        assertTrue(scheduled.canStartAnother())
    }

    @Test
    fun verifier_is_shown_by_username_never_by_internal_id() {
        assertEquals("@verificador.bajo", verifierLabel(ResourceTexts.spanish, "verificador.bajo"))
        assertEquals("Asignado", verifierLabel(ResourceTexts.spanish, null))
        assertEquals("Asignado", verifierLabel(ResourceTexts.spanish, " "))
        assertEquals("Assigned", verifierLabel(ResourceTexts.english, null))
    }
}
