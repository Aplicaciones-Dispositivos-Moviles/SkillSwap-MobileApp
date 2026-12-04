package com.innovify.skillswap

import com.innovify.skillswap.credentialverification.presentation.CertificateProgress
import com.innovify.skillswap.credentialverification.presentation.certificateStatusLabel
import com.innovify.skillswap.credentialverification.presentation.certificateSteps
import com.innovify.skillswap.credentialverification.presentation.riskLevelLabel
import com.innovify.skillswap.shared.presentation.design.FlowIcons
import com.innovify.skillswap.shared.presentation.design.StepStatus.Active
import com.innovify.skillswap.shared.presentation.design.StepStatus.Done
import com.innovify.skillswap.shared.presentation.design.StepStatus.Failed
import com.innovify.skillswap.shared.presentation.design.StepStatus.Pending
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Certificate screen helpers (labels in en-US and es-419, checklist) and the flow icons they use.
class CertificateFlowTest {

    private val en = ResourceTexts.english
    private val es = ResourceTexts.spanish

    // ---------------------------------------------------------------- certificate labels

    @Test
    fun certificateStatusIsShownInSpanish() {
        assertEquals("Pendiente", certificateStatusLabel(es, "Pending"))
        assertEquals("Sin verificar", certificateStatusLabel(es, "Unverified"))
        assertEquals("Sospechoso", certificateStatusLabel(es, "Suspicious"))
        // R4: a verified certificate is shown as accepted
        assertEquals("Aceptado", certificateStatusLabel(es, "Verified"))
        assertEquals("En revisión por un Verificador", certificateStatusLabel(es, "UnderReview"))
        assertEquals("Rechazado", certificateStatusLabel(es, "Rejected"))
        assertEquals("—", certificateStatusLabel(es, null))
        assertEquals("Otro", certificateStatusLabel(es, "Otro"))
    }

    @Test
    fun certificateStatusIsShownInEnglishByDefault() {
        assertEquals("Pending", certificateStatusLabel(en, "Pending"))
        assertEquals("Unverified", certificateStatusLabel(en, "Unverified"))
        assertEquals("Accepted", certificateStatusLabel(en, "Verified"))
        assertEquals("Rejected", certificateStatusLabel(en, "Rejected"))
    }

    @Test
    fun riskLevelIsShownInSpanish() {
        assertEquals("Riesgo bajo", riskLevelLabel(es, "LowRisk"))
        assertEquals("Requiere revisión", riskLevelLabel(es, "Review"))
        assertEquals("Riesgo alto", riskLevelLabel(es, "HighRisk"))
        assertEquals("—", riskLevelLabel(es, null))
    }

    @Test
    fun riskLevelIsShownInEnglishByDefault() {
        assertEquals("Low risk", riskLevelLabel(en, "LowRisk"))
        assertEquals("Needs review", riskLevelLabel(en, "Review"))
        assertEquals("High risk", riskLevelLabel(en, "HighRisk"))
    }

    private fun progress(
        reading: Boolean = false,
        extracted: Boolean = false,
        sending: Boolean = false,
        uploaded: Boolean = false,
        uploadFailed: Boolean = false,
        coversNode: Boolean? = null,
        riskLevel: String? = null
    ) = CertificateProgress(reading, extracted, sending, uploaded, uploadFailed, coversNode, riskLevel)

    @Test
    fun certificateStepsWhileReadingTheText() {
        assertEquals(listOf(Active, Pending, Pending, Pending), certificateSteps(progress(reading = true)))
    }

    @Test
    fun certificateStepsAfterTheTextWasRead() {
        assertEquals(listOf(Done, Pending, Pending, Pending), certificateSteps(progress(extracted = true)))
    }

    @Test
    fun certificateStepsWhileUploadingAndComparingWithTheNode() {
        assertEquals(
            listOf(Done, Active, Pending, Pending),
            certificateSteps(progress(extracted = true, sending = true))
        )
        assertEquals(
            listOf(Done, Done, Active, Done),
            certificateSteps(progress(extracted = true, sending = true, uploaded = true, riskLevel = "LowRisk"))
        )
    }

    @Test
    fun certificateStepsWhenTheCertificateCoversTheNode() {
        assertEquals(
            listOf(Done, Done, Done, Done),
            certificateSteps(progress(extracted = true, uploaded = true, coversNode = true, riskLevel = "LowRisk"))
        )
    }

    @Test
    fun certificateStepsWhenTheCertificateDoesNotCoverTheNodeOrIsHighRisk() {
        assertEquals(
            listOf(Done, Done, Failed, Failed),
            certificateSteps(progress(extracted = true, uploaded = true, coversNode = false, riskLevel = "HighRisk"))
        )
    }

    @Test
    fun certificateStepsWhenTheUploadFailed() {
        assertEquals(
            listOf(Done, Failed, Pending, Pending),
            certificateSteps(progress(extracted = true, uploadFailed = true))
        )
    }

    // ---------------------------------------------------------------- flow icons

    @Test
    fun everyFlowIconPathParses() {
        val icons = with(FlowIcons) {
            listOf(Sparkle, Camera, Upload, Flag, Verified, CloudDone, Link, Document, Sync)
        }
        icons.forEach { icon ->
            assertEquals(24f, icon.viewportWidth)
            assertTrue("${icon.name} has no paths", icon.root.size > 0)
        }
    }
}
