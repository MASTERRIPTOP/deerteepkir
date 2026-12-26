# -*- coding: utf-8 -*-
"""MONOLITH F-35B Mk2, smooth mesh, in METRES: length 15.6, span 10.7, height 4.36, 35 deg sweep.
Everything that opens has something behind it: weapon bays with their load, wheel wells, cockpit tub, fan duct, auxiliary intake.
Moving: lift fan door, fan, intake doors, lower fan doors, roll posts, three-segment nozzle, bay doors,
flaps, tails, rudders, canopy, gear (the main legs fold inwards) and its doors."""
from hardlib import *
M.CG_S,M.WL=8.3,1.80; WL=1.80
P=M.P; smooth=M.smooth
R3=lambda x,y,s:P(x,y,s)
def bx(p,c,h,kind,R=None,bev=0.): box(p,P(*c),h,kind,R,bev)
def cy(p,a,b,r,kind="metal",n=12,r2=None,cap=True): cyl(p,P(*a),P(*b),r,kind,n,r2,cap)
def pipe(p,pts,r,kind="pipe",n=6): [cy(p,a,b,r,kind,n,cap=False) for a,b in zip(pts,pts[1:])]
W =smooth([(0,.02),(.3,.17),(.8,.36),(1.5,.55),(2.3,.72),(3.2,.86),(4.1,.96),(4.7,1.30),(5.2,1.66),(5.55,1.72),(6.95,1.72),(11.6,1.72),(12.6,1.40),(13.55,.74)])
YC=smooth([(0,-.30),(1,-.22),(2.5,-.10),(4.5,.06),(6,.10),(11,.05),(13.55,-.02)])
TC=smooth([(0,-.28),(.3,-.14),(.8,.03),(1.5,.21),(2.3,.38),(3.2,.52),(4.2,.70),(5.0,.92),(5.55,.98),(6.95,.96),(8.2,.88),(10,.74),(12,.66),(13.55,.62)])
BC=smooth([(0,-.32),(.3,-.45),(.8,-.60),(1.5,-.74),(2.3,-.84),(3.2,-.90),(4.5,-.95),(6,-.97),(9.5,-.97),(11.5,-.86),(13.55,-.66)])
BW=smooth([(0,.02),(4.1,.96),(5.0,1.20),(5.55,1.28),(8.5,1.30),(11,1.15),(12.6,.86),(13.55,.70)])
BB=smooth([(0,.02),(4.1,.96),(5.2,1.60),(9.5,1.62),(11.6,1.25),(13.55,.70)])
EX=smooth([(0,.70),(1.5,.80),(4,.78),(5.5,.95),(9,1.0),(12,.7),(13.55,.52)])
PT=smooth([(0,0),(4,0),(5.2,.20),(11,.20),(12.6,.12),(13.55,.01)])
def body(x,s,up):
    w=W(s); f=min(1.,abs(x)/w); yc=YC(s)
    if up:
        b=w if s<4.1 else min(w,BW(s)); g=min(1.,abs(x)/b)
        return yc+(((TC(s)-yc)*max(0,1-g**2.3)**EX(s))**3+(PT(s)*max(0,1-f**4)**.7)**3)**(1/3)
    b=w if s<4.1 else min(w,BB(s)); g=min(1.,abs(x)/b); q=2.2+2.6*min(1,max(0,(s-3.6)/1.5))*min(1,max(0,(13.4-s)/2.5))
    return yc-(((yc-BC(s))*max(0,1-g**q)**(.55+.17*min(1,max(0,(5-s)/2.5))))**3+(PT(s)*.6*max(0,1-f**4)**.7)**3)**(1/3)
# ---------------------------------------------------------------- openings: columns and stations are snapped to their edges
F0,F1,FX,FS=5.55,6.95,.70,6.25
NW0,NW1,NWX=2.50,3.95,.24; MW0,MW1,MWA,MWB=8.55,10.35,1.08,1.50; B0,B1,BA,BZ=7.15,10.95,.29,1.00; TX,T0,T1=.36,2.62,4.45; AX0,AX1,AXX=7.15,8.05,.60
SS=[0,.05,.14,.3,.5,.8,1.15,1.5,1.9,2.25,2.5,2.62,2.9,3.2,3.6,3.95,4.2,4.45,4.7,4.95,5.2,F0,5.9,6.25,6.6,F1,7.15,7.6,8.05,8.55,9.1,9.7,10.35,10.95,11.4,11.9,12.4,12.9,13.25,13.55]
NC=19
def layout(an,w):
    j=sorted(an); last=j[-1]; x=[float(np.interp(k,j,[an[q] for q in j])) for k in range(last+1)]
    m=NC-last; return x+[x[-1]+(w-x[-1])*math.sin(math.pi/2*k/m) for k in range(1,m+1)]
def fr(s,up):                                    # x of every column, 0..W
    w=W(s); a=[v/W(min(max(s,2.5),4.45)) for v in layout({0:0,3:TX if up else NWX},W(min(max(s,2.5),4.45)))]
    b=[v/1.72 for v in (layout({0:0,2:.30,4:AXX,5:FX,8:1.12},1.72) if up else layout({0:0,2:BA,5:FX,7:BZ,8:MWA,11:MWB},1.72))]
    t=min(1,max(0,(s-4.45)/(F0-4.45))); return [(p*(1-t)+q*t)*w for p,q in zip(a,b)]
def rib(s,up): x=fr(s,up); x=[-v for v in x[:0:-1]]+x; return [P(v,body(v,s,up),s) for v in x]
def opening(rects,up):
    def f(r,c):
        s=(SS[r]+SS[r+1])/2; x=fr(s,up); k=c-NC if c>=NC else NC-1-c; m=(x[k]+x[k+1])/2
        return any(a<m<b and p<s<q for a,b,p,q in rects)
    return f
part("body")
grid("body",[rib(s,True) for s in SS],out=(0,1,0),kind="top",den=1.3,hole=opening([(0,FX,F0,F1),(0,TX,T0,T1),(0,AXX,AX0,AX1)],True))
grid("body",[rib(s,False) for s in SS],out=(0,-1,0),kind="belly",den=1.15,hole=opening([(0,FX,F0,F1),(0,NWX,NW0,NW1),(BA,BZ,B0,B1),(MWA,MWB,MW0,MW1)],False))
def tub(n,x0,x1,s0,s1,yt,up,kind,ns=6,nx=4,yf=None):
    """Box sunk into the skin: walls start exactly on the surface."""
    e=lambda x,s:body(x,s,up); f=yf or (lambda s:yt); zz=[q for q in SS if s0-1e-6<=q<=s1+1e-6]; xx=np.linspace(x0,x1,nx)
    for x,o in ((x0,1),(x1,-1)): grid(n,[[P(x,e(x,s),s) for s in zz],[P(x,f(s),s) for s in zz]],out=(o,0,0),kind=kind)
    for s,o in ((s0,1),(s1,-1)): grid(n,[[P(x,e(x,s),s) for x in xx],[P(x,f(s),s) for x in xx]],out=(0,0,o),kind=kind)
    grid(n,[[P(x,f(s),s) for x in xx] for s in zz],out=(0,1 if up else -1,0),kind=kind)
# square opening narrows to the round duct; the fan turns inside it
def sq(up,n=32):
    r=[]
    for j in range(n):
        a=2*math.pi*j/n; c,q=math.cos(a),math.sin(a); m=max(abs(c),abs(q)); x,s=c/m*FX,FS+q/m*FX; r.append(P(x,body(x,s,up),s))
    return r
