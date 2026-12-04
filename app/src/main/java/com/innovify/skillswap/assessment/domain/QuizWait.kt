package com.innovify.skillswap.assessment.domain

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.time.Instant

// R7: attempts are unlimited, but after a failed one the Student waits (24 h on the free plan, 4 h on the monthly
// plan) before the next attempt on that node. During the wait the backend answers 409 QuizRetryNotYetAllowed.
const val QUIZ_RETRY_NOT_YET_ALLOWED = "QuizRetryNotYetAllowed"

// The wait the backend reported for a node: no new quiz there before retryAt.
data class QuizWait(val nodeId: Int, val retryAt: Instant) {
    fun blocks(nodeId: Int, now: Instant = Instant.now()): Boolean = nodeId == this.nodeId && now.isBefore(retryAt)
}

// retryAt of a 409 QuizRetryNotYetAllowed (ProblemDetail: title = error code, retryAt as an extra member or
// inside "properties"); null for any other answer.
fun quizRetryAtOf(code: Int, rawError: String?): Instant? {
    if (code != 409 || rawError.isNullOrBlank()) return null
    return try {
        val root = JsonParser.parseString(rawError).asJsonObject
        if (root.stringOrNull("title") != QUIZ_RETRY_NOT_YET_ALLOWED) return null
        val raw = root.stringOrNull("retryAt")
            ?: root.getAsJsonObject("properties")?.stringOrNull("retryAt")
            ?: return null
        Instant.parse(raw)
    } catch (e: Exception) {
        null
    }
}

private fun JsonObject.stringOrNull(name: String): String? =
    get(name)?.takeIf { it.isJsonPrimitive }?.asString
