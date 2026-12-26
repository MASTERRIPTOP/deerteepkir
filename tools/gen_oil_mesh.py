# -*- coding: utf-8 -*-
"""Oil: a pump jack, a small refinery with a filling hose, and the canisters. y up from the floor, the operator stands at +z. python3 gen_oil_mesh.py"""
from gen_factory_mesh import *
import gen_factory_mesh as G_
FL.update(yellow=(226,172,34),green=(56,140,74),tank=(206,210,206),rust=(120,74,50),black=(30,31,33),gravel=(112,108,100),flame=(255,170,60),kred=(178,48,38),kblue=(48,92,166),kgreen=(62,132,72),kgrey=(118,122,122),korange=(214,120,30))
def write(im_t,h=96): return label(im_t,h)
def finish(name,marks=(),tex=1024,den=220):
    M.TEX=tex; w=waves(7); L=[(m,label(m[1])) for m in marks]
    def P(g,k,X,Y,Z,ax,Ny,U,V,px):
        r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); gr=r.normal(0,1,X.shape)[...,None]; c=np.ones(X.shape+(3,))*np.array(FL.get(k,(120,120,120)),float)
        c=c*(1-.20*np.clip(w(X*1.3,Y*1.3,Z*1.3,0,14,1)*.5+.5,0,1))[...,None]; low=np.clip((.5-Y)/.5,0,1)[...,None]*.35 if name in("pumpjack","refinery") else 0; c=c*(1-low)+np.array((92,82,66.))*low if name in("pumpjack","refinery") and k not in("black","gravel") else c
        if k=="hazard": s=((X+Y+Z)*5)%1; c=np.where((s<.5)[...,None],np.array((232,178,30.)),np.array((26,27,28.)))
        for (part_,tx,face,cx,cy,wd,ht,col,kk),im in L:
            if g["part"]!=part_ or k!=kk: continue
            if face=="z": u,v,ok=(X-cx)/wd+.5,.5-(Y-cy)/ht,Z>1.0
            elif face=="x": s=np.where(X>0,-1,1); u,v,ok=s*(Z-cx)/wd+.5,.5-(Y-cy)/ht,np.abs(Ny)<.8
            c=stamp(c,u,v,ok&(u>0)&(u<1)&(v>0)&(v<1),im,col)
        return c+gr*1.7
    M.finish(name,P,den)
