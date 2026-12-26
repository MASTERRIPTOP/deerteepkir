# -*- coding: utf-8 -*-
"""MONOLITH "Topol" launcher with the Oreshnik, in METRES: 16x16 chassis 19.4 long, 3.4 wide, container 20.6 long.
y above ground, z = 0 at the hull centre, front is -Z. The missile is modelled with its tail at the origin."""
from riglib import *
B="body"; part(B)
AX=(-7.55,-5.35,-3.15,-.95,1.25,3.45,5.65,7.85); R=.80; TX=1.36
CY,CR,HZ,HY=3.02,.97,9.05,2.02                                            # container axis and radius, hinge
Z0,Z1=-9.55,9.75
# ------------------------------------------------------------------ frame and running gear
prism(B,[(-9.0,1.02),(-9.0,1.46),(9.6,1.46),(9.6,1.02)],-.62,.62,"dark")
for z in AX:
    cyl(B,(-1.05,R,z),(1.05,R,z),.12,"dark",10); M.blob(B,(0,R,z),(.27,.26,.30),"dark",12,8)
    for sg in (-1,1):
        cyl(B,(sg*.45,R+.02,z-.16),(sg*.95,R+.02,z-.42),.05,"steel",8); cyl(B,(sg*.78,R+.1,z+.18),(sg*.72,1.5,z+.1),.065,"steel",8); lathe(B,[(sg*.98,.27),(sg*1.12,.27)],"dark",14,"x",(0,R,z))
cyl(B,(0,.98,-7.4),(0,.98,7.6),.07,"steel",10)
prism(B,[(-9.0,1.46),(-9.0,1.80),(9.6,1.80),(9.6,1.46)],-1.02,1.02,"paint","paint")     # upper deck, under the container
for z in np.arange(-6,9,1.5): box(B,(0,1.82,z),(.9,.02,.05),"dark")
# side boxes over the wheels, with arches between the axles
for sg in (-1,1):
    X0,X1=sg*1.02,sg*1.70
    S=((-6.02,-3.95,2.06),(-3.88,-2.1,2.34),(-2.03,.62,2.02),(.69,2.35,2.02),(2.42,4.55,2.12),(4.62,6.75,2.02),(6.82,8.55,1.98))
    for i,(a,b,h) in enumerate(S):
        prism(B,[(a,1.70),(a,h-.07),(a+.06,h),(b-.06,h),(b,h-.07),(b,1.70)],X0,X1,"paint")
        n=max(1,round((b-a)/1.05))
        for k in range(n):
            u,w=a+(b-a)*k/n+.07,a+(b-a)*(k+1)/n-.07
            box(B,(X1+sg*.008,(1.75+h-.1)/2,(u+w)/2),(.014,(h-.1-1.75)/2,(w-u)/2),"paint",bev=0)
            for q in (u+.12,w-.12): box(B,(X1+sg*.028,h-.13,q),(.012,.025,.04),"steel")
            if i in (1,4) and k==0:
                for j in range(6): box(B,(X1+sg*.03,1.82+j*.055,(u+w)/2),(.012,.013,(w-u)/2-.1),"dark",rot((0,0,1),sg*18))
        if b-a>1.6: rails(B,sg*1.60,h,a+.2,b-.2,.09,4)
    for z in AX:                                                           # mudguards: shallow arcs
        f=lambda t,x:(x,R+math.sin(t)*.93,z-math.cos(t)*.93)
        for k in range(6):
            t0,t1=[math.radians(28+(k+j)*20.67) for j in (0,1)]; m=(t0+t1)/2
            quad(B,f(t0,sg*1.02),f(t0,sg*1.70),f(t1,sg*1.70),f(t1,sg*1.02),"dark",(0,-math.sin(m),math.cos(m)))
        for t in (28,152): t=math.radians(t); quad(B,(sg*1.70,1.70,z-math.cos(t)*.93),f(t,sg*1.70),f(t,sg*1.06),(sg*1.06,1.70,z-math.cos(t)*.93),"dark",(0,0,-math.cos(t)))
    for i in range(len(AX)-1):                                             # filler between the arches: tanks, steps
        z=(AX[i]+AX[i+1])/2
        if i in (1,4): lathe(B,[(z-.30,.002),(z-.30,.22),(z-.26,.25),(z+.26,.25),(z+.30,.22),(z+.30,.002)],"paint",18,"z",(sg*1.40,1.36,0))
        else: box(B,(sg*1.62,1.44,z),(.05,.02,.20),"steel"); box(B,(sg*1.62,1.14,z),(.05,.02,.20),"steel"); [cyl(B,(sg*1.62,1.12,z+q),(sg*1.62,1.70,z+q),.016,"steel",6) for q in (-.2,.2)]
