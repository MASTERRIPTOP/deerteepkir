# -*- coding: utf-8 -*-
"""MONOLITH 2S25M Sprut-SDM1, in METRES: a welded boat 7.1 long, 3.15 wide, seven small wheels a side, two water jets, 125 mm gun."""
from tracklib import *
B="hull"; part(B); RD=1.62; XI=.96; XO=1.57
sweep(B,[(-3.58,1.12),(-3.40,1.30),(-1.78,RD),(1.2,RD),(3.42,RD-.02),(3.52,1.30),(3.40,.52),(3.0,.42,"dark"),(-2.55,.42),(-3.30,.72)],-XI,XI)
for sg in (-1,1):
    grid(B,[[(sg*XI,y,z) for z,y in ((-3.58,1.12),(-1.78,1.30),(1.2,1.30),(3.5,1.30))],[(sg*XI,y,z) for z,y in ((-3.30,.72),(-2.55,.42),(1.2,.42),(3.0,.42))]],out=(sg,0,0),kind="dark")
    # sponsons with a chamfered edge, bow carried over the tracks
    S=[(XI,1.02),(XO,1.06),(XO,1.38),(1.40,RD)]
    for (xa,ya),(xb,yb),k,o in zip(S,S[1:],("dark","paint","paint"),((0,-1,0),(sg,0,0),(sg,.8,0))): quad(B,(sg*xa,ya,-2.95),(sg*xa,ya,3.45),(sg*xb,yb,3.45),(sg*xb,yb,-2.45 if yb>1.4 else -2.95),k,o)
    quad(B,(sg*XI,RD,-1.78),(sg*1.40,RD,-2.0),(sg*1.40,RD,3.42),(sg*XI,RD,3.42),"paint",(0,1,0)); quad(B,(sg*XI,1.30,-3.40),(sg*XO,1.38,-2.95),(sg*1.40,RD,-2.0),(sg*XI,RD,-1.78),"paint",(sg*.2,.9,-.4)); quad(B,(sg*XI,1.12,-3.58),(sg*XO,1.06,-2.95),(sg*XO,1.38,-2.95),(sg*XI,1.30,-3.40),"paint",(sg*.5,.2,-1))
    quad(B,(sg*XI,1.02,3.45),(sg*XO,1.06,3.45),(sg*XO,1.38,3.45),(sg*1.40,RD,3.45),"paint",(0,0,1)); quad(B,(sg*XI,1.02,3.45),(sg*1.40,RD,3.45),(sg*XI,RD,3.45),(sg*XI,1.3,3.45),"paint",(0,0,1))
    for z0,z1 in ((-2.70,-1.72),(-1.68,-.70),(-.66,.32),(.36,1.34),(1.38,2.36),(2.40,3.35)): plate(B,[(sg*XO,1.08,z0),(sg*XO,1.08,z1),(sg*XO,1.37,z1),(sg*XO,1.37,z0)],(sg,0,0),2,1,.035,"paint"); pair(B,[(sg*(XO+.005),1.07,z0),(sg*(XO+.005),1.07,z1),(sg*(XO+.005),.82,z1),(sg*(XO+.005),.82,z0)],(sg,0,0),"rubber","rubber")
    # water jets: round outlets with a flap
    lathe(B,[(3.45,.27),(3.62,.27),(3.62,.22),(3.45,.21)],"paint",26,"z",(sg*.62,.98,0)); lathe(B,[(3.50,.215),(3.49,.002)],"bore",24,"z",(sg*.62,.98,0),(0,0,1)); [box(B,(sg*.62,.98,3.54),(.20,.012,.02),"steel",rot((0,0,1),k*45)) for k in range(4)]; box(B,(sg*.62,1.30,3.66),(.24,.02,.12),"paint",rot((1,0,0),-25),.0)
    box(B,(sg*1.20,1.44,-2.62),(.15,.09,.12),"dark",bev=.03); quad(B,(sg*1.20-.11,1.50,-2.745),(sg*1.20+.11,1.50,-2.745),(sg*1.20+.11,1.39,-2.745),(sg*1.20-.11,1.39,-2.745),"lamp",(0,0,-1)); box(B,(sg*1.28,1.36,3.48),(.14,.05,.02),"redlamp")
    cyl(B,(sg*.60,.86,-3.36),(sg*.60,.86,-3.60),.05,"steel",12); lathe(B,[(sg*.60-.03,.05),(sg*.60-.03,.10),(sg*.60+.03,.10),(sg*.60+.03,.05)],"steel",14,"x",(0,.86,-3.62))
    rails(B,sg*1.28,RD,1.6,3.2,.08,4)
