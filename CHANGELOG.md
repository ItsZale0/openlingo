# Changelog

All notable changes to OpenLingo are documented here. Release tags: https://github.com/ItsZale0/openlingo/tags

## v1.51.52 — 2027-01-02

### Opzioni mescolate nelle domande a scelta multipla
- Nuovo helper `OpzioniQuiz.mescola`: permutazione deterministica delle opzioni in base all'identità della domanda, con ricalcolo dell'indice della risposta corretta; applicato solo in fase di presentazione, senza alterare i dati salvati.
- Mescolatura e punteggio coerenti in AscoltoScreen, ComprensioneScreen, GrammaticaScreen, ProduzioneScreen, StudioVeloceScreen, UnitaGrammaticaScreen, DidatticaScreen, PlacementTestCard, DialoghiScreen, EserciziLessicoScreen e VerificaScreen; registrazione errori in GrammaticaScreen sempre per testo originale.
- Aggiunti test unitari su permutazione, remap della risposta corretta, determinismo, casi limite e distribuzione della posizione corretta.

## v1.51.51 — 2027-01-01

### Rifiniture schermate di esercizio
- Rimossi gli import duplicati di `collectAsStateWithLifecycle` in DialoghiScreen e GrammaticaScreen.
- Completo il ripristino dello stato su "Riprova" (`LaunchedEffect(tentativo)`) in GrammaticaScreen (risposta selezionata, risultato, punteggio, completamento e lista errori) e ComprensioneScreen (risposta selezionata, risultato, punteggio e completamento).
- Rese canonicamente disabilitate le opzioni dopo la risposta in GenderTrainerScreen (`enabled = scelta == null`), preservando i colori di esito tramite `disabledContainerColor`/`disabledContentColor`.
- Mostrati punteggio e pulsante "Riprova le domande" in DialoghiScreen solo dopo che tutte le domande hanno ricevuto una risposta.

## v1.51.50 — 2027-01-01

### Correzione riepilogo in ProduzioneScreen
- Risolto il bug per cui il riepilogo finale ("Punteggio", percentuale, "Errori" e pulsante "Fatto") veniva mostrato sotto alla domanda durante le domande attive: le fasi (caricamento, stato vuoto, domanda, riepilogo) sono ora mutuamente esclusive, con il riepilogo e il salvataggio del test solo dopo il completamento.
- Audit di tutte le schermate di esercizio su punteggio, prima risposta, evidenziazione delle opzioni, ripristino di stato e salvataggio; rimossi stati locali morti e import inutilizzati in ProduzioneScreen, con reset del punteggio su "Riprova" e coerenza del punteggio quando si elimina una domanda già risposta correttamente.
- Aggiunto test unitario sulle fasi di ProduzioneScreen a presidio della regressione.

## v1.51.49 — 2027-01-01

### Sopravvivenza dello stato UI
- Convertiti da `remember` a `rememberSaveable` i soli stati UI trivialmente salvabili (String, Int, Boolean, enum): ricerche e filtri in Lessico, Wortliste e NuoveParole; sezioni/tab in Pronuncia, Sudtirol e Produzione Attiva; menu espandibili in GlassUi, Impostazioni, Studio Veloce, Roleplay e TutorChat; visibilità della traduzione per battuta in Dialoghi.
- Aggiunto test Compose con `StateRestorationTester` che verifica il ripristino di `GlassDropdown` dopo il salvataggio dello stato; logica di apprendimento, chiamate al ViewModel e testi esistenti invariati; 753 test verdi, 0 warning.

## v1.51.48 — 2027-01-01

### Test UI Compose su JVM
- Aggiunta l'infrastruttura di test Compose su JVM con Robolectric (`ui-test-junit4`, `ui-test-manifest`, `androidx.test.ext:junit`) senza modifiche al codice di produzione.
- Nuova suite `EsercizioUiTest` sui componenti condivisi degli esercizi: callback di click e disabilitazione di `OpzioneRisposta`, assenza di azione click senza callback, separazione tra ascolto e selezione, altezza minima 48dp, lettera e stati Corretta/Errata, intestazione con avanzamento, card domanda e pannello di esito con riduzione del movimento; 752 test verdi, 0 warning.

## v1.51.47 — 2027-01-01

