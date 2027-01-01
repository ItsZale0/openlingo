package com.alessandro.openlingo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.alessandro.openlingo.i18n.Traduttore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Test JVM dei componenti condivisi degli esercizi, con Compose sotto Robolectric. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EsercizioUiTest {

    @get:Rule
    val compose = createComposeRule()

    private var linguaPrecedente = "it"

    @Before
    fun impostaLinguaItaliana() {
        linguaPrecedente = Traduttore.lingua
        Traduttore.lingua = "it"
    }

    @After
    fun ripristinaLingua() {
        Traduttore.lingua = linguaPrecedente
    }

    @Test
    fun opzioneRisposta_clickInvocaCallbackUnaSolaVolta() {
        var click = 0
        compose.setContent {
            MaterialTheme {
                OpzioneRisposta(testo = "Prima scelta", onClick = { click++ })
            }
        }

        compose.onNodeWithText("Prima scelta").assertIsDisplayed().performClick()
        compose.waitForIdle()
        assertEquals(1, click)
    }

    @Test
    fun opzioneRisposta_disabilitataNonInvocaCallback() {
        var click = 0
        compose.setContent {
            MaterialTheme {
                OpzioneRisposta(testo = "Scelta disabilitata", enabled = false, onClick = { click++ })
            }
        }

        compose.onNodeWithText("Scelta disabilitata").assertIsNotEnabled()
        runCatching { compose.onNodeWithText("Scelta disabilitata").performClick() }
        compose.waitForIdle()
        assertEquals(0, click)
    }

    @Test
    fun opzioneRisposta_senzaClickNonHaAzioneClick() {
        compose.setContent {
            MaterialTheme {
                OpzioneRisposta(testo = "Solo lettura")
            }
        }

        compose.onNodeWithText("Solo lettura").assertHasNoClickAction()
    }

    @Test
    fun opzioneRisposta_ascoltaNonAttivaClickDellaRiga() {
        var click = 0
        var ascolto = 0
        compose.setContent {
            MaterialTheme {
                OpzioneRisposta(
                    testo = "Risposta con audio",
                    onClick = { click++ },
                    onAscolta = { ascolto++ }
                )
            }
        }

        compose.onNodeWithContentDescription("Ascolta l'opzione").performClick()
        compose.waitForIdle()
        assertEquals(1, ascolto)
        assertEquals(0, click)

        compose.onNodeWithText("Risposta con audio").performClick()
        compose.waitForIdle()
        assertEquals(1, ascolto)
        assertEquals(1, click)
    }

    @Test
    fun opzioneRisposta_altezzaMinima48dpNormaleESelezionata() {
        var stato by mutableStateOf(StatoOpzione.Normale)
        compose.setContent {
            MaterialTheme {
                OpzioneRisposta(
                    testo = "Opzione $stato",
                    stato = stato,
                    onClick = {},
                    modifier = Modifier.testTag("opzione")
                )
            }
        }
        compose.onNodeWithTag("opzione").assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Opzione Normale").assertIsDisplayed()

        compose.runOnUiThread { stato = StatoOpzione.Selezionata }
        compose.waitForIdle()
        compose.onNodeWithTag("opzione").assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Opzione Selezionata").assertIsDisplayed()
    }

    @Test
    fun opzioneRisposta_letteraEStatiDiEsitoRenderizzano() {
        var stato by mutableStateOf(StatoOpzione.Normale)
        compose.setContent {
            MaterialTheme {
                OpzioneRisposta(testo = "Risposta $stato", stato = stato, lettera = 'A')
            }
        }
        compose.onNodeWithText("A", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Risposta Normale").assertIsDisplayed()

        for (successivo in listOf(StatoOpzione.Corretta, StatoOpzione.Errata)) {
            compose.runOnUiThread { stato = successivo }
            compose.waitForIdle()
            compose.onNodeWithText("Risposta $successivo").assertIsDisplayed()
            compose.onNodeWithText("A", useUnmergedTree = true).assertIsDisplayed()
        }
    }

    @Test
    fun intestazioneEsercizio_mostraIndiceTotaleEDestra() {
        compose.setContent {
            MaterialTheme {
                IntestazioneEsercizio(indice = 0, totale = 5, etichettaDestra = "B1")
            }
        }

        compose.onNodeWithText("Esercizio 1 di 5").assertIsDisplayed()
        compose.onNodeWithText("B1").assertIsDisplayed()
    }

    @Test
    fun cardDomandaEsercizio_mostraEtichettaEContenuto() {
        compose.setContent {
            MaterialTheme {
                CardDomandaEsercizio(etichetta = "Domanda") {
                    Text("contenuto")
                }
            }
        }

        compose.onNodeWithText("Domanda").assertIsDisplayed()
        compose.onNodeWithText("contenuto").assertIsDisplayed()
    }

    @Test
    fun pannelloEsito_correttoMostraTuttiITesti() {
        compose.setContent {
            MaterialTheme {
                PannelloEsito(
                    corretto = true,
                    titolo = "Giusto",
                    sottotitolo = "s",
                    dettaglio = "d",
                    nota = "n"
                )
            }
        }

        compose.onNodeWithText("Giusto").assertIsDisplayed()
        compose.onNodeWithText("s").assertIsDisplayed()
        compose.onNodeWithText("d").assertIsDisplayed()
        compose.onNodeWithText("n").assertIsDisplayed()
    }

    @Test
    fun pannelloEsito_erratoEConRiduciMovimentoNonCrash() {
        var riduciMovimento by mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                val corretto = riduciMovimento
                PannelloEsito(
                    corretto = corretto,
                    titolo = if (corretto) "Giusto" else "Sbagliato",
                    dettaglio = "dettaglio esito",
                    anima = riduciMovimento,
                    riduciMovimento = riduciMovimento
                ) {
                    Text("contenuto esito")
                }
            }
        }
        compose.onNodeWithText("Sbagliato").assertIsDisplayed()
        compose.onNodeWithText("dettaglio esito").assertIsDisplayed()
        compose.onNodeWithText("contenuto esito").assertIsDisplayed()

        compose.runOnUiThread { riduciMovimento = true }
        compose.waitForIdle()
        compose.onNodeWithText("Giusto").assertIsDisplayed()
        compose.onNodeWithText("dettaglio esito").assertIsDisplayed()
    }
}
