# -*- coding: utf-8 -*-
"""Patrol boat "Raptor": 17 by 4 m, two thousand horses each side, water jets, a remote 14.5 mm gun on the roof and twenty men behind armoured glass."""
from shiplib import *
setup(8.8,2048)
H=Hull("body",[(0,.06,1.86,.01,.10,1.25),(1.0,.78,1.84,.22,.55,1.25),(2.6,1.42,1.76,.80,.86,1.25),(5,1.86,1.62,1.42,.95,1.3),(8,2.0,1.48,1.72,.92,1.35),(12,2.02,1.36,1.80,.84,1.4),(17,1.98,1.28,1.78,.72,1.45)],step=.9,flare=1.35); D=H.deck
for sg in (-1,1):                                             # rubber rail, spray rail
    grid("body",[[Pt(sg*(H.half(s)+q),D(s)+y,s) for q,y in ((-.02,-.02),(.11,-.05),(.13,-.16),(.09,-.26),(-.03,-.30))] for s in H.S],out=(sg,0,0),kind="rubber"); grid("body",[[H.pt(sg,s,t) if False else tuple(V3(H.pt(sg,s,.22))+V3((sg*q,-abs(q)*.5,0))) for q in (0,.10)] for s in H.S[2:]],out=(0,1,0),kind="side")
house("body",1.42,2.55,(1.42,1.62,3.7,11.9),(1.22,1.50,5.1,11.7),skip="t",kind="house"); room("body",2.55,3.42,(1.22,1.50,5.1,11.7),(1.02,1.26,6.35,11.3),(.12,.86,"fsb"),roof="deck",fit="shell")
# ---- inside: the wheel and two seats behind the glass, benches for the marines along both sides, the lining
FY=1.52; quad("body",Pt(-1.36,FY,3.9),Pt(1.36,FY,3.9),Pt(1.56,FY,11.8),Pt(-1.56,FY,11.8),"floorb",(0,1,0))
for sg in (-1,1): quad("body",Pt(sg*1.36,FY,3.9),Pt(sg*1.56,FY,11.8),Pt(sg*1.44,2.55,11.7),Pt(sg*1.17,2.55,5.2),"lining",(-sg,0,0))
quad("body",Pt(-1.56,FY,11.82),Pt(1.56,FY,11.82),Pt(1.44,2.55,11.64),Pt(-1.44,2.55,11.64),"lining",(0,0,-1)); quad("body",Pt(-.36,FY+.03,11.78),Pt(.36,FY+.03,11.78),Pt(.36,FY+1.0,11.62),Pt(-.36,FY+1.0,11.62),"doork",(0,0,-1))
box("body",Pt(0,2.02,5.62),(1.08,.48,.30),"console",bev=.03)
for i in range(4): o=V3(Pt(-.78+.52*i,2.60,5.72)); Rm=rot((1,0,0),-30); box("body",tuple(o),(.21,.12,.02),"dark",Rm,.008); quad("body",*[tuple(o+Rm@V3((a_*.185,b_*.095,.022))) for a_,b_ in ((-1,1),(1,1),(1,-1),(-1,-1))],"screen" if i%2 else "chartk",(0,.5,1))
w0=Pt(-.62,2.48,5.98); cyl("body",Pt(-.62,2.36,5.90),w0,.025,"dark",6); lathe("body",[(-.014,.130),(0,.152),(.014,.130),(0,.110),(-.014,.130)],"dark",14,"z",w0); [box("body",w0,(.011,.125,.009),"steel",rot((0,0,1),60*i)) for i in range(3)]
box("body",Pt(.30,2.53,5.86),(.08,.03,.09),"dark",bev=.01); [cyl("body",Pt(.30+o_,2.54,5.86),Pt(.30+o_,2.72,5.82),.012,"steel",5) for o_ in (-.035,.035)]; [box("body",Pt(.30+o_,2.74,5.82),(.02,.022,.02),"red" if o_<0 else "green",bev=.006) for o_ in (-.035,.035)]
for sg in (-1,1):
    x=sg*.62; cyl("body",Pt(x,FY,6.95),Pt(x,2.10,6.95),.045,"steel",8); box("body",Pt(x,2.15,6.95),(.23,.05,.23),"seatb",bev=.03); box("body",Pt(x,2.52,7.20),(.23,.33,.05),"seatb",rot((1,0,0),-8),.03)
    box("body",Pt(sg*1.16,1.86,9.6),(.20,.05,1.95),"seatb",bev=.03); box("body",Pt(sg*1.34,2.22,9.6),(.05,.30,1.95),"seatb",bev=.03); [cyl("body",Pt(sg*1.02,FY,7.9+1.15*i),Pt(sg*1.02,1.82,7.9+1.15*i),.025,"steel",6) for i in range(4)]
