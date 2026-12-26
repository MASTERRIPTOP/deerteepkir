# -*- coding: utf-8 -*-
"""Air-cushion landing ship of project 12322 "Zubr": 57 by 25.6 by 22 m. Drives out of the sea and up the beach with a tank company inside. y = 0 is what it hovers over."""
from shiplib import *
setup(28.5)
part("body")
def outline(o,n=60,s0=1.2,s1=54.6,w=12.2,e=.42):
    P0=[]
    for t in np.linspace(0,2*math.pi,n+1)[:-1]:
        c,q=math.cos(t),math.sin(t); x=math.copysign(abs(q)**e,q)*(w+o); z=(s0+s1)/2-math.copysign(abs(c)**(e if c>0 else .16),c)*((s1-s0)/2+o); P0.append((x,z))
    return P0
SK=((-.05,-.55),(.45,.10),(1.1,.42),(1.8,.50),(2.45,.32),(2.95,-.05),(3.2,-.30))
grid("body",[[Pt(x,y,z) for x,z in outline(o)] for y,o in SK],True,"rubber",den=.7)
q=sorted((z,x) for x,z in outline(-.30,120) if x>=-1e-6); hw=lambda s:float(np.interp(s,[a[0] for a in q],[a[1] for a in q])); SD=[1.52,1.6,1.8,2.2,3,4.5,7,12,20,30,40,48,52,53.6,54.2,54.28]
grid("body",[[Pt(c*hw(s),3.2,s) for c in np.linspace(-1,1,9)] for s in SD],out=(0,1,0),kind="deck",den=.8); grid("body",[[Pt(c*hw(s)*.95,.75,s) for c in np.linspace(-1,1,5)] for s in SD],out=(0,-1,0),kind="dark",den=.10)
L0=outline(-.55,40); k0=[i for i,(x,z) in enumerate(L0) if not(abs(x)<6.7 and z<6)]; run=[]
for i in list(range(len(L0)))+[0]:
    if i in k0: run.append(Pt(L0[i][0],3.2,L0[i][1]))
    else:
        if len(run)>1: rail("body",run,.95,3.0)
        run=[]
