# -*- coding: utf-8 -*-
"""MONOLITH Tu-95MS "Bear" in metres and in full size: 49 long, 50 across, 13.3 high; four engines with two propellers each that turn against each other, wheels that fold into the inner nacelles, cruise missiles on a drum in the belly."""
from airlib import *
start(21.6)
H=Hull([(0,.05),(.4,.50),(1.2,.88),(2.6,1.22),(4.2,1.40),(6,1.45),(31,1.45),(35,1.30),(39,1.02),(43,.72),(46.0,.52),(47.2,.44),(47.6,.16)],
 [(0,3.40),(.4,3.80),(1.2,4.16),(2.4,4.46),(3.2,4.66),(4.0,5.12),(4.8,5.58),(6,5.66),(8,5.46),(31,5.42),(36,5.40),(41,5.32),(45,5.26),(47.2,5.10),(47.6,4.86)],
 [(0,3.28),(.4,2.86),(1.2,2.56),(2.6,2.42),(4.2,2.46),(6,2.52),(28,2.52),(32,2.70),(37,3.26),(42,3.86),(46,4.22),(47.2,4.34),(47.6,4.56)],eu=2.1,el=2.1,mid=.5)
H.ring("body",[0,.15,.4,.8,1.2,1.9,2.6,3.2,3.6,4.0,4.4,4.8,5.4,6,7,9,11,13,15,17,19,21,23,25,28,31,34,37,40,43,45,46.4,47.2,47.6]); M.blob("body",(0,2.50,2.5),(.72,.34,1.35),"radome",20,12)
W=Wing(lin([(0,13.7),(1.2,14.6),(11,21.7),(25.0,31.4)]),lin([(0,9.5),(1.2,9.1),(11,6.2),(25.0,2.7)]),lin([(0,3.95),(1.2,3.95),(25,3.35)]),lin([(0,1.40),(1.2,1.36),(11,.84),(25,.28)]))
RED=(192,32,28)
for sg,d in ((-1,"l"),(1,"r")):
    part("body"); W.put("body",[.9,1.8,3,4.6,6.4,8.4,10.6,13,15.5,18.5,21.5,24,25],sg,0,.74,12); [W.put("body",[a,b],sg,.74,1.,4) for a,b in ((.9,2.0),(6.0,7.8),(24.2,25))]; W.panel("flap1",sg,2.05,5.95,.742); W.panel("flap2",sg,7.85,13.4,.742); W.panel("ail",sg,13.5,24.1,.742); W.spoiler("spl0",sg,8.2,13.0,.56,.72); W.spoiler("spl1",sg,14.2,18.4,.56,.72)
    for x in (4.3,10.0,16.4): grid("body",[[tuple(V3(W.P(x,f,1,sg))+V3((0,q*.24,0))) for f in np.linspace(.04,.72,8)] for q in (0,1)],kind="wing",out=(sg,0,0),den=.6)
    for j,(x,dy,back) in enumerate(((7.0,-.05,30.4),(13.4,-.02,29.6))):
        y=W.Y(x)+dy; s0=W.LE(x)-3.9; n=(1 if sg>0 else 0)+2*j; R_=[(s0+.50,.50,.50),(s0+.75,.60,.62),(s0+1.6,.70,.74),(s0+3.6,.74,.82),(s0+7.5,.72,.86),(back-4.5,.62 if j else .66,.66 if j else .72),(back-1.6,.34,.38),(back,.05,.06)]
        grid("body",[[Pt(sg*x+math.cos(t)*w,y-.10+math.sin(t)*h*(1. if math.sin(t)>0 else 1.12),s) for t in np.linspace(0,2*math.pi,33)[:-1]] for s,w,h in span([(a,b,c_) for a,b,c_ in R_],1.0)],True,"cowl")
        lathe("body",[(s0+.50-L.MAST,.50),(s0+.50-L.MAST,.42)],"lip",30,"z",(sg*x,y-.10,0),(0,0,-1)); lathe("body",[(s0+.50-L.MAST,.42),(s0+1.2-L.MAST,.40)],"duct",30,"z",(sg*x,y-.10,0),"in"); lathe("body",[(s0+1.2-L.MAST,.40),(s0+1.2-L.MAST,.10)],"fan",30,"z",(sg*x,y-.10,0),(0,0,-1)); box("body",Pt(sg*x,y-.88,s0+2.3),(.26,.14,.85),"cowl",bev=.08); [oval("body",sg*x+q*.70,[(s,0,yy,a,b) for s,yy,a,b in ((s0+4.2,y-.42,.02,.02),(s0+4.7,y-.42,.17,.20),(s0+6.2,y-.40,.17,.20),(s0+6.3,y-.40,.13,.16))],"hot",1,14) for q in (-1,1)]
        for w,(q,ph) in enumerate(((0.,0.),(.36,.5))): pn=("prpa" if w==0 else "prpb")+str(n); blades(pn,sg*x,y-.10,s0+q,2.80,4,1 if w==0 else -1,ph); lathe(pn,([(-.62,.002),(-.52,.16),(-.30,.30),(-.02,.39),(.17,.42)] if w==0 else [(.0-.18,.42),(.14,.44)]),"spin",26,"z",Pt(sg*x,y-.10,s0+q))
        [box("body",Pt(sg*(x+q*.62),y+.36,s0+2.6),(.05,.10,.5),"dark",bev=.03) for q in ((1,-1) if j==0 else ())]
    M.blob("body",(sg*25.05,3.35,33.0),(.06,.08,.34),"navl" if sg<0 else "navr",10,6)
    T=Wing(lin([(0,38.4),(7.4,44.2)]),lin([(0,5.3),(7.4,2.1)]),4.98,lin([(0,.55),(7.4,.20)])); T.put("body",[.4,1.8,3.6,5.6,7.4],sg,0,.70,8); T.panel("elev",sg,.75,7.3,.702); part("body")
    bogie("m0"+d,sg*7.0,23.4,3.0,.75,.26,(-.82,.82),.44,0,(sg*7.0,3.0,25.2)); part("door_m"+d,Pt(sg*7.68,2.98,24.0),(0,0,1)); box("door_m"+d,Pt(sg*7.62,2.62,24.0),(.03,.42,2.1),"cowl",bev=.01); n=part("door_n"+d,Pt(sg*.48,2.46,6.9),(0,0,1)); box(n,Pt(sg*.24,2.44,6.9),(.23,.02,1.05),"skin"); part("body")
    for y_,s_ in ((4.28,41.9),(4.42,43.9)): M.blob("body",(sg*.66,y_+.2,s_),(.18,.26,.40),"lens" if s_<43 else "red",12,8)
