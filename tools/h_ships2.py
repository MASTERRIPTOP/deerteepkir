# -*- coding: utf-8 -*-
"""Run by h_ships.py java: the table of the six ships for the game, names, item files. z = metres from the middle, + to the stern."""
R_=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/"); AS=R_+"resources/assets/monolith_f35b/"
D8=lambda f:float(f)
T=dict(
 admiral=dict(type="HULL",nose=-80,tail=80,half=12.6,keel=7,freeboard=13.2,vMax=16.5,vRev=4,accel=.40,turn=.075,answer=.35,grip=1.2,heel=.025,sway=.0035,heave=.9,smoke=(14.3,27.2,19),camera=118,toughness=26000,mass=4.2e7,stand=14,deckTop=13.2,sam=True,carrier=True,
  box=[(-11.8,-6.8,-70,11.8,12.0,79),(-8.5,-3,-80,8.5,12.0,-70),(-23,9.6,8,-11.8,12.4,79),(-16,9.6,-46,-11.8,12.4,8),(11.8,9.6,-46,17.5,12.4,79),(11.5,12.4,-7,17.3,25.5,24.5),(12.8,25.5,-2,15.8,34,6)],
  bridge=True,seats=[(14.3,24.1,-2.54),(15.24,24.1,-2.44),(14.3,20.9,-3.94),(15.25,20.9,-3.84),(12.9,20.9,-1.2),(15.7,20.9,-1.2),(13.4,20.9,2),(15.2,20.9,2)],exit=(9.5,14.3,-4),watch=(14.3,27.0,-7.4),
  turrets=[((-17.6,12.105,66.61),3.0,False,3.1,.35,1.45,True),((15.2,12.105,-58.39),3.0,False,3.1,.35,1.45,True)],
  arms=[("ak630","GUN",3,8000,1,.006,(0,1)),("kalibr","MAP",29,8,16,0,())],silos=[(-3.0+2.0*(i%4),13.4,42.2+2.4*(i//4)-80) for i in range(8)]),
 gorshkov=dict(type="HULL",nose=-54,tail=54,half=6.4,keel=4.3,freeboard=5.6,vMax=19,vRev=5,accel=.75,turn=.13,answer=.55,grip=1.15,heel=.07,sway=.009,heave=1.3,smoke=(0,14.9,12),camera=76,toughness=9500,mass=4.5e6,stand=6.2,sam=True,
  box=[(-5.7,-4,-34,5.7,4.8,54),(-3.6,-3.4,-53,3.6,6.6,-34),(-5.4,4.8,-20,5.4,8.6,34),(-4.4,8.6,-17,4.4,14.4,3.5),(-2.4,14.4,-14,2.4,24,-4),(-2.8,8.6,7,2.8,14.4,16),(-5,8.6,20,5,11.8,34)],
  bridge=True,seats=[(0,13.1,-14.3),(.95,13.1,-14.2),(-2.6,13.1,-13),(2.6,13.1,-13),(0,13.1,-11.6),(-2.6,13.1,-10.5),(2.6,13.1,-10.5),(-4.8,6.7,36),(4.8,6.7,36),(-4.8,6.7,38)],exit=(-7.6,1,40),watch=(0,18.6,-16.2),
  turrets=[((0,8.5,-36.8),8.2,False,2.6,.15,1.2,False),((-4,12.85,24.7),2.3,False,3.1,.3,1.45,True),((4,12.85,24.7),2.3,False,3.1,.3,1.45,True)],
  arms=[("a192","GUN",13,120,30,.0016,(0,)),("zircon","MAP",29,16,16,0,()),("palash","GUN",3,6000,1,.005,(1,2))],silos=[(-2.0+1.33*(i%4),7.4,27.4+3.0*(i//4)-54) for i in range(8)]),
 burlak=dict(type="HULL",nose=-14,tail=14,half=4.4,keel=2.9,freeboard=2.2,vMax=8.5,vRev=5.5,accel=.95,turn=.40,answer=1.2,grip=1.7,heel=.05,sway=.026,heave=2,smoke=(1.7,9.5,0),camera=34,toughness=2000,mass=6.5e5,stand=3.2,
  box=[(-4.1,-2.6,-11.5,4.1,1.8,14),(-2.6,-1.6,-14,2.6,3.2,-11.5),(-3,1.8,-9.2,3,6.8,1.2),(-2.4,6.8,-8,2.4,9.6,-3.4)],
  bridge=True,seats=[(0,8.4,-6.24),(.95,8.4,-6.14),(-1.3,8.4,-4.9),(1.3,8.4,-4.9),(-3.0,2.95,5.4),(3.0,2.95,5.4),(-3.0,2.95,6.9),(3.0,2.95,6.9)],exit=(-5.6,1,5),watch=(0,11.2,-8.6),
  turrets=[((-1.9,10.4,-7.4),1.35,False,2.6,.3,1.1,False),((1.9,10.4,-7.4),1.35,False,2.6,.3,1.1,False)],arms=[("monitor","WATER",0,1,1,0,(0,1))],silos=[]),
 rybak=dict(type="HULL",nose=-18,tail=18,half=4.2,keel=3.1,freeboard=2.7,vMax=7.5,vRev=3.2,accel=.55,turn=.25,answer=.8,grip=1.4,heel=.05,sway=.026,heave=1.8,smoke=(0,10.9,-1.5),camera=42,toughness=1900,mass=5e5,stand=4.4,net=(0,-3,25),
  box=[(-4.0,-2.8,-13,4.0,2.4,18),(-2.6,-2,-18,2.6,4.6,-13),(-3.1,2.4,-11,3.1,8.4,-.6),(-2.5,8.4,-10.3,2.5,10.9,-5)],
  bridge=True,seats=[(0,9.9,-8.34),(.95,9.9,-8.24),(-1.4,9.9,-6.9),(1.4,9.9,-6.9),(-3.2,3.75,7.6),(3.2,3.75,7.6),(-3.2,3.75,9.4),(3.2,3.75,12)],exit=(-5.4,1,6),watch=(0,12.4,-11.0),turrets=[],arms=[],silos=[]),
 lazur=dict(type="HULL",nose=-22,tail=20.6,half=4.3,keel=1.9,freeboard=3.0,vMax=15.5,vRev=5,accel=1.0,turn=.27,answer=1.0,grip=1.4,heel=.06,sway=.015,heave=1.9,smoke=(0,.5,20),camera=48,toughness=1300,mass=3.4e5,stand=5.0,tone=1.15,pool=(0,9.26,7.0),
  box=[(-4.0,-1.6,-17,4.0,2.5,20.4),(-2,-1,-22,2,4.2,-17),(-3.1,2.5,-9.4,3.1,6.2,10.6),(-2.4,6.2,-6,2.4,8.8,5.6),(-1.6,8.8,2,1.6,11.7,5.6),(-3.8,5.9,10.6,3.8,6.3,15.2)],
  bridge=True,seats=[(0,8.0,-4.04),(.69,8.0,-3.94),(-1.2,5.2,-6.0),(1.2,5.2,-6.0),(-2.0,4.12,13.9),(2.0,4.12,13.9),(-.45,9.95,7.0),(.45,9.95,7.0)],exit=(-5.4,.8,12),watch=(0,10.9,-5.6),turrets=[],arms=[],silos=[]),
 strela=dict(type="PLANING",nose=-4.1,tail=4.4,half=1.22,keel=.45,freeboard=.95,vMax=31,vRev=5,accel=6.5,turn=.95,answer=3.0,grip=3.0,heel=.42,sway=.036,heave=7,plane=6,camera=13,toughness=240,mass=2200,stand=1.2,tone=1.45,lever=False,
  box=[(-1.2,-.4,-3.4,1.2,.9,4.2),(-.6,-.1,-4.1,.6,1.2,-3.4)],seats=[(-.45,1.55,.42),(.45,1.55,.42),(-.68,1.5,2.62),(0,1.5,2.62),(.68,1.5,2.62)],exit=(-2.3,.4,.4),watch=(0,2.6,1.5),turrets=[],arms=[],silos=[]))
f=lambda v:("%.6g"%v); v3=lambda t:"v(%s)"%", ".join(f(x) for x in t); L_=lambda a:"new V3[]{%s}"%", ".join(map(v3,a))
o=["package com.monolith.f35b.physics;\n","import com.monolith.f35b.physics.Ship.*;\n","/** Ships of the second hundred. Written by tools/h_ships.py: change the table there, not here. */","final class ShipMore {","    private static V3 v(double x, double y, double z) { return new V3(x, y, z); }","    static Spec[] all() {","        Spec k; java.util.List<Spec> l = new java.util.ArrayList<>();"]
for id,k in T.items():
    l=['k = new Spec("%s", Ship.%s);'%(id,k["type"])]+["k.%s = %s;"%(q,f(k[q])) for q in("nose","tail","half","keel","freeboard","vMax","vRev","accel","turn","answer","grip","heel","sway","heave","plane","camera","toughness","mass","stand","tone") if q in k]
    l+=["k.%s = true;"%q for q in("sam","carrier","bridge") if k.get(q)]+(["k.lever = false;"] if not k.get("lever",True) else [])+["k.box = new double[][]{%s};"%", ".join("{%s}"%", ".join(f(x) for x in b) for b in k["box"]),"k.seats = %s;"%L_(k["seats"]),"k.exit = %s; k.watch = %s;"%(v3(k["exit"]),v3(k["watch"]))]
    l+=["k.%s = %s;"%(q,v3(k[q])) for q in("net","pool","smoke") if q in k]
    if k["turrets"]: l.append("k.turrets = new Turret[]{%s};"%", ".join("new Turret(%s, %s, %s, %s, %s, %s, %s)"%(v3(a),f(b),str(c).lower(),f(d),f(e),f(g),str(h).lower()) for a,b,c,d,e,g,h in k["turrets"]))
    if k["arms"]: l.append("k.arms = new Arm[]{%s};"%", ".join('new Arm("%s", Ship.%s, %d, %d, %d, %s%s)'%(a,b,c,d,e,f(g),"".join(", %d"%x for x in h)) for a,b,c,d,e,g,h in k["arms"]))
    if k["silos"]: l.append("k.silos = %s;"%L_(k["silos"]))
    if id=="admiral": l.append("k.deck = ShipMore::flight;")
    if id=="gorshkov": l.append("k.deck = (x, z) -> z > 34.6 && z < 53.6 && Math.abs(x) < 5.4 ? 5.24 : Double.NaN;")
    if id=="lazur": l.append("k.deck = (x, z) -> z > 7.0 && z < 15.4 && Math.abs(x) < 3.95 ? 6.65 : Double.NaN;")
    o.append("        "+" ".join(l)+" l.add(k);")
arr=lambda a:"{%s}"%", ".join(f(x-80 if a is CVZ_ else x) for x in a); CVZ_=(0,8,40,70,92,125,150,160)
ns={}; src=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),"h_ships.py"),encoding="utf-8").read(); ln=[x for x in src.splitlines() if x.startswith("CVZ=")][0]; exec(ln,ns)
o+=["        return l.toArray(new Spec[0]);","    }","    /** Outline and height of the flight deck of the carrier: the last thirty four metres go up. */","    private static final double[] Z = {%s}, L = {%s}, R = {%s};"%(", ".join(f(x-80) for x in ns["CVZ"]),", ".join(f(x) for x in ns["CVL"]),", ".join(f(x) for x in ns["CVR"])),
"    private static double along(double[] a, double z) { for (int i = 1; i < Z.length; i++) if (z <= Z[i]) return a[i - 1] + (a[i] - a[i - 1]) * (z - Z[i - 1]) / (Z[i] - Z[i - 1]); return a[a.length - 1]; }",
"    static double flight(double x, double z) {","        if (z < -80 || z > 80 || x < along(L, z) || x > along(R, z)) return Double.NaN;","        double u = -46 - z;","        return %s + (u > 0 ? 4.6 * u * u / 1156 : 0);"%f(ns["CVY"]),"    }","    private ShipMore() { }","}"]
open(R_+"java/com/monolith/f35b/physics/ShipMore.java","w").write("\n".join(o)+"\n")
W=(("w_zircon","«Циркон» (карта)","Zircon (map)"),("w_a192","А-192, 130 мм","A-192, 130 mm"),("w_palash","«Палаш»","Palash"),("w_monitor","Лафетные стволы","Water monitors"),("net_down","Трал за бортом: держи 5–15 км/ч","The net is out: keep 5 to 15 km/h"),("net_up","Трал на борту","The net is aboard"),("net_how","[%s] трал","[%s] net"),("net_shallow","Мелко: тралу нужно хотя бы 5 метров","Too shallow: the net needs five metres"),
 ("net_slow","Слишком медленно для трала","Too slow for the net"),("net_fast","Слишком быстро: рыба уходит","Too fast: the fish get away"),("net_catch","Улов: %s","The catch: %s"),("net_full","В трале: %s","In the net: %s"),("net_none","Пусто. Ходи по глубокой воде","Nothing. Try deeper water"),("tow_how","Буксир: трос на оба борта, и тяни","Tow: a rope to both hulls, then pull"),
 ("cat_ready","Катапульта: полный газ","Catapult: full throttle"),("cat_go","Старт!","Launch!"),("wire","Трос пойман","Hooked"),("deck_far","Палуба: %s км","Deck: %s km"),("deck_line","глиссада %s, курс %s","glide path %s, line %s"),("deck_ok","в норме","good"),("deck_low","ниже на %s м","%s m low"),("deck_high","выше на %s м","%s m high"),("deck_left","левее на %s м","%s m left"),("deck_right","правее на %s м","%s m right"),("deck_gear","выпусти шасси","gear down"))
for q in("ru","en"):
    p=AS+"lang/%s.json"%{"ru":"ru_ru","en":"en_us"}[q]; d=json.load(open(p,encoding="utf-8"))
    for id,(k,_) in Sh.items():
        for w in("entity","item"): d["%s.monolith_f35b.%s"%(w,id)]=k[q]
    for a,ru,en in W: d["hud.monolith_f35b."+a]=ru if q=="ru" else en
    d["subtitles.monolith_f35b.piston_engine"]="Гудит поршневой мотор" if q=="ru" else "Piston engine drones"
    json.dump(d,open(p,"w",encoding="utf-8"),ensure_ascii=False,indent=2)
for id in Sh: json.dump({"model":{"type":"minecraft:model","model":"monolith_f35b:item/"+id}},open(AS+"items/%s.json"%id,"w"),indent=2); json.dump({"parent":"minecraft:item/generated","textures":{"layer0":"monolith_f35b:item/"+id}},open(AS+"models/item/%s.json"%id,"w"),indent=2)
json.dump(list(Sh),open(os.path.join(os.path.dirname(os.path.abspath(__file__)),"h_ships.json"),"w")); print(len(Sh),"ships")
