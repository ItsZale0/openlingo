package com.alessandro.openlingo.i18n

import com.alessandro.openlingo.data.LinguaTarget
import org.junit.Assert.assertEquals
import org.junit.Test

class TraduttoreTest {
    @Test
    fun englishTranslatesExact() {
        Traduttore.lingua = "en"
        assertEquals("Accuracy", t("Accuratezza"))
        assertEquals("Next unit", t("Prossima unità"))
        assertEquals("Correct!", t("Corretto!"))
    }

    @Test
    fun italianPassthrough() {
        Traduttore.lingua = "it"
        assertEquals("Accuratezza", t("Accuratezza"))
        assertEquals("Prossima unità", t("Prossima unità"))
    }

    @Test
    fun interpolatedSchemi() {
        Traduttore.lingua = "en"
        assertEquals("12 words", t("12 parole"))
        assertEquals("Level A2", t("Livello A2"))
        assertEquals("Question 2 of 10", t("Domanda 2 di 10"))
        assertEquals("Score: 7/10", t("Punteggio: 7/10"))
    }

    @Test
    fun unknownReturnsInput() {
        Traduttore.lingua = "en"
        assertEquals("xyzzy", t("xyzzy"))
    }

    @Test
    fun tConLinguaPreservesPolishAndAdaptsTarget() {
        val precedente = Traduttore.lingua
        val francese = LinguaTarget("fr", "fr-FR", "francese", "French")
        try {
            Traduttore.lingua = "it"
            assertEquals("Ascolta la frase in tedesco:", tConLingua("Ascolta la frase in tedesco:"))
            assertEquals("Ascolta la frase in francese:", tConLingua("Ascolta la frase in tedesco:", francese))

            Traduttore.lingua = "en"
            assertEquals("Listen to the sentence in German:", tConLingua("Ascolta la frase in tedesco:"))
            assertEquals("Listen to the sentence in French:", tConLingua("Ascolta la frase in tedesco:", francese))
            assertEquals(
                "The German voice is not responding: check System settings → Text-to-speech.",
                tConLingua("La voce tedesca non risponde: controlla Impostazioni di sistema → Sintesi vocale.")
            )
            assertEquals(
                "The French voice is not responding: check System settings → Text-to-speech.",
                tConLingua("La voce tedesca non risponde: controlla Impostazioni di sistema → Sintesi vocale.", francese)
            )
        } finally {
            Traduttore.lingua = precedente
        }
    }
}
