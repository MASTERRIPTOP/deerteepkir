# -*- coding: utf-8 -*-
"""MONOLITH T-90M, in METRES: hull 6.86 long, 3.78 wide, turret roof 2.23, gun forward 9.63.
y = height above ground, z = 0 at the hull centre, front is -Z. Wheels and track links are modelled
once at the origin and instanced by the renderer."""
from hardlib import *
M.CG_S,M.WL=0.,0.
# ===================================================================== hull
part("hull")
NZ,RD=-3.43,1.40
sweep("hull",[(NZ,.93),(-2.30,RD),(-1.30,RD),(1.25,RD),(3.18,RD-.05,),(3.36,1.12),(3.20,.60),(2.95,.47,"dark"),(-2.88,.47)],-1.10,1.10)
for sg in (-1,1):                                  # tub sides behind the running gear, sponsons, fenders
    o=(sg,0,0); X=sg*1.10
    up=[(NZ,.93),(-2.30,RD),(1.25,RD),(3.18,RD-.05),(3.36,1.12)]; lo=[(NZ,.93),(-2.88,.47),(1.25,.47),(2.95,.47),(3.36,1.12)]
    grid("hull",[[(X,y,z) for z,y in up],[(X,y,z) for z,y in lo]],out=o,kind="dark")
    box("hull",(sg*1.415,1.245,.36),(.315,.125,2.86),bev=.02)                     # tanks and stowage over the track
    for z0,z1 in ((-2.45,-1.62),(-1.56,-.72),(-.66,.22),(.28,1.18),(1.95,3.12)): box("hull",(sg*1.44,1.385,(z0+z1)/2),(.27,.035,(z1-z0)/2),bev=.02)
    quad("hull",(sg*1.105,1.12,-2.5),(sg*1.73,1.12,-2.5),(sg*1.73,1.10,-3.28),(sg*1.105,1.10,-3.28),"paint",(0,1,0)); quad("hull",(sg*1.105,1.11,-2.5),(sg*1.73,1.11,-2.5),(sg*1.73,1.09,-3.28),(sg*1.105,1.09,-3.28),"dark",(0,-1,0))
    quad("hull",(sg*1.105,1.10,-3.28),(sg*1.73,1.10,-3.28),(sg*1.73,.72,-3.52),(sg*1.105,.72,-3.52),"rubber",(0,.2,-1)); quad("hull",(sg*1.105,1.095,-3.27),(sg*1.73,1.095,-3.27),(sg*1.73,.72,-3.505),(sg*1.105,.72,-3.505),"rubber",(0,-.2,1))
    # skirts: steel panel, soft armour bricks in front, bar armour at the back
    quad("hull",(sg*1.755,1.30,-3.05),(sg*1.755,1.30,1.75),(sg*1.755,.62,1.75),(sg*1.755,.62,-2.80),"paint",o); quad("hull",(sg*1.745,1.30,-3.05),(sg*1.745,1.30,1.75),(sg*1.745,.62,1.75),(sg*1.745,.62,-2.80),"dark",(-sg,0,0))
    q=[(sg*1.757,.66,-2.86),(sg*1.757,.66,1.70),(sg*1.757,1.28,1.70),(sg*1.757,1.28,-3.0)]
    if sg>0: q=[q[1],q[0],q[3],q[2]]
    tiles("hull",q,8,1,.105,gap=.02,kind="era",bev=.03)
    for k in range(9): box("hull",(sg*1.84,.60+k*.082,2.48),(.012,.016,.70),"bar")
    for z in (1.80,2.25,2.70,3.16): box("hull",(sg*1.822,.93,z),(.010,.35,.018),"bar")
    for z in (1.85,3.1): box("hull",(sg*1.78,1.24,z),(.05,.018,.018),"bar")
    box("hull",(sg*1.18,1.08,-3.30),(.085,.085,.06),"dark",bev=.02);lathe("hull",[(-3.375,.002),(-3.375,.065),(-3.35,.075)],"lamp",16,"z",(sg*1.18,1.08,0),(0,0,-1))
    for dx in (-.10,.10): box("hull",(sg*1.18+dx,1.10,-3.38),(.008,.11,.008),"steel")
    box("hull",(sg*1.18,1.21,-3.36),(.108,.008,.03),"steel")
    cyl("hull",(sg*.72,.80,-3.36),(sg*.72,.80,-3.56),.055,"steel",10); lathe("hull",[(sg*.72-.03,.05),(sg*.72-.03,.10),(sg*.72+.03,.10),(sg*.72+.03,.05)],"steel",14,"x",(0,.80,-3.56))
    cyl("hull",(sg*.72,.80,3.25),(sg*.72,.80,3.46),.05,"steel",10)
    box("hull",(sg*1.32,1.18,3.27),(.10,.06,.03),"redlamp")
