package com.alessandro.openlingo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fusione degli errori di produzione scritta nel quaderno SRS: nessun
 * duplicato per chiave, scadenza riavviata a 24 ore, limite massimo di 300 schede.
 */
class ErroriProduzioneTest {

    private val GIORNO_MS = 24L * 60L * 60L * 1000L

    @Test
    fun nuovoErrore_vieneAccodatoConScadenzaADomani() {
        val nuovo = ErroriSRS.nuovo(
            tipo = "produzione",
            domanda = "ich lerne Deutch",
            rispostaCorretta = "ich lerne Deutsch",
            rispostaData = "ich lerne Deutch",
            spiegazione = "Deutsch si scrive con tz",
            livello = "A1",
            now = 1_000L
        )
        val aggiornati = ErroriProduzione.aggiungiErrore(emptyList(), nuovo)
        assertEquals(listOf(nuovo), aggiornati)
        assertEquals(1, aggiornati.single().intervalloGiorni)
        assertEquals(1_000L + GIORNO_MS, aggiornati.single().prossimaRipasso)
        assertFalse(aggiornati.single().risolto)
    }

    @Test
    fun chiaveDuplicata_aggiornaSenzaDuplicareEAzzeraLaScadenza() {
        val primo = ErroriSRS.nuovo(
            tipo = "produzione",
            domanda = "ich lerne Deutch",
            rispostaCorretta = "ich lerne Deutsch",
            rispostaData = "ich lerne Deutch",
            spiegazione = "",
            livello = "A1",
            now = 1_000L
        )
        var scheda = primo
        repeat(5) { scheda = ErroriSRS.rispondi(scheda, saputo = true, now = 2_000L + it) }
        assertTrue(scheda.risolto)

        val ricomparsa = ErroriSRS.nuovo(
            tipo = "produzione",
            domanda = "Ich lerne Deutch.",
            rispostaCorretta = "Ich lerne Deutsch.",
            rispostaData = "Ich lerne Deutch.",
            spiegazione = "Attenzione a Deutsch",
            livello = "A1",
            now = 10_000L
        )
        val aggiornati = ErroriProduzione.aggiungiErrore(listOf(scheda), ricomparsa)
        assertEquals(1, aggiornati.size)
        val esito = aggiornati.single()
        assertEquals(scheda.id, esito.id)
        assertEquals(ricomparsa.rispostaData, esito.rispostaData)
        assertEquals("Attenzione a Deutsch", esito.spiegazione)
        assertEquals(0, esito.ripetizioni)
        assertEquals(1, esito.intervalloGiorni)
        assertEquals(10_000L + GIORNO_MS, esito.prossimaRipasso)
        assertFalse(esito.risolto)
    }

    @Test
    fun limiteErrori_nonSuperaTrecentoSchede() {
        val esistenti = (0 until ErroriProduzione.LIMITE_ERRORI).map { i ->
            ErroriSRS.nuovo(
                tipo = "produzione",
                domanda = "domanda $i",
                rispostaCorretta = "risposta $i",
                now = 1_000L
            )
        }
        val aggiunto = ErroriSRS.nuovo(
            tipo = "produzione",
            domanda = "domanda nuova",
            rispostaCorretta = "risposta nuova",
            now = 2_000L
        )
        val aggiornati = ErroriProduzione.aggiungiErrore(esistenti, aggiunto)
        assertEquals(ErroriProduzione.LIMITE_ERRORI, aggiornati.size)
        assertEquals(aggiunto, aggiornati.last())
        assertEquals("domanda 1", aggiornati.first().domanda)
    }
}
