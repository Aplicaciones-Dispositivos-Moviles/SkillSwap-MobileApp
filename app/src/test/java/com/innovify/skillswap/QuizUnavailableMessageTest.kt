package com.innovify.skillswap

import com.innovify.skillswap.assessment.presentation.quizUnavailableMessage
import org.junit.Assert.assertEquals
import org.junit.Test

class QuizUnavailableMessageTest {

    @Test
    fun offlineSaysThatInternetIsNeeded() {
        assertEquals(
            "Necesitas conexión a internet para abrir este quiz. Conéctate y vuelve a intentarlo.",
            quizUnavailableMessage(ResourceTexts.spanish, isOnline = false)
        )
        assertEquals(
            "You need an internet connection to open this quiz. Connect and try again.",
            quizUnavailableMessage(ResourceTexts.english, isOnline = false)
        )
    }

    @Test
    fun onlineKeepsTheGenericMessage() {
        assertEquals("No se pudo abrir el quiz de este nodo.", quizUnavailableMessage(ResourceTexts.spanish, isOnline = true))
        assertEquals("Couldn't open the quiz of this node.", quizUnavailableMessage(ResourceTexts.english, isOnline = true))
    }
}