# glacis bricks: two rows either side of the driver's V
gl=lambda x,t:(x,.93+(RD-.93)*t,NZ+(NZ*-1-2.30)*t)
for a,b in ((-1.06,-.36),(-.33,.33),(.36,1.06)): tiles("hull",[gl(b,.05),gl(a,.05),gl(a,.90),gl(b,.90)],2 if abs(a+b)>.1 else 1,3,.075,kind="era")
tiles("hull",[(1.02,.88,-3.40),(-1.02,.88,-3.40),(-1.02,.55,-2.98),(1.02,.55,-2.98)][::-1],4,1,.03,kind="paint")
# driver: hatch, periscopes
lathe("hull",[(RD-.01,.31),(RD+.045,.30),(RD+.06,.25),(RD+.065,.002)],"paint",26,"y",(0,0,-1.86),(0,1,0)); box("hull",(0,RD+.04,-2.20),(.13,.05,.05),"dark",bev=.01); quad("hull",(-.11,RD+.075,-2.252),(.11,RD+.075,-2.252),(.11,RD+.01,-2.252),(-.11,RD+.01,-2.252),"lens",(0,0,-1))
# engine deck: louvres, fan grille, exhaust on the left, log and drums at the back
for z in np.arange(1.50,2.12,.085): box("hull",(0,RD+.012,z),(.86,.018,.022),"dark",rot((1,0,0),24))
box("hull",(0,RD-.005,1.80),(.93,.012,.36),"dark")
for x in np.arange(-.78,.80,.13): box("hull",(x,RD+.005,2.62),(.02,.016,.30),"dark")
box("hull",(0,RD-.012,2.62),(.90,.012,.33),"dark"); box("hull",(.55,RD+.03,1.30),(.30,.03,.12),bev=.015); box("hull",(-.55,RD+.03,1.30),(.30,.03,.12),bev=.015)
box("hull",(-1.70,1.27,1.55),(.11,.11,.36),"burnt",bev=.03)
for z in np.arange(1.26,1.86,.075): box("hull",(-1.815,1.27,z),(.008,.085,.014),"dark")
cyl("hull",(-1.45,.86,3.46),(1.45,.86,3.46),.115,"wood",14)
for x in (-.9,.9): box("hull",(x,.86,3.40),(.02,.15,.10),"steel")
for sg in (-1,1):
    lathe("hull",[(sg*.62-.47,.002),(sg*.62-.47,.25),(sg*.62-.44,.285),(sg*.62-.20,.285),(sg*.62-.19,.297),(sg*.62-.16,.297),(sg*.62-.15,.285),(sg*.62+.15,.285),(sg*.62+.16,.297),(sg*.62+.19,.297),(sg*.62+.20,.285),(sg*.62+.44,.285),(sg*.62+.47,.25),(sg*.62+.47,.002)],"paint",26,"x",(0,1.25,3.74))
    for dx in (-.33,.33): box("hull",(sg*.62+dx,.98,3.56),(.02,.05,.22),"steel"); 
pts=[(1.30,1.435,-2.3),(1.36,1.44,-1.0),(1.30,1.44,.4),(1.38,1.44,1.1)]                         # towing cable
for a,b in zip(pts,pts[1:]): cyl("hull",a,b,.018,"steel",8,cap=False)
box("hull",(-1.36,1.435,-.2),(.02,.015,.55),"wood"); box("hull",(-1.36,1.435,-.82),(.09,.012,.11),"steel")

