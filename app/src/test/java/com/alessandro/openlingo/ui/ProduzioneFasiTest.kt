package com.alessandro.openlingo.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Guardia contro la regressione di ProduzioneScreen: il riepilogo finale
 * ("Punteggio: ..." / "Fatto") non deve mai comparire mentre e' attiva una
 * domanda, neppure prima della prima risposta.
 */
class ProduzioneFasiTest {

    @Test
    fun `domanda attiva non mostra il riepilogo finale`() {
        assertEquals(
            FaseProduzione.DOMANDA,
            faseProduzione(caricato = true, completato = false, elencoSize = 4, indice = 0)
        )
        assertEquals(
            FaseProduzione.DOMANDA,
            faseProduzione(caricato = true, completato = false, elencoSize = 4, indice = 3)
        )
    }

    @Test
    fun `riepilogo solo dopo il completamento`() {
        assertEquals(
            FaseProduzione.RIEPILOGO,
            faseProduzione(caricato = true, completato = true, elencoSize = 4, indice = 3)
        )
        assertEquals(
            FaseProduzione.RIEPILOGO,
            faseProduzione(caricato = true, completato = true, elencoSize = 0, indice = 0)
        )
    }

    @Test
    fun `stato vuoto e caricamento restano distinti`() {
        assertEquals(
            FaseProduzione.VUOTO,
            faseProduzione(caricato = true, completato = false, elencoSize = 0, indice = 0)
        )
        assertEquals(
            FaseProduzione.CARICAMENTO,
            faseProduzione(caricato = false, completato = false, elencoSize = 0, indice = 0)
        )
        assertEquals(
            FaseProduzione.CARICAMENTO,
            faseProduzione(caricato = true, completato = false, elencoSize = 4, indice = -1)
        )
        assertEquals(
            FaseProduzione.CARICAMENTO,
            faseProduzione(caricato = true, completato = false, elencoSize = 4, indice = 4)
        )
    }
}
