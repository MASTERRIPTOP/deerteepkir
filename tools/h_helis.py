# -*- coding: utf-8 -*-
"""Seven helicopters of the second hundred, in metres. python3 h_helis.py <id> builds the mesh, python3 h_helis.py java writes physics/HeliMore.java with names and item files.
Stations s run from the nose, z = s - mast; heights above the ground."""
import sys,json,os
from helipaint import *
import helilib as HL
from riglib import prism
H_={}
def heli(id,ru,en,mast,R,**k):
    def deco(f): H_[id]=(dict(id=id,ru=ru,en=en,mast=mast,r=R,**k),f); return f
    return deco
def begin(k): CUT.clear(); setup(k["mast"]); M.TEX=k.get("tex",2560); part("body")
def pane(B,s0,s1,j0,j1,p="windows",k="glass",o=.014,m=5):
    c=np.array(B.pt((s0+s1)/2,(j0+j1)/2,1.))-np.array(B.pt((s0+s1)/2,(j0+j1)/2,0.)); grid(p,[[B.pt(s,j,o) for j in np.linspace(j0,j1,m)] for s in np.linspace(s0,s1,m)],kind=k,out=tuple(c+np.array((0,0,-.25))),den=1.4)
def port(x,y,s,r=.17,p="windows"):
    for sg in(-1,1): c=Pt(sg*x,y,s); lathe(p,[(0,r+.04),(.012*sg,r+.04)],"dark",18,"x",tuple(c)); lathe(p,[(.014*sg,r),(.016*sg,.002)],"lens",18,"x",tuple(c),(sg,0,0))
def square(x,y0,y1,s0,s1,p="windows",k="lens",lean=0.):
    for sg in(-1,1): quad(p,Pt(sg*x,y0,s0),Pt(sg*x,y0,s1),Pt(sg*(x-lean),y1,s1),Pt(sg*(x-lean),y1,s0),k,(sg,.1,0))
def winq(B,s0,s1,y0,y1,p="windows",k="lens",o=.012):
    """A dark window that lies on the curve of the hull, with its frame."""
    for sg in(-1,1):
        P=lambda s,y,e:Pt(sg*(sidex(B,s,y)+e),y,s); grid(p,[[P(s,y,o) for y in np.linspace(y0,y1,5)] for s in np.linspace(s0,s1,3)],kind=k,out=(sg,0,0),den=1.3)
        for y in(y0,y1): cyl(p,P(s0,y,o),P(s1,y,o),.014,"dark",6)
        for s in(s0,s1): [cyl(p,P(s,a,o),P(s,b,o),.014,"dark",6) for a,b in((y0,(y0+y1)/2),((y0+y1)/2,y1))]
def hump(secs,base,kind="skin",e=.62,n=30):
    """Engine deck on the roof: (station, half width, top)."""
    f=lambda s,w,h:[Pt(math.copysign(abs(math.cos(t))**e,math.cos(t))*w,base+max(0,math.sin(t))**e*(h-base) if math.sin(t)>0 else base-.25,s) for t in np.linspace(0,2*math.pi,n+1)[:-1]]
    grid("body",[f(*q) for q in secs],True,kind); caps("body",f(*secs[0]),"dark"); caps("body",f(*secs[-1]),kind,(0,0,1))
def intake(x,y,s,r,depth=.5,bullet=True):
    z=s-HL.MAST
    for sg in(-1,1):
        c=(sg*x,y,0); lathe("body",[(z+.10,r*.80),(z-.02,r*.90),(z,r),(z+.22,r*1.06)],"steel",24,"z",c); lathe("body",[(z+.03,r*.82),(z+depth*.4,r*.80),(z+depth*.42,.002)],"bore",20,"z",c,(0,0,-1))
        if bullet: lathe("body",[(z-.16,.002),(z-.10,r*.32),(z+.10,r*.45)],"steel",18,"z",c)
def exhaust(a,b,r0,r1,kind="burnt"):
    a,b=V3(Pt(*a)),V3(Pt(*b)); d=(b-a)/np.linalg.norm(b-a); u=np.cross(d,(0,1,0)); u/=np.linalg.norm(u); w=np.cross(u,d); g=lambda c,r:[tuple(c+u*math.cos(t)*r+w*math.sin(t)*r) for t in np.linspace(0,2*math.pi,19)[:-1]]
    grid("body",[g(a,r0),g((a+b)/2,(r0+r1)/2),g(b,r1)],True,kind); caps("body",g(b-d*.01,r1*.88),"bore",tuple(d))
def mastof(y0,y1,r=.13,cap=None): part("mast",Pt(0,y0,HL.MAST),(0,1,0)); lathe("mast",[(y0,r*1.6),(y0+.12,r),(y1,r)],"steel",18,"y")
def fixed(d,x,s,top,r,w,twin=0.,brace=None,lean=0.): leg(d,x,s,top,r,w,twin,lean,brace)
def skids(x,s0,s1,y,cross,top,r=.055):
    for sg in(-1,1):
        cyl("body",Pt(sg*x,y,s0+.25),Pt(sg*x,y,s1),r,"dark",12); cyl("body",Pt(sg*x,y,s0+.25),Pt(sg*(x-.02),y+.28,s0-.22),r,"dark",12)
        for c in cross: cyl("body",Pt(sg*x,y,c),Pt(sg*(x-.16),y+.30,c),r*.9,"dark",10); cyl("body",Pt(sg*(x-.16),y+.30,c),Pt(sg*.35,top,c),r*.9,"dark",10)
def wingpair(rows,kind="skin"):
    for sg in(-1,1): plane("body",[(Pt(sg*x,y,LE),Pt(sg*x,y-.02,LE+c),t) for x,y,LE,c,t in rows],kind)
def lights(x,y,s): [M.blob("body",(sg*x,y,s),(.03,.035,.06),"navl" if sg<0 else "navr",8,5) for sg in(-1,1)]
def fin_(rows,x=0.,kind="fin"): plane("body",[(Pt(x,y,a),Pt(x,y,b),t) for y,a,b,t in rows],kind)
def tailplane(rows,y,kind="fin",sides=(-1,1)): [plane("body",[(Pt(sg*x,y+dy,a),Pt(sg*x,y+dy,b),t) for x,dy,a,b,t in rows],kind) for sg in sides]
CUT=[]                                                    # boxes that leave the hull once it is finished
def sidex(B,s,y):
    """Half the width of the hull at that height."""
    t,l=B.TP(s),B.BT(s); m=l+(t-l)*B.mid(s); up=y>=m; ex=B.eu(s) if up else B.el(s); q=min(.999,abs(y-m)/((t-m) if up else (m-l))); return (1-q**ex)**(1/ex)*B.W(s)
def leaf(p,B,sg,d0,d1,y0,y1,wins,shift=0.,o=.024):
    """One door: skin outside, lining inside, panes where the windows are."""
    S=sorted({d0,d1,*[w[0] for w in wins],*[w[1] for w in wins],(d0+d1)/2}); Y=sorted({y0,y1,*[w[2] for w in wins],*[w[3] for w in wins],y0+(y1-y0)*.25})
    P=lambda s,y,e:Pt(sg*(sidex(B,s,y)+e),y,s+shift)
    for a,b in zip(S,S[1:]):
        for c,d in zip(Y,Y[1:]):
            see=any(a>=w[0]-1e-6 and b<=w[1]+1e-6 and c>=w[2]-1e-6 and d<=w[3]+1e-6 for w in wins); f=lambda e:[[P(s,y,e) for y in np.linspace(c,d,3)] for s in np.linspace(a,b,3)]
            if see: grid(p,f(o-.006),kind="glass",out=(sg,0,0),den=1.3)
            else: grid(p,f(o),kind="skin",out=(sg,0,0)); grid(p,f(o-.04),kind="holdw",out=(-sg,0,0),den=.8)
    for s in(d0,d1): grid(p,[[P(s,y,o) for y in np.linspace(y0,y1,4)],[P(s,y,o-.04) for y in np.linspace(y0,y1,4)]],kind="dark",out=(0,0,-1 if s==d0 else 1))
    for y in(y0,y1): grid(p,[[P(s,y,o) for s in np.linspace(d0,d1,4)],[P(s,y,o-.04) for s in np.linspace(d0,d1,4)]],kind="dark",out=(0,-1 if y==y0 else 1,0))
    for w in wins:                                         # a dark seal round every pane
        for a,b in(((w[0],w[2]),(w[1],w[2])),((w[1],w[2]),(w[1],w[3])),((w[1],w[3]),(w[0],w[3])),((w[0],w[3]),(w[0],w[2]))): cyl(p,P(a[0],a[1],o),P(b[0],b[1],o),.014,"dark",6)
    box(p,P(d0+.10,y0+(y1-y0)*.42,o+.022),(.016,.018,.075),"steel",bev=.006)
