# -*- coding: utf-8 -*-
"""9P78-1, the launcher of the Iskander, in METRES: 8x8 chassis 13 long and 3.05 wide; two missiles side by side under roof doors, stood up over the stern."""
from riglib import *; import os
B="body"; AX=(-4.60,-2.40,1.50,3.70); R=.66
s=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),"gen_s400_mesh.py"),encoding="utf-8").read(); s=s[s.index('B="body"'):s.index("# ----",s.index("inside\"); box(i"))]
exec(s.replace("AX=(-4.60,-2.65,2.30,4.25)","AX=(-4.60,-2.40,1.50,3.70)").replace("(0,.78,4.1)","(0,.78,3.6)"),globals())
XW,XT,YB,YS,YR=1.50,1.40,1.42,2.62,3.06; Z0,Z1=-3.86,6.36; ZA,ZE=-2.95,6.30; XD=1.10
# ------------------------------------------------------------------ the box: skin, shoulders, a bay with a floor
ar=lambda z,c:math.sqrt(max(0,.90**2-(z-c)**2))
def low(z): return max([YB*0+1.10]+[R+ar(z,c) for c in AX[1:] if abs(z-c)<.90])
for sg in (-1,1):
    o=(sg,0,0); Z=sorted(set(list(np.linspace(Z0,Z1,60))+[Z0,Z1])); grid(B,[[(sg*XW,min(low(z),1.62),z) for z in Z],[(sg*XW,1.62,z) for z in Z]],out=o,kind="paint")
    quad(B,(sg*XW,1.62,Z0),(sg*XW,1.62,Z1),(sg*XW,YS,Z1),(sg*XW,YS,Z0),"paint",o); quad(B,(sg*XW,YS,Z0),(sg*XW,YS,Z1),(sg*XT,YR,Z1),(sg*XT,YR,Z0),"paint",(sg,.2,0)); quad(B,(sg*XT,YR,Z0),(sg*XT,YR,Z1),(sg*XD,YR,Z1),(sg*XD,YR,Z0),"paint",(0,1,0))
    for z in AX[1:]:                                       # arches
        A=np.linspace(-math.pi*.36,math.pi*.36,11); grid(B,[[(sg*x,R+math.cos(a)*.90,z+math.sin(a)*.90) for a in A] for x in (.84,XW)],kind="dark",out=(0,-1,0)); grid(B,[[(sg*(XW+.015),R+math.cos(a)*r,z+math.sin(a)*r) for a in A] for r in (.90,.98)],kind="paint",out=o)
    quad(B,(sg*XD,1.40,ZA),(sg*XD,1.40,ZE),(sg*XD,YR,ZE),(sg*XD,YR,ZA),"dark",(-sg,0,0)); quad(B,(sg*XW,1.10,Z0),(sg*XW,1.10,Z1),(sg*.80,1.12,Z1),(sg*.80,1.12,Z0),"dark",(0,-1,0))
    # hatches, handles, louvres, tank, tool bins
    for a,b in ((-3.7,-3.0),(-.95,.35)): box(B,(sg*(XW+.006),2.12,(a+b)/2),(.012,.42,(b-a)/2),"paint"); box(B,(sg*(XW+.028),2.12,b-.10),(.015,.05,.03),"steel")
    for a,b in ((-1.35,-.35),(-.28,.50)): box(B,(sg*(XW+.006),1.36,(a+b)/2),(.012,.20,(b-a)/2-.03),"paint"); box(B,(sg*(XW+.028),1.46,(a+b)/2),(.012,.025,.07),"steel")
    [box(B,(sg*(XW+.02),1.80+k*.06,-1.9),(.013,.014,.62),"dark",rot((0,0,1),sg*20)) for k in range(12)]
    [box(B,(sg*(XW+.012),2.10,z),(.016,.50,.03),"paint",bev=.005) for z in (.9,2.1,3.3,4.5,5.7)]; box(B,(sg*(XW+.012),2.64,1.25),(.016,.03,5.05),"paint",bev=.005)
    [cyl(B,(sg*(XT-.10),YR+.10,z-.3),(sg*(XT-.10),YR+.10,z+.3),.014,"steel",6) for z in (-3.4,)]
    for z in (-3.40,5.05): lathe(B,[(.72,.13),(.72,.16),(1.40,.16),(1.40,.13)],"paint",16,"y",(sg*1.12,0,z))
    box(B,(sg*1.22,1.20,Z1+.03),(.20,.10,.03),"dark"); box(B,(sg*1.28,1.20,Z1+.07),(.10,.06,.008),"redlamp"); box(B,(sg*1.08,1.20,Z1+.07),(.05,.055,.008),"amber")
    quad(B,(sg*.86,1.10,4.72),(sg*1.48,1.10,4.72),(sg*1.48,.50,4.74),(sg*.86,.50,4.74),"rubber",(0,0,1)); quad(B,(sg*.86,1.10,4.71),(sg*1.48,1.10,4.71),(sg*1.48,.50,4.73),(sg*.86,.50,4.73),"rubber",(0,0,-1))
    # roof doors, each with its half of the stern
    d="r" if sg>0 else "l"; n=part("roof_"+d,(sg*XD,YR,0),(0,0,1)); e=.014
    quad(n,(sg*(XD+.02),YR+e,ZA-.02),(sg*(XD+.02),YR+e,ZE+.06),(sg*.006,YR+e+.03,ZE+.06),(sg*.006,YR+e+.03,ZA-.02),"paint",(0,1,0)); quad(n,(sg*XD,YR-.05,ZA),(sg*XD,YR-.05,ZE),(sg*.006,YR-.03,ZE),(sg*.006,YR-.03,ZA),"dark",(0,-1,0))
    quad(n,(sg*(XD+.02),YR+e,ZE+.06),(sg*.006,YR+e+.03,ZE+.06),(sg*.006,2.02,ZE+.06),(sg*(XD+.02),2.02,ZE+.06),"paint",(0,0,1)); quad(n,(sg*(XD+.02),YR+e,ZE+.02),(sg*.006,YR+e+.03,ZE+.02),(sg*.006,2.02,ZE+.02),(sg*(XD+.02),2.02,ZE+.02),"dark",(0,0,-1))
    [box(n,(sg*.55,YR+.035,z),(.52,.014,.035),"paint",bev=.006) for z in np.arange(-2.4,6.0,1.05)]; [cyl(n,(sg*(XD+.01),YR+.03,z-.12),(sg*(XD+.01),YR+.03,z+.12),.028,"steel",8) for z in (-2.2,.2,2.6,5.0)]
