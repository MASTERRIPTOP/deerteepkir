# -*- coding: utf-8 -*-
"""Il-76MD in metres, full size: length 46.6, span 50.5, height 14.76. A hold one can drive into: ramp and clamshell doors at the back, room for two tanks."""
from jetlib import *
start(21.6,6.0,3072)
B=Body("body",[(0,.10,-2.80,-2.70,-2.90,2,2),(.25,.50,-2.78,-2.30,-3.22,2,2),(.8,.98,-2.74,-1.72,-3.66,2,2),(1.7,1.46,-2.66,-1.14,-4.08,2,2),(3.0,1.92,-2.54,-.52,-4.42,2,2),(4.6,2.24,-2.44,-.10,-4.66,2,2),(6.5,2.40,-2.38,.04,-4.78,2,2),(9,2.42,-2.36,.06,-4.80,2,2),(20,2.42,-2.36,.06,-4.80,2,2),(29,2.42,-2.36,.06,-4.76,2,2),(32,2.38,-2.20,.06,-4.40,2,2),(35,2.22,-1.86,.05,-3.66,2,2),(38,1.88,-1.40,.02,-2.76,2,2),(41,1.42,-.98,-.02,-1.94,2,2),(43.6,1.02,-.72,-.08,-1.38,2,2),(45.4,.74,-.62,-.12,-1.14,2,2),(46.3,.58,-.62,-.20,-1.06,2,2)],step=1.3,n=22,den=.9)
grid("body",[[P(math.cos(a)*r,-.62+math.sin(a)*r*.74,46.3) for a in np.linspace(0,2*math.pi,21)[:-1]] for r in (.58,.02)],True,"skin",(0,0,1))
# gunner at the very end
box("body",P(0,-.42,46.35),(.44,.34,.34),"skin",bev=.12); quad("body",*[P(x,y,46.70) for x,y in ((-.34,-.18),(.34,-.18),(.34,-.50),(-.34,-.50))],"glassd",(0,0,1)); blob("body",(0,-.92,46.45),(.26,.24,.34),"skin",12,8); [tube("body",(x,-.92,46.6),(x,-.92,47.5),.035,"gun") for x in (-.12,.12)]
Body("spine",[(12.2,.6,-.12,.02,-.6,2,2),(14,1.5,-.12,.52,-.6,2,2),(17,1.9,-.10,.78,-.6,2,2),(22,1.85,-.10,.72,-.6,2,2),(26,1.5,-.12,.42,-.6,2,2),(29.5,.7,-.12,.05,-.6,2,2)],step=1.4,n=14,kinds=("top","top"))
for sg,d in SIDES:                                         # gear fairings
    pod("fairing_"+d,[(16.2,1.95,-4.05,.10,.10,.10,2),(17.2,2.15,-4.05,.62,.58,.62,2.2),(19,2.28,-4.05,.86,.80,.86,2.4),(23,2.30,-4.05,.90,.84,.88,2.4),(26,2.24,-4.05,.80,.74,.78,2.3),(28.2,2.10,-4.05,.48,.45,.45,2),(29.6,1.95,-4.05,.08,.08,.08,2)],n=22,flip=sg,kind="skin",step=1.2)
wing=edges([(0,14.7),(24.6,26.17),(25.25,26.9)],[(0,23.4),(8.6,24.5),(24.6,29.35),(25.25,29.3)]); an=lambda x:.30-.052*x; st=edges([(.1,41.9),(8.7,46.75)],[(.1,47.55),(8.7,49.25)])
for sg,d in SIDES:
    lifting("wing",sg,d,wing,0,25.25,[("lef",2.8,24.3,"l",1.25,.52),("flap",2.7,11.6,"t",2.5,2.05),("spoil",11.7,17.9,"t",2.0,1.55),("aileron",18.1,24.3,"t",1.5,1.0)],y=an,tc=lambda x:.128-.0011*x,m=12,dx=2.3,den=.9)
    for i,x in enumerate((6.35,10.75)):                    # D-30KP on their pylons
        z=wing(x)[0]-3.2; y=an(x)-1.72; nm="nacelle_"+d
        rib=pod(nm,[(z,x,y,.80,.80,.80,2),(z+.35,x,y,.93,.93,.93,2),(z+1.6,x,y,.97,.97,.97,2),(z+3.4,x,y,.90,.90,.90,2),(z+4.9,x,y,.72,.72,.72,2),(z+5.6,x,y,.60,.60,.60,2)],n=26,flip=sg,step=1.2,extra=(z+.12,))
        mouth(nm,rib,z,t=.07,depth=1.3,fan=.3); lathe(nm,[(5.6,.60),(5.62,.54),(5.0,.50)],"hot",26,"z",P(sg*x,y,z)); lathe(nm,[(4.9,.40),(5.7,.36),(6.5,.05)],"metal",18,"z",P(sg*x,y,z)); lathe(nm,[(5.02,.52),(5.02,.02)],"black",20,"z",P(sg*x,y,z),(0,0,1))
        box(nm,P(sg*x,y+1.12,z+2.9),(.10,.42,2.0),"skin",bev=.05); box(nm,P(sg*x,y+1.38,z+4.3),(.09,.22,1.6),"skin",bev=.05)
        part("fan_"+d) if "fan_"+d not in PARTS else 0
    for x in (4.6,8.6,13.2,16.4): lathe("wing_"+d,[(0,.02),(.5,.16),(1.6,.20),(2.8,.14),(3.6,.02)],"skin",10,"z",P(sg*x,an(x)-.36,wing(x)[1]-2.4))
    part("stab_"+d,P(sg*.2,8.62,45.4)); panel("stab_"+d,edges([(.1,41.9),(8.7,46.75)],[(.1,46.2),(8.7,48.4)]),[sg*x for x in (.1,1.5,3.2,5.0,6.9,8.7)],zero,one,9,.085,y=lambda x:8.62)
    q=edges([(.1,46.2),(8.6,48.37)],[(.1,47.7),(8.6,49.25)]); part("elevator_"+d,P(sg*.2,8.62,46.25),(8.5,0,sg*2.17) if sg>0 else (8.5,0,-2.17)); panel("elevator_"+d,q,[sg*x for x in (.14,3,6,8.55)],zero,one,4,.05,y=lambda x:8.62)