def room(B,hw,F0,RF,s0,s1,door,back=None,rows=(),doors=(-1,1),shift=None,lean=.92):
    """Floor, lining, ceiling and end walls; door = (from, to, bottom, top, windows) on the sides given, cut out of the hull. rows: stations of back-to-back benches. shift: the leaves are bolted open that far aft."""
    h=part("hold"); d0,d1,y0,y1,wins=door; SS=np.linspace(s0,s1,9); a0=min([hw]+[sidex(B,s,F0)-.03 for s in SS]); a1=min([hw*lean]+[sidex(B,s,RF)-.03 for s in SS]); X=lambda y:a0+(a1-a0)*(y-F0)/(RF-F0)
    def q(a,b,c,e,k,o,nu=6): grid(h,[[tuple(V3(a)*(1-t)+V3(b)*t) for t in np.linspace(0,1,nu)],[tuple(V3(e)*(1-t)+V3(c)*t) for t in np.linspace(0,1,nu)]],out=o,kind=k,den=.8)
    q(Pt(-X(F0),F0,s0),Pt(-X(F0),F0,s1),Pt(X(F0),F0,s1),Pt(X(F0),F0,s0),"floor",(0,1,0)); q(Pt(-X(RF),RF,s0),Pt(-X(RF),RF,s1),Pt(X(RF),RF,s1),Pt(X(RF),RF,s0),"holdw",(0,-1,0))
    for s,o in((s0,1),(s1,-1)): quad(h,Pt(-X(F0),F0,s),Pt(X(F0),F0,s),Pt(X(RF),RF,s),Pt(-X(RF),RF,s),"holdw",(0,0,o))
    for sg in(-1,1):
        w=lambda a,b,ya,yb:q(Pt(sg*X(ya),ya,a),Pt(sg*X(ya),ya,b),Pt(sg*X(yb),yb,b),Pt(sg*X(yb),yb,a),"holdw",(-sg,0,0),4)
        if sg not in doors: w(s0,s1,F0,RF); continue
        if d0-s0>.02: w(s0,d0,F0,RF)
        if s1-d1>.02: w(d1,s1,F0,RF)
        w(d0,d1,y1,RF)
        for s,o in((d0,1),(d1,-1)): grid(h,[[Pt(sg*X(y),y,s) for y in np.linspace(F0,y1,5)],[Pt(sg*(sidex(B,s,max(y,y0))+.004),max(y,y0),s) for y in np.linspace(F0,y1,5)]],kind="skin",out=(0,0,o))
        grid(h,[[Pt(sg*X(F0),F0,s) for s in np.linspace(d0,d1,5)],[Pt(sg*(sidex(B,s,y0)+.004),y0,s) for s in np.linspace(d0,d1,5)]],kind="steel",out=(0,1,0)); grid(h,[[Pt(sg*X(y1),y1,s) for s in np.linspace(d0,d1,5)],[Pt(sg*(sidex(B,s,y1)+.004),y1,s) for s in np.linspace(d0,d1,5)]],kind="skin",out=(0,-1,0))
        W=max(B.W(s) for s in(d0,d1,(d0+d1)/2)); a,b=sorted((sg*(X(y1)-.06),sg*(W+.012))); CUT.append((a,y0,d0-HL.MAST,b,y1,d1-HL.MAST,("body",)))
        n="slide_"+("l" if sg<0 else "r"); xr=W+.035; cyl("body",Pt(sg*xr,y1+.055,d0),Pt(sg*xr,y1+.055,d1+(shift or d1-d0)),.016,"steel",6)
        if shift: leaf("body",B,sg,d0,d1,y0,y1,wins,shift,.05)
        else: part(n,Pt(sg*W,(y0+y1)/2,(d0+d1)/2)); leaf(n,B,sg,d0-.02,d1+.02,y0-.02,y1+.02,wins)
    for s in rows: bench(h,s,F0)
def bench(h,s,F0):
    for sg in(-1,1): box(h,Pt(sg*.44,F0+.40,s),(.20,.028,.25),"bench",bev=.01); box(h,Pt(sg*.215,F0+.78,s),(.022,.34,.24),"bench",bev=.01); [cyl(h,Pt(sg*x,F0,s),Pt(sg*x,F0+.38,s),.014,"steel",6) for x in(.28,.60)]
STAR=lambda:J.ru_star()
def us(c=(26,28,30)): return J.us_grey(c)
# ================================================================= Mi-8AMTSh
@heli("mi8","Ми-8АМТШ","Mi-8AMTSh",5.75,10.65,mass=11100,ix=9.6e4,iy=9.2e4,iz=1.9e4,cg=1.95,low=4.45,top=4.45,blades=5,clockwise=1,retracts=0,vFwd=69,vSide=17,vBack=12,climb=9,accel=3.2,agile=.72,yawRate=.95,wheels=(-3.95,2.1,.55),
      hull=[(0,1.3,-5.6),(0,.62,-4.2),(0,.5,1),(0,1.8,8),(0,4.4,11.8),(-2.6,1.1,-.3),(2.6,1.1,-.3),(0,3.6,-2.5)],tail=(-.62,4.42,11.95),tailGear=5.2,names=("gun23x2","s8","shturm"),kinds=(3,4,5),max=(500,80,8),crate=(150,20,2),gunEvery=1,gunSpread=.006,barrel=1.2,gunArc=(.20,.60,.12),podArc=(.05,.36,.08),
      gun=(0,1.02,-5.0),eye=(-.52,2.18,-4.42),sight=(0,.62,-4.6),rockets=[(2.05,1.08,-1.1),(2.62,1.08,-1.1)],missiles=[(3.02,1.30,-1.0),(3.02,1.08,-1.0)],seats=[(.52,2.18,-4.42)]+[(sg*.80,1.79,-2.0+i*.60) for i in range(6) for sg in(-1,1)],troops=8,slide=.98,side=-2.86,box=(1.35,-1.45,1.2,-5.7,12.4),soft=.78,flares=12,camera=24,loud=1.15,tone=.82,exit=(-2.3,0,-3.3))
def mi8(k):
    begin(k); B=Body([(0,.26),(.3,.72),(.8,1.05),(1.5,1.20),(2.2,1.25),(8.0,1.25),(9.2,1.06),(10.4,.66),(12,.48),(15,.36),(17.3,.25)],[(0,1.56),(.3,1.98),(.8,2.44),(1.5,2.74),(2.3,2.88),(8.2,2.88),(9.5,2.84),(11,2.74),(14,2.74),(17.3,2.84)],[(0,1.24),(.3,.86),(.8,.62),(1.5,.50),(2.3,.46),(7.2,.46),(8.4,.72),(9.4,1.22),(10.4,1.62),(12,1.86),(15,2.12),(17.3,2.34)],mid=.5,eu=3.0,el=3.0,n=40)
    ribs("body",B,(0,.12,.3,.55,.8,1.15,1.5,1.9,2.3,3.1,4,5,6,7.2,7.8,8.4,9,9.6,10.4,11.2,12,13.5,15,16.4,17.3)); part("windows")
    for a,b in((5.4,9.7),(10.3,14.6)): pane(B,.42,1.42,a,b)
    for a,b in((1.6,4.9),(15.1,18.4)): pane(B,.55,1.18,a,b); pane(B,1.28,1.95,a+.2,b-.2)
    for a,b in((-6.2,-2.4),(22.4,26.2)): pane(B,.30,1.02,a,b)
    [port(1.262,1.82,s,.19) for s in(3.95,4.85,5.75,6.65)]; room(B,1.10,.66,2.62,2.24,7.2,(2.42,3.36,.70,2.20,[(2.62,3.16,1.52,2.02)]),rows=[3.75+i*.60 for i in range(6)])
    hump([(2.35,.50,3.42),(2.7,.80,3.74),(3.6,.92,3.86),(5.4,.95,3.90),(6.6,.80,3.80),(7.6,.45,3.42),(8.6,.12,3.0)],2.80); intake(.44,3.36,2.45,.36); [exhaust((sg*.80,3.42,5.0),(sg*1.36,3.52,5.5),.24,.27) for sg in(-1,1)]
    lathe("body",[(3.86,.55),(4.0,.40),(4.12,.28)],"dark",24,"y"); mastof(3.95,4.36,.16); rotor(k["r"],5,.52,.95,hr=.40)
    # clamshells marked by their seams, racks, pods of twenty, tubes with Shturm, armour on the cab
    [box("body",Pt(sg*1.268,1.55,7.3),(.012,.62,.018),"dark") for sg in(-1,1)]; box("body",Pt(0,1.70,8.95),(.015,.55,.02),"dark",rot((1,0,0),-38))
    for sg,d in((-1,"l"),(1,"r")):
        [cyl("body",Pt(sg*1.22,y,s),Pt(sg*3.05,1.52,s+.1),.045,"skin",10) for s,y in((4.35,1.95),(5.35,1.95))]; cyl("body",Pt(sg*1.2,.95,4.95),Pt(sg*2.6,1.50,5.0),.04,"skin",10); box("body",Pt(sg*2.35,1.52,4.9),(.78,.045,.10),"skin",bev=.02); n=part("stores_"+d,Pt(sg*2.3,1.42,4.95),(1,0,0))
        for x in(2.05,2.62): box(n,Pt(sg*x,1.38,4.95),(.045,.12,.44),"skin",bev=.03); rocketpod(n,sg*x,1.08,4.05,5.80,.225,((.0,1,0),(.085,7,0),(.17,12,.2)),tail=.8)
        for i,y in enumerate((1.30,1.08)): q=part("hf_%d"%(i*2+(sg<0)),Pt(sg*3.02,1.45,4.9)); tubes(q,[(sg*3.02,y)],3.95,5.75,.085)
        n="gear_"+d; part(n,Pt(sg*1.2,1.0,6.0)); cyl(n,Pt(sg*1.18,.62,5.9),Pt(sg*2.08,.44,6.3),.06,"skin",12); cyl(n,Pt(sg*1.18,.66,6.9),Pt(sg*2.08,.44,6.3),.05,"skin",12); cyl(n,Pt(sg*1.26,2.05,6.1),Pt(sg*2.06,.55,6.3),.06,"chrome",12); part("wheel_"+d,Pt(sg*2.2,.44,6.3)); M.wheel("wheel_"+d,sg*2.24,6.3,.44,.14)
        lathe("body",[(4.5-5.75,.002),(4.55-5.75,.26),(7.5-5.75,.26),(7.6-5.75,.002)],"skin",20,"z",(sg*1.42,.92,0))
    n=part("gear_nose",Pt(0,.62,1.8)); cyl(n,Pt(0,.70,1.85),Pt(0,.32,1.8),.07,"chrome",12); cyl(n,Pt(-.22,.32,1.8),Pt(.22,.32,1.8),.04,"steel",8); part("wheel_nose",Pt(0,.32,1.8)); [M.wheel("wheel_nose",x,1.8,.32,.09) for x in(-.18,.18)]
    fin_([(2.7,14.4,17.4,.16),(3.3,15.2,17.7,.15),(4.0,16.2,18.0,.13),(4.62,17.1,18.3,.10)]); tailplane([(.1,0,13.6,14.7,.12),(1.45,.02,13.8,14.6,.07)],2.52); cyl("body",Pt(0,4.42,17.7),Pt(-.55,4.42,17.7),.11,"steel",14); M.blob("body",(0,4.42,17.65),(.17,.20,.34),"fin",14,8); tailrotor(Pt(-.62,4.42,17.7),1.95,(0,120,240),.27,sg=-1,hubr=.16)
    part("ball",Pt(0,.62,1.05),(0,1,0)); M.blob("ball",(0,.56,1.1),(.17,.17,.17),"dark",18,10); quad("ball",Pt(-.09,.63,.93),Pt(.09,.63,.93),Pt(.09,.50,.93),Pt(-.09,.50,.93),"lens",(0,0,-1)); lights(1.29,2.2,3.0); [box("body",Pt(sg*.55,.80,.62),(.05,.05,.34),"steel",bev=.02) for sg in(-1,1)]
    MK=J.Marks(); MK.add(STAR(),"side",(12.9,2.36),.62,parts=("body",)); MK.add(J.text("ВВС РОССИИ",(232,232,228)),"side",(9.9,2.34),1.5,parts=("body",)); MK.add(J.text("52",(206,40,44),stroke=6,edge=(236,236,236)),"side",(3.95,2.42),.46,parts=("body",)); MK.add(J.monolith((200,40,44)),"side",(8.2,2.45),.42,parts=("body",))
    def camo(X,Y,Z,Ny,p,kd): n=J.noise3(X,Z+Y*1.2,6.5,18); c=np.where((n>.02)[...,None],np.array((82,96,68.)),np.array((118,110,80.))); q=np.clip((1.25-Y+.10*np.sin(Z*1.6))*4+.5,0,1)[...,None]; return c*(1-q)+np.array((120,142,158.))*q
    M.finish("mi8",mix((96,104,74),(120,142,158),k["r"],18,lines=tuple(np.arange(.9,17,1.05)),butts=(.8,1.4),fin_lines=(3.2,3.9),camo=camo,marks=MK,flat=dict(glass=(60,78,88),frame=(70,80,60),pod=(86,96,72),floor=(92,96,92),holdw=(140,150,140),bench=(126,58,42)),wear=.8,dark=.72),120)
