# Analisi dei 6 PDF FIGT (17/12/2026)

> **[fatto]** = verificato sul testo dei PDF · **[ipotesi]** = mia deduzione, da confermare con la Federazione/un arbitro.

**Edizioni:** secondo Marco i 6 PDF sono gli ultimi pubblicati sul sito ufficiale FIGT (scaricati il 17/12/2026): vengono trattati come edizioni in vigore.

## 1. Qualità dei PDF
| Documento | Ed. / data | Pagine | Testo | Note |
|---|---|---|---|---|
| Regolamento di Gioco PLR & PCR | Ed. 8 – 31/01/2026 | 47 | digitale, ottimo | colori PLR/PCR e evidenziazioni gialle (novità) recuperati |
| Manuale attuativo organizzazione PLR & PCR | Ed. 1 – 01/01/2024 | 16 | digitale, ottimo | stessa codifica colori |
| Regolamento di Giustizia Sportiva | Ed. 9 – 31/01/2026 | 22 | digitale, ottimo | evidenziazioni gialle (novità) |
| Regolamento Comitati Regionali | Ed. 12 – 26/01/2022 | 18 | digitale ("stampa su PDF") | |
| Regolamento Settore Arbitrale | Ed. 10 – 20/03/2020 | 17 | digitale, ottimo | |
| Specifica pubblicazione punteggi ufficiali | senza edizione – 27/02/2020 | 2 | digitale | è una raccolta di estratti di altri regolamenti |

**[fatto]** Nessuno è una scansione: non serve OCR. Unico limite: i testi dentro gli **schemi grafici** (es. cerchi Zona Obbiettivo/Area Esecuzione, mappe a pag. 14, 15, 23, 29 del Reg. di Gioco) escono come etichette sparse o non escono affatto (immagini raster). Le misure importanti (50–70 m, 30–50 m, 100 m) sono comunque scritte anche nel testo.

**[fatto]** Il significato dei colori è stato preservato: ogni chunk ha `disciplina` (PLR / PCR / entrambe) e, se misto, `varianti` separate. Le parti gialle sono marcate `novita: true`.

## 2. Conflitti e documenti superati
1. **[fatto] Specifica punteggi (2020) superata.** Dice classifica ufficiale entro **48 ore** e pubblicazione su figt.it; il Reg. di Gioco ed. 8, Art. 13 lett. h, dice **24 ore** e trasmissione alle ASD tramite gruppo comune. Inoltre cita l'Art. 13 lett. h/i e lett. e di regolamenti PLR e PCR *separati*, che non esistono più. **Decisione (Marco, 17/12/2026): vale 24 ore, la Specifica è superata.** Nel corpus resta per tracciabilità ma ha `in_vigore: false` e l'app la ignora.
2. **[fatto] Settore Arbitrale ed. 10 (2020) precede l'unificazione PLR+PCR.** Agli Art. 15.3, 15.4, 16.1, 16.2 parla di "Regolamento di Gioco Pattuglia a Lungo Raggio" e "...Corto Raggio" come documenti distinti. **[ipotesi]** Le liste di controlli e documenti ufficiali lì elencate potrebbero non coincidere più con il Reg. di Gioco ed. 8 (Art. 12, 15). In caso di conflitto deve prevalere il Reg. di Gioco ed. 8.
3. **[fatto] Rimando sbagliato:** Reg. di Gioco ed. 8 Art. 1 lett. m e Settore Arbitrale Art. 13.0 rimandano a "Art. 22 **lett. g** del Regolamento Comitati Regionali". Nell'ed. 12 l'Art. 22 **non ha la lettera g** (passa da f a h); la regola dell'arbitro al seguito è alla **lett. f**. **[ipotesi]** Esiste un'edizione dei Comitati Regionali più recente della 12, oppure è un refuso. Una ricerca sul sito FIGT mostra l'ed. 12 come ultima pubblicata e Marco conferma che i PDF sono gli ultimi scaricati dal sito ufficiale (17/12/2026). **Decisione: trattato come refuso.** I due chunk interessati hanno il campo `note` con la correzione verso la lett. f, che l'app legge insieme alla risposta.
4. **[fatto] Manuale attuativo ed. 1 (2024) è più vecchio del Reg. di Gioco ed. 8 (2026).** I rimandi che ho controllato (Art. 6.1 c, 6.2 d, 9 f del Reg. di Gioco; composizione Commissione di Gara = Capo Arbitro + 2 arbitri) tornano. Non ho fatto un confronto completo regola per regola.
5. **[fatto] Documenti citati ma non forniti:** "Manuale Finali Nazionali" (Reg. di Gioco Art. 1 lett. c) e lo Statuto FIGT. Domande su questi temi riceveranno "non presente nel regolamento".

## 3. Errori di numerazione nei PDF originali
Da tenere presenti perché l'app citerà questi riferimenti. **[fatto]**
- Reg. di Gioco ed. 8: **due Art. 6.3** ("Figuranti" e "Comportamento non corretto di Difensori e/o Ribelli"); Art. 6.3 (Figuranti) salta la lett. d; **Art. 10 ha due lett. g**; Art. 13 salta la lett. d; Art. 14 salta la lett. q; Art. 15.2 ha due lett. c.
- Manuale attuativo: **due Art. 3.3** ("Compiti dello Staff Arbitrale" e "La Tabella Arbitrale…").
- Reg. di Gioco ed. 8, Art. 6 lett. a: scrive due volte "(PLR)" per il numero massimo di Difensori (4 e 5). La riga dei 5 è in blu, cioè PCR: quindi **PLR = 4, PCR = 5** (dedotto dal colore).
- Comitati Regionali: manca l'Art. 2 (anche nell'indice); Art. 22 senza lett. g.
Nel corpus i doppioni hanno id univoci (suffisso `-2`) e il titolo dell'articolo giusto, così la citazione resta inequivocabile.

## 4. Il corpus
743 chunk (uno per lettera/comma; articoli senza lettere = un chunk), ~276.000 caratteri. Vedi `corpus/README.md`.

## 5. Gerarchia proposta delle fonti (da confermare)
1. Reg. di Gioco PLR & PCR ed. 8 → regole in campo
2. Reg. Giustizia Sportiva ed. 9 → sanzioni, ricorsi
3. Manuale attuativo ed. 1 → organizzazione gara
4. Reg. Settore Arbitrale ed. 10, Reg. Comitati Regionali ed. 12 → solo dove non contraddicono i precedenti
5. Specifica punteggi 2020 → esclusa (`in_vigore: false`)
