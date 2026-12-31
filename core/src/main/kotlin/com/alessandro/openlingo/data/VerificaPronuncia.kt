package com.alessandro.openlingo.data

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Confronto formativo tra frase modello e trascrizione ASR nel passo shadowing.
 *
 * Il riconoscimento vocale di Android (SpeechRecognizer) è approssimativo: può
 * normalizzare le varianti ortografiche, omettere articoli o scambiare parole
 * simili. Il risultato è quindi un aiuto formativo sul ritmo e sulle parole
 * effettivamente riconosciute, non un punteggio di certificazione della
 * pronuncia. L'approccio si ispira all'evidenza sull'High-Variability Phonetic
 * Training (HVPT) e sullo shadowing (Uchihara et al. 2025).
 */
object VerificaPronuncia {

    data class EsitoPronuncia(
        val paroleTotali: Int,
        val paroleCentrate: Int,
        val percentuale: Int,
        val mancanti: List<String>
    )

    /**
     * Porta il testo a minuscole (tedesco) e normalizza le varianti degli
     * umlaut (ä→ae, ö→oe, ü→ue, ß→ss) per il confronto con l'ASR; poi
     * sostituisce ogni carattere non lettera con uno spazio e suddivide.
     */
    fun tokenizza(testo: String): List<String> {
        val normalizzato = testo.lowercase(Locale.GERMAN)
            .replace("ä", "ae")
            .replace("ö", "oe")
            .replace("ü", "ue")
            .replace("ß", "ss")
        return normalizzato
            .replace(Regex("[^\\p{L}]+"), " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
    }

    /**
     * Confronto multiset, indipendente dall'ordine e tollerante alle parole
     * extra: ogni parola attesa consuma una sola occorrenza tra quelle
     * riconosciute. Le parole mancanti restano nell'ordine della frase modello.
     */
    fun confronto(fraseAttesa: String, trascrizione: String): EsitoPronuncia {
        val attese = tokenizza(fraseAttesa)
        val disponibili = tokenizza(trascrizione)
            .groupingBy { it }
            .eachCount()
            .toMutableMap()
        val mancanti = mutableListOf<String>()
        var centrate = 0

        for (parola in attese) {
            val residuo = disponibili[parola] ?: 0
            if (residuo > 0) {
                disponibili[parola] = residuo - 1
                centrate++
            } else {
                mancanti += parola
            }
        }

        val totale = attese.size
        val percentuale = if (totale == 0) 100 else (centrate * 100.0 / totale).roundToInt()
        return EsitoPronuncia(
            paroleTotali = totale,
            paroleCentrate = centrate,
            percentuale = percentuale,
            mancanti = mancanti
        )
    }
}
