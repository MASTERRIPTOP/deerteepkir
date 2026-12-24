# -*- coding: utf-8 -*-
"""MONOLITH M2A3 Bradley, in METRES: hull 6.55 long, 3.55 over the side armour, turret roof 2.95.
y = height above ground, z = 0 at the hull centre, front is -Z. Wheels and links are instanced by the renderer."""
from hardlib import *
M.CG_S,M.WL=0.,0.
RD,XB,XR=2.05,1.60,1.40                         # roof height, half width at the belt and at the roof
fix=lambda q,o:q if np.cross(V3(q[1])-V3(q[0]),V3(q[3])-V3(q[0]))@V3(o)>0 else [q[1],q[0],q[3],q[2]]
# ===================================================================== hull
part("hull")
def slab4(xa,pa,xb,pb,kind,o,n=5):              # symmetric strip between two (z,y) stations with their half widths
    grid("hull",[[(k*xa,pa[1],pa[0]) for k in np.linspace(-1,1,n)],[(k*xb,pb[1],pb[0]) for k in np.linspace(-1,1,n)]],out=o,kind=kind)
NOSE,LIP=(-3.26,1.02),(-3.10,1.26)
slab4(1.07,(-2.86,.47),1.07,NOSE,"paint",(0,-.5,-1)); slab4(1.07,NOSE,1.07,LIP,"paint",(0,.2,-1))
slab4(XB,LIP,XR,(-1.62,RD),"paint",(0,1,-.6)); slab4(XR,(-1.62,RD),XR,(3.22,RD),"paint",(0,1,0)); slab4(1.07,(-2.86,.47),1.07,(3.14,.50),"dark",(0,-1,0))
for sg in (-1,1):
    o=(sg,0,0); X=sg*1.07
    up=[NOSE,LIP,(0,1.26),(3.22,1.26)]; lo=[NOSE,(-2.86,.47),(0,.48),(3.14,.50)]
    grid("hull",[[(X,y,z) for z,y in up],[(X,y,z) for z,y in lo]],out=o,kind="dark")
    quad("hull",(X,1.26,-3.10),(sg*XB,1.26,-3.10),(sg*XB,1.20,3.22),(X,1.20,3.22),"dark",(0,-1,0))
    # sponson: upright below the belt, leaning in above it
    B0,B1=(-2.44,1.62),(3.22,1.62)
    quad("hull",(sg*XB,1.26,-3.10),(sg*XB,1.62,-2.44),(sg*XB,1.62,3.22),(sg*XB,1.20,3.22),"paint",o)
    quad("hull",(sg*XB,1.62,-2.44),(sg*XR,RD,-1.62),(sg*XR,RD,3.22),(sg*XB,1.62,3.22),"paint",(sg,.5,0)); quad("hull",(sg*XB,1.26,-3.10),(sg*XB,1.62,-2.44),(sg*XR,RD,-1.62),(sg*XR,1.95,-1.80),"paint",(sg,.4,-.3))
    # mud flap, skirt, reactive tiles
    quad("hull",(sg*1.08,1.24,-3.12),(sg*XB,1.24,-3.12),(sg*XB,.80,-3.24),(sg*1.08,.80,-3.24),"rubber",(0,0,-1)); quad("hull",(sg*1.08,1.24,-3.11),(sg*XB,1.24,-3.11),(sg*XB,.80,-3.23),(sg*1.08,.80,-3.23),"rubber",(0,0,1))
    quad("hull",(sg*1.625,1.24,-2.86),(sg*1.625,1.24,3.16),(sg*1.625,.74,3.05),(sg*1.625,.74,-2.62),"paint",o); quad("hull",(sg*1.615,1.24,-2.86),(sg*1.615,1.24,3.16),(sg*1.615,.74,3.05),(sg*1.615,.74,-2.62),"dark",(-sg,0,0))
    tiles("hull",fix([(sg*1.628,.80,-2.62),(sg*1.628,.80,3.00),(sg*1.628,1.20,3.00),(sg*1.628,1.20,-2.74)],o),9,1,.115,gap=.018,bev=.022)
    tiles("hull",fix([(sg*1.603,1.27,-2.46),(sg*1.603,1.27,3.10),(sg*1.603,1.60,3.10),(sg*1.603,1.60,-2.28)],o),8,1,.13,gap=.018,bev=.022)
    n=V3((sg*(RD-1.62),XB-XR,0)); a=lambda t,z:(sg*(XB+(XR-XB)*t),1.62+(RD-1.62)*t,z)
    tiles("hull",fix([a(.08,-1.62),a(.08,.92),a(.92,.92),a(.92,-1.40)],n),4,1,.10,gap=.02,bev=.02)
    for z in (1.16,2.06): box("hull",(sg*1.55,1.86,z+.32),(.10,.17,.36),"canvas" if z>2 else "paint",rot((0,0,1),sg*12),.04)      # stowage
    for z in (1.02,1.98,2.88): box("hull",(sg*1.655,1.86,z),(.008,.19,.018),"steel",rot((0,0,1),sg*8))
    # lights with their guards, tow eyes
    box("hull",(sg*1.30,1.40,-3.00),(.17,.12,.07),"paint",bev=.02)
    for dx in (-.075,.075): lathe("hull",[(-3.078,.002),(-3.082,.052),(-3.06,.062)],"lamp",16,"z",(sg*1.30+dx,1.40,0),(0,0,-1))
    for dx in (-.19,0,.19): box("hull",(sg*1.30+dx,1.42,-3.13),(.009,.15,.009),"steel")
    box("hull",(sg*1.30,1.565,-3.08),(.20,.009,.06),"steel")
    cyl("hull",(sg*.78,.80,-3.05),(sg*.78,.80,-3.30),.06,"steel",12); lathe("hull",[(sg*.78-.03,.045),(sg*.78-.03,.10),(sg*.78+.03,.10),(sg*.78+.03,.045)],"steel",14,"x",(0,.80,-3.30))
