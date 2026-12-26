# -*- coding: utf-8 -*-
"""MONOLITH "Bloody Oath" from the arsenal: anti-air and anti-orbit turret on tracks, eight 57 mm rails in two bundles, coils that glow, a radar that never stops."""
from spglib import *
class K0: deck=1.42; tz=.25; gy=2.72; gz=.10; roof=2.75
k=K0; k.TY=k.deck; RD=k.deck; XI=1.06; XS=1.70; part(B)
tub([(-3.42,.92),(-3.30,1.04),(-1.95,RD-.02),(1.3,RD),(3.30,RD),(3.46,1.12),(3.28,.58),(3.0,.45,"dark"),(-2.8,.45),(-3.34,.76)],XI); spon(XI,XS,[(-3.0,1.05),(-2.88,1.15),(-1.95,RD-.02),(3.32,RD),(3.32,1.05)]); mudguards(XI,1.80,1.10,-3.36,-2.86,.30,(3.34,.34))
gl=lambda x,t:(x,1.04+(RD-.02-1.04)*t,-3.30+1.35*t); plate(B,[gl(-1.02,.04),gl(1.02,.04),gl(1.02,.80),gl(-1.02,.80)],(0,.9,-.3),4,2,.07,"paint"); skirts(1.72,[(-2.95,-1.95),(-1.91,-.91),(-.87,.13),(.17,1.17),(1.21,2.21),(2.25,3.25)],.62,1.36,.06,"paint",cut=.24,low=.42)
for sg in (-1,1): lamp(B,sg*1.34,1.26,-2.62,.12,.055); toolbox(B,sg*1.40,RD-.01,2.55,.28,.10,.70)
louvres(B,0,RD+.005,2.30,3.10,.92,9); hooks(.76,.74,-3.36); hooks(.66,.66,3.34,1); tails(1.44,1.22,3.38); driver(0,RD-.03,-1.70,.26); part("hlamps"); [box("hlamps",(sg*1.785,1.16,z),(.004,.014,.34),"glow") for sg in (-1,1) for z in (-1.4,.65,1.7)]; part(B)
# ------------------------------------------------------------------ tower
t=part("table",(0,RD,k.tz),(0,1,0)); T="table"; lathe(t,[(RD-.02,1.12),(RD+.08,1.12)],"dark",40,"y",(0,0,k.tz)); Y0,Y1,Y2=RD+.08,RD+.62,k.roof
f=[(.50,-1.05),(.92,-.85),(1.02,.85),(.80,1.85)]; m=[(.55,-1.45),(.98,-1.05),(1.08,.95),(.92,2.20)]; r=[(.45,-.85),(.72,-.62),(.80,.80),(.70,1.95)]
shell(t,[(f,Y0),(m,Y1),(r,Y2)])
def cl(O,P,a,b,i,nu,nv,th):
    for sg in (-1,1): q,o=seg(O,P,a,b,i,sg); plate(t,q,o,nu,nv,th,"paint",gap=.012,bev=.02)
cl(m,r,Y1,Y2,1,3,2,.05); cl(m,r,Y1,Y2,2,2,2,.05); cl(m,r,Y1,Y2,0,1,2,.06)
for sg in (-1,1):                                               # trunnions and the banks of condensers behind the guns
    cyl(t,(sg*.70,k.gy,k.gz),(sg*1.04,k.gy,k.gz),.36,"dark",26); lathe(t,[(sg*.98,.40),(sg*1.06,.43),(sg*1.10,.38)] if sg>0 else [(sg*1.10,.38),(sg*1.06,.43),(sg*.98,.40)],"steel",26,"x",(0,k.gy,k.gz)); [cyl(t,(sg*(.98+.0),Y1-.16+.25*j,1.05+.24*i),(sg*1.28,Y1-.16+.25*j,1.05+.24*i),.10,"steel",14) for i in range(5) for j in range(2)]; [lathe(t,[(sg*1.281,.08),(sg*1.284,.002)],"red",14,"x",(0,Y1-.16+.25*j,1.05+.24*i),(sg,0,0)) for i in range(5) for j in range(2)]
