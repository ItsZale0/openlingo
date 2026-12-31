package com.alessandro.openlingo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Copertura lessicale reale: l'episodio di immersione viene scelto in base
 * alle parole che lo studente conosce davvero, non a una stima fissa.
 */
class CoperturaLessicaleTest {

    private fun storia(episodio: Int, vararg frasi: String): StoriaImmersione = StoriaImmersione(
        livello = "A0",
        serie = "Test",
        episodio = episodio,
        titolo = "Episodio $episodio",
        contesto = "",
        copertura = 95,
        minuti = 3,
        paroleChiave = emptyList(),
        frasi = frasi.map { FraseImmersione("A0", it, "") },
        domande = emptyList()
    )

    @Test
    fun `tokenizza toglie punteggiatura e maiuscole e conserva umlaut`() {
        assertEquals(
            listOf("der", "hund", "bellt"),
            CoperturaLessicale.tokenizza("Der Hund, bellt!")
        )
        assertEquals(
            listOf("äpfel", "süß", "stück"),
            CoperturaLessicale.tokenizza("Äpfel, süß — 2 Stück?")
        )
    }

    @Test
    fun `copertura di testo vuoto known tutto e meta`() {
        assertEquals(1f, CoperturaLessicale.copertura(emptyList(), emptyList()), 0.0001f)
        val frasi = listOf("Der Hund bellt.", "Die Katze schläft.")
        assertEquals(1f, CoperturaLessicale.copertura(frasi, listOf("der", "hund", "bellt", "die", "katze", "schläft")), 0.0001f)
        assertEquals(0.5f, CoperturaLessicale.copertura(frasi, listOf("der", "hund", "bellt")), 0.0001f)
        assertEquals(0f, CoperturaLessicale.copertura(frasi, emptyList()), 0.0001f)
    }

    @Test
    fun `paroleNuove ordina per frequenza e alfabetico e rispetta il massimo`() {
        val frasi = listOf("Der Hund bellt.", "Der Hund läuft.", "Die Katze schläft.")
        val note = listOf("der", "die")
        assertEquals(
            listOf("hund", "bellt", "katze", "läuft", "schläft"),
            CoperturaLessicale.paroleNuove(frasi, note)
        )
        assertEquals(
            listOf("hund", "bellt"),
            CoperturaLessicale.paroleNuove(frasi, note, massimo = 2)
        )
        assertTrueVuoto(CoperturaLessicale.paroleNuove(frasi, note, massimo = 0))
    }

    private fun assertTrueVuoto(lista: List<String>) {
        assertNotNull(lista)
        assertEquals(emptyList<String>(), lista)
    }

    @Test
    fun `coperturaStoria su un episodio reale con tutti i token noti`() {
        val episodio = DidatticaImmersione.storie("A0").first()
        val noti = episodio.frasi.flatMap { CoperturaLessicale.tokenizza(it.tedesco) }
        assertEquals(1f, CoperturaLessicale.coperturaStoria(episodio, noti), 0.0001f)
    }

    @Test
    fun `storiaAdatta sceglie lepisodio sopra il novantacinque percento`() {
        val ignota = storia(1, "Alpha beta gamma delta.")
        val consta = storia(2, "Der Hund bellt.")
        val scelta = CoperturaLessicale.storiaAdatta(
            listOf(ignota, consta),
            listOf("der", "hund", "bellt"),
            giro = 0
        )
        assertEquals(2, scelta!!.episodio)
    }

    @Test
    fun `senza parole note si ruota come storiaAttiva`() {
        val storie = listOf(storia(1, "Der Hund bellt."), storia(2, "Die Katze schläft."))
        assertEquals(1, CoperturaLessicale.storiaAdatta(storie, emptyList(), 0)!!.episodio)
        assertEquals(2, CoperturaLessicale.storiaAdatta(storie, emptyList(), 1)!!.episodio)
        assertEquals(1, CoperturaLessicale.storiaAdatta(storie, emptyList(), 4)!!.episodio)
    }

    @Test
    fun `se nessun episodio raggiunge la soglia sceglie la copertura massima`() {
        val bassa = storia(1, "Alpha beta gamma.")
        val migliore = storia(2, "Der Hund bellt.")
        val scelta = CoperturaLessicale.storiaAdatta(
            listOf(bassa, migliore),
            listOf("der", "hund", "alpha"),
            giro = 0
        )
        assertEquals(2, scelta!!.episodio)
    }

    @Test
    fun `lista vuota restituisce null`() {
        assertNull(CoperturaLessicale.storiaAdatta(emptyList(), listOf("der")))
    }

    @Test
    fun `pianoPreInsegnamento filtra le glosse note e rispetta il massimo`() {
        val s = storia(
            1,
            "Der Hund bellt.",
            "Die Katze schläft.",
            "Der Vogel fliegt."
        ).copy(
            paroleChiave = listOf(
                Glossa("der Hund", "il cane"),
                Glossa("die Katze", "il gatto"),
                Glossa("der Vogel", "l'uccello"),
                Glossa("fliegen", "volare")
            )
        )
        assertEquals(
            listOf("die Katze", "der Vogel", "fliegen"),
            CoperturaLessicale.pianoPreInsegnamento(s, listOf("der", "hund")).map { it.parola }
        )
        assertEquals(
            listOf("die Katze"),
            CoperturaLessicale.pianoPreInsegnamento(
                s,
                listOf("der", "hund"),
                massimo = 1
            ).map { it.parola }
        )
        assertEquals(
            emptyList<Glossa>(),
            CoperturaLessicale.pianoPreInsegnamento(s, listOf("der", "hund"), massimo = 0)
        )
    }

    @Test
    fun `pianoPreInsegnamento non salta una locuzione se manca uno dei token`() {
        val s = storia(1, "Er freut sich.").copy(
            paroleChiave = listOf(Glossa("sich freuen", "rallegrarsi"))
        )
        assertEquals(
            listOf("sich freuen"),
            CoperturaLessicale.pianoPreInsegnamento(s, listOf("sich")).map { it.parola }
        )
        assertEquals(
            emptyList<Glossa>(),
            CoperturaLessicale.pianoPreInsegnamento(s, listOf("SICH", "freuen"))
        )
    }

    @Test
    fun `coperturaDopoPreInsegnamento non scende e sale con le glosse nuove`() {
        val s = storia(1, "Der Hund bellt.", "Die Katze schläft.").copy(
            paroleChiave = listOf(
                Glossa("der Hund", "il cane"),
                Glossa("die Katze", "il gatto"),
                Glossa("bellt", "abbaia"),
                Glossa("schläft", "dorme")
            )
        )
        val prima = CoperturaLessicale.coperturaStoria(s, listOf("der", "hund"))
        val dopo = CoperturaLessicale.coperturaStoriaDopoPreInsegnamento(s, listOf("der", "hund"))
        org.junit.Assert.assertTrue(dopo >= prima)
        org.junit.Assert.assertEquals(1f, dopo, 0.0001f)
    }
}
