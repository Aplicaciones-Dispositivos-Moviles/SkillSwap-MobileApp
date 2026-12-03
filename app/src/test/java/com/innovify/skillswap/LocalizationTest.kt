package com.innovify.skillswap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The app ships in English (res/values, default) and Latin American Spanish (res/values-b+es+419): every text
// must exist in both languages with the same placeholders, so no screen falls back to the other language.
class LocalizationTest {

    private val en = ResourceTexts.english
    private val es = ResourceTexts.spanish
    private val notTranslated = setOf("app_name")

    private val placeholder = Regex("%(\\d+\\$)?[-#+ 0,(]*\\d*(\\.\\d+)?[sdf]")

    private fun placeholders(text: String): List<String> = placeholder.findAll(text).map { it.value }.sorted().toList()

    @Test
    fun everyEnglishStringHasItsSpanishTranslation() {
        val missing = en.strings.keys - notTranslated - es.strings.keys
        assertTrue("Missing in values-b+es+419: $missing", missing.isEmpty())
        val extra = es.strings.keys - en.strings.keys
        assertTrue("Only in values-b+es+419: $extra", extra.isEmpty())
        assertEquals(en.plurals.keys, es.plurals.keys)
    }

    @Test
    fun translationsKeepTheSamePlaceholders() {
        val different = en.strings.keys.filter { it in es.strings }
            .filter { placeholders(en.strings.getValue(it)) != placeholders(es.strings.getValue(it)) }
        assertTrue("Placeholders differ in: $different", different.isEmpty())
    }

    @Test
    fun theTermsConsentNamesBothDocumentsInEachLanguage() {
        val enSentence = en.get(R.string.register_terms_accept, en.get(R.string.register_terms_link), en.get(R.string.register_privacy_link))
        assertTrue(enSentence.contains("Terms and Conditions") && enSentence.contains("Privacy Policy"))
        val esSentence = es.get(R.string.register_terms_accept, es.get(R.string.register_terms_link), es.get(R.string.register_privacy_link))
        assertTrue(esSentence.contains("Términos y Condiciones") && esSentence.contains("Política de Privacidad"))
    }
}
