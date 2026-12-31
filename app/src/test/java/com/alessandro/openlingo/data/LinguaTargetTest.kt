package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.ProfiloConfig
import com.alessandro.openlingo.data.local.TipoProfilo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Fase 5: punto unico per la lingua target di TTS/ASR/prompt. */
class LinguaTargetTest {

    @Test
    fun `predefinita e tedesco con locale German`() {
        val de = LingueTarget.PREDEFINITA
        assertEquals("de", de.codice)
        assertEquals("de-DE", de.tag)
        assertEquals("tedesco", de.nomeItaliano)
        assertEquals("German", de.nomeInglese)
        assertEquals("de", de.locale.language)
        assertEquals(Locale.GERMAN, de.locale)
    }

    @Test
    fun `perCodice risolve caso e spazi`() {
        assertEquals(LingueTarget.PREDEFINITA, LingueTarget.perCodice("de"))
        assertEquals(LingueTarget.PREDEFINITA, LingueTarget.perCodice("DE"))
        assertEquals(LingueTarget.PREDEFINITA, LingueTarget.perCodice("  de  "))
    }

    @Test
    fun `perCodice fa fallback alla predefinita`() {
        assertEquals(LingueTarget.PREDEFINITA, LingueTarget.perCodice(null))
        assertEquals(LingueTarget.PREDEFINITA, LingueTarget.perCodice("xx"))
        assertEquals(LingueTarget.PREDEFINITA, LingueTarget.perCodice(""))
    }

    @Test
    fun `disponibili contiene la predefinita e il profilo parte dal tedesco`() {
        assertTrue(LingueTarget.DISPONIBILI.isNotEmpty())
        assertTrue(LingueTarget.DISPONIBILI.contains(LingueTarget.PREDEFINITA))

        val profilo = ProfiloConfig(TipoProfilo.EMMA, "Prova")
        assertEquals("de", profilo.linguaTarget)
        assertEquals(LingueTarget.PREDEFINITA, LingueTarget.perCodice(profilo.linguaTarget))
        assertFalse(LingueTarget.DISPONIBILI.isEmpty())
    }
}
