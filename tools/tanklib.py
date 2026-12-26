# -*- coding: utf-8 -*-
"""Everything the national tanks have in common: tub, sponsons, skirts, grilles, sights, weapon stations, guns, paint. Each gen_<tank>_mesh.py gives the shapes."""
from tracklib import *
import fleet
B,T="hull","turret"; LOGO=[]
class Tank:
    def __init__(s,id): s.__dict__.update(fleet.K[id]); s.TY=s.deck; part(B)
    def gear(s,style="dish",teeth=12,pads=True):
        q=s.rear if s.drive=="rear" else s.front; i=s.front if s.drive=="rear" else s.rear
        road(s.rw,s.w*.56 if s.stag==0 else .10,style=style); ends(i[2],q[2],s.w*.42,teeth,s.w*.66)
        if s.rollers: roller()
        link(s.w,.137,pads)
    def ring(s,r): part(T,(0,s.TY,s.tz),(0,1,0)); lathe(T,[(s.TY-.02,r),(s.TY+.06,r)],"dark",40,"y",(0,0,s.tz))
    def back(s): part(T,(0,s.TY,s.tz),(0,1,0))
def lp(a,b,t): return tuple(x+(y-x)*t for x,y in zip(a,b))
def tub(prof,xi,sides="dark"): prism(B,prof,-xi,xi,"paint",sides)
def spon(xi,xo,prof,kind="paint"):
    """Box over the tracks: closed (z,y) outline between xi and xo on both sides."""
    for sg in (-1,1): prism(B,prof,sg*xi,sg*xo,kind)
def skirts(x,pan,y0,y1,th=.05,kind="paint",cut=0,cuty=None,bev=.02,low=None,lk="rubber"):
    """Side plates (z0,z1) hanging from y1 to y0; cut: how far the lower front corner of the first is taken back; low: rubber edge down to this height."""
    for sg in (-1,1):
        for i,(z0,z1) in enumerate(pan):
            zb=z0+(cut if i==0 else 0); q=[(sg*x,y1,z0),(sg*x,y1,z1),(sg*x,y0,z1),(sg*x,y0,zb)]
            plate(B,q,(sg,0,0),1,1,th,kind,gap=.006,bev=bev); pair(B,q,(sg,0,0))
            if low is not None: pair(B,[(sg*(x+.01),y0+.02,zb),(sg*(x+.01),y0+.02,z1),(sg*(x+.01),low,z1),(sg*(x+.01),low,zb+(cut*.4 if i==0 else 0))],(sg,0,0),lk,lk)
            for z in (z0+.12,z1-.12): box(B,(sg*(x+th+.006),y1-.05,z),(.008,.018,.03),"steel")
def mudguards(xi,xo,y,z0,z1,drop=.28,rear=None):
    """Front flaps: sheet over the track, then a rubber apron; the same behind when rear=(z,drop)."""
    for sg in (-1,1):
        pair(B,[(sg*xi,y,z1),(sg*xo,y,z1),(sg*xo,y-.05,z0),(sg*xi,y-.05,z0)],(0,1,-.1)); pair(B,[(sg*xi,y-.05,z0),(sg*xo,y-.05,z0),(sg*xo,y-.05-drop,z0-.10),(sg*xi,y-.05-drop,z0-.10)],(0,.2,-1),"rubber","rubber")
        if rear: pair(B,[(sg*xi,y-.03,rear[0]),(sg*xo,y-.03,rear[0]),(sg*xo,y-.03-rear[1],rear[0]+.05),(sg*xi,y-.03-rear[1],rear[0]+.05)],(0,.1,1),"rubber","rubber")
def louvres(p,x,y,z0,z1,hw,n,ang=24,frame=.03):
    box(p,(x,y-.004,(z0+z1)/2),(hw+frame,.010,(z1-z0)/2+frame),"paint"); box(p,(x,y+.006,(z0+z1)/2),(hw,.006,(z1-z0)/2),"bore")
    for z in np.linspace(z0+.02,z1-.02,n): box(p,(x,y+.022,z),(hw,.014,.42*(z1-z0)/n),"dark",rot((1,0,0),ang))