# glacis: tiles, trim vane, driver, engine grille
gl=lambda x,t:(x,LIP[1]+(RD-LIP[1])*t,LIP[0]+(-1.62-LIP[0])*t); GN=(0,1,-.8)
for a,b in ((-1.42,-.72),(-.68,.02),(.06,.72),(.76,1.42)): tiles("hull",fix([gl(a,.04),gl(b,.04),gl(b,.40),gl(a,.40)],GN),1,2,.07,gap=.014)
ang=math.degrees(math.atan2(RD-LIP[1],1.48)); Rg=rot((1,0,0),-ang)
box("hull",V3(gl(.62,.70))+Rg@V3((0,.012,0)),(.60,.022,.36),"paint",Rg,.012)
for k in range(9): box("hull",V3(gl(.62,.70))+Rg@V3((0,.040,-.28+k*.07)),(.50,.010,.022),"dark",Rg@rot((1,0,0),-28))
lathe("hull",[(RD-.16,.36),(RD+.03,.35),(RD+.06,.30),(RD+.07,.002)],"paint",28,"y",(-.80,0,-1.36),(0,1,0))
for a in (-50,-17,17,50):
    t=math.radians(a); box("hull",(-.80+math.sin(t)*.40,RD+.01,-1.36-math.cos(t)*.40),(.085,.055,.04),"dark",rot((0,1,0),-a),.01); c=(-.80+math.sin(t)*.445,RD+.02,-1.36-math.cos(t)*.445)
    r=rot((0,1,0),-a); quad("hull",*[tuple(V3(c)+r@V3(v)) for v in ((-.07,.03,0),(.07,.03,0),(.07,-.03,0),(-.07,-.03,0))],"lens",(math.sin(t),0,-math.cos(t)))
