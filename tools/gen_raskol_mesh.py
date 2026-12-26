# -*- coding: utf-8 -*-
"""MONOLITH "Raskol", in METRES: hull 7.6 long, 3.95 wide, turret roof 2.55, 152 mm gun. An original design.
y = height above ground, z = 0 at the hull centre, front is -Z. Same conventions as gen_t90m_mesh."""
from hardlib import *
M.CG_S,M.WL=0.,0.
def face(q,o):                                       # wind a quad so that tiles() grow towards o
    q=[tuple(map(float,p)) for p in q]; n=np.cross(V3(q[1])-V3(q[0]),V3(q[3])-V3(q[0])); return q if n@V3(o)>0 else [q[1],q[0],q[3],q[2]]
def plate(p,q,o,nu,nv,th,kind="era",gap=.012,bev=.014): tiles(p,face(q,o),nu,nv,th,gap=gap,kind=kind,bev=bev)
def pair(p,q,o,kind="paint",back="dark"):            # one sheet seen from both sides
    q=[V3(v) for v in q]; o=V3(o)/np.linalg.norm(o); quad(p,*map(tuple,q),kind,o); quad(p,*[tuple(v-o*.012) for v in q],back,-o)
# ===================================================================== hull
part("hull"); RD,NZ=1.50,-3.80
sweep("hull",[(NZ,1.00),(-2.42,RD),(-1.30,RD),(1.25,RD),(3.50,RD-.03),(3.72,1.20),(3.55,.62),(3.25,.47,"dark"),(-3.15,.47)],-1.13,1.13)
for sg in (-1,1):
    o=(sg,0,0); X=sg*1.13
    grid("hull",[[(X,y,z) for z,y in ((NZ,1.00),(-2.42,RD),(1.25,RD),(3.50,RD-.03),(3.72,1.20))],[(X,y,z) for z,y in ((NZ,1.00),(-3.15,.47),(1.25,.47),(3.25,.47),(3.72,1.20))]],out=o,kind="dark")
    box("hull",(sg*1.47,1.34,.30),(.35,.15,3.15),bev=.03)                                       # sponson over the track
    for z0,z1 in ((-2.75,-1.75),(-1.70,-.70),(1.55,2.45),(2.50,3.38)): box("hull",(sg*1.52,1.505,(z0+z1)/2),(.27,.035,(z1-z0)/2),bev=.018)
    pair("hull",[(sg*1.135,1.22,-2.85),(sg*1.86,1.22,-2.85),(sg*1.86,1.17,-3.62),(sg*1.135,1.17,-3.62)],(0,1,.02)); pair("hull",[(sg*1.135,1.17,-3.62),(sg*1.86,1.17,-3.62),(sg*1.86,.80,-3.86),(sg*1.135,.80,-3.86)],(0,.4,-1),"rubber","rubber")
    # faceted skirts: five shields, each bent outwards in the middle
    for z0,z1 in ((-3.42,-2.12),(-2.06,-.76),(-.70,.60),(.66,1.96),(2.02,3.36)):
        cut=.20 if z0<-3 else 0; a,b,c=(sg*1.83,1.49),(sg*1.975,1.16),(sg*1.89,.58)
        up=[(*a,z0+cut),(*a,z1),(*b,z1),(*b,z0+cut*.3)]; lo=[(*b,z0+cut*.3),(*b,z1),(*c,z1),(*c,z0+cut*2.2)]
        pair("hull",up,(sg,.45,0)); pair("hull",lo,(sg,-.15,0))
        plate("hull",up,(sg,.45,0),2,1,.045); plate("hull",lo,(sg,-.15,0),2,2,.060)
        quad("hull",(sg*1.83,1.49,z0+cut),(sg*1.83,1.49,z1),(sg*1.78,1.46,z1),(sg*1.78,1.46,z0+cut),"paint",(0,1,0))
    # head lights: a slit in an armoured eyebrow
    box("hull",(sg*1.42,1.33,-3.02),(.26,.10,.20),bev=.04); quad("hull",(sg*1.42-.20,1.36,-3.225),(sg*1.42+.20,1.36,-3.225),(sg*1.42+.20,1.31,-3.225),(sg*1.42-.20,1.31,-3.225),"lamp",(0,0,-1))
    cyl("hull",(sg*.78,.80,-3.60),(sg*.78,.80,-3.80),.06,"steel",12); box("hull",(sg*.78,.80,-3.80),(.035,.10,.05),"steel",bev=.01)
    cyl("hull",(sg*.78,.80,3.55),(sg*.78,.80,3.80),.055,"steel",12)
    box("hull",(sg*1.50,1.30,3.46),(.22,.05,.03),"redlamp")
    for k in range(7): box("hull",(sg*.60,.78+k*.075,3.70+.02*(k<6)),(.42,.022,.03),"dark",rot((1,0,0),-28))      # exhaust grille in the stern
