package com.alessandro.openlingo.ui

import com.alessandro.openlingo.i18n.t

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alessandro.openlingo.data.CalcoloProgresso
import com.alessandro.openlingo.data.CertificazioniUfficiali
import com.alessandro.openlingo.data.ErroreEntity
import com.alessandro.openlingo.data.MetricheCalibrazione
import com.alessandro.openlingo.data.MetricheValidazione
import com.alessandro.openlingo.data.MisuraProgressi.EsitoMisura
import com.alessandro.openlingo.data.MisuraProgressi
import com.alessandro.openlingo.data.ReportInsegnante
import com.alessandro.openlingo.data.SchedulerRitenzione
import com.alessandro.openlingo.data.TempoUtile
import com.alessandro.openlingo.data.ValutazioneTraguardo
import com.alessandro.openlingo.data.local.ProfiloStato
import com.alessandro.openlingo.data.local.ProfiloUtente
import com.alessandro.openlingo.data.local.RotazioneUnita
import com.alessandro.openlingo.ui.theme.dimensioneContenuto
import com.alessandro.openlingo.ui.theme.spaziaturaSchermo

/**
 * Progresso ricostruito da zero: UNA schermata, UNA fonte (CalcoloProgresso),
 * solo dati reali. Niente carte sovrapposte, niente KPI fantasma.
 *
 * Struttura:
 *  1. Livello e obiettivo
 *  2. Numeri chiave (parole, verificate, ripassi, accuratezza, streak, minuti)
 *  3. Cosa fare adesso (dimensione piu' debole)
 *  4. Le 4 competenze (barre con soglia ufficiale 60%)
 *  5. Produzione scritta (testi, media, trend, evoluzione)
 *  6. Traguardi
 */
