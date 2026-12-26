# -*- coding: utf-8 -*-
"""MONOLITH ekranoplan "Lun" (project 903), in METRES and in full size: 73.8 long, 44 across, 19 high. y = height above the keel."""
from helilib import *
import helilib as L
setup(34.0)
B=Body([(0,.10),(1,.75),(3,1.45),(6,2.05),(12,2.55),(20,2.75),(46,2.75),(54,2.25),(62,1.45),(68,.80),(71,.30)],
       [(0,5.55),(1,6.15),(3,6.85),(6,7.40),(10,7.85),(16,8.10),(48,8.10),(56,7.90),(64,7.65),(71,7.30)],
       [(0,5.25),(1,4.20),(3,2.75),(6,1.45),(11,.45),(18,.05),(24,0),(37,0),(37.4,.55),(46,1.30),(54,2.55),(62,4.30),(68,5.70),(71,6.90)],
       mid=lambda s:.42+.10*min(1,s/12),eu=lambda s:2.5+1.2*min(1,s/14),el=lambda s:1.9-.35*min(1,s/10)+.5*max(0,min(1,(s-46)/14)),n=40)
part("body"); SS=[0,.3,.7,1.2,2,3,4.2,5.5,7,9,11.5,14.5,18,22,26,30,34,37,37.4,41,45,49,53,57,61,65,68,70,71]
grid("body",[B.rib(s) for s in SS],True,"skin",den=1.25); caps("body",B.rib(0),"skin"); caps("body",B.rib(71),"skin",(0,0,1))
for sg in (-1,1):                                                      # spray rails and the keel line of the planing bottom
    for q,s0,s1 in ((.55,5,36.5),(.85,8,36.5)):
        ss=np.linspace(s0,s1,12); f=lambda s:B.W(s)*q; yb=lambda s:min(p[1] for p in B.rib(s) if abs(abs(p[0])-f(s))<.35)
        grid("body",[[Pt(sg*f(s),yb(s)+.02,s),Pt(sg*(f(s)+.22),yb(s)-.02,s)] for s in ss],kind="keel",out=(0,-1,0)); grid("body",[[Pt(sg*(f(s)+.22),yb(s)-.02,s),Pt(sg*(f(s)+.10),yb(s)+.22,s)] for s in ss],kind="keel",out=(sg,.5,0))
# ---------------------------------------------------------------- flight deck
w=S=smooth([(4.6,.75),(5.2,1.15),(6.2,1.45),(7.5,1.58),(9.5,1.55),(11.5,1.15),(12.8,.50)]); sill=smooth([(4.6,7.05),(6,7.25),(8,7.45),(12.8,7.85)]); top=smooth([(4.6,7.55),(5.2,8.10),(6.0,8.72),(7.0,9.20),(8.5,9.38),(10.5,9.10),(12.8,8.05)])
part("cab"); dome("cab",[4.6,4.9,5.2,5.6,6.0,6.5,7.0],w,sill,top,"glass",3.2); dome("cab",[7.0,7.7,8.5,9.5,10.5,11.5,12.2,12.8],w,sill,top,"skin",3.2,out=(0,1,.1))
for s in (4.62,5.75,6.95): dome("cab",[s,s+.10],w,sill,top,"frame",3.2,o=.02,out=(0,1,0))
for a,b in ((0,.02),(.98,1),(.24,.262),(.738,.76),(.488,.512)): dome("cab",[4.6,4.9,5.2,5.6,6.0,6.5,7.0],w,sill,top,"frame",3.2,n=2,o=.02,t0=a,t1=b,out=(0,1,-.1))
q=[Pt(math.copysign(abs(math.cos(t))**(2/3.2),math.cos(t))*w(4.6),sill(4.6)+abs(math.sin(t))**(2/3.2)*(top(4.6)-sill(4.6)),4.6) for t in np.linspace(0,math.pi,17)]; grid("cab",[q,[Pt(p[0]*.9,7.0,4.5) for p in q]],kind="glass",out=(0,.3,-1))
part("seat"); box("seat",Pt(0,7.62,8.4),(1.35,.04,1.6),"dark"); box("seat",Pt(0,8.02,6.55),(1.15,.24,.18),"dark",bev=.06)
for x in (-.86,-.44,0,.44,.86): quad("seat",Pt(x-.17,8.18,6.735),Pt(x+.17,8.18,6.735),Pt(x+.17,7.88,6.735),Pt(x-.17,7.88,6.735),"screen",(0,0,1))
quad("seat",Pt(-1.4,7.6,9.9),Pt(1.4,7.6,9.9),Pt(1.3,9.0,9.9),Pt(-1.3,9.0,9.9),"dark",(0,0,-1)); box("seat",Pt(0,7.85,7.6),(.16,.22,.55),"dark",bev=.03)
for k in range(4): cyl("seat",Pt(-.10+k*.066,8.05,7.45),Pt(-.10+k*.066,8.22,7.38),.018,"yellow",6)
for x,n in ((-.72,"pilot_l"),(.72,"pilot_r")): seat("seat",x,8.55,7.95); crew(n,x,8.55,7.95)
# ---------------------------------------------------------------- eight engines on the front pylon, nozzles that bend down
for sg,d in ((-1,"l"),(1,"r")):
    plane("body",[(Pt(sg*x,y,11.4+.10*x),Pt(sg*x,y-.10,16.9+.02*x),1.9) for x,y in ((1.6,8.05),(4,8.45),(7,8.80),(10.4,9.05))])
    n=part("noz_"+d,Pt(sg*6.7,9.75,16.6),(1,0,0))
    for i in range(4):
        x=sg*(3.75+1.86*i); y=9.62+.09*i; z=lambda s:s-34
        lathe("body",[(z(9.55),.78),(z(9.45),.86),(z(9.55),.93),(z(10.4),.97),(z(12.5),.97),(z(14.6),.92),(z(16.5),.76)],"cowl",28,"z",(x,y,0)); lathe("body",[(z(9.55),.78),(z(10.1),.74)],"dark",28,"z",(x,y,0),"in"); lathe("body",[(z(10.08),.74),(z(10.06),.24)],"fan",28,"z",(x,y,0),(0,0,-1)); lathe("body",[(z(10.06),.24),(z(9.80),.15),(z(9.66),.002)],"steel",16,"z",(x,y,0))
        for u in (9.9,13.4): lathe("body",[(z(u),.975),(z(u+.07),.985),(z(u+.14),.975)],"dark",28,"z",(x,y,0))
        lathe(n,[(z(16.35),.80),(z(16.9),.76),(z(17.9),.66)],"burnt",24,"z",(x,y,0)); lathe(n,[(z(17.9),.66),(z(17.3),.60),(z(17.0),.54)],"bore",24,"z",(x,y,0),"in"); lathe(n,[(z(17.05),.55),(z(17.05),.002)],"bore",20,"z",(x,y,0),(0,0,1)); box("body",Pt(x,y-.72,14.0),(.16,.34,1.9),"skin",bev=.05)
