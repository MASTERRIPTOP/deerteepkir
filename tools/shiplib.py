# -*- coding: utf-8 -*-
"""Ships: hulls from a table of sections, houses with leaning walls, turrets, launchers, masts and the paint of a navy.
s = metres from the bow, x = half beam, y = height above the waterline. z = s - middle."""
from hardlib import *
import jetlib as J
MID=0.
def setup(mid,tex=3072): global MID; MID=mid; M.CG_S,M.WL,M.TEX=mid,0.,tex
Pt=lambda x,y,s:(x,y,s-MID)
class Hull:
    """rows: (s, half width of the deck, height of the deck, half width at the water, draught, fullness of the bottom)"""
    def __init__(h,p,rows,step=2.2,nu=5,nd=6,deck="deck",flare=1.6,kinds=("side","under"),build=True):
        h.f=[smooth([(r[0],r[i]) for r in rows]) for i in range(1,6)]; h.s0,h.s1=rows[0][0],rows[-1][0]; h.fl=flare; h.S=J.span_(rows,step)
        if not build: return
        part(p) if p not in PARTS else 0
        for sg in (-1,1):
            grid(p,[[h.pt(sg,s,t) for t in np.linspace(0,1,nu)] for s in h.S],out=(sg,.15,0),kind=kinds[0]); grid(p,[[h.pt(sg,s,-t) for t in np.linspace(0,1,nd)] for s in h.S],out=(sg,-.6,0),kind=kinds[1],den=.42)
        if deck: grid(p,[[Pt(c*h.f[0](s),h.f[1](s)+.04*(1-c*c),s) for c in np.linspace(-1,1,9)] for s in h.S],out=(0,1,0),kind=deck)
        s=h.S[-1]                                                      # transom
        for sg in (-1,1): L=[h.pt(sg,s,t) for t in np.linspace(-1,1,nu+nd)]; grid(p,[L,[(0,q[1],q[2]) for q in L]],out=(0,0,1),kind=kinds[0])
        s=h.S[0]
        for sg in (-1,1): L=[h.pt(sg,s,t) for t in np.linspace(-1,1,nu+nd)]; grid(p,[L,[(0,q[1],q[2]) for q in L]],out=(0,0,-1),kind=kinds[0])
    def pt(h,sg,s,t):
        wd,hd,ww,d,fu=[f(s) for f in h.f]
        if t>=0: return Pt(sg*(ww+(wd-ww)*t**h.fl),hd*t,s)
        q=-t; return Pt(sg*ww*max(0,1-q**fu)**(1/fu) if ww>0 else 0,-d*q,s)
    def deck(h,s): return h.f[1](s)
    def half(h,s): return h.f[0](s)
def house(p,y0,y1,bot,top,kind="house",roof=None,win=None,skip=""):
    """bot, top = (half width front, half width back, s front, s back): a block with leaning walls. win = (from, to, 'fsb') band of glass by share of the height."""
    a,b,c,d=bot; e,f,g,h=top; B=[Pt(-a,y0,c),Pt(a,y0,c),Pt(b,y0,d),Pt(-b,y0,d)]; T=[Pt(-e,y1,g),Pt(e,y1,g),Pt(f,y1,h),Pt(-f,y1,h)]
    for i,(q,n) in enumerate((("f",(0,.2,-1)),("r",(1,.2,0)),("b",(0,.2,1)),("l",(-1,.2,0)))):
        if q in skip: continue
        j=(i+1)%4; quad(p,B[i],B[j],T[j],T[i],kind,n)
        if win and ("s" if q in "rl" else q) in win[2]:
            u=lambda x,v,o=.03:tuple((V3(B[i])*(1-x)+V3(B[j])*x)*(1-v)+(V3(T[i])*(1-x)+V3(T[j])*x)*v+V3(n)/np.linalg.norm(n)*o); L=np.linalg.norm(V3(B[j])-V3(B[i])); k=max(1,int(L/1.05)); m=.04
            for w in range(k): x0,x1=m+(1-2*m)*w/k+.012,m+(1-2*m)*(w+1)/k-.012; quad(p,u(x0,win[0]),u(x1,win[0]),u(x1,win[1]),u(x0,win[1]),"window",n)
    quad(p,*T,roof or kind,(0,1,0))
