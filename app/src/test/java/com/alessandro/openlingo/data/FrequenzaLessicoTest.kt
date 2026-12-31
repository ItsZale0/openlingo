package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.WordEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Il lessico curato deve arrivare in ordine di frequenza d'uso: prima le parole
 * che servono davvero, poi quelle di nicchia. Questi test bloccano una regressione
 * che riportasse l'ordine puramente tematico.
 */
class FrequenzaLessicoTest {

    @Test
    fun `perLivello e ordinato per frequenza crescente`() {
        LessicoLivelli.LIVELLI.forEach { livello ->
            val ranghi = LessicoLivelli.perLivello(livello).map { LessicoLivelli.rangoFrequenza(it.tedesco) }
            assertEquals(
                "Le voci $livello devono essere ordinate per rango di frequenza",
                ranghi.sorted(),
                ranghi
            )
        }
    }

    @Test
    fun `le parole piu frequenti vengono classificate`() {
        listOf("die Zeit", "Zeit", "sein", "haben", "das Haus", "Haus", "geben", "sich freuen", "freuen").forEach { parola ->
            assertTrue("$parola deve avere un rango di frequenza", FrequenzaTedesca.rango(parola) < FrequenzaTedesca.NON_CLASSIFICATA)
        }
        // Il rango ignora articolo e "sich": "die Zeit" e "Zeit" coincidono.
        assertEquals(FrequenzaTedesca.rango("Zeit"), FrequenzaTedesca.rango("die Zeit"))
        assertEquals(FrequenzaTedesca.rango("freuen"), FrequenzaTedesca.rango("sich freuen"))
    }

    @Test
    fun `le parole frequenti vengono prima di quelle rare`() {
        val perLivello = LessicoLivelli.perLivello("A1")
        val comune = perLivello.indexOfFirst { it.tedesco == "die Wohnung" }
        val rara = perLivello.indexOfFirst { it.tedesco == "die Banane" }
        assertTrue("die Wohnung deve essere presente nel lessico A1", comune >= 0)
        assertTrue("die Banane deve essere presente nel lessico A1", rara >= 0)
        assertTrue("die Wohnung ($comune) deve precedere die Banane ($rara)", comune < rara)
    }

    @Test
    fun `gli esercizi di lessico pescano prima le parole piu frequenti`() {
        val parole = (1..200).map { i ->
            WordEntity(
                id = "w$i",
                german = if (i <= 12) "frequent$i" else "rare$i",
                italian = "significato$i",
                level = "A1",
                frequenza = if (i <= 12) i else 1000 + i
            )
        }
        val esercizi = EserciziLessico.costruisci(parole, quante = 4)
        assertTrue("Devono uscire esercizi", esercizi.isNotEmpty())
        assertTrue(
            "Tutte le parole esercitate devono arrivare dal gruppo più frequente",
            esercizi.all { it.parola.frequenza <= 1012 }
        )
    }

    @Test
    fun `le parole da verificare mettono prima le piu frequenti a parita di errori`() {
        val parole = listOf(
            WordEntity(id = "rara", german = "selten", italian = "raro", frequenza = 5000),
            WordEntity(id = "comune", german = "Zeit", italian = "tempo", frequenza = 5)
        )
        val daVerificare = VerificaLessico.paroleDaVerificare(parole, emptyList(), emptyMap(), 10)
        assertEquals("comune", daVerificare.first().id)
    }
}