# ---------------------------------------------------------------- the wing it is all about: short, thick, closed by floats at the tips
FW=(0,.02,.06,.14,.28,.45,.62,.78); FF=(.785,.86,.93,1)
def wing(p,rows,fs,kind="wing"):
    for u in (1,-1): grid(p,[[(sgx,y+(yy-y)*f+u*(t*M.T(f)*.5+.01),a+(b-a)*f-34) for f in fs] for sgx,y,yy,a,b,t in rows],out=(0,u,0),kind=kind,den=.9)
    e=lambda f:[[(sgx,y+(yy-y)*f+u*(t*M.T(f)*.5+.01),a+(b-a)*f-34) for sgx,y,yy,a,b,t in rows] for u in (1,-1)]
    grid(p,e(fs[0]),out=(0,0,-1),kind=kind); grid(p,e(fs[-1]),out=(0,0,1),kind=kind)
for sg,d in ((-1,"l"),(1,"r")):
    rows=[(sg*x,2.55+.035*x,2.05+.035*x,25.2+.16*x,44.0-.07*x,4.6-.10*x) for x in (2.0,6,11,16,20.6)]
    wing("body",rows,FW); part("flap_"+d,Pt(sg*11,2.75,40.0),(1,0,0)); wing("flap_"+d,[r for r in rows],FF)
    fl=[(27.2,.05,3.3,3.45),(28.4,.34,1.7,4.0),(31,.55,.85,4.35),(35,.60,.60,4.45),(40,.52,.95,4.25),(43.5,.30,1.7,3.85),(45.2,.05,2.8,3.3)]
    grid("body",[[Pt(sg*21.0+math.copysign(abs(math.cos(t))**.8,math.cos(t))*a,(lo+hi)/2+math.sin(t)*(hi-lo)/2*(1 if math.sin(t)>0 else 1),s) for t in np.linspace(0,2*math.pi,25)[:-1]] for s,a,lo,hi in fl],True,"skin")
    M.blob("body",(sg*21.62,3.6,31.5),(.09,.12,.22),"navl" if sg<0 else "navr",10,6)
    # tailplane high above the spray
    H=lambda x:(Pt(sg*x,17.75+.10*x,63.6+.52*x),Pt(sg*x,17.65+.10*x,71.4+.20*x))
    xs=(.2,4,8.5,13.2); r2=[(sg*x,17.75+.10*x,17.60+.10*x,63.6+.52*x,71.4+.20*x,2.3-.09*x) for x in xs]; wing("body",r2,(0,.02,.06,.14,.28,.45,.70)); part("elev_"+d,Pt(sg*6,18.25,70.0),(1,0,0)); wing("elev_"+d,r2,(.705,.80,.90,1))
