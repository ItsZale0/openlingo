package com.alessandro.openlingo.data

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/**
 * Misura pre/post dei progressi (Fase 5 della ROADMAP), ispirata alla
 * validazione dei livelli CEFR: le stesse quattro competenze (lessico,
 * grammatica, comprensione, produzione) vengono fotografate a distanza di
 * tempo e confrontate tra la prima e l'ultima misura.
 *
 * È una misura euristica interna basata sui dati reali dell'app, non un
 * esame ufficiale né una certificazione: serve a rendere visibile
 * l'andamento nel tempo, non a sostituire un test Goethe/telc/ÖSD.
 */
object MisuraProgressi {

    private const val GIORNO_MS = 86_400_000L

    /** Fotografia delle 4 competenze (0-100) in un istante. */
    @Serializable
    data class EsitoMisura(
        val data: Long,
        val livello: String,
        val lessico: Int,
        val grammatica: Int,
        val comprensione: Int,
        val produzione: Int
    )

    /** Confronto tra la prima e l'ultima fotografia delle competenze. */
    data class Confronto(
        val iniziale: EsitoMisura,
        val finale: EsitoMisura,
        val giorni: Long
    ) {
        val deltaLessico: Int get() = finale.lessico - iniziale.lessico
        val deltaGrammatica: Int get() = finale.grammatica - iniziale.grammatica
        val deltaComprensione: Int get() = finale.comprensione - iniziale.comprensione
        val deltaProduzione: Int get() = finale.produzione - iniziale.produzione
        val mediaIniziale: Int get() = media(iniziale)
        val mediaFinale: Int get() = media(finale)
        val giorniTrascorsi: Long get() = giorni

        private fun media(e: EsitoMisura): Int =
            ((e.lessico + e.grammatica + e.comprensione + e.produzione) / 4.0).roundToInt()
    }

    /** Costruisce una misura dai punteggi delle competenze, arrotondati e limitati a 0-100. */
    fun daCompetenze(
        competenze: CalcoloCompetenze.PunteggiCompetenze,
        now: Long
    ): EsitoMisura = EsitoMisura(
        data = now,
        livello = competenze.livelloComplessivo.codiceBreve(),
        lessico = competenze.lessico.roundToInt().coerceIn(0, 100),
        grammatica = competenze.grammatica.roundToInt().coerceIn(0, 100),
        comprensione = competenze.comprensione.roundToInt().coerceIn(0, 100),
        produzione = competenze.produzione.roundToInt().coerceIn(0, 100)
    )

    /** Confronta due misure; i giorni non possono essere negativi. */
    fun confronto(iniziale: EsitoMisura, finale: EsitoMisura): Confronto =
        Confronto(
            iniziale = iniziale,
            finale = finale,
            giorni = ((finale.data - iniziale.data) / GIORNO_MS).coerceAtLeast(0L)
        )

    /** Confronta la prima e l'ultima misura di una serie; servono almeno due fotografia. */
    fun daLista(misure: List<EsitoMisura>): Confronto? =
        if (misure.size < 2) null else confronto(misure.first(), misure.last())
}