box("hull",(.72,RD+.012,-1.18),(.52,.02,.32),"paint",bev=.012)                                      # power pack hatch, exhaust on the right
for k in range(7): box("hull",(1.05,RD+.035,-1.42+k*.075),(.14,.010,.024),"dark",rot((1,0,0),24))
box("hull",(1.20,RD+.05,-.72),(.13,.06,.24),"burnt",bev=.03)
for x,z in ((-1.18,-.55),(-1.18,.35),(1.20,.35)): box("hull",(x,RD+.03,z),(.13,.035,.20),"paint",bev=.02)
# cargo hatch over the squad, roof tools
box("hull",(0,RD+.03,2.12),(.78,.035,.62),"paint",bev=.02); 
for x in (-.6,.6): cyl("hull",(x,RD+.05,1.46),(x+.12*np.sign(x),RD+.05,1.46),.03,"steel",10)
box("hull",(0,RD+.075,2.45),(.10,.015,.015),"steel"); box("hull",(-1.18,RD+.02,1.95),(.018,.016,.62),"wood"); box("hull",(-1.18,RD+.02,1.25),(.10,.014,.12),"steel"); box("hull",(1.18,RD+.02,2.0),(.022,.022,.55),"steel")
for z in (1.3,2.0,2.9): box("hull",(1.18,RD+.02,z-.05),(.05,.03,.025),"dark")
# rear wall around the ramp, squad bay
WX,WY0,WY1=.80,.60,1.92
quad("hull",(-1.07,.50,3.14),(1.07,.50,3.14),(1.07,WY0,3.17),(-1.07,WY0,3.17),"paint",(0,0,1)); quad("hull",(-XR,WY1,3.22),(XR,WY1,3.22),(XR,RD,3.22),(-XR,RD,3.22),"paint",(0,0,1))
for sg in (-1,1):
    quad("hull",(sg*WX,WY0,3.17),(sg*1.07,WY0,3.17),(sg*1.07,1.20,3.22),(sg*WX,1.20,3.22),"paint",(0,0,1)); quad("hull",(sg*WX,1.20,3.22),(sg*XB,1.20,3.22),(sg*XB,1.62,3.22),(sg*WX,1.62,3.22),"paint",(0,0,1)); quad("hull",(sg*WX,1.62,3.22),(sg*XB,1.62,3.22),(sg*(XR+.06),WY1,3.22),(sg*WX,WY1,3.22),"paint",(0,0,1))
    box("hull",(sg*1.20,1.50,3.33),(.27,.24,.11),"paint",bev=.03); box("hull",(sg*1.42,1.31,3.27),(.10,.045,.04),"redlamp"); box("hull",(sg*1.52,1.80,3.25),(.012,.05,.02),"steel")
    cyl("hull",(sg*.90,.72,3.17),(sg*.90,.72,3.36),.05,"steel",10)
    quad("hull",(sg*WX,WY0,3.18),(sg*WX,WY1,3.22),(sg*WX,WY1,.95),(sg*WX,WY0,.95),"bay",(-sg,0,0))
    box("hull",(sg*.60,1.02,2.02),(.19,.045,1.02),"seat",bev=.02); box("hull",(sg*.60,.82,2.02),(.15,.16,1.0),"dark")
    for z in (1.40,2.02,2.64): box("hull",(sg*.755,1.36,z),(.03,.24,.26),"seat",bev=.0)
quad("hull",(-WX,WY0+.02,3.18),(WX,WY0+.02,3.18),(WX,WY0+.02,.95),(-WX,WY0+.02,.95),"floor",(0,1,0)); quad("hull",(-WX,WY1,3.22),(WX,WY1,3.22),(WX,WY1,.95),(-WX,WY1,.95),"bay",(0,-1,0)); quad("hull",(-WX,WY0,.95),(WX,WY0,.95),(WX,WY1,.95),(-WX,WY1,.95),"bay",(0,0,1))
for x in (-.42,0,.42): box("hull",(x,1.35,.98),(.16,.20,.03),"dark",bev=.01)
box("hull",(0,1.90,2.0),(.05,.012,.30),"lamp")
part("ramp",(0,WY0,3.19),(1,0,0))
box("ramp",(0,(WY0+WY1)/2,3.235),(WX-.012,(WY1-WY0)/2-.01,.05),"paint",bev=.02)
quad("ramp",(-WX+.05,WY0+.05,3.183),(WX-.05,WY0+.05,3.183),(WX-.05,WY1-.05,3.183),(-WX+.05,WY1-.05,3.183),"floor",(0,0,-1))
tiles("ramp",fix([(-.72,.72,3.286),(.72,.72,3.286),(.72,1.84,3.286),(-.72,1.84,3.286)],(0,0,1)),3,2,.05,gap=.02)
box("ramp",(.42,1.18,3.36),(.05,.03,.03),"steel"); lathe("ramp",[(3.33,.10),(3.35,.10),(3.36,.07),(3.36,.002)],"dark",18,"z",(0,1.55,0),(0,0,1))

