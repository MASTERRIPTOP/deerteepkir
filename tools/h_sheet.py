"""python3 h_sheet.py out.jpg kind id [id ...]: every machine from the front and from behind, small, side by side. kind: tank, car, rig, heli, jet, ship, single."""
import sys,os,subprocess
from PIL import Image,ImageDraw,ImageFont
H=os.path.dirname(os.path.abspath(__file__))
if sys.argv[1]=="-one":
    kind,key,out=sys.argv[2:5]; W,Hh=int(sys.argv[5]),int(sys.argv[6]); os.environ["JET"]=key; sys.path.insert(0,H); sys.argv=["x"]
    if kind=="tank":
        import preview_tank as P; P.instance() if "road" in P.PM.F else None; v=P.view
    elif kind=="car":
        import preview_convoy as P; P.build(12,-10,4); v=P.view
    elif kind=="rig":
        import preview_rig as P; v=P.assembled() if hasattr(P,"assembled") else P.view
    else:
        import preview_mesh as P; v=P.view
    a,b=v(38 if kind!="car" else 35,16,W,Hh),v(-142 if kind!="car" else -145,16,W,Hh); o=Image.new("RGB",(W*2,Hh)); o.paste(a,(0,0)); o.paste(b,(W,0)); ImageDraw.Draw(o).text((8,6),key,(20,24,30),font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",17)); o.save(out); sys.exit()
if __name__=="__main__":
    from multiprocessing.pool import ThreadPool
    out,kind=sys.argv[1:3]; ids=sys.argv[3:]; W,Hh=520,330
    def one(k): p="/tmp/one_%s.png"%k; r=subprocess.run([sys.executable,H+"/h_sheet.py","-one",kind,k,p,str(W),str(Hh)],capture_output=True,text=True); return p if r.returncode==0 else print(k,r.stderr[-900:])
    L=[p for p in ThreadPool(2).map(one,ids) if p]; n=2 if len(L)>1 else 1; o=Image.new("RGB",(W*2*n,Hh*((len(L)+n-1)//n)),(172,188,206))
    for i,p in enumerate(L): o.paste(Image.open(p),(W*2*(i%n),Hh*(i//n)))
    o.save(out,quality=88); print(out,o.size)
