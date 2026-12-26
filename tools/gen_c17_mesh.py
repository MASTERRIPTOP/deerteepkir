# -*- coding: utf-8 -*-
"""C-17A in metres, full size: length 53, span 51.8, height 16.8. A hold 5.4 wide and 4 high, a ramp and a door that folds up into the tail."""
from jetlib import *
start(23.6,7.4,3072)
B=Body("body",[(0,.08,-4.30,-4.22,-4.40,2,2),(.3,.78,-4.26,-3.55,-4.98,2,2),(.9,1.40,-4.16,-2.86,-5.44,2,2.1),(1.8,1.98,-4.0,-2.12,-5.84,2,2.2),(3.0,2.52,-3.8,-1.30,-6.16,2,2.4),(4.4,2.96,-3.58,-.52,-6.36,2,2.5),(6,3.24,-3.36,-.02,-6.46,2,2.6),(8,3.41,-3.2,.26,-6.51,2,2.6),(10,3.43,-3.1,.33,-6.53,2,2.6),(20,3.43,-3.1,.33,-6.53,2,2.6),(31,3.43,-3.1,.33,-6.50,2,2.6),(34,3.40,-2.75,.33,-5.96,2,2.5),(37,3.20,-2.20,.30,-4.96,2,2.3),(40,2.76,-1.55,.26,-3.76,2,2.2),(43,2.12,-.98,.18,-2.60,2,2),(46,1.34,-.55,.06,-1.55,2,2),(48.2,.60,-.36,-.06,-.88,2,2),(49.3,.10,-.36,-.28,-.46,2,2)],step=1.3,n=24,den=.85)
Body("spine",[(13.6,.6,.06,.24,-.4,2,2),(15.4,1.9,.06,.74,-.4,2,2),(18.5,2.4,.08,1.02,-.4,2,2),(23,2.4,.08,.98,-.4,2,2),(27.5,2.0,.06,.66,-.4,2,2),(31.2,.8,.06,.26,-.4,2,2)],step=1.4,n=14,kinds=("top","top"))
for sg,d in SIDES:                                         # gear fairings, as big as a bus each
    pod("fairing_"+d,[(16.8,2.95,-5.05,.10,.10,.10,2),(17.8,3.15,-5.1,.62,.66,.70,2.2),(19.6,3.40,-5.15,1.05,1.05,1.12,2.5),(22,3.50,-5.2,1.22,1.18,1.26,2.7),(28.6,3.50,-5.2,1.22,1.18,1.26,2.7),(31.2,3.36,-5.1,.92,.90,.96,2.4),(33.2,3.1,-4.8,.46,.46,.46,2),(34.6,2.9,-4.5,.08,.08,.08,2)],n=24,flip=sg,kind="skin",step=1.2)
