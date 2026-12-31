# -*- coding: utf-8 -*-
"""MONOLITH AC-130 "Ghost" in metres and in full size: 29.8 long, 40.4 across, 11.7 high; four engines, and on the left side a howitzer, a forty millimetre gun and a gatling: it flies in a circle and shoots inwards."""
from airlib import *
start(12.6)
H=Hull([(0,.05),(.3,.66),(1.0,1.24),(2.0,1.74),(3.2,2.04),(4.5,2.15),(17,2.15),(20,1.98),(23,1.50),(26,.92),(28.4,.44),(29.4,.12)],
 [(0,2.42),(.3,2.92),(1.0,3.34),(1.8,3.72),(2.5,4.42),(3.3,4.94),(4.6,5.18),(17,5.18),(21,5.18),(25,5.14),(28,5.0),(29.4,4.80)],
 [(0,2.26),(.3,1.80),(1.0,1.38),(2.0,1.08),(3.2,.94),(4.5,.90),(16.6,.90),(18.6,1.22),(21.5,2.46),(24.5,3.62),(27.5,4.36),(29.4,4.64)],eu=2.2,el=2.5,mid=.48)
H.ring("body",[0,.1,.3,.6,1.0,1.4,1.8,2.1,2.5,2.9,3.3,3.9,4.6,5.6,6.6,7.6,8.6,9.6,10.6,11.6,12.6,13.6,14.6,15.6,16.6,17.6,18.6,20,21.5,23,24.5,26,27.5,28.6,29.4]); oval("body",0,[(-.03,0,2.34,.03,.03),(.05,0,2.34,.17,.17)],"radome",1,18)
W=Wing(lin([(0,9.8),(5.5,9.8),(20.2,10.5)]),lin([(0,4.9),(5.5,4.9),(20.2,2.1)]),lin([(0,4.98),(2,4.98),(20.2,5.62)]),lin([(0,.86),(5.5,.82),(20.2,.26)]))
fair=[(8.9,.05,.03),(9.6,.9,.24),(10.8,1.5,.42),(12.6,1.7,.44),(14.6,1.5,.30),(16.4,.7,.10),(17.2,.05,.03)]; grid("body",[[Pt(math.cos(a)*w,5.08+math.sin(a)*h,s) for a in np.linspace(0,math.pi,15)] for s,w,h in fair],kind="skin",out=(0,1,0))
for sg,d in ((-1,"l"),(1,"r")):
    part("body"); W.put("body",[1.2,2.6,4.1,5.6,7.4,9.2,11.0,13,15,17,19,19.8],sg,0,.74,12); [W.put("body",[a,b],sg,.74,1.,4) for a,b in ((1.2,2.3),(19.2,19.8))]; W.put("body",[19.8,20.2],sg,0,1.,10); W.panel("flap1",sg,2.35,6.0,.742); W.panel("flap2",sg,6.05,11.6,.742); W.panel("ail",sg,11.7,19.15,.742); W.spoiler("spl0",sg,6.2,11.4,.56,.72)
    for j,x in enumerate((4.95,10.15)):
        y=W.Y(x)-.16; s0=7.05 if j==0 else 7.15; n=(1 if sg>0 else 0)+2*j
        grid("body",[[Pt(sg*x+math.cos(t)*w,y+math.sin(t)*h*(1. if math.sin(t)>0 else 1.18),s) for t in np.linspace(0,2*math.pi,29)[:-1]] for s,w,h in span([(s0+.42,.42,.42),(s0+.65,.50,.52),(s0+1.6,.56,.60),(s0+3.4,.58,.62),(s0+5.2,.52,.50),(s0+6.6,.30,.28),(s0+7.3,.05,.05)],.9)],True,"cowl")
        oval("body",sg*x,[(s0+.30,0,y-.78,.02,.02),(s0+.32,0,y-.78,.30,.20),(s0+1.5,0,y-.72,.36,.26),(s0+2.8,0,y-.62,.26,.18),(s0+3.4,0,y-.56,.04,.04)],"cowl",1,20); lathe("body",[(s0+.31-L.MAST,.17),(s0+.33-L.MAST,.02)],"duct",16,"z",(sg*x,y-.78,0),(0,0,-1)); cyl("body",Pt(sg*x+.46*sg,y-.36,s0+3.6),Pt(sg*x+.52*sg,y-.40,s0+5.0),.15,"hot",14)
        blades("fan%d"%n,sg*x,y,s0,2.06,4,1,.12*j,.96,.30); lathe("fan%d"%n,[(-.52,.002),(-.42,.14),(-.22,.27),(.06,.36),(.40,.40)],"spin",24,"z",Pt(sg*x,y,s0))
    lathe("body",[(q-L.MAST,r) for q,r in ((8.9,.01),(9.4,.32),(10.4,.52),(13.4,.52),(14.6,.30),(15.2,.01))],"skin",22,"z",(sg*7.55,W.Y(7.55)-1.06,0)); box("body",Pt(sg*7.55,W.Y(7.55)-.52,11.9),(.06,.34,1.4),"skin",bev=.02)
    M.blob("body",(sg*2.02,1.36,14.0),(.72,.72,3.9),"skin",22,14); M.blob("body",(sg*20.24,5.62,11.6),(.06,.08,.34),"navl" if sg<0 else "navr",10,6)
    T=Wing(lin([(0,24.6),(8.0,26.7)]),lin([(0,4.3),(8.0,1.9)]),5.02,lin([(0,.50),(8.0,.20)])); T.put("body",[.3,1.8,3.6,5.6,7.4,8.0],sg,0,.68,8); T.panel("elev",sg,.75,7.7,.682); part("body"); T.put("body",[7.72,8.0],sg,.68,1.,4)
    bogie("m0"+d,sg*2.05,14.0,1.5,.66,.24,(-.80,.80),.15,0,None); part("body")
