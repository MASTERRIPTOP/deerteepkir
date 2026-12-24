# -*- coding: utf-8 -*-
"""Jet ski: three and a half metres of noise for two."""
from shiplib import *
setup(1.75,1024)
H=Hull("body",[(0,.03,.66,.01,.02,1.3),(.35,.30,.64,.10,.16,1.3),(.9,.48,.58,.30,.26,1.3),(1.7,.58,.46,.46,.28,1.35),(2.6,.60,.40,.52,.26,1.4),(3.3,.55,.38,.50,.22,1.5),(3.45,.50,.38,.46,.18,1.6)],step=.22,flare=1.2)
C=[(.30,.20,.70,.62),(.7,.30,.86,.60),(1.1,.33,1.02,.56),(1.42,.28,1.06,.52),(1.62,.20,.92,.48),(2.1,.19,.86,.44),(2.7,.22,.84,.42),(3.15,.24,.80,.40),(3.36,.16,.62,.40)]; fw,ft,fb=smooth([(c[0],c[1]) for c in C]),smooth([(c[0],c[2]) for c in C]),smooth([(c[0],c[3]) for c in C])
def rib(s): return [Pt(math.copysign(abs(math.cos(a))**.7,math.cos(a))*fw(s),fb(s)+max(0,math.sin(a))**.7*(ft(s)-fb(s)) if math.sin(a)>=0 else fb(s)-.03,s) for a in np.linspace(0,2*math.pi,25)[:-1]]
grid("body",[rib(s) for s in np.linspace(.30,1.56,12)],True,"house"); grid("body",[rib(s) for s in np.linspace(1.56,3.36,14)],True,"seatk")
quad("body",Pt(-.20,1.07,1.02),Pt(.20,1.07,1.02),Pt(.15,1.30,1.14),Pt(-.15,1.30,1.14),"window",(0,.5,-1)); quad("body",Pt(-.10,1.09,1.30),Pt(.10,1.09,1.30),Pt(.10,1.05,1.44),Pt(-.10,1.05,1.44),"window",(0,1,.3))
b=part("wheel",Pt(0,1.05,1.40),(0,1,0)); cyl(b,Pt(0,1.02,1.42),Pt(0,1.18,1.46),.035,"dark",10); cyl(b,Pt(-.36,1.20,1.52),Pt(.36,1.20,1.52),.018,"dark",8); [cyl(b,Pt(sg*.24,1.20,1.52),Pt(sg*.37,1.20,1.54),.026,"rubber",10) for sg in (-1,1)]; [box(b,Pt(sg*.27,1.22,1.36),(.06,.05,.012),"dark",bev=.01) for sg in (-1,1)]
for sg in (-1,1): grid("body",[[Pt(sg*x,.405,s) for x in (.24,.36,.50)] for s in np.linspace(1.5,3.2,6)],out=(0,1,0),kind="rubber"); M.blob("body",(sg*.17,.74,.52),(.07,.05,.10),"white",10,6)
cyl("body",Pt(0,.10,3.40),Pt(0,.08,3.62),.10,"dark",14); lathe("body",[(3.625-1.75,.075),(3.62-1.75,.002)],"black",14,"z",(0,.08,0),(0,0,1))
MK=J.Marks(); MK.add(J.monolith((236,238,240)),"side",(.98,.78),.26,parts=("body",),kinds=("fin","house")); MK.add(J.text("АКУЛА",(236,238,240)),"side",(2.4,.28),.72,kinds=("side",))
def camo(X,Y,Z,Ny,p,k): q=(Y>.30+.12*np.sin(Z*2.2))[...,None]; return np.where(q,np.array((206,34,38.)),np.array((34,36,40.)))
M.finish("jetski",paint((206,34,38),(30,32,36),(40,42,46),MK,camo=camo,house=(206,34,38),lines=5,bh=-.02,boot=(30,32,36),stripe=(230,232,234),rust=0),130)