def new(): M.GRIDS.clear(); PARTS.clear(); setup(0.0); part("body")
def pump():
    new(); B="body"; box(B,(0,.08,.35),(.95,.08,2.55),"gravel",bev=.03)
    for s in (-1,1): beam(B,(s*.55,.24,-2.0),(s*.55,.24,2.75),.09,"frame")
    for z in (-1.9,-.5,.9,2.6): beam(B,(-.55,.24,z),(.55,.24,z),.08,"frame")
    for s in (-1,1):                                       # the post
        cyl(B,(s*.55,.3,-.75),(s*.13,3.02,0),.065,"yellow",12); cyl(B,(s*.55,.3,.75),(s*.13,3.02,0),.065,"yellow",12)
        for t in (.28,.55): cyl(B,(s*(.55-.42*t),.3+2.72*t,-.75*(1-t)),(s*(.55-.42*t),.3+2.72*t,.75*(1-t)),.035,"yellow",8)
    for t in (.28,.55): cyl(B,(-(.55-.42*t),.3+2.72*t,-.75*(1-t)),(.55-.42*t,.3+2.72*t,-.75*(1-t)),.03,"yellow",8)
    [cyl(B,(.60-.05*0-.42*t,.3+2.72*t,.78*(1-t)),(.42-.42*t+.0,.3+2.72*t,.78*(1-t)),.014,"steel",6) for t in np.linspace(.05,.9,9)]
    box(B,(0,3.05,0),(.22,.05,.12),"frame",bev=.01); cyl(B,(-.24,3.14,0),(.24,3.14,0),.075,"steel",16)
    box(B,(0,.62,1.75),(.22,.34,.34),"dark",bev=.04); cyl(B,(-.46,1.12,1.75),(.46,1.12,1.75),.07,"steel",16); box(B,(0,1.05,1.75),(.24,.16,.24),"dark",bev=.04)      # gearbox
    lathe(B,[(-.26,.20),(.26,.20)],"green",24,"z",(0,.62,2.45)); [lathe(B,[(z-.01,.205),(z,.225),(z+.01,.205)],"green",24,"z",(0,.62,2.45)) for z in np.linspace(-.2,.2,7)]; lathe(B,[(-.26,.20),(-.30,.10),(-.30,.01)],"dark",24,"z",(0,.62,2.45),(0,0,-1)); lathe(B,[(.26,.20),(.30,.10),(.30,.01)],"dark",24,"z",(0,.62,2.45),(0,0,1)); box(B,(0,.38,2.45),(.24,.07,.26),"frame",bev=.02)
    box(B,(.62,.80,2.55),(.12,.34,.16),"cab",bev=.02); box(B,(.745,.90,2.55),(.008,.12,.10),"screen"); cyl(B,(.62,.3,2.55),(.62,.5,2.55),.03,"steel",8)
    lathe(B,[(.0,.20),(.34,.20),(.34,.13),(.62,.13),(.62,.19),(.70,.19),(.70,.10),(1.02,.10),(1.02,.15),(1.10,.15),(1.10,.03)],"kred",24,"y",(0,0,-2.15)); cyl(B,(0,.86,-2.15),(.62,.86,-2.15),.055,"kred",14); cyl(B,(.62,.86,-2.15),(.62,.20,-2.15),.055,"kred",14); cyl(B,(.62,.20,-2.15),(.62,.20,2.0),.05,"black",12)
    lathe(B,[(-.02,.14),(.0,.155),(.02,.14),(0,.125),(-.02,.14)],"yellow",18,"x",(-.30,.86,-2.15)); cyl(B,(-.1,.86,-2.15),(-.30,.86,-2.15),.04,"kred",12)
    O=(0,3.14,0); n=part("beam",O,(1,0,0)); beam(n,(0,3.30,-2.0),(0,3.30,1.98),.12,"yellow"); box(n,(0,3.16,0),(.14,.08,.22),"frame",bev=.02); cyl(n,(-.42,3.14,1.90),(.42,3.14,1.90),.05,"steel",14); box(n,(0,3.20,1.90),(.08,.08,.10),"frame",bev=.01)
    A=np.linspace(-.47,.47,13); R=2.15+.02; prof=[(3.14+math.sin(a)*R,-math.cos(a)*R) for a in A]; back=[(3.14+math.sin(a)*1.45*(.95 if a>0 else 1),-math.cos(a)*(1.80 if abs(a)<.3 else 1.92)) for a in A]
    for s in (-1,1): grid(n,[[(s*.10,y,z) for y,z in prof],[(s*.10,y,z) for y,z in back]],kind="kred",out=(s,0,0))
    grid(n,[[(x,y,z) for y,z in prof] for x in (-.10,.10)],kind="dark",out=(0,0,-1)); grid(n,[[(x,y,z) for y,z in back] for x in (-.10,.10)],kind="kred",out=(0,0,1)); [quad(n,(-.10,)+prof[i],(.10,)+prof[i],(.10,)+back[i],(-.10,)+back[i],"kred",(0,o,0)) for i,o in ((0,-1),(-1,1))]
    n=part("rod",(0,2.05,-2.15)); [cyl(n,(s*.055,2.0,-2.15),(s*.055,3.10,-2.15),.012,"steel",6) for s in (-1,1)]; box(n,(0,1.98,-2.15),(.10,.035,.05),"steel",bev=.01); cyl(n,(0,.95,-2.15),(0,2.0,-2.15),.026,"alu",10)
    C=(0,1.12,1.75); n=part("crank",C,(1,0,0))
    for s in (-1,1):
        box(n,(s*.42,1.42,1.75),(.035,.40,.09),"frame",bev=.01); cyl(n,(s*.36,1.67,1.75),(s*.50,1.67,1.75),.04,"steel",12)      # pin at .55
        A=np.linspace(-1.05,1.05,13); f=lambda r,a,x:(x,1.12-math.cos(a)*r,1.75+math.sin(a)*r)
        for x,o in ((s*.36,-s),(s*.54,s)): grid(n,[[f(.62,a,x) for a in A],[f(.12,a,x) for a in A]],kind="yellow",out=(o,0,0))
        grid(n,[[f(.62,a,x) for a in A] for x in (s*.36,s*.54)],kind="hazard",out="radial" if 0 else (0,-1,0))
    n=part("pitman",(0,0,0),(1,0,0)); [cyl(n,(s*.47,0,0),(s*.38,2.0,0),.035,"steel",12) for s in (-1,1)]; [lathe(n,[(-.05,.075),(.05,.075)],"dark",14,"x",(s*.47,0,0)) for s in (-1,1)]
    finish("pumpjack",[("beam","MONOLITH",'x',.95,3.30,1.10,.12,(40,40,42),"yellow")],1536)