if len(run)>1: rail("body",run,.95,3.0)
# ------------------------------------------------------------------ the hold: a tunnel from bow to stern
HW,F,RF=6.1,3.05,8.1; S0,S1=2.7,46.5; h="body"
house(h,3.1,8.7,(6.6,6.6,S0,S1),(6.3,6.3,S0+1.4,S1-.5),skip="fb",roof="deck")
def wq(a,b,c,e,k,o,nu=8): grid("hold",[[tuple(V3(a)*(1-t)+V3(b)*t) for t in np.linspace(0,1,nu)],[tuple(V3(e)*(1-t)+V3(c)*t) for t in np.linspace(0,1,nu)]],out=o,kind=k,den=.55)
part("hold"); wq(Pt(-HW,F+.17,2.0),Pt(-HW,F+.17,S1+1.5),Pt(HW,F+.17,S1+1.5),Pt(HW,F+.17,2.0),"floor",(0,1,0)); wq(Pt(-HW,RF,S0+1),Pt(-HW,RF,S1-.6),Pt(HW,RF,S1-.6),Pt(HW,RF,S0+1),"holdw",(0,-1,0))
for sg in (-1,1): wq(Pt(sg*HW,F,S0),Pt(sg*HW,F,S1),Pt(sg*HW,RF,S1-.6),Pt(sg*HW,RF,S0+1),"holdw",(-sg,0,0)); [box("hold",Pt(sg*(HW-.03),7.2,s),(.04,.06,.5),"lampw") for s in np.arange(8,46,4.8)]; quad(h,Pt(sg*HW,F,S0),Pt(sg*6.6,F,S0),Pt(sg*6.3,8.7,S0+1.4),Pt(sg*HW,RF,S0+1),"house",(0,0,-1)); quad(h,Pt(sg*HW,F,S1),Pt(sg*6.6,F,S1),Pt(sg*6.3,8.7,S1-.5),Pt(sg*HW,RF,S1-.6),"house",(0,0,1))
quad(h,Pt(-HW,RF,S0+1),Pt(HW,RF,S0+1),Pt(6.3,8.7,S0+1.4),Pt(-6.3,8.7,S0+1.4),"house",(0,0,-1)); quad(h,Pt(-HW,RF,S1-.6),Pt(HW,RF,S1-.6),Pt(6.3,8.7,S1-.5),Pt(-6.3,8.7,S1-.5),"house",(0,0,1))
for x in (-2.03,2.03): [box("hold",Pt(x,F+.182,s),(.05,.012,1.2),"yellow") for s in np.arange(7,46,4)]
n=part("ramp",Pt(0,F+.05,2.2)); L=5.3                            # stands upright when shut
for z,kd,o in ((-.10,"house",(0,.0,-1)),(.10,"floor",(0,0,1))): grid(n,[[Pt(x,F+.1+L*t,2.3+1.25*t+z) for x in np.linspace(-6.0,6.0,7)] for t in np.linspace(0,1,5)],out=o,kind=kd)
[box(n,Pt(x,F+.1+L*.5,2.3+.62-.12),(.12,L*.48,.09),"steel",rot((1,0,0),13.2)) for x in (-5.4,-1.8,1.8,5.4)]
n=part("ramp2",Pt(0,F-.02,S1+.1))
for z,kd,o in ((.10,"house",(0,0,1)),(-.10,"floor",(0,0,-1))): grid(n,[[Pt(x,F+4.9*t,S1+.1-.08*t+z) for x in np.linspace(-6.0,6.0,7)] for t in np.linspace(0,1,5)],out=o,kind=kd)
# ------------------------------------------------------------------ side blocks with the lift fans, crew and marines
for sg in (-1,1):
    house(h,3.15,6.5,(5.0,5.0,0,0),(5.0,5.0,0,0)) if False else None
    A=lambda x,y,s:Pt(sg*x,y,s); quad(h,A(11.2,3.2,8.5),A(11.2,3.2,45),A(10.5,6.4,44),A(10.5,6.4,10),"house",(sg,.2,0)); quad(h,A(6.4,3.2,8.5),A(11.2,3.2,8.5),A(10.5,6.4,10),A(6.4,6.4,10),"house",(0,.3,-1)); quad(h,A(6.4,3.2,45),A(11.2,3.2,45),A(10.5,6.4,44),A(6.4,6.4,44),"house",(0,.2,1)); quad(h,A(6.4,6.4,10),A(10.5,6.4,10),A(10.5,6.4,44),A(6.4,6.4,44),"deck",(0,1,0))
    for s in (24.5,31.5): lathe(h,[(6.4,1.75),(7.2,1.70),(7.25,1.50),(6.5,1.42)],"steel",26,"y",Pt(sg*8.4,0,s)); lathe(h,[(6.62,1.42),(6.62,.002)],"dark",26,"y",Pt(sg*8.4,0,s),(0,1,0)); [box(h,Pt(sg*8.4,7.0,s),(1.45,.04,.05),"steel",rot((0,1,0),a)) for a in (0,60,120)]; lathe(h,[(6.6,.30),(7.05,.25),(7.1,.002)],"steel",14,"y",Pt(sg*8.4,0,s))
    for s in (13.5,18,22,27.5,35,40.5): door(h,sg*(11.15),3.25,s,sg,.42,.92) if s in (13.5,27.5,40.5) else quad(h,Pt(sg*10.98,5.1,s-.5),Pt(sg*10.98,5.1,s+.5),Pt(sg*10.84,5.75,s+.5),Pt(sg*10.84,5.75,s-.5),"window",(sg,.2,0))
    louvre(h,sg*10.9,5.0,31.5,3.6,1.6,sg,7); [raft(h,sg*9.9,6.85,s,sg) for s in (37.4,39.2,41)]
    house(h,6.35,8.6,(0,0,0,0),(0,0,0,0)) if False else None
    cyl(h,Pt(sg*8.2,6.4,40.5),Pt(sg*8.2,9.6,41.0),.85,"house",20,.75); lathe(h,[(9.62,.68),(9.60,.002)],"black",20,"y",Pt(sg*8.2,0,41.0),(0,1,0))
# ------------------------------------------------------------------ bridge and mast
house(h,8.65,11.0,(4.6,5.0,13.6,23.5),(4.2,4.7,14.5,23.0),roof="deck"); house(h,10.95,13.3,(3.9,4.2,14.8,21.5),(3.3,3.9,15.9,21.0),win=(.36,.80,"fs"),roof="deck"); house(h,13.25,17.0,(1.4,1.4,17.4,20.2),(.7,.7,18.2,19.6)); mastpole(h,0,17,21.4,18.9,.12); part("radar",Pt(0,17.4,18.6),(0,1,0)); box("radar",Pt(0,17.75,18.6),(1.7,.36,.14),"radar",bev=.05); lathe(h,[(13.3,.7),(14.0,.85),(14.8,.6),(15.05,.02)],"white",18,"y",Pt(0,0,21.6) if False else Pt(2.6,0,19.6)); box(h,Pt(0,15.6,17.9),(2.2,.06,.06),"steel"); [box(h,Pt(sg*4.75,12.2,16.8),(.08,.16,.2),k,bev=.02) for sg,k in ((-1,"red"),(1,"green"))]
# ------------------------------------------------------------------ guns: two AK-630 on the shoulders of the hold, two racks of 140 mm rockets
def ak630(x,s,y):
    def b(t,p):
        ring(h,x,y-.02,y+.35,s,1.15,1.10,"house",22); lathe(t,[(y+.35,1.02),(y+1.05,1.02),(y+1.55,.72),(y+1.72,.30),(y+1.74,.002)],"house",22,"y",Pt(x,0,s)); part(p,Pt(x,y+.95,s-.2),(1,0,0)); cyl(p,Pt(x,y+.95,s-.6),Pt(x,y+.95,s-1.5),.20,"house",14); cyl(p,Pt(x,y+.95,s-1.45),Pt(x,y+.95,s-2.55),.115,"gun",12); cyl(p,Pt(x,y+.95,s-2.5),Pt(x,y+.95,s-2.66),.145,"dark",12)
    return b
