package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.RotazioneUnita
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Fase 5 ROADMAP — raccolta locale e anonima per validare le soglie di
 * calibrazione (85%). Nessun identificativo, solo conteggi aggregati;
 * nessuna telemetria di rete. L'esportazione avviene solo su richiesta
 * dell'utente tramite il foglio di condivisione di Android.
 */
object MetricheCalibrazione {

    /** Estremo inferiore della banda di accuratezza da validare (80%). */
    const val BANDA_MIN = 0.80f

    /** Estremo superiore della banda di accuratezza da validare (90%). */
    const val BANDA_MAX = 0.90f

    private val json = Json {
        encodeDefaults = true
        prettyPrint = true
    }

    /** Riepilogo aggregato e anonimo delle rotazioni di esercizi. */
    @Serializable
    data class Riepilogo(
        val creatoIl: Long,
        val unitaTotali: Int,
        val unitaCalibrate: Int,
        val risposteValutate: Int,
        val accuratezzaMedia: Float,
        val inBanda: Float,
        val distribuzioneLivelli: Map<String, Int>
    )

    /**
     * Costruisce il riepilogo dalle rotazioni del profilo attivo.
     *
     * Un'unità è considerata calibrata con almeno [CalibrazioneEsercizi.MIN_CAMPIONE]
     * esiti recenti; tutte le unità contribuiscono comunque al conteggio delle
     * risposte valutate e all'accuratezza media.
     */
    fun riepilogo(rotazioni: Map<String, RotazioneUnita>, now: Long): Riepilogo {
        val unitaTotali = rotazioni.size
        val calibrato = rotazioni.values.filter {
            it.esitiRecenti.size >= CalibrazioneEsercizi.MIN_CAMPIONE
        }
        val risposteValutate = rotazioni.values.sumOf { it.esitiRecenti.size }
        val corrette = rotazioni.values.sumOf { it.esitiRecenti.count { esito -> esito } }
        val accuratezzaMedia = if (risposteValutate == 0) 0f
        else corrette.toFloat() / risposteValutate
        val inBanda = if (calibrato.isEmpty()) 0f else {
            calibrato.count { unita ->
                val acc = CalibrazioneEsercizi.accuratezza(unita.esitiRecenti) ?: 0f
                acc in BANDA_MIN..BANDA_MAX
            }.toFloat() / calibrato.size
        }
        val distribuzioneLivelli = calibrato
            .groupingBy { it.livelloCalibrato.coerceIn(1, 6).toString() }
            .eachCount()
            .toSortedMap()

        return Riepilogo(
            creatoIl = now,
            unitaTotali = unitaTotali,
            unitaCalibrate = calibrato.size,
            risposteValutate = risposteValutate,
            accuratezzaMedia = accuratezzaMedia,
            inBanda = inBanda,
            distribuzioneLivelli = distribuzioneLivelli
        )
    }

    /** Serializza [r] in JSON leggibile, senza alcun nome o identificativo. */
    fun serializza(r: Riepilogo): String = json.encodeToString(Riepilogo.serializer(), r)

    /** Nome del file JSON esportato, con il timestamp dell'esportazione. */
    fun nomeFile(now: Long): String = "openlingo-calibrazione-$now.json"
}