def vlouvres(p,x,y0,y1,z,hw,n,s=1,ang=30):
    """The same in an upright rear plate."""
    box(p,(x,(y0+y1)/2,z),(hw+.03,(y1-y0)/2+.03,.012),"paint"); box(p,(x,(y0+y1)/2,z+s*.012),(hw,(y1-y0)/2,.006),"bore")
    for y in np.linspace(y0+.02,y1-.02,n): box(p,(x,y,z+s*.028),(hw,.012,.030),"dark",rot((1,0,0),-s*ang))
def fan(p,x,y,z,r,blades=8):
    lathe(p,[(y-.01,r+.03),(y+.035,r+.03),(y+.035,r)],"paint",30,"y",(x,0,z)); lathe(p,[(y+.012,r),(y+.012,.002)],"bore",30,"y",(x,0,z),(0,1,0))
    for k in range(blades): box(p,(x,y+.028,z),(r,.006,.014),"steel",rot((0,1,0),k*180/blades))
    for q in (.35,.68): lathe(p,[(y+.028,r*q),(y+.036,r*q),(y+.036,r*q-.018)],"steel",24,"y",(x,0,z))
def lamp(p,x,y,z,w=.12,h=.055,guard=True):
    box(p,(x,y,z),(w,h,.06),"dark",bev=.015); quad(p,(x-w*.85,y+h*.7,z-.062),(x+w*.85,y+h*.7,z-.062),(x+w*.85,y-h*.7,z-.062),(x-w*.85,y-h*.7,z-.062),"lamp",(0,0,-1))
    if guard:
        for s in (-1,1): cyl(p,(x+s*(w+.03),y-h,z-.02),(x+s*(w+.03),y+h+.05,z-.05),.010,"steel",6)
        cyl(p,(x-w-.03,y+h+.05,z-.05),(x+w+.03,y+h+.05,z-.05),.010,"steel",6)
def round_lamp(p,x,y,z,r=.09): lathe(p,[(z+.10,r*.5),(z+.03,r),(z-.03,r),(z-.03,r*.86)],"paint",18,"z",(x,y,0)); lathe(p,[(z-.024,r*.86),(z-.034,.002)],"lamp",18,"z",(x,y,0),(0,0,-1))
def tails(x,y,z,w=.11):
    for sg in (-1,1): box(B,(sg*x,y,z),(w,.045,.03),"dark",bev=.01); quad(B,(sg*x-w*.8,y+.03,z+.032),(sg*x+w*.8,y+.03,z+.032),(sg*x+w*.8,y-.03,z+.032),(sg*x-w*.8,y-.03,z+.032),"redlamp",(0,0,1))
def hooks(x,y,z,s=-1):
    for sg in (-1,1):
        box(B,(sg*x,y,z),(.07,.09,.05),"paint",bev=.02); lathe(B,[(sg*x-.028,.045),(sg*x-.028,.10),(sg*x+.028,.10),(sg*x+.028,.045)],"steel",14,"x",(0,y,z+s*.09)); cyl(B,(sg*x-.06,y,z+s*.11),(sg*x+.06,y,z+s*.11),.022,"steel",8)
def towrope(x,y,z0,z1,r=.022):
    for sg in (-1,1):
        pts=[(sg*(x+.05*math.sin(t*math.pi)),y+.012*math.sin(t*9),z0+(z1-z0)*t) for t in np.linspace(0,1,9)]; cable(B,pts,r)
        for z in (z0,z1): lathe(B,[(y-.02,.03),(y-.02,.06),(y+.02,.06),(y+.02,.03)],"steel",12,"y",(sg*x,0,z))
