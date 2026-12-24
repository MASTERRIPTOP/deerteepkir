# -*- coding: utf-8 -*-
"""Mi-26T "Korova" in metres, full size: fuselage 33.7, rotor 32 with eight blades, height 8.1. The biggest helicopter there is; clamshell doors, a ramp and a hook for whatever does not fit inside."""
from helipaint import *
setup(10.6); M.TEX=3072; R=16.0; MY=7.62
B=Body([(0,.42),(.35,.92),(.9,1.36),(1.8,1.74),(3.2,1.95),(5,2.0),(14.5,2.0),(16.5,1.84),(18.5,1.48),(20.5,1.06),(23,.80),(27,.62),(31,.50),(33.4,.40)],
       [(0,2.45),(.35,3.05),(.9,3.62),(1.8,4.22),(3.0,4.78),(4.6,5.10),(6,5.18),(15,5.18),(18,5.10),(21,4.98),(25,4.90),(30,4.90),(33.4,4.95)],
       [(0,1.92),(.35,1.38),(.9,1.00),(1.8,.72),(3.2,.60),(5,.58),(13.8,.58),(15.5,.86),(17.5,1.66),(19.5,2.60),(21.5,3.18),(25,3.46),(30,3.72),(33.4,3.95)],mid=lambda s:float(np.interp(s,(0,3,16,21),(.45,.46,.46,.5))),eu=lambda s:float(np.interp(s,(0,3,16,22),(2.2,2.7,2.7,2.2))),el=lambda s:float(np.interp(s,(0,3,14,22),(2.3,3.6,3.6,2.2))),n=40)
part("body"); S=(0,.15,.35,.6,.9,1.3,1.8,2.4,3.2,4.1,5,6.4,7.8,9.2,10.6,12,13.2,14.5,15.5,16.5,17.5,18.5,19.5,20.5,21.8,23.5,25.5,28,31,33.4); ribs("body",B,S)
# flight deck glazing: three rows of panes let into the nose
def pane(s0,s1,j0,j1,o=.012,k="glass"): B.strip(np.linspace(s0,s1,4),j0,j1,"windows",k,o,out=(0,.4,-1) if j0>4 and j1<16 else ((1 if j0<10 else -1),.2,-.3),den=1.4)
part("windows"); n=B.n
for a,b in ((5.2,7.8),(8.1,9.9),(10.1,11.9),(12.2,14.8)): B.strip(np.linspace(.98,2.05,5),a,b,"windows","glass",.014,out=(0,1,-1),den=1.4) if False else grid("windows",[[B.pt(s,j,.014) for j in np.linspace(a,b,5)] for s in np.linspace(1.02,2.15,5)],kind="glass",out=(0,.6,-1),den=1.4)
for sg,(a,b) in ((1,(2.0,4.8)),(-1,(15.2,18.0))): grid("windows",[[B.pt(s,j,.014) for j in np.linspace(a,b,4)] for s in np.linspace(1.35,2.45,4)],kind="glass",out=(sg,.2,-.4),den=1.4); grid("windows",[[B.pt(s,j,.014) for j in np.linspace(a,b,4)] for s in np.linspace(2.60,3.55,4)],kind="glass",out=(sg,.2,0),den=1.4)
for a,b in ((-5.6,-3.4),(21.4,23.6)): grid("windows",[[B.pt(s,j%n,.014) for j in np.linspace(a,b,4)] for s in np.linspace(.42,1.35,4)],kind="glass",out=(0,-.6,-1),den=1.4)
B_pt=B.pt
for sg in (-1,1):
    for s in np.arange(5.4,14.4,1.25): c=V3(Pt(sg*(2.012),3.72,s)); lathe("windows",[(0,.24),(.012*sg,.24)],"dark",16,"x",tuple(c)); lathe("windows",[(.014*sg,.19),(.016*sg,.002)],"lens",16,"x",tuple(c),(sg,0,0))