### Rifinitura finale
- Nuovo helper `tConLingua` per adattare il nome della lingua target nei testi UI lunghi già tradotti in inglese, senza alterare le traduzioni curate né i testi italiani; applicato a messaggi vocali, saluti del tutor, descrizioni e titoli di Didattica, Podcast, Traduttore, VoiceChat, TutorChat, TutorBubble e Sudtirol.
- Audit dei colori hardcoded nelle schermate: nessun colore fisso residuo fuori dal tema; target tattile della riproduzione audio in Voice Chat portato a 48dp e uniformata l'indentazione dei contenitori in Impostazioni.
- Aggiunto test unitario per `tConLingua` (italiano, inglese e lingua target personalizzata); 742 test verdi, 0 warning.

## v1.51.46 — 2027-01-01

### Uniformità UI, stabilità e lingua
- Completata l'uniformazione degli esercizi sui componenti condivisi (`OpzioneRisposta`, `IntestazioneEsercizio`, `CardDomandaEsercizio`, `PannelloEsito`) in Placement Test, Produzione e Dialoghi, preservando stati, callback e testi.
- Risolti rischi di layout/crash da `fillMaxSize()` dentro lo scroll verticale di `ScreenScaffold` (Comprensione, Grammatica, Progresso, Ascolto); padding responsive e target tattili da 48dp allineati, clearance inferiore aggiunta alle Impostazioni.
- Testi brevi dell'interfaccia derivati da `LingueTarget.PREDEFINITA.nomeItaliano`, con fallback inglese «tedesco»→«German» e traduzioni esistenti invariate.

## v1.51.45 — 2027-01-01

### Accessibilità e uniformità UI
- UI esercizi unificata: componenti condivisi `OpzioneRisposta`, `IntestazioneEsercizio`, `CardDomandaEsercizio` e `PannelloEsito` adottati su tutte le schermate di esercizio, con colori e feedback coerenti.
- Accessibilità: la transizione di Modalità Immersione rispetta «Riduci animazioni», area tocco dell'avatar portata a 48dp, chevron espandibili resi decorativi per TalkBack.
- Pulizia codice: rimossa la classe morta `Gamification`, sostituita l'icona deprecata `OpenInNew` nella versione desktop.

## v1.51.44 — 2026-12-31

