# -*- coding: utf-8 -*-
"""MONOLITH Jagdtiger, in METRES: hull 7.5 long, 3.6 wide, 2.95 high, 128 mm gun reaching 10.65 over all. y above ground, z=0 hull centre, front -Z."""
from tracklib import *
B="hull"; part(B); RD=1.86; XI,XO=.98,1.80; Ys=1.10
# lower tub, long sloped glacis, stern
sweep(B,[(-3.72,1.06),(-2.36,RD),(-1.0,RD),(1.95,RD),(3.42,RD),(3.72,1.0),(3.52,.50,"dark"),(-3.05,.50)],-XI,XI)
xu=lambda y:XO-(XO-1.50)*(y-Ys)/(RD-Ys)                                          # side plates lean inwards
for sg in (-1,1):
    grid(B,[[(sg*XI,y,z) for z,y in ((-3.72,1.06),(-2.9,1.5),(1.2,1.5),(3.6,1.35))],[(sg*XI,y,z) for z,y in ((-3.05,.50),(-2.0,.50),(1.2,.50),(3.52,.50))]],out=(sg,0,0),kind="dark")
    # glacis carried out over the tracks, sponson sides, floor, stern
    quad(B,(sg*XI,1.06,-3.72),(sg*XO,1.10,-3.66),(sg*1.50,RD,-2.36),(sg*XI,RD,-2.36),"paint",(0,.86,-.5)); 
    quad(B,(sg*XO,Ys,-3.66),(sg*XO,Ys,3.55),(sg*1.50,RD,3.42),(sg*1.50,RD,-2.36),"paint",(sg,.4,0)); quad(B,(sg*XI,Ys,-3.66),(sg*XO,Ys,-3.66),(sg*XO,Ys,3.55),(sg*XI,Ys,3.55),"dark",(0,-1,0))
    quad(B,(sg*XI,Ys,3.55),(sg*XO,Ys,3.55),(sg*1.50,RD,3.42),(sg*XI,RD,3.42),"paint",(0,.1,1)); quad(B,(sg*XI,RD,-2.36),(sg*1.50,RD,-2.36),(sg*1.50,RD,3.42),(sg*XI,RD,3.42),"paint",(0,1,0))
    pair(B,[(sg*XI,1.10,-3.62),(sg*XO,1.10,-3.62),(sg*XO,.86,-3.86),(sg*XI,.86,-3.86)],(0,.6,-1))                             # front fenders
    for z0,z1 in ((-3.35,-2.38),(-2.34,-1.36),(-1.32,-.34),(-.30,.68),(.72,1.70),(1.74,2.72),(2.76,3.50)):                    # thin side skirts, one bent, one lost on the left
        if sg<0 and z0==1.74: continue
        e=.035 if sg>0 and z0==-.30 else 0
        pair(B,[(sg*(XO+.012),Ys+.03,z0),(sg*(XO+.012),Ys+.03,z1),(sg*(XO+.012+e),.86,z1),(sg*(XO+.012),.88,z0)],(sg,0,0))
        for z in (z0+.12,z1-.12): box(B,(sg*(XO+.02),Ys+.0,z),(.012,.03,.025),"steel")
    cyl(B,(sg*.72,.80,-3.50),(sg*.72,.80,-3.74),.07,"steel",12); box(B,(sg*.72,.80,-3.72),(.04,.12,.06),"steel",bev=.01)
    cyl(B,(sg*.72,.80,3.50),(sg*.72,.80,3.82),.07,"steel",12)
    for z in (-1.8,0,1.8): box(B,(sg*(xu(1.45)+.02),1.45,z),(.012,.02,.35),"steel",rot((0,0,1),sg*21))
# spare track links hung on the casemate sides, tools, cable
for sg in (-1,1):
    for k in range(5):
        z=-.35+k*.44; y=2.28; x=1.48-(y-RD)*.42; R=rot((0,0,1),sg*22)
        box(B,(sg*(x+.045),y,z),(.035,.30,.16),"track",R,.01); box(B,(sg*(x+.085),y+.05,z),(.03,.05,.05),"track",R,.01)
        box(B,(sg*(x+.03),y+.33,z),(.03,.02,.10),"steel",R)
