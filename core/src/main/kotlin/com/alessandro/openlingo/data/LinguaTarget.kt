package com.alessandro.openlingo.data

import java.util.Locale

/**
 * Fase 5 — la lingua target è oggi il tedesco; questo oggetto è il punto unico
 * letto da TTS/ASR/prompt. Gli altri contenuti (Lessico*, Grammatica*, storie)
 * richiedono banche dedicate per aggiungere una lingua.
 */
data class LinguaTarget(
    val codice: String,
    val tag: String,
    val nomeItaliano: String,
    val nomeInglese: String
) {
    /**
     * Locale della lingua (es. "de", equivalente a [Locale.GERMAN]) usato da
     * TTS e normalizzazione; [tag] resta il tag regionale per l'ASR.
     */
    val locale: Locale get() = Locale.forLanguageTag(codice)
}

/** Lingue target disponibili e risoluzione dal codice salvato nel profilo. */
object LingueTarget {

    /** Lingua target predefinita: tedesco (Germania). */
    val PREDEFINITA = LinguaTarget("de", "de-DE", "tedesco", "German")

    /** Elenco delle lingue target attualmente supportate. */
    val DISPONIBILI = listOf(PREDEFINITA)

    /** Risolve [codice] tra le lingue disponibili, con fallback alla predefinita. */
    fun perCodice(codice: String?): LinguaTarget =
        DISPONIBILI.firstOrNull { it.codice.equals(codice?.trim(), ignoreCase = true) }
            ?: PREDEFINITA
}
