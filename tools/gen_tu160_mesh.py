# -*- coding: utf-8 -*-
"""Tu-160M "White Swan" in metres, full size: length 54.1, span 55.7 with the wings forward and 38 swept, height 13.1. Outer wings turn about a pivot, twelve cruise missiles on two drums."""
from jetlib import *
start(28.4,4.7,3072)
B=Body("body",[(0,.04,-1.30,-1.25,-1.35,2,2),(.5,.30,-1.24,-.96,-1.52,2,2),(1.5,.66,-1.08,-.52,-1.68,2,2),(3,1.0,-.82,.08,-1.76,2,2.1),(4.6,1.24,-.58,.60,-1.80,2,2.2),(6.2,1.40,-.38,1.02,-1.80,2,2.3),(8,1.50,-.22,1.36,-1.78,2,2.4),(11,1.62,-.08,1.50,-1.74,2.1,2.7),(16,1.78,.04,1.52,-1.70,2.1,3),(22,1.90,.06,1.48,-1.66,2.1,3.2),(29,1.90,.08,1.42,-1.60,2.1,3.2),(34,1.75,.10,1.36,-1.40,2.1,3),(39,1.45,.18,1.30,-1.02,2.1,2.7),(44,1.05,.34,1.22,-.52,2,2.3),(49,.62,.54,1.08,-.02,2,2),(53,.26,.70,.92,.44,2,2),(54.1,.05,.74,.78,.70,2,2)],step=1.5,n=18,den=.9)
glove=edges([(1.2,8.6),(1.75,11.6),(2.6,15.0),(4.2,18.9),(6.9,24.6),(7.3,26.2)],[(1.2,38.6),(4.2,36.6),(7.3,33.8)])
wing=edges([(6.2,25.35),(27.85,33.25)],[(6.2,33.0),(27.85,35.70)]); st=edges([(.2,43.6),(6.65,48.6)],[(.2,48.9),(6.65,50.9)])
for sg,d in SIDES:
    part("wing_"+d); panel("wing_"+d,glove,[sg*x for x in (1.2,1.5,1.75,2.1,2.6,3.3,4.2,5.2,6.2,6.9,7.3)],zero,one,16,lambda x:.052,y=lambda x:.05-.012*x,den=.9)
    # ---------------------------------------- the part that swings, with everything on it
    PIV=P(sg*6.35,-.02,29.3); part("swing_"+d,PIV,(0,-sg,0)); Y=lambda x:-.02-.010*(x-6.2)
    lifting("swing",sg,d,wing,6.2,27.5,[("lef",8.0,26.8,"l",1.05,.46),("flap",8.3,20.6,"t",1.85,1.05),("aileron",20.7,26.6,"t",1.00,.62)],y=Y,tc=lambda x:.098-.0012*x,m=12,dx=2.3,den=.9)
    panel("swing_"+d,edges([(27.5,33.12),(27.85,33.6)],[(27.5,35.66),(27.85,35.4)]),[sg*x for x in (27.5,27.7,27.85)],zero,one,8,.05,y=Y)
    a=[(6.35,29.3)]; grid("wing_"+d,[[P(sg*(6.35+math.cos(t)*r),.02,29.3+math.sin(t)*r) for t in np.linspace(0,2*math.pi,25)[:-1]] for r in (1.05,.01)],True,"metal",(0,1,0))
    # ---------------------------------------- a pair of NK-32 in one box
    rib=pod("nacelle_"+d,[(21.6,4.05,-1.02,1.55,.72,.74,8),(23.5,4.05,-1.02,1.62,.80,.80,8),(27,4.10,-.98,1.70,.86,.84,7),(31,4.12,-.92,1.76,.88,.86,5.5),(34.5,4.12,-.84,1.76,.84,.84,4.2),(37.2,4.12,-.78,1.70,.80,.80,3.6)],n=40,step=1.4,flip=sg,rake=lambda u,v:-.55*v,fade=1.9,extra=(21.9,22.4),den=.9)
    grid("nacelle_"+d,[rib(21.6),rib(21.6,.06)],True,"lip",(0,0,-1)); grid("nacelle_"+d,[rib(21.6+q*4,.06+q*.1) for q in (0,.1,.3,.6,1)],True,"duct","in",.4); quad("nacelle_"+d,P(sg*2.5,-.2,25.3),P(sg*5.7,-.2,25.3),P(sg*5.7,-1.9,25.3),P(sg*2.5,-1.9,25.3),"black",(0,0,-1))
    box("nacelle_"+d,P(sg*4.05,-1.02,23.3),(.10,.72,1.75),"skin",bev=.02)
    for i,x in enumerate((3.24,5.0)): nozzle(d+str(i),sg*x,-.78,37.0,2.35,.82,.62,name="nozzle",len_=7.5,flame=True,n=26)
    # tail
    part("stab_"+d,P(sg*.25,4.10,47.4)); panel("stab_"+d,st,[sg*x for x in (.2,1.2,2.4,3.8,5.2,6.65)],zero,one,10,.055,y=lambda x:4.10)