# ================================================================= Mi-28N
@heli("mi28","Ми-28Н «Ночной охотник»","Mi-28N Havoc",5.35,8.60,mass=11000,ix=8.4e4,iy=8.0e4,iz=1.5e4,cg=1.75,low=3.92,top=3.92,blades=5,clockwise=1,retracts=0,vFwd=88,vSide=26,vBack=20,climb=13.6,accel=4.3,agile=1.12,yawRate=1.7,wheels=(8.75,1.30,-1.55),
      hull=[(0,1.3,-5.1),(0,.72,-3.4),(0,.66,.8),(0,1.6,8.4),(0,4.3,11),(-2.6,1.5,.2),(2.6,1.5,.2),(0,3.0,-1.8)],tail=(.62,3.92,10.55),tailGear=5.4,names=("gun30","s8","ataka"),kinds=(3,4,19),max=(460,40,16),crate=(120,10,2),gunSpread=.0030,barrel=1.4,gunArc=(1.92,.70,.23),podArc=(.05,.40,.09),
      gun=(0,.78,-3.9),eye=(0,2.72,-1.72),sight=(0,1.10,-5.1),rockets=[(1.62,1.12,-.6)],missiles=[(2.18,1.22,-.7),(2.44,1.22,-.7),(2.18,.98,-.7),(2.44,.98,-.7)],seats=[(0,2.10,-3.18)],box=(1.1,-1.1,1.6,-5.3,11.2),soft=.55,flares=12,longbow=1,camera=18,tone=.92,exit=(-2.0,0,-2.4))
def mi28(k):
    begin(k); B=Body([(.1,.10),(.4,.30),(1,.45),(2,.55),(4,.60),(6.5,.58),(8,.48),(10,.34),(13,.26),(15.4,.17)],[(.1,1.46),(.4,1.66),(1,1.84),(2,2.02),(3.2,2.42),(4.6,2.80),(6.5,2.74),(8,2.52),(10,2.34),(13,2.30),(15.4,2.40)],[(.1,1.24),(.4,1.0),(1,.84),(2,.72),(4,.64),(6.5,.70),(8,.98),(10,1.40),(13,1.74),(15.4,1.98)],mid=.5,eu=3.0,el=3.4,n=34)
    ribs("body",B,(.1,.2,.4,.7,1,1.5,2,2.6,3.2,3.9,4.6,5.4,6.2,7,8,9,10,11.5,13,14.4,15.4)); part("canopy")
    # two stepped cockpits of flat armoured glass
    for (s0,s1,s2,s3),(w0,w1),(b0,b1),t in(((1.45,2.08,2.72,3.02),(.42,.46),(1.86,2.18),2.52),((2.98,3.36,4.10,4.48),(.47,.44),(2.20,2.66),3.10)):
        lo=[Pt(-w0,b0,s0),Pt(w0,b0,s0),Pt(w1,b1,s3),Pt(-w1,b1,s3)]; hi=[Pt(-w0*.72,t,s1),Pt(w0*.72,t,s1),Pt(w1*.72,t+.02,s2),Pt(-w1*.72,t+.02,s2)]
        q=lambda a,b,c,d,o,kd="glass": quad("canopy",a,b,c,d,kd,o); q(lo[0],lo[1],hi[1],hi[0],(0,.4,-1)); q(hi[0],hi[1],hi[2],hi[3],(0,1,0),"skin"); q(lo[3],lo[2],hi[2],hi[3],(0,.4,1),"skin")
        for a,b in((0,3),(1,2)): q(lo[a],lo[b],hi[b],hi[a],(-1 if a==0 else 1,.3,0))
        for a,b in((lo[0],hi[0]),(lo[1],hi[1]),(lo[2],hi[2]),(lo[3],hi[3]),(hi[0],hi[1]),(hi[1],hi[2]),(hi[2],hi[3]),(hi[3],hi[0]),(lo[0],lo[1]),(lo[1],lo[2]),(lo[3],lo[0])): cyl("canopy",a,b,.028,"frame",6)
    hump([(4.1,.34,3.06),(4.5,.52,3.34),(5.4,.58,3.42),(6.6,.50,3.30),(7.6,.30,2.90),(8.6,.08,2.55)],2.62)
    for sg in(-1,1):                                        # engines in pods of their own, exhausts bent down
        oval("body",.86,[(3.85,0,2.92,.24,.26),(4.1,0,2.92,.30,.32),(5.2,0,2.92,.33,.34),(6.4,0,2.88,.31,.32),(7.0,0,2.84,.22,.24)],"skin",sg); z=3.80-k["mast"]; lathe("body",[(z,.24),(z-.10,.22),(z-.20,.10),(z-.22,.002)],"dark",18,"z",(sg*.86,2.92,0),(0,0,-1)); exhaust((sg*1.0,2.86,6.2),(sg*1.34,2.62,6.85),.20,.22)
        wy=1.78; plane("body",[(Pt(sg*x,wy-.06*(x-.5),LE),Pt(sg*x,wy-.06*(x-.5)-.03,LE+c),t) for x,LE,c,t in((.52,4.15,1.35,.18),(1.6,4.30,1.10,.15),(2.62,4.46,.92,.11))]); d="l" if sg<0 else "r"; n=part("stores_"+d,Pt(sg*1.9,wy-.2,4.9),(1,0,0)); box(n,Pt(sg*1.62,1.52,4.92),(.05,.16,.44),"skin",bev=.03); rocketpod(n,sg*1.62,1.12,4.05,5.75,.225,((.0,1,0),(.085,7,0),(.17,12,.2)),tail=.85); box(n,Pt(sg*2.31,1.50,4.92),(.05,.14,.44),"dark",bev=.02)
        for iy,y in enumerate((1.22,.98)): box(n,Pt(sg*2.31,y+.12,4.9),(.24,.02,.50),"dark"); [tubes(part("hf_%d"%((iy*2+iq)*2+(sg<0)),Pt(sg*1.9,wy-.2,4.9)),[(sg*x,y)],3.85,5.80,.08) for iq,x in enumerate((2.18,2.44))]
        M.blob("body",(sg*2.68,wy-.10,4.95),(.07,.09,.42),"navl" if sg<0 else "navr",12,7); n="gear_"+d; part(n,Pt(sg*.55,1.0,3.5)); cyl(n,Pt(sg*.50,.92,3.35),Pt(sg*1.12,.55,3.75),.075,"skin",12); cyl(n,Pt(sg*1.12,.56,3.74),Pt(sg*1.22,.42,3.80),.06,"skin",12); cyl(n,Pt(sg*1.06,.62,3.72),Pt(sg*.62,1.70,3.95),.05,"chrome",12); part("wheel_"+d,Pt(sg*1.30,.42,3.80)); M.wheel("wheel_"+d,sg*1.32,3.80,.42,.14)
    n=part("gear_nose",Pt(0,1.6,13.8)); cyl(n,Pt(0,1.62,13.8),Pt(0,.42,14.1),.055,"skin",12); cyl(n,Pt(-.09,.24,14.1),Pt(.09,.24,14.1),.035,"steel",8); cyl(n,Pt(0,.44,14.08),Pt(0,.24,14.1),.05,"steel",8); part("wheel_nose",Pt(0,.24,14.1)); M.wheel("wheel_nose",0,14.1,.24,.08)
    lathe("body",[(3.30,.40),(3.44,.28),(3.56,.20)],"dark",22,"y"); mastof(3.46,3.84,.14); rotor(k["r"],5,.58,.80,tip="swept",hr=.32); lathe("hub",[(.17,.12),(.34,.10),(.36,.33),(.52,.40),(.72,.34),(.80,.12),(.81,.002)],"radome",24,"y")
    fin_([(2.4,13.2,15.6,.16),(3.0,13.9,15.9,.14),(3.7,14.8,16.2,.12),(4.35,15.6,16.5,.08)]); plane("body",[(Pt(-x,3.86,15.4+.12*x),Pt(-x,3.86,16.2),.08) for x in(.05,.8,1.5)],"fin"); cyl("body",Pt(0,3.92,15.9),Pt(.55,3.92,15.9),.10,"steel",14); M.blob("body",(.03,3.92,15.85),(.15,.18,.32),"fin",14,8); tailrotor(Pt(.62,3.92,15.9),1.92,(0,55,180,235),.26,sg=1,hubr=.15)
    part("ball",Pt(0,1.12,.55),(0,1,0)); lathe("ball",[(.92,.18),(.96,.24),(1.26,.24),(1.32,.16),(1.33,.002)],"dark",24,"y",(0,0,.45-k["mast"])); quad("ball",Pt(-.13,1.22,.20),Pt(.13,1.22,.20),Pt(.13,1.0,.20),Pt(-.13,1.0,.20),"lens",(0,0,-1)); lathe("body",[(.20-k["mast"],.002),(.24-k["mast"],.12),(.42-k["mast"],.20),(.70-k["mast"],.24)],"radome",22,"z",(0,1.60,0))
    part("turret",Pt(0,.72,1.55),(0,1,0)); lathe("turret",[(.80,.30),(.66,.28),(.62,.20)],"dark",24,"y",(0,0,1.55-k["mast"])); [box("turret",Pt(sg*.26,.74,1.62),(.07,.15,.24),"dark",bev=.03) for sg in(-1,1)]; part("gun",Pt(0,.76,1.5),(1,0,0)); box("gun",Pt(0,.76,1.5),(.11,.10,.36),"steel",bev=.03); cyl("gun",Pt(0,.76,1.2),Pt(0,.76,-.32),.038,"steel",14,r2=.030); cyl("gun",Pt(0,.76,-.30),Pt(0,.76,-.52),.052,"dark",14)
    MK=J.Marks(); MK.add(STAR(),"side",(9.4,1.92),.46,parts=("body",)); MK.add(J.text("ВВС РОССИИ",(232,232,228)),"side",(11.4,2.02),1.5,parts=("body",)); MK.add(J.text("38",(206,40,44),stroke=6,edge=(236,236,236)),"side",(3.1,1.62),.42,parts=("body",)); MK.add(J.monolith((200,40,44)),"side",(6.9,1.9),.42,parts=("body",))
    def camo(X,Y,Z,Ny,p,kd): n=J.noise3(X,Z+Y*1.2,5.2,28); c=np.where((n>.02)[...,None],np.array((90,100,78.)),np.array((62,68,58.))); q=np.clip((1.05-Y)*4+.5,0,1)[...,None]; return c*(1-q)+np.array((104,126,142.))*q
    M.finish("mi28",mix((90,100,78),(114,136,152),k["r"],28,lines=tuple(np.arange(.9,15,.95)),butts=(1.0,1.7),fin_lines=(2.9,3.5),camo=camo,marks=MK,flat=dict(glass=(56,72,82),frame=(48,54,44),pod=(72,80,64),radome=(58,62,56)),wear=.8,dark=.72),120)
