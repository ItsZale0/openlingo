# OpenLingo — Roadmap basata sulla ricerca

Questo documento collega le scelte didattiche di OpenLingo alla ricerca sulla
didattica delle lingue e sull'apprendimento della memoria. Ogni fase indica che
cosa viene costruito, perché e come si verifica. I numeri citati sono effetti
riportati nella letteratura, non promesse di risultato per il singolo utente.

## Principi

| Principio | Evidenza | Traduzione in OpenLingo |
| --- | --- | --- |
| Retrieval practice + ripetizione dilazionata | Cepeda et al. 2006, 2009: il richiamo distribuito batte il massing anche a distanza di mesi | Verifica obiettiva prima del self-report, ripassi SRS per lessico ed errori |
| Testing effect | Roediger & Karpicke 2006; Pastötter & Bäuml 2014: il test consolida e facilita il nuovo apprendimento | Quiz a scelta multipla, recupero a memoria prima di rivelare la traduzione |
| Feedback correttivo | Li 2010: il feedback correttivo migliora l'acquisizione, soprattutto se immediato ed esplicativo | Correzione subito dopo la risposta con spiegazione e risposta corretta |
| HVPT e pronuncia | Uchihara et al. 2025: g=0.92 pre-post, 0.67 vs controllo; Lee, Jang & Plonsky 2014: d=0.80-0.89 | Ascolto a velocità variabile, shadowing con TTS, confronto con modello nativo |
| Copertura lessicale | Laufer & Ravenhorst-Kalovski 2010: 95% minimo per capire, 98% ottimale per leggere senza sforzo | Immersioni i+1: scelta dell'episodio in base alle parole davvero note |
| Apprendimento incidentale | Webb, Uchihara & Yanagisawa 2023: circa 9-18% di parole nuove da lettura | Storie brevi ripetute + raccolta di parole in contesto, non liste isolate |
| Glossario minimo | Ramezanali et al. 2020: una sola modalità di glossa più efficace di più modalità contemporanee | Una glossa per parola chiave, mai doppia traduzione e nota insieme |
| Output e interazione | Swain (output); Mackey 1999; Lyster & Izquierdo 2009 (prompt vs recast) | Produzione guidata, riformulazione e prompt prima della correzione diretta |
| Ripetizione di task interleaved | Zhang et al. 2023: ripetere compiti diversificati nel tempo consolida più del blocco unico | Sessioni miste, rotazione degli esercizi, ripasso degli sbagli a fine tentativo |
| Regola dell'85% | Wilson, Shenhav & Straccia 2019 (Nature Communications: 15.87% di errore); Al-Fawakhiri et al. 2023 (abilità motorie) | Calibrazione del livello degli esercizi sull'85% di accuratezza, non sul 100% |
| Formazione dell'abitudine | Lally et al. 2010: 18-254 giorni (mediana 66) per automatizzare una routine | Piano giornaliero piccolo e sostenibile, nessuna punizione per le interruzioni |
| Pressione della gamification | Wang 2026: 40% percepisce pressione da streak, 45% dalle classifiche; i cuori hanno utilità percepita minima | Niente cuori, classifiche o streak punitivi |
| Motivazione autonoma | Wang et al. 2024 (Self-Determination Theory): autonomia, competenza, relazione | Scelta del percorso, feedback di competenza, tono di supporto |
| Risultati reali delle app | Jiang et al. 2021 (225 learner: Intermediate Low reading / Novice High listening dopo corsi per principianti); Jiang et al. 2024 (fino a A2 → Intermediate High reading/listening STAMP 4S); Kim, Payant & Skalicky 2026 (solo Duolingo ≈ aula in 16 settimane) | Obiettivi misurabili in descrittori CEFR, non in XP |
| Chatbot AI per il parlato | Wiboolyasarin et al. 2025; Du & Daniel 2024: pratica conversazionale più frequente e meno ansiosa | Speaking task-based con tutor AI e correzione mirata |

## Fasi

### Fase 0 — Base spedita (v1.51.31 / v1.51.32)
- Percorso grammaticale con teoria, esercizi, dettato e padronanza.
- Lessico con verifiche oggettive, SRS, quaderno degli errori, Wortliste Goethe.
- Modalità Immersione (storie, raccolta in contesto, shadowing, ascolto passivo).
- Internazionalizzazione IT/EN, piano del giorno chiaro (Sprint 2b), profili separati.

### Fase 1 — Calibrazione e traguardi verificabili
- **Sprint 2c — Calibrazione 85% (implementato in v1.51.33)**: finestra di 10 risposte,
  banda 80-90% con soglie 70%/95%, livello 1-6 persistito nella rotazione dell'unità;
  la sessione successiva pesca esercizi vicini al livello calibrato.