hatch(t,-.32,Y2,.55,.25); hatch(t,.32,Y2,.55,.25); scope(t,-.32,Y2,.18); scope(t,.32,Y2,.18); [cyl(t,(x,Y2,1.80),(x,Y2+1.8,1.85),.012,"dark",6) for x in (-.6,.6)]
part("tlamps",(0,RD,k.tz)); [box("tlamps",(sg*1.045,Y0+.24,.0),(.008,.015,.62),"glow") for sg in (-1,1)]; lathe("tlamps",[(Y2+.02,.30),(Y2+.05,.30)],"glow",26,"y",(0,0,1.30)); part(t,(0,RD,k.tz),(0,1,0))
# search radar on a mast behind, tracking dish in front
q=part("radar",(0,Y2+.75,1.30),(0,1,0)); cyl(t,(0,Y2-.02,1.30),(0,Y2+.62,1.30),.16,"paint",20); lathe(q,[(Y2+.62,.20),(Y2+.74,.20),(Y2+.75,.002)],"steel",20,"y",(0,0,1.30)); [box(q,(0,Y2+1.05,1.30+s*.10),(.92,.30,.045),"paint",rot((1,0,0),-s*8),.02) for s in (-1,1)]; [quad(q,*[(a,Y2+1.05+b,1.30+s*(.152-.0)+(-s*b*.14)) for a,b in ((-.86,.25),(.86,.25),(.86,-.25),(-.86,-.25))],"radar",(0,0,s)) for s in (-1,1)]
d=part("track",(0,Y1+.42,-1.20),(1,0,0)); [box(t,(sg*.34,Y1+.36,-1.18),(.04,.20,.18),"paint",bev=.02) for sg in (-1,1)]; lathe(d,[(-1.40,.40),(-1.46,.38),(-1.40,.33),(-1.34,.20),(-1.31,.002)],"radar",28,"z",(0,Y1+.42,0),(0,0,-1)); lathe(d,[(-1.40,.40),(-1.28,.34),(-1.10,.12),(-1.09,.002)],"paint",28,"z",(0,Y1+.42,0),(0,0,1)); cyl(d,(0,Y1+.42,-1.32),(0,Y1+.42,-1.62),.022,"steel",8); lathe(d,[(-1.60,.06),(-1.68,.05),(-1.685,.002)],"dark",14,"z",(0,Y1+.42,0))
# ------------------------------------------------------------------ eight rails
c=part("cage",(0,k.gy,k.gz),(1,0,0)); X0=1.40
for sg in (-1,1):
    prism(c,[(-1.35,k.gy-.30),(-1.30,k.gy+.30),(-.9,k.gy+.44),(.75,k.gy+.44),(1.05,k.gy+.24),(1.05,k.gy-.30),(-.9,k.gy-.40)],sg*(X0-.36),sg*(X0+.36),"paint"); plate(c,[(sg*(X0+.365),k.gy-.26,-.95),(sg*(X0+.365),k.gy-.26,.85),(sg*(X0+.365),k.gy+.34,.70),(sg*(X0+.365),k.gy+.34,-.95)],(sg,0,0),3,1,.05,"paint"); box(c,(sg*X0,k.gy+.48,-.1),(.20,.05,.50),"dark",bev=.02)
    for i in range(4):
        x,y=sg*X0+(-.17 if i%2==0 else .17),k.gy+(-.16 if i<2 else .16)
        for u in (-1,1): box(c,(x,y+u*.052,-2.95),(.062,.022,1.62),"barrel",bev=.006)
        box(c,(x,y,-2.95),(.020,.032,1.60),"bore"); [box(c,(x,y,z),(.088,.092,.045),"steel",bev=.02) for z in np.linspace(-1.55,-4.35,7)]; box(c,(x,y,-4.53),(.080,.085,.05),"dark",bev=.02)
    [box(c,(sg*X0,k.gy,z),(.30,.30,.030),"dark",bev=.03) for z in (-2.2,-3.6)]
part("clamps",(0,k.gy,k.gz)); [box("clamps",(sg*X0+x,k.gy+y,z),(.093,.030,.018),"glow") for sg in (-1,1) for x in (-.17,.17) for y in (-.16,.16) for z in np.linspace(-1.78,-4.12,6)]; [box("clamps",(sg*(X0+.372),k.gy-.34 if False else k.gy+.38,-.1),(.006,.014,.55),"glow") for sg in (-1,1)]
road(.375,.29*.56,style="holes"); ends(.29,.295,.29*.42,12,.29*.66); roller(); link(.29,.137,True)
FLAT.update(glow=(255,44,40),barrel=(70,72,78),radar=(62,66,72))
lb=[("table","КЛЯТВА",.0,1.55,Y1+.60,.26,.75,(228,40,42)),("body","МОНОЛИТ",.6,1.9,1.33,.22,1.7,(214,214,214))]
for g in M.GRIDS:
    if g["part"]=="hull": g["part"]="body"
PARTS=M.PARTS; PARTS["body"]=PARTS.pop("hull"); PARTS.pop("hullhatch",None); [g.__setitem__("part","body") for g in M.GRIDS if g["part"]=="hullhatch"]
M.TEX=2560; paint("klyatva",(52,54,60),(36,38,42),(74,78,84),1.0,(.35,.85),dust=(84,80,74),marks=lb)