circ=lambda r,y,n=32:[P(math.cos(2*math.pi*j/n)*r,y,FS+math.sin(2*math.pi*j/n)*r) for j in range(n)]
grid("body",[sq(True),circ(.665,.55)],True,"well","in"); grid("body",[circ(.665,.55),circ(.64,.2),circ(.64,-.6)],True,"well","in"); grid("body",[circ(.64,-.6),sq(False)],True,"well","in")
part("liftfan",P(0,.22,FS),(0,1,0))
for j in range(22):
    a=2*math.pi*j/22; ux=np.array((math.cos(a),0,math.sin(a))); t=np.array((-math.sin(a),0,math.cos(a))); rows=[]
    for r,tw,ch in ((.16,.95,.075),(.40,.7,.10),(.63,.45,.115)):
        c0=np.array(P(0,.22,FS))+ux*r; d=t*math.cos(tw)*ch*.62+np.array((0,1,0))*math.sin(tw)*ch*.62; rows.append([tuple(c0-d),tuple(c0+d)])
    grid("liftfan",rows,kind="blade",out=(0,1,0))
grid("liftfan",[circ(.17,.12,16),circ(.17,.26,16),circ(.09,.36,16),circ(.01,.39,16)],True,"hub2")
for j in range(9):                                                    # stator under the fan, and its gearbox
    a=2*math.pi*j/9; cy("body",(math.cos(a)*.10,-.12,FS+math.sin(a)*.10),(math.cos(a)*.64,-.12,FS+math.sin(a)*.64),.022,"blade",6,cap=False)
cy("body",(0,-.02,FS),(0,-.34,FS),.15,"hub2",16,.05)
for k in range(-3,4): bx("body",(k*.17,-.72,FS),(.010,.10,.60),"steel",rot((0,0,1),k*3))          # vane box
def lid(name,x0,x1,s0,s1,up,piv,ax,k,off=.012,nx=6,ns=6):
    part(name,P(*piv),ax); R=lambda o:[[P(x,body(x,s,up)+o,s) for x in np.linspace(x0,x1,nx)] for s in np.linspace(s0,s1,ns)]
    sg=1 if up else -1
    grid(name,R(sg*off),out=(0,sg,0),kind=k,den=1.9 if name=="fanDoor" else 1.); grid(name,R(-sg*.035),out=(0,-sg,0),kind="inner")
    a,b=R(sg*off),R(-sg*.035)
    for q,o in ((0,(0,0,-1)),(-1,(0,0,1))): grid(name,[a[q],b[q]],out=o,kind="edge")
    for q,o in ((0,(-1,0,0)),(-1,(1,0,0))): grid(name,[[r[q] for r in a],[r[q] for r in b]],out=o,kind="edge")
lid("fanDoor",-.72,.72,F0-.02,F1+.02,True,(0,body(0,F1,True),F1+.02),(1,0,0),"top")        # one big lid, hinged aft
for sg,d in ((-1,"l"),(1,"r")):
    a,b=sorted((sg*.01,sg*(AXX+.02))); lid("auxDoor_"+d,a,b,AX0-.02,AX1+.02,True,(sg*(AXX+.02),body(AXX,7.6,True),7.6),(0,0,1),"top")
    a,b=sorted((sg*.0,sg*.72)); lid("fanExit_"+d,a,b,F0-.02,F1+.02,False,(sg*.72,body(.72,FS,False),FS),(0,0,1),"belly")
    a,b=sorted((sg*(BA-.005),sg*.68)); lid("bayIn_"+d,a,b,B0-.01,B1+.01,False,(sg*BA,body(BA,9,False),9),(0,0,-sg),"belly",ns=9)
    a,b=sorted((sg*.685,sg*(BZ+.005))); lid("bayOut_"+d,a,b,B0-.01,B1+.01,False,(sg*BZ,body(BZ,9,False),9),(0,0,sg),"belly",ns=9)
    for n,x0,x1 in (("bayIn_"+d,BA,.68),("bayOut_"+d,.69,BZ)):                      # ribs inside the doors
        for s in np.linspace(B0+.2,B1-.2,8): bx(n,(sg*(x0+x1)/2,body((x0+x1)/2,s,False)+.052,s),((x1-x0)/2-.03,.018,.016),"inner")
    a,b=sorted((sg*MWA,sg*MWB)); lid("mainDoor_"+d,a,b,MW0-.01,MW1+.01,False,(sg*MWA,body(MWA,9.4,False),9.4),(0,0,-1),"belly",ns=7)
    a,b=sorted((sg*.005,sg*NWX)); lid("noseDoor_"+d,a,b,NW0-.01,NW1+.01,False,(sg*NWX,body(NWX,3.2,False),3.2),(0,0,1),"belly",ns=7)
tub("body",-AXX,AXX,AX0,AX1,.42,True,"duct")
for k in range(5): bx("body",(0,.52,AX0+.12+k*.165),(AXX-.02,.012,.05),"steel",rot((1,0,0),35))
# ---------------------------------------------------------------- weapon bays and what hangs in them
def fin4(n,c,r,R,z,kind,deg=45):
    for q in range(4):
        b=math.radians(deg+90*q); u,v=math.cos(b),math.sin(b)
        quad(n,*[P(c[0]+u*k,c[1]+v*k,c[2]+w) for k,w in ((r*.7,z[0]),(R,z[1]),(R,z[2]),(r*.7,z[3]))],kind,(-v,u,0))
def lz(n,c,pr,kind,k=16): lathe(n,[(o,r) for o,r in pr],kind,k,"z",P(*c))
for i,(sg,d) in enumerate(((-1,"l"),(1,"r"))):
    n="body"; a,b=sorted((sg*BA,sg*BZ)); tub(n,a,b,B0,B1,-.30,False,"bay",nx=5)
    for s in np.linspace(B0+.32,B1-.32,8):
        bx(n,(sg*(BA+BZ)/2,-.315,s),((BZ-BA)/2,.022,.022),"bay"); [bx(n,(sg*(x+o),-.60,s),(.018,.28,.022),"bay") for x,o in ((BA,.016),(BZ,-.016))]
    for y,r in ((-.42,.017),(-.50,.012),(-.56,.012)): pipe(n,[(sg*(BZ-.045),y,B0+.05),(sg*(BZ-.045),y,B1-.05)],r)
    pipe(n,[(sg*(BA+.05),-.38,B0+.05),(sg*(BA+.05),-.38,8.9),(sg*(BA+.05),-.46,9.1),(sg*(BA+.05),-.46,B1-.05)],.014,"pipe2")
    bx(n,(sg*.52,-.36,9.05),(.05,.05,.75),"steel",bev=.02); bx(n,(sg*.84,-.42,8.95),(.03,.09,.95),"steel",bev=.01)
    for s in (B0+.25,B1-.35): bx(n,(sg*.42,-.38,s),(.09,.06,.10),"box",bev=.015)
    m=part("st1_%d"%i); c=(sg*.84,-.62,9.00)                                                      # AIM-120
    lz(m,c,[(-1.83,.004),(-1.70,.035),(-1.50,.065),(-1.30,.085),(-1.20,.089)],"seeker"); lz(m,c,[(-1.20,.089),(1.80,.089),(1.82,.07),(1.82,.004)],"white"); fin4(m,c,.089,.225,(-.18,.10,.22,.22),"white"); fin4(m,c,.089,.215,(1.42,1.58,1.76,1.76),"white")
    m=part("st2_%d"%i); c=(sg*.52,-.64,9.05)                                                      # GBU-32
    lz(m,c,[(-1.45,.004),(-1.38,.06),(-1.15,.13),(-.85,.175),(-.55,.183),(.55,.183),(.75,.17)],"bomb",20); lz(m,c,[(.75,.165),(1.05,.15),(1.45,.12),(1.46,.004)],"grey",20); fin4(m,c,.13,.29,(.95,1.12,1.42,1.42),"grey"); fin4(m,c,.17,.235,(-.70,-.45,.45,.55),"grey")
    for z in (-.36,.36): bx(m,(c[0],c[1]+.20,c[2]+z),(.02,.035,.05),"steel")
    # main wheel well
    a,b=sorted((sg*MWA,sg*MWB)); tub("body",a,b,MW0,MW1,-.04,False,"wellw")
    for s in np.linspace(MW0+.18,MW1-.18,6): bx("body",(sg*(MWA+MWB)/2,-.055,s),((MWB-MWA)/2,.018,.018),"wellw"); bx("body",(sg*(MWA+.015),-.42,s),(.014,.36,.018),"wellw")
    pipe("body",[(sg*1.14,-.12,MW0+.04),(sg*1.14,-.12,9.6),(sg*1.22,-.16,9.8),(sg*1.22,-.16,MW1-.04)],.016); pipe("body",[(sg*1.19,-.10,MW0+.04),(sg*1.19,-.10,MW1-.04)],.011,"pipe2"); bx("body",(sg*1.42,-.12,8.75),(.05,.06,.12),"box",bev=.01)
