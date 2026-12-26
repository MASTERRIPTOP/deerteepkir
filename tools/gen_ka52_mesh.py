# -*- coding: utf-8 -*-
"""MONOLITH Ka-52, in METRES: fuselage 13.6, rotors 14.5 across, height 4.95, three blades each way.
y = height above ground on its wheels, z = 0 at the rotor mast (station 5.4), nose is -Z."""
from hardlib import *
M.CG_S,M.WL=5.4,0.
Pt=lambda x,y,s:(x,y,s-5.4)
W=smooth([(0,.10),(.12,.40),(.35,.63),(.8,.80),(1.5,.90),(2.5,.95),(3.9,.95),(5,.90),(6.5,.80),(8,.56),(10,.35),(12,.25),(13.3,.07)])
TP=smooth([(0,1.50),(.12,1.70),(.35,1.84),(.8,2.00),(1.5,2.13),(1.9,2.21),(2.6,2.24),(3.6,2.30),(4.15,2.92),(5,3.04),(6.5,3.00),(8,2.76),(10,2.48),(12,2.34),(13.3,2.24)])
BT=smooth([(0,1.42),(.12,1.24),(.35,1.10),(.8,.96),(1.5,.89),(2.5,.84),(5,.84),(6.5,.96),(8,1.28),(10,1.66),(12,1.90),(13.3,2.10)])
YM=lambda s:BT(s)+(TP(s)-BT(s))*.52
def rib(s,n=36):
    r=[]
    for j in range(n):
        a=2*math.pi*j/n; c,q=math.cos(a),math.sin(a); e=2/(3.1 if q<0 else 2.7)
        x=math.copysign(abs(c)**e,c)*W(s); y=YM(s)+math.copysign(abs(q)**e,q)*((TP(s)-YM(s)) if q>0 else (YM(s)-BT(s))); r.append(Pt(x,y,s))
    return r
part("body"); SS=[0,.05,.12,.22,.35,.55,.8,1.1,1.5,1.9,2.3,2.7,3.1,3.5,3.75,3.95,4.15,4.5,5,5.6,6.2,6.8,7.4,8,8.8,9.6,10.4,11.2,12,12.7,13.3]
grid("body",[rib(s) for s in SS],True,"skin",den=1.2); grid("body",[rib(13.3),[Pt(0,2.17,13.36)]*36],True,"skin",(0,0,1)); grid("body",[rib(0),[Pt(0,1.48,-.01)]*36],True,"radome",(0,0,-1))
# ---------------------------------------------------------------- canopy: flat panes, two seats abreast
CWb=smooth([(1.72,.30),(1.95,.62),(2.4,.86),(3.0,.90),(3.7,.88),(4.05,.84)]); CWt=smooth([(1.72,.20),(1.95,.44),(2.4,.60),(3.0,.66),(3.7,.66),(4.05,.62)])
CT=smooth([(1.72,2.19),(1.95,2.36),(2.4,2.70),(2.85,2.93),(3.3,3.02),(3.7,3.04),(4.05,3.02)]); CB=lambda s:2.02 if s>2.2 else 2.10
def crib(s,o=0):
    b,t,h,y0=CWb(s)+o,CWt(s)+o,CT(s)+o,CB(s); m=y0+(h-y0)*.62
    return [Pt(-b,y0,s),Pt(-b*.99,y0+(m-y0)*.6,s),Pt(-(t+(b-t)*.45),m+.02,s),Pt(-t,h-.07,s),Pt(-t*.80,h-.02,s),Pt(-t*.35,h,s),Pt(0,h+.005,s)]
