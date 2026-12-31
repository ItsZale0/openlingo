package com.alessandro.openlingo.data

/**
 * Ranghi di frequenza del lessico tedesco (indicativi, uso quotidiano).
 *
 * Perché esiste: il lessico curato è organizzato per tema, non per utilità.
 * "die Banane" non deve arrivare prima di "geben" o "die Zeit". Le parole in
 * cima a [ordinate] sono quelle che coprono la maggior parte del parlato e
 * dello scritto comune: studiarle prima è la leva più forte per capire in fretta.
 *
 * Il rango è 1-based: più basso = più frequente. Le parole non presenti nella
 * tabella valgono [NON_CLASSIFICATA] e finiscono in coda, nell'ordine originale.
 * La tabella è un elenco di lemma (senza articolo, minuscolo): la normalizzazione
 * gestisce "die Wohnung", "sich freuen" e i verbi separabili come "aufstehen".
 */
object FrequenzaTedesca {

    /** Valore per le voci non presenti in tabella: vanno dopo tutte le classificate. */
    const val NON_CLASSIFICATA: Int = Int.MAX_VALUE

    /**
     * Lemmi in ordine di frequenza d'uso (dal più frequente al meno frequente).
     * I primi ~400 coprono i verbi, i nomi, gli aggettivi e gli avverbi che
     * tornano in quasi ogni frase quotidiana.
     */
    private val ordinate: List<String> by lazy {
        GREZZO.trim().split(Regex("\\s+")).map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
    }

    private val indicePerLemma: Map<String, Int> by lazy {
        ordinate.withIndex().associate { (i, lemma) -> lemma to (i + 1) }
    }

    /** Forma di confronto: minuscolo, senza articolo, senza "sich". */
    fun normalizza(tedesco: String): String {
        var t = tedesco.trim().lowercase()
        t = t.removePrefix("der ").removePrefix("die ").removePrefix("das ").trim()
        t = t.removePrefix("sich ").trim()
        return t
    }

    /** Rango di frequenza (1 = più frequente). [NON_CLASSIFICATA] se sconosciuta. */
    fun rango(tedesco: String): Int = rangoDi(normalizza(tedesco)) ?: NON_CLASSIFICATA

    /** Rango noto, oppure null se la parola non è in tabella. */
    fun rangoDi(lemmaNormalizzato: String): Int? = indicePerLemma[lemmaNormalizzato]

    /** Quante parole classificate contiene la tabella (usato dai test). */
    fun classificate(): Int = ordinate.size

    // Verbi, nomi e aggettivi più frequenti della lingua tedesca quotidiana.
    private val GREZZO = """
        sein haben werden können müssen sagen machen gehen kommen wollen
        geben sehen wissen lassen finden denken sprechen nehmen stehen bringen
        fahren laufen lesen schreiben essen trinken schlafen wohnen arbeiten
        lernen verstehen fragen antworten spielen kaufen bezahlen brauchen
        bleiben beginnen anfangen aufstehen anrufen ankommen abfahren mitnehmen
        einkaufen aufmachen zumachen helfen freuen gefallen gehören passen schmecken
        folgen danken warten suchen hören schauen gucken zeigen erklären
        erzählen bitten dürfen mögen möchten sollen halten liegen sitzen hängen
        stellen legen setzen treffen kennen heißen scheinen wirken gelten
        entstehen entwickeln erreichen ermöglichen versuchen ändern nutzen
        benutzen verwenden bieten bilden bestehen enthalten erhalten bekommen
        kriegen schicken senden öffnen schließen starten stoppen enden wachsen
        steigen sinken fallen ziehen drücken tragen holen greifen werfen fangen
        fliegen reisen schwimmen tanzen singen lachen weinen lieben hassen hoffen
        wünschen glauben meinen vergessen erinnern kennenlernen einladen besuchen
        bringen kosten gelten handeln fragen fehlen klappen funktionieren
        passieren stattfinden teilnehmen mitkommen mitbringen aufhören
        aufräumen einschlafen aufwachen fernsehen anziehen ausziehen umziehen
        einziehen aussteigen einsteigen umsteigen abholen
        zeit jahr tag mal mensch mann frau kind leben welt hand auge haus
        arbeit geld frage problem land stadt weg ende teil seite beispiel
        möglichkeit grund fall punkt stunde minute woche monat abend morgen
        nacht wasser essen zimmer wohnung tür fenster auto zug bahnhof flughafen
        straße platz schule universität kurs lehrer lehrerin student studentin
        arzt ärztin krankenhaus apotheke medikament gesundheit familie mutter
        vater eltern bruder schwester freund freundin name sprache wort satz
        buch zeitung musik film sport fußball spiel bild farbe kleidung hemd
        hose jacke schuhe brot milch kaffee tee bier wein obst gemüse fleisch
        fisch apfel kartoffel frühstück mittagessen abendessen restaurant hotel
        reise urlaub koffer ticket flugzeug computer telefon handy internet preis
        euro geschäft laden markt supermarkt sonne regen wetter sommer winter
        frühling herbst montag dienstag mittwoch donnerstag freitag samstag
        sonntag januar februar märz april mai juni juli august september oktober
        november dezember geburtstag geschenk party glück angst lust spaß ruhe
        ordnung sicherheit umwelt energie technik wissenschaft forschung ergebnis
        entwicklung erfahrung meinung information nachricht gespräch diskussion
        lösung entscheidung unterschied vergleich vorteil nachteil pflicht
        aufgabe verantwortung erfolg ziel plan idee traum hoffnung wunsch
        bedürfnis interesse hobby freizeit ferien kindergarten ausbildung studium
        prüfung note zeugnis beruf firma chef kollege kunde projekt termin
        besprechung vertrag rechnung steuer versicherung bank konto kredit miete
        strom heizung müll wäsche küche badezimmer schlafzimmer garten balkon
        tisch stuhl bett schrank sofa lampe schlüssel kühlschrank herd
        gut schlecht groß klein neu alt jung schön hässlich schnell langsam
        einfach schwierig schwer leicht richtig falsch wichtig teuer billig
        viel wenig mehr weniger alle alles einige viele wenige andere gleich
        verschieden ganz halb voll leer offen geschlossen frei beschäftigt
        fertig bereit müde krank gesund glücklich traurig froh zufrieden sicher
        gefährlich möglich unmöglich notwendig nötig üblich bekannt unbekannt
        klar deutlich genau ungefähr fast kaum schon noch immer nie oft
        manchmal selten bald jetzt heute gestern morgen hier dort da oben unten
        links rechts vorne hinten innen außen nahe weit zusammen allein auch
        aber oder und weil dass wenn als damit obwohl trotzdem deshalb deswegen
        sonst also doch ja nein nicht kein sehr zu so wie was wer wo wann warum
        wieso welcher diese jene mein dein sein ihr unser euer
    """.trimIndent()
}
