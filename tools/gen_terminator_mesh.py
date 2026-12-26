# -*- coding: utf-8 -*-
"""BMPT Terminator: hull of a T-90 under a low table with two 30 mm guns side by side and two pairs of Ataka missiles, everything worked from inside."""
from spglib import *
k=Tank("terminator"); RD=k.deck; XI=1.06; XS=1.70
tub([(-3.42,.92),(-3.30,1.04),(-1.95,RD-.02),(1.3,RD),(3.28,RD),(3.45,1.12),(3.28,.58),(3.0,.45,"dark"),(-2.8,.45),(-3.34,.76)],XI); spon(XI,XS,[(-3.0,1.05),(-2.88,1.15),(-1.95,RD-.02),(3.30,RD),(3.30,1.05)]); mudguards(XI,1.86,1.10,-3.36,-2.86,.30,(3.32,.34))
gl=lambda x,t:(x,1.04+(RD-.02-1.04)*t,-3.30+1.35*t); plate(B,[gl(-1.02,.04),gl(1.02,.04),gl(1.02,.80),gl(-1.02,.80)],(0,.9,-.3),6,3,.075)
for sg in (-1,1):
    for i,z0 in enumerate(np.arange(-2.95,2.2,.66)): c=.24 if i==0 else 0; q=[(sg*1.72,1.36-.12*(i==0),z0),(sg*1.72,1.36,z0+.63),(sg*1.72,.58,z0+.63),(sg*1.72,.58,z0+c)]; pair(B,q,(sg,0,0)); plate(B,q,(sg,0,0),1,2,.11,"era",gap=.012,bev=.028); pair(B,[(sg*1.75,.60,z0+c),(sg*1.75,.60,z0+.63),(sg*1.75,.40,z0+.63),(sg*1.75,.40,z0+c)],(sg,0,0),"rubber","rubber")
    for y in np.arange(.52,1.36,.12): cyl(B,(sg*1.98,y,2.32),(sg*1.98,y,3.42),.012,"steel",6)               # cage at the engine
    [cyl(B,(sg*1.98,.50,z),(sg*1.98,1.34,z),.014,"steel",6) for z in (2.32,2.87,3.42)]; [cyl(B,(sg*1.70,y,z),(sg*1.98,y,z),.014,"steel",6) for y in (.6,1.3) for z in (2.4,3.35)]
    lamp(B,sg*1.34,1.26,-2.62,.12,.055); toolbox(B,sg*1.40,RD-.01,1.9,.28,.09,1.1); box(B,(sg*1.30,RD+.10,-1.45),(.30,.12,.42),"paint",bev=.04); cyl(B,(sg*1.30,RD+.13,-1.85),(sg*1.30,RD+.13,-2.18),.055,"dark",12)         # grenade launchers over the tracks
    lathe(B,[(sg*.08,.002),(sg*.09,.18),(sg*.12,.21),(sg*.90,.21),(sg*.93,.18),(sg*.94,.002)],"paint",22,"x",(0,1.16,3.66))
louvres(B,0,RD+.005,1.72,2.60,.92,9); fan(B,-.45,RD+.005,2.95,.28); louvres(B,.42,RD+.005,2.76,3.16,.38,4); hooks(.76,.74,-3.36); hooks(.66,.66,3.30,1); tails(1.44,1.22,3.34); driver(0,RD-.03,-1.62,.26); box(B,(-1.73,.95,1.62),(.05,.14,.30),"burnt",bev=.02)
TP[0]=(0,k.TY,k.tz); k.ring(1.06); Y0,Y2=RD+.06,k.roof
f=[(.55,-1.20),(1.10,-.95),(1.38,-.10),(1.36,.95),(1.10,1.55)]; r=[(.50,-.80),(.92,-.62),(1.18,.0),(1.16,.90),(.96,1.40)]
shell(T,[(f,Y0),(r,Y2-.12)]); [clad(f,r,Y0,Y2-.12,i,n,2,.07) for i,n in ((0,2),(1,3),(2,3),(3,2))]
box(T,(0,Y2-.06,.30),(.98,.07,1.05),"paint",bev=.03); floor(f,RD)
# the gun table: two cheeks, sights, launchers outside them
for sg in (-1,1):
    prism(T,[(-.75,Y2-.05),(-.60,Y2+.52),(-.05,Y2+.62),(.72,Y2+.52),(.85,Y2-.05)],sg*.50,sg*.58,"paint"); tiles_=None
    box(T,(sg*.95,Y2+.05,-.55),(.20,.16,.30),"paint",bev=.03)