def half(s,o=0,sg=-1): return [(q[0]*(-sg),q[1],q[2]) for q in crib(s,o)]
part("canopy"); fr=[1.72,1.95,2.4,2.62]; dr=[2.62,3.0,3.35,3.62]; bk=[3.62,3.85,4.05]
for sg,d in ((-1,"l"),(1,"r")):
    grid("canopy",[half(s,0,sg) for s in fr],kind="glass",out=(sg,1,-.3),den=1.3); grid("canopy",[half(s,0,sg) for s in bk],kind="paint",out=(sg,1,.1))
    part("door_"+d,Pt(sg*CWt(3.1)*.35,CT(3.1),3.1),(0,0,1)); grid("door_"+d,[half(s,0,sg)[:6] for s in dr],kind="glass",out=(sg,1,0),den=1.3); grid("canopy",[half(s,.004,sg)[5:] for s in dr],kind="frame",out=(0,1,0))
    for s0 in (1.93,2.58): grid("canopy",[half(s,.014,sg) for s in (s0,s0+.055)],kind="frame",out=(sg,1,0))
    for s0 in (2.64,3.57): grid("door_"+d,[half(s,.014,sg)[:6] for s in (s0,s0+.05)],kind="frame",out=(sg,1,0))
    for q0 in (0,): grid("door_"+d,[[(half(s,.013,sg)[0][0],2.0+k*.07,s-5.4) for s in dr] for k in (0,1)],kind="frame",out=(sg,0,0)); grid("door_"+d,[[tuple(V3(half(s,.013,sg)[3])+V3((0,o,0))) for s in dr] for o in (-.03,.03)],kind="frame",out=(sg,.3,0))
grid("canopy",[[tuple(V3(crib(s,.013)[6])+V3((o,0,0))) for s in (1.72,1.95,2.4,2.85,3.3,3.62)] for o in (-.035,.035)],kind="frame",out=(0,1,-.2))
grid("body",[[Pt(x*CWb(s)*.97,2.0,s) for x in np.linspace(-1,1,5)] for s in (1.8,2.4,3.0,3.6,4.0)],kind="dark",out=(0,1,0)); quad("body",Pt(-.82,2.0,3.98),Pt(.82,2.0,3.98),Pt(.60,2.98,3.98),Pt(-.60,2.98,3.98),"dark",(0,0,-1))
part("seat"); box("seat",Pt(0,2.17,2.30),(.74,.17,.10),"dark",bev=.04)
for x in (-.52,-.18,.18,.52): quad("seat",Pt(x-.14,2.31,2.402),Pt(x+.14,2.31,2.402),Pt(x+.14,2.08,2.402),Pt(x-.14,2.08,2.402),"screen",(0,0,1))
for x in (-.42,.42):
    box("seat",Pt(x,2.36,3.62),(.22,.36,.06),"dark",bev=.03); box("seat",Pt(x,2.80,3.60),(.13,.09,.06),"dark",bev=.03); box("seat",Pt(x,2.07,3.40),(.22,.06,.22),"dark",bev=.02)
    n=part("pilot_l" if x<0 else "pilot_r"); M.blob(n,(x,2.36,3.40),(.21,.26,.15),"suit"); M.blob(n,(x,2.68,3.37),(.13,.14,.15),"helmet"); M.blob(n,(x,2.67,3.29),(.112,.075,.13),"visor")
# ---------------------------------------------------------------- engines, gearbox, mast
def ov(p,x,tab,kind,sg=1,n=22,out="radial"): grid(p,[[Pt(x+dx*sg+math.cos(t)*a,y+math.sin(t)*b,s) for t in np.linspace(0,2*math.pi,n+1)[:-1]] for s,dx,y,a,b in tab],True,kind,out)
for sg in (-1,1):
    ov("body",sg*.88,[(4.42,.02,2.66,.10,.10),(4.46,.02,2.66,.22,.23),(4.60,.02,2.66,.31,.33),(4.80,.01,2.67,.345,.37),(5.4,0,2.68,.355,.39),(6.3,0,2.68,.35,.385),(6.9,-.02,2.67,.31,.34),(7.5,-.10,2.63,.22,.25),(8.1,-.22,2.58,.08,.12)],"skin",sg)
    M.blob("body",(sg*.90,2.66,4.40),(.21,.22,.17),"dark",18,9); lathe("body",[(4.36-5.4,.235),(4.40-5.4,.262),(4.50-5.4,.262),(4.52-5.4,.24)],"steel",22,"z",(sg*.90,2.66,0))
    c=V3(Pt(sg*1.14,2.70,6.55)); d=V3((sg*.86,.16,.50));d/=np.linalg.norm(d); cyl("body",tuple(c-d*.15),tuple(c+d*.24),.215,"burnt",20,r2=.235,cap=False); cyl("body",tuple(c+d*.235),tuple(c+d*.02),.215,"bore",20,cap=True)
    for z in (5.0,5.25,5.5): box("body",Pt(sg*1.232,2.76,z),(.008,.10,.07),"dark")
