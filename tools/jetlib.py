# -*- coding: utf-8 -*-
"""Aircraft from a page of numbers: chined bodies, nacelles, wings with their moving parts, gear, canopies, stores and paint.
s = distance from the nose tip, x = half span, y over the wing plane. Parts are named the way MeshRenderer expects them."""
from hardlib import *
from PIL import ImageFilter
ROOT=os.path.dirname(os.path.abspath(__file__))
FONT="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
def start(cg,wl,tex=2048): M.CG_S,M.WL,M.TEX=cg,wl,tex
def ground(): return -M.WL
def se(c,e): return math.copysign(abs(c)**(2/e),c)
zero=lambda x:0.; one=lambda x:1.
SIDES=((-1,"l"),(1,"r"))
def span_(tab,n=None,extra=()):              # stations: the given ones and as many between as the curve needs
    s=sorted(set([t[0] for t in tab])|set(extra)); o=[]
    for a,b in zip(s,s[1:]):
        k=max(1,int(math.ceil((b-a)/(n or 1.0)))); o+=[a+(b-a)*i/k for i in range(k)]
    return o+[s[-1]]
class Body:
    """rows: (s, half width, height of the chine, top, bottom, roundness above, roundness below); 1 = wedge, 2 = ellipse, 4 = box. cx moves it sideways."""
    def __init__(b,p,rows,step=.8,n=18,kinds=("top","belly"),cx=0.,den=1.1,build=True,extra=(),hole=None):
        b.f=[smooth([(r[0],r[i]) for r in rows]) for i in range(1,7)]; b.cx=cx; b.s0,b.s1=rows[0][0],rows[-1][0]
        if not build: return
        part(p); ss=span_(rows,step,extra); th=[math.pi*(1-k/n) for k in range(n+1)]
        for up,kd in ((1,kinds[0]),(0,kinds[1])):
            R=[]
            for s in ss:
                w,yc,t,bo,eu,el=[f(s) for f in b.f]; h=(t-yc) if up else (bo-yc); e=eu if up else el
                R.append([P(cx+w*se(math.cos(a),e),yc+h*se(math.sin(a),e),s) for a in th])
            grid(p,R,out=(0,1 if up else -1,0),kind=kd,den=den,hole=hole(ss,th,up) if hole else None)
    def half(b,s): return b.f[0](s)
    def y(b,x,s,up=True):
        w,yc,t,bo,eu,el=[f(s) for f in b.f]; e=eu if up else el; q=min(1.,abs(x-b.cx)/max(w,1e-6)); return yc+((t-yc) if up else (bo-yc))*max(0,1-q**e)**(1/e)
def pod(p,rows,n=28,kind="nac",step=.8,rake=None,fade=1.5,den=1.,flip=1,extra=(),phase=.5):
    """closed loft: (s, x, y, half width, height up, height down, roundness); rake(u,v) shifts the mouth, u v = -1..1. Returns rib(s, inset)."""
    f=[smooth([(r[0],r[i]) for r in rows]) for i in range(1,7)]; s0=rows[0][0]; part(p) if p not in PARTS else 0
    def rib(s,inset=0.,at=None):
        x,y,w,hu,hd,e=[g(s) for g in f]; r=[]; k0=max(0,1-(s-s0)/fade) if rake else 0
        for k in range(n):
            a=2*math.pi*(k+phase)/n; u,v=se(math.cos(a),e),se(math.sin(a),e); r.append(P(flip*(x+u*(w-inset)),y+v*((hu if v>0 else hd)-inset),(s if at is None else at)+(k0*rake(u,v) if rake else 0)))
        return r
    grid(p,[rib(s) for s in span_(rows,step,extra)],True,kind,den=den); return rib
def mouth(p,rib,s,t=.045,depth=2.4,fan=.62,lipkind="lip",den=.5):
    """lip, dark duct and the face of the fan"""
    grid(p,[rib(s),rib(s,t)],True,lipkind,(0,0,-1)); grid(p,[rib(s+q*depth,t+q*.10) for q in (0,.12,.35,.65,1)],True,"duct","in",den); R=np.array(rib(s+depth*.98,t+.10)); q=R.mean(0); grid(p,[[tuple(x) for x in q+(R-q)*k] for k in (1,.30)],True,"fan",(0,0,-1)); grid(p,[[tuple(x+np.array((0,0,z))) for x in q+(R-q)*k] for k,z in ((.30,0),(.22,-.10),(.02,-.22))],True,"metal")