tub("body",-NWX,NWX,NW0,NW1,-.24,False,"wellw",nx=5)
for s in np.linspace(NW0+.15,NW1-.15,6): bx("body",(0,-.255,s),(NWX,.016,.016),"wellw"); [bx("body",(q*(NWX-.014),-.52,s),(.012,.27,.016),"wellw") for q in (-1,1)]
for q in (-1,1): pipe("body",[(q*.19,-.34,NW0+.04),(q*.19,-.34,3.2),(q*.19,-.42,3.35),(q*.19,-.42,NW1-.04)],.013,"pipe" if q<0 else "pipe2")
bx("body",(.10,-.30,3.74),(.07,.05,.10),"box",bev=.01)
# ---------------------------------------------------------------- gun pod on the keel
n=part("gunpod"); gy=lambda s:body(0,s,False)
pr=[(7.02,.04,.05),(7.15,.10,.12),(7.45,.17,.21),(7.9,.215,.28),(8.6,.225,.30),(9.3,.21,.27),(9.9,.15,.18),(10.35,.05,.05)]
grid(n,[[P(math.cos(t)*w,gy(s)+.03-abs(math.sin(t))**.8*(h+.03),s) for t in np.linspace(0,math.pi,15)] for s,w,h in pr],out=(0,-1,0),kind="belly",den=1.2)
part("gun",P(0,gy(7.3)-.10,7.3),(0,0,1)); cy("gun",(0,gy(7.3)-.10,6.98),(0,gy(7.3)-.10,7.20),.052,"duct",14)
for k in range(4): t=math.pi/4+k*math.pi/2; cy("gun",(math.cos(t)*.030,gy(7.3)-.10+math.sin(t)*.030,6.86),(math.cos(t)*.030,gy(7.3)-.10+math.sin(t)*.030,7.05),.016,"steel",8)
# ================================================================ intakes
NX=smooth([(4.3,1.28),(5.5,1.26),(8,1.15)]); NYY=smooth([(4.3,-.24),(5.5,-.30),(8,-.36)]); NWW=smooth([(4.3,.42),(5.5,.47),(8,.40)]); NHH=smooth([(4.3,.54),(5.5,.58),(8,.50)])
def nrib(sg,s,ins=0,n=28):
    r=[];e=2/(7 if s<5.6 else 5)
    for j in range(n):
        a=2*math.pi*(j+.5)/n;c,q=math.cos(a),math.sin(a);u=math.copysign(abs(c)**e,c);v=math.copysign(abs(q)**e,q);fd=max(0,1-(s-4.3)/1.6)
        lean=.16*v*(1 if s<8 else 0)                                   # parallelogram mouth
        r.append(P(sg*(NX(s)+u*(NWW(s)-ins)+lean),NYY(s)+v*(NHH(s)-ins),s+fd*(.26*u-.20*v)))
    return r
for sg,d in ((-1,"l"),(1,"r")):
    n=part("intake_"+d); grid(n,[nrib(sg,s) for s in (4.3,4.36,4.5,4.8,5.3,5.9,6.6,7.4,8)],True,"nac"); grid(n,[nrib(sg,4.3),nrib(sg,4.3,.04)],True,"lip",(0,0,-1))
    grid(n,[nrib(sg,4.3+q,.04+q*.06) for q in (0,.3,.8,1.3)],True,"duct","in",.5); grid(n,[nrib(sg,5.6,.11),nrib(sg,5.6,.40)],True,"fan",(0,0,-1))
    M.blob(n,(sg*.90,-.22,4.45),(.13,.40,.80),"skin",16,10)              # diverterless bump

# ======================================================= flying surfaces
wl=lambda x:5.15+.70*x; wt=lambda x:11.72-.235*x
def strip(name,sg,x0,x1,fa,fb,k,m,y=lambda x:.06-.02*x,LE=wl,TE=wt,tk=(.052,.036)):
    U,L=[],[]
    for x in np.linspace(x0,x1,k):
        ch=TE(x)-LE(x);a,b=fa(x),fb(x);tc=np.interp(x,[1.6,5.35],tk);fs=[a+(b-a)*(1-math.cos(math.pi*i/m))/2 for i in range(m+1)]
        q=lambda f,s1:P(sg*x,y(x)+s1*(M.T(f)*tc*ch*.5+.004),LE(x)+ch*f); U.append([q(f,1) for f in fs]);L.append([q(f,-1) for f in fs])
    grid(name,U,out=(0,1,0),kind="top");grid(name,L,out=(0,-1,0),kind="belly")
    for A0,B0,o in ((U[0],L[0],(-sg,0,0)),(U[-1],L[-1],(sg,0,0)),([r[0] for r in U],[r[0] for r in L],(0,0,-1)),([r[-1] for r in U],[r[-1] for r in L],(0,0,1))):grid(name,[A0,B0],out=o,kind="edge")
def hinge(sg,x0,x1,s0,s1,y=0):
    p,q=np.array(P(sg*x0,y,s0)),np.array(P(sg*x1,y,s1));a=q-p;return tuple(p),tuple(a if a[0]>0 else -a)
