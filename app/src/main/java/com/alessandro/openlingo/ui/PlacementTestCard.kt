package com.alessandro.openlingo.ui

import com.alessandro.openlingo.i18n.t

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alessandro.openlingo.data.OpzioniQuiz
import com.alessandro.openlingo.data.PlacementTest
import com.alessandro.openlingo.data.local.LivelloCEFR
import com.alessandro.openlingo.ui.theme.AltezzaBottonePrincipale
import com.alessandro.openlingo.ui.theme.Spaziature

/**
 * Test di ingresso breve (12 domande) mostrato nella home finché non viene
 * completato o saltato. Evita che un falso principiante passi settimane su
 * t("Saluti e presentazioni").
 */
@Composable
fun PlacementTestCard(
    onCompletato: (LivelloCEFR) -> Unit,
    onSalta: () -> Unit,
    modifier: Modifier = Modifier
) {
    val domande = PlacementTest.domande
    var indice by remember { mutableIntStateOf(0) }
    var corrette by remember { mutableIntStateOf(0) }
    var scelta by remember { mutableStateOf<Int?>(null) }
    var verificato by remember { mutableStateOf(false) }
    var finito by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(Spaziature.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Speed,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(Modifier.width(Spaziature.sm))
                Column(Modifier.weight(1f)) {
                    Text(
                        t("Test di ingresso"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        t("Da dove partiamo?"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                t("12 domande, 2 minuti: capiamo da dove partire."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(Spaziature.sm))

            if (!finito) {
                val domanda = domande[indice]
                val mescolate = remember(domanda) {
                    OpzioniQuiz.mescola(domanda.opzioni, domanda.corretta, domanda.domanda)
                }
                IntestazioneEsercizio(
                    indice,
                    domande.size,
                    etichettaSinistra = t("DOMANDA") + " ${indice + 1} " + t("DI") + " ${domande.size} · ${domanda.livello}",
                    avanzamentoIncluso = true
                )
                CardDomandaEsercizio {
                    Text(
                        t(domanda.domanda),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(Modifier.height(Spaziature.sm))
                mescolate.opzioni.forEachIndexed { i, opzione ->
                    OpzioneRisposta(
                        testo = t(opzione),
                        lettera = ('A' + i),
                        stato = when {
                            verificato && i == mescolate.corretta -> StatoOpzione.Corretta
                            verificato && scelta == i -> StatoOpzione.Errata
                            scelta == i -> StatoOpzione.Selezionata
                            else -> StatoOpzione.Normale
                        },
                        onClick = { if (!verificato) scelta = i },
                        enabled = !verificato,
                        etichettaAzione = null
                    )
                }
                Spacer(Modifier.height(Spaziature.sm))
                if (!verificato) {
                    Button(
                        onClick = {
                            verificato = true
                            if (scelta == mescolate.corretta) corrette++
                        },
                        enabled = scelta != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(AltezzaBottonePrincipale()),
                        shape = MaterialTheme.shapes.large
                    ) { Text(t("Verifica")) }
                } else {
                    Button(
                        onClick = {
                            if (indice < domande.size - 1) {
                                indice++
                                scelta = null
                                verificato = false
                            } else {
                                finito = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(AltezzaBottonePrincipale()),
                        shape = MaterialTheme.shapes.large
                    ) { Text(if (indice < domande.size - 1) t("Prossima") else t("Vedi risultato")) }
                }
            } else {
                val esito = PlacementTest.valuta(corrette)
                Text(
                    t("Risultato") + ": $corrette / ${esito.totale}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    esito.livello.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    t(esito.messaggio),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(Spaziature.md))
                Button(
                    onClick = { onCompletato(esito.livello) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(AltezzaBottonePrincipale()),
                    shape = MaterialTheme.shapes.large
                ) { Text(t("Parti da") + " ${esito.livello.codiceBreve()}") }
                TextButton(onClick = onSalta, modifier = Modifier.fillMaxWidth()) {
                    Text(t("Resta sul livello attuale"))
                }
            }

            if (!finito) {
                TextButton(onClick = onSalta, modifier = Modifier.fillMaxWidth()) {
                    Text(t("Salta per ora"))
                }
            }
        }
    }
}