rows=[(7.2+h,56.8+.62*h,70.6+.10*h,3.2-.10*h) for h in (0,3,6,9,10.9)]
def finp(p,fs):
    for u in (1,-1): grid(p,[[(u*(t*M.T(f)*.5+.01),y,a+(b-a)*f-34) for f in fs] for y,a,b,t in rows],out=(u,0,0),kind="fin")
    for f,o in ((fs[0],(0,0,-1)),(fs[-1],(0,0,1))): grid(p,[[(u*(t*M.T(f)*.5+.01),y,a+(b-a)*f-34) for y,a,b,t in rows] for u in (1,-1)],out=o,kind="fin")
finp("body",(0,.02,.06,.14,.28,.45,.74)); part("rudder",Pt(0,12,67.2),(0,1,.02)); finp("rudder",(.735,.83,.92,1))
oval("body",0,[(61.0,0,17.85,.06,.06),(61.3,0,17.85,.42,.42),(62.3,0,17.85,.66,.66),(66,0,17.85,.70,.62),(71,0,17.85,.40,.36),(73.6,0,17.85,.04,.04)],"radome")
# ---------------------------------------------------------------- six containers with Moskits
A=math.radians(17); ax=V3((0,math.sin(A),-math.cos(A)))
for k,s in enumerate((24.0,36.5,49.0)):
    for sg in (1,-1):
        i=k*2+(sg<0); c=V3(Pt(sg*1.12,10.55,s)); a=c+ax*5.1; b=c-ax*5.1; cyl("body",tuple(b),tuple(a),.98,"tube2",26,cap=False); cyl("body",tuple(b),tuple(b+ax*.01),.98,"dark",26); cyl("body",tuple(a-ax*.02),tuple(a-ax*2.4),.90,"bore",26,cap=False); cyl("body",tuple(a-ax*2.4),tuple(a-ax*2.41),.90,"bore",26)
        for q in (-4.9,-2.4,0,2.4,4.8): cyl("body",tuple(c+ax*(q-.09)),tuple(c+ax*(q+.09)),1.05,"dark",26)
        up=np.cross((1,0,0),ax); up=up*np.sign(up[1]); n=part("lid_%d"%i,tuple(a+up*1.0),(1,0,0)); cyl(n,tuple(a),tuple(a+ax*.16),1.02,"cap2",26); cyl(n,tuple(a+ax*.15),tuple(a+ax*.24),.60,"cap2",20)
        n=part("msl_%d"%i,tuple(a)); u=lambda q:a-ax*q; cyl(n,tuple(u(1.6)),tuple(u(1.0)),.40,"white",18,cap=False); cyl(n,tuple(u(1.0)),tuple(u(.55)),.40,"red",18,r2=.22,cap=False); cyl(n,tuple(u(.55)),tuple(u(.25)),.22,"red",18,r2=.03)
    for q,h in ((-3.4,1),(3.0,1)):
        z=s-34+q*-math.cos(A)*-1; yy=10.55-math.tan(A)*(z-(s-34)); box("body",(0,(8.0+yy)/2-.2,z),(1.7,max(.15,(yy-8.0)/2),.22),"skin",bev=.04)
    box("body",Pt(0,8.12,s),(1.9,.12,5.2),"skin",bev=.06)
# ---------------------------------------------------------------- turrets with 23 mm twins, masts, hatches
def turret(p,x,y,s,back):
    part("tur_"+p,Pt(x,y,s),(0,1,0)); lathe("tur_"+p,[(y-.45,.72),(y-.05,.72),(y+.22,.55),(y+.34,.25),(y+.35,.002)],"cowl",22,"y",(x,0,s-34)); part("gun_"+p,Pt(x,y,s),(1,0,0)); g=1 if back else -1
    box("gun_"+p,Pt(x,y,s+g*.55),(.26,.16,.30),"dark",bev=.03)
    for q in (-.13,.13): cyl("gun_"+p,Pt(x+q,y,s+g*.6),Pt(x+q,y,s+g*2.0),.045,"steel",10); cyl("gun_"+p,Pt(x+q,y,s+g*2.0),Pt(x+q,y,s+g*2.25),.065,"dark",10)