# ================================================================= UH-60
@heli("uh60","UH-60 Black Hawk","UH-60 Black Hawk",4.95,8.18,mass=8500,ix=5.4e4,iy=5.2e4,iz=1.1e4,cg=1.60,low=3.82,top=3.82,blades=4,retracts=0,vFwd=82,vSide=23,vBack=18,climb=11.5,accel=4.1,agile=1.05,yawRate=1.5,wheels=(8.25,1.38,-1.65),
      hull=[(0,1.05,-4.8),(0,.55,-3.4),(0,.48,1.2),(0,1.4,8.2),(0,3.7,9.9),(-1.4,1.4,0),(1.4,1.4,0),(0,2.9,-2)],tail=(.62,3.55,9.75),tailGear=4.6,names=("minigun","hydra","hellfire"),kinds=(2,4,19),max=(1500,38,8),crate=(400,10,2),gunEvery=1,gunSpread=.0050,barrel=1.0,gunArc=(1.2,.80,.20),podArc=(.05,.38,.09),
      gun=(0,.62,-3.9),eye=(-.50,1.98,-3.05),sight=(0,.86,-4.9),rockets=[(1.62,1.35,-.9)],missiles=[(2.22,1.32,-.9),(2.50,1.32,-.9),(2.22,1.04,-.9),(2.50,1.04,-.9)],seats=[(.50,1.98,-3.05)]+[(sg*.80,1.75,-1.25+i*.65) for i in range(4) for sg in(-1,1)],troops=8,slide=1.62,side=.33,box=(1.2,-1.12,1.2,-4.9,10.2),soft=.80,flares=12,camera=20,tone=1.0,exit=(-2.2,0,-2.4))
def uh60(k):
    begin(k); B=Body([(.0,.20),(.3,.58),(.9,.93),(1.6,1.10),(2.5,1.18),(6.4,1.18),(7.5,1.02),(9,.62),(11,.42),(13.6,.25)],[(0,1.26),(.3,1.48),(.9,1.76),(1.35,1.96),(2.1,2.38),(2.8,2.46),(6.6,2.46),(8,2.36),(10,2.16),(13.6,2.12)],[(0,1.00),(.3,.76),(.9,.60),(1.6,.51),(2.5,.47),(6.0,.47),(7.2,.66),(8.6,1.04),(10.5,1.40),(13.6,1.70)],mid=.48,eu=3.4,el=3.6,n=40)
    ribs("body",B,(0,.12,.3,.6,.9,1.2,1.5,1.8,2.1,2.5,3.2,4,4.8,5.6,6.4,7,7.6,8.4,9.2,10.2,11.4,12.6,13.6)); part("windows")
    for a,b in((5.0,8.2),(8.5,11.5),(11.8,15.0)): pane(B,1.28,2.02,a,b)
    for a,b in((1.8,4.6),(15.4,18.2)): pane(B,1.55,2.45,a,b)
    for a,b in((-5.4,-2.6),(22.6,25.4)): pane(B,.42,1.05,a,b)
    winq(B,3.05,3.62,1.42,2.08); [box("body",Pt(sg*1.19,1.32,s),(.014,.70,.016),"dark") for sg in(-1,1) for s in(1.5,2.72)]
    room(B,1.04,.62,2.30,2.76,6.36,(4.46,6.10,.66,2.14,[(4.60,5.20,1.36,2.00),(5.36,5.96,1.36,2.00)]),rows=(3.7,4.35,5.0,5.65))
    hump([(3.0,.42,2.86),(3.5,.72,3.14),(4.6,.80,3.24),(5.8,.74,3.18),(6.8,.52,2.86),(7.9,.18,2.50)],2.38)
    for sg in(-1,1): oval("body",.98,[(4.15,0,2.76,.22,.25),(4.4,0,2.76,.30,.32),(5.4,0,2.76,.33,.34),(6.4,0,2.76,.30,.31),(6.9,0,2.76,.22,.24)],"skin",sg); z=4.12-k["mast"]; lathe("body",[(z,.24),(z+.02,.20),(z+.16,.18),(z+.17,.002)],"bore",18,"z",(sg*.98,2.76,0),(0,0,-1)); exhaust((sg*1.04,2.78,6.6),(sg*1.30,2.86,7.25),.20,.22)
    lathe("body",[(3.18,.44),(3.34,.30),(3.48,.20)],"dark",22,"y"); mastof(3.36,3.74,.13); rotor(k["r"],4,.53,.80,tip="swept",hr=.36)
    for sg,d in((-1,"l"),(1,"r")):                          # wings with two stations a side, minigun in the window
        plane("body",[(Pt(sg*x,y,LE),Pt(sg*x,y-.03,LE+c),t) for x,y,LE,c,t in((1.10,2.20,3.75,.72,.14),(1.9,2.04,3.80,.66,.12),(2.75,1.88,3.86,.60,.10))]); cyl("body",Pt(sg*1.16,1.02,4.0),Pt(sg*2.0,1.98,4.05),.035,"skin",10); n=part("stores_"+d,Pt(sg*2.0,1.80,4.15),(1,0,0)); box(n,Pt(sg*1.62,1.76,4.15),(.045,.22,.40),"skin",bev=.03); rocketpod(n,sg*1.62,1.35,3.30,4.98,.215,((.0,1,0),(.085,7,0),(.165,12,.2)),tail=.85); box(n,Pt(sg*2.36,1.66,4.15),(.045,.18,.40),"dark",bev=.03)
        for iy,y in enumerate((1.46,1.18)): box(n,Pt(sg*2.36,y,4.15),(.20,.02,.50),"dark"); [hellfire(part("hf_%d"%((iy*2+iq)*2+(sg<0)),Pt(sg*2.0,1.80,4.15)),sg*x,y-.13,3.42) for iq,x in enumerate((2.22,2.50))]
        n="gear_"+d; part(n,Pt(sg*1.1,1.0,3.0)); cyl(n,Pt(sg*1.08,.80,2.85),Pt(sg*1.38,.34,3.30),.075,"skin",12); cyl(n,Pt(sg*1.36,.40,3.28),Pt(sg*1.20,1.30,3.05),.055,"chrome",12); part("wheel_"+d,Pt(sg*1.44,.33,3.30)); M.wheel("wheel_"+d,sg*1.48,3.30,.33,.12)
    n=part("gear_nose",Pt(0,1.0,12.6)); cyl(n,Pt(0,1.52,12.5),Pt(0,.26,13.2),.055,"skin",12); cyl(n,Pt(-.12,.22,13.2),Pt(.12,.22,13.2),.03,"steel",8); part("wheel_nose",Pt(0,.22,13.2)); [M.wheel("wheel_nose",x,13.2,.22,.06) for x in(-.09,.09)]
    fin_([(2.0,12.6,14.6,.22),(2.7,13.3,14.9,.18),(3.4,14.0,15.2,.14),(3.85,14.45,15.35,.10)]); tailplane([(.08,0,13.9,15.0,.12),(1.1,0,14.0,14.95,.10),(2.15,0,14.1,14.85,.07)],1.86); cyl("body",Pt(0,3.55,14.7),Pt(.55,3.55,14.7),.10,"steel",14); M.blob("body",(.03,3.55,14.65),(.16,.18,.34),"fin",14,8); tailrotor(Pt(.62,3.55,14.7),1.68,(0,90,180,270),.25,sg=1,hubr=.15)
    part("ball",Pt(0,.78,.12),(0,1,0)); M.blob("ball",(0,.74,.10),(.17,.18,.17),"dark",18,10); quad("ball",Pt(-.09,.81,-.075),Pt(.09,.81,-.075),Pt(.09,.66,-.075),Pt(-.09,.66,-.075),"lens",(0,0,-1)); part("turret",Pt(0,.60,1.05),(0,1,0)); lathe("turret",[(.66,.16),(.52,.14)],"dark",18,"y",(0,0,1.05-k["mast"])); part("gun",Pt(0,.56,1.0),(1,0,0)); box("gun",Pt(0,.56,1.05),(.07,.07,.20),"steel",bev=.02); [cyl("gun",Pt(math.cos(a)*.032,.56+math.sin(a)*.032,.86),Pt(math.cos(a)*.032,.56+math.sin(a)*.032,.22),.010,"steel",6) for a in np.linspace(0,2*math.pi,7)[:-1]]; lathe("gun",[(.40-k["mast"],.05),(.44-k["mast"],.05)],"dark",14,"z",(0,.56,0)); lights(1.21,2.3,2.6)
    MK=J.Marks(); MK.add(J.text("UNITED STATES ARMY",(20,22,20)),"side",(10.4,1.82),2.3,parts=("body",)); MK.add(J.monolith((26,28,26)),"side",(3.3,.95),.42,parts=("body",)); MK.add(J.text("60",(20,22,20)),"side",(2.1,1.05),.36,parts=("body",))
    M.finish("uh60",mix((84,90,66),(78,84,62),k["r"],60,lines=tuple(np.arange(.9,14,.95)),butts=(.7,1.3),fin_lines=(2.6,3.3),marks=MK,flat=dict(glass=(58,72,72),frame=(44,48,38),pod=(66,70,54),floor=(58,60,56),holdw=(104,108,96),bench=(70,78,52)),wear=.8,dark=.8),120)
