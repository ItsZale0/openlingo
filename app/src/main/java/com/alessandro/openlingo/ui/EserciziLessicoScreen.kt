package com.alessandro.openlingo.ui

import com.alessandro.openlingo.i18n.t
import com.alessandro.openlingo.data.LingueTarget

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alessandro.openlingo.data.EserciziLessico
import com.alessandro.openlingo.data.LessicoLivelli
import com.alessandro.openlingo.data.OpzioniQuiz
import com.alessandro.openlingo.data.TipoEsercizioLessico
import com.alessandro.openlingo.ui.theme.AltezzaBottonePrincipale
import com.alessandro.openlingo.ui.theme.dimensioneContenuto

/**
 * Esercizi sul lessico del livello scelto.
 *
 * Sei tipi mescolati (significato, parola tedesca, articolo, cloze, scrivi,
 * ascolto) perché riconoscere una parola è più facile che produrla: alternando
 * le due cose si allena anche il richiamo attivo. L'esito di ogni risposta va
 * nella stessa coda SRS del ripasso ([OpenLingoViewModel.rispondiLessico]).
 */
@Composable
fun EserciziLessicoScreen(vm: OpenLingoViewModel, onIndietro: () -> Unit) {
    val stato by vm.sessioneLessico.collectAsStateWithLifecycle(StatoSessioneLessico())
    val context = LocalContext.current
    val tts = rememberTtsHelper(context)
    val suoniAttivi = ricordaSuoniAttivi(context)
    val riduciMovimento = ricordaMovimentoRidotto(context)

    val esercizio = stato.corrente

    // L'esercizio di ascolto deve pronunciare la parola appena compare.
    LaunchedEffect(stato.indice) {
        if (esercizio?.tipo == TipoEsercizioLessico.ASCOLTO) {
            tts.speak(EserciziLessico.tedescoConArticolo(esercizio.parola))
        }
    }

    LaunchedEffect(stato.indice, stato.mostrata) {
        if (stato.mostrata) {
            FeedbackSensoriale.segna(context, stato.corretta, suoniAttivi)
        }
    }

    ScreenScaffold(t("Esercizi lessico"), onBack = onIndietro, scrollable = false) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(16.dp))

            when {
                stato.totale == 0 -> StatoVuoto(
                    vm = vm,
                    livello = stato.livello
                )

                stato.finita -> Riepilogo(
                    stato = stato,
                    onRipeti = { vm.ripetiLessico() },
                    onChiudi = {
                        vm.chiudiLessico()
                        onIndietro()
                    }
                )

                esercizio != null -> EsercizioCorrente(
                    vm = vm,
                    stato = stato,
                    esercizio = esercizio,
                    riduciMovimento = riduciMovimento,
                    onAscolta = { tts.speak(EserciziLessico.tedescoConArticolo(esercizio.parola)) }
                )
            }
        }
    }
}

@Composable
private fun StatoVuoto(vm: OpenLingoViewModel, livello: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            t("Nessun esercizio pronto"),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            t("Scegli un livello: le parole vengono preparate e aggiunte al ripasso."),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        LessicoLivelli.LIVELLI.forEach { lv ->
            Button(
                onClick = { vm.avviaEserciziLessico(lv) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) { Text(t("Esercizi") + " $lv (${LessicoLivelli.conteggio(lv)})") }
        }
    }
}

@Composable
private fun Riepilogo(
    stato: StatoSessioneLessico,
    onRipeti: () -> Unit,
    onChiudi: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().animateContentSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            t("Sessione completata"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "${stato.giuste} " + t("su") + " ${stato.totale} " + t("corrette"),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(6.dp))
        Text(
            t("Le parole giuste tornano più avanti, quelle sbagliate tornano domani."),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (stato.sbagliate.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                t("Da rivedere:") + " " + stato.sbagliate.distinct().take(8).joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onRipeti,
            modifier = Modifier.fillMaxWidth().height(AltezzaBottonePrincipale())
        ) { Text(t("Nuovo giro")) }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onChiudi,
            modifier = Modifier.fillMaxWidth().height(AltezzaBottonePrincipale())
        ) { Text(t("Torna al lessico")) }
    }
}

@Composable
private fun EsercizioCorrente(
    vm: OpenLingoViewModel,
    stato: StatoSessioneLessico,
    esercizio: com.alessandro.openlingo.data.EsercizioLessico,
    riduciMovimento: Boolean = false,
    onAscolta: () -> Unit
) {
    var testo by remember(stato.indice) { mutableStateOf("") }
    val opzioniMescolate = remember(esercizio) {
        OpzioniQuiz.mescola(esercizio.opzioni, 0, esercizio.domanda).opzioni
    }

    // Il contenuto può superare l'altezza su schermi piccoli: scroll interno.
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
    ) {
        IntestazioneEsercizio(
            stato.indice,
            stato.totale,
            etichettaSinistra = "${stato.indice + 1} / ${stato.totale}",
            etichettaDestra = t("Livello ") + " ${stato.livello}"
        )

        Spacer(Modifier.height(16.dp))

        CardDomandaEsercizio(etichetta = t(esercizio.tipo.etichetta)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TestoConAggiungiParola(
                    testo = t(esercizio.domanda),
                    vm = vm,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.weight(1f)
                )
                if (esercizio.tipo == TipoEsercizioLessico.ASCOLTO) {
                    IconButton(onClick = onAscolta) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = t("Ascolta di nuovo"),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (esercizio.aScelta) {
            opzioniMescolate.forEach { opzione ->
                val scelta = stato.mostrata && stato.rispostaData.trim() == opzione.trim()
                val giusta = stato.mostrata && opzione.trim() == esercizio.corretta.trim()
                OpzioneRisposta(
                    testo = t(opzione),
                    stato = when {
                        giusta -> StatoOpzione.Corretta
                        scelta -> StatoOpzione.Errata
                        else -> StatoOpzione.Normale
                    },
                    onClick = { vm.rispondiLessico(opzione) },
                    modifier = Modifier.padding(vertical = 4.dp),
                    enabled = !stato.mostrata
                )
            }
        } else {
            OutlinedTextField(
                value = testo,
                onValueChange = { testo = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !stato.mostrata,
                label = { Text(t("La tua risposta in ${LingueTarget.PREDEFINITA.nomeItaliano}")) }
            )
            Spacer(Modifier.height(10.dp))
            if (!stato.mostrata) {
                Button(
                    onClick = { vm.rispondiLessico(testo) },
                    enabled = testo.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(AltezzaBottonePrincipale())
                ) { Text(t("Controlla")) }
            }
        }

        if (stato.mostrata) {
            Spacer(Modifier.height(16.dp))
            PannelloEsito(
                corretto = stato.corretta,
                titolo = if (stato.corretta) t("Giusto") else t("Non è questa"),
                dettaglio = t("Risposta corretta:") + " ${esercizio.corretta}",
                nota = esercizio.spiegazione.takeIf { it.isNotBlank() }?.let { t(it) },
                anima = true,
                riduciMovimento = riduciMovimento
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { vm.avantiLessico() },
                modifier = Modifier.fillMaxWidth().height(AltezzaBottonePrincipale())
            ) { Text(if (stato.indice + 1 >= stato.totale) t("Vedi il risultato") else t("Avanti")) }
        }

        Spacer(Modifier.height(24.dp))
    }
}
