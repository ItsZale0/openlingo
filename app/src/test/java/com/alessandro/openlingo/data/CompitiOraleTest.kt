package com.alessandro.openlingo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifica il banco dei compiti orali task-based (Fase 4). */
class CompitiOraleTest {

    @Test
    fun `ci sono 9 compiti, 3 per livello A1 A2 B1`() {
        assertEquals(9, CompitiOrale.tutti.size)
        assertEquals(3, CompitiOrale.tutti.count { it.livello == "A1" })
        assertEquals(3, CompitiOrale.tutti.count { it.livello == "A2" })
        assertEquals(3, CompitiOrale.tutti.count { it.livello == "B1" })
    }

    @Test
    fun `gli id sono unici e il formato segue orale-livello-numero`() {
        val ids = CompitiOrale.tutti.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(CompitiOrale.tutti.all { it.id.matches(Regex("orale-(a1|a2|b1)-[1-3]")) })
    }

    @Test
    fun `tutti i campi sono compilati e ci sono almeno 3 punti guida`() {
        CompitiOrale.tutti.forEach { c ->
            assertTrue("id vuoto in $c", c.id.isNotBlank())
            assertTrue("livello vuoto in $c", c.livello.isNotBlank())
            assertTrue("titolo vuoto in $c", c.titolo.isNotBlank())
            assertTrue("scenario vuoto in $c", c.scenario.isNotBlank())
            assertTrue("obiettivo vuoto in $c", c.obiettivo.isNotBlank())
            assertTrue("fraseModello vuota in $c", c.fraseModello.isNotBlank())
            assertTrue("puntiGuida insufficienti in ${c.id}", c.puntiGuida.size >= 3)
            assertTrue("punto guida vuoto in ${c.id}", c.puntiGuida.all { it.isNotBlank() })
        }
    }

    @Test
    fun `ogni compito ha 3 descrittori so fare non vuoti e unici`() {
        CompitiOrale.tutti.forEach { c ->
            assertEquals("descrittori in ${c.id}", 3, c.descrittori.size)
            assertTrue("descrittore vuoto in ${c.id}", c.descrittori.all { it.isNotBlank() })
            assertEquals("descrittori duplicati in ${c.id}", c.descrittori.size, c.descrittori.toSet().size)
        }
    }

    @Test
    fun `perLivello restituisce i 3 compiti del livello richiesto`() {
        assertEquals(3, CompitiOrale.perLivello("A1").size)
        assertTrue(CompitiOrale.perLivello("A1").all { it.livello == "A1" })
        assertEquals(3, CompitiOrale.perLivello("a2").size)
        assertTrue(CompitiOrale.perLivello("a2").all { it.livello == "A2" })
    }

    @Test
    fun `perLivello gestisce prefisso con spazio A0 e livelli sconosciuti`() {
        val a0 = CompitiOrale.perLivello("A0")
        assertEquals(3, a0.size)
        assertEquals(CompitiOrale.perLivello("A1"), a0)
        assertEquals(3, CompitiOrale.perLivello("A1 · Principiante").size)
        assertEquals(CompitiOrale.perLivello("A1"), CompitiOrale.perLivello("C2"))
        assertEquals(CompitiOrale.perLivello("A1"), CompitiOrale.perLivello(""))
    }

    @Test
    fun `perLivello B1 restituisce solo compiti B1`() {
        val b1 = CompitiOrale.perLivello("B1")
        assertEquals(3, b1.size)
        assertTrue(b1.all { it.livello == "B1" })
    }
}
