# -*- coding: utf-8 -*-
"""MONOLITH "Shershen": a square-shouldered utility pickup with a twenty-tube 80 mm rocket pod. 5.05 long, 1.90 wide."""
from pickuplib import *
PZ=1.98; HY=2.34
R0=[(0,0)]+[(.110*math.sin(a),.110*math.cos(a)) for a in np.linspace(0,2*math.pi,8)[:-1]]+[(.212*math.sin(a),.212*math.cos(a)) for a in np.linspace(0,2*math.pi,13)[:-1]]
TUBES=[(x,HY+y,PZ-.74) for x,y in R0]
if __name__=="__main__":
    t=Truck(wb=3.00,W=.935,flare=.012,sill=.62,waist=.88,yh0=1.21,yb=1.265,rise=.0,yr=1.875,crown=.045,zs=-2.00,zc=-1.10,zf=-2.24,zr=2.66,lean=.02,square=4.5,R=.41,Ra=.47,tx=.76,tw=.115,rim=.52,trimw=.030,
     zw0=-1.13,zw1=-.62,wc=.09,gb=.855,gt=.735,zb0=.98,zb1=.93,zd0=-.93,zd1=.08,zd2=.89,zd2t=.86,mz=.10,handle="dark",darkmirror=True,seat=.80,zs1=-.10,zs2=.54,floor=.86,shocks=False)
    part("body"); part("headlight"); part("taillight")
    t.front(); t.bonnet(.028,.020); t.glasshouse(); t.doors(); t.arches(); t.bed(); t.rear_bumper("dark",.10); t.chassis(); t.cabin()
    # nose: pressed frame, seven slots, round lamps, straight steel bumper
    t.patch("body",-.80,.80,.86,1.16,"paint",.004,n=17,h=.014)
    for y in(.90,.96,1.02,1.08): t.patch("body",-.40,.40,y,y+.032,"bore",.021,n=9,m=2)
    for sg in(-1,1):
        x=sg*.60; z=t.nose(x,1.01,.02)[2]; lathe("body",[(z+.02,.135),(z-.022,.135),(z-.026,.112),(z-.004,.108)],"steel",30,"z",(x,1.01,0)); lathe("headlight",[(z-.004,.110),(z-.018,.095),(z-.028,.055),(z-.031,.002)],"lamp",30,"z",(x,1.01,0),(0,0,-1))
        for a in(-1,0,1): cyl("body",(x+a*.055,1.115,z-.030),(x+a*.055,.905,z-.030),.0055,"dark",5)
        a,b=sorted((sg*.76,sg*.88)); t.patch("body",a,b,.78,.84,"amber",.004,n=5,h=.02)
        box("body",(sg*.50,.66,-2.34),(.030,.05,.07),"red",bev=.01); box("body",(sg*.50,.66,-2.20),(.05,.06,.12),"dark")
        z=t.zr; xx=t.W-.09; 
        for y,k,p in((1.10,"redlamp","taillight"),(1.00,"amber","body"),(.92,"white","body")): lathe(p,[(z-.01,.045),(z+.018,.043),(z+.028,.030),(z+.030,.002)],k,20,"z",(sg*xx,y,0),(0,0,1))
        box("body",(sg*(t.W-.10),.54,-.02),(.05,.035,.85),"dark",bev=.012)
        # plates bolted over the rear windows, with a slot
        q=[t.sq(sg,.13,1.29,.022),t.sq(sg,.84,1.29,.022),t.sq(sg,.82,1.80,.022),t.sq(sg,.13,1.80,.022)]; n="door_r"+("l" if sg<0 else "r"); face(n,q,[(.18,.82,.62,.80)],(sg,.2,0),"era",inset=.01,gkind="glass")
        for u in(.06,.5,.94):
            for v in(.08,.92): p=bil(q,u,v); M.blob(n,(p[0]+sg*.004,p[1],p[2]),(.008,.014,.014),"steel",8,5)
    prism("body",[(-2.40,.56),(-2.40,.75),(-2.22,.75),(-2.22,.56)],-.93,.93,"dark"); box("body",(0,.70,-2.46),(.25,.07,.075),"dark",bev=.02); lathe("body",[(-.15,.050),(.15,.050)],"steel",16,"x",(0,.70,-2.50)); box("body",(0,.60,-2.50),(.045,.035,.02),"red")
    # spare wheel lies on the bonnet, roof hatch, whip aerial, exhaust up the corner of the cab
    for q in((1.255,.25),): pass
    lathe("body",[(1.27,.22),(1.275,.33),(1.30,.385),(1.42,.385),(1.455,.33),(1.46,.22)],"tyre",32,"y",(0,0,-1.62)); lathe("body",[(1.445,.225),(1.39,.18),(1.40,.06),(1.40,.002)],"rim",28,"y",(0,0,-1.62),(0,1,0))
    box("body",(0,1.925,.10),(.30,.018,.27),"paint",bev=.012); box("body",(.22,1.95,.10),(.02,.012,.07),"dark")
    for x in(-.5,.5): box("body",(x,1.915,.22),(.03,.018,.42),"dark")
    cyl("body",(-.62,1.90,.78),(-.62,1.98,.78),.022,"dark",8); cyl("body",(-.62,1.98,.78),(-.66,3.05,.98),.006,"dark",5,r2=.003)
    for x,z in((-.62,1.20),(.62,1.20),(-.62,1.18)): pass
    for sg in(-1,1): box("body",(sg*.52,1.00,1.17),(.20,.13,.10),"era",bev=.012); box("body",(sg*.60,1.00,2.42),(.13,.13,.18),"era",bev=.012)
    # ------------------------------------------------------------ launcher
    n=part("mount",(0,.88,PZ),(0,1,0)); lathe(n,[(.875,.42),(.93,.42),(.95,.36),(.95,.002)],"dark",36,"y",(0,0,PZ),(0,1,0)); lathe(n,[(.95,.20),(1.35,.14),(1.80,.13),(1.84,.17),(1.88,.17),(1.88,.002)],"paint",24,"y",(0,0,PZ))
    for sg in(-1,1):
        prism(n,[(PZ-.11,1.86),(PZ-.05,HY+.07),(PZ+.05,HY+.07),(PZ+.11,1.86)],sg*.30,sg*.335,"paint"); box(n,(sg*.18,1.88,PZ),(.15,.022,.10),"paint",bev=.01); lathe(n,[(sg*.335,.055),(sg*.365,.055),(sg*.368,.002)],"steel",16,"x",(0,HY,PZ),(sg,0,0))
    box(n,(-.43,2.21,PZ-.02),(.085,.10,.13),"dark",bev=.02); quad(n,(-.49,2.14,PZ-.152),(-.37,2.14,PZ-.152),(-.37,2.27,PZ-.152),(-.49,2.27,PZ-.152),"lens",(0,0,-1)); cyl(n,(-.35,2.18,PZ),(-.30,2.18,PZ),.03,"steel",8)
    n=part("gun",(0,HY,PZ),(1,0,0)); a,b=PZ-.72,PZ+.70
    lathe(n,[(a,.262),(a+.02,.270),(b-.02,.270),(b,.262)],"tube",40,"z",(0,HY,0))
    for z in(a+.12,PZ-.18,PZ+.18,b-.12): lathe(n,[(z-.02,.270),(z-.016,.280),(z+.016,.280),(z+.02,.270)],"dark",40,"z",(0,HY,0))
    lathe(n,[(a,.262),(a,.002)],"steel",40,"z",(0,HY,0),(0,0,-1)); lathe(n,[(b,.262),(b,.002)],"steel",40,"z",(0,HY,0),(0,0,1))
    for x,y in R0:
        for F,z in((-1,a),(1,b)): lathe(n,[(z,.047),(z+F*.022,.047),(z+F*.022,.041),(z+F*.004,.041)],"dark",14,"z",(x,HY+y,0)); lathe(n,[(z+F*.004,.041),(z+F*.004,.002)],"bore",14,"z",(x,HY+y,0),(0,0,F))
    n=part("cap"); lathe(n,[(.02,.038),(-.03,.037),(-.085,.022),(-.11,.002)],"red",14,"z",(0,0,0))
    t.wheel(8,"steel")
    _p=make_painter((88,96,64),(58,66,46),(38,38,32),cover=(.25,.72),dust=(112,100,76),rim=(74,80,56),marks=[("door_f","ШЕРШЕНЬ",-.42,.62,.84,.115,.8,(206,196,150)),("gun","С-8",1.98,.36,2.42,.15,.1,(206,196,150))])
    M.finish("shershen",_p,110)