# ------------------------------------------------------------------ lifting surfaces
def edges(le,te): a=lambda T:(lambda x:float(np.interp(x,[q[0] for q in T],[q[1] for q in T]))); L,R=a(le),a(te); return lambda x:(L(x),R(x))
def panel(name,prof,xs,fa,fb,m=8,tc=.045,kt="top",kb="belly",y=zero,caps=True,den=1.):
    U,L=[],[]; sg=1 if xs[-1]>0 else -1; tcf=tc if callable(tc) else (lambda x:tc)
    for x in xs:
        l,t=prof(abs(x)); c=max(t-l,1e-3); a,b=fa(abs(x)),fb(abs(x)); fs=[a+(b-a)*(1-math.cos(math.pi*i/m))/2 for i in range(m+1)]; q=tcf(abs(x))
        U.append([P(x,y(abs(x))+M.T(f)*q*c*.5+.004,l+c*f) for f in fs]); L.append([P(x,y(abs(x))-M.T(f)*q*c*.5-.004,l+c*f) for f in fs])
    grid(name,U,out=(0,1,0),kind=kt,den=den); grid(name,L,out=(0,-1,0),kind=kb,den=den)
    if caps:
        for A0,B0,o in ((U[0],L[0],(-sg,0,0)),(U[-1],L[-1],(sg,0,0)),([r[0] for r in U],[r[0] for r in L],(0,0,-1)),([r[-1] for r in U],[r[-1] for r in L],(0,0,1))): grid(name,[A0,B0],out=o,kind="edge")
def lifting(main,sg,d,prof,x0,x1,dev=(),y=zero,tc=.045,m=10,dx=.9,kt="top",kb="belly",den=1.,gap=.012):
    """dev: (part, from x, to x, 'l' or 't' edge, chord there and there). Builds the fixed wing round them."""
    part(main+"_"+d) if main+"_"+d not in PARTS else 0
    cl=lambda x:prof(x)[1]-prof(x)[0]; cut=sorted({x0,x1}|{q for v in dev for q in v[1:3]})
    fr=lambda v:(lambda x:float(np.interp(x,v[1:3],v[4:6]))/cl(x))
    for a,b in zip(cut,cut[1:]):
        if b-a<1e-4: continue
        L=[v for v in dev if v[3]=="l" and v[1]<=a+1e-6 and v[2]>=b-1e-6]; R=[v for v in dev if v[3]=="t" and v[1]<=a+1e-6 and v[2]>=b-1e-6]
        fa=fr(L[0]) if L else zero; fb=(lambda g:(lambda x:1-g(x)))(fr(R[0])) if R else one
        k=max(2,int(math.ceil((b-a)/dx))+1); panel(main+"_"+d,prof,[sg*x for x in np.linspace(a,b,k)],fa,fb,m if not(L or R) else m-2,tc,kt,kb,y,den=den)
    for v in dev:
        n,a,b,e=v[:4]; g=fr(v); hf=g if e=="l" else (lambda x:1-g(x)); q=[np.array(P(sg*x,y(x),prof(x)[0]+hf(x)*cl(x))) for x in (a,b)]; ax=q[1]-q[0]
        part(n+"_"+d,tuple(q[0]),tuple(ax if ax[0]>0 else -ax)); k=max(2,int(math.ceil((b-a)/dx))+1); xs=[sg*x for x in np.linspace(a+gap,b-gap,k)]
        panel(n+"_"+d,prof,xs,zero if e=="l" else (lambda x:hf(x)+.002),(lambda x:hf(x)-.002) if e=="l" else one,4,tc,kt,kb,y,den=den)
def fin(sg,d,x,y,cant,prof,hs,rud=None,tc=.055,name="tail",rname="rudder",pivot=None,kind="fin",m=10,tip=None):
    """canted fin; prof(h) -> (leading edge, trailing edge); rud = (from h, to h, chord fraction)"""
    k=math.radians(cant); up=np.array((sg*math.sin(k),math.cos(k),0)); nv=np.array((sg*math.cos(k),-math.sin(k),0)) if sg else np.array((1.,0,0)); up=up if sg else np.array((0,1.,0)); base=np.array(P(sg*x,y,0)); sfx="_"+d if d else ""
    def row(h): l,t=prof(h); return (tuple(base+up*h+np.array((0,0,l))),t-l,tuple(nv))
    n=name+sfx; part(n,tuple(base+up*0+np.array((0,0,pivot))) if pivot else None,tuple(up) if pivot else (1,0,0))
    if not rud: surface(n,[row(h) for h in hs],0,1,m,kind,kind,tc=tc); return
    a,b,f=rud; lo=[h for h in hs if h<a-1e-6]+[a]; mid=[a]+[h for h in hs if a+1e-6<h<b-1e-6]+[b]; hi=[b]+[h for h in hs if h>b+1e-6]
    if len(lo)>1: surface(n,[row(h) for h in lo],0,1,m,kind,kind,tc=tc)
    surface(n,[row(h) for h in mid],0,f,m-1,kind,kind,tc=tc)
    if len(hi)>1: surface(n,[row(h) for h in hi],0,1,m,kind,kind,tc=tc)
    at=lambda h:base+up*h+np.array((0,0,prof(h)[0]+f*(prof(h)[1]-prof(h)[0]))); part(rname+sfx,tuple(at(a)),tuple(at(b)-at(a))); e=(b-a)*.008; surface(rname+sfx,[row(h) for h in [a+e]+mid[1:-1]+[b-e]],f+.003,1,5,kind,kind,tc=tc)
