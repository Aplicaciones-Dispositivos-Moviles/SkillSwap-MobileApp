package com.innovify.skillswap.credentialverification.domain

// Editable fields of the certificate form (they are prefilled by the OCR and the Student can fix them).
enum class CertificateField { Institution, Course, IssueDate }

// Pure validation of the certificate form: which fields block the send. The message under each field is
// chosen by the screen (credentialverification/presentation/CertificateLabels.kt) in the phone's language.
object CertificateForm {

    private val DATE_REGEX = Regex("\\d{4}-\\d{2}-\\d{2}")

    fun missingFields(institution: String, course: String, issueDate: String): Set<CertificateField> = buildSet {
        if (institution.isBlank()) add(CertificateField.Institution)
        if (course.isBlank()) add(CertificateField.Course)
        if (!DATE_REGEX.matches(issueDate.trim())) add(CertificateField.IssueDate)
    }
}
