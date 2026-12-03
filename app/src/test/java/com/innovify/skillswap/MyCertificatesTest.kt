package com.innovify.skillswap

import com.innovify.skillswap.credentialverification.domain.Certificate
import com.innovify.skillswap.credentialverification.domain.CertificateFilter
import com.innovify.skillswap.credentialverification.domain.CertificateStage
import com.innovify.skillswap.credentialverification.domain.filterBy
import com.innovify.skillswap.credentialverification.domain.stage
import com.innovify.skillswap.credentialverification.presentation.certificateNote
import com.innovify.skillswap.shared.presentation.design.shortDate
import org.junit.Assert.assertEquals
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
}
