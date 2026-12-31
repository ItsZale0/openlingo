package com.alessandro.openlingo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Recupero in-sessione a spacing crescente: gli errori tornano nella coda
 * dopo 2 e 4 altre domande, con un limite di tentativi, e non alterano
 * l'esito del primo tentativo.
 */
class RecuperoInSessioneTest {

    @Test
    fun nuovaSequenza_vuotaOCrescente() {
        assertEquals(emptyList<Int>(), RecuperoInSessione.nuovaSequenza(0))
        assertEquals(emptyList<Int>(), RecuperoInSessione.nuovaSequenza(-3))
        assertEquals(listOf(0, 1, 2, 3, 4), RecuperoInSessione.nuovaSequenza(5))
    }

    @Test
    fun primo_soloAllaPrimaOccorrenza() {
        val sequenza = RecuperoInSessione.registra(RecuperoInSessione.nuovaSequenza(6), 0, corretta = false)
        assertEquals(listOf(0, 1, 2, 0, 3, 4, 5), sequenza)
        assertTrue(RecuperoInSessione.primo(sequenza, 0))
        assertTrue(RecuperoInSessione.primo(sequenza, 1))
        assertFalse(RecuperoInSessione.primo(sequenza, 3))
        assertFalse(RecuperoInSessione.primo(sequenza, -1))
        assertFalse(RecuperoInSessione.primo(sequenza, sequenza.size))
    }

    @Test
    fun finita_quandoPosizioneSuperaLaCoda() {
        val sequenza = listOf(0, 1, 2)
        assertFalse(RecuperoInSessione.finita(sequenza, 2))
        assertTrue(RecuperoInSessione.finita(sequenza, 3))
        assertTrue(RecuperoInSessione.finita(emptyList(), 0))
    }

    @Test
    fun corretta_lasciaLaCodaInvariata() {
        val sequenza = RecuperoInSessione.nuovaSequenza(6)
        assertEquals(sequenza, RecuperoInSessione.registra(sequenza, 0, corretta = true))
    }

    @Test
    fun errataAllInizio_tornaDopoDueDomande() {
        val sequenza = RecuperoInSessione.nuovaSequenza(6)
        assertEquals(
            listOf(0, 1, 2, 0, 3, 4, 5),
            RecuperoInSessione.registra(sequenza, 0, corretta = false)
        )
    }

    @Test
    fun errataInFondo_inserisceInCoda() {
        val sequenza = RecuperoInSessione.nuovaSequenza(6)
        assertEquals(
            listOf(0, 1, 2, 3, 4, 5, 5),
            RecuperoInSessione.registra(sequenza, 5, corretta = false)
        )
    }

    @Test
    fun secondoErrore_usaSpacingQuattro() {
        var sequenza = RecuperoInSessione.nuovaSequenza(10)
        sequenza = RecuperoInSessione.registra(sequenza, 0, corretta = false)
        assertEquals(listOf(0, 1, 2, 0, 3, 4, 5, 6, 7, 8, 9), sequenza)
        sequenza = RecuperoInSessione.registra(sequenza, 3, corretta = false)
        assertEquals(listOf(0, 1, 2, 0, 3, 4, 5, 6, 0, 7, 8, 9), sequenza)
    }

    @Test
    fun terzoErrore_nonInserisceOltreILimite() {
        var sequenza = RecuperoInSessione.nuovaSequenza(10)
        sequenza = RecuperoInSessione.registra(sequenza, 0, corretta = false)
        sequenza = RecuperoInSessione.registra(sequenza, 3, corretta = false)
        assertEquals(RecuperoInSessione.TENTATIVI_MASSIMI, sequenza.count { it == 0 })
        assertEquals(
            sequenza,
            RecuperoInSessione.registra(sequenza, 8, corretta = false)
        )
    }

    @Test
    fun intervalliVuoti_fallbackASpacingDue() {
        val sequenza = RecuperoInSessione.nuovaSequenza(6)
        assertEquals(
            listOf(0, 1, 2, 0, 3, 4, 5),
            RecuperoInSessione.registra(sequenza, 0, corretta = false, intervalli = emptyList())
        )
    }

    @Test
    fun posizioneFuoriRange_laCodaRestaInvariata() {
        val sequenza = RecuperoInSessione.nuovaSequenza(6)
        assertEquals(sequenza, RecuperoInSessione.registra(sequenza, -1, corretta = false))
        assertEquals(sequenza, RecuperoInSessione.registra(sequenza, 6, corretta = false))
    }
}
