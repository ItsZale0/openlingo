package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.DiscriminazioneUdito.EsitoAscolto
import com.alessandro.openlingo.data.local.ProfiloStato
import com.alessandro.openlingo.data.local.RipassoLogEntity
import com.alessandro.openlingo.data.local.ShadowingEsito
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifica la stima locale del tempo utile da eventi reali (Fase 5). */
class TempoUtileTest {

    @Test
    fun `nessun evento dà ripartizione vuota`() {
        val r = TempoUtile.calcola(0, 0, 0, 0)
        assertEquals(0, r.secondiRetrieval)
        assertEquals(0, r.secondiAscolto)
        assertEquals(0, r.secondiProduzione)
        assertEquals(0, r.minutiRetrieval)
        assertEquals(0, r.minutiAscolto)
        assertEquals(0, r.minutiProduzione)
        assertEquals(0, r.minutiUtili)
        assertFalse(r.haDati)
    }

    @Test
    fun `conteggi negativi sono portati a zero`() {
        val r = TempoUtile.calcola(-5, -3, -10, -2)
        assertEquals(TempoUtile.calcola(0, 0, 0, 0), r)
        assertFalse(r.haDati)
    }

    @Test
    fun `trenta ripassi valgono dieci minuti di recupero`() {
        val r = TempoUtile.calcola(ripassi = 30, ripetizioniShadowing = 0, proveAscolto = 0, produzioni = 0)
        assertEquals(30 * TempoUtile.SECONDI_RIPASSO, r.secondiRetrieval)
        assertEquals(10, r.minutiRetrieval)
        assertEquals(0, r.minutiAscolto)
        assertEquals(0, r.minutiProduzione)
        assertEquals(10, r.minutiUtili)
        assertTrue(r.haDati)
    }

    @Test
    fun `dieci ripetizioni di shadowing valgono due minuti di ascolto`() {
        val r = TempoUtile.calcola(0, ripetizioniShadowing = 10, proveAscolto = 0, produzioni = 0)
        assertEquals(10 * TempoUtile.SECONDI_SHADOWING, r.secondiAscolto)
        assertEquals(2, r.minutiAscolto)
        assertEquals(2, r.minutiUtili)
    }

    @Test
    fun `quindici prove HVPT valgono due minuti di ascolto`() {
        val r = TempoUtile.calcola(0, 0, proveAscolto = 15, produzioni = 0)
        assertEquals(15 * TempoUtile.SECONDI_PROVA_ASCOLTO, r.secondiAscolto)
        assertEquals(2, r.minutiAscolto)
        assertEquals(2, r.minutiUtili)
    }

    @Test
    fun `due produzioni valutate valgono tre minuti di produzione`() {
        val r = TempoUtile.calcola(0, 0, 0, produzioni = 2)
        assertEquals(2 * TempoUtile.SECONDI_PRODUZIONE, r.secondiProduzione)
        assertEquals(3, r.minutiProduzione)
        assertEquals(3, r.minutiUtili)
    }

    @Test
    fun `i minuti totali dividono la somma dei secondi senza troncare ogni evento`() {
        // 2 ripassi (40 s) + 1 shadowing (12 s) + 1 prova (8 s) = 60 s = 1 minuto,
        // mentre la somma dei minuti troncati per blocco sarebbe 0.
        val r = TempoUtile.calcola(2, 1, 1, 0)
        assertEquals(0, r.minutiRetrieval)
        assertEquals(0, r.minutiAscolto)
        assertEquals(0, r.minutiProduzione)
        assertEquals(1, r.minutiUtili)
    }

    @Test
    fun `daProfilo somma gli eventi reali e limita lo shadowing per frase`() {
        val stato = ProfiloStato(
            ripassiLog = listOf(
                RipassoLogEntity("a", 1L, true),
                RipassoLogEntity("b", 2L, false),
                RipassoLogEntity("c", 3L, true)
            ),
            shadowing = mapOf(
                "a" to ShadowingEsito(ripetizioni = 5),
                "b" to ShadowingEsito(ripetizioni = 2)
            ),
            sessioniAscolto = listOf(EsitoAscolto(12, 9))
        )
        val r = TempoUtile.daProfilo(stato, produzioniValutate = 1)
        assertEquals(TempoUtile.calcola(3, 3 + 2, 12, 1), r)
        assertEquals(1, r.minutiRetrieval)
        assertEquals(2, r.minutiAscolto)
        assertEquals(1, r.minutiProduzione)
        assertEquals(5, r.minutiUtili)
    }

    @Test
    fun `daProfilo con stato vuoto non segnala dati`() {
        assertFalse(TempoUtile.daProfilo(ProfiloStato(), 0).haDati)
    }
}