# folded wave board on the bow, driver and two crew hatches, engine deck
box(B,(0,1.462,-2.62),(.90,.018,.42),"paint",rot((1,0,0),-11),.0); [box(B,(x,1.487,-2.62),(.02,.012,.40),"steel",rot((1,0,0),-11)) for x in (-.6,0,.6)]
for x in (-.72,.72): hatch(B,x,RD,-1.52,.22); scope(B,x,RD,-1.82,.10)
hatch(B,0,RD,-1.58,.24); scope(B,0,RD,-1.88,.12); part("hullhatch",(0,RD+.05,-1.32),(1,0,0)); lathe("hullhatch",[(RD+.03,.23),(RD+.075,.22),(RD+.09,.16),(RD+.095,.002)],"paint",26,"y",(0,0,-1.58),(0,1,0)); part(B)
for z in np.arange(2.02,3.2,.10): box(B,(0,RD+.012,z),(.74,.016,.022),"dark",rot((1,0,0),24))
box(B,(0,RD-.008,2.6),(.80,.012,.62),"dark"); box(B,(1.44,1.46,1.9),(.10,.09,.28),"burnt",bev=.02); cyl(B,(0,RD,3.30),(0,RD+.55,3.36),.05,"paint",12)
# =================================================================== turret
TY,TZ=RD,.10; T="turret"; part(T,(0,TY,TZ),(0,1,0)); lathe(T,[(TY-.01,1.06),(TY+.05,1.06)],"dark",38,"y",(0,0,TZ))
Y0,Yb,Y2=TY+.05,TY+.34,TY+.74
foot=[(.34,-1.25),(.98,-.92),(1.20,-.30),(1.22,1.05),(1.0,1.70)]; belt=[(.32,-1.55),(1.08,-1.10),(1.36,-.34),(1.36,1.15),(1.12,1.90)]; roof=[(.34,-1.02),(.84,-.80),(1.06,-.22),(1.06,1.05),(.90,1.74)]
shell(T,[(foot,Y0),(belt,Yb),(roof,Y2)])
for sg in (-1,1):
    q=lambda O,P,ya,yb,i,a=.04,b=.96:[(sg*(O[i][0]+(O[i+1][0]-O[i][0])*a),ya,O[i][1]+(O[i+1][1]-O[i][1])*a),(sg*(O[i][0]+(O[i+1][0]-O[i][0])*b),ya,O[i][1]+(O[i+1][1]-O[i][1])*b),(sg*(P[i][0]+(P[i+1][0]-P[i][0])*b),yb,P[i][1]+(P[i+1][1]-P[i][1])*b),(sg*(P[i][0]+(P[i+1][0]-P[i][0])*a),yb,P[i][1]+(P[i+1][1]-P[i][1])*a)]
    plate(T,q(belt,roof,Yb+.02,Y2-.02,0),(sg*.5,.8,-1),2,1,.055); plate(T,q(belt,roof,Yb+.02,Y2-.02,1),(sg,.8,-.5),2,1,.055); plate(T,q(foot,belt,Y0+.02,Yb-.02,0),(sg*.5,-.8,-1),2,1,.035); plate(T,q(foot,belt,Y0+.02,Yb-.02,1),(sg,-.8,-.5),2,1,.035)
    plate(T,q(belt,roof,Yb+.03,Y2-.03,2,.30,.97),(sg,.6,0),3,1,.04,"paint")
    for k in range(6): a=math.radians(20+k*10); c=(sg*(1.24+.01*k),Yb+.06+.09*(k%2),-.22+k*.085); d=V3((sg*math.sin(a),.5,-math.cos(a)));d/=np.linalg.norm(d); cyl(T,c,tuple(V3(c)+d*.25),.044,"steel",12)
    box(T,(sg*1.22,Yb+.02,1.72),(.10,.16,.26),"paint",bev=.03)