# ================================================================= CH-47
@heli("ch47","CH-47 Chinook","CH-47 Chinook",7.85,9.14,mass=17000,ix=3.0e5,iy=2.9e5,iz=4.2e4,cg=2.05,low=4.62,top=5.80,blades=3,coax=1,tandem=5.95,retracts=0,vFwd=84,vSide=20,vBack=16,climb=10.5,accel=3.4,agile=.62,yawRate=.95,wheels=(-3.65,1.62,3.45),
      hull=[(0,1.2,-7.7),(0,.6,-6),(0,.5,3),(0,1.9,7.4),(0,5.3,7),(-1.7,1.0,0),(1.7,1.0,0),(0,4.2,-6)],names=("gun20","hydra","stinger"),kinds=(3,4,10),max=(600,38,4),crate=(150,10,1),gunEvery=2,gunSpread=.0050,barrel=1.2,gunArc=(1.9,.90,.20),podArc=(.30,.45,.35),
      gun=(0,.50,-5.3),eye=(-.55,2.28,-6.35),sight=(0,.80,-7.6),rockets=[(2.15,1.05,-1.6)],missiles=[(2.52,1.15,-1.6),(2.52,.95,-1.6)],seats=[(.55,2.28,-6.35)]+[(sg*.80,1.80,-4.2+i*.68) for i in range(8) for sg in(-1,1)],troops=8,ramp=6.7,turn=.67,box=(1.35,-1.55,1.1,-7.8,8.0),soft=.72,flares=14,camera=27,loud=1.4,tone=.78,exit=(-2.4,0,-5.0))
def ch47(k):
    begin(k); m=k["mast"]; B=Body([(0,.30),(.35,.82),(.9,1.08),(1.8,1.20),(12.4,1.20),(13.8,1.12),(15.0,.90),(15.7,.62)],[(0,1.58),(.35,2.02),(.9,2.44),(1.8,2.74),(12.5,2.76),(14,2.84),(15.7,2.96)],[(0,1.18),(.35,.84),(.9,.62),(1.8,.50),(11.0,.50),(11.4,.60),(12.0,.92),(13.2,1.62),(14.4,2.26),(15.0,2.46),(15.7,2.58)],mid=.5,eu=4.0,el=4.2,n=40)
    ribs("body",B,(0,.15,.35,.6,.9,1.3,1.8,2.6,3.6,4.8,6,7.2,8.4,9.6,10.6,11.4,12.2,13,13.8,14.6,15.2,15.7)); part("windows")
    for a,b in((5.0,9.7),(10.3,15.0)): pane(B,.42,1.30,a,b)
    for a,b in((1.4,4.4),(15.6,18.6)): pane(B,.62,1.72,a,b)
    for a,b in((-6.0,-2.6),(22.6,26.0)): pane(B,.30,.92,a,b)
    [port(1.212,1.98,s,.20) for s in(3.4,4.75,6.1,7.45,8.8,10.15)]
    # pylons with the rotors, engines on the shoulders of the rear one
    f=lambda s,w,h,b0,e=.72:[Pt(math.copysign(abs(math.cos(t))**e,math.cos(t))*w,b0+max(0,math.sin(t))**e*(h-b0) if math.sin(t)>0 else (B.TP(s)-.06 if s<5 else b0-.3),s) for t in np.linspace(0,2*math.pi,29)[:-1]]
    grid("body",[f(*q) for q in((.62,.20,2.62,2.45),(1.0,.52,3.42,2.62),(1.6,.62,4.02,2.68),(2.5,.60,4.06,2.70),(3.3,.42,3.52,2.70),(4.3,.24,2.98,2.70))],True,"skin"); hump([(4.2,.24,2.98),(8,.24,2.98),(11.4,.26,3.02)],2.70)
    grid("body",[f(*q) for q in((11.2,.24,3.0,2.7),(12.0,.50,4.05,2.72),(12.8,.62,4.95,2.75),(13.9,.62,5.24,2.80),(14.9,.46,5.16,2.85),(15.75,.18,4.75,2.9))],True,"skin"); caps("body",f(15.75,.18,4.75,2.9),"skin",(0,0,1))
    for sg in(-1,1): oval("body",1.12,[(12.5,0,3.72,.20,.22),(12.7,0,3.72,.36,.38),(13.7,0,3.72,.42,.44),(14.7,0,3.72,.36,.38),(15.3,0,3.72,.26,.28)],"skin",sg); lathe("body",[(12.48-m,.22),(12.50-m,.18),(12.66-m,.16),(12.67-m,.002)],"bore",18,"z",(sg*1.12,3.72,0),(0,0,-1)); lathe("body",[(15.28-m,.27),(15.55-m,.24),(15.55-m,.20)],"burnt",18,"z",(sg*1.12,3.72,0)); lathe("body",[(15.50-m,.20),(15.40-m,.002)],"bore",16,"z",(sg*1.12,3.72,0),(0,0,1)); box("body",Pt(sg*.78,3.72,13.8),(.24,.10,.50),"skin",bev=.04)
    for s,y0,y1 in((1.90,3.95,4.54),(13.80,5.15,5.72)): lathe("body",[(y0,.42),(y0+.12,.30),(y1-.20,.20),(y1,.16)],"steel",20,"y",(0,0,s-m))
    rotor(k["r"],3,.80,1.05,hr=.40)
    for sg,d in((-1,"l"),(1,"r")):
        oval("body",1.28,[(2.7,0,.96,.08,.10),(3.1,0,.96,.34,.42),(5,0,.96,.38,.46),(9.6,0,.96,.38,.46),(11.2,0,.98,.30,.40),(11.8,0,1.0,.08,.12)],"skin",sg,28); n=part("stores_"+d,Pt(sg*2.0,1.35,6.3),(1,0,0)); box("body",Pt(sg*1.95,1.42,6.3),(.50,.045,.22),"skin",bev=.02); box(n,Pt(sg*2.15,1.32,6.3),(.045,.12,.36),"skin",bev=.03); rocketpod(n,sg*2.15,1.05,5.45,7.10,.215,((.0,1,0),(.085,7,0),(.165,12,.2)),tail=.85)
        for i,y in enumerate((1.15,.95)): tubes(part("hf_%d"%(i*2+(sg<0)),Pt(sg*2.0,1.35,6.3)),[(sg*2.52,y)],5.55,7.05,.06)
        n="gear_"+d; part(n,Pt(sg*1.55,.9,11.2)); cyl(n,Pt(sg*1.52,.95,11.05),Pt(sg*1.66,.34,11.3),.085,"chrome",12); part("wheel_"+d,Pt(sg*1.66,.33,11.3)); M.wheel("wheel_"+d,sg*1.72,11.3,.33,.13)
    n=part("gear_nose",Pt(0,.8,4.2)); w=part("wheel_nose",Pt(0,.33,4.2))
    for sg in(-1,1): cyl(n,Pt(sg*1.52,.80,4.2),Pt(sg*1.60,.34,4.2),.085,"chrome",12); [M.wheel(w,sg*x,4.2,.33,.10) for x in(1.50,1.76)]
    F0,RF,HW=.66,2.60,1.06; h=part("hold"); X=lambda y:HW*(1-.07*(y-F0)/(RF-F0))
    def q(a,b,c,e,k,o,nu=7): grid(h,[[tuple(V3(a)*(1-t)+V3(b)*t) for t in np.linspace(0,1,nu)],[tuple(V3(e)*(1-t)+V3(c)*t) for t in np.linspace(0,1,nu)]],out=o,kind=k,den=.8)
    q(Pt(-HW,F0,2.42),Pt(-HW,F0,11.2),Pt(HW,F0,11.2),Pt(HW,F0,2.42),"floor",(0,1,0)); q(Pt(-X(RF),RF,2.42),Pt(-X(RF),RF,14.6),Pt(X(RF),RF,14.6),Pt(X(RF),RF,2.42),"holdw",(0,-1,0)); quad(h,Pt(-HW,F0,2.42),Pt(HW,F0,2.42),Pt(X(RF),RF,2.42),Pt(-X(RF),RF,2.42),"holdw",(0,0,1)); quad(h,Pt(-X(RF),RF,14.6),Pt(X(RF),RF,14.6),Pt(1.0,2.30,14.4),Pt(-1.0,2.30,14.4),"holdw",(0,0,-1))
    for sg in(-1,1):
        q(Pt(sg*HW,F0,2.42),Pt(sg*HW,F0,11.2),Pt(sg*X(RF),RF,11.2),Pt(sg*X(RF),RF,2.42),"holdw",(-sg,0,0)); grid(h,[[Pt(sg*X(y0+(RF-y0)*t),y0+(RF-y0)*t,s) for t in np.linspace(0,1,5)] for s,y0 in((11.2,F0),(12.0,1.0),(13.2,1.70),(14.4,2.32))],kind="holdw",out=(-sg,0,0),den=.8)
        [(box(h,Pt(sg*(HW-.21),F0+.42,s),(.19,.028,.29),"bench",bev=.01),box(h,Pt(sg*(HW-.035),F0+.80,s),(.016,.32,.28),"bench",bev=.01)) for s in np.arange(3.65,8.5,.68)]
    part("ramp",Pt(0,.56,11.2)); BW=.98
    for up,kd,o in((-1,"skin",-.02),(1,"floor",.09)): grid("ramp",[[Pt(c*BW,B.BT(s)+o+.05*abs(c)**3,s) for c in np.linspace(-1,1,7)] for s in np.linspace(11.2,14.36,8)],out=(0,up,-.4 if up<0 else -.4),kind=kd)
    for sg in(-1,1): grid("ramp",[[Pt(sg*BW,B.BT(s)+o+.05,s) for o in(-.02,.09)] for s in np.linspace(11.2,14.36,8)],out=(sg,0,0),kind="dark")
    CUT.append((-1.0,.2,11.22-m,1.0,2.52,14.38-m,("body",)))
    part("turret",Pt(0,.56,2.6),(0,1,0)); lathe("turret",[(.56,.20),(.42,.18)],"dark",18,"y",(0,0,2.6-m)); part("gun",Pt(0,.44,2.55),(1,0,0)); box("gun",Pt(0,.44,2.6),(.08,.08,.26),"steel",bev=.02); [cyl("gun",Pt(math.cos(a)*.04,.44+math.sin(a)*.04,2.35),Pt(math.cos(a)*.04,.44+math.sin(a)*.04,1.30),.014,"steel",6) for a in np.linspace(0,2*math.pi,4)[:-1]]
    part("ball",Pt(0,.74,.55),(0,1,0)); M.blob("ball",(0,.70,.52),(.17,.17,.17),"dark",18,10); quad("ball",Pt(-.09,.77,.35),Pt(.09,.77,.35),Pt(.09,.62,.35),Pt(-.09,.62,.35),"lens",(0,0,-1)); lights(1.62,1.0,7.0); n=part("hook",Pt(0,.48,m)); cyl(n,Pt(0,.50,m),Pt(0,.30,m),.04,"steel",10); lathe(n,[(-.03,.08),(.03,.08)],"yellow",16,"x",(0,.24,0))
    MK=J.Marks(); MK.add(J.text("UNITED STATES ARMY",(20,22,20)),"side",(7.4,2.42),3.4,parts=("body",)); MK.add(J.text("47",(20,22,20)),"side",(14.0,4.7),.7,parts=("body",)); MK.add(J.monolith((26,28,26)),"side",(2.7,1.5),.5,parts=("body",))
    M.finish("ch47",mix((94,98,74),(86,90,68),k["r"],47,lines=tuple(np.arange(1.2,15.6,1.15)),butts=(.7,1.4),marks=MK,flat=dict(glass=(58,72,72),frame=(44,48,38),pod=(70,72,56),floor=(76,78,74),holdw=(112,118,102),bench=(120,50,38)),wear=.8,dark=.8),130)
