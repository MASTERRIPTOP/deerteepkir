# -*- coding: utf-8 -*-
"""MONOLITH "Prigovor", a tank destroyer of our own, in METRES: hull 7.6 long, 3.75 wide, a rail gun reaching 11 over all lies open on the
roof. y above ground, z = 0 hull centre, front -Z. `python3 gen_prigovor_mesh.py nemesis` makes the designator of the Ark instead."""
import sys
from tracklib import *
FLAT.update(flash=(236,222,255),barrel=(58,60,66),coil=(96,58,44),rail=(150,152,158),volt=(150,96,255),eye=(255,64,52),cell=(150,96,255),ins=(34,34,38),case=(52,55,60),key=(140,144,146))
if len(sys.argv)>1:
    B="body"; part(B)
    box(B,(0,0,0),(.075,.055,.15),"case",bev=.014); box(B,(0,.066,.02),(.05,.012,.10),"dark",bev=.004); cyl(B,(-.030,.0,-.15),(-.030,0,-.185),.034,"dark",22); cyl(B,(-.030,0,-.183),(-.030,0,-.188),.029,"lens",22); cyl(B,(.040,.012,-.15),(.040,.012,-.18),.018,"dark",16); cyl(B,(.040,.012,-.178),(.040,.012,-.183),.014,"eye",16)
    for s in (-1,1): cyl(B,(s*.078,-.01,.02),(s*.098,-.01,.02),.028,"dark",18); box(B,(s*.062,-.09,.05),(.013,.05,.045),"ins",rot((0,0,1),s*8),.006)
    cyl(B,(-.030,0,.15),(-.030,0,.185),.026,"ins",18); cyl(B,(.030,0,.15),(.030,0,.185),.026,"ins",18); box(B,(0,.084,.055),(.018,.006,.018),"red",bev=.003); [box(B,(-.03+.03*k,.081,-.04),(.009,.004,.009),"key",bev=.002) for k in range(3)]
    lathe(B,[(.08,.002),(.085,.03),(.10,.075),(.118,.098),(.121,.096),(.104,.072),(.09,.03),(.087,.002)],"radar",24,"y",(.0,0,-.09)); cyl(B,(0,.06,-.09),(0,.09,-.09),.012,"steel",10); cyl(B,(0,.09,-.09),(0,.15,-.09),.004,"steel",8); M.blob(B,(0,.152,-.09),(.010,.010,.010),"eye",10,7)
    M.TEX=512; M.DEN=700; M.finish("nemesis",make_painter((52,55,60),(46,48,53),(38,40,44),3.,(.6,1.2),(60,62,66),[]),255); sys.exit()
B="hull"; part(B); XI,XO=.98,1.87
# ------------------------------------------------------------------------------- tub between the tracks
sweep(B,[(-3.78,1.02),(-3.30,1.30),(3.55,1.30),(3.70,1.0),(3.45,.46,"dark"),(-3.05,.46)],-XI,XI)
for sg in (-1,1): grid(B,[[(sg*XI,y,z) for z,y in ((-3.74,1.06),(-2.9,1.3),(1.2,1.3),(3.55,1.3))],[(sg*XI,y,z) for z,y in ((-3.05,.46),(-2.0,.46),(1.2,.46),(3.45,.46))]],out=(sg,0,0),kind="dark")
# ------------------------------------------------------------------------------- the wedge: three rings of facets
Y0,Y1,Y2=1.24,1.50,2.06
low=[(1.02,-3.92),(XO-.02,-3.42),(XO,3.40),(1.62,3.74)]; mid=[(.86,-3.62),(XO+.02,-3.02),(XO+.02,3.44),(1.60,3.82)]; top=[(.62,-.55),(1.06,-.20),(1.22,2.75),(1.02,3.20)]
shell(B,((low,Y0),(mid,Y1),(top,Y2)))
q=[(-.84,Y1+.02,-3.55),(.84,Y1+.02,-3.55),(.62,Y2-.02,-.62),(-.62,Y2-.02,-.62)]; plate(B,q,(0,1,-.2),4,6,.055,gap=.016,bev=.018)
for sg in (-1,1):
    a,b,c,d=(sg*.90,Y1+.02,-3.56),(sg*(XO-.05),Y1+.02,-2.98),(sg*1.04,Y2-.03,-.28),(sg*.66,Y2-.02,-.58); plate(B,[a,b,c,d],(sg*.4,1,-.4),2,4,.05,gap=.016,bev=.018)
    plate(B,[(sg*(XO+.01),Y1+.05,-2.7),(sg*(XO+.01),Y1+.05,1.0),(sg*1.19,Y2-.04,1.0),(sg*1.10,Y2-.04,-.05)],(sg,.9,0),6,2,.045,gap=.014)
    for k in range(6):                                                   # heavy skirts, saw-toothed at the lower edge
        z=-3.05+k*1.06; box(B,(sg*(XO+.03),1.07,z+.50),(.035,.30,.50),"paint",bev=.012); quad(B,(sg*(XO+.066),.77,z+.04),(sg*(XO+.066),.77,z+.96),(sg*(XO+.066),.60,z+.72),(sg*(XO+.066),.60,z+.28),"dark",(sg,0,0)); quad(B,(sg*(XO+.0),.77,z+.04),(sg*(XO+.0),.77,z+.96),(sg*(XO+.0),.60,z+.72),(sg*(XO+.0),.60,z+.28),"dark",(-sg,0,0)); [box(B,(sg*(XO+.07),1.30,z+o),(.012,.03,.03),"steel") for o in (.14,.86)]
    box(B,(sg*1.45,Y0+.02,-3.60),(.24,.07,.03),"dark",rot((0,1,0),-sg*27),.01); box(B,(sg*1.40,Y0+.03,-3.66),(.17,.022,.02),"lamp",rot((0,1,0),-sg*27))
    cyl(B,(sg*.62,.78,-3.42),(sg*.62,.78,-3.66),.06,"steel",12); cyl(B,(sg*.62,.80,3.5),(sg*.62,.80,3.80),.06,"steel",12)
    box(B,(sg*1.28,1.36,3.84),(.20,.07,.03),"dark",bev=.01); box(B,(sg*1.28,1.36,3.865),(.15,.035,.012),"redlamp")
    box(B,(sg*.86,1.72,3.52),(.22,.16,.10),"burnt",rot((1,0,0),-25),.03); [box(B,(sg*.86,1.62+.07*k,3.60-.03*k),(.19,.012,.05),"dark",rot((1,0,0),-10)) for k in range(4)]
