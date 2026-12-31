package com.alessandro.openlingo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** HVPT tedesco: sessioni deterministiche, voci multiple, ripasso degli errori. */
class DiscriminazioneUditoTest {

    @Test
    fun `sessione ha 12 prove deterministiche per lo stesso seme`() {
        val a = DiscriminazioneUdito.sessioni(seme = 2025)
        val b = DiscriminazioneUdito.sessioni(seme = 2025)
        assertEquals(12, a.size)
        assertEquals(a, b)
        assertTrue(DiscriminazioneUdito.sessioni(seme = 2026) != a)
    }

    @Test
    fun `ogni prova ha bersaglio e alternativa distinti della stessa coppia`() {
        DiscriminazioneUdito.sessioni(seme = 11).forEach { prova ->
            assertTrue(prova.bersaglio == prova.coppia.a || prova.bersaglio == prova.coppia.b)
            val attesa = if (prova.bersaglio == prova.coppia.a) prova.coppia.b else prova.coppia.a
            assertEquals(attesa, prova.alternativa)
            assertTrue(prova.id.startsWith("${prova.coppia.a}-${prova.coppia.b}-"))
        }
    }

    @Test
    fun `le prove usano piu voci del profilo e bersagli bilanciati`() {
        val sessione = DiscriminazioneUdito.sessioni(seme = 7)
        assertTrue(sessione.map { it.voce }.toSet().size > 1)
        assertTrue(sessione.all { it.voce in DiscriminazioneUdito.voci })
        val a = sessione.count { it.bersaglio == it.coppia.a }
        val b = sessione.count { it.bersaglio == it.coppia.b }
        assertTrue("Bersagli sbilanciati: $a vs $b", kotlin.math.abs(a - b) <= 2)
    }

    @Test
    fun `sessione copre tutte le coppie quando richieste quanto il catalogo`() {
        val sessione = DiscriminazioneUdito.sessioni(
            coppie = Pronuncia.coppie,
            seme = 3,
            quante = Pronuncia.coppie.size
        )
        assertEquals(Pronuncia.coppie.size, sessione.size)
        assertEquals(Pronuncia.coppie.toSet(), sessione.map { it.coppia }.toSet())
    }

    @Test
    fun `esito calcola l accuratezza e gestisce lista vuota`() {
        assertEquals(0f, DiscriminazioneUdito.esito(emptyList()).accuratezza, 0.0001f)
        val esito = DiscriminazioneUdito.esito(listOf(true, false, true, true))
        assertEquals(4, esito.prove)
        assertEquals(3, esito.corrette)
        assertEquals(0.75f, esito.accuratezza, 0.0001f)
    }

    @Test
    fun `giusta riconosce solo il bersaglio`() {
        val prova = DiscriminazioneUdito.sessioni(seme = 11).first()
        assertTrue(DiscriminazioneUdito.giusta(prova, prova.bersaglio))
        assertTrue(!DiscriminazioneUdito.giusta(prova, prova.alternativa))
    }

    @Test
    fun `ripassoErrori cambia voce e conserva coppia e bersaglio`() {
        val sbagliate = DiscriminazioneUdito.sessioni(seme = 11).filter { it.bersaglio == it.coppia.a }.take(4)
        val ripasso = DiscriminazioneUdito.ripassoErrori(sbagliate, seme = 7)
        assertEquals(sbagliate.size, ripasso.size)
        assertEquals(DiscriminazioneUdito.ripassoErrori(sbagliate, seme = 7), ripasso)
        sbagliate.zip(ripasso).forEach { (originale, rip) ->
            assertEquals(originale.coppia, rip.coppia)
            assertEquals(originale.bersaglio, rip.bersaglio)
            assertEquals(originale.alternativa, rip.alternativa)
            assertTrue(rip.voce != originale.voce)
            assertTrue(rip.voce in DiscriminazioneUdito.voci)
            assertTrue(rip.id.endsWith("-rip"))
        }
    }

    @Test
    fun `sessioni vuote per nessuna coppia o quante non positivo`() {
        assertTrue(DiscriminazioneUdito.sessioni(seme = 1, quante = 0).isEmpty())
        assertTrue(DiscriminazioneUdito.sessioni(seme = 1, quante = -3).isEmpty())
        assertTrue(DiscriminazioneUdito.sessioni(coppie = emptyList(), seme = 1).isEmpty())
    }
}
