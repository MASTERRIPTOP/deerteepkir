# -*- coding: utf-8 -*-
"""Shared parts of the very large aircraft: lofted hulls, wings with real aerofoils and moving panels, fins, nacelles, bogies, a flight
deck, paint. y = height above the ground on the wheels, stations s run from the nose, z = s - S0."""
from helilib import *
import helilib as L
def start(s0,tex=4096): setup(s0); M.TEX=tex; part("body")
lin=lambda tab:(lambda v:float(np.interp(v,[t[0] for t in tab],[t[1] for t in tab])))
fn=lambda v:v if callable(v) else (lambda s:v)
class Hull:
    """Superellipse sections: half width, top, bottom along the stations; eu/el how square above and below; mid where the widest point is."""
    def __init__(h,W,T,B,eu=2.1,el=2.1,mid=.5): h.W,h.T,h.B=smooth(W),smooth(T),smooth(B); h.eu,h.el,h.mid=fn(eu),fn(el),fn(mid)
    def ym(h,s): return h.B(s)+(h.T(s)-h.B(s))*h.mid(s)
    def pt(h,s,a,o=0.):
        c,q=math.cos(a),math.sin(a); e=2/(h.eu(s) if q>=0 else h.el(s)); m=h.ym(s); k=(h.T(s)-m) if q>=0 else (m-h.B(s))
        return Pt(math.copysign(abs(c)**e,c)*(h.W(s)+o),m+math.copysign(abs(q)**e,q)*(k+o),s)
    def ring(h,p,ss,n=48,o=0.,kind="skin",**k):
        grid(p,[[h.pt(s,a,o) for a in np.linspace(0,2*math.pi,n+1)[:-1]] for s in ss],True,kind,**k)
        if o==0: M.GRIDS[-1].update(hull=h,ss=list(ss))
    def end(h,p,s,kind,out): caps(p,[h.pt(s,a) for a in np.linspace(0,2*math.pi,33)[:-1]],kind,out)