cable(B,[(1.60,1.72,-2.2),(1.62,1.69,-.8),(1.60,1.73,.7),(1.62,1.69,2.2),(1.58,1.75,3.1)],.022); box(B,(-1.63,1.66,2.3),(.03,.03,.62),"wood",rot((0,0,1),22)); box(B,(-1.63,1.66,1.58),(.03,.10,.12),"steel",rot((0,0,1),22))
# glacis furniture: driver's periscope hood, ball mount of the hull machine gun, one head lamp
n=V3((0,.86,-.5));n/=np.linalg.norm(n); gl=lambda x,t:V3((x,1.06+(RD-1.06)*t,-3.72+1.36*t))
c=gl(.74,.55); M.blob(B,(c[0],c[1],c[2]),(.21,.21,.21),"paint",18,10); M.blob(B,tuple(c+n*.12),(.12,.12,.12),"steel",14,8); d=V3((0,.02,-1)); cyl(B,tuple(c+n*.16),tuple(c+n*.16+d*.42),.024,"dark",10)
c=gl(0,.92); lathe(B,[(c[1]+.02,.05),(c[1]+.16,.05)],"steel",12,"y",(0,0,c[2])); lathe(B,[(c[2]-.18,.002),(c[2]-.18,.10),(c[2]-.05,.11),(c[2]+.03,.06),(c[2]+.04,.002)],"paint",18,"z",(0,c[1]+.22,0)); lathe(B,[(c[2]-.183,.092),(c[2]-.184,.002)],"lamp",18,"z",(0,c[1]+.22,0),(0,0,-1))
for x in (-.62,.62): hatch(B,x,RD,-1.95,.24); scope(B,x,RD,-2.27,.10)
lathe(B,[(RD,.14),(RD+.08,.13),(RD+.10,.002)],"paint",20,"y",(0,0,-1.75))
# engine deck: two round fans, grilles, exhausts on the stern
box(B,(0,RD+.012,2.72),(.62,.014,.55),"paint",bev=.01)
for sg in (-1,1):
    for z in (2.40,3.02): 
        box(B,(sg*1.05,RD+.012,z),(.36,.014,.24),"paint",bev=.01); [box(B,(sg*1.05,RD+.035,z-.19+j*.063),(.32,.010,.012),"dark") for j in range(7)]
    x=sg*.42; box(B,(x,1.34,3.74),(.13,.20,.10),"paint",bev=.02); cyl(B,(x,1.10,3.84),(x,1.72,3.84),.085,"burnt",16); cyl(B,(x,1.72,3.84),(x,1.98,3.96),.085,"burnt",16); lathe(B,[(1.30,.10),(1.34,.10)],"steel",16,"y",(x,0,3.84))
    box(B,(sg*1.30,1.42,3.56),(.20,.28,.05),"paint",bev=.02)
