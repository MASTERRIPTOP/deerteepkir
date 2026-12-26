# -*- coding: utf-8 -*-
"""MONOLITH TPz Fuchs EloKa, in METRES: six-wheeled boat-shaped carrier 7.3 long, 2.98 wide, with the jammer's telescopic mast."""
from riglib import *
B="body"; part(B); AX=(-2.32,-.57,1.48); R=.63; TX=1.285
# ------------------------------------------------------------------ hull: lower boat, belt line, sloped upper sides
W0,W1,W2=.92,1.46,1.10; YB,Y0,Y1,YT=.50,1.02,1.42,2.30                     # keel, lower edge of the side, belt, roof
st=[(-3.66,1.12,1.50),(-3.05,None,None)]
S=lambda z:[(z,)]
def sec(z,yb,y0,y1,yt,w0,w1,w2): return [(-w0,yb,z),(-w1,y0,z),(-w1,y1,z),(-w2,yt,z),(w2,yt,z),(w1,y1,z),(w1,y0,z),(w0,yb,z)]
X=[sec(-2.86,YB+.06,Y0,Y1,1.66,W0,W1,1.40),sec(-2.05,YB,Y0,Y1,YT,W0,W1,W2),sec(3.18,YB,Y0,Y1,YT,W0,W1,W2),sec(3.60,YB+.42,Y0+.12,Y1,YT-.06,W0,W1-.02,W2)]
nrm=[(-1,-.7,0),(-1,0,0),(-1,.42,0),(0,1,0),(1,.42,0),(1,0,0),(1,-.7,0),(0,-1,0)]
CUT=lambda z:max([Y0]+[R+math.sqrt(max(0,.725**2-(z-a)**2)) for a in AX if abs(z-a)<.725])      # wheel arches cut out of the side
for a,b in ((1,2),(2,3)):
    for i in range(8):
        if a==1 and i in(0,1,5,6): continue
        j=(i+1)%8; n=np.array(nrm[i],float)
        quad(B,X[a][i],X[b][i],X[b][j],X[a][j],"paint",tuple(n))
for i in (7,): j=(i+1)%8; quad(B,X[0][i],X[1][i],X[1][j],X[0][j],"paint",tuple(np.array(nrm[i],float)))
for sg in (-1,1):
    zs=sorted({-2.86,3.18,*[max(-2.86,min(3.18,a+.725*math.sin(t))) for a in AX for t in np.linspace(-math.pi/2,math.pi/2,15)]})
    grid(B,[[(sg*W1,CUT(z),z) for z in zs],[(sg*W1,Y1,z) for z in zs]],out=(sg,0,0),kind="paint")
    ed=[-2.86]+[e for a in AX for e in (a-.725,a+.725)]+[3.18]
    for u,v in zip(ed[2::2],ed[3::2]):
        if v-u>.02: quad(B,(sg*W0,YB,u),(sg*W0,YB,v),(sg*W1,Y0,v),(sg*W1,Y0,u),"paint",(sg,-.7,0)); [quad(B,(sg*W0,YB,e),(sg*W1,Y0,e),(sg*W1,Y0,e),(sg*W0,Y0,e),"dark",(0,0,d)) for e,d in ((u,-1),(v,1))]
    for a in AX: zz=np.linspace(a-.725,a+.725,15); grid(B,[[(sg*W0,YB,z) for z in zz],[(sg*W0,max(YB+.01,R+math.sqrt(max(0,.725**2-(z-a)**2))),z) for z in zz]],out=(sg,0,0),kind="dark")
