package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.LivelloCEFR

/**
 * Valori UFFICIALI delle certificazioni linguistiche tedesche, con fonte.
 * Applicati ai livelli dell'app e alle statistiche.
 *
 * Fonti (verificate):
 * - Soglia di superamento 60%: Goethe-Institut "Durchfuehrungsbestimmungen" B1/B2
 *   ("Ein Modul ist bestanden, wenn mindestens 60 Punkte bzw. 60 % erreicht sind"),
 *   telc (60% scritto e orale), ÖSD ZB1 ("mindestens 60 Punkte bzw. 60 %").
 * - Scala di valutazione (Prädikat) Goethe, per modulo da 100 punti.
 * - Wortliste Goethe: A1 ~650, A2 ~1300, B1 ~2400 unita lessicali (RICETTIVE).
 * - Guided learning hours (Cambridge English, cumulate da zero): A1 90-100,
 *   A2 180-200, B1 350-400, B2 500-600.
 */
object CertificazioniUfficiali {

    /** Soglia ufficiale di superamento (Goethe / telc / ÖSD): 60%. */
    const val SOGLIA_SUPERAMENTO = 60f

    /** Scala di valutazione ufficiale Goethe (Prädikat), per modulo da 100 punti. */
    enum class Prädikat(val etichetta: String) {
        SEHR_GUT("sehr gut"),
        GUT("gut"),
        BEFRIEDIGEND("befriedigend"),
        AUSREICHEND("ausreichend"),
        NICHT_BESTANDEN("nicht bestanden")
    }

    /** Converte un punteggio 0-100 nel Prädikat ufficiale Goethe. */
    fun praedikat(punteggio: Float): Prädikat = when {
        punteggio >= 90f -> Prädikat.SEHR_GUT
        punteggio >= 80f -> Prädikat.GUT
        punteggio >= 70f -> Prädikat.BEFRIEDIGEND
        punteggio >= 60f -> Prädikat.AUSREICHEND
        else -> Prädikat.NICHT_BESTANDEN
    }

    /** true se il punteggio supera la soglia ufficiale del 60%. */
    fun supera(punteggio: Float): Boolean = punteggio >= SOGLIA_SUPERAMENTO

    /**
     * Wortliste Goethe ufficiale: unita lessicali RICETTIVE che il candidato
     * deve conoscere al livello (A1 ~650, A2 ~1300, B1 ~2400).
     */
    fun wortlisteRicettiva(livello: LivelloCEFR): Int = when (livello) {
        LivelloCEFR.A0 -> 0
        LivelloCEFR.A1 -> 650
        LivelloCEFR.A2 -> 1300
        LivelloCEFR.B1 -> 2400
        LivelloCEFR.B2 -> 4000
        LivelloCEFR.C1 -> 8000
        LivelloCEFR.C2 -> 16000
    }

    /**
     * Vocabolario ATTIVO richiesto (Goethe: "Als aktiver Wortschatz sollte einem
     * Lernenden auf dieser Stufe etwa die Haelfte dieser circa 650 Eintraege zur
     * Verfuegung stehen" -> attivo = circa meta' della Wortliste ricettiva).
     * E' il valore che l'app usa per il gate "parole mature" del livello.
     */
    fun vocabolarioAttivoRichiesto(livello: LivelloCEFR): Int =
        wortlisteRicettiva(livello) / 2

    /**
     * Guided learning hours cumulate da zero (Cambridge English, ufficiale).
     * Usate come riferimento onesto del "tempo di studio" necessario.
     */
    fun oreGuidaCumulate(livello: LivelloCEFR): IntRange = when (livello) {
        LivelloCEFR.A0 -> 0..0
        LivelloCEFR.A1 -> 90..100
        LivelloCEFR.A2 -> 180..200
        LivelloCEFR.B1 -> 350..400
        LivelloCEFR.B2 -> 500..600
        LivelloCEFR.C1 -> 700..800
        LivelloCEFR.C2 -> 1000..1200
    }

    /**
     * Traguardo didattico interno per livello, con descrittori "so fare"
     * semplificati ispirati al *Quadro Comune Europeo di Riferimento*:
     * Companion Volume (Consiglio d'Europa, 2020).
     *
     * NON è una certificazione ufficiale né un esame riconosciuto: serve a
     * rendere concreto cosa significa aver consolidato A1, A2 o B1 dentro
     * l'app. La soglia di superamento resta quella ufficiale del 60%.
     */
    data class MiniCertificazione(
        val id: String,
        val livello: LivelloCEFR,
        val titolo: String,
        val descrizione: String,
        val descrittori: List<String>,
        val soglia: Float = SOGLIA_SUPERAMENTO
    ) {
        fun superata(punteggio: Float): Boolean = punteggio >= soglia
    }

    /** Mini-certificazioni disponibili: A1, A2, B1. */
    fun miniCertificazioni(): List<MiniCertificazione> = listOf(
        MiniCertificazione(
            id = "mini-a1",
            livello = LivelloCEFR.A1,
            titolo = "Traguardo A1",
            descrizione = "Primi scambi quotidiani: presentarsi, capire, scrivere, parlare.",
            descrittori = listOf(
                "Presentarsi e rispondere a domande semplici su di sé.",
                "Capire frasi brevi e parole familiari in testi semplici.",
                "Scrivere messaggi brevi e compilare un modulo.",
                "Ordinare al ristorante e fare acquisti con frasi semplici."
            )
        ),
        MiniCertificazione(
            id = "mini-a2",
            livello = LivelloCEFR.A2,
            titolo = "Traguardo A2",
            descrizione = "Situazioni di vita quotidiana e scambi semplici con maggiore autonomia.",
            descrittori = listOf(
                "Descrivere la propria vita quotidiana, il lavoro e l'ambiente.",
                "Capire l'essenziale di annunci, dialoghi e brevi testi.",
                "Scrivere brevi messaggi e appunti su argomenti familiari.",
                "Affrontare situazioni quotidiane e scambiare informazioni semplici."
            )
        ),
        MiniCertificazione(
            id = "mini-b1",
            livello = LivelloCEFR.B1,
            titolo = "Traguardo B1",
            descrizione = "Esperienze, opinioni e conversazioni su temi noti con frasi collegate.",
            descrittori = listOf(
                "Raccontare esperienze, progetti e opinioni con frasi collegate.",
                "Capire i punti principali di testi e discorsi su temi noti.",
                "Scrivere testi semplici su argomenti familiari o di interesse.",
                "Gestire conversazioni su temi quotidiani e raccontare un'esperienza."
            )
        )
    )

    /** Mini-certificazione del livello richiesto, oppure null se non prevista. */
    fun miniPer(livello: LivelloCEFR): MiniCertificazione? =
        miniCertificazioni().firstOrNull { it.livello == livello }
}
