package com.alessandro.openlingo.data

/**
 * Calibrazione della difficoltà degli esercizi sulla regola dell'85%.
 *
 * L'obiettivo operativo è mantenere lo studente intorno a [ACCURATEZZA_OBIETTIVO]
 * di risposte corrette: abbastanza facile da non bloccare, abbastanza impegnativo
 * da richiedere recupero a memoria (retrieval practice) invece di riconoscimento
 * passivo. Wilson, Shenhav & Straccia (2019, Nature Communications) trovano un
 * errore ottimale del 15.87% in compiti di apprendimento; qui 0.85 è un obiettivo
 * OPERATIVO da validare sui dati locali dell'app, non una soglia clinica.
 *
 * La decisione usa solo gli ultimi [FINESTRA] esiti con un'isteresi tra
 * [SOGLIA_BASSA] e [SOGLIA_ALTA]: così una singola risposta sbagliata non fa
 * oscillare la difficoltà su e giù a ogni domanda.
 */
object CalibrazioneEsercizi {

    /** Accuratezza bersaglio (85% di risposte corrette, 15% di errore utile). */
    const val ACCURATEZZA_OBIETTIVO = 0.85f

    /** Sopra questa accuratezza la sessione successiva sale di un livello. */
    const val SOGLIA_ALTA = 0.95f

    /** Sotto questa accuratezza la sessione successiva scende di un livello. */
    const val SOGLIA_BASSA = 0.70f

    /** Numero massimo di esiti recenti considerati. */
    const val FINESTRA = 10

    /** Minimo di esiti prima di calibrare: sotto questa soglia non si cambia livello. */
    const val MIN_CAMPIONE = 5

    /** Livello di partenza per una rotazione nuova. */
    const val LIVELLO_INIZIALE = 3

    /** Frazione di esiti corretti, oppure null se non ci sono risposte. */
    fun accuratezza(esiti: List<Boolean>): Float? =
        if (esiti.isEmpty()) null else esiti.count { it }.toFloat() / esiti.size

    /**
     * Calcola il livello per la sessione successiva dagli ultimi [FINESTRA] esiti.
     * Con meno di [MIN_CAMPIONE] esiti il livello resta invariato.
     */
    fun livelloSuccessivo(livelloAttuale: Int, esiti: List<Boolean>): Int {
        val recenti = esiti.takeLast(FINESTRA)
        if (recenti.size < MIN_CAMPIONE) return livelloAttuale
        val acc = accuratezza(recenti) ?: return livelloAttuale
        return when {
            acc > SOGLIA_ALTA -> (livelloAttuale + 1).coerceAtMost(DifficoltaEsercizi.MASSIMA)
            acc < SOGLIA_BASSA -> (livelloAttuale - 1).coerceAtLeast(DifficoltaEsercizi.MINIMA)
            else -> livelloAttuale
        }
    }

    /** Fascia di livelli considerati vicini al bersaglio, limitata a 1..6. */
    fun fascia(livello: Int): IntRange =
        (livello - 1).coerceAtLeast(DifficoltaEsercizi.MINIMA)..
            (livello + 1).coerceAtMost(DifficoltaEsercizi.MASSIMA)

    /**
     * Aggiorna il livello e la cronologia con gli esiti della sessione appena
     * completata. La cronologia resta limitata a [FINESTRA] elementi.
     */
    fun registra(
        livelloAttuale: Int,
        esitiRecenti: List<Boolean>,
        nuoviEsiti: List<Boolean>
    ): Pair<Int, List<Boolean>> {
        val combinati = (esitiRecenti + nuoviEsiti).takeLast(FINESTRA)
        val nuovoLivello = livelloSuccessivo(livelloAttuale, combinati)
        return nuovoLivello to combinati
    }
}
