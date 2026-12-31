package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.LivelloCEFR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Le mini-certificazioni sono traguardi didattici, non esami ufficiali. */
class MiniCertificazioniTest {

    @Test
    fun `ci sono tre mini certificazioni A1 A2 B1 con id unici`() {
        val mini = CertificazioniUfficiali.miniCertificazioni()
        assertEquals(3, mini.size)
        assertEquals(listOf("mini-a1", "mini-a2", "mini-b1"), mini.map { it.id })
        assertEquals(
            listOf(LivelloCEFR.A1, LivelloCEFR.A2, LivelloCEFR.B1),
            mini.map { it.livello }
        )
        assertEquals(mini.size, mini.map { it.id }.toSet().size)
    }

    @Test
    fun `ogni mini certificazione ha quattro descrittori compilati`() {
        CertificazioniUfficiali.miniCertificazioni().forEach { m ->
            assertEquals("${m.id}: descrittori", 4, m.descrittori.size)
            assertTrue("${m.id}: titolo vuoto", m.titolo.isNotBlank())
            assertTrue("${m.id}: descrizione vuota", m.descrizione.isNotBlank())
            m.descrittori.forEach {
                assertTrue("${m.id}: descrittore vuoto", it.isNotBlank())
            }
        }
    }

    @Test
    fun `miniPer trova A1 e restituisce null per livelli non previsti`() {
        val a1 = CertificazioniUfficiali.miniPer(LivelloCEFR.A1)
        assertNotNull(a1)
        assertEquals("mini-a1", a1!!.id)
        assertEquals("Traguardo A1", a1.titolo)
        assertNull(CertificazioniUfficiali.miniPer(LivelloCEFR.B2))
        assertNull(CertificazioniUfficiali.miniPer(LivelloCEFR.A0))
    }

    @Test
    fun `superata usa la soglia ufficiale del sessanta percento`() {
        val a2 = CertificazioniUfficiali.miniPer(LivelloCEFR.A2)!!
        assertEquals(CertificazioniUfficiali.SOGLIA_SUPERAMENTO, a2.soglia, 0.0001f)
        assertTrue(a2.superata(60f))
        assertTrue(a2.superata(85f))
        assertTrue(!a2.superata(59.9f))
    }

    @Test
    fun `il Pradikat ufficiale resta invariato`() {
        assertEquals(
            CertificazioniUfficiali.Prädikat.SEHR_GUT,
            CertificazioniUfficiali.praedikat(92f)
        )
        assertEquals(
            CertificazioniUfficiali.Prädikat.AUSREICHEND,
            CertificazioniUfficiali.praedikat(60f)
        )
        assertEquals(
            CertificazioniUfficiali.Prädikat.NICHT_BESTANDEN,
            CertificazioniUfficiali.praedikat(59f)
        )
    }
}
