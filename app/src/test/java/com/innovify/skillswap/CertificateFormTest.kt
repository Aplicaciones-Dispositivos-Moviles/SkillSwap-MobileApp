package com.innovify.skillswap

import com.innovify.skillswap.credentialverification.domain.CertificateField
import com.innovify.skillswap.credentialverification.domain.CertificateForm
import com.innovify.skillswap.credentialverification.presentation.certificateFieldMessage
import org.junit.Assert.assertEquals
import org.junit.Test

class CertificateFormTest {

    private val en = ResourceTexts.english
    private val es = ResourceTexts.spanish

    @Test
    fun completeFormHasNoMissingFields() {
        val missing = CertificateForm.missingFields("Coursera", "SQL Fundamentals", "2026-10-20")

        assertEquals(emptySet<CertificateField>(), missing)
    }

    @Test
    fun blankInstitutionIsReportedWithItsMessage() {
        val missing = CertificateForm.missingFields("  ", "Data Analysis", "2026-11-02")

        assertEquals(setOf(CertificateField.Institution), missing)
        assertEquals("Escribe la institución que emitió el certificado", certificateFieldMessage(es, CertificateField.Institution))
        assertEquals("Enter the institution that issued the certificate", certificateFieldMessage(en, CertificateField.Institution))
    }

    @Test
    fun everyMissingFieldIsReportedAtOnce() {
        val missing = CertificateForm.missingFields("", "", "2026/11/02")

        assertEquals(
            setOf(CertificateField.Institution, CertificateField.Course, CertificateField.IssueDate),
            missing
        )
        assertEquals("Escribe el nombre del curso", certificateFieldMessage(es, CertificateField.Course))
        assertEquals("Elige la fecha de emisión", certificateFieldMessage(es, CertificateField.IssueDate))
        assertEquals("Choose the issue date", certificateFieldMessage(en, CertificateField.IssueDate))
    }
}