@Composable
fun ProgressoScreen(vm: OpenLingoViewModel, onIndietro: (() -> Unit)? = null) {
    val p by vm.progressoReale.collectAsStateWithLifecycle(null)
    val profilo by vm.profiloAttivo.collectAsStateWithLifecycle(null)
    val errori by vm.errori.collectAsStateWithLifecycle(emptyList())
    val reviews by vm.reviews.collectAsStateWithLifecycle(emptyMap())
    val ritenzione = remember(reviews) { SchedulerRitenzione.ritenzioneMedia(reviews.values) }
    val log = profilo?.stato?.ripassiLog.orEmpty()
    val ritenzione30 = remember(log) { MetricheValidazione.ritenzione30Giorni(log) }
    val coppie30 = remember(log) { MetricheValidazione.numeroCoppie30Giorni(log) }

    ScreenScaffold(t("Progresso"), onBack = onIndietro) {
        val pr = p
        if (pr == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    t("Caricamento…"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@ScreenScaffold
        }

        Column(
            modifier = Modifier.widthIn(max = dimensioneContenuto()).animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(spaziaturaSchermo())
        ) {
            // ---- Messaggio motivante ----
            val messaggio = when {
                pr.streakGiorni >= 30 -> t("Un mese di costanza. Sei un esempio!")
                pr.streakGiorni >= 14 -> t("Due settimane di fila. Il tedesco diventa naturale.")
                pr.streakGiorni >= 7 -> t("Una settimana intera! Continua così.")
                pr.streakGiorni >= 3 -> t("Ottimo inizio. La costanza paga.")
                pr.paroleImparate >= 100 -> t("Hai imparato oltre 100 parole. Bravo!")
                else -> t("Ogni passo conta. Continua a studiare!")
            }
            Text(
                messaggio,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            // ---- 1. Livello ----
            CardLivello(pr)

            // ---- 1b. Traguardo didattico del livello corrente ----
            CardTraguardoLivello(pr)

            // ---- 2. Numeri chiave ----
            CardNumeriChiave(pr, ritenzione)

            // ---- 2b. Misura pre/post delle competenze ----
            CardMisuraProgressi(
                pr = pr,
                misure = profilo?.stato?.misureProgressi.orEmpty(),
                ritenzione30 = ritenzione30,
                coppie30 = coppie30,
                rotazioni = profilo?.stato?.rotazioniEsercizi.orEmpty(),
                stato = profilo?.stato,
                produzioni = pr.produzioniScritte,
                onSalva = { vm.salvaMisuraProgressi() }
            )

            // ---- 3. Cosa fare adesso ----
            CardProssimoPasso(pr)

            // ---- 4. Competenze ----
            CardCompetenze(pr)

            // ---- 5. Produzione scritta ----
            CardProduzione(pr)

            // ---- 6. Traguardi ----
            CardTraguardi(pr)

            // ---- 7. Report per l'insegnante ----
            CardReportInsegnante(
                pr = pr,
                profilo = profilo,
                errori = errori,
                data = OpenLingoViewModel.formattaData(System.currentTimeMillis())
            )

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CardLivello(pr: CalcoloProgresso.ProgressoReale) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                t("Il tuo livello"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(4.dp))
            Text(
                t(pr.livello.label),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                t(pr.livello.descrizione),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    pr.streakGiorni >= 7 -> "${pr.streakGiorni} " + t("giorni di pratica. Con calma.")
                    pr.streakGiorni >= 3 -> "${pr.streakGiorni} " + t("giorni di pratica. Continua così!")
                    pr.streakGiorni > 0 -> "${pr.streakGiorni} " + t("giorno di fila. Ogni giorno conta.")
                    else -> t("Inizia oggi il tuo streak: basta un esercizio.")
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            val prossimo = pr.prossimoLivello
            Spacer(Modifier.height(12.dp))
            if (prossimo != null) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(t("Verso") + " ${prossimo.label.substringBefore(" ")}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${(pr.versoProssimoLivello * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { pr.versoProssimoLivello },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    t("Serve il 60% in TUTTE le 4 competenze (soglia ufficiale Goethe/telc/ÖSD)"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    t("Hai raggiunto il tuo obiettivo") + ": ${t(pr.livelloObiettivo.label)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/**
 * Traguardo interno del livello corrente: le 4 competenze della schermata,
 * valutate contro la soglia ufficiale del 60%. Non mostra nulla per A0/B2/C1/C2.
 */
@Composable
private fun CardTraguardoLivello(pr: CalcoloProgresso.ProgressoReale) {
    ValutazioneTraguardo.valuta(pr.livello, pr.competenze)?.let { esito ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        t("Traguardo") + " " + pr.livello.codiceBreve(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (esito.superato) t("Superato") else t("Da consolidare"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (esito.superato) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                }
                if (esito.competenzeMancanti.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        t("Competenze mancanti") + ": " +
                            esito.competenzeMancanti.joinToString(", ") { t(it) },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun CardNumeriChiave(
    pr: CalcoloProgresso.ProgressoReale,
    ritenzione: Float? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
                t("I tuoi numeri"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                t("Tutto dati reali: niente stime, niente fantasia."),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Kpi(t("Parole"), "${pr.paroleImparate}", t("su") + " ${pr.paroleDisponibili} " + t("disponibili"),
                    MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                Kpi(t("Verificate"), "${pr.paroleImparate - pr.paroleFragili}", t("dimostrate nel quiz"),
                    MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Kpi(t("Ripassi"), "${pr.ripassiTotali}", t("totali"),
                    MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                Kpi(t("Accuratezza"), "${(pr.accuratezza * 100).toInt()}%", t("risposte giuste"),
                    MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Kpi(t("Giorni attivi"), "${pr.streakGiorni}g", t("record") + " ${pr.streakRecord}g",
                    MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                Kpi(t("Studio"), "${pr.minutiStudiati}m", t("minuti stimati"),
                    MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
            }
            if (ritenzione != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    t("Ritenzione stimata") + ": ${(ritenzione * 100).toInt()}% · " +
                        t("stima dal tuo storico di ripassi"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Misura pre/post (Fase 5): salva una fotografia delle 4 competenze e,
 * da due misure in poi, mostra il confronto tra la prima e l'ultima.
 * Niente giudizi o pressioni: solo i numeri reali che cambiano nel tempo.
 */
@Composable
private fun CardMisuraProgressi(
    pr: CalcoloProgresso.ProgressoReale?,
    misure: List<EsitoMisura>,
    ritenzione30: Float?,
    coppie30: Int,
    rotazioni: Map<String, RotazioneUnita>,
    stato: ProfiloStato?,
    produzioni: Int,
    onSalva: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp).animateContentSize()) {
            Text(
                t("Misura dei progressi"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                t("Fotografa le quattro competenze per confrontare prima e dopo."),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onSalva, enabled = pr != null) {
                Text(t("Salva misura di oggi"))
            }

            if (misure.size >= 2) {
                val c = MisuraProgressi.confronto(misure.first(), misure.last())
                Spacer(Modifier.height(10.dp))
                Text(
                    t("Da") + " ${c.giorniTrascorsi} " + t("giorni"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                val righe = listOf(
                    Triple(t("Lessico"), c.iniziale.lessico, c.finale.lessico),
                    Triple(t("Grammatica"), c.iniziale.grammatica, c.finale.grammatica),
                    Triple(t("Comprensione"), c.iniziale.comprensione, c.finale.comprensione),
                    Triple(t("Produzione"), c.iniziale.produzione, c.finale.produzione)
                )
                righe.forEach { (nome, iniziale, finale) ->
                    val delta = finale - iniziale
                    val colore = when {
                        delta > 0 -> MaterialTheme.colorScheme.primary
                        delta < 0 -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(nome, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "$iniziale → $finale (${if (delta > 0) "+" else ""}$delta)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = colore
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    t("Media") + ": ${c.mediaFinale}/100",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (misure.size == 1) {
                Spacer(Modifier.height(6.dp))
                Text(
                    t("Una misura salvata: salva un'altra misura più avanti per vedere il confronto."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Ritenzione a 30 giorni (Fase 5): stima locale dai soli log di verifica.
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            Text(
                t("Ritenzione a 30 giorni"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            if (ritenzione30 != null) {
                Text(
                    "${(ritenzione30 * 100).toInt()}% · $coppie30 " + t("parole verificate") + " · " + t("dati locali"),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (ritenzione30 >= 0.8f) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    t("Servono verifiche ripetute a distanza di 30 giorni."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Tempo utile (Fase 5): minuti stimati da eventi reali, non tempo di schermo.
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            val tempo = remember(stato, produzioni) {
                TempoUtile.daProfilo(stato ?: ProfiloStato(), produzioni)
            }
            Text(
                t("Tempo utile"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                t("Minuti stimati di recupero, ascolto e produzione da eventi reali. Non è tempo di schermo."),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (tempo.haDati) {
                Text(
                    "${t("Recupero")}: ${tempo.minutiRetrieval}m · " +
                        "${t("Ascolto")}: ${tempo.minutiAscolto}m · " +
                        "${t("Produzione")}: ${tempo.minutiProduzione}m · " +
                        "${t("Totale")}: ${tempo.minutiUtili}m",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    t("Completa ripassi, ascolti o produzioni per vedere il tempo utile."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val desc = stato?.descrittoriOrale.orEmpty()
            if (desc.isNotEmpty()) {
                Text(
                    t("Descrittori «so fare» raggiunti") + ": ${desc.values.count { it }}/${desc.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Calibrazione anonima (Fase 5): riepilogo locale esportabile su richiesta.
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            val riepilogo = remember(rotazioni) {
                MetricheCalibrazione.riepilogo(rotazioni, System.currentTimeMillis())
            }
            val context = LocalContext.current
            Text(
                t("Calibrazione anonima"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                t("Dati locali, senza nomi: servono a validare le soglie di difficoltà."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "${t("Unità calibrate")}: ${riepilogo.unitaCalibrate}/${riepilogo.unitaTotali} · " +
                    "${t("Accuratezza media")}: ${(riepilogo.accuratezzaMedia * 100).toInt()}% · " +
                    "${t("In banda 80-90%")}: ${(riepilogo.inBanda * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = {
                    condividi(
                        context = context,
                        oggetto = "OpenLingo - calibrazione anonima",
                        testo = MetricheCalibrazione.serializza(riepilogo)
                    )
                },
                enabled = riepilogo.risposteValutate > 0
            ) {
                Text(t("Condividi dati calibrazione"))
            }
            Text(
                t("Nessun dato personale: solo conteggi aggregati."),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Kpi(
    label: String,
    valore: String,
    sotto: String,
    colore: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                valore,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colore
            )
            Text(
                sotto,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CardProssimoPasso(pr: CalcoloProgresso.ProgressoReale) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
                t("Cosa fare adesso"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                t("Ti manca soprattutto:") + " " + t(pr.dimensioneDebole) + " (${pr.dimensioneDeboleValore.toInt()}%)",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(2.dp))
            Text(
                t(pr.azioneConsigliata),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun CardCompetenze(pr: CalcoloProgresso.ProgressoReale) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
                t("Le 4 competenze"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                t("Il livello sale solo quando TUTTE superano il 60% (la più debole comanda)"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            BarraCompetenza(t("Lessico"), pr.competenze.lessico)
            BarraCompetenza(t("Grammatica"), pr.competenze.grammatica)
            BarraCompetenza(t("Comprensione"), pr.competenze.comprensione)
            BarraCompetenza(t("Produzione"), pr.competenze.produzione)
        }
    }
}

@Composable
private fun BarraCompetenza(nome: String, valore: Float) {
    val v = valore.coerceIn(0f, 100f)
    val ok = v >= CertificazioniUfficiali.SOGLIA_SUPERAMENTO
    val colore = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    Column(Modifier.padding(vertical = 5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(nome, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = if (ok) "${v.toInt()}% ✓" else "${v.toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (ok) colore else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { v / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = if (ok) colore else MaterialTheme.colorScheme.outline,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun CardProduzione(pr: CalcoloProgresso.ProgressoReale) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp).animateContentSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        t("Produzione scritta"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        t("Testi valutati sui 4 criteri Goethe: tocca per i dettagli"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = if (expanded) t("Chiudi") else t("Apri"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
            }
            if (expanded) {
                Spacer(Modifier.height(12.dp))

                if (pr.produzioniScritte == 0) {
                    Text(
                        t("Nessuna produzione scritta valutata. Scrivi un testo in Produzione Scritta e premi Verifica: il tutor lo valuta e il punteggio entra qui."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Kpi(t("Testi"), "${pr.produzioniScritte}", t("valutati"),
                            MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        Kpi(
                            t("Media"),
                            "${pr.mediaProduzione.toInt()}%",
                            if (pr.mediaProduzione >= 60f) t("soglia superata") else t("soglia 60%"),
                            if (pr.mediaProduzione >= 60f) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error,
                            Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t("Trend"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val trend = pr.trendProduzione
                        val (testo, colore) = when {
                            trend > 0.5f -> "↑ " + t("migliorando") to MaterialTheme.colorScheme.primary
                            trend < -0.5f -> "↓ " + t("peggiorando") to MaterialTheme.colorScheme.error
                            else -> "→ " + t("stabile") to MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text(
                            testo,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = colore
                        )
                    }

                    if (pr.criterioDeboleProduzione != "N/A") {
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t("Criterio più debole"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${pr.criterioDeboleProduzione} (${pr.criterioDeboleValore.toInt()}%)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    if (pr.storicoProduzione.size >= 2) {
                        Spacer(Modifier.height(12.dp))
                        Text(t("Evoluzione"), style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(4.dp))
                        GraficoEvoluzione(pr)
                    }

                    if (pr.ultimoPraedikatProduzione.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t("Ultimo risultato"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                pr.ultimoPraedikatProduzione,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        t("Soglia ufficiale: 60% (Goethe/telc/ÖSD)"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun GraficoEvoluzione(pr: CalcoloProgresso.ProgressoReale) {
    val punteggi = pr.storicoProduzione.map { it.punteggioTotale }
    val maxP = punteggi.maxOrNull() ?: 100f
    val minP = punteggi.minOrNull() ?: 0f
    val range = (maxP - minP).coerceAtLeast(1f)
    // Colore del grafico dal tema Material 3 (prima era un viola fisso).
    val coloreLinea = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
    ) {
        val w = size.width
        val h = size.height
        val step = if (punteggi.size > 1) w / (punteggi.size - 1) else w

        val path = Path()
        punteggi.forEachIndexed { i, p ->
            val x = i * step
            val y = h - ((p - minP) / range * h)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = coloreLinea, style = Stroke(width = 3f))

        punteggi.forEachIndexed { i, p ->
            val x = i * step
            val y = h - ((p - minP) / range * h)
            drawCircle(color = coloreLinea, radius = 4f, center = Offset(x, y))
        }
    }
}

@Composable
private fun CardTraguardi(pr: CalcoloProgresso.ProgressoReale) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(t("Traguardi"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "${pr.traguardiRaggiunti}/${pr.traguardi.size}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(12.dp))
            pr.traguardi.chunked(2).forEach { coppia ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    coppia.forEach { t ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (t.raggiunto) t.icona else "○", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(0.dp))
                            Column(Modifier.padding(start = 8.dp)) {
                                Text(
                                    t.nome,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (t.raggiunto) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (t.raggiunto) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (coppia.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Esporta un report leggibile (o il CSV degli errori) tramite il foglio di
 * condivisione di Android. Nessun permesso, nessun file temporaneo: il docente
 * riceve il testo via mail, WhatsApp o Drive.
 */
@Composable
private fun CardReportInsegnante(
    pr: CalcoloProgresso.ProgressoReale,
    profilo: ProfiloUtente?,
    errori: List<ErroreEntity>,
    data: String
) {
    val context = LocalContext.current
    var conferma by remember { mutableStateOf<String?>(null) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val punteggi = profilo?.stato?.progresso?.punteggiLezioni.orEmpty()
    val nome = profilo?.config?.nomeVisualizzato.orEmpty()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp).animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        t("Report per l'insegnante"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        t("Snapshot dei dati reali per un colloquio o tutoraggio"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = if (expanded) t("Chiudi") else t("Apri"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
            }
            if (expanded) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        condividi(
                            context = context,
                            oggetto = "Report tedesco - ${nome.ifBlank { "studente" }}",
                            testo = ReportInsegnante.genera(
                                nome = nome,
                                livelloObiettivo = pr.livelloObiettivo,
                                pr = pr,
                                errori = errori,
                                punteggiLezioni = punteggi,
                                data = data
                            )
                        )
                        conferma = t("Report pronto: scegli come condividerlo.")
                    }) {
                        Text(t("Condividi report"))
                    }
                    OutlinedButton(onClick = {
                        condividi(
                            context = context,
                            oggetto = "Errori tedesco - ${nome.ifBlank { "studente" }}",
                            testo = ReportInsegnante.csvErrori(errori)
                        )
                        conferma = t("CSV pronto: aprilo con Excel o Fogli.")
                    }) {
                        Text(t("CSV errori"))
                    }
                }
                conferma?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

private fun condividi(context: Context, oggetto: String, testo: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, oggetto)
        putExtra(Intent.EXTRA_TEXT, testo)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, oggetto))
    }
}
