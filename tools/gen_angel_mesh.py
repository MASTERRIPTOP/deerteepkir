# -*- coding: utf-8 -*-
"""MONOLITH "Angel-M" from the arsenal: a workshop that drives to the front. Crane, two jointed arms with welding heads, two repair drones on the roof."""
from riglib import *
from rigcab import donor; donor(globals())
part("headlight"); part("taillight")
R=.66; W=1.40; z0,z1=-3.72,2.05; Y0,Y1=1.24,3.05
prism(B,[(z0,Y0),(z0,Y1-.12),(z0+.12,Y1),(z1-.12,Y1),(z1,Y1-.12),(z1,Y0)],-W,W,"paint"); box(B,(0,1.30,1.2),(1.30,.06,4.9),"dark"); box(B,(0,1.42,4.15),(1.40,.07,2.05),"paint",bev=.02); quad(B,(-1.32,1.495,2.12),(1.32,1.495,2.12),(1.32,1.495,6.12),(-1.32,1.495,6.12),"deckk",(0,1,0))
for sg in (-1,1):
    X=sg*(W+.006); quad(B,(X,1.56,-2.95),(X,1.56,-.35),(X,2.72,-.35),(X,2.72,-2.95),"bore",(sg,0,0)); [box(B,(X+sg*.02,1.66+i*.30,-1.65),(.025,.012,1.26),"steel") for i in range(4)]
    for i,z in enumerate(np.linspace(-2.8,-.5,11)): kk=("red","steel","amber","chrome")[i%4]; cyl(B,(X+sg*.035,1.70+(i%2)*.30,z),(X+sg*.035,1.88+(i%2)*.30,z),.030,kk,8); box(B,(X+sg*.03,2.34,z),(.022,.07,.055),("steel","red","white")[i%3],bev=.01)
    f=[(X,2.76,-2.95),(X,2.76,-.35),(X+sg*.98,3.02,-.35),(X+sg*.98,3.02,-2.95)]; quad(B,*f,"paint",(0,1,0)); quad(B,*[(a,b-.02,c) for a,b,c in f],"white",(0,-1,0)); [cyl(B,(X,2.25,z),(X+sg*.72,2.93,z),.016,"steel",6) for z in (-2.88,-.42)]; box("headlight",(X+sg*.55,2.88,-1.65),(.05,.02,.95),"lampw")
    box(B,(X,1.72,.95),(.010,.34,.62),"paint"); [box(B,(X+sg*.012,1.46+j*.09,.95),(.010,.016,.55),"dark") for j in range(6)]; prism(B,[(-1.72,1.10),(-1.72,.72),(1.10,.72),(1.10,1.10)][::-1],sg*.78,sg*1.36,"paint")
    box("taillight",(sg*1.20,1.18,6.20),(.12,.06,.02),"redlamp"); box(B,(sg*1.20,1.18,6.17),(.20,.10,.03),"dark"); [lathe(B,[(.72,.13),(.72,.16),(1.42,.16),(1.42,.13)],"paint",16,"y",(sg*1.12,0,z)) for z in (5.6,)]; box("headlight",(sg*.72,Y1+.06,-3.45),(.14,.05,.10),"bluelamp",bev=.02)
[box(B,(0,1.06,6.16),(1.42,.10,.05),"dark",bev=.02)]
# crane: slewing column at the end of the van, boom folded over the roof with its hook
c=(0,2.75); lathe(B,[(1.48,.40),(1.62,.38),(1.66,.26),(2.55,.24),(2.56,.002)],"amber",24,"y",(c[0],0,c[1])); part("crane",(0,2.5,2.75),(0,1,0)); box("crane",(0,2.78,2.75),(.26,.28,.32),"amber",bev=.05); part("boom",(0,2.98,2.75),(1,0,0)); box("boom",(0,3.10,1.15),(.13,.15,1.85),"amber",bev=.03); box("boom",(0,3.10,-.95),(.09,.10,.75),"steel",bev=.02); cyl("boom",(0,2.72,2.30),(0,2.98,1.20),.06,"chrome",12); box("boom",(0,3.08,-1.72),(.10,.13,.08),"dark",bev=.02); cyl("boom",(0,3.0,-1.72),(0,2.62 if False else 2.92,-1.72),.012,"dark",5); [box("boom",(s*.135,3.10,z),(.004,.10,.16),"dark",rot((1,0,0),35)) for s in (-1,1) for z in np.arange(-.4,2.4,.5)]
# two arms on the deck
for sg,d in ((-1,"l"),(1,"r")):
    x,z=sg*.95,4.55; lathe(B,[(1.49,.30),(1.60,.28),(1.64,.22)],"dark",22,"y",(x,0,z)); a=part("arma_"+d,(x,1.66,z),(0,1,0)); lathe(a,[(1.62,.22),(1.80,.20),(1.92,.16),(1.93,.002)],"white",22,"y",(x,0,z)); lathe(a,[(x-.16,.002),(x-.16,.15),(x+.16,.15),(x+.16,.002)],"dark",20,"x",(0,1.92,z))
    b=part("armb_"+d,(x,1.92,z),(1,0,0)); box(b,(x,2.42,z),(.085,.50,.10),"white",bev=.03); lathe(b,[(x-.13,.002),(x-.13,.125),(x+.13,.125),(x+.13,.002)],"dark",20,"x",(0,2.92,z)); cyl(b,(x+sg*.10,2.05,z+.10),(x+sg*.10,2.80,z+.10),.028,"chrome",10)
    e=part("armc_"+d,(x,2.92,z),(1,0,0)); box(e,(x,2.92,z+.50),(.07,.08,.46),"white",bev=.03); lathe(e,[(z+.92,.09),(z+1.05,.09),(z+1.12,.05),(z+1.30,.03),(z+1.31,.002)],"steel",16,"z",(x,2.92,0)); box(e,(x,3.02,z+.85),(.05,.05,.10),"dark",bev=.02); part("spark_"+d,(x,2.92,z+1.33)); M.blob("spark_"+d,(x,2.92,z+1.33),(.05,.05,.05),"bluelamp",10,6)
