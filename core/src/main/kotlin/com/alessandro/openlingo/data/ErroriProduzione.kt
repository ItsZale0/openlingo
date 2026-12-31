package com.alessandro.openlingo.data

/**
 * Registrazione differita degli errori di produzione scritta nel quaderno SRS.
 *
 * Gli errori strutturati restituiti dal tutor vengono schedulati per il ripasso
 * dopo un giorno ([ErroriSRS.nuovo]); se lo stesso errore ricompare in una
 * risposta successiva, la scheda esistente viene aggiornata e la scadenza
 * azzerata senza duplicarla.
 */
object ErroriProduzione {

    /** Numero massimo di schede nel quaderno errori. */
    const val LIMITE_ERRORI = 300

    /**
     * Unisce [nuovo] a [esistenti] per [ErroreEntity.chiave].
     *
     * Chiave già presente: aggiorna risposta data e spiegazione, azzera le
     * ripetizioni, riporta l'intervallo a 1 giorno e la scadenza a 24 ore.
     * Chiave assente: accoda la nuova scheda, rispettando [LIMITE_ERRORI].
     */
    fun aggiungiErrore(
        esistenti: List<ErroreEntity>,
        nuovo: ErroreEntity,
        now: Long = nuovo.ultimaVolta
    ): List<ErroreEntity> {
        val indice = esistenti.indexOfFirst { it.chiave == nuovo.chiave }
        return if (indice >= 0) {
            esistenti.toMutableList().apply {
                this[indice] = esistenti[indice].copy(
                    rispostaData = nuovo.rispostaData,
                    spiegazione = nuovo.spiegazione.ifBlank { esistenti[indice].spiegazione },
                    ultimaVolta = now,
                    ripetizioni = 0,
                    intervalloGiorni = 1,
                    prossimaRipasso = now + 24L * 60L * 60L * 1000L,
                    risolto = false
                )
            }
        } else {
            (esistenti + nuovo).takeLast(LIMITE_ERRORI)
        }
    }
}
