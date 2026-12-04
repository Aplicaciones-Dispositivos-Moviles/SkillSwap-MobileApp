package com.innovify.skillswap.iam.domain

// First problem of the sign-up form; the screen turns it into a message in the phone's language.
enum class SignUpProblem { BlankUsername, UsernameWithSpaces, NonInstitutionalEmail, ShortPassword, PasswordMismatch, TermsNotAccepted }

// Validación local del formulario de registro (el backend vuelve a validar).
object SignUpValidator {

    const val MIN_PASSWORD = 8

    // Devuelve el primer problema, o null si todo está bien. Sin aceptar los Términos y Condiciones y la
    // Política de Privacidad no se puede crear la cuenta.
    fun validate(
        username: String,
        email: String,
        password: String,
        confirm: String,
        termsAccepted: Boolean = true
    ): SignUpProblem? {
        val user = username.trim()
        val mail = email.trim().lowercase()
        return when {
            user.isEmpty() -> SignUpProblem.BlankUsername
            user.contains(" ") -> SignUpProblem.UsernameWithSpaces
            !isInstitutionalEmail(mail) -> SignUpProblem.NonInstitutionalEmail
            password.length < MIN_PASSWORD -> SignUpProblem.ShortPassword
            password != confirm -> SignUpProblem.PasswordMismatch
            !termsAccepted -> SignUpProblem.TermsNotAccepted
            else -> null
        }
    }

    fun isInstitutionalEmail(email: String): Boolean {
        return Regex("^[^@\\s]+@[^@\\s]+\\.edu\\.pe$").matches(email.trim().lowercase())
    }
}