bogie("nl",0,6.7,2.6,.55,.20,(0,),.34,.25,(0,2.6,8.0)); part("body")
R=[(5.30,34.6,44.6,.92),(6.2,36.6,45.0,.84),(8.2,39.2,45.9,.64),(11.0,42.6,47.0,.42),(13.3,45.4,48.0,.26)]; fin("body",R,0,.72); rudder("rudder",R,.722); part("body"); grid("body",[[Pt(sg_*w,y_,s) for sg_,w in ((-1,.09),(0,.14),(1,.09))] for s,y_ in ((29.0,5.44),(33.0,5.80),(36.0,6.32))],kind="skin",out=(0,1,0))
# the tail gunner: windows, a turret, two guns; the probe that drinks in the air
lathe("body",[(46.9-L.MAST,.44),(47.5-L.MAST,.40),(47.9-L.MAST,.22),(47.95-L.MAST,.002)],"skin",22,"z",(0,4.72,0)); [cyl("body",Pt(x,4.70,47.7),Pt(x,4.74,48.9),.05,"dark",10) for x in(-.13,.13)]
cyl("body",Pt(0,4.62,2.9),Pt(0,4.98,.2),.085,"steel",14); cyl("body",Pt(0,4.98,.2),Pt(0,5.02,-1.5),.070,"steel",14); lathe("body",[(-1.75-L.MAST,.05),(-1.68-L.MAST,.10),(-1.45-L.MAST,.09)],"dark",14,"z",(0,5.02,0))
bay(H,.98,15,23,1.35); [cyl("body",Pt(0,5.40,s),Pt(0,5.95,s+.28),.028,"dark",6) for s in (9.2,13.4,27)]; M.blob("body",(0,5.50,17.5),(.16,.14,.28),"red",12,8); M.blob("body",(0,2.46,26.4),(.16,.12,.28),"red",12,8); box("body",Pt(0,5.52,24.2),(.26,.12,.9),"skin",bev=.07)
deck(-.50,4.75,5.3,1.10,2,.36)
num=label("20 · МОНОЛИТ"); txt=label("МЕДВЕДЬ")
def base(g,k,X,Y,Z,ax,Ny,w):
    c=np.ones(X.shape+(3,))*np.array((166,172,176.)); q=np.floor(Z/1.6)*7+np.floor(ax/1.9)*3+np.floor(Y/1.2)*5; return c*(1+.035*np.sin(q*2.1))[...,None]
def marks(c,g,k,X,Y,Z,ax,Ny):
    if k=="skin" and g["part"]=="body":
        c=np.where(((Z<1.05)&(ax<1.3))[...,None],np.array((196,198,194.)),c); f=np.minimum(np.maximum.reduce([.05-ax,ax-.62,3.42-Z,Z-4.45]),panes(Z,Y,ax,((3.95,4.60),(4.70,5.35),(5.45,6.00)),lambda z:np.full(z.shape,4.66),lambda z:np.interp(z,[3.9,4.6,6.0],[4.86,5.24,5.20]),.66)); c=glasspaint(c,np.where((Y>4.6)&(Z<6.1),f,9),Y,4.6,5.4)
        d=np.maximum.reduce([46.35-Z,Z-46.95,4.62-Y,Y-5.02]); c=np.where((d<.04)[...,None],np.array((52,56,60.)),c); c=np.where((d<0)[...,None],np.array((70,90,100.)),c)
        ok=(np.abs(Ny)<.8)&(ax>1.0)&(ax<1.6); u,v=side(X,Z,7.2,11.4,Y,3.9,4.6); c=stamp(c,u,v,ok,num,(160,30,30)); u,v=side(X,Z,28.6,31.4,Y,3.9,4.5); c=stamp(c,u,v,ok,txt,(40,60,110))
    if k=="cowl": c=np.where(((Z%1.4)<.03)[...,None],c*.8,c)
    if k=="wing" and g["part"]=="body": c=star(c,ax-19.4,-(Z-29.6),np.abs(Ny)>.4,1.15,RED,(238,238,232))
    if k=="fin": c=star(c,Z-43.6,Y-9.1,ax<1,.98,RED,(238,238,232))
    return c
FLAT.update(cowl=(162,168,172))
if __name__=="__main__": finish("tu95",painter(base,(1.6,.9),1.9,marks,.07,6),115)