q=X[3]; quad(B,q[1],q[6],q[5],q[2],"paint",(0,0,1)); quad(B,q[2],q[5],q[4],q[3],"paint",(0,.1,1)); quad(B,q[0],q[7],q[6],q[1],"paint",(0,-.6,1))
# nose: long glacis, chin
NZ,NY=-3.66,1.22; NW=1.36
quad(B,(-NW,NY,NZ),(NW,NY,NZ),(1.40,1.66,-2.86),(-1.40,1.66,-2.86),"paint",(0,1,-.6)); quad(B,(-NW,NY,NZ),(NW,NY,NZ),(W1,Y0,-2.86),(-W1,Y0,-2.86),"paint",(0,-1,-.5)); quad(B,(-W1,Y0,-2.86),(W1,Y0,-2.86),(W0,YB+.06,-2.86),(-W0,YB+.06,-2.86),"paint",(0,-.4,-1))
for sg in (-1,1): grid(B,[[(sg*NW,NY,NZ),(sg*NW,NY,NZ)],[(sg*W1,Y0,-2.86),(sg*W1,Y1,-2.86)]],out=(sg,0,-.3),kind="paint"); grid(B,[[(sg*NW,NY,NZ),(sg*W1,Y1,-2.86)],[(sg*NW,NY,NZ),(sg*1.40,1.66,-2.86)]],out=(sg,.6,-.3),kind="paint")
# windscreen: two big armoured panes, sloped; side windows
part("glass"); f0,f1=[(-1.40,1.66,-2.86),(1.40,1.66,-2.86)],[(1.10,2.30,-2.05),(-1.10,2.30,-2.05)]
face(B,[f0[0],f0[1],f1[0],f1[1]],[(.07,.475,.12,.80),(.525,.93,.12,.80)],(0,.75,-1),"paint","glass",.035)
for sg in (-1,1):
    face(B,[(sg*1.46,1.42,-2.86),(sg*1.46,1.42,-1.20),(sg*1.12,2.26,-1.20),(sg*1.12,2.26,-2.05)],[],(sg,.42,0)) if False else None
    grid(B,[[(sg*1.46,1.42,-2.86),(sg*1.46,1.42,-2.05)],[(sg*1.40,1.66,-2.86),(sg*1.10,2.30,-2.05)]],out=(sg,.42,-.1),kind="paint")
    # doors with windows, laid on the sloped side
    s=lambda z,y,e=0.:(sg*(1.46-(y-1.42)*.36/.88+e),y+e*.4,z); d="door_"+("l" if sg<0 else "r"); part(d,(sg*1.46,1.6,-1.98),(0,1,0)); e=.022
    quad(d,(sg*(1.46+e),1.04,-1.98),(sg*(1.46+e),1.04,-1.06),(sg*(1.46+e),1.42,-1.06),(sg*(1.46+e),1.42,-1.98),"paint",(sg,0,0)); face(d,[s(-1.98,1.42,e),s(-1.06,1.42,e),s(-1.06,2.18,e),s(-1.98,2.18,e)],[(.10,.88,.30,.88)],(sg,.42,0),"paint",d); box(d,(sg*(1.46+.04),1.34,-1.16),(.016,.02,.07),"steel"); part(B)
    # stowage, vents, tools along the side
    for z in (.10,1.0,1.95,2.80): quad(B,s(z-.36,1.52,.012),s(z+.36,1.52,.012),s(z+.36,2.12,.012),s(z-.36,2.12,.012),"paint",(sg,.42,0)); box(B,s(z,1.50,.02),(.014,.02,.06),"steel")
    if sg>0:
        for k in range(7): a=s(.62+.0,1.62+k*.07,.03); box(B,(a[0],a[1],.10),(.012,.016,.30),"dark",rot((0,0,1),20))
        cyl(B,(1.30,2.10,-.86),(1.30,2.10,.62),.075,"burnt",16); cyl(B,(1.30,2.10,-.86),(1.34,2.30,-1.02),.06,"burnt",14); box(B,(1.30,2.10,-.1),(.09,.09,.03),"steel")
    else:
        cyl(B,(sg*1.505,1.30,.3),(sg*1.505,1.30,1.5),.018,"wood",8); box(B,(sg*1.505,1.30,1.60),(.02,.09,.13),"steel"); cyl(B,(sg*1.505,1.18,.9),(sg*1.505,1.18,2.3),.03,"steel",8)
    # wheel arches: dark pockets, mud flaps
    for z in AX:
        for k in range(8):
            t0,t1=[math.radians((k+j)*22.5) for j in (0,1)]; f=lambda t,x:(x,R+math.sin(t)*.725,z-math.cos(t)*.725); m=(t0+t1)/2; quad(B,f(t0,sg*.93),f(t0,sg*1.47),f(t1,sg*1.47),f(t1,sg*.93),"dark",(0,-math.sin(m),math.cos(m)))
        cyl(B,(sg*.5,R,z),(sg*1.12,R,z),.10,"dark",12)
    # lamps, hooks, mirrors
    lathe(B,[(-3.50,.002),(-3.50,.085),(-3.46,.10),(-3.30,.10)],"lamp",20,"z",(sg*1.12,1.47,0),(0,0,-1)); box(B,(sg*1.12,1.46,-3.36),(.13,.12,.12),"paint",bev=.02); lathe(B,[(-3.495,.002),(-3.495,.04),(-3.47,.05)],"amber",14,"z",(sg*1.31,1.42,0),(0,0,-1))
    cyl(B,(sg*1.24,2.06,-2.38),(sg*1.62,2.12,-2.62),.014,"steel",6); box(B,(sg*1.66,2.02,-2.62),(.09,.17,.03),"dark",bev=.01); quad(B,(sg*1.58,1.87,-2.588),(sg*1.74,1.87,-2.588),(sg*1.74,2.17,-2.588),(sg*1.58,2.17,-2.588),"mirror",(0,0,1))
    box(B,(sg*.55,1.06,-3.44),(.05,.06,.10),"steel"); box(B,(sg*1.18,1.62,3.615),(.10,.055,.012),"redlamp"); box(B,(sg*1.02,1.62,3.61),(.05,.05,.012),"amber")
    # propellers for swimming in rings
    c=(sg*1.05,.86,3.62); lathe(B,[(3.56,.21),(3.56,.235),(3.74,.235),(3.74,.21),(3.56,.21)],"paint",26,"z",(c[0],c[1],0)); lathe(B,[(3.58,.05),(3.70,.05),(3.73,.002)],"steel",14,"z",(c[0],c[1],0)); [box(B,(c[0]+math.cos(a)*.12,c[1]+math.sin(a)*.12,3.65),(.075,.035,.008),"steel",rot((0,0,1),math.degrees(a))@rot((1,0,0),35)) for a in (0,2.09,4.19)]