wing=edges([(0,14.9),(2.8,16.4),(24.7,26.9),(25.3,27.5)],[(0,28.1),(8.8,28.9),(24.7,31.5),(25.3,31.5)]); an=lambda x:.42-.050*x
for sg,d in SIDES:
    lifting("wing",sg,d,wing,0,25.3,[("lef",3.6,24.2,"l",1.35,.60),("flap",3.5,17.4,"t",3.1,2.05),("aileron",17.6,24.2,"t",1.55,1.05)],y=an,tc=lambda x:.132-.0012*x,m=12,dx=2.3,den=.9)
    part("spoil_"+d,P(sg*4.2,an(4.2)+.30,25.5),(13,0,sg*1.45)) ; q=edges([(4.2,25.0),(16.8,27.05)],[(4.2,25.95),(16.8,27.85)]); panel("spoil_"+d,q,[sg*x for x in np.linspace(4.2,16.8,6)],zero,one,3,.05,y=lambda x:an(x)+.40-.013*x)
    w=np.array([[P(sg*(25.25+.55*h/2.8+t*0),an(25.3)+h,s0+(s1-s0)*u) for u in np.linspace(0,1,6)] for h,s0,s1,t in ((0,27.6,31.4,0),(1.0,28.7,31.6,0),(2.0,29.8,31.9,0),(2.75,30.7,32.1,0))])
    for o in (1,-1): grid("wing_"+d,[[(x+o*.05*(1-abs(u-2)/4),y,z) for u,(x,y,z) in enumerate(r)] for r in w],out=(o,0,0),kind="skin")      # winglets
    for i,x in enumerate((7.25,14.35)):                    # F117 on their pylons, far ahead of the wing
        z=wing(x)[0]-4.0; y=an(x)-1.78; nm="nacelle_"+d
        rib=pod(nm,[(z,x,y,1.06,1.06,1.06,2),(z+.35,x,y,1.20,1.20,1.20,2),(z+1.6,x,y,1.26,1.26,1.26,2),(z+3.2,x,y,1.16,1.16,1.16,2),(z+4.7,x,y,.92,.92,.92,2),(z+5.6,x,y,.74,.74,.74,2)],n=30,flip=sg,step=1.2,extra=(z+.12,))
        mouth(nm,rib,z,t=.08,depth=1.2,fan=.3); lathe(nm,[(5.6,.74),(5.62,.67),(5.0,.62)],"hot",28,"z",P(sg*x,y,z)); lathe(nm,[(4.9,.46),(5.8,.42),(6.7,.05)],"metal",18,"z",P(sg*x,y,z)); lathe(nm,[(5.02,.64),(5.02,.02)],"black",20,"z",P(sg*x,y,z),(0,0,1))
        for k in (0,.7,1.4,2.1,2.8,3.5): box(nm,P(sg*x,y+1.22+k*.09-.1,z+2.0+k),(.13,.30,.42),"skin",bev=.04)
        box(nm,P(sg*x,y+1.62,z+5.6),(.11,.30,1.6),"skin",bev=.05)
        part("fan_"+d) if "fan_"+d not in PARTS else 0
    for x in (4.6,9.6,12.2,17.0): lathe("wing_"+d,[(0,.02),(.6,.20),(2.0,.27),(3.6,.18),(4.8,.02)],"skin",10,"z",P(sg*x,an(x)-.46,wing(x)[1]-3.4))
    part("stab_"+d,P(sg*.2,8.92,48.2)); prof=edges([(.1,45.1),(9.9,50.0)],[(.1,49.4),(9.9,52.1)]); panel("stab_"+d,prof,[sg*x for x in (.1,1.6,3.4,5.4,7.6,9.9)],zero,one,9,.09,y=lambda x:8.92-.05*x)
    q=edges([(.1,49.4),(9.8,52.07)],[(.1,51.0),(9.8,53.0)]); part("elevator_"+d,P(sg*.2,8.92,49.45),(9.7,-.0,sg*2.67)); panel("elevator_"+d,q,[sg*x for x in (.14,3.2,6.5,9.8)],zero,one,4,.05,y=lambda x:8.92-.05*x)
    for h0,s0 in ((0,38.4),):                              # the strakes under the tail
        for o in (1,-1): grid("tail",[[P(sg*(1.75+.42*t)+o*.03,-3.05-1.0*t+u*(1.72 if t==0 else 1.55),s0+.75*t+u*4.0) for u in np.linspace(0,1,5)] for t in (0,.5,1)],out=(o,0,0),kind="skin")
