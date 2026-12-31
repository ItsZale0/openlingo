package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.LivelloCEFR

/**
 * Valutazione del traguardo didattico interno del livello corrente.
 *
 * NON è un esame ufficiale né una certificazione riconosciuta: verifica solo
 * che le 4 competenze dell'app abbiano raggiunto la Bestehensgrenze ufficiale
 * del 60% (Goethe/telc/ÖSD), così lo studente vede quali dimensioni consolidare
 * prima di passare al livello successivo.
 */
object ValutazioneTraguardo {

    /** Esito del traguardo per un livello con mini-certificazione prevista. */
    data class EsitoTraguardo(
        val certificazione: CertificazioniUfficiali.MiniCertificazione,
        val punteggioMedio: Float,
        val competenzeMancanti: List<String>,
        val superato: Boolean
    )

    /**
     * Valuta le 4 competenze contro il traguardo del [livello].
     * Restituisce null per i livelli senza mini-certificazione (A0, B2, C1, C2).
     */
    fun valuta(
        livello: LivelloCEFR,
        competenze: CalcoloCompetenze.PunteggiCompetenze
    ): EsitoTraguardo? {
        val certificazione = CertificazioniUfficiali.miniPer(livello) ?: return null
        val soglia = certificazione.soglia
        val punteggi = listOf(
            "Lessico" to competenze.lessico,
            "Grammatica" to competenze.grammatica,
            "Comprensione" to competenze.comprensione,
            "Produzione" to competenze.produzione
        )
        val mancanti = punteggi.filter { it.second < soglia }.map { it.first }
        val medio = punteggi.map { it.second }.average().toFloat()
        return EsitoTraguardo(
            certificazione = certificazione,
            punteggioMedio = medio,
            competenzeMancanti = mancanti,
            superato = mancanti.isEmpty()
        )
    }
}