def toolbox(p,x,y,z,a,h,b,lid=True):
    box(p,(x,y+h,z),(a,h,b),"paint",bev=.02)
    if lid: box(p,(x,y+2*h-.05,z),(a+.008,.010,b+.008),"dark"); [box(p,(x,y+2*h-.07,z+s*b),(.02,.03,.012),"steel") for s in (-1,1)]
def tools(p,x,y,z0,sg=1):
    """Shovel, axe and crowbar strapped to the deck."""
    cyl(p,(x,y+.03,z0),(x,y+.03,z0+1.0),.016,"wood",8); box(p,(x,y+.03,z0-.12),(.085,.010,.13),"steel",bev=.004)
    cyl(p,(x+.13,y+.03,z0+.02),(x+.13,y+.03,z0+.80),.016,"wood",8); box(p,(x+.13+.05,y+.03,z0+.02),(.09,.014,.05),"steel"); cyl(p,(x-.12,y+.025,z0-.1),(x-.12,y+.025,z0+1.05),.013,"steel",6)
def periscopes(p,x,y,z,r,n,a0,a1,h=.05,w=.075):
    for a in np.radians(np.linspace(a0,a1,n)):
        c=(x+math.sin(a)*r,y,z-math.cos(a)*r); R=rot((0,1,0),-math.degrees(a)); box(p,c,(w,h,.045),"paint",R,.012); f=lambda u,v:tuple(V3(c)+R@V3((u,v,-.047))); quad(p,f(-w*.82,-h*.35),f(w*.82,-h*.35),f(w*.82,h*.65),f(-w*.82,h*.65),"lens",R@V3((0,0,-1)))
def cupola(x,y,z,r,n=7,h=.10,hatchpart=True,open_z=1):
    """Ring of periscopes with a round hatch that opens for boarding."""
    lathe(T,[(y-.02,r+.06),(y+h*.6,r+.05),(y+h,r+.01),(y+h,r-.04)],"paint",32,"y",(x,0,z)); periscopes(T,x,y+h*.72,z,r+.035,n,-150,150 if n>5 else 90)
    p="hatch" if hatchpart else T
    if hatchpart: part("hatch",(x,y+h+.02,z+open_z*r),(1,0,0))
    lathe(p,[(y+h-.01,r-.03),(y+h+.035,r-.04),(y+h+.06,r*.6),(y+h+.065,.002)],"paint",30,"y",(x,0,z),(0,1,0)); lathe(p,[(y+h-.008,r-.03),(y+h-.01,.002)],"dark",24,"y",(x,0,z),(0,-1,0)); box(p,(x,y+h+.08,z-r*.4),(.07,.012,.018),"steel")
def driver(x,y,z,r=.27,sq=False):
    """Hatch the driver leaves through, with three periscopes in front of it."""
    periscopes(B,x,y+.03,z+.06,r+.13,3,-40,40,.045,.085); lathe(B,[(y-.02,r+.05),(y+.03,r+.04),(y+.03,r)],"paint",30,"y",(x,0,z)); lathe(B,[(y+.012,r),(y+.01,.002)],"dark",24,"y",(x,0,z),(0,1,0))
    part("hullhatch",(x,y+.05,z+r),(1,0,0)); lathe("hullhatch",[(y+.025,r),(y+.06,r-.01),(y+.08,r*.7),(y+.085,.002)],"paint",28,"y",(x,0,z),(0,1,0)); lathe("hullhatch",[(y+.026,r),(y+.022,.002)],"dark",28,"y",(x,0,z),(0,-1,0)); box("hullhatch",(x,y+.095,z),(.07,.012,.018),"steel"); part(B)
