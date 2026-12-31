package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.RotazioneUnita
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Calibrazione 85%: la difficoltà sale se lo studente è già preciso, scende se
 * fatica, e resta stabile nella banda operativa. La sessione successiva pesca
 * esercizi vicini al livello calibrato senza rompere i tetti esistenti.
 */
class CalibrazioneEserciziTest {

    @Test
    fun `accuratezza vuota e nulla e meta`() {
        assertNull(CalibrazioneEsercizi.accuratezza(emptyList()))
        assertEquals(0.5f, CalibrazioneEsercizi.accuratezza(listOf(true, false))!!, 0.0001f)
        assertEquals(1f, CalibrazioneEsercizi.accuratezza(List(7) { true })!!, 0.0001f)
    }

    @Test
    fun `sotto il campione minimo il livello non cambia`() {
        assertEquals(3, CalibrazioneEsercizi.livelloSuccessivo(3, List(4) { true }))
        assertEquals(3, CalibrazioneEsercizi.livelloSuccessivo(3, List(4) { false }))
    }

    @Test
    fun `cinque corretti alzano di uno e il livello massimo resta massimo`() {
        assertEquals(4, CalibrazioneEsercizi.livelloSuccessivo(3, List(5) { true }))
        assertEquals(
            DifficoltaEsercizi.MASSIMA,
            CalibrazioneEsercizi.livelloSuccessivo(6, List(5) { true })
        )
    }

    @Test
    fun `accuratezza bassa abbassa di uno e il livello minimo resta minimo`() {
        assertEquals(2, CalibrazioneEsercizi.livelloSuccessivo(3, List(5) { false }))
        assertEquals(2, CalibrazioneEsercizi.livelloSuccessivo(3, listOf(true, true, false, false, false)))
        assertEquals(
            DifficoltaEsercizi.MINIMA,
            CalibrazioneEsercizi.livelloSuccessivo(1, List(5) { false })
        )
    }

    @Test
    fun `accuratezza nella banda centrale lascia il livello invariato`() {
        assertEquals(3, CalibrazioneEsercizi.livelloSuccessivo(3, listOf(true, true, true, true, false)))
        assertEquals(3, CalibrazioneEsercizi.livelloSuccessivo(3, List(8) { true } + List(2) { false }))
    }

    @Test
    fun `la finestra di dieci fa uscire gli esiti vecchi`() {
        val vecchi = List(5) { false } + List(5) { true } // 0.50 -> scende
        assertEquals(2, CalibrazioneEsercizi.livelloSuccessivo(3, vecchi))
        val aggiornati = vecchi + List(10) { true } // ultimi 10 tutti corretti -> sale
        assertEquals(4, CalibrazioneEsercizi.livelloSuccessivo(3, aggiornati))
    }

    @Test
    fun `registra limita la cronologia a dieci e restituisce il nuovo livello`() {
        val (livello, esiti) = CalibrazioneEsercizi.registra(
            livelloAttuale = 3,
            esitiRecenti = List(8) { false },
            nuoviEsiti = List(5) { true }
        )
        assertEquals(CalibrazioneEsercizi.FINESTRA, esiti.size)
        assertEquals(2, livello) // 5 corretti su 10 = 0.50 -> scende
        assertTrue(esiti.take(5).all { !it })
        assertTrue(esiti.takeLast(5).all { it })
    }

    @Test
    fun `fascia resta compresa tra uno e sei`() {
        assertEquals(1..3, CalibrazioneEsercizi.fascia(2))
        assertEquals(1..2, CalibrazioneEsercizi.fascia(1))
        assertEquals(5..6, CalibrazioneEsercizi.fascia(6))
    }

    @Test
    fun `rotazione senza esiti mantiene il comportamento precedente`() {
        val u = GrammaticaSyllabus.unita.first { it.esercizi.size >= 12 }
        val banco = SessioneLezione.banco(u)
        val prima = SessioneLezione.nuovaSessione(banco, RotazioneUnita(), seme = 123456)
        val identica = SessioneLezione.nuovaSessione(
            banco,
            RotazioneUnita(livelloCalibrato = 6),
            seme = 123456
        )
        assertEquals(prima.esercizi.map { it.id }, identica.esercizi.map { it.id })
        assertEquals(CalibrazioneEsercizi.LIVELLO_INIZIALE, prima.rotazione.livelloCalibrato)
        assertTrue(prima.rotazione.esitiRecenti.isEmpty())
    }

