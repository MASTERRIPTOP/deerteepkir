# -*- coding: utf-8 -*-
"""The rocket of the cosmodrome, «Монолит-1», in METRES: y up from the top of the pad, thirty high. Every section is a part of its own, for it is put
together section by section: eng (engines and the tail), s1 (first stage), b0..b3 (boosters, which fall away), s2 (second stage), sat_eye, sat_link,
sat_rod (what it carries), fair0, fair1 (the nose, two halves). sats: the three satellites once more, opened, as they fly.
python3 gen_space_mesh.py && python3 pixel.py -o .. rocket sats"""
from helilib import *
import helilib as L
FL={**L.FLAT,"white":(226,228,226),"black":(30,32,36),"orange":(232,112,28),"steel":(150,154,156),"dark":(38,41,45),"bell":(92,74,62),"bore":(18,17,17),"alu":(198,202,206),"gold":(222,170,58),"cell":(24,38,86),"lamp":(255,176,40),"red":(190,40,32),"truss":(120,126,130),"frost":(238,242,246),"lens":(40,96,140),"tung":(86,90,98)}
Ry=lambda a:(math.cos(a),math.sin(a))
def bell(p,x,y,z,r,h,k="bell"):
    """An engine: a bell that opens downward from y."""
    lathe(p,[(y,r*.30),(y-h*.18,r*.34),(y-h*.45,r*.62),(y-h*.8,r*.90),(y-h,r)],k,18,"y",(x,0,z)); lathe(p,[(y-h,r),(y-h+.02,r*.90),(y-h*.8,r*.80),(y-h*.35,r*.42),(y-h*.10,r*.14),(y-h*.08,.002)],"bore",18,"y",(x,0,z),"in"); lathe(p,[(y+.30,r*.26),(y-.02,r*.32)],"steel",14,"y",(x,0,z))
def rings(p,ys,r,k="steel",w=.05,x=0,z=0): [lathe(p,[(y-w,r),(y-w*.6,r+.03),(y+w*.6,r+.03),(y+w,r)],k,28,"y",(x,0,z)) for y in ys]
def pipe(p,a,b,y0,y1,r=.07,k="steel"): cyl(p,(a[0],y0,a[1]),(b[0],y1,b[1]),r,k,8)
R1,R2,RF=1.45,1.30,1.62
def eng():
    p=part("eng"); lathe(p,[(1.7,R1*.96),(1.9,R1),(3.1,R1)],"black",36,"y"); lathe(p,[(1.7,R1*.96),(1.72,.002)],"dark",36,"y",(0,0,0),(0,-1,0)); bell(p,0,1.72,0,.62,1.5)
    for i in range(4): c,s=Ry(math.pi/4+i*math.pi/2); bell(p,c*.92,1.72,s*.92,.34,.9)
    rings(p,(3.02,),R1); [box(p,(c*R1*1.0,2.4,s*R1*1.0),(.10,.5,.10),"steel",rot((0,1,0),-math.degrees(math.atan2(s,c))),.02) for c,s in (Ry(i*math.pi/2) for i in range(4))]
def s1():
    p=part("s1"); lathe(p,[(3.1,R1),(14.6,R1),(15.0,R2+.02)],"stage",40,"y"); rings(p,(3.2,6.9,10.6,14.5),R1)
    for a in (.5,.5+math.pi): c,s=Ry(a); cyl(p,(c*(R1+.08),3.4,s*(R1+.08)),(c*(R1+.08),14.2,s*(R1+.08)),.085,"white",10); [box(p,(c*(R1+.06),y,s*(R1+.06)),(.13,.05,.13),"steel",rot((0,1,0),-math.degrees(a))) for y in np.linspace(4,13.8,7)]
def booster(i):
    a=math.pi/4+i*math.pi/2; c,s=Ry(a); D=R1+.80; x,z=c*D,s*D; p=part("b%d"%i,(x,8,z),(0,1,0)); lathe(p,[(1.55,.80),(1.75,.86),(6.2,.80),(9.6,.62),(11.6,.34),(12.4,.10),(12.5,.002)],"boost",26,"y",(x,0,z)); lathe(p,[(1.55,.80),(1.57,.002)],"dark",26,"y",(x,0,z),(0,-1,0)); bell(p,x,1.57,z,.44,1.15)
    [bell(p,x+q[0]*.52,1.57,z+q[1]*.52,.16,.5) for q in (Ry(a+.8),Ry(a-.8))]; rings(p,(1.9,6.2,9.6),.0); [lathe(p,[(y-.05,r),(y,r+.035),(y+.05,r)],"steel",24,"y",(x,0,z)) for y,r in ((1.9,.86),(4.0,.832),(6.2,.80),(8.0,.71),(9.6,.62))]
    n=V3((-s,0,c)); f=V3((x,0,z))+V3((c,0,s))*.80; q=[tuple(f+V3((0,1.6,0))),tuple(f+V3((c*.75,1.45,s*.75))),tuple(f+V3((c*.75,2.3,s*.75))),tuple(f+V3((0,3.6,0)))]; [quad(p,*[tuple(V3(v)+n*u*.05) for v in q],"black",tuple(n*u)) for u in (1,-1)]; quad(p,tuple(V3(q[1])-n*.05),tuple(V3(q[1])+n*.05),tuple(V3(q[2])+n*.05),tuple(V3(q[2])-n*.05),"orange",(c,0,s))
    [cyl(p,(x-c*.55,y,z-s*.55),(x-c*1.05,y+.25,z-s*1.05),.07,"steel",8) for y in (2.6,10.6)]
