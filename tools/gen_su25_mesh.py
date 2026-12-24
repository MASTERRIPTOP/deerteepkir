# -*- coding: utf-8 -*-
"""Su-25SM in metres: length 15.5 with the probes, span 14.36, height 4.8. A bathtub of titanium between two engines, ten pylons, air brakes at the wing tips."""
from jetlib import *
start(7.45,2.35)
B=Body("body",[(0,.24,-.30,-.10,-.50,3,3),(.35,.33,-.28,.02,-.60,3,3),(1.0,.44,-.24,.18,-.74,2.9,3.2),(1.8,.53,-.18,.34,-.86,2.8,3.6),(2.8,.58,-.12,.46,-.94,2.6,4),(4.0,.62,-.08,.60,-.98,2.4,4.4),(5.2,.66,-.06,.84,-.98,2.2,4.4),(6.8,.68,-.04,.80,-.96,2.2,4),(8.6,.64,.0,.68,-.84,2.2,3.4),(10.4,.52,.06,.58,-.60,2.2,2.8),(12.2,.38,.14,.54,-.30,2.1,2.4),(13.8,.24,.22,.48,-.02,2,2),(14.6,.13,.26,.40,.12,2,2)],step=.65,n=16)
grid("body",[[P(math.copysign(1,c)*.0+c*.24,.0,0) for c in (-1,0,1)]]*0 or [[P(-.20,-.08,-.015),P(.20,-.08,-.015)],[P(-.20,-.50,.10),P(.20,-.50,.10)]],out=(0,-.2,-1),kind="black")       # slanted window of the laser
box("body",P(0,-.30,.02),(.25,.21,.03),"skin",rot((1,0,0),-14),.02)
for sg,d in SIDES:
    tube("body",(sg*.16,.0,.05),(sg*.20,.05,-1.15 if sg<0 else -.75),.022,"metal")
    rib=pod("nacelle_"+d,[(4.35,1.02,-.24,.40,.52,.50,2.4),(5.2,1.04,-.26,.46,.58,.56,2.3),(6.8,1.06,-.28,.50,.60,.58,2.2),(8.6,1.05,-.30,.50,.56,.56,2.1),(10.2,1.0,-.34,.47,.50,.50,2),(11.6,.94,-.40,.41,.43,.43,2)],n=26,flip=sg,rake=lambda u,v:-.14*v-.10*u,fade=1.0,extra=(4.55,)); mouth("nacelle_"+d,rib,4.35,t=.05,depth=1.5,fan=.3)
    nozzle(d,sg*.94,-.42,11.5,.75,.40,.33,flame=False,ser=0,col="nozzle")
wing=edges([(1.2,5.35),(4.0,6.25),(4.02,6.12),(7.0,7.08)],[(1.2,8.75),(7.0,8.52)]); st=edges([(.10,11.75),(2.33,12.85)],[(.10,13.45),(2.33,13.75)]); dih=lambda x:.18-.045*max(0,x-1.2)
for sg,d in SIDES:
    lifting("wing",sg,d,wing,.9,6.85,[("lef",1.45,3.95,"l",.45,.40),("levcon",4.1,6.75,"l",.38,.26),("flap",1.4,4.35,"t",.95,.72),("aileron",4.40,6.75,"t",.70,.44)],y=dih,tc=.095,m=12,dx=1.1)
    # air-brake pods at the tips
    y=dih(6.95); lathe("wing_"+d,[(0,.01),(.12,.10),(.35,.17),(.8,.20),(2.0,.20),(2.7,.13),(3.0,.03)],"skin",16,"z",P(sg*7.0,y,6.45)); blob("wing_"+d,(sg*7.0,y,6.50),(.075,.075,.09),"lamp_r" if sg<0 else "lamp_g",10,6); slab("wing_"+d,(sg*7.0,y-.24,6.95),(.05,.06,.10),"lamp")
    part("stab_"+d,P(sg*.2,.62,12.75)); panel("stab_"+d,st,[sg*x for x in (.10,.5,1.0,1.6,2.33)],zero,one,9,.07,y=lambda x:.60+.085*x)
    # five pylons a side: Vikhr-like guided missiles, rocket pods, bombs, and a small missile for self-defence
    for j,(x,w) in enumerate(((1.95,"b"),(2.85,"r"),(3.75,"k"),(4.65,"r"),(5.55,"m"))):
        z=wing(x)[0]; yy=dih(x)-.36; pylon("wing_"+d,sg*x,dih(x)-.19,z+.85,.15,1.5,.05)
        if w=="r": rocket_pod("wing_"+d,sg*x,yy-.24,z-.15,1.85,.22)
        elif w=="b": n="st2_%d"%(0 if sg<0 else 1); missile(n,sg*x,yy-.16,z-.2,2.2,.16,((.78,.16,.40,.12),),"bomb",tip=.6)
        elif w=="k": n="st1_%d"%(0 if sg<0 else 1); missile(n,sg*x,yy-.10,z-.9,3.9,.14,((.16,.16,.26,.14),(.70,.30,.75,.45)),"msl")
        else: missile("st1_%d"%(2+(0 if sg<0 else 1)),sg*x,yy-.02,z-.2,2.1,.06,((.18,.11,.14,.06),(.86,.17,.26,.12)),"msl")