turret("f",0,8.62,15.4,False); lathe("body",[(7.9,.85),(8.2,.80)],"dark",22,"y",(0,0,15.4-34)); turret("t",0,7.72,71.4,True); box("body",Pt(0,7.15,71.1),(.42,.20,.70),"skin",bev=.05)
cyl("body",Pt(0,9.2,11.2),Pt(0,11.6,11.4),.09,"steel",10); box("body",Pt(0,11.1,11.35),(.55,.03,.03),"steel"); lathe("body",[(11.55,.10),(11.6,.42),(11.8,.42),(11.86,.10)],"radome",20,"y",(0,0,11.4-34)); cyl("body",Pt(.8,8.9,11),Pt(.8,12.6,11.6),.025,"dark",6)
for sg in (-1,1):
    for s in (20,29.5,42.5,55): cyl("body",Pt(sg*1.9,8.0,s),Pt(sg*1.9,8.9,s),.03,"steel",6)
    cyl("body",Pt(sg*1.9,8.88,20),Pt(sg*1.9,8.88,55),.02,"steel",6)

wave=waves(903); GREY,LIGHT,RED=np.array((150,158,160.)),np.array((178,184,184.)),np.array((118,46,38.)); MONO,NUM=label("МОНОЛИТ"),label("903")
FL={**L.FLAT,"cowl":(158,164,164),"fan":(44,46,48),"tube2":(134,142,144),"cap2":(172,60,44),"white":(222,222,214),"keel":(118,46,38),"red":(186,40,30),"radome":(196,198,192),"frame":(120,128,130),"dark":(48,52,55)}
def painter(g,k,X,Y,Z,ax_,Ny,U,V,px):
    r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); grain=r.normal(0,1,X.shape)[...,None]; pt=g["part"]
    if k in("skin","wing","fin"):
        e=np.clip(wave(X*.3,Y*.3,Z*.3,0,8,.8)*.5+.5,0,1)[...,None]; c=GREY*(1-e*.5)+LIGHT*e*.5; side=np.abs(Ny)<.8
        if k=="wing": c=np.where((Ny<-.2)[...,None],c*.80,c)
        lvl=2.55+.03*np.sin(Z*3)
        if k=="skin": b=np.clip((lvl-Y)*9,0,1)[...,None]; c=c*(1-b)+RED*b; c=np.where((np.abs(Y-lvl-.16)<.10)[...,None]&(ax_<21.7)[...,None],np.array((226,228,222.)),c)
        ln=np.zeros(X.shape,bool)
        for z in np.arange(3.5,72,3.1): ln|=np.abs(Z-z)<px*1.1
        if k=="wing":
            for x in np.arange(4,21,2.8): ln|=np.abs(ax_-x)<px*1.1
        if k=="skin":
            for y in (4.1,5.7,7.1): ln|=(np.abs(Y-y)<px)&side
        c=np.where(ln[...,None],c*.72,c); sd=np.where(X>0,-1,1)
        if pt=="body" and k=="skin":
            ok=(ax_>.6)&(ax_<3.2)&side
            c=stamp(c,(sd*(Z-31.0)+6.5)/13,(6.95-Y)/1.75,ok&(Z>24)&(Z<38),MONO,(44,58,84)); c=stamp(c,(sd*(Z-14.6)+1.3)/2.6,(6.6-Y)/1.2,ok&(Z>13)&(Z<16.2),NUM,(44,58,84))
            for z in np.arange(18.5,55,2.4): c=np.where((ok&(np.hypot(Z-z,Y-7.45)<.20))[...,None],np.array((30,42,50.)),c); c=np.where((ok&(np.abs(np.hypot(Z-z,Y-7.45)-.24)<.05))[...,None],c*.6,c)     # portholes
            for z in (10.6,57.5): q=rrect(Z,Y,z-.45,z+.45,4.6,6.5,.15); c=np.where((ok&(np.abs(q)<.045))[...,None],c*.5,c)
            s=np.clip((Z-16)/3,0,1)*np.clip(1-(Z-18)/16,0,1)*np.clip((ax_-1.4)*2,0,1)*np.clip((Y-6.8),0,1); c=c*(1-.28*s[...,None])                      # soot under the exhausts
        if k=="fin": c=star(c,Z-66.2,Y-12.2,ax_<2,1.0)
        c=c*(1+.035*wave(X,Y,Z,12,24,1.4))[...,None]; run=np.clip(wave(X*6,Y*.4,Z*6,2,12,1.),0,2)*np.clip((5-Y)/4,0,1); c=c+(np.array((116,92,72.))-c)*np.clip(run*.16,0,.4)[...,None]*(k=="skin")   # rust streaks
        return c+grain*1.5
    if k=="fan": q=np.arctan2(Y-np.round((Y-9.75)/9)*0-9.75,X); 
    return plain(k,g,X,Y,Z,U,V,wave,grain,1,FL)
if __name__=="__main__": M.finish("lun",painter,96)