# rear doors
for sg in (-1,1): box(B,(sg*.46,1.52,3.605),(.42,.52,.018),"paint",bev=.0); box(B,(sg*.10,1.50,3.635),(.02,.09,.02),"steel"); box(B,(sg*.46,1.80,3.628),(.13,.07,.012),"dark"); [box(B,(sg*.90,y,3.62),(.03,.05,.03),"steel") for y in (1.2,1.86)]
box(B,(0,.95,3.62),(.80,.05,.05),"steel"); lathe(B,[(3.60,.06),(3.74,.05),(3.76,.09),(3.80,.09),(3.80,.002)],"steel",16,"z",(0,.95,0))
box(B,(0,1.40,-3.42),(.62,.012,.24),"paint",rot((1,0,0),-29)); [cyl(B,(x,1.72,-2.86),(x+.30,2.04,-2.44),.011,"dark",6) for x in (-1.0,.18)]
# ------------------------------------------------------------------ roof: hatches, periscopes, generator, smoke launchers, whips
for x in (-.58,.58): lathe(B,[(2.30,.33),(2.35,.33),(2.38,.29),(2.385,.002)],"paint",28,"y",(x,0,-1.55)); [box(B,(x+math.cos(a)*.40,2.345,-1.55+math.sin(a)*.40),(.07,.045,.05),"dark",rot((0,1,0),-math.degrees(a)+90),bev=.01) for a in (-2.4,-1.57,-.74)]
box(B,(.52,2.44,2.62),(.46,.14,.62),"paint",bev=.03); [box(B,(.52,2.585,2.2+k*.14),(.36,.006,.035),"dark") for k in range(7)]; box(B,(-.58,2.40,2.62),(.38,.10,.60),"paint",bev=.03)
for sg in (-1,1):
    for k in range(3): a=V3((sg*(.72+.14*k),2.42,.22)); d=V3((sg*.55,.55,-.6+.35*k)); d/=np.linalg.norm(d); cyl(B,tuple(a),tuple(a+d*.24),.042,"dark",12)
    cyl(B,(sg*.98,2.30,3.02),(sg*1.02,4.6,3.16),.012,"dark",6,r2=.005); lathe(B,[(2.30,.05),(2.40,.04),(2.44,.02)],"steel",12,"y",(sg*.98,0,3.02))
