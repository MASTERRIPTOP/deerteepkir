# -*- coding: utf-8 -*-
"""MONOLITH Krasukha-4, in METRES: eight-wheeled truck, long equipment shelter, turning post with two big dishes and a small one."""
from riglib import *
src=open(os.path.join(H,"gen_pantsir_mesh.py"),encoding="utf-8").read()
truck=src[src.index('B="body"'):src.index("lathe(B,[(1.28,1.08)")]
exec(truck)                                                              # frame, cab, shelter, tanks, platform, legs
# ------------------------------------------------------------------ generator and air conditioner on the shelter roof
for x in (-.62,.62):
    box(B,(x,2.86,-1.55),(.42,.12,.55),"paint",bev=.03); lathe(B,[(2.985,.26),(3.02,.25),(3.02,.002)],"dark",26,"y",(x,0,-1.55)); [box(B,(x,3.025,-1.55),(.24,.006,.018),"steel",rot((0,1,0),60*k)) for k in range(3)]
# ------------------------------------------------------------------ base of the antenna post, cabinets on both sides of it
lathe(B,[(1.28,1.10),(1.52,1.10),(1.60,1.02),(1.70,1.0),(1.70,.92)],"paint",44,"y",(0,0,2.35)); lathe(B,[(1.62,1.03),(1.67,1.03)],"dark",44,"y",(0,0,2.35))
for sg in (-1,1):
    prism(B,[(.30,1.62),(.30,2.02),(.98,2.02),(.98,1.62)],sg*.76,sg*1.24,"paint"); [box(B,(sg*1.252,1.84,z),(.012,.14,.13),"paint") for z in (.47,.80)]
    prism(B,[(3.70,1.66),(3.70,2.22),(5.0,2.22),(5.0,1.66)],sg*.42,sg*1.24,"paint"); [box(B,(sg*1.252,1.94,z),(.012,.22,.28),"paint") for z in (4.02,4.66)]; [box(B,(sg*1.268,1.94,z),(.012,.03,.05),"steel") for z in (4.22,4.86)]
    for k in range(6): box(B,(sg*(.52+.12*k),1.95,5.01),(.035,.20,.012),"dark")
box(B,(0,1.80,4.4),(.38,.12,.5),"paint",bev=.03)
# ------------------------------------------------------------------ post: turns
T=(0,1.7,2.35); TB=part("table",T,(0,1,0)); lathe(TB,[(1.70,.98),(1.80,.98),(1.80,.002)],"paint",44,"y",(0,0,2.35))
prism(TB,[(1.62,1.80),(1.50,1.98),(1.50,2.62),(1.72,2.78),(3.02,2.78),(3.26,2.55),(3.26,1.80)],-.62,.62,"paint")
for sg in (-1,1):
    box(TB,(sg*.628,2.26,2.0),(.012,.30,.34),"paint"); box(TB,(sg*.628,2.26,2.78),(.012,.30,.32),"paint"); [box(TB,(sg*.645,2.26,z),(.010,.03,.05),"steel") for z in (2.27,2.54)]
    prism(TB,[(1.95,2.70),(2.10,3.42),(2.60,3.42),(2.80,2.70)],sg*.38,sg*.52,"paint"); lathe(TB,[(sg*.36,.17),(sg*.56,.17),(sg*.56,.002)],"steel",24,"x",(0,3.20,2.35),"radial")
for k in range(5): box(TB,(0,2.02+k*.11,1.488),(.44,.022,.012),"dark")
rails(TB,.55,2.78,1.75,2.95,.12,4); rails(TB,-.55,2.78,1.75,2.95,.12,4)
# ------------------------------------------------------------------ antenna head: rises and falls
Hg=(0,3.20,2.35); G=part("cage",Hg,(1,0,0)); cyl(G,(-1.42,3.20,2.35),(1.42,3.20,2.35),.085,"steel",18); box(G,(0,3.24,2.42),(.34,.30,.34),"paint",bev=.05)
def dish(x,y,z,R,f=.42,n=40):
    """Parabola looking along -Z: skin, ribs behind, feed on three struts."""
    dp=lambda r:z+(R*R-0)/(4*f*R*2)-(r*r)/(4*f*R*2); rs=np.linspace(.02,R,8)
    lathe(G,[(dp(r),r) for r in rs[::-1]],"dish",n,"z",(x,y,0),(0,0,-1)); lathe(G,[(dp(r)+.035,r) for r in rs],"paint",n,"z",(x,y,0),(0,0,1)); lathe(G,[(dp(R)-.012,R+.004),(dp(R)-.012,R+.022),(dp(R)+.045,R+.022),(dp(R)+.045,R-.01)],"paint",n,"z",(x,y,0))
    for k in range(8):
        a=2*math.pi*k/8; rr=rs; P=[(x+math.cos(a)*r,y+math.sin(a)*r,dp(r)+.05) for r in (.10*R,.5*R,.95*R)]; [cyl(G,P[i],P[i+1],.016,"steel",6) for i in range(2)]
    F=dp(0)-R*.95
    for k in range(3): a=math.radians(90+120*k); cyl(G,(x+math.cos(a)*R*.82,y+math.sin(a)*R*.82,dp(R*.82)),(x,y,F),.012,"steel",6)
    lathe(G,[(F-.06,.002),(F-.06,.045),(F+.10,.055),(F+.14,.035),(F+.14,.002)],"white",18,"z",(x,y,0)); lathe(G,[(dp(0)+.04,.15*R),(dp(0)+.24,.13*R),(dp(0)+.24,.002)],"paint",18,"z",(x,y,0))
for sg in (-1,1): dish(sg*.86,3.36,1.98,.72); box(G,(sg*.86,3.30,2.36),(.16,.22,.16),"paint",bev=.03)
dish(0,4.02,2.06,.40); box(G,(0,3.72,2.38),(.07,.30,.07),"steel"); box(G,(0,2.86,2.02),(.26,.09,.10),"paint",bev=.02); lathe(G,[(1.915,.002),(1.915,.06),(1.93,.07)],"lens",18,"z",(-.10,2.86,0),(0,0,-1)); lathe(G,[(1.915,.002),(1.915,.035),(1.93,.04)],"lens",14,"z",(.10,2.86,0),(0,0,-1))
tyre_wheel(R,.20,.55,20,10); FLAT["dish"]=(176,180,164)
LT=(214,212,198); MK=[("door","257",-4.40,.52,1.78,.24,1.1,LT),("body","MONOLITH",-1.58,1.10,1.36,.13,1.2,LT),("body","КРАСУХА-4",4.35,1.12,2.17,.15,1.2,LT)]
if __name__=="__main__": M.finish("krasukha",make_painter((78,92,60),(74,86,56),(58,68,46),1.2,(.75,1.1),(72,84,56),MK),150)