# ------------------------------------------------------------------ nose: bumper and two separate cabs with the container between
prism(B,[(-9.70,1.02),(-9.76,1.20),(-9.70,1.62),(-9.45,1.62),(-9.45,1.02)],-1.70,1.70,"paint")
box(B,(0,1.32,-9.765),(.62,.17,.012),"dark"); [box(B,(0,1.21+k*.055,-9.775),(.60,.014,.012),"paint") for k in range(5)]
for sg in (-1,1):
    box(B,(sg*1.30,1.33,-9.765),(.27,.15,.02),"dark",bev=.0)
    for dx,r in ((-.13,.10),(.11,.10)): lathe(B,[(-9.81,.002),(-9.81,r*.9),(-9.78,r)],"lamp",18,"z",(sg*1.30+dx,1.35,0),(0,0,-1))
    lathe(B,[(-9.80,.002),(-9.80,.04),(-9.78,.045)],"amber",12,"z",(sg*1.61,1.30,0),(0,0,-1))
    cyl(B,(sg*.78,1.12,-9.7),(sg*.78,1.12,-9.92),.06,"steel",10); lathe(B,[(sg*.78-.03,.06),(sg*.78-.03,.115),(sg*.78+.03,.115),(sg*.78+.03,.06)],"steel",14,"x",(0,1.12,-9.95))
# cab shell
XI,XO,XT=1.03,1.70,1.60; Y0,YW,YT=1.62,2.24,2.98; ZF,ZT,ZB=-9.70,-9.20,-6.10
for sg,d in ((-1,"l"),(1,"r")):
    c="cab_"+d; part("glass_"+d)
    yo=lambda y:XO if y<=YW else XO+(XT-XO)*(y-YW)/(YT-YW)
    quad(B,(sg*XI,Y0,ZF),(sg*XO,Y0,ZF),(sg*XO,YW,ZF+.06),(sg*XI,YW,ZF+.06),"paint",(0,0,-1))
    face(B,[(sg*XI,YW,ZF+.06),(sg*XO,YW,ZF+.06),(sg*XT,YT,ZT),(sg*XI,YT,ZT)],[(.08,.92,.10,.88)],(0,.45,-1),"paint","glass_"+d)
    quad(B,(sg*XI,YT,ZT),(sg*XT,YT,ZT),(sg*XT,YT,ZB),(sg*XI,YT,ZB),"paint",(0,1,0)); quad(B,(sg*XI,Y0,ZB),(sg*XO,Y0,ZB),(sg*XT,YT,ZB),(sg*XI,YT,ZB),"paint",(0,0,1))
    grid(B,[[(sg*XI,Y0,ZF),(sg*XI,Y0,ZT),(sg*XI,Y0,ZB)],[(sg*XI,YW,ZF+.06),(sg*XI,YW,ZT),(sg*XI,YW,ZB)],[(sg*XI,YT-.01,ZT-.01),(sg*XI,YT,ZT),(sg*XI,YT,ZB)]],out=(-sg,0,0),kind="paint")
    quad(B,(sg*XI,Y0,ZF),(sg*XO,Y0,ZF),(sg*XO,Y0,ZB),(sg*XI,Y0,ZB),"dark",(0,-1,0))
    o=(sg,.12,0); P=lambda z,y,x=0.:(sg*(yo(y)+x),y,z)
    quad(B,P(ZF,Y0),P(-9.32,Y0),P(-9.32,YW),P(ZF+.06,YW),"paint",o); quad(B,P(ZF+.06,YW),P(-9.32,YW),P(-9.32,2.75),P(-9.355,2.75),"paint",o); quad(B,P(-9.355,2.75),P(-9.32,2.75),P(ZT+.0,YT),P(ZT,YT),"paint",o)
    quad(B,P(-9.32,2.92),P(-8.10,2.92),P(-8.10,YT),P(ZT,YT),"paint",o)
    quad(B,P(-8.10,Y0),P(ZB,Y0),P(ZB,YW),P(-8.10,YW),"paint",o); face(B,[P(-8.10,YW),P(ZB,YW),P(ZB,YT),P(-8.10,YT)],[(.14,.52,.18,.80)],o,"paint","glass_"+d)
    n=part("door_"+d,(sg*XO,2.2,-9.32),(0,1,0)); e=.012
    quad(n,P(-9.33,Y0-.01,e),P(-8.09,Y0-.01,e),P(-8.09,YW,e),P(-9.33,YW,e),"paint",o); face(n,[P(-9.33,YW,e),P(-8.09,YW,e),P(-8.09,2.93,e),P(-9.33,2.93,e)],[(.10,.90,.10,.86)],o,"paint",n)
    quad(n,P(-9.31,Y0+.02,-.05),P(-8.11,Y0+.02,-.05),P(-8.11,YW,-.05),P(-9.31,YW,-.05),"dark",(-sg,0,0)); box(n,(sg*(XO+.03),2.10,-8.25),(.02,.025,.09),"steel"); [box(n,(sg*(XO+.02),y,-9.27),(.02,.05,.05),"paint",bev=.008) for y in (1.80,2.12)]
    for k in range(3): box(B,(sg*1.66,1.50-k*.27,-6.45),(.07,.018,.20),"steel")
    box(B,(sg*1.74,1.52,-8.7),(.05,.018,.30),"steel")
    cyl(B,(sg*1.66,2.70,-9.42),(sg*1.98,2.74,-9.60),.016,"steel",6); box(B,(sg*2.02,2.55,-9.60),(.10,.24,.03),"dark",bev=.01); quad(B,(sg*1.94,2.34,-9.568),(sg*2.10,2.34,-9.568),(sg*2.10,2.76,-9.568),(sg*1.94,2.76,-9.568),"mirror",(0,0,1))
    for x in (1.14,1.32,1.50): box(B,(sg*x,YT+.03,ZT+.08),(.04,.035,.03),"amber")
    box(B,(sg*1.32,YT+.05,-7.6),(.20,.05,.55),"paint",bev=.03); rails(B,sg*1.52,YT,-8.8,-6.3,.08,5)
    lathe(B,[(YT,.19),(YT+.06,.18),(YT+.09,.12),(YT+.095,.002)],"paint",20,"y",(sg*1.30,0,-8.55))
    # interior
    i=part("inside"); box(i,(sg*1.36,2.10,-9.33),(.29,.14,.17),"dark",bev=.04); quad(i,(sg*1.12,2.225,-9.155),(sg*1.56,2.225,-9.155),(sg*1.56,2.00,-9.155),(sg*1.12,2.00,-9.155),"screen",(0,0,1))
    box(i,(sg*1.36,1.90,-8.42),(.24,.07,.24),"dark",bev=.03); box(i,(sg*1.36,2.28,-8.15),(.24,.34,.06),"dark",bev=.03)