# engines: two big filters like eyes, the deck behind them
grid("body",[[Pt(math.copysign(abs(math.cos(t))**.62,math.cos(t))*w,4.9+max(0,math.sin(t))**.62*(h-4.9) if math.sin(t)>0 else 4.6,s) for t in np.linspace(0,2*math.pi,31)[:-1]] for s,w,h in ((4.9,1.45,6.72),(5.4,1.62,6.98),(7,1.72,7.10),(9.5,1.70,7.12),(11.8,1.55,7.00),(13.6,1.25,6.62),(15.4,.80,6.02),(17.2,.35,5.36),(18,.1,5.15))],True,"skin"); caps("body",[Pt(math.copysign(abs(math.cos(t))**.62,math.cos(t))*1.45,4.9+max(0,math.sin(t))**.62*1.82 if math.sin(t)>0 else 4.6,4.9) for t in np.linspace(0,2*math.pi,31)[:-1]],"skin")
for sg in (-1,1):
    c=(sg*.80,6.02,0); lathe("body",[(3.70-10.6,.12),(3.62-10.6,.36),(3.78-10.6,.62),(4.15-10.6,.74),(4.75-10.6,.76),(5.2-10.6,.70)],"steel",26,"z",c); lathe("body",[(4.30-10.6,.765),(4.62-10.6,.765)],"dark",26,"z",c); lathe("body",[(3.62-10.6,.36),(3.58-10.6,.002)],"dark",22,"z",c,(0,0,-1))
    a,b=V3(Pt(sg*1.40,6.35,11.0)),V3(Pt(sg*1.98,6.42,12.0)); g=lambda c,w:[tuple(c+V3((0*t,0,0))+V3((math.cos(t)*w*.55,math.sin(t)*w,math.cos(t)*w*-.6*sg))) for t in np.linspace(0,2*math.pi,21)[:-1]]
    grid("body",[g(a,.42),g(b,.40)],True,"burnt"); caps("body",g(b,.36),"bore",(sg,0,.3))
lathe("body",[(6.95,1.05),(7.12,.70),(7.26,.42)],"dark",26,"y"); part("mast",Pt(0,7.2,10.6),(0,1,0)); lathe("mast",[(7.10,.36),(MY-.1,.34)],"steel",22,"y")
rotor(R,8,.80,1.35,tip="square",hr=.62); lathe("hub",[(.17,.50),(.40,.46),(.44,.002)],"steel",22,"y")
# sponsons with the main legs, tail bumper
for sg,d in ((-1,"l"),(1,"r")):
    oval("body",2.02,[(9.0,0,1.35,.06,.10),(9.8,.10,1.30,.42,.48),(11.5,.18,1.28,.55,.58),(13.5,.16,1.30,.52,.55),(15.0,.08,1.40,.34,.38),(15.9,0,1.48,.06,.08)],"skin",sg); cyl("body",Pt(sg*1.9,3.9,12.2),Pt(sg*3.05,1.35,12.4),.13,"skin",12); cyl("body",Pt(sg*1.7,.85,11.6),Pt(sg*3.35,.62,12.55),.11,"skin",12); cyl("body",Pt(sg*1.7,.85,13.4),Pt(sg*3.35,.62,12.65),.10,"skin",12)
    n="gear_"+d; part(n,Pt(sg*3.2,1.4,12.6)); cyl(n,Pt(sg*3.10,1.55,12.45),Pt(sg*3.40,.58,12.6),.12,"chrome",14); cyl(n,Pt(sg*3.0,.58,12.6),Pt(sg*3.85,.58,12.6),.08,"steel",10); part("wheel_"+d,Pt(sg*3.42,.58,12.6)); [M.wheel("wheel_"+d,sg*x,12.6,.58,.20) for x in (3.12,3.72)]
