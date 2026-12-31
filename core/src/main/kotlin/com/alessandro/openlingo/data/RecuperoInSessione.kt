package com.alessandro.openlingo.data

/**
 * Recupero in-sessione a spacing crescente (Fase 2).
 *
 * Retrieval distribuito dentro la stessa lezione (Cepeda et al. 2006;
 * Roediger & Karpicke 2006): un esercizio sbagliato torna nella coda dopo un
 * numero crescente di altre domande, fino a un massimo di tentativi. Solo
 * l'esito del primo tentativo conta per la padronanza e la calibrazione, così
 * il recupero non gonfia il punteggio della sessione.
 */
object RecuperoInSessione {

    /** Numero di altre domande fra l'errore e il ripasso (primo, secondo). */
    val INTERVALLI: List<Int> = listOf(2, 4)

    /** Primo tentativo + al massimo due ripassi. */
    const val TENTATIVI_MASSIMI = 3

    /** Coda iniziale: ogni esercizio della sessione compare una volta. */
    fun nuovaSequenza(totale: Int): List<Int> =
        if (totale <= 0) emptyList() else (0 until totale).toList()

    /** Vero se [posizione] è la prima occorrenza di quell'esercizio nella coda. */
    fun primo(sequenza: List<Int>, posizione: Int): Boolean =
        posizione in sequenza.indices && sequenza.take(posizione).none { it == sequenza[posizione] }

    /** Vero quando la coda è stata esaurita. */
    fun finita(sequenza: List<Int>, posizione: Int): Boolean = posizione >= sequenza.size

    /**
     * Aggiorna la coda dopo la risposta in [posizione].
     *
     * Una risposta corretta lascia la coda invariata. Un errore reinserisce
     * l'esercizio dopo [intervalli] altre domande (intervallo crescente a ogni
     * occorrenza), senza superare [tentativiMassimi] tentativi complessivi.
     */
    fun registra(
        sequenza: List<Int>,
        posizione: Int,
        corretta: Boolean,
        intervalli: List<Int> = INTERVALLI,
        tentativiMassimi: Int = TENTATIVI_MASSIMI
    ): List<Int> {
        if (posizione !in sequenza.indices || corretta) return sequenza
        val item = sequenza[posizione]
        val occorrenze = sequenza.count { it == item }
        if (occorrenze >= tentativiMassimi) return sequenza
        val spacing = if (intervalli.isEmpty()) 2
        else intervalli[(occorrenze - 1).coerceIn(0, intervalli.lastIndex)]
        val insertAt = (posizione + spacing + 1).coerceAtMost(sequenza.size)
        return sequenza.take(insertAt) + item + sequenza.drop(insertAt)
    }
}