quad(B,(-XD,1.40,ZA),(XD,1.40,ZA),(XD,1.40,ZE),(-XD,1.40,ZE),"dark",(0,1,0)); quad(B,(-XD,1.40,ZA),(XD,1.40,ZA),(XD,YR,ZA),(-XD,YR,ZA),"dark",(0,0,1))
quad(B,(-XT,YR,Z0),(XT,YR,Z0),(XT,YR,ZA),(-XT,YR,ZA),"paint",(0,1,0)); quad(B,(-XW,1.10,Z0),(XW,1.10,Z0),(XW,YS,Z0),(-XW,YS,Z0),"paint",(0,0,-1)); quad(B,(-XW,YS,Z0),(XW,YS,Z0),(XT,YR,Z0),(-XT,YR,Z0),"paint",(0,0,-1))
quad(B,(-XW,1.10,Z1),(XW,1.10,Z1),(XW,2.02,Z1),(-XW,2.02,Z1),"paint",(0,0,1)); [quad(B,(sg*XD,2.02,Z1),(sg*XW,2.02,Z1),(sg*XW,YS,Z1),(sg*XD,YS,Z1),"paint",(0,0,1)) or quad(B,(sg*XD,YS,Z1),(sg*XW,YS,Z1),(sg*XT,YR,Z1),(sg*XD,YR,Z1),"paint",(0,0,1)) for sg in (-1,1)]
quad(B,(-XD,2.02,ZE),(XD,2.02,ZE),(XD,2.02,Z1),(-XD,2.02,Z1),"paint",(0,1,0)); quad(B,(-XD,1.40,ZE),(XD,1.40,ZE),(XD,2.02,ZE),(-XD,2.02,ZE),"dark",(0,0,-1))
box(B,(0,1.55,Z1+.02),(.55,.26,.015),"paint"); [box(B,(x,1.55,Z1+.045),(.02,.06,.015),"steel") for x in (-.45,.45)]
cyl(B,(1.18,YR-.02,-3.45),(1.18,YR+.26,-3.45),.09,"burnt",14); lathe(B,[(YR,.30),(YR+.10,.29),(YR+.17,.18),(YR+.175,.002)],"white",22,"y",(-.75,0,-3.42)); [box(B,(.35,YR+.05,z),(.28,.05,.10),"dark",bev=.02) for z in (-3.6,-3.25)]
cyl(B,(-1.25,3.08,-4.2),(-1.25,3.24,-4.2),.035,"dark",8); cyl(B,(-1.25,3.24,-4.2),(-1.2,5.0,-4.0),.012,"dark",6,r2=.004)
box(B,(0,1.24,1.25),(.82,.15,5.05),"dark"); p=part("jack"); lathe(p,[(.44,.105),(1.5,.105)],"chrome",16,"y"); lathe(p,[(.36,.002),(.36,.30),(.42,.30),(.46,.14)],"steel",20,"y",(0,0,0)); lathe(p,[(.36,.30),(.36,.002)],"dark",20,"y",(0,0,0),(0,-1,0))
for nme,r,k in (("ram0",.12,"paint"),("ram1",.092,"chrome"),("ram2",.068,"chrome")): part(nme); cyl(nme,(0,0,0),(0,0,1.9),r,k,18); lathe(nme,[(1.8,r+.02),(1.9,r+.02)],"steel",18,"z")
# ------------------------------------------------------------------ two arms with a missile on each
H=(0,1.90,5.75); C=part("cage",H,(1,0,0)); MX,MY,MZ,L,Q=.53,2.30,-2.10,7.28,.46
for sg in (-1,1):
    x=sg*MX; box(C,(x,1.70,1.9),(.13,.10,3.75),"paint",bev=.02); prism(C,[(5.35,1.60),(5.35,2.02),(5.92,2.02),(5.92,1.60)],x-.24,x+.24,"paint"); cyl(C,(x-.40,1.90,5.75),(x+.40,1.90,5.75),.09,"steel",16)
    for z in (-1.2,1.6,4.2):
        A=np.linspace(math.pi*1.08,math.pi*1.92,11)
        for r,oo in ((Q+.015,1),(Q+.055,-1)): grid(C,[[(x+math.cos(a)*r,MY+math.sin(a)*r,zz) for a in A] for zz in (z-.09,z+.09)],kind="paint",out=(0,oo,0))
        for zz,oz in ((z-.09,-1),(z+.09,1)): grid(C,[[(x+math.cos(a)*r,MY+math.sin(a)*r,zz) for a in A] for r in (Q+.015,Q+.055)],kind="paint",out=(0,0,oz))
    box(C,(x,1.98,5.30),(.30,.05,.05),"steel",bev=.01)
    [cyl(C,(x+k*.34,1.72,-1.5),(x+k*.34,1.72,5.2),.018,"dark",6) for k in (-1,1)]
