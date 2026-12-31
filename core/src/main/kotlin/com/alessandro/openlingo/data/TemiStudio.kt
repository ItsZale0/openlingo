package com.alessandro.openlingo.data

/**
 * Fase 4 SDT — autonomy (scelta del tema): lo studente sceglie il tema, l'app lo
 * passa ai prompt AI (tutor, esercizi, lezioni, gioco di ruolo, correzione) senza
 * imporre contenuti; nessuna meccanica punitiva.
 */
object TemiStudio {

    /** Un tema di studio selezionabile dallo studente. */
    data class Tema(
        val id: String,
        val nome: String,
        val descrizione: String,
        /** Istruzione di una frase per adattare esempi, situazioni e vocabolario al tema. */
        val spunto: String
    )

    val LIBERO = Tema(
        id = "libero",
        nome = "Tema libero",
        descrizione = "Nessun tema fisso: l'app sceglie in base ai tuoi progressi.",
        spunto = ""
    )

    val TUTTI: List<Tema> = listOf(
        LIBERO,
        Tema(
            id = "quotidiano",
            nome = "Vita quotidiana",
            descrizione = "Casa, famiglia, spesa, orari e piccole faccende di tutti i giorni.",
            spunto = "Adatta esempi, situazioni e vocabolario alla vita quotidiana: casa, spesa, famiglia e appuntamenti."
        ),
        Tema(
            id = "lavoro",
            nome = "Lavoro",
            descrizione = "Ufficio, colleghi, clienti, riunioni e mail di lavoro.",
            spunto = "Adatta esempi, situazioni e vocabolario al lavoro: ufficio, colleghi, clienti e riunioni."
        ),
        Tema(
            id = "viaggi",
            nome = "Viaggi",
            descrizione = "Treni, alberghi, indicazioni, biglietti e visite in città nuove.",
            spunto = "Adatta esempi, situazioni e vocabolario ai viaggi: trasporti, alberghi, indicazioni e visite."
        ),
        Tema(
            id = "cultura",
            nome = "Cultura",
            descrizione = "Cinema, libri, mostre, musica e storia.",
            spunto = "Adatta esempi, situazioni e vocabolario alla cultura: cinema, libri, mostre, musica e storia."
        ),
        Tema(
            id = "tecnologia",
            nome = "Tecnologia",
            descrizione = "Computer, internet, smartphone, app e sicurezza online.",
            spunto = "Adatta esempi, situazioni e vocabolario alla tecnologia: computer, internet, smartphone e app."
        ),
        Tema(
            id = "salute",
            nome = "Salute e benessere",
            descrizione = "Visite dal medico, farmacia, palestra, sonno e alimentazione.",
            spunto = "Adatta esempi, situazioni e vocabolario a salute e benessere: medico, farmacia, palestra, sonno e cibo."
        )
    )

    /** Risolve un id (anche con spazi o maiuscole diverse): sconosciuto = tema libero. */
    fun perId(id: String?): Tema =
        TUTTI.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: LIBERO

    /** Riga da aggiungere al prompt AI; vuota per il tema libero. */
    fun istruzione(id: String?): String {
        val tema = perId(id)
        return if (tema.id == LIBERO.id) "" else "\n- Tema scelto dallo studente: ${tema.nome}. ${tema.spunto}"
    }

    /** Combina il contesto personale con l'eventuale tema scelto. */
    fun combinaContesto(contesto: String, temaId: String?): String =
        (contesto.trim() + istruzione(temaId)).trim()
}
