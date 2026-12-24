# -*- coding: utf-8 -*-
"""Leopard 1A5: thin, quick, rounded cast turret with bolted plates, 105 mm gun."""
from tanklib import *
k=Tank("leopard1"); RD=k.deck; XI=.98
def deckhull(prof_lo,prof_hi,y0,y1): shell(B,[(prof_lo,y0),(prof_hi,y1)])
tub([(-3.54,1.05),(-3.30,1.18),(-2.02,RD),(1.2,RD),(3.40,RD-.02),(3.52,1.20),(3.30,.60),(3.0,.46,"dark"),(-2.80,.46),(-3.40,.84)],XI)
for sg in (-1,1):                                    # sponsons with sloped sides
    a=[(XI,1.06),(1.60,1.10),(1.60,1.16),(1.42,RD),(XI,RD)]
    for z0,z1 in ((-2.30,3.42),):
        for (xa,ya),(xb,yb),kk,o in zip(a,a[1:],("dark","paint","paint","paint"),((0,-1,0),(sg,0,0),(sg,.5,0),(0,1,0))): quad(B,(sg*xa,ya,z0),(sg*xa,ya,z1),(sg*xb,yb,z1),(sg*xb,yb,z0),kk,o)
        quad(B,(sg*XI,1.06,z1),(sg*1.60,1.10,z1),(sg*1.42,RD,z1),(sg*XI,RD,z1),"paint",(0,0,1)); quad(B,(sg*XI,RD,z0),(sg*1.42,RD,z0),(sg*1.60,1.10,-3.02),(sg*XI,1.10,-3.02),"paint",(sg*.2,.9,-.6)); quad(B,(sg*1.42,RD,z0),(sg*1.60,1.16,z0),(sg*1.60,1.10,-3.02),(sg*1.60,1.10,z0),"paint",(sg,.2,0))
    lamp(B,sg*1.22,1.30,-2.66,.12,.06); vlouvres(B,sg*1.0,1.10,1.36,3.44,.34,5)
    box(B,(sg*1.535,1.30,2.55),(.05,.10,.52),"paint",rot((0,0,1),sg*28),.02); [box(B,(sg*1.575,1.30+.02,2.10+i*.10),(.02,.085,.03),"dark",rot((0,0,1),sg*28)) for i in range(10)]
    toolbox(B,sg*1.26,RD-.005,1.30,.15,.06,.45); toolbox(B,sg*1.24,RD-.005,-.95,.15,.05,.36)
mudguards(XI,1.66,1.12,-3.36,-2.95,.26,(3.42,.36)); skirts(1.62,[(-2.55,-1.50),(-1.47,-.42),(-.39,.66),(.69,1.74),(1.77,2.86)],.86,1.14,.02,"paint",cut=.12,bev=.006,low=.66)
hooks(.66,.78,-3.40); hooks(.60,.74,3.42,1); tails(1.34,1.02,3.44); driver(.50,RD-.02,-1.62,.25); tools(B,.1,RD,.95); towrope(1.18,RD+.03,.0,2.2,.016)
louvres(B,-.48,RD+.01,1.75,3.1,.40,12); louvres(B,.48,RD+.01,1.75,3.1,.40,12); cyl(B,(0,RD+.02,3.20),(0,RD+.05,3.20),.16,"paint",20)
gl=lambda x,t:(x,1.18+(RD-1.18)*t,-3.30+1.28*t); box(B,(0,1.33,-2.72),(.80,.03,.02),"paint",rot((1,0,0),-12)); spare(B,[gl(-.85,.08),gl(-.10,.08),gl(-.10,.34),gl(-.85,.34)],(0,.9,-.3),4)
# turret: a cast egg
TP[0]=(0,k.TY,k.tz); k.ring(.98); Y0,Y2=RD+.06,k.roof; H=Y2-Y0
def egg(y,s,front,back,w,n=44):
    r=[]
    for t in np.linspace(0,2*math.pi,n+1)[:-1]:
        c,q=math.cos(t),math.sin(t); z=(front if q<0 else back)*abs(q)**.85*(1 if q<0 else 1); r.append((np.sign(c)*w*abs(c)**.72,y,k.tz+np.sign(q)*abs(z)))
    return r
loft(T,[egg(Y0,1,1.18,1.42,.98),egg(Y0+.16,1,1.42,1.72,1.18),egg(Y0+.34,1,1.46,1.80,1.22),egg(Y0+.52,1,1.34,1.74,1.14),egg(Y0+.68,1,1.12,1.60,1.00),egg(Y0+.78,1,.90,1.40,.80),egg(Y2-.02,1,.60,1.10,.52)])
for sg in (-1,1):                                    # spaced plates on rubber bolts
    for z0,z1,x0,x1 in ((-1.28,-.62,.86,1.24),(-.58,.20,1.27,1.32),(.24,1.02,1.32,1.26)):
        q=[(sg*x0,Y0+.10,z0),(sg*x1,Y0+.10,z1),(sg*(x1-.10),Y0+.62,z1),(sg*(x0-.10),Y0+.62,z0)]; pair(T,q,(sg,.2,-.3)); plate(T,q,(sg,.2,-.3),1,1,.035,"paint",gap=.0,bev=.01)
        for u in (.12,.88):
            for v in (.12,.88): p_=bil(q,u,v); cyl(T,tuple(p_),tuple(p_+V3((sg*.052,.01,-.01))),.022,"steel",8)
basket(1.42,1.86,.92,Y0+.10,Y2-.22,seed=9); toolbox(T,-1.16,Y0+.14,1.22,.14,.14,.26); toolbox(T,1.16,Y0+.14,1.22,.14,.14,.26)
smokes(T,1.20,Y0+.70,.36,4,1,22,20,70,dz=.12); sightbox(.42,Y2-.10,-.72,.24,.17,.26); pano(.10,Y2-.04,-.30,.12,.32); cupola(.46,Y2-.05,.12,.26,7); part(T,TP[0],(0,1,0)); cupola(-.44,Y2-.05,.12,.25,0,.05,False); pintle(-.44,Y2-.02,-.26); wind(0,Y2-.06,.98)
for x in (-.72,.72): antenna(x,Y2-.24,1.20,1.7)
part("gun",(0,k.gy,k.gz),(1,0,0)); prism("gun",[(-2.05,k.gy-.17),(-2.05,k.gy+.17),(-1.72,k.gy+.28),(-1.30,k.gy+.28),(-1.30,k.gy-.28),(-1.72,k.gy-.28)],-.52,.52); lathe("gun",[(-2.05,.21),(-2.22,.17),(-2.26,.12)],"rubber",26,"z",(0,k.gy,0)); coax(.28,k.gy+.02,-2.03)
pr=sleeve([(-2.18,.098)],-2.24,-3.70,3,.100,r1=.094); pr=evac(pr,-3.74,-4.42,.135); pr=sleeve(pr,-4.48,-5.80,2,.090,r1=.084); barrel(k,pr+[(-5.82,.076)],.0525)
k.gear("dish",11)
paint("leopard1",(86,98,64),(114,86,58),(46,48,44),1.2,(.28,.66),marks=[(B,"MONOLITH",1.25,.86,1.36,.12,1.4,(214,214,204)),(T,"842",-.20,.50,Y0+.42,.19,1.1,(214,214,204))])
