# -*- coding: utf-8 -*-
"""MONOLITH assembly shop: a frame with a crane, two welding robots, a turntable, cabinets and a console; and the six parts that are made in it.
y up from the floor, the operator stands at +z. python3 gen_factory_mesh.py"""
from helilib import *
import helilib as L
FL={**L.FLAT,"frame":(58,64,70),"robot":(226,120,28),"dark":(34,37,40),"steel":(150,154,156),"cab":(196,200,196),"screen":(70,220,150),"lamp":(255,176,40),"red":(188,44,34),"blue":(44,88,160),"hose":(24,25,27),"brass":(196,160,74),"olive":(84,92,66),"alu":(196,202,208),"board":(24,96,62),"chip":(22,24,26),"gold":(222,184,70),"white":(226,228,224),"copper":(190,110,66)}
def beam(p,a,b,w=.075,kind="frame"):
    """An I-beam along one axis."""
    a,b=V3(a),V3(b); d=b-a; ax=int(np.argmax(np.abs(d))); c=(a+b)/2; h=[w,w,w]; h[ax]=abs(d[ax])/2; u,v=[i for i in range(3) if i!=ax]
    e=list(h); e[u]=w*.16; box(p,tuple(c),tuple(e),kind)
    for s in (-1,1): f=list(h); f[v]=w*.16; q=list(c); q[v]+=s*w*.84; box(p,tuple(q),tuple(f),kind)