lathe("inside",[(-.02,.17),(0,.185),(.02,.17),(0,.155),(-.02,.17)],"dark",20,"y",(-1.36,2.16,-8.98))
n=part("driver"); M.blob(n,(-1.36,2.22,-8.38),(.20,.28,.15),"suit"); M.blob(n,(-1.36,2.60,-8.40),(.12,.14,.14),"helmet"); M.blob(n,(-1.36,2.58,-8.49),(.095,.055,.08),"visor")
cyl(B,(-1.5,YT,-6.5),(-1.5,YT+.15,-6.5),.035,"dark",8); cyl(B,(-1.5,YT+.15,-6.5),(-1.45,YT+1.9,-6.3),.012,"dark",6,r2=.004)
# engine house behind the left cab, launch electronics behind the right one
for sg in (-1,1):
    prism(B,[(-6.02,2.02),(-6.02,2.84),(-5.95,2.90),(-4.10,2.90),(-4.0,2.80),(-4.0,2.02)],sg*1.06,sg*1.66,"paint")
    for k in range(9 if sg<0 else 0): box(B,(sg*1.672,2.16+k*.068,-5.0),(.014,.015,.72),"dark",rot((0,0,1),sg*20))
    if sg>0:
        for z in (-5.5,-4.6): box(B,(1.672,2.46,z),(.012,.33,.38),"paint"); box(B,(1.69,2.46,z+.3),(.012,.06,.02),"steel")
    rails(B,sg*1.55,2.90,-5.8,-4.2,.09,4)
