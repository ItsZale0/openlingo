package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.ReviewEntity
import java.util.concurrent.TimeUnit
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Scheduler a ritenzione per le ripetizioni spaziate del lessico (Fase 2).
 *
 * Modello PARAMETRICO EURISTICO: crescita dell'intervallo proporzionale al
 * fattore di facilità (stile SM-2) + curva di oblio esponenziale stile
 * Ebbinghaus per stimare la ritenzione. Non è un modello tarato su dati reali:
 * i parametri andranno calibrati sui log di ripasso dell'app (evoluzione
 * prevista verso FSRS / HLR) prima di considerarli predittivi.
 */
object SchedulerRitenzione {

    /** Intervallo massimo tra due ripassi (giorni). */
    const val INTERVALLO_MASSIMO_GIORNI = 365

    /** Fattore di facilità minimo (SM-2). */
    const val FATTORE_MIN = 1.3f

    /** Fattore di facilità massimo (SM-2). */
    const val FATTORE_MAX = 3.0f

    /** Frazione dell'intervallo conservata dopo un errore (lapse). */
    const val MOLTIPLICATORE_LAPSE = 0.25f

    private const val UN_GIORNO_MS = 86_400_000L

    /**
     * Calcola la carta aggiornata dopo una risposta.
     *
     * Successo: il fattore di facilità cresce di 0.05 e l'intervallo cresce
     * proporzionalmente (almeno +1 giorno, massimo [INTERVALLO_MASSIMO_GIORNI]).
     * Errore: fattore -0.2, ripassi azzerati, lapse +1 e intervallo ridotto
     * (1 giorno per intervalli brevi, altrimenti [MOLTIPLICATORE_LAPSE]).
     */
    fun prossimaRevisione(
        review: ReviewEntity,
        saputa: Boolean,
        now: Long = System.currentTimeMillis()
    ): ReviewEntity {
        val nuovoEase = if (saputa) {
            (review.easeFactor + 0.05f).coerceIn(FATTORE_MIN, FATTORE_MAX)
        } else {
            (review.easeFactor - 0.2f).coerceAtLeast(FATTORE_MIN)
        }
        val giorni = if (saputa) {
            when {
                review.repetitions == 0 -> 1
                review.intervalDays <= 0 -> 1
                else -> max(review.intervalDays + 1, (review.intervalDays * nuovoEase).roundToInt())
            }.coerceAtMost(INTERVALLO_MASSIMO_GIORNI)
        } else {
            if (review.intervalDays <= 7) 1
            else max(1, (review.intervalDays * MOLTIPLICATORE_LAPSE).roundToInt())
        }
        return review.copy(
            repetitions = if (saputa) review.repetitions + 1 else 0,
            intervalDays = giorni,
            easeFactor = nuovoEase,
            lapses = if (saputa) review.lapses else review.lapses + 1,
            dueAt = now + TimeUnit.DAYS.toMillis(giorni.toLong()),
            lastReviewedAt = now
        )
    }

    /**
     * Ritenzione stimata R = exp(-t / S), con t giorni dall'ultimo ripasso e
     * stabilità S = max(1, intervalDays * easeFactor / 2.5).
     *
     * Carta mai ripassata ([ReviewEntity.lastReviewedAt] null) -> 1f.
     * Valore sempre compreso tra 0f e 1f.
     */
    fun ritenzioneStimata(
        review: ReviewEntity,
        now: Long = System.currentTimeMillis()
    ): Float {
        val ultimo = review.lastReviewedAt ?: return 1f
        val giorni = ((now - ultimo).toFloat() / UN_GIORNO_MS).coerceAtLeast(0f)
        val stabilita = max(1f, review.intervalDays.toFloat() * review.easeFactor / 2.5f)
        return exp(-giorni / stabilita).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Stima aggregata della ritenzione sulle sole carte con uno storico di
     * ripasso ([ReviewEntity.lastReviewedAt] non nullo): le carte mai ripassate
     * sono escluse per non gonfiare la media. Restituisce null se non c'e'
     * alcuna carta ripassata. Media delle [ritenzioneStimata] individuali,
     * limitata a 0f..1f: e' una euristica da tarare sui log di ripasso.
     */
    fun ritenzioneMedia(
        reviews: Collection<ReviewEntity>,
        now: Long = System.currentTimeMillis()
    ): Float? {
        val ripassate = reviews.filter { it.lastReviewedAt != null }
        if (ripassate.isEmpty()) return null
        return ripassate.map { ritenzioneStimata(it, now) }
            .average()
            .toFloat()
            .coerceIn(0f, 1f)
    }
}
