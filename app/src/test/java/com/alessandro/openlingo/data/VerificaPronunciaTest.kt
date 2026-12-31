package com.alessandro.openlingo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifica il confronto formativo fra frase modello e trascrizione ASR (Fase 3). */
class VerificaPronunciaTest {

    @Test
    fun `frase esatta da cento percento senza mancanti`() {
        val esito = VerificaPronuncia.confronto("Ich habe einen Hund", "Ich habe einen Hund")
        assertEquals(4, esito.paroleTotali)
        assertEquals(4, esito.paroleCentrate)
        assertEquals(100, esito.percentuale)
        assertTrue(esito.mancanti.isEmpty())
    }

    @Test
    fun `meta delle parole da cinquanta percento e segnala i mancanti`() {
        val esito = VerificaPronuncia.confronto("Ich habe einen Hund", "Ich Hund")
        assertEquals(4, esito.paroleTotali)
        assertEquals(2, esito.paroleCentrate)
        assertEquals(50, esito.percentuale)
        assertEquals(listOf("habe", "einen"), esito.mancanti)
    }

    @Test
    fun `trascrizione vuota da zero percento e tutte le parole mancanti`() {
        val esito = VerificaPronuncia.confronto("Guten Morgen", "")
        assertEquals(2, esito.paroleTotali)
        assertEquals(0, esito.paroleCentrate)
        assertEquals(0, esito.percentuale)
        assertEquals(listOf("guten", "morgen"), esito.mancanti)
    }

    @Test
    fun `parole extra non penalizzano il punteggio`() {
        val esito = VerificaPronuncia.confronto("Ich habe Zeit", "Ja ich habe heute Zeit bitte")
        assertEquals(3, esito.paroleTotali)
        assertEquals(3, esito.paroleCentrate)
        assertEquals(100, esito.percentuale)
        assertTrue(esito.mancanti.isEmpty())
    }

    @Test
    fun `maiuscole e punteggiatura sono ignorate`() {
        val esito = VerificaPronuncia.confronto("Guten Tag, wie geht es?", "guten TAG! wie geht")
        assertEquals(5, esito.paroleTotali)
        assertEquals(4, esito.paroleCentrate)
        assertEquals(80, esito.percentuale)
        assertEquals(listOf("es"), esito.mancanti)
    }

    @Test
    fun `le varianti degli umlaut e dello scharfes s coincidono`() {
        val esito = VerificaPronuncia.confronto("Schön, großer Straße", "schoen grosser strasse")
        assertEquals(3, esito.paroleTotali)
        assertEquals(3, esito.paroleCentrate)
        assertEquals(100, esito.percentuale)
        assertTrue(esito.mancanti.isEmpty())
    }

    @Test
    fun `parole ripetute sono conteggiate come multiset`() {
        val esito = VerificaPronuncia.confronto("sehr sehr gut", "sehr gut")
        assertEquals(3, esito.paroleTotali)
        assertEquals(2, esito.paroleCentrate)
        assertEquals(67, esito.percentuale)
        assertEquals(listOf("sehr"), esito.mancanti)
    }

    @Test
    fun `frase modello vuota da cento percento con zero parole`() {
        val esito = VerificaPronuncia.confronto("   ", "qualsiasi cosa")
        assertEquals(0, esito.paroleTotali)
        assertEquals(0, esito.paroleCentrate)
        assertEquals(100, esito.percentuale)
        assertTrue(esito.mancanti.isEmpty())
    }

    @Test
    fun `tokenizza normalizza umlaut e separa la punteggiatura`() {
        assertEquals(
            listOf("schoen", "gross", "strasse", "heute"),
            VerificaPronuncia.tokenizza("Schön, groß! Straße? heute...")
        )
        assertTrue(VerificaPronuncia.tokenizza("...! ,  ").isEmpty())
    }
}