# =================================================================== turret
TY,TZ=RD,-.20; part("turret",(0,TY,TZ),(0,1,0))
lathe("turret",[(TY-.02,1.10),(TY+.05,1.10)],"dark",36,"y",(0,0,TZ))
# half outlines (x,z) at the foot, belt and roof
foot=[(.42,-1.45),(1.02,-1.05),(1.28,-.35),(1.24,.55),(1.02,1.10),(.95,1.55)]
belt=[(.42,-1.62),(1.12,-1.16),(1.42,-.36),(1.38,.60),(1.10,1.20),(1.02,1.66)]
roof=[(.40,-1.18),(.90,-.86),(1.14,-.26),(1.12,.50),(.98,1.06),(.93,1.60)]
Yf,Yb,Yr=TY+.05,TY+.42,TY+.80
rings=((foot,Yf),(belt,Yb),(roof,Yr))
for sg in (-1,1):
    for (A,ya),(B,yb) in zip(rings,rings[1:]):
        for i in range(5):
            a,b,c,d=(sg*A[i][0],ya,A[i][1]),(sg*A[i+1][0],ya,A[i+1][1]),(sg*B[i+1][0],yb,B[i+1][1]),(sg*B[i][0],yb,B[i][1]); m=(V3(a)+V3(b)+V3(c)+V3(d))/4
            quad("turret",a,b,c,d,"paint",(m[0],(m[1]-Yb)*1.2,m[2]-TZ))
grid("turret",[[(x*k,Yr,z) for k in (-1,-.5,0,.5,1)] for x,z in roof],out=(0,1,0),kind="paint"); grid("turret",[[(x*k,Yf,z) for k in (-1,0,1)] for x,z in foot],out=(0,-1,0),kind="dark")
for (A,ya),(B,yb) in zip(rings,rings[1:]):
    for i,s in ((0,-1),(5,1)): quad("turret",(-A[i][0],ya,A[i][1]),(A[i][0],ya,A[i][1]),(B[i][0],yb,B[i][1]),(-B[i][0],yb,B[i][1]),"dark" if i==0 else "paint",(0,0,s))
# "Relikt" wedge: an arrow of deep bricks in front of the cheeks, its edge at belt height
for sg in (-1,1):
    nose=[(.46,-1.98),(1.02,-1.62),(1.50,-.98),(1.60,-.34)]; back=[(.44,-1.30),(.92,-.96),(1.12,-.62),(1.16,-.22)]; low=[(.44,-1.55),(.98,-1.22),(1.28,-.72),(1.34,-.30)]
    ye,yt,yl=Yb-.02,Yr+.015,Yf+.03
    for i in range(3):
        u=[(sg*nose[i][0],ye,nose[i][1]),(sg*nose[i+1][0],ye,nose[i+1][1]),(sg*back[i+1][0],yt,back[i+1][1]),(sg*back[i][0],yt,back[i][1])]
        w=[(sg*nose[i][0],ye,nose[i][1]),(sg*nose[i+1][0],ye,nose[i+1][1]),(sg*low[i+1][0],yl,low[i+1][1]),(sg*low[i][0],yl,low[i][1])]
        quad("turret",*u,"dark",(sg*.5,.8,-.5)); quad("turret",*w,"dark",(sg*.5,-.8,-.5))
        fix=lambda q,up:q if np.cross(V3(q[1])-V3(q[0]),V3(q[3])-V3(q[0]))[1]*up>0 else [q[1],q[0],q[3],q[2]]
        tiles("turret",fix(u,1),1,2,.05,kind="era",gap=.010); tiles("turret",fix(w,-1),1,1,.04,kind="era",gap=.012)
    a=[nose[0],back[0],low[0]]; quad("turret",(sg*.46,ye,-1.98),(sg*.44,yt,-1.30),(sg*.44,(yt+yl)/2,-1.42),(sg*.44,yl,-1.55),"dark",(-sg,0,0))
    quad("turret",(sg*1.60,ye,-.34),(sg*1.16,yt,-.22),(sg*1.25,(yt+yl)/2,-.26),(sg*1.34,yl,-.30),"dark",(0,0,1))
    # sides: bricks, smoke launchers, stowage, bars
    a=[(sg*1.40,Yb+.01,-.14),(sg*1.385,Yb+.01,.56),(sg*1.13,Yr-.02,.48),(sg*1.15,Yr-.02,-.14)]; tiles("turret",fix(a,1),3,1,.05,kind="era")
    for i in range(6):
        ang=math.radians(18+i*11); c=(sg*(1.33+.012*i),Yb+.03+.085*(i%2),-.02+i*.085); d=V3((sg*math.sin(ang),.42,-math.cos(ang)));d/=np.linalg.norm(d); cyl("turret",c,tuple(V3(c)+d*.27),.044,"steel",12); 
    box("turret",(sg*1.22,Yb+.05,.92),(.17,.20,.30),bev=.03,R=rot((0,1,0),sg*-24))
    for k in range(6): box("turret",(sg*1.30,Yf+.06+k*.095,1.62),(.010,.014,.62),"bar")
    for z in (1.04,1.62,2.20): box("turret",(sg*1.29,Yf+.30,z),(.008,.27,.016),"bar")
    for z in (1.1,2.1): box("turret",(sg*1.18,Yf+.40,z),(.12,.012,.012),"bar")