def shop():
    setup(0.0); M.TEX=2048; part("body"); B="body"
    box(B,(0,.07,0),(2.3,.07,1.7),"floor",bev=.02); box(B,(0,.075,1.695),(2.28,.055,.012),"hazard"); [box(B,(s*2.295,.075,0),(.012,.055,1.68),"hazard") for s in (-1,1)]
    X,Z,T=2.14,1.52,2.72
    for sx in (-1,1):
        for sz in (-1,1):
            beam(B,(sx*X,.14,sz*Z),(sx*X,T,sz*Z)); box(B,(sx*X,.17,sz*Z),(.15,.03,.15),"steel",bev=.01); [cyl(B,(sx*X+a*.11,.19,sz*Z+b*.11),(sx*X+a*.11,.225,sz*Z+b*.11),.018,"steel",6) for a in (-1,1) for b in (-1,1)]
        beam(B,(sx*X,T,-Z),(sx*X,T,Z))
        [(cyl(B,(sx*X,T-.55,sz*Z),(sx*X,T-.04,sz*(Z-.5)),.03,"frame",8),cyl(B,(sx*X,T-.55,sz*Z),(sx*(X-.5),T-.04,sz*Z),.03,"frame",8)) for sz in (-1,1)]
    for sz in (-1,1): beam(B,(-X,T,sz*Z),(X,T,sz*Z)); box(B,(0,T-.10,sz*1.30),(X-.08,.045,.035),"steel",bev=.008)
    G=part("glow"); box(G,(0,T+.02,Z+.11),(1.05,.15,.03),"sign",bev=.01)
    for s in np.linspace(-1.6,1.6,5): box(G,(s,T-.03,-Z+.24),(.30,.018,.05),"light")
    part(B)
    # the wall behind: cabinets, pipes, vents
    for i,(x,w,h) in enumerate(((-1.55,.42,1.9),(-.66,.40,2.2),(.20,.40,2.2),(1.04,.38,1.7),(1.72,.24,2.05))):
        box(B,(x,.14+h/2,-1.36),(w-.012,h/2,.17),"cab",bev=.02); box(B,(x+w*.72,.14+h*.52,-1.18),(.012,.07,.012),"dark")
        for k in range(5): box(B,(x,.32+k*.035,-1.186),(w*.62,.008,.006),"dark")
        if i in (1,2): box(B,(x,1.86,-1.185),(w*.66,.17,.008),"gauge"); [cyl(B,(x-w*.5+q*w*.33,1.55,-1.19),(x-w*.5+q*w*.33,1.55,-1.165),.026,("red","green","lampy","steel")[q%4] if q else "red",12) for q in range(4)]
    for i,(y,c) in enumerate(((2.42,"copper"),(2.50,"blue"),(2.58,"steel"))): cyl(B,(-2.0,y,-1.42),(2.0,y,-1.42),.028,c,12); [cyl(B,(x,y,-1.42),(x,y,-1.50),.05,"steel",10) for x in (-1.2,.6,1.8)]
    for x in (-1.55,1.04): lathe(B,[(-.02,.17),(.03,.17),(.03,.14),(-.01,.13),(-.01,.02)],"dark",24,"z",(x,1.72 if x<0 else 1.5,-1.18),(0,0,1))
    # gas bottles, a tool board, a barrel, the tray on which the finished thing comes out
    for i,c in enumerate(("blue","red","white")):
        z=-.62+i*.24; lathe(B,[(.14,.085),(.95,.085),(1.05,.05),(1.10,.03),(1.18,.03)],c,18,"y",(-2.0,0,z)); cyl(B,(-2.0,1.18,z),(-1.93,1.18,z),.018,"brass",8)
    box(B,(-1.98,.72,-.38),(.012,.02,.40),"steel"); lathe(B,[(.14,.20),(.74,.20)],"red",24,"y",(1.92,0,-.86)); lathe(B,[(.74,.20),(.74,.01)],"dark",24,"y",(1.92,0,-.86),(0,1,0)); [lathe(B,[(y-.012,.20),(y,.212),(y+.012,.20)],"red",24,"y",(1.92,0,-.86)) for y in (.34,.54)]
    box(B,(-1.35,.32,1.38),(.62,.03,.26),"steel",bev=.01); [cyl(B,(-1.35+s*.55,.14,1.38+t*.2),(-1.35+s*.55,.30,1.38+t*.2),.022,"frame",8) for s in (-1,1) for t in (-1,1)]; [cyl(B,(-1.90+k*.11,.352,1.14),(-1.90+k*.11,.352,1.62),.026,"alu",10) for k in range(11)]
    # console
    box(B,(1.62,.50,1.30),(.30,.36,.14),"cab",bev=.03); a=[(1.30,.84,1.50),(1.94,.84,1.50),(1.94,1.12,1.22),(1.30,1.12,1.22)]; quad(B,*a,"dark",(0,1,1)); quad(B,(1.30,.84,1.50),(1.30,1.12,1.22),(1.30,.84,1.16),(1.30,.84,1.30),"cab",(-1,0,0)); quad(B,(1.94,.84,1.50),(1.94,1.12,1.22),(1.94,.84,1.16),(1.94,.84,1.30),"cab",(1,0,0)); quad(B,(1.30,.84,1.16),(1.94,.84,1.16),(1.94,1.12,1.22),(1.30,1.12,1.22),"cab",(0,0,-1))
    P=lambda u,v,o=.006:(1.30+.64*u,.84+.28*v+o,1.50-.28*v+o)
    for i in range(7): c=P(.12+i*.127,.14); cyl(B,c,(c[0],c[1]+.016,c[2]+.016),.02,("red","green","lampy","white","white","blue","lampy")[i],10)
    n=part("screen"); quad(n,P(.08,.30),P(.92,.30),P(.92,.92),P(.08,.92),"display",(0,1,1)); quad(n,(-.93,1.70,-1.174),(-.40,1.70,-1.174),(-.40,2.02,-1.174),(-.93,2.02,-1.174),"display",(0,0,1)); quad(n,(-.06,1.70,-1.174),(.46,1.70,-1.174),(.46,2.02,-1.174),(-.06,2.02,-1.174),"display",(0,0,1))
    part(B); cyl(B,(2.02,.14,1.40),(2.02,2.0,1.40),.022,"frame",10); [lathe(B,[(2.0+i*.10,.045),(2.09+i*.10,.045)],c,16,"y",(2.02,0,1.40)) for i,c in enumerate(("green","lampy"))]
    n=part("lamp"); lathe(n,[(2.20,.048),(2.27,.048),(2.30,.03),(2.31,.002)],"red",16,"y",(2.02,0,1.40))
    # turntable
    part(B); lathe(B,[(.14,1.32),(.20,1.32),(.20,1.24)],"steel",48,"y",(0,0,-.05)); n=part("table",(0,.2,-.05),(0,1,0)); lathe(n,[(.16,1.22),(.28,1.22),(.30,1.20),(.30,.02)],"plate",48,"y",(0,0,-.05)); [box(n,(math.cos(t)*1.21,.225,math.sin(t)*1.21-.05),(.03,.022,.03),"light") for t in np.linspace(0,2*math.pi,13)[:-1]]
    # crane
    n=part("trolley",(0,2.6,0)); box(n,(0,2.60,0),(.16,.055,1.34),"robot",bev=.015); box(n,(0,2.50,-.05),(.20,.10,.22),"robot",bev=.02); cyl(n,(-.21,2.50,-.05),(.21,2.50,-.05),.075,"dark",16); [cyl(n,(sx*.12,2.60,sz*1.30),(sx*.12,2.60,sz*1.37),.05,"steel",14) for sx in (-1,1) for sz in (-1,1)]
    n=part("hook",(0,2.45,-.05)); [cyl(n,(s*.05,2.42,-.05),(s*.05,2.10,-.05),.007,"steel",6) for s in (-1,1)]; box(n,(0,2.06,-.05),(.085,.055,.05),"lampy",bev=.012)
    q=[(0,2.0),(0,1.95),(.045,1.915),(.055,1.87),(.02,1.835),(-.03,1.85),(-.045,1.885)]; [cyl(n,(q[i][0],q[i][1],-.05),(q[i+1][0],q[i+1][1],-.05),.014,"steel",8) for i in range(6)]
    # robots: a turning foot, an upper arm that stands straight, a forearm that points at the table, a torch
    for d,sx,z in (("a",-1,.30),("b",1,-.42)):
        x=sx*1.62; f=-sx; part(B); lathe(B,[(.14,.24),(.24,.24),(.26,.20)],"frame",28,"y",(x,0,z)); n=part("arm0"+d,(x,.26,z),(0,1,0)); lathe(n,[(.26,.20),(.40,.19),(.46,.15),(.46,.01)],"robot",28,"y",(x,0,z)); [box(n,(x,.56,z+s*.115),(.10,.14,.03),"robot",bev=.02) for s in (-1,1)]; cyl(n,(x,.64,z-.17),(x,.64,z+.17),.085,"dark",20)
        n=part("arm1"+d,(x,.64,z),(0,0,1)); [box(n,(x,.97,z+s*.045),(.065,.36,.028),"robot",bev=.02) for s in (-1,1)]; lathe(n,[(-.085,.11),(.085,.11)],"robot",22,"z",(x,.64,z)); lathe(n,[(-.085,.10),(.085,.10)],"robot",22,"z",(x,1.34,z)); cyl(n,(x,1.34,z-.11),(x,1.34,z+.11),.06,"dark",18); cyl(n,(x-f*.09,.74,z),(x-f*.09,1.24,z),.022,"hose",8); cyl(n,(x+f*.075,.78,z),(x+f*.075,1.10,z),.03,"steel",10)
        n=part("arm2"+d,(x,1.34,z),(0,0,1)); box(n,(x+f*.05,1.34,z),(.15,.085,.075),"robot",bev=.025); cyl(n,(x+f*.18,1.34,z),(x+f*.66,1.34,z),.055,"robot",18,.040); cyl(n,(x-f*.10,1.34,z),(x-f*.20,1.34,z),.07,"dark",18); cyl(n,(x+f*.05,1.44,z),(x+f*.55,1.42,z),.018,"hose",8)
        n=part("arm3"+d,(x+f*.66,1.34,z),(0,0,1)); lathe(n,[(-.05,.05),(.05,.05)],"dark",16,"z",(x+f*.66,1.34,z)); cyl(n,(x+f*.66,1.34,z),(x+f*.80,1.34,z),.032,"steel",14); cyl(n,(x+f*.80,1.34,z),(x+f*.92,1.34,z),.022,"copper",12,.010)
    w=waves(41); sg=label("МОНОЛИТ")
    def paint(g,k,X,Y,Z,ax,Ny,U,V,px):
        r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); gr=r.normal(0,1,X.shape)[...,None]; F=lambda c:np.ones(X.shape+(3,))*np.array(c,float); d=np.clip(w(X*2,Y*2,Z*2,0,14,1)*.5+.5,0,1)[...,None]
        if k=="hazard": s=((np.where(np.abs(X)>2.27,Z,X)+Y)*6)%1; return np.where((s<.5)[...,None],F((232,178,30)),F((26,27,28)))*(1-.16*d)+gr*2
        if k=="floor":
            c=F((92,97,100))*(1-.18*d); q=(((X*9+Z*9)%1)<.16)&(((X*9-Z*9)%1)>.2); c=np.where((q&(Ny>.5))[...,None],c*1.22,c); return c+gr*2
        if k=="plate": q=np.hypot(X,Z+.05); c=F((120,126,130))*(1-.14*d); ln=(np.abs(q%.24)<.012)|((np.abs(np.sin(np.arctan2(Z+.05,X)*6))<.012/np.maximum(q,.1))); return np.where((ln&(Ny>.5))[...,None],c*.6,c)+gr*2
        if k=="light": return F((250,248,226))
        if k=="lampy": return F(FL["lamp"])+gr
        if k=="green": return F((60,190,90))+gr
        if k=="sign":
            u,v=(X+.72)/1.44,1-(Y-(T+.02-.105))/.21; c=F((22,25,28)); c=stamp(c,u,v,(Z>Z.max()-.02)&(u>0)&(u<1)&(v>0)&(v<1),sg,(240,150,40)); return c
        if k=="display":
            u=U-U.min(); v=V-V.min(); u=u/max(1e-6,u.max()); v=v/max(1e-6,v.max()); c=F((8,30,24)); c=np.where((((u*12)%1<.06)|((v*7)%1<.09))[...,None],F((16,62,48)),c); y=.5+.28*np.sin(u*17)*np.exp(-((u-.5)*2.2)**2); c=np.where((np.abs(v-y)<.035)[...,None],F((110,255,170)),c); return np.where(((v>.80)&(u<.55)&((u*26)%1<.7))[...,None],F((240,170,60)),c)
        if k=="gauge": return F((16,18,20))+gr
        if k=="cab": c=F(FL["cab"])*(1-.12*d); return np.where((np.abs(Y-.14)<.10)[...,None],c*.7,c)+gr*1.5
        if k=="robot": c=F(FL["robot"])*(1-.12*d); return c+gr*1.5
        return F(FL.get(k,(120,120,120)))*(1-.12*d)*(1+.02*w(X,Y,Z,9,20,2))[...,None]+gr*1.6
    M.finish("factory",paint,300)
