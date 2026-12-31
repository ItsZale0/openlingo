package com.alessandro.openlingo.ui

import com.alessandro.openlingo.i18n.t

import androidx.compose.foundation.layout.*
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import com.alessandro.openlingo.data.CompitiOrale
import com.alessandro.openlingo.data.RotoreEsercizi
import com.alessandro.openlingo.data.Sprechuebungen
import com.alessandro.openlingo.data.local.FeedbackEntry
import com.alessandro.openlingo.ui.theme.Spaziature
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import com.alessandro.openlingo.data.LingueTarget

/**
 * Sprechübungen: esercizi di produzione orale. L'utente legge il prompt,
 * parla, si registra e confronta con la risposta modello (letta dal TTS).
 * Copre i formati del Goethe-Zertifikat (Sprechen Teil 1-3) e le
 * Partnerseiten della Grammatik Aktiv.
 */
@Composable
fun SprechuebungenScreen(
    vm: OpenLingoViewModel,
    onIndietro: () -> Unit = {}
) {
    val context = LocalContext.current
    val tts = rememberTtsHelper(context, LingueTarget.PREDEFINITA.locale)
    val registratore = remember { RegistratoreAudio(context) }
    val profilo by vm.profiloAttivo.collectAsStateWithLifecycle(null)
    val livello = profilo?.stato?.progresso?.livelloCorrente?.codiceBreve() ?: "A1"
    val mostraMedico by vm.mostraContestoMedico.collectAsStateWithLifecycle()
    val contesto by vm.contestoUtente.collectAsStateWithLifecycle()
    val mostraSanitario = remember(mostraMedico, contesto) {
        Sprechuebungen.contestoSanitarioRichiesto(mostraMedico, contesto)
    }
    val prompts = remember(livello, mostraSanitario) { Sprechuebungen.perLivello(livello, mostraSanitario) }
    // Ogni giorno si riparte da un esercizio diverso del banco: la stessa
    // lista "gira" senza bisogno di salvare nulla.
    val indiciGiorno = remember(livello, prompts, mostraSanitario) {
        RotoreEsercizi.ordine(t("sprech-$livello-$mostraSanitario"), prompts.size)
    }
    var indice by remember(livello, mostraSanitario) { mutableIntStateOf(0) }
    var registrando by remember { mutableStateOf(false) }
    var messaggio by remember { mutableStateOf<String?>(null) }
    var permessoNegato by remember { mutableStateOf(false) }
    var valutazione by remember(indice) { mutableIntStateOf(0) }

    // Compiti orali task-based (Fase 4): stato separato dal banco di prompt.
    var modalitaCompiti by remember { mutableStateOf(false) }
    val compiti = remember(livello) { CompitiOrale.perLivello(livello) }
    var indiceCompito by remember(livello) { mutableIntStateOf(0) }
    var testoRisposta by remember { mutableStateOf("") }
    var testoInviato by remember { mutableStateOf<String?>(null) }
    val correzioneInCorso by vm.correzioneInCorso.collectAsStateWithLifecycle(false)
    val risposte by vm.risposte.collectAsStateWithLifecycle()
    val apiKey by vm.tutorApiKey.collectAsStateWithLifecycle("")

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concesso ->
        if (concesso) {
            permessoNegato = false
            if (registratore.avvia() != null) {
                registrando = true
                messaggio = t("Registrazione in corso: parla, poi premi Stop.")
            }
        } else {
            permessoNegato = true
        }
    }

    fun avviaRegistrazione() {
        tts.stop()
        registratore.fermaRiproduzione()
        val concesso = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!concesso) {
            launcher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        if (registratore.avvia() != null) {
            registrando = true
            messaggio = t("Registrazione in corso: parla, poi premi Stop.")
        } else {
            messaggio = t("Microfono non disponibile su questo dispositivo.")
        }
    }

    fun fermaRegistrazione() {
        registratore.ferma()
        registrando = false
        messaggio = t("Registrazione pronta: riascoltala e confrontala con il modello.")
    }

    DisposableEffect(Unit) {
        onDispose { registratore.rilascia(); tts.stop() }
    }

    // Se l'app perde il primo piano mentre registri (chiamata, switch app,
    // riempimento della batteria col microfono attivo), ferma subito la
    // registrazione: MediaRecorder attivo in background fa killare il processo
    // da Android e all'utente appare come una chiusura/crash improvvisa.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val osservatore = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_STOP && registratore.inRegistrazione) {
                registratore.ferma()
                registrando = false
                messaggio = t("Registrazione interrotta: riascoltala e confronta con il modello.")
            }
        }
        lifecycleOwner.lifecycle.addObserver(osservatore)
        onDispose { lifecycleOwner.lifecycle.removeObserver(osservatore) }
    }

    val prompt = prompts.getOrNull(indiciGiorno.getOrNull(indice) ?: indice)
    val compito = compiti.getOrNull(indiceCompito)

    ScreenScaffold(t("Esercizi di conversazione"), onBack = onIndietro) {
        // Nessun verticalScroll qui: ScreenScaffold avvolge gia' il contenuto
        // in uno scroll verticale. Due scroll annidati fanno crashare Compose
        // (IllegalStateException: infinite max height constraints, v1.47.0).
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spaziature.sm)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spaziature.sm)) {
                FilterChip(
                    selected = !modalitaCompiti,
                    onClick = { modalitaCompiti = false },
                    label = { Text(t("Esercizi")) }
                )
                FilterChip(
                    selected = modalitaCompiti,
                    onClick = { modalitaCompiti = true },
                    label = { Text(t("Compiti")) }
                )
            }
            if (modalitaCompiti) {
                if (compito == null) {
                    Text(t("Nessun esercizio per questo livello."))
                } else {
                    CardCompitoOrale(
                        compito = compito,
                        indice = indiceCompito,
                        totale = compiti.size,
                        tts = tts,
                        registrando = registrando,
                        permessoNegato = permessoNegato,
                        messaggio = messaggio,
                        haRegistrazione = registratore.ultimoFile != null,
                        testoRisposta = testoRisposta,
                        onTestoRisposta = { testoRisposta = it },
                        correzioneInCorso = correzioneInCorso,
                        risposte = risposte,
                        testoInviato = testoInviato,
                        apiKey = apiKey,
                        descrittoriSalvati = profilo?.stato?.descrittoriOrale.orEmpty(),
                        onDescrittore = { chiave, raggiunto ->
                            vm.salvaDescrittoreOrale(chiave, raggiunto)
                        },
                        onAvviaRegistrazione = ::avviaRegistrazione,
                        onFermaRegistrazione = ::fermaRegistrazione,
                        onRiproduci = { registratore.ultimoFile?.let { registratore.riproduci(it) } },
                        onCorreggi = {
                            testoInviato = testoRisposta
                            vm.inviaRisposta(testoRisposta)
                        },
                        onPrecedente = { if (indiceCompito > 0) indiceCompito-- },
                        onSuccessivo = { if (indiceCompito < compiti.size - 1) indiceCompito++ }
                    )
                }
            } else if (prompt == null || prompts.isEmpty()) {
                Text(t("Nessun esercizio per questo livello."))
            } else {
                val chiaveOrale = "orale|${livello}|${prompt.situazione}|${prompt.prompt}"
                val votoSalvato = profilo?.stato?.autovalutazioniOrale?.get(chiaveOrale) ?: 0
                LaunchedEffect(chiaveOrale, votoSalvato) {
                    if (valutazione == 0 && votoSalvato > 0) valutazione = votoSalvato
                }
                Text(
                    t("Esercizi di produzione orale: leggi la situazione, parla, registrati e confronta con il modello.") + " " + t("Livello ") + " ${prompt.livello} " + t("."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${indice + 1} " + t("di") + " ${prompts.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(Spaziature.md)) {
                        Text(
                            t(prompt.situazione).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            t(prompt.prompt),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            t("Vocabolario utile") + ": " + prompt.vocabolario.joinToString(", ") { t(it) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Modello
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(Spaziature.md)) {
                        Text(t("Risposta modello"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(prompt.modello, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(Spaziature.sm)) {
                            OutlinedButton(onClick = { tts.speak(prompt.modello, 0.8f) }) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(t("Ascolta (lento)"))
                            }
                            OutlinedButton(onClick = { tts.speak(prompt.modello, 1f) }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(t("Ascolta"))
                            }
                        }
                    }
                }

                // Registrazione
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(Spaziature.md)) {
                        Text(t("La tua registrazione"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(Spaziature.sm)) {
                            Button(
                                onClick = { if (registrando) fermaRegistrazione() else avviaRegistrazione() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(if (registrando) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (registrando) "Stop" else t("Registra"))
                            }
                            OutlinedButton(
                                onClick = { registratore.ultimoFile?.let { registratore.riproduci(it) } },
                                enabled = registratore.ultimoFile != null && !registrando,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(t("Riascolta"))
                            }
                        }
                        Column(Modifier.fillMaxWidth().animateContentSize()) {
                            messaggio?.let {
                                Spacer(Modifier.height(6.dp))
                                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (permessoNegato) {
                                Spacer(Modifier.height(6.dp))
                                Text(t("Permesso microfono negato. Attivalo nelle impostazioni."), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                // Autovalutazione
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(Spaziature.md)) {
                        Text(t("Autovalutazione"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(t("Quanto è stata fluente la tua risposta? (1 = molto difficile, 5 = fluida)"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (1..5).forEach { v ->
                                FilterChip(
                                    selected = valutazione == v || (valutazione == 0 && votoSalvato == v),
                                    onClick = {
                                        valutazione = v
                                        vm.salvaAutovalutazioneOrale(chiaveOrale, v)
                                    },
                                    label = { Text(v.toString()) }
                                )
                            }
                        }
                    }
                }

                // Navigazione
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spaziature.sm)
                ) {
                    OutlinedButton(
                        onClick = { if (indice > 0) indice-- },
                        enabled = indice > 0,
                        modifier = Modifier.weight(1f)
                    ) { Text(t("Precedente")) }
                    Button(
                        onClick = { if (indice < prompts.size - 1) { indice++; valutazione = 0 } },
                        enabled = indice < prompts.size - 1,
                        modifier = Modifier.weight(1f)
                    ) { Text(t("Prossimo")) }
                }
            }
        }
    }
}

/**
 * Compito orale task-based: scenario, obiettivo, punti guida e frase modello;
 * l'utente tenta prima di parlare, poi può riascoltarsi e chiedere la
 * correzione al tutor (output + recast). Gli errori rilevati confluiscono
 * nel Quaderno errori tramite [OpenLingoViewModel.inviaRisposta].
 */
@Composable
private fun CardCompitoOrale(
    compito: CompitiOrale.CompitoOrale,
    indice: Int,
    totale: Int,
    tts: TtsHelper,
    registrando: Boolean,
    permessoNegato: Boolean,
    messaggio: String?,
    haRegistrazione: Boolean,
    testoRisposta: String,
    onTestoRisposta: (String) -> Unit,
    correzioneInCorso: Boolean,
    risposte: List<FeedbackEntry>,
    testoInviato: String?,
    apiKey: String,
    descrittoriSalvati: Map<String, Boolean>,
    onDescrittore: (String, Boolean) -> Unit,
    onAvviaRegistrazione: () -> Unit,
    onFermaRegistrazione: () -> Unit,
    onRiproduci: () -> Unit,
    onCorreggi: () -> Unit,
    onPrecedente: () -> Unit,
    onSuccessivo: () -> Unit
) {
    val inviato = testoInviato?.trim()
    val correzioneTutor = if (inviato == null) null
    else risposte.firstOrNull { it.testo.trim() == inviato && !it.correzione.isNullOrBlank() }?.correzione

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spaziature.sm)
    ) {
        Text(
            t("Compito") + " ${indice + 1} " + t("di") + " $totale",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(Spaziature.md)) {
                Text(
                    t(compito.titolo).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    t(compito.scenario),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    t("Obiettivo") + ": " + t(compito.obiettivo),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    t("Punti guida"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                compito.puntiGuida.forEach { punto ->
                    Text(
                        "• " + t(punto),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    t("Cosa so fare"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                compito.descrittori.forEach { descrittore ->
                    val chiave = "${compito.id}|$descrittore"
                    val salvato = descrittoriSalvati[chiave]
                    Text(
                        "• " + t(descrittore),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = salvato == true,
                            onClick = { onDescrittore(chiave, true) },
                            label = { Text(t("Sì"), style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = salvato == false,
                            onClick = { onDescrittore(chiave, false) },
                            label = { Text(t("Non ancora"), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        // Frase modello in tedesco (non tradotta) con TTS lento.
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spaziature.md)) {
                Text(
                    t("Frase modello"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(compito.fraseModello, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { tts.speak(compito.fraseModello, 0.8f) }) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(t("Ascolta (lento)"))
                }
            }
        }

        // Registrazione: condivide stato e permesso con la modalità esercizi.
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spaziature.md)) {
                Text(t("La tua registrazione"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(Spaziature.sm)) {
                    Button(
                        onClick = { if (registrando) onFermaRegistrazione() else onAvviaRegistrazione() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(if (registrando) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (registrando) "Stop" else t("Registra"))
                    }
                    OutlinedButton(
                        onClick = onRiproduci,
                        enabled = haRegistrazione && !registrando,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(t("Riascolta"))
                    }
                }
                Column(Modifier.fillMaxWidth().animateContentSize()) {
                    messaggio?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (permessoNegato) {
                        Spacer(Modifier.height(6.dp))
                        Text(t("Permesso microfono negato. Attivalo nelle impostazioni."), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // Correzione con il tutor AI (output + recast, errori al Quaderno).
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spaziature.md)) {
                OutlinedTextField(
                    value = testoRisposta,
                    onValueChange = onTestoRisposta,
                    label = { Text(t("Scrivi o trascrivi cosa hai detto")) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onCorreggi,
                    enabled = testoRisposta.isNotBlank() && !correzioneInCorso
                ) {
                    Text(t("Correggi con il tutor"))
                }
                Column(Modifier.fillMaxWidth().animateContentSize()) {
                    when {
                        correzioneInCorso -> {
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    t("Il tutor sta correggendo il tuo testo…"),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        correzioneTutor != null -> {
                            Spacer(Modifier.height(8.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Column(Modifier.padding(Spaziature.sm)) {
                                    MarkdownText(
                                        markdown = correzioneTutor,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                        apiKey.isBlank() -> {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                t("Per ricevere la correzione serve una chiave API gratuita (Profilo → Tutor AI)."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Navigazione tra i compiti del livello.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spaziature.sm)
        ) {
            OutlinedButton(
                onClick = onPrecedente,
                enabled = indice > 0,
                modifier = Modifier.weight(1f)
            ) { Text(t("Precedente")) }
            OutlinedButton(
                onClick = onSuccessivo,
                enabled = indice < totale - 1,
                modifier = Modifier.weight(1f)
            ) { Text(t("Prossimo compito")) }
        }
    }
}
