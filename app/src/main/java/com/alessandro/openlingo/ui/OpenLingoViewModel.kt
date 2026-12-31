package com.alessandro.openlingo.ui

import com.alessandro.openlingo.i18n.t
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alessandro.openlingo.OpenLingoApp
import com.alessandro.openlingo.data.limita
import com.alessandro.openlingo.data.AdaptiveSessionEngine
import com.alessandro.openlingo.data.AdaptiveTestEngine
import com.alessandro.openlingo.data.CalcoloProgresso
import com.alessandro.openlingo.data.DeduplicaEsercizi
import com.alessandro.openlingo.data.ParserValutazione
import com.alessandro.openlingo.data.CalcoloProduzione
import com.alessandro.openlingo.data.ParolaTedesca
import com.alessandro.openlingo.data.VerificaLessico
import com.alessandro.openlingo.data.CalcoloStatistiche
import com.alessandro.openlingo.data.CalcoloPercorsoAdattivo
import com.alessandro.openlingo.data.CalcoloPercorsoGiornaliero
import com.alessandro.openlingo.data.ProfileManager
import com.alessandro.openlingo.data.SessionState
import com.alessandro.openlingo.data.Statistiche
import com.alessandro.openlingo.data.SyncResult
import com.alessandro.openlingo.data.TestB1
import com.alessandro.openlingo.data.selezionaProssimaLezione
import com.alessandro.openlingo.data.TemiStudio
import com.alessandro.openlingo.data.WordRepository
import com.alessandro.openlingo.data.DiscriminazioneUdito.EsitoAscolto
import com.alessandro.openlingo.data.local.ShadowingEsito
import com.alessandro.openlingo.data.local.ProfiloStato
import com.alessandro.openlingo.data.local.LivelloIniziale
import com.alessandro.openlingo.data.local.ConfigurazioneAI
import com.alessandro.openlingo.data.local.ProviderAI
import com.alessandro.openlingo.data.local.configurazioneAI
import com.alessandro.openlingo.data.local.providerEffettivo
import com.alessandro.openlingo.data.CalcoloCompetenze
import com.alessandro.openlingo.data.MisuraProgressi
import com.alessandro.openlingo.data.ControlloGrammatica
import com.alessandro.openlingo.data.EserciziLessico
import com.alessandro.openlingo.data.EsercizioLessico
import com.alessandro.openlingo.data.LessicoLivelli
import com.alessandro.openlingo.data.local.LivelloCEFR
import com.alessandro.openlingo.data.ProfiliPreset
import com.alessandro.openlingo.data.local.ProfiloUtente
import com.alessandro.openlingo.data.local.ProgressoUtente
import com.alessandro.openlingo.data.local.ReviewEntity
import com.alessandro.openlingo.data.local.RotazioneUnita
import com.alessandro.openlingo.data.local.TestGrammatica
import com.alessandro.openlingo.data.local.TipoProfilo
import com.alessandro.openlingo.data.local.WordEntity
import com.alessandro.openlingo.data.remote.AiService
import com.alessandro.openlingo.data.remote.TutorService
import com.alessandro.openlingo.data.remote.EsercizioGenerato
import com.alessandro.openlingo.data.remote.TipoEsercizio
import com.alessandro.openlingo.data.local.EsercizioGenEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.alessandro.openlingo.data.local.ConversazioneEntry
import com.alessandro.openlingo.data.local.FeedbackEntry
import com.alessandro.openlingo.data.local.PianoEntity
import com.alessandro.openlingo.data.local.ProgressoFeedEntity
import com.alessandro.openlingo.data.local.SessioneEntity
import com.alessandro.openlingo.data.ErroreEntity
import com.alessandro.openlingo.data.ErroriProduzione
import com.alessandro.openlingo.data.ErroriSRS
import com.alessandro.openlingo.data.EsercizioUnita
import com.alessandro.openlingo.data.GrammaticaSyllabus
import com.alessandro.openlingo.data.UnitaConStato
import com.alessandro.openlingo.data.PercorsoLezioni
import com.alessandro.openlingo.data.SessioneLezione
import com.alessandro.openlingo.data.LezionePercorso
import com.alessandro.openlingo.data.LezioneAperta
import com.alessandro.openlingo.data.local.ProgressoLezione
import com.alessandro.openlingo.data.local.ProfiliRepository