def s2():
    p=part("s2"); lathe(p,[(15.9,R2),(22.3,R2)],"stage2",40,"y"); rings(p,(16.0,19.1,22.2),R2); bell(p,0,15.9,0,.5,.8); lathe(p,[(15.9,R2),(15.88,.002)],"dark",36,"y",(0,0,0),(0,-1,0))
    n=12
    for i in range(n): a0,a1=2*math.pi*i/n,2*math.pi*(i+1)/n; A,B=Ry(a0),Ry(a1); cyl(p,(A[0]*R2,15.02,A[1]*R2),(B[0]*R2,15.88,B[1]*R2),.045,"truss",6); cyl(p,(B[0]*R2,15.02,B[1]*R2),(A[0]*R2,15.88,A[1]*R2),.045,"truss",6)
    rings(p,(15.05,),R2,"steel"); lathe(p,[(22.3,R2),(22.9,RF),(23.05,RF)],"black",40,"y"); lathe(p,[(23.05,RF),(23.06,.002)],"alu",36,"y",(0,0,0),(0,1,0)); lathe(p,[(23.06,.5),(23.5,.42)],"truss",20,"y"); c,s=Ry(.5); cyl(p,(c*(R2+.07),16.1,s*(R2+.07)),(c*(R2+.07),22.1,s*(R2+.07)),.07,"white",10)
def fair():
    pr=[(23.05,RF),(26.9,RF),(28.0,RF*.90),(28.9,RF*.68),(29.55,RF*.40),(29.95,RF*.13),(30.05,.002)]
    for h in (0,1):
        p=part("fair%d"%h,(0,23.05,0),(0,0,1)); a0=math.pi/2+h*math.pi; A=np.linspace(a0,a0+math.pi,21); grid(p,[[(math.cos(t)*r,y,math.sin(t)*r) for t in A] for y,r in pr],kind="fair",out=(math.cos(a0+math.pi/2),.2,math.sin(a0+math.pi/2))); grid(p,[[(math.cos(t)*(r-.05 if r>.1 else r),y-.03,math.sin(t)*(r-.05 if r>.1 else r)) for t in A] for y,r in pr],kind="alu",out=(-math.cos(a0+math.pi/2),-.2,-math.sin(a0+math.pi/2)))
        for e in (0,-1): t=A[e]; grid(p,[[(math.cos(t)*r,y,math.sin(t)*r),(math.cos(t)*max(0,r-.05),y-.03,math.sin(t)*max(0,r-.05))] for y,r in pr],kind="steel",out=(-math.cos(a0+math.pi/2),0,-math.sin(a0+math.pi/2)))
def body(p,y,w,h,k="gold"): box(p,(0,y,0),(w,h,w),k,bev=.04); [box(p,(sx*w*.98,y,sz*w*.98),(.03,h*1.02,.03),"alu") for sx in (-1,1) for sz in (-1,1)]
def dish(p,c,r,d=(0,1,0)):
    ax={(0,1,0):"y",(1,0,0):"x",(0,0,1):"z"}[d]; c=np.array(c,float); i="xyz".index(ax); o=c[i]; q=[(o,.05),(o+.10*r,r*.45),(o+.28*r,r*.8),(o+.46*r,r)]; e=c.copy(); e[i]=0; lathe(p,q,"white",24,ax,tuple(e)); lathe(p,[(a+.015,max(.002,b-.01)) for a,b in q],"alu",24,ax,tuple(e),"in"); t=c+np.array(d)*r*.75; cyl(p,tuple(c),tuple(t),.02,"steel",6); box(p,tuple(t),(.05,.05,.05),"orange")
def eye(p,open_=False,y=24.6):
    body(p,y,.55,.62); lathe(p,[(y+.62,.40),(y+1.55,.40),(y+1.62,.44),(y+1.75,.44)],"black",26,"y"); lathe(p,[(y+1.75,.44),(y+1.74,.36),(y+1.35,.34),(y+1.34,.002)],"lens",26,"y",(0,0,0),"in"); cyl(p,(.42,y+.2,.55),(.42,y+.2,.80),.05,"steel",8); dish(p,(-.2,y-.1,.60),.30,(0,0,1)); wings(p,y,1.15 if not open_ else 3.4,.52,open_)
