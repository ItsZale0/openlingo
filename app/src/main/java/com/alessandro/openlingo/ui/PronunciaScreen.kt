package com.alessandro.openlingo.ui

import com.alessandro.openlingo.i18n.t

import android.Manifest
import androidx.compose.animation.animateContentSize
import android.content.Context
import com.alessandro.openlingo.data.RotoreEsercizi
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.alessandro.openlingo.data.DiscriminazioneUdito
import com.alessandro.openlingo.data.LingueTarget
import com.alessandro.openlingo.data.Pronuncia
import com.alessandro.openlingo.ui.theme.Spaziature
import java.io.File

enum class SezionePronuncia(val etichetta: String) {
    COPPIE("Coppie minime"),
    FRASI("Frasi"),
    CONSIGLI("Regole"),
    ASCOLTO("Discrimina")
}

/** Registratore audio minimale: un solo file in cache, riascoltabile. */
class RegistratoreAudio(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    var ultimoFile: File? = null
        private set

    val inRegistrazione: Boolean get() = recorder != null

    @Suppress("DEPRECATION")
    fun avvia(): File? {
        if (recorder != null) return ultimoFile
        val file = File(context.cacheDir, "pronuncia_${System.currentTimeMillis()}.m4a")
        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context)
        else MediaRecorder()
        return try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44100)
            r.setAudioEncodingBitRate(96000)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            ultimoFile = file
            file
        } catch (e: Exception) {
            runCatching { r.release() }
            recorder = null
            null
        }
    }

    fun ferma() {
        val r = recorder ?: return
        recorder = null
        runCatching { r.stop() }
        runCatching { r.release() }
    }

    fun riproduci(file: File) {
        fermaRiproduzione()
        player = MediaPlayer().apply {
            runCatching {
                setDataSource(file.absolutePath)
                setOnCompletionListener { release() }
                prepare()
                start()
            }
        }
    }

    fun fermaRiproduzione() {
        player?.let { runCatching { it.release() } }
        player = null
    }

    fun rilascia() {
        ferma()
        fermaRiproduzione()
    }
}

/**
 * Pronuncia: coppie minime, scioglilingua, frasi cliniche e regole.
 * Si ascolta il modello tedesco (anche rallentato) e ci si registra per
 * confrontare la propria produzione.
 */
