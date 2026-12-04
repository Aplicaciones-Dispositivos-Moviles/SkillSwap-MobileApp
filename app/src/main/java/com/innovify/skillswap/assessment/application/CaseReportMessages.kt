package com.innovify.skillswap.assessment.application

import com.innovify.skillswap.R
import com.innovify.skillswap.assessment.domain.ReportFailure
import com.innovify.skillswap.shared.application.Texts

/** What the Student is told when the backend refuses a report, in the phone's language. */
fun reportFailureMessage(texts: Texts, failure: ReportFailure, code: Int): String = when (failure) {
    ReportFailure.InvalidReason -> texts.get(R.string.case_report_reason_invalid)
    ReportFailure.NotYours -> texts.get(R.string.case_report_not_yours)
    ReportFailure.NotFound -> texts.get(R.string.case_error_not_found)
    ReportFailure.NotAllowed -> texts.get(R.string.case_report_not_allowed)
    ReportFailure.Other -> texts.get(R.string.case_report_error_code, code)
}
