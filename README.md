# Arbitro AI

App Android a cui fare domande **a voce** sul regolamento FIGT (Federazione Italiana Gioco Tattico)
e che risponde **a voce**, basandosi **esclusivamente** sul testo del regolamento, citando articolo e comma.

## Principi
- **Solo il regolamento**: nessuna risposta "a memoria" del modello. Se il regolamento non copre la domanda, l'app lo dice.
- **Citazioni obbligatorie**: ogni risposta indica l'articolo/comma da cui deriva.
- **Versionamento**: il corpus è legato a una versione precisa del regolamento (data/edizione del PDF).

## Struttura
```
regolamento/   PDF originale del regolamento FIGT (fonte unica)
corpus/        Testo suddiviso per articolo/lettera (JSONL + Markdown) per il sistema RAG
tools/         Script di estrazione e costruzione del corpus
docs/          Note di progetto, scelte architetturali, valutazioni
app/           (futuro) codice dell'app Android
```

## Pipeline prevista
1. Estrazione testo dal PDF (con OCR se è una scansione).
2. Suddivisione per articolo/comma con riferimenti stabili (es. `art-12.c-3`).
3. Indicizzazione (embedding) per la ricerca semantica.
4. Domanda vocale → speech-to-text → ricerca nei commi rilevanti → LLM risponde usando solo quei commi → text-to-speech.

## Stato
- [x] Repository e struttura
- [x] PDF dei regolamenti (6 documenti)
- [x] Corpus strutturato (vedi docs/analisi-regolamenti.md)
- [x] Scelta architettura: tutto on-device (docs/architettura.md)
- [ ] Prototipo app
