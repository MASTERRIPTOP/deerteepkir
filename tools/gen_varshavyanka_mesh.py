# -*- coding: utf-8 -*-
"""Submarine of project 636.3 "Varshavyanka", called the black hole: 73.8 by 9.9 m, six bow tubes, Kalibr fired from under the water, seven crooked blades."""
from shiplib import *
setup(36.0)
YC=-2.45; Rf=smooth([(0,.04),(.35,1.35),(1.2,2.55),(3,3.80),(6,4.62),(10,4.95),(40,4.95),(48,4.72),(56,3.95),(63,2.85),(69,1.62),(72.6,.72)]); part("body")
def rib(s,o=0.): r=Rf(s)+o; return [Pt(math.cos(a)*r,YC+math.sin(a)*r,s) for a in np.linspace(0,2*math.pi,37)[:-1]]
grid("body",[rib(s) for s in (0,.12,.35,.7,1.2,2,3,4.4,6,8,10,13,17,22,28,34,40,44,48,52,56,59.5,63,66,69,71,72.6)],True,"hull",den=.62)
# the casing on top: a flat deck from bow to tail
W=smooth([(4.5,.2),(7,1.35),(12,1.75),(40,1.75),(54,1.2),(61,.25)]); T=lambda s:YC+math.sqrt(max(0,Rf(s)**2-W(s)**2)); HT=smooth([(4.5,.0),(7,.42),(40,.42),(56,.36),(61,.0)]); Y=lambda s:YC+Rf(s)+HT(s)-.02
SS=np.linspace(4.5,61,24); grid("body",[[Pt(c*W(s),Y(s)-.10*c*c,s) for c in np.linspace(-1,1,7)] for s in SS],out=(0,1,0),kind="hull",den=.62)
for sg in (-1,1): grid("body",[[Pt(sg*(W(s)+q*.55),(Y(s)-.10)*(1-q)+(YC+math.sqrt(max(0,Rf(s)**2-(W(s)+.55)**2)))*q,s) for q in (0,.5,1)] for s in SS],out=(sg,.4,0),kind="hull",den=.62); [box("body",Pt(sg*(W(s)+.30),Y(s)-.24,s),(.05,.07,.30),"black",rot((0,0,1),-sg*38)) for s in np.arange(9,52,1.15)]
# ------------------------------------------------------------------ sail
def sail(y,o=0.):
    q=(y-2.2)/5.0; a,b,w=21.2+1.0*q,33.8-.8*q,1.12-.16*q; c=(a+b)/2; l=(b-a)/2; return [Pt((w+o)*math.copysign(abs(math.sin(t))**.72,math.sin(t))*(1 if math.cos(t)<.2 else 1-.45*max(0,math.cos(t)-.2)),y,c-math.copysign(abs(math.cos(t))**.80,math.cos(t))*(l+o)) for t in np.linspace(0,2*math.pi,41)[:-1]]
grid("body",[sail(y) for y in (1.9,3.0,4.6,6.2,7.0,7.2)],True,"hull"); grid("body",[sail(7.2),[Pt(0,7.24,27.4)]*40],True,"hull",(0,1,0))
for a in np.linspace(-.62,.62,5): b=[sail(y,.02)[int(round(a/(2*math.pi)*40))%40] for y in (5.9,6.55)]; c=[sail(y,.02)[(int(round(a/(2*math.pi)*40))+1)%40] for y in (5.9,6.55)]; quad("body",b[0],c[0],c[1],b[1],"window",(0,.1,-1))
box("body",Pt(0,7.30,24.3),(.55,.10,.9),"black",bev=.04); house("body",7.2,7.55,(.5,.6,25.4,32.2),(.35,.45,25.8,31.8),kind="hull")
m=part("mast",Pt(0,7.2,28)); [cyl(m,Pt(x,5.4,s),Pt(x,h,s),r,k,12) for x,s,h,r,k in ((0,26.4,11.0,.12,"steel"),(.0,27.6,10.4,.16,"steel"),(.18,29.2,9.8,.24,"dark"),(-.18,30.6,10.6,.09,"steel"),(0,31.5,9.4,.30,"dark"))]; [box(m,Pt(0,y,s),(.16,.24,.18),"dark",bev=.05) for y,s in ((11.1,26.4),(10.5,27.6))]; quad(m,Pt(-.09,11.2,26.215),Pt(.09,11.2,26.215),Pt(.09,11.0,26.215),Pt(-.09,11.0,26.215),"glassy",(0,0,-1)); box(m,Pt(.18,10.0,29.2),(.75,.10,.10),"radar",bev=.03)
# ------------------------------------------------------------------ planes, rudders, screw
def foil(p,o,span,c0,c1,t,sweep,kind="hull"):
    o,span=V3(Pt(*o)),V3(span); n=np.cross(span,(0,0,1.)); n/=np.linalg.norm(n); f=(0,.05,.2,.45,.75,1)
    R=[(o+span*q+V3((0,0,sweep*q)),c0+(c1-c0)*q) for q in (0,.5,1)]
    for u in (1,-1): grid(p,[[tuple(a+V3((0,0,c*(x-.3)))+n*u*(t*M.T(x)*.5+.004)) for x in f] for a,c in R],out=tuple(n*u),kind=kind)
    a,c=R[-1]; grid(p,[[tuple(a+V3((0,0,c*(x-.3)))+n*u*(t*M.T(x)*.5+.004)) for x in f] for u in (1,-1)],out=tuple(span),kind=kind)
