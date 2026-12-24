# -*- coding: utf-8 -*-
"""2S7M Malka: a tracked chassis ten metres long under a naked 203 mm gun, crew cab in front, a spade behind like that of a bulldozer."""
from spglib import *
k=Tank("malka"); RD=k.deck; XI=1.06; XS=1.68
tub([(-4.75,.98),(-4.62,1.10),(-4.45,1.30),(-2.5,1.30),(-2.3,RD),(4.55,RD),(4.75,1.18),(4.55,.62),(4.2,.48,"dark"),(-4.1,.48),(-4.62,.80)],XI); spon(XI,XS,[(-4.55,1.10),(-4.45,1.30),(-2.5,1.30),(-2.3,RD),(4.55,RD),(4.55,1.10)]); mudguards(XI,1.72,1.24,-4.62,-4.10,.30,(4.58,.34))
# armoured cab with two big windows, slanting forward
CY=2.36; S=[(-4.40,1.30),(-3.95,CY),(-2.55,CY),(-2.30,1.30)]
for sg in (-1,1): prism(B,S,sg*.02 if sg<0 else .02,sg*1.40,"paint") if sg<0 else prism(B,S,.02,1.40,"paint")
fz=lambda t:-4.40+.45*t; fy=lambda t:1.30+(CY-1.30)*t; d=V3((0,.39,-.92)); d/=np.linalg.norm(d)
for x0,x1 in ((-1.22,-.12),(.12,1.22)):
    q=[tuple(V3((x,fy(t),fz(t)))+d*.02) for x,t in ((x0,.42),(x1,.42),(x1,.86),(x0,.86))]; quad(B,*q,"dark",tuple(d)); a=[tuple(V3((x,fy(t),fz(t)))+d*.03) for x,t in ((x0+.07,.47),(x1-.07,.47),(x1-.07,.81),(x0+.07,.81))]; quad(B,*a,"lens",tuple(d)); pair(B,[tuple(V3((x,fy(.87),fz(.87)))+d*o+V3((0,h,0))) for x,o,h in ((x0,.03,0),(x1,.03,0),(x1,.42,.16),(x0,.42,.16))],(0,1,-.2))
for sg in (-1,1):
    q=[(sg*1.41,1.62,-3.75),(sg*1.41,1.62,-2.85),(sg*1.41,2.24,-2.85),(sg*1.41,2.24,-3.66)]; pair(B,q,(sg,0,0),"paint"); a=[(sg*1.425,1.80,-3.55),(sg*1.425,1.80,-3.15),(sg*1.425,2.12,-3.15),(sg*1.425,2.12,-3.48)]; quad(B,*a,"lens",(sg,0,0)); hatch(B,sg*.70,CY,-3.20,.27); lamp(B,sg*1.30,1.36,-4.50,.13,.06); toolbox(B,sg*1.38,RD-.01,.55,.28,.16,1.7); toolbox(B,sg*1.38,1.29,-2.7+.0,.0,.0,.0) if 0 else None