def refinery():
    new(); B="body"; box(B,(0,.08,0),(2.7,.08,1.75),"gravel",bev=.03)
    def col(x,z,r,h,k="tank",bands=4):
        lathe(B,[(.16,r*1.15),(.42,r*1.15),(.46,r),(h,r),(h+r*.35,r*.75),(h+r*.5,r*.3),(h+r*.52,.01)],k,28,"y",(x,0,z)); [lathe(B,[(y-.03,r),(y-.02,r+.03),(y+.02,r+.03),(y+.03,r)],"steel",28,"y",(x,0,z)) for y in np.linspace(.9,h-.25,bands)]
    col(-1.95,-.85,.42,4.9,bands=6); col(-1.0,-1.0,.30,3.7,bands=5)
    for y in (2.4,4.0): lathe(B,[(y,.42),(y,.78),(y+.04,.78),(y+.04,.42)],"frame",24,"y",(-1.95,0,-.85)); [cyl(B,(-1.95+math.cos(t)*.76,y+.04,-.85+math.sin(t)*.76),(-1.95+math.cos(t)*.76,y+.50,-.85+math.sin(t)*.76),.014,"yellow",6) for t in np.linspace(0,2*math.pi,13)[:-1]]; lathe(B,[(y+.48,.745),(y+.50,.76),(y+.52,.745)],"yellow",24,"y",(-1.95,0,-.85))
    [cyl(B,(-2.40+s*0,.5,-.98+s*.13),(-2.40,4.1,-.98+s*.13),.016,"yellow",6) for s in (0,1,2)][:0]; [cyl(B,(-2.52,.3,-.85+s*.16),(-2.52,4.0,-.85+s*.16),.016,"yellow",6) for s in (-1,1)]; [cyl(B,(-2.52,y,-1.01),(-2.52,y,-.69),.012,"yellow",6) for y in np.arange(.5,4.0,.28)]
    # furnace and chimney
    box(B,(.05,.78,-1.05),(.46,.62,.46),"rust",bev=.03); [box(B,(.05,.50+i*.18,-.585),(.36,.02,.01),"dark") for i in range(6)]; cyl(B,(.05,1.4,-1.05),(.05,3.3,-1.05),.15,"steel",20,.12); lathe(B,[(3.28,.12),(3.30,.17),(3.38,.17),(3.38,.02)],"dark",20,"y",(.05,0,-1.05)); n=part("glow"); box(n,(.05,.42,-.583),(.28,.09,.012),"flame"); part(B)
    # three lying tanks, one for each product
    for i,k in enumerate(("korange","kgreen","kblue")):
        x=.98+i*.62; lathe(B,[(-1.02,.01),(-1.0,.16),(-.92,.25),(-.80,.275),(.52,.275),(.64,.25),(.72,.16),(.74,.01)],"tank",26,"z",(x,1.02,-.45)); [lathe(B,[(z-.05,.279),(z+.05,.279)],k,26,"z",(x,1.02,-.45)) for z in (-.6,.35)]; [box(B,(x,.42,-.45+z),(.20,.30,.05),"frame") for z in (-.62,.40)]
        cyl(B,(x,1.28,-.75),(x,1.62,-.75),.035,k,12); lathe(B,[(-.015,.075),(0,.085),(.015,.075),(0,.065),(-.015,.075)],"kred",14,"y",(x,1.50,-.75))
        box(B,(x,1.02,.315),(.12,.16,.012),k,bev=.01)
    for i,(y,k) in enumerate(((1.62,"steel"),(2.05,"steel"))): cyl(B,(-1.0,y,-.75-.1*i),(2.22-.62*i*0,y,-.75-.1*i),.045,k,14)
    cyl(B,(2.22,1.62,-.75),(2.22,2.05,-.85),.045,"steel",12); cyl(B,(-1.95,4.75,-.85),(-1.0,3.95,-1.0),.05,"steel",12); cyl(B,(-1.0,3.3,-.72),(.05,1.2,-.75),.045,"steel",12); cyl(B,(-1.95,.60,-.45),(-1.95,.60,.62),.06,"black",14); cyl(B,(-1.0,.55,-.72),(-.25,.55,-.85),.05,"steel",12)
    # crude oil tank in front and the filling column
    lathe(B,[(.16,.62),(1.40,.62),(1.50,.55),(1.53,.01)],"black",32,"y",(-1.75,0,.88)); [lathe(B,[(y-.02,.62),(y,.64),(y+.02,.62)],"black",32,"y",(-1.75,0,.88)) for y in (.55,.95,1.35)]; box(B,(-1.75,.95,1.506),(.30,.16,.012),"kgrey"); cyl(B,(-1.75,1.5,.88),(-1.75,1.60,.88),.14,"steel",18)
    box(B,(.05,.90,.95),(.42,.74,.26),"cab",bev=.04); box(B,(.05,1.75,.95),(.44,.12,.28),"kred",bev=.03); box(B,(.05,1.30,1.212),(.32,.20,.012),"dark"); n=part("screen"); quad(n,(-.22,1.16,1.226),(.32,1.16,1.226),(.32,1.44,1.226),(-.22,1.44,1.226),"screen",(0,0,1)); part(B)
    [box(B,(-.16+i*.21,.98,1.212),(.07,.05,.012),k) for i,k in enumerate(("korange","kgreen","kblue"))]
    q=[(.47,1.1,1.0),(.62,1.0,1.06),(.74,.55,1.12),(.70,.24,1.2),(.52,.22,1.26),(.50,.55,1.27),(.50,.92,1.24)]; [cyl(B,q[i],q[i+1],.028,"black",10) for i in range(len(q)-1)]; box(B,(.50,1.0,1.24),(.03,.10,.035),"dark",bev=.01); cyl(B,(.50,1.08,1.24),(.50,1.16,1.34),.018,"steel",8)
    for s in (-1,1): cyl(B,(s*2.6,.16,1.65),(s*2.6,.95,1.65),.045,"hazard",12)
    cyl(B,(1.0,.16,1.65),(1.0,.95,1.65),.045,"hazard",12)
    finish("refinery",[("body","МОНОЛИТ",'z',.05,1.755,.72,.15,(240,240,236),"kred"),("body","НЕФТЬ",'z',-1.75,.95,.50,.20,(20,20,22),"kgrey")],2048,170)
