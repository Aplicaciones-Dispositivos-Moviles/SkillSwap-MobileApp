package com.innovify.skillswap

import com.google.gson.Gson
import com.innovify.skillswap.assessment.domain.MAX_REPORT_REASON
import com.innovify.skillswap.assessment.domain.ReportFailure
import com.innovify.skillswap.assessment.domain.ReportReasonProblem
import com.innovify.skillswap.assessment.domain.ReportVerificationCaseRequest
import com.innovify.skillswap.assessment.domain.VerificationCase
import com.innovify.skillswap.assessment.domain.canReport
import com.innovify.skillswap.assessment.domain.reportFailureOf
import com.innovify.skillswap.assessment.domain.reportReasonProblem
import com.innovify.skillswap.assessment.application.reportFailureMessage
import com.innovify.skillswap.assessment.presentation.caseTypeLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// R3: the Student reports a resolved decision once, with a reason of 1 to 1000 characters.
class CaseReportTest {

    private fun case(status: String, decision: String?) = VerificationCase(
        id = 1, attemptId = 10, submissionId = null, studentId = 5, verifierUserId = 7, pathNodeId = 3,
        skillTag = "java", caseType = "Quiz", status = status, decision = decision, rubricNotes = null,
        evidenceUrl = null, appealCount = 0, openedAt = null, reviewDueAt = null, assignedAt = null,
        resolvedAt = null
    )

    @Test
    fun onlyAResolvedCaseNotReportedYetCanBeReported() {
        assertTrue(case("Resolved", "Approved").canReport(alreadyReported = false))
        assertTrue(case("Resolved", "Rejected").canReport(alreadyReported = false))
        assertFalse(case("Resolved", "Rejected").canReport(alreadyReported = true))
        assertFalse(case("Assigned", null).canReport(alreadyReported = false))
        assertFalse(case("Pending", null).canReport(alreadyReported = false))
    }

    @Test
    fun aCaseTheBackendMarksAsReportedCannotBeReportedAgain() {
        // After an app restart only the backend remembers the report: VerificationCaseResource.reported
        val json = """{"id":1,"attemptId":10,"submissionId":null,"studentId":5,"verifierUserId":7,"pathNodeId":3,
            "skillTag":"java","caseType":"Quiz","status":"Resolved","decision":"Rejected","rubricNotes":"x",
            "evidenceUrl":null,"appealCount":0,"reported":true,"certificateId":null}"""
        val reported = Gson().fromJson(json, VerificationCase::class.java)
        assertTrue(reported.reported)
        assertFalse(reported.canReport(alreadyReported = false))

        val notReported = Gson().fromJson(json.replace("\"reported\":true", "\"reported\":false"), VerificationCase::class.java)
        assertFalse(notReported.reported)
        assertTrue(notReported.canReport(alreadyReported = false))
        // A report sent in this session still hides the action
        assertFalse(notReported.canReport(alreadyReported = true))
    }

    @Test
    fun reasonMustHaveOneToAThousandCharacters() {
        assertEquals(ReportReasonProblem.Empty, reportReasonProblem("   "))
        assertNull(reportReasonProblem("x"))
        assertNull(reportReasonProblem("a".repeat(MAX_REPORT_REASON)))
        assertEquals(ReportReasonProblem.TooLong, reportReasonProblem("a".repeat(MAX_REPORT_REASON + 1)))
    }

    @Test
    fun requestSendsTheTrimmedReason() {
        assertEquals("""{"reason":"No revisó la evidencia"}""", Gson().toJson(ReportVerificationCaseRequest.of("  No revisó la evidencia ")))
    }

    @Test
    fun failuresAreMappedAndOnlyAConflictHidesTheAction() {
        assertEquals(ReportFailure.NotYours, reportFailureOf(403))
        assertEquals(ReportFailure.NotAllowed, reportFailureOf(409))
        assertEquals(ReportFailure.InvalidReason, reportFailureOf(400))
        assertEquals(ReportFailure.NotFound, reportFailureOf(404))
        assertEquals(ReportFailure.Other, reportFailureOf(500))
        assertTrue(ReportFailure.NotAllowed.hidesAction)
        assertFalse(ReportFailure.NotYours.hidesAction)
        assertFalse(ReportFailure.Other.hidesAction)
    }

    @Test
    fun failureMessagesAreInBothLanguages() {
        val es = ResourceTexts.spanish
        assertEquals("Solo el Estudiante del caso puede reportar esta decisión", reportFailureMessage(es, ReportFailure.NotYours, 403))
        assertEquals("Esta decisión ya fue reportada o el caso aún no está resuelto", reportFailureMessage(es, ReportFailure.NotAllowed, 409))
        assertEquals("No se pudo enviar el reporte (500)", reportFailureMessage(es, ReportFailure.Other, 500))
        assertEquals("Only the case's Student can report this decision", reportFailureMessage(ResourceTexts.english, ReportFailure.NotYours, 403))
    }

    @Test
    fun caseTypeLabelKeepsQuizAndProjectAndAddsCertificate() {
        val es = ResourceTexts.spanish
        assertEquals("Quiz", caseTypeLabel(es, "Quiz"))
        assertEquals("Miniproyecto", caseTypeLabel(es, "MiniProject"))
        assertEquals("Certificado", caseTypeLabel(es, "Certificate"))
        assertEquals("Certificate", caseTypeLabel(ResourceTexts.english, "Certificate"))
    }
}
