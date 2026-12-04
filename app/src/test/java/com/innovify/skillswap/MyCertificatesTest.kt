package com.innovify.skillswap

import com.innovify.skillswap.credentialverification.domain.Certificate
import com.innovify.skillswap.credentialverification.domain.CertificateFilter
import com.innovify.skillswap.credentialverification.domain.CertificateStage
import com.innovify.skillswap.credentialverification.domain.CertificateLink
import com.innovify.skillswap.credentialverification.domain.filterBy
import com.innovify.skillswap.credentialverification.domain.isInVerifierReview
import com.google.gson.Gson
import com.innovify.skillswap.credentialverification.presentation.certificateLinkConflictMessage
import com.innovify.skillswap.credentialverification.presentation.certificateLinkNote
import com.innovify.skillswap.credentialverification.presentation.certificateStatusLabel
import com.innovify.skillswap.credentialverification.presentation.certificatePillLabel
import com.innovify.skillswap.learningpath.domain.PathNode
import com.innovify.skillswap.credentialverification.domain.stage
import com.innovify.skillswap.credentialverification.presentation.certificateNote
import com.innovify.skillswap.shared.presentation.design.shortDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class MyCertificatesTest {

    private fun certificate(id: Int, status: String) = Certificate(
        id = id, ownerId = 7, institutionName = "Coursera", courseName = "Curso $id", issueDate = "2026-08-14",
        status = status, verificationMethod = null, riskLevel = null, fileUrl = null, holderNameMismatch = false
    )

    @Test
    fun statusMapsToTheThreeStagesShownToTheStudent() {
        assertEquals(CertificateStage.Validated, certificate(1, "Verified").stage())
        assertEquals(CertificateStage.InProgress, certificate(2, "Pending").stage())
        assertEquals(CertificateStage.InProgress, certificate(3, "Unverified").stage())
        assertEquals(CertificateStage.InProgress, certificate(4, "Suspicious").stage())
        assertEquals(CertificateStage.Rejected, certificate(5, "Rejected").stage())
        // A status the app does not know yet is still waiting for a decision
        assertEquals(CertificateStage.InProgress, certificate(6, "SomethingNew").stage())
    }

    @Test
    fun filtersKeepOnlyTheirStageAndAllKeepsEverything() {
        val all = listOf(
            certificate(1, "Verified"), certificate(2, "Pending"), certificate(3, "Suspicious"),
            certificate(4, "Rejected"), certificate(5, "Unverified")
        )
        assertEquals(listOf(1, 2, 3, 4, 5), all.filterBy(CertificateFilter.All).map { it.id })
        assertEquals(listOf(1), all.filterBy(CertificateFilter.Validated).map { it.id })
        assertEquals(listOf(2, 3, 5), all.filterBy(CertificateFilter.InProgress).map { it.id })
        assertEquals(listOf(4), all.filterBy(CertificateFilter.Rejected).map { it.id })
    }

    @Test
    fun datesUseTheShortSpanishFormatOfTheMockUps() {
        val es = ResourceTexts.spanish
        assertEquals("14 ago 2026", shortDate(es, "2026-08-14", withYear = true))
        assertEquals("28 oct", shortDate(es, "2026-10-28T03:00:00Z", zone = ZoneOffset.UTC))
        assertEquals("28 oct", shortDate(es, "2026-10-28T03:00:00", zone = ZoneOffset.UTC))
        assertEquals(null, shortDate(es, null))
        assertEquals(null, shortDate(es, "not a date"))
    }

    @Test
    fun datesUseTheShortEnglishFormatByDefault() {
        val en = ResourceTexts.english
        assertEquals("Aug 14, 2026", shortDate(en, "2026-08-14", withYear = true))
        assertEquals("Oct 28", shortDate(en, "2026-10-28T03:00:00Z", zone = ZoneOffset.UTC))
    }

    @Test
    fun rejectedCertificateExplainsWhy() {
        val es = ResourceTexts.spanish
        // US35: the notes of the senior verifier come first
        val withNotes = certificate(1, "Rejected").copy(resolutionNotes = " El código no existe en el emisor ")
        assertEquals("Rechazado: El código no existe en el emisor", certificateNote(es, withNotes, null))
        // Without notes, a holder name that does not match the account
        val mismatch = certificate(2, "Rejected").copy(holderNameMismatch = true)
        assertEquals("Rechazado: el nombre del certificado no coincide con tu cuenta", certificateNote(es, mismatch, null))
        assertEquals("No pudimos validarlo", certificateNote(es, certificate(3, "Rejected").copy(resolutionNotes = " "), null))
        assertEquals("We couldn't validate it", certificateNote(ResourceTexts.english, certificate(3, "Rejected"), null))
    }

    private val node = PathNode(
        id = 3, skillTag = "java", skillName = "Java", order = 2, status = "Available",
        prerequisiteSkillTags = null, linkedCertificateId = 9, assessmentBlueprintId = null, completedByCertificate = false
    )

    @Test
    fun aVerifiedCertificateIsShownAsAccepted() {
        assertEquals("Aceptado", certificatePillLabel(ResourceTexts.spanish, certificate(1, "Verified"), node))
        assertEquals("Accepted", certificatePillLabel(ResourceTexts.english, certificate(1, "Verified"), node))
        assertEquals("Vinculado al nodo 2 · Java", certificateNote(ResourceTexts.spanish, certificate(1, "Verified"), node))
    }

    @Test
    fun aMediumRiskCertificateUnderReviewIsInReviewByAVerifier() {
        // R4: the backend marks a linked medium-risk certificate UnderReview while its Certificate case is open
        val medium = certificate(2, "UnderReview").copy(riskLevel = "Review")
        assertTrue(medium.isInVerifierReview())
        // Medium risk not linked yet: still Unverified, nobody reviews it
        assertFalse(certificate(3, "Unverified").copy(riskLevel = "Review").isInVerifierReview())
        assertFalse(certificate(4, "Verified").copy(riskLevel = "LowRisk").isInVerifierReview())
        // High risk is a senior dispute, not a common Verifier case
        assertFalse(certificate(5, "Suspicious").copy(riskLevel = "HighRisk").isInVerifierReview())

        val es = ResourceTexts.spanish
        assertEquals("En revisión", certificatePillLabel(es, medium, node))
        assertEquals("En revisión", certificatePillLabel(es, medium, null))
        assertEquals("En revisión por un Verificador", certificateNote(es, medium, node))
        assertEquals("In review by a Verifier", certificateNote(ResourceTexts.english, medium, node))
        assertEquals("En revisión por un Verificador", certificateStatusLabel(es, "UnderReview"))
        // Still in the "In progress" filter
        assertEquals(CertificateStage.InProgress, medium.stage())
    }

    @Test
    fun otherPendingCertificatesKeepTheirMessages() {
        val es = ResourceTexts.spanish
        assertEquals("En proceso", certificatePillLabel(es, certificate(6, "Pending"), null))
        assertEquals("Revisando el certificado", certificateNote(es, certificate(6, "Pending"), null))
        assertEquals("Un Verificador está revisando el documento", certificateNote(es, certificate(7, "Suspicious"), null))
        assertEquals("Rechazado", certificatePillLabel(es, certificate(8, "Rejected"), null))
    }

    @Test
    fun linkResultSaysWhatHappensNextByRisk() {
        val es = ResourceTexts.spanish
        fun link(nodeStatus: String, certificateStatus: String?, caseId: Int? = null) =
            CertificateLink(3, 9, 0.8, 0.7, false, node.copy(status = nodeStatus), certificateStatus, caseId)
        // Medium risk: the certificate uploaded as Unverified, and the link says it is now UnderReview
        assertEquals(
            "Un Verificador de esta habilidad revisará tu certificado. Te avisaremos cuando decida.",
            certificateLinkNote(es, certificate(9, "Unverified").copy(riskLevel = "Review"), link("Available", "UnderReview", 41))
        )
        assertEquals(
            "Tu certificado fue aceptado y el nodo quedó completado.",
            certificateLinkNote(es, certificate(9, "Verified").copy(riskLevel = "LowRisk"), link("Completed", "Verified"))
        )
        assertNull(certificateLinkNote(es, certificate(9, "Unverified"), link("Available", "Unverified")))
    }

    @Test
    fun readsTheLinkResponseOfTheBackend() {
        // CertificateLinkResource as POST api/v1/path-nodes/{id}/certificate returns it
        val json = """{"pathNodeId":3,"certificateId":9,"affinity":0.82,"threshold":0.7,"assessmentEnabled":false,
            "node":{"id":3,"skillTag":"java","skillName":"Java","order":2,"status":"Available",
            "prerequisiteSkillTags":[],"linkedCertificateId":9,"assessmentBlueprintId":null,"completedByCertificate":false},
            "certificateStatus":"UnderReview","verificationCaseId":41}"""
        val link = Gson().fromJson(json, CertificateLink::class.java)
        assertEquals("UnderReview", link.certificateStatus)
        assertEquals(41, link.verificationCaseId)
        assertEquals("Available", link.node?.status)

        val lowRisk = Gson().fromJson(
            json.replace("\"UnderReview\",\"verificationCaseId\":41", "\"Verified\",\"verificationCaseId\":null")
                .replace("\"Available\"", "\"Completed\""),
            CertificateLink::class.java
        )
        assertEquals("Verified", lowRisk.certificateStatus)
        assertNull(lowRisk.verificationCaseId)
        assertEquals("Completed", lowRisk.node?.status)
    }

    @Test
    fun linkConflictsSayWhyTheLinkWasRefused() {
        val es = ResourceTexts.spanish
        assertEquals("Este certificado ya está en revisión por un Verificador", certificateLinkConflictMessage(es, "CertificateUnderReview"))
        assertEquals("Este nodo ya tiene un caso en revisión", certificateLinkConflictMessage(es, "NodeHasOpenCase"))
        assertEquals("El certificado aún no está verificado. Quedó en revisión", certificateLinkConflictMessage(es, "CertificateNotVerified"))
        assertEquals("This node already has a case in review", certificateLinkConflictMessage(ResourceTexts.english, "NodeHasOpenCase"))
        // Any other conflict (e.g. NodeAlreadyCompleted) keeps the backend's own explanation
        assertNull(certificateLinkConflictMessage(es, "NodeAlreadyCompleted"))
        assertNull(certificateLinkConflictMessage(es, null))
    }
}
