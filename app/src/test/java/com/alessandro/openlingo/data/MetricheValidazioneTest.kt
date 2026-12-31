package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.RipassoLogEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Verifica la ritenzione locale a 30 giorni dai log di verifica (Fase 5). */
class MetricheValidazioneTest {

    private val giorno = 24L * 60L * 60L * 1000L
    private val now = 100L * giorno

    private fun log(
        wordId: String,
        giornoRiferimento: Long,
        corretta: Boolean,
        verifica: Boolean = true
    ) = RipassoLogEntity(
        wordId = wordId,
        timestamp = giornoRiferimento * giorno,
        corretta = corretta,
        verifica = verifica
    )

    @Test
    fun `log vuoto restituisce null e zero coppie`() {
        assertNull(MetricheValidazione.ritenzione30Giorni(emptyList(), now))
        assertEquals(0, MetricheValidazione.numeroCoppie30Giorni(emptyList(), now))
    }

    @Test
    fun `solo verifiche recenti non generano coppie`() {
        val log = listOf(log("haus", 71, true), log("haus", 95, false))
        assertNull(MetricheValidazione.ritenzione30Giorni(log, now))
        assertEquals(0, MetricheValidazione.numeroCoppie30Giorni(log, now))
    }

    @Test
    fun `una coppia corretta da cento percento`() {
        val log = listOf(log("haus", 10, true), log("haus", 40, true))
        assertEquals(1f, MetricheValidazione.ritenzione30Giorni(log, now))
        assertEquals(1, MetricheValidazione.numeroCoppie30Giorni(log, now))
    }

    @Test
    fun `una coppia sbagliata da zero percento`() {
        val log = listOf(log("haus", 10, true), log("haus", 41, false))
        assertEquals(0f, MetricheValidazione.ritenzione30Giorni(log, now))
        assertEquals(1, MetricheValidazione.numeroCoppie30Giorni(log, now))
    }

    @Test
    fun `coppie miste da cinquanta percento`() {
        val log = listOf(
            log("haus", 10, true),
            log("haus", 40, true),
            log("buch", 12, true),
            log("buch", 50, false)
        )
        assertEquals(0.5f, MetricheValidazione.ritenzione30Giorni(log, now))
        assertEquals(2, MetricheValidazione.numeroCoppie30Giorni(log, now))
    }

    @Test
    fun `i ripassi self report sono ignorati`() {
        val log = listOf(
            log("haus", 10, true, verifica = false),
            log("haus", 45, true, verifica = false)
        )
        assertNull(MetricheValidazione.ritenzione30Giorni(log, now))
        assertEquals(0, MetricheValidazione.numeroCoppie30Giorni(log, now))
    }

    @Test
    fun `tra piu verifiche successive si prende la prima dopo trenta giorni`() {
        val log = listOf(
            log("haus", 10, true),
            log("haus", 35, false),   // troppo presto (< 30 giorni)
            log("haus", 40, true),    // prima valida: corretta
            log("haus", 45, false)    // successiva: non sostituisce la prima
        )
        val riferimento = 65L * giorno
        assertEquals(1f, MetricheValidazione.ritenzione30Giorni(log, riferimento))
        assertEquals(1, MetricheValidazione.numeroCoppie30Giorni(log, riferimento))
    }

    @Test
    fun `le parole diverse non si mescolano e ogni coppia conta`() {
        val log = listOf(
            log("haus", 10, true),
            log("buch", 5, true),
            log("haus", 45, false),
            log("buch", 35, true)
        )
        assertEquals(0.5f, MetricheValidazione.ritenzione30Giorni(log, now))
        assertEquals(2, MetricheValidazione.numeroCoppie30Giorni(log, now))
    }
}