class OpenLingoViewModel(application: Application) : AndroidViewModel(application) {

    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main)

    private val app = application as OpenLingoApp
    private val repo = app.wordRepositoryInstance
    private val profileManager: ProfileManager = app.profileManagerInstance

    /** true quando i profili sono stati caricati da DataStore */
    val pronto: StateFlow<Boolean> = profileManager.prontoFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Profilo attivo; null = si mostra la schermata di selezione */
    val profiloAttivo: StateFlow<ProfiloUtente?> = profileManager.repositoryFlow
        .map { r -> r.profiloAttivoId?.let { id -> r.profili[id] } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val profiliDisponibili: StateFlow<List<ProfiloUtente>> = profileManager.repositoryFlow
        .map { r ->
            val ordine = TipoProfilo.entries.map { it.id }
            r.profili.values.sortedBy { p ->
                ordine.indexOf(p.config.tipo.id).let { if (it < 0) Int.MAX_VALUE else it }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val parole = repo.observeWords()
    /** Review delle parole: usata per distinguere quelle davvero dimostrate. */
    val reviews: StateFlow<Map<String, ReviewEntity>> = repo.reviewsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val lezioni = repo.observeLessons()
    val numeriLezioni: StateFlow<List<Int>> = lezioni.map { l -> l.map { it.numero } }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val ultimoSync = repo.observeLastSync()
    val daRipassare = repo.observeDueCount()
    val guida = repo.observeGuida()
    val lezioneContenuto = repo.observeLezioneContenuto()
    val livelliDisponibili = repo.observeLevels()
    val parolePerLivello: StateFlow<List<WordEntity>> = combine(
        repo.observeWords(),
        profileManager.repositoryFlow
    ) { words, repo ->
        // Le parole salvano il codice breve ("B1"), non il label lungo.
        val livello = repo.profiloAttivoId
            ?.let { repo.profili[it]?.stato?.progresso?.livelloCorrente?.codiceBreve() }
            ?: "A0"
        words.filter { !it.archived && it.level == livello }
            .sortedWith(compareBy({ it.frequenza }, { it.german }))
        // Filtro + sort fuori dal main thread; pigro perché serve solo alla
        // schermata Parole e non a ogni avvio.
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Lezione corrente = unità del percorso scelta (o consigliata dal livello).
     * Il numero è solo l'etichetta: la vera chiave è l'id dell'unità.
     */
    val lezioneCorrente: StateFlow<Int> = profileManager.repositoryFlow
        .map { r -> lezioneAttiva(r)?.numero ?: 1 }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 1)

    /** Tutte le lezioni del percorso, con stato, blocchi e livello del profilo. */
    val lezioniPercorso: StateFlow<List<LezionePercorso>> = profileManager.repositoryFlow
        .map { r ->
            val profilo = r.profiloAttivoId?.let { r.profili[it] }
            PercorsoLezioni.tutte(
                mappa = profilo?.stato?.padronanzaGrammatica ?: emptyMap(),
                livelloProfilo = profilo?.stato?.progresso?.livelloCorrente?.label
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            PercorsoLezioni.tutte(emptyMap(), null)
        )

    /** Lezione del percorso aperta in home (mai null: c'è sempre la prima unità). */
    val lezionePercorso: StateFlow<LezionePercorso?> = profileManager.repositoryFlow
        .map { r -> lezioneAttiva(r) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * Lezione aperta + progresso salvato, in un'unica emissione.
     * È la sorgente della sezione lezione in home: se l'app viene chiusa,
     * alla riapertura si riparte esattamente dalla domanda salvata.
     */
    val lezioneAperta: StateFlow<LezioneAperta?> = profileManager.repositoryFlow
        .map { r ->
            val lezione = lezioneAttiva(r) ?: return@map null
            val statoProfilo = r.profiloAttivoId?.let { r.profili[it] }?.stato
            val progresso = statoProfilo?.progressiLezioni?.get(lezione.id) ?: ProgressoLezione()
            val rotazione = statoProfilo?.rotazioniEsercizi?.get(lezione.id) ?: RotazioneUnita()
            LezioneAperta(lezione, progresso, rotazione)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)


    private fun lezioneAttiva(r: ProfiliRepository): LezionePercorso? {
        val profilo = r.profiloAttivoId?.let { r.profili[it] } ?: return null
        val stato = profilo.stato
        val livello = stato.progresso.livelloCorrente.codiceBreve()
        val scelta = stato.lezionePercorsoId
            .takeIf { it.isNotBlank() }
            ?.let { PercorsoLezioni.perId(it, stato.padronanzaGrammatica, livello) }
        return scelta ?: PercorsoLezioni.consigliata(stato.padronanzaGrammatica, livello)
    }

    /** URL dell'audio della lezione corrente (vuoto se non disponibile). */
    val lezioneAudioUrl: StateFlow<String> = combine(
        repo.observeLessons(),
        lezioneCorrente
    ) { lezioni, n ->
        lezioni.firstOrNull { it.numero == n }?.audioUrl ?: ""
    }.stateIn(viewModelScope, SharingStarted.Eagerly, "")

    /** Statistiche complete per la schermata Progressi. */
    /**
     * Progresso REALE: unica fonte di verità per livello, streak, parole, traguardi.
     * Tutto derivato da dati reali (parole, log ripassi, test) — mai valori inventati.
     */
    val progressoReale: StateFlow<CalcoloProgresso.ProgressoReale?> = combine(
        repo.observeWords(),
        repo.reviewsFlow,
        profileManager.repositoryFlow,
        repo.ripassiLogFlow
    ) { parole, reviews, repoState, log ->
        val profilo = repoState.profiloAttivoId?.let { repoState.profili[it] } ?: return@combine null
        CalcoloProgresso.calcola(
            parole = parole,
            reviews = reviews,
            progresso = profilo.stato.progresso,
            log = log,
            obiettivo = profilo.stato.progresso.obiettivoLivello,
            now = System.currentTimeMillis()
        )
    // PIGRO: questo flusso calcola (Calcolo*, AdaptiveSessionEngine, ...) e viene
        // ricostruito a ogni evento. Con Eagerly il lavoro avveniva SEMPRE, anche
        // quando nessuna schermata mostrava il valore: era il grosso delle
        // allocazioni che riempivano l'heap. Con WhileSubscribed si calcola solo
        // mentre una schermata lo osserva (5s di grazia per la navigazione).
        }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Parole da ripassare: STESSA lista che alimenta il contatore `paroleFragili`.
     * Deriva dalle stesse sorgenti (parole, review, log) con lo stesso calcolo, quindi
     * "2 da ripassare" in home == 2 carte nella sessione di ripasso.
     */
    val paroleDaRipassare: StateFlow<List<WordEntity>> = combine(
        repo.observeWords(),
        repo.reviewsFlow,
        repo.ripassiLogFlow
    ) { parole, reviews, log ->
        val verifiche = VerificaLessico.verificheDaLog(log)
        VerificaLessico.paroleDaRipassare(
            parole, log, verifiche, reviews, System.currentTimeMillis()
        )
    // PIGRO: questo flusso calcola (Calcolo*, AdaptiveSessionEngine, ...) e viene
        // ricostruito a ogni evento. Con Eagerly il lavoro avveniva SEMPRE, anche
        // quando nessuna schermata mostrava il valore: era il grosso delle
        // allocazioni che riempivano l'heap. Con WhileSubscribed si calcola solo
        // mentre una schermata lo osserva (5s di grazia per la navigazione).
        }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Percorso grammaticale strutturato: unita' + stato di sblocco/padronanza.
     * La lista e' statica (per ora 3 unita' pilota); cambia solo lo stato salvato
     * nel profilo attivo.
     */
    val percorsoGrammatica: StateFlow<List<UnitaConStato>> = profileManager.repositoryFlow
        .map { r ->
            val stato = r.profiloAttivoId?.let { r.profili[it]?.stato } ?: ProfiloStato()
            GrammaticaSyllabus.percorso(
                mappa = stato.padronanzaGrammatica,
                livelloProfilo = stato.progresso.livelloCorrente.label
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            GrammaticaSyllabus.percorso(emptyMap())
        )

    /**
     * Rotazione delle sessioni di esercizi, per unità.
     * Eagerly: la schermata della lezione deve leggere lo stato salvato al primo
     * frame, altrimenti creerebbe una sessione nuova e ripeterebbe la precedente.
     */
    val rotazioniEsercizi: StateFlow<Map<String, RotazioneUnita>> = profileManager.repositoryFlow
        .map { r ->
            r.profiloAttivoId?.let { r.profili[it]?.stato?.rotazioniEsercizi } ?: emptyMap()
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Feedback umano sugli esercizi: id -> true (corretto) / false (sbagliato). */
    val feedbackEsercizi: StateFlow<Map<String, Boolean>> = profileManager.repositoryFlow
        .map { r ->
            r.profiloAttivoId?.let { r.profili[it]?.stato?.feedbackEsercizi } ?: emptyMap()
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Esercizi generati dall'AI per unità, convertiti nel formato delle lezioni. */
    val eserciziUnitaAi: StateFlow<Map<String, List<EsercizioUnita>>> = profileManager.repositoryFlow
        .map { r ->
            val stato = r.profiloAttivoId?.let { r.profili[it]?.stato }
            val mappa = stato?.eserciziUnitaAi ?: emptyMap()
            val feedback = stato?.feedbackEsercizi ?: emptyMap()
            mappa.mapValues { (_, lista) ->
                lista.mapNotNull { e ->
                    if (feedback[e.id] == false || feedback["ai-${e.id}"] == false) null
                    else SessioneLezione.daGenerato(e)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val statistiche: StateFlow<Statistiche?> = combine(
        repo.observeWords(),
        repo.reviewsFlow,
        profileManager.repositoryFlow,
        repo.ripassiLogFlow
    ) { parole, reviews, repo, ripassiLog ->
        val profilo = repo.profiloAttivoId?.let { repo.profili[it] }
        CalcoloStatistiche.calcola(
            parole = parole,
            reviews = reviews,
            progresso = profilo?.stato?.progresso ?: ProgressoUtente(),
            now = System.currentTimeMillis(),
            ripassiLog = ripassiLog
        )
    // PIGRO: questo flusso calcola (Calcolo*, AdaptiveSessionEngine, ...) e viene
        // ricostruito a ogni evento. Con Eagerly il lavoro avveniva SEMPRE, anche
        // quando nessuna schermata mostrava il valore: era il grosso delle
        // allocazioni che riempivano l'heap. Con WhileSubscribed si calcola solo
        // mentre una schermata lo osserva (5s di grazia per la navigazione).
        }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Percorso adattivo calcolato dai progressi dell'utente. */
    val percorsoAdattivo: StateFlow<CalcoloPercorsoAdattivo.PercorsoAdattivo?> = combine(
        statistiche,
        daRipassare,
        profileManager.repositoryFlow
    ) { stats, due, repo ->
        if (stats == null) return@combine null
        val profilo = repo.profiloAttivoId?.let { repo.profili[it] } ?: return@combine null
        CalcoloPercorsoAdattivo.calcola(
            statistiche = stats,
            competenze = stats.punteggiCompetenze ?: return@combine null,
            daRipassare = due,
            livelloCorrente = profilo.stato.progresso.livelloCorrente,
            obiettivoLivello = profilo.stato.progresso.obiettivoLivello,
            ultimoTest = profilo.stato.progresso.ultimoTest
        )
    // PIGRO: questo flusso calcola (Calcolo*, AdaptiveSessionEngine, ...) e viene
        // ricostruito a ogni evento. Con Eagerly il lavoro avveniva SEMPRE, anche
        // quando nessuna schermata mostrava il valore: era il grosso delle
        // allocazioni che riempivano l'heap. Con WhileSubscribed si calcola solo
        // mentre una schermata lo osserva (5s di grazia per la navigazione).
        }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** IDs dei passi del percorso giornaliero completati oggi. */
    private val _passiCompletatiOggi = MutableStateFlow<Set<String>>(emptySet())
    val passiCompletatiOggi: StateFlow<Set<String>> = _passiCompletatiOggi.asStateFlow()

    /**
     * Serializza le modifiche ai passi del giorno.
     *
     * Le due coroutine leggevano il profilo, poi scrivevano lo stato: se due
     * passi venivano completati quasi insieme, la seconda scrittura poteva
     * ripartire da uno stato vecchio e perdere il passo della prima.
     */
    private val passiGiornoMutex = Mutex()

    /** Percorso personalizzato del giorno, con passi sequenziali e tracking. */
    val percorsoGiornaliero: StateFlow<CalcoloPercorsoGiornaliero.PercorsoGiornaliero?> = combine(
        statistiche,
        daRipassare,
        profileManager.repositoryFlow,
        _passiCompletatiOggi
    ) { stats, due, repo, completati ->
        if (stats == null) return@combine null
        val profilo = repo.profiloAttivoId?.let { repo.profili[it] } ?: return@combine null
        val oggi = oggiKey()
        val prossima = GrammaticaSyllabus.prossimaUnita(
            mappa = profilo.stato.padronanzaGrammatica,
            livelloProfilo = profilo.stato.progresso.livelloCorrente.label
        )
        val persistiti = if (profilo.stato.passiGiornoData == oggi) {
            profilo.stato.passiGiornoIds.toSet()
        } else {
            emptySet()
        }
        CalcoloPercorsoGiornaliero.genera(
            statistiche = stats,
            competenze = stats.punteggiCompetenze ?: return@combine null,
            daRipassare = due,
            livelloCorrente = profilo.stato.progresso.livelloCorrente,
            obiettivoLivello = profilo.stato.progresso.obiettivoLivello,
            ultimoTest = profilo.stato.progresso.ultimoTest,
            passiCompletatiOggi = persistiti + completati,
            prossimaUnitaId = prossima?.unita?.id,
            prossimaUnitaTitolo = prossima?.unita?.titolo
        )
    // PIGRO: questo flusso calcola (Calcolo*, AdaptiveSessionEngine, ...) e viene
        // ricostruito a ogni evento. Con Eagerly il lavoro avveniva SEMPRE, anche
        // quando nessuna schermata mostrava il valore: era il grosso delle
        // allocazioni che riempivano l'heap. Con WhileSubscribed si calcola solo
        // mentre una schermata lo osserva (5s di grazia per la navigazione).
        }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Sessioni adattive generate dinamicamente dai progressi dell'utente. */
    val sessioniAdattive: StateFlow<AdaptiveSessionEngine.RisultatoGenerazione?> = combine(
        statistiche,
        daRipassare,
        profileManager.repositoryFlow,
        parole,
        repo.reviewsFlow
    ) { stats, due, repo, words, reviews ->
        if (stats == null) return@combine null
        val profilo = repo.profiloAttivoId?.let { repo.profili[it] } ?: return@combine null
        val competenze = stats.punteggiCompetenze ?: return@combine null
        AdaptiveSessionEngine.generaSessioni(
            parole = words,
            reviews = reviews,
            progresso = profilo.stato.progresso,
            competenze = competenze,
            daRipassare = due,
            livelloCorrente = profilo.stato.progresso.livelloCorrente,
            obiettivoLivello = profilo.stato.progresso.obiettivoLivello
        )
    // PIGRO: questo flusso calcola (Calcolo*, AdaptiveSessionEngine, ...) e viene
        // ricostruito a ogni evento. Con Eagerly il lavoro avveniva SEMPRE, anche
        // quando nessuna schermata mostrava il valore: era il grosso delle
        // allocazioni che riempivano l'heap. Con WhileSubscribed si calcola solo
        // mentre una schermata lo osserva (5s di grazia per la navigazione).
        }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Domande di test adattive generate dinamicamente dai progressi dell'utente. */
    val testiAdattivi: StateFlow<List<com.alessandro.openlingo.data.local.DomandaTest>?> = combine(
        statistiche,
        daRipassare,
        profileManager.repositoryFlow,
        parole,
        repo.reviewsFlow
    ) { stats, due, repo, words, reviews ->
        if (stats == null) return@combine null
        val profilo = repo.profiloAttivoId?.let { repo.profili[it] } ?: return@combine null
        val paroleAttive = words.filter { !it.archived }
        val progresso = profilo.stato.progresso
        AdaptiveTestEngine.generaTestAdattivo(
            progresso = progresso,
            parole = paroleAttive,
            reviews = reviews
        )
    // PIGRO: questo flusso calcola (Calcolo*, AdaptiveSessionEngine, ...) e viene
        // ricostruito a ogni evento. Con Eagerly il lavoro avveniva SEMPRE, anche
        // quando nessuna schermata mostrava il valore: era il grosso delle
        // allocazioni che riempivano l'heap. Con WhileSubscribed si calcola solo
        // mentre una schermata lo osserva (5s di grazia per la navigazione).
        }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun oggiKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /** IDs dei passi del percorso giornaliero completati oggi. */
    fun completaPassoGiornaliero(passoId: String) {
        _passiCompletatiOggi.value = _passiCompletatiOggi.value + passoId
        viewModelScope.launch {
            passiGiornoMutex.withLock {
                val profilo = profileManager.profiloAttivo() ?: return@launch
                val oggi = oggiKey()
                val gia = if (profilo.stato.passiGiornoData == oggi) {
                    profilo.stato.passiGiornoIds.toSet()
                } else {
                    emptySet()
                }
                profileManager.aggiornaStatoAttivo(
                    profilo.stato.copy(
                        passiGiornoData = oggi,
                        passiGiornoIds = (gia + passoId).toList()
                    )
                )
            }
        }
    }

    /** Segna le parole mostrate come studiate e completa il passo vocabolario del giorno. */
    fun segnaParoleStudiate(wordIds: List<String>) {
        if (wordIds.isEmpty()) return
        viewModelScope.launch {
            repo.segnaParoleStudiate(wordIds)
            completaPassoGiornaliero("vocabolario")
        }
    }

    val enableCustomWords: StateFlow<Boolean> = profileManager.repositoryFlow
        .map { r ->
            val id = r.profiloAttivoId
            id != null && r.profili[id]?.config?.enableCustomWords == true
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val enableGoogleSheets: StateFlow<Boolean> = profileManager.repositoryFlow
        .map { r ->
            val id = r.profiloAttivoId
            id != null && r.profili[id]?.config?.enableGoogleSheets == true
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** True se il profilo attivo deve vedere il contesto medico. */
    val mostraContestoMedico: StateFlow<Boolean> = profileManager.repositoryFlow
        .map { r ->
            val id = r.profiloAttivoId
            id != null && r.profili[id]?.config?.mostraContestoMedico == true
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Contesto personale del profilo attivo (professione, obiettivi, interessi). */
    val contestoUtente: StateFlow<String> = profileManager.repositoryFlow
        .map { r ->
            val id = r.profiloAttivoId
            id?.let { r.profili[it]?.config?.contestoUtente }.orEmpty()
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val feedUrl: StateFlow<String> = profileManager.repositoryFlow
        .map { r ->
            val p = r.profiloAttivoId?.let { r.profili[it] }
            val url = p?.config?.feedUrl?.trim().orEmpty()
            if (url.isNotEmpty()) url else p?.let { ProfiliPreset.feedPredefinito(it.config.tipo) } ?: ProfiliPreset.FEED_URL
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    /** Modalità Immersione attiva per il profilo corrente (percorso didattico separato). */
    val didatticaImmersione: StateFlow<Boolean> = profileManager.repositoryFlow
        .map { r ->
            val id = r.profiloAttivoId
            id != null && r.profili[id]?.config?.didatticaImmersione == true
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setDidatticaImmersione(attiva: Boolean) {
        viewModelScope.launch { profileManager.cambiaDidatticaImmersione(attiva) }
    }

    /** Tema di studio scelto dallo studente per i prompt AI. */
    val temaScelto: StateFlow<String> = profileManager.repositoryFlow
        .map { r ->
            val id = r.profiloAttivoId
            id?.let { r.profili[it]?.config?.temaScelto }.orEmpty()
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    fun setTemaScelto(id: String) {
        viewModelScope.launch { profileManager.cambiaTemaScelto(id) }
    }

    /** Contesto personale + eventuale tema scelto, da passare ai prompt AI. */
    private fun contestoPerPrompt(): String =
        TemiStudio.combinaContesto(contestoUtente.value, temaScelto.value)

    private val _sessione = MutableStateFlow(SessionState())
    val sessione: StateFlow<SessionState> = _sessione.asStateFlow()

    private val _messaggio = MutableStateFlow<String?>(null)
    val messaggio: StateFlow<String?> = _messaggio.asStateFlow()

    private val _caricamento = MutableStateFlow(false)
    val caricamento: StateFlow<Boolean> = _caricamento.asStateFlow()

    /** Versione installata dell'app, letta dal manifest. */
    val versioneApp: String = runCatching {
        application.packageManager
            .getPackageInfo(application.packageName, 0).versionName ?: "?"
    }.getOrDefault("?")

    private var syncAvviato = false

    init {
        // Dispatchers.Main (NON Main.immediate, il default di viewModelScope):
        // con .immediate il collect esegue la prima emissione SINCRONAMENTE
        // durante l'init; se il profilo e' gia' in memoria, resetStatoProfilo()
        // tocca gli StateFlow dichiarati DOPO questo blocco (ancora a null) e
        // l'app crashava appena partita (NullPointerException su setValue).
        // Con Main la principale richiede una passata di handler extra e il
        // body gira a init completata, quando tutte le proprieta' esistono.
        viewModelScope.launch(Dispatchers.Main) { profileManager.inizializza() }
        // Al cambio di profilo attivo ricarica gli esercizi generati dal nuovo profilo
        // (evita che restino visibili quelli del profilo precedente).
        viewModelScope.launch(Dispatchers.Main) {
            var ultimoProfilo: String? = "__init__"
            profileManager.repositoryFlow.collect { repo ->
                val id = repo.profiloAttivoId
                if (id != ultimoProfilo) {
                    ultimoProfilo = id
                    if (id != null) {
                        // Il ViewModel e' un singleton: senza il reset restano in memoria
                        // lezione, esercizi, domande e stato del profilo precedente.
                        resetStatoProfilo()
                        caricaEserciziGenerati()
                        repo.profili[id]?.let { profilo ->
                            _modelloTutor.value = profilo.config.modelloAI.trim().ifBlank { null }
                            _modelliDisponibili.value = app.tutorServiceInstance
                                .modelliDisponibili(profilo.config.configurazioneAI())
                        }
                        // Riallinea il livello CEFR ai criteri reali: corregge eventuali
                        // livelli gonfiati salvati in precedenza (es. falso "A2").
                        verificaEPromuovi()
                    }
                }
            }
        }
    }

    /** Ricarica i profili (usato dal pulsante t("Riprova") nella selezione). */
    fun ricaricaProfili() {
        viewModelScope.launch { profileManager.ricarica() }
    }

    // ---- Profili ----

    fun selezionaProfilo(id: String) {
        viewModelScope.launch {
            profileManager.selezionaProfilo(id)
            // Subito dopo il cambio: la memoria del profilo precedente non deve
            // restare visibile (Emma non deve vedere le lezioni di Alessandro).
            resetStatoProfilo()
            _messaggio.value = t("Profilo attivato")
            sincronizza(mostraMessaggio = false)
        }
    }

    /**
     * Azzera tutto lo stato in memoria che appartiene al profilo attivo.
     *
     * Il ViewModel vive per tutta la durata dell'app (singleton in AppNav): i dati
     * del profilo precedente resterebbero in memoria e verrebbero mostrati al nuovo
     * profilo finche' qualche schermata non li ricarica. Per questo ogni cambio
     * profilo passa da qui: il nuovo profilo parte vuoto e genera i propri
     * contenuti (lezione ed esercizi) con il suo livello.
     */
    fun resetStatoProfilo() {
        _domandeVerifica.value = emptyList()
        _risposte.value = emptyList()
        _sessione.value = SessionState()
        _lezioneStato.value = StatoLezione.Idle
        setGenFlow(TipoEsercizio.COMPRENSIONE, emptyList())
        setGenFlow(TipoEsercizio.PRODUZIONE, emptyList())
        setGenFlow(TipoEsercizio.ASCOLTO, emptyList())
        setGenFlow(TipoEsercizio.GRAMMATICA, emptyList())
        repo.resetContenutiProfilo()
    }

    /**
     * Crea un nuovo profilo e lo attiva.
     *
     * @param contesto descrizione personale: è la base con cui l'AI
     *   personalizza tutor, esercizi e lezioni (professione, interessi,
     *   obiettivi, lessico specialistico come quello sanitario)
     * @param mostraContestoMedico mantenuto solo per i profili storici
     */
    fun creaProfilo(
        nome: String,
        livello: LivelloIniziale = LivelloIniziale.A0,
        contesto: String = "",
        mostraContestoMedico: Boolean = false,
        providerAI: ProviderAI? = null,
        chiaviAI: Map<String, String> = emptyMap(),
        modelloAI: String = ""
    ) {
        viewModelScope.launch {
            profileManager.creaProfilo(
                nome = nome,
                livello = livello,
                contesto = contesto,
                mostraContestoMedico = mostraContestoMedico,
                providerAI = providerAI,
                chiaviAI = chiaviAI,
                modelloAI = modelloAI
            )
            resetStatoProfilo()
            _messaggio.value = t("Profilo creato")
            sincronizza(mostraMessaggio = false)
        }
    }

    /** Elimina un profilo e tutti i suoi dati. */
    fun eliminaProfilo(profiloId: String) {
        viewModelScope.launch {
            profileManager.eliminaProfilo(profiloId)
            resetStatoProfilo()
            _messaggio.value = t("Profilo eliminato")
            sincronizza(mostraMessaggio = false)
        }
    }

    /** Aggiorna il contesto personale del profilo attivo (usato dall'AI). */
    fun aggiornaContestoUtente(contesto: String) {
        viewModelScope.launch {
            profileManager.aggiornaContestoUtente(contesto)
            _messaggio.value = t("Contesto salvato")
        }
    }

    fun esciDalProfilo() {
        viewModelScope.launch {
            profileManager.esciDalProfilo()
            resetStatoProfilo()
            syncAvviato = false
        }
    }

    // ---- Sincronizzazione ----

    /**
     * Controlla aggiornamenti all'apertura dell'app.
     * Va chiamato una sola volta per processo: senza il guard, ogni
     * ricomposizione della schermata rifarebbe la richiesta di rete.
     */
    fun controllaAggiornamentiAllAvvio() {
        if (syncAvviato) return
        syncAvviato = true
        sincronizza(mostraMessaggio = false)
    }

    fun sincronizza(mostraMessaggio: Boolean = true) {
        if (profileManager.profiloAttivoId() == null) return
        viewModelScope.launch {
            _caricamento.value = true
            when (val r = repo.sync()) {
                is SyncResult.Updated ->
                    if (mostraMessaggio) {
                        _messaggio.value = t("Aggiornate") + ": ${r.newWords} " + t("nuove") + ", ${r.updatedWords} " + t("modificate")
                    }

                is SyncResult.NotModified ->
                    if (mostraMessaggio) _messaggio.value = t("Già aggiornato")

                is SyncResult.Failed ->
                    if (mostraMessaggio) _messaggio.value = t("Errore: ") + " ${r.message}"
            }
            _caricamento.value = false
        }
    }

    // ---- Sessione di ripasso ----

    /**
     * Carica la sessione di ripasso dalle STESSE sorgenti del contatore
     * ("N da ripassare" in home).
     *
     * Prima leggeva `paroleDaRipassare.value`: un flusso pigro parte da una
     * lista VUOTA e si riempie solo mentre una schermata lo osserva — senza
     * osservatori attivi la sessione risultava sempre vuota (regressione 1.43.3:
     * t("Nessuna parola da ripassare ora") anche con scadenze in ritardo).
     * Ora le carte vengono calcolate subito, fuori dal main, con la stessa
     * formula di [com.alessandro.openlingo.data.VerificaLessico.paroleDaRipassare]:
     * fragili (sbagliate in verifica) + scadute (ripetizione spaziata).
     */
    fun caricaSessione() {
        _caricamento.value = true
        viewModelScope.launch(Dispatchers.Default) {
            val cards = try {
                val log = repo.ripassiLogFlow.first()
                VerificaLessico.paroleDaRipassare(
                    parole = repo.observeWords().first(),
                    log = log,
                    verifiche = VerificaLessico.verificheDaLog(log),
                    reviews = repo.reviewsFlow.first(),
                    now = System.currentTimeMillis()
                )
            } catch (e: Throwable) {
                // Un errore di calcolo non deve lasciare la schermata bloccata.
                emptyList()
            }
            _caricamento.value = false
            _sessione.value = SessionState(cards = cards)
            _messaggio.value = if (cards.isEmpty()) t("Niente da ripassare. Torna domani.")
            else t("Ripasso di ") + " ${cards.size} " + t(" parole")
        }
    }

    fun rivela() {
        _sessione.value = _sessione.value.copy(rispostaMostrata = true)
    }

    fun rispondi(sa: Boolean) {
        val s = _sessione.value
        val carta = s.cartaCorrente ?: return
        viewModelScope.launch {
            repo.answer(carta.id, sa)
            val nuoveErrori = if (sa) s.sbagliate else s.sbagliate.apply { add(carta.german) }
            _sessione.value = s.copy(
                indice = s.indice + 1,
                rispostaMostrata = false,
                sbagliate = nuoveErrori
            )
        }
    }

    fun nuovaSessione() {
        _sessione.value = SessionState()
        caricaSessione()
    }

    // ---- Verifica oggettiva del lessico (scelta multipla) ----

    private val _domandeVerifica = MutableStateFlow<List<VerificaLessico.Domanda>>(emptyList())
    val domandeVerifica: StateFlow<List<VerificaLessico.Domanda>> = _domandeVerifica
    private val _indiceVerifica = MutableStateFlow(0)
    val indiceVerifica: StateFlow<Int> = _indiceVerifica
    private val _sceltaVerifica = MutableStateFlow<String?>(null)
    val sceltaVerifica: StateFlow<String?> = _sceltaVerifica
    private val _esitoVerifica = MutableStateFlow<VerificaLessico.Esito?>(null)
    val esitoVerifica: StateFlow<VerificaLessico.Esito?> = _esitoVerifica
    private var risposteVerifica = mutableListOf<Pair<VerificaLessico.Domanda, String>>()

    /**
     * Avvia il quiz di verifica: prende le parole da verificare (fragili prima),
     * costruisce domande a scelta multipla con distrattori reali dal vocabolario.
     */
    fun avviaVerifica(limite: Int = 10) {
        viewModelScope.launch {
            val parole = repo.observeWords().first().filter { ParolaTedesca.utilizzabile(it) }
            val log = repo.ripassiLogFlow.first()
            val verifiche = VerificaLessico.verificheDaLog(log)
            // Prima le fragili (verificate e sbagliate), poi quelle mai verificate.
            val fragili = VerificaLessico.paroleFragili(parole, log, verifiche)
            val daVerificare = VerificaLessico.paroleDaVerificare(parole, log, verifiche, limite)
            // NIENTE fallback su tutte le parole: se non c'e' nulla da verificare,
            // il quiz e' vuoto e la schermata lo dice (prima riproponeva le stesse).
            val base = (fragili + daVerificare).distinctBy { it.id }.take(limite)
            _domandeVerifica.value = if (base.size >= 2) VerificaLessico.costruisciDomande(base) else emptyList()
            _indiceVerifica.value = 0
            _sceltaVerifica.value = null
            _esitoVerifica.value = null
            risposteVerifica = mutableListOf()
        }
    }

    /** Registra la risposta scelta e la logga come ripasso reale (evidenza). */
    fun rispondiVerifica(opzione: String) {
        val d = _domandeVerifica.value.getOrNull(_indiceVerifica.value) ?: return
        if (_sceltaVerifica.value != null) return
        val corretta = opzione == d.corretta
        _sceltaVerifica.value = opzione
        risposteVerifica.add(d to opzione)
        // Logga l'evidenza: la verifica e' un ripasso oggettivo, non self-report
        viewModelScope.launch { repo.registraVerifica(d.parola.id, corretta) }
    }

    fun prossimaVerifica() {
        val domande = _domandeVerifica.value
        val i = _indiceVerifica.value
        if (i + 1 >= domande.size) {
            val verificate = risposteVerifica.filter { (d, r) -> r == d.corretta }.map { it.first.parola.id }
            val daRivedere = risposteVerifica.filter { (d, r) -> r != d.corretta }.map { it.first.parola.id }
            _esitoVerifica.value = VerificaLessico.Esito(
                totale = domande.size,
                corrette = verificate.size,
                paroleVerificate = verificate,
                paroleDaRivedere = daRivedere
            )
        } else {
            _indiceVerifica.value = i + 1
            _sceltaVerifica.value = null
        }
    }

    // ---- Parole ----

    /** Rimuove i duplicati gia' presenti nel lessico (chiamato all'avvio). */
    fun pulisciDuplicatiLessico() {
        viewModelScope.launch {
            val rimossi = repo.rimuoviDuplicati()
            if (rimossi > 0) _messaggio.value = t("Duplicati rimossi dal lessico: ") + rimossi
        }
    }

    fun archivia(id: String) {
        viewModelScope.launch { repo.setArchived(id, true) }
    }

    fun aggiungiParolaCustom(
        german: String,
        italian: String,
        example: String,
        article: String?,
        pronunciation: String?,
        lesson: Int,
        tags: String
    ) {
        viewModelScope.launch {
            runCatching {
                repo.addCustomWord(german, italian, example, article, pronunciation, lesson, tags)
            }.onSuccess {
                _messaggio.value = t("Parola aggiunta")
                // Pubblica sul canale: un cron la committa nel vocabolario su GitHub.
                val topic = profileManager.topicPubblicazione()
                if (topic.isNotBlank()) {
                    app.vocabPublishServiceInstance.pubblica(
                        topic = topic,
                        german = german,
                        italian = italian,
                        example = example,
                        article = article,
                        level = "A1",
                        lesson = lesson
                    )
                }
            }.onFailure {
                _messaggio.value = t("Errore: ") + " ${it.message}"
            }
        }
    }

    /**
     * Estrae articolo, significato ed esempio di una parola tedesca selezionata
     * durante un esercizio, e la aggiunge al lessico (e automaticamente al ripasso).
     * Ritorna true se la parola e' stata aggiunta.
     */
    suspend fun analizzaEAggiungiParola(testoSelezionato: String): Result<ParolaEstratta> = runCatching {
        val grezzo = aiService.chatRaw(
            config = configurazioneAI(),
            system = """
                Sei un lessicografo tedesco-italiano. Dalla parola o frase tra virgolette che ti do', estrai UNA sola parola tedesca da imparare.
                Rispondi SOLO con un JSON valido, senza testo prima o dopo, senza ```json:
                {"tedesco":"<parola tedesca SENZA articolo>","articolo":"<der|die|das>","italiano":"<significato italiano>","esempio":"<breve frase d'esempio in tedesco>","livello":"<A1|A2|B1|B2>"}
                Regole:
                - "tedesco" e' il sostantivo/parola senza articolo (es. "Tisch", non "der Tisch").
                - "articolo" e' der/die/das per i sostantivi; per altri tipi di parola metti uber (es. "uber").
                - "italiano" e' il significato principale, chiaro e breve.
                - "esempio" e' una frase tedesca semplice e corretta che usa la parola.
                - "livello" e' il livello CEFR approssimativo della parola.
                Non inventare: se il testo non contiene tedesco, restituisci la parola cosi' com'e' con articolo "uber".
            """.trimIndent(),
            testoUtente = "\"${testoSelezionato.take(200)}\"",
            maxTokens = 256,
            temperature = 0.1
        )
        val json = kotlinx.serialization.json.Json.parseToJsonElement(grezzo).jsonObject
        val tedesco = json["tedesco"]?.jsonPrimitive?.content?.trim().orEmpty()
        if (tedesco.isEmpty()) throw IllegalArgumentException("Estrazione parola fallita")
        val articolo = json["articolo"]?.jsonPrimitive?.content?.trim()?.takeIf { it in setOf("der", "die", "das") }
        val italiano = json["italiano"]?.jsonPrimitive?.content?.trim().orEmpty().ifEmpty { tedesco }
        val esempio = json["esempio"]?.jsonPrimitive?.content?.trim().orEmpty()
        val livello = json["livello"]?.jsonPrimitive?.content?.trim()?.takeIf { it in setOf("A1", "A2", "B1", "B2") } ?: "A1"
        ParolaEstratta(tedesco, articolo, italiano, esempio, livello)
    }

    /** Conferma e salva una parola estratta: aggiunge al lessico e al ripasso. */
    /**
     * True se il lessico contiene gia' la parola (confronto tollerante:
     * minuscole, spazi e articolo iniziale der/die/das ignorato).
     */
    fun parolaGiaPresente(tedesco: String): Boolean {
        val target = tedesco.trim().lowercase()
            .replace(Regex("^\\s*(der|die|das|den|dem|des)\\s+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (target.isEmpty()) return false
        return repo.tutteLeParole().any { w ->
            val esistente = w.german.trim().lowercase()
                .replace(Regex("^\\s*(der|die|das|den|dem|des)\\s+"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
            esistente == target
        }
    }

    /**
     * Conferma l'aggiunta della parola estratta. Se e' gia' nel lessico non
     * aggiunge nulla e restituisce false, cosi' la UI puo' avvisare l'utente.
     */
    fun confermaParolaEstratta(p: ParolaEstratta): Boolean {
        if (parolaGiaPresente(p.tedesco)) {
            _messaggio.value = t("La parola e' gia' nel lessico: ") + p.tedesco
            return false
        }
        aggiungiParolaCustom(
            german = p.tedesco,
            italian = p.italiano,
            example = p.esempio,
            article = p.articolo,
            pronunciation = null,
            lesson = 0,
            tags = "ai-selezione"
        )
        return true
    }

    data class ParolaEstratta(
        val tedesco: String,
        val articolo: String?,
        val italiano: String,
        val esempio: String,
        val livello: String
    )

    fun eliminaParolaCustom(id: String) {
        viewModelScope.launch {
            repo.deleteCustomWord(id)
            _messaggio.value = t("Parola eliminata")
        }
    }

    /** Rimuove un esercizio generato (per id) dalla lista in memoria e dal profilo. */
    fun eliminaEsercizioGenerato(tipo: TipoEsercizio, id: String) {
        viewModelScope.launch {
            when (tipo) {
                TipoEsercizio.COMPRENSIONE -> {
                    val aggiornati = _eserciziGenComprensione.value.filterNot { it.id == id }
                    _eserciziGenComprensione.value = aggiornati
                    val profilo = profileManager.profiloAttivo() ?: return@launch
                    val nuovoStato = profilo.stato.copy(eserciziGeneratiComprensione = aggiornati)
                    profileManager.aggiornaStatoAttivo(nuovoStato)
                }
                TipoEsercizio.PRODUZIONE -> {
                    val aggiornati = _eserciziGenProduzione.value.filterNot { it.id == id }
                    _eserciziGenProduzione.value = aggiornati
                    val profilo = profileManager.profiloAttivo() ?: return@launch
                    val nuovoStato = profilo.stato.copy(eserciziGeneratiProduzione = aggiornati)
                    profileManager.aggiornaStatoAttivo(nuovoStato)
                }
                TipoEsercizio.ASCOLTO -> {
                    val aggiornati = _eserciziGenAscolto.value.filterNot { it.id == id }
                    _eserciziGenAscolto.value = aggiornati
                    val profilo = profileManager.profiloAttivo() ?: return@launch
                    val nuovoStato = profilo.stato.copy(eserciziGeneratiAscolto = aggiornati)
                    profileManager.aggiornaStatoAttivo(nuovoStato)
                }
                TipoEsercizio.GRAMMATICA -> {
                    val aggiornati = _eserciziGenGrammatica.value.filterNot { it.id == id }
                    _eserciziGenGrammatica.value = aggiornati
                    val profilo = profileManager.profiloAttivo() ?: return@launch
                    val nuovoStato = profilo.stato.copy(eserciziGeneratiGrammatica = aggiornati)
                    profileManager.aggiornaStatoAttivo(nuovoStato)
                }
            }
            _messaggio.value = t("Esercizio eliminato")
        }
    }

    fun reset() {
        viewModelScope.launch {
            repo.resetAll()
            _messaggio.value = t("Dati del profilo cancellati")
            sincronizza()
        }
    }

    fun pulisciMessaggio() {
        _messaggio.value = null
    }

    // ---- Livello ----

    fun cambiaLivello(nuovoLivello: com.alessandro.openlingo.data.local.LivelloCEFR) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val nuovoStato = profilo.stato.copy(
                progresso = profilo.stato.progresso.copy(livelloCorrente = nuovoLivello)
            )
            profileManager.aggiornaStatoAttivo(nuovoStato, immediato = true)
            _messaggio.value = t("Livello aggiornato a ") + " ${nuovoLivello.label}"
        }
    }

    /**
     * Allinea il livello del profilo al livello CEFR REALE calcolato dai test.
     * Promuove solo se tutte le dimensioni raggiungono la soglia; declassa se il
     * livello attuale non è più supportato dai dati (evita falsi "pronto per A2").
     */
    fun verificaEPromuovi() {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val p = profilo.stato.progresso
            val parole = repo.observeWords().first()
            val reviews = repo.reviewsFlow.first()
            val log = repo.ripassiLogFlow.first()
            // Passa il log: senza, il livello non vede le parole verificate nel quiz.
            val comp = CalcoloCompetenze.calcola(parole, reviews, p, System.currentTimeMillis(), log)
            val stimato = comp.livelloComplessivo
            if (stimato == p.livelloCorrente) return@launch

            // Un profilo SENZA dati non deve tornare al livello base: il livello
            // iniziale e' una scelta dell'utente (es. Emma parte da B1). Senza questa
            // guardia ogni cambio profilo resettava a A0 il livello selezionato.
            if (parole.isEmpty()) return@launch

            // Mai RETROCEDERE: il ricalcolo puo' solo promuovere, non degradare.
            // Un livello piu' alto di quello dimostrato resta valido finche' non
            // viene cambiato esplicitamente dall'utente.
            if (stimato.ordine <= p.livelloCorrente.ordine) return@launch

            val nuovoStato = profilo.stato.copy(progresso = p.copy(livelloCorrente = stimato))
            profileManager.aggiornaStatoAttivo(nuovoStato, immediato = true)
            _messaggio.value = if (stimato.ordine > p.livelloCorrente.ordine)
                t("Complimenti! I tuoi progressi ti portano a ") + " ${stimato.label} " + t("!")
            else
                t("Livello riallineato a ") + " ${stimato.label} " + t(": completa più test per avanzare.")
        }
    }

    /**
     * Salva una fotografia delle 4 competenze per il confronto pre/post (Fase 5).
     * Usa gli stessi dati reali di [verificaEPromuovi] e conserva al massimo
     * 20 misure, così lo stato del profilo non cresce senza limite.
     */
    fun salvaMisuraProgressi() {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val parole = repo.observeWords().first()
            val reviews = repo.reviewsFlow.first()
            val log = repo.ripassiLogFlow.first()
            val progresso = profilo.stato.progresso
            val competenze = CalcoloCompetenze.calcola(
                parole, reviews, progresso, System.currentTimeMillis(), log
            )
            val misura = MisuraProgressi.daCompetenze(competenze, System.currentTimeMillis())
            val aggiornate = (profilo.stato.misureProgressi + misura).takeLast(20)
            profileManager.aggiornaStatoAttivo(
                profilo.stato.copy(misureProgressi = aggiornate), immediato = true
            )
        }
    }

    /** Salva il giro corrente delle micro-storie di immersione per livello. */
    fun salvaGiroStoria(livello: String, giro: Int) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val nuovoStato = profilo.stato.copy(
                rotazioneStorie = profilo.stato.rotazioneStorie + (livello to giro)
            )
            profileManager.aggiornaStatoAttivo(nuovoStato, immediato = true)
        }
    }

    /** Salva ripetizioni e miglior percentuale di verifica vocale per frase. */
    fun salvaShadowing(frase: String, ripetizioni: Int, percentuale: Int? = null) {
        if (frase.isBlank()) return
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val esistente = profilo.stato.shadowing[frase] ?: ShadowingEsito()
            val aggiornato = ShadowingEsito(
                ripetizioni = maxOf(esistente.ripetizioni, ripetizioni),
                migliorPercentuale = maxOf(esistente.migliorPercentuale, percentuale ?: 0)
            )
            val nuovoStato = profilo.stato.copy(
                shadowing = profilo.stato.shadowing + (frase to aggiornato)
            )
            profileManager.aggiornaStatoAttivo(nuovoStato, immediato = true)
        }
    }

    /** Salva l'esito di una sessione HVPT (ultime 20). */
    fun salvaEsitoAscolto(esito: EsitoAscolto) {
        if (esito.prove <= 0) return
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val nuovoStato = profilo.stato.copy(
                sessioniAscolto = (profilo.stato.sessioniAscolto + esito).takeLast(20)
            )
            profileManager.aggiornaStatoAttivo(nuovoStato, immediato = true)
        }
    }

    /** Salva l'autovalutazione di un descrittore «so fare» dei compiti orali (senza sanzione). */
    fun salvaDescrittoreOrale(chiave: String, raggiunto: Boolean) {
        if (chiave.isBlank()) return
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val esistenti = profilo.stato.descrittoriOrale
            val nuovo = esistenti + (chiave to raggiunto)
            val aggiornati = if (nuovo.size > 400) {
                nuovo.toList().takeLast(399).toMap() + (chiave to raggiunto)
            } else {
                nuovo
            }
            profileManager.aggiornaStatoAttivo(
                profilo.stato.copy(descrittoriOrale = aggiornati), immediato = true
            )
        }
    }

    /** Salva l'autovalutazione orale (1-5) per un prompt stabile. */
    fun salvaAutovalutazioneOrale(chiave: String, voto: Int) {
        if (voto !in 1..5) return
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val esistenti = profilo.stato.autovalutazioniOrale
            val nuovo = (esistenti - chiave) + (chiave to voto)
            val aggiornate = if (nuovo.size > 300) nuovo.toList().takeLast(299).toMap() + (chiave to voto)
            else nuovo
            profileManager.aggiornaStatoAttivo(
                profilo.stato.copy(autovalutazioniOrale = aggiornate), immediato = true
            )
        }
    }

    /** Correzione finale della conversazione vocale, con contesto del profilo. */
    suspend fun correggiConversazione(testo: String): Result<String> = runCatching {
        val livello = profiloAttivo.value?.stato?.progresso?.livelloCorrente?.codiceBreve() ?: "A1"
        aiService.correggiRisposta(
            config = configurazioneAI(),
            testoStudente = testo,
            livello = livello,
            lezione = lezioneCorrente.value,
            contestoUtente = contestoPerPrompt()
        )
    }

    /**
     * Apre una lezione del percorso. Il numero è solo l'etichetta mostrata:
     * si salva l'id stabile dell'unità, così il percorso resta coerente anche
     * se in futuro cambia l'ordine delle lezioni.
     */
    fun cambiaLezione(nuovaLezione: Int) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val livello = profilo.stato.progresso.livelloCorrente.codiceBreve()
            val lezione = PercorsoLezioni.tutte(profilo.stato.padronanzaGrammatica, livello)
                .firstOrNull { it.numero == nuovaLezione }
                ?: return@launch
            profileManager.aggiornaStatoAttivo(
                profilo.stato.copy(
                    lezionePercorsoId = lezione.id,
                    progresso = profilo.stato.progresso.copy(lezioneCorrente = lezione.numero)
                ),
                immediato = true
            )
            _messaggio.value = t("Lezione") + " ${lezione.numero}: ${t(lezione.titolo)}"
        }
    }

    /** Apre direttamente una unità del percorso (usato dal selettore per id). */
    fun apriLezionePercorso(id: String) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val livello = profilo.stato.progresso.livelloCorrente.codiceBreve()
            val lezione = PercorsoLezioni.perId(id, profilo.stato.padronanzaGrammatica, livello)
                ?: return@launch
            profileManager.aggiornaStatoAttivo(
                profilo.stato.copy(
                    lezionePercorsoId = lezione.id,
                    progresso = profilo.stato.progresso.copy(lezioneCorrente = lezione.numero)
                ),
                immediato = true
            )
        }
    }

    /**
     * Salva il punto raggiunto nella lezione: indice della domanda, risposte
     * corrette e completamento. Viene chiamato a ogni verifica, così chiudendo
     * l'app la lezione riparte da dove si era rimasti.
     */
    /**
     * Salva il punto raggiunto nella lezione: indice della domanda, risposte
     * corrette e completamento. Viene chiamato a ogni verifica, così chiudendo
     * l'app la lezione riparte da dove si era rimasti.
     *
     * [immediato] scrive subito su disco: usato alla fine della lezione, quando
     * non c'è tempo di aspettare il salvataggio coalescente.
     */
    fun salvaProgressoLezione(
        lezioneId: String,
        indice: Int,
        corrette: Int,
        totali: Int,
        completata: Boolean,
        immediato: Boolean = false
    ) {
        if (lezioneId.isBlank()) return
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val precedente = profilo.stato.progressiLezioni[lezioneId]
            val nuovo = ProgressoLezione(
                indice = indice.coerceAtLeast(0),
                corrette = corrette.coerceAtLeast(0),
                totali = totali.coerceAtLeast(0),
                completata = completata,
                aggiornato = System.currentTimeMillis()
            )
            if (precedente != null &&
                precedente.indice == nuovo.indice &&
                precedente.corrette == nuovo.corrette &&
                precedente.totali == nuovo.totali &&
                precedente.completata == nuovo.completata
            ) return@launch
            profileManager.aggiornaStatoAttivo(
                profilo.stato.copy(
                    progressiLezioni = profilo.stato.progressiLezioni + (lezioneId to nuovo)
                ),
                immediato = immediato
            )
        }
    }

    /**
     * Chiude la sessione di una lezione: salva punteggio, padronanza e progresso
     * in un'unica scrittura immediata. La "lezione successiva" è un gesto
     * separato, così l'utente può rileggere il risultato con calma.
     */
    fun completaLezionePercorso(lezioneId: String, corrette: Int, totali: Int) {
        if (lezioneId.isBlank() || totali <= 0) return
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val precedente = profilo.stato.padronanzaGrammatica[lezioneId]
            val nuova = GrammaticaSyllabus.valuta(
                unitaId = lezioneId,
                corrette = corrette,
                totali = totali,
                precedente = precedente
            )
            profileManager.aggiornaStatoAttivo(
                profilo.stato.copy(
                    padronanzaGrammatica = profilo.stato.padronanzaGrammatica + (lezioneId to nuova),
                    progressiLezioni = profilo.stato.progressiLezioni + (
                        lezioneId to ProgressoLezione(
                            indice = totali,
                            corrette = corrette,
                            totali = totali,
                            completata = true,
                            aggiornato = System.currentTimeMillis()
                        )
                        )
                ),
                // Punteggio e padronanza non si possono perdere: scrittura subito.
                immediato = true
            )
        }
    }

    /** Apre la lezione successiva del percorso e salva il completamento di quella conclusa. */
    fun avanzaLezionePercorso(lezioneConclusaId: String) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val livello = profilo.stato.progresso.livelloCorrente.codiceBreve()
            val prossima = PercorsoLezioni.prossima(
                lezioneConclusaId,
                profilo.stato.padronanzaGrammatica,
                livello
            ) ?: return@launch
            profileManager.aggiornaStatoAttivo(
                profilo.stato.copy(
                    lezionePercorsoId = prossima.id,
                    progresso = profilo.stato.progresso.copy(
                        lezioneCorrente = prossima.numero,
                        dataInizioLezione = System.currentTimeMillis(),
                        lezioniCompletate = profilo.stato.progresso.lezioniCompletate + 1
                    )
                ),
                immediato = true
            )
            _messaggio.value = t("Lezione") + " ${prossima.numero}: ${t(prossima.titolo)}"
        }
    }

    /** Giorni rimanenti prima che la prossima lezione sia disponibile (0 = disponibile ora). */
    val giorniProssimaLezione: StateFlow<Int> = profileManager.repositoryFlow
        .map { r ->
            val inizio = r.profiloAttivoId?.let { r.profili[it]?.stato?.progresso?.dataInizioLezione } ?: 0L
            if (inizio <= 0L) GIORNI_PER_LEZIONE
            else {
                val trascorsi = (System.currentTimeMillis() - inizio) / MS_PER_GIORNO
                (GIORNI_PER_LEZIONE - trascorsi).toInt().coerceAtLeast(0)
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    /** Inizializza la data di inizio lezione se non e' mai stata impostata (primo avvio). */
    fun inizializzaDataLezione() {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            if (profilo.stato.progresso.dataInizioLezione == 0L) {
                val nuovoStato = profilo.stato.copy(
                    progresso = profilo.stato.progresso.copy(dataInizioLezione = System.currentTimeMillis())
                )
                profileManager.aggiornaStatoAttivo(nuovoStato)
            }
        }
    }

    /**
     * Avanza alla lezione successiva del PERCORSO (non al numero successivo):
     * rispetta prerequisiti, livello del profilo e ripassi.
     */
    fun avanzaLezione() {
        val corrente = lezionePercorso.value?.id
            ?: profileManager.profiloAttivo()?.stato?.lezionePercorsoId
            ?: return
        avanzaLezionePercorso(corrente)
    }

    private val _lezioneStato = MutableStateFlow<StatoLezione>(StatoLezione.Idle)
    val lezioneStato: StateFlow<StatoLezione> = _lezioneStato.asStateFlow()

    /** Tema della lezione: titolo dal feed se c'e', altrimenti dalla scaletta base. */
    private fun argomentoLezione(numero: Int, titoloFeed: String?): String {
        if (!titoloFeed.isNullOrBlank()) {
            val pulito = titoloFeed.substringAfter("—", titoloFeed)
                .substringAfter(" - ", titoloFeed)
                .substringAfter(": ", titoloFeed)
                .trim()
            if (pulito.length > 2) return pulito
        }
        val temi = listOf(
            t("Presentarsi e salutare"), t("Numeri, eta' e date"), t("La famiglia"),
            t("Citta' e paese"), t("Cibo e bevande"), t("La giornata e le ore"),
            t("Tempo libero e hobby"), t("Casa e stanze"), "Vestiti e colori",
            t("Salute e corpo"), "Viaggi e mezzi", t("Lavoro e professioni"),
            t("Tempo atmosferico"), t("Animali"), t("Soldi, negozi e prezzi"),
            t("Al telefono"), t("Al ristorante"), t("In farmacia")
        )
        return temi[(numero - 1).mod(temi.size)]
    }

    /**
     * Genera la lezione [numero] (o quella corrente) con l'AI: contenuto completo +
     * 12 parole nuove che entrano nel VOCABOLARIO del profilo.
     *
     * Perche' serve: il feed puo' non avere la lezione (profilo Emma: 0 lezioni) o
     * averla senza parole (Alessandro: lezione 5 con 0 parole) -> la lezione non
     * usciva e non aggiornava il lessico.
     */
    fun generaLezioneDinamica(numero: Int = -1) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val n = if (numero > 0) numero else profilo.stato.progresso.lezioneCorrente
            val livello = profilo.stato.progresso.livelloCorrente.codiceBreve()
            if (_lezioneStato.value is StatoLezione.InCorso) return@launch

            _lezioneStato.value = StatoLezione.InCorso
            try {
                val titoloFeed = repo.observeLessons().first().firstOrNull { it.numero == n }?.titolo
                val paroleNote = repo.observeWords().first().map { it.german }
                val lezione = aiService.generaLezione(
                    config = configurazioneAI(),
                    numero = n,
                    livello = livello,
                    argomento = argomentoLezione(n, titoloFeed),
                    paroleNote = paroleNote,
                    contesto = profilo.config.contestoUtente,
                    contestoMedico = profilo.config.mostraContestoMedico
                )
                repo.salvaLezioneGenerata(n, lezione.contenuto)
                val aggiunte = repo.aggiungiParoleLezione(lezione.parole, n, livello)
                _lezioneStato.value = StatoLezione.Fatto(aggiunte)
                _messaggio.value = t("Lezione $n generata: $aggiunte parole nuove nel lessico")
            } catch (e: Exception) {
                _lezioneStato.value = StatoLezione.Errore(e.message ?: t("Generazione non riuscita"))
            }
        }
    }

    fun resetLezioneStato() { _lezioneStato.value = StatoLezione.Idle }

    fun aggiornaFeedUrl(nuovoUrl: String) {
        viewModelScope.launch {
            profileManager.aggiornaFeedUrl(nuovoUrl)
            _messaggio.value = t("Feed URL aggiornato")
        }
    }

    fun aggiornaGuidaDocId(nuovoDocId: String?) {
        viewModelScope.launch {
            profileManager.aggiornaGuidaDocId(null)
        }
    }

    /** Cambia la palette colore dell'app. */
    fun cambiaPalette(nuovaPalette: String) {
        viewModelScope.launch {
            profileManager.cambiaPalette(nuovaPalette)
            _messaggio.value = t("Colore aggiornato")
        }
    }

    /** Imposta il modello del tutor (null = automatico) e lo salva nel profilo. */
    fun cambiaModelloTutor(modello: String?) {
        _modelloTutor.value = modello
        viewModelScope.launch {
            profileManager.aggiornaModelloAI(modello.orEmpty())
        }
    }

    fun aggiornaTutorApiKey(nuovaChiave: String) {
        viewModelScope.launch {
            profileManager.aggiornaTutorApiKey(nuovaChiave)
            _messaggio.value = if (nuovaChiave.isBlank()) t("Chiave tutor rimossa") else t("Chiave tutor salvata")
        }
    }

    fun aggiornaGeminiApiKey(nuovaChiave: String) {
        viewModelScope.launch {
            profileManager.aggiornaGeminiApiKey(nuovaChiave)
            _messaggio.value = if (nuovaChiave.isBlank()) t("Chiave Gemini rimossa") else t("Chiave Gemini salvata")
        }
    }

    /** Cambia il provider AI del profilo attivo. */
    fun aggiornaProviderAI(provider: ProviderAI) {
        viewModelScope.launch {
            profileManager.aggiornaProviderAI(provider)
            _modelliDisponibili.value = app.tutorServiceInstance
                .modelliDisponibili(ConfigurazioneAI(provider))
            _modelloTutor.value = null
            _messaggio.value = "Provider AI: ${provider.nome}"
        }
    }

    /** Salva provider, chiavi e modello in un'unica operazione. */
    fun salvaConfigurazioneAI(
        provider: ProviderAI,
        chiaviAI: Map<String, String>,
        modelloAI: String
    ) {
        viewModelScope.launch {
            profileManager.aggiornaConfigurazioneAI(provider, chiaviAI, modelloAI)
            _modelliDisponibili.value = app.tutorServiceInstance
                .modelliDisponibili(ConfigurazioneAI(provider))
            _modelloTutor.value = modelloAI.trim().ifBlank { null }
            val salvate = chiaviAI.count { it.value.isNotBlank() }
            _messaggio.value = if (salvate == 0) {
                "Configurazione AI salvata: nessuna chiave inserita"
            } else {
                "Configurazione AI salvata ($salvate chiavi)"
            }
        }
    }

    /** Provider AI effettivo del profilo attivo. */
    val providerAI: StateFlow<ProviderAI> = profileManager.repositoryFlow
        .map { r ->
            r.profiloAttivoId
                ?.let { r.profili[it]?.config?.providerEffettivo() }
                ?: ProviderAI.PREDEFINITO
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ProviderAI.PREDEFINITO)

    private fun configurazioneAI(): ConfigurazioneAI =
        profiloAttivo.value?.config?.configurazioneAI()
            ?: ConfigurazioneAI(ProviderAI.PREDEFINITO)

    fun segnaMissioneCompletata() {
        viewModelScope.launch {
            profileManager.segnaMissioneCompletata()
            _messaggio.value = t("Missione del giorno completata! Bravissimo!")
        }
    }

    val palette: StateFlow<String> = profileManager.paletteFlow

    val tutorApiKey: StateFlow<String> = profileManager.repositoryFlow
        .map { r -> r.profiloAttivoId?.let { r.profili[it]?.config?.tutorApiKey } ?: "" }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val geminiApiKey: StateFlow<String> = profileManager.repositoryFlow
        .map { r -> r.profiloAttivoId?.let { r.profili[it]?.config?.geminiApiKey } ?: "" }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val missioneCompletataOggi: StateFlow<Boolean> = profileManager.repositoryFlow
        .map { r ->
            val oggi = java.time.LocalDate.now().toString()
            r.profiloAttivoId?.let { r.profili[it]?.config?.missioneGiornalieraCompletata == oggi } ?: false
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Modello Groq scelto dall'utente (null = automatico tra i free). */
    private val _modelloTutor = MutableStateFlow<String?>(null)

    // Lista modelli Groq disponibili (fetchata in tempo reale)
    private val _modelliDisponibili = MutableStateFlow<List<Pair<String?, String>>>(listOf(null to t("Automatico (consigliato)")))
    val modelliDisponibili: StateFlow<List<Pair<String?, String>>> = _modelliDisponibili
    // Livello di ragionamento (null = default/none)
    private val _ragionamento = MutableStateFlow<String?>(null)
    val ragionamento: StateFlow<String?> = _ragionamento

    fun cambiaRagionamento(v: String?) {
        _ragionamento.value = v
        app.tutorServiceInstance.reasoningEffort = v
    }

    fun caricaModelli() {
        // Elenco statico per provider: nessuna chiamata di rete.
        _modelliDisponibili.value = app.tutorServiceInstance.modelliDisponibili(configurazioneAI())
    }
    val modelloTutor: StateFlow<String?> = _modelloTutor

    private val aiService = AiService()

    /** Chiede una risposta al tutor AI. */
    suspend fun chiediAlTutor(
        cronologia: List<Pair<String, String>>,
        livello: String,
        lezione: Int
    ): Result<String> = runCatching {
        aiService.chiediAlTutor(
            config = configurazioneAI(),
            cronologia = cronologia,
            livello = livello,
            lezione = lezione,
            contestoUtente = contestoPerPrompt()
        )
    }

    // ---- Roleplay ----

    private val _roleplayScenario = MutableStateFlow<TutorService.RoleplayScenario?>(null)
    val roleplayScenario: StateFlow<TutorService.RoleplayScenario?> = _roleplayScenario.asStateFlow()

    private val _roleplayAttivo = MutableStateFlow(false)
    val roleplayAttivo: StateFlow<Boolean> = _roleplayAttivo.asStateFlow()

    fun avviaRoleplay(scenario: TutorService.RoleplayScenario) {
        _roleplayScenario.value = scenario
        _roleplayAttivo.value = true
    }

    fun terminaRoleplay() {
        _roleplayAttivo.value = false
        _roleplayScenario.value = null
    }

    suspend fun chiediAlRoleplay(
        cronologia: List<Pair<String, String>>,
        livello: String,
        lezione: Int
    ): Result<String> {
        val scenario = _roleplayScenario.value
            ?: return Result.failure(IllegalStateException(t("Nessuno scenario selezionato")))
        return runCatching {
            aiService.chiediAlRoleplay(
                config = configurazioneAI(),
                scenario = scenario,
                cronologia = cronologia,
                livello = livello,
                lezione = lezione,
                contestoUtente = contestoPerPrompt()
            )
        }
    }

    // ---- Esercizi generati dall'AI (infiniti) ----

    private val _eserciziGenComprensione = MutableStateFlow<List<EsercizioGenEntity>>(emptyList())
    val eserciziGenComprensione: StateFlow<List<EsercizioGenEntity>> = _eserciziGenComprensione.asStateFlow()
    private val _eserciziGenProduzione = MutableStateFlow<List<EsercizioGenEntity>>(emptyList())
    val eserciziGenProduzione: StateFlow<List<EsercizioGenEntity>> = _eserciziGenProduzione.asStateFlow()
    private val _eserciziGenAscolto = MutableStateFlow<List<EsercizioGenEntity>>(emptyList())
    val eserciziGenAscolto: StateFlow<List<EsercizioGenEntity>> = _eserciziGenAscolto.asStateFlow()
    private val _eserciziGenGrammatica = MutableStateFlow<List<EsercizioGenEntity>>(emptyList())
    val eserciziGenGrammatica: StateFlow<List<EsercizioGenEntity>> = _eserciziGenGrammatica.asStateFlow()

    private fun statoGenerati(tipo: TipoEsercizio, stato: ProfiloStato): List<EsercizioGenEntity> =
        when (tipo) {
            TipoEsercizio.COMPRENSIONE -> stato.eserciziGeneratiComprensione
            TipoEsercizio.PRODUZIONE -> stato.eserciziGeneratiProduzione
            TipoEsercizio.ASCOLTO -> stato.eserciziGeneratiAscolto
            TipoEsercizio.GRAMMATICA -> stato.eserciziGeneratiGrammatica
        }

    private fun setGenFlow(tipo: TipoEsercizio, lista: List<EsercizioGenEntity>, feedback: Map<String, Boolean> = emptyMap()) {
        // Difesa in profondità: scarta anche gli esercizi ambigui/sbagliati già
        // salvati nei profili da versioni precedenti, così non ricompaiono.
        // Esclude anche quelli segnalati dall'utente come esercizio sbagliato.
        val visibili = lista.filter {
            feedback[it.id] != false &&
                ControlloGrammatica.problemi(it.domanda, it.opzioni, it.rispostaCorretta).isEmpty()
        }
        when (tipo) {
            TipoEsercizio.COMPRENSIONE -> _eserciziGenComprensione.value = visibili
            TipoEsercizio.PRODUZIONE -> _eserciziGenProduzione.value = visibili
            TipoEsercizio.ASCOLTO -> _eserciziGenAscolto.value = visibili
            TipoEsercizio.GRAMMATICA -> _eserciziGenGrammatica.value = visibili
        }
    }

    private fun copiaStatoConNuovi(tipo: TipoEsercizio, stato: ProfiloStato, nuovi: List<EsercizioGenEntity>): ProfiloStato {
        // Cap a 80: la lista serve solo come memoria "gia visto" per evitare ripetizioni,
        // non deve crescere all'infinito (gonfierebbe il DataStore).
        // Inoltre si deduplica per CONTENUTO: il modello può restituire la stessa
        // domanda più volte (id diversi), e senza questo la memoria si riempirebbe
        // di copie identiche finendo per proporre sempre gli stessi 4-5 esercizi.
        fun chiaveDi(e: EsercizioGenEntity): String = DeduplicaEsercizi.chiave(
            e.domanda,
            if (tipo == TipoEsercizio.ASCOLTO) e.fraseTedesca else null
        )
        fun cap(l: List<EsercizioGenEntity>) =
            DeduplicaEsercizi.unisciTenendoUltimi(l, nuovi, 80, ::chiaveDi)
        return when (tipo) {
            TipoEsercizio.COMPRENSIONE -> stato.copy(eserciziGeneratiComprensione = cap(stato.eserciziGeneratiComprensione))
            TipoEsercizio.PRODUZIONE -> stato.copy(eserciziGeneratiProduzione = cap(stato.eserciziGeneratiProduzione))
            TipoEsercizio.ASCOLTO -> stato.copy(eserciziGeneratiAscolto = cap(stato.eserciziGeneratiAscolto))
            TipoEsercizio.GRAMMATICA -> stato.copy(eserciziGeneratiGrammatica = cap(stato.eserciziGeneratiGrammatica))
        }
    }

    /** Carica gli esercizi generati salvati nel profilo attivo (onEnter). */
    fun caricaEserciziGenerati() {
        viewModelScope.launch {
            val p = profileManager.profiloAttivo() ?: return@launch
            val fb = p.stato.feedbackEsercizi
            setGenFlow(TipoEsercizio.COMPRENSIONE, p.stato.eserciziGeneratiComprensione, fb)
            setGenFlow(TipoEsercizio.PRODUZIONE, p.stato.eserciziGeneratiProduzione, fb)
            setGenFlow(TipoEsercizio.ASCOLTO, p.stato.eserciziGeneratiAscolto, fb)
            setGenFlow(TipoEsercizio.GRAMMATICA, p.stato.eserciziGeneratiGrammatica, fb)
        }
    }

    /**
     * Genera nuovi esercizi via AI e li salva nel profilo attivo.
     * Ritorna la lista di esercizi generati (validi).
     */
    suspend fun generaEsercizi(
        tipo: TipoEsercizio,
        quanti: Int = 5
    ): List<EsercizioGenerato> {
        val config = configurazioneAI()
        val livelloUtente = profiloAttivo.value?.stato?.progresso?.livelloCorrente ?: LivelloCEFR.A0
        val livello = livelloUtente.label
        val medico = profiloAttivo.value?.config?.mostraContestoMedico == true
        // evita duplicati: passa le domande già generate (forma leggibile per il
        // modello) E le chiavi normalizzate (filtro reale dopo la generazione)
        val profiloStato = profileManager.profiloAttivo()?.stato ?: ProfiloStato()
        val esistenti = statoGenerati(tipo, profiloStato)
        val feedback = profiloStato.feedbackEsercizi
        fun chiaveEntita(e: EsercizioGenEntity): String = DeduplicaEsercizi.chiave(
            e.domanda,
            if (tipo == TipoEsercizio.ASCOLTO) e.fraseTedesca else null
        )
        fun chiaveGenerata(e: EsercizioGenerato): String = DeduplicaEsercizi.chiave(
            e.domanda,
            if (tipo == TipoEsercizio.ASCOLTO) e.fraseTedesca else null
        )
        val evita = esistenti.map { e ->
            if (tipo == TipoEsercizio.ASCOLTO && !e.fraseTedesca.isNullOrBlank())
                t(e.domanda) + " [${e.fraseTedesca}]"
            else t(e.domanda)
        }
        val evitaChiavi = esistenti.map(::chiaveEntita)
        val evitaNegativi = esistenti.filter { feedback[it.id] == false }.map(::chiaveEntita)
        val risultato = aiService.generaEsercizi(
            config = config, tipo = tipo, livello = livello,
            quanti = quanti, contestoMedico = medico,
            contestoUtente = profiloAttivo.value?.config?.contestoUtente.orEmpty(),
            evita = evita
        )
        // converte in entità e persisti
        // SOGLIA DI LIVELLO: un esercizio piu' alto del profilo non viene mai
        // proposto (il modello a volte supera il livello richiesto). Si filtra qui,
        // in un solo punto, cosi' TUTTE le sezioni restano calibrate al livello.
        // DEDUPLICA: oltre al filtro nel generatore, si scarta qualunque contenuto
        // già visto (difesa in profondità: vale anche per batch vecchi in cache).
        val nelLivello = risultato.filter { LivelloCEFR.daTesto(it.livello).ordine <= livelloUtente.ordine }
        val filtrati = DeduplicaEsercizi.senzaGiaVisti(nelLivello, evitaChiavi + evitaNegativi, ::chiaveGenerata)
        // Se il modello ha riproposto SOLO domande già viste, meglio ripresentarle
        // (sempre deduplicate) che mostrare "nessun esercizio": lo studente può
        // comunque esercitarsi e la schermata non va in errore.
        val ammessi = if (filtrati.isNotEmpty()) filtrati
            else DeduplicaEsercizi.distinti(nelLivello, ::chiaveGenerata)
        val nuovi = ammessi.map { e ->
            EsercizioGenEntity(
                id = e.id, tipo = tipo.jsonTipo, domanda = e.domanda,
                opzioni = e.opzioni, rispostaCorretta = e.rispostaCorretta,
                spiegazione = e.spiegazione,
                livello = LivelloCEFR.daTesto(e.livello).codiceBreve(),
                fraseTedesca = e.fraseTedesca, traduzioneItaliana = e.traduzioneItaliana,
                testoLettura = e.testoLettura, glossario = e.glossario
            )
        }
        val profilo = profileManager.profiloAttivo()
        if (profilo != null) {
            val nuovoStato = copiaStatoConNuovi(tipo, profilo.stato, nuovi)
            profileManager.aggiornaStatoAttivo(nuovoStato)
            setGenFlow(tipo, statoGenerati(tipo, nuovoStato), nuovoStato.feedbackEsercizi)
        }
        return ammessi
    }

    // ---- Memoria esercizi fatti + pre-generazione passiva in background ----

    private val _generazioneInCorso = MutableStateFlow<Set<TipoEsercizio>>(emptySet())
    val generazioneInCorso: StateFlow<Set<TipoEsercizio>> = _generazioneInCorso.asStateFlow()

    private fun copiaStatoCon(tipo: TipoEsercizio, stato: ProfiloStato, lista: List<EsercizioGenEntity>): ProfiloStato =
        when (tipo) {
            TipoEsercizio.COMPRENSIONE -> stato.copy(eserciziGeneratiComprensione = lista)
            TipoEsercizio.PRODUZIONE -> stato.copy(eserciziGeneratiProduzione = lista)
            TipoEsercizio.ASCOLTO -> stato.copy(eserciziGeneratiAscolto = lista)
            TipoEsercizio.GRAMMATICA -> stato.copy(eserciziGeneratiGrammatica = lista)
        }

    /**
     * Marca un esercizio generato come completato: non verra piu riproposto
     * (resta fuori dalla lista finche non scade il cooldown / ci sono pochi nuovi).
     */
    fun segnaEsercizioCompletato(tipo: TipoEsercizio, id: String) {
        if (id.isBlank()) return
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val esistenti = statoGenerati(tipo, profilo.stato)
            if (esistenti.none { it.id == id }) return@launch
            val aggiornati = esistenti.map {
                if (it.id == id) it.copy(completato = true, dataCompletamento = System.currentTimeMillis()) else it
            }
            profileManager.aggiornaStatoAttivo(copiaStatoCon(tipo, profilo.stato, aggiornati))
            setGenFlow(tipo, aggiornati)
            verificaEPromuovi()
        }
    }

    /**
     * Registra il feedback umano sulla correttezza dell'esercizio.
     * corretto = true: l'esercizio è ben formulato.
     * corretto = false: l'esercizio è sbagliato/ambiguo e va escluso.
     */
    fun impostaFeedbackEsercizio(id: String, corretto: Boolean) {
        if (id.isBlank()) return
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val attuale = profilo.stato.feedbackEsercizi[id]
            val nuovoFeedback = if (attuale == corretto) {
                profilo.stato.feedbackEsercizi - id
            } else {
                profilo.stato.feedbackEsercizi + (id to corretto)
            }
            profileManager.aggiornaStatoAttivo(
                profilo.stato.copy(feedbackEsercizi = nuovoFeedback)
            )
            val p = profileManager.profiloAttivo() ?: profilo
            val fb = nuovoFeedback
            setGenFlow(TipoEsercizio.COMPRENSIONE, p.stato.eserciziGeneratiComprensione, fb)
            setGenFlow(TipoEsercizio.PRODUZIONE, p.stato.eserciziGeneratiProduzione, fb)
            setGenFlow(TipoEsercizio.ASCOLTO, p.stato.eserciziGeneratiAscolto, fb)
            setGenFlow(TipoEsercizio.GRAMMATICA, p.stato.eserciziGeneratiGrammatica, fb)
        }
    }

    /**
     * Pre-genera esercizi in background (passivo) se il buffer di NON completati
     * scende sotto la soglia. Da chiamare all'ingresso della schermata e dopo
     * aver completato un esercizio: cosi lo studente trova sempre quiz freschi
     * senza premere t("Genera altri").
     */
    fun preGeneraInBackground(tipo: TipoEsercizio, soglia: Int = 3, quanti: Int = 5) {
        if (tipo in _generazioneInCorso.value) return
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val nonCompletati = statoGenerati(tipo, profilo.stato).count { !it.completato }
            if (nonCompletati >= soglia) return@launch
            _generazioneInCorso.value = _generazioneInCorso.value + tipo
            try {
                generaEsercizi(tipo, quanti = quanti)
            } catch (e: Exception) {
                // silenzioso: riprovera al prossimo ingresso schermata
            } finally {
                _generazioneInCorso.value = _generazioneInCorso.value - tipo
            }
        }
    }

    // ---- Test di grammatica ----

    fun salvaTestGrammatica(punteggio: Float, errori: Int, totale: Int, domandeErrate: List<String> = emptyList()) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val nuovoTest = com.alessandro.openlingo.data.local.TestGrammatica(
                data = System.currentTimeMillis(),
                punteggio = punteggio,
                errori = errori,
                totale = totale
            )
            val nuoviErrori = (profilo.stato.progresso.erroriGrammatica + domandeErrate).distinct()
            val nuovoStato = profilo.stato.copy(
                progresso = profilo.stato.progresso.copy(
                    testGrammatica = (profilo.stato.progresso.testGrammatica + nuovoTest).limita(),
                    erroriGrammatica = nuoviErrori
                )
            )
            profileManager.aggiornaStatoAttivo(nuovoStato)
            verificaEPromuovi()
        }
    }

    /**
     * Salva il risultato di una unita' del percorso grammaticale.
     * Chiamato una sola volta alla fine della sessione, non a ogni risposta.
     */
    fun salvaPadronanzaGrammatica(unitaId: String, corrette: Int, totali: Int) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val precedente = profilo.stato.padronanzaGrammatica[unitaId]
            val nuova = GrammaticaSyllabus.valuta(
                unitaId = unitaId,
                corrette = corrette,
                totali = totali,
                precedente = precedente
            )
            profileManager.aggiornaStatoAttivo(
                profilo.stato.copy(
                    padronanzaGrammatica = profilo.stato.padronanzaGrammatica + (unitaId to nuova)
                ),
                // Operazione rara e importante: scrive subito, cosi' il percorso
                // resta aggiornato anche se l'app viene chiusa.
                immediato = true
            )
        }
    }

    // ---- Rotazione degli esercizi delle lezioni ----

    /**
     * Salva la sessione di esercizi in corso (o quella appena creata).
     * Se la sessione è cambiata il progresso della lezione riparte da zero:
     * l'indice salvato si riferiva alle domande precedenti.
     */
    fun aggiornaRotazione(unitaId: String, rotazione: RotazioneUnita) {
        val profilo = profileManager.profiloAttivo() ?: return
        val stato = profilo.stato
        val precedente = stato.rotazioniEsercizi[unitaId]
        if (precedente == rotazione) return
        val sessioneNuova = precedente?.sessione != rotazione.sessione
        viewModelScope.launch {
            profileManager.aggiornaStatoAttivo(
                stato.copy(
                    rotazioniEsercizi = stato.rotazioniEsercizi + (unitaId to rotazione),
                    progressiLezioni = if (sessioneNuova) {
                        stato.progressiLezioni + (unitaId to ProgressoLezione())
                    } else {
                        stato.progressiLezioni
                    }
                )
            )
        }
    }

    private val _generazioneUnitaInCorso = MutableStateFlow<Set<String>>(emptySet())
    val generazioneUnitaInCorso: StateFlow<Set<String>> = _generazioneUnitaInCorso.asStateFlow()

    /** Ultima richiesta AI per unità: evita di bruciare rate limit riaprendo la lezione. */
    private val ultimaGenerazioneUnita = mutableMapOf<String, Long>()

    /**
     * Genera esercizi NUOVI specifici di una unità (stessa regola, domande
     * diverse) e li aggiunge al banco persistito di quella unità.
     *
     * Best effort: se l'AI non è raggiungibile la lezione continua con gli
     * esercizi offline, senza errori visibili.
     */
    fun generaEserciziUnita(unitaId: String, quanti: Int = 8) {
        val unita = GrammaticaSyllabus.perId(unitaId) ?: return
        val profilo = profileManager.profiloAttivo() ?: return
        if (unitaId in _generazioneUnitaInCorso.value) return
        val adesso = System.currentTimeMillis()
        if (adesso - (ultimaGenerazioneUnita[unitaId] ?: 0L) < 90_000L) return
        ultimaGenerazioneUnita[unitaId] = adesso
        _generazioneUnitaInCorso.value = _generazioneUnitaInCorso.value + unitaId
        viewModelScope.launch {
            try {
                val esistenti = profilo.stato.eserciziUnitaAi[unitaId].orEmpty()
                val evita = unita.esercizi.map { it.domanda } + esistenti.map { it.domanda }
                // Le regole della unità entrano nel prompt: l'AI deve restare
                // dentro la teoria che lo studente ha appena letto.
                val tema = buildString {
                    append(unita.titolo)
                    append(" — ")
                    append(unita.obiettivo)
                    if (unita.teoria.regola.isNotEmpty()) {
                        append("\nRegole della unità: ")
                        append(unita.teoria.regola.take(5).joinToString(" "))
                    }
                }
                val generati = aiService.generaEsercizi(
                    config = configurazioneAI(),
                    tipo = TipoEsercizio.GRAMMATICA,
                    livello = unita.livello,
                    quanti = quanti,
                    contestoMedico = profilo.config.mostraContestoMedico,
                    contestoUtente = profilo.config.contestoUtente,
                    evita = evita,
                    tema = tema
                )
                if (generati.isEmpty()) return@launch
                val attuale = profileManager.profiloAttivo() ?: return@launch
                // Ripulisce anche gli esercizi AI già salvati: una versione
                // precedente può aver accettato forme sbagliate ("einen Buch").
                val feedback = attuale.stato.feedbackEsercizi
                val giaPresenti = attuale.stato.eserciziUnitaAi[unitaId].orEmpty()
                    .filter { feedback[it.id] != false }
                    .filter { ControlloGrammatica.problemi(it.domanda, it.opzioni, it.rispostaCorretta).isEmpty() }
                val evitati = attuale.stato.eserciziUnitaAi[unitaId].orEmpty()
                    .filter { feedback[it.id] == false }
                    .map { DeduplicaEsercizi.chiave(it.domanda) }
                    .toSet()
                val chiavi = (unita.esercizi.map { it.domanda } + giaPresenti.map { it.domanda })
                    .mapTo(HashSet()) { DeduplicaEsercizi.chiave(it) }
                chiavi.addAll(evitati)
                val nuovi = DeduplicaEsercizi.distinti(generati) { DeduplicaEsercizi.chiave(it.domanda) }
                    .filter { DeduplicaEsercizi.chiave(it.domanda) !in chiavi }
                    .filter { ControlloGrammatica.problemi(it.domanda, it.opzioni, it.rispostaCorretta).isEmpty() }
                    .map { e ->
                        EsercizioGenEntity(
                            id = e.id,
                            tipo = TipoEsercizio.GRAMMATICA.jsonTipo,
                            domanda = e.domanda,
                            opzioni = e.opzioni,
                            rispostaCorretta = e.rispostaCorretta,
                            spiegazione = e.spiegazione,
                            livello = LivelloCEFR.daTesto(e.livello).codiceBreve()
                        )
                    }
                if (nuovi.isEmpty()) return@launch
                val uniti = DeduplicaEsercizi.unisciTenendoUltimi(
                    esistenti = giaPresenti,
                    nuovi = nuovi,
                    max = 40,
                    chiave = { DeduplicaEsercizi.chiave(it.domanda) }
                )
                profileManager.aggiornaStatoAttivo(
                    attuale.stato.copy(
                        eserciziUnitaAi = attuale.stato.eserciziUnitaAi + (unitaId to uniti)
                    )
                )
            } catch (e: Exception) {
                // Offline o rate limit: si continua con il banco scritto a mano.
            } finally {
                _generazioneUnitaInCorso.value = _generazioneUnitaInCorso.value - unitaId
            }
        }
    }

    // ---- Test di comprensione ----

    fun salvaTestComprensione(punteggio: Float, errori: Int, totale: Int) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val nuovoTest = com.alessandro.openlingo.data.local.TestComprensione(
                data = System.currentTimeMillis(),
                punteggio = punteggio,
                errori = errori,
                totale = totale
            )
            val nuovoStato = profilo.stato.copy(
                progresso = profilo.stato.progresso.copy(
                    testComprensione = (profilo.stato.progresso.testComprensione + nuovoTest).limita()
                )
            )
            profileManager.aggiornaStatoAttivo(nuovoStato)
            verificaEPromuovi()
        }
    }

    // ---- Test di produzione ----

    fun salvaTestProduzione(punteggio: Float, errori: Int, totale: Int) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val nuovoTest = com.alessandro.openlingo.data.local.TestProduzione(
                data = System.currentTimeMillis(),
                punteggio = punteggio,
                errori = errori,
                totale = totale
            )
            val nuovoStato = profilo.stato.copy(
                progresso = profilo.stato.progresso.copy(
                    testProduzione = (profilo.stato.progresso.testProduzione + nuovoTest).limita()
                )
            )
            profileManager.aggiornaStatoAttivo(nuovoStato)
            verificaEPromuovi()
        }
    }

    // ---- Ripasso errori ----

    fun eserciziErrori(): List<com.alessandro.openlingo.data.EsercizioGrammatica> {
        val profilo = profileManager.profiloAttivo() ?: return emptyList()
        val errori = profilo.stato.progresso.erroriGrammatica
        return com.alessandro.openlingo.data.GrammaticaB1.esercizi.filter { it.domanda in errori }
    }

    // ==================== QUADERNO ERRORI (SRS) ====================

    /** Tutti gli errori registrati nel profilo attivo. */
    val errori: StateFlow<List<ErroreEntity>> = profileManager.repositoryFlow
        .map { r ->
            val id = r.profiloAttivoId
            id?.let { r.profili[it]?.stato?.errori }.orEmpty()
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Errori non ancora risolti e arrivati alla data di ripasso. */
    val erroriDaRipassare: StateFlow<List<ErroreEntity>> = errori
        .map { lista -> lista.filter { !it.risolto && ErroriSRS.daRipassare(it) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * Registra un errore reale (grammatica, traduzione, dettato...).
     * Se lo stesso errore esiste gia' non lo duplica: azzera la scadenza SRS,
     * cosi' torna subito nel ripasso.
     */
    fun registraErrore(
        tipo: String,
        domanda: String,
        rispostaCorretta: String,
        rispostaData: String = "",
        spiegazione: String = "",
        livello: String = "A1"
    ) {
        if (domanda.isBlank() || rispostaCorretta.isBlank()) return
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val adesso = System.currentTimeMillis()
            val nuovo = ErroriSRS.nuovo(
                tipo = tipo,
                domanda = domanda,
                rispostaCorretta = rispostaCorretta,
                rispostaData = rispostaData,
                spiegazione = spiegazione,
                livello = livello,
                now = adesso
            )
            val aggiornati = ErroriProduzione.aggiungiErrore(profilo.stato.errori, nuovo)
            profileManager.aggiornaStatoAttivo(profilo.stato.copy(errori = aggiornati))
        }
    }

    /** Risposta al ripasso di un errore: saputo = richiamo riuscito. */
    fun rispondiErrore(id: String, saputo: Boolean) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val aggiornati = profilo.stato.errori.map { errore ->
                if (errore.id == id) ErroriSRS.rispondi(errore, saputo) else errore
            }
            profileManager.aggiornaStatoAttivo(profilo.stato.copy(errori = aggiornati))
        }
    }

    fun eliminaErrore(id: String) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            profileManager.aggiornaStatoAttivo(
                profilo.stato.copy(errori = profilo.stato.errori.filterNot { it.id == id })
            )
        }
    }

    fun svuotaErroriRisolti() {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            profileManager.aggiornaStatoAttivo(
                profilo.stato.copy(errori = profilo.stato.errori.filterNot { it.risolto })
            )
        }
    }

    // ==================== PLACEMENT TEST ====================

    val placementFatto: StateFlow<Boolean> = profileManager.repositoryFlow
        .map { r ->
            val id = r.profiloAttivoId
            id?.let { r.profili[it]?.stato?.placementFatto } ?: false
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Imposta il livello emerso dal test di ingresso (o scelto a mano). */
    fun impostaLivello(livello: LivelloCEFR) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            profileManager.aggiornaStatoAttivo(
                profilo.stato.copy(
                    progresso = profilo.stato.progresso.copy(livelloCorrente = livello),
                    placementFatto = true
                ),
                immediato = true
            )
            _messaggio.value = t("Livello impostato: ") + " ${livello.label}"
        }
    }

    /** Salta il test di ingresso: il livello resta quello attuale. */
    fun saltaPlacement() {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            profileManager.aggiornaStatoAttivo(profilo.stato.copy(placementFatto = true))
        }
    }

    // ==================== PUNTEGGI LEZIONI ====================

    /** Miglior punteggio (0-100) della lezione: serve al gate morbido. */
    fun registraPunteggioLezione(lezione: Int, punteggio: Int) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val precedente = profilo.stato.progresso.punteggiLezioni[lezione] ?: -1
            val migliore = maxOf(precedente, punteggio.coerceIn(0, 100))
            profileManager.aggiornaStatoAttivo(
                profilo.stato.copy(
                    progresso = profilo.stato.progresso.copy(
                        punteggiLezioni = profilo.stato.progresso.punteggiLezioni + (lezione to migliore)
                    )
                )
            )
        }
    }

    /** Aggiunge alla Wortliste personale una parola curata (B1). */
    fun aggiungiParolaWortliste(tedesco: String, italiano: String, esempio: String, livello: String = "B1") {
        val articolo = listOf("der ", "die ", "das ").firstOrNull { tedesco.startsWith(it) }
        val parola = articolo?.let { tedesco.removePrefix(it) } ?: tedesco
        aggiungiParolaCustom(
            german = parola,
            italian = italiano,
            example = esempio,
            article = articolo?.trim(),
            pronunciation = null,
            lesson = 0,
            tags = "Wortliste"
        )
    }

    // ==================== LESSICO PER LIVELLO ====================

    private val _sessioneLessico = MutableStateFlow(StatoSessioneLessico())
    val sessioneLessico: StateFlow<StatoSessioneLessico> = _sessioneLessico.asStateFlow()

    /**
     * Stato della sezione Lessico, un blocco per livello: quante parole curate
     * esistono, quante sono già nel profilo e quante sono in scadenza di ripasso.
     */
    val statoLessico: StateFlow<List<StatoLessicoLivello>> = combine(
        repo.observeWords(),
        repo.reviewsFlow
    ) { parole, reviews ->
        val now = System.currentTimeMillis()
        val chiaviProfilo = parole
            .filterNot { it.archived }
            .mapTo(HashSet()) { LessicoLivelli.chiaveParola(it.german, it.article) }
        LessicoLivelli.LIVELLI.map { livello ->
            val curate = LessicoLivelli.perLivello(livello)
            val nelProfilo = curate.count { LessicoLivelli.chiaveParola(it.tedesco) in chiaviProfilo }
            val daRipassare = parole.count { w ->
                !w.archived && w.level.equals(livello, ignoreCase = true) &&
                    (reviews[w.id]?.dueAt ?: Long.MAX_VALUE) <= now
            }
            StatoLessicoLivello(
                livello = livello,
                curate = curate.size,
                nelProfilo = nelProfilo,
                daRipassare = daRipassare,
                temi = LessicoLivelli.temi(livello)
            )
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Porta nel lessico (e nel ripasso) tutte le parole curate del livello. */
    fun aggiungiLessico(livello: String) {
        viewModelScope.launch {
            _caricamento.value = true
            val aggiunte = runCatching {
                repo.aggiungiParoleCurate(LessicoLivelli.perLivello(livello))
            }.getOrElse {
                _messaggio.value = t("Errore: ") + " ${it.message}"
                0
            }
            _caricamento.value = false
            _messaggio.value = if (aggiunte > 0) {
                t("Aggiunte $aggiunte parole $livello al ripasso")
            } else {
                t("Le parole $livello sono già nel tuo lessico")
            }
        }
    }

    /**
     * Avvia una sessione di esercizi sul lessico del livello. Se il profilo ha
     * meno di 4 parole di quel livello, le importa prima: chi apre A2 non deve
     * trovare "nessun esercizio disponibile".
     */
    fun avviaEserciziLessico(livello: String, quante: Int = 12) {
        viewModelScope.launch {
            _caricamento.value = true
            var profilo = profileManager.profiloAttivo()
            if (paroleDelLivello(profilo, livello).size < 4) {
                repo.aggiungiParoleCurate(LessicoLivelli.perLivello(livello))
                profilo = profileManager.profiloAttivo()
            }
            val delLivello = paroleDelLivello(profilo, livello)
            val pool = profilo?.stato?.parole.orEmpty().filterNot { it.archived }
            val esercizi = EserciziLessico.costruisci(delLivello, quante, pool)
            _caricamento.value = false
            if (esercizi.isEmpty()) {
                _messaggio.value = t("Nessuna parola $livello disponibile")
                return@launch
            }
            _sessioneLessico.value = StatoSessioneLessico(
                livello = livello,
                esercizi = esercizi
            )
        }
    }

    private fun paroleDelLivello(profilo: ProfiloUtente?, livello: String): List<WordEntity> =
        profilo?.stato?.parole.orEmpty()
            .filter { !it.archived && it.level.equals(livello, ignoreCase = true) }

    /**
     * Risposta a un esercizio: vale sia per la scelta multipla sia per il testo
     * scritto. L'esito è registrato nella STESSA coda SRS del ripasso, quindi
     * anche un esercizio di lessico conta come ripasso e sposta la scadenza.
     */
    fun rispondiLessico(risposta: String) {
        val stato = _sessioneLessico.value
        val esercizio = stato.corrente ?: return
        if (stato.mostrata) return
        val corretta = if (esercizio.aScelta) {
            risposta.trim().equals(esercizio.corretta.trim(), ignoreCase = true)
        } else {
            EserciziLessico.rispostaScrittaCorretta(esercizio, risposta)
        }
        _sessioneLessico.value = stato.copy(
            mostrata = true,
            corretta = corretta,
            rispostaData = risposta,
            giuste = stato.giuste + if (corretta) 1 else 0,
            sbagliate = if (corretta) {
                stato.sbagliate
            } else {
                stato.sbagliate + EserciziLessico.tedescoConArticolo(esercizio.parola)
            }
        )
        viewModelScope.launch { repo.registraVerifica(esercizio.parola.id, corretta) }
    }

    /** Passa all'esercizio successivo (solo dopo aver risposto). */
    fun avantiLessico() {
        val stato = _sessioneLessico.value
        if (!stato.mostrata) return
        _sessioneLessico.value = stato.copy(
            indice = stato.indice + 1,
            mostrata = false,
            corretta = false,
            rispostaData = ""
        )
    }

    /** Nuovo giro di esercizi sullo stesso livello. */
    fun ripetiLessico() = avviaEserciziLessico(_sessioneLessico.value.livello)

    /** Chiude la sessione (torna all'elenco). */
    fun chiudiLessico() {
        _sessioneLessico.value = StatoSessioneLessico()
    }

    /** Avvia una sessione strutturata. */
    fun avviaSessione(tipo: String) {
        when (tipo) {
            "SESSIONE" -> {
                _messaggio.value = t("Sessione avviata: inizia dal ripasso")
                nuovaSessione()
            }
            "TEST" -> _messaggio.value = t("Test: vai in Altro > Test")
            "ROLEPLAY" -> _messaggio.value = t("Roleplay: scrivi il dialogo nel tutor")
            "RIPASSO" -> {
                _messaggio.value = t("Ripasso errori")
                ripassaErrori()
            }
            else -> _messaggio.value = "Sessione: $tipo"
        }
    }

    // ---- Feedback / Correzione risposte ----

    private val _risposte = MutableStateFlow<List<FeedbackEntry>>(emptyList())
    val risposte: StateFlow<List<FeedbackEntry>> = _risposte

    private val _correzioneInCorso = MutableStateFlow(false)
    val correzioneInCorso: StateFlow<Boolean> = _correzioneInCorso

    /** Invia una risposta in tedesco e riceve la correzione dal tutor AI. */
    fun inviaRisposta(testo: String) {
        viewModelScope.launch {
            _correzioneInCorso.value = true
            try {
                val profilo = profileManager.profiloAttivo() ?: return@launch
                val livello = profilo.stato.progresso.livelloCorrente.codiceBreve()
                val lezione = lezioneCorrente.value
                // Valutazione STRUTTURATA (criteri ufficiali Goethe), non solo testo.
                val rispostaGrezza = aiService.valutaProduzione(
                    config = configurazioneAI(),
                    testoStudente = testo,
                    livello = livello,
                    lezione = lezione,
                    contestoUtente = profilo.config.contestoUtente
                )
                val valutazione = ParserValutazione.parse(rispostaGrezza)
                val numParole = CalcoloProduzione.contaParole(testo)
                val adesso = System.currentTimeMillis()
                val v = CalcoloProduzione.costruisci(
                    numErrori = valutazione.numErrori,
                    numParole = numParole,
                    livello = livello,
                    erfuellungTutor = valutazione.erfuellung,
                    kohaerenzTutor = valutazione.kohaerenz,
                    wortschatzTutor = valutazione.wortschatz,
                    correzione = valutazione.correzione,
                    now = adesso
                )
                // Testo leggibile degli errori + commento, per la schermata
                val erroriLetti = ParserValutazione.elencaErrori(rispostaGrezza)
                val correzione = buildString {
                    if (erroriLetti.isNotEmpty()) {
                        append("**Errori trovati (${erroriLetti.size})**\n\n")
                        append(erroriLetti.joinToString("\n\n"))
                    } else {
                        append("**" + t("Nessun errore trovato. Ottimo lavoro!") + "**\n")
                    }
                    if (valutazione.correzione.isNotBlank()) {
                        append("\n\n").append(valutazione.correzione)
                    }
                }
                // Salva la valutazione e gli errori strutturati nello stesso stato:
                // ogni errore di produzione torna nel Quaderno errori dopo 1 giorno.
                val statoCorrente = profileManager.statoAttivo()
                var erroriAggiornati = statoCorrente.errori
                ParserValutazione.errori(rispostaGrezza).forEach { err ->
                    if (err.estratto.isNotBlank() && err.correzione.isNotBlank()) {
                        val nuovo = ErroriSRS.nuovo(
                            tipo = "produzione",
                            domanda = err.estratto,
                            rispostaCorretta = err.correzione,
                            rispostaData = err.estratto,
                            spiegazione = err.spiegazione,
                            livello = livello,
                            now = adesso
                        )
                        erroriAggiornati = ErroriProduzione.aggiungiErrore(
                            erroriAggiornati, nuovo, now = adesso
                        )
                    }
                }
                profileManager.aggiornaStatoAttivo(
                    statoCorrente.copy(
                        errori = erroriAggiornati,
                        progresso = statoCorrente.progresso.copy(
                            valutazioniProduzione = (statoCorrente.progresso.valutazioniProduzione + v).limita()
                        )
                    )
                )
                val entry = FeedbackEntry(
                    id = "fb_${System.currentTimeMillis()}",
                    testo = testo,
                    timestamp = System.currentTimeMillis(),
                    corretto = true,
                    correzione = correzione
                )
                // Cap: la cronologia delle correzioni cresce altrimenti all'infinito.
                _risposte.value = (listOf(entry) + _risposte.value).takeLast(LIMITE_RISPOSTE)
                val aggiornato = profileManager.statoAttivo()
                profileManager.aggiornaStatoAttivo(
                    aggiornato.copy(risposte = listOf(entry) + aggiornato.risposte)
                )
            } catch (e: Exception) {
                _messaggio.value = t("Errore durante la correzione: ") + " ${e.message}"
            } finally {
                _correzioneInCorso.value = false
            }
        }
    }

    /** Salva le conversazioni (tutor/speaking/roleplay) nel profilo. */
    fun saveConversazioni(profiloId: String, tipo: String, conversazioni: List<ConversazioneEntry>) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            if (profilo.id != profiloId) return@launch
            // Per il roleplay si sostituisce solo lo scenario corrente, così
            // le conversazioni degli altri scenari restano ripristinabili.
            val scenarioCorrente = conversazioni.firstOrNull()?.scenario
            val nuovoStato = profilo.stato.copy(
                conversazioni = profilo.stato.conversazioni
                    .filter { c -> c.tipo != tipo || (tipo == "roleplay" && c.scenario != scenarioCorrente) } + conversazioni
            )
            profileManager.aggiornaStatoAttivo(nuovoStato)
        }
    }

    fun ripassaErrori() {
        val errori = eserciziErrori()
        if (errori.isNotEmpty()) {
            _messaggio.value = t("Ripasso di ") + " ${errori.size} " + t(" errori")
        }
    }

    // ---- Test B1 ----

    fun salvaTestB1(
        punteggioLesen: Float,
        punteggioHoeren: Float,
        punteggioSchreiben: Float,
        punteggioSprechen: Float
    ) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            // Goethe B1 e' MODULARE: ogni modulo e' superato con >= 60% (Bestehensgrenze
            // ufficiale). Il "complessivo" NON e' una media che salva un modulo debole:
            // e' il minimo tra i moduli, cosi' riflette il criterio reale "tutti >= 60".
            val moduli = listOf(punteggioLesen, punteggioHoeren, punteggioSchreiben, punteggioSprechen)
            val nuovoTest = com.alessandro.openlingo.data.TestB1(
                id = "test_${System.currentTimeMillis()}",
                data = System.currentTimeMillis(),
                punteggioLesen = punteggioLesen,
                punteggioHoeren = punteggioHoeren,
                punteggioSchreiben = punteggioSchreiben,
                punteggioSprechen = punteggioSprechen,
                punteggioComplessivo = moduli.min()  // criterio "maglia piu' debole" (ufficiale)
            )
            val nuovoStato = profilo.stato.copy(
                progresso = profilo.stato.progresso.copy(
                    testB1 = (profilo.stato.progresso.testB1 + nuovoTest).limita()
                )
            )
            profileManager.aggiornaStatoAttivo(nuovoStato)
        }
    }

    // ---- Test adattivi ----
    fun salvaTestAdattivo(punteggio: Float, errori: Int, totale: Int, livello: String) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val nuovoTest = com.alessandro.openlingo.data.local.TestAdattivo(
                data = System.currentTimeMillis(),
                punteggio = punteggio,
                errori = errori,
                totale = totale,
                livello = livello
            )
            // Calcola il nuovo livello adattivo in base alle prestazioni
            val nuovoLivello = AdaptiveTestEngine.calcolaLivelloAdattivo(
                progresso = profilo.stato.progresso,
                domandeTotali = totale,
                errori = errori
            )
            val nuovoStato = profilo.stato.copy(
                progresso = profilo.stato.progresso.copy(
                    testAdattivi = (profilo.stato.progresso.testAdattivi + nuovoTest).limita(),
                    livelloCorrente = nuovoLivello
                )
            )
            profileManager.aggiornaStatoAttivo(nuovoStato)
        }
    }

    // ---- Test di ascolto ----
    fun salvaTestAscolto(punteggio: Float, errori: Int, totale: Int, livello: String) {
        viewModelScope.launch {
            val profilo = profileManager.profiloAttivo() ?: return@launch
            val nuovoTest = com.alessandro.openlingo.data.local.TestAscolto(
                data = System.currentTimeMillis(),
                punteggio = punteggio,
                errori = errori,
                totale = totale,
                livello = livello
            )
            val nuovoStato = profilo.stato.copy(
                progresso = profilo.stato.progresso.copy(
                    testAscolto = (profilo.stato.progresso.testAscolto + nuovoTest).limita()
                )
            )
            profileManager.aggiornaStatoAttivo(nuovoStato)
        }
    }

    companion object {
        const val GIORNI_PER_LEZIONE = 2

        // I tetti alle liste storiche vivono in data/Storico.kt (testabili).
        /** Cronologia delle correzioni del tutor tenuta in memoria (piu' il backup). */
        private const val LIMITE_RISPOSTE = 60
        private const val MS_PER_GIORNO = 24L * 60 * 60 * 1000
        fun formattaData(ts: Long): String {
            if (ts == 0L) return "mai"
            return SimpleDateFormat("d/M HH:mm", Locale.ITALIAN).format(Date(ts))
        }
    }
}

/** Stato della generazione dinamica di una lezione. */
sealed interface StatoLezione {
    data object Idle : StatoLezione
    data object InCorso : StatoLezione
    data class Fatto(val paroleAggiunte: Int) : StatoLezione
    data class Errore(val messaggio: String) : StatoLezione
}