# ------------------------------------------------------------------ engines
def ring(x,y,s,r,n=30,ser=0.,ph=0.): return [P(x+math.cos(2*math.pi*(k+ph)/n)*r,y+math.sin(2*math.pi*(k+ph)/n)*r,s+(ser if k%2 else 0)) for k in range(n)]
def nozzle(d,x,y,s0,L,R0,R1,flame=True,ser=.08,n=30,name="nozzle",col="nozzle",len_=3.6):
    """round petals, s0 = where they begin"""
    sfx="_"+d if d else ""; z=part(name+sfx,P(x,y,s0)); R=lambda s,r,q=0.:ring(x,y,s,r,n,q)
    grid(z,[R(s0-.05,R0*.97),R(s0+.2*L,R0),R(s0+.5*L,R0*.96),R(s0+.8*L,R0*.35+R1*.65),R(s0+L,R1,ser)],True,col,den=1.6); grid(z,[R(s0+L,R1,ser),R(s0+L*.99,R1*.94),R(s0+.55*L,R1*.80),R(s0+.25*L,R0*.80),R(s0,R0*.80)],True,"hot","in")
    grid(z,[R(s0+.01,R0*.80),R(s0+.01,.02)],True,"burner",(0,0,1))
    if flame: f=part("flame"+sfx,P(x,y,s0)); grid(f,[ring(x,y,s,r,16) for s,r in ((s0+.3*L,R1*.72),(s0+L,R1*.80),(s0+L+len_*.28,R1*.66),(s0+L+len_*.62,R1*.42),(s0+L+len_,.02))],True,"flame")
def flat_nozzle(d,x,y,s0,L,w,h,flame=True,wedge=.35,len_=3.8,name="nozzle"):
    """two-dimensional nozzle: a box whose upper and lower lips are wedges"""
    z=part(name+"_"+d,P(x,y,s0)); sg=1
    def lip(up):
        q=1 if up else -1; T=[[P(x+u*w,y+q*h,s0-.05) for u in np.linspace(-1,1,7)],[P(x+u*w,y+q*h*.98,s0+.45*L) for u in np.linspace(-1,1,7)],[P(x+u*w,y+q*h*wedge*1.06,s0+L*(.86+.14*(1-abs(u)))) for u in np.linspace(-1,1,7)]]
        I=[[P(x+u*w*.96,y+q*h*.80,s0+.02) for u in np.linspace(-1,1,7)],[P(x+u*w*.96,y+q*h*.72,s0+.45*L) for u in np.linspace(-1,1,7)],[P(x+u*w,y+q*h*wedge,s0+L*(.86+.14*(1-abs(u)))) for u in np.linspace(-1,1,7)]]
        grid(z,T,out=(0,q,0),kind="nozzle",den=1.6); grid(z,I,out=(0,-q,0),kind="hot"); grid(z,[T[-1],I[-1]],out=(0,0,1),kind="edge")
    lip(True); lip(False)
    for q in (-1,1): quad(z,P(x+q*w,y+h,s0-.05),P(x+q*w,y+h*.98,s0+.45*L),P(x+q*w,y-h*.98,s0+.45*L),P(x+q*w,y-h,s0-.05),"nozzle",(q,0,0)); quad(z,P(x+q*w,y+h*.98,s0+.45*L),P(x+q*w,y+h*wedge,s0+.87*L),P(x+q*w,y-h*wedge,s0+.87*L),P(x+q*w,y-h*.98,s0+.45*L),"nozzle",(q,0,0)); quad(z,P(x+q*w*.96,y+h*.8,s0),P(x+q*w*.96,y+h*.4,s0+.86*L),P(x+q*w*.96,y-h*.4,s0+.86*L),P(x+q*w*.96,y-h*.8,s0),"hot",(-q,0,0))
    quad(z,P(x-w*.96,y+h*.8,s0+.02),P(x+w*.96,y+h*.8,s0+.02),P(x+w*.96,y-h*.8,s0+.02),P(x-w*.96,y-h*.8,s0+.02),"burner",(0,0,1))
    if flame:
        f=part("flame_"+d,P(x,y,s0)); E=lambda s,a,b:[P(x+math.cos(2*math.pi*k/16)*a,y+math.sin(2*math.pi*k/16)*b,s) for k in range(16)]; grid(f,[E(s0+.6*L,w*.8,h*.4),E(s0+L,w*.82,h*.36),E(s0+L+len_*.3,w*.66,h*.36),E(s0+L+len_*.65,w*.4,h*.26),E(s0+L+len_,.02,.02)],True,"flame")
