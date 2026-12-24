# -*- coding: utf-8 -*-
"""Small missile ship of project 22800 "Karakurt": 67 by 11 m, eight Kalibr in upright silos, a faceted 76 mm gun, Pantsir-M at the stern."""
from shiplib import *
setup(34.0)
H=Hull("body",[(0,.10,5.6,.02,.6,1.6),(2.5,1.30,5.45,.30,2.0,1.6),(6,2.75,5.1,.95,2.7,1.7),(11,4.20,4.6,2.15,3.1,1.9),(18,5.15,3.9,3.75,3.3,2.2),(27,5.50,3.3,4.75,3.3,2.6),(38,5.50,3.0,5.05,3.2,2.9),(50,5.35,2.9,4.95,2.9,3.1),(60,5.05,2.85,4.70,2.4,3.3),(67,4.70,2.85,4.40,1.9,3.5)],step=2.6)
for sg in (-1,1): grid("body",[[Pt(sg*(H.half(s)-.02),H.deck(s)+q*(1.0 if s<12 else max(.05,1-(s-12)/7)),s) for q in (0,1)] for s in np.linspace(.4,19,12)],out=(sg,0,0),kind="side"); grid("body",[[Pt(sg*(H.half(s)-.10),H.deck(s)+q*(1.0 if s<12 else max(.05,1-(s-12)/7)),s) for q in (0,1)] for s in np.linspace(.8,19,12)],out=(-sg,0,0),kind="house")
D=H.deck
# ------------------------------------------------------------------ houses: a pyramid with the four radar faces
house("body",D(24)-.2,6.4,(4.5,5.0,19.5,46.0),(4.0,4.5,21.0,45.0),roof="deck"); house("body",6.35,9.3,(3.9,4.0,21.4,33.0),(3.3,3.4,22.8,32.2),win=(.38,.80,"fs"),roof="deck"); house("body",9.25,14.6,(2.9,2.9,23.6,31.2),(1.7,1.7,25.4,29.6)); house("body",14.5,17.8,(1.35,1.35,25.9,29.0),(.75,.75,26.7,28.2))
for a in range(4):
    t=math.pi/2*a; d=V3((math.sin(t),0,-math.cos(t))); r=V3((math.cos(t),0,math.sin(t))); c=V3(Pt(0,12.0,27.4))+d*(2.42 if a%2 else 2.98); q=lambda x,y,o:tuple(c+r*x+V3((0,y,0))+d*(o-.30*y*(.22 if a%2 else .36)*1.0)); quad("body",q(-1.15,-1.35,.10),q(1.15,-1.35,.10),q(1.0,1.35,.10),q(-1.0,1.35,.10),"radar",tuple(d))
part("radar",Pt(0,18.4,27.45),(0,1,0)); box("radar",Pt(0,18.55,27.45),(1.45,.22,.16),"radar",bev=.05); cyl("body",Pt(0,17.7,27.45),Pt(0,18.35,27.45),.20,"steel",12); mastpole("body",0,17.7,22.6,28.3,.10); [mastpole("body",x,17.2,21.0,28.6,.05) for x in (-.6,.6)]
box("body",Pt(0,20.0,28.3),(1.3,.04,.04),"steel"); box("body",Pt(0,21.0,28.3),(.8,.04,.04),"steel")
for sg in (-1,1): lathe("body",[(-.55,.02),(-.45,.42),(0,.62),(.45,.42),(.55,.02)],"white",16,"y",Pt(sg*2.4,10.2,32.0)); cyl("body",Pt(sg*2.4,9.2,32.0),Pt(sg*2.4,9.7,32.0),.14,"steel",10)
for sg,k in ((-1,"red"),(1,"green")): box("body",Pt(sg*3.75,8.9,24.0),(.08,.12,.18),k,bev=.02)
house("body",6.35,8.6,(3.2,3.2,34.0,45.0),(2.8,2.8,34.6,44.4),roof="deck"); [louvre("body",sg*3.08,7.5,42.6,2.6,1.3,sg) for sg in (-1,1)]; house("body",8.5,10.6,(1.5,1.5,40.4,44.0),(1.1,1.1,41.0,43.6)); quad("body",Pt(-.9,10.62,41.2),Pt(.9,10.62,41.2),Pt(.9,10.62,43.4),Pt(-.9,10.62,43.4),"black",(0,1,0))
for sg in (-1,1):
    for s in (24.5,31.5,38.0,43.2): door("body",sg*(4.93+(s-19)*.012),D(s)+.1,s,sg)
    raft("body",sg*4.55,6.75,36.0,sg); raft("body",sg*4.55,6.75,38.2,sg); box("body",Pt(sg*4.4,7.0,30.5),(.22,.45,.9),"orange",bev=.1)
    rail("body",[Pt(sg*(H.half(s)-.18),D(s),s) for s in (19.2,27,36,46,56,66)],1.05); rail("body",[Pt(sg*4.2,6.4,s) for s in (33.6,45)],1.0)