def smokes(p,x,y,z,n,rows=1,el=25,a0=15,a1=60,r=.042,L=.24,dz=.0,dx=.10):
    """Bank of launch tubes on both sides, fanned out forwards."""
    for sg in (-1,1):
        box(p,(sg*(x+.02),y-.06,z+dz*(n-1)/2),(.07+dx*.1,.03+.05*(rows-1),.05+dz*(n-1)/2),"paint",bev=.01)
        for j in range(rows):
            for i in range(n):
                a=math.radians(a0+(a1-a0)*i/max(1,n-1)); e=math.radians(el+8*j); d=V3((sg*math.sin(a)*math.cos(e),math.sin(e),-math.cos(a)*math.cos(e))); c=V3((sg*(x+dx*.0),y+j*.11,z+i*dz)); q=tuple(c+d*L)
                cyl(p,tuple(c),q,r,"steel",12); cyl(p,tuple(c+d*(L-.01)),tuple(c+d*(L+.006)),r*.8,"bore",10)
def pano(x,y,z,r=.16,h=.42,box_=False):
    """Commander's panoramic sight."""
    part("pano",(x,y,z),(0,1,0)); lathe("pano",[(y-.02,r+.03),(y+.05,r+.02),(y+.07,r*.8),(y+.14,r*.8)],"paint",26,"y",(x,0,z))
    if box_: box("pano",(x,y+.14+h*.42,z),(r*1.05,h*.42,r*1.15),"paint",bev=.03); zf=z-r*1.15-.003
    else: lathe("pano",[(y+.14,r*.85),(y+.17,r),(y+h,r),(y+h+.05,r*.7),(y+h+.06,.002)],"paint",28,"y",(x,0,z)); box("pano",(x,y+.02+h*.72,z-r*.72),(r*.78,h*.22,r*.36),"dark",bev=.01); zf=z-r*1.085
    a,b=y+.02+h*.90,y+.02+h*.55; quad("pano",(x-r*.66,a,zf),(x+r*.66,a,zf),(x+r*.66,b,zf),(x-r*.66,b,zf),"lens",(0,0,-1)); part(T,TP[0],(0,1,0))
TP=[(0,0,0)]
def sightbox(x,y,z,w,h,d,split=True,door=True):
    """Gunner's sight: armoured box with a window to the front."""
    box(T,(x,y+h,z),(w,h,d),"paint",bev=.03); zf=z-d-.003; quad(T,(x-w*.82,y+2*h-.05,zf),(x+w*.82,y+2*h-.05,zf),(x+w*.82,y+.05,zf),(x-w*.82,y+.05,zf),"dark",(0,0,-1))
    k=[(-.78,.10),(.18,.78)] if split else [(-.78,.78)]
    for a,b in k: quad(T,(x+w*a,y+2*h-.07,zf-.002),(x+w*b,y+2*h-.07,zf-.002),(x+w*b,y+.07,zf-.002),(x+w*a,y+.07,zf-.002),"lens",(0,0,-1))
    if door: box(T,(x,y+2*h+.015,z-d*.6),(w+.02,.012,d*.6),"paint")
def rws(x,y,z,big=True,sight=1,ped=.26):
    """Remote weapon station; rises with the gun."""
    lathe(T,[(y-.01,.20),(y+.06,.19),(y+.08,.12),(y+ped-.08,.12)],"paint",26,"y",(x,0,z)); box(T,(x,y+ped-.05,z),(.17,.04,.15),"paint",bev=.02); [box(T,(x+s*.15,y+ped+.06,z),(.022,.12,.09),"paint",bev=.01) for s in (-1,1)]
    P=y+ped+.12; part("rws",(x,P,z),(1,0,0)); L=.95 if big else .70; box("rws",(x,P,z),(.075,.075,.34),"dark",bev=.015); cyl("rws",(x,P+.01,z-.32),(x,P+.01,z-.32-L),.022 if big else .016,"steel",12); cyl("rws",(x,P+.01,z-.32),(x,P+.01,z-.62),.034,"dark",12); cyl("rws",(x,P+.01,z-.28-L),(x,P+.01,z-.36-L),.032,"steel",10)
    box("rws",(x-sight*.28,P-.02,z+.02),(.11,.13,.20),"paint",bev=.02); box("rws",(x+sight*.25,P+.04,z-.05),(.09,.11,.14),"paint",bev=.02); quad("rws",(x+sight*.25-.07,P+.12,z-.193),(x+sight*.25+.07,P+.12,z-.193),(x+sight*.25+.07,P-.02,z-.193),(x+sight*.25-.07,P-.02,z-.193),"lens",(0,0,-1)); part(T,TP[0],(0,1,0))