# ------------------------------------------------------------------ canopy and cockpit
COCK={}
class Canopy:
    """rows (s, half width, top); sill(x, s) gives the skin it stands on. split: windscreen ends; glass_end: metal from there."""
    def __init__(c,rows,sill,split,glass_end=None,n=18,e=.86,sink=.05,one_piece=False,frames=(),frame="frame",slide=None,fr=.035,steps=6,name="canopy"):
        c.W=smooth([(r[0],r[1]) for r in rows]); c.T=smooth([(r[0],r[2]) for r in rows]); c.sill=sill; c.e=e; c.n=n; c.sink=sink; a,b=rows[0][0],rows[-1][0]; g=glass_end or b
        def fill(p,x,y): S=np.linspace(x,y,max(3,int((y-x)/.22)+1)); return S
        if one_piece: part(name,slide); grid(name,[c.rib(s) for s in fill(0,a,g)],kind="glass",out=(0,1,0),den=1.5)
        else:
            part("windscreen"); grid("windscreen",[c.rib(s) for s in fill(0,a,split)],kind="glass",out=(0,1,0),den=1.5); part(name,slide); grid(name,[c.rib(s) for s in fill(0,split,g)],kind="glass",out=(0,1,0),den=1.5)
            part("frame"); grid("frame",[c.rib(s,.014) for s in (split-fr,split+.003)],kind=frame,out=(0,1,0)); grid("frame",[c.rib(split-fr,.014),c.rib(split-fr,-.012)],kind=frame,out=(0,0,-1)); grid(name,[c.rib(s,.014) for s in (split+.008,split+fr)],kind=frame,out=(0,1,0))
        for s in frames: grid(name,[c.rib(q,.012) for q in (s-fr*.6,s+fr*.6)],kind=frame,out=(0,1,0))
        if g<b: grid(name,[c.rib(s,.006) for s in fill(0,g,b)],kind="top",out=(0,1,0)); grid(name,[c.rib(s,.012) for s in (g-.05,g+.02)],kind=frame,out=(0,1,0))
        c.a,c.b,c.split,c.g=a,b,split,g
    def rib(c,s,o=0.):
        w=c.W(s)+o; b=c.sill(w,s)-c.sink; return [P(-math.cos(math.pi*k/c.n)*w,b+math.sin(math.pi*k/c.n)**c.e*(c.T(s)+o-b),s) for k in range(c.n+1)]
    def cockpit(c,key,eye_s,eye_y,end,**k):
        """what gen_cabins.jet needs: the outline of the sill and its height, metres above ground / behind the CG"""
        zs=np.linspace(c.a+.06,end,12); W=[[round(float(s-M.CG_S),3),round(float(max(.06,c.W(s)-.035)),3)] for s in zs]; Y=[[round(float(s-M.CG_S),3),round(float(M.WL+c.sill(c.W(s),s)-.02),3)] for s in zs]
        f=ROOT+"/cockpits.json"; j=json.load(open(f)) if os.path.exists(f) else {}; e=eye_s-M.CG_S; j[key]=dict(E=[0,round(M.WL+eye_y,3),round(e,3)],W=W,Y=Y,**k); json.dump(j,open(f,"w"),indent=0,sort_keys=True)
# ------------------------------------------------------------------ gear: legs fold back (or forward) through ninety degrees
def nose_gear(s,y,R=.35,w=.11,twin=.22,door=.30,L=(-1.1,.5),body=None,lean=0.,lamp=True,r=.08):
    G=ground(); g=part("gear_nose",P(0,y,s)); tube(g,(0,y,s),(0,(y+G+R)/2,s+lean*.5),r*1.1); tube(g,(0,(y+G+R)/2+.1,s+lean*.5),(0,G+R,s+lean),r*.72,"chrome"); tube(g,(-twin-w*.4,G+R,s+lean),(twin+w*.4,G+R,s+lean),r*.55); tube(g,(0,(y+G+R)/2+.12,s-.03),(0,y+.02,s-.85),r*.5)
    tube(g,(0,(y+G+R)/2,s+.08),(0,(y+G+R)/2-.18,s+.22),r*.3); tube(g,(0,(y+G+R)/2-.18,s+.22),(0,G+R+.05,s+lean+.05),r*.3)
    if lamp: slab(g,(0,(y+G+R)/2+.25,s-.11),(.11,.07,.035),"lamp"); slab(g,(0,(y+G+R)/2+.08,s-.10),(.07,.045,.03),"lamp")
    q=part("wheel_nose",P(0,G+R,s+lean)); [wheel(q,x,s+lean,R,w) for x in ((-twin,twin) if twin else (0,))]
    if body:
        for sg,d in SIDES:
            n=part("noseDoor_"+d,P(sg*door,body.y(door,s,False),s),(0,0,1)); grid(n,[[P(sg*x,body.y(x,z,False)-.012,z) for x in np.linspace(.01,door,4)] for z in np.linspace(s+L[0],s+L[1],6)],kind="belly",out=(0,-1,0))
