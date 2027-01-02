package com.alessandro.openlingo.ui

import com.alessandro.openlingo.i18n.t

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import com.alessandro.openlingo.data.DeduplicaEsercizi
import com.alessandro.openlingo.data.OpzioniQuiz
import com.alessandro.openlingo.data.local.DomandaTest
import com.alessandro.openlingo.data.local.LivelloCEFR
import com.alessandro.openlingo.data.local.TipoDomanda
import com.alessandro.openlingo.data.local.toDomandaTest
import com.alessandro.openlingo.data.remote.EsercizioGenerato
import com.alessandro.openlingo.data.remote.TipoEsercizio
import com.alessandro.openlingo.ui.theme.Spaziature

/** Fasi mutuamente esclusive: il riepilogo non puo' coesistere con una domanda attiva. */
internal enum class FaseProduzione { CARICAMENTO, VUOTO, DOMANDA, RIEPILOGO }

internal fun faseProduzione(
    caricato: Boolean,
    completato: Boolean,
    elencoSize: Int,
    indice: Int
): FaseProduzione = when {
    !caricato -> FaseProduzione.CARICAMENTO
    completato -> FaseProduzione.RIEPILOGO
    elencoSize == 0 -> FaseProduzione.VUOTO
    indice in 0 until elencoSize -> FaseProduzione.DOMANDA
    else -> FaseProduzione.CARICAMENTO
}

