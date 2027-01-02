package com.alessandro.openlingo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpzioniQuizTest {

    private val opzioni = listOf("der", "die", "das", "den")

    @Test
    fun `permutazione conserva dimensione e multiset`() {
        for (seme in 0 until 50) {
            val mescolate = OpzioniQuiz.mescola(opzioni, 2, "domanda-$seme")
            assertEquals(opzioni.size, mescolate.opzioni.size)
            assertEquals(opzioni.sorted(), mescolate.opzioni.sorted())
            assertTrue(mescolate.corretta in mescolate.opzioni.indices)
        }
    }

    @Test
    fun `indice remappato punta sempre al testo corretto originale`() {
        for (corretta in opzioni.indices) {
            for (seme in 0 until 30) {
                val mescolate = OpzioniQuiz.mescola(opzioni, corretta, "q-$seme")
                assertEquals(opzioni[corretta], mescolate.opzioni[mescolate.corretta])
            }
        }
    }

    @Test
    fun `stesso seme da stesso ordine e diversi semi possono differire`() {
        val primo = OpzioniQuiz.mescola(opzioni, 0, "domanda-1")
        val secondo = OpzioniQuiz.mescola(opzioni, 0, "domanda-1")
        assertEquals(primo, secondo)

        val ordini = (0 until 20).map { OpzioniQuiz.mescola(opzioni, 0, "domanda-$it").opzioni }.toSet()
        assertTrue("Semi diversi devono poter produrre ordini diversi", ordini.size > 1)
    }

    @Test
    fun `lista vuota o con una sola opzione`() {
        val vuota = OpzioniQuiz.mescola(emptyList(), 3, "vuota")
        assertEquals(emptyList<String>(), vuota.opzioni)
        assertEquals(0, vuota.corretta)

        val singola = OpzioniQuiz.mescola(listOf("unica"), 7, "singola")
        assertEquals(listOf("unica"), singola.opzioni)
        assertEquals(0, singola.corretta)
    }

    @Test
    fun `indice corretto fuori range non fa crashare e usa 0`() {
        for (corretta in listOf(-5, -1, 4, 99)) {
            val mescolate = OpzioniQuiz.mescola(opzioni, corretta, "fuori-range-$corretta")
            assertEquals(opzioni[0], mescolate.opzioni[mescolate.corretta])
            assertTrue(mescolate.corretta in mescolate.opzioni.indices)
        }
    }

    @Test
    fun `su 100 semi la risposta corretta non resta sempre in posizione zero`() {
        val posizioni = (0 until 100).map { OpzioniQuiz.mescola(opzioni, 0, "seme-$it").corretta }
        for (indice in opzioni.indices) {
            assertTrue(
                "Nessuna occorrenza della posizione $indice su 100 semi",
                posizioni.count { it == indice } > 0
            )
        }
        assertNotEquals(100, posizioni.count { it == 0 })
    }
}
