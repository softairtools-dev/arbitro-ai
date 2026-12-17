import sys, json, pymupdf
GREEN={'70ad47','92d050','00b050','00af50','a8d08d'}
BLUE={'0070c0','548dd4','4472c4','006fc0'}
RED={'ff0000','ee0000'}
def yellow(f): return f and f[0]>0.9 and f[1]>0.85 and f[2]<0.4
def extract(path):
    d=pymupdf.open(path); out=[]
    for pi,p in enumerate(d):
        ys=[dr["rect"] for dr in p.get_drawings() if yellow(dr.get("fill"))]
        for b in p.get_text("dict")["blocks"]:
            for l in b.get("lines",[]):
                sp=[s for s in l["spans"] if s["text"].strip()]
                if not sp: continue
                text="".join(s["text"] for s in l["spans"]).strip()
                cols=["%06x"%s["color"] for s in sp]
                n=lambda S: sum(len(s["text"]) for s,c in zip(sp,cols) if c in S)
                tot=sum(len(s["text"]) for s in sp)
                col='PLR' if n(GREEN)>tot/2 else 'PCR' if n(BLUE)>tot/2 else 'RED' if n(RED)>tot/2 else ''
                r=pymupdf.Rect(l["bbox"])
                hl=any((r & y).get_area()>0.5*r.get_area() for y in ys if r.get_area()>0)
                bold=any(s["flags"]&16 for s in sp)
                out.append(dict(page=pi+1,y=round(r.y0),x=round(r.x0),text=text,col=col,hl=hl,bold=bold,size=round(sp[0]["size"],1)))
    return out
if __name__=="__main__":
    print(json.dumps(extract(sys.argv[1]),ensure_ascii=False))