cyl(B,(-1.36,2.9,-4.28),(-1.36,3.35,-4.28),.085,"burnt",14); cyl(B,(-1.36,3.35,-4.28),(-1.44,3.47,-4.16),.085,"burnt",14)
lathe(B,[(2.90,.30),(3.00,.29),(3.06,.20),(3.065,.002)],"white",24,"y",(1.36,0,-4.9))            # satellite dome
# tail
prism(B,[(8.62,1.02),(8.62,1.95),(9.66,1.95),(9.66,1.02)],-1.70,1.70,"paint")
for sg in (-1,1):
    box(B,(sg*1.40,1.35,9.68),(.20,.08,.03),"dark"); box(B,(sg*1.47,1.35,9.715),(.10,.055,.008),"redlamp"); box(B,(sg*1.28,1.35,9.715),(.05,.05,.008),"amber")
    prism(B,[(8.70,1.95),(8.80,2.24),(9.30,2.24),(9.42,1.95)],sg*1.10,sg*1.34,"paint"); cyl(B,(sg*1.05,HY,HZ),(sg*1.40,HY,HZ),.12,"steel",18)
    quad(B,(sg*1.12,1.02,9.60),(sg*1.66,1.02,9.60),(sg*1.66,.50,9.62),(sg*1.12,.50,9.62),"rubber",(0,0,1)); quad(B,(sg*1.12,1.02,9.59),(sg*1.66,1.02,9.59),(sg*1.66,.50,9.61),(sg*1.12,.50,9.61),"rubber",(0,0,-1))
# front rest of the container, housings of the hydraulic legs
for z in (-5.9,): 
    for sg in (-1,1): box(B,(sg*.55,1.93,z),(.12,.14,.12),"steel",rot((0,0,1),sg*30))
JZ=(-6.45,-2.06,2.36,6.76)
for z in JZ:
    for sg in (-1,1): lathe(B,[(.78,.13),(.78,.16),(1.72,.16),(1.72,.13)],"paint",16,"y",(sg*.86,0,z))
p=part("jack"); lathe(p,[(.44,.105),(1.6,.105)],"chrome",16,"y"); lathe(p,[(.36,.002),(.36,.30),(.42,.30),(.46,.14)],"steel",20,"y",(0,0,0)); lathe(p,[(.36,.30),(.36,.002)],"dark",20,"y",(0,0,0),(0,-1,0))
# hydraulic erector: barrel and two chrome stages, along +Z from the origin, 3.3 long each
for nme,r,k in (("ram0",.19,"paint"),("ram1",.145,"chrome"),("ram2",.105,"chrome")): part(nme); cyl(nme,(0,0,0),(0,0,3.3),r,k,20); lathe(nme,[(3.18,r+.03),(3.30,r+.03)],"steel",20,"z")
# ------------------------------------------------------------------ cradle and transport-launch container
H=(0,HY,HZ); C=part("cage",H,(1,0,0))
for sg in (-1,1):
    box(C,(sg*.62,2.02,2.9),(.085,.10,6.45),"paint",bev=.02); prism(C,[(8.55,1.86),(8.60,2.24),(9.25,2.24),(9.30,1.86)],sg*.74,sg*1.02,"paint")
for z in np.arange(-3.2,9.0,1.6): box(C,(0,2.02,z),(.62,.06,.07),"paint")
for z in (-3.4,2.0,7.1,8.4):                                                          # saddles
    for sg in (-1,1): box(C,(sg*.66,2.20,z),(.07,.16,.16),"paint",rot((0,0,1),sg*38))
    lathe(C,[(z-.09,CR+.012),(z-.09,CR+.055),(z+.09,CR+.055),(z+.09,CR+.012)],"paint",44,"z",(0,CY,0))
box(C,(0,1.95,5.3),(.30,.10,.22),"steel",bev=.02)
P=part("pod",H,(1,0,0)); F0,F1=-10.35,9.55
pr=[(F0,CR-.03),(F0,CR+.04),(F0+.16,CR+.04),(F0+.18,CR)]
for z in np.linspace(F0+1.9,F1-2.1,9): pr+=[(z-.055,CR),(z-.045,CR+.028),(z+.045,CR+.028),(z+.055,CR)]
lathe(P,pr+[(F1-1.25,CR)],"tube",48,"z",(0,CY,0)); lathe(P,[(F1-1.25,CR),(F1-1.23,CR+.05),(F1-1.02,CR+.05),(F1-1.0,CR-.04),(F1-.45,CR-.10),(F1-.20,CR-.28),(F1-.10,CR-.55),(F1-.09,.002)],"paint",44,"z",(0,CY,0))
lathe(P,[(F0,CR-.03),(F0+4.,CR-.03),(F0+4.,.002)],"bore",40,"z",(0,CY,0),"in")
for sg in (-1,1):
    box(P,(sg*.48,CY+CR*.86,-1.2),(.07,.055,7.2),"paint",rot((0,0,1),-sg*30),bev=.02)                   # cable ducts
    for z in (-7.4,-3.9,2.4): cyl(P,(sg*CR*.98,CY+.02,z-.15),(sg*CR*.98,CY+.02,z+.15),.05,"steel",8); lathe(P,[(sg*(CR-.02),.13),(sg*(CR+.10),.13),(sg*(CR+.12),.09),(sg*(CR+.12),.002)],"steel",16,"x",(0,CY,z+.55))
    box(P,(sg*(CR+.05),CY-.18,7.55),(.09,.20,.42),"paint",bev=.02)