@Composable
fun ProduzioneScreen(vm: OpenLingoViewModel, onFatto: () -> Unit = {}) {
    val eserciziGen by vm.eserciziGenProduzione.collectAsStateWithLifecycle()
    val profilo by vm.profiloAttivo.collectAsStateWithLifecycle()
    val livelloUtente = profilo?.stato?.progresso?.livelloCorrente ?: LivelloCEFR.A0
    var elenco by remember { mutableStateOf<List<DomandaTest>>(emptyList()) }
    var caricato by remember { mutableStateOf(false) }
    var tentativo by remember { mutableIntStateOf(0) }
    var completato by remember { mutableStateOf(false) }
    var indice by remember { mutableIntStateOf(0) }
    var rispostaSelezionata by remember { mutableStateOf<Int?>(null) }
    var risultato by remember { mutableStateOf<Boolean?>(null) }
    var punteggio by remember { mutableIntStateOf(0) }
    var erroreGen by remember { mutableStateOf<String?>(null) }

    // Batch SEMPRE fresco: nessun set statico riciclato. Se la generazione fallisce
    // si riusa l'ultimo batch generato dall'AI non ancora completato; se non c'e'
    // nemmeno quello, si mostra l'errore con t("Riprova").
    LaunchedEffect(tentativo) {
        caricato = false
        completato = false
        punteggio = 0
        erroreGen = null
        elenco = emptyList()
        vm.caricaEserciziGenerati()
        val freschi: List<EsercizioGenerato> = try {
            vm.generaEsercizi(TipoEsercizio.PRODUZIONE, quanti = 10)
        } catch (e: Throwable) {
            erroreGen = e.localizedMessage ?: t("Errore di rete")
            emptyList()
        }
        // Deduplica per contenuto: l'AI può restituire la stessa domanda più
        // volte (id nuovi, testo identico). Senza questo la schermata mostrava
        // 18 domande che in realtà erano 5 ripetute.
        val freschiUnici = DeduplicaEsercizi.distinti(freschi) {
            DeduplicaEsercizi.chiave(it.domanda, it.fraseTedesca)
        }
        elenco = if (freschiUnici.isNotEmpty()) {
            freschiUnici.map {
                DomandaTest(
                    id = it.id,
                    tipo = TipoDomanda.GRAMMATICA,
                    domanda = it.domanda,
                    opzioni = it.opzioni,
                    rispostaCorretta = it.rispostaCorretta,
                    spiegazione = it.spiegazione,
                    livelloRichiesto = LivelloCEFR.entries.firstOrNull { l -> l.label == it.livello } ?: LivelloCEFR.A0,
                    tagGrammatica = null
                )
            }
        } else {
            DeduplicaEsercizi.distinti(eserciziGen.filterNot { it.completato }) {
                DeduplicaEsercizi.chiave(it.domanda, it.fraseTedesca)
            }.map { it.toDomandaTest() }
        }
        indice = 0
        rispostaSelezionata = null
        risultato = null
        caricato = true
    }

    // Un solo scroll verticale a livello radice: il riepilogo finale deve
    // scorrere sui display piccoli senza essere tagliato da un Box fillMaxSize.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (faseProduzione(caricato, completato, elenco.size, indice)) {
            FaseProduzione.CARICAMENTO -> Unit

            // Stato vuoto: la generazione non ha prodotto nulla. Niente fallback statico.
            FaseProduzione.VUOTO -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(t("Nessun esercizio generato"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        erroreGen ?: t("Controlla la connessione e riprova."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { tentativo++ }) { Text(t("Riprova")) }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onFatto) { Text(t("Torna indietro")) }
                }
            }

            FaseProduzione.DOMANDA -> {
                val domanda = elenco[indice]
                val mescolate = remember(domanda) {
                    OpzioniQuiz.mescola(
                        domanda.opzioni,
                        domanda.rispostaCorretta,
                        domanda.id.ifBlank { domanda.domanda }
                    )
                }

                // Spiegazione + pulsanti (solo quando la risposta e' fatta)
                val mostraSpiegazione = risultato != null

                // Prossimo: salta quelli gia' completati (in banco)
                val idsCompletati = remember(eserciziGen, domanda.id) {
                    eserciziGen.filter { it.completato }.map { it.id }.toSet() + domanda.id
                }
                val puoiPassare = remember(indice, elenco, idsCompletati) {
                    var next = indice + 1
                    while (next < elenco.size && elenco[next].id in idsCompletati) next++
                    next
                }

                // Progress + livello: si vede che il quiz e' calibrato sul profilo
                IntestazioneEsercizio(
                    indice,
                    elenco.size,
                    etichettaDestra = t("Livello ") + " ${livelloUtente.codiceBreve()}"
                )
                Spacer(Modifier.height(14.dp))

                // Domanda
                CardDomandaEsercizio {
                    Text(
                        text = domanda.domanda,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(Modifier.height(8.dp))

                // Opzioni
                mescolate.opzioni.forEachIndexed { index, opzione ->
                    val selezionato = rispostaSelezionata == index
                    OpzioneRisposta(
                        testo = opzione,
                        stato = when {
                            risultato != null && index == mescolate.corretta -> StatoOpzione.Corretta
                            risultato != null && selezionato -> StatoOpzione.Errata
                            else -> StatoOpzione.Normale
                        },
                        onClick = {
                            if (risultato == null) {
                                rispostaSelezionata = index
                                risultato = index == mescolate.corretta
                                if (risultato == true) punteggio++
                                vm.segnaEsercizioCompletato(TipoEsercizio.PRODUZIONE, domanda.id)
                            }
                        },
                        enabled = risultato == null
                    )
                }

                // Spiegazione
                if (mostraSpiegazione) {
                    PannelloEsito(
                        corretto = risultato == true,
                        titolo = if (risultato == true) t("Corretto! 🎉") else t("Sbagliato"),
                        sottotitolo = if (risultato == true) t("Ottimo!") else t("Riprova."),
                        nota = t(domanda.spiegazione),
                        anima = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                vm.eliminaEsercizioGenerato(TipoEsercizio.PRODUZIONE, domanda.id)
                                if (risultato == true && punteggio > 0) punteggio--
                                elenco = elenco.filterNot { it.id == domanda.id }
                                rispostaSelezionata = null
                                risultato = null
                                if (indice >= elenco.size) indice = (elenco.size - 1).coerceAtLeast(0)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(t("Elimina"))
                        }
                        Button(
                            onClick = {
                                if (puoiPassare < elenco.size) {
                                    indice = puoiPassare
                                    rispostaSelezionata = null
                                    risultato = null
                                } else {
                                    completato = true
                                }
                            },
                            modifier = Modifier.weight(2f)
                        ) {
                            Text(if (puoiPassare < elenco.size) t("Prossimo") else t("Vedi risultato"))
                        }
                    }
                }
            }

            // Risultato finale: solo dopo il completamento, mai durante una domanda.
            FaseProduzione.RIEPILOGO -> {
                val punteggioPct = if (elenco.isNotEmpty()) (punteggio * 100 / elenco.size) else 0
                val errori = elenco.size - punteggio

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(Spaziature.lg),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = t("Punteggio") + ": $punteggio/${elenco.size}",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "$punteggioPct%",
                            style = MaterialTheme.typography.displaySmall
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = t("Errori: $errori"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                LaunchedEffect(completato) {
                    if (completato) {
                        vm.salvaTestProduzione(
                            punteggio = punteggioPct.toFloat(),
                            errori = errori,
                            totale = elenco.size
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onFatto,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(t("Fatto"))
                }
            }
        }
    }

    // Dialogo errore chiave API per generazione esercizi infiniti
    if (erroreGen?.contains(t("Chiave API")) == true) {
        AlertDialog(
            onDismissRequest = { erroreGen = null },
            title = { Text(t("Chiave API necessaria")) },
            text = { Text(t("Per generare esercizi infiniti inserisci una chiave Groq gratuita in Profilo → Tutor AI.")) },

            confirmButton = { TextButton(onClick = { erroreGen = null }) { Text(t("OK")) } }
        )
    }
}
