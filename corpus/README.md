# Corpus regolamenti FIGT

- `figt_corpus.jsonl`: un record per lettera/comma (743 record).
- `documenti.json`: elenco documenti con edizione e data.
- `md/`: lo stesso contenuto in Markdown leggibile, con l'id di ogni chunk.

Rigenerazione: `python tools/extract_lines.py PDF > build/lines/<nome>.json` per ogni PDF, poi `python tools/build_corpus.py corpus`.

## Campi di un record
| campo | significato |
|---|---|
| `id` | identificativo stabile, es. `reg-gioco-plr-pcr-4-2-b` |
| `documento`, `documento_titolo`, `edizione`, `data_edizione`, `categoria` | provenienza |
| `titolo`, `articolo`, `articolo_titolo`, `lettera` | posizione nel regolamento |
| `riferimento` | citazione pronta da leggere a voce, es. "Regolamento di Gioco PLR & PCR, Ed. 8 – Art. 4.2 lett. b" |
| `disciplina` | `PLR`, `PCR` o `entrambe` |
| `varianti` | se il testo mescola parti comuni e PLR/PCR: `{comune, PLR, PCR}` |
| `novita` | parte evidenziata in giallo (modifica dell'edizione corrente) |
| `contiene_avviso` | testo in rosso |
| `pagina`, `pagine` | pagine del PDF |
| `in_vigore` | `false` per i documenti superati: l'app non li usa per rispondere |
| `note` | correzioni a rimandi errati del PDF originale (da leggere insieme al testo) |
| `testo` | testo integrale |