fin(0,"",0,-.05,0,lambda h:(35.6+.80*h,44.9+.32*h),[0,1.2,2.8,4.6,6.4,7.9,8.6],rud=(.9,8.2,.70),tc=.10,m=11); lathe("tail",[(0,.03),(.9,.34),(2.6,.42),(5.2,.38),(6.6,.16),(7.2,.02)],"skin",14,"z",P(0,8.62,41.2))
# flight deck above, navigator's glass below
C=Canopy([(2.0,.18,-.86),(2.5,.86,-.40),(3.1,1.30,.05),(3.8,1.52,.36),(4.6,1.52,.46),(5.8,1.2,.36),(7.4,.6,.16),(8.4,.12,.05)],lambda x,s:B.y(x,s),2.05,glass_end=3.95,n=20,frames=(2.65,3.3),e=.62,sink=.08,name="canopy",slide=P(0,-.5,4))
box("canopy",P(0,.02,2.92),(.035,.04,.62),"frame",rot((1,0,0),-38),.01)
j=dict(E=[-.62,round(M.WL-.20,3),round(3.85-M.CG_S,3)]); f=ROOT+"/cockpits.json"; J=json.load(open(f)) if os.path.exists(f) else {}; J["il76"]=j; json.dump(J,open(f,"w"),indent=0,sort_keys=True)
lathe("body",[(0,.05),(.10,.34),(.5,.52),(1.6,.56),(2.4,.44),(3.2,.05)],"belly",16,"z",P(0,-4.42,3.4))                          # the radar under the chin
# ------------------------------------------------------------------ the hold
F,R,HW=-3.86,-.42,1.86; S0,S1=9.4,31.6; h=part("hold")
def wallq(a,b,c,e,k,o,nu=8): grid(h,[[tuple(np.array(a)*(1-t)+np.array(b)*t) for t in np.linspace(0,1,nu)],[tuple(np.array(e)*(1-t)+np.array(c)*t) for t in np.linspace(0,1,nu)]],out=o,kind=k,den=.8)
wallq(P(-HW,F,S0),P(-HW,F,S1),P(HW,F,S1),P(HW,F,S0),"floor",(0,1,0)); RW,YS=1.22,-1.20; wallq(P(-RW,R,S0),P(-RW,R,36),P(RW,R,36),P(RW,R,S0),"holdw",(0,-1,0))
for sg in (-1,1): wallq(P(sg*HW,F,S0),P(sg*HW,F,S1),P(sg*HW,YS,S1),P(sg*HW,YS,S0),"holdw",(-sg,0,0)); wallq(P(sg*HW,YS,S0),P(sg*HW,YS,S1),P(sg*RW,R,S1),P(sg*RW,R,S0),"holdw",(-sg,-1,0)); quad(h,P(sg*HW,F,S1),P(sg*1.5,-2.6,36),P(sg*1.5,YS,36),P(sg*HW,YS,S1),"holdw",(-sg,0,0)); quad(h,P(sg*HW,YS,S1),P(sg*1.5,YS,36),P(sg*RW*.8,R,36),P(sg*RW,R,S1),"holdw",(-sg,-1,0)); [box(h,P(sg*(HW-.18),F+.45,s),(.18,.04,.55),"seat",bev=.02) for s in np.arange(10.6,24,1.3)]; [box(h,P(sg*(HW-.02),-1.9,s),(.03,.03,.28),"lampw") for s in np.arange(11,31,4)]
quad(h,P(-HW,F,S0),P(HW,F,S0),P(HW,YS,S0),P(-HW,YS,S0),"holdw",(0,0,1)); quad(h,P(-HW,YS,S0),P(HW,YS,S0),P(RW,R,S0),P(-RW,R,S0),"holdw",(0,0,1))
quad(h,P(-1.5,R-.25,36),P(1.5,R-.25,36),P(1.1,-1.35,41.3),P(-1.1,-1.35,41.3),"holdw",(0,-1,0))
for x in (-.9,.9): [box(h,P(x,F+.02,s),(.12,.025,.45),"metal") for s in np.arange(10,31,1.4)]
box(h,P(0,R-.10,20),(.10,.08,9.5),"metal",bev=.02)
def yb(x,s): return B.y(x,s,False)
SR,SD=36.2,41.4                                                                                                   # ramp to here, doors to there
part("ramp",P(0,F,S1)); hw=lambda s:min(HW,B.half(s)*.93)
for up,kd in ((-1,"belly"),(1,"floor")): grid("ramp",[[P(c*hw(s),min(yb(c*hw(s),s),yb(0,s)+.62)-(.02 if up<0 else -.10),s) for c in np.linspace(-1,1,9)] for s in np.linspace(S1,SR,7)],out=(0,up,0),kind=kd)
for sg,d in SIDES:
    part("cargoDoor_"+d,P(sg*hw(38.6),yb(hw(38.6),38.6),38.6),(0,0,sg))
    for up,kd in ((-1,"belly"),(1,"holdw")): grid("cargoDoor_"+d,[[P(sg*c*hw(s),yb(c*hw(s),s)-(.02 if up<0 else -.05),s) for c in np.linspace(.01,1,6)] for s in np.linspace(SR+.03,SD,7)],out=(0,up,0),kind=kd)
