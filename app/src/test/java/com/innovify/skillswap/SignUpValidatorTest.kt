package com.innovify.skillswap

import com.innovify.skillswap.iam.domain.SignUpProblem
import com.innovify.skillswap.iam.domain.SignUpValidator
import com.innovify.skillswap.iam.presentation.signUpProblemMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SignUpValidatorTest {

    @Test
    fun acceptsValidData() {
        assertNull(SignUpValidator.validate("victor", "u2020@upc.edu.pe", "clave1234", "clave1234", termsAccepted = true))
    }

    @Test
    fun rejectsNonInstitutionalEmail() {
        assertFalse(SignUpValidator.isInstitutionalEmail("victor@gmail.com"))
        assertTrue(SignUpValidator.isInstitutionalEmail("U2020@UPC.EDU.PE"))
        assertEquals(
            SignUpProblem.NonInstitutionalEmail,
            SignUpValidator.validate("victor", "victor@gmail.com", "clave1234", "clave1234")
        )
    }

    @Test
    fun rejectsShortPasswordAndMismatch() {
        assertEquals(
            SignUpProblem.ShortPassword,
            SignUpValidator.validate("victor", "u2020@upc.edu.pe", "corta", "corta")
        )
        assertEquals(
            SignUpProblem.PasswordMismatch,
            SignUpValidator.validate("victor", "u2020@upc.edu.pe", "clave1234", "clave12345")
        )
    }

    @Test
    fun rejectsBlankOrSpacedUsername() {
        assertEquals(
            SignUpProblem.BlankUsername,
            SignUpValidator.validate("  ", "u2020@upc.edu.pe", "clave1234", "clave1234")
        )
        assertEquals(
            SignUpProblem.UsernameWithSpaces,
            SignUpValidator.validate("vic tor", "u2020@upc.edu.pe", "clave1234", "clave1234")
        )
    }

    @Test
    fun theAccountNeedsTheTermsAccepted() {
        assertEquals(
            SignUpProblem.TermsNotAccepted,
            SignUpValidator.validate("victor", "u2020@upc.edu.pe", "clave1234", "clave1234", termsAccepted = false)
        )
        // The data problems are reported before the missing consent
        assertEquals(
            SignUpProblem.PasswordMismatch,
            SignUpValidator.validate("victor", "u2020@upc.edu.pe", "clave1234", "otra12345", termsAccepted = false)
        )
    }

    @Test
    fun problemsAreShownInEnglishByDefaultAndInSpanish() {
        val en = ResourceTexts.english
        val es = ResourceTexts.spanish
        assertEquals("Use your institutional email (it ends in .edu.pe)", signUpProblemMessage(en, SignUpProblem.NonInstitutionalEmail))
        assertEquals("Usa tu correo institucional (termina en .edu.pe)", signUpProblemMessage(es, SignUpProblem.NonInstitutionalEmail))
        assertEquals("The password must have at least 8 characters", signUpProblemMessage(en, SignUpProblem.ShortPassword))
        assertEquals("La contraseña debe tener al menos 8 caracteres", signUpProblemMessage(es, SignUpProblem.ShortPassword))
        assertEquals(
            "Accept the Terms and Conditions and the Privacy Policy to create your account",
            signUpProblemMessage(en, SignUpProblem.TermsNotAccepted)
        )
        assertEquals(
            "Acepta los Términos y Condiciones y la Política de Privacidad para crear tu cuenta",
            signUpProblemMessage(es, SignUpProblem.TermsNotAccepted)
        )
    }
}