gl=lambda x,t:(x,1.00+(RD-1.00)*t,NZ+(NZ*-1-2.42)*t)
for a,b in ((-1.09,-.04),(.04,1.09)): plate("hull",[gl(a,.04),gl(b,.04),gl(b,.60),gl(a,.60)],(0,.9,-.4),3,2,.085)
plate("hull",[(1.08,.95,-3.76),(-1.08,.95,-3.76),(-1.08,.55,-3.25),(1.08,.55,-3.25)],(0,-.6,-1),5,1,.05)
for x in (-.62,.62): box("hull",(x,RD-.03,-2.62),(.20,.05,.07),"dark",bev=.015); quad("hull",(x-.17,RD+.015,-2.695),(x+.17,RD+.015,-2.695),(x+.17,RD-.055,-2.695),(x-.17,RD-.055,-2.695),"lens",(0,.1,-1))
lathe("hull",[(RD-.01,.33),(RD+.035,.32),(RD+.035,.28)],"paint",30,"y",(-.62,0,-2.10)); lathe("hull",[(RD-.01,.33),(RD+.05,.32),(RD+.07,.26),(RD+.075,.002)],"paint",30,"y",(.62,0,-2.10),(0,1,0)); lathe("hull",[(RD+.022,.28),(RD+.02,.002)],"dark",24,"y",(-.62,0,-2.10),(0,1,0))
part("hullhatch",(-.62,RD+.05,-1.76),(1,0,0)); lathe("hullhatch",[(RD+.035,.31),(RD+.07,.30),(RD+.09,.24),(RD+.095,.002)],"paint",30,"y",(-.62,0,-2.10),(0,1,0)); lathe("hullhatch",[(RD+.035,.31),(RD+.03,.002)],"dark",30,"y",(-.62,0,-2.10),(0,-1,0)); box("hullhatch",(-.62,RD+.105,-2.18),(.08,.014,.02),"steel")
part("hull",(0,0,0))
for z in np.arange(2.05,2.62,.095): box("hull",(0,RD+.012,z),(.92,.020,.026),"dark",rot((1,0,0),24))                          # engine deck
box("hull",(0,RD-.012,2.33),(.98,.012,.38),"dark")
for x in (-.50,.50):
    lathe("hull",[(RD-.02,.36),(RD+.03,.36),(RD+.03,.31)],"paint",30,"y",(x,0,3.06)); lathe("hull",[(RD+.005,.31),(RD+.005,.002)],"dark",30,"y",(x,0,3.06),(0,1,0))
    for k in range(6): box("hull",(x,RD+.015,3.06),(.30,.008,.022),"steel",rot((0,1,0),k*30))