turret("gun0",(-4.7,8.7,9.2),ak630(-4.7,9.2,8.7)); turret("gun1",(4.7,8.7,9.2),ak630(4.7,9.2,8.7))
def ogon(x,s):
    def b(t,p):
        ring(h,x,6.38,6.65,s,.95,.90,"house",20); box(t,Pt(x,6.95,s),(.35,.32,.5),"house",bev=.05); part(p,Pt(x,7.35,s),(1,0,0)); box(p,Pt(x,7.75,s-.1),(.95,.62,1.25),"house",bev=.05)
        for i in range(22): c=(x-.72+.29*(i%6),8.12-.25*(i//6) ,0); lathe(p,[(s-1.37-28.5,.105),(s-1.36-28.5,.002)],"black",10,"z",(c[0],c[1],0),(0,0,-1))
    return b
turret("gun2",(-8.6,6.4,14.5),ogon(-8.6,14.5)); turret("gun3",(8.6,6.4,14.5),ogon(8.6,14.5))
# ------------------------------------------------------------------ three screws in rings on their pylons
house(h,3.2,5.4,(11.0,11.0,47.2,53.4),(10.6,10.6,47.6,53.0),roof="deck",skip="")
for i,x in enumerate((-7.4,0,7.4)):
    y,R=10.2,2.78; plate=((-.95,R+.22),(-.80,R+.34),(.2,R+.38),(.95,R+.24),(1.0,R+.10),(.6,R+.04),(-.4,R+.03),(-.95,R+.14),(-.95,R+.22)); lathe(h,[(49.6-28.5+z,r) for z,r in plate],"house",40,"z",(x,y,0)); [box(h,Pt(x+q*1.5,6.3,49.7),(.18,1.35,.75),"house",rot((0,0,1),q*12),.05) for q in (-1,1)]; box(h,Pt(x,7.4,50.0),(.28,2.6,.65),"house",bev=.1); lathe(h,[(48.4-28.5,.05),(48.7-28.5,.42),(49.2-28.5,.55),(50.6-28.5,.5),(51.6-28.5,.12)],"steel",18,"z",(x,y,0)); [cyl(h,Pt(x,y,50.3),Pt(x+math.cos(a)*(R+.1),y+math.sin(a)*(R+.1),50.3),.09,"steel",8) for a in (math.pi/6,math.pi*5/6)]
    p=part("prop_%d"%i,Pt(x,y,49.5),(0,0,1))
    for k in range(4):
        a=2*math.pi*k/4; d=V3((math.cos(a),math.sin(a),0)); e=V3((-math.sin(a),math.cos(a),0)); c=V3(Pt(x,y,49.45))
        for u in (1,-1): grid(p,[[tuple(c+d*r+e*(.62*w*(q-.45))+V3((0,0,u*.02+(q-.45)*w*(.75-.18*r)))) for q in (0,.3,.65,1)] for r,w in ((.45,.6),(1.0,1),(2.0,1),(2.72,.8))],kind="dark",out=(0,0,u))
    r=part("rudder_%d"%i,Pt(x,y,51.7),(0,1,0)); [house(r,y-R*.86,y+R*.86,(.07,.02,51.3,52.6),(.07,.02,51.3,52.6),kind="house") if q==0 else [quad(r,*[Pt(x+q+o*.05,yy,ss) for yy,ss in ((y-R*.8,51.3),(y-R*.8,52.6),(y+R*.8,52.6),(y+R*.8,51.3))],"house",(o,0,0)) for o in (-1,1)] for q in (-1.05,1.05)]
flagstaff(h,53.6,5.4); [cyl(h,Pt(x,3.2,3.2),Pt(x,3.6,3.2),.14,"dark",10) for x in (-9,-8.4,8.4,9)]
MK=J.Marks(); MK.add(J.text("770",(236,238,238)),"side",(24.0,4.75),3.2,kinds=("fin",),test=lambda X,Y,Z:np.abs(X)>9); MK.add(J.monolith((214,40,44)),"side",(37.5,4.8),1.9,kinds=("fin",),test=lambda X,Y,Z:np.abs(X)>9); MK.add(J.text("ЗУБР",(214,40,44)),"side",(17.0,4.6),2.2,kinds=("fin",),test=lambda X,Y,Z:np.abs(X)>9); MK.add(J.text("МОНОЛИТ",(236,238,238)),"side",(18.6,9.8),4.0,kinds=("fin",))
M.finish("zubr",paint((128,139,148),(60,62,64),(86,92,96),MK,flat=dict(dark=(52,55,58))),130)