zero=lambda x:0.;one=lambda x:1.
for sg,d in ((-1,"l"),(1,"r")):
    ch=lambda x:wt(x)-wl(x); LF=lambda x:.52*(1-.09*(x-1.7))/ch(x); TF=lambda x:1-(1.18-.17*(x-1.7))/ch(x)
    n=part("wing_"+d);strip(n,sg,1.45,1.86,zero,one,2,12);strip(n,sg,1.86,4.95,LF,TF,6,8);strip(n,sg,4.95,5.35,zero,one,3,8)
    p,a=hinge(sg,1.86,4.95,wl(1.86)+LF(1.86)*ch(1.86),wl(4.95)+LF(4.95)*ch(4.95));part("lef_"+d,p,a);strip("lef_"+d,sg,1.87,4.94,zero,lambda x:LF(x)-.002,6,4)
    p,a=hinge(sg,1.86,4.95,wl(1.86)+TF(1.86)*ch(1.86),wl(4.95)+TF(4.95)*ch(4.95));part("flap_"+d,p,a);strip("flap_"+d,sg,1.88,4.94,lambda x:TF(x)+.002,one,6,4)
    part("rollpost_"+d,P(sg*2.35,-.07,8.5),(0,0,1));grid("rollpost_"+d,[[P(sg*x,-.115,s) for x in (2.35,2.6,2.85)] for s in (8.2,8.5,8.8)],kind="belly",out=(0,-1,0))
    grid(n,[[P(sg*x,-.108,s) for x in (2.37,2.6,2.83)] for s in (8.22,8.5,8.78)],kind="duct",out=(0,-1,0))
    # tail boom carrying the stabilator
    bw=smooth([(10.6,.30),(12.4,.34),(14.0,.25),(14.7,.05)]);bh=smooth([(10.6,.30),(12.4,.30),(14.0,.17),(14.7,.03)])
    n=part("boom_"+d);grid(n,[[P(sg*1.28+math.cos(a)*bw(s),.02+math.sin(a)*bh(s),s) for a in np.linspace(0,2*math.pi,17)[:-1]] for s in (10.6,11.2,11.8,12.4,13,13.5,14,14.4,14.7)],True,"skin")
    SL=lambda x:12.15+.70*(x-1.5);ST=lambda x:15.35-.24*(x-1.5)
    part("stab_"+d,P(sg*1.5,.0,13.9));strip("stab_"+d,sg,1.52,3.32,zero,one,5,10,lambda x:0.,SL,ST,(.05,.045))
    c=math.radians(24);up=np.array((sg*math.sin(c),math.cos(c),0));nv=np.array((sg*math.cos(c),-math.sin(c),0));b0=np.array(P(sg*1.36,.20,0))
    fin=lambda f0,f1:[(tuple(b0+up*h+np.array((0,0,9.75+.92*h+(f0*(3.05-.70*h))))),(f1-f0)*(3.05-.70*h),tuple(nv)) for h in np.linspace(0,2.58,6)]
    hp=lambda h:b0+up*h+np.array((0,0,9.75+.92*h+.70*(3.05-.70*h)))
    def finpart(name,f0,f1,n):
        U,L=[],[]
        for h in np.linspace(0 if f0==0 else .03,2.58 if f0==0 else 2.55,6):
            cr=3.05-.70*h;le=9.75+.92*h;fs=[f0+(f1-f0)*(1-math.cos(math.pi*i/n))/2 for i in range(n+1)];o=b0+up*h
            U.append([tuple(o+np.array((0,0,le+cr*f))+nv*(M.T(f)*.055*cr*.5+.004)) for f in fs]);L.append([tuple(o+np.array((0,0,le+cr*f))-nv*(M.T(f)*.055*cr*.5+.004)) for f in fs])
        grid(name,U,out=tuple(nv),kind="fin");grid(name,L,out=tuple(-nv),kind="fin")
        for A0,B0,o in ((U[0],L[0],-up),(U[-1],L[-1],up),([r[0] for r in U],[r[0] for r in L],(0,0,-1)),([r[-1] for r in U],[r[-1] for r in L],(0,0,1))):grid(name,[A0,B0],out=tuple(o),kind="edge")
    part("tail_"+d);finpart("tail_"+d,0,.70,8)
    part("rudder_"+d,tuple(hp(.2)),tuple(hp(2.3)-hp(.2)));finpart("rudder_"+d,.705,1,4)

    # actuator humps, static wicks, lights
for sg,d in ((-1,"l"),(1,"r")):
    n="wing_"+d
    for x in (2.55,3.85): M.blob(n,(sg*x,-.075,10.2-.12*x),(.055,.075,.62),"belly",12,9)
    M.blob("wing_"+d,(sg*5.33,-.045,9.05),(.035,.028,.13),"navr" if sg<0 else "navg",10,7)
    for x in (4.3,4.7,5.1): cy(n,(sg*x,-.02,wt(x)-.03),(sg*x,-.02,wt(x)+.12),.005,"dark",5)
    M.blob("tail_"+d,(sg*(1.36+2.55*math.sin(math.radians(24))),.20+2.55*math.cos(math.radians(24)),13.05),(.02,.025,.08),"lamp",8,6)
# ======================================================= three-bearing nozzle
AY=-.02; NN=60
def ring(s,r,n=NN,ser=0,cusp=0.):                  # fifteen petals: cusp presses in the seams, ser draws the teeth
    o=[]
    for j in range(n):
        u=(j%4)/4; w=abs(u-.5)*2; o.append(P(math.cos(2*math.pi*j/n)*(r-cusp*w**3),AY+math.sin(2*math.pi*j/n)*(r-cusp*w**3),s-ser*w))
    return o
part("nozzle1",P(0,AY,13.55));grid("nozzle1",[ring(13.3,.66,32),ring(13.42,.69,32),ring(13.46,.69,32),ring(13.5,.678,32),ring(13.90,.672,32),ring(13.94,.685,32),ring(13.98,.675,32)],True,"joint");grid("nozzle1",[ring(13.35,.60,32),ring(14.0,.60,32)],True,"hot","in")
part("nozzle2",P(0,AY,13.95));grid("nozzle2",[ring(13.80,.60,32),ring(13.90,.655,32),ring(14.05,.668,32),ring(14.09,.655,32),ring(14.34,.645,32),ring(14.38,.660,32),ring(14.42,.645,32)],True,"joint");grid("nozzle2",[ring(13.85,.58,32),ring(14.42,.58,32)],True,"hot","in")
n=part("nozzle3",P(0,AY,14.4));grid(n,[ring(14.25,.58),ring(14.34,.640),ring(14.44,.655),ring(14.50,.640)],True,"joint")
grid(n,[ring(14.50,.635,cusp=.01),ring(14.62,.628,cusp=.02),ring(14.85,.598,cusp=.022),ring(15.08,.553,cusp=.022),ring(15.34,.492,ser=.17,cusp=.012)],True,"nozzle",den=1.8)
grid(n,[ring(15.34,.492,ser=.17,cusp=.012),ring(15.30,.472,ser=.15),ring(15.0,.445),ring(14.72,.42),ring(14.45,.55),ring(14.3,.55)],True,"petal","in",1.4)
grid(n,[ring(14.32,.55),ring(14.32,.02)],True,"burner",(0,0,1)); lathe(n,[(14.32,.17),(14.50,.15),(14.66,.07),(14.70,.002)],"steel",20,"z",P(0,AY,0))
for k in range(12): t=2*math.pi*k/12; cy(n,(math.cos(t)*.15,AY+math.sin(t)*.15,14.40),(math.cos(t)*.52,AY+math.sin(t)*.52,14.44),.016,"steel",5,cap=False)
lathe(n,[(14.42,.33),(14.42,.36),(14.47,.36),(14.47,.33)],"steel",24,"z",P(0,AY,0))
for k in range(15):                                               # struts over the petal roots
    t=2*math.pi*(k+.5)/15; bx(n,(math.cos(t)*.640,AY+math.sin(t)*.640,14.56),(.011,.030,.075),"steel",rot((0,0,1),math.degrees(t)-90))
def ball(n,s0,R,a0,a1):                              # spherical collar: no gaps when the joint bends
    grid(n,[[P(math.cos(2*math.pi*j/32)*R*math.cos(q),AY+math.sin(2*math.pi*j/32)*R*math.cos(q),s0+R*math.sin(q)) for j in range(32)] for q in np.linspace(a0,a1,7)],True,"joint")
ball("body",13.55,.672,-.7,.75);ball("nozzle1",13.95,.655,-.7,.75);ball("nozzle2",14.4,.625,-.7,.75)
part("flame",P(0,AY,14.4));grid("flame",[ring(s,r,16) for s,r in ((14.6,.38),(15.4,.42),(16.5,.35),(17.8,.2),(19,.02))],True,"flame")

# ================================================================ cockpit
CW=smooth([(2.05,.08),(2.4,.34),(2.9,.48),(3.5,.54),(4.2,.50),(4.75,.36)]);CT=smooth([(2.05,.33),(2.4,.60),(2.9,.90),(3.4,1.08),(3.8,1.14),(4.3,1.08),(4.75,.95)])
def crib(s,o=0,n=22,a=0.,b=1.):
    w=CW(s)+o;h=body(w,s,True)-.06;return [P(-math.cos(math.pi*(a+(b-a)*j/n))*w,h+math.sin(math.pi*(a+(b-a)*j/n))**.86*(CT(s)+o-h),s) for j in range(n+1)]