box(T,(0,Yb+.02,1.98),(.86,.24,.16),"paint",bev=.04)                                    # autoloader bustle
plate(T,[(-.72,Y2,1.10),(.72,Y2,1.10),(.68,Y2,1.66),(-.68,Y2,1.66)],(0,1,0),2,1,.03,"paint")
box(T,(-.55,Y2+.18,-.62),(.22,.20,.25),"paint",bev=.04); quad(T,(-.71,Y2+.31,-.873),(-.39,Y2+.31,-.873),(-.39,Y2+.08,-.873),(-.71,Y2+.08,-.873),"lens",(0,0,-1)); box(T,(-.55,Y2+.38,-.80),(.23,.014,.12),"paint")
lathe(T,[(Y2,.31),(Y2+.10,.30),(Y2+.10,.25)],"paint",28,"y",(-.50,0,.32)); lathe(T,[(Y2+.08,.25),(Y2+.12,.22),(Y2+.13,.002)],"paint",26,"y",(-.50,0,.32),(0,1,0))
part("hatch",(.50,Y2+.08,.60),(1,0,0)); lathe("hatch",[(Y2+.06,.27),(Y2+.11,.26),(Y2+.13,.18),(Y2+.135,.002)],"paint",26,"y",(.50,0,.32),(0,1,0)); lathe("hatch",[(Y2+.062,.26),(Y2+.06,.002)],"dark",26,"y",(.50,0,.32),(0,-1,0)); part(T,(0,TY,TZ),(0,1,0)); lathe(T,[(Y2,.31),(Y2+.07,.30),(Y2+.07,.25)],"paint",28,"y",(.50,0,.32))
part("pano",(.40,Y2,-.42),(0,1,0)); lathe("pano",[(Y2,.16),(Y2+.12,.16),(Y2+.15,.13),(Y2+.17,.18),(Y2+.42,.18),(Y2+.47,.13),(Y2+.48,.002)],"paint",26,"y",(.40,0,-.42)); quad("pano",(.29,Y2+.39,-.605),(.51,Y2+.39,-.605),(.51,Y2+.21,-.605),(.29,Y2+.21,-.605),"lens",(0,0,-1)); box("pano",(.40,Y2+.30,-.565),(.13,.11,.04),"dark")
PY=Y2+.36; part("rws",(-.05,PY,.98),(1,0,0)); box("rws",(-.05,PY,.98),(.06,.07,.32),"dark",bev=.015); cyl("rws",(-.05,PY+.01,.68),(-.05,PY+.01,.08),.018,"steel",10); box("rws",(.14,PY-.02,1.0),(.11,.12,.16),"paint",bev=.02); part(T,(0,TY,TZ),(0,1,0)); box(T,(-.05,Y2+.09,.98),(.16,.09,.16),"paint",bev=.03); [box(T,(-.05+s*.12,Y2+.25,.98),(.018,.15,.07),"paint") for s in (-1,1)]
for x,h in ((-.78,1.5),(.78,1.3)): cyl(T,(x,Y2,1.55),(x,Y2+.15,1.55),.033,"dark",10); cyl(T,(x,Y2+.15,1.55),(x,Y2+h,1.55),.010,"dark",6,r2=.004)
# ====================================================================== 2A75M with its slotted brake
GY,GZ=2.02,-1.00; part("gun",(0,GY,GZ),(1,0,0)); box("gun",(0,GY,-1.44),(.27,.25,.34),"paint",bev=.06); lathe("gun",[(-1.76,.22),(-1.98,.18),(-2.02,.12)],"rubber",26,"z",(0,GY,0)); cyl("gun",(.21,GY+.03,-1.74),(.21,GY+.03,-1.92),.022,"dark",10)
part("barrel",(0,GY,GZ),(1,0,0)); MZ=-6.15; pr=[(-1.92,.106),(-2.10,.116)]
for a,b in ((-2.10,-2.92),(-2.96,-3.70)): pr+=[(a,.120),(a-.03,.127),(a-.07,.127),(a-.10,.116),(b+.03,.114),(b,.106)]
pr+=[(-3.74,.106),(-3.80,.150),(-3.86,.156),(-4.38,.156),(-4.46,.146),(-4.52,.100),(-5.62,.092),(-5.64,.124),(-5.70,.130),(-6.10,.130)]
gun(MZ,0,GY,pr,.0625)
for z in (-5.76,-5.86,-5.96,-6.06):
    for sg in (-1,1): box("barrel",(sg*.118,GY,z),(.016,.060,.028),"bore")
road(.30,.155); ends(.25,.26,.11,12,.17); roller(); link(.24,.135,True)
def digital(c,pt,k,X,Y,Z,ax,Ny):
    if k not in("paint","era") or pt in("road","link"): return c
    q=.11; x,y,z=np.floor(X/q),np.floor(Y/q),np.floor(Z/q); h=np.sin(x*12.99+y*78.2+z*37.7)*43758.5; h=h-np.floor(h); a=np.sin(x*.55+y*.4)+np.sin(z*.62+y*.8)+.9*(h-.5)*2
    m=c.mean(-1,keepdims=True)/82.; g=np.array((74,88,58.)); 
    return np.where((a>.95)[...,None],np.array((128,126,92.)),np.where((a<-1.0)[...,None],np.array((42,46,38.)),g))*np.clip(m,.75,1.25)
LT=(214,214,202); MK=[(B,"MONOLITH",2.35,1.1,1.33,.15,1.5,LT)]
def extra(c,pt,k,X,Y,Z,ax,Ny): return digital(c,pt,k,X,Y,Z,ax,Ny)
P0=make_painter((82,82,82),(82,82,82),(82,82,82),1,(9,9),(66,78,52),None,extra)
P1=[(m,label(m[1])) for m in MK]
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    c=P0(g,k,X,Y,Z,ax,Ny,U,V,px)
    if g["part"]=="barrel" and k=="barrel": c=c*0+np.array((62,72,50.))+np.random.default_rng(3).normal(0,1.5,X.shape)[...,None]
    for (pp,tx,zc,wd,yt,ht,mx,col),im in P1:
        if g["part"]==pp and k=="paint": c=stamp(c,(np.where(X>0,-1,1)*(Z-zc)+wd/2)/wd,(yt-Y)/ht,(ax>mx)&(np.abs(Ny)<.4),im,col,.85)
    return c
if __name__=="__main__": M.finish("sprut",painter)