hatch(B,0,RD+.02,2.72,.26); box(B,(0,1.0,3.72),(.30,.09,.05),"steel",bev=.02); box(B,(-1.0,.92,3.66),(.05,.05,.02),"redlamp")
# ===================================================================== casemate, part of the hull: 250 mm in front
Yr=2.80; f0,f1=-1.02,-.70; xb=1.52; xt=1.14
# its front wall has a hole for nothing: the mantlet covers it
quad(B,(-xb,RD,f0),(xb,RD,f0),(xt,Yr,f1),(-xt,Yr,f1),"paint",(0,.33,-1)); quad(B,(-xb,RD,2.02),(xb,RD,2.02),(xt,Yr,1.86),(-xt,Yr,1.86),"paint",(0,.15,1))
for sg in (-1,1): quad(B,(sg*xb,RD,f0),(sg*xb,RD,2.02),(sg*xt,Yr,1.86),(sg*xt,Yr,f1),"paint",(sg,.42,0)); box(B,(sg*.35,2.30,1.965),(.33,.32,.03),"paint",rot((1,0,0),-9),.012); [box(B,(sg*.70,y,1.99-(y-RD)*.17),(.05,.05,.03),"steel") for y in (2.08,2.52)]
grid(B,[[(x,Yr,z) for x in np.linspace(-xt,xt,5)] for z in (f1,.2,1.0,1.86)],out=(0,1,0),kind="paint")
box(B,(0,2.30,2.0),(.02,.22,.02),"steel")
# roof: commander's hatch, sight slot with the periscopic sight, ventilator, close-defence weapon
grid(B,[[(-.62+math.cos(t)*r,Yr+.022,-.18+math.sin(t)*r) for t in np.linspace(math.pi,2*math.pi,18)] for r in (.40,.30)],out=(0,1,0),kind="paint"); grid(B,[[(-.62+math.cos(t)*r,Yr+.012,-.18+math.sin(t)*r) for t in np.linspace(math.pi,2*math.pi,18)] for r in (.30,.002)],out=(0,1,0),kind="dark")
box(B,(-.62,Yr+.13,-.38),(.07,.13,.09),"paint",bev=.02); quad(B,(-.67,Yr+.23,-.473),(-.57,Yr+.23,-.473),(-.57,Yr+.13,-.473),(-.67,Yr+.13,-.473),"lens",(0,0,-1))
scope(B,.55,Yr,-.42,.11,-10); scope(B,-1.0,Yr,.35,.10,80); scope(B,.98,Yr,.45,.10,-80); lathe(B,[(Yr,.17),(Yr+.07,.16),(Yr+.10,.09),(Yr+.105,.002)],"paint",24,"y",(.10,0,.55)); lathe(B,[(Yr,.12),(Yr+.03,.12),(Yr+.03,.06),(Yr+.005,.06),(Yr+.004,.002)],"steel",18,"y",(-.55,0,1.45))
cyl(B,(-1.0,Yr,1.62),(-1.0,Yr+.15,1.62),.035,"dark",10); cyl(B,(-1.0,Yr+.15,1.62),(-1.0,Yr+1.9,1.62),.010,"dark",6,r2=.004)
for x,z in ((-.95,-.55),(.95,-.55),(-.95,1.7),(.95,1.7)): lathe(B,[(Yr,.045),(Yr+.05,.045),(Yr+.05,.002)],"steel",10,"y",(x,0,z))
part("hullhatch",(.60,Yr+.02,1.30),(1,0,0)); lathe("hullhatch",[(Yr,.30),(Yr+.045,.29),(Yr+.06,.24),(Yr+.065,.002)],"paint",28,"y",(.60,0,1.00),(0,1,0)); lathe("hullhatch",[(Yr+.002,.29),(Yr,.002)],"dark",28,"y",(.60,0,1.00),(0,-1,0)); box("hullhatch",(.60,Yr+.075,.86),(.07,.014,.02),"steel")
# ====================================================================== gun: swings in the front wall round (0,-1.05)
GY,GZ=2.22,-1.05; part("turret",(0,GY,GZ),(0,1,0)); lathe("turret",[(-.60,.40),(-1.02,.50),(-1.12,.52),(-1.20,.48)],"paint",34,"z",(0,GY,0))
part("gun",(0,GY,GZ),(1,0,0)); lathe("gun",[(-.95,.42),(-1.18,.46),(-1.42,.43),(-1.66,.345),(-1.92,.265),(-2.20,.225),(-2.42,.205),(-2.44,.150)],"paint",36,"z",(0,GY,0))
for k in range(8): t=k*math.pi/4+.2; box("gun",(math.cos(t)*.21,GY+math.sin(t)*.21,-2.36),(.02,.02,.02),"steel",rot((0,0,1),math.degrees(t)))
part("barrel",(0,GY,GZ),(1,0,0)); gun(-6.95,0,GY,[(-2.35,.150),(-2.50,.158),(-3.80,.146),(-3.84,.140),(-5.40,.120),(-5.44,.114),(-6.78,.102),(-6.80,.112),(-6.93,.112)],.066)
road(.40,.105,style="steel"); ends(.32,.40,.13,18,.27); link(.40,.152,False)
G,Br,Y=(74,86,56),(98,58,40),(168,146,98)
def extra(c,pt,k,X,Y_,Z,ax,Ny):
    if pt==B and k=="paint":                                                                     # Zimmerit ridges on the steep plates, ambush dots everywhere
        w=(np.abs(Ny)<.60)&(Y_<1.9); c=np.where(w[...,None],c*(1+.10*np.sign(np.sin(Y_*105+.6*np.sin(Z*9))))[...,None],c)
    if k in("paint","barrel") and pt!="link":
        h=np.sin(X*31+Y_*17+3*np.sin(Z*11))*np.sin(Z*29+Y_*23+2*np.sin(X*13)); c=np.where((h>.955)[...,None],np.array((186,166,116.)),c)
    return c
LT=(226,222,206)
MK=[(B,"MONOLITH",2.72,1.0,1.62,.15,1.45,LT)]
if __name__=="__main__": M.finish("jagdtiger",make_painter(Y,G,Br,1.35,(.30,.55),(150,130,88),MK,extra,dust=(120,104,76)))
