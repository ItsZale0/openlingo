package com.alessandro.openlingo.audio

import kotlin.math.PI
import kotlin.math.sin

/**
 * Suoni-brevi di verifica, sintetizzati senza file audio.
 *
 * Devono essere immediati (<<200 ms), gentili e NON punitivi: il tono di
 * errore non è un buzz, ma una nota grave e morbida che segnala "riproviamo"
 * senza associare un disagio alla risposta sbagliata. Il suono è generato in
 * PCM 16-bit mono a [FREQUENZA_CAMPIONAMENTO] Hz, così è testabile senza
 * Android e riproducibile con una sola AudioTrack.
 */
object ToniFeedback {

    const val FREQUENZA_CAMPIONAMENTO: Int = 22050

    /** Durata del suono di successo: due note brevi e ascendenti (~140 ms). */
    private const val DURATA_GIUSTO_MS: Int = 140

    /** Durata del suono di errore: una nota grave e morbida (~100 ms). */
    private const val DURATA_SBAGLIATO_MS: Int = 100

    private const val FONDO_MS: Int = 8

    /** Campioni PCM 16-bit per il risultato della verifica. */
    fun campioni(corretto: Boolean): ShortArray {
        val durataMs = if (corretto) DURATA_GIUSTO_MS else DURATA_SBAGLIATO_MS
        val totale = FREQUENZA_CAMPIONAMENTO * durataMs / 1000
        val out = ShortArray(totale)
        val fondo = FREQUENZA_CAMPIONAMENTO * FONDO_MS / 1000
        val ampiezza = if (corretto) 0.16 else 0.11

        for (i in 0 until totale) {
            val tempoMs = i * 1000.0 / FREQUENZA_CAMPIONAMENTO
            val (frequenza, inviluppo) = if (corretto) {
                if (tempoMs < 55.0) {
                    659.25 to inviluppoNota(i, 55 * FREQUENZA_CAMPIONAMENTO / 1000, fondo)
                } else {
                    val j = i - 55 * FREQUENZA_CAMPIONAMENTO / 1000
                    880.0 to inviluppoNota(j, 85 * FREQUENZA_CAMPIONAMENTO / 1000, fondo)
                }
            } else {
                311.13 to inviluppoNota(i, totale, fondo)
            }
            val onda = sin(2.0 * PI * frequenza * i / FREQUENZA_CAMPIONAMENTO)
            out[i] = (onda * inviluppo * ampiezza * Short.MAX_VALUE).toInt().coerceIn(
                Short.MIN_VALUE.toInt(),
                Short.MAX_VALUE.toInt()
            ).toShort()
        }
        return out
    }

    /** Fade-in/fade-out lineare per evitare clic all'inizio e alla fine. */
    private fun inviluppoNota(indice: Int, lunghezzaCampioni: Int, fondo: Int): Float {
        val ingresso = (indice.toFloat() / fondo).coerceIn(0f, 1f)
        val uscita = ((lunghezzaCampioni - indice).toFloat() / fondo).coerceIn(0f, 1f)
        return ingresso.coerceAtMost(uscita)
    }
}