# =================================================================== turret: a low wedge, nobody inside
TZ=.10; TY=RD; part("turret",(0,TY,TZ),(0,1,0))
lathe("turret",[(TY-.02,1.16),(TY+.06,1.16)],"dark",40,"y",(0,0,TZ))
foot=[(.40,-1.75),(1.10,-1.05),(1.34,-.10),(1.32,1.10),(1.12,2.00),(.98,2.45)]
belt=[(.36,-2.25),(1.28,-1.30),(1.60,-.20),(1.58,1.20),(1.32,2.18),(1.12,2.70)]
roof=[(.40,-1.20),(.88,-.92),(1.12,-.10),(1.12,1.10),(1.00,2.00),(.90,2.52)]
Yf,Yb,Yr=TY+.06,TY+.44,TY+.98
rings=((foot,Yf),(belt,Yb),(roof,Yr))
for sg in (-1,1):
    for (A,ya),(B,yb),s in ((rings[0],rings[1],-1),(rings[1],rings[2],1)):
        for i in range(5):
            q=[(sg*A[i][0],ya,A[i][1]),(sg*A[i+1][0],ya,A[i+1][1]),(sg*B[i+1][0],yb,B[i+1][1]),(sg*B[i][0],yb,B[i][1])]
            dx,dz=A[i+1][0]-A[i][0],A[i+1][1]-A[i][1]; o=(sg*dz,s*.55,-dx); quad("turret",*q,"paint" if i>1 else "dark",o)
            if i<2: plate("turret",q,o,2,2 if s>0 else 1,.075 if s>0 else .05,gap=.014,bev=.02)
            elif i==2 and s>0: plate("turret",[tuple(V3(q[j])*.0+bil(q,*uv)) for j,uv in enumerate(((.42,.10),(.97,.10),(.97,.88),(.42,.88)))],o,2,1,.05)
            elif s<0: plate("turret",q,o,2,1,.035,kind="paint")
grid("turret",[[(x*k,Yr,z) for k in (-1,-.5,0,.5,1)] for x,z in roof],out=(0,1,0),kind="paint"); grid("turret",[[(x*k,Yf,z) for k in (-1,0,1)] for x,z in foot],out=(0,-1,0),kind="dark")
for (A,ya),(B,yb),s in ((rings[0],rings[1],-1),(rings[1],rings[2],1)):
    for i,d in ((0,-1),(5,1)): quad("turret",(-A[i][0],ya,A[i][1]),(A[i][0],ya,A[i][1]),(B[i][0],yb,B[i][1]),(-B[i][0],yb,B[i][1]),"dark" if i==0 else "paint",(0,s*.4,d))
plate("turret",[(-1.02,Yb+.05,2.68),(1.02,Yb+.05,2.68),(.86,Yr-.05,2.535),(-.86,Yr-.05,2.535)],(0,.3,1),4,1,.05)
plate("turret",[(-.84,Yr,1.72),(.84,Yr,1.72),(.80,Yr,2.42),(-.80,Yr,2.42)],(0,1,0),3,1,.035,"paint")                                 # blow-out panels over the autoloader
for sg in (-1,1): plate("turret",[(sg*.42,Yr,-1.12),(sg*.84,Yr,-.86),(sg*1.02,Yr,-.12),(sg*.42,Yr,-.12)],(0,1,0),2,2,.035)
# "Repulsor-T": four emitter plates looking out over the corners; the glowing bars are a part of their own
GL=[]
def emitter(c,yaw,el):
    R=rot((0,1,0),yaw)@rot((1,0,0),-el); f=lambda v:tuple(V3(c)+R@V3(v)); n=R@V3((0,0,-1))
    box("turret",f((0,0,.06)),(.30,.20,.07),"dark",R,.02)
    for x in (-.30,.30): box("turret",f((x,0,-.02)),(.035,.215,.075),"paint",R,.012)
    for y in (-.20,.20): box("turret",f((0,y,-.02)),(.30,.03,.075),"paint",R,.010)
    for k in range(5): GL.append(("glow",[f((-.225+k*.1,-.145,-.030)),f((-.175+k*.1,-.145,-.030)),f((-.175+k*.1,.145,-.030)),f((-.225+k*.1,.145,-.030))],n))