    @Test
    fun `livello calibrato alto pesca esercizi piu difficili su una unita reale`() {
        val u = GrammaticaSyllabus.unita.first { it.esercizi.size >= 12 }
        val banco = SessioneLezione.banco(u)
        val esiti = List(5) { true }
        val punteggi = { livello: Int ->
            (1..10).sumOf { seme ->
                val sessione = SessioneLezione.nuovaSessione(
                    banco = banco,
                    rotazione = RotazioneUnita(livelloCalibrato = livello, esitiRecenti = esiti),
                    seme = seme
                )
                sessione.esercizi.sumOf { DifficoltaEsercizi.punteggio(it) }
            }
        }
        val sommaAlta = punteggi(5)
        val sommaBassa = punteggi(1)
        assertTrue(
            "Somma punteggi con livello 5 ($sommaAlta) < livello 1 ($sommaBassa)",
            sommaAlta >= sommaBassa
        )
        val sessioneAlta = SessioneLezione.nuovaSessione(
            banco,
            RotazioneUnita(livelloCalibrato = 5, esitiRecenti = esiti),
            seme = 7
        )
        assertTrue(
            "Nessun esercizio di difficoltà >= 4 nel livello 5",
            sessioneAlta.esercizi.any { DifficoltaEsercizi.punteggio(it) >= 4 }
        )
    }

    @Test
    fun `livello calibrato seleziona i punteggi vicini al bersaglio in modo deterministico`() {
        // Banco controllato: 12 scelte multiple con punteggi 1..5 (nessuna
        // produzione), così i tetti non possono mascherare la calibrazione.
        val banco = (1..12).map { i ->
            val domanda = when (i % 4) {
                1 -> "A?"
                2 -> "Una domanda un po' piu' lunga per salire di punto?"
                3 -> "A? ${"x".repeat(20)}"
                else -> "A? ${"x".repeat(60)}"
            }
            val corretta = when (i % 4) {
                0 -> "ein alter Mann geht langsam"
                2 -> "zwei Worte"
                else -> "a"
            }
            val opzioni = if (i % 3 == 0) {
                listOf(corretta, "b", "c", "d", "e")
            } else {
                listOf(corretta, "b")
            }
            EsercizioUnita(
                id = "c$i",
                tipo = TipoEsercizioGrammatica.SCELTA_MULTIPLA,
                domanda = domanda,
                opzioni = opzioni,
                rispostaCorretta = 0
            )
        }
        val esiti = List(5) { true }
        val alta = SessioneLezione.nuovaSessione(
            banco,
            RotazioneUnita(livelloCalibrato = 5, esitiRecenti = esiti),
            seme = 42
        )
        val bassa = SessioneLezione.nuovaSessione(
            banco,
            RotazioneUnita(livelloCalibrato = 1, esitiRecenti = esiti),
            seme = 42
        )
        val ripetuta = SessioneLezione.nuovaSessione(
            banco,
            RotazioneUnita(livelloCalibrato = 5, esitiRecenti = esiti),
            seme = 42
        )
        assertEquals(alta.esercizi.map { it.id }, ripetuta.esercizi.map { it.id })
        val sommaAlta = alta.esercizi.sumOf { DifficoltaEsercizi.punteggio(it) }
        val sommaBassa = bassa.esercizi.sumOf { DifficoltaEsercizi.punteggio(it) }
        assertTrue(
            "Livello 5 ($sommaAlta) dovrebbe superare livello 1 ($sommaBassa)",
            sommaAlta > sommaBassa
        )
        assertTrue(
            "Il livello 5 deve includere almeno un esercizio di punteggio >= 4",
            alta.esercizi.any { DifficoltaEsercizi.punteggio(it) >= 4 }
        )
    }
}