bogie("nl",0,3.5,1.3,.46,.17,(0,),.24,.05,(0,1.4,4.4)); part("body")
R=[(5.05,21.2,28.3,.66),(6.4,22.6,28.5,.54),(8.8,24.6,28.8,.38),(11.0,26.1,29.05,.25),(11.7,26.9,29.0,.18)]; fin("body",R,0,.70); rudder("rudder",R,.702); part("body"); grid("body",[[Pt(sg_*w,y_,s) for sg_,w in ((-1,.12),(0,.18),(1,.12))] for s,y_ in ((16.6,5.18),(19.4,5.52),(22.2,6.1))],kind="skin",out=(0,1,0))
# ---------------------------------------------- the battery on the left side
def port(s,y,w,h): x=H.pt(s,math.pi)[0]; box("body",(x+.05,y,s-L.MAST),(.09,h,w),"dark",bev=.03); return x
x=port(18.2,2.36,.52,.50); part("gun1",Pt(x+.2,2.36,18.2),(0,0,1)); cyl("gun1",Pt(x+.5,2.40,18.2),Pt(x-1.65,2.16,18.2),.115,"gun",18); cyl("gun1",Pt(x+.4,2.40,18.2),Pt(x-.55,2.29,18.2),.19,"steel",18); cyl("gun1",Pt(x-1.40,2.19,18.2),Pt(x-1.68,2.155,18.2),.155,"gun",16); [cyl("gun1",Pt(x+.4,2.60,18.2+q),Pt(x-.5,2.50,18.2+q),.055,"steel",10) for q in (-.12,.12)]
part("body"); x=port(16.9,2.30,.34,.40); part("gun2",Pt(x+.2,2.30,16.9),(0,0,1)); cyl("gun2",Pt(x+.4,2.34,16.9),Pt(x-1.45,2.14,16.9),.062,"gun",14); lathe("gun2",[(0,.062),(.18,.13)],"gun",14,"x",Pt(x-1.60,2.12,16.9)) if 0 else cyl("gun2",Pt(x-1.40,2.145,16.9),Pt(x-1.58,2.125,16.9),.11,"gun",14); cyl("gun2",Pt(x+.4,2.34,16.9),Pt(x-.42,2.25,16.9),.12,"steel",14)
part("body"); x=port(7.0,2.26,.32,.34); part("gun3",Pt(x+.2,2.26,7.0),(0,0,1)); [cyl("gun3",Pt(x+.3,2.30+math.sin(a)*.075,7.0+math.cos(a)*.075),Pt(x-1.05,2.15+math.sin(a)*.075,7.0+math.cos(a)*.075),.028,"gun",8) for a in np.linspace(0,2*math.pi,6)[:-1]]; cyl("gun3",Pt(x+.3,2.30,7.0),Pt(x-.30,2.23,7.0),.15,"steel",14)
part("body"); M.blob("body",(H.pt(4.4,math.pi)[0]-.05,1.75,4.4),(.34,.36,.36),"dark",18,12); M.blob("body",(H.pt(4.4,math.pi)[0]-.33,1.75,4.4),(.10,.20,.20),"lens",14,8); M.blob("body",(H.pt(20.4,math.pi)[0]+.06,2.9,20.4),(.32,.30,.30),"dark",16,10); M.blob("body",(0,1.0,1.9),(.30,.30,.32),"dark",16,10)
[cyl("body",Pt(0,5.16,s),Pt(0,5.74,s+.26),.026,"dark",6) for s in (5.4,7.6,19.4)]; M.blob("body",(0,5.24,8.4),(.16,.14,.28),"red",12,8); M.blob("body",(0,.88,9.4),(.16,.12,.28),"red",12,8); box("body",Pt(0,5.30,6.6),(.34,.12,.8),"skin",bev=.07); M.blob("body",(0,5.24,19.9),(.46,.30,1.2),"radome",16,10)
[box("body",Pt(sg*1.36,H.B(22.6)+.60,22.6),(.10,.30,.62),"dark",bev=.04) for sg in (-1,1)]
deck(-.62,3.62,3.6,1.35,3,.62)
num=label("ПРИЗРАК"); t2=label("МОНОЛИТ · 130")
def base(g,k,X,Y,Z,ax,Ny,w):
    c=np.ones(X.shape+(3,))*np.array((92,97,102.)); q=np.floor(Z/1.4)*7+np.floor(ax/1.7)*3+np.floor(Y/1.0)*5; return c*(1+.040*np.sin(q*2.1))[...,None]
