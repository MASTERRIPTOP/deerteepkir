# -*- coding: utf-8 -*-
"""MONOLITH Iron Dome, in METRES: the eight-wheeled truck of the Pantsir in sand, a turntable and a box of twenty interceptors."""
from riglib import *; from riglib_caps import CAPS
from tracklib import scope
src=open(os.path.join(H,"gen_pantsir_mesh.py"),encoding="utf-8").read()
truck=src[src.index('B="body"'):src.index("lathe(B,[(1.28,1.08)")]
exec(truck)                                                              # frame, cab, shelter, tanks, platform, legs
lathe(B,[(1.28,1.12),(1.44,1.12),(1.50,1.04),(1.58,1.02),(1.58,.94)],"paint",44,"y",(0,0,2.35)); lathe(B,[(1.52,1.05),(1.56,1.05)],"dark",44,"y",(0,0,2.35))
# search radar panel on the shelter
lathe(B,[(2.74,.16),(3.02,.13),(3.02,.002)],"steel",22,"y",(.0,0,-1.55)); Q=part("radar",(0,3.0,-1.55),(0,1,0)); SR=rot((1,0,0),16); box(Q,(0,3.36,-1.55),(.62,.38,.06),"paint",SR,bev=.0); f=lambda a,b,c:tuple(V3((0,3.36,-1.55))+SR@V3((a,b,c))); quad(Q,f(-.57,-.34,-.064),f(.57,-.34,-.064),f(.57,.34,-.064),f(-.57,.34,-.064),"radar",SR@V3((0,0,-1)))
# ------------------------------------------------------------------ turntable
T=(0,1.5,2.35); TB=part("table",T,(0,1,0)); lathe(TB,[(1.58,1.0),(1.66,1.0),(1.66,.002)],"paint",44,"y",(0,0,2.35))
Hg=(0,1.95,3.45)
for sg in (-1,1):
    prism(TB,[(1.55,1.66),(1.70,1.78),(3.05,1.78),(3.22,2.12),(3.66,2.12),(3.78,1.66)],sg*.80,sg*.98,"paint"); cyl(TB,(sg*.76,Hg[1],Hg[2]),(sg*1.04,Hg[1],Hg[2]),.12,"steel",20)
    cyl(TB,(sg*.60,1.74,1.75),(sg*.60,1.98,2.55),.07,"paint",14); cyl(TB,(sg*.60,1.98,2.55),(sg*.60,2.06,2.86),.045,"chrome",12)
box(TB,(0,1.72,2.5),(.78,.05,.95),"paint",bev=.02); box(TB,(0,1.80,1.72),(.34,.12,.14),"paint",bev=.03)
# ------------------------------------------------------------------ the box: five by four tubes with rounded lids
G=part("cage",Hg,(1,0,0)); X,Yb,Yt,Zf,Zb=.76,2.04,3.24,.74,3.92; cy=(Yb+Yt)/2
for sg in (-1,1):
    box(G,(sg*(X+.015),cy,(Zf+Zb)/2),(.016,(Yt-Yb)/2,(Zb-Zf)/2),"paint"); [box(G,(sg*(X+.04),cy,z),(.016,(Yt-Yb)/2-.02,.035),"paint") for z in (.90,1.62,2.34,3.06,3.76)]; [box(G,(sg*(X+.04),y,(Zf+Zb)/2),(.016,.03,(Zb-Zf)/2-.05),"paint") for y in (Yb+.03,Yt-.03)]
    prism(G,[(3.18,1.80),(3.20,2.06),(3.72,2.06),(3.74,1.80)],sg*.56,sg*.76,"paint")
box(G,(0,Yt+.014,(Zf+Zb)/2),(X,.016,(Zb-Zf)/2),"paint"); box(G,(0,Yb-.014,(Zf+Zb)/2),(X,.016,(Zb-Zf)/2),"paint"); [box(G,(0,Yt+.04,z),(X,.016,.03),"paint") for z in (.90,1.62,2.34,3.06,3.76)]
[lathe(G,[(sg*.55-.02,.03),(sg*.55-.02,.07),(sg*.55+.02,.07),(sg*.55+.02,.03)],"steel",12,"x",(0,Yt+.10,z)) for sg in (-1,1) for z in (1.3,3.4)]
grid(G,[[(-X,Yb,Zf+.05),(X,Yb,Zf+.05)],[(-X,Yt,Zf+.05),(X,Yt,Zf+.05)]],out=(0,0,-1),kind="paint"); grid(G,[[(-X,Yb,Zb-.02),(X,Yb,Zb-.02)],[(-X,Yt,Zb-.02),(X,Yt,Zb-.02)]],out=(0,0,1),kind="dark")
for x,y,z in CAPS["dome"]:
    lathe(G,[(z,.108),(z,.128),(z+.10,.128)],"tube",20,"z",(x,y,0)); lathe(G,[(z,.108),(z+1.1,.108),(z+1.1,.002)],"bore",18,"z",(x,y,0),"in"); lathe(G,[(Zb-.03,.10),(Zb+.02,.10),(Zb+.02,.05),(Zb-.01,.002)],"burnt",14,"z",(x,y,0),"radial")
part("cap"); lathe("cap",[(.0,.110),(-.025,.104),(-.05,.06),(-.055,.002)],"white",20,"z")
tyre_wheel(R,.20,.55,20,10)
DK=(70,60,44)
MK=[("cage","MONOLITH",2.34,2.2,cy+.14,.30,.74,DK),("door","777",-4.40,.52,1.78,.24,1.1,DK),("body","IRON DOME",-1.58,1.10,1.36,.13,1.2,DK)]
if __name__=="__main__": M.finish("dome",make_painter((176,156,116),(150,128,92),(120,112,88),1.2,(.45,.85),(164,146,108),MK,None,dust=(166,146,110)),150)