CUT.append((-HW*.93,M.WL-4.95,S1-M.CG_S,HW*.93,M.WL-1.05,SR-M.CG_S,("body",))); CUT.append((-1.30,M.WL-3.9,SR-M.CG_S-.01,1.30,M.WL-1.05,SD-M.CG_S,("body",)))
# ------------------------------------------------------------------ wheels: twenty of them
nose_gear(6.6,-4.5,R=.55,w=.20,twin=.36,door=.7,L=(-1.0,1.2),body=B,r=.16)
for sg,d in SIDES: main_gear(sg,d,1.95,22.6,-4.35,R=.65,w=.24,foot=2.30,door=(1.4,2.9,20.6,25.2,-4.86),r=.2,rows=2,pitch=2.2,twin=.44,brace=1.2)
MK=Marks(); s=ru_star(); MK.add(s,"top",(20.6,26.8),2.3,parts=("wing_*",)); MK.add(s,"bottom",(20.6,26.8),2.3,parts=("wing_*",)); MK.add(s,"side",(42.4,3.6),2.6,kinds=("fin",),h=2.6); MK.add(text("ВВС РОССИИ",(34,54,120)),"side",(11.6,-1.02),3.9,parts=("body",)); MK.add(flag(((236,236,236),(40,70,160),(200,34,40))),"side",(44.2,6.6),1.9,kinds=("fin",)); MK.add(monolith((196,40,44)),"side",(8.2,-1.4),1.3,parts=("body",)); MK.add(text("RF-76552",(34,40,54)),"side",(41.0,1.5),2.2,kinds=("fin",))
def after(c,g,k,X,Y,Z,ax,Ny,U,V,px):
    p=g["part"]
    if p=="body" and k in("top","belly"):
        c=np.where(((Y<-2.62)&(Y>-2.70)&(Z>3))[...,None],np.array((44,62,120.)),c)                                 # the thin line along the side
        w=(np.abs(Y+1.55)<.17)&(np.abs((Z*.5)%1-.5)<.085)&(Z>10)&(Z<30); c=np.where(w[...,None],np.array((34,42,50.)),c)
        n=(Z>.35)&(Z<2.5)&(Y<-2.75)&(Y>-3.95); b=(np.abs((np.arctan2(X,-(Y+2.7))*2.6)%1-.5)<.40)&(np.abs((Z*1.45)%1-.5)<.42); c=np.where((n&b)[...,None],np.array((40,52,62.)),c)
    return c
done("il76",painter((206,210,212),(176,182,188),lines=tuple(np.arange(1.6,46,2.0)),butts=(1.2,2.7,5,8,11.6,14.5,18,21,24),fin_lines=(.9,2.6,4.4,6.2,8.2),marks=MK,flat=dict(glassd=(44,56,66),floor=(98,102,100),holdw=(150,158,152),lampw=(250,244,214),seat=(150,60,44),frame=(120,126,130),gun=(50,52,54)),glass=((34,44,52),(84,102,114)),after=after,dark=.78,edge=.78,wear=.5,split=-2.7),glass_alpha=140)
cut("il76")
