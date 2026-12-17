# Opzioni di architettura (storico: la scelta è in architettura.md)

Il flusso è sempre lo stesso: **voce → testo (STT) → ricerca dei commi pertinenti (RAG) → risposta vincolata ai commi → voce (TTS)**.
Cambia *dove* gira ciascun pezzo.

> Legenda: **[fatto]** = verificabile/noto; **[stima]** = mia valutazione, da verificare con prove reali.

## A. Tutto in cloud (LLM via API)
- STT/TTS: quelli nativi di Android (gratuiti) oppure servizi cloud.
- Ricerca + risposta: piccolo backend che chiama un LLM (es. Claude) con i commi recuperati.
- **Pro**: qualità di risposta migliore, aggiornare il regolamento = aggiornare il server, app leggera.
- **Contro**: serve connessione (in campo da softair spesso manca: **[stima]** rischio concreto), costo per domanda, serve un backend da mantenere, chiave API da proteggere (mai dentro l'APK).
- **Costo [stima]**: frazioni di centesimo per domanda con un modello piccolo; dipende dal volume.

## B. Tutto on-device (offline)
- STT/TTS nativi Android in modalità offline (lingua italiana da scaricare sul telefono).
- LLM locale piccolo (1–4 miliardi di parametri) + indice dei commi nell'app.
- **Pro**: funziona senza rete, zero costi per domanda, privacy.
- **Contro**: **[stima]** qualità di ragionamento nettamente inferiore in italiano su casi ambigui, più rischio di risposte inventate; APK/modello pesante (centinaia di MB–GB); funziona male su telefoni economici.

## C. Ibrido (consigliato come punto di partenza)
- Ricerca dei commi **sempre offline** nell'app (indice incluso).
- Con rete: LLM cloud formula la risposta citando i commi.
- Senza rete: l'app **legge ad alta voce i commi trovati** (nessuna generazione → zero invenzioni).
- **Pro**: funziona sempre, e la modalità offline è *più* affidabile, non meno.
- **Contro**: due percorsi da sviluppare e testare.

## Rischio principale, valido per tutte le opzioni
Un LLM può "parafrasare male" una regola. Mitigazioni: risposta breve + citazione testuale del comma, rifiuto esplicito quando nessun comma supera una soglia di pertinenza, set di domande di test con risposta attesa scritto da un arbitro.

## Prossima decisione richiesta
Quanto è importante l'uso **in campo senza rete**? La risposta decide tra A e C.
