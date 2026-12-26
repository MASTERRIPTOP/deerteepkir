# -*- coding: utf-8 -*-
"""Patriot PAC-3 launcher on an eight-wheeled HEMTT: flat face with two big panes, four long canisters on a frame that turns and rises."""
from riglib import *; from riglib_caps import CAPS
from tracklib import pair
B="body"; part(B); AX=(-3.95,-2.40,2.20,3.75); R=.66
for sg in (-1,1):
    box(B,(sg*.46,1.10,.1),(.06,.16,5.1),"dark")
    for z in AX: box(B,(sg*.80,R,z),(.28,.10,.11),"dark",bev=.02); cyl(B,(sg*.60,R,z-.06),(sg*.60,1.12,z+.2),.05,"steel",8)
for z in AX: cyl(B,(-.7,R,z),(.7,R,z),.09,"dark",10); M.blob(B,(0,R,z),(.23,.23,.25),"dark",12,8)
cyl(B,(0,.82,-3.8),(0,.78,3.6),.06,"steel",10)
# ------------------------------------------------------------------ cab: upright, straight, bolted together
ZF,ZB,Y0,YW,YT=-5.05,-3.10,1.18,2.02,2.92; W=1.24
quad(B,(-W,Y0,ZF),(W,Y0,ZF),(W,YW,ZF),(-W,YW,ZF),"paint",(0,0,-1)); face(B,[(-W,YW,ZF),(W,YW,ZF),(W-.05,YT-.06,ZF+.16),(-W+.05,YT-.06,ZF+.16)],[(.04,.485,.08,.90),(.515,.96,.08,.90)],(0,.2,-1),"paint","glass"); part("glass")
quad(B,(-W+.05,YT-.06,ZF+.16),(W-.05,YT-.06,ZF+.16),(W-.10,YT,ZF+.30),(-W+.10,YT,ZF+.30),"paint",(0,1,-.5)); quad(B,(-W+.10,YT,ZF+.30),(W-.10,YT,ZF+.30),(W-.10,YT,ZB),(-W+.10,YT,ZB),"paint",(0,1,0)); quad(B,(-W,Y0,ZB),(W,Y0,ZB),(W-.10,YT,ZB),(-W+.10,YT,ZB),"paint",(0,0,1)); quad(B,(-W,Y0,ZF),(W,Y0,ZF),(W,Y0,ZB),(-W,Y0,ZB),"dark",(0,-1,0))
box(B,(0,1.56,ZF-.012),(.70,.28,.02),"dark"); [box(B,(0,1.36+k*.08,ZF-.03),(.68,.016,.014),"paint") for k in range(6)]; prism(B,[(-5.34,.74),(-5.36,1.10),(-5.05,1.14),(-5.05,.74)],-1.24,1.24,"dark"); [box(B,(sg*1.0,1.32,ZF-.03),(.17,.11,.04),"dark",bev=.01) for sg in (-1,1)]
xs=lambda y:W-.05*max(0,(y-YW)/(YT-.06-YW))
for sg,d in ((-1,"l"),(1,"r")):
    P=lambda z,y,e=0.:(sg*(xs(y)+e),y,z); o=(sg,.05,0); D0,D1=-4.72,-3.70
    quad(B,P(ZF,Y0),P(D0,Y0),P(D0,YW),P(ZF,YW),"paint",o); quad(B,P(ZF,YW),P(D0,YW),P(D0,YT-.06),P(ZF+.16,YT-.06),"paint",o); quad(B,P(ZF+.16,YT-.06),P(ZB,YT-.06),(sg*(W-.10),YT,ZB),(sg*(W-.10),YT,ZF+.30),"paint",(sg,.6,0)); quad(B,P(D1,Y0),P(ZB,Y0),P(ZB,YT-.06),P(D1,YT-.06),"paint",o)
    n=part("door_"+d,(sg*W,2.0,D0),(0,1,0)); e=.014; quad(n,P(D0-.01,Y0,e),P(D1+.01,Y0,e),P(D1+.01,YW,e),P(D0-.01,YW,e),"paint",o); face(n,[P(D0-.01,YW,e),P(D1+.01,YW,e),P(D1+.01,YT-.10,e),P(D0-.01,YT-.10,e)],[(.09,.91,.07,.88)],o,"paint",n); quad(n,P(D0,Y0+.01,-.05),P(D1,Y0+.01,-.05),P(D1,YW,-.05),P(D0,YW,-.05),"dark",(-sg,0,0)); box(n,(sg*(W+.03),1.88,-3.84),(.02,.025,.09),"steel")
    f=lambda t,x,z:(x,R+math.sin(t)*.84,z-math.cos(t)*.84)
    for z in AX:
        for k in range(6): t0,t1=[math.radians(16+(k+j)*24.67) for j in (0,1)]; m=(t0+t1)/2; quad(B,f(t0,sg*.80,z),f(t0,sg*1.26,z),f(t1,sg*1.26,z),f(t1,sg*.80,z),"dark",(0,math.sin(m),-math.cos(m)))
    for dx,r in ((-.08,.075),(.09,.075)): lathe(B,[(-5.10,.002),(-5.10,r*.9),(-5.07,r)],"lamp",18,"z",(sg*1.0+dx,1.32,0),(0,0,-1))
    cyl(B,(sg*1.18,2.62,-4.86),(sg*1.46,2.66,-5.02),.014,"steel",6); box(B,(sg*1.50,2.44,-5.02),(.10,.26,.03),"dark",bev=.01); quad(B,(sg*1.42,2.22,-4.985),(sg*1.58,2.22,-4.985),(sg*1.58,2.67,-4.985),(sg*1.42,2.67,-4.985),"mirror",(0,0,1)); [box(B,(sg*x,YT+.03,ZF+.40),(.05,.03,.04),"amber") for x in (.25,.85)]; [box(B,(sg*1.18,y,-4.95),(.10,.02,.17),"steel") for y in (.66,.94)]