# =================================================================== turret (built on its own axis, then shifted)
TX,TZ,TY=.16,.15,RD; part("turret",(TX,TY,TZ),(0,1,0)); mark=len(M.GRIDS)
lathe("turret",[(TY-.02,1.12),(TY+.04,1.12)],"dark",36,"y",(0,0,TZ))
foot=[(.40,-1.18),(.86,-1.02),(1.16,-.35),(1.16,.72),(.86,1.28),(.40,1.34)]
belt=[(.40,-1.30),(.92,-1.10),(1.22,-.36),(1.22,.76),(.92,1.36),(.40,1.42)]
roof=[(.38,-.92),(.76,-.80),(1.00,-.24),(1.02,.68),(.80,1.18),(.38,1.24)]
Yf,Yb,Yr=TY+.03,TY+.30,TY+.84
rings=((foot,Yf),(belt,Yb),(roof,Yr))
for sg in (-1,1):
    for (A,ya),(B,yb) in zip(rings,rings[1:]):
        for i in range(5):
            a,b,c,d=(sg*A[i][0],ya,A[i][1]),(sg*A[i+1][0],ya,A[i+1][1]),(sg*B[i+1][0],yb,B[i+1][1]),(sg*B[i][0],yb,B[i][1]); m=(V3(a)+V3(b)+V3(c)+V3(d))/4
            quad("turret",a,b,c,d,"paint",(m[0],(m[1]-Yb)*1.2,m[2]-TZ))
grid("turret",[[(x*k,Yr,z) for k in (-1,-.5,0,.5,1)] for x,z in roof],out=(0,1,0),kind="paint"); grid("turret",[[(x*k,Yf,z) for k in (-1,0,1)] for x,z in foot],out=(0,-1,0),kind="dark")
for (A,ya),(B,yb) in zip(rings,rings[1:]):
    for i,s in ((0,-1),(5,1)): quad("turret",(-A[i][0],ya,A[i][1]),(A[i][0],ya,A[i][1]),(B[i][0],yb,B[i][1]),(-B[i][0],yb,B[i][1]),"paint",(0,0,s))
def on(sg,i,u0,u1,t0,t1):                         # patch of the upper turret wall between corner i and i+1
    f=lambda u,t:tuple((V3((sg*belt[i][0],Yb,belt[i][1]))*(1-u)+V3((sg*belt[i+1][0],Yb,belt[i+1][1]))*u)*(1-t)+(V3((sg*roof[i][0],Yr,roof[i][1]))*(1-u)+V3((sg*roof[i+1][0],Yr,roof[i+1][1]))*u)*t); return [f(u0,t0),f(u1,t0),f(u1,t1),f(u0,t1)]
for sg in (-1,1):
    tiles("turret",fix(on(sg,1,.05,.95,.06,.92),(sg,.3,-.6)),2,2,.055,gap=.012); tiles("turret",fix(on(sg,0,.30,.98,.06,.92),(sg*.3,.3,-1)),1,2,.055,gap=.012)
    if sg>0: tiles("turret",fix(on(sg,2,.04,.96,.06,.92),(sg,.3,0)),4,2,.055,gap=.012)
    # smoke launchers beside the gun: two rows of four
    Rs=rot((0,1,0),-sg*26); c0=V3((sg*.80,Yb-.06,-1.22)); box("turret",c0,(.17,.10,.05),"paint",Rs,.015)
    for i in range(4):
        for j in range(2):
            d=Rs@rot((0,1,0),-sg*(i-1.5)*7)@V3((0,.30,-1)); d/=np.linalg.norm(d); p=c0+Rs@V3(((i-1.5)*.082,.04-j*.09,-.03)); cyl("turret",p,p+d*.17,.034,"steel",10)