grid("body",[[Pt(math.copysign(abs(math.cos(t))**.8,math.cos(t))*w,y0+max(0,math.sin(t))**.75*h if math.sin(t)>0 else y0-.25,s) for t in np.linspace(0,2*math.pi,25)[:-1]] for s,w,y0,h in ((4.0,.30,2.75,.10),(4.4,.46,2.90,.28),(4.9,.50,2.95,.45),(5.4,.50,2.95,.50),(5.9,.48,2.95,.46),(6.6,.40,2.90,.30),(7.4,.24,2.75,.16),(8.0,.08,2.62,.08))],True,"skin")
part("mast",Pt(0,3.4,5.4),(0,1,0)); LY,UY=3.86,4.72
lathe("body",[(3.35,.24),(3.50,.20)],"dark",20,"y",(0,0,0))
lathe("mast",[(3.42,.13),(LY-.20,.12),(LY-.18,.23),(LY-.10,.23),(LY-.08,.13)],"steel",18,"y"); lathe("mast",[(LY+.10,.105),(UY-.20,.10),(UY-.18,.21),(UY-.10,.21),(UY-.08,.10)],"steel",18,"y")
part("hub"); lathe("hub",[(-.11,.10),(-.09,.24),(.09,.24),(.12,.14),(.13,.002)],"steel",20,"y")
for k in range(3):
    a=2*math.pi*k/3; d=V3((math.cos(a),0,-math.sin(a))); cyl("hub",tuple(d*.15),tuple(d*.62),.075,"steel",10); box("hub",tuple(d*.55),(.14,.055,.07),"dark",rot((0,1,0),math.degrees(a)),.015); cyl("hub",tuple(d*.38+V3((0,-.14,0))+np.cross(d,(0,1,0))*.13),tuple(d*.38+V3((0,.04,0))+np.cross(d,(0,1,0))*.13),.018,"steel",6)
# one blade along +X, leading edge -Z (turns towards -Z); swept tip
part("blade"); st=[(.60,.10,.05),(.80,.13,.045),(1.15,.265,.040),(2.5,.265,.034),(4,.262,.030),(5.6,.258,.026),(6.35,.252,.022)]; rows=[]
def foil(x,c,t,o=0,dy=0,sg=1): return [(x,sg*max(.003,2.0*t*(math.sqrt(f)*1.1*(1-f)+.02))+dy,o-c*.55+2*c*f) for f in (0,.04,.12,.25,.45,.7,1)]
stt=st+[(6.75,.225,.018),(7.05,.17,.014),(7.25,.09,.008)]; off=[0]*len(st)+[.10,.26,.42]
for sg in (1,-1): grid("blade",[foil(x,c,t,o,0,sg) for (x,c,t),o in zip(stt,off)],kind="blade",out=(0,sg,0),den=.8)
part("disc"); grid("disc",[[(math.cos(t)*r,0,math.sin(t)*r) for t in np.linspace(0,2*math.pi,49)[:-1]] for r in (.7,3,5,6.6,7.25)],True,"glass",(0,1,0),.25)
# ---------------------------------------------------------------- wings, pylons, stores
def slabwing(p,x0,x1,LE,TE,y,t,sg,kind="skin",cap=True):
    xs=np.linspace(x0,x1,4); fs=[0,.03,.10,.25,.45,.7,1]
    for u in (1,-1): grid(p,[[Pt(sg*x,y(x)+u*(t(x)*M.T(f)*.5+.004),LE(x)+(TE(x)-LE(x))*f) for f in fs] for x in xs],out=(0,u,0),kind=kind)
    quad(p,Pt(sg*x1,y(x1)-.01,LE(x1)),Pt(sg*x1,y(x1)-.01,TE(x1)),Pt(sg*x1,y(x1)+.01,TE(x1)),Pt(sg*x1,y(x1)+.01,LE(x1)),kind,(sg,0,0))
    for f in (1,): quad(p,Pt(sg*x0,y(x0)-.005,TE(x0)),Pt(sg*x1,y(x1)-.005,TE(x1)),Pt(sg*x1,y(x1)+.005,TE(x1)),Pt(sg*x0,y(x0)+.005,TE(x0)),kind,(0,0,1))