# ================================================================= AH-1Z
@heli("ah1z","AH-1Z Viper","AH-1Z Viper",4.95,7.32,mass=7400,ix=4.4e4,iy=4.2e4,iz=8.6e3,cg=1.60,low=3.72,top=3.72,blades=4,retracts=0,vFwd=84,vSide=28,vBack=20,climb=14.2,accel=4.8,agile=1.35,yawRate=1.95,drag=.9,wheels=(-2.2,1.08,1.35),
      hull=[(0,1.2,-4.6),(0,.72,-3),(0,.66,1),(0,1.6,7.6),(0,3.6,9.2),(-2.3,1.4,.3),(2.3,1.4,.3),(0,2.9,-1.6)],tail=(.52,3.40,8.85),tailGear=5.0,names=("gun20","hydra","hellfire"),kinds=(3,4,19),max=(650,38,16),crate=(150,10,2),gunEvery=1,gunSpread=.0040,barrel=1.5,gunArc=(1.92,.87,.35),podArc=(.05,.40,.09),
      gun=(0,.80,-3.7),eye=(0,2.42,-1.72),sight=(0,1.12,-4.6),rockets=[(1.20,1.22,-.7)],missiles=[(1.78,1.20,-.75),(2.06,1.20,-.75),(1.78,.92,-.75),(2.06,.92,-.75)],seats=[(0,2.02,-2.98)],box=(1.0,-1.0,1.4,-4.8,9.4),soft=.86,flares=12,longbow=1,camera=16,tone=1.06,exit=(-1.9,0,-2.2))
def ah1z(k):
    begin(k); m=k["mast"]; B=Body([(.15,.10),(.45,.28),(1,.40),(1.9,.46),(3.4,.50),(5.6,.52),(7,.40),(8.6,.27),(11,.20),(13.3,.12)],[(.15,1.36),(.45,1.54),(1,1.68),(1.9,1.84),(3.2,2.16),(4.2,2.42),(5.8,2.40),(7.2,2.12),(9,1.94),(11,1.92),(13.3,2.0)],[(.15,1.18),(.45,1.0),(1,.86),(1.9,.74),(3.4,.68),(5.6,.72),(7,.98),(8.6,1.32),(11,1.54),(13.3,1.70)],mid=.5,eu=2.9,el=3.2,n=34)
    ribs("body",B,(.15,.28,.45,.7,1,1.4,1.9,2.5,3.2,3.8,4.4,5,5.8,6.4,7.2,8,9,10,11.4,12.6,13.3)); cw=lambda s:float(np.interp(s,(1.0,1.7,2.8,4.05),(.24,.38,.42,.34))); sill=smooth([(1.0,1.66),(1.9,1.82),(3.2,2.12),(4.05,2.36)]); top=smooth([(1.0,1.74),(1.45,2.10),(2.1,2.36),(2.9,2.66),(3.5,2.78),(4.05,2.62)])
    part("canopy"); dome("canopy",np.linspace(1.0,4.05,14),cw,sill,top,"glass",2.6,16)
    for s in(1.02,1.62,2.30,2.78,3.42,4.03): dome("canopy",(s-.028,s+.028),lambda q:cw(q)+.006,sill,lambda q:top(q)+.010,"frame",2.6,16)
    hump([(3.8,.30,2.86),(4.2,.52,3.08),(5.0,.60,3.14),(6.0,.54,3.06),(6.9,.34,2.70),(7.9,.10,2.25)],2.28)
    for sg in(-1,1): oval("body",.64,[(4.05,0,2.62,.16,.22),(4.3,0,2.62,.24,.28),(5.4,0,2.62,.26,.30),(6.3,0,2.60,.22,.26),(6.9,0,2.58,.18,.20)],"skin",sg); lathe("body",[(4.03-m,.18),(4.05-m,.15),(4.18-m,.13),(4.19-m,.002)],"bore",16,"z",(sg*.64,2.62,0),(0,0,-1)); exhaust((sg*.66,2.58,6.6),(sg*.86,2.70,7.30),.17,.19)
    lathe("body",[(3.08,.34),(3.22,.22),(3.34,.16)],"dark",20,"y"); mastof(3.24,3.64,.12); rotor(k["r"],4,.60,.72,tip="swept",hr=.30); skids(1.10,2.05,6.45,.075,(2.9,5.5),.80)
    for sg,d in((-1,"l"),(1,"r")):
        wy=1.76; plane("body",[(Pt(sg*x,wy-.05*(x-.4),LE),Pt(sg*x,wy-.05*(x-.4)-.03,LE+c),t) for x,LE,c,t in((.42,4.0,1.05,.15),(1.3,4.12,.88,.12),(2.28,4.26,.72,.09))]); n=part("stores_"+d,Pt(sg*1.6,wy-.18,4.45),(1,0,0)); box(n,Pt(sg*1.20,1.56,4.45),(.045,.14,.40),"skin",bev=.03); rocketpod(n,sg*1.20,1.22,3.60,5.25,.205,((.0,1,0),(.08,7,0),(.155,12,.2)),tail=.85); box(n,Pt(sg*1.92,1.52,4.45),(.045,.16,.40),"dark",bev=.03)
        for iy,y in enumerate((1.34,1.06)): box(n,Pt(sg*1.92,y,4.45),(.20,.02,.50),"dark"); [hellfire(part("hf_%d"%((iy*2+iq)*2+(sg<0)),Pt(sg*1.6,wy-.18,4.45)),sg*x,y-.13,3.70) for iq,x in enumerate((1.78,2.06))]
        lathe("body",[(3.30-m,.002),(3.40-m,.05),(3.55-m,.063),(5.9-m,.063),(6.0-m,.05)],"missile",14,"z",(sg*2.36,wy-.02,0)); [box("body",Pt(sg*2.36,wy-.02,s),(.18 if s<4 else .24,.006,.09),"missile",rot((0,0,1),a)) for s in(3.75,5.85) for a in(45,135)]
    fin_([(1.9,11.9,13.6,.16),(2.5,12.5,13.95,.14),(3.2,13.2,14.35,.11),(3.75,13.75,14.65,.08)]); fin_([(1.62,12.3,13.5,.10),(1.05,12.8,13.6,.06)]); tailplane([(.08,0,10.4,11.3,.10),(1.05,0,10.6,11.25,.06)],1.74); [plane("body",[(Pt(sg*1.08,1.74+h,10.45+.2*abs(h)),Pt(sg*1.08,1.74+h,11.45),.05) for h in(-.45,0,.45)],"fin") for sg in(-1,1)]
    cyl("body",Pt(0,3.40,13.8),Pt(.45,3.40,13.8),.08,"steel",14); M.blob("body",(.02,3.40,13.75),(.12,.14,.26),"fin",14,8); tailrotor(Pt(.52,3.40,13.8),1.48,(0,75,180,255),.22,sg=1,hubr=.12); cyl("body",Pt(0,1.70,13.2),Pt(0,1.05,13.75),.022,"dark",8)
    part("ball",Pt(0,1.12,.38),(0,1,0)); lathe("ball",[(.90,.17),(.94,.23),(1.28,.23),(1.34,.15),(1.35,.002)],"dark",22,"y",(0,0,.36-m)); quad("ball",Pt(-.13,1.24,.12),Pt(.13,1.24,.12),Pt(.13,.98,.12),Pt(-.13,.98,.12),"lens",(0,0,-1))
    part("turret",Pt(0,.76,1.45),(0,1,0)); lathe("turret",[(.84,.27),(.66,.24),(.62,.10)],"dark",22,"y",(0,0,1.45-m)); part("gun",Pt(0,.70,1.40),(1,0,0)); box("gun",Pt(0,.70,1.42),(.09,.09,.24),"steel",bev=.02); [cyl("gun",Pt(math.cos(a)*.04,.70+math.sin(a)*.04,1.18),Pt(math.cos(a)*.04,.70+math.sin(a)*.04,-.10),.015,"steel",8) for a in np.linspace(0,2*math.pi,4)[:-1]]; lathe("gun",[(.02-m,.062),(.08-m,.062)],"dark",14,"z",(0,.70,0)); lights(.56,2.0,5.4)
    MK=J.Marks(); MK.add(J.text("MARINES",(86,92,98)),"side",(9.6,1.72),1.1,parts=("body",)); MK.add(us((86,92,98)),"side",(6.5,1.55),.62,parts=("body",)); MK.add(J.text("SZ 05",(86,92,98)),"side",(12.9,2.8),.6,kinds=("fin",)); MK.add(J.monolith((86,92,98)),"side",(3.3,1.4),.36,parts=("body",))
    def camo(X,Y,Z,Ny,p,kd): n=J.noise3(X,Z+Y*1.2,4.6,71); return np.where((n>.04)[...,None],np.array((112,120,126.)),np.array((132,140,146.)))
    M.finish("ah1z",mix((122,130,136),(150,156,160),k["r"],71,lines=tuple(np.arange(.9,13,.9)),butts=(1.0,1.6),fin_lines=(2.4,3.0),camo=camo,marks=MK,flat=dict(glass=(62,78,86),frame=(76,82,86),pod=(118,124,128),missile=(92,98,100)),wear=.7,dark=.8),120)
