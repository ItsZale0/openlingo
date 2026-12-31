package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.RipassoLogEntity

/**
 * Stima locale della ritenzione a 30 giorni, allineata al KPI del ROADMAP
 * (>80% sul lessico verificato). Considera solo gli eventi oggettivi di
 * verifica (`verifica == true`), non il self-report delle flashcard: per ogni
 * verifica abbastanza antica cerca la PRIMA verifica successiva sullo stesso
 * wordId ad almeno 30 giorni di distanza e ne legge la correttezza.
 *
 * È un'euristica locale sui dati del dispositivo: nessuna telemetria né rete.
 */
object MetricheValidazione {
    const val GIORNI_RITENZIONE = 30
    private const val GIORNO_MS = 24L * 60L * 60L * 1000L

    private fun esitiCoppie(
        log: List<RipassoLogEntity>,
        now: Long
    ): List<Boolean> {
        val intervalloMs = GIORNI_RITENZIONE * GIORNO_MS
        val esiti = mutableListOf<Boolean>()
        log.filter { it.verifica }
            .groupBy { it.wordId }
            .values
            .forEach { eventi ->
                val ordinati = eventi.sortedBy { it.timestamp }
                for (i in ordinati.indices) {
                    val target = ordinati[i].timestamp + intervalloMs
                    if (target > now) break
                    val successivo = (i + 1 until ordinati.size)
                        .asSequence()
                        .map { ordinati[it] }
                        .firstOrNull { it.timestamp >= target } ?: continue
                    esiti += successivo.corretta
                }
            }
        return esiti
    }

    /**
     * Frazione di verifiche a 30 giorni riuscite, oppure null se non ci sono
     * ancora coppie complete (serve una verifica ripetuta dopo 30 giorni).
     */
    fun ritenzione30Giorni(
        log: List<RipassoLogEntity>,
        now: Long = System.currentTimeMillis()
    ): Float? {
        val esiti = esitiCoppie(log, now)
        return if (esiti.isEmpty()) null else esiti.count { it }.toFloat() / esiti.size
    }

    /** Numero di coppie di verifica a 30 giorni disponibili nel log. */
    fun numeroCoppie30Giorni(
        log: List<RipassoLogEntity>,
        now: Long = System.currentTimeMillis()
    ): Int = esitiCoppie(log, now).size
}
