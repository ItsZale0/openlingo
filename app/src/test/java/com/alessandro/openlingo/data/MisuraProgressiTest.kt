package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.LivelloCEFR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Verifica la misura pre/post delle quattro competenze (Fase 5). */
class MisuraProgressiTest {

    private fun punteggi(
        lessico: Float,
        grammatica: Float,
        comprensione: Float,
        produzione: Float,
        livello: LivelloCEFR = LivelloCEFR.A2
    ) = CalcoloCompetenze.PunteggiCompetenze(
        lessico = lessico,
        grammatica = grammatica,
        comprensione = comprensione,
        produzione = produzione,
        livelloComplessivo = livello
    )

    @Test
    fun `daCompetenze arrotonda i valori e conserva il codice del livello`() {
        val m = MisuraProgressi.daCompetenze(
            punteggi(42.4f, 67.6f, 58.5f, 71.2f, LivelloCEFR.B1),
            now = 1_700_000_000_000L
        )
        assertEquals(1_700_000_000_000L, m.data)
        assertEquals("B1", m.livello)
        assertEquals(42, m.lessico)
        assertEquals(68, m.grammatica)
        assertEquals(59, m.comprensione)
        assertEquals(71, m.produzione)
    }

    @Test
    fun `daCompetenze limita i punteggi fuori da 0-100`() {
        val m = MisuraProgressi.daCompetenze(
            punteggi(-12f, 150f, 0f, 100f),
            now = 0L
        )
        assertEquals(0, m.lessico)
        assertEquals(100, m.grammatica)
        assertEquals(0, m.comprensione)
        assertEquals(100, m.produzione)
    }

    @Test
    fun `confronto calcola i delta e i giorni trascorsi`() {
        val iniziale = MisuraProgressi.EsitoMisura(0L, "A1", 30, 40, 50, 20)
        val finale = MisuraProgressi.EsitoMisura(3 * 86_400_000L, "A2", 55, 35, 70, 60)
        val c = MisuraProgressi.confronto(iniziale, finale)
        assertEquals(iniziale, c.iniziale)
        assertEquals(finale, c.finale)
        assertEquals(3L, c.giorni)
        assertEquals(3L, c.giorniTrascorsi)
        assertEquals(25, c.deltaLessico)
        assertEquals(-5, c.deltaGrammatica)
        assertEquals(20, c.deltaComprensione)
        assertEquals(40, c.deltaProduzione)
        assertEquals((30 + 40 + 50 + 20) / 4, c.mediaIniziale)
        assertEquals((55 + 35 + 70 + 60) / 4, c.mediaFinale)
    }

    @Test
    fun `confronto non restituisce giorni negativi se le date sono invertite`() {
        val a = MisuraProgressi.EsitoMisura(10 * 86_400_000L, "A1", 10, 10, 10, 10)
        val b = MisuraProgressi.EsitoMisura(0L, "A1", 20, 20, 20, 20)
        assertEquals(0L, MisuraProgressi.confronto(a, b).giorni)
    }

    @Test
    fun `daLista richiede almeno due misure e usa la prima e l ultima`() {
        assertNull(MisuraProgressi.daLista(emptyList()))
        val sola = MisuraProgressi.EsitoMisura(0L, "A1", 10, 10, 10, 10)
        assertNull(MisuraProgressi.daLista(listOf(sola)))
        val media = MisuraProgressi.EsitoMisura(86_400_000L, "A1", 20, 20, 20, 20)
        val ultima = MisuraProgressi.EsitoMisura(2 * 86_400_000L, "A2", 40, 40, 40, 40)
        val c = MisuraProgressi.daLista(listOf(sola, media, ultima))
        assertNotNull(c)
        assertEquals(sola, c!!.iniziale)
        assertEquals(ultima, c.finale)
        assertEquals(2L, c.giorni)
    }
}
