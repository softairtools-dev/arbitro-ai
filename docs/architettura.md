# Architettura scelta (v1) – 17/12/2026

**Vincoli decisi da Marco:** app solo per lui · Oppo Find X9 Ultra · deve funzionare **in campo senza rete** · installazione diretta (APK, niente Play Store).

**Telefono [fatto, scheda OPPO]:** Snapdragon 8 Elite Gen 5, GPU Adreno 840, 12 GB RAM, 512 GB, ColorOS 16.

## Schema
```
🎤 voce ──► STT offline ──► domanda (testo)
                               │
                               ▼
              Ricerca ibrida nel corpus (offline)
              parole chiave (BM25) + significato (embedding)
              filtro: in_vigore=true, disciplina PLR/PCR
                               │ 3–6 commi migliori
                               ▼
              LLM sul telefono: risponde SOLO con quei commi,
              cita Art./lett.; se non bastano → "non lo trovo"
                               │
                               ▼
              🔊 TTS offline: risposta + "fonte: Art. … lett. …"
```
Modalità di sicurezza (sempre disponibile, anche se l'LLM è lento o incerto): l'app **legge testualmente** il comma trovato.

## Componenti
| Pezzo | Scelta | Stato |
|---|---|---|
| Lingua/UI | Kotlin + Jetpack Compose | standard |
| LLM on-device | **Gemma 4 E2B** (2,6 GB) o **E4B** (3,7 GB) via **LiteRT-LM** (API Kotlin stabile, GPU/NPU) | [fatto] supportati da LiteRT-LM · [ipotesi] qualità in italiano da misurare |
| Embedding | **EmbeddingGemma 2 270M** (165 MB, solo testo) | [fatto] pensato per RAG on-device |
| Ricerca parole chiave | BM25 su SQLite FTS5 (incluso in Android) | [fatto] |
| STT | 1ª scelta: riconoscimento on-device di Android/Google con italiano offline · riserva: **Whisper** (whisper.cpp) incluso nell'app | [ipotesi] **rischio principale**: su ColorOS l'offline italiano va verificato sul tuo telefono |
| TTS | `TextToSpeech` di Android con voce italiana scaricata offline | [ipotesi] da verificare su ColorOS |
| Dati | `corpus/figt_corpus.jsonl` + indice precalcolato incluso nell'APK | pronto |

Perché tutto on-device e niente cloud: con rete obbligatoria in campo l'app non serve. Il cloud si può aggiungere dopo come opzione, senza rifare nulla.

## Rischi principali
1. **Risposte sbagliate ma convincenti.** Mitigazione: prompt vincolato ai commi, citazione obbligatoria, soglia di pertinenza sotto cui l'app dice "non trovato", e soprattutto un **test di 40–50 domande con risposta attesa** prima di fidarsi.
2. **STT offline in italiano su ColorOS** (vedi sopra): si verifica subito, al passo 2.
3. **Gergo del softair** ("OBJ", "Ptg", "porta IN", "finestra"): la ricerca deve trovare i commi anche con parole diverse; per questo ricerca ibrida + glossario sinonimi.
4. **Aggiornamento regolamenti:** nuova edizione = rigenerare il corpus e reinstallare l'APK (accettabile per un solo utente).

## Piano del prototipo
| Passo | Cosa | Criterio per andare avanti |
|---|---|---|
| 0 | **Banco di prova su PC**: 40–50 domande vere con articolo atteso; misuro ricerca e risposte di Gemma E2B/E4B | il comma giusto è nei primi 5 risultati in ≥90% dei casi; risposte corrette e citate in ≥85% |
| 1 | App minima: scrivo la domanda → l'app mostra i commi trovati (offline) | funziona in modalità aereo |
| 2 | Voce: STT + TTS offline sul Find X9 Ultra | riconosce domande in italiano in modalità aereo |
| 3 | LLM sul telefono con risposta breve + citazione; fallback lettura comma | tempo di risposta accettabile (obiettivo [ipotesi] < 10 s) |
| 4 | APK firmato, installazione diretta; uso reale in una tappa | tuo giudizio in campo |
