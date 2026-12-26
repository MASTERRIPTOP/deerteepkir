"""python3 h_poster.py out.jpg "Заголовок" kind:id [kind:id ...]: one picture of a whole batch with the names under it, for a phone."""
import sys,os,subprocess,json
from PIL import Image,ImageDraw,ImageFont
H=os.path.dirname(os.path.abspath(__file__)); BG=(38,41,44); F=lambda n,b=True:ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans%s.ttf"%("-Bold" if b else ""),n)
if sys.argv[1]=="-one":
    kind,key,out=sys.argv[2:5]; W,Hh=int(sys.argv[5]),int(sys.argv[6]); sys.argv=["h_sheet.py"]; os.environ["JET"]=key; sys.path.insert(0,H); import h_sheet; v,yaw=h_sheet.pose(kind,key); yaw+=180 if kind in("heli","jet") else 0; v(yaw,16,W,Hh,bg=BG).save(out); sys.exit()
from multiprocessing.pool import ThreadPool
out,title=sys.argv[1:3]; L=[a.split(":") for a in sys.argv[3:]]; W,Hh=470,300; N=min((3,4),key=lambda n:((-len(L))%n,abs(len(L)/n-n))); names=json.load(open(H+"/../src/main/resources/assets/monolith_f35b/lang/ru_ru.json"))
def one(a): p="/tmp/po_%s.png"%a[1]; r=subprocess.run([sys.executable,H+"/h_poster.py","-one",a[0],a[1],p,str(W),str(Hh)],capture_output=True,text=True); r.returncode and print(a,r.stderr[-600:]); return p
P=ThreadPool(2).map(one,L); rows=(len(L)+N-1)//N; top=96; cell=Hh+44; o=Image.new("RGB",(W*N+20*(N+1),top+rows*(cell+16)+20),(16,17,18)); d=ImageDraw.Draw(o); d.text((24,26),title,(236,236,232),font=F(38)); d.rectangle((24,80,24+150,84),fill=(196,30,30))
for i,((k,key),p) in enumerate(zip(L,P)):
    x=20+(i%N)*(W+20); y=top+(i//N)*(cell+16); d.rounded_rectangle((x,y,x+W,y+cell),14,fill=BG)
    if os.path.exists(p): o.paste(Image.open(p),(x,y+4))
    t=names.get("entity.monolith_f35b."+key,key); f=F(22); 
    while d.textlength(t,font=f)>W-20: f=F(f.size-1)
    d.text((x+W/2-d.textlength(t,font=f)/2,y+Hh+8),t,(236,236,232),font=f)
o.save(out,quality=86); print(out,o.size)
