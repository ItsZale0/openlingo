package com.alessandro.openlingo.ui

import com.alessandro.openlingo.i18n.t
import com.alessandro.openlingo.i18n.tConLingua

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alessandro.openlingo.data.LingueTarget
import com.alessandro.openlingo.data.Sudtirol
import com.alessandro.openlingo.ui.theme.Spaziature

enum class SezioneSudtirol(val etichetta: String) {
    VARIANTI("Austriaco"),
    LESSICO("Lessico"),
    FRASI("Frasi")
}

/**
 * Modulo Südtirol/Austria: la lingua che serve a Bressanone non è solo il
 * tedesco standard. Varianti austriache, lessico sanitario/amministrativo e
 * frasi da ambulatorio.
 */
@Composable
fun SudtirolScreen(
    onIndietro: () -> Unit = {}
) {
    val tts = rememberTtsHelper(LocalContext.current, LingueTarget.PREDEFINITA.locale)
    var sezione by rememberSaveable { mutableStateOf(SezioneSudtirol.VARIANTI) }

    ScreenScaffold(t("Alto Adige / Austria"), onBack = onIndietro) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spaziature.sm)
        ) {
            Text(
                t("A Bressanone e in Austria molte parole quotidiane sono diverse dallo standard. Capirle è parte della competenza reale, non un vezzo. Ogni variante è un arricchimento!"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spaziature.xs)
            ) {
                SezioneSudtirol.entries.forEach { s ->
                    FilterChip(
                        selected = s == sezione,
                        onClick = { sezione = s },
                        label = { Text(t(s.etichetta)) }
                    )
                }
            }

            when (sezione) {
                SezioneSudtirol.VARIANTI -> {
                    Text(
                        tConLingua("Variante austriaca → tedesco standard"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Sudtirol.varianti.forEach { v ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(Spaziature.md),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(v.austriaco, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        t("standard") + ": ${v.standard}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(t(v.italiano), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { tts.speak("${v.austriaco}. ${v.standard}", velocita = 0.85f) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = t("Ascolta"), modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                SezioneSudtirol.LESSICO -> {
                    val categorie = remember { Sudtirol.lessico.map { it.categoria }.distinct() }
                    categorie.forEach { categoria ->
                        Text(
                            t(categoria),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Sudtirol.lessico.filter { it.categoria == categoria }.forEach { voce ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = Spaziature.md, vertical = Spaziature.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(voce.tedesco, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                        Text(t(voce.italiano), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { tts.speak(voce.tedesco, velocita = 0.85f) }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = t("Ascolta"), modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(Spaziature.sm))
                    }
                }

                SezioneSudtirol.FRASI -> {
                    Text(
                        t("Frasi da ambulatorio"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Sudtirol.frasi.forEach { frase ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(Spaziature.md)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        frase.tedesco,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { tts.speak(frase.tedesco, velocita = 0.85f) }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = t("Ascolta"), modifier = Modifier.size(20.dp))
                                    }
                                }
                                Text(
                                    t(frase.italiano),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (frase.nota.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(t(frase.nota), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