def main_gear(sg,d,x,s,y,R=.48,w=.17,foot=None,door=None,r=.11,rows=1,pitch=1.,twin=None,brace=.9):
    """foot: where the wheel stands (half width); rows of wheels one behind another; twin: half distance of a pair"""
    G=ground(); fx=foot or x; mid=(y+G+R)/2; g=part("gear_"+d,P(sg*x,y,s)); tube(g,(sg*x,y+.05,s),(sg*(x*.4+fx*.6),mid,s+.03),r); tube(g,(sg*(x*.4+fx*.6),mid+.08,s+.03),(sg*fx,G+R,s+.05),r*.7,"chrome")
    tube(g,(sg*(x*.5+fx*.5),mid+.1,s),(sg*x,y,s-brace),r*.45); tube(g,(sg*fx,mid-.1,s+.12),(sg*fx,mid-.35,s+.26),r*.3); tube(g,(sg*fx,mid-.35,s+.26),(sg*fx,G+R+.05,s+.08),r*.3)
    off=(twin or 0); z0=s+.05-(rows-1)*pitch/2; names=["wheel_"+d] if rows==1 else ["wheel%s_%s"%(c,d) for c in "ABC"[:rows]]
    if rows>1: tube(g,(sg*fx,G+R,z0),(sg*fx,G+R,z0+(rows-1)*pitch),r*.6)
    for i,n in enumerate(names):
        z=z0+i*pitch; q=part(n,P(sg*fx,G+R,z)); tube(g,(sg*fx-off-w*.5,G+R,z),(sg*fx+off+w*.5,G+R,z),r*.5)
        for o in ((-off,off) if twin else ((sg*w*1.1,) if not foot else (0,))): wheel(q,sg*fx+o,z,R,w)
    if door:
        a,b,s0,s1,yy=door; n=part("mainDoor_"+d,P(sg*b,yy,(s0+s1)/2),(0,0,1)); grid(n,[[P(sg*q,yy-.012-.02*abs(b-q),z) for q in np.linspace(a,b,3)] for z in np.linspace(s0,s1,4)],kind="belly",out=(0,-1,0))
# ------------------------------------------------------------------ stores
def missile(nm,x,y,s,L,r,fins=((.62,.10,.7,.35),(.90,.22,.32,.18)),col="msl",n=14,tip=.35,rail=None):
    """fins: (where, height, chord at the root, sweep), where in shares of the length; chords in metres"""
    part(nm) if nm not in PARTS else 0; c=P(x,y,s); lathe(nm,[(0,.003),(.10*tip*L,r*.45),(.22*tip*L,r*.78),(.42*tip*L,r),(L*.97,r),(L,.8*r),(L+.004,.003)],col,n,"z",c)
    for z,h,w,sw in fins:
        z*=L
        for q in range(4):
            b=math.radians(45+90*q); cc,sn=math.cos(b),math.sin(b); quad(nm,*[P(x+cc*R,y+sn*R,s+zz) for R,zz in ((r*.9,z),(r+h,z+sw),(r+h,z+w),(r*.9,z+w))],col,(-sn,cc,0))
def pylon(p,x,y,s,h,L,w=.045,kind="skin"): box(p,P(x,y,s),(w,h,L/2),kind,bev=.02)
def tank(p,x,y,s,L,r,kind="skin",n=16): lathe(p,[(0,.004),(.06*L,r*.42),(.16*L,r*.78),(.30*L,r),(.66*L,r),(.84*L,r*.72),(.95*L,r*.34),(L,.004)],kind,n,"z",P(x,y,s))
def rocket_pod(p,x,y,s,L,r,kind="podk"): cyl(p,P(x,y,s),P(x,y,s+L),r,kind,16); lathe(p,[(0,r*.96),(.002,r*.9)],"holes",16,"z",P(x,y,s-.004))
# ------------------------------------------------------------------ badges, 0..1 squares with alpha
def _img(w,h): i=Image.new("RGBA",(w,h),(0,0,0,0)); return i,ImageDraw.Draw(i)
def _star(d,c,r,col,ph=-90): d.polygon([(c[0]+math.cos(math.radians(ph+36*k))*r*(1 if k%2==0 else .382),c[1]+math.sin(math.radians(ph+36*k))*r*(1 if k%2==0 else .382)) for k in range(10)],fill=col)
def ru_star():
    i,d=_img(256,256)
    for r,c in ((126,(40,70,150)),(112,(238,238,238)),(88,(204,28,34))): _star(d,(128,134),r,c+(255,))
    return i
def cn_star():
    i,d=_img(320,256); d.rectangle((0,106,320,160),fill=(214,170,40,255)); d.rectangle((0,114,320,152),fill=(204,28,34,255))
    for r,c in ((122,(214,170,40)),(106,(204,28,34))): _star(d,(160,136),r,c+(255,))
    return i
def us_grey(c=(96,102,110)):
    i,d=_img(380,200); k=c+(255,); d.rectangle((6,72,374,128),outline=k,width=9); d.ellipse((92,2,288,198),fill=k); _star(d,(190,106),92,(0,0,0,0)); return i