CS=(2.05,2.12,2.24,2.4,2.6,2.85,3.1,3.35,3.6,3.85,4.1,4.35,4.55,4.75)
part("canopy",P(0,.36,2.1),(1,0,0));grid("canopy",[crib(s) for s in CS],kind="glass",out=(0,1,0),den=1.5)
for s0,w in ((2.86,.085),(4.66,.10)):
    for o,q in ((.012,1),(-.014,-1)): grid("canopy",[crib(s,o) for s in (s0,s0+w/2,s0+w)],kind="frame",out=(0,q,0))
for a,b in ((0.,.055),(.945,1.)):                                 # sill
    for o,q in ((.010,1),(-.012,-1)): grid("canopy",[crib(s,o,3,a,b) for s in CS[1:]],kind="frame",out=(q if a else -q,.3*q,0))
for t in (.30,.70): grid("canopy",[crib(s,.004,1,t-.006,t+.006) for s in np.linspace(3.02,4.6,9)],kind="cord",out=(0,1,0))          # detonating cord
for s in (3.35,4.05): grid("canopy",[crib(q,.004,10,.30,.70) for q in (s,s+.022)],kind="cord",out=(0,1,0))
tub("body",-TX,TX,T0,T1,-.10,True,"tub")
for q in (-1,1):
    bx("body",(q*.285,.22,3.62),(.072,.05,.52),"console",bev=.012)
    for k in range(5): bx("body",(q*.285,.274,3.28+k*.13),(.045,.004,.035),"screen" if k%2 else "knob")
    cy("body",(q*.27,.27,3.26),(q*.255,.40,3.24),.020,"dark",8); bx("body",(q*.253,.42,3.235),(.022,.035,.022),"dark",bev=.01)
bx("body",(0,.44,2.86),(.35,.14,.07),"dark",rot((1,0,0),-14),.02); q_=rot((1,0,0),-14); quad("body",*[tuple(V3(P(0,.47,2.952))+q_@V3((x,y,0))) for x,y in ((-.31,.10),(.31,.10),(.31,-.10),(-.31,-.10))],"screen",(0,.2,1),5.); bx("body",(0,.602,2.80),(.36,.016,.15),"dark",rot((1,0,0),6),.01)
part("seat");M.slab("seat",(0,.36,4.17),(.20,.46,.06),"seat");M.slab("seat",(0,.96,4.13),(.13,.09,.07),"seat");M.slab("seat",(0,.10,3.92),(.20,.06,.22),"cush")
for q in (-1,1): cy("seat",(q*.17,-.08,4.26),(q*.17,1.00,4.26),.022,"steel",8); bx("seat",(q*.215,.36,4.16),(.012,.38,.09),"dark")
for q in (-.05,.05): bx("seat",(q,1.055,4.13),(.034,.014,.05),"warn")
lathe("seat",[(-.022,.030),(.022,.030)],"warn",12,"x",P(0,.17,3.70))
n=part("pilot");M.blob(n,(0,.52,3.93),(.21,.27,.145),"suit",16,10);M.blob(n,(0,.88,3.88),(.128,.145,.155),"helmet",18,12);M.blob(n,(0,.885,3.825),(.112,.075,.118),"visor",16,10);M.blob(n,(0,.80,3.765),(.050,.055,.055),"dark",12,8)
pipe(n,[(0,.77,3.74),(.05,.66,3.76),(.10,.52,3.80),(.16,.42,3.90)],.018,"dark")
for q in (-1,1):
    cy(n,(q*.185,.66,3.92),(q*.255,.45,3.78),.055,"suit",10,.045); cy(n,(q*.255,.45,3.78),(q*.255,.42,3.34),.044,"suit",10,.036); M.blob(n,(q*.254,.425,3.28),(.036,.042,.055),"glove",8,6)
    cy(n,(q*.09,.20,3.86),(q*.12,.26,3.42),.075,"suit",10,.06); cy(n,(q*.12,.26,3.42),(q*.12,-.04,3.14),.058,"suit",10,.05); bx(n,(q*.075,.56,3.795),(.018,.17,.012),"strap",rot((1,0,0),8))
# electro-optical sight: seven panes in a frame
n=part("eots"); e=lambda x,s:body(x,s,False)
TP=[(0,1.62),(.17,1.82),(.19,2.12),(0,2.40),(-.19,2.12),(-.17,1.82)]; BT=[(0,1.76),(.095,1.86),(.10,2.08),(0,2.20),(-.10,2.08),(-.095,1.86)]
for k in range(6):
    (x0,s0),(x1,s1),(u0,v0),(u1,v1)=TP[k],TP[(k+1)%6],BT[k],BT[(k+1)%6]; mx,ms=(x0+x1)/2,(s0+s1)/2-2.0
    quad(n,P(x0,e(x0,s0)+.005,s0),P(x1,e(x1,s1)+.005,s1),P(u1,e(0,2)-.15,v1),P(u0,e(0,2)-.15,v0),"irst",(mx*3,-.5,ms))
    cy(n,(x0,e(x0,s0),s0),(u0,e(0,2)-.15,v0),.010,"frame",6); cy(n,(u0,e(0,2)-.15,v0),(u1,e(0,2)-.15,v1),.010,"frame",6); cy(n,(x0,e(x0,s0),s0),(x1,e(x1,s1),s1),.013,"frame",6)
quad(n,P(0,e(0,2)-.15,1.76),P(.0975,e(0,2)-.15,1.97),P(0,e(0,2)-.15,2.20),P(-.0975,e(0,2)-.15,1.97),"irst",(0,-1,0)); quad(n,*[P(x,e(0,2)-.149,s) for x,s in BT[1:3]],*[P(x,e(0,2)-.149,s) for x,s in BT[4:6]],"irst",(0,-1,0))
# aerials, probes, sensor windows
def blade(n,x,s,h,c,up,kind="skin"):
    y=body(x,s,up); q=1 if up else -1; M.surface(n,[(P(x,y-q*.03,s),c,(1,0,0)),(P(x,y+q*h,s+c*.45),c*.5,(1,0,0))],0,1,6,kind,kind,.10)
part("body"); blade("body",0,9.15,.20,.30,True); blade("body",.34,10.2,.10,.2,True); blade("body",0,4.75,.16,.24,False); blade("body",-.4,11.6,.13,.22,False)
for q in (-1,1):
    cy("body",(q*.50,body(.50,1.55,True)-.05,1.62),(q*.60,body(.50,1.55,True)-.03,1.30),.014,"steel",8,.006)
    for s,x,up in ((1.75,.40,True),(4.62,.62,True),(5.1,1.1,False)):
        y=body(x,s,up); r=.075; o=1 if up else -1; nn=V3((-(body(x+.02,s,up)-body(x-.02,s,up))/.04*1.,1,-(body(x,s+.02,up)-body(x,s-.02,up))/.04))*o; nn/=np.linalg.norm(nn); nn=nn*np.array((q,1,1)); c=V3(P(q*x,y,s))
        cyl("body",tuple(c-nn*.02),tuple(c+nn*.012),r+.014,"frame",6); cyl("body",tuple(c),tuple(c+nn*.016),r,"irst",6)