box(P,(0,CY+CR+.03,3.0),(.16,.05,.5),"dark",bev=.02)
L=part("lid",(0,CY+CR,F0),(1,0,0)); lathe(L,[(F0+.02,CR+.055),(F0-.10,CR+.05),(F0-.30,CR-.05),(F0-.55,CR-.27),(F0-.72,CR-.56),(F0-.77,.002)],"paint",44,"z",(0,CY,0)); lathe(L,[(F0,CR),(F0-.25,CR-.2),(F0-.4,.002)],"dark",32,"z",(0,CY,0),(0,0,1))
for k in range(12): t=2*math.pi*k/12; box(L,(math.cos(t)*(CR+.055),CY+math.sin(t)*(CR+.055),F0+.0),(.05,.03,.10),"steel",rot((0,0,1),math.degrees(t)-90))
# ------------------------------------------------------------------ the missile: tail at the origin, nose along -Z, 15.8 long
m=part("missile"); r=.80
lathe(m,[(-.0,.70),(-.55,.74),(-.62,r),(-6.6,r),(-6.62,r+.02),(-6.78,r+.02),(-6.80,r),(-10.6,r),(-10.62,r+.02),(-10.78,r+.02),(-10.80,r-.01),(-11.15,.72),(-13.0,.70),(-13.05,.72),(-13.15,.72),(-13.2,.70),(-14.1,.56),(-14.9,.36),(-15.5,.17),(-15.75,.06),(-15.8,.002)],"tube",40,"z")
lathe(m,[(-.05,.70),(-.05,.002)],"dark",36,"z",(0,0,0),(0,0,1)); lathe(m,[(-.10,.18),(.10,.30),(.36,.44),(.38,.46),(.36,.42),(.10,.27),(-.10,.15),(-.10,.002)],"burnt",32,"z",(0,0,0),"radial")
for k in range(4):
    t=math.radians(45+90*k); u=V3((math.cos(t),math.sin(t),0)); box(m,tuple(u*(r+.05)+V3((0,0,-3.6))),(.09,.05,2.6),"dark",rot((0,0,1),math.degrees(t)-90),bev=.02)
    w=V3((-math.sin(t),math.cos(t),0)); a=[u*r+V3((0,0,-1.35)),u*r+V3((0,0,-.65)),u*.93+V3((0,0,-.68)),u*.93+V3((0,0,-1.25))]
    for s in (-1,1): quad(m,*[tuple(q+w*.03*s) for q in a],"dark",tuple(w*s))
tyre_wheel(R,.29,.55,24,12)
# ==================================================================== paint
LT=(208,206,190)
MK=[("pod","ОРЕШНИК",-.7,4.9,CY+.42,.86,.55,LT),("pod","MONOLITH ARSENAL",5.2,3.2,CY+.18,.34,.8,LT),("door","279",-8.70,.52,2.20,.24,1.3,LT),("body","MONOLITH",-7.1,1.05,2.12,.17,1.6,LT)]
def extra(c,pt,k,X,Y,Z,ax,Ny):
    if pt=="missile" and k=="tube":
        w=np.ones_like(c)*np.array((196,198,192.)); g=np.array((62,74,60.)); s=np.ones(X.shape,bool)
        c=np.where(((Z<-13.15))[...,None],np.array((52,54,54.)),np.where(((Z>-6.7)|((Z<-10.7)&(Z>-13.15)))[...,None],g*np.ones_like(c),w))
        return np.where((np.abs(Z+6.7)<.10)[...,None]|(np.abs(Z+10.7)<.10)[...,None],np.array((168,44,34.)),c)
    if pt=="pod" and k=="tube": c=np.where(((np.abs(Z+9.6)<.06)|(np.abs(Z-7.9)<.06))[...,None],np.array((172,48,36.)),c)
    if pt=="lid" and k=="paint": c=np.where((Z<-10.95)[...,None],np.array((150,44,34.)),c)
    return c
if __name__=="__main__": M.TEX=3072; M.finish("topol",make_painter((74,86,58),(128,120,84),(44,48,40),.62,(.45,.72),(70,82,56),MK,extra),150)