for z in np.arange(1.55,2.62,.105): box(B,(0,Y2+.006,z),(.40,.018,.028),"dark",rot((1,0,0),24))
scope(B,-.40,Y2,-.34,.12); scope(B,.40,Y2,-.34,.12); cyl(B,(1.0,Y2,2.95),(1.0,Y2+1.5,3.05),.010,"dark",6,r2=.004); lathe(B,[(Y2,.05),(Y2+.10,.045)],"dark",12,"y",(1.0,0,2.95))
part("hullhatch",(-.80,Y2+.02,1.10),(1,0,0)); lathe("hullhatch",[(Y2,.26),(Y2+.045,.255),(Y2+.065,.20),(Y2+.07,.002)],"paint",28,"y",(-.80,0,.84),(0,1,0)); lathe("hullhatch",[(Y2+.002,.25),(Y2,.002)],"dark",28,"y",(-.80,0,.84),(0,-1,0)); box("hullhatch",(-.80,Y2+.085,.72),(.07,.014,.02),"steel")
# capacitors along the flanks: they glow by what is left for the cloak
part("cells")
for sg in (-1,1): quad("cells",(sg*1.32,2.012,1.18),(sg*1.32,2.012,2.62),(sg*1.42,1.925,2.62),(sg*1.42,1.925,1.18),"cell",(sg,1,0)); box("cells",(sg*.50,Y0+.10,-3.86),(.26,.010,.010),"cell"); box("cells",(sg*1.28,1.47,3.845),(.20,.010,.012),"cell")
part(B)
# ------------------------------------------------------------------------------- six missiles in two armoured boxes
for sg in (-1,1):
    R=rot((1,0,0),24); c=V3((sg*.92,2.16,2.30)); f=lambda x,y,z:tuple(c+R@V3((x,y,z)))
    box(B,f(0,.06,0),(.28,.13,.62),"paint",R,.025)
    for k in range(3): x=(-1+k)*.175; cyl(B,f(x,.07,-.60),f(x,.07,-.645),.075,"dark",16); cyl(B,f(x,.07,-.64),f(x,.07,-.652),.055,"red",14)
