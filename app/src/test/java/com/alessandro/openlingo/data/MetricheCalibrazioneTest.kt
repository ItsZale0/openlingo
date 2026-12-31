package com.alessandro.openlingo.data

import com.alessandro.openlingo.data.local.RotazioneUnita
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fase 5: riepilogo locale e anonimo per validare le soglie di calibrazione. */
class MetricheCalibrazioneTest {

    private val now = 1_700_000_000_000L

    @Test
    fun `mappa vuota restituisce tutti zeri`() {
        val r = MetricheCalibrazione.riepilogo(emptyMap(), now)
        assertEquals(now, r.creatoIl)
        assertEquals(0, r.unitaTotali)
        assertEquals(0, r.unitaCalibrate)
        assertEquals(0, r.risposteValutate)
        assertEquals(0f, r.accuratezzaMedia, 0.0001f)
        assertEquals(0f, r.inBanda, 0.0001f)
        assertTrue(r.distribuzioneLivelli.isEmpty())
    }

    @Test
    fun `unita sotto il campione non sono calibrate ma contano nelle risposte`() {
        val rotazioni = mapOf(
            "breve" to RotazioneUnita(
                livelloCalibrato = 5,
                esitiRecenti = listOf(true, true, true, false)
            ),
            "calibrata" to RotazioneUnita(
                livelloCalibrato = 4,
                esitiRecenti = List(5) { true }
            )
        )
        val r = MetricheCalibrazione.riepilogo(rotazioni, now)
        assertEquals(2, r.unitaTotali)
        assertEquals(1, r.unitaCalibrate)
        assertEquals(9, r.risposteValutate)
        assertEquals(8f / 9f, r.accuratezzaMedia, 0.0001f)
        assertEquals(0f, r.inBanda, 0.0001f) // 100% fuori banda
        assertEquals(mapOf("4" to 1), r.distribuzioneLivelli)
    }

    @Test
    fun `in banda include gli estremi 80 e 90 per cento`() {
        val rotazioni = mapOf(
            "min" to RotazioneUnita(esitiRecenti = listOf(true, true, true, true, false)), // 0.80
            "max" to RotazioneUnita(esitiRecenti = List(9) { true } + listOf(false)),      // 0.90
            "sotto" to RotazioneUnita(esitiRecenti = listOf(true, true, true, false, false)),
            "sopra" to RotazioneUnita(esitiRecenti = List(5) { true })
        )
        val r = MetricheCalibrazione.riepilogo(rotazioni, now)
        assertEquals(4, r.unitaCalibrate)
        assertEquals(25, r.risposteValutate)
        assertEquals(21f / 25f, r.accuratezzaMedia, 0.0001f)
        assertEquals(0.5f, r.inBanda, 0.0001f)
    }

    @Test
    fun `distribuzione considera solo calibrate e limita i livelli a 1 e 6`() {
        val rotazioni = mapOf(
            "basso" to RotazioneUnita(livelloCalibrato = 0, esitiRecenti = List(5) { true }),
            "alto" to RotazioneUnita(livelloCalibrato = 9, esitiRecenti = List(5) { true }),
            "medio" to RotazioneUnita(livelloCalibrato = 3, esitiRecenti = List(6) { true }),
            "esclusa" to RotazioneUnita(livelloCalibrato = 2, esitiRecenti = List(4) { true })
        )
        val r = MetricheCalibrazione.riepilogo(rotazioni, now)
        assertEquals(3, r.unitaCalibrate)
        assertEquals(mapOf("1" to 1, "3" to 1, "6" to 1), r.distribuzioneLivelli)
        assertFalse(r.distribuzioneLivelli.containsKey("2"))
    }

    @Test
    fun `serializzazione JSON contiene i campi e nessun nome di profilo`() {
        val rotazioni = mapOf(
            "Mario Rossi" to RotazioneUnita(livelloCalibrato = 4, esitiRecenti = List(5) { true }),
            "Anna Bianchi" to RotazioneUnita(livelloCalibrato = 2, esitiRecenti = List(5) { false })
        )
        val r = MetricheCalibrazione.riepilogo(rotazioni, now)
        val json = MetricheCalibrazione.serializza(r)

        assertTrue(json.contains("\"creatoIl\""))
        assertTrue(json.contains("\"unitaTotali\""))
        assertTrue(json.contains("\"unitaCalibrate\""))
        assertTrue(json.contains("\"risposteValutate\""))
        assertTrue(json.contains("\"accuratezzaMedia\""))
        assertTrue(json.contains("\"inBanda\""))
        assertTrue(json.contains("\"distribuzioneLivelli\""))
        assertFalse(json.contains("Mario"))
        assertFalse(json.contains("Anna"))
        assertEquals(r, Json.decodeFromString(MetricheCalibrazione.Riepilogo.serializer(), json))
    }

    @Test
    fun `nomeFile usa il timestamp passato`() {
        assertEquals(
            "openlingo-calibrazione-1700000000000.json",
            MetricheCalibrazione.nomeFile(now)
        )
    }
}