def pintle(x,y,z,p="rws",big=False,yaw=0,L=.75):
    """Machine gun on a post at a hatch."""
    if p=="rws": part("rws",(x,y+.24,z),(1,0,0))
    cyl(T,(x,y,z),(x,y+.22,z),.025,"steel",10); R=rot((0,1,0),yaw); f=lambda a,b,c:tuple(V3((x,y+.27,z))+R@V3((a,b,c))); box(p,f(0,0,.12),(.045,.055,.24),"dark",R,.01); cyl(p,f(0,.01,-.10),f(0,.01,-.12-L),.020 if big else .014,"steel",10); cyl(p,f(0,.01,-.10),f(0,.01,-.10-L*.55),.032 if big else .024,"dark",10); box(p,f(-.12,-.01,.08),(.065,.08,.12),"paint",R,.01); [cyl(p,f(s*.035,0,.34),f(s*.035,-.02,.46),.012,"dark",6) for s in (-1,1)]
    if p=="rws": part(T,TP[0],(0,1,0))
def basket(z0,z1,hw,y0,y1,bags=True,seed=3,p=T):
    """Open rack of rods with rolled tarpaulins and packs in it."""
    q=[(-hw,z0),(-hw,z1),(hw,z1),(hw,z0)]
    for y in np.linspace(y0,y1,4):
        for a,b in zip(q,q[1:]): cyl(p,(a[0],y,a[1]),(b[0],y,b[1]),.012,"steel",6,cap=False)
    for x in np.linspace(-hw,hw,7): cyl(p,(x,y0,z1),(x,y1,z1),.012,"steel",6,cap=False); cyl(p,(x,y0,z0),(x,y0,z1),.010,"steel",6,cap=False)
    for s in (-1,1):
        for z in np.linspace(z0,z1,3): cyl(p,(s*hw,y0,z),(s*hw,y1,z),.012,"steel",6,cap=False)
    if bags:
        r=np.random.default_rng(seed); x=-hw+.06; m=(z0+z1)/2
        while x<hw-.25:
            w=r.uniform(.14,.30); w=min(w,(hw-.05-x)/2); h=r.uniform(.45,.85)*(y1-y0)/2
            if r.random()<.35: rr=min((z1-z0)*.40,h); lathe(p,[(x,.002),(x+.01,rr*.9),(x+.03,rr),(x+2*w-.03,rr),(x+2*w-.01,rr*.9),(x+2*w,.002)],"canvas",14,"x",(0,y0+rr+.01,m)); [lathe(p,[(x+2*w*k,rr+.008),(x+2*w*k+.03,rr+.008)],"dark",14,"x",(0,y0+rr+.01,m)) for k in (.25,.7)]
            else: box(p,(x+w,y0+h+.01,m),(w,h,(z1-z0)*.40),"canvas",bev=.05); box(p,(x+w,y0+h+.02,m),(.02,h+.002,(z1-z0)*.405),"dark")
            x+=2*w+.03
