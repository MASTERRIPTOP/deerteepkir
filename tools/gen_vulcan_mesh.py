# -*- coding: utf-8 -*-
"""MONOLITH Avro Vulcan B.2 in metres and in full size: 30.5 long, 33.8 across, 8.3 high; a tailless delta with four engines in its roots."""
from airlib import *
start(17.0)
H=Hull([(0,.04),(.5,.42),(1.4,.80),(3,1.18),(5,1.38),(8,1.46),(20,1.40),(25,1.05),(28.5,.62),(30.5,.10)],
 [(0,3.05),(.5,3.42),(1.4,3.78),(3,4.18),(4.3,4.72),(5.1,5.08),(6.0,5.10),(7.6,4.80),(9.5,4.62),(16,4.55),(22,4.45),(26,4.35),(28.5,4.25),(30.5,3.80)],
 [(0,2.95),(.5,2.60),(1.4,2.28),(3,1.98),(5,1.84),(8,1.80),(20,1.85),(25,2.35),(28.5,3.0),(30.5,3.6)],eu=2.1,el=2.2,mid=.45)
H.ring("body",[0,.2,.5,.9,1.4,2.1,3,3.7,4.2,4.6,5.0,5.5,6.1,6.8,7.6,8.6,10,11.8,14,16,17.6,19.2,21,23,25,27,28.5,29.6,30.5])
W=Wing(lin([(0,7.6),(1.4,9.2),(8.2,17.3),(13,21.9),(16.0,24.0),(16.9,25.2)]),lin([(0,20.0),(1.4,18.4),(8.2,10.4),(13,6.0),(16.0,4.05),(16.9,2.75)]),lin([(0,3.32),(16.9,3.28)]),lin([(0,1.95),(1.4,1.95),(5,1.55),(9,.92),(16.9,.22)]))
ing=lambda x,q:Pt(x,q,0)
for sg,d in ((-1,"l"),(1,"r")):
    part("body"); W.put("body",[.9,1.4,2.2,3.2,4.4,5.6,7,8.2,9.8,11.5,13,14.6,16,16.6,16.9],sg,0,.88,14); W.put("body",[.9,5.4],sg,.88,.97,3); W.put("body",[16.3,16.9],sg,.88,1.,3)
    for n,a,b,f in (("elevon_a",5.5,10.4,.882),("elevon_b",10.5,16.2,.882)): W.panel(n,sg,a,b,f)
    W.spoiler("spl0",sg,2.2,5.0,.30,.40)
    # the wide slot of the intakes in the leading edge
    I=lambda x,u,o:Pt(sg*x,3.30+u*.52*(1-((x-3.05)/1.55)**4*.35),W.LE(x)-.35+o)
    grid("body",[[I(x,u,0) for u in (-1,-.5,0,.5,1)] for x in np.linspace(1.5,4.6,9)],kind="bore",out=(0,0,-1)); [grid("body",[[I(x,u,-.02),I(x,u*1.16,.02),I(x,u*1.45,.9)] for x in np.linspace(1.46,4.64,9)],kind="skin",out=(0,u,-.3)) for u in (-1,1)]; [grid("body",[[I(x,u,o) for u in (-1,0,1)] for o in (-.03,1.3)],kind="skin",out=(q,0,0)) for x,q in ((1.46,-sg),(4.64,sg))]; box("body",Pt(sg*3.05,3.3,W.LE(3.05)+.2),(.05,.50,.6),"steel")
    for x in (2.0,3.2): lathe("body",[(z-17,r) for z,r in ((25.2,.60),(26.4,.60),(27.6,.50))],"hot",24,"z",(sg*x,3.12,0)); lathe("body",[(10.6,.50),(10.1,.46),(9.7,.05)],"bore",24,"z",(sg*x,3.12,0),(0,0,1))
    M.blob("body",(sg*16.95,3.28,26.4),(.05,.07,.25),"navl" if sg<0 else "navr",10,6)
    bogie("m0"+d,sg*4.5,18.2,2.7,.36,.15,(-1.05,-.35,.35,1.05),.40,0,(sg*4.5,2.6,19.8)); part("door_m"+d,Pt(sg*5.25,2.45,18.2),(0,0,1)); box("door_m"+d,Pt(sg*4.52,2.43,18.2),(.72,.02,1.6),"skin"); n=part("door_n"+d,Pt(sg*.5,1.86,8.6),(0,0,1)); box(n,Pt(sg*.25,1.84,8.6),(.24,.02,.95),"skin"); part("body")
bogie("nl",0,8.4,2.1,.40,.15,(0,),.26,.25,(0,2.0,9.6)); part("body")
R=[(4.2,19.8,27.6,.85),(5.6,21.6,28.1,.70),(7.4,23.9,28.7,.48),(8.3,25.1,29.0,.34)]; fin("body",R,0,.76); rudder("rudder",R,.762); part("body"); box("body",Pt(0,8.32,27.1),(.12,.16,1.75),"radome",bev=.05)
bay(H,1.0,11.8,19.2,1.5); cyl("body",Pt(0,3.0,.1),Pt(0,3.0,-1.4),.05,"steel",8,.02)
deck(-.42,4.75,5.1,.86,2,.36)
UP,GN,LOW=np.array((92,98,96.)),np.array((66,82,54.)),np.array((168,174,176.)); txt=label("МОНОЛИТ"); num=label("ХМ607")
def base(g,k,X,Y,Z,ax,Ny,w):
    m=w(X*.55,X*0+3,Z*.55,0,8,.42)+.25*w(X,X*0,Z,4,12,1.0); c=np.where((m>.05)[...,None],GN,UP); low=(Ny<-.12)|((Y<2.35)&(k=="skin")); return np.where((low&(k!="fin"))[...,None],LOW,c)
def marks(c,g,k,X,Y,Z,ax,Ny):
    if k=="skin" and g["part"]=="body":
        c=np.where((Z<1.7)[...,None],np.array((40,42,42.)),c); d=np.maximum.reduce([.50-ax,4.35-Z,Z-5.5,4.52-Y,Y-4.86]); f=np.minimum(np.maximum.reduce([.03-ax,ax-.43,3.62-Z,Z-4.62]),d); c=glasspaint(c,np.where(Y>4.38,f,9),Y,4.4,5.1)
        ok=(np.abs(Ny)<.85)&(ax>.8)&(ax<1.6); c=roundel(c,Z-7.6,Y-3.55,ok&(Z<9),.55,RAF)
    if k=="wing" and g["part"]=="body": c=roundel(c,ax-12.4,Z-24.2,Ny>.4,.95,RAF); 
    if k=="fin": u,v=side(X,Z,23.0,26.2,Y,4.9,5.6); c=stamp(c,u,v,ax<1,num,(20,20,20)); q=(np.abs(Y-6.7)<.32)&(ax<1); [c:=np.where((q&(np.abs(Z-z)<.16))[...,None],np.array(col,float),c) for z,col in ((25.5,(178,34,36)),(25.82,(234,234,228)),(26.14,(28,44,110)))]
    return c
if __name__=="__main__": FLAT["cowl"]=(120,124,122); finish("vulcan",painter(base,(1.7,.9),1.7,marks,.07,607),120)