low=lambda h:(37.6+1.45*h,48.4+.30*h); up=lambda h:(41.85+.95*h,49.25+.34*h)
fin(0,"",0,.95,0,low,[0,.6,1.3,2.2,3.0],tc=.07); fin(0,"",0,4.02,0,up,[0,.8,1.7,2.7,3.6,4.35],tc=.055,name="rudder",pivot=47.3); lathe("tail",[(0,.02),(.8,.24),(2.6,.34),(5.6,.30),(7.4,.12),(8,.01)],"skin",12,"z",P(0,4.05,42.9))
C=Canopy([(4.15,.12,.50),(4.6,.58,.86),(5.2,.86,1.24),(5.9,.99,1.52),(6.7,1.03,1.68),(7.8,.98,1.72),(9.2,.78,1.66),(10.8,.40,1.56),(11.6,.10,1.50)],lambda x,s:B.y(x,s),4.2,glass_end=6.75,n=20,frames=(5.05,5.95),e=.70,sink=.06,name="canopy",slide=P(0,1,7))
box("canopy",P(0,1.40,5.30),(.03,.035,.62),"frame",rot((1,0,0),-33),.01)
j=dict(E=[-.55,round(M.WL+1.03,3),round(5.95-M.CG_S,3)]); f=ROOT+"/cockpits.json"; J=json.load(open(f)) if os.path.exists(f) else {}; J["tu160"]=j; json.dump(J,open(f,"w"),indent=0,sort_keys=True)
tube("body",(0,-1.3,.1),(0,-1.36,-1.5),.035,"metal"); [tube("body",(sg*1.28,-.35,5.2),(sg*1.55,-.38,4.75),.02,"metal") for sg in (-1,1)]
# ------------------------------------------------------------------ gear and bays
nose_gear(12.4,-1.45,R=.54,w=.20,twin=.32,door=.55,L=(-1.2,2.4),body=B,r=.17,lean=.1)
for sg,d in SIDES: main_gear(sg,d,2.55,30.3,-.95,R=.63,w=.22,foot=2.72,door=(1.92,3.45,28.0,32.6,-1.62),r=.22,rows=3,pitch=1.30,twin=.42,brace=2.2)
for s0,s1,k0 in ((14.2,20.9,0),(21.9,28.6,6)):
    bay(B,s0,s1,.98,1.55); n="bay"; cyl(n,P(0,-1.0,s0+.1),P(0,-1.0,s1-.1),.16,"metal",12)
    for i in range(6): a=math.radians(60*i+30); missile("st1_%d"%(k0+i),math.cos(a)*.52,-1.0+math.sin(a)*.50,s0+.25,6.1,.26,((.80,.05,.55,.2),),"cruise",16,.30)
MK=Marks(); s=ru_star(); MK.add(s,"top",(22.6,33.4),2.3,parts=("swing_*",)); MK.add(s,"bottom",(22.6,33.4),2.3,parts=("swing_*",)); MK.add(s,"side",(48.4,2.1),1.9,kinds=("fin",),parts=("rudder","tail"),h=1.9)
MK.add(text("18",(196,34,40)),"side",(13.6,-.70),1.35,parts=("body",)); MK.add(text("БЕЛЫЙ ЛЕБЕДЬ",(52,60,78)),"side",(9.9,.16),3.0,parts=("body",)); MK.add(flag(((236,236,236),(40,70,160),(200,34,40))),"side",(46.2,2.35),1.25,kinds=("fin",)); MK.add(monolith((190,40,44)),"side",(17.8,.35),1.0,parts=("body",))
def after(c,g,k,X,Y,Z,ax,Ny,U,V,px):
    p=g["part"]
    if p.startswith("nacelle"): q=np.clip((Z-35.6)/1.4,0,1)[...,None]; c=c*(1-q)+np.array((128,122,114.))*q
    if p=="body" and k in("top","belly"): q=(np.abs(Y+.36+.02*Z)<.05)&(Z>3)&(Z<12); c=np.where(q[...,None],c*.72,c)
    return c
done("tu160",painter((226,228,228),(208,212,214),lines=tuple(np.arange(2.6,53,1.9)),butts=(.8,1.6,2.8,4.4,5.8,8,10.4,12.8,15.2,17.6,20.6,23.6,26),fin_lines=(1.9,3.0,4.5,6.0,7.2),marks=MK,nose=(2.6,(196,200,202)),flat=dict(cruise=(158,166,166),frame=(150,154,158),dark=(52,56,62)),glass=((30,38,46),(70,86,98)),hot=60,after=after,dark=.80,edge=.80,wear=.35,nozzle=((96,90,86),(58,52,50))),glass_alpha=150)
cut("tu160")