# bustle rack with bags
for k in range(4): box("turret",(0,Yf+.10+k*.16,1.92),(1.02,.013,.012),"steel")
for sg in (-1,1):
    for k in range(4): box("turret",(sg*1.02,Yf+.10+k*.16,1.56),(.012,.013,.37),"steel")
    box("turret",(sg*1.02,Yf+.34,1.90),(.016,.27,.016),"steel"); box("turret",(sg*.35,Yf+.34,1.925),(.014,.27,.008),"steel")
box("turret",(0,Yf+.09,1.62),(1.0,.012,.30),"dark")
for x,w,h,kd in ((-.68,.27,.20,"canvas"),(-.10,.24,.24,"canvas"),(.50,.30,.17,"paint")): box("turret",(x,Yf+.11+h,1.64),(w,h,.22),kd,rot((0,1,0),x*9),.05)
# improved sight right of the gun, commander's panorama behind it, hatches
box("turret",(.52,Yr+.17,-.44),(.25,.19,.30),"paint",bev=.035); 
quad("turret",(.32,Yr+.31,-.745),(.55,Yr+.31,-.745),(.55,Yr+.06,-.745),(.32,Yr+.06,-.745),"lens",(0,0,-1)); quad("turret",(.59,Yr+.31,-.745),(.71,Yr+.31,-.745),(.71,Yr+.16,-.745),(.59,Yr+.16,-.745),"lens",(0,0,-1)); box("turret",(.52,Yr+.36,-.72),(.26,.012,.09),"paint")
for x,z,r in ((-.46,.20,.30),(.50,.42,.32)):
    lathe("turret",[(Yr,r+.04),(Yr+.09,r+.03),(Yr+.09,r-.04)],"paint",30,"y",(x,0,z))
    for a in range(-150,180,48):
        t=math.radians(a); box("turret",(x+math.sin(t)*(r+.06),Yr+.06,z-math.cos(t)*(r+.06)),(.07,.055,.035),"dark",rot((0,1,0),-a),.01)
lathe("turret",[(Yr+.08,.29),(Yr+.13,.27),(Yr+.15,.18),(Yr+.155,.002)],"paint",28,"y",(-.46,0,.20),(0,1,0)); box("turret",(-.46,Yr+.16,.20),(.06,.012,.018),"steel")
grid("turret",[[(.50+math.cos(t)*r,Yr+.07,.42+math.sin(t)*r) for t in np.linspace(0,2*math.pi,25)[:-1]] for r in (.29,.002)],True,"dark",(0,1,0))
part("hatch",(.50,Yr+.10,.76),(1,0,0)); lathe("hatch",[(Yr+.09,.31),(Yr+.13,.30),(Yr+.16,.20),(Yr+.165,.002)],"paint",28,"y",(.50,0,.42),(0,1,0)); lathe("hatch",[(Yr+.09,.31),(Yr+.085,.002)],"dark",28,"y",(.50,0,.42),(0,-1,0)); box("hatch",(.50,Yr+.17,.42),(.07,.012,.02),"steel")
part("pano",(.02,Yr,.86),(0,1,0)); lathe("pano",[(Yr,.17),(Yr+.10,.17),(Yr+.12,.13),(Yr+.15,.20),(Yr+.42,.20),(Yr+.47,.14),(Yr+.48,.002)],"paint",28,"y",(.02,0,.86)); quad("pano",(-.10,Yr+.40,.655),(.14,Yr+.40,.655),(.14,Yr+.19,.655),(-.10,Yr+.19,.655),"lens",(0,0,-1)); box("pano",(.02,Yr+.295,.69),(.14,.12,.03),"dark")
for x,h in ((-.86,1.55),(.88,1.75)): cyl("turret",(x,Yr-.10,1.12),(x,Yr+.16,1.12),.035,"dark",10); cyl("turret",(x,Yr+.16,1.12),(x,Yr+h,1.12),.010,"dark",6,r2=.004)
box("turret",(-.12,Yr+.03,-.45),(.20,.03,.26),"paint",bev=.02); box("turret",(-.55,Yr+.05,-.42),(.10,.05,.08),"dark",bev=.02)
# launcher: folded against the left wall, swings out and up about its upper inner edge
HX,HY=-1.07,Yr-.14; part("tow",(HX,HY,0),(0,0,1)); C=V3((HX-.24,HY-.36,.18)); h=(.20,.35,.80)
box("tow",C,h,"paint",bev=.04)
for j in (-1,1):
    c=(C[0],C[1]+j*.165,0); lathe("tow",[(C[2]-h[2]-.13,.115),(C[2]-h[2]-.13,.135),(C[2]-h[2]+.01,.135)],"steel",22,"z",c,(0,0,-1)); lathe("tow",[(C[2]-h[2]-.13,.115),(C[2]-h[2]-.01,.115)],"bore",22,"z",c,"in"); lathe("tow",[(C[2]-h[2]-.01,.115),(C[2]-h[2]-.05,.002)],"redlamp",22,"z",c,(0,0,-1))
    lathe("tow",[(C[2]+h[2]+.01,.12),(C[2]+h[2]+.03,.10),(C[2]+h[2]+.03,.002)],"dark",20,"z",c,(0,0,1))