def foil(f): return M.T(f)/.52
class Wing:
    """Leading edge station, chord, height and thickness over the distance from the middle."""
    def __init__(w,LE,CH,Y,TH): w.LE,w.CH,w.Y,w.TH=map(fn,(LE,CH,Y,TH))
    def P(w,x,f,u,sg,o=0.): return Pt(sg*x,w.Y(x)+u*(w.TH(x)*foil(f)*.5+o),w.LE(x)+w.CH(x)*f)
    def put(w,p,xs,sg,f0=0.,f1=1.,n=10,kind="wing",ends=(1,1),den=1.):
        fs=[f0+(f1-f0)*(1-math.cos(math.pi*i/n))/2 for i in range(n+1)] if f0==0 and f1>.5 else list(np.linspace(f0,f1,max(2,n//2)+1))
        for u in (1,-1): grid(p,[[w.P(x,f,u,sg) for f in fs] for x in xs],kind=kind,out=(0,u,0),den=den)
        if f0>0: grid(p,[[w.P(x,f0,u,sg) for x in xs] for u in (1,-1)],kind=kind,out=(0,0,-1),den=.6)
        if f1<1: grid(p,[[w.P(x,f1,u,sg) for x in xs] for u in (1,-1)],kind=kind,out=(0,0,1),den=.6)
        for x,o,e in ((xs[0],-1,ends[0]),(xs[-1],1,ends[1])):
            if e: grid(p,[[w.P(x,f,u,sg) for f in fs] for u in (1,-1)],kind=kind,out=(sg*o,0,0),den=.6)
    def panel(w,name,sg,a,b,f0,n=5,kind="wing"):
        """A flap, aileron or elevator hinged at chord fraction f0. Its axis points to +X on both sides."""
        p0,p1=V3(w.P(a,f0,0,sg)),V3(w.P(b,f0,0,sg)); d="l" if sg<0 else "r"; part(name+"_"+d,tuple((p0+p1)/2),tuple((p1-p0)*sg)); w.put(name+"_"+d,list(np.linspace(a,b,n)),sg,f0+.002,1.,6,kind); part("body") if "body" not in PARTS else None
    def spoiler(w,name,sg,a,b,f0=.575,f1=.70):
        q=lambda x,f,o:tuple(V3(w.P(x,f,1,sg))+V3((0,o,0))); d="l" if sg<0 else "r"; n=name+"_"+d; part(n,tuple(V3(q((a+b)/2,f0,0))),tuple((V3(q(b,f0,0))-V3(q(a,f0,0)))*sg)); X=(a,(a+b)/2,b); F=(f0,(f0+f1)/2,f1)
        grid(n,[[q(x,f,.03) for f in F] for x in X],kind="wing",out=(0,1,0)); grid(n,[[q(x,f,.005) for f in F] for x in X],kind="dark",out=(0,-1,0),den=.4)
def fin(p,rows,f0=0.,f1=1.,x=0.,cant=0.,kind="fin",n=9):
    """rows: height, leading edge, trailing edge, thickness. cant leans it outwards."""
    fs=[f0+(f1-f0)*(1-math.cos(math.pi*i/n))/2 for i in range(n+1)] if f0==0 else list(np.linspace(f0,f1,5)); y0=rows[0][0]; q=lambda r,f,u:Pt(x+(r[0]-y0)*cant+u*r[3]*foil(f)*.5,r[0],r[1]+(r[2]-r[1])*f)
    for u in (1,-1): grid(p,[[q(r,f,u) for f in fs] for r in rows],kind=kind,out=(u,0,0))
    if f0>0: grid(p,[[q(r,f0,u) for r in rows] for u in (1,-1)],kind=kind,out=(0,0,-1),den=.6)
    if f1<1: grid(p,[[q(r,f1,u) for r in rows] for u in (1,-1)],kind=kind,out=(0,0,1),den=.6)
    for r,o in ((rows[-1],1),(rows[0],-1)): grid(p,[[q(r,f,u) for f in fs] for u in (1,-1)],kind=kind,out=(0,o,0),den=.6)
    return q
def rudder(name,rows,f0,x=0.,cant=0.):
    a,b=rows[0],rows[-1]; h=lambda r:V3(Pt(x+(r[0]-a[0])*cant,r[0],r[1]+(r[2]-r[1])*f0)); part(name,tuple((h(a)+h(b))/2),tuple(h(b)-h(a))); fin(name,[(r[0]+(.06 if r is a else 0),)+tuple(r[1:]) for r in rows],f0+.002,1.,x,cant)
def cowl(p,x,y,s,L_,r,lip=.90,tail=.62,kind="cowl",fan=None,hot=True,flat=1.):
    """A plain jet nacelle: lip, duct, body, nozzle. s = station of the intake."""
    z=lambda q:s+q*L_-L.MAST; c=(x,y,0); n=28; part(p) if p not in PARTS else None
    lathe(p,[(z(.012),r*lip*.93),(z(0),r*lip),(z(.012),r*lip*1.05),(z(.08),r*.98),(z(.25),r),(z(.6),r*.97),(z(.88),r*(tail+.16)),(z(.97),r*tail)],kind,n,"z",c)
    lathe(p,[(z(.012),r*lip*.93),(z(.14),r*lip*.90)],"duct",n,"z",c,"in"); g=fan or p
    if fan: part(fan,(x,y,z(.14)),(0,0,1))
    lathe(g,[(z(.13),r*lip*.90),(z(.13),.02)],"fan",n,"z",c,(0,0,-1)); lathe(g,[(z(.13),r*.30),(z(.09),r*.20),(z(.055),.002)],"spin",16,"z",c)
    lathe(p,[(z(.97),r*tail),(z(.86),r*tail*.9),(z(.85),.02)],"bore",n,"z",c,(0,0,1))
    if hot: lathe(p,[(z(.86),r*tail*.55),(z(.97),r*tail*.38),(z(1.06),.01)],"hot",16,"z",c)
def flame(n,x,y,s,r,L_): part(n,Pt(x,y,s)); lathe(n,[(s-L.MAST,r*.9),(s+L_*.3-L.MAST,r*.8),(s+L_*.7-L.MAST,r*.45),(s+L_-L.MAST,.01)],"flame",16,"z",(x,y,0))
def bogie(d,x,s,top,r,w,axles=(0,),twin=.45,lean=0.,brace=None):
    """Leg with one or more pairs of wheels. d ends with l or r."""
    n=part("gear_"+d,Pt(x,top,s)); a,b=V3(Pt(x,top,s+lean)),V3(Pt(x,r,s)); m=a+(b-a)*.55; cyl(n,tuple(a),tuple(m),r*.24,"steel",14); cyl(n,tuple(m),tuple(b),r*.17,"chrome",12)
    if brace: cyl(n,Pt(*brace),tuple(a+(b-a)*.62),r*.11,"steel",8)
    if len(axles)>1: cyl(n,Pt(x,r,s+axles[0]),Pt(x,r,s+axles[-1]),r*.15,"steel",10)
    for k,o in enumerate(axles):
        cyl(n,Pt(x-twin,r,s+o),Pt(x+twin,r,s+o),r*.12,"steel",10); q=part("wheel_%d%s"%(k,d),Pt(x,r,s+o)); [M.wheel(q,x+t,s+o,r,w) for t in (-twin,twin)]
def span(T,n):
    """Sections between the given ones, so that a cowl is round along its length too: (station, half width, half height)."""
    a,b=smooth([(r[0],r[1]) for r in T]),smooth([(r[0],r[2]) for r in T]); q=sorted({r[0] for r in T}|set(np.arange(T[0][0],T[-1][0],n))); return [(v,a(v),b(v)) for v in q]
def blades(p,x,y,s,R,k,hand=1,ph=0.,chord=1.,r0=.34):
    """k broad blades of a turboprop, coloured tips. R = radius; hand = which way they bite."""
    part(p,Pt(x,y,s),(0,0,1)); c=np.array(Pt(x,y,s)); e=lambda v:r0+(v-.34)*(R-r0)/(2.80-.34); T=[(e(r),w*chord,t) for r,w,t in ((.34,.62,1.05),(.9,.95,.86),(1.5,1.0,.62),(2.1,.92,.46),(2.55,.74,.36),(2.8,.50,.32))]
    for i in range(k):
        a=2*math.pi*(i+ph)/k; d=np.array((math.cos(a),math.sin(a),0)); q=np.array((-math.sin(a),math.cos(a),0))*hand
        for sd in (1,-1):
            f=lambda T_,kd:grid(p,[[tuple(c+d*r+(q*math.cos(t)+np.array((0,0,1))*math.sin(t))*(u-.5)*.46*w+(q*-math.sin(t)+np.array((0,0,1))*math.cos(t))*sd*.05*w*(1-(2*u-1)**2)) for u in (0,.2,.5,.8,1)] for r,w,t in T_],kind=kd,out=(0,0,sd)); f(T[:5],"blade"); f([(e(2.40),.80*chord,.385),(e(2.62),.70*chord,.35),(R,.50*chord,.32)],"tip")
def flap_door(name,x0,x1,y,s0,s1,sg):
    """Belly door hinged along its outer edge x1."""
    d="l" if sg<0 else "r"; n=part(name+"_"+d,Pt(sg*x1,y,(s0+s1)/2),(0,0,1)); box(n,Pt(sg*(x0+x1)/2,y,(s0+s1)/2),((x1-x0)/2,.025,(s1-s0)/2),"skin",bev=.008); return n
def bay(H,w,s0,s1,depth=1.3,n=48):
    """Cuts an opening out of the belly of a hull and closes it with two doors of the same curve; inside a box with racks and bombs. w is rounded to the next rib of the hull."""
    e=lambda m,s=(s0+s1)/2:abs(H.pt(s,-math.pi/2+2*math.pi*m/n)[0]); m=min(range(2,n//4),key=lambda m:abs(e(m)-w)); ring_=[g for g in M.GRIDS if g.get("hull") is H][0]; ss=ring_["ss"]; q=3*n//4
    ring_["hole"]=lambda r,c:ss[r]>=s0-1e-6 and ss[r+1]<=s1+1e-6 and q-m<=c<q+m
    K=[s for s in ss if s0-1e-6<=s<=s1+1e-6]; assert abs(K[0]-s0)<1e-6 and abs(K[-1]-s1)<1e-6,(K,s0,s1); edge=lambda s:H.pt(s,-math.pi/2+2*math.pi*m/n)
    sec=lambda s:[Pt(sx*abs(edge(s)[0]),edge(s)[1]+k*depth,s) for sx,k in ((-1,0),(-1,.7),(-.7,1),(0,1),(.7,1),(1,.7),(1,0))]
    grid("body",[sec(s) for s in K],kind="inner",out=(0,-1,0),den=.6)
    for s,o in ((s0,1),(s1,-1)): t=sec(s); grid("body",[t,[H.pt(s,-math.pi/2+2*math.pi*(j*m/3)/n) for j in range(-3,4)]],kind="inner",out=(0,0,o),den=.6)
    w=e(m)
    for sg in (-1,1):
        d="l" if sg<0 else "r"; p=part("bay_"+d,Pt(sg*w,edge((s0+s1)/2)[1],(s0+s1)/2),(0,0,1)); A=[-math.pi/2+sg*2*math.pi*j/n for j in range(m+1)]
        grid(p,[[H.pt(s,x) for x in A] for s in K],kind="skin",out=(0,-1,0)); grid(p,[[H.pt(s,x,-.05) for x in A] for s in K],kind="inner",out=(0,1,0),den=.5)
        for s in np.arange(s0+.5,s1-1.6,1.9): lathe("body",[(s-L.MAST,.002),(s+.15-L.MAST,.13),(s+.4-L.MAST,.20),(s+1.1-L.MAST,.20),(s+1.6-L.MAST,.07)],"missile",12,"z",(sg*w*.48,edge(s)[1]+depth*.55,0))
    part("body")
def deck(x,y,s,w,mates=2,top=.62): part("body")          # built by gen_cabins.py now
# ==================================================================== paint
FLAT={**L.FLAT,"cowl":(150,154,158),"duct":(92,96,100),"spin":(58,60,62),"hot":(96,86,78),"red":(196,40,30),"inner":(196,198,190),"floor":(98,102,100),"coam":(30,32,34),"cabin":(92,104,104),"over":(60,66,68),"flame":(255,190,110),"radome":(60,62,64),"steel":(120,122,122),"blade":(58,62,66),"tip":(214,176,40),"lip":(120,124,126)}
def roundel(c,A,B,ok,r,rings):
    """rings: (share of the radius, colour) from the outside in."""
    q=np.hypot(A,B)
    for k,col in rings: c=np.where((ok&(q<r*k))[...,None],np.array(col,float),c)
    return c
RAF=((1,(28,44,110)),(.62,(234,234,228)),(.34,(178,34,36))); FRA=((1,(178,34,36)),(.72,(234,234,228)),(.38,(28,60,140)))
def usaf(c,A,B,ok,r,ink=(40,42,46)):
    bar=ok&(np.abs(A)<r*2.0)&(np.abs(B)<r*.33); c=np.where((bar|(ok&(np.hypot(A,B)<r)))[...,None],np.array(ink,float),c); return star(c,A,B,ok,r*.80,(150,152,154),(150,152,154))
def pla(c,A,B,ok,r):
    bar=ok&(np.abs(A)<r*2.1)&(np.abs(B)<r*.40); c=np.where(bar[...,None],np.array((226,190,50.)),c); c=np.where((bar&(np.abs(B)<r*.26)&(np.abs(A)<r*2.0))[...,None],np.array((200,30,28.)),c); return star(c,A,B,ok,r,(200,30,28),(226,190,50))
def painter(base,lines=(1.9,1.1),wlines=1.9,marks=None,grime=.05,R=1):
    """base(g,k,X,Y,Z,ax,Ny,wave) -> colour of the skin; marks(c,...) puts letters, windows and signs on it."""
    wave=waves(R)
    def paint(g,k,X,Y,Z,ax,Ny,U,V,px):
        r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); grain=r.normal(0,1,X.shape)[...,None]
        if k in("skin","wing","fin"):
            c=base(g,k,X,Y,Z,ax,Ny,wave); e=np.clip(wave(X*.25,Y*.25,Z*.25,0,8,.9)*.5+.5,0,1)[...,None]; c=c*(1-grime*e); ln=np.zeros(X.shape,bool)
            if k!="fin":
                for z in np.arange(1.1,60,lines[0]): ln|=np.abs(Z-z-(0 if k=="skin" else .4*ax))<px
            if k=="wing":
                for x in np.arange(1.2,30,wlines): ln|=np.abs(ax-x)<px
            if k=="fin":
                for y in np.arange(3,20,lines[1]*1.3): ln|=np.abs(Y-y)<px
            if k=="skin":
                for y in np.arange(.7,10,lines[1]): ln|=(np.abs(Y-y)<px)&(np.abs(Ny)<.85)
            c=np.where(ln[...,None],c*.82,c)
            PANE.clear()
            if marks: c=marks(c,g,k,X,Y,Z,ax,Ny)
            c=c*(1+.018*wave(X,Y,Z,12,24,1.5))[...,None]+grain*1.2
            for m in PANE: c=np.where((m&(k=="skin")&(g["part"]=="body"))[...,None],np.array(HOLE,float),c)          # one looks through the windows into the real flight deck
            return c
        if k=="fan":
            P0=PARTS[g["part"]]["pivot"] if g["part"].startswith("fan") else g["G"][-1].mean(0); a=np.arctan2(Y-P0[1],X-P0[0]); q=np.hypot(Y-P0[1],X-P0[0]); b=((a/(2*math.pi)*29+q*.9)%1); return np.array((60,64,68.))*(.45+.95*b)[...,None]+grain
        if k=="cabin": return np.array(FLAT["cabin"],float)*(1+.04*wave(X,Y,Z,2,12,3))[...,None]*np.where(((Z*2.4%1<.04)|(Y*2.4%1<.04))[...,None],.8,1.)+grain
        if k=="over": q=((X*16)%1<.55)&((Z*16)%1<.55); return np.where(q[...,None],np.where(((np.floor(X*16)*7+np.floor(Z*16)*3)%5<1)[...,None],np.array((200,150,40.)),np.array((22,24,26.))),np.array(FLAT["over"],float))+grain
        if k=="flame": f=np.clip((Z-Z.min())/max(1e-6,np.ptp(Z)),0,1)[...,None]; return np.array((255,236,200.))*(1-f)+np.array((255,120,50.))*f
        if k=="cowl": c=np.array(FLAT["cowl"],float)*(1+.04*wave(X,Y,Z,2,12,2))[...,None]; return np.where((((Z%1.15)<px*1.6))[...,None],c*.8,c)+grain
        return plain(k,g,X,Y,Z,U,V,wave,grain,1,FLAT)
    return paint
def side(X,Z,z0,z1,Y,y0,y1): sd=np.where(X>0,-1,1); m=(z0+z1)/2; return (sd*(Z-m)+(z1-z0)/2)/(z1-z0),(y1-Y)/(y1-y0)
def panes(Z,Y,ax,zs,lo,hi,front):
    """Signed distance to the windows of a flight deck: side panes between the stations zs, and the front ones by width."""
    d=np.full(Z.shape,9.)
    for a,b in zs: d=np.minimum(d,np.maximum.reduce([a-Z,Z-b,lo(Z)-Y,Y-hi(Z),front-ax]))
    return d
HOLE=(255,0,255); PANE=[]
def glasspaint(c,d,Y,y0,y1): PANE.append(d<0); return np.where((d<.045)[...,None],np.array((62,66,70.)),c)
def finish(key,pt,den):
    """Texels of the windows become see-through."""
    import shrink; keep=shrink.save
    def clear(im,out): a=np.array(im); m=(a[...,0]==255)&(a[...,1]==0)&(a[...,2]==255); print("clear texels",m.sum()); a[m]=(30,40,48,0); keep(Image.fromarray(a),out)
    shrink.save=clear; M.finish(key,pt,den); shrink.save=keep