driver(-.70,CY-.02,-3.72,.02) if 0 else None; part("hullhatch",(.70,CY+.05,-2.93),(1,0,0)); part(B)
lathe("hullhatch",[(CY+.05,.26),(CY+.09,.25),(CY+.11,.002)],"paint",26,"y",(.70,0,-3.20),(0,1,0)); lathe("hullhatch",[(CY+.051,.26),(CY+.05,.002)],"dark",26,"y",(.70,0,-3.20),(0,-1,0))
box(B,(0,1.62,-1.95),(1.30,.20,.42),"paint",bev=.04); louvres(B,0,1.83,-2.25,-1.65,1.05,6); louvres(B,-.55,RD+.005,-1.40,-.35,.42,8); louvres(B,.55,RD+.005,-1.40,-.35,.42,8); box(B,(1.55,1.36,.05),(.14,.12,.42),"burnt",bev=.03); lock(0,RD+.05,-1.05,.55,.34); hooks(.78,.80,-4.62); tails(1.42,1.24,4.60); tools(B,-.95,RD,-.1); towrope(1.05,RD+.03,-.2,1.2)
# the spade: folds up behind, stands on the ground when the gun works
p=part("spade",(0,1.05,4.55),(1,0,0)); [box(p,(sg*.82,.92,5.05),(.09,.09,.62),"paint",bev=.02) for sg in (-1,1)]; c=[(5.55,1.42),(5.72,.95),(5.66,.42),(5.45,.12)]
for (z0,y0),(z1,y1) in zip(c,c[1:]): pair(p,[(-1.42,y0,z0),(1.42,y0,z0),(1.42,y1,z1),(-1.42,y1,z1)],(0,0,1),"paint","dark",.05)
[box(p,(x,.80,5.52),(.04,.46,.09),"steel") for x in (-1.1,-.4,.4,1.1)]; [cyl(p,(sg*.5,1.25,4.6),(sg*.5,1.05,5.55),.055,"steel",10) for sg in (-1,1)]
# mount, loader's crane, seats
TP[0]=(0,k.TY,k.tz); k.ring(1.02); lathe(T,[(RD+.05,.98),(RD+.22,.96),(RD+.24,.002)],"paint",36,"y",(0,0,k.tz))
for sg in (-1,1): prism(T,[(1.55,RD+.22),(1.72,k.gy+.18),(2.02,k.gy+.32),(2.45,k.gy+.20),(3.05,RD+.60),(3.15,RD+.22)],sg*.40,sg*.52,"paint"); cyl(T,(sg*.38,k.gy,k.gz),(sg*.56,k.gy,k.gz),.17,"steel",20); box(T,(sg*.80,RD+.52,1.95),(.24,.05,.22),"dark",bev=.02); box(T,(sg*.80,RD+.74,2.18),(.24,.20,.04),"dark",bev=.02)
box(T,(-.72,RD+.95,1.55),(.10,.14,.14),"dark",bev=.02); cyl(T,(-.72,RD+.24,1.55),(-.72,RD+.85,1.55),.03,"steel",8); cyl(T,(.86,RD+.2,3.0),(.86,RD+1.35,3.0),.07,"paint",12); cyl(T,(.86,RD+1.32,3.0),(.30,RD+1.55,3.9),.055,"paint",12); box(T,(.0,RD+.42,3.55),(.30,.05,.70),"steel",bev=.02); lathe(T,[(3.1,.08),(3.25,.10),(3.95,.10),(4.1,.002)],"shell203",16,"z",(0,RD+.57,0)); antenna(.95,RD+.2,1.2,1.7)
part("gun",(0,k.gy,k.gz),(1,0,0)); prism("gun",[(.85,k.gy-.30),(.85,k.gy+.10),(1.4,k.gy+.26),(3.30,k.gy+.26),(3.55,k.gy+.10),(3.55,k.gy-.24),(2.6,k.gy-.34)],-.30,.30); lathe("gun",[(.90,.27),(-.6,.255),(-1.9,.235),(-1.95,.19)],"paint",30,"z",(0,k.gy,0)); [cyl("gun",(x,k.gy+.36,2.9),(x,k.gy+.36,-1.6),.075,"paint",16) for x in (-.13,.13)]; [cyl("gun",(x,k.gy+.36,-1.6),(x,k.gy+.36,-1.9),.045,"chrome",12) for x in (-.13,.13)]; [box("gun",(0,k.gy+.18,z),(.24,.22,.05),"paint",bev=.02) for z in (-1.5,-.2,1.2)]; [cyl("gun",(sg*.24,k.gy-.42,1.9),(sg*.22,k.gy-.10,-.3),.05,"chrome",12) for sg in (-1,1)]
part("barrel",(0,k.gy,k.gz),(1,0,0)); gun(k.mz,0,k.gy,[(-1.92,.205),(-2.4,.200),(-2.45,.215),(-3.2,.205),(-5.4,.172),(-7.55,.148),(-7.58,.170),(-8.02,.170)],.1015,"barrel",depth=1.0); [lathe("barrel",[(z,.178+.0),(z-.05,.178)],"steel",28,"z",(0,k.gy,0)) for z in (-7.62,-7.95)]
k.gear("dish",12); FLAT["shell203"]=(94,100,70)
paint("malka",(86,98,66),(124,116,82),(52,58,46),1.0,(.50,.90),marks=[(B,"МАЛКА",-.05,1.6,1.33,.20,1.5,(222,220,208)),(B,"203",-3.25,.60,1.60,.22,1.35,(222,220,208))])