def cocarde(a=(24,52,120),b=(236,236,236),c=(200,28,40),rim=(214,190,60)):
    i,d=_img(256,256); [d.ellipse((128-r,128-r,128+r,128+r),fill=q+(255,)) for r,q in ((126,rim),(118,c),(80,b),(42,a))]; return i
def raf(): return cocarde((190,30,40),(236,236,236),(24,44,110),(24,44,110))
def kreuz(c=(26,28,30),e=(232,232,232)):
    i,d=_img(256,256)
    for g,k in ((0,e),(10,c)):
        for r in range(4):
            q=[(128-44+g,8+g),(128+44-g,8+g),(128+22-g*.6,106),(128-22+g*.6,106)]; a=math.radians(90*r); d.polygon([(128+(x-128)*math.cos(a)-(y-128)*math.sin(a),128+(x-128)*math.sin(a)+(y-128)*math.cos(a)) for x,y in q],fill=k+(255,))
        d.rectangle((128-24+g*.6,128-24+g*.6,128+24-g*.6,128+24-g*.6),fill=k+(255,))
    return i
def text(t,col=(230,230,230),size=120,stroke=0,edge=(20,20,20)):
    f=ImageFont.truetype(FONT,size); b=f.getbbox(t,stroke_width=stroke); i,d=_img(b[2]-b[0]+8,b[3]-b[1]+8); d.text((4-b[0],4-b[1]),t,col+(255,),font=f,stroke_width=stroke,stroke_fill=edge+(255,)); return i