# ================================================================= Ka-32
@heli("ka32","Ка-32А11 пожарный","Ka-32A11 water bomber",4.55,7.95,mass=11000,ix=6.8e4,iy=6.4e4,iz=1.7e4,cg=1.95,low=3.92,top=5.12,blades=3,coax=1,retracts=0,vFwd=68,vSide=24,vBack=18,climb=12.5,accel=3.6,agile=.95,yawRate=1.4,wheels=(-2.6,1.78,1.0),
      hull=[(0,1.4,-4.3),(0,.62,-3.2),(0,.52,1),(0,1.5,6.2),(0,3.6,6.8),(-1.8,1.0,0),(1.8,1.0,0),(0,3.0,-2)],names=("water","none","none"),kinds=(3,4,10),max=(100,0,0),crate=(0,0,0),gunEvery=1,gunArc=(.1,.1,.1),gun=(0,.40,.2),eye=(-.50,2.26,-3.18),sight=(0,.60,-3.6),rockets=[(1.4,1.0,0)],missiles=[(1.4,1.0,0)],seats=[(.50,2.26,-3.18)]+[(sg*.78,1.77,-1.0+i*.60) for i in range(4) for sg in(-1,1)],troops=0,slide=.90,side=-1.74,box=(1.25,-1.4,1.3,-4.4,7.2),soft=.95,flares=0,camera=19,loud=1.05,tone=.94,exit=(-2.2,0,-2.6),water=1)
def ka32(k):
    begin(k); m=k["mast"]; B=Body([(0,.32),(.3,.78),(.8,1.02),(1.5,1.10),(5.6,1.10),(6.8,.90),(8.4,.52),(10.4,.30)],[(0,1.66),(.3,2.02),(.8,2.42),(1.5,2.64),(5.8,2.64),(7.2,2.52),(8.8,2.36),(10.4,2.30)],[(0,1.20),(.3,.84),(.8,.62),(1.5,.52),(5.4,.52),(6.8,.86),(8.4,1.42),(10.4,1.80)],mid=.5,eu=3.4,el=3.4,n=40)
    ribs("body",B,(0,.12,.3,.55,.8,1.15,1.5,2.2,3,3.8,4.6,5.4,6,6.8,7.6,8.4,9.4,10.4)); part("windows")
    for a,b in((5.0,9.7),(10.3,15.0)): pane(B,.36,1.12,a,b)
    for a,b in((1.4,4.4),(15.6,18.6)): pane(B,.58,1.62,a,b)
    for a,b in((-6.0,-2.6),(22.6,26.0)): pane(B,.26,.80,a,b)
    winq(B,3.60,4.15,1.56,2.12); winq(B,4.50,5.05,1.56,2.12); room(B,.98,.64,2.42,2.24,5.7,(2.38,3.24,.68,2.12,[(2.54,3.08,1.46,1.98)]),rows=(3.55,4.15,4.75,5.35))
    hump([(1.9,.42,3.02),(2.3,.70,3.34),(3.4,.82,3.46),(5.0,.80,3.44),(6.2,.56,3.12),(7.4,.20,2.58)],2.56); intake(.40,3.0,1.98,.30); [exhaust((sg*.66,3.08,5.2),(sg*1.04,3.10,5.85),.21,.23) for sg in(-1,1)]
    lathe("body",[(3.44,.46),(3.60,.34),(3.74,.24)],"dark",22,"y"); part("mast",Pt(0,3.6,m),(0,1,0)); lathe("mast",[(3.62,.20),(3.8,.17),(4.4,.16),(4.98,.14)],"steel",18,"y"); rotor(k["r"],3,.48,.95,hr=.36)
    for sg,d in((-1,"l"),(1,"r")):
        n="gear_"+d; part(n,Pt(sg*1.1,1.0,5.4)); cyl(n,Pt(sg*1.08,.64,5.1),Pt(sg*1.78,.42,5.55),.06,"skin",12); cyl(n,Pt(sg*1.08,.68,6.0),Pt(sg*1.78,.42,5.55),.05,"skin",12); cyl(n,Pt(sg*1.12,2.0,5.35),Pt(sg*1.76,.52,5.55),.06,"chrome",12); part("wheel_"+d,Pt(sg*1.84,.40,5.55)); M.wheel("wheel_"+d,sg*1.88,5.55,.40,.14)
        plane("body",[(Pt(sg*1.34,1.55+h,8.95+.42*h),Pt(sg*1.34,1.55+h,10.75+.10*h),.09) for h in(0,.55,1.1,1.65)],"fin"); lathe("body",[(4.15-m,.002),(4.22-m,.22),(5.05-m,.22),(5.12-m,.002)],"skin",18,"z",(sg*1.22,.84,0))
    plane("body",[(Pt(x,2.12,9.25),Pt(x,2.12,10.45),.10) for x in(-1.34,0,1.34)],"fin")
    n=part("gear_nose",Pt(0,.8,1.95)); w=part("wheel_nose",Pt(0,.30,1.95)); [ (cyl(n,Pt(sg*.66,.72,1.95),Pt(sg*.70,.30,1.95),.05,"chrome",12),M.wheel(w,sg*.76,1.95,.30,.10)) for sg in(-1,1)]
    prism("body",[(3.2-m,.56),(3.35-m,.22),(5.6-m,.22),(5.85-m,.56)],-.82,.82,"orange"); [box("body",Pt(0,.215,s),(.70,.012,.10),"dark") for s in(3.8,4.5,5.2)]; cyl("body",Pt(.66,.40,3.4),Pt(.92,.36,2.6),.05,"dark",10)
    part("ball",Pt(0,.60,.95),(0,1,0)); M.blob("ball",(0,.54,.92),(.14,.14,.14),"dark",18,10); quad("ball",Pt(-.08,.60,.78),Pt(.08,.60,.78),Pt(.08,.48,.78),Pt(-.08,.48,.78),"lens",(0,0,-1)); part("gun",Pt(0,.40,m),(1,0,0)); box("gun",Pt(0,.30,m),(.05,.05,.05),"dark"); lights(1.16,1.9,2.0)
    MK=J.Marks(); MK.add(J.text("СПАСЕНИЕ",(24,44,110)),"side",(6.45,1.52),1.55,parts=("body",)); MK.add(J.text("RA-31100",(24,44,110)),"side",(8.0,1.98),1.5,parts=("body",)); MK.add(J.text("ПОЖАРНЫЙ",(240,240,236)),"side",(3.6,2.98),1.9,parts=("body",))
    def camo(X,Y,Z,Ny,p,kd): c=np.where((Y>2.30)[...,None],np.array((206,44,30.)),np.array((234,236,236.))); b=np.abs(Y-2.24-.02*Z)<.07; c=np.where(b[...,None],np.array((24,64,150.)),c); return np.where((Y<.86)[...,None],np.array((206,44,30.)),c)
    M.finish("ka32",mix((206,44,30),(234,236,236),k["r"],32,lines=tuple(np.arange(.9,10,.95)),butts=(.7,1.3),fin_lines=(2.1,2.7),camo=camo,marks=MK,flat=dict(glass=(62,82,92),frame=(210,212,212),orange=(222,110,30),floor=(110,114,116),holdw=(206,210,208),bench=(40,70,120)),wear=.45,dark=.85),120)
# ================================================================= UH-1
@heli("uh1","UH-1D «Хьюи»","UH-1D Huey",4.35,7.32,mass=4300,ix=2.4e4,iy=2.3e4,iz=5.4e3,cg=1.40,low=3.62,top=3.62,blades=2,retracts=0,vFwd=61,vSide=20,vBack=15,climb=8.5,accel=3.6,agile=1.0,yawRate=1.5,drag=1.1,wheels=(-2.1,1.28,1.05),
      hull=[(0,1.15,-4.1),(0,.62,-3),(0,.52,1),(0,1.5,7),(0,3.5,8.4),(-1.4,1.2,0),(1.4,1.2,0),(0,2.6,-1.8)],tail=(-.42,3.35,8.05),tailGear=5.0,names=("minigun","hydra","tow"),kinds=(2,4,5),max=(1200,38,6),crate=(400,10,2),gunEvery=1,gunSpread=.0055,barrel=.9,gunArc=(.5,.9,.16),podArc=(.05,.38,.09),
      gun=(1.55,.92,-1.2),eye=(-.55,1.94,-2.55),sight=(0,.72,-3.9),rockets=[(1.62,1.02,-.7)],missiles=[(1.98,1.10,-.7),(1.98,.88,-.7),(2.18,1.0,-.7)],seats=[(.55,1.94,-2.55)]+[(sg*.80,1.73,-1.25+i*.55) for i in range(3) for sg in(-1,1)],troops=6,side=-.80,open=1,box=(1.25,-.92,1.1,-4.2,8.6),soft=1.15,flares=6,camera=17,loud=1.1,tone=.88,exit=(-2.1,0,-2.2))