fin(0,"",0,.05,0,lambda h:(36.6+.92*h,46.9+.42*h),[0,1.2,2.8,4.6,6.6,8.2,8.9],rud=(.9,8.4,.70),tc=.115,m=11); lathe("tail",[(0,.03),(1.0,.40),(3.0,.50),(5.8,.44),(7.4,.18),(8.1,.02)],"skin",16,"z",P(0,8.92,44.5))
# flight deck: six panes round the front, two small ones over the heads
C=Canopy([(1.95,.40,-1.72),(2.4,1.22,-1.34),(3.1,1.72,-.78),(4.1,1.98,-.22),(5.2,1.90,.12),(6.6,1.35,.20),(7.9,.25,.27)],lambda x,s:B.y(x,s),2.45,glass_end=4.15,n=22,frames=(3.05,3.6),e=.62,sink=.08,name="canopy",slide=P(0,-.5,4))
box("canopy",P(0,-1.09,2.74),(.035,.05,.60),"frame",rot((1,0,0),-38),.01)
j=dict(E=[-.75,round(M.WL-.95,3),round(4.3-M.CG_S,3)]); f=ROOT+"/cockpits.json"; J=json.load(open(f)) if os.path.exists(f) else {}; J["c17"]=j; json.dump(J,open(f,"w"),indent=0,sort_keys=True)
# ------------------------------------------------------------------ the hold
F,R,HW=-5.55,-1.40,2.70; S0,S1=9.4,31.0; h=part("hold")
def wallq(a,b,c,e,k,o,nu=8): grid(h,[[tuple(np.array(a)*(1-t)+np.array(b)*t) for t in np.linspace(0,1,nu)],[tuple(np.array(e)*(1-t)+np.array(c)*t) for t in np.linspace(0,1,nu)]],out=o,kind=k,den=.8)
RW,YS,E1=1.9,-2.35,37.2; wallq(P(-HW,F,S0),P(-HW,F,S1),P(HW,F,S1),P(HW,F,S0),"floor",(0,1,0)); wallq(P(-RW,R,S0),P(-RW,R,E1),P(RW,R,E1),P(RW,R,S0),"holdw",(0,-1,0))
for sg in (-1,1):
    wallq(P(sg*HW,F,S0),P(sg*HW,F,S1),P(sg*HW,YS,S1),P(sg*HW,YS,S0),"holdw",(-sg,0,0)); wallq(P(sg*HW,YS,S0),P(sg*HW,YS,S1),P(sg*RW,R,S1),P(sg*RW,R,S0),"holdw",(-sg,-1,0))
    quad(h,P(sg*HW,F,S1),P(sg*2.5,-4.0,E1),P(sg*2.5,YS,E1),P(sg*HW,YS,S1),"holdw",(-sg,0,0)); quad(h,P(sg*HW,YS,S1),P(sg*2.5,YS,E1),P(sg*RW,R,E1),P(sg*RW,R,S1),"holdw",(-sg,-1,0)); quad(h,P(sg*2.5,-4.0,E1),P(sg*1.75,-2.0,42.6),P(sg*1.75,-1.2,42.6),P(sg*2.5,YS,E1),"holdw",(-sg,0,0))
    [box(h,P(sg*(HW-.20),F+.45,s),(.20,.04,.36),"seat",bev=.02) for s in np.arange(10.6,20.8,.85)]; [box(h,P(sg*(HW-.02),F+.86,s),(.02,.34,.34),"seat",bev=.01) for s in np.arange(10.6,20.8,.85)]; [box(h,P(sg*(HW-.02),-2.6,s),(.03,.04,.34),"lampw") for s in np.arange(11,31,3)]
quad(h,P(-HW,F,S0),P(HW,F,S0),P(HW,YS,S0),P(-HW,YS,S0),"holdw",(0,0,1)); quad(h,P(-HW,YS,S0),P(HW,YS,S0),P(RW,R,S0),P(-RW,R,S0),"holdw",(0,0,1)); quad(h,P(-RW,R,E1),P(RW,R,E1),P(1.5,-.75,42.6),P(-1.5,-.75,42.6),"holdw",(0,-1,0))
for x in (-1.6,-.55,.55,1.6): [box(h,P(x,F+.02,s),(.05,.02,.45),"metal") for s in np.arange(10,30.6,1.4)]      # roller tracks
[box(h,P(x,R-.10,20),(.08,.07,10.2),"metal",bev=.02) for x in (-.9,.9)]
def yb(x,s): return B.y(x,s,False)
SR,SD=37.0,42.4; part("ramp",P(0,F,S1)); hw=lambda s:min(HW,B.half(s)*.90)
RF=lambda s:F+(yb(0,SR)+.16-F)*(s-S1)/(SR-S1); RL=lambda c,s:min(yb(c*hw(s),s),yb(0,s)+.66)-.02                      # a flat deck above, the skin below, cheeks between them
grid("ramp",[[P(c*hw(s),RL(c,s),s) for c in np.linspace(-1,1,9)] for s in np.linspace(S1,SR,8)],out=(0,-1,0),kind="belly")
dw=lambda s:max([x for x in np.linspace(1.2,hw(s),40) if yb(x,s)<RF(s)-.05]+[1.2])
grid("ramp",[[P(c*dw(s),RF(s),s) for c in np.linspace(-1,1,5)] for s in np.linspace(S1,SR,8)],out=(0,1,0),kind="floor")
for sg in (-1,1): grid("ramp",[[P(sg*dw(s),y,s) for y in (min(yb(dw(s),s),RF(s)-.02),RF(s))] for s in np.linspace(S1,SR,8)],out=(sg,0,0),kind="holdw")
[box("ramp",P(x,RF(s)+.02,s),(.05,.02,.45),"metal",rot((1,0,0),-math.degrees(math.atan2(RF(SR)-F,SR-S1)))) for x in (-1.6,-.55,.55,1.6) for s in np.arange(31.8,36.6,1.4)]
part("aftDoor",P(0,yb(0,SD)+.05,SD))
for up,kd in ((-1,"belly"),(1,"holdw")): grid("aftDoor",[[P(c*hw(s),min(yb(c*hw(s),s),yb(0,s)+.86)-(.02 if up<0 else -.06),s) for c in np.linspace(-1,1,9)] for s in np.linspace(SR+.04,SD,7)],out=(0,up,0),kind=kd)
CUT.append((-HW*.95,M.WL-6.9,S1-M.CG_S,HW*.95,M.WL-4.0,SR-M.CG_S,("body",))); CUT.append((-1.80,M.WL-5.4,SR-M.CG_S-.01,1.80,M.WL-2.0,SD-M.CG_S,("body",)))
# ------------------------------------------------------------------ wheels: fourteen of them
nose_gear(5.6,-6.2,R=.51,w=.20,twin=.36,door=.7,L=(-1.0,1.2),body=B,r=.17)
for sg,d in SIDES:
    main_gear(sg,d,3.55,25.2,-5.6,R=.64,w=.23,foot=3.62,r=.22,rows=2,pitch=2.7,twin=.62,brace=1.2)
    for n,z in (("wheelA_"+d,25.25-1.35),("wheelB_"+d,25.25+1.35)): wheel(n,sg*3.62,z,.64,.23)
