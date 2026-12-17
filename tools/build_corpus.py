import json, re, sys, collections, os
sys.path.insert(0,'/home/user/scripts')
DOCS = [
 ("reg-gioco-plr-pcr","REG_PLR_PCR_ed-8","Regolamento di Gioco PLR & PCR","8","2026-01-31","gioco"),
 ("manuale-attuativo","MANUALE-ATTUATIVO-per-lorganizzazione-e-la-gestione-di-una-plr-o-pcr_v1","Manuale attuativo organizzazione gara e campionati PLR & PCR","1","2024-01-01","organizzazione"),
 ("reg-settore-arbitrale","Regolamento-Settore-Arbitrale-Ed.10-del-20.03.2020","Regolamento Settore Arbitrale","10","2020-03-20","arbitri"),
 ("reg-giustizia-sportiva","Regolamento-di-giustizia-sportiva_ed9","Regolamento di Giustizia Sportiva","9","2026-01-31","giustizia"),
 ("reg-comitati-regionali","Regolamento-Comitati-Regional_12b","Regolamento Comitati Regionali","12","2022-01-26","federale"),
 ("specifica-punteggi","SPECIFICA-SU-PUBBLICAZIONE-PUNTEGGI-UFFICIALI","Specifica su pubblicazione punteggi ufficiali",None,"2020-02-27","organizzazione"),
]
HDR={'PLR & PCR','REGOLAMENTO DI GIOCO','ORGANIZZAZIONE PLR & PCR'}
# Documenti superati: restano nel corpus per tracciabilità ma l'app NON deve usarli per rispondere
SUPERATI={'specifica-punteggi': 'Superata dal Reg. di Gioco ed. 8 Art. 13 lett. h (classifica ufficiale entro 24 ore). Confermato da Marco il 17/12/2026.'}
# Rimandi errati nei PDF originali: nota mostrata/letta insieme al testo
ERRATA={'Art. 22 Lett. g del Regolamento dei Comitati Regionali': "Nota: il rimando all'Art. 22 lett. g dei Comitati Regionali è un probabile refuso; nell'ed. 12 la regola è all'Art. 22 lett. f.",
        'Art. 22 Lett.g del Regolamento dei Comitati Regionali': "Nota: il rimando all'Art. 22 lett. g dei Comitati Regionali è un probabile refuso; nell'ed. 12 la regola è all'Art. 22 lett. f."}
RE_TIT = re.compile(r'^TITOLO\s+([IVXL]+)\s*°?\s*[-–]?\s*(.*)$', re.I)
RE_ART = re.compile(r'^ART\.?\s*(\d+(?:\.\d+)?(?:\s*bis)?)\s*[-–:]?\s*(.*)$', re.I)
RE_LET = re.compile(r'^Lett\.?\s*([a-z])\b\.?\s*[-–.]?\s*(.*)$', re.I)
RE_COM = re.compile(r'^(\d+b?\.\d+)\s*[-–]\s*(.*)$')
def is_noise(l, rep):
    t=l['text']
    return ((t in rep) or (t in HDR and l['y']<110) or re.fullmatch(r'\d{1,3}',t) or re.match(r'^(Pagina|Pag\.)\s*\d+\s*di\s*\d+',t)
            or re.fullmatch(r'_+',t))