rails(B,.98,2.30,-1.0,3.3,.08,5); rails(B,-.98,2.30,-1.0,3.3,.08,5)
lathe(B,[(2.30,.36),(2.44,.36),(2.50,.30),(2.50,.18)],"paint",32,"y",(0,0,1.05)); lathe(B,[(2.50,.18),(2.62,.17),(2.62,.12)],"steel",24,"y",(0,0,1.05)); [box(B,(math.cos(a)*.40,2.38,1.05+math.sin(a)*.40),(.10,.08,.025),"paint",rot((0,1,0),-math.degrees(a))) for a in (.6,1.9,3.3,4.7)]
# ------------------------------------------------------------------ telescopic mast, stowed height; the renderer pulls the sections up
for i,(r,y0,y1) in enumerate(((.105,1.30,2.72),(.085,1.34,2.78),(.065,1.38,2.84))):
    n=part("mast%d"%i,(0,2.6,1.05),(0,1,0)); lathe(n,[(y0,r),(y1,r),(y1,r+.022),(y1+.05,r+.022),(y1+.05,r-.01)],"steel" if i else "paint",22,"y",(0,0,1.05))
n=part("head",(0,2.9,1.05),(0,1,0)); lathe(n,[(2.86,.10),(3.02,.10),(3.06,.06),(3.06,.002)],"paint",20,"y",(0,0,1.05)); box(n,(0,3.10,1.05),(.07,.09,.12),"dark",bev=.02)
for sg,yy in ((-1,3.30),(1,3.30)):                                       # log-periodic booms, one flat and one upright
    x=sg*.34; cyl(n,(x,yy,1.62),(x,yy,-.10),.022,"steel",10); cyl(n,(0,3.12,1.05),(x,yy,1.05),.030,"steel",10)
    for k in range(9):
        z=1.52-k*.185; L=.62*(.84**k); a,b=((x,yy-L,z),(x,yy+L,z)) if sg<0 else ((x-L*.98,yy,z),(x+L*.98,yy,z)); cyl(n,a,b,.011,"white",7)
    box(n,(x,yy,-.12),(.03,.03,.04),"red",bev=.008)
tyre_wheel(R,.21,.58,22,10,)
i=part("inside"); box(i,(0,1.62,-2.30),(1.02,.10,.22),"dark",bev=.04); quad(i,(-.20,1.78,-2.12),(.30,1.78,-2.12),(.30,1.58,-2.10),(-.20,1.58,-2.10),"screen",(0,.2,1))
for x in (-.62,.62): box(i,(x,1.30,-1.62),(.24,.07,.24),"dark",bev=.03); box(i,(x,1.66,-1.34),(.24,.36,.05),"dark",bev=.03)
n=part("driver"); M.blob(n,(-.62,1.62,-1.56),(.21,.28,.16),"suit"); M.blob(n,(-.62,1.98,-1.58),(.125,.145,.145),"helmet"); M.blob(n,(-.62,1.96,-1.67),(.095,.06,.09),"visor")
LT=(30,32,28); MK=[("body","MONOLITH",1.46,1.30,2.02,.17,1.12,LT),("body","EloKa",2.60,.62,1.38,.15,1.3,LT),("body","Y-404 712",-3.3,.0001,0,.0001,9,LT)][:2]
if __name__=="__main__": M.finish("fuchs",make_painter((78,88,62),(92,70,48),(44,46,42),1.15,(.30,.55),(70,78,56),MK),150)
