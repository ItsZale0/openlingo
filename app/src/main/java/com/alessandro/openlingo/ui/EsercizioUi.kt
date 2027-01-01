@file:OptIn(ExperimentalMaterial3Api::class)

package com.alessandro.openlingo.ui

import com.alessandro.openlingo.i18n.t

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Stato visivo di una opzione di risposta negli esercizi. */
enum class StatoOpzione { Normale, Selezionata, Corretta, Errata }

/** Riga di opzione condivisa da tutti gli esercizi a scelta multipla. */
@Composable
fun OpzioneRisposta(
    testo: String,
    stato: StatoOpzione = StatoOpzione.Normale,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    lettera: Char? = null,
    onAscolta: (() -> Unit)? = null,
    descrizioneAscolto: String = t("Ascolta l'opzione"),
    ruolo: Role? = Role.Button,
    etichettaAzione: String? = t("Seleziona risposta"),
    contenutoExtra: (@Composable RowScope.() -> Unit)? = null
) {
    val palette = MaterialTheme.colorScheme
    val contenitore = when (stato) {
        StatoOpzione.Normale -> palette.surfaceContainer
        StatoOpzione.Selezionata -> palette.secondaryContainer
        StatoOpzione.Corretta -> palette.primaryContainer
        StatoOpzione.Errata -> palette.errorContainer
    }
    val coloreBordo = when (stato) {
        StatoOpzione.Normale -> palette.outlineVariant
        StatoOpzione.Selezionata -> palette.primary
        StatoOpzione.Corretta -> palette.primary
        StatoOpzione.Errata -> palette.error
    }
    val spessoreBordo = if (stato == StatoOpzione.Selezionata) 2.dp else 1.dp
    val coloreTesto = when (stato) {
        StatoOpzione.Corretta -> palette.onPrimaryContainer
        StatoOpzione.Errata -> palette.onErrorContainer
        else -> palette.onSurface
    }
    val tintaIcona = when (stato) {
        StatoOpzione.Corretta -> palette.onPrimaryContainer
        StatoOpzione.Errata -> palette.onErrorContainer
        else -> palette.primary
    }
    val bordo = BorderStroke(spessoreBordo, coloreBordo)
    val forma = MaterialTheme.shapes.medium
    val modificatore = modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)

    val contenutoRiga: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (lettera != null) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (stato != StatoOpzione.Normale) palette.primary
                            else palette.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        lettera.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (stato != StatoOpzione.Normale) {
                            palette.onPrimary
                        } else {
                            palette.onSurfaceVariant
                        }
                    )
                }
                Spacer(Modifier.width(12.dp))
            }
            Text(
                testo,
                style = MaterialTheme.typography.bodyLarge,
                color = coloreTesto,
                fontWeight = if (stato != StatoOpzione.Normale) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
            contenutoExtra?.invoke(this)
            if (onAscolta != null) {
                IconButton(onClick = onAscolta, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = descrizioneAscolto,
                        modifier = Modifier.size(20.dp),
                        tint = tintaIcona
                    )
                }
            }
            if (stato == StatoOpzione.Corretta) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = palette.primary
                )
            } else if (stato == StatoOpzione.Errata) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = palette.error
                )
            }
        }
    }

    Surface(
        shape = forma,
        color = contenitore,
        border = bordo,
        modifier = if (onClick != null) {
            modificatore.clickable(
                enabled = enabled,
                onClickLabel = etichettaAzione,
                role = ruolo
            ) { onClick() }
        } else {
            modificatore
        }
    ) { contenutoRiga() }
}

/** Intestazione e barra di avanzamento condivise dagli esercizi. */
@Composable
fun IntestazioneEsercizio(
    indice: Int,
    totale: Int,
    modifier: Modifier = Modifier,
    etichettaSinistra: String = t("Esercizio") + " ${indice + 1} " + t("di") + " $totale",
    etichettaDestra: String? = null,
    avanzamentoIncluso: Boolean = false,
    colori: Pair<Color, Color>? = null
) {
    val palette = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                etichettaSinistra,
                style = MaterialTheme.typography.labelMedium,
                color = palette.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (etichettaDestra != null) {
                Text(
                    etichettaDestra,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = {
                ((indice + if (avanzamentoIncluso) 1 else 0).toFloat() /
                    totale.coerceAtLeast(1)).coerceIn(0f, 1f)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(MaterialTheme.shapes.extraSmall),
            color = colori?.first ?: palette.primary,
            trackColor = colori?.second ?: palette.outlineVariant
        )
    }
}

/** Card della domanda condivisa dagli esercizi. */
@Composable
fun CardDomandaEsercizio(
    modifier: Modifier = Modifier,
    etichetta: String? = null,
    contenuto: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            if (etichetta != null) {
                Text(
                    etichetta,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(8.dp))
            }
            contenuto()
        }
    }
}

/** Pannello di esito condiviso dagli esercizi. */
@Composable
fun PannelloEsito(
    corretto: Boolean,
    titolo: String,
    modifier: Modifier = Modifier,
    sottotitolo: String? = null,
    dettaglio: String? = null,
    nota: String? = null,
    anima: Boolean = false,
    riduciMovimento: Boolean = false,
    contenuto: (@Composable ColumnScope.() -> Unit)? = null
) {
    val palette = MaterialTheme.colorScheme
    val coloreTesto = if (corretto) palette.onSecondaryContainer else palette.onErrorContainer
    var mod = modifier.fillMaxWidth()
    if (anima && !riduciMovimento) mod = mod.animateContentSize()
    if (anima) mod = mod.feedbackRisposta(true, corretto, riduciMovimento)

    Card(
        modifier = mod,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (corretto) palette.secondaryContainer else palette.errorContainer
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (corretto) Icons.Filled.Check else Icons.Filled.Close,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = coloreTesto
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    titolo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = coloreTesto
                )
            }
            if (sottotitolo != null) {
                Spacer(Modifier.height(4.dp))
                Text(sottotitolo, style = MaterialTheme.typography.bodySmall, color = coloreTesto)
            }
            if (dettaglio != null) {
                Spacer(Modifier.height(6.dp))
                Text(dettaglio, style = MaterialTheme.typography.bodyLarge, color = coloreTesto)
            }
            if (nota != null) {
                Spacer(Modifier.height(4.dp))
                Text(nota, style = MaterialTheme.typography.bodySmall, color = coloreTesto)
            }
            if (contenuto != null) {
                contenuto()
            }
        }
    }
}
