package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.ReviewEntity

/**
 * Ripetizione spaziata del lessico, estratta dal repository Android per essere
 * usata anche dalla versione desktop. La politica di aggiornamento è delegata
 * a [SchedulerRitenzione], così app e desktop restano allineate.
 */
object SrsLessico {

    /** Intervalli fissi della politica precedente, conservati per compatibilità API. */
    val INTERVALS = listOf(1, 3, 7, 16, 35, 75, 150, 300)

    /** Nuova carta: in scadenza subito, cosi' entra nel primo ripasso. */
    fun nuova(wordId: String, now: Long = System.currentTimeMillis()): ReviewEntity =
        ReviewEntity(wordId = wordId, dueAt = now)

    /**
     * Applica una risposta a una carta SRS.
     *
     * @param saputa true = "lo sapevo" (avanza di un intervallo)
     */
    fun conRisposta(
        review: ReviewEntity,
        saputa: Boolean,
        now: Long = System.currentTimeMillis()
    ): ReviewEntity = SchedulerRitenzione.prossimaRevisione(review, saputa, now)
}