rail("body",[Pt(-4.5,D(66.8),66.7),Pt(4.5,D(66.8),66.7)],1.05)
# ------------------------------------------------------------------ eight silos behind the mast, each with its lid
box("body",Pt(0,8.75,37.2),(1.95,.16,2.9),"steel",bev=.05)
for i in range(8):
    x,s=(-.95 if i%2==0 else .95),34.95+1.5*(i//2); quad("body",Pt(x-.55,8.925,s-.55),Pt(x+.55,8.925,s-.55),Pt(x+.55,8.925,s+.55),Pt(x-.55,8.925,s+.55),"black",(0,1,0)); n=part("lid_%d"%i,Pt(x+(-.62 if x<0 else .62),8.95,s),(0,0,1 if x<0 else -1)); box(n,Pt(x,8.99,s),(.62,.06,.62),"house",bev=.03); box(n,Pt(x,9.07,s),(.40,.02,.40),"steel")
# ------------------------------------------------------------------ AK-176MA, all facets
def ak176(t,b):
    ring("body",0,D(13)-.1,D(13)+.35,13.2,1.75,1.65); y=D(13.2)+.35
    house(t,y,y+.7,(1.35,1.6,11.4,15.0),(1.55,1.7,11.0,15.1)); house(t,y+.7,y+2.3,(1.55,1.7,11.0,15.1),(.75,1.1,12.3,14.6)); quad(t,Pt(-.32,y+.75,11.02),Pt(.32,y+.75,11.02),Pt(.26,y+1.9,11.9),Pt(-.26,y+1.9,11.9),"dark",(0,.4,-1)); hatch(t,.5,y+2.28,13.6,.35,.35)
    part(b,Pt(0,y+1.15,12.2),(1,0,0)); box(b,Pt(0,y+1.15,11.7),(.24,.24,.8),"house",bev=.05); cyl(b,Pt(0,y+1.15,11.2),Pt(0,y+1.15,7.6),.105,"gun",14,.085); cyl(b,Pt(0,y+1.15,7.75),Pt(0,y+1.15,7.25),.13,"gun",14); cyl(b,Pt(0,y+1.15,10.9),Pt(0,y+1.15,9.6),.15,"house",14)
turret("gun0",(0,D(13.2),13.2),ak176)
# ------------------------------------------------------------------ Pantsir-M: two six-barrelled guns, eight missiles, its own radar
def pan(t,b):
    ring("body",0,D(55)-.1,D(55)+1.3,55.0,1.5,1.35); y=D(55)+1.3; house(t,y,y+1.5,(.95,.95,53.9,56.4),(.8,.8,54.1,56.2)); part(b,Pt(0,y+1.1,55.0),(1,0,0))
    for sg in (-1,1):
        cyl(t,Pt(sg*.8,y+1.1,55),Pt(sg*1.25,y+1.1,55),.20,"steel",12); box(b,Pt(sg*1.55,y+.95,55.1),(.28,.26,.95),"house",bev=.06); cyl(b,Pt(sg*1.55,y+.95,54.2),Pt(sg*1.55,y+.95,52.7),.13,"gun",12); cyl(b,Pt(sg*1.55,y+.95,52.75),Pt(sg*1.55,y+.95,52.6),.16,"dark",12)
        for i in range(4): cyl(b,Pt(sg*(1.38+.36*(i%2)),y+1.55+.36*(i//2),53.7),Pt(sg*(1.38+.36*(i%2)),y+1.55+.36*(i//2),56.7),.155,"house",12)
    box(t,Pt(0,y+1.95,54.35),(.62,.55,.12),"radar",rot((1,0,0),-14),.04); part("radar2",Pt(0,y+2.75,55.8),(0,1,0)); box("radar2",Pt(0,y+2.95,55.8),(.85,.36,.10),"radar",bev=.03); cyl(t,Pt(0,y+1.5,55.8),Pt(0,y+2.7,55.8),.10,"steel",10)
turret("gun1",(0,D(55),55.0),pan)
for sg in (-1,1):                                              # decoys, boat, bollards, anchor
    for i in range(6): cyl("body",Pt(sg*(3.6+.22*(i%3)),6.5,20.8+.3*(i//3)),Pt(sg*(3.9+.22*(i%3)),7.2,20.4+.3*(i//3)),.09,"steel",8)
    for s in (4.5,17.5,48,64): [cyl("body",Pt(sg*(H.half(s)-.55),D(s),s+q),Pt(sg*(H.half(s)-.55),D(s)+.42,s+q),.13,"dark",10) for q in (-.25,.25)]
    box("body",Pt(sg*(H.pt(1,4.2,.45)[0]+.05),2.4,4.2),(.06,.55,.35),"dark",bev=.02)
part("boat"); lathe("body",[(0,.05),(.5,.55),(1.4,.75),(4.6,.75),(5.4,.62),(5.5,.02)],"orange",14,"z",Pt(-3.0,3.75,47.6)); box("body",Pt(-3.0,4.15,50.6),(.55,.35,1.7),"dark",bev=.1); cyl("body",Pt(-1.6,2.9,50.2),Pt(-2.6,5.6,50.2),.10,"steel",8)
flagstaff("body",66.4,D(66.4)); cyl("body",Pt(0,D(.8)+1,.8),Pt(0,D(.8)+3,.9),.03,"rail",8)
for sg in (-1,1): cyl("body",Pt(sg*2.2,-1.75,58.5),Pt(sg*2.2,-1.95,65.0),.10,"steel",8); lathe("body",[(0,.16),(.3,.2),(.5,.05)],"bronze",12,"z",Pt(sg*2.2,-1.95,64.8)); box("body",Pt(sg*2.2,-1.7,66.2),(.06,.85,.55),"under")
for sg,d in ((-1,"l"),(1,"r")):
    n=part("prop_"+d,Pt(sg*2.2,-1.95,65.1),(0,0,1))
    for i in range(5): a=2*math.pi*i/5; c,s=math.cos(a),math.sin(a); quad(n,*[tuple(V3(Pt(sg*2.2,-1.95,65.1))+V3((c*r-s*o,s*r+c*o,z))) for r,o,z in ((.12,-.10,-.08),(.85,-.28,-.12),(.85,.28,.12),(.12,.10,.08))],"bronze",(0,0,1))
MK=J.Marks(); MK.add(J.text("567",(236,238,238)),"side",(13.6,2.35),3.4,parts=("body",),kinds=("side",)); MK.add(J.text("КАРАКУРТ",(200,170,80)),"side",(63.0,2.15),3.2,parts=("body",),kinds=("side",)); MK.add(J.monolith((214,40,44)),"side",(39.5,4.55),1.7,kinds=("fin",)); MK.add(J.text("МОНОЛИТ",(232,234,234)),"side",(40.0,7.35),3.6,kinds=("fin",))
M.finish("karakurt",paint((128,139,148),(122,44,38),(104,66,56),MK),130)