def link(p,open_=False,y=24.6): body(p,y,.62,.70,"white"); dish(p,(0,y+.72,0),.78); [dish(p,(sx*.30,y+.1,.66),.26,(0,0,1)) for sx in (-1,1)]; [cyl(p,(sx*.45,y+.7,-.45),(sx*.45,y+1.7,-.45),.025,"steel",6) for sx in (-1,1)]; wings(p,y,1.2 if not open_ else 4.2,.6,open_)
def rod(p,open_=False,y=24.5):
    lathe(p,[(y-.6,.62),(y+.5,.62),(y+.58,.55)],"dark",26,"y"); lathe(p,[(y+.58,.55),(y+.585,.002)],"steel",26,"y",(0,0,0),(0,1,0)); n=6
    for i in range(n): c,s=Ry(i*2*math.pi/n); lathe(p,[(y+.4,.13),(y+2.2,.13),(y+2.75,.05),(y+2.95,.002)],"tung",14,"y",(c*.36,0,s*.36)); lathe(p,[(y+.9,.135),(y+1.0,.135)],"orange",14,"y",(c*.36,0,s*.36))
    rings(p,(y-.4,y+.2),.62,"orange"); wings(p,y-.1,1.1 if not open_ else 3.0,.42,open_,.62)
def wings(p,y,w,h,open_,x0=.58):
    """Cells: folded against the sides, or spread."""
    for sx in (-1,1):
        if not open_: [box(p,(sx*(x0+.06+i*.05),y,0),(.018,h,.50),"cell") for i in range(3)]
        else: cyl(p,(sx*x0,y,0),(sx*(x0+.5),y,0),.04,"steel",8); [box(p,(sx*(x0+.5+(i+.5)*(w-.5)/3),y,0),((w-.5)/6-.03,h,.02),"cell") for i in range(3)]
W=waves(29); NAME=label("МОНОЛИТ-1")
def paint(g,k,X,Y,Z,ax,Ny,U,V,px):
    r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); gr=r.normal(0,1,X.shape)[...,None]; F=lambda c:np.ones(X.shape+(3,))*np.array(c,float); d=np.clip(W(X,Y,Z,0,14,1)*.5+.5,0,1)[...,None]; A=np.arctan2(Z,X)
    if k in("stage","stage2","boost","fair"):
        c=F(FL["white"])*(1-.10*d); ln=(np.abs((Y*1.25)%1-.5)>.485); c=np.where(ln[...,None],c*.86,c)
        if k=="stage": q=(Y<4.6)|(Y>13.4); chk=((np.floor((A+math.pi)/(math.pi/4))+np.floor(Y/1.2))%2<1); c=np.where((q&chk)[...,None],F(FL["black"]),c); c=np.where(((Y>12.6)&(Y<13.0))[...,None],F(FL["orange"]),c); c=c+(F(FL["frost"])-c)*(np.clip((W(X*3,Y*2,Z*3,3,17,1)+.2),0,1)*np.exp(-((Y-8.2)/2.6)**2)*.6)[...,None]
        if k=="stage2": c=np.where(((Y>16.2)&(Y<16.9))[...,None],F(FL["orange"]),c); c=np.where((Y>21.6)[...,None],F(FL["black"]),c)
        if k=="boost": c=np.where((Y<3.1)[...,None],F(FL["black"]),c); c=np.where(((Y>9.9)&(Y<10.3))[...,None],F(FL["orange"]),c); c=np.where((Y>11.4)[...,None],F(FL["black"]),c)
        if k=="fair": c=np.where((Y>28.9)[...,None],F(FL["orange"]),c); c=np.where(((Y>23.1)&(Y<23.5))[...,None],F(FL["black"]),c)
        if k in("stage","fair"):                                             # the name runs down the side, twice
            y0,y1=(5.0,12.4) if k=="stage" else (24.0,27.0)
            if k=="stage":
                for a0 in (math.pi/2,-math.pi/2): t=(np.mod(A-a0+math.pi,2*math.pi)-math.pi)*R1; c=stamp(c,(y1-Y)/(y1-y0),(t+.45)/.9,np.abs(t)<.5,NAME,(26,28,32))
        return c+gr*1.6
    if k=="cell": c=F(FL["cell"]); return np.where((((Y*7)%1<.10)|(((Z if abs(X).max()-abs(X).min()<.06 else X)*7)%1<.10))[...,None],F((92,108,150)),c)+gr
    if k=="gold": return F(FL["gold"])*(1-.30*np.clip(W(X*6,Y*6,Z*6,2,20,2)*.5+.5,0,1))[...,None]+gr*2
    if k=="bell": return F(FL["bell"])*(1.15-.35*np.clip((Y%1.6)/1.6,0,1))[...,None]+gr*2
    if k=="lens": return F(FL["lens"])*(.7+.8*np.clip(1-V,0,1))[...,None]
    return F(FL.get(k,(120,120,120)))*(1-.12*d)+gr*1.6
def one(key,f):
    M.GRIDS.clear(); PARTS.clear(); setup(0.0); M.TEX=4096 if key=="rocket" else 2048; f(); M.finish(key,paint,200)
def rocket(): eng(); s1(); [booster(i) for i in range(4)]; s2(); eye(part("sat_eye")); link(part("sat_link")); rod(part("sat_rod")); fair()
def sats(): eye(part("eye"),True,0); link(part("link"),True,0); rod(part("rod"),True,0)
if __name__=="__main__": one("rocket",rocket); one("sats",sats)
