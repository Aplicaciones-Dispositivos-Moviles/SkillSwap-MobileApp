package com.innovify.skillswap.iam.domain

// US04 · Body de PUT api/v1/users/{id}/interests: de 1 a 10 temas (hasta 60 caracteres) y una descripción opcional
data class UpdateInterestsRequest(
    var topics: List<String>,
    var description: String?
)

const val MAX_INTERESTS = 10
const val MAX_INTEREST_LENGTH = 60

// Quita espacios de más: "  machine   learning " -> "machine learning"
fun cleanInterest(raw: String): String = raw.trim().replace(Regex("\\s+"), " ")

// Why a topic cannot be added; the screen shows it in the phone's language.
enum class InterestProblem { Blank, TooLong, TooMany, Duplicated }

// Motivo por el que no se puede agregar el tema (null = se puede)
fun interestError(current: List<String>, raw: String): InterestProblem? {
    val topic = cleanInterest(raw)
    return when {
        topic.isEmpty() -> InterestProblem.Blank
        topic.length > MAX_INTEREST_LENGTH -> InterestProblem.TooLong
        current.size >= MAX_INTERESTS -> InterestProblem.TooMany
        current.any { it.equals(topic, ignoreCase = true) } -> InterestProblem.Duplicated
        else -> null
    }
}