for sg in (-1,1):
    emitter((sg*1.22,Yr-.10,-.62),-sg*52,22); emitter((sg*1.30,Yr-.14,1.72),-sg*112,22)
    for i in range(4):                                                                           # smoke launchers
        a=math.radians(40+i*14); c=(sg*1.44,Yb+.14+.05*(i%2),.38+i*.115); d=V3((sg*math.sin(a),.50,-math.cos(a)));d/=np.linalg.norm(d); cyl("turret",c,tuple(V3(c)+d*.25),.048,"steel",14)
# gunner's sight, panorama, masts, wind sensor
box("turret",(-.55,Yr+.15,-.66),(.23,.17,.27),bev=.05); quad("turret",(-.72,Yr+.25,-.935),(-.38,Yr+.25,-.935),(-.38,Yr+.07,-.935),(-.72,Yr+.07,-.935),"lens",(0,0,-1)); box("turret",(-.55,Yr+.32,-.86),(.24,.014,.14),"paint")
part("pano",(.56,Yr,-.50),(0,1,0)); lathe("pano",[(Yr,.20),(Yr+.14,.20),(Yr+.17,.16),(Yr+.19,.21),(Yr+.44,.21),(Yr+.50,.15),(Yr+.51,.002)],"paint",28,"y",(.56,0,-.50)); quad("pano",(.44,Yr+.41,-.715),(.68,Yr+.41,-.715),(.68,Yr+.23,-.715),(.44,Yr+.23,-.715),"lens",(0,0,-1)); box("pano",(.56,Yr+.32,-.66),(.145,.11,.052),"dark")
for x,h in ((-.86,1.7),(.86,1.35)): cyl("turret",(x,Yr,2.30),(x,Yr+.18,2.30),.036,"dark",12); cyl("turret",(x,Yr+.18,2.30),(x,Yr+h,2.30),.010,"dark",6,r2=.004)
# EMP mast: sinks into the roof while it charges
EZ=1.10; lathe("turret",[(Yr,.40),(Yr+.10,.38),(Yr+.10,.31)],"paint",36,"y",(0,0,EZ)); lathe("turret",[(Yr+.06,.31),(Yr+.06,.002)],"dark",36,"y",(0,0,EZ),(0,1,0))
for k in range(8): a=k*math.pi/4; box("turret",(math.cos(a)*.40,Yr+.05,EZ+math.sin(a)*.40),(.05,.05,.04),"steel",rot((0,1,0),-math.degrees(a)),.01)
part("emp",(0,Yr,EZ),(0,1,0)); lathe("emp",[(Yr-.30,.10),(Yr+.10,.10),(Yr+.12,.27),(Yr+.16,.28),(Yr+.16,.12),(Yr+.22,.12),(Yr+.22,.25),(Yr+.26,.26),(Yr+.27,.12),(Yr+.33,.12),(Yr+.33,.20),(Yr+.37,.21),(Yr+.40,.06),(Yr+.48,.03),(Yr+.49,.002)],"steel",32,"y",(0,0,EZ))
part("empglow",(0,Yr,EZ),(0,1,0))
for y,r in ((.17,.20),(.275,.185)): lathe("empglow",[(Yr+y,r),(Yr+y+.04,r)],"glow",32,"y",(0,0,EZ))
part("glow",(0,TY,TZ),(0,1,0))
for p,q,n in GL: quad(p,*q,"glow",tuple(n))
# remote machine gun
part("rws",(.50,Yr+.36,.42),(1,0,0)); PY=Yr+.36
box("turret",(.50,Yr+.08,.42),(.19,.08,.19),bev=.03)
for sg in (-1,1): box("turret",(.50+sg*.15,Yr+.26,.42),(.022,.15,.09),"paint",bev=.02)
box("rws",(.50,PY,.44),(.075,.085,.38),"dark",bev=.02); cyl("rws",(.50,PY+.01,.08),(.50,PY+.01,-.70),.026,"steel",12); cyl("rws",(.50,PY+.01,-.70),(.50,PY+.01,-.86),.042,"dark",12); box("rws",(.74,PY-.02,.46),(.13,.14,.19),"paint",bev=.025); box("rws",(.30,PY+.02,.30),(.07,.09,.16),"paint",bev=.02); quad("rws",(.25,PY+.09,.138),(.35,PY+.09,.138),(.35,PY-.05,.138),(.25,PY-.05,.138),"lens",(0,0,-1))
# ====================================================================== gun, 152 mm
GY,GZ=TY+.46,-1.30; part("gun",(0,GY,GZ),(1,0,0))
box("gun",(0,GY,-1.85),(.33,.30,.50),"paint",bev=.09)
for sg in (-1,1): plate("gun",[(sg*.335,GY-.24,-2.30),(sg*.335,GY-.24,-1.50),(sg*.335,GY+.17,-1.50),(sg*.335,GY+.17,-2.30)],(sg,0,0),2,1,.04)
lathe("gun",[(-2.34,.235),(-2.48,.225),(-2.62,.19),(-2.64,.14)],"dark",30,"z",(0,GY,0)); cyl("gun",(.24,GY+.16,-2.30),(.24,GY+.16,-2.52),.026,"dark",12)
part("barrel",(0,GY,GZ),(1,0,0)); MZ=-7.00; pr=[(-2.50,.135)]
for a,b in ((-2.62,-3.50),(-3.54,-4.42)): pr+=[(a,.150),(a-.04,.158),(a-.10,.158),(a-.14,.146),(b+.04,.143),(b,.132)]
pr+=[(-4.46,.132),(-4.54,.186),(-4.62,.194),(-5.16,.194),(-5.26,.182),(-5.34,.124)]
pr+=[(-5.38,.128),(-5.42,.136),(-5.50,.136),(-5.54,.124),(-6.40,.116)]
lathe("barrel",pr,"barrel",32,"z",(0,GY,0))
sec=lambda z,a,b:[(x*a,GY+y*b,z) for x,y in ((-1,-.45),(-.6,-1),(.6,-1),(1,-.45),(1,.45),(.6,1),(-.6,1),(-1,.45))]                         # slotted muzzle brake
grid("barrel",[sec(-6.38,.12,.12),sec(-6.44,.205,.155),sec(-6.96,.205,.155),sec(MZ,.175,.135)],True,"steel"); quad("barrel",(-.10,GY+.10,MZ-.002),(.10,GY+.10,MZ-.002),(.10,GY-.10,MZ-.002),(-.10,GY-.10,MZ-.002),"steel",(0,0,-1))
for sg in (-1,1):
    for z in (-6.55,-6.70,-6.85): quad("barrel",(sg*.2065,GY+.06,z-.045),(sg*.2065,GY+.06,z+.045),(sg*.2065,GY-.06,z+.045),(sg*.2065,GY-.06,z-.045),"bore",(sg,0,0))