### Accessibilità
- Accessibilità: nuova preferenza Riduci animazioni nelle impostazioni (in aggiunta all'impostazione di sistema) che azzera transizioni di navigazione e animazioni di feedback; target tattili portati ad almeno 48dp per le icone di navigazione e chiusura; etichette per TalkBack sulle risposte selezionabili.

## v1.51.43 — 2026-12-31

### Pulizia SDT
- Pulizia SDT: i traguardi e i messaggi dei Progressi e della home parlano di giorni di pratica totali invece di serie consecutive; il KPI Giorni attivi mostra il totale. Dati di serie conservati, nessuna pressione.

## v1.51.42 — 2026-12-31

### Fase 4 e Fase 5
- **Scelta del tema di studio**: nelle impostazioni lo studente sceglie tra tema libero e sei temi (vita quotidiana, lavoro, viaggi, cultura, tecnologia, salute e benessere); `TemiStudio` passa il tema ai prompt AI per adattare esempi, esercizi e conversazioni senza imporre contenuti.
- **Sezione «Tempo utile» nei Progressi**: `TempoUtile` stima localmente i minuti di recupero, ascolto e produzione da eventi reali (non tempo di schermo), insieme ai descrittori «so fare» raggiunti.

## v1.51.41 — 2026-12-31

### Fase 4
- **Descrittori CEFR «so fare» nei compiti orali**: 3 descrittori can-do per ciascuno dei 9 compiti A1/A2/B1, con autovalutazione («Sì» / «Non ancora») persistita nel profilo senza sanzioni.
- **Cablaggio LingueTarget completato**: tutti i call site di produzione usano `LingueTarget.PREDEFINITA.locale` al posto di `Locale.GERMAN`.
- **Pulizia warning**: rimossi i warning di compilazione pre-esistenti (Json ridondante, `URL(String)`, costante di trim memory deprecata, `Modifier.menuAnchor()`).

## v1.51.40 — 2026-12-31

### Fase 5
- **Export locale dei dati di calibrazione anonimi**: `MetricheCalibrazione` produce un riepilogo JSON aggregato (unità calibrate, risposte valutate, accuratezza media, banda 80-90%, distribuzione dei livelli) esportabile da Progressi tramite condivisione; nessun nome, nessuna telemetria di rete.
- **Base multi-lingua**: `LingueTarget` e `ProfiloConfig.linguaTarget` sono il punto unico per lingua e locale target letti da TTS/ASR/prompt; le banche di contenuti restano dedicate al tedesco.
- **Documentazione**: CHANGELOG riallineato alle release v1.51.38/v1.51.39, roadmap Fase 5 aggiornata e commento stantio in `CalcoloCompetenze` corretto.

## v1.51.39 — 2026-12-31

### App
- Interleaving delle micro-storie (narrow reading) con rotazione persistita per livello nel profilo.
- Persistenza di shadowing, statistiche HVPT, roleplay, voice chat e autovalutazioni orali.

## v1.51.38 — 2026-12-31

### App
- Verifica pronuncia con voce nel passo shadowing: confronto formativo tra frase modello e trascrizione ASR.
- Ritenzione a 30 giorni calcolata dai log di verifica e mostrata in Progressi, con dati locali e nessuna telemetria.

## v1.51.18 — 2026-11-11

### Exercises
- Added per-exercise human feedback controls (✓/✗) to mark whether an exercise is correct or wrong as exercise logic.
- Feedback is persisted per profile, excluded from future sessions/display when marked wrong, and merged safely in backups (a "wrong" report is not overwritten).
- Generation and unit-AI exercise pools avoid reusing exercises/content marked wrong by the user.

## v1.51.17 — 2026-11-11

### AI exercises
- Fixed ambiguous AI-generated exercises: the reviewer now evaluates every option and the app keeps an exercise only when exactly one option is correct and matches the declared key.
- Added a deterministic check for weak-noun number ambiguity (e.g. `Patienten` can be accusative singular *and* plural, so `euren Patienten` and `eure Patienten` are both correct).
- Hardened the generation prompt: N-Deklination warning and possessive coherence with the subject (e.g. `Wir ...` → `unsere`).
- Already-saved ambiguous exercises are filtered out at display time.

## v1.51.16 — 2026-11-11

### Backup
- Added **Import from file** in Backup settings to restore/load a previously exported backup JSON (full export or backup format), with merge/replace confirmation flow.

## v1.51.15 — 2026-11-11

### Security
- Updated `SECURITY.md` and `SECURITY-AUDIT.md` with the latest maintenance review (SAST-oriented review of recent changes; DAST not executed) for v1.51.15.
- Documented current security posture, scope, and recommendations; retained status of previously remediated findings.

### Build / Release
- Fixed release verification/CI parsing by ensuring `version.properties` and `updates/version.json` are UTF-8 without BOM and version values are consistent.

## v1.51.14 — 2026-11-11

### Documentation
- Translated `CONTRIBUTING.md` fully to English.

## v1.51.13 — 2026-11-11

### Documentation
- Translated repository documentation and GitHub issue templates to English (`docs/*`, `SECURITY.md`, `SECURITY-AUDIT.md`, `CODE_OF_CONDUCT.md`, `.github/ISSUE_TEMPLATE/*`).
- Updated release/version metadata.

## v1.51.12 — 2026-11-11

### Branding / UI
- Updated About/branding strings to **OpenLingo** (desktop About/footer and related labels).
- Refined English localization text (e.g. German/translation comparison label).

## v1.51.11 — 2026-11-11

### Localization / i18n
- Improved English localization coverage with runtime-safe `t()`/`Traduttore` mappings and rendering fixes (including pronunciation content/labels/meanings/rules, dialogs/listening/written production/status strings, and desktop runtime strings).
- Preserved intentional German learning content in EN mode.

### Branding / Documentation
- Refreshed README, CONTRIBUTING, and app/desktop copy to reflect OpenLingo’s objective: a free, open-source, offline-first language learning app with a Duolingo-like feel, grounded in real didactics and tested methods.

### App
- Theme and language/localization workflow improvements included in the release state.

## v1.51.10
- Use all available vocabulary words for the selected level in the article (der/die/das) trainer.

## v1.51.9
- Added article gender trainer and i18n/content updates.

> For full commit history, see: https://github.com/ItsZale0/openlingo/commits/master
