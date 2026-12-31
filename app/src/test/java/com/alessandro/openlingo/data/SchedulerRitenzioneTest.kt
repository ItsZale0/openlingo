package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.ReviewEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

/** Scheduler a ritenzione: crescita a facilità e curva di oblio euristica. */
class SchedulerRitenzioneTest {

    private val ora = 1_700_000_000_000L
    private val giorno = TimeUnit.DAYS.toMillis(1)

    private fun carta(
        easeFactor: Float = 2.5f,
        intervalDays: Int = 0,
        repetitions: Int = 0,
        lapses: Int = 0,
        lastReviewedAt: Long? = ora
    ) = ReviewEntity(
        wordId = "haus",
        easeFactor = easeFactor,
        intervalDays = intervalDays,
        repetitions = repetitions,
        lapses = lapses,
        lastReviewedAt = lastReviewedAt
    )

    @Test
    fun `nuova carta riuscita va a domani con una repetizione`() {
        val aggiornata = SchedulerRitenzione.prossimaRevisione(carta(), true, ora)
        assertEquals(1, aggiornata.intervalDays)
        assertEquals(1, aggiornata.repetitions)
        assertEquals(0, aggiornata.lapses)
        assertEquals(ora + giorno, aggiornata.dueAt)
        assertEquals(ora, aggiornata.lastReviewedAt)
    }

    @Test
    fun `secondo successo cresce almeno due giorni in base al fattore`() {
        val aggiornata = SchedulerRitenzione.prossimaRevisione(
            carta(intervalDays = 1, repetitions = 1, easeFactor = 2.55f),
            true,
            ora
        )
        assertTrue(aggiornata.intervalDays >= 2)
        assertEquals(3, aggiornata.intervalDays)
        assertEquals(2, aggiornata.repetitions)
        assertEquals(ora + aggiornata.intervalDays * giorno, aggiornata.dueAt)
    }

    @Test
    fun `easeFactor sale con il successo fino al massimo 3`() {
        val finale = (1..20).fold(carta(easeFactor = 2.5f)) { r, _ ->
            SchedulerRitenzione.prossimaRevisione(r, true, ora)
        }
        assertEquals(SchedulerRitenzione.FATTORE_MAX, finale.easeFactor, 0.0001f)
    }

    @Test
    fun `errore abbassa easeFactor fino al minimo 1 3 azzera reps e conta lapse`() {
        val finale = (1..20).fold(carta(easeFactor = 2.5f, intervalDays = 2, repetitions = 3)) { r, _ ->
            SchedulerRitenzione.prossimaRevisione(r, false, ora)
        }
        assertEquals(SchedulerRitenzione.FATTORE_MIN, finale.easeFactor, 0.0001f)
        assertEquals(0, finale.repetitions)
        assertEquals(20, finale.lapses)
        assertEquals(1, finale.intervalDays)
        assertEquals(ora + giorno, finale.dueAt)
        assertEquals(ora, finale.lastReviewedAt)
    }

    @Test
    fun `errore con intervallo breve riporta a domani`() {
        val aggiornata = SchedulerRitenzione.prossimaRevisione(
            carta(intervalDays = 7, repetitions = 4),
            false,
            ora
        )
        assertEquals(1, aggiornata.intervalDays)
        assertEquals(ora + giorno, aggiornata.dueAt)
    }

    @Test
    fun `errore con intervallo lungo riduce la carta senza azzerarla a un giorno`() {
        val aggiornata = SchedulerRitenzione.prossimaRevisione(
            carta(intervalDays = 30, repetitions = 8),
            false,
            ora
        )
        assertTrue(aggiornata.intervalDays >= 1)
        assertTrue(aggiornata.intervalDays < 30)
        assertEquals(8, aggiornata.intervalDays)
        assertEquals(1, aggiornata.lapses)
    }

    @Test
    fun `successi ripetuti non superano il tetto di 365 giorni`() {
        var r = carta()
        repeat(30) { r = SchedulerRitenzione.prossimaRevisione(r, true, ora) }
        assertEquals(SchedulerRitenzione.INTERVALLO_MASSIMO_GIORNI, r.intervalDays)
        assertTrue(r.dueAt == ora + SchedulerRitenzione.INTERVALLO_MASSIMO_GIORNI * giorno)
    }

    @Test
    fun `ritenzioneStimata e 1 per carta mai ripassata e decade nel tempo`() {
        val maiRipassata = carta(lastReviewedAt = null)
        assertEquals(1f, SchedulerRitenzione.ritenzioneStimata(maiRipassata, ora), 0.0001f)

        val r = carta(intervalDays = 10, easeFactor = 2.5f, lastReviewedAt = ora)
        val subito = SchedulerRitenzione.ritenzioneStimata(r, ora)
        val dopoUnGiorno = SchedulerRitenzione.ritenzioneStimata(r, ora + giorno)
        val dopoDieciGiorni = SchedulerRitenzione.ritenzioneStimata(r, ora + 10 * giorno)
        val dopoMolto = SchedulerRitenzione.ritenzioneStimata(r, ora + 500 * giorno)
        assertEquals(1f, subito, 0.0001f)
        assertTrue(dopoUnGiorno < subito)
        assertTrue(dopoDieciGiorni < dopoUnGiorno)
        assertTrue(dopoMolto < dopoDieciGiorni)
        listOf(subito, dopoUnGiorno, dopoDieciGiorni, dopoMolto).forEach {
            assertTrue(it in 0f..1f)
        }
    }

    @Test
    fun `ritenzioneMedia esclude le carte mai ripassate e restituisce null se non ce ne sono`() {
        assertNull(SchedulerRitenzione.ritenzioneMedia(emptyList(), ora))
        val maiRipassata = carta(lastReviewedAt = null)
        assertNull(SchedulerRitenzione.ritenzioneMedia(listOf(maiRipassata), ora))
    }

    @Test
    fun `ritenzioneMedia e compresa tra 0 e 1 con carte ripassate di recente`() {
        val media = SchedulerRitenzione.ritenzioneMedia(
            listOf(
                carta(intervalDays = 10, easeFactor = 2.5f, lastReviewedAt = ora - 2 * giorno),
                carta(intervalDays = 3, easeFactor = 2.0f, lastReviewedAt = ora - 4 * giorno),
                carta(lastReviewedAt = null)
            ),
            ora
        )
        assertNotNull(media)
        assertTrue(media!! in 0f..1f)
        assertTrue(media < 1f)
    }

    @Test
    fun `ritenzioneMedia e quasi 1 quando tutte le carte sono ripassate adesso`() {
        val media = SchedulerRitenzione.ritenzioneMedia(
            listOf(
                carta(intervalDays = 1, lastReviewedAt = ora),
                carta(intervalDays = 30, easeFactor = 2.8f, lastReviewedAt = ora)
            ),
            ora
        )
        assertNotNull(media)
        assertEquals(1f, media!!, 0.0001f)
    }
}