WY=lambda x:2.02-.06*(x-.8)
for sg,d in ((-1,"l"),(1,"r")):
    slabwing("body",.70,3.32,lambda x:5.10+.10*x,lambda x:6.62-.10*x,WY,lambda x:.20-.02*x,sg)
    lathe("body",[(4.75-5.4,.002),(4.80-5.4,.05),(4.95-5.4,.10),(5.2-5.4,.125),(6.2-5.4,.125),(6.6-5.4,.09),(6.75-5.4,.03)],"skin",18,"z",(sg*3.42,WY(3.4),0)); cyl("body",Pt(sg*3.42,WY(3.4),6.74),Pt(sg*3.42,WY(3.4),6.80),.03,"dark",8)
    lathe("body",[(5.02-5.4,.002),(5.04-5.4,.025),(5.10-5.4,.03)],"navl" if sg<0 else "navr",10,"z",(sg*3.53,WY(3.4)+.03,0))
    part("stores_"+d,Pt(sg*2.2,WY(2.2),5.85),(1,0,0)); n="stores_"+d
    for x in (1.62,2.62): box(n,Pt(sg*x,WY(x)-.19,5.85),(.045,.13,.42),"skin",bev=.03)
    # B8V20: twenty tubes; front plate drilled
    x=1.62; y=WY(x)-.60; lathe(n,[(4.88-5.4,.235),(4.92-5.4,.262),(6.45-5.4,.262),(6.62-5.4,.20),(6.68-5.4,.002)],"pod",28,"z",(sg*x,y,0)); lathe(n,[(4.88-5.4,.235),(4.875-5.4,.002)],"pod",28,"z",(sg*x,y,0),(0,0,-1))
    for r,k,q in ((.055,3,0),(.135,7,.2),(.205,10,0)):
        for i in range(k): a=2*math.pi*i/k+q; lathe(n,[(4.868-5.4,.031),(4.868-5.4,.002)],"bore",10,"z",(sg*x+math.cos(a)*r,y+math.sin(a)*r,0),(0,0,-1)); lathe(n,[(4.874-5.4,.036),(4.862-5.4,.036),(4.862-5.4,.031)],"steel",10,"z",(sg*x+math.cos(a)*r,y+math.sin(a)*r,0))
    # Vikhr: two rows of three tubes
    x=2.62; y=WY(x)-.44
    for i in range(3):
        for j in range(2):
            cx,cy=sg*x+(i-1)*.165,y-j*.165; lathe(n,[(4.62-5.4,.066),(4.64-5.4,.074),(7.28-5.4,.074),(7.30-5.4,.066)],"tube",16,"z",(cx,cy,0)); lathe(n,[(4.625-5.4,.066),(4.60-5.4,.002)],"cap",16,"z",(cx,cy,0),(0,0,-1)); lathe(n,[(7.295-5.4,.066),(7.295-5.4,.002)],"dark",16,"z",(cx,cy,0),(0,0,1))
    for z in (5.0,5.85,6.8): box(n,Pt(sg*x,y-.083,z),(.258,.172,.022),"steel")
    # sponson and main leg
    sw=lambda s,a:[Pt(sg*(.98+math.cos(t)*a),1.36+math.sin(t)*b,s) for t in np.linspace(0,2*math.pi,21)[:-1] for b in [min(.36,a*.95)]]
    grid("body",[sw(s,a) for s,a in ((4.7,.03),(4.9,.18),(5.3,.31),(5.9,.36),(6.8,.36),(7.3,.29),(7.8,.14),(8.0,.02))],True,"skin")
    n=part("gear_"+d,Pt(sg*1.10,1.40,5.90)); cyl(n,Pt(sg*1.10,1.42,5.90),Pt(sg*1.10,.85,5.90),.065,"steel",12); cyl(n,Pt(sg*1.10,.90,5.90),Pt(sg*1.10,.38,5.90),.042,"chrome",12); cyl(n,Pt(sg*1.10,1.30,6.25),Pt(sg*1.10,.80,5.92),.03,"steel",8); cyl(n,Pt(sg*1.10,.38,5.90),Pt(sg*1.30,.38,5.90),.035,"steel",8)
    n=part("wheel_"+d,Pt(sg*1.27,.38,5.90)); M.wheel(n,sg*1.27,5.90,.38,.105)
    # tailplane with end plates
    slabwing("body",.10,1.72,lambda x:10.35+.22*x,lambda x:11.30+.05*x,lambda x:2.20,lambda x:.10-.02*x,sg)
    TV=lambda q,h:Pt(sg*(1.74+.05*q),2.20+h,q*0+0)
    for u in (-1,1):
        grid("body",[[ (sg*(1.74+.07*h)+u*(.018*M.T(f)+.004)*1.0,2.20+h,10.55+.42*abs(h-.05)+(.92-.42*abs(h)*.9)*f-5.4) for f in (0,.05,.15,.35,.65,1)] for h in (-.42,-.2,0,.3,.6,.86)],kind="fin",out=(u,0,0))