# ------------------------------------------------------------------ engine behind the cab, generator, deck
box(B,(0,1.86,-2.45),(1.10,.58,.55),"paint",bev=.06); [box(B,(0,2.46,z),(.92,.012,.05),"dark") for z in np.arange(-2.85,-2.0,.13)]; [box(B,(sg*1.105,1.86,-2.45+q*.14),(.012,.40,.045),"dark") for sg in (-1,1) for q in range(-3,4)]; cyl(B,(1.12,1.9,-1.75),(1.12,3.05,-1.75),.09,"burnt",14); lathe(B,[(2.42,.22),(2.62,.24),(2.66,.10),(2.665,.002)],"dark",20,"y",(-.62,0,-2.7))
box(B,(0,1.32,1.55),(1.22,.06,3.35),"paint",bev=.02); box(B,(0,1.64,-1.32),(1.10,.26,.36),"paint",bev=.04); [box(B,(sg*.45,1.66,-1.69),(.34,.18,.01),"dark") for sg in (-1,1)]
for sg in (-1,1): prism(B,[(-1.45,.78),(-1.45,1.24),(1.20,1.24),(1.20,.78)],sg*.74,sg*1.24,"paint"); [box(B,(sg*1.248,1.02,z),(.010,.17,.38),"paint") for z in (-1.0,-.12,.76)]; box(B,(sg*1.05,1.14,4.92),(.20,.09,.03),"dark"); box(B,(sg*1.10,1.14,4.955),(.10,.055,.008),"redlamp"); [lathe(B,[(.70,.12),(.70,.15),(1.44,.15),(1.44,.12)],"paint",16,"y",(sg*1.12,0,z)) for z in (1.42,4.62)]
# ------------------------------------------------------------------ launcher
t=part("table"); lathe(t,[(1.38,1.06),(1.50,1.06),(1.56,.98)],"steel",36,"y",(0,0,2.35)); lathe(t,[(1.56,1.02),(1.68,1.00),(1.69,.002)],"paint",36,"y",(0,0,2.35))
for sg in (-1,1): prism(t,[(2.5,1.66),(3.2,2.14),(3.95,2.14),(4.05,1.66)],sg*.92,sg*1.08,"paint"); box(t,(sg*.86,1.84,1.55),(.20,.17,.40),"paint",bev=.03)
c=part("cage",(0,1.95,3.55),(1,0,0)); [box(c,(sg*.78,2.00,1.0),(.08,.09,2.7),"paint",bev=.02) for sg in (-1,1)]; [box(c,(0,1.98,z),(.74,.05,.07),"paint") for z in np.arange(-1.4,3.6,.8)]; cyl(c,(-1.10,1.95,3.55),(1.10,1.95,3.55),.11,"steel",18)
P=part("pod",(0,1.95,3.55),(1,0,0)); Z0,Z1=-1.75,3.95
for x,y,z in CAPS["patriot"]:
    box(P,(x,y,(Z0+Z1)/2),(.495,.475,(Z1-Z0)/2),"tube",bev=.05); [box(P,(x,y,z),(.512,.492,.045),"paint",bev=.02) for z in np.linspace(Z0+.12,Z1-.12,8)]; quad(P,(x-.42,y+.40,Z0-.004),(x+.42,y+.40,Z0-.004),(x+.42,y-.40,Z0-.004),(x-.42,y-.40,Z0-.004),"dark",(0,0,-1)); quad(P,(x-.42,y+.40,Z1+.004),(x+.42,y+.40,Z1+.004),(x+.42,y-.40,Z1+.004),(x-.42,y-.40,Z1+.004),"dark",(0,0,1))
    [box(P,(x+q,y,Z1+.03),(.012,.40,.03),"steel") for q in (-.2,.2)]
cap=part("cap"); box(cap,(0,0,-.02),(.43,.41,.02),"paint",bev=.0); [box(cap,(0,0,-.045),(.40,.014,.012),"dark",rot((0,0,1),a)) for a in (42,-42)]
p=part("jack"); lathe(p,[(.44,.10),(1.4,.10)],"chrome",16,"y"); lathe(p,[(.36,.002),(.36,.28),(.42,.28),(.46,.14)],"steel",20,"y"); lathe(p,[(.36,.28),(.36,.002)],"dark",20,"y",(0,0,0),(0,-1,0))
for nme,r,k in (("ram0",.13,"paint"),("ram1",.10,"chrome")): part(nme); cyl(nme,(0,0,0),(0,0,1.5),r,k,20); lathe(nme,[(1.40,r+.03),(1.50,r+.03)],"steel",20,"z")
s=part("radar",(-.62,2.0,-1.32),(0,1,0)); cyl(s,(-.62,1.9,-1.32),(-.62,2.9,-1.32),.05,"steel",12); box(s,(-.62,3.02,-1.32),(.26,.16,.06),"radar",bev=.02)
tyre_wheel(R,.22,.55,22,10); LT=(60,54,42); MK=[("pod","PATRIOT",1.1,2.3,3.90,.42,.95,LT),("pod","МОНОЛИТ",1.1,2.0,2.86,.36,.95,LT),("door","PAC-3",-4.20,.72,1.80,.20,1.1,LT)]
if __name__=="__main__": M.TEX=2560; M.finish("patriot",make_painter((178,160,122),(164,146,108),(150,132,98),.8,(.5,1.0),(170,152,116),MK,dust=(176,158,122)),150)
