package com.alessandro.openlingo.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * I suoni di verifica devono essere brevi, privi di clic e non punitivi.
 * Questi test proteggono la sintesi PCM senza dipendere dall'audio di Android.
 */
class ToniFeedbackTest {

    @Test
    fun `i suoni durano meno di 200 millisecondi`() {
        listOf(true, false).forEach { corretto ->
            val campioni = ToniFeedback.campioni(corretto)
            val ms = campioni.size * 1000L / ToniFeedback.FREQUENZA_CAMPIONAMENTO
            assertTrue("Suono troppo lento ($ms ms)", ms in 50..200)
        }
    }

    @Test
    fun `fade in e fade out evitano clic`() {
        listOf(true, false).forEach { corretto ->
            val campioni = ToniFeedback.campioni(corretto)
            assertTrue(abs(campioni.first().toInt()) < 400)
            assertTrue(abs(campioni.last().toInt()) < 400)
            assertTrue("Il suono deve essere udibile", campioni.maxOf { abs(it.toInt()) } > 2000)
        }
    }

    @Test
    fun `il suono di errore e piu breve e meno intenso`() {
        val giusto = ToniFeedback.campioni(true)
        val sbagliato = ToniFeedback.campioni(false)
        assertTrue(giusto.size > sbagliato.size)
        assertTrue(
            giusto.maxOf { abs(it.toInt()) } > sbagliato.maxOf { abs(it.toInt()) }
        )
    }

    @Test
    fun `la sintesi e deterministica`() {
        assertEquals(
            ToniFeedback.campioni(true).toList(),
            ToniFeedback.campioni(true).toList()
        )
    }
}
