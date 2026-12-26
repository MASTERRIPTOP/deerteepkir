# -*- coding: utf-8 -*-
"""MONOLITH Bukovel, in METRES: a man-high station on a tripod. Feet at y = 0, panels look all around."""
from riglib import *
B="body"; part(B)
for k in range(3):
    a=math.radians(90+120*k); d=V3((math.cos(a),0,math.sin(a))); cyl(B,tuple(d*.09+V3((0,.86,0))),tuple(d*.66+V3((0,.03,0))),.024,"steel",12); cyl(B,tuple(d*.38+V3((0,.44,0))),(0,.40,0),.012,"steel",8); lathe(B,[(0,.07),(.025,.07),(.045,.03),(.045,.002)],"rubber",16,"y",tuple(d*.67)); box(B,tuple(d*.10+V3((0,.86,0))),(.035,.045,.035),"dark",rot((0,1,0),-math.degrees(a)),bev=.008)
cyl(B,(0,.38,0),(0,1.02,0),.040,"paint",18); lathe(B,[(.80,.075),(.92,.075),(.95,.055)],"dark",20,"y")
# electronics case with handles, plugs, cooling fins
box(B,(0,1.24,0),(.27,.21,.17),"paint",bev=.025); box(B,(0,1.24,-.176),(.225,.165,.008),"shell",bev=.0); box(B,(-.09,1.27,-.188),(.10,.075,.004),"screen"); [lathe(B,[(-.200,.002),(-.200,.015),(-.184,.018)],"dark",12,"z",(.07+.05*k,1.31,0),(0,0,-1)) for k in range(3)]; [lathe(B,[(-.196,.002),(-.196,.018),(-.184,.021)],"steel",14,"z",(-.15+.10*k,1.12,0),(0,0,-1)) for k in range(4)]
for k in range(9): box(B,(-.22+.055*k,1.24,.182),(.008,.175,.018),"paint")
for sg in (-1,1): box(B,(sg*.292,1.24,0),(.010,.010,.09),"dark"); [box(B,(sg*.282,1.24,z),(.016,.012,.012),"dark") for z in (-.09,.09)]
# battery on the ground and the cable
box(B,(.46,.13,.36),(.20,.13,.14),"shell",bev=.02); box(B,(.46,.27,.36),(.08,.012,.02),"dark"); pts=[(.30,.18,.30),(.20,.10,.22),(.12,.30,.17),(.10,.70,.18),(.08,1.05,.17)]; [cyl(B,pts[i],pts[i+1],.012,"rubber",8) for i in range(4)]
# mast with four flat panels and a crown of rods
cyl(B,(0,1.44,0),(0,1.98,0),.035,"steel",16)
for k in range(4):
    a=math.radians(45+90*k); d=V3((math.cos(a),0,math.sin(a))); Q=rot((0,1,0),90-math.degrees(a)); box(B,tuple(d*.165+V3((0,1.72,0))),(.115,.17,.030),"panel",Q,bev=.0); box(B,tuple(d*.199+V3((0,1.72,0))),(.095,.150,.004),"white",Q); box(B,tuple(d*.09+V3((0,1.72,0))),(.02,.03,.06),"steel",Q)
lathe(B,[(1.94,.10),(1.99,.16),(2.03,.16),(2.05,.10),(2.05,.002)],"paint",26,"y")
for k in range(6): a=2*math.pi*k/6; h=.52 if k%2 else .36; p=(math.cos(a)*.125,2.04,math.sin(a)*.125); lathe(B,[(2.03,.018),(2.07,.018),(2.09,.011),(2.09+h,.009),(2.10+h,.002)],"dark",10,"y",(p[0],0,p[2])); lathe(B,[(2.06,.021),(2.075,.021)],"red",10,"y",(p[0],0,p[2]))
lathe(B,[(2.05,.05),(2.30,.05),(2.36,.03),(2.375,.002)],"white",20,"y")
L=part("lamp",(0,1.5,0),(0,1,0)); lathe(L,[(1.45,.030),(1.47,.034),(1.515,.030),(1.53,.002)],"led",16,"y",(.18,0,-.08)); box(L,(.135,1.31,-.1925),(.012,.012,.003),"led")
FLAT.update(shell=(58,62,54),panel=(70,76,62),led=(236,250,238))
if __name__=="__main__": M.TEX=1024; M.DEN=300; M.finish("bukovel",make_painter((96,104,78),(90,98,72),(80,88,64),2.,(.9,1.5),(80,88,64),[("body","БУКОВЕЛЬ",0,.24,1.34,.055,.26,(210,208,190))]),255)