def flag(rows,vertical=False):
    i,d=_img(180,120); n=len(rows)
    for k,c in enumerate(rows): d.rectangle((k*180//n,0,(k+1)*180//n,120) if vertical else (0,k*120//n,180,(k+1)*120//n),fill=c+(255,))
    return i
def monolith(col=(214,40,44)):
    """the hexagon of the arsenal"""
    i,d=_img(256,256); H=lambda r:[(128+math.cos(math.radians(60*k+30))*r,128+math.sin(math.radians(60*k+30))*r) for k in range(6)]; d.polygon(H(124),fill=col+(255,)); d.polygon(H(98),fill=(0,0,0,0)); d.polygon([(128-46,176),(128-46,84),(128,130),(128+46,84),(128+46,176),(128+22,176),(128+22,138),(128,162),(128-22,138),(128-22,176)],fill=col+(255,)); return i
def letters(key,L,on=("top","belly","skin","fin")):
    """Words for pixel.py on both sides of a machine: part, text, place along it and height (as the mesh has them), size of one dot, colour, from how far off the middle."""
    os.makedirs("/tmp/raw",exist_ok=True); json.dump(dict(signs={},on=list(on),marks=[dict(t=t,i=2,j=1,n=0,sg=g,x=z,y=y,h=5*e,turn=False,fl=-g,up=1,col=list(c),e=e,part=p,min=q) for p,t,z,y,e,c,q in L for g in (-1,1)]),open("/tmp/raw/%s.words.json"%key,"w"),ensure_ascii=False)
class Marks:
    def __init__(m): m.l=[]
    def add(m,img,where,c,w,h=None,parts=None,kinds=None,test=None,sides=(-1,1),a=1.,turn=0):
        """where: 'top' (x, s), 'bottom', 'side' (s, y); c = centre there; w = width in metres. The side ones read from left to right on both sides."""
        if turn: img=img.rotate(turn,expand=True)
        A=np.asarray(img).astype(float); h=h or w*A.shape[0]/A.shape[1]; m.l.append((A,where,c,w,h,parts,kinds,test,sides,a))
    def put(m,c,g,k,X,Y,Z,Ny,Nx=None):
        p=g["part"]
        for A,where,ct,w,h,parts,kinds,test,sides,al in m.l:
            if where=="side" and k=="fin" and abs(g["N"][...,0].mean())<.3: continue
            if parts and not any(p==q or q.endswith("*") and p.startswith(q[:-1]) for q in parts) or kinds and k not in kinds: continue
            sd=np.sign(X); face=np.sign(g["N"][...,0].mean()) if k=="fin" else np.where(X<0,-1,1); ok=np.isin(sd,sides)|(sides==(0,))
            if where=="side": u=(Z-ct[0])/w*-face+.5; v=.5-(Y-ct[1])/h
            else:
                f=1 if where=="top" else -1; ok&=(Ny*f>.2); u=(X-np.where(X<0,-1,1)*abs(ct[0]))/w*f+.5 if ct[0] else X/w*f+.5; v=(Z-ct[1])/h+.5
            ok&=(u>0)&(u<1)&(v>0)&(v<1)
            if test: ok&=test(X,Y,Z)
            if not ok.any(): continue
            q=A[np.clip((v*A.shape[0]).astype(int),0,A.shape[0]-1),np.clip((u*A.shape[1]).astype(int),0,A.shape[1]-1)]; t=(q[...,3:]/255*al)*ok[...,None]; c=c*(1-t)+q[...,:3]*t
        return c
FLAT=dict(dash=(38,40,44),metal=(168,172,176),chrome=(222,226,230),lip=(92,98,108),duct=(34,36,41),edge=(60,64,70),seat=(50,54,52),irst=(34,40,58),tyre=(38,38,40),hub=(120,126,128),lamp=(250,246,220),frame=(38,42,50),burner=(120,66,40),fan=(26,28,32),
    msl=(222,224,222),bomb=(96,104,92),holes=(22,22,24),podk=(118,124,120),dark=(34,36,38),lamp_r=(200,40,36),lamp_g=(40,170,80),gun=(56,58,60),bay=(206,210,204),black=(20,21,23))
def noise3(X,Z,s,seed=0):
    """soft blotches, the same on both sides of a seam"""
    r=np.random.default_rng(seed); o=0.
    for k in range(7): a,b,p,q=r.uniform(-1,1),r.uniform(-1,1),r.uniform(0,6.3),r.uniform(.6,1.7); o=o+np.sin((X*a+Z*b)*2*math.pi/s*q+p)
    return o/7
def painter(top,belly,lines=(),butts=(),fin_lines=(),marks=None,nose=None,camo=None,flat=None,glass=((84,80,60),(150,146,118)),lead=None,hot=None,wear=1.,dark=.62,split=None,after=None,edge=.6,flame=((190,205,255),(255,120,40)),nozzle=((140,136,132),(86,76,72)),fin=None,nbutt=None):
    """camo(X,Y,Z,Ny,part,kind) -> colour or None; nose = (station, colour); hot = station behind which soot begins; split = height that parts top from belly on side skins"""
    F={**FLAT,**(flat or {})}; top,belly=np.array(top,float),np.array(belly,float)
    def f(g,k,X,Y,Z,ax,Ny,U,V,px):
        r=np.random.default_rng(int(abs(g["G"]).sum()*100)%2**31); p=g["part"]
        if k in("top","belly","skin","nac","fin"):
            c=np.ones(X.shape+(3,))*(belly if k=="belly" else top)
            if k in("skin","nac") and split is not None: q=np.clip((split-Y)*14+.5,0,1)[...,None]; c=c*(1-q)+belly*q
            if fin is not None and k=="fin": c[:]=fin
            if camo is not None:
                q=camo(X,Y,Z,Ny,p,k)
                if q is not None: c=q*1.
            # panels never fade alike
            ci=np.floor(Z/1.35).astype(int)*7919+np.floor((ax if k!="fin" else Y)/.95).astype(int)*104729; c=c*(1+wear*.030*(np.sin(ci*12.9898)*43758.5453%1-.5)*2)[...,None]
            c=c*(1+wear*(.045*noise3(X,Z,3.1,3)+.030*noise3(Y*1.7+X,Z,1.1,5)))[...,None]
            ln=np.zeros(X.shape,bool); rv=np.zeros(X.shape,bool); q0=max(px,.009)
            if k!="fin":
                for q in lines: a=np.abs(Z-q); ln|=a<q0; rv|=(np.abs(a-.05)<q0*.8)&((np.where(np.abs(Ny)>.5,X,Y)*14)%1<.32)
                for q in butts: a=np.abs(ax-q); b=(Z>(nbutt or 0)); ln|=(a<q0)&b&(np.abs(Ny)>.25)
            else:
                for q in fin_lines: ln|=np.abs(Y-q)<q0
                for q in lines[::2]: ln|=np.abs(Z-q)<q0
            c=np.where(ln[...,None],c*dark,c); c=np.where(rv[...,None],c*.86,c)
            if nose and p in("body","nosecone"): n=np.clip((nose[0]-Z)*40,0,1)[...,None]; c=c*(1-n)+np.array(nose[1],float)*n
            if lead is not None and any(p.startswith(q) for q in("wing","lef","tail","stab","canard")): c=np.where((U<.05)[...,None]&False,c,c)
            if hot is not None: c=c*(1-.34*np.clip((Z-hot)/1.6,0,1)*(ax<2.4))[...,None]
            if marks: c=marks.put(c,g,k,X,Y,Z,Ny)
            e=(np.minimum(U,1-U)*g["w"]<.014)|(np.minimum(V,1-V)*g["h"]<.014)
            if any(p.startswith(q) for q in("wing","lef","flap","ail","can","stab","nosed","noseD","mainD","rudd","tail","elev","slat","bay","brake","spoil","ramp","door")): c=np.where(e[...,None],c*edge,c)
            c=c+r.normal(0,1.0,X.shape)[...,None]
            if after: c=after(c,g,k,X,Y,Z,ax,Ny,U,V,px)
            return c
        if k=="glass": t=np.clip(Ny*.5+.5,0,1)[...,None]; return np.array(glass[0],float)*(1-t)+np.array(glass[1],float)*t
        if k in("nozzle","hot"):
            t=V if g["w"]>0 else U; t=np.clip(t,0,1)[...,None]; c=np.array(nozzle[0],float)*(1-t)+np.array(nozzle[1],float)*t; c=c*np.where(np.abs((U*30)%1-.5)>.44,.55,1.)[...,None]*np.where(np.abs((V*4)%1-.5)>.485,.6,1.)[...,None]; return (c*.40 if k=="hot" else c)+r.normal(0,1.2,X.shape)[...,None]
        if k=="flame": t=np.clip(V,0,1)[...,None]; return np.array(flame[0],float)*(1-t)+np.array(flame[1],float)*t
        c=np.ones(X.shape+(3,))*np.array(F[k],float)
        if k=="duct": c=c*np.clip(1.15-1.1*V,.10,1)[...,None]
        if k=="fan": c=c*np.where(((U*22)%1)<.5,1.5,.8)[...,None]
        if k=="tyre": c=c*np.where(np.abs((V*9)%1-.5)<.08,.6,1.)[...,None]
        if k=="holes": a=((np.cos(U*2*math.pi*8)>.2)&(np.abs(V-.45)<.3)); c=np.where(a[...,None],8.,c+30)
        if k in("msl","bomb"): c=np.where(((V>.52)&(V<.55)|(V>.30)&(V<.325))[...,None],(150,40,36) if k=="msl" else (196,170,60),c)
        if after: c=after(c,g,k,X,Y,Z,ax,Ny,U,V,px)
        return c+r.normal(0,1.2,X.shape)[...,None]
    return f
def done(key,pt,**k): M.finish(key,pt,**k)
# ------------------------------------------------------------------ weapon bays
CUT=[]
def bay(body,s0,s1,xw,depth,kind="belly",two=True,x0=.02,roof=None,cx=0.,names=("bayIn","bayOut"),part_="body"):
    """doors that swing down, a white box behind them, and a hole in the skin (see cut)"""
    yb=min(body.y(x,s,False) for x in (cx-xw,cx,cx+xw) for s in (s0,s1)); y0=max(body.y(x,s,False) for x in (cx-xw*.98,cx) for s in np.linspace(s0,s1,5)); r=roof if roof is not None else yb+depth
    n=part("bay"+("" if cx==0 else "%d"%(cx*10))); a,b,e=cx-xw,cx+xw,y0+.02
    quad(n,P(a,r,s0),P(b,r,s0),P(b,r,s1),P(a,r,s1),"bay",(0,-1,0)); quad(n,P(a,r,s0),P(b,r,s0),P(b,yb,s0),P(a,yb,s0),"bay",(0,0,1)); quad(n,P(a,r,s1),P(b,r,s1),P(b,yb,s1),P(a,yb,s1),"bay",(0,0,-1))
    for q,o in ((a,(1,0,0)),(b,(-1,0,0))): quad(n,P(q,r,s0),P(q,r,s1),P(q,yb,s1),P(q,yb,s0),"bay",o)
    for sg,d in SIDES:
        lx=[(names[1],xw,xw*.5 if two else x0,(0,0,sg)),]+([(names[0],x0,xw*.5,(0,0,-sg))] if two else [])
        for nm,hx,ox,ax in lx:
            hx,ox=cx*sg+hx if cx else hx,cx*sg+ox if cx else ox; m=(s0+s1)/2; q=part(nm+"_"+d,P(sg*hx,body.y(sg*hx,m,False)-.01,m),ax); xs=np.linspace(hx,ox,4); zs=np.linspace(s0+.01,s1-.01,6)
            for up,kd in ((-1,kind),(1,"bay")): grid(q,[[P(sg*x,body.y(sg*x,z,False)-(.014 if up<0 else -.004),z) for x in xs] for z in zs],out=(0,up,0),kind=kd)
    CUT.append((a+.005,M.WL+yb-.4,s0-M.CG_S+.005,b-.005,M.WL+y0+.12,s1-M.CG_S-.005,(part_,)))
def cut(key,boxes=(),prisms=()):
    """opens the holes; run after done()"""
    if not CUT and not boxes and not prisms: return
    import sys; sys.argv=sys.argv[:1]; from gen_cabins import clip; clip(key,boxes=list(CUT)+list(boxes),prisms=list(prisms))
def splinter(X,Y,Z,cols,k=2.6,seed=4,fin=False):
    """irregular angular patches: every texel takes the colour of the nearest of many scattered points, the distance measured askew"""
    r=np.random.default_rng(seed); a=np.abs(X)+(np.abs(Y)*.9 if fin else 0); n=90; px=r.uniform(-1,14 if a.max()<14 else a.max()+1,n); pz=r.uniform(-1,Z.max()+3 if Z.max()>24 else 24,n); ci=r.integers(0,len(cols),n); best=np.full(X.shape,1e9); out=np.zeros(X.shape,int)
    for i in range(n):
        dx,dz=a-px[i],Z-pz[i]; d=np.abs(dx*.9+dz*.35)+np.abs(dz*.75-dx*.45)
        m=d<best; best=np.where(m,d,best); out=np.where(m,ci[i],out)
    return np.array(cols,float)[out]
