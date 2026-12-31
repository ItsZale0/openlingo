package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.LivelloCEFR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Traguardo multi-competenza: 60% in ciascuna delle 4 dimensioni. */
class ValutazioneTraguardoTest {

    private fun punteggi(
        lessico: Float = 70f,
        grammatica: Float = 75f,
        comprensione: Float = 80f,
        produzione: Float = 65f
    ) = CalcoloCompetenze.PunteggiCompetenze(
        lessico = lessico,
        grammatica = grammatica,
        comprensione = comprensione,
        produzione = produzione,
        livelloComplessivo = LivelloCEFR.A1
    )

    @Test
    fun `nessun traguardo per A0 B2 C1 e C2`() {
        listOf(LivelloCEFR.A0, LivelloCEFR.B2, LivelloCEFR.C1, LivelloCEFR.C2).forEach { livello ->
            assertNull(ValutazioneTraguardo.valuta(livello, punteggi()))
        }
    }

    @Test
    fun `quattro competenze sopra soglia superano il traguardo`() {
        val esito = ValutazioneTraguardo.valuta(LivelloCEFR.A1, punteggi(60f, 60f, 60f, 60f))
        assertNotNull(esito)
        assertTrue(esito!!.superato)
        assertEquals(emptyList<String>(), esito.competenzeMancanti)
        assertEquals(60f, esito.punteggioMedio, 0.0001f)
        assertEquals("mini-a1", esito.certificazione.id)
    }

    @Test
    fun `una competenza sotto soglia segnala solo quella`() {
        val esito = ValutazioneTraguardo.valuta(
            LivelloCEFR.A2,
            punteggi(lessico = 80f, grammatica = 75f, comprensione = 70f, produzione = 40f)
        )
        assertNotNull(esito)
        assertFalse(esito!!.superato)
        assertEquals(listOf("Produzione"), esito.competenzeMancanti)
        assertEquals(66.25f, esito.punteggioMedio, 0.0001f)
    }

    @Test
    fun `competenze mancanti restano nellordine Lessico Grammatica Comprensione Produzione`() {
        val esito = ValutazioneTraguardo.valuta(
            LivelloCEFR.B1,
            punteggi(lessico = 10f, grammatica = 20f, comprensione = 90f, produzione = 30f)
        )!!
        assertEquals(
            listOf("Lessico", "Grammatica", "Produzione"),
            esito.competenzeMancanti
        )
        assertEquals(37.5f, esito.punteggioMedio, 0.0001f)
    }

    @Test
    fun `titoli dei traguardi A1 A2 B1`() {
        assertEquals(
            listOf("Traguardo A1", "Traguardo A2", "Traguardo B1"),
            listOf(LivelloCEFR.A1, LivelloCEFR.A2, LivelloCEFR.B1).map { livello ->
                ValutazioneTraguardo.valuta(livello, punteggi())!!.certificazione.titolo
            }
        )
    }
}
