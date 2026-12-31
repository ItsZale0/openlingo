package com.alessandro.openlingo.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alessandro.openlingo.audio.ToniFeedback
import com.alessandro.openlingo.sync.FeedbackSettings
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Feedback rapido e non punitivo alla verifica di una risposta.
 *
 * - Suono: due note ascendenti brevi se è giusta, una nota grave e morbida se
 *   non lo è (nessun buzz, nessuna vibrazione, nessun blocco). Il PCM nasce da
 *   [ToniFeedback] e viene riprodotto in background, senza mai bloccare la UI.
 * - Movimento: una pulsazione minima sul successo, un piccolo scuotimento
 *   orizzontale sull'errore, entrambi < 200 ms e disattivati se le animazioni
 *   sono ridotte (preferenza in-app o impostazione di sistema).
 */
object FeedbackSensoriale {

    private const val VELOCITA_SUONO = 1000L

    private val esecutore: ExecutorService by lazy {
        Executors.newSingleThreadExecutor { r ->
            Thread(r, "openlingo-feedback").apply { isDaemon = true }
        }
    }

    /** Riproduce il suono di verifica se l'utente non lo ha disattivato. */
    fun segna(context: Context, corretto: Boolean, attivo: Boolean = true) {
        if (!attivo) return
        val campioni = ToniFeedback.campioni(corretto)
        val applicazione = context.applicationContext
        esecutore.execute {
            runCatching {
                val track = creaTrack(applicazione, campioni.size)
                try {
                    track.write(campioni, 0, campioni.size)
                    track.play()
                    val durataMs = campioni.size * VELOCITA_SUONO /
                        ToniFeedback.FREQUENZA_CAMPIONAMENTO
                    Thread.sleep(durataMs + 40L)
                } finally {
                    track.release()
                }
            }
        }
    }

    private fun creaTrack(context: Context, campioni: Int): AudioTrack {
        val byteCount = campioni * 2 // PCM 16-bit mono
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioTrack(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(ToniFeedback.FREQUENZA_CAMPIONAMENTO)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
                byteCount,
                AudioTrack.MODE_STATIC,
                AudioManager.AUDIO_SESSION_ID_GENERATE
            )
        } else {
            @Suppress("DEPRECATION")
            AudioTrack(
                AudioManager.STREAM_MUSIC,
                ToniFeedback.FREQUENZA_CAMPIONAMENTO,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                byteCount,
                AudioTrack.MODE_STATIC
            )
        }
    }
}

/** True se l'utente ha lasciato attivi i suoni di verifica (default: sì). */
@Composable
fun ricordaSuoniAttivi(context: Context): Boolean {
    val impostazioni = remember(context.applicationContext) {
        FeedbackSettings(context.applicationContext)
    }
    val attivi by impostazioni.suoniAttivi.collectAsStateWithLifecycle(true)
    return attivi
}

/**
 * True se le animazioni vanno ridotte: preferenza in-app «Riduci animazioni»
 * oppure impostazione di sistema che azzera la durata delle animazioni.
 */
@Composable
fun ricordaMovimentoRidotto(context: Context): Boolean {
    val impostazioni = remember(context.applicationContext) {
        FeedbackSettings(context.applicationContext)
    }
    val ridottoInApp by impostazioni.movimentoRidotto.collectAsStateWithLifecycle(false)
    val ridottoSistema = remember(context.applicationContext) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    return ridottoInApp || ridottoSistema
}

/** Micro-mozione sulla card di feedback: rapida, discreta, rispettosa della preferenza e del sistema. */
@Composable
fun Modifier.feedbackRisposta(
    verificato: Boolean,
    corretto: Boolean,
    riduciMovimento: Boolean = false
): Modifier {
    val traslazione = remember { Animatable(0f) }
    val scala = remember { Animatable(1f) }
    LaunchedEffect(verificato, corretto, riduciMovimento) {
        if (!verificato || riduciMovimento) {
            traslazione.snapTo(0f)
            scala.snapTo(1f)
            return@LaunchedEffect
        }
        if (corretto) {
            scala.animateTo(1.02f, tween(60))
            scala.animateTo(1f, tween(90))
        } else {
            traslazione.animateTo(-4f, tween(45))
            traslazione.animateTo(4f, tween(55))
            traslazione.animateTo(-2f, tween(45))
            traslazione.animateTo(0f, tween(45))
        }
    }
    return this.graphicsLayer(
        scaleX = scala.value,
        scaleY = scala.value,
        translationX = traslazione.value
    )
}