# ================================================================ landing gear
n=g=part("gear_nose",P(0,-.60,3.67)); NWY=-WL+.31
cy(g,(-.20,-.60,3.67),(.20,-.60,3.67),.040,"metal"); cy(g,(0,-.52,3.67),(0,-1.12,3.69),.072,"gearw",16); cy(g,(0,-1.02,3.688),(0,-1.09,3.690),.088,"metal",16); cy(g,(0,-1.10,3.69),(0,-1.24,3.695),.046,"chrome",14)
bx(g,(0,-1.25,3.70),(.125,.035,.055),"gearw",bev=.01)
for q in (-1,1): bx(g,(q*.110,-1.37,3.68),(.016,.15,.042),"gearw",bev=.004); cy(g,(q*.08,NWY,3.67),(q*.145,NWY,3.67),.032,"metal",10); cy(g,(q*.05,-1.0,3.66),(q*.14,-.66,3.12),.022,"gearw",8); bx(g,(q*.105,-.86,3.60),(.036,.036,.035),"dark"); lathe(g,[(3.563,.034),(3.560,.002)],"lamp",14,"z",P(q*.105,-.86,0),(0,0,-1))
for a,b in (((.0,-1.06,3.76),(0,-1.18,3.86)),((0,-1.18,3.86),(0,-1.27,3.75))): cy(g,a,b,.020,"metal",8)
pipe(g,[(.075,-.62,3.70),(.080,-1.02,3.74),(.10,-1.20,3.76),(.12,-1.40,3.72)],.009,"dark"); lathe(g,[(3.56,.050),(3.555,.002)],"lamp",16,"z",P(0,-.74,0),(0,0,-1)); lathe(g,[(3.555,.056),(3.62,.050)],"metal",16,"z",P(0,-.74,0))
def tyre(p,x,s,R,w,sg):
    y=-WL+R; f=lambda pr,kind,out="radial":lathe(p,[(o*w,r*R) for o,r in pr],kind,26,"x",P(x,y,s),out)
    f([(-.92,.58),(-1,.72),(-.94,.88),(-.70,.97),(-.42,1.0),(-.40,.975),(-.34,.975),(-.32,1.0),(-.05,1.0),(-.03,.975),(.03,.975),(.05,1.0),(.32,1.0),(.34,.975),(.40,.975),(.42,1.0),(.70,.97),(.94,.88),(1,.72),(.92,.58)],"tyre")
    for q in (-1,1):
        f([(q*.92,.58),(q*.96,.55),(q*.90,.52),(q*.62,.46),(q*.56,.24),(q*.86,.20),(q*.92,.12),(q*.93,.002)],"hub",(q,0,0))
        for k in range(8): t=2*math.pi*k/8; lathe(p,[(0,R*.062),(0,.002)],"dark",8,"x",P(x+q*w*.605,y+math.sin(t)*R*.36,s+math.cos(t)*R*.36),(q,0,0))
w=part("wheel_nose",P(0,NWY,3.67)); tyre(w,0,3.67,.31,.088,1)
for sg,d in ((-1,"l"),(1,"r")):
    a=V3((sg*1.36,-.36,10.05)); wh=V3((sg*1.86,-WL+.42,10.05)); v=wh-a; t=V3((sg*1.27,-.42,9.05))-a; ax=np.cross(v,t)      # folds forward and inwards, into the well
    g=part("gear_"+d,P(*a),tuple(ax)); k=V3((sg*1.66,-1.02,10.05)); u=(k-a)/np.linalg.norm(k-a)
    cy(g,(sg*1.36,-.36,9.86),(sg*1.36,-.36,10.24),.055,"metal"); cy(g,tuple(a),tuple(k),.086,"gearw",18); cy(g,tuple(k-u*.10),tuple(k-u*.02),.102,"metal",18); m=k+u*.24; cy(g,tuple(k),tuple(m),.058,"chrome",16)
    cy(g,tuple(m-u*.03),tuple(m+u*.10),.075,"gearw",14); ej=V3((sg*1.70,-1.38,10.05)); cy(g,tuple(m),tuple(ej),.062,"gearw",12); cy(g,tuple(ej),tuple(wh),.050,"metal",14); lathe(g,[(-.05,.06),(-.05,.17),(.05,.17),(.05,.06)],"steel",24,"x",P(sg*1.715,-1.38,10.05))
    cy(g,tuple(a+u*.55),(sg*1.30,-.34,9.30),.032,"gearw",10); cy(g,(sg*1.43,-.64,9.68),(sg*1.36,-.40,9.55),.024,"chrome",8)
    e0,e1=k-u*.06+V3((0,0,.10)),m+u*.05+V3((0,0,.08)); mid=(e0+e1)/2+V3((sg*.02,0,.15)); cy(g,tuple(e0),tuple(mid),.020,"metal",8); cy(g,tuple(mid),tuple(e1),.020,"metal",8)
    pipe(g,[tuple(a+u*.1+V3((sg*.05,.04,-.09))),tuple(k+V3((0,0,-.12))),tuple(m+V3((0,0,-.10))),(sg*1.70,-1.34,9.94)],.010,"dark")
    nd=np.cross(u,(0,0,1)); nd/=np.linalg.norm(nd); nd=nd*np.sign(nd[0])*sg; c=(a+k)/2+nd*.13; e=lambda q,z:P(*(c+u*q+V3((0,0,z))))                         # plate that travels with the leg
    for o,s2 in ((0,1),(.02,-1)): quad(g,*[tuple(V3(e(q,z))-nd*o) for q,z in ((-.34,-.26),(-.34,.26),(.30,.20),(.30,-.20))],"belly" if s2>0 else "inner",tuple(nd*s2))
    w=part("wheel_"+d,P(*wh)); tyre(w,sg*1.86,10.05,.42,.13,sg)

# ================================================================ paint
BASE,LOW,RAM=np.array((106,112,120.)),np.array((142,148,156.)),np.array((140,146,154.)); DARK=np.array((84,90,98.))
flat={"metal":(196,199,202),"gearw":(226,228,226),"chrome":(236,238,240),"steel":(118,120,124),"lip":(92,97,104),"duct":(30,32,36),"well":(58,62,66),"wellw":(206,210,206),"bay":(198,204,200),"edge":(84,89,96),"inner":(204,208,204),"pipe":(150,152,150),"pipe2":(196,150,60),"box":(70,76,72),
 "seat":(44,47,48),"cush":(70,78,60),"suit":(86,92,74),"glove":(58,60,54),"strap":(40,42,38),"helmet":(74,78,82),"visor":(20,24,34),"screen":(48,150,118),"knob":(150,152,150),"console":(40,43,46),"tub":(52,56,60),"dark":(34,36,40),"warn":(226,190,40),"irst":(38,66,84),"tyre":(38,38,40),"hub":(214,216,216),"hub2":(170,172,174),
 "blade":(150,154,158),"lamp":(252,248,224),"frame":(62,66,72),"cord":(214,214,204),"burner":(130,70,42),"fan":(28,30,33),"navr":(214,40,36),"navg":(40,190,96),"white":(214,217,218),"seeker":(196,190,174),"bomb":(98,106,88),"grey":(128,134,138)}
font=next((ImageFont.truetype(f,96) for f in ("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf","/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf") if os.path.exists(f)),ImageFont.load_default())
def word(t):
    b=font.getbbox(t);im=Image.new("L",(b[2]-b[0]+4,b[3]-b[1]+4),0);ImageDraw.Draw(im).text((2-b[0],2-b[1]),t,255,font=font);return np.array(im)
W35,WM,WR,WS,WB,WD=word("35"),word("MONOLITH"),word("M-35"),word("NO STEP"),word("BM"),word("DANGER")
def emblem():                                                     # monolith slab in a ring with wings
    im=Image.new("L",(400,200),0);d=ImageDraw.Draw(im);d.ellipse((110,10,290,190),outline=255,width=16);d.polygon([(178,150),(172,62),(200,40),(228,62),(222,150)],fill=255)
    for q in (-1,1): d.polygon([(200+q*98,70),(200+q*196,70),(200+q*172,100),(200+q*98,100)],fill=255);d.polygon([(200+q*98,108),(200+q*166,108),(200+q*146,132),(200+q*96,132)],fill=255)
    return np.array(im)