[box("body",Pt(sg*.55,3.30,s_),(.16,.02,.08),"lampw",bev=.008) for sg in (-1,1) for s_ in (7.6,9.8)]
ROOMS.append(dict(eye=Pt(-.62,3.0,6.95),mate=Pt(.62,3.0,6.95),floor=FY,front=5.1,back=11.7,half=1.2,top=3.34)); house("body",3.40,3.62,(.95,1.15,6.9,11.0),(.85,1.05,7.1,10.8),roof="deck")
for sg in (-1,1): door("body",sg*1.50,1.5,9.4,sg,.40,.50); louvre("body",sg*1.60,2.05,11.2,.9,.6,sg); box("body",Pt(sg*1.16,3.55,8.8),(.05,.03,1.7),"rail"); cyl("body",Pt(sg*1.05,3.42,6.9),Pt(sg*1.05,3.62,6.9),.05,"dark",8); lathe("body",[(-.10,.10),(.08,.13),(.09,.002)],"white",12,"z",Pt(sg*1.05,3.70,6.8),(0,0,-1))
# mast with its radar, whip aerials
house("body",3.6,4.25,(.75,.75,9.6,10.6),(.45,.45,9.8,10.4)); part("radar",Pt(0,4.45,10.1),(0,1,0)); box("radar",Pt(0,4.52,10.1),(.75,.08,.07),"radar",bev=.02); cyl("body",Pt(0,4.2,10.1),Pt(0,4.45,10.1),.09,"steel",10); [cyl("body",Pt(sg*1.1,3.5,10.9),Pt(sg*1.18,6.6,11.7),.014,"dark",6) for sg in (-1,1)]; lathe("body",[(4.25,.20),(4.45,.18),(4.55,.02)],"white",14,"y",Pt(.55,0,10.55))
def rws(t,b):
    ring("body",0,3.60,3.70,7.6,.34,.32,"dark",18); box(t,Pt(0,3.82,7.6),(.24,.10,.30),"steel",bev=.04); [box(t,Pt(sg*.26,4.02,7.62),(.035,.22,.18),"steel",bev=.02) for sg in (-1,1)]; part(b,Pt(0,4.10,7.6),(1,0,0)); box(b,Pt(0,4.10,7.62),(.13,.11,.42),"gun",bev=.03); cyl(b,Pt(0,4.12,7.2),Pt(0,4.12,5.75),.035,"gun",10); cyl(b,Pt(0,4.12,5.85),Pt(0,4.12,5.62),.055,"dark",10); box(b,Pt(.34,4.10,7.5),(.10,.12,.16),"dark",bev=.03); quad(b,Pt(.27,4.18,7.335),Pt(.41,4.18,7.335),Pt(.41,4.04,7.335),Pt(.27,4.04,7.335),"glassy",(0,0,-1)); box(b,Pt(-.32,4.02,7.75),(.12,.14,.24),"steel",bev=.02)
turret("gun0",(0,3.7,7.6),rws)
for sg in (-1,1): cyl("body",Pt(sg*1.25,D(13)+.0,12.9),Pt(sg*1.25,D(13)+.95,12.9),.04,"steel",8); box("body",Pt(sg*1.25,D(13)+1.02,12.8),(.05,.06,.35),"gun",bev=.01); cyl("body",Pt(sg*1.25,D(13)+1.02,12.5),Pt(sg*1.25,D(13)+1.02,11.95),.018,"gun",8); quad("body",Pt(sg*1.25-.22,D(13)+1.25,12.62),Pt(sg*1.25+.22,D(13)+1.25,12.62),Pt(sg*1.25+.22,D(13)+.85,12.62),Pt(sg*1.25-.22,D(13)+.85,12.62),"dark",(0,0,-1)); rail("body",[Pt(sg*1.84,D(s),s) for s in (12.6,14.6,16.7)],.85,1.0,.018); rail("body",[Pt(sg*(H.half(s)-.12),D(s),s) for s in (1.4,2.8,4.2)],.55,.9,.016)
box("body",Pt(0,D(15)+.28,14.9),(1.05,.28,1.35),"house",bev=.08); [louvre("body",x,D(15)+.30,14.9,.02,.02,1,1) for x in ()]; [box("body",Pt(x,D(15)+.57,s),(.36,.012,.45),"dark") for x in (-.5,.5) for s in (14.3,15.5)]
for sg in (-1,1): cyl("body",Pt(sg*.85,-.12,16.9),Pt(sg*.85,-.16,17.55),.34,"dark",18,.28); lathe("body",[(17.56-8.8,.25),(17.55-8.8,.002)],"black",18,"z",(sg*.85,-.16,0),(0,0,1))
flagstaff("body",16.6,D(16.6),h=1.5); hatch("body",0,D(2.8),2.9,.32,.32); [cyl("body",Pt(sg*.35,D(1.2),1.3),Pt(sg*.35,D(1.2)+.25,1.3),.06,"dark",8) for sg in (-1,1)]
MK=J.Marks(); MK.add(J.text("П-415",(236,238,238)),"side",(5.6,1.02),1.75,parts=("body",),kinds=("side",)); MK.add(J.monolith((214,40,44)),"side",(8.2,1.98),.72,kinds=("fin",)); MK.add(J.text("РАПТОР",(214,40,44)),"side",(13.6,.98),1.5,kinds=("side",))
COL=((86,98,108),(112,124,133),(62,72,82))
def camo(X,Y,Z,Ny,p,k): return J.splinter(X*.35,Y*1.1,Z,COL,seed=21,fin=True)
M.finish("raptor",paint((100,112,122),(38,40,42),(74,80,84),MK,camo=camo,lines=1.6,bh=.18,stripe=(196,40,40),rust=.15),130)