def one(name,build,paint=None):
    M.GRIDS.clear(); PARTS.clear(); setup(0.0); M.TEX=512; part("body"); build("body"); w=waves(3)
    def P(g,k,X,Y,Z,ax,Ny,U,V,px):
        r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); gr=r.normal(0,1,X.shape)[...,None]; c=np.ones(X.shape+(3,))*np.array(FL.get(k,(120,120,120)),float)
        if k=="olive": c=np.where((((X+Z)*3%1)<.03)[...,None],c*.8,c)
        return c*(1-.14*np.clip(w(X*2,Y*2,Z*2,0,14,1)*.5+.5,0,1))[...,None]+gr*2
    M.finish(name,paint or P,220)
def steel(B):
    for i in range(3): box(B,(.05*i,.06+i*.125,-.04*i),(.62,.05,.46),"olive",bev=.02); [cyl(B,(.05*i+a*.52,.10+i*.125,-.04*i+b*.36),(.05*i+a*.52,.125+i*.125,-.04*i+b*.36),.035,"dark",10) for a in (-1,1) for b in (-1,1)]
    for q in (-.3,0,.3): box(B,(.1+q,.405,-.08),(.11,.045,.30),"olive",bev=.025)
def alloy(B):
    for i in range(3): box(B,(0,.04+i*.05,0),(.62,.018,.46),"alu",bev=.004)
    for s,y,z in ((0,.32,-.20),(0,.32,.20),(0,.62,0)): lathe(B,[(-.6,.17),(.6,.17)],"alu",28,"x",(0,y,z)); [lathe(B,[(e*.6,.17),(e*.6,.05)],"steel",28,"x",(0,y,z),(e,0,0)) for e in (-1,1)]; [lathe(B,[(e*.3-.02,.175),(e*.3+.02,.175)],"blue",28,"x",(0,y,z)) for e in (-1,1)]