# ---------------------------------------------------------------- fin and rudder
LEf=lambda h:10.95+.86*h; TEf=lambda h:13.05+.36*h
def finp(p,f0,f1,h0,h1,kind="fin"):
    fs=[f0+(f1-f0)*k/6 for k in range(7)]
    for u in (-1,1): grid(p,[[Pt(u*(.075*M.T(f)*(1-.25*h/1.8)+.004),2.20+h,LEf(h)+(TEf(h)-LEf(h))*f) for f in fs] for h in np.linspace(h0,h1,6)],kind=kind,out=(u,0,0))
    quad(p,*[Pt(x,2.20+h1,LEf(h1)+(TEf(h1)-LEf(h1))*f) for x,f in ((-.03,f0),(.03,f0),(.012,f1),(-.012,f1))],kind,(0,1,0))
finp("body",0,.70,0,1.92); part("rudder",Pt(0,2.5,LEf(.3)+(TEf(.3)-LEf(.3))*.70),(0,1,.21)); finp("rudder",.705,1,.12,1.86)
cyl("body",Pt(0,2.20,13.3),Pt(0,2.20,13.62),.05,"dark",10); box("body",Pt(0,4.14,12.95),(.02,.03,.12),"dark"); cyl("body",Pt(0,1.92,12.0),Pt(0,1.62,12.35),.025,"steel",8)
# ---------------------------------------------------------------- nose sensors, gun, front leg
part("ball",Pt(0,.80,1.35),(0,1,0)); lathe("body",[(.98,.20),(.88,.20)],"dark",22,"y",(0,0,1.35-5.4)); M.blob("ball",(0,.74,1.35),(.225,.225,.225),"paint",22,13); quad("ball",Pt(-.13,.83,1.13),Pt(.02,.83,1.13),Pt(.02,.66,1.13),Pt(-.13,.66,1.13),"lens",(0,0,-1)); quad("ball",Pt(.05,.81,1.135),Pt(.14,.81,1.135),Pt(.14,.70,1.135),Pt(.05,.70,1.135),"lens",(0,0,-1)); box("ball",Pt(0,.745,1.155),(.165,.115,.022),"dark",bev=0)
for sg in (-1,1): cyl("body",Pt(sg*.30,1.55,.32),Pt(sg*.34,1.60,-.38),.014,"steel",8); M.blob("body",(sg*.70,1.32,.95),(.09,.10,.13),"dark",12,7); M.blob("body",(sg*.42,3.02,4.12),(.07,.05,.12),"dark",10,6)
lathe("body",[(2.08,.10),(2.20,.10),(2.25,.06),(2.26,.002)],"dark",14,"y",(0,0,1.62-5.4))
box("body",Pt(1.02,1.26,4.35),(.13,.20,.52),"skin",bev=.05)
part("gun",Pt(1.10,1.22,4.05),(1,0,0)); box("gun",Pt(1.12,1.22,4.0),(.10,.12,.46),"dark",bev=.03); cyl("gun",Pt(1.12,1.22,3.55),Pt(1.12,1.22,2.05),.034,"steel",12); cyl("gun",Pt(1.12,1.22,3.50),Pt(1.12,1.22,3.05),.052,"dark",12); cyl("gun",Pt(1.12,1.22,2.05),Pt(1.12,1.22,1.84),.05,"dark",12,r2=.058); lathe("gun",[(1.838-5.4,.03),(1.838-5.4,.002)],"bore",12,"z",(1.12,1.22,0),(0,0,-1))
n=part("gear_nose",Pt(0,1.05,1.95)); cyl(n,Pt(0,1.10,1.95),Pt(0,.60,1.95),.05,"steel",12); cyl(n,Pt(0,.65,1.95),Pt(0,.22,1.95),.034,"chrome",12); cyl(n,Pt(-.17,.22,1.95),Pt(.17,.22,1.95),.028,"steel",8); cyl(n,Pt(0,.95,2.35),Pt(0,.62,1.97),.024,"steel",8)
n=part("wheel_nose",Pt(0,.22,1.95)); M.wheel(n,-.13,1.95,.22,.06); M.wheel(n,.13,1.95,.22,.06)
for y,s in ((3.03,9.3),(2.62,9.7)): pass
for s in (8.6,9.7): box("body",Pt(0,TP(s)+.09,s),(.012,.11,.11),"dark",rot((1,0,0),-20),0)
for sg in (-1,1):
    for i in range(4):
        for j in range(3): box("body",Pt(sg*(W(9.0)-.005),1.92+j*.10,8.78+i*.12),(.03,.036,.045),"dark")   # flare blocks

