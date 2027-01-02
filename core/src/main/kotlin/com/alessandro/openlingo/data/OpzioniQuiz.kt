package com.alessandro.openlingo.data

import kotlin.random.Random

/**
 * Mescolatura deterministica delle opzioni a scelta multipla, applicata solo
 * in fase di presentazione: i dati salvati restano invariati.
 */
object OpzioniQuiz {
    data class Mescolate(val opzioni: List<String>, val corretta: Int)

    /**
     * Permuta [opzioni] con [seed] e ricalcola l'indice della risposta corretta.
     * Una permutazione uniforme evita il bias verso l'identità (e quindi verso
     * la posizione 0, dov'è la risposta corretta nella maggior parte dei dati):
     * lo stesso seme dà sempre lo stesso ordine, senza poter imparare la posizione.
     */
    fun mescola(opzioni: List<String>, corretta: Int, seed: String): Mescolate {
        if (opzioni.size <= 1) {
            return Mescolate(opzioni, corretta.coerceIn(0, opzioni.lastIndex.coerceAtLeast(0)))
        }
        val correttaOriginale = if (corretta in opzioni.indices) corretta else 0
        val ordine = opzioni.indices.shuffled(Random(seed.hashCode().toLong()))
        return Mescolate(ordine.map { opzioni[it] }, ordine.indexOf(correttaOriginale))
    }
}