def rail(p,pts,h=1.0,gap=2.4,r=.022,kind="rail"):
    for a,b in zip(pts,pts[1:]):
        a,b=V3(a),V3(b); L=np.linalg.norm(b-a)
        if L<.2: continue
        for q in (.5,1.): box(p,tuple((a+b)/2+V3((0,h*q,0))),(r,r,L/2),kind,_turn(b-a))
        for i in range(max(1,int(L/gap))+1): c=a+(b-a)*i/max(1,int(L/gap)); box(p,tuple(c+V3((0,h/2,0))),(r,h/2,r),kind)
def _turn(d): d=V3(d); d=d/np.linalg.norm(d); u=np.cross((0,1.,0),d); u/=np.linalg.norm(u); return np.stack([u,np.cross(d,u),d],1)
def mastpole(p,x,y0,y1,s,r=.10,r2=None,kind="house"): cyl(p,Pt(x,y0,s),Pt(x,y1,s),r,kind,10,r2 or r*.5)
def turret(n,c,build):
    """parts n_t (turns about the upright axis at c) and n_b (rises about its own)"""
    part(n+"_t",Pt(*c),(0,1,0)); build(n+"_t",n+"_b")
def ring(p,x,y0,y1,s,r0,r1,kind="house",n=24): lathe(p,[(y0,r0),(y1,r1),(y1,.002)],kind,n,"y",Pt(x,0,s))
def hatch(p,x,y,s,a,b,kind="house"): box(p,Pt(x,y+.05,s),(a,.05,b),kind,bev=.02)
def louvre(p,x,y,s,l,h,sg,n=5,kind="dark"):
    for i in range(n): box(p,Pt(x,y-h/2+h*(i+.5)/n,s),(.035,h/n*.28,l/2),kind)
