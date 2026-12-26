# -*- coding: utf-8 -*-
"""MONOLITH Mirage IV in metres and in full size: 23.5 long, 11.9 across, 5.4 high; a slim delta for two."""
from airlib import *
start(13.0,2048)
H=Hull([(0,.02),(.5,.10),(1.5,.24),(3,.46),(4.5,.62),(6.5,.72),(9,.84),(11,1.05),(14,1.22),(18,1.28),(21,1.24),(22.3,1.14)],
 [(0,2.42),(.5,2.52),(1.5,2.70),(3,2.96),(3.7,3.16),(4.4,3.52),(5.2,3.66),(6.4,3.66),(7.6,3.56),(9.5,3.46),(13,3.42),(18,3.36),(21,3.26),(22.3,3.16)],
 [(0,2.36),(.5,2.28),(1.5,2.12),(3,1.92),(4.5,1.78),(6.5,1.66),(9,1.58),(14,1.52),(18,1.62),(21,1.80),(22.3,1.92)],eu=2.05,el=2.3,mid=lambda s:.47)
H.ring("body",[0,.2,.5,1,1.5,2.2,3,3.5,3.9,4.3,4.7,5.2,5.8,6.4,7,7.6,8.5,9.6,11.6,12.8,14,15,16,18,19.6,21,22.3]); H.end("body",22.3,"dark",(0,0,1))
W=Wing(lin([(0,7.0),(1.0,9.0),(5.92,18.0)]),lin([(0,13.0),(1.0,11.0),(5.92,1.75)]),lin([(0,2.42),(5.92,2.36)]),lin([(0,.62),(1,.52),(5.92,.09)]))
for sg,d in ((-1,"l"),(1,"r")):
    part("body"); W.put("body",[.7,1.2,1.9,2.7,3.5,4.3,5.1,5.6,5.92],sg,0,.86,12); W.put("body",[.7,1.4],sg,.86,1.,3); W.put("body",[5.7,5.92],sg,.86,1.,3); W.panel("elevon_a",sg,1.45,3.6,.862); W.panel("elevon_b",sg,3.65,5.68,.862); W.spoiler("spl0",sg,1.6,3.2,.42,.50)
    # half round intakes with their cones
    q=lambda s,w,h,c=1.02:[Pt(sg*(c-.28+max(0,math.cos(t))**.8*(w+.28)),2.62+math.sin(t)*h,s) for t in np.linspace(-math.pi/2,math.pi/2,17)]
    grid("body",[q(9.0,.60,.62),q(9.08,.64,.66),q(10,.70,.72),q(12,.62,.74),q(14.5,.42,.70),q(17,.22,.60)],kind="skin",out=(sg,0,0)); grid("body",[q(9.0,.60,.62),q(9.4,.55,.57),q(10.2,.5,.5)],kind="duct",out=(-sg,0,0)); grid("body",[q(10.2,.5,.5),q(10.2,.01,.01)],kind="bore",out=(0,0,-1)); lathe("body",[(-4.7,.01),(-4.0,.17),(-3.2,.30),(-2.7,.30)],"steel",18,"z",(sg*.92,2.62,0))
    lathe("body",[(8.9,.60),(9.6,.58),(10.4,.50)],"hot",26,"z",(sg*.60,2.50,0)); lathe("body",[(10.4,.50),(9.9,.45),(9.4,.05)],"bore",26,"z",(sg*.60,2.50,0),(0,0,1)); flame("flame%d"%(sg>0),sg*.60,2.50,23.35,.46,3.6); part("body")
    M.blob("body",(sg*5.95,2.36,19.0),(.03,.05,.18),"navl" if sg<0 else "navr",10,6)
    bogie("m0"+d,sg*1.6,14.5,2.25,.30,.10,(-.36,.36),.20,0,(sg*1.2,2.1,15.4)); part("door_m"+d,Pt(sg*1.95,2.05,14.5),(0,0,1)); box("door_m"+d,Pt(sg*1.6,2.03,14.5),(.33,.015,.8),"skin"); n=part("door_n"+d,Pt(sg*.32,1.66,6.7),(0,0,1)); box(n,Pt(sg*.16,1.64,6.7),(.15,.015,.7),"skin"); part("body")
bogie("nl",0,6.4,1.9,.28,.10,(0,),.17,.2,(0,1.8,7.3)); part("body")
R=[(3.2,14.6,21.7,.40),(4.0,16.9,21.9,.32),(5.0,19.5,22.2,.20),(5.4,20.5,22.3,.15)]; fin("body",R,0,.76); rudder("rudder",R,.762); part("body")
bay(H,.55,11.6,15.0,.8); cyl("body",Pt(0,2.39,.1),Pt(0,2.39,-1.5),.035,"steel",8,.012)
deck(0,3.35,4.6,.56,1,.26)
UP,GN,LOW=np.array((104,112,116.)),np.array((62,80,62.)),np.array((170,176,180.)); num=label("М-IV 62")
def base(g,k,X,Y,Z,ax,Ny,w):
    m=w(X*.9,X*0+9,Z*.9,0,8,.6); c=np.where((m>.0)[...,None],GN,UP); return np.where(((Ny<-.15)&(k!="fin"))[...,None],LOW,c)
def marks(c,g,k,X,Y,Z,ax,Ny):
    if k=="skin" and g["part"]=="body":
        c=np.where((Z<1.6)[...,None],np.array((44,46,48.)),c); f=np.minimum(np.maximum.reduce([.03-ax,ax-.36,3.72-Z,Z-4.35]),np.maximum.reduce([.32-ax,3.85-Z,Z-5.15,3.18-Y,Y-3.52])); f=np.minimum(f,np.maximum.reduce([6.35-Z,Z-6.75,3.18-Y,Y-3.46,.3-ax])); c=glasspaint(c,np.where(Y>3.12,f,9),Y,3.1,3.7); c=roundel(c,Z-8.0,Y-2.75,(np.abs(Ny)<.85)&(ax>.4),.30,FRA)
    if k=="wing" and g["part"]=="body": c=roundel(c,ax-3.9,Z-17.6,Ny>.4,.48,FRA)
    if k=="fin": u,v=side(X,Z,18.0,20.2,Y,3.7,4.12); c=stamp(c,u,v,ax<1,num,(20,20,20))
    if g["part"]=="rudder": z=(Z-np.interp(Y,[3.2,5.4],[20.0,21.86]))/np.interp(Y,[3.2,5.4],[1.7,.44]); c=np.where((z<.34)[...,None],np.array((28,60,140.)),np.where((z<.67)[...,None],np.array((234,234,228.)),np.array((178,34,36.))))
    return c
if __name__=="__main__": finish("mirage4",painter(base,(1.2,.6),1.1,marks,.06,4),120)