lathe("barrel",[(MZ-.004,.076),(MZ-.004,.002)],"bore",28,"z",(0,GY,0),(0,0,-1)); box("barrel",(0,GY+.17,-6.45),(.03,.03,.05),"dark",bev=.008)
# ============================================================ running gear
RW,IW,SW=.40,.31,.31
part("road")
for x0 in (-.195,.060):
    lathe("road",[(x0,RW*.82),(x0,RW-.03),(x0+.02,RW),(x0+.115,RW),(x0+.135,RW-.03),(x0+.135,RW*.82)],"tyre",32)
lathe("road",[(.194,RW*.82),(.180,RW*.74),(.120,RW*.64),(.110,RW*.40),(.165,RW*.34),(.215,RW*.30),(.235,RW*.22),(.238,.002)],"wheel",32,out=(1,0,0)); lathe("road",[(-.194,RW*.82),(-.12,RW*.5),(-.12,.002)],"wheel",32,out=(-1,0,0)); lathe("road",[(-.060,RW*.80),(.060,RW*.80)],"dark",24)
for k in range(6): t=2*math.pi*k/6; box("road",(.135,math.sin(t)*RW*.55,math.cos(t)*RW*.55),(.026,.066,.024),"wheel",rot((1,0,0),90-math.degrees(t)))
part("idler"); lathe("idler",[(-.13,.05),(-.13,IW-.05),(-.11,IW),(-.05,IW),(-.04,IW-.08),(.04,IW-.08),(.05,IW),(.11,IW),(.13,IW-.05)],"steel",28); lathe("idler",[(.13,IW-.05),(.09,IW*.62),(.10,IW*.36),(.17,IW*.28),(.175,.002)],"wheel",28,out=(1,0,0)); lathe("idler",[(-.13,IW-.05),(-.13,.002)],"wheel",28,out=(-1,0,0))
part("sprocket")
for x0 in (-.24,.20):
    n=14; ring=lambda x,k:[(x,math.sin(2*math.pi*j/(4*n))*r,math.cos(2*math.pi*j/(4*n))*r) for j in range(4*n) for r in [(SW+.045 if j%4 in (1,2) else SW-.025)*k]]
    grid("sprocket",[ring(x0,.7),ring(x0,1),ring(x0+.04,1),ring(x0+.04,.7)],True,"steel")
