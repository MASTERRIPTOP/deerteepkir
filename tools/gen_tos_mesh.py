# -*- coding: utf-8 -*-
"""MONOLITH TOS-1A, in METRES: T-72 family hull (taken from the T-90M generator, without its bricks and bars) and a 24-tube launcher."""
import re
from riglib import *; from riglib_caps import CAPS
src=open(os.path.join(H,"gen_t90m_mesh.py"),encoding="utf-8").read()
hull=src[src.index('part("hull")'):src.index("# =================================================================== turret")]
gear=src[src.index("RW,IW,SW="):src.index("# ==================================================================== paint")]
hull="\n".join(l for l in hull.split("\n") if not re.search(r'^\s*tiles\("hull"|"bar"|if sg>0: q=|^\s*q=\[|gl=lambda|for a,b in \(\(-1\.06',l))
exec(hull); exec(gear)
HU="hull"
for sg in (-1,1):                                                          # rubber-steel skirts to the very back
    quad(HU,(sg*1.755,1.30,1.75),(sg*1.755,1.30,3.10),(sg*1.755,.66,2.95),(sg*1.755,.62,1.75),"paint",(sg,0,0)); quad(HU,(sg*1.745,1.30,1.75),(sg*1.745,1.30,3.10),(sg*1.745,.66,2.95),(sg*1.745,.62,1.75),"dark",(-sg,0,0))
    for z in np.arange(-2.6,3.0,.72): box(HU,(sg*1.768,.96,z),(.012,.33,.018),"dark")
box(HU,(0,1.17,-2.87),(.96,.10,.02),"paint",rot((1,0,0),-22)); 
for x in (-.75,.75): box(HU,(x,1.34,-2.62),(.05,.06,.05),"steel")
# ------------------------------------------------------------------ rotating platform
T=(0,1.40,-.10); TB=part("table",T,(0,1,0)); lathe(TB,[(1.40,1.16),(1.50,1.16),(1.52,1.08),(1.52,.002)],"paint",44,"y",(0,0,-.10),"radial"); lathe(TB,[(1.385,1.19),(1.42,1.19)],"dark",44,"y",(0,0,-.10))
H0=(0,1.95,1.75)
for sg in (-1,1):
    prism(TB,[(-.35,1.50),(-.10,1.66),(1.35,1.66),(1.50,2.16),(2.0,2.16),(2.08,1.50)],sg*1.02,sg*1.22,"paint"); cyl(TB,(sg*.98,H0[1],H0[2]),(sg*1.27,H0[1],H0[2]),.13,"steel",20)
box(TB,(0,1.56,.45),(1.02,.05,1.15),"paint",bev=.02); prism(TB,[(-1.24,1.50),(-1.18,1.72),(-.72,1.76),(-.62,1.50)],-.95,-.35,"paint")
box(TB,(-.66,1.66,-1.22),(.17,.09,.10),"paint",bev=.02); quad(TB,(-.79,1.72,-1.323),(-.53,1.72,-1.323),(-.53,1.60,-1.323),(-.79,1.60,-1.323),"lens",(0,0,-1))          # sight with a laser rangefinder
prism(TB,[(-1.16,1.50),(-1.10,1.74),(-.70,1.74),(-.62,1.50)],.35,.95,"paint"); lathe(TB,[(1.74,.22),(1.79,.21),(1.80,.002)],"paint",24,"y",(.65,0,-.88))
for n,q,k in (("ram0",.085,"paint"),("ram1",.055,"chrome")): part(n); cyl(n,(0,0,0),(0,0,1.25),q,k,16); lathe(n,[(1.17,q+.015),(1.25,q+.015)],"steel",16,"z")
# ------------------------------------------------------------------ the box of tubes: 8 x 3
G=part("cage",H0,(1,0,0)); X,Yb,Yt,Zf,Zb=1.53,1.83,2.99,-2.32,2.32; cy=(Yb+Yt)/2
for z in (Zf+.05,-1.15,.0,1.15,Zb-.05):
    for u in (Yb,Yt): box(G,(0,u,z),(X,.035,.05),"paint",bev=.01)
    for sg in (-1,1): box(G,(sg*X,cy,z),(.035,(Yt-Yb)/2,.05),"paint",bev=.01)
for sg in (-1,1):
    box(G,(sg*(X+.012),cy,0),(.012,(Yt-Yb)/2-.02,(Zb-Zf)/2-.05),"paint")                                          # armoured side plates
    for u in (Yb,Yt): box(G,(sg*X,u,0),(.04,.04,(Zb-Zf)/2),"paint",bev=.01)
    box(G,(sg*.62,Yb-.03,1.0),(.09,.10,1.25),"paint",bev=.02)
    for z in (-1.7,-.58,.58,1.7): box(G,(sg*(X+.035),cy,z),(.014,.42,.03),"paint")
box(G,(0,Yt+.012,0),(X-.02,.012,(Zb-Zf)/2-.05),"paint"); box(G,(0,Yb-.012,0),(X-.02,.012,(Zb-Zf)/2-.05),"dark")
for z in (-1.4,1.4): 
    for sg in (-1,1): lathe(G,[(sg*.9-.02,.03),(sg*.9-.02,.07),(sg*.9+.02,.07),(sg*.9+.02,.03)],"steel",12,"x",(0,Yt+.07,z))
for x,y,z in CAPS["tos"]:
    lathe(G,[(Zf-.02,.142),(Zf-.10,.142),(Zf-.10,.166),(Zf+.18,.166),(Zf+.2,.160)],"tube",20,"z",(x,y,0)); lathe(G,[(Zf-.10,.142),(Zf+1.1,.142),(Zf+1.1,.002)],"bore",18,"z",(x,y,0),"in")
    lathe(G,[(Zb-.10,.160),(Zb+.06,.166),(Zb+.06,.13)],"tube",18,"z",(x,y,0)); lathe(G,[(Zb+.045,.13),(Zb+.045,.002)],"dark",18,"z",(x,y,0),(0,0,1)); lathe(G,[(Zb+.05,.055),(Zb+.02,.04),(Zb+.02,.002)],"burnt",12,"z",(x,y,0),(0,0,1))
grid(G,[[(-X,Yb,Zf+.05),(X,Yb,Zf+.05)],[(-X,Yt,Zf+.05),(X,Yt,Zf+.05)]],out=(0,0,-1),kind="dark"); grid(G,[[(-X,Yb,Zb-.05),(X,Yb,Zb-.05)],[(-X,Yt,Zb-.05),(X,Yt,Zb-.05)]],out=(0,0,1),kind="dark")
part("cap"); lathe("cap",[(.02,.138),(-.04,.128),(-.12,.10),(-.20,.05),(-.23,.002)],"nose",20,"z",(0,0,0)); lathe("cap",[(-.16,.076),(-.20,.052),(-.232,.002)],"red",18,"z",(0,0,-.004),(0,0,-1))
FLAT["nose"]=(168,170,160)
LT=(216,214,200); MK=[("cage","СОЛНЦЕПЁК",0,2.5,cy+.20,.42,1.50,LT),("hull","MONOLITH",2.52,.72,1.35,.14,1.70,LT)]
if __name__=="__main__": M.finish("tos",make_painter((78,88,60),(146,131,96),(46,48,43),1.5,(.34,.66),(72,82,56),MK))