CUT.append((2.70,0.,22.9-M.CG_S,4.55,1.30,27.6-M.CG_S,("fairing_*","fairing_r"))); CUT.append((-4.55,0.,22.9-M.CG_S,-2.70,1.30,27.6-M.CG_S,("fairing_*","fairing_l")))
CUT.append((-2.76,M.WL-5.62,9.0-M.CG_S,2.76,M.WL-1.0,36.6-M.CG_S,("fairing_l","fairing_r")))            # nothing of them inside the hold
MK=Marks(); s=us_grey((92,98,106)); MK.add(s,"top",(19.6,28.0),4.4,parts=("wing_l",)); MK.add(s,"bottom",(19.6,28.0),4.4,parts=("wing_r",)); MK.add(s,"side",(34.2,-1.7),2.6,parts=("body",)); MK.add(text("U.S. AIR FORCE",(78,84,92)),"side",(12.4,-1.25),6.6,parts=("body",)); MK.add(text("MONOLITH",(236,214,120)),"side",(46.6,7.4),4.2,kinds=("fin",)); MK.add(text("90534",(78,84,92)),"side",(45.6,4.6),2.0,kinds=("fin",)); MK.add(flag(((184,34,46),(238,238,238),(184,34,46),(238,238,238),(184,34,46),(238,238,238),(184,34,46))),"side",(44.9,3.3),1.5,kinds=("fin",)); MK.add(monolith((196,40,44)),"side",(8.4,-1.5),1.3,parts=("body",))
def after(c,g,k,X,Y,Z,ax,Ny,U,V,px):
    p=g["part"]
    if k=="fin": c=np.where(((Y>6.85)&(Y<7.95))[...,None]&(p in("tail","rudder")),np.where((c.sum(-1)>470)[...,None]&(np.abs(c[...,:1]-c[...,2:])>40),c,np.array((38,62,110.))),c)
    if p=="body" and k=="top":
        w=(np.abs(Y+1.35)<.16)&(np.abs((Z/5.2)%1-.5)<.03)&(Z>10)&(Z<33); c=np.where(w[...,None],np.array((34,42,50.)),c)
        n=(np.abs(Z-4.75)<.24)&(np.abs(ax-.72)<.30)&(Ny>.3); c=np.where(n[...,None],np.array((34,44,52.)),c)     # eyebrow panes
        q=((np.abs(Z-9.0)<.02)|(np.abs(Z-10.0)<.02))&(Y<-2.4)&(Y>-4.6)|((np.abs(Y+2.4)<.02)|(np.abs(Y+4.6)<.02))&(np.abs(Z-9.5)<.5); c=np.where(q[...,None],c*.6,c)
    return c
done("c17",painter((150,156,161),(150,156,161),lines=tuple(np.arange(1.8,48,2.1)),butts=(1.4,3.0,5,8,11.6,14.5,18,21,24),fin_lines=(.9,2.6,4.4,6.2,8.2),marks=MK,flat=dict(glassd=(44,56,66),floor=(92,96,98),holdw=(172,176,174),lampw=(250,244,214),seat=(150,52,40),frame=(70,76,82),gun=(50,52,54)),glass=((30,40,48),(76,94,106)),after=after,dark=.80,edge=.80,wear=.55),glass_alpha=140)
cut("c17")