# landing pad and drones
for i,z in enumerate((-2.55,-.75)):
    lathe(B,[(Y1+.002,.52),(Y1+.02,.50),(Y1+.021,.002)],"deckk",26,"y",(0,0,z)); n=part("drone_%d"%i,(0,Y1+.12,z),(0,1,0)); box(n,(0,Y1+.14,z),(.17,.055,.22),"white",bev=.04); box(n,(0,Y1+.08,z-.18),(.06,.04,.05),"dark",bev=.015)
    for a in (45,135,225,315): q=V3((math.cos(math.radians(a)),0,math.sin(math.radians(a)))); p=V3((0,Y1+.17,z)); cyl(n,tuple(p+q*.14),tuple(p+q*.44),.020,"dark",8); lathe(n,[(Y1+.14,.05),(Y1+.21,.05),(Y1+.215,.002)],"steel",12,"y",tuple((p+q*.44)*V3((1,0,1)))); lathe(n,[(Y1+.225,.20),(Y1+.228,.002)],"rotor",18,"y",tuple((p+q*.44)*V3((1,0,1))),(0,1,0))
    [box(n,(s*.12,Y1+.04,z),(.012,.04,.16),"dark") for s in (-1,1)]
box(B,(0,Y1+.10,-3.30),(.60,.08,.14),"dark",bev=.03); cyl(B,(1.2,3.05,1.6),(1.2,4.9,1.8),.012,"dark",6,r2=.004)
tyre_wheel(R,.24,.55,22,12)
SH=.175; ren={"door_l":"door_fl","door_r":"door_fr"}
for g in M.GRIDS: g["G"][...,2]+=SH; g["part"]=ren.get(g["part"],g["part"]); g["part"]="body" if g["part"] in("inside","driver") else g["part"]
for a,b in ren.items(): M.PARTS[b]=M.PARTS.pop(a)
[M.PARTS.pop(q,None) for q in ("inside","driver")]
for v in M.PARTS.values(): v["pivot"][2]=round(v["pivot"][2]+SH,4)
M.GRIDS[:]=[g for g in M.GRIDS if g["kind"] not in("suit","helmet","visor")]
FLAT.update(lampw=(250,246,226),bluelamp=(70,150,255),deckk=(66,70,72),rotor=(150,156,160),white=(226,228,226),amber=(222,150,30),chrome=(176,180,182))
RED=(206,34,38); H0=label("М")
def extra(c,pt,k,X,Y,Z,ax,Ny):
    if k!="paint" or pt not in("body","door_fl","door_fr"): return c
    b=(np.abs(Y-1.42)<.055)&(np.abs(Ny)<.5); c=np.where(b[...,None],np.array(RED,float),c)
    u,v=(Z-SH-1.50)*np.where(X<0,1,-1),Y-2.32; q=(ax>1.35)&(np.abs(u)<.42)&(np.abs(v)<.42); r=np.maximum(np.abs(v)*1.0,np.abs(u)*.866+np.abs(v)*.5); c=np.where((q&(r<.36)&(r>.28))[...,None],np.array(RED,float),c); p=(np.abs(u)<.07)&(np.abs(v)<.20)|(np.abs(v)<.07)&(np.abs(u)<.20); c=np.where((q&p)[...,None],np.array(RED,float),c); return c
if __name__=="__main__": M.TEX=2560; M.finish("angel",make_painter((220,222,220),(206,209,208),(196,200,200),.8,(.7,1.2),(120,124,126),[("body","АНГЕЛ-М",-1.40,2.2,2.98 if False else 1.36,.0001,9,RED),("body","МОНОЛИТ",4.0+SH,1.6,1.47,.0001,9,(40,44,48)),("door_f","АНГЕЛ-М",-5.10+SH,.92,1.96,.20,1.3,RED)],extra,dust=(150,146,138)),150)