# ==================================================================== paint
rng=np.random.default_rng(52); Kv=rng.normal(size=(24,3));Kv/=np.linalg.norm(Kv,axis=1,keepdims=True);Kf=rng.uniform(.9,2.6,24);Ph=rng.uniform(0,6.28,24)
def wave(X,Y,Z,a,b,sc=1.): return sum(np.sin((X*Kv[i,0]+Y*Kv[i,1]+Z*Kv[i,2])*Kf[i]*sc+Ph[i]) for i in range(a,b))/math.sqrt(b-a)
DARK,GRN,BLUE=np.array((66,75,80.)),np.array((84,94,78.)),np.array((132,166,182.))
def label(t,h=64):
    f=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",h); w=int(f.getlength(t)); im=Image.new("L",(w,h+14),0); ImageDraw.Draw(im).text((0,0),t,255,font=f); return np.array(im)/255.
N52,MONO=label("52"),label("MONOLITH")
def stamp(c,u,v,ok,im,col,a=.92):
    h,w=im.shape; i=np.clip((v*h).astype(int),0,h-1); j=np.clip((u*w).astype(int),0,w-1); m=(im[i,j]*(ok&(u>0)&(u<1)&(v>0)&(v<1))*a)[...,None]; return c*(1-m)+np.array(col,float)*m
def star(c,X,Y,ok,r):
    a=np.arctan2(X,Y); q=np.hypot(X,Y); k=(a+math.pi/5)%(2*math.pi/5)-math.pi/5
    t=np.abs(k); R=math.sin(math.radians(18))/np.sin(math.radians(162)-t); m=ok&(q<r*R*1.0/ (math.sin(math.radians(18))/math.sin(math.radians(162)))); e=ok&(q<r*1.22*R/(math.sin(math.radians(18))/math.sin(math.radians(162))))
    return np.where(m[...,None],np.array((176,34,30.)),np.where(e[...,None],np.array((226,224,214.)),c))