for z in (-.42,.18,.78): box("tow",(C[0],C[1],z),(.212,.36,.025),"paint")
for z in (-.35,.70): box("tow",(HX-.02,HY-.05,z),(.07,.06,.05),"steel"); box("turret",(HX+.05,HY-.06,z),(.06,.05,.07),"steel")

# ====================================================================== gun
GY,GZ=TY+.42,-.95; part("gun",(0,GY,GZ),(1,0,0))
box("gun",(0,GY,-1.24),(.34,.25,.20),"paint",bev=.05); box("gun",(-.02,GY,-1.52),(.115,.125,.14),"paint",bev=.03); cyl("gun",(.23,GY+.03,-1.40),(.23,GY+.03,-1.66),.026,"dark",12); cyl("gun",(.23,GY+.03,-1.66),(.23,GY+.03,-1.74),.018,"steel",10)
part("barrel",(0,GY,GZ),(1,0,0)); MZ=-3.62
lathe("barrel",[(-1.60,.066),(-1.86,.062),(-1.90,.050),(-2.10,.047),(-2.12,.054),(-2.16,.054),(-2.18,.044),(-2.90,.038),(-2.92,.046),(-2.96,.046),(-2.98,.037),(-3.30,.034),(-3.32,.052),(-3.40,.056),(-3.46,.050),(-3.48,.040),(-3.50,.056),(MZ+.03,.056),(MZ,.046)],"barrel",22,"z",(0,GY,0))
lathe("barrel",[(MZ,.046),(MZ,.022)],"steel",22,"z",(0,GY,0),(0,0,-1)); lathe("barrel",[(MZ,.022),(MZ+.3,.022),(MZ+.3,.002)],"bore",18,"z",(0,GY,0),"in")
for g in M.GRIDS[mark:]: g["G"]=g["G"]+np.array((TX,0,0)) if not (g["part"]=="turret" and g is M.GRIDS[mark] and False) else g["G"]
for p in ("hatch","pano","tow","gun","barrel"): M.PARTS[p]["pivot"][0]=round(M.PARTS[p]["pivot"][0]+TX,4)