- **Sprint 3 — Mini-certificazioni (implementato in v1.51.33)**: traguardi A1/A2/B1
  con descrittori "so fare" e soglia di superamento del 60% nel riepilogo verifica.

### Fase 2 — Scheduler a ritenzione e recupero in-sessione
- **Scheduler a ritenzione (implementato in v1.51.34)**: `SchedulerRitenzione`
  con crescita ease-based, lapse, cap 365 giorni e ritenzione stimata in Progressi.
- **Retrieval in-sessione a spacing crescente (implementato in v1.51.36)**:
  `RecuperoInSessione` ripropone gli errori dopo 2 e 4 domande, max 3 tentativi;
  solo il primo tentativo conta per padronanza e calibrazione.
- **Produzione guidata (rubrica per criterio in v1.51.35; re-test differito errori
  produzione in Quaderno errori in v1.51.36)**: prompt e feedback correttivo
  esplicito, con gli errori strutturati schedulati per il ripasso a 1 giorno.

### Fase 3 — Input comprensibile calibrato e pronuncia (Sprint 3b)
- **Sprint 3b — Immersioni i+1 (implementato in v1.51.33)**: copertura lessicale
  calcolata sulle parole reali del profilo; selezione dell'episodio con >=95% di
  copertura e pre-insegnamento delle parole chiave mancanti.
- **HVPT (implementato in v1.51.35)**: `DiscriminazioneUdito` con 5 profili voce,
  12 prove e ripasso degli errori con voce diversa.
- **Verifica pronuncia con voce (implementato in v1.51.38)**: confronto token tra
  frase modello e trascrizione ASR nel passo shadowing, solo feedback formativo.
- **Interleaving delle micro-storie (narrow reading) (implementato in v1.51.39)**:
  `InterleavingStorie` alterna gli episodi delle serie e la rotazione per livello
  è persistita nel profilo.
- **Persistenza shadowing e statistiche HVPT (implementato in v1.51.39)**:
  ripetizioni e miglior verifica vocale per frase, ultime sessioni di
  discriminazione uditiva e giro delle immersioni restano nel profilo.

