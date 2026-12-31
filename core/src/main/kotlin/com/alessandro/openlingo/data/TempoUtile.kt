package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.ProfiloStato
import com.alessandro.openlingo.data.local.ShadowingEsito

/**
 * Fase 5 KPI "tempo utile": minuti stimati di retrieval, ascolto comprensibile e
 * produzione da eventi reali registrati (non tempo di schermo); stima locale
 * dichiarata, nessuna telemetria; i secondi per evento sono costanti esplicite
 * da validare sui dati locali.
 */
object TempoUtile {

    /** Secondi attribuiti a un ripasso (retrieval). */
    const val SECONDI_RIPASSO = 20
    /** Secondi attribuiti a una ripetizione di shadowing registrata. */
    const val SECONDI_SHADOWING = 12
    /** Secondi attribuiti a una prova HVPT. */
    const val SECONDI_PROVA_ASCOLTO = 8
    /** Secondi attribuiti a una produzione scritta valutata. */
    const val SECONDI_PRODUZIONE = 90
    /** Tetto di ripetizioni di shadowing conteggiate per frase. */
    const val MAX_RIPETIZIONI_SHADOWING = 3

    /**
     * Ripartizione del tempo utile in secondi.
     *
     * I minuti sono la divisione intera del totale dei secondi di ciascun blocco
     * per 60: NON la somma dei minuti troncati evento per evento (e lo stesso
     * vale per [minutiUtili] sul totale complessivo).
     */
    data class Ripartizione(
        val secondiRetrieval: Int,
        val secondiAscolto: Int,
        val secondiProduzione: Int
    ) {
        val minutiRetrieval: Int get() = secondiRetrieval / 60
        val minutiAscolto: Int get() = secondiAscolto / 60
        val minutiProduzione: Int get() = secondiProduzione / 60
        val minutiUtili: Int get() = (secondiRetrieval + secondiAscolto + secondiProduzione) / 60
        val haDati: Boolean get() = secondiRetrieval + secondiAscolto + secondiProduzione > 0
    }

    /** Calcola la ripartizione da conteggi di eventi reali; i negativi diventano 0. */
    fun calcola(
        ripassi: Int,
        ripetizioniShadowing: Int,
        proveAscolto: Int,
        produzioni: Int
    ): Ripartizione = Ripartizione(
        secondiRetrieval = ripassi.coerceAtLeast(0) * SECONDI_RIPASSO,
        secondiAscolto = ripetizioniShadowing.coerceAtLeast(0) * SECONDI_SHADOWING +
            proveAscolto.coerceAtLeast(0) * SECONDI_PROVA_ASCOLTO,
        secondiProduzione = produzioni.coerceAtLeast(0) * SECONDI_PRODUZIONE
    )

    /** Ripartizione dallo stato persistito del profilo e dal numero di produzioni valutate. */
    fun daProfilo(stato: ProfiloStato, produzioniValutate: Int): Ripartizione = calcola(
        ripassi = stato.ripassiLog.size,
        ripetizioniShadowing = stato.shadowing.values.sumOf {
            it.ripetizioni.coerceIn(0, MAX_RIPETIZIONI_SHADOWING)
        },
        proveAscolto = stato.sessioniAscolto.sumOf { it.prove.coerceAtLeast(0) },
        produzioni = produzioniValutate
    )
}
