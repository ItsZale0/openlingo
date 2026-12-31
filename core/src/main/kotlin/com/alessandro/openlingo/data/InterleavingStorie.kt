package com.alessandro.openlingo.data

/**
 * Interleaving delle micro-storie di immersione.
 *
 * Narrow reading (stessi personaggi, episodi diversi) mantiene basso il carico
 * lessicale; l'interleaving (Zhang et al. 2023) alterna gli episodi delle serie
 * invece di bloccare uno stesso testo per più sessioni consecutive: ritornare
 * su un episodio dopo averne letto un altro consolidano meglio la ritenzione.
 *
 * Con una sola serie l'ordine resta quello degli episodi (per numero crescente),
 * così il percorso narrow reading non viene spezzato.
 */
object InterleavingStorie {

    /**
     * Dispone [storie] in girotondo per [StoriaImmersione.serie]: le serie
     * seguono l'ordine di prima comparsa, gli episodi di ogni serie sono
     * ordinati per [StoriaImmersione.episodio] crescente, poi si alterna un
     * episodio per serie finché tutte le serie sono esaurite.
     *
     * Nessun elemento viene perso o duplicato.
     */
    fun ordine(storie: List<StoriaImmersione>): List<StoriaImmersione> {
        if (storie.isEmpty()) return emptyList()
        val gruppi = storie.groupBy { it.serie }.values.map { gruppo ->
            gruppo.sortedBy { it.episodio }
        }
        val risultato = ArrayList<StoriaImmersione>(storie.size)
        var indice = 0
        while (risultato.size < storie.size) {
            var aggiunti = 0
            for (gruppo in gruppi) {
                val storia = gruppo.getOrNull(indice)
                if (storia != null) {
                    risultato += storia
                    aggiunti++
                }
            }
            if (aggiunti == 0) break
            indice++
        }
        return risultato
    }

    /**
     * Indice ciclico per il giro corrente, avvolto in [0, size).
     * Restituisce 0 se [size] <= 0; gestisce anche giri negativi.
     */
    fun indiceDaGiro(giro: Int, size: Int): Int =
        if (size <= 0) 0 else ((giro % size) + size) % size
}