n=part("gear_nose",Pt(0,.9,4.0)); cyl(n,Pt(0,1.0,4.0),Pt(0,.46,4.05),.12,"chrome",14); cyl(n,Pt(-.42,.46,4.05),Pt(.42,.46,4.05),.07,"steel",10); part("wheel_nose",Pt(0,.46,4.05)); [M.wheel("wheel_nose",x,4.05,.46,.17) for x in (-.30,.30)]
# hold, doors, ramp
F0,RF,HW=.82,3.95,1.62; h=part("hold"); zz=lambda s:s-10.6
def wallq(a,b,c,e,k,o,nu=7): grid(h,[[tuple(V3(a)*(1-t)+V3(b)*t) for t in np.linspace(0,1,nu)],[tuple(V3(e)*(1-t)+V3(c)*t) for t in np.linspace(0,1,nu)]],out=o,kind=k,den=.8)
wallq(Pt(-HW,F0,4.6),Pt(-HW,F0,14.6),Pt(HW,F0,14.6),Pt(HW,F0,4.6),"floor",(0,1,0)); wallq(Pt(-HW*.8,RF,4.6),Pt(-HW*.8,RF,17.4),Pt(HW*.8,RF,17.4),Pt(HW*.8,RF,4.6),"holdw",(0,-1,0)); quad(h,Pt(-HW,F0,4.6),Pt(HW,F0,4.6),Pt(HW*.8,RF,4.6),Pt(-HW*.8,RF,4.6),"holdw",(0,0,1))
for sg in (-1,1): wallq(Pt(sg*HW,F0,4.6),Pt(sg*HW,F0,14.6),Pt(sg*HW*.8,RF,14.6),Pt(sg*HW*.8,RF,4.6),"holdw",(-sg,0,0)); [box(h,Pt(sg*(HW-.20),F0+.44,s),(.18,.03,.52),"bench",bev=.01) for s in np.arange(5.4,14,1.25)]
part("ramp",Pt(0,.66,14.5)); BW=1.55
for up,kd,o in ((-1,"skin",-.02),(1,"floor",.10)): grid("ramp",[[Pt(c*BW,B.BT(s)+o+.10*abs(c)**3,s) for c in np.linspace(-1,1,7)] for s in np.linspace(14.5,16.4,5)],out=(0,up,0),kind=kd)
for sg,d in ((-1,"l"),(1,"r")):                                 # clamshells: hinged along the flanks
    hy=lambda s:float(np.interp(s,(16.4,20.2),(3.0,4.0))); part("cargoDoor_"+d,Pt(sg*1.45,3.2,17.6),(0,1,0))
    def dp(s,t,o=0.):                                            # t = 0 on the keel .. 1 at the hinge
        w=B.W(s); lo,hi=B.BT(s),hy(s); a=math.pi/2*t; return Pt(sg*(math.sin(a)**.75*w*(1 if hi<B.BT(s)+(B.TP(s)-B.BT(s))*.46 else .98)-o),lo+(1-math.cos(a)**.75)*(hi-lo)+o,s)
    for q,kd,o in ((1,"skin",-.015),(-1,"holdw",.05)): grid("cargoDoor_"+d,[[dp(s,t,o) for t in np.linspace(.01,1,7)] for s in np.linspace(16.45,20.1,7)],out=(sg*q,-q,q*.4),kind=kd)