for k in range(6): box("turret",(0,Yf+.06+k*.095,2.25),(1.30,.014,.010),"bar")
for x in (-1.0,-.35,.35,1.0): box("turret",(x,Yf+.30,2.24),(.016,.27,.008),"bar")
box("turret",(0,Yb+.02,1.88),(.94,.30,.26),bev=.04)                                            # armoured bustle with the second ammunition stowage
tiles("turret",[(.90,Yb-.24,2.145),(-.90,Yb-.24,2.145),(-.90,Yb+.26,2.145),(.90,Yb+.26,2.145)][::-1],5,1,.05,kind="era")
tiles("turret",[(-.86,Yb+.32,2.10),(.86,Yb+.32,2.10),(.86,Yb+.32,1.68),(-.86,Yb+.32,1.68)],4,1,.03,kind="paint")
for sg in (-1,1): tiles("turret",[(sg*.52-.30,Yr,-.12),(sg*.52+.30,Yr,-.12),(sg*.42+.30,Yr,-.62),(sg*.42-.30,Yr,-.62)] if sg>0 else [(sg*.86-.08,Yr,.30),(sg*.86+.12,Yr,.30),(sg*.80+.12,Yr,-.40),(sg*.80-.08,Yr,-.40)],2 if sg>0 else 1,2,.035,kind="era")
# gunner's sight "Sosna-U", hatches, masts
box("turret",(-.50,Yr+.17,-.70),(.20,.19,.24),bev=.03); quad("turret",(-.64,Yr+.29,-.942),(-.36,Yr+.29,-.942),(-.36,Yr+.10,-.942),(-.64,Yr+.10,-.942),"lens",(0,0,-1)); box("turret",(-.50,Yr+.34,-.90),(.20,.012,.09),"paint")
lathe("turret",[(Yr,.33),(Yr+.07,.33),(Yr+.09,.29)],"paint",28,"y",(-.48,0,.18),"radial"); lathe("turret",[(Yr+.075,.30),(Yr+.10,.27),(Yr+.11,.002)],"paint",28,"y",(-.48,0,.18),(0,1,0))
lathe("turret",[(Yr,.40),(Yr+.13,.38),(Yr+.13,.30)],"paint",32,"y",(.50,0,.30)); grid("turret",[[(.50+math.cos(t)*r,Yr+.115,.30+math.sin(t)*r) for t in np.linspace(0,2*math.pi,25)[:-1]] for r in (.31,.002)],True,"dark",(0,1,0))
for a in range(-60,241,43):
    t=math.radians(a); c=(.50+math.sin(t)*.36,Yr+.15,.30-math.cos(t)*.36); box("turret",c,(.055,.035,.035),"dark",rot((0,1,0),-a),.008)