def build(key, fname, title, ed, date, cat):
    L=json.load(open(os.path.join(os.environ.get('LINES_DIR','build/lines'), f'{fname}.json')))
    pages=max(l['page'] for l in L)
    cnt=collections.Counter(l['text'] for l in L)
    rep={t for t,n in cnt.items() if n>=max(3,pages*0.5) and len(t)>3 and not t.startswith(('PLR','PCR','Lett'))}
    L=[l for l in L if not is_noise(l,rep)]
    M=[]
    for l in L:
        if M and re.fullmatch(r'Lett\.?',M[-1]['text']): M[-1]=dict(M[-1],text='Lett. '+l['text']); continue
        M.append(l)
    L=M
    # skip index: body starts at first "Lett." line or first comma line; back up to the preceding TITOLO/ART
    start=0
    for i,l in enumerate(L):
        if RE_LET.match(l['text']) or (key=='reg-giustizia-sportiva' and RE_COM.match(l['text'])) or (key=='reg-settore-arbitrale' and l['page']>=3):
            start=i; break
    j=start
    while j>0 and L[j-1]['page']>=L[start]['page']-1 and not RE_TIT.match(L[j-1]['text']) and j>start-6: j-=1
    if j>0 and RE_TIT.match(L[j-1]['text']): j-=1
    if key=='reg-settore-arbitrale': j=next(i for i,l in enumerate(L) if l['page']>=3 and RE_TIT.match(l['text']))
    if key=='specifica-punteggi': j=0
    preamble=L[:j]; body=L[j:]
    chunks=[]; cur=None; titolo=None; tit_plr=False; art=None; art_t=''
    def flush():
        nonlocal cur
        if cur and cur['lines']: chunks.append(cur)
        cur=None
    def new(lett, l):
        return dict(titolo=titolo, articolo=art, articolo_titolo=art_t, lettera=lett, lines=[], page=l['page'], solo=('PLR' if tit_plr else None))
    for l in body:
        t=l['text']
        if t.upper()=='(SOLO PLR)' and cur is None and art is None and titolo:
            titolo+=' (SOLO PLR)'; tit_plr=True; continue
        if 'Grazie per quanto ci hai regalato' in t: continue
        if cur is None and art is None and titolo and t==t.upper() and len(t)<80 and not RE_ART.match(t):
            titolo+=' '+t.strip(' -–'); continue
        if cur is not None and not cur['lines'] and cur['lettera'] is None and t==t.upper() and len(t)<60 and key=='reg-settore-arbitrale':
            pass
        m=RE_TIT.match(t)
        if m and t.startswith('TITOLO') and m.group(2)==m.group(2).upper():
            flush(); titolo=f"TITOLO {m.group(1).upper()} - {m.group(2).strip(' -–')}".strip(' -'); tit_plr=('SOLO PLR' in t.upper()); art=None; continue
        m=RE_ART.match(t)
        if m and not (key=='reg-gioco-plr-pcr' and art=='18'):
            flush(); art=re.sub(r'\s+',' ',m.group(1)); art_t=m.group(2).strip(' .-–'); cur=new(None,l)
            if key=='reg-settore-arbitrale':
                cur['lines'].append(dict(l,text=m.group(2).strip())); art_t=''
            continue
        m=RE_LET.match(t) or (RE_COM.match(t) if key=='reg-giustizia-sportiva' else None)
        if m:
            flush(); cur=new(m.group(1).lower(), l); rest=m.group(2).strip()
            if rest: cur['lines'].append(dict(l,text=rest))
            continue
        if cur is None: cur=new(None,l)
        cur['lines'].append(l)
    flush()
    merged=[]
    for c in chunks:
        if merged and merged[-1]['lettera'] is None and merged[-1]['articolo']==c['articolo'] and c['articolo'] and sum(len(l['text']) for l in merged[-1]['lines'])<40:
            p=merged.pop(); c['lines']=p['lines']+c['lines']; c['page']=p['page']
        merged.append(c)
    chunks=merged
    out=[]
    seen=collections.Counter()
    for c in chunks:
        fig=[l['text'] for l in c['lines'] if l.get('size',12)<9]
        c['lines']=[l for l in c['lines'] if l.get('size',12)>=9] or c['lines']
        segs=[]; mode='comune'
        for l in c['lines']:
            t=l['text']
            if re.match(r'^PLR\s*:',t) or l['col']=='PLR': mode='PLR'
            elif re.match(r'^PCR\s*:',t) or l['col']=='PCR': mode='PCR'
            elif l['col']=='' and mode!='comune' and not re.match(r'^[a-zàèéìòù]',t): mode='comune'
            if segs and segs[-1][0]==mode: segs[-1][1].append(t)
            else: segs.append([mode,[t]])
        def join(ts):
            s=''
            for t in ts:
                if t in ('•','-','–'): s+='\n- '; continue
                s+=('' if not s or s.endswith(('\n- ',)) else ' ')+t
            return re.sub(r'[ \t]+',' ',s).strip()
        var=collections.OrderedDict()
        for mode,ts in segs: var.setdefault(mode,[]).extend(ts)
        var={k:join(v) for k,v in var.items()}
        testo='\n'.join(join(ts) for _,ts in segs)
        disc = c['solo'] or ('PLR' if set(var)=={'PLR'} else 'PCR' if set(var)=={'PCR'} else 'entrambe')
        ref=f"Art. {c['articolo']}" if c['articolo'] else (c['titolo'] or 'Premessa')
        if c['lettera']: ref+= (f" comma {c['lettera']}" if key=='reg-giustizia-sportiva' else f" lett. {c['lettera']}")
        base=re.sub(r'[^a-z0-9]+','-',f"{key} {c['articolo'] or 'x'} {c['lettera'] or ''}".lower()).strip('-')
        seen[base]+=1; cid=base+(f"-{seen[base]}" if seen[base]>1 else '')
        out.append(dict(id=cid, documento=key, documento_titolo=title, edizione=ed, data_edizione=date, categoria=cat,
            titolo=c['titolo'], articolo=c['articolo'], articolo_titolo=c['articolo_titolo'] or None, lettera=c['lettera'],
            riferimento=f"{title}, Ed. {ed} – {ref}" if ed else f"{title} – {ref}",
            disciplina=disc, pagina=c['page'], pagine=sorted({l['page'] for l in c['lines']}),
            novita=any(l['hl'] for l in c['lines']), contiene_avviso=any(l['col']=='RED' for l in c['lines']),
            in_vigore=key not in SUPERATI, note=[v for k,v in ERRATA.items() if k.lower() in re.sub(r'\s+',' ',testo).lower()] or None, testo=testo, testo_figure=(' '.join(fig) or None), varianti=var if len(var)>1 or 'comune' not in var else None))
    return out, preamble
if __name__=='__main__':
    os.makedirs(sys.argv[1],exist_ok=True); allc=[]; meta=[]
    for d in DOCS:
        ch,pre=build(*d); allc+=ch
        meta.append(dict(id=d[0],titolo=d[2],edizione=d[3],data_edizione=d[4],categoria=d[5],file_originale=d[1]+'.pdf',chunk=len(ch),in_vigore=d[0] not in SUPERATI,nota=SUPERATI.get(d[0])))
        print(d[0], len(ch), 'chunks; preamble lines',len(pre))
    with open(sys.argv[1]+'/figt_corpus.jsonl','w') as f:
        for c in allc: f.write(json.dumps(c,ensure_ascii=False)+'\n')
    json.dump(meta,open(sys.argv[1]+'/documenti.json','w'),ensure_ascii=False,indent=2)