EMB=emblem()
def stamp(c,uu,vv,ok,im,col):
    h,w=im.shape;m=ok&(uu>0)&(uu<1)&(vv>0)&(vv<1);t=im[np.clip((vv*h).astype(int),0,h-1),np.clip((uu*w).astype(int),0,w-1)]>120
    return np.where((m&t)[...,None],np.array(col,float),c)
rng=np.random.default_rng(35)
NOI=[rng.normal(0,1,(256,256)) for _ in range(3)]
def vnoise(a,b,k=0):                                              # smooth value noise
    n=NOI[k]; i,j=np.floor(a).astype(int),np.floor(b).astype(int); u,v=a-i,b-j; u=u*u*(3-2*u);v=v*v*(3-2*v); g=lambda p,q:n[(i+p)%256,(j+q)%256]
    return (g(0,0)*(1-u)+g(1,0)*u)*(1-v)+(g(0,1)*(1-u)+g(1,1)*u)*v
def cell(a,b): h=np.sin(np.floor(a)*127.1+np.floor(b)*311.7)*43758.5453; return h-np.floor(h)
def saw(v,p,a):return a*np.abs(((v/p)%1)*2-1)
def mix(c,m,col,a=1.): m=np.asarray(m,float)[...,None]*a; return c*(1-m)+np.array(col,float)*m
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    pt=g["part"]; L=max(px*.85,.0045)
    if k in("top","belly","skin","nac","fin"):
        lat=np.where(k=="fin",Y,X); wing=pt.split("_")[0] in("wing","lef","flap","stab")
        dn=(np.full(X.shape,1. if k=="belly" else 0.) if k in("top","belly","fin") else np.clip((.05-Ny)*6,0,1))[...,None];c=BASE*(1-dn)+LOW*dn
        # splinter: big sharp-edged fields of a darker grey
        f=np.sin(1.05*Z+1.7*lat+.6)+np.sin(.62*Z-2.3*lat+2.1)+.8*np.sin(1.9*Z+.5*lat*np.sign(X+1e-9)+4); c=mix(c,(f>.75)&(k!="belly"),DARK,.62)
        # absorber panels, each a shade of its own
        c=c*(1+.050*(cell(Z/.92+.3,(lat+20)/.61)-.5)+.030*(cell(Z/.31,(lat+20)/.27)-.5))[...,None]
        # lighter tape along panel borders with saw teeth
        t=np.zeros(X.shape,bool)
        if pt=="body" or k=="nac":
            for q in (1.55,4.98,8.32,11.25): t|=np.abs(Z-q-saw(X,.36,.13))<.040
            if k=="top": t|=(np.abs(ax-1.16-saw(Z,.42,.09))<.030)&(Z>5.6)&(Z<12.4)
            if k=="belly": t|=((np.abs(ax-1.04)<.026)|(np.abs(ax-.25)<.026))&(Z>7.05)&(Z<11.05)|(np.abs(Z-7.05)<.03)&(ax<1.05)|(np.abs(Z-11.03)<.03)&(ax<1.05)
            if k=="top": t|=(np.maximum(np.abs(X)-.72,np.abs(Z-6.25)-.72)<.05)&(np.maximum(np.abs(X)-.72,np.abs(Z-6.25)-.72)>0)
        if pt in("fanDoor","bayIn_l","bayIn_r","bayOut_l","bayOut_r","fanExit_l","fanExit_r"): t|=(np.minimum(U,1-U)*g["w"]<.035)|(np.minimum(V,1-V)*g["h"]<.035+saw(X,.14,.05))
        if pt.startswith("wing") or pt.startswith("lef"): t|=(ax>5.14)|((Z-(5.15+.70*ax))<.10)|(np.abs(Z-7.75-.15*ax-saw(ax,.40,.11))<.034)
        if pt.startswith("stab"): t|=(ax>3.20)|((Z-(12.15+.70*(ax-1.5)))<.09)|((15.35-.24*(ax-1.5)-Z)<.07)
        hh=np.maximum(0,(Y-.2)/.9135)
        if k=="fin": t|=(Z-(9.75+.92*hh)<.10)|(np.abs(Y-1.06-saw(Z,.36,.10))<.030)
        c=np.where(t[...,None],RAM*(1-.06*dn),c)
        # panel lines, fasteners
        ln=np.zeros(X.shape,bool)
        if k!="fin":
            zz=(.92,2.05,3.4,5.35,7.08,8.9,10.3,11.0,11.75,12.6) if not wing else ()
            for q in zz: ln|=np.abs(Z-q)<L
            if wing:
                for q in (2.2,3.35,4.55): ln|=np.abs(ax-q)<L
                for q in (.30,.62): ln|=np.abs(Z-(5.15+.70*ax)-q*(6.57-.935*ax))<L if not pt.startswith("stab") else False
            else:
                for q in (.76,1.30): ln|=(np.abs(ax-q)<L)&(Z>4.9)
                ln|=(np.abs(ax-.18)<L)&(Z<2.0)|(np.abs(Y-.02)<L)&(Z<4.6)
        else:
            for q in (.72,1.42,1.95): ln|=np.abs(Y-q)<L
            for q in (.32,.56): ln|=np.abs(Z-(9.75+.92*hh)-q*(3.05-.70*hh))<L
        near=np.zeros(X.shape,bool); riv=((Z/.075)%1<.20)
        if wing:
            for q in (2.2,3.35,4.55): near|=(np.abs(np.abs(ax-q)-.035)<L*.9)&riv
        elif k!="fin":
            for q in (.76,1.30): near|=(np.abs(np.abs(ax-q)-.035)<L*.9)&riv&(Z>5)
        c=c*np.where(ln,.76,1.)[...,None]*np.where(near,.80,1.)[...,None]
        # use: soft blotches, streaks along the flow, soot at the tail, wet lines behind hinges
        st=vnoise(lat*9+40,Z*.8+9); bl=vnoise(lat*1.6+11,Z*1.3+31,1); c=c*(1+.022*st+.030*bl)[...,None]
        if pt=="body": c=c*(1-.30*np.clip((Z-12.2)/1.4,0,1)*np.clip(1.25-ax,0,1))[...,None]
        if k=="belly": c=c*(1-.10*np.clip(vnoise(X*14,Z*.5,2),0,2)*(Z>5))[...,None]
        c=c+rng.normal(0,.9,X.shape)[...,None]
        dk=(56,60,66); lt=(168,173,180); yl=(222,184,60); rd=(186,52,44); fl=lambda u:np.where(X<0,u,1-u)
        if k=="nac":
            c=stamp(c,fl((Z-5.42)/.74),1-(Y+.62)/.50,ax>1.3,W35,dk)
            q=Z-(4.62+.20*(Y+.25)/.5); c=mix(c,(np.abs(q)<.025)&(ax>1.3)&(np.abs(Y+.25)<.5),rd,.85); c=stamp(c,fl((Z-4.74)/.44),1-(Y+.30)/.075,ax>1.3,WD,rd)
        if k=="fin":
            b=(Y>2.24)&(Y<2.44); c=mix(c,b,(212,118,38),.95); c=mix(c,(Y>=2.44),dk,.9); c=mix(c,(Y>2.19)&(Y<=2.24),(32,35,40),.9)
            u=(Z-(11.62 if pt.startswith("tail") else 11.62)); u=u if g["out"][0]<0 else 1.02-u
            c=stamp(c,u/1.02,1-(Y-1.47)/.42,ax>0,WB,dk); c=stamp(c,(u-.1)/.82,1-(Y-1.17)/.17,ax>0,WR,dk); c=mix(c,(np.abs(Y-.52)<.035)&(Z>11.0)&(Z<11.75)&pt.startswith("tail"),(196,206,150),.95)
        if pt=="body" and k=="top":
            c=stamp(c,(X+.62)/1.24,(Z-9.72)/.19,Z>8,WM,lt)
            for q in (-1,1): c=mix(c,(np.abs(X-q*.95)<.028)&(Z>8.55)&(Z<12.2),dk,.75); c=stamp(c,(X-q*1.33+.17)/.34,(Z-7.35)/.055,(Z>7),WS,dk)
            c=mix(c,(ax<CWA(Z)+.10)&(Z>2.02)&(Z<4.95),dk,.85)                       # anti-glare round the glass
            tri=(np.abs(ax-.80)<.07*np.clip((Z-3.42)/.14,0,1))&(Z>3.42)&(Z<3.56); c=mix(c,tri,rd); c=mix(c,(np.abs(ax-.86)<.02)&(Z>3.70)&(Z<4.02),yl); c=mix(c,(np.abs(Z-1.98)<.05)&(ax>.35)&(ax<.62),(196,206,150),.9)
        if pt=="body" and k=="belly":
            c=mix(c,(np.abs(Z-4.35)<.045)&(ax>.35)&(ax<.75),(196,206,150),.9)
            for q in (NW0-.06,NW1+.06): c=mix(c,(np.abs(Z-q)<.012)&(ax<.30),rd,.8)
        if pt=="fanDoor":
            d=np.hypot(X,Z-6.25); c=mix(c,(np.abs(d-.42)<.014),lt,.8); c=stamp(c,(X+.26)/.52,(Z-6.17)/.16,ax<9,EMB,yl)
            c=stamp(c,(X+.30)/.60,(Z-6.80)/.075,ax<9,WS,dk)
        if pt.startswith("wing") and k=="top":
            c=stamp(c,(X-3.02)/1.05,(Z-8.70)/.66,X>0,W35,dk); c=stamp(c,(X+4.35)/1.5,(Z-8.62)/.75,X<0,EMB,dk)
            c=stamp(c,(np.abs(X)-2.0)/.55 if g["out"][0]>=0 and False else (X-np.sign(X)*2.35+.27)/.54,(Z-9.72)/.085,ax>1.9,WS,dk); c=mix(c,(np.abs(ax-1.98)<.03)&(Z>7.2)&(Z<9.4),dk,.7); c=mix(c,(ax>4.96)&(ax<5.04)&(Z>8.98)&(Z<9.5),(196,206,150),.9)
        if pt.startswith("wing") and k=="belly": c=stamp(c,(X+4.4)/1.5,1-(Z-8.62)/.75,X<0,EMB,dk); c=stamp(c,1-(X-3.0)/1.1,(Z-8.7)/.66,X>0,WM,dk)
        e=(np.minimum(U,1-U)*g["w"]<.010)|(np.minimum(V,1-V)*g["h"]<.010)
        if any(pt.startswith(q) for q in("wing","lef","flap","stab","rud","tail","fanD","fanE","aux","noseD","mainD","rollp","bay")):c=c*np.where(e,.55,1.)[...,None]
        return c
    if k=="glass":
        t=np.clip((Y-.35)/.7,0,1)[...,None]; s=np.exp(-((ax-.22-.1*(Z-3.4))/.05)**2)[...,None]*np.clip((Y-.6)*4,0,1)[...,None]
        return np.array((66,54,30.))*(1-t)+np.array((146,122,70.))*t+s*40
    if k in("nozzle","hot","joint","petal"):
        a=(np.arctan2(Y+.02,X)/(2*math.pi)*15)%1; h=np.abs(a-.0); h=np.minimum(h,1-h); t=np.clip((Z-14.45)/.9,0,1)[...,None]
        if k=="joint": c=np.array((128,122,114.))*np.where(np.abs((U*24)%1-.5)>.47,.72,1.)[...,None]; c=c*(1+.05*vnoise(U*60,V*6))[...,None]
        elif k=="hot": c=np.ones(X.shape+(3,))*46.
        else:
            c=np.array((158,140,114.))*(1-t)+np.array((112,98,86.))*t; c=np.where((h<.16)[...,None],c*.84,c); c=c*np.where(np.abs(h-.16)<.012,.70,1.)[...,None]
            c=mix(c,(np.abs(Z-14.92)<.012)|(np.abs(Z-14.70)<.010),(70,62,56),.8); c=c*(1+.06*vnoise(U*90,V*7,1))[...,None]
            if k=="petal": c=np.array((186,170,146.))*(1-.75*np.clip((15.15-Z)/.75,0,1))[...,None]*np.where(h<.10,.70,1.)[...,None]
        return c
    if k=="flame":
        t=np.clip((Z-14.6)/4.2,0,1)[...,None];return np.array((190,205,255.))*(1-t)+np.array((255,120,40.))*t
    c=np.ones(X.shape+(3,))*np.array(flat[k],float)
    if k=="duct" and pt.startswith("intake"):c=np.array((150,155,162.))*np.clip(1.0-(Z-4.4)/1.1,.10,1)[...,None]
    if k in("wellw","bay"): c=c*(1+.05*vnoise(X*7+Z*9,Y*9))[...,None]*np.where((np.abs((Z/.35)%1-.5)>.47),.78,1.)[...,None]*np.clip(.72+.5*(-Y-.05),.6,1.05)[...,None]
    if k=="inner": c=c*np.where((np.abs((U*5)%1-.5)>.46)|(np.abs((V*4)%1-.5)>.46),.80,1.)[...,None]
    if k=="lip": c=c*(1+.04*vnoise(U*40,V*2))[...,None]
    if k=="screen":                                              # wide touch panel: radar picture, horizon, weapons page
        u=(U*3)%1; q=np.floor(U*3); a,b=(u-.5)*1.05,V-.5; c=np.ones(X.shape+(3,))*np.array((10,22,26.)); d=np.hypot(a,V-1.02)
        c=mix(c,(q==0)&((np.abs((d*4)%1-.5)>.44)|(np.abs(np.abs(a)-(1.02-V)*.6)<.02)),(40,200,120)); c=mix(c,(q==0)&(np.hypot(a-.12,b+.1)<.045)|(q==0)&(np.hypot(a+.17,b+.22)<.045),(250,90,60))
        c=mix(c,(q==1)&(b+.25*a<0),(40,110,190)); c=mix(c,(q==1)&(b+.25*a>=0),(140,92,48)); c=mix(c,(q==1)&(np.abs(b+.25*a)<.025),(240,240,230)); c=mix(c,(q==2)&(np.abs((V*6)%1-.5)<.16)&(a>-.36)&(a<-.36+.7*cell(np.floor(V*6),np.floor(V*6)*3+1)),(70,220,150)); c=mix(c,np.abs(u-.5)>.485,(60,66,70))
    if k=="irst": c=c*(.75+.7*np.clip(V,0,1))[...,None]
    if k=="white" and pt.startswith("st1"): c=mix(c,np.abs(Z-8.45)<.03,(214,180,60)); c=mix(c,np.abs(Z-9.55)<.03,(120,84,50))
    if k=="bomb": c=mix(c,(np.abs(Z-8.20)<.03)|(np.abs(Z-8.12)<.015),(214,180,60))
    if k=="visor": c=c+np.array((50,70,110.))*np.clip(vnoise(U*5,V*4)*.3+.2,0,1)[...,None]
    if k=="gearw": c=c*(1+.03*vnoise(X*20,Y*20+Z*20))[...,None]
    return c
CWA=np.vectorize(lambda z:CW(z) if 2.02<z<4.95 else 0.)
if __name__=="__main__":
    import shrink; shrink.DITHER=Image.Dither.NONE          # the paint has grain of its own; dots would show on the small flat colours
    M.finish("f35b",painter,132)