part("hatch",(.50,Yr+.14,.63),(1,0,0)); lathe("hatch",[(Yr+.13,.30),(Yr+.165,.29),(Yr+.19,.20),(Yr+.20,.002)],"paint",26,"y",(.50,0,.30),(0,1,0)); lathe("hatch",[(Yr+.13,.30),(Yr+.125,.002)],"dark",26,"y",(.50,0,.30),(0,-1,0)); box("hatch",(.50,Yr+.205,.30),(.07,.012,.02),"steel")
cyl("turret",(.10,Yr,1.45),(.10,Yr+.62,1.45),.022,"steel",10); lathe("turret",[(Yr+.60,.03),(Yr+.64,.055),(Yr+.72,.055),(Yr+.75,.02)],"dark",14,"y",(.10,0,1.45))
for x,h in ((-.80,1.55),(.82,1.25)): cyl("turret",(x,Yr,1.42),(x,Yr+.16,1.42),.035,"dark",10); cyl("turret",(x,Yr+.16,1.42),(x,Yr+h,1.42),.010,"dark",6,r2=.004)
# commander's panorama turns on its own
part("pano",(.36,Yr,-.34),(0,1,0)); lathe("pano",[(Yr,.17),(Yr+.16,.17),(Yr+.18,.14),(Yr+.20,.19),(Yr+.46,.19),(Yr+.51,.14),(Yr+.52,.002)],"paint",26,"y",(.36,0,-.34)); quad("pano",(.25,Yr+.43,-.532),(.47,Yr+.43,-.532),(.47,Yr+.24,-.532),(.25,Yr+.24,-.532),"lens",(0,0,-1)); box("pano",(.36,Yr+.335,-.49),(.13,.115,.04),"dark",bev=.0)
# remote machine-gun station
part("rws",(.50,Yr+.42,.98),(1,0,0)); PY=Yr+.42
box("turret",(.50,Yr+.10,.98),(.17,.10,.17),bev=.03); 
for sg in (-1,1): box("turret",(.50+sg*.13,Yr+.32,.98),(.02,.16,.08),"paint")
box("rws",(.50,PY,1.02),(.065,.075,.36),"dark",bev=.015); cyl("rws",(.50,PY+.01,.66),(.50,PY+.01,-.02),.022,"steel",10); cyl("rws",(.50,PY+.01,-.02),(.50,PY+.01,-.16),.036,"dark",10); box("rws",(.72,PY-.02,1.04),(.12,.13,.17),"paint",bev=.02); box("rws",(.31,PY+.02,.90),(.07,.09,.15),"paint",bev=.02); quad("rws",(.26,PY+.09,.748),(.36,PY+.09,.748),(.36,PY-.05,.748),(.26,PY-.05,.748),"lens",(0,0,-1))

# ====================================================================== gun
GY,GZ=TY+.40,-1.15; part("gun",(0,GY,GZ),(1,0,0))
box("gun",(0,GY,-1.50),(.30,.27,.30),"paint",bev=.05); lathe("gun",[(-1.78,.24),(-2.02,.19),(-2.06,.13)],"rubber",26,"z",(0,GY,0)); cyl("gun",(.22,GY+.02,-1.78),(.22,GY+.02,-1.98),.022,"dark",10)
part("barrel",(0,GY,GZ),(1,0,0)); MZ=-6.20
pr=[(-1.95,.110),(-2.10,.118)]
for a,b in ((-2.10,-2.95),(-2.98,-3.72)): pr+=[(a,.122),(a-.03,.128),(a-.07,.128),(a-.10,.118),(b+.03,.116),(b,.108)]
pr+=[(-3.76,.108),(-3.82,.150),(-3.88,.158),(-4.46,.158),(-4.54,.148),(-4.62,.102)]
for a,b in ((-4.64,-5.34),(-5.37,-6.02)): pr+=[(a,.104),(a-.03,.110),(a-.07,.110),(a-.10,.102),(b+.03,.098),(b,.092)]
pr+=[(-6.04,.088),(-6.06,.100),(MZ+.02,.100),(MZ,.094)]
lathe("barrel",pr,"barrel",28,"z",(0,GY,0)); lathe("barrel",[(MZ,.094),(MZ,.0625)],"steel",28,"z",(0,GY,0),(0,0,-1)); lathe("barrel",[(MZ,.0625),(MZ+.5,.0625),(MZ+.5,.002)],"bore",28,"z",(0,GY,0),"in"); box("barrel",(0,GY+.118,MZ+.10),(.028,.03,.05),"dark",bev=.008)

# ============================================================ running gear
RW,IW,SW=.375,.29,.295
part("road"); 
for x0 in (-.185,.055):                              # twin rubber-tyred discs with a slot for the guide horns
    lathe("road",[(x0,RW*.80),(x0,RW-.03),(x0+.02,RW),(x0+.11,RW),(x0+.13,RW-.03),(x0+.13,RW*.80)],"tyre",30)