# =============================================================================== rail gun
GY,GZ=2.34,.20; part("turret",(0,GY,GZ),(0,1,0)); lathe("turret",[(Y2-.02,.62),(Y2+.05,.62),(Y2+.07,.56)],"dark",40,"y",(0,0,GZ)); grid("turret",[[(math.cos(t)*r,Y2+.07,GZ+math.sin(t)*r) for t in np.linspace(0,2*math.pi,33)[:-1]] for r in (.56,.002)],True,"paint",(0,1,0))
for sg in (-1,1): box("turret",(sg*.42,GY-.06,GZ),(.07,.24,.34),"paint",bev=.05); cyl("turret",(sg*.49,GY,GZ),(sg*.53,GY,GZ),.13,"steel",20)
part("gun",(0,GY,GZ),(1,0,0))
prism("gun",[(-.95,GY-.16),(-.95,GY+.14),(-.60,GY+.25),(1.15,GY+.27),(1.55,GY+.17),(1.55,GY-.14),(.70,GY-.21),(-.6,GY-.21)],-.33,.33,"paint")
for sg in (-1,1):
    for k in range(5): box("gun",(sg*.345,GY+.03,-.36+k*.36),(.022,.15,.13),"dark",bev=.01); box("gun",(sg*.37,GY+.03,-.36+k*.36),(.010,.10,.035),"coil")
    cyl("gun",(sg*.20,GY-.02,1.55),(sg*.20,GY-.02,1.68),.09,"steel",18); cyl("gun",(sg*.20,GY-.02,1.67),(sg*.20,GY-.02,1.685),.06,"red",14)
box("gun",(.40,GY+.02,-.86),(.06,.07,.26),"dark",bev=.015); cyl("gun",(.40,GY+.02,-1.1),(.40,GY+.02,-1.55),.022,"steel",10); lathe("gun",[(-1.56,.022),(-1.56,.012)],"bore",10,"z",(.40,GY+.02,0),(0,0,-1))
box("gun",(-.46,GY+.24,-.10),(.13,.13,.17),"paint",bev=.03); quad("gun",(-.55,GY+.33,-.276),(-.37,GY+.33,-.276),(-.37,GY+.17,-.276),(-.55,GY+.17,-.276),"lens",(0,0,-1)); box("gun",(-.46,GY+.385,-.08),(.02,.014,.02),"eye")
part("barrel",(0,GY,GZ),(1,0,0)); Z1=-7.30
for s in (-1,1):                                                         # two rails with the slot between them, held by clamps
    prism("barrel",[(-.92,GY+s*.055),(-.92,GY+s*.17),(-6.95,GY+s*.135),(Z1,GY+s*.085),(Z1,GY+s*.045)],-.085,.085,"rail"); box("barrel",(0,GY+s*.165,-2.6),(.045,.018,1.65),"ins",rot((1,0,0),0))
    for sg in (-1,1): box("barrel",(sg*.092,GY+s*.10,-3.95),(.010,.028,3.0),"ins")
for k in range(9):
    z=-1.32-k*.66; g=.215-.0075*k
    for s in (-1,1): box("barrel",(0,GY+s*g,z),(.17-.004*k,.030,.095),"paint",bev=.012); box("barrel",(s*(.155-.004*k),GY,z),(.028,g,.095),"paint",bev=.0); box("barrel",(s*(.188-.004*k),GY,z),(.008,.07,.05),"coil")
for s in (-1,1): box("barrel",(s*.125,GY,-7.02),(.022,.15,.13),"dark",bev=.0); box("barrel",(0,GY+s*.155,-7.02),(.13,.02,.13),"dark",bev=.01)
part("charge",(0,GY,GZ),(1,0,0))                                         # what lights up between the rails
for k in range(8):
    z=-1.65-k*.66
    for s in (-1,1): quad("charge",(s*.045,GY-.05,z-.22),(s*.045,GY-.05,z+.22),(s*.045,GY+.05,z+.22),(s*.045,GY+.05,z-.22),"volt",(s,0,0))
for sg in (-1,1): quad("charge",(sg*.334,GY+.215,-.5),(sg*.334,GY+.215,1.1),(sg*.334,GY+.190,1.1),(sg*.334,GY+.190,-.5),"volt",(sg,0,0))
part("bolt",(0,GY,Z1),(0,0,1)); cyl("bolt",(0,GY,Z1),(0,GY,Z1-1),.10,"flash",12,cap=False)          # one metre of the slug's track, stretched by the renderer
road(.40,.25,style="holes"); ends(.31,.31,.13,14,.22); roller(); link(.29,.148)
LT=(206,208,214)
def extra(c,pt,k,X,Y,Z,ax,Ny):
    if k in("paint","era") and pt==B: c=np.where(((np.abs(Z-3.02)<.05)&(ax>1.86)&(Y>1.0))[...,None],np.array((116,70,206.)),c)
    return c
MK=[(B,"ПРИГОВОР",.60,1.75,1.27,.25,1.88,LT),(B,"MONOLITH",2.55,.85,1.17,.11,1.88,(150,152,160))]
if __name__=="__main__": M.DEN=52; M.finish("prigovor",make_painter((60,63,69),(47,50,56),(74,77,84),1.2,(.45,.95),(66,68,74),MK,extra,dust=(92,90,88)))
