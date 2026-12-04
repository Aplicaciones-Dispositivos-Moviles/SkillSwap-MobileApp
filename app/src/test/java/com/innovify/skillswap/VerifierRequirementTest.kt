package com.innovify.skillswap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// R1: a Student becomes a Verifier only by completing the whole path and passing the final demonstration with
// 70 or more, which enables them in every skill of that path. The app explains it instead of offering a button.
class VerifierRequirementTest {

    @Test
    fun completedNodeExplainsTheRealRequirementInBothLanguages() {
        assertEquals(
            "Para ser Verificador, completa toda la ruta y aprueba la demostración final con 70 o más. " +
                "Así quedarás habilitado en cada habilidad de la ruta.",
            ResourceTexts.spanish.get(R.string.node_verifier_requirement)
        )
        assertEquals(
            "To become a Verifier, complete the whole path and pass the final demonstration with 70 or more. " +
                "That enables you in every skill of the path.",
            ResourceTexts.english.get(R.string.node_verifier_requirement)
        )
    }

    @Test
    fun demonstrationSaysThatPassingItEnablesEverySkillOfThePath() {
        assertTrue(ResourceTexts.spanish.get(R.string.demo_verifier_requirement).contains("70 o más"))
        assertTrue(ResourceTexts.spanish.get(R.string.demo_message_approved).contains("Verificador en todas las habilidades"))
        assertTrue(ResourceTexts.english.get(R.string.demo_message_approved).contains("Verifier in every skill"))
    }

    @Test
    fun theSelfEnablementTextsAreGone() {
        val removed = setOf("node_enable_verifier", "node_enabling", "node_enable_offline", "verifier_enabled",
            "verifier_already_enabled", "verifier_complete_node_first", "verifier_error_code")
        assertTrue((removed intersect ResourceTexts.english.strings.keys).isEmpty())
        assertTrue((removed intersect ResourceTexts.spanish.strings.keys).isEmpty())
    }
}