# the missile itself, nose tip at the origin, tail towards +Z; the renderer puts one on every arm that is loaded
c="cap"; part(c); lathe(c,[(0,.004),(.10,.045),(.55,.135),(1.2,.245),(1.9,.345),(2.55,.425),(3.05,.455),(3.2,Q),(3.22,Q+.006),(3.30,Q+.006),(3.32,Q),(5.05,Q),(5.07,Q+.006),(5.15,Q+.006),(5.17,Q),(6.85,Q),(7.05,.43),(L-.06,.41),(L-.05,.36)],"tube",40,"z")
lathe(c,[(L-.05,.41),(L-.05,.24)],"dark",30,"z",(0,0,0),(0,0,1)); lathe(c,[(L-.22,.12),(L-.02,.22),(L,.24),(L-.02,.20),(L-.22,.10),(L-.22,.002)],"burnt",26,"z",(0,0,0),"radial")
for k in range(4):
    t=math.radians(45+90*k); u=V3((math.cos(t),math.sin(t),0)); w=V3((-math.sin(t),math.cos(t),0)); a=[u*.42+V3((0,0,6.35)),u*.42+V3((0,0,7.16)),u*.74+V3((0,0,7.20)),u*.74+V3((0,0,6.88))]
    for s_ in (-1,1): quad(c,*[tuple(q+w*.02*s_) for q in a],"dark",tuple(w*s_))
    box(c,tuple(u*(Q+.02)+V3((0,0,4.2))),(.05,.03,1.6),"dark",rot((0,0,1),math.degrees(t)-90),bev=.01)
tyre_wheel(R,.24,.55,22,12)
LT=(212,210,196)
MK=[("body","ИСКАНДЕР",-3.36,.62,2.50,.10,1.4,LT),("body","MONOLITH",4.95,1.05,2.44,.20,1.4,LT),("body","723",2.7,.62,2.44,.28,1.4,LT),("door","152",-5.10,.56,2.08,.25,1.3,LT)]
def extra(c,pt,k,X,Y,Z,ax,Ny):
    if pt=="cap" and k=="tube":
        g=np.array((84,94,72.))*np.ones_like(c); c=np.where((Z<.62)[...,None],np.array((50,52,50.)),np.where((Z<3.2)[...,None],np.array((74,84,62.)),g)); return np.where((np.abs(Z-3.26)<.05)[...,None]|(np.abs(Z-5.11)<.04)[...,None],np.array((168,44,34.)),c)
    return c
if __name__=="__main__": M.TEX=2560; M.finish("iskander",make_painter((74,86,58),(128,120,84),(44,48,40),.9,(.42,.68),(70,82,56),MK,extra),150)