lathe("road",[(.182,RW*.80),(.165,RW*.74),(.115,RW*.62),(.105,RW*.42),(.150,RW*.34),(.205,RW*.30),(.225,RW*.22),(.228,.002)],"wheel",30,out=(1,0,0)); lathe("road",[(-.184,RW*.80),(-.12,RW*.5),(-.12,.002)],"wheel",30,out=(-1,0,0)); lathe("road",[(-.055,RW*.80),(.055,RW*.80)],"dark",24)
for k in range(8):
    t=2*math.pi*k/8; c=(.128,math.sin(t)*RW*.55,math.cos(t)*RW*.55); box("road",c,(.022,.055,.016),"wheel",rot((1,0,0),90-math.degrees(t)))
part("idler"); lathe("idler",[(-.13,.05),(-.13,IW-.05),(-.11,IW),(-.05,IW),(-.04,IW-.08),(.04,IW-.08),(.05,IW),(.11,IW),(.13,IW-.05)],"steel",28); lathe("idler",[(.13,IW-.05),(.09,IW*.62),(.10,IW*.36),(.17,IW*.28),(.175,.002)],"wheel",28,out=(1,0,0)); lathe("idler",[(-.13,IW-.05),(-.13,.002)],"wheel",28,out=(-1,0,0))
part("sprocket")
for x0 in (-.24,.20):
    n=14; ring=lambda x,k:[(x,math.sin(2*math.pi*j/(4*n))*r,math.cos(2*math.pi*j/(4*n))*r) for j in range(4*n) for r in [(SW+.045 if j%4 in (1,2) else SW-.025)*k]]
    grid("sprocket",[ring(x0,.7),ring(x0,1),ring(x0+.04,1),ring(x0+.04,.7)],True,"steel"); 
lathe("sprocket",[(-.24,SW*.72),(.24,SW*.72)],"dark",26); lathe("sprocket",[(.24,SW*.72),(.20,SW*.55),(.22,SW*.40),(.25,SW*.35),(.255,.002)],"wheel",26,out=(1,0,0)); lathe("sprocket",[(-.24,SW*.72),(-.24,.002)],"dark",26,out=(-1,0,0))
part("roller"); lathe("roller",[(-.15,.002),(-.15,.11),(.12,.11),(.14,.08),(.14,.002)],"wheel",18)
# one link: +Y looks at the wheels, -Y bites the ground, .137 pitch
part("link"); W=.29
for sg in (-1,1):
    box("link",(sg*.155,0,0),(.118,.022,.060),"track"); box("link",(sg*.155,-.030,0),(.095,.012,.042),"pad"); box("link",(sg*(W-.008),0,.0),(.014,.026,.066),"steel")
box("link",(0,.0,0),(.036,.018,.050),"track"); q=.022
for s in (-1,1): quad("link",(-.03,.018,s*.034),(.03,.018,s*.034),(.015,.098,s*.014),(-.015,.098,s*.014),"track",(0,.2,s))
for s in (-1,1): quad("link",(s*.03,.018,-.034),(s*.03,.018,.034),(s*.015,.098,.014),(s*.015,.098,-.014),"track",(s,.2,0))
quad("link",(-.015,.098,-.014),(.015,.098,-.014),(.015,.098,.014),(-.015,.098,.014),"track",(0,1,0))
for sg in (-1,1): cyl("link",(sg*.27,0,.0685),(sg*.04,0,.0685),.014,"steel",6,cap=False)

# ==================================================================== paint
rng=np.random.default_rng(90)
Kv=rng.normal(size=(26,3));Kv/=np.linalg.norm(Kv,axis=1,keepdims=True);Kf=rng.uniform(.9,2.6,26);Ph=rng.uniform(0,6.28,26)
def wave(X,Y,Z,a,b,sc=1.): return sum(np.sin((X*Kv[i,0]+Y*Kv[i,1]+Z*Kv[i,2])*Kf[i]*sc+Ph[i]) for i in range(a,b))/math.sqrt(b-a)
GREEN,SAND,BLACK=np.array((78,88,60.)),np.array((146,131,96.)),np.array((46,48,43.))
FONT=None
def label(t,h=64):
    f=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",h); w=int(f.getlength(t)); im=Image.new("L",(w,h+14),0); ImageDraw.Draw(im).text((0,0),t,255,font=f); return np.array(im)/255.
