package com.innovify.skillswap.assessment.domain

// R3: the Student reports a resolved decision (for example, the Verifier didn't review the evidence or the notes
// are offensive). It opens a dispute that a senior Verifier dismisses or sanctions. One report per case.

const val MAX_REPORT_REASON = 1000

// Body de POST api/v1/verification-cases/{id}/report
data class ReportVerificationCaseRequest(
    var reason: String
) {
    companion object {
        fun of(reason: String) = ReportVerificationCaseRequest(reason.trim())
    }
}

enum class ReportReasonProblem { Empty, TooLong }

// null when the reason can be sent (1 to 1000 characters after trimming)
fun reportReasonProblem(reason: String): ReportReasonProblem? {
    val text = reason.trim()
    return when {
        text.isEmpty() -> ReportReasonProblem.Empty
        text.length > MAX_REPORT_REASON -> ReportReasonProblem.TooLong
        else -> null
    }
}

// Why the backend refused the report. A 409 means the case isn't resolved or already has its report, so the
// action is hidden from then on.
enum class ReportFailure(val hidesAction: Boolean) {
    InvalidReason(false),
    NotYours(false),
    NotFound(false),
    NotAllowed(true),
    Other(false)
}

fun reportFailureOf(code: Int): ReportFailure = when (code) {
    400 -> ReportFailure.InvalidReason
    403 -> ReportFailure.NotYours
    404 -> ReportFailure.NotFound
    409 -> ReportFailure.NotAllowed
    else -> ReportFailure.Other
}

// A resolved case (approved or rejected) can be reported once. [alreadyReported]: reported in this session, before
// the case was read again (the backend's `reported` covers the rest).
fun VerificationCase.canReport(alreadyReported: Boolean): Boolean =
    status == "Resolved" && decision != null && !reported && !alreadyReported
