package com.alessandro.openlingo.data

/**
 * Copertura lessicale REALE delle immersioni i+1.
 *
 * Finora il campo [StoriaImmersione.copertura] era una stima scritta a mano:
 * non sapeva se lo studente conosceva davvero le parole del testo. Qui la
 * copertura è calcolata sui token delle frasi contro il lessico del profilo,
 * così l'episodio proposto resta comprensibile man mano che il vocabolario
 * cresce, e le parole chiave da pre-insegnare sono quelle mancanti davvero.
 *
 * Soglie da Laufer & Ravenhorst-Kalovski (2010): 95% minimo per la comprensione,
 * 98% ottimale per leggere con fluidità. Se nessun episodio raggiunge il 95%
 * si propone quello con la copertura più alta e si pre-insegnano le parole
 * nuove più frequenti restituite da [paroleNuove].
 */
object CoperturaLessicale {

    /** Copertura minima per considerare un episodio comprensibile (i+1). */
    const val SOGLIA_MINIMA = 0.95f

    /** Copertura ottimale: lettura senza sforzo di decodifica. */
    const val SOGLIA_OTTIMALE = 0.98f

    /** Punteggiatura, cifre e apostrofi separano i token; le lettere restano. */
    private val SEPARATORI = Regex("[^\\p{L}]+")

    /**
     * Tokenizza in minuscolo: conserva lettere e umlaut (äöüß), separa tutto
     * il resto (punteggiatura, cifre, trattini, apostrofi, spazi).
     */
    fun tokenizza(testo: String): List<String> =
        testo.lowercase().split(SEPARATORI).filter { it.isNotEmpty() }

    /** Frazione di token presenti nel lessico noto; testo vuoto = 1f. */
    fun copertura(frasi: List<String>, paroleNote: Collection<String>): Float {
        val tokeni = frasi.flatMap { tokenizza(it) }
        if (tokeni.isEmpty()) return 1f
        val note = paroleNote.flatMapTo(HashSet()) { tokenizza(it) }
        return tokeni.count { it in note }.toFloat() / tokeni.size
    }

    /**
     * Parole sconosciute più frequenti, ordinate per frequenza decrescente e
     * poi alfabeticamente, fino a [massimo]: sono le chiavi da pre-insegnare.
     */
    fun paroleNuove(
        frasi: List<String>,
        paroleNote: Collection<String>,
        massimo: Int = 8
    ): List<String> {
        if (massimo <= 0) return emptyList()
        val note = paroleNote.flatMapTo(HashSet()) { tokenizza(it) }
        val frequenze = HashMap<String, Int>()
        frasi.flatMap { tokenizza(it) }.forEach { token ->
            if (token !in note) frequenze[token] = (frequenze[token] ?: 0) + 1
        }
        return frequenze.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenBy { it.key }
            )
            .map { it.key }
            .take(massimo)
    }

    /** Copertura delle sole frasi della storia (titolo e contesto esclusi). */
    fun coperturaStoria(
        storia: StoriaImmersione,
        paroleNote: Collection<String>
    ): Float = copertura(storia.frasi.map { it.tedesco }, paroleNote)

    /**
     * Piano di pre-insegnamento dinamico: le glosse della storia ancora sconosciute,
     * nell'ordine in cui compaiono, fino a [massimo].
     *
     * Una glossa è considerata già nota solo se TUTTI i suoi token sono noti:
     * così una locuzione come "sich freuen" viene riproposta finché non si
     * conoscono entrambe le parti, e non viene saltata perché si conosce "sich".
     */
    fun pianoPreInsegnamento(
        storia: StoriaImmersione,
        paroleNote: Collection<String>,
        massimo: Int = 8
    ): List<Glossa> {
        if (massimo <= 0) return emptyList()
        val note = paroleNote.flatMapTo(HashSet()) { tokenizza(it) }
        return storia.paroleChiave
            .filter { g -> !tokenizza(g.parola).all { it in note } }
            .take(massimo)
    }

    /**
     * Copertura della storia dopo aver pre-insegnato [pianoPreInsegnamento]:
     * i token delle glosse nuove entrano nel lessico noto per questa lettura.
     */
    fun coperturaStoriaDopoPreInsegnamento(
        storia: StoriaImmersione,
        paroleNote: Collection<String>
    ): Float {
        val note = paroleNote.toMutableList()
        pianoPreInsegnamento(storia, paroleNote).forEach { note += it.parola }
        return coperturaStoria(storia, note)
    }

    /**
     * Sceglie l'episodio più adatto al lessico noto:
     * - senza lessico noto ruota gli episodi come [DidatticaImmersione.storiaAttiva];
     * - se almeno un episodio raggiunge [SOGLIA_MINIMA], ruota tra quelli;
     * - altrimenti sceglie la copertura massima, risolvendo i pareggi a partire
     *   da [giro]. Deterministico per gli stessi ingressi.
     */
    fun storiaAdatta(
        storie: List<StoriaImmersione>,
        paroleNote: Collection<String>,
        giro: Int = 0
    ): StoriaImmersione? {
        if (storie.isEmpty()) return null
        fun indice(size: Int): Int = ((giro % size) + size) % size
        if (paroleNote.isEmpty()) return storie[indice(storie.size)]

        val valutate = storie.map { it to coperturaStoria(it, paroleNote) }
        val eleggibili = valutate.filter { it.second >= SOGLIA_MINIMA }.map { it.first }
        if (eleggibili.isNotEmpty()) return eleggibili[indice(eleggibili.size)]

        val massima = valutate.maxOf { it.second }
        val migliori = valutate.filter { it.second == massima }.map { it.first }
        return migliori[indice(migliori.size)]
    }
}