# ============================================================ running gear
RW,IW,SW=.305,.255,.275
part("road")
for x0 in (-.185,.055): lathe("road",[(x0,RW*.78),(x0,RW-.025),(x0+.02,RW),(x0+.11,RW),(x0+.13,RW-.025),(x0+.13,RW*.78)],"tyre",28)
lathe("road",[(.182,RW*.78),(.160,RW*.72),(.110,RW*.58),(.105,RW*.42),(.150,RW*.34),(.205,RW*.30),(.225,RW*.22),(.228,.002)],"wheel",28,out=(1,0,0)); lathe("road",[(-.184,RW*.78),(-.12,RW*.5),(-.12,.002)],"wheel",28,out=(-1,0,0)); lathe("road",[(-.055,RW*.78),(.055,RW*.78)],"dark",22)
for k in range(10): t=2*math.pi*k/10; cyl("road",(.100,math.sin(t)*RW*.50,math.cos(t)*RW*.50),(.130,math.sin(t)*RW*.50,math.cos(t)*RW*.50),.014,"steel",6)
part("idler"); lathe("idler",[(-.13,.05),(-.13,IW-.05),(-.11,IW),(-.05,IW),(-.04,IW-.08),(.04,IW-.08),(.05,IW),(.11,IW),(.13,IW-.05)],"steel",28); lathe("idler",[(.13,IW-.05),(.09,IW*.62),(.10,IW*.36),(.17,IW*.28),(.175,.002)],"wheel",28,out=(1,0,0)); lathe("idler",[(-.13,IW-.05),(-.13,.002)],"wheel",28,out=(-1,0,0))
part("sprocket")
for x0 in (-.22,.18):
    n=12; ring=lambda x,k:[(x,math.sin(2*math.pi*j/(4*n))*r,math.cos(2*math.pi*j/(4*n))*r) for j in range(4*n) for r in [(SW+.045 if j%4 in (1,2) else SW-.025)*k]]
    grid("sprocket",[ring(x0,.7),ring(x0,1),ring(x0+.04,1),ring(x0+.04,.7)],True,"steel")
lathe("sprocket",[(-.22,SW*.72),(.22,SW*.72)],"dark",26); lathe("sprocket",[(.22,SW*.72),(.18,SW*.55),(.20,SW*.40),(.23,SW*.35),(.235,.002)],"wheel",26,out=(1,0,0)); lathe("sprocket",[(-.22,SW*.72),(-.22,.002)],"dark",26,out=(-1,0,0))
part("roller"); lathe("roller",[(-.15,.002),(-.15,.10),(.12,.10),(.14,.07),(.14,.002)],"wheel",18)
part("link"); W=.265
for sg in (-1,1): box("link",(sg*.142,0,0),(.108,.022,.066),"track"); box("link",(sg*.142,-.030,0),(.092,.013,.050),"pad"); box("link",(sg*(W-.008),0,0),(.014,.026,.070),"steel")
box("link",(0,0,0),(.036,.018,.052),"track")
for s in (-1,1): quad("link",(-.026,.018,s*.034),(.026,.018,s*.034),(.013,.090,s*.014),(-.013,.090,s*.014),"track",(0,.2,s)); quad("link",(s*.026,.018,-.034),(s*.026,.018,.034),(s*.013,.090,.014),(s*.013,.090,-.014),"track",(s,.2,0))
quad("link",(-.013,.090,-.014),(.013,.090,-.014),(.013,.090,.014),(-.013,.090,.014),"track",(0,1,0))
for sg in (-1,1): cyl("link",(sg*.25,0,.076),(sg*.04,0,.076),.014,"steel",6,cap=False)

# ==================================================================== paint
rng=np.random.default_rng(25)
Kv=rng.normal(size=(26,3));Kv/=np.linalg.norm(Kv,axis=1,keepdims=True);Kf=rng.uniform(.9,2.6,26);Ph=rng.uniform(0,6.28,26)
def wave(X,Y,Z,a,b,sc=1.): return sum(np.sin((X*Kv[i,0]+Y*Kv[i,1]+Z*Kv[i,2])*Kf[i]*sc+Ph[i]) for i in range(a,b))/math.sqrt(b-a)
TAN=np.array((176,156,122.)); DUST=np.array((190,172,138.))
def label(t,h=64):
    f=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",h); w=int(f.getlength(t)); im=Image.new("L",(w,h+14),0); ImageDraw.Draw(im).text((0,0),t,255,font=f); return np.array(im)/255.
NUM,MONO=label("A 23"),label("MONOLITH")
def stamp(c,u,v,ok,im,col,a=.9):
    h,w=im.shape; i=np.clip((v*h).astype(int),0,h-1); j=np.clip((u*w).astype(int),0,w-1); m=(im[i,j]*(ok&(u>0)&(u<1)&(v>0)&(v<1))*a)[...,None]; return c*(1-m)+np.array(col,float)*m
