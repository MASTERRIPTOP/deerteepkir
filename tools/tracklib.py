"""Running gear parts of tracked vehicles (road, idler, sprocket, roller, link), modelled once at the origin, and small armour helpers."""
from riglib import *
def road(R,w,hub=.10,style="dish",n=30):
    """w: half width. dish = twin tyres with a guide slot; steel = one all-steel wheel of the late German kind; holes = pressed disc with holes."""
    part("road")
    if style=="steel":
        lathe("road",[(-w,R*.86),(-w,R-.012),(-w+.012,R),(w-.012,R),(w,R-.012),(w,R*.86)],"steel",n); lathe("road",[(w,R*.86),(w*.45,R*.80),(w*.30,R*.55),(w*.55,R*.40),(w*1.05,R*.34),(w*1.25,R*.26),(w*1.3,.002)],"wheel",n,out=(1,0,0)); lathe("road",[(-w,R*.86),(-w*.4,R*.75),(-w*.4,.002)],"wheel",n,out=(-1,0,0))
        for k in range(10): t=2*math.pi*k/10; cyl("road",(w*.36,math.sin(t)*R*.68,math.cos(t)*R*.68),(w*.62,math.sin(t)*R*.68,math.cos(t)*R*.68),R*.045,"steel",6)
        return
    for a,b in ((-w,-.05),(.05,w)): lathe("road",[(a,R*.82),(a,R-.03),(a+.02,R),(b-.02,R),(b,R-.03),(b,R*.82)],"tyre",n)
    lathe("road",[(w,R*.82),(w*.88,R*.76),(w*.55,R*.66),(w*.50,R*.44),(w*.78,R*.36),(w*1.02,R*.32),(w*1.12,R*.24),(w*1.14,.002)],"wheel",n,out=(1,0,0)); lathe("road",[(-w,R*.82),(-w*.6,R*.5),(-w*.6,.002)],"wheel",n,out=(-1,0,0)); lathe("road",[(-.05,R*.80),(.05,R*.80)],"dark",n)
    for k in range(8):
        t=2*math.pi*k/8; c=(w*.62,math.sin(t)*R*.55,math.cos(t)*R*.55)
        if style=="holes": lathe("road",[(w*.60,R*.075),(w*.61,.002)],"dark",10,"x",(0,c[1],c[2]),(1,0,0))
        else: box("road",c,(w*.12,R*.15,R*.045),"wheel",rot((1,0,0),90-math.degrees(t)))
def ends(IW,SW,w=.13,teeth=14,ring=.22):
    part("idler"); lathe("idler",[(-w,.05),(-w,IW-.05),(-w+.02,IW),(-.05,IW),(-.04,IW-.08),(.04,IW-.08),(.05,IW),(w-.02,IW),(w,IW-.05)],"steel",28); lathe("idler",[(w,IW-.05),(w*.7,IW*.62),(w*.76,IW*.36),(w*1.3,IW*.28),(w*1.34,.002)],"wheel",28,out=(1,0,0)); lathe("idler",[(-w,IW-.05),(-w,.002)],"wheel",28,out=(-1,0,0))
    part("sprocket")
    for x0 in (-ring-.02,ring-.02):
        n=teeth; rg=lambda x,k:[(x,math.sin(2*math.pi*j/(4*n))*r,math.cos(2*math.pi*j/(4*n))*r) for j in range(4*n) for r in [(SW+.045 if j%4 in (1,2) else SW-.025)*k]]
        grid("sprocket",[rg(x0,.7),rg(x0,1),rg(x0+.04,1),rg(x0+.04,.7)],True,"steel")
    q=ring+.02; lathe("sprocket",[(-q,SW*.72),(q,SW*.72)],"dark",26); lathe("sprocket",[(q,SW*.72),(q-.04,SW*.55),(q-.02,SW*.40),(q+.01,SW*.35),(q+.015,.002)],"wheel",26,out=(1,0,0)); lathe("sprocket",[(-q,SW*.72),(-q,.002)],"dark",26,out=(-1,0,0))
    for k in range(10): t=2*math.pi*k/10; cyl("sprocket",(q-.05,math.sin(t)*SW*.62,math.cos(t)*SW*.62),(q+.01,math.sin(t)*SW*.62,math.cos(t)*SW*.62),SW*.045,"steel",6)