def antenna(x,y,z,h=1.6,lean=0): cyl(T,(x,y,z),(x,y+.16,z),.038,"dark",12); cyl(T,(x,y+.16,z),(x,y+.24,z),.022,"steel",10); cyl(T,(x,y+.24,z),(x+lean,y+h,z+.05),.010,"dark",6,r2=.004)
def wind(x,y,z): cyl(T,(x,y,z),(x,y+.30,z),.022,"paint",10); lathe(T,[(y+.30,.03),(y+.32,.05),(y+.38,.05),(y+.40,.03),(y+.405,.002)],"dark",14,"y",(x,0,z))
def flag(x,y,z): pass
def trophy(x,y,z,yaw):
    """Active protection: flat radar panel and the box of the interceptors."""
    for sg in (-1,1):
        R=rot((0,1,0),-sg*yaw); c=(sg*x,y,z); box(T,c,(.12,.17,.10),"paint",R,.02); f=lambda a,b,c_=-.103:tuple(V3(c)+R@V3((a,b,c_))); quad(T,f(-.095,-.13),f(.095,-.13),f(.095,.13),f(-.095,.13),"radar",R@V3((0,0,-1)))
def evac(pr,a,b,r):
    """Bore evacuator between z=a (rear) and b."""
    return pr+[(a,pr[-1][1]),(a-.05,r-.02),(a-.09,r),(b+.09,r),(b+.05,r-.02),(b,pr[-1][1])]
def sleeve(pr,a,b,n,r,gap=.03,r1=None):
    """Thermal sleeve of n sections with clamps."""
    r1=r if r1 is None else r1; L=(b-a)/n
    for i in range(n): z=a+L*i; e=z+L; R=r+(r1-r)*(i+.5)/n; pr=pr+[(z,R-.012),(z-.005,R+.010),(z-.045,R+.010),(z-.05,R),(e+.02,R),(e+.005,R-.012)]
    return pr
def barrel(k,pr,bore,ref=True,kind="barrel",depth=.6):
    part("barrel",(0,k.gy,k.gz),(1,0,0)); gun(k.mz,0,k.gy,pr,bore,kind,depth=depth)
    if ref: r=pr[-1][1]; box("barrel",(0,k.gy+r+.025,k.mz+.09),(.028,.030,.06),"dark",bev=.008)
def mantle(k,zf,w,h,pr=None,sl=0.,kind="paint",z0=None):
    """Gun part: the block that moves with the barrel, front face at zf."""
    part("gun",(0,k.gy,k.gz),(1,0,0)); z0=k.gz+.25 if z0 is None else z0; m=(zf+z0)/2; box("gun",(0,k.gy,m),(w,h,(z0-zf)/2),kind,bev=.04)
    if pr: lathe("gun",pr,"rubber",28,"z",(0,k.gy,0))
def coax(x,y,z0,L=.18,r=.024): cyl("gun",(x,y,z0),(x,y,z0-L),r,"dark",12); cyl("gun",(x,y,z0-L),(x,y,z0-L-.004),r*.6,"bore",8)
def seg(O,P,ya,yb,i,sg,a=.03,b=.97,lo=.05,hi=.95):
    """Quad on side i of a turret wall between two outlines, in fractions along and up."""
    p=lambda o,t:(o[i][0]+(o[i+1][0]-o[i][0])*t,o[i][1]+(o[i+1][1]-o[i][1])*t); r=[]
    for t,v in ((a,lo),(b,lo),(b,hi),(a,hi)): q,w=p(O,t),p(P,t); r.append((sg*(q[0]+(w[0]-q[0])*v),ya+(yb-ya)*v,q[1]+(w[1]-q[1])*v))
    dx,dz=O[i+1][0]-O[i][0],O[i+1][1]-O[i][1]; L=math.hypot(dx,dz) or 1; s=(O[i][0]-P[i][0]+O[i+1][0]-P[i+1][0])/2/max(yb-ya,1e-3); return r,(sg*dz/L,s,-dx/L)
def clad(O,P,ya,yb,i,nu,nv,th,kind="era",**k):
    for sg in (-1,1): q,o=seg(O,P,ya,yb,i,sg,**k); plate(T,q,o,nu,nv,th,kind,gap=.010,bev=min(.02,th*.4))