@Composable
fun PronunciaScreen(
    vm: OpenLingoViewModel,
    onIndietro: () -> Unit = {}
) {
    val context = LocalContext.current
    val tts = rememberTtsHelper(context, LingueTarget.PREDEFINITA.locale)
    val registratore = remember { RegistratoreAudio(context) }
    var sezione by rememberSaveable { mutableStateOf(SezionePronuncia.COPPIE) }
    var idAttivo by remember { mutableStateOf<String?>(null) }
    var registrando by remember { mutableStateOf(false) }
    var permessoNegato by remember { mutableStateOf(false) }
    var messaggio by remember { mutableStateOf<String?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concesso ->
        if (concesso) {
            permessoNegato = false
            if (registratore.avvia() != null) {
                registrando = true
                messaggio = t("Registrazione in corso: leggi la frase, poi premi Stop.")
            }
        } else {
            permessoNegato = true
        }
    }

    fun avviaRegistrazione(id: String) {
        tts.stop()
        registratore.fermaRiproduzione()
        val concesso = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!concesso) {
            idAttivo = id
            launcher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        if (registratore.avvia() != null) {
            idAttivo = id
            registrando = true
            messaggio = t("Registrazione in corso: leggi la frase, poi premi Stop.")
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

    // Come in Sprechuebungen: niente microfono attivo quando l'app perde il
    // primo piano (Android ucciderebbe il processo e sembrerebbe un crash).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val osservatore = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_STOP && registratore.inRegistrazione) {
                registratore.ferma()
                registrando = false
                messaggio = t("Registrazione interrotta: riascoltala e confrontala con il modello.")
            }
        }
        lifecycleOwner.lifecycle.addObserver(osservatore)
        onDispose { lifecycleOwner.lifecycle.removeObserver(osservatore) }
    }

    ScreenScaffold(t("Pronuncia"), onBack = onIndietro) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spaziature.sm)
        ) {
            Text(
                t("Ascolta il modello (anche a 0,7x), ripeti e registrati. Il riconoscimento vocale non basta: l'orecchio va allenato sulle coppie minime."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spaziature.xs)
            ) {
                SezionePronuncia.entries.forEach { s ->
                    FilterChip(
                        selected = s == sezione,
                        onClick = { sezione = s },
                        label = { Text(t(s.etichetta)) }
                    )
                }
            }

            Column(Modifier.fillMaxWidth().animateContentSize()) {
                messaggio?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                if (permessoNegato) {
                    Text(
                        t("Permesso microfono negato: puoi comunque ascoltare i modelli."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            when (sezione) {
                SezionePronuncia.COPPIE -> {
                    RotoreEsercizi.ordine("pronuncia-coppie", Pronuncia.coppie.size)
                        .map { Pronuncia.coppie[it] }.forEach { coppia ->
                        val id = "${coppia.a}-${coppia.b}"
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(Spaziature.md)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        coppia.a,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(t("  vs  "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        coppia.b,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    "${t(coppia.italianoA)} / ${t(coppia.italianoB)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(t(coppia.nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(Spaziature.sm))
                                Row(horizontalArrangement = Arrangement.spacedBy(Spaziature.xs)) {
                                    OutlinedButton(onClick = { tts.speak(coppia.a, velocita = 0.7f) }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(coppia.a, maxLines = 1)
                                    }
                                    OutlinedButton(onClick = { tts.speak(coppia.b, velocita = 0.7f) }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(coppia.b, maxLines = 1)
                                    }
                                    OutlinedButton(onClick = {
                                        tts.speak("${coppia.a}. ${coppia.b}", velocita = 0.8f)
                                    }) {
                                        Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(Modifier.height(Spaziature.sm))
                                RegistrazioneRow(
                                    attivo = idAttivo == id,
                                    registrando = registrando,
                                    haRegistrazione = registratore.ultimoFile != null,
                                    onRegistra = { avviaRegistrazione(id) },
                                    onFerma = { fermaRegistrazione() },
                                    onRiproduci = { registratore.ultimoFile?.let { registratore.riproduci(it) } }
                                )
                            }
                        }
                    }
                }

                SezionePronuncia.FRASI -> {
                    val frasi = Pronuncia.scioglilingua + Pronuncia.frasiCliniche
                    val idFrasi = remember { RotoreEsercizi.ordine("pronuncia-frasi", frasi.size) }
                    idFrasi.forEachIndexed { i, f ->
                        val frase = frasi[f]
                        val id = "frase_$f"
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(Spaziature.md)) {
                                Text(frase, style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.height(Spaziature.sm))
                                Row(horizontalArrangement = Arrangement.spacedBy(Spaziature.xs)) {
                                    OutlinedButton(onClick = { tts.speak(frase, velocita = 0.7f) }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(t("0,7x"))
                                    }
                                    OutlinedButton(onClick = { tts.speak(frase, velocita = 1f) }) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(t("Normale"))
                                    }
                                }
                                Spacer(Modifier.height(Spaziature.sm))
                                RegistrazioneRow(
                                    attivo = idAttivo == id,
                                    registrando = registrando,
                                    haRegistrazione = registratore.ultimoFile != null,
                                    onRegistra = { avviaRegistrazione(id) },
                                    onFerma = { fermaRegistrazione() },
                                    onRiproduci = { registratore.ultimoFile?.let { registratore.riproduci(it) } }
                                )
                            }
                        }
                    }
                }

                SezionePronuncia.ASCOLTO -> {
                    SezioneDiscrimina(tts, vm)
                }

                SezionePronuncia.CONSIGLI -> {
                    Pronuncia.consigli.forEach { consiglio ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(Spaziature.md)) {
                                Text(
                                    t(consiglio.titolo),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(t(consiglio.testo), style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        t("Esempio: ") + " ${consiglio.esempio}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(onClick = { tts.speak(consiglio.esempio, velocita = 0.8f) }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegistrazioneRow(
    attivo: Boolean,
    registrando: Boolean,
    haRegistrazione: Boolean,
    onRegistra: () -> Unit,
    onFerma: () -> Unit,
    onRiproduci: () -> Unit
) {
    if (registrando && attivo) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spaziature.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onFerma,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(t("Stop"))
            }
            Text(t("Registrazione in corso..."), style = MaterialTheme.typography.bodySmall)
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(Spaziature.sm)) {
            OutlinedButton(onClick = onRegistra) {
                Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (haRegistrazione) t("Riregistra") else t("Registrati"))
            }
            if (haRegistrazione) {
                OutlinedButton(onClick = onRiproduci) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(t("Riascolta"))
                }
            }
        }
    }
}

/**
 * Addestramento percettivo HVPT: si ascolta una delle due parole della coppia
 * con voci TTS diverse e si sceglie quella sentita; gli errori tornano in un
 * ripasso con voce diversa.
 */
@Composable
private fun SezioneDiscrimina(tts: TtsHelper, vm: OpenLingoViewModel) {
    val profilo by vm.profiloAttivo.collectAsStateWithLifecycle(null)
    var sessione by remember { mutableStateOf(DiscriminazioneUdito.sessioni(seme = 2025)) }
    var indice by remember { mutableIntStateOf(0) }
    var scelta by remember { mutableStateOf<String?>(null) }
    var risposte by remember { mutableStateOf(listOf<Boolean>()) }
    var sbagliate by remember { mutableStateOf(listOf<DiscriminazioneUdito.ProvaAscolto>()) }
    var faseRipasso by remember { mutableStateOf(false) }
    var sessioneRipasso by remember { mutableStateOf(listOf<DiscriminazioneUdito.ProvaAscolto>()) }
    var salvato by remember { mutableStateOf(false) }

    val lista = if (faseRipasso) sessioneRipasso else sessione
    val prova = lista.getOrNull(indice)

    LaunchedEffect(prova?.id) {
        if (prova != null) {
            tts.speak(prova.bersaglio, velocita = prova.voce.velocita, pitch = prova.voce.pitch)
        }
    }

    LaunchedEffect(prova?.id, risposte.size) {
        if (prova == null && !salvato && risposte.isNotEmpty()) {
            salvato = true
            vm.salvaEsitoAscolto(DiscriminazioneUdito.esito(risposte))
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.fillMaxWidth().padding(Spaziature.md)) {
            if (prova == null) {
                val esito = DiscriminazioneUdito.esito(risposte)
                Text(
                    t("Accuratezza") + ": ${(esito.accuratezza * 100).toInt()}%",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                val recenti = profilo?.stato?.sessioniAscolto.orEmpty()
                if (recenti.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        t("Ultime sessioni") + ": " + recenti.takeLast(5).joinToString(" · ") {
                            "${(it.accuratezza * 100).toInt()}%"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(Spaziature.sm))
                Button(onClick = {
                    sessione = DiscriminazioneUdito.sessioni(seme = risposte.size + 17)
                    indice = 0
                    scelta = null
                    risposte = emptyList()
                    sbagliate = emptyList()
                    faseRipasso = false
                    sessioneRipasso = emptyList()
                    salvato = false
                }) {
                    Text(t("Ricomincia"))
                }
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        t("Ascolta e scegli la parola che senti"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${indice + 1}/${lista.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(Spaziature.sm))
                OutlinedButton(onClick = {
                    tts.speak(prova.bersaglio, velocita = prova.voce.velocita, pitch = prova.voce.pitch)
                }) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(t("Riascolta"))
                }
                Spacer(Modifier.height(Spaziature.md))
                Row(horizontalArrangement = Arrangement.spacedBy(Spaziature.sm)) {
                    listOf(prova.coppia.a, prova.coppia.b).forEach { parola ->
                        OutlinedButton(
                            onClick = {
                                if (scelta == null) {
                                    scelta = parola
                                    val ok = DiscriminazioneUdito.giusta(prova, parola)
                                    risposte = risposte + ok
                                    if (!ok) sbagliate = sbagliate + prova
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(parola, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        }
                    }
                }
                scelta?.let { data ->
                    Spacer(Modifier.height(Spaziature.sm))
                    val ok = DiscriminazioneUdito.giusta(prova, data)
                    Text(
                        if (ok) t("Corretto") else t("Era") + " " + prova.bersaglio,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(Spaziature.xs))
                    Button(onClick = {
                        if (indice + 1 < lista.size) {
                            indice++
                            scelta = null
                        } else if (!faseRipasso && sbagliate.isNotEmpty()) {
                            sessioneRipasso = DiscriminazioneUdito.ripassoErrori(sbagliate, seme = 7)
                            faseRipasso = true
                            indice = 0
                            scelta = null
                        } else {
                            indice = lista.size
                            scelta = null
                        }
                    }) {
                        Text(t("Prossima"))
                    }
                }
            }
        }
    }
}
