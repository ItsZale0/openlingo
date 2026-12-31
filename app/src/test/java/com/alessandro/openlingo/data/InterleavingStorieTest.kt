package com.alessandro.openlingo.data

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Interleaving delle micro-storie (narrow reading): si alternano gli episodi
 * delle serie invece di leggerne due di fila della stessa serie.
 */
class InterleavingStorieTest {

    private fun storia(serie: String, episodio: Int): StoriaImmersione = StoriaImmersione(
        livello = "A1",
        serie = serie,
        episodio = episodio,
        titolo = "$serie $episodio",
        contesto = "",
        copertura = 95,
        minuti = 3,
        paroleChiave = emptyList(),
        frasi = emptyList(),
        domande = emptyList()
    )

    @Test
    fun `lista vuota resta vuota`() {
        assertEquals(emptyList<StoriaImmersione>(), InterleavingStorie.ordine(emptyList()))
    }

    @Test
    fun `una sola serie ordina per episodio crescente`() {
        val risultato = InterleavingStorie.ordine(listOf(storia("Lena", 2), storia("Lena", 1)))
        assertEquals(listOf("Lena 1", "Lena 2"), risultato.map { it.titolo })
    }

    @Test
    fun `due serie con due episodi si alternano`() {
        val risultato = InterleavingStorie.ordine(
            listOf(storia("Lena", 1), storia("Lena", 2), storia("Moritz", 1), storia("Moritz", 2))
        )
        assertEquals(
            listOf("Lena 1", "Moritz 1", "Lena 2", "Moritz 2"),
            risultato.map { it.titolo }
        )
    }

    @Test
    fun `serie di lunghezza diversa non perde ne duplica episodi`() {
        val risultato = InterleavingStorie.ordine(
            listOf(storia("Lena", 3), storia("Moritz", 1), storia("Lena", 1), storia("Lena", 2))
        )
        assertEquals(
            listOf("Lena 1", "Moritz 1", "Lena 2", "Lena 3"),
            risultato.map { it.titolo }
        )
    }

    @Test
    fun `storie reali A1 conservano tutti gli episodi`() {
        val originali = DidatticaImmersione.storie("A1")
        val ordinate = InterleavingStorie.ordine(originali)
        assertEquals(originali.size, ordinate.size)
        assertEquals(originali.toSet(), ordinate.toSet())
        // Una sola serie: gli episodi restano in ordine crescente.
        assertEquals(originali.sortedBy { it.episodio }.map { it.titolo }, ordinate.map { it.titolo })
    }

    @Test
    fun `indiceDaGiro avvolge positivo negativo e size zero`() {
        assertEquals(0, InterleavingStorie.indiceDaGiro(0, 2))
        assertEquals(1, InterleavingStorie.indiceDaGiro(3, 2))
        assertEquals(1, InterleavingStorie.indiceDaGiro(-1, 2))
        assertEquals(0, InterleavingStorie.indiceDaGiro(-4, 2))
        assertEquals(2, InterleavingStorie.indiceDaGiro(8, 3))
        assertEquals(1, InterleavingStorie.indiceDaGiro(7, 3))
        assertEquals(0, InterleavingStorie.indiceDaGiro(5, 0))
        assertEquals(0, InterleavingStorie.indiceDaGiro(-5, -1))
    }
}