def loft(p,rings,kind="paint",cap=True):
    """Smooth casting: closed rings of (x,y,z), last one closed on top."""
    grid(p,rings,True,kind)
    if cap: c=np.mean(np.array(rings[-1]),0); grid(p,[rings[-1],[tuple(c+(V3(q)-c)*.01) for q in rings[-1]]],True,kind,(0,1,0))
def drum(x,y,z0,z1,r):
    lathe(B,[(z0,.002),(z0+.004,r-.03),(z0,r-.02),(z0+.02,r),(z0+(z1-z0)*.33,r),(z0+(z1-z0)*.34,r+.012),(z0+(z1-z0)*.36,r+.012),(z0+(z1-z0)*.37,r),(z0+(z1-z0)*.66,r),(z0+(z1-z0)*.67,r+.012),(z0+(z1-z0)*.69,r+.012),(z0+(z1-z0)*.70,r),(z1-.02,r),(z1,r-.02),(z1-.004,r-.03),(z1,.002)],"paint",24,"z",(x,y,0))
def spare(p,q,o,n,W=.26):
    """Spare track links bolted to a plate given by its corners a-b (row) d-c."""
    plate(p,q,o,n,1,.045,"track",gap=.012,bev=.012); plate(p,[tuple(bil(q,u,v)+V3(o)/np.linalg.norm(o)*.045) for u,v in ((.02,.30),(.98,.30),(.98,.70),(.02,.70))],o,n,1,.02,"steel",gap=.03,bev=.006)
FLAT.update(wood=(128,96,58),canvas=(104,98,70),radar=(58,62,60),chain=(74,72,68))
def label2(n): return label(str(n))
def pixel(cols,th,q=.11,seed=0.):
    """Digital camouflage: list of colours, thresholds between them."""
    def f(c,pt,k,X,Y,Z,ax,Ny):
        if k not in("paint","era","tube"): return c
        x,y,z=np.floor(X/q),np.floor(Y/q),np.floor(Z/q); h=np.sin(x*12.99+y*78.2+z*37.7+seed)*43758.5; h=h-np.floor(h); a=np.sin(x*.55+y*.4+seed)+np.sin(z*.62+y*.8+seed*2)+.9*(h-.5)*2
        m=np.clip(c.mean(-1,keepdims=True)/PIXB[0],.72,1.3); o=np.ones(c.shape)*np.array(cols[0],float)
        for t,col in zip(th,cols[1:]): o=np.where(((a>t) if t>0 else (a<t))[...,None],np.array(col,float),o)
        return o*m
    return f
PIXB=[100.]
def paint(id,green,second,dark,scale=1.,cover=(.32,.62),rim=None,extra=None,dust=(112,100,76),gun_=None,marks=(),plain=()):
    """marks: (part, text, z centre, width, y top, height, min |x|, colour)."""
    PIXB[0]=np.mean(green); P0=make_painter(green,second,dark,scale,cover,rim or green,None,extra,dust,plain); L=[(m,label(m[1])) for m in marks]; G=np.array(gun_ or green,float)
    def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
        c=P0(g,k,X,Y,Z,ax,Ny,U,V,px)
        if g["part"]=="barrel" and k=="barrel": c=np.ones(c.shape)*G*(1+.05*wave(X,Y,Z,14,24,2.7))[...,None]+np.random.default_rng(3).normal(0,1.5,X.shape)[...,None]
        if k=="canvas": c=c*(.92+.16*np.clip(.5+.5*wave(X,Y,Z,2,12,9),0,1))[...,None]
        for (pp,tx,zc,wd,yt,ht,mx,col),im in L:
            if g["part"]==pp and k in("paint","era"): c=stamp(c,(np.where(X>0,-1,1)*(Z-zc)+wd/2)/wd,(yt-Y)/ht,(ax>mx)&(np.abs(Ny)<.75),im,col,.85)
        return c
    painter.marks=list(marks); M.finish(id,painter)