def uh1(k):
    begin(k); m=k["mast"]; B=Body([(0,.22),(.3,.60),(.8,.96),(1.5,1.18),(2.4,1.24),(4.9,1.24),(5.8,.92),(6.8,.46),(8.4,.30),(11.6,.18)],[(0,1.22),(.3,1.44),(.8,1.66),(1.2,1.86),(1.9,2.24),(2.7,2.36),(5.0,2.36),(6,2.16),(7,1.96),(9,1.86),(11.6,1.86)],[(0,.98),(.3,.76),(.8,.62),(1.5,.54),(2.4,.50),(5.0,.50),(5.9,.72),(6.8,1.08),(8.4,1.32),(11.6,1.54)],mid=.46,eu=3.0,el=3.2,n=40)
    ribs("body",B,(0,.12,.3,.55,.8,1.05,1.35,1.65,2,2.4,3,3.7,4.4,4.9,5.4,5.9,6.4,6.9,7.6,8.6,9.8,11,11.6)); part("windows")
    for a,b in((5.0,9.8),(10.2,15.0)): pane(B,1.02,1.86,a,b)
    for a,b in((1.4,4.5),(15.5,18.6)): pane(B,1.42,2.10,a,b)
    for a,b in((-6.2,-2.6),(22.6,26.2)): pane(B,.36,1.02,a,b)
    [box("body",Pt(sg*1.245,1.32,1.25),(.012,.64,.016),"dark") for sg in(-1,1)]; room(B,1.08,.60,2.22,2.60,4.86,(2.72,4.36,.64,2.06,[(2.86,3.46,1.36,1.94),(3.62,4.22,1.36,1.94)]),rows=(3.10,3.65,4.20),shift=1.66)
    hump([(2.7,.36,2.62),(3.1,.52,2.90),(4.2,.58,3.0),(5.2,.50,2.88),(5.9,.32,2.62)],2.28); [(box("body",Pt(sg*.55,2.60,3.42),(.075,.15,.34),"skin",bev=.03),quad("body",Pt(sg*.55-.06,2.47,3.075),Pt(sg*.55+.06,2.47,3.075),Pt(sg*.55+.06,2.72,3.075),Pt(sg*.55-.06,2.72,3.075),"bore",(0,0,-1))) for sg in(-1,1)]; lathe("body",[(5.7-m,.24),(6.5-m,.21),(6.7-m,.20),(6.7-m,.17)],"burnt",20,"z",(0,2.52,0)); lathe("body",[(6.66-m,.17),(6.4-m,.002)],"bore",18,"z",(0,2.52,0),(0,0,1))
    lathe("body",[(2.96,.34),(3.10,.22),(3.22,.14)],"dark",20,"y"); mastof(3.10,3.54,.10); rotor(k["r"],2,.55,.62,hr=.20); cyl("hub",(0,.10,-1.35),(0,.10,1.35),.030,"steel",8); [M.blob("hub",(0,.10,sg*1.38+m),(.07,.07,.12),"steel",10,6) for sg in(-1,1)]; skids(1.28,1.75,5.75,.075,(2.6,4.9),.62)
    for sg,d in((-1,"l"),(1,"r")):
        cyl("body",Pt(sg*1.18,1.30,3.65),Pt(sg*2.05,1.28,3.65),.05,"dark",10); n=part("stores_"+d,Pt(sg*1.7,1.28,3.65),(1,0,0)); box(n,Pt(sg*1.62,1.22,3.65),(.04,.09,.30),"dark",bev=.02); rocketpod(n,sg*1.62,1.0,2.85,4.45,.20,((.0,1,0),(.08,7,0),(.15,11,.2)),tail=.85)
        for i,(x,y) in enumerate(((1.98,1.10),(1.98,.88),(2.18,1.0))): tubes(part("hf_%d"%(i*2+(sg<0)),Pt(sg*1.7,1.28,3.65)),[(sg*x,y)],2.95,4.30,.085)
    [(cyl("body",Pt(sg*1.18,.64,4.16),Pt(sg*1.26,1.24,4.10),.022,"dark",8),box("body",Pt(sg*1.27,1.30,4.10),(.045,.06,.20),"dark",rot((0,1,0),-sg*28),.02),cyl("body",Pt(sg*1.34,1.31,3.96),Pt(sg*1.60,1.27,3.46),.016,"steel",8),box("body",Pt(sg*1.20,1.19,4.12),(.05,.07,.08),"skin",bev=.01)) for sg in(-1,1)]; part("gun",Pt(1.55,.92,3.2),(1,0,0)); box("gun",Pt(1.55,.92,3.25),(.07,.07,.22),"steel",bev=.02); [cyl("gun",Pt(1.55+math.cos(a)*.032,.92+math.sin(a)*.032,3.05),Pt(1.55+math.cos(a)*.032,.92+math.sin(a)*.032,2.35),.010,"steel",6) for a in np.linspace(0,2*math.pi,7)[:-1]]; cyl("body",Pt(1.2,.80,3.3),Pt(1.55,.90,3.3),.035,"dark",8)
    fin_([(1.75,10.6,12.0,.14),(2.4,11.2,12.35,.12),(3.1,11.9,12.7,.09),(3.6,12.3,12.9,.07)]); fin_([(1.55,11.0,12.0,.08),(1.10,11.4,12.0,.05)]); tailplane([(.08,0,9.6,10.3,.09),(1.35,0,9.75,10.25,.05)],1.62); cyl("body",Pt(0,3.35,12.4),Pt(-.36,3.35,12.4),.06,"steel",12); M.blob("body",(-.02,3.35,12.38),(.09,.11,.20),"fin",12,7); tailrotor(Pt(-.42,3.35,12.4),1.28,(0,180),.22,sg=-1,hubr=.09); cyl("body",Pt(0,1.55,11.5),Pt(0,1.02,12.35),.022,"dark",8); part("ball",Pt(0,.72,.42),(0,1,0)); M.blob("ball",(0,.66,.42),(.12,.12,.12),"dark",16,9); quad("ball",Pt(-.07,.72,.30),Pt(.07,.72,.30),Pt(.07,.61,.30),Pt(-.07,.61,.30),"lens",(0,0,-1)); lights(1.27,2.1,2.4)
    MK=J.Marks(); MK.add(J.text("UNITED STATES ARMY",(236,236,230)),"side",(8.6,1.62),2.3,parts=("body",)); MK.add(J.text("17",(232,196,60)),"side",(1.15,1.2),.34,parts=("body",)); MK.add(J.monolith((236,236,230)),"side",(3.0,.88),.40,parts=("body",))
    M.finish("uh1",mix((86,96,58),(80,88,56),k["r"],11,lines=tuple(np.arange(.9,11.6,.95)),butts=(.7,1.2),fin_lines=(2.2,2.9),marks=MK,flat=dict(glass=(66,84,84),frame=(52,58,40),pod=(74,82,56),floor=(74,78,70),holdw=(126,132,108),bench=(128,52,40)),wear=.9,dark=.75),120)
# ==================================================================== output
def java():
    f=lambda v:("%.6g"%v); v3=lambda t:"new V3(%s)"%", ".join(f(x) for x in t); A_=lambda a:"new double[]{%s}"%", ".join(f(x) for x in a); I_=lambda a:"new int[]{%s}"%", ".join(str(x) for x in a); PR=lambda a:"pair(%s)"%", ".join(map(v3,a))
    o=["package com.monolith.f35b.physics;\n","import static com.monolith.f35b.physics.HeliModel.pair;\n","/** Helicopters of the second hundred. Written by tools/h_helis.py together with the meshes: change the table there, not here. */","final class HeliMore {","    static HeliModel.Spec[] all() {","        HeliModel.Spec k; java.util.List<HeliModel.Spec> l = new java.util.ArrayList<>();"]
    for id,(k,_) in H_.items():
        l=['k = new HeliModel.Spec("%s");'%id]+["k.%s = %s;"%(q,f(k[q])) for q in("mass","ix","iy","iz","cg","r","low","top","vFwd","vSide","vBack","climb","sink","accel","agile","yawRate","drag","tailGear","gunSpread","barrel","ramp","turn","slide","side","soft","radar","camera","loud","tone","tandem") if q in k]+["k.%s = %d;"%(q,k[q]) for q in("blades","gunEvery","troops","flares") if q in k]
        l+=["k.%s = true;"%q for q in("coax","clockwise","longbow","water","open") if k.get(q)]+(["k.retracts = false;"] if not k.get("retracts",1) else [])+["k.wheels(new V3(0, 0, %s), %s, %s).hull(%s);"%(f(k["wheels"][0]),f(k["wheels"][1]),f(k["wheels"][2]),", ".join(f(x) for p in k["hull"] for x in p))]
        l+=["k.%s = %s;"%(q,v3(k[q])) for q in("tail","gun","eye","sight","exit") if q in k]+["k.%s = %s;"%(q,A_(k[q])) for q in("gunArc","podArc","box") if q in k]+["k.%s = %s;"%(q,I_(k[q])) for q in("kinds","max","crate")]+['k.names = new String[]{%s};'%", ".join('"%s"'%n for n in k["names"]),"k.rockets = %s;"%PR(k["rockets"]),"k.missiles = %s;"%PR(k["missiles"]),"k.seats = new V3[]{%s};"%", ".join(map(v3,k["seats"])),"l.add(k);"]
        o.append("        "+" ".join(l))
    o+=["        return l.toArray(new HeliModel.Spec[0]);","    }","    private HeliMore() { }","}"]; Rz=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/"); open(Rz+"java/com/monolith/f35b/physics/HeliMore.java","w").write("\n".join(o)+"\n"); AS=Rz+"resources/assets/monolith_f35b/"
    for q in("ru","en"):
        p=AS+"lang/%s.json"%{"ru":"ru_ru","en":"en_us"}[q]; d=json.load(open(p))
        for id,(k,_) in H_.items():
            for w in("entity","item"): d["%s.monolith_f35b.%s"%(w,id)]=k[q]
        for a,ru,en in(("ataka","Атака: %s","Ataka: %s"),("minigun","Миниган 7,62: %s","7.62 minigun: %s"),("gun20","20 мм: %s","20 mm: %s"),("tow","TOW: %s","TOW: %s"),("water","Вода %s%%","Water %s%%"),("none","",""),("shturm","Штурм: %s","Shturm: %s"),("stinger","Стингер: %s","Stinger: %s"),("ingwe","Ингве: %s","Ingwe: %s")): d.setdefault("hud.monolith_f35b."+a,ru if q=="ru" else en)
        json.dump(d,open(p,"w"),ensure_ascii=False,indent=2)
    for id in H_: json.dump({"model":{"type":"minecraft:model","model":"monolith_f35b:item/"+id}},open(AS+"items/%s.json"%id,"w"),indent=2); json.dump({"parent":"minecraft:item/generated","textures":{"layer0":"monolith_f35b:item/"+id}},open(AS+"models/item/%s.json"%id,"w"),indent=2)
    json.dump(list(H_),open(os.path.join(os.path.dirname(os.path.abspath(__file__)),"h_helis.json"),"w")); print(len(H_),"helicopters")
if __name__=="__main__":
    if sys.argv[1]=="java": java()
    elif sys.argv[1]=="list": print(*H_)
    else:
        i=sys.argv[1]; k,f=H_[i]; f(k)
        if CUT: C=list(CUT); sys.argv=sys.argv[:1]; from gen_cabins import clip; clip(i,boxes=C)