fin(0,"",0,.42,0,lambda h:(9.95+.98*h,13.35+.30*h),[0,.4,1.0,1.6,2.05,2.15],rud=(.35,2.0,.70),tc=.075)
surface("body",[(tuple(np.array(P(0,.52,0))+np.array((0,h,8.5+2.4*h))),1.9-1.2*h,(1.,0,0)) for h in (0,.25,.5)],0,1,6,"fin","fin",tc=.05)
Body("spine",[(4.3,.40,.45,1.22,.4,2.2,2),(5.0,.42,.48,1.20,.4,2.2,2),(6.5,.38,.50,1.05,.4,2.2,2),(8.5,.30,.50,.84,.4,2.2,2),(11,.2,.40,.62,.3,2,2)],step=.9,n=10,kinds=("top","top"))
C=Canopy([(1.95,.12,.38),(2.2,.34,.62),(2.6,.42,.98),(3.0,.44,1.22),(3.5,.44,1.32),(4.0,.43,1.30),(4.5,.41,1.24)],lambda x,s:B.y(x,s),2.72,glass_end=4.15,slide=P(.42,.50,3.4),n=16,e=.62,fr=.06)
PARTS["canopy"]["axis"]=[0.,0.,1.]
C.cockpit("su25",3.40,.98,4.2,ru=True,lay=None,wall="cockpit",throttles=2,side=False,hudy=True)
box("canopy",P(0,1.27,3.08),(.05,.035,.14),"dark",bev=.015)
box("body",P(-.28,-.92,1.95),(.10,.10,.55),"skin",rot((0,0,1),180),.04); [tube("body",(-.28+x,-1.0,1.4),(-.28+x,-1.0,.72),.028,"gun") for x in (-.045,.045)]
nose_gear(3.45,-.86,R=.33,w=.14,twin=0,door=.24,L=(-1.2,.3),body=B,lean=.1)
for sg,d in SIDES: main_gear(sg,d,.92,8.15,-.62,R=.42,w=.17,foot=1.24,door=(.42,.98,7.55,9.0,-.98),brace=-.8)
MK=Marks(); s=ru_star(); MK.add(s,"top",(5.1,7.75),.95,parts=("wing_*","aileron_*")); MK.add(s,"bottom",(5.1,7.75),.95,parts=("wing_*",)); MK.add(s,"side",(12.35,1.42),.86,kinds=("fin",)); MK.add(text("07",(224,60,48),stroke=5,edge=(236,236,236)),"side",(1.55,-.24),.62,parts=("body",)); MK.add(text("ГРАЧ",(226,206,70)),"side",(3.1,-.62),.85,parts=("body",))
A,B_,D=(112,118,84),(66,84,58),(128,104,74)
def camo(X,Y,Z,Ny,p,k):
    if k=="belly": return np.ones(X.shape+(3,))*np.array((134,160,178.))
    n=noise3(X,Z+Y*.8,7.2,41); m=noise3(X+3,Z*1.1,6.1,42); c=np.where((n>.10)[...,None],np.array(B_,float),np.where((m>.12)[...,None],np.array(D,float),np.array(A,float)))
    if k in("skin","nac"): q=np.clip((-.55-Y)*9+.5,0,1)[...,None]; c=c*(1-q)+np.array((134,160,178.))*q
    return c
done("su25",painter(A,(134,160,178),lines=(1.1,2.1,3.2,4.5,5.8,7.2,8.6,10.0,11.4,12.8),butts=(1.6,2.4,3.3,4.2,5.1,6.0),fin_lines=(1.0,1.9),marks=MK,camo=camo,glass=((74,92,84),(140,162,150)),hot=11.0,nbutt=4,nozzle=((120,112,104),(70,62,58)),edge=.75),glass_alpha=96)
