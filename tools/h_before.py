"""python3 h_before.py out.jpg "Заголовок" kind:id ...: the old model on the left, the new one on the right. OLD (/tmp/old/tools) holds the tree as it was."""
import sys,os,subprocess,json
from PIL import Image,ImageDraw,ImageFont
from multiprocessing.pool import ThreadPool
H=os.path.dirname(os.path.abspath(__file__)); OLD=os.environ.get("OLD","/tmp/old/tools"); BG=(176,188,202); F=lambda n,b=True:ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans%s.ttf"%("-Bold" if b else ""),n)
if sys.argv[1]=="-one":
    T,kind,key,out=sys.argv[2:6]; W,Hh=int(sys.argv[6]),int(sys.argv[7]); sys.argv=["h_sheet.py"]; os.environ["JET"]=key; sys.path.insert(0,T); import h_sheet; v,yaw=h_sheet.pose(kind,key); yaw+=180 if kind in("heli","jet") else 0; v(yaw,16,W,Hh,bg=BG).save(out); sys.exit()
out,title=sys.argv[1:3]; L=[a.split(":") for a in sys.argv[3:]]; W,Hh=620,392; names=json.load(open(H+"/../src/main/resources/assets/monolith_f35b/lang/ru_ru.json"))
def one(a): t,(k,i)=a; p="/tmp/ba_%d_%s.png"%(t,i); r=subprocess.run([sys.executable,H+"/h_before.py","-one",(OLD,H)[t],k,i,p,str(W),str(Hh)],capture_output=True,text=True); r.returncode and print(a,r.stderr[-500:]); return p
J=[(t,a) for a in L for t in(0,1)]; P=ThreadPool(2).map(one,J); top=150; o=Image.new("RGB",(W*2+60,top+len(L)*(Hh+66)+10),(16,17,18)); d=ImageDraw.Draw(o); d.text((24,20),title,(236,236,232),font=F(40)); d.rectangle((24,76,174,80),fill=(196,30,30))
for i,t in enumerate(("Было","Стало")): x=20+i*(W+20); d.text((x+W/2-d.textlength(t,font=F(32))/2,96),t,((150,152,154),(120,220,130))[i],font=F(32))
for i,(k,key) in enumerate(L):
    y=top+i*(Hh+66)
    for t in(0,1):
        if os.path.exists(P[i*2+t]): o.paste(Image.open(P[i*2+t]),(20+t*(W+20),y))
    n=names.get("entity.monolith_f35b."+key,key); d.text((o.width/2-d.textlength(n,font=F(28))/2,y+Hh+12),n,(236,236,232),font=F(28))
o.save(out,quality=86); print(out,o.size)