N90,MONO=label("090"),label("MONOLITH")
def stamp(c,u,v,ok,im,col,a=.9):
    h,w=im.shape; i=np.clip((v*h).astype(int),0,h-1); j=np.clip((u*w).astype(int),0,w-1); m=(im[i,j]*(ok&(u>0)&(u<1)&(v>0)&(v<1))*a)[...,None]; return c*(1-m)+np.array(col,float)*m
def camo(X,Y,Z):
    a=wave(X,Y*1.3,Z,0,9,1.55); b=wave(X,Y*1.2,Z,9,18,1.5); e=lambda v:np.clip(v*9,0,1)[...,None]
    c=GREEN*(1-e(a-.32))+SAND*e(a-.32); k=e(b-.62); return c*(1-k)+BLACK*k
flat=dict(rubber=(38,38,37),dark=(40,43,36),steel=(74,74,70),bar=(66,74,52),wood=(112,84,54),burnt=(58,46,38),bore=(14,14,14),tyre=(40,40,39),pad=(33,33,32),track=(70,66,60),lens=(30,58,70),lamp=(205,200,180),redlamp=(120,24,18))
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); grain=r.normal(0,1,X.shape)[...,None]; pt=g["part"]
    lu,lv=max(g["w"],1e-3),max(g["h"],1e-3); e=np.minimum(np.minimum(U,1-U)*lu if not g["closed"] else 9,np.minimum(V,1-V)*lv)      # metres to the edge
    if k in("paint","era","barrel","wheel"):
        c=camo(X,Y,Z) if k!="wheel" else np.ones(X.shape+(3,))*GREEN*.92
        if k=="era": c=c*(.93+.12*r.random())
        if k=="barrel": c=GREEN*.98*np.ones(X.shape+(3,)); c=np.where((Z<-6.03)[...,None],np.array((52,50,46.)),c)
        big=min(lu,lv)>.10
        if big:
            c=c*np.where(e<.010,.70,1.)[...,None]; w=np.exp(-((e-.013)/.006)**2)*np.clip(wave(X,Y,Z,18,26,9)*.9,0,1); c=c+(np.array((150,146,128.))-c)*(w*.45)[...,None]
        c=c*(1+.05*wave(X,Y,Z,18,26,3.1))[...,None]                                                   # fading
        if pt=="hull" and k!="wheel":
            d=np.clip((1.15-Y)/.75,0,1)*np.clip(.62+.35*wave(X,Y,Z,2,12,2.6),0,1); c=c+(np.array((128,112,84.))-c)*(d*.62)[...,None]     # dust from below
        if k=="paint" and big and pt in("hull","turret"):
            for q in (.0,): c=c
        if k=="wheel": rr=np.hypot(Y,Z); d=np.clip(.5+.3*wave(X,Y,Z,2,12,8),0,1); c=c+(np.array((122,108,82.))-c)*(d*.5)[...,None]
        if pt=="turret" and k=="paint": c=stamp(c,(np.where(X>0,-1,1)*(Z-.92)+.19)/.38,(1.93-Y)/.17,(ax>1.1)&(np.abs(Ny)<.4)&(np.abs(Z-.92)<.24)&(Y<1.95),N90,(222,220,208))
        if pt=="hull" and k=="paint": c=stamp(c,(np.where(X>0,-1,1)*(Z-2.52)+.36)/.72,(1.35-Y)/.14,(ax>1.70)&(Y>1.15)&(np.abs(Ny)<.4),MONO,(196,194,180),.7)
        return c+grain*1.6
    c=np.ones(X.shape+(3,))*np.array(flat[k],float)
    if k=="track": c=c*(1+.10*wave(X,Y,Z,2,12,30))[...,None]; c=np.where((e<.006)[...,None],c*1.45,c)
    if k=="lens": c=c*(.7+.9*np.clip(1-V-.35*U,0,1))[...,None]
    if k=="wood": c=c*(1+.14*np.sin(U*60+3*np.sin(X*7)))[...,None]
    if k=="tyre": d=np.clip(.4+.35*wave(X,Y,Z,2,12,8),0,1);c=c+(np.array((104,94,74.))-c)*(d*.35)[...,None]
    if k=="dark" and pt=="hull": d=np.clip((1.1-Y)/.6,0,1);c=c+(np.array((92,82,64.))-c)*(d*.6)[...,None]
    return c+grain*2.2
M.finish("t90m",painter)