sightbox(-.80,Y2-.02,-.28,.17,.20,.24); part("pano",(.80,Y2,.60),(0,1,0)); lathe("pano",[(Y2-.02,.20),(Y2+.10,.18),(Y2+.12,.13),(Y2+.42,.13)],"paint",26,"y",(.80,0,.60)); box("pano",(.80,Y2+.62,.60),(.18,.21,.20),"paint",bev=.05); quad("pano",(.68,Y2+.78,.397),(.92,Y2+.78,.397),(.92,Y2+.50,.397),(.68,Y2+.50,.397),"lens",(0,0,-1)); part(T,TP[0],(0,1,0))
cupola(-.62,Y2,.85,.25,5,.08); part(T,TP[0],(0,1,0)); smokes(T,1.22,Y2-.22,.25,6,1,24,20,85,dz=.12,dx=.04); wind(0,Y2+.02,1.25); [antenna(x,Y2-.03,1.25,1.8) for x in (-.9,.9)]; basket(1.42,1.95,.92,Y0+.10,Y2-.05,seed=12)
part("gun",(0,k.gy,k.gz),(1,0,0)); prism("gun",[(-1.05,k.gy-.14),(-1.02,k.gy+.16),(-.5,k.gy+.24),(.62,k.gy+.22),(.70,k.gy-.18),(-.6,k.gy-.22)],-.44,.44)
for sg in (-1,1): box("gun",(sg*.19,k.gy+.01,-.98),(.095,.10,.18),"dark",bev=.02); cyl("gun",(sg*.44,k.gy,k.gz),(sg*.50,k.gy,k.gz),.16,"steel",18)
box("gun",(0,k.gy+.28,.05),(.30,.05,.40),"paint",bev=.02); coax(0,k.gy+.17,-1.04,.55,.020)
for sg,n in ((-1,"barrell"),(1,"barrelr")):
    x=sg*k.barrelx; part(n,(0,k.gy,k.gz),(1,0,0)); cyl(n,(x,k.gy,-.95),(x,k.gy,-1.35),.055,"barrel",16); cyl(n,(x,k.gy,-1.35),(x,k.gy,k.mz+.22),.034,"barrel",14,.030); lathe(n,[(k.mz+.24,.034),(k.mz+.22,.058),(k.mz+.02,.058),(k.mz,.044),(k.mz,.018)],"barrel",16,"z",(x,k.gy,0)); [box(n,(x,k.gy,k.mz+q),(.062,.020,.022),"bore") for q in (.07,.15)]; lathe(n,[(k.mz-.002,.018),(k.mz-.002,.001)],"bore",12,"z",(x,k.gy,0),(0,0,-1)); [cyl(n,(x+.045,k.gy+.02,z),(x+.045,k.gy+.02,z-.05),.05,"barrel",10) for z in (-1.6,-2.2)]
part("atgm",(0,k.gy,k.gz),(1,0,0))
for sg in (-1,1):
    box("atgm",(sg*1.02,k.gy+.02,.10),(.34,.045,.55),"paint",bev=.015); cyl("atgm",(sg*.52,k.gy,k.gz),(sg*.72,k.gy,k.gz),.10,"steel",14)
    for q in (-.17,.17): x=sg*1.02+q; cyl("atgm",(x,k.gy+.20,-1.00),(x,k.gy+.20,.95),.115,"tube",18); lathe("atgm",[(-1.03,.122),(-.93,.128),(-.90,.116)],"dark",18,"z",(x,k.gy+.20,0)); lathe("atgm",[(-1.01,.105),(-1.03,.002)],"red",18,"z",(x,k.gy+.20,0),(0,0,-1)); lathe("atgm",[(.955,.105),(.96,.002)],"dark",18,"z",(x,k.gy+.20,0),(0,0,1))
    box("atgm",(sg*1.38,k.gy+.18,-.05),(.025,.20,.72),"paint",bev=.01)
k.gear("holes",12); FLAT["tube"]=(88,96,76)
paint("terminator",(84,94,62),(132,122,84),(44,48,42),1.0,(.30,.66),marks=[(B,"ТЕРМИНАТОР",.45,2.1,1.24,.24,1.75,(222,220,208)),(T,"T-800",.38,.62,Y2-.20,.17,1.05,(222,220,208))])