lathe("sprocket",[(-.24,SW*.72),(.24,SW*.72)],"dark",26); lathe("sprocket",[(.24,SW*.72),(.20,SW*.55),(.22,SW*.40),(.25,SW*.35),(.255,.002)],"wheel",26,out=(1,0,0)); lathe("sprocket",[(-.24,SW*.72),(-.24,.002)],"dark",26,out=(-1,0,0))
part("roller"); lathe("roller",[(-.15,.002),(-.15,.11),(.12,.11),(.14,.08),(.14,.002)],"wheel",18)
part("link"); W=.32
for sg in (-1,1):
    box("link",(sg*.172,0,0),(.132,.022,.064),"track"); box("link",(sg*.172,-.030,0),(.105,.012,.044),"pad"); box("link",(sg*(W-.008),0,.0),(.014,.026,.070),"steel")
box("link",(0,.0,0),(.040,.018,.054),"track")
for s in (-1,1): quad("link",(-.03,.018,s*.034),(.03,.018,s*.034),(.015,.098,s*.014),(-.015,.098,s*.014),"track",(0,.2,s)); quad("link",(s*.03,.018,-.034),(s*.03,.018,.034),(s*.015,.098,.014),(s*.015,.098,-.014),"track",(s,.2,0))
quad("link",(-.015,.098,-.014),(.015,.098,-.014),(.015,.098,.014),(-.015,.098,.014),"track",(0,1,0))
# ==================================================================== paint: graphite splinters, one red crack
rng=np.random.default_rng(152)
Kv=rng.normal(size=(26,3));Kv/=np.linalg.norm(Kv,axis=1,keepdims=True);Kf=rng.uniform(.9,2.6,26);Ph=rng.uniform(0,6.28,26)
def wave(X,Y,Z,a,b,sc=1.): return sum(np.sin((X*Kv[i,0]+Y*Kv[i,1]+Z*Kv[i,2])*Kf[i]*sc+Ph[i]) for i in range(a,b))/math.sqrt(b-a)
SEED=rng.uniform((-2.2,.4,-4),(2.2,2.6,4),(46,3)); TONE=np.array(((58,61,66),(72,76,82),(45,47,52),(88,91,95.)))[rng.integers(0,4,46)]
def splinter(X,Y,Z):
    d=np.full(X.shape,1e9); c=np.zeros(X.shape+(3,))
    for s,t in zip(SEED,TONE): q=np.abs(X-s[0])*1.0+np.abs(Y-s[1])*1.3+np.abs(Z-s[2])*.75+.35*np.abs((X-s[0])+(Z-s[2])); m=q<d; d=np.where(m,q,d); c=np.where(m[...,None],t,c)
    return c
def label(t,h=64):
    f=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",h); w=int(f.getlength(t)); im=Image.new("L",(w,h+14),0); ImageDraw.Draw(im).text((0,0),t,255,font=f); return np.array(im)/255.