def roller(): part("roller"); lathe("roller",[(-.15,.002),(-.15,.11),(.12,.11),(.14,.08),(.14,.002)],"wheel",18)
def link(W,pitch=.137,pads=True):
    """W: half width of the track."""
    part("link"); q=pitch*.44; m=(W-.04)/2+.03; h=(W-.05)/2
    for sg in (-1,1):
        box("link",(sg*m,0,0),(h,.022,q),"track"); box("link",(sg*(W-.008),0,.0),(.014,.026,q*1.08),"steel")
        if pads: box("link",(sg*m,-.030,0),(h*.8,.012,q*.7),"pad")
        else: box("link",(sg*m,-.034,0),(h,.014,.012),"track")
        cyl("link",(sg*(W-.02),0,pitch/2),(sg*.04,0,pitch/2),.014,"steel",6,cap=False)
    box("link",(0,.0,0),(.040,.018,q*.85),"track")
    for s in (-1,1): quad("link",(-.03,.018,s*.034),(.03,.018,s*.034),(.015,.098,s*.014),(-.015,.098,s*.014),"track",(0,.2,s)); quad("link",(s*.03,.018,-.034),(s*.03,.018,.034),(s*.015,.098,.014),(s*.015,.098,-.014),"track",(s,.2,0))
    quad("link",(-.015,.098,-.014),(.015,.098,-.014),(.015,.098,.014),(-.015,.098,.014),"track",(0,1,0))
def pair(p,q,o,kind="paint",back="dark",d=.012):
    q=[V3(v) for v in q]; o=V3(o)/np.linalg.norm(o); quad(p,*map(tuple,q),kind,o); quad(p,*[tuple(v-o*d) for v in q],back,-o)
def plate(p,q,o,nu,nv,th,kind="era",gap=.012,bev=.014):
    q=[tuple(map(float,v)) for v in q]; n=np.cross(V3(q[1])-V3(q[0]),V3(q[3])-V3(q[0])); tiles(p,q if n@V3(o)>0 else [q[1],q[0],q[3],q[2]],nu,nv,th,gap=gap,kind=kind,bev=bev)
def shell(p,rings,kind="paint",top=True,bottom=True,kinds=None):
    """Stack of half outlines [(x,z)...] at heights: mirrored walls, front and back plates, roof and floor."""
    for r,((A,ya),(B,yb)) in enumerate(zip(rings,rings[1:])):
        k=(kinds or {}).get(r,kind); n=len(A)
        for sg in (-1,1):
            for i in range(n-1):
                a,b,c,d=(sg*A[i][0],ya,A[i][1]),(sg*A[i+1][0],ya,A[i+1][1]),(sg*B[i+1][0],yb,B[i+1][1]),(sg*B[i][0],yb,B[i][1])
                dx,dz=A[i+1][0]-A[i][0],A[i+1][1]-A[i][1]; L=math.hypot(dx,dz) or 1; sl=(A[i][0]+A[i+1][0]-B[i][0]-B[i+1][0])/2/max(yb-ya,1e-3)
                quad(p,a,b,c,d,k,(sg*dz/L,sl*.8,-dx/L))
        for i,s in ((0,-1),(n-1,1)): quad(p,(-A[i][0],ya,A[i][1]),(A[i][0],ya,A[i][1]),(B[i][0],yb,B[i][1]),(-B[i][0],yb,B[i][1]),k,(0,(B[i][1]-A[i][1])*-s/max(yb-ya,1e-3)*.8,s))
    F=lambda O,y,o,k:grid(p,[[(x*u,y,z) for u in (-1,-.5,0,.5,1)] for x,z in O],out=o,kind=k)
    if top: F(rings[-1][0],rings[-1][1],(0,1,0),kind)
    if bottom: F(rings[0][0],rings[0][1],(0,-1,0),"dark")
def hatch(p,x,y,z,r,open_=False,n=26):
    lathe(p,[(y-.01,r+.03),(y+.045,r+.02),(y+.045,r-.02)],"paint",n,"y",(x,0,z)); lathe(p,[(y+.03,r-.015),(y+.07,r-.03),(y+.085,r*.6),(y+.09,.002)],"paint",n,"y",(x,0,z),(0,1,0)); box(p,(x,y+.10,z),(.06,.012,.018),"steel")
def scope(p,x,y,z,w=.11,yaw=0):
    R=rot((0,1,0),yaw); box(p,(x,y+.05,z),(w,.055,.07),"paint",R,.015); f=lambda a,b,c:tuple(V3((x,y+.05,z))+R@V3((a,b,c))); quad(p,f(-w*.8,-.03,-.072),f(w*.8,-.03,-.072),f(w*.8,.03,-.072),f(-w*.8,.03,-.072),"lens",R@V3((0,0,-1)))
def gun(MZ,z0,GY,pr,bore,kind="barrel",x=0,n=30,depth=.6):
    lathe("barrel",pr+[(MZ,pr[-1][1])],kind,n,"z",(x,GY,0)); lathe("barrel",[(MZ,pr[-1][1]),(MZ,bore)],"steel",n,"z",(x,GY,0),(0,0,-1)); lathe("barrel",[(MZ,bore),(MZ+depth,bore),(MZ+depth,.002)],"bore",n,"z",(x,GY,0),"in")
def cable(p,pts,r=.018):
    for a,b in zip(pts,pts[1:]): cyl(p,a,b,r,"steel",8,cap=False)
FLAT.update(barrel=(70,72,60),track=(66,62,56))