M_CUT=[(-1.56,.2,14.52-10.6,1.56,1.62,16.42-10.6,("body",)),(-1.9,.4,16.42-10.6,1.9,3.0,20.1-10.6,("body",))]
# fin, stabiliser, tail rotor on the starboard side
plane("body",[((0,4.6+h,30.2+.78*h-10.6),(0,4.6+h,33.7+.42*h-10.6),.42-.05*h) for h in (0,.8,1.7,2.6,3.3)],"fin"); plane("body",[((0,4.0-h,31.0+.2*h-10.6),(0,4.0-h,33.4-.1*h-10.6),.30) for h in (0,.5)],"fin")
plane("body",[(Pt(-x,5.6+.02*x,31.0+.25*x),Pt(-x,5.6+.02*x,32.5+.05*x),.20-.02*x) for x in (.08,1.4,2.9)],"fin"); cyl("body",Pt(0,7.55,33.6),Pt(.62,7.55,33.6),.24,"steel",16); M.blob("body",(.04,7.55,33.5),(.32,.36,.75),"fin",16,9); tailrotor(Pt(.80,7.55,33.6),3.8,(0,72,144,216,288),.42,sg=1,hubr=.26)
n=part("hook",Pt(0,.58,10.6)); cyl(n,Pt(0,.60,10.6),Pt(0,.36,10.6),.05,"steel",10); lathe(n,[(-.04,.10),(.04,.10)],"yellow",16,"x",(0,.28,0)); [box("body",Pt(sg*.7,.57,s),(.12,.02,.5),"dark") for sg in (-1,1) for s in (8.0,11.4)]
part("ball",Pt(0,.92,1.15),(0,1,0)); M.blob("ball",(0,.80,1.20),(.20,.20,.20),"dark",18,10); quad("ball",Pt(-.10,.88,1.0),Pt(.10,.88,1.0),Pt(.10,.74,1.0),Pt(-.10,.74,1.0),"lens",(0,0,-1))
for sg,d in ((-1,"l"),(1,"r")):                            # armed: short wings ahead of the legs, two rocket pods and two tubes a side
    plane("body",[(Pt(sg*x,1.62-.05*(x-1.4),LE),Pt(sg*x,1.60-.05*(x-1.4),LE+c),t) for x,LE,c,t in ((1.55,8.10,1.35,.17),(2.6,8.22,1.15,.15),(3.35,8.34,1.0,.12))]); n=part("stores_"+d,Pt(sg*2.6,1.45,8.8),(1,0,0))
    for x in (2.25,3.05): box(n,Pt(sg*x,1.40,8.82),(.045,.13,.42),"skin",bev=.03); rocketpod(n,sg*x,1.08,7.95,9.65,.215,((.0,1,0),(.085,7,0),(.165,14,.2)),tail=.9)
    for iq,q in enumerate((-.14,.14)): k="hf_%d"%(iq*2+(sg<0)); part(k,Pt(sg*3.35,1.55,8.8)); tubes(k,[(sg*(3.42+q),1.42)],7.75,9.35,.095)
part("turret",Pt(0,.7,6.2),(0,1,0)); lathe("turret",[(.62,.20),(.46,.18)],"dark",18,"y",(0,0,6.2-10.6)); part("gun",Pt(0,.42,6.1),(1,0,0)); box("gun",Pt(0,.42,6.1),(.07,.07,.30),"steel",bev=.02); cyl("gun",Pt(0,.42,5.85),Pt(0,.42,4.95),.026,"steel",12); cyl("gun",Pt(0,.42,5.05),Pt(0,.42,4.88),.038,"dark",12)
MK=J.Marks(); s=J.ru_star(); MK.add(s,"side",(20.6,4.15),1.05,parts=("body",)); MK.add(s,"side",(33.6,6.6),1.2,kinds=("fin",)); MK.add(J.text("ВВС РОССИИ",(232,232,228)),"side",(9.6,2.85),4.4,parts=("body",)); MK.add(J.text("86",(206,40,44),stroke=6,edge=(236,236,236)),"side",(3.95,2.35),1.15,parts=("body",)); MK.add(J.monolith((200,40,44)),"side",(13.6,2.85),.9,parts=("body",))
def camo(X,Y,Z,Ny,p,k):
    n=J.noise3(X,Z+Y*1.2,11,81); c=np.where((n>.02)[...,None],np.array((86,98,74.)),np.array((118,112,84.))); q=np.clip((1.55-Y+.12*np.sin(Z*1.3))*3+.5,0,1)[...,None]; return c*(1-q)+np.array((126,146,160.))*q
if __name__=="__main__":
    M.finish("mi26",mix((100,106,80),(126,146,160),R,86,lines=tuple(np.arange(1.0,33,1.55)),butts=(.7,1.4),fin_lines=(5.4,6.2,7.0),camo=camo,marks=MK,flat=dict(floor=(96,100,98),holdw=(142,150,142),bench=(136,60,44),glass=(54,70,80),blade=(58,62,60),frame=(80,84,80)),wear=.8,dark=.72),130)
    import sys; sys.argv=sys.argv[:1]; from gen_cabins import clip; clip("mi26",boxes=M_CUT)