for sg,d in ((-1,"l"),(1,"r")): foil(part("bow_"+d,Pt(sg*4.7,-.35,14)),(sg*4.6,-.35,14),(sg*2.6,0,0),1.9,1.5,.24,.1); foil("body",(sg*1.6,YC,66.0),(sg*3.6,0,0),3.6,2.2,.36,.8); foil(part("stern_"+d,Pt(sg*1.4,YC,69.2)),(sg*1.3,YC,69.2),(sg*3.9,0,0),2.0,1.4,.26,.2)
foil("body",(0,YC+1.6,65.4),(0,2.4,0),3.4,2.0,.34,.9); foil("body",(0,YC-1.6,65.8),(0,-2.7,0),3.6,2.4,.36,.6); r=part("rudder",Pt(0,YC,69.0),(0,1,0)); foil(r,(0,YC+1.2,69.0),(0,3.2,0),2.0,1.4,.26,.2); foil(r,(0,YC-1.2,69.0),(0,-3.4,0),2.2,1.6,.28,.2)
n=part("prop",Pt(0,YC,73.0),(0,0,1)); lathe(n,[(72.4-36,.74),(73.0-36,.70),(73.9-36,.42),(74.4-36,.03)],"bronze",20,"z",(0,YC,0))
for i in range(7):
    a=2*math.pi*i/7; rows=[]
    for q in np.linspace(0,1,7): r0=.62+1.75*q; sk=a+.95*q*q; w=(.42+.62*math.sin(math.pi*min(1,.15+.8*q)))*(1-.55*q**6); tw=1.05-.62*q; rows.append([tuple(V3(Pt(0,YC,73.05))+V3((math.cos(sk)*r0-math.sin(sk)*w*u*math.sin(tw),math.sin(sk)*r0+math.cos(sk)*w*u*math.sin(tw),w*u*math.cos(tw)))) for u in (-.5,-.2,.15,.5)])
    grid(n,rows,out=(0,0,1),kind="bronze"); grid(n,[[tuple(V3(x)+V3((0,0,-.03))) for x in q] for q in rows],out=(0,0,-1),kind="bronze")
# ------------------------------------------------------------------ bow: six tubes, sonar, hatches
for i,(x,y) in enumerate(((-1.25,-1.15),(1.25,-1.15),(-1.55,-2.35),(1.55,-2.35),(-1.25,-3.5),(1.25,-3.5))):
    s=float(np.interp(math.hypot(x,y-YC),[Rf(q) for q in np.linspace(.0,3,40)],np.linspace(.0,3,40))); n=V3((x*.34,(y-YC)*.34,-1)); n/=np.linalg.norm(n); c=V3(Pt(x,y,s))+n*.03; u=np.cross(n,(0,1.,0)); u/=np.linalg.norm(u); v=np.cross(n,u); g=lambda r:[tuple(c+(u*math.cos(t)+v*math.sin(t))*r) for t in np.linspace(0,2*math.pi,21)[:-1]]; grid("body",[g(.36),g(.30)],True,"steel",tuple(n)); grid("body",[g(.30),g(.01)],True,"black",tuple(n))
for s in (15.5,38.5,47.0): ring("body",0,Y(s)-.05,Y(s)+.10,s,.48,.44,"hull",18); lathe("body",[(Y(s)+.11,.34),(Y(s)+.13,.002)],"steel",18,"y",Pt(0,0,s))
for sg in (-1,1): [cyl("body",Pt(sg*1.2,Y(s)-.05,s),Pt(sg*1.2,Y(s)+.22,s),.09,"dark",8) for s in (10.5,18.5,44,52)]
MK=J.Marks(); st=J.ru_star(); MK.add(st,"side",(24.6,4.9),1.7,parts=("body",),kinds=("hull","fin")); MK.add(J.monolith((206,36,40)),"side",(30.2,5.0),1.5,parts=("body",),kinds=("hull","fin")); MK.add(J.text("ЧЁРНАЯ ДЫРА",(150,154,158)),"side",(28.2,3.3),4.4,parts=("body",),kinds=("hull","fin"))
def after(c,g,k,X,Y,Z,ax,Ny,U,V,px): return c
P0=paint((40,42,45),(96,36,32),(44,46,48),None)
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    if k!="hull": return P0(g,k,X,Y,Z,ax,Ny,U,V,px)
    r=np.random.default_rng(int(abs(g["G"]).sum()*100)%2**31); c=np.ones(X.shape+(3,))*np.array((43,45,48.)); a=np.arctan2(X,Y-YC)*4.95
    i=np.floor(Z/1.05).astype(int)*7919+np.floor(a/.85).astype(int)*104729; c=c*(1+.13*(np.sin(i*12.9898)*43758.5453%1-.5))[...,None]; ln=(np.abs((Z/1.05)%1-.5)>.5-max(px,.018)/1.05)|(np.abs((a/.85)%1-.5)>.5-max(px,.018)/.85); c=np.where(ln[...,None],c*.72,c)
    q=np.clip((-1.25-Y)*8+.5,0,1)[...,None]; u=np.array((92,36,32.))*(1+.10*J.noise3(X*1.3,Z,2.6,4))[...,None]; u=np.where(ln[...,None],u*.86,u); c=c*(1-q)+u*q; c=np.where(((Y<-1.18)&(Y>-1.42))[...,None],np.array((206,208,206.)),c)
    w=np.clip(J.noise3(Z*1.2,Y*.3,2.4,7)*3-.3,0,1)*(Y>-1.1); c=c*(1+.18*w[...,None]); c=MK.put(c,g,k,X,Y,Z,Ny) if Y.max()>2.6 else c
    return c+r.normal(0,1.0,X.shape)[...,None]
M.finish("varshavyanka",painter,130)