flat=dict(dark=(40,43,45),steel=(96,97,94),chrome=(176,178,178),burnt=(70,58,50),bore=(16,16,16),tyre=(38,38,38),hub=(110,118,110),radome=(52,57,60),frame=(58,66,70),screen=(24,74,60),suit=(74,82,58),helmet=(196,198,192),visor=(24,28,34),lens=(28,54,72),pod=(92,100,88),tube=(88,96,76),cap=(48,52,46),navl=(190,20,16),navr=(20,170,60),blade=(44,47,49),glass=(74,92,92))
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); grain=r.normal(0,1,X.shape)[...,None]; pt=g["part"]
    if k in("skin","paint","fin"):
        e=np.clip(wave(X,Y,Z,0,8,.95)*6-1.2,0,1)[...,None]; c=DARK*(1-e)+GRN*e
        lvl=1.52+.10*np.sin(Z*1.7)+.55*np.clip((Z-7.6)/4,0,1); b=np.clip((lvl-Y)*14,0,1)*(1 if k!="fin" else 0); b=np.where(Ny<-.75,1,b)[...,None] if k=="skin" else (b*0)[...,None]
        c=c*(1-b)+BLUE*b
        if pt=="body":
            ln=np.zeros(X.shape,bool)
            for z in (1.5,2.62,3.7,4.4,5.1,6.7,7.7,8.6,9.6,10.4,11.6): ln|=np.abs(Z-z)<px*1.1
            for y in (1.28,1.9): ln|=(np.abs(Y-y)<px)&(Z<8.6)&(np.abs(Ny)<.7)
            ln|=(np.abs(Y-2.55)<px)&(Z>4.4)&(Z<7.4)
            c=np.where(ln[...,None],c*.62,c)
            riv=((Z*14)%1<.16)&((Y*14)%1<.16)&(np.abs(Ny)<.8); c=np.where(riv[...,None],c*.88,c)
            sd=np.where(X>0,-1,1)
            c=stamp(c,(sd*(Z-8.05)+.30)/.60,(2.50-Y)/.44,(ax>.3)&(np.abs(Ny)<.75)&(k=="skin")&(Z>7.6)&(Z<8.5)&(ax<.75),N52,(232,206,72))
            c=stamp(c,(sd*(Z-9.76)+.42)/.84,(2.24-Y)/.15,(ax>.2)&(np.abs(Ny)<.8)&(k=="skin")&(Z>9.3)&(Z<10.2)&(ax<.5),MONO,(206,212,212),.8)
            if k=="fin": c=star(c,(Z-12.15),(Y-3.05),(ax<.2),.26)
            s=np.clip(1-np.abs(Z-7.25)/.75,0,1)*np.clip((ax-.55)*4,0,1)*np.clip((Y-2.2)*3,0,1); c=c*(1-.45*s[...,None])                     # soot behind the exhausts
        c=c*(1+.045*wave(X,Y,Z,12,24,3.2))[...,None]
        if k=="skin": d=np.clip((1.25-Y)/.4,0,1)*np.clip(.5+.35*wave(X,Y,Z,2,12,3),0,1); c=c+(np.array((118,106,86.))-c)*(d*.35)[...,None]
        return c+grain*1.4
    c=np.ones(X.shape+(3,))*np.array(flat.get(k,(90,90,90)),float)
    if k=="blade":
        c=np.where((Z<-.115)[...,None],np.array((92,94,94.)),c); c=np.where((X+0>6.55)[...,None],np.array((196,164,52.)),c)
    if k=="lens": c=c*(.7+.9*np.clip(1-V-.35*U,0,1))[...,None]
    if k=="screen": c=c*(.8+.5*(((V*9)%1<.2)|((U*5)%1<.08)))[...,None]
    if k=="glass" and pt=="disc": q=np.hypot(X,Z); c=np.ones(X.shape+(3,))*np.array((40,43,45.)); c=np.where((q>6.7)[...,None],np.array((150,128,52.)),c)
    if k=="glass" and pt!="disc": c=c*(.85+.35*np.clip((Y-2.2)/.8,0,1))[...,None]
    if k=="tyre": c=c*(1+.1*wave(X,Y,Z,2,12,30))[...,None]
    return c+grain*1.6
if __name__=="__main__": M.finish("ka52",painter,96)