def door(p,x,y,s,sg,w=.42,h=.95): quad(p,Pt(x+sg*.03,y,s-w),Pt(x+sg*.03,y,s+w),Pt(x+sg*.03,y+2*h,s+w),Pt(x+sg*.03,y+2*h,s-w),"doork",(sg,0,0))
def raft(p,x,y,s,sg): cyl(p,Pt(x,y,s-.62),Pt(x,y,s+.62),.30,"white",12); [cyl(p,Pt(x,y,s+q),Pt(x,y,s+q+.05),.31,"dark",12) for q in (-.35,.30)]
def flagstaff(p,s,y,img=None,h=2.6): cyl(p,Pt(0,y,s),Pt(0,y+h,s+.25),.03,"rail",8); [quad(p,Pt(o,y+h,s+.28),Pt(o,y+h-.95,s+.20),Pt(o,y+h-1.0,s+1.75),Pt(o,y+h-.05,s+1.80),"flag",(1 if o>0 else -1,0,0)) for o in (.012,-.012)]
FL=dict(house=(142,152,160),rail=(176,182,186),window=(26,36,46),dark=(44,48,52),steel=(112,118,122),gun=(70,75,80),white=(222,224,222),doork=(116,126,134),orange=(222,96,34),black=(24,25,27),rubber=(34,35,36),bronze=(150,110,58),glassy=(36,60,76),red=(190,36,34),flag=(236,238,240),green=(40,150,70),radar=(196,202,204),floor=(92,96,98),holdw=(150,158,158),lampw=(248,240,210),glow=(236,40,44),yellow=(214,176,44),seatk=(58,62,66),wood=(120,92,66))
def paint(side,under,deck,marks=None,boot=(28,28,30),wave=.35,flat=None,stripe=(226,228,228),rust=.5,house=None,lines=2.4,after=None,camo=None,bh=.55):
    F={**J.FLAT,**FL,**(flat or {})}; F["house"]=house or F["house"]; side,under,deck=[np.array(q,float) for q in (side,under,deck)]
    def f(g,k,X,Y,Z,ax,Ny,U,V,px):
        r=np.random.default_rng(int(abs(g["G"]).sum()*100)%2**31); c=np.ones(X.shape+(3,))
        if k in("side","under","deck","house"):
            c=c*(side if k=="side" else under if k=="under" else deck if k=="deck" else np.array(F["house"],float))
            if camo is not None and k in("side","house"):
                q=camo(X,Y,Z,Ny,g["part"],k)
                if q is not None: c=q*1.
            c=c*(1+.04*J.noise3(X+Y,Z,5.2,3)+.03*J.noise3(X-Y,Z,1.7,5))[...,None]
            if k=="side":
                b=(Y<bh); c=np.where(b[...,None],np.array(boot,float),c); s=(Y>=bh)&(Y<bh+.13); c=np.where(s[...,None],np.array(stripe,float),c)
                ln=(np.abs((Z/lines)%1-.5)>.5-max(px,.010)/lines)|(np.abs((Y/1.45)%1-.5)>.5-max(px,.010)/1.45); c=np.where((ln&~b)[...,None],c*.86,c)
                w=np.clip(J.noise3(Z*1.6,Y*.25,2.3,7)*3-.35,0,1)*np.clip(1-(Y-bh)/2.4,0,1)*rust*(Y>bh+.13); c=c*(1-.35*w[...,None])+np.array((120,72,44.))*(.35*w)[...,None]
            elif k=="under": c=c*(1+.10*J.noise3(X*1.5,Z,2.2,9))[...,None]; c=np.where((np.abs((Z/lines)%1-.5)>.5-max(px,.012)/lines)[...,None],c*.85,c)
            elif k=="deck":
                ln=(np.abs((Z/lines)%1-.5)>.5-max(px,.012)/lines); c=np.where(ln[...,None],c*.82,c); c=c*(1+.05*np.sign(np.sin(X*34)*np.sin(Z*34)))[...,None]
            else:
                e=(np.minimum(U,1-U)*g["w"]<.03)|(np.minimum(V,1-V)*g["h"]<.03); c=np.where(e[...,None],c*.86,c); ln=(np.abs((V*g["h"]/1.3)%1-.5)>.5-.010/1.3); c=np.where(ln[...,None],c*.92,c)
            if marks: c=marks.put(c,g,"fin" if k=="house" and abs(g["N"][...,0].mean())>.3 else k,X,Y,Z,Ny)
            if after: c=after(c,g,k,X,Y,Z,ax,Ny,U,V,px)
            return c+r.normal(0,1.1,X.shape)[...,None]
        c=c*np.array(F[k],float)
        if k=="flag":
            c[:]=(236,238,240); u,v=U,V; d=np.minimum(np.abs((u-v)),np.abs(u+v-1)); c=np.where((d<.10)[...,None],np.array((36,70,150.)),c)
        if k=="window": c=c*(1.0+.9*np.clip(.9-V,0,1))[...,None]
        if k=="glass": t=np.clip(Ny*.5+.5,0,1)[...,None]; c=np.array((30,42,52.))*(1-t)+np.array((92,116,130.))*t
        if k=="rubber": c=c*(1+.22*np.sin(U*g["w"]*7))[...,None]*(1+.12*J.noise3(X+Z,Y,1.4,5))[...,None]
        if k=="radar": c=np.where(((np.minimum(U,1-U)*g["w"]<.09)|(np.minimum(V,1-V)*g["h"]<.09)|(np.abs(U-.5)*g["w"]<.03))[...,None],c*.70,c)
        if k=="tyre": c=c*np.where(np.abs((V*9)%1-.5)<.08,.6,1.)[...,None]
        if after: c=after(c,g,k,X,Y,Z,ax,Ny,U,V,px)
        return c+r.normal(0,1.2,X.shape)[...,None]
    return f
PARTS=M.PARTS