def marks(c,g,k,X,Y,Z,ax,Ny):
    if k=="skin" and g["part"]=="body" and "hull" in g:
        c=np.where(((Z<.9)&(ax<1.4))[...,None],np.array((60,63,66.)),c); d=panes(Z,Y,ax,((1.86,2.62),(2.72,3.42)),lambda z:np.interp(z,[1.8,2.6,3.4],[3.42,3.52,3.70]),lambda z:np.interp(z,[1.8,2.2,2.6,3.4],[3.62,4.12,4.42,4.56]),.98)
        f=np.maximum.reduce([np.abs((ax-.5))-.43,1.55-Z,Z-2.52,3.44-Y,Y-4.36]); d=np.minimum(d,f); lo=panes(Z,Y,ax,((2.05,2.65),(2.75,3.30)),lambda z:np.full(z.shape,2.62),lambda z:np.full(z.shape,3.16),1.3); d=np.minimum(d,lo); c=glasspaint(c,np.where(Z<3.6,d,9),Y,3.4,4.6)
        for z0 in (8.4,): q=rrect(Z,Y,z0-.26,z0+.26,3.1,3.6,.10); c=np.where((q<.05)[...,None],np.array((52,55,58.)),c); c=np.where((q<0)[...,None],np.array((40,54,62.)),c)
        ok=(np.abs(Ny)<.8)&(ax>1.4); u,v=side(X,Z,8.9,12.4,Y,3.3,4.0); c=stamp(c,u,v,ok&(X>0),num,(34,36,38)); u,v=side(X,Z,4.6,6.6,Y,3.55,3.92); c=stamp(c,u,v,ok,t2,(38,40,42))
        for z0,z1,y0,y1 in ((4.2,5.4,1.05,2.9),(17.4,19.0,1.45,3.4)): q=np.abs(rrect(Z,Y,z0,z1,y0,y1,.12)); c=np.where(((q<.02)&(ax>1.5))[...,None],c*.72,c)
    if k=="cowl": c=np.where(((Z%1.4)<.03)[...,None],c*.8,c)
    if k=="wing" and g["part"]=="body": c=usaf(c,X-np.where(X<0,-1,1)*15.2,-(Z-11.4),(np.abs(Ny)>.4)&(X*Ny<0),.78,(56,59,62))
    if k=="fin": c=np.where(((Y>9.6)&(Y<10.5))[...,None],np.array((150,30,30.)),c)
    return c
FLAT.update(cowl=(88,93,98),gun=(48,50,52))
if __name__=="__main__": finish("ac130",painter(base,(1.5,.9),1.9,marks,.07,8),115)
