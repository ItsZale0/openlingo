package com.alessandro.openlingo.data

import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * HVPT (high variability phonetic training): l'identificazione percettiva di
 * coppie minime si allena meglio quando il parlante e le realizzazioni variano
 * tra prove, non con una sola voce fissa (Uchihara et al. 2025; Lee, Jang &
 * Plonsky 2014). Qui la variabilita' e' approssimata con pitch/rate del TTS:
 * e' un ripiego didattico quando e' installata una sola voce del motore, non
 * una sostituzione di registrazioni di parlanti nativi diversi.
 */
object DiscriminazioneUdito {

    /** Profilo di voce approssimato tramite parametri TTS (pitch, velocita'). */
    data class VoceAscolto(val etichetta: String, val pitch: Float, val velocita: Float)

    /** Cinque profili distinti, abbastanza separati da essere percepibili. */
    val voci: List<VoceAscolto> = listOf(
        VoceAscolto("Voce 1", 0.85f, 0.95f),
        VoceAscolto("Voce 2", 1.15f, 1.0f),
        VoceAscolto("Voce 3", 0.95f, 0.85f),
        VoceAscolto("Voce 4", 1.25f, 1.05f),
        VoceAscolto("Voce 5", 0.75f, 1.0f)
    )

    /** Una prova: si ascolta [bersaglio] tra le due parole della coppia. */
    data class ProvaAscolto(
        val id: String,
        val coppia: Pronuncia.CoppiaMinima,
        val bersaglio: String,
        val alternativa: String,
        val voce: VoceAscolto
    )

    /**
     * Sessione deterministica di [quante] prove: le coppie vengono mescolate
     * con [seme] e percorse in ciclo (cosi' tutte le coppie sono coperte se
     * [quante] >= coppie.size), i bersagli alternano A/B in modo bilanciato e
     * le voci scorrono sui cinque profili. Lista vuota se [quante] <= 0 o
     * se non ci sono coppie.
     */
    fun sessioni(
        coppie: List<Pronuncia.CoppiaMinima> = Pronuncia.coppie,
        seme: Int,
        quante: Int = 12
    ): List<ProvaAscolto> {
        if (coppie.isEmpty() || quante <= 0) return emptyList()
        val ordinate = coppie.shuffled(Random(seme))
        return (0 until quante).map { indice ->
            val coppia = ordinate[indice % ordinate.size]
            val bersaglio = if (indice % 2 == 0) coppia.a else coppia.b
            val alternativa = if (bersaglio == coppia.a) coppia.b else coppia.a
            ProvaAscolto(
                id = "${coppia.a}-${coppia.b}-$indice",
                coppia = coppia,
                bersaglio = bersaglio,
                alternativa = alternativa,
                voce = voci[indice % voci.size]
            )
        }
    }

    /** Esito di una serie di risposte (accuratezza 0f se non ci sono prove). */
    @Serializable
    data class EsitoAscolto(val prove: Int, val corrette: Int) {
        val accuratezza: Float
            get() = if (prove == 0) 0f else corrette.toFloat() / prove
    }

    fun esito(risposte: List<Boolean>): EsitoAscolto =
        EsitoAscolto(risposte.size, risposte.count { it })

    /**
     * Ripasso delle prove sbagliate: stessa coppia e stesso bersaglio, ma voce
     * diversa scelta in modo deterministico (spostamento di 1 o 2 profili),
     * per non ripetere il compito identico.
     */
    fun ripassoErrori(sbagliate: List<ProvaAscolto>, seme: Int): List<ProvaAscolto> {
        val rnd = Random(seme)
        return sbagliate.map { prova ->
            val indice = voci.indexOfFirst { it == prova.voce }.coerceAtLeast(0)
            val passo = if (rnd.nextBoolean()) 1 else 2
            val voceNuova = voci[(indice + passo) % voci.size]
            prova.copy(id = "${prova.id}-rip", voce = voceNuova)
        }
    }

    /** Una risposta e' corretta se coincide con il bersaglio ascoltato. */
    fun giusta(prova: ProvaAscolto, scelta: String): Boolean = scelta == prova.bersaglio
}