NAME,NUM=label("МОНОЛИТ"),label("152")
def stamp(c,u,v,ok,im,col,a=.9):
    h,w=im.shape; i=np.clip((v*h).astype(int),0,h-1); j=np.clip((u*w).astype(int),0,w-1); m=(im[i,j]*(ok&(u>0)&(u<1)&(v>0)&(v<1))*a)[...,None]; return c*(1-m)+np.array(col,float)*m
flat=dict(rubber=(36,36,36),dark=(30,31,34),steel=(80,80,80),bore=(12,12,12),tyre=(38,38,38),pad=(32,32,32),track=(66,64,61),lens=(96,22,26),lamp=(228,232,236),redlamp=(150,22,20),glow=(255,46,34))
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); grain=r.normal(0,1,X.shape)[...,None]; pt=g["part"]
    lu,lv=max(g["w"],1e-3),max(g["h"],1e-3); e=np.minimum(np.minimum(U,1-U)*lu if not g["closed"] else 9,np.minimum(V,1-V)*lv)
    if k in("paint","era","barrel","wheel"):
        c=splinter(X,Y,Z) if k in("paint","era") else np.ones(X.shape+(3,))*np.array((56,58,62.))
        if k=="era": c=c*(.94+.12*r.random())
        if k!="wheel" and pt in("turret","hull"):                                              # the crack runs down the right side and over the roof
            w=X-.42*np.sin(Z*1.9)-.22*np.sign(np.sin(Z*5.3))*np.abs(np.sin(Z*2.65))-.55 if pt=="turret" else np.full(X.shape,9.)
            m=np.clip(1.4-np.abs(w)/.022,0,1)*(np.abs(Ny)>.55)*(Y>2.3); c=c*(1-m[...,None])+np.array((214,26,22.))*m[...,None]
        if min(lu,lv)>.10:
            c=c*np.where(e<.010,.62,1.)[...,None]; w=np.exp(-((e-.014)/.006)**2)*np.clip(wave(X,Y,Z,18,26,9)*.9,0,1); c=c+(np.array((158,160,162.))-c)*(w*.45)[...,None]
        c=c*(1+.05*wave(X,Y,Z,18,26,3.1))[...,None]
        if pt=="hull" and k!="wheel": d=np.clip((1.10-Y)/.75,0,1)*np.clip(.55+.35*wave(X,Y,Z,2,12,2.6),0,1); c=c+(np.array((116,106,92.))-c)*(d*.50)[...,None]
        if k=="wheel": d=np.clip(.45+.3*wave(X,Y,Z,2,12,8),0,1); c=c+(np.array((108,100,88.))-c)*(d*.45)[...,None]
        if k=="barrel": m=((np.abs(Z+4.70)<.035)|(np.abs(Z+5.08)<.035))[...,None]; c=np.where(m,np.array((196,26,22.)),c)
        s=np.where(X>0,-1,1)
        if pt=="hull": c=stamp(c,(s*(Z-1.31)+.60)/1.20,(1.45-Y)/.20,(ax>1.80)&(Y>1.18)&(np.abs(Z-1.31)<.62),NAME,(214,216,218),.85)
        if pt=="turret": c=stamp(c,(s*(Z-1.52)+.24)/.48,(2.30-Y)/.22,(ax>1.05)&(np.abs(Z-1.52)<.26)&(Y>2.0)&(Y<2.32),NUM,(214,216,218),.0)
        return c+grain*1.4
    c=np.ones(X.shape+(3,))*np.array(flat[k],float)
    if k=="glow": return c+np.array((0,120,90.))*np.clip(1-np.abs(U-.5)*3.2,0,1)[...,None]
    if k=="track": c=c*(1+.10*wave(X,Y,Z,2,12,30))[...,None]; c=np.where((e<.006)[...,None],c*1.45,c)
    if k=="lens": c=c*(.6+1.1*np.clip(1-V-.35*U,0,1))[...,None]
    if k=="tyre": d=np.clip(.4+.35*wave(X,Y,Z,2,12,8),0,1);c=c+(np.array((96,90,80.))-c)*(d*.35)[...,None]
    return c+grain*2.
M.finish("raskol",painter)