flat=dict(rubber=(42,41,39),dark=(56,53,46),steel=(82,80,74),wood=(122,94,62),burnt=(70,56,46),bore=(12,12,12),tyre=(44,43,41),pad=(36,36,35),track=(82,74,64),lens=(26,52,70),lamp=(212,206,186),redlamp=(128,30,22),canvas=(110,102,74),bay=(176,196,182),seat=(70,78,60),floor=(74,76,72))
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); grain=r.normal(0,1,X.shape)[...,None]; pt=g["part"]
    lu,lv=max(g["w"],1e-3),max(g["h"],1e-3); e=np.minimum(np.minimum(U,1-U)*lu if not g["closed"] else 9,np.minimum(V,1-V)*lv)
    if k in("paint","era","barrel","wheel"):
        c=np.ones(X.shape+(3,))*TAN
        if k=="era": c=c*(.92+.13*r.random())*np.array((1,1-.02*r.random(),1-.05*r.random()))
        if k=="barrel": c=np.ones(X.shape+(3,))*np.array((66,64,60.))
        big=min(lu,lv)>.10
        if big:
            c=c*np.where(e<.010,.72,1.)[...,None]; w=np.exp(-((e-.013)/.006)**2)*np.clip(wave(X,Y,Z,18,26,9)*.9,0,1); c=c+(np.array((104,96,80.))-c)*(w*.5)[...,None]
        c=c*(1+.045*wave(X,Y,Z,18,26,3.1))[...,None]
        if pt in("hull","ramp") and k!="wheel": d=np.clip((1.15-Y)/.75,0,1)*np.clip(.62+.35*wave(X,Y,Z,2,12,2.6),0,1); c=c+(np.array((142,122,92.))-c)*(d*.6)[...,None]
        if k=="wheel": d=np.clip(.5+.3*wave(X,Y,Z,2,12,8),0,1); c=c*.92+(np.array((140,122,94.))-c)*(d*.4)[...,None]
        if big and k!="barrel":                                               # streaks of dirt running down upright plates
            s=np.clip(np.sin(Z*31+X*27)+np.sin(Z*13.7+X*11)-1.05,0,1)*np.clip(1-np.abs(Ny)*1.4,0,1); c=c*(1-.16*s)[...,None]
        if pt=="hull" and k=="era": c=stamp(c,(np.where(X>0,-1,1)*(Z-.6675)+.24)/.48,(1.52-Y)/.17,(ax>1.71)&(Y>1.3),NUM,(44,42,38)); c=stamp(c,(np.where(X>0,-1,1)*(Z+.7225)+.27)/.54,(1.49-Y)/.11,(ax>1.71)&(Y>1.3),MONO,(60,56,48),.85)
        if pt=="ramp" and k=="era": c=stamp(c,(X+.66)/.36,(1.62-Y)/.12,Z>3.33,NUM,(44,42,38))
        return c+grain*1.6
    c=np.ones(X.shape+(3,))*np.array(flat[k],float)
    if k=="track": c=c*(1+.10*wave(X,Y,Z,2,12,30))[...,None]; c=np.where((e<.006)[...,None],c*1.4,c)
    if k=="lens": c=c*(.7+.9*np.clip(1-V-.35*U,0,1))[...,None]
    if k=="wood": c=c*(1+.14*np.sin(U*60+3*np.sin(X*7)))[...,None]
    if k=="canvas": c=c*(1+.10*wave(X,Y,Z,0,20,14))[...,None]
    if k=="bay": c=c*np.where(e<.012,.8,1.)[...,None]*(1-.10*np.clip((1.2-Y)/.6,0,1))[...,None]
    if k=="floor": c=c*(1+.22*(np.sin((X+Z)*90)*np.sin((X-Z)*90)>.55))[...,None]
    if k=="tyre": d=np.clip(.4+.35*wave(X,Y,Z,2,12,8),0,1);c=c+(np.array((126,110,86.))-c)*(d*.35)[...,None]
    if k=="dark" and pt=="hull": d=np.clip((1.1-Y)/.6,0,1);c=c+(np.array((108,94,72.))-c)*(d*.6)[...,None]
    return c+grain*2.2
M.finish("m2a3",painter)