def can(name,col,mark):
    new(); B="body"; box(B,(0,.30,0),(.24,.30,.10),col,bev=.05)
    for s in (-1,1): [cyl(B,(-.15,.12,s*.10),(.15,.46,s*.10),.014,col,8),cyl(B,(.15,.12,s*.10),(-.15,.46,s*.10),.014,col,8)]
    [cyl(B,(-.13,.68,z),(.06,.68,z),.018,col,8) for z in (-.05,0,.05)]; [box(B,(x,.645,0),(.016,.045,.07),col) for x in (-.13,.06)]; cyl(B,(.16,.58,0),(.20,.68,0),.045,"steel",14); cyl(B,(.20,.68,0),(.212,.71,0),.052,"dark",14)
    if mark: [box(B,(0,.29,s*.104),(.12,.085,.006),"white",bev=.004) for s in (-1,1)]; [box(B,(0,.29,s*.110),(.07,.05,.004),mark,bev=.003) for s in (-1,1)]
    finish(name,(),256,240)
def probe():
    new(); B="body"; box(B,(0,.10,0),(.26,.09,.17),"yellow",bev=.03); box(B,(-.06,.195,0),(.13,.008,.10),"screen"); [cyl(B,(.14,.19,z),(.14,.215,z),.025,k,12) for z,k in ((-.07,"red"),(.02,"kgreen"))]; cyl(B,(.20,.19,.10),(.20,.62,.10),.012,"steel",8); lathe(B,[(.62,.012),(.64,.03),(.67,.01)],"red",10,"y",(.20,0,.10)); cyl(B,(-.26,.10,0),(-.62,.10,0),.030,"steel",12,.004)
    [box(B,(x,.24,-.13),(.012,.05,.012),"dark") for x in (-.17,.17)]; cyl(B,(-.17,.29,-.13),(.17,.29,-.13),.016,"dark",8); finish("oil_probe",(),256,240)
if __name__=="__main__":
    pump(); refinery(); can("can_empty","kgrey",None); can("can_oil","black","dark"); can("can_gasoline","kred","korange"); can("can_diesel","kgreen","kgreen"); can("can_kerosene","kblue","kblue"); probe()