### Fase 4 — Speaking task-based e motivazione
- **Compiti orali task-based (implementato in v1.51.37; descrittori CEFR e autovalutazione in v1.51.41)**:
  attività task-based (ordinare, chiedere indicazioni, raccontare un'esperienza)
  con chatbot AI, prompt di interazione e feedback sui descrittori CEFR.
- **Motivazione SDT (implementato in v1.51.37 per il tono e in v1.51.42 per l'autonomia)**: autonomia con la scelta del tema di studio (`TemiStudio` + `ProfiloConfig.temaScelto`, passato ai prompt AI), competenza con la misura reale dei progressi, relatedness nel tono del tutor, senza meccaniche punitive.
- **Compiti orali task-based (implementato in v1.51.37)**: `CompitiOrale`: 9 compiti
  A1/A2/B1, registrazione + correzione AI, errori nel Quaderno.
- **Audit SDT (implementato in v1.51.37)**: rimosso linguaggio di pressione da
  notifiche e UI, streak -> giorni attivi; ulteriore pulizia in v1.51.43:
  traguardi e messaggi senza serie/di fila, KPI Giorni attivi sul totale; dati
  di streak conservati.
- **Persistenza roleplay, voice chat e autovalutazioni (implementato in v1.51.39)**:
  conversazioni per scenario/speaking ripristinate alla riapertura, correzione
  finale della conversazione vocale e autovalutazioni orali salvate nel profilo.

### Fase 5 — Validazione e multi-lingua
- **Valutazione pre/post (implementato in v1.51.37; descrittori «so fare» e tempo utile in v1.51.42)**: descrittori CEFR-like (comprensione, lessico, produzione) e `TempoUtile`, che stima localmente i minuti di recupero, ascolto e produzione da eventi reali (non tempo di schermo) e mostra i descrittori raggiunti.
- **Misura pre/post (implementato in v1.51.37)**: `MisuraProgressi`: fotografia
  4 competenze, confronto prima/dopo in Progressi.
- **Metriche locali di validazione (implementato in v1.51.38)**: ritenzione a 30
  giorni calcolata dai log di verifica, mostrata in Progressi; nessuna telemetria
  di rete.
- **Base multi-lingua (implementato in v1.51.40)**: `LingueTarget` + `ProfiloConfig.linguaTarget`; TTS/ASR/prompt leggono da lì, restano da tradurre le banche di contenuti per altre lingue.
- **Raccolta di dati locali anonimizzati (implementato in v1.51.40)**: `MetricheCalibrazione` esporta su richiesta un JSON aggregato senza nomi per validare le soglie di calibrazione (80-90%); nessuna telemetria di rete.

## KPI

- **Tempo a soglia**: ore di studio effettive per A0→A1, A1→A2, A2→B1, confrontate
  con le guided learning hours (Cambridge: 90-100 / 180-200 / 350-400 cumulate).
- **Retention a 30 giorni**: >80% sul lessico verificato e sulle regole calibrate.
- **Banda di difficoltà**: >70% delle sessioni con accuratezza nell'80-90%.
- **Aderenza**: settimane attive consecutive e ritorno dopo pausa (senza streak punitivo).
- **Tempo utile**: minuti di retrieval, ascolto comprensibile e produzione / minuti totali.
- **Copertura delle immersioni**: >=95% di token noti negli episodi proposti.

## Cosa non fare

- Cuori, vite perse o blocchi dopo un errore: puniscono il retrieval e aumentano l'abbandono.
- Streak punitivi e classifiche: producono pressione (40% / 45%) e studio difensivo.
- Liste di parole senza contesto né richiamo attivo.
- Più di una modalità di glossa per la stessa parola.
- XP o punti come metrica di competenza: usare descrittori e verifiche.
- Animazioni lente o feedback che interrompono il ritmo della risposta.

## Fonti

- Cepeda, N. J., Pashler, H., Vul, E., Wixted, J. T., & Rohrer, D. (2006). Distributed
  practice in verbal recall tasks. *Psychological Bulletin*, 132(3), 354-380.
  doi:10.1037/0033-2909.132.3.354
- Cepeda, N. J., Vul, E., Rohrer, D., Wixted, J. T., & Pashler, H. (2009). Spacing effects
  in learning. *Psychological Science*, 20(11), 1095-1102.
  doi:10.1111/j.1467-9280.2009.02409.x
- Roediger, H. L., & Karpicke, J. D. (2006). Test-enhanced learning. *Psychological
  Science*, 17(3), 249-255. doi:10.1111/j.1467-9280.2006.01693.x
- Pastötter, B., & Bäuml, K.-H. T. (2014). Retrieval practice enhances new learning.
  *Frontiers in Psychology*, 5, 286. doi:10.3389/fpsyg.2014.00286
- Li, S. (2010). The effectiveness of corrective feedback in SLA: A meta-analysis.
  *Language Teaching Research*, 14(2), 125-155. doi:10.1177/1362168810364596
- Lee, A., Jang, J., & Plonsky, L. (2014). Intervention timing and dosage in
  high-variability phonetic training. *Language Learning*, 64(4), 747-771.
  doi:10.1111/lang.12077
- Uchihara, T., et al. (2025). High-variability phonetic training: meta-analysis
  (g=0.92 pre-post, g=0.67 vs control).
- Laufer, B., & Ravenhorst-Kalovski, G. C. (2010). Lexical threshold revisited.
  *Reading in a Foreign Language*, 22(1), 15-30.
- Webb, S., Uchihara, T., & Yanagisawa, A. (2023). Incidental vocabulary learning
  from reading: 9-18% uptake.
- Ramezanali, N., et al. (2020). Glosses and vocabulary learning: meta-analysis.
- Swain, M. (1985/1995). Comprehensible output and second language learning.
- Mackey, A. (1999). Input, interaction, and second-language development.
  *Studies in Second Language Acquisition*, 21(2), 251-283.
- Lyster, R., & Izquierdo, J. (2009). Prompts versus recasts in dyadic interaction.
  *Language Learning*, 59(2), 453-498. doi:10.1111/j.1467-9922.2009.00512.x
- Zhang, X., et al. (2023). Interleaved task repetition in L2 learning.
- Wilson, R. C., Shenhav, A., & Straccia, M. (2019). The 85% rule for optimal
  learning. *Nature Communications* (15.87% error).
- Al-Fawakhiri, A., et al. (2023). Error magnitude and motor skill learning.
- Lally, P., van Jaarsveld, C. H. M., Potts, H. W. W., & Wardle, J. (2010). How are
  habits formed. *European Journal of Social Psychology*, 40(6), 998-1009.
  doi:10.1002/ejsp.674
- Wang, Y. (2026). Gamification pressure in language apps (streak 40%, leaderboards 45%).
- Wang, et al. (2024). Self-Determination Theory in gamified language learning.
- Jiang, X., Rollinson, J., & Plonsky, L. (2021). Duolingo outcomes in 225 learners.
- Jiang, X., et al. (2024). Duolingo up to A2 and STAMP 4S outcomes.
- Kim, Payant, & Skalicky (2026). Duolingo-only vs classroom over 16 weeks.
- Wiboolyasarin, et al. (2025). AI chatbots for speaking practice.
- Du, & Daniel (2024). Conversational AI and L2 speaking.