def engine(B):
    box(B,(0,.34,0),(.52,.20,.24),"steel",bev=.04); box(B,(0,.12,0),(.44,.08,.17),"dark",bev=.03)
    for s in (-1,1):
        for i in range(4): cyl(B,(-.36+i*.24,.48,s*.10),(-.36+i*.24,.72,s*.30),.10,"steel",16); cyl(B,(-.36+i*.24,.72,s*.30),(-.36+i*.24,.78,s*.35),.085,"red",16); cyl(B,(-.36+i*.24,.52,s*.28),(-.36+i*.24,.44,s*.44),.035,"copper",10)
        cyl(B,(-.44,.43,s*.44),(.50,.43,s*.44),.055,"copper",14)
    cyl(B,(-.5,.70,0),(.44,.70,0),.07,"alu",16); lathe(B,[(.52,.20),(.62,.20),(.62,.02)],"dark",24,"x",(0,.34,0)); [cyl(B,(-.52,y,z),(-.60,y,z),r,"dark",18) for y,z,r in ((.34,0,.13),(.56,.15,.07),(.56,-.15,.07))]
def board(B):
    box(B,(0,.05,0),(.60,.025,.44),"board",bev=.006); box(B,(-.12,.11,.02),(.17,.04,.17),"chip",bev=.01); box(B,(-.12,.155,.02),(.10,.012,.10),"alu")
    for i in range(4): box(B,(.24+i*.085,.13,-.10),(.022,.07,.24),"chip"); box(B,(.24+i*.085,.085,-.10),(.024,.012,.24),"gold")
    for i in range(5): cyl(B,(-.48+i*.11,.07,.34),(-.48+i*.11,.21,.34),.042,"blue",14)
    for i in range(12): box(B,(-.55+i*.1,.052,-.44),(.03,.012,.03),"gold")
    for i in range(6): box(B,(.12+(i%3)*.15,.085,.24+(i//3)*.12),(.045,.015,.03),"chip"); box(B,(-.44,.085,-.30+i*.1),(.05,.012,.018),"gold")
def gun(B):
    box(B,(-.42,.30,0),(.24,.19,.19),"olive",bev=.03); box(B,(-.70,.30,0),(.07,.15,.15),"steel",bev=.02); cyl(B,(-.2,.30,0),(.42,.30,0),.12,"olive",24,.10); cyl(B,(.42,.30,0),(1.02,.30,0),.085,"steel",22,.075); lathe(B,[(1.0,.075),(1.0,.12),(1.18,.12),(1.18,.075)],"dark",22,"x",(0,.30,0)); lathe(B,[(1.18,.075),(1.18,.01)],"dark",22,"x",(0,.30,0),(1,0,0)); lathe(B,[(.36,.14),(.62,.14)],"dark",22,"x",(0,.30,0))
    for s in (-1,1): cyl(B,(-.5,.46,s*.12),(.1,.46,s*.12),.045,"steel",14)
    box(B,(-.3,.06,0),(.36,.05,.24),"dark",bev=.02)
def rocket(B):
    for y,z in ((.18,-.20),(.18,.20),(.50,0)):
        cyl(B,(-.62,y,z),(.52,y,z),.125,"white",24); lathe(B,[(.52,.125),(.70,.10),(.84,.05),(.90,.005)],"red",24,"x",(0,y,z)); lathe(B,[(-.62,.10),(-.74,.13),(-.74,.09)],"dark",24,"x",(0,y,z)); lathe(B,[(.30,.128),(.36,.128)],"lamp",24,"x",(0,y,z))
        for t in range(4): a=t*math.pi/2+math.pi/4; box(B,(-.50,y+math.sin(a)*.17,z+math.cos(a)*.17),(.11,.012+abs(math.sin(a))*.05,.012+abs(math.cos(a))*.05),"dark")
if __name__=="__main__":
    shop()
    for n,f in (("part_steel",steel),("part_alloy",alloy),("part_engine",engine),("part_board",board),("part_gun",gun),("part_rocket",rocket)): one(n,f)
