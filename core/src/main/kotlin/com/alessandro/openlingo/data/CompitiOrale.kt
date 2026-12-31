package com.alessandro.openlingo.data

/**
 * Compiti orali task-based (Fase 4), ispirati alle prove di Sprechen del
 * Goethe-Zertifikat (Sprechen Teil 1-3) e alla didattica task-based.
 *
 * Il compito viene PRIMA della spiegazione: l'utente tenta di parlare,
 * si registra e poi riceve il feedback dal tutor AI (output + recast).
 * Secondo Swain (output hypothesis), Lyster & Izquierdo (2009) e
 * Wiboolyasarin et al. (2025), è il tentativo di produzione a rendere
 * visibili le lacune e a rendere efficace la correzione successiva.
 * Gli errori emersi dalla correzione confluiscono nel Quaderno errori
 * per il richiamo dilazionato, non per la sanzione immediata.
 */
object CompitiOrale {

    data class CompitoOrale(
        val id: String,
        val livello: String,
        val titolo: String,
        val scenario: String,
        val obiettivo: String,
        val puntiGuida: List<String>,
        val fraseModello: String
    )

    val tutti: List<CompitoOrale> = listOf(
        // ---- A1: situazioni quotidiane, frasi semplici ----
        CompitoOrale(
            id = "orale-a1-1",
            livello = "A1",
            titolo = "Presentarsi",
            scenario = "Sei al primo giorno di un corso di tedesco e incontri un nuovo compagno.",
            obiettivo = "Dire il proprio nome, la provenienza e cosa si fa.",
            puntiGuida = listOf(
                "Saluta e dì il tuo nome",
                "Dì da dove vieni",
                "Dì cosa fai o studi",
                "Chiedi il nome all'altro"
            ),
            fraseModello = "Hallo, ich heiße Anna. Ich komme aus Italien und ich lerne Deutsch. Wie heißt du?"
        ),
        CompitoOrale(
            id = "orale-a1-2",
            livello = "A1",
            titolo = "Al ristorante",
            scenario = "Sei al ristorante con un amico e vuoi ordinare da bere e da mangiare.",
            obiettivo = "Ordinare in modo gentile e chiedere il conto.",
            puntiGuida = listOf(
                "Attira l'attenzione del cameriere",
                "Ordina una bevanda",
                "Ordina qualcosa da mangiare",
                "Chiedi il conto"
            ),
            fraseModello = "Entschuldigung, ich hätte gern einen Kaffee und ein Stück Kuchen, bitte. Und bitte die Rechnung!"
        ),
        CompitoOrale(
            id = "orale-a1-3",
            livello = "A1",
            titolo = "Chiedere informazioni",
            scenario = "Sei in una città nuova e devi trovare la stazione.",
            obiettivo = "Chiedere indicazioni semplici e ringraziare.",
            puntiGuida = listOf(
                "Chiedi dove si trova la stazione",
                "Chiedi se è lontano",
                "Ringrazia per l'aiuto"
            ),
            fraseModello = "Entschuldigung, wo ist der Bahnhof? Ist es weit von hier? — Nein, gehen Sie geradeaus. — Danke schön!"
        ),
        // ---- A2: racconto semplice, proposte, problemi quotidiani ----
        CompitoOrale(
            id = "orale-a2-1",
            livello = "A2",
            titolo = "Raccontare la giornata",
            scenario = "Un amico ti chiede com'è andata la tua giornata di ieri.",
            obiettivo = "Narrare le azioni della giornata in ordine cronologico.",
            puntiGuida = listOf(
                "Dì a che ora ti sei svegliato",
                "Racconta cosa hai fatto al lavoro o a scuola",
                "Dì cosa hai fatto la sera",
                "Dì com'è stata la giornata"
            ),
            fraseModello = "Gestern bin ich um sieben Uhr aufgestanden. Dann habe ich bis fünf Uhr gearbeitet. Am Abend habe ich mit Freunden gekocht. Es war ein schöner Tag."
        ),
        CompitoOrale(
            id = "orale-a2-2",
            livello = "A2",
            titolo = "Fare una proposta a un amico",
            scenario = "Vorresti trascorrere il weekend insieme a un amico.",
            obiettivo = "Proporre un'attività e accordarsi su giorno e ora.",
            puntiGuida = listOf(
                "Chiedi se è libero nel weekend",
                "Proponi un'attività",
                "Suggerisci giorno e orario",
                "Reagisci alla sua risposta"
            ),
            fraseModello = "Hast du am Samstag Zeit? Wir könnten zusammen wandern gehen. Ich schlage zehn Uhr vor. Passt dir das?"
        ),
        CompitoOrale(
            id = "orale-a2-3",
            livello = "A2",
            titolo = "Descrivere un problema",
            scenario = "Hai un appuntamento dal medico e devi spiegare cosa non va.",
            obiettivo = "Descrivere un disturbo, la durata e chiedere aiuto.",
            puntiGuida = listOf(
                "Dì che cosa ti fa male",
                "Dì da quando hai il problema",
                "Precisa quando peggiora",
                "Chiedi un consiglio"
            ),
            fraseModello = "Ich habe seit zwei Wochen Rückenschmerzen, besonders morgens. Ich kann nicht lange sitzen. Können Sie mir helfen?"
        ),
        // ---- B1: esperienze, opinioni, negoziazione ----
        CompitoOrale(
            id = "orale-b1-1",
            livello = "B1",
            titolo = "Raccontare un'esperienza",
            scenario = "In una conversazione racconti un viaggio che ti ha colpito.",
            obiettivo = "Narrare un evento passato con dettagli e una conclusione.",
            puntiGuida = listOf(
                "Dove e quando è successo",
                "Cosa hai fatto",
                "Cos'è andato bene o male",
                "Cosa hai imparato"
            ),
            fraseModello = "Letztes Jahr war ich eine Woche in Berlin. Wir haben viele Museen besucht und sind viel zu Fuß gegangen. Das Beste war das Brandenburger Tor. Ich habe gelernt, dass Planung wichtig ist, aber auch spontane Momente zählen."
        ),
        CompitoOrale(
            id = "orale-b1-2",
            livello = "B1",
            titolo = "Esprimere un'opinione",
            scenario = "Discuti con un collega del lavoro da casa.",
            obiettivo = "Argomentare pro e contro e motivare la propria posizione.",
            puntiGuida = listOf(
                "Enuncia la tua posizione",
                "Porta un vantaggio",
                "Porta uno svantaggio",
                "Concludi con una proposta"
            ),
            fraseModello = "Ich finde, dass Homeoffice viele Vorteile hat, vor allem die Flexibilität. Allerdings fehlt manchmal der direkte Austausch mit dem Team. Meiner Meinung nach ist eine Mischung aus Büro und Homeoffice am sinnvollsten."
        ),
        CompitoOrale(
            id = "orale-b1-3",
            livello = "B1",
            titolo = "Organizzare qualcosa insieme",
            scenario = "Con un gruppo di amici organizzi una serata.",
            obiettivo = "Proporre, negoziare e decidere un piano comune.",
            puntiGuida = listOf(
                "Proponi data e luogo",
                "Chiedi l'opinione degli altri",
                "Rispondi a un'obiezione",
                "Conferma gli ultimi dettagli"
            ),
            fraseModello = "Wir könnten am Samstagabend zusammen kochen. Was haltet ihr davon? Falls der Samstag nicht passt, können wir auf Sonntag ausweichen. Ich bringe den Salat mit — einverstanden?"
        )
    )

    /**
     * Seleziona i compiti per il livello dell'utente. A0 usa i compiti A1,
     * come nel resto dell'app per i principianti assoluti; un livello
     * sconosciuto ricade su A1 invece di lasciare la schermata vuota.
     */
    fun perLivello(livello: String): List<CompitoOrale> {
        val codice = livello.uppercase().substringBefore(" ").trim().let {
            if (it == "A0") "A1" else it
        }
        return tutti.filter { it.livello == codice }.ifEmpty {
            tutti.filter { it.livello == "A1" }
        }
    }
}
