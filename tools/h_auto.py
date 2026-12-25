# -*- coding: utf-8 -*-
"""The wheeled machines of the second hundred with proper bodies. python3 h_auto.py <id> [...] builds them, sizes and seats come from h_cars.py.
A body is a handful of curves along the car: half width, sill, shoulder, middle of the top, half width of the roof."""
import sys
_a=sys.argv[1:]; sys.argv=["x"]
import convoy
from convoy import F,D,C,G,B
from autokit import *
from autokit import _txt
import autokit as K
A_={}
def body(f): A_[f.__name__]=f; return f
def curves(W,y0,sh,top,wt,drop,bow=((-9,0),(9,0)),tuck=.055,crease=.022,edge=.075,mid=.60,n6=.55):
    f=[M.smooth(q) if len(q)>1 else (lambda z,v=q[0][1]:v) for q in(W,y0,sh,top,wt,drop,bow)]
    def ring(z):
        w,a,s,t,r,d,b=[g(z) for g in f]; P_=[(w-tuck,a),(w-.010,a+.28*(s-a)),(w,a+mid*(s-a)),(w-crease,s-.055),(w-edge,s),(r,t-d),(r*n6,t-d*.30),(0,t)]; return [(x,y,b*(1-(x/w)**2) if i>3 else 0.) for i,(x,y) in enumerate(P_)]
    ring.f=f; return ring
def mir(L): return [(-x,y) for x,y in L[::-1]]
def sym(L):
    """Right half of an outline -> all of it."""
    return list(L)+[(-x,y) for x,y in L[::-1] if abs(x)>1e-6]
def lamps(s,P_,depth=.07,front=True,back="black",r=.018,frame="black",glass=True,p=None):
    """Two wells with their glass, mirrored. -> middle of the back walls (right, left)."""
    o=[]; sg_=-1 if front else 1
    for m in(1,-1): q=[(m*x,y) for x,y in P_]; q=q if m>0 else q[::-1]; c,d=s.well("body","z",q,sg_,depth,.86,"lampback" if front else "redback",back,r,"clear" if glass else None,frame,.006); o.append(c)
    return o
def bulb(p,c,r,k="lamp",o=-1,d=.03,ring="reflect"):
    """A reflector with its light."""
    if p not in M.PARTS: part(p)
    x,y,z=c; lathe("body",[(z,r),(z-o*d*.35,r*.86),(z-o*d,r*.34)],ring,20,"z",(x,y,0),(0,0,o)); lathe(p,[(z-o*d*.95,r*.42),(z-o*d*.5,r*.36),(z-o*d*.35,.002)],k,14,"z",(x,y,0),(0,0,o))
def band_(s,p,k,ax,L,w,sg,h=.006): s.strip(p,ax,L,w,h,k,sg)
def cabin4(s,W,yd,zd,x=.36,rear=True,tunnel=(.30,.52),z1=1.05,fl=.27,kind="seat",wheel=.185,spk=3):
    """Front seats, a sofa, dashboard, tunnel."""
    D_=s.seats[0]; s.planks(W,fl,zd-.42,z1); s.seat(D_[1],D_[2],D_[3],kind); s.seat(-D_[1],D_[2],D_[3],kind); s.dash(W-.03,yd,zd,D_[1]); s.helm(D_[1],yd-.03,zd+.20,wheel,24,spk); s.pedals(D_[1],fl+.13,zd-.24); s.console(fl,tunnel[1],zd-.03,D_[3]+.36)
    if rear: y,z=s.seats[2][2],s.seats[2][3]; s.bench_seat(-W+.05,W-.05,y,z,kind,heads=(-.36,.36)); s.console(fl,fl+.10,D_[3]+.36,z-.30,.09,False,"carpet",False)
def liner(s,poly,off=.030,kind="liner",p="inside"):
    """The inside of the roof."""
    B_=[V3(q) for q in poly]; c=sum(B_)/len(B_); rows=[];nn=[]
    for t in(.02,.5,1.): P_,N=s.on("y",[c+(b-c)*t for b in B_+B_[:1]]); rows.append(P_-N*off); nn.append(-N)
    emit(p,rows,nn,kind)
# ================================================================================ the saloon and its two brothers
def saloon(s,plastic="black",grille=True,chrome=True):
    s.W_=.895; ring=curves(W=[(-2.30,.70),(-2.10,.795),(-1.75,.862),(-1.2,.885),(0,.895),(1.2,.895),(1.75,.872),(2.10,.80),(2.3,.70)],y0=[(-2.3,.25),(-1.9,.215),(-1.,.20),(1.,.20),(1.9,.235),(2.3,.30)],
        sh=[(-2.3,.64),(-2.08,.715),(-1.7,.790),(-1.1,.865),(-.4,.915),(.6,.942),(1.4,.965),(1.9,.965),(2.2,.93)],top=[(-2.3,.67),(-2.08,.745),(-1.7,.840),(-1.2,.915),(-.92,.955),(-.52,1.190),(-.14,1.402),(.12,1.445),(.52,1.462),(.95,1.445),(1.25,1.350),(1.62,1.120),(1.80,1.040),(2.0,1.022),(2.2,.985)],
        wt=[(-2.3,.44),(-1.7,.60),(-1.1,.655),(-.92,.665),(-.12,.575),(.5,.565),(.95,.560),(1.3,.565),(1.65,.62),(1.85,.665),(2.2,.60)],drop=[(-2.3,.022),(-1.1,.030),(-.12,.055),(.5,.050),(1.2,.050),(1.7,.030),(2.2,.018)],bow=[(-2.3,-.12),(-1.6,-.06),(-.92,-.10),(-.1,-.05),(.4,0),(1.2,.05),(1.75,.06),(2.2,.09)])
    Z=[-2.06,-1.93,-1.66,-1.32,-.96,-.54,-.12,.24,.60,.95,1.30,1.64,1.84,2.0,2.10]
    s.shell(Z,lambda i:ring(Z[i]),4,bulge=((.06,.135,.145,.100,.095),(.06,.115,.12,.085,.085)),long={2:(1.0,1,13),4:(.8,0,14)}); s.arch("paint",.004,.012); s.lining(-.97,1.78,.95)
    # glass
    Wn=[(-.615,-.735),(-.32,-.815),(0,-.840),(.32,-.815),(.615,-.735),(.500,-.115),(.25,-.095),(0,-.090),(-.25,-.095),(-.500,-.115)]; s.window("body","y",Wn,1,.05,w=.018)
    s.window("body","y",[(-.50,1.19),(0,1.165),(.50,1.19),(.585,1.60),(.30,1.655),(0,1.670),(-.30,1.655),(-.585,1.60)],1,.05,w=.018)
    f1=[(-.655,.958),(-.60,1.005),(-.105,1.300),(.02,1.345),(.445,1.383),(.462,.982)]; f2=[(.532,.985),(.517,1.385),(.86,1.360),(1.10,1.270),(1.245,1.130),(1.265,1.03),(1.225,1.008)]
    for sg,l in((-1,"l"),(1,"r")):
        s.window("door_f"+l,"x",f1,sg,(.02,.03,.05,.04,.03,.03),kind="rubber"); s.window("door_r"+l,"x",f2,sg,(.03,.03,.05,.05,.03,.02,.02),kind="rubber")
        part("door_f"+l,(sg*.86,.6,-.70),(0,1,0)); part("door_r"+l,(sg*.88,.6,.50),(0,1,0))
        s.door("door_f"+l,"x",[(-.655,.262),(-.705,.55),(-.700,.935),(-.10,1.345),(.03,1.388),(.480,1.424),(.503,.93),(.497,.262)],sg); s.door("door_r"+l,"x",[(.503,.262),(.509,.93),(.486,1.424),(.90,1.402),(1.17,1.295),(1.318,1.125),(1.325,.99),(1.20,.80),(1.00,.56),(.925,.262)],sg)
        for d,z in(("f",.385),("r",1.075)): s.pull("door_%s%s"%(d,l),z,.845,sg)
        s.card("door_f"+l,sg,-.62,.47,.30,.94,belt=lambda z:.950+(z+.6)*.03); s.card("door_r"+l,sg,.54,1.02,.34,.97,belt=lambda z:.985)
        s.ears("door_f"+l,-.60,.965,sg); s.strip("body","x",[(z,.258) for z in np.linspace(-.90,.90,9)],.030,.010,plastic,sg); s.fills.append(None)
        if chrome: s.strip("door_f"+l,"x",[(-.63,.952),(-.2,.962),(.46,.974)],.0055,.004,"chrome",sg); s.strip("door_r"+l,"x",[(.525,.976),(.9,.990),(1.21,1.000)],.0055,.004,"chrome",sg)
        s.gap("x",rounded([(1.50,.80),(1.66,.80),(1.66,.94),(1.50,.94)],.05),sg,.0028)          # filler cap
    s.gap("y",[(-.640,-.86),(-.665,-1.2),(-.640,-1.62),(-.545,-2.0),(-.30,-2.095),(0,-2.125),(.30,-2.095),(.545,-2.0),(.640,-1.62),(.665,-1.2),(.640,-.86)],1,.0045,False); s.gap("y",[(-.60,1.72),(-.655,1.88),(-.655,2.30),(.655,2.30),(.655,1.88),(.60,1.72),(0,1.80)],1,.0045)
    s.strip("body","y",[(-.36,-1.95),(-.44,-1.5),(-.47,-1.0)],.010,.004,"paint"); s.strip("body","y",[(.36,-1.95),(.44,-1.5),(.47,-1.0)],.010,.004,"paint")
    # the face
    L=lamps(s,[(.372,.560),(.560,.548),(.735,.588),(.765,.655),(.700,.690),(.420,.655)],.060)
    for c,sg in zip(L,(1,-1)): z=c[2]-.030; bulb("headlight",(sg*.655,.618,z),.040); bulb("headlight",(sg*.545,.608,z-.008),.036); part("headlight") if "headlight" not in M.PARTS else 0; rbox("headlight",(sg*.44,.600,z-.018),(.040,.008,.006),"led",.003); rbox("body",(sg*.735,.618,z+.014),(.020,.020,.004),"amber",.003)
    s.well("body","z",[(-.330,.555),(.330,.555),(.345,.605),(.300,.655),(-.300,.655),(-.345,.605)],-1,.045,.92,"black","black",.015,None,"chrome" if chrome else "black",.007)
    for i in range(4): P_,N=s.on("z",[(x,.573+i*.020) for x in np.linspace(-.325+i*.004,.325-i*.004,9)],-1); pipe("body",P_-N*.016,.0042,"chrome" if chrome and i%2==0 else "black",5,1)
    P_,N=s.at("z",0,.628,-1); lathe("body",[(P_[2]-.006,.036),(P_[2]-.010,.032),(P_[2]-.0105,.002)],"chrome",22,"z",(0,.612,0),(0,0,-1)); 
    s.well("body","z",[(-.50,.300),(.50,.300),(.54,.340),(.47,.405),(-.47,.405),(-.54,.340)],-1,.05,.9,"black","black",.02,None,"black",.008); [pipe("body",(lambda q:q[0]-q[1]*.018)(s.on("z",[(x,.325+i*.028) for x in np.linspace(-.48,.48,9)],-1)),.0045,"black",5,1) for i in range(3)]
    for sg in(-1,1): q=rounded([(sg*x,y) for x,y in((.60,.330),(.735,.350),(.725,.415),(.60,.405))][::sg],.02); c,d=s.well("body","z",q,-1,.03,.85,"black","black",0,"clear","chrome",.004); bulb("headlight",(sg*.665,.375,c[2]-.012),.026,"lamp",-1,.02)
    s.gap("z",[(-.80,.500),(-.36,.520),(.36,.520),(.80,.500)],-1,.003,False); s.plate("z",0,.470,-1); s.strip("body","z",[(x,.248+.02*abs(x)) for x in np.linspace(-.70,.70,13)],.016,.014,plastic,-1)
    # the back
    L=lamps(s,[(.330,.800),(.560,.790),(.740,.800),(.752,.880),(.690,.925),(.360,.905)],.045,False,"redback",.02)
    for c,sg in zip(L,(1,-1)):
        z=c[2]+.012; part("taillight") if "taillight" not in M.PARTS else 0; rbox("taillight",(sg*.60,.868,z+.004),(.120,.018,.006),"redlamp",.005); rbox("taillight",(sg*.44,.850,z+.014),(.045,.028,.006),"redlamp",.005); rbox("body",(sg*.565,.822,z+.012),(.050,.012,.005),"amber",.004); rbox("body",(sg*.665,.822,z-.002),(.035,.012,.005),"lens",.004)
    s.gap("z",[(-.34,.99),(-.34,.70),(.34,.70),(.34,.99)],1,.004,False); s.plate("z",0,.790,1); rbox("body",(0,.870,s.at("z",0,.87,1)[0][2]+.004),(.20,.014,.010),"chrome" if chrome else "black",.006); s.gap("z",[(-.80,.620),(0,.635),(.80,.620)],1,.0035,False); P0,N0=s.at("z",0,.735,1)
    s.strip("body","z",[(x,.330+.015*abs(x)) for x in np.linspace(-.66,.66,13)],.055,.010,plastic,1); s.tips(.46,.300,s.at("z",.46,.33,1)[0][2]+.012,.030,1,False); [rbox("body",(sg*.60,.445,s.at("z",.60,.445,1)[0][2]+.001),(.060,.012,.005),"redback",.004) for sg in(-1,1)]
    s.wiper(-.50,.52,-.835,1,up=.10); s.wiper(.02,.50,-.850,1,up=.12); s.fin(0,1.02,.085)
    cabin4(s,.80,.925,-.60); liner(s,[(-.44,-.02),(.44,-.02),(.44,1.08),(-.44,1.08)]); s.chassis(-1.75,1.80,.42); quad("body",(-.52,.965,1.18),(.52,.965,1.18),(.56,.985,1.62),(-.56,.985,1.62),"trim",(0,1,0)); s.mirror_in(-.02,1.335,-.10) if hasattr(s,"mirror_in") else rbox("body",(0,1.315,-.02),(.115,.032,.014),"black",.012); quad("body",(-.105,1.288,-.004),(.105,1.288,-.004),(.105,1.342,-.004),(-.105,1.342,-.004),"mirror",(0,0,1))
@body
def vega(s):
    saloon(s); alloy(s.R,s.tw,.70,"y5"); return dict(base=(34,44,62),metal=1.,number="М 077 ОН",style="civil")
def checks(z0,z1,y0,h,n=2,side=True):
    """Squares along the flank."""
    def f(c,g,k,X,Y,Z,N,U,V,px):
        if k!="paint": return c
        m=(np.abs(N[...,0])>.35)&(Z>z0)&(Z<z1)&(Y>y0)&(Y<y0+h*n); q=(np.floor((Z-z0)/h).astype(int)+np.floor((Y-y0)/h).astype(int))%2==0; return np.where((m&q)[...,None],c*.12,c)
    return f
@body
def taxi(s):
    saloon(s,"black",True,False); alloy(s.R,s.tw,.66,"cap"); y=s.at("y",0,.34)[0][1]; rbox("body",(0,y+.012,.34),(.20,.012,.075),"black",.010); rbox("headlight",(0,y+.075,.34),(.185,.058,.060),"sign",.022,None,0,1.,(.92,.70)); w,h,z=.165,.042,.34
    for o in(-1,1): quad("headlight",(-w,y+.075-h,z+o*.0600),(w,y+.075-h,z+o*.0600),(w*.95,y+.075+h,z+o*.0470),(-w*.95,y+.075+h,z+o*.0470),"taxi",(0,.1,o),4.)
    def over(c,g,k,X,Y,Z,N,U,V,px):
        if k=="taxi":
            im=_txt("ТАКСИ",110); a=(X+w)/(2*w); a=a if N[...,2].mean()>0 else 1-a; b=(Y-(y+.075-h))/(2*h); u=(a-.16)/.68; v=1-(b-.20)/.60; m=(u>0)&(u<1)&(v>0)&(v<1); t=np.zeros(X.shape); t[m]=im[np.clip((v[m]*im.shape[0]).astype(int),0,im.shape[0]-1),np.clip((u[m]*im.shape[1]).astype(int),0,im.shape[1]-1)]; c=np.ones_like(c)*np.array((250,206,40.)); c=c*(1-t[...,None])+np.array((20,20,20.))*t[...,None]
            q=(a<.12)|(a>.88); r=(np.floor(a/.06).astype(int)+np.floor(b*4).astype(int))%2==0; c=np.where((q&r)[...,None],np.array((20,20,20.)),c)
        return c
    return dict(base=(196,146,30),metal=.2,number="Т 777 АХ",over=over,signs=dict(taxi=("ТАКСИ",(232,186,44),(20,22,30))),kinds=dict(taxi=(226,180,40)),marks=[("x",sg,"ТАКСИ",-.10,.470,.10,(24,24,24)) for sg in(-1,1)]+[("x",sg,"▚"*20,.31,.655,.234,(24,24,24)) for sg in(-1,1)])
def rim_(v,a,b,q=.004):
    """1 between a and b, with soft edges."""
    return np.clip((v-a)/q+.5,0,1)*np.clip((b-v)/q+.5,0,1)
def lightbar(s,z,w=.50,d=.105,y=None,feet=True):
    """Blue on the left, red on the right, a loudspeaker between."""
    y=(y if y is not None else s.at("y",0,z)[0][1])+.055; rbox("body",(0,y,z),(w,.014,d),"black",.012); [rbox("body",(sg*w*.78,y-.032,z),(.028,.028,d*.6),"black",.01) for sg in(-1,1) if feet]; rbox("body",(0,y+.045,z),(.095,.034,d*.86),"plastic",.014); [rbox("body",(0,y+.028+.012*i,z-d*.86),(.075,.003,.004),"black",.002) for i in range(4)]
    for n,sg,k in(("beacon_l",-1,"bluebeam"),("beacon_r",1,"redbeam")):
        p=part(n); c=sg*(.105+w)/2; h=(w-.105)/2; rbox(p,(c,y+.048,z),(h,.036,d*.94),k,.022,None,1,1.,(.96,.78)); [rbox("body",(c+(i-1)*h*.6,y+.022,z),(h*.22,.010,d*.5),"reflect",.004) for i in range(3)]
    return y
@body
def patrol(s):
    saloon(s,"black",True,False); alloy(s.R,s.tw,.70,"steel"); lightbar(s,.30)
    # push bar, searchlight, two aerials, the wire between the seats
    z=s.at("z",0,.45,-1)[0][2]-.05
    for sg in(-1,1): pipe("body",[(sg*.30,.30,z+.05),(sg*.30,.36,z-.02),(sg*.30,.60,z-.02),(sg*.27,.655,z+.02)],.018,"black",8); rbox("body",(sg*.30,.45,z-.03),(.022,.13,.012),"rubber",.008)
    [pipe("body",[(-.52,y,z+.05),(-.42,y,z-.01),(.42,y,z-.01),(.52,y,z+.05)],.014,"black",8) for y in(.365,.60)]; s.whip2(.42,1.95) if 0 else None
    P_,N=s.at("x",-.62,1.02,-1); lathe("body",[(-.05,.030),(.0,.046),(.030,.048),(.030,.002)],"black",16,"z",(P_[0]-.10,1.07,-.78),(0,0,-1)); lathe("headlight",[(-.832,.040),(-.834,.002)],"lamp",16,"z",(P_[0]-.10,1.07,0),(0,0,-1))
    for x in np.linspace(-.62,.62,11): pipe("inside",[(x,.62,.44),(x,1.32,.44)],.004,"black",4,1)
    [pipe("inside",[(-.64,y,.44),(.64,y,.44)],.006 if i else .010,"black",4,1) for i,y in enumerate(np.linspace(.62,1.32,7))]; rbox("inside",(.0,.70,-.50),(.09,.05,.03),"black",.008); pipe("inside",[(.06,.70,-.47),(.10,.60,-.44),(.05,.55,-.40)],.005,"black",5)
    B_=np.array((30,52,112.))
    def two(X,Y,Z,N,p_,k):
        c=np.ones(X.shape+(3,))*np.array((206,208,208.)); side=np.clip((np.abs(N[...,0])-.45)*6,0,1); st=side*rim_(Y,.60,.735); up_=np.clip((N[...,1]-.45)*6,0,1)*rim_(np.abs(X),.27,.50)*rim_(Z,-3,-1.0); t3=side*rim_(Y,.573,.588); q=np.maximum(st,up_)[...,None]; c=c*(1-q)+B_*q; return c*(1-t3[...,None])+np.array((200,30,36.))*t3[...,None]
    return dict(base=(206,208,208),two=two,metal=.3,number="А 102 МО",marks=[("x",sg,"ПОЛИЦИЯ",.25,.668,.105,(240,242,244)) for sg in(-1,1)]+[("y",1,"ПОЛИЦИЯ",0,-1.45,-.098,(22,52,150))]+[("x",sg,"102",1.72,.86,.10,(22,52,150)) for sg in(-1,1)])
# ================================================================================ fast ones
def coupe(s,sg,l,win,door,z,yb,card=(.24,.74),pull=(.30,.60),ear=(-.42,.80)):
    """One long door on a side."""
    s.window("door_f"+l,"x",win,sg,(.02,.03,.05,.05,.03,.03)[:len(win)] if len(win)<=6 else .03,kind="rubber"); part("door_f"+l,(sg*s.W_,.6,door[0][0]+.03),(0,1,0)); s.door("door_f"+l,"x",door,sg); s.pull("door_f"+l,pull[0],pull[1],sg); s.card("door_f"+l,sg,z[0],z[1],card[0],card[1],belt=yb); s.ears("door_f"+l,ear[0],ear[1],sg,size=(.110,.060,.055),arm=.085)
def slats(s,ax,sg,pts,w=.012,h=.010,kind="black",p="body"): [s.strip(p,ax,q,w,h,kind,sg) for q in pts]
@body
def vihr(s):
    s.W_=.985; ring=curves(W=[(-2.28,.66),(-2.05,.85),(-1.72,.955),(-1.36,.985),(-.9,.955),(-.2,.925),(.45,.945),(.95,.985),(1.36,1.0),(1.8,.965),(2.1,.90),(2.26,.84)],y0=[(-2.3,.17),(-1.9,.15),(-1.,.14),(1.,.14),(1.9,.17),(2.3,.215)],
        sh=[(-2.28,.415),(-2.05,.51),(-1.72,.655),(-1.40,.725),(-1.05,.705),(-.5,.690),(.0,.715),(.5,.775),(.95,.865),(1.36,.900),(1.8,.885),(2.1,.855),(2.26,.830)],top=[(-2.28,.435),(-2.05,.535),(-1.72,.625),(-1.36,.680),(-1.0,.745),(-.86,.785),(-.52,1.010),(-.16,1.215),(.10,1.285),(.40,1.300),(.72,1.250),(1.10,1.140),(1.5,1.020),(1.85,.935),(2.1,.895),(2.26,.865)],
        wt=[(-2.28,.40),(-1.7,.58),(-1.36,.60),(-.86,.64),(-.16,.545),(.2,.520),(.6,.510),(1.1,.520),(1.5,.55),(1.9,.62),(2.26,.60)],drop=[(-2.28,.010),(-1.36,-.018),(-.86,.030),(-.1,.055),(.4,.055),(1.1,.045),(1.6,.02),(2.2,.012)],bow=[(-2.28,-.16),(-1.6,-.05),(-.86,-.14),(-.1,-.07),(.4,0),(1.2,.0),(2.2,.05)],tuck=.075,crease=.035,edge=.115,mid=.52,n6=.6)
    Z=[-2.10,-1.98,-1.72,-1.40,-1.08,-.86,-.50,-.14,.14,.44,.78,1.12,1.44,1.76,2.02,2.14]
    s.shell(Z,lambda i:ring(Z[i]),4,bulge=((.11,.13,.13,.11,.10),(.02,.06,.09,.09,.08)),long={2:(1.0,1,15),4:(1.2,0,15)},corner=(0,1.0),edge=(0,1.2)); s.arch("paint",.006,.014); s.lining(-.92,.74,.76,(40,40,42),(30,30,32))
    s.window("body","y",[(-.585,-.665),(-.30,-.790),(0,-.825),(.30,-.790),(.585,-.665),(.470,-.115),(.24,-.070),(0,-.055),(-.24,-.070),(-.470,-.115)],1,.05,w=.018)
    s.window("body","y",[(-.36,.86),(0,.845),(.36,.86),(.39,1.36),(0,1.39),(-.39,1.36)],1,.04,w=.012,kind="black"); q=[(-.34+0*i,.98+.105*i) for i in range(4)]; [s.strip("body","y",[(x,z) for x in np.linspace(-.385,.385,11)],.013,.018,"paint",1) for _,z in q]
    # what is seen through the glass behind: the engine
    rbox("inside",(0,.66,1.12),(.30,.10,.30),"under",.03); [rbox("inside",(sg*.13,.80,1.12),(.085,.045,.24),"caliper",.025) for sg in(-1,1)]; [pipe("inside",[(sg*.13,.845,.92+.11*i),(sg*.02,.90,.92+.11*i),(sg*-.05,.86,.92+.11*i)],.024,"alloy",8) for i in range(5) for sg in(-1,1)]; quad("inside",(-.42,.62,.76),(.42,.62,.76),(.42,.62,1.50),(-.42,.62,1.50),"under",(0,1,0))
    win=[(-.600,.770),(-.50,.855),(-.12,1.095),(.06,1.165),(.40,1.178),(.555,1.05),(.585,.845)]; dr=[(-.70,.24),(-.755,.45),(-.72,.72),(-.16,1.13),(.05,1.213),(.44,1.225),(.625,1.04),(.655,.80),(.60,.50),(.52,.24)]
    for sg,l in((-1,"l"),(1,"r")):
        coupe(s,sg,l,win,dr,(-.66,.50),lambda z:.735+(z+.6)*.075,pull=(.38,.735),ear=(-.44,.835))
        # the big intake in front of the rear wheel, the slit behind the front one, the sill
        s.well("body","x",[(.70,.36),(.925,.30),(.935,.62),(.86,.76),(.74,.66)],sg,.10,.72,"black","black",.03,None,"black",.007); slats(s,"x",sg,[[(z,y) for z in np.linspace(.735,.915,4)] for y in(.44,.53,.62)],.006,.004)
        s.well("body","x",[(-.915,.36),(-.830,.34),(-.800,.60),(-.880,.63)],sg,.05,.8,"black","black",.012,None,None); s.strip("body","x",[(z,.185) for z in np.linspace(-.90,.86,12)],.030,.035,"carbon",sg)
    s.gap("y",[(-.60,-.86),(-.66,-1.36),(-.50,-1.90),(0,-2.04),(.50,-1.90),(.66,-1.36),(.60,-.86)],1,.004,False); s.gap("y",[(-.56,.80),(-.58,1.45),(-.62,1.98),(.62,1.98),(.58,1.45),(.56,.80)],1,.004)
    for sg in(-1,1): s.well("body","y",[(sg*.16,-1.62),(sg*.44,-1.58),(sg*.42,-1.40),(sg*.17,-1.44)][::sg],1,.05,.8,"black","black",.03,None,"black",.006); slats(s,"y",1,[[(sg*x,-1.555+.055*i+.04*(x-.16)) for x in(.18,.30,.41)] for i in range(3)],.006,.006)
    # narrow eyes with a lit eyebrow
    L=lamps(s,[(.395,.485),(.600,.470),(.790,.520),(.815,.575),(.700,.575),(.420,.520)],.055,r=.012)
    for c,sg in zip(L,(1,-1)): z=c[2]; bulb("headlight",(sg*.655,.518,z-.010),.022); bulb("headlight",(sg*.590,.505,z-.022),.020); pipe("headlight",[(sg*x,y,s.at("z",sg*x,y,-1)[0][2]+.012) for x,y in((.44,.512),(.60,.545),(.74,.565))],.0045,"led",5,2)
    s.well("body","z",[(-.36,.225),(.36,.225),(.33,.345),(-.33,.345)],-1,.09,.85,"black","black",.02,None,"black",.007); [pipe("body",[(x,y,s.at("z",x,y,-1)[0][2]+.022) for x in np.linspace(-.33,.33,7)],.004,"black",5,1) for y in(.255,.285,.315)]
    for sg in(-1,1): s.well("body","z",[(sg*.44,.225),(sg*.72,.245),(sg*.76,.345),(sg*.46,.365)][::sg],-1,.10,.8,"black","black",.02,None,"black",.007); pipe("body",[(sg*x,.29,s.at("z",sg*x,.29,-1)[0][2]+.018) for x in(.47,.60,.73)],.005,"black",5,1)
    P_=[s.at("z",x,.185,-1)[0] for x in np.linspace(-.80,.80,13)]; emit("body",[[q+V3((0,0,.05)) for q in P_],[q+V3((0,-.012,-.05-.02*0)) for q in P_],[q+V3((0,-.026,-.05)) for q in P_],[q+V3((0,-.030,.05)) for q in P_]],np.array([[(0,1,-.1)]*13,[(0,.6,-.8)]*13,[(0,-.6,-.8)]*13,[(0,-1,0)]*13],float),"carbon")
    s.plate("z",0,.415,-1,.24,.052); 
    # tail: a dark band with four rings, a diffuser, two pairs of pipes, the wing
    s.well("body","z",sym([(.0,.640),(.62,.650),(.735,.690),(.715,.770),(0,.780)]),1,.03,.96,"black","black",.02,None,"black",.006)
    part("taillight")
    for sg in(-1,1):
        for x in(.42,.60): z=s.at("z",sg*x,.71,1)[0][2]; torus("taillight",(sg*x,.713,z-.014),.040,.010,"redlamp",(0,0,1),22,6); lathe("body",[(z-.018,.026),(z-.012,.022),(z-.011,.002)],"redback",18,"z",(sg*x,.713,0),(0,0,1))
    s.plate("z",0,.555,1,.24,.052); s.gap("z",[(-.80,.50),(0,.475),(.80,.50)],1,.0035,False); z=s.at("z",0,.34,1)[0][2]
    s.well("body","z",[(-.60,.250),(.60,.250),(.52,.400),(-.52,.400)],1,.12,.86,"black","black",.02,None,"black",.006); [rbox("body",(x,.300,z-.02),(.008,.075,.13),"carbon",.006,rot((1,0,0),-12)) for x in(-.46,-.34,-.22,.22,.34,.46)]
    for sg in(-1,1):
        for x in(.065,.165): lathe("body",[(z-.10,.036),(z+.045,.040),(z+.052,.037),(z+.045,.032),(z-.08,.030),(z-.08,.002)],"alloy",20,"z",(sg*x*.8,.355,0),(0,0,1))
    zw=1.92
    for sg in(-1,1): P_,N=s.at("y",sg*.52,zw-.06); loft("body",[[(sg*.52+a*.014,y,zw+b*c+d) for a,b in((-1,-.6),(-1,.6),(0,1),(1,.6),(1,-.6),(0,-1))] for y,c,d in((P_[1]-.02,.12,-.05),(P_[1]+.10,.085,0),(P_[1]+.225,.07,.04))],"carbon",1); y1=P_[1]+.225
    F_=lambda x,k=1.:[(x,y1+.012+.03*(1-(x/.94)**2)*0,zw-.13*k),(x,y1+.036,zw-.05*k),(x,y1+.034,zw+.08*k),(x,y1+.060,zw+.20*k),(x,y1+.050,zw+.205*k),(x,y1+.006,zw+.06*k)]; loft("body",[F_(x) for x in(-.93,-.6,-.2,.2,.6,.93)],"paint",1,ends=1.); [rbox("body",(sg*.94,y1+.025,zw+.04),(.007,.075,.175),"carbon",.006) for sg in(-1,1)]
    s.wiper(-.30,.62,-.800,1,up=.13)
    D_=s.seats[0]; s.planks(.84,.17,-.95,.62); [s.seat(sg*.38,D_[2],D_[3],"leather",.235,.62,True,.075,22,False) for sg in(-1,1)]; s.dash(.80,.730,-.50,-.38,low=.26,deep=.24); s.helm(-.38,.675,-.29,.165,20,3); s.pedals(-.38,.29,-.78); s.console(.17,.40,-.52,.46,.12,True,"leather",False); quad("inside",(-.80,.17,.60),(.80,.17,.60),(.62,1.12,.70),(-.62,1.12,.70),"trim",(0,0,-1)); quad("inside",(-.80,.17,.62),(.80,.17,.62),(.62,1.12,.72),(-.62,1.12,.72),"under",(0,0,1)); liner(s,[(-.40,.0),(.40,.0),(.42,.60),(-.42,.60)],.024,"trim"); s.chassis(-1.7,1.75,.40); rbox("inside",(0,1.13,-.12),(.10,.028,.012),"black",.01); quad("inside",(-.09,1.105,-.106),(.09,1.105,-.106),(.09,1.155,-.106),(-.09,1.155,-.106),"mirror",(0,0,1))
    alloy(s.R,s.tw,.76,"s10",col="alloy",ring="caliper"); return dict(base=(116,12,16),metal=.6,number="В 310 ХР",kinds=dict(alloy=(74,76,82),caliper=(236,180,20),leather=(38,36,38),seat=(38,36,38)))
@body
def bizon(s):
    s.W_=.955; ring=curves(W=[(-2.52,.80),(-2.38,.865),(-1.9,.930),(-1.48,.955),(-.6,.945),(.4,.945),(1.0,.965),(1.48,.975),(2.0,.945),(2.35,.87),(2.48,.81)],y0=[(-2.5,.30),(-1.9,.24),(-1.,.22),(1.,.22),(1.9,.27),(2.5,.36)],
        sh=[(-2.52,.775),(-2.38,.810),(-1.9,.835),(-1.3,.850),(-.6,.855),(.2,.860),(.7,.885),(1.05,.950),(1.48,.965),(2.0,.945),(2.48,.90)],top=[(-2.52,.800),(-2.38,.840),(-1.9,.880),(-1.2,.915),(-.62,.945),(-.32,1.115),(.02,1.325),(.26,1.392),(.58,1.408),(.90,1.375),(1.30,1.245),(1.70,1.075),(1.95,.995),(2.2,.965),(2.48,.935)],
        wt=[(-2.52,.56),(-1.7,.64),(-.62,.68),(.02,.585),(.4,.565),(.9,.555),(1.3,.55),(1.7,.58),(2.0,.66),(2.48,.62)],drop=[(-2.52,.014),(-1.2,.020),(-.62,.028),(.02,.055),(.5,.052),(1.1,.050),(1.7,.030),(2.2,.012)],bow=[(-2.52,-.05),(-1.6,-.03),(-.62,-.09),(.0,-.05),(.5,0),(1.4,.03),(2.4,.03)],tuck=.085,crease=.030,edge=.070,mid=.60,n6=.58)
    Z=[-2.44,-2.34,-1.96,-1.48,-1.04,-.64,-.32,.02,.28,.62,.98,1.36,1.72,1.98,2.24,2.40]
    s.shell(Z,lambda i:ring(Z[i]),4,bulge=((.02,.05,.055,.03,.02),(.03,.07,.08,.06,.05)),long={2:(1.2,1,15),4:(1.4,0,15)},corner=(1.4,1.2),edge=(1.6,1.2)); s.arch("chrome",.005,.012); s.lining(-.68,1.86,.90,(70,66,62),(34,33,34))
    s.window("body","y",[(-.625,-.470),(-.32,-.555),(0,-.585),(.32,-.555),(.625,-.470),(.515,.010),(.26,.045),(0,.055),(-.26,.045),(-.515,.010)],1,.05,w=.018,kind="chrome")
    s.window("body","y",[(-.45,1.03),(0,1.015),(.45,1.03),(.485,1.66),(0,1.70),(-.485,1.66)],1,.05,w=.016); [s.strip("body","y",[(x,z) for x in np.linspace(-.475,.475,11)],.028,.030,"black",1) for z in np.linspace(1.10,1.60,6)]
    win=[(-.385,.925),(-.31,.985),(.02,1.215),(.16,1.265),(.62,1.285),(.60,.940)]; dr=[(-.52,.29),(-.58,.55),(-.55,.86),(-.06,1.235),(.12,1.315),(.655,1.335),(.70,.90),(.70,.55),(.68,.29)]
    for sg,l in((-1,"l"),(1,"r")):
        coupe(s,sg,l,win,dr,(-.48,.62),lambda z:.885+(z+.4)*.02,pull=(.50,.825),ear=(-.30,.925),card=(.28,.90))
        s.window("body","x",[(.74,.960),(.725,1.275),(.92,1.250),(1.16,1.120),(1.20,1.02),(1.14,.975)],sg,(.02,.03,.05,.05,.03,.03))
        s.strip("body","x",[(z,.285) for z in np.linspace(-1.02,1.02,12)],.022,.012,"chrome",sg); s.strip("body","x",[(z,.50) for z in np.linspace(-1.02,-.60,5)],.010,.007,"chrome",sg); s.strip("door_f"+l,"x",[(z,.50) for z in np.linspace(-.55,.68,10)],.010,.007,"chrome",sg); s.strip("body","x",[(z,.50) for z in np.linspace(.73,1.02,4)],.010,.007,"chrome",sg)
        # side pipe with its shield, a vent on the wing, three slits on the hip
        cyl("body",(sg*(s.W_-.045),.205,-1.00),(sg*(s.W_-.045),.205,.88),.050,"chrome",16,r2=.050); lathe("body",[(.86,.056),(1.00,.050),(1.00,.040),(.90,.036),(.90,.002)],"black",16,"z",(sg*(s.W_-.045),.205,0),(0,0,1)); [rbox("body",(sg*(s.W_-.045),.245,z),(.030,.006,.060),"black",.005) for z in np.linspace(-.80,.70,9)]
        s.well("body","x",[(-.96,.60),(-.80,.60),(-.76,.72),(-.92,.72)],sg,.04,.85,"black","black",.012,None,"chrome",.005); slats(s,"x",sg,[[(-.945+.014*i,.625+.025*i),(-.785+.014*i,.625+.025*i)] for i in range(4)],.004,.004); slats(s,"x",sg,[[(.86+.07*i,.66),(.89+.07*i,.80)] for i in range(3)],.012,.004)
    s.gap("y",[(-.72,-.64),(-.74,-1.4),(-.70,-2.33),(.70,-2.33),(.74,-1.4),(.72,-.64)],1,.0045,False); s.gap("y",[(-.62,1.84),(-.68,2.02),(-.68,2.45),(.68,2.45),(.68,2.02),(.62,1.84)],1,.0045)
    # the scoop, bonnet pins
    y=s.at("y",0,-1.30)[0][1]; loft("body",[[(x*w,y+h,z) for x,h in((-1,-.02),(-1,a*.6),(-.8,a),(.8,a),(1,a*.6),(1,-.02))] for z,w,a in((-1.70,.27,.075),(-1.62,.28,.092),(-1.30,.27,.085),(-.98,.22,.040),(-.86,.18,.005))],"paint",1,ends=1.); quad("body",(-.25,y+.008,-1.706),(.25,y+.008,-1.706),(.24,y+.068,-1.706),(-.24,y+.068,-1.706),"black",(0,0,-1)); rbox("body",(0,y+.038,-1.708),(.006,.030,.006),"chrome",.004)
    for sg in(-1,1): P_,N=s.at("y",sg*.56,-2.20); lathe("body",[(P_[1],.030),(P_[1]+.006,.028),(P_[1]+.007,.012),(P_[1]+.030,.010),(P_[1]+.032,.002)],"chrome",16,"y",(P_[0],0,P_[2])); lathe("body",[(P_[1]-.02,.0),(P_[1]+.001,.0)],"chrome",3,"y",(0,0,0)) if 0 else None
    # face: a black mouth, two eyes on a side, a chrome bumper
    zf=s.at("z",0,.68,-1)[0][2]; s.well("body","z",[(-.76,.560),(.76,.560),(.77,.745),(-.77,.745)],-1,.075,.97,"black","black",.02,None,"chrome",.009)
    for sg in(-1,1):
        for x in(.655,.500): lathe("body",[(zf+.050,.074),(zf-.006,.074),(zf-.012,.068),(zf+.006,.062)],"chrome",24,"z",(sg*x,.652,0),(0,0,-1)); bulb("headlight",(sg*x,.652,zf+.022),.062); quad_=None; lathe("body@glass" if 0 else "body",[(zf+.002,.062),(zf-.006,.040),(zf-.010,.002)],"clear",20,"z",(sg*x,.652,0),(0,0,-1))
    [rbox("body",(0,y,zf+.030),(.410,.0045,.012),"chrome" if i%3==0 else "black",.004) for i,y in enumerate(np.linspace(.585,.722,8))]; rbox("body",(0,.655,zf+.018),(.050,.034,.008),"chrome",.012); rbox("body",(0,.655,zf+.010),(.036,.022,.006),"caliper",.008)
    zb=zf-.075
    f=lambda x,z,k=1:[(x,.395,z+.05),(x,.375,z+.01),(x,.400,z-.040*k),(x,.455,z-.055*k),(x,.505,z-.040*k),(x,.530,z+.01),(x,.510,z+.05)]
    def bumper(z,o,w=.90):
        R_=[]
        for x,d in((-w,.26),(-w+.02,.10),(-w+.12,.02),(-.4,0),(0,-.012),(.4,0),(w-.12,.02),(w-.02,.10),(w,.26)): R_.append([(x*(1 if abs(x)<w-.05 else 1),y+(.0 if o<0 else .07),z-o*d+(q-z)*(1 if o<0 else -1)*(.35 if abs(x)>w-.05 else 1)) for _,y,q in f(x,z)]+[(x,.45+(.0 if o<0 else .07),z-o*d+(.05 if o<0 else -.05))])
        loft("body",R_,"chrome",1,ends=1.)
    bumper(zb,-1); s.well("body","z",[(-.50,.300),(.50,.300),(.52,.355),(-.52,.355)],-1,.04,.9,"black","black",.012); [rbox("body",(sg*.36,.44,zb-.055),(.018,.075,.022),"chrome",.012,None,1) for sg in(-1,1)]; [rbox("body",(sg*.68,.330,zf-.004),(.075,.022,.012),"amber",.01) for sg in(-1,1)]; s.plate("z",0,.455,-1,.25,.054,lift=.115)
    # back: six red bars in a black panel
    s.well("body","z",[(-.72,.640),(.72,.640),(.73,.810),(-.73,.810)],1,.045,.97,"black","black",.02,None,"chrome",.008); part("taillight"); z=s.at("z",0,.72,1)[0][2]
    for sg in(-1,1): [rbox("taillight",(sg*(.36+.125*i),.725,z-.030-.008*i),(.046,.060,.012),"redlamp",.008) for i in range(3)]; rbox("body",(sg*.225,.725,z-.030),(.040,.060,.010),"lens",.008)
    lathe("body",[(z-.045,.050),(z-.010,.048),(z-.006,.040),(z-.004,.002)],"chrome",24,"z",(0,.725,0),(0,0,1)); bumper(2.51,1,.88); s.plate("z",0,.405,1,.25,.054,lift=.030)
    for sg in(-1,1): s.tips(sg*.52,.335,2.46,.036,1,False) if 0 else lathe("body",[(2.20,.036),(2.47,.040),(2.476,.036),(2.44,.031),(2.30,.002)],"chrome",18,"z",(sg*.52,.335,0),(0,0,1))
    # a lip on the boot
    y=s.at("y",0,2.30)[0][1]; loft("body",[[(x,y-.02,2.16),(x,y+.030*k,2.24),(x,y+.085*k,2.42),(x,y+.082*k,2.44),(x,y-.02,2.44)] + [(x,y-.03,2.30)] for x,k in((-.80,.5),(-.72,1),(-.3,1),(.3,1),(.72,1),(.80,.5))],"paint",1,ends=1.)
    s.wiper(-.50,.52,-.545,1,up=.09); s.wiper(.02,.50,-.560,1,up=.10); s.whip2 if 0 else None
    s.planks(.84,.22,-.80,1.20); [s.seat(sg*.40,s.seats[0][2],s.seats[0][3],"leather",.25,.60,True,.045,18) for sg in(-1,1)]; y,zz=s.seats[2][2],s.seats[2][3]; s.bench_seat(-.70,.70,y,zz,"leather",.50,(-.36,.36)); s.dash(.84,.895,-.38,-.40,low=.32,deep=.24); s.helm(-.40,.80,-.12,.185,24,3); s.pedals(-.40,.34,-.60); s.console(.22,.46,-.42,.52,.10); liner(s,[(-.44,.10),(.44,.10),(.42,1.0),(-.42,1.0)]); s.chassis(-1.9,1.95,.42); rbox("inside",(0,1.255,.10),(.115,.030,.013),"black",.012); quad("inside",(-.105,1.228,.115),(.105,1.228,.115),(.105,1.282,.115),(-.105,1.282,.115),"mirror",(0,0,1)); quad("inside",(-.60,.86,1.18),(.60,.86,1.18),(.56,.92,1.70),(-.56,.92,1.70),"trim",(0,1,0))
    K_=np.array((26,26,28.))
    def two(X,Y,Z,N,p_,k): q=np.clip((N[...,1]-.25)*8,0,1)*rim_(np.abs(X),.105,.330)*(1-rim_(Z,2.5,9)); q=np.maximum(q,np.clip((np.abs(N[...,0])-.5)*8,0,1)*rim_(Y,.345,.370)*rim_(Z,-1.05,1.05)); return np.array((148,62,18.))*(1-q[...,None])+K_*q[...,None]
    alloy(s.R,s.tw,.62,"s5",col="alloy",ring="chrome"); return dict(base=(148,62,18),two=two,metal=.5,number="Е 777 КХ",kinds=dict(leather=(34,33,34),alloy=(150,152,156)),marks=[("x",sg,"БИЗОН V8",-.88,.800,.046,(236,236,232)) for sg in(-1,1)])
# ================================================================================ boxes on wheels
def side4(s,wins,doors,belt,cards,pulls,ear,lean=0.,esize=(.115,.085,.06),kind="rubber",r=.03):
    """Doors and windows of both sides: wins / doors / cards / pulls run f, r."""
    for sg,l in((-1,"l"),(1,"r")):
        for d,w,o,c,q in zip("fr",wins,doors,cards,pulls):
            n="door_%s%s"%(d,l); s.window(n,"x",w,sg,r,kind=kind); part(n,(sg*s.W_,.8,min(z for z,_ in o)+.03),(0,1,0)); s.door(n,"x",o,sg); s.pull(n,q[0],q[1],sg); s.card(n,sg,c[0],c[1],c[2],c[3],belt=belt)
        s.ears("door_f"+l,ear[0],ear[1],sg,size=esize,lean=lean)
def jerry(p,x,y,z,k="paint",sg=1):
    """A can standing on its foot, flat side along X."""
    rbox(p,(x,y+.235,z),(.082,.215,.17),k,.035); [pipe(p,[(x,y+.445,z-.10+.065*i),(x,y+.485,z-.09+.065*i),(x,y+.485,z-.02+.065*i),(x,y+.445,z-.01+.065*i)],.010,k,6) for i in range(3)]; cyl(p,(x,y+.44,z+.12),(x,y+.485,z+.135),.024,"black",10); [quad(p,(x+o*.0835,y+a,z-b),(x+o*.0835,y+a,z+b),(x+o*.0835,y+c,z+b),(x+o*.0835,y+c,z-b),k,(o,0,0)) for o in(-1,1) for a,c,b in((.10,.36,.11),)]
def rack(s,x,z0,z1,y,n=7,h=.12,posts=4,k="black"):
    """A roof basket."""
    for sg in(-1,1): pipe("body",[(sg*x,y,z0),(sg*x,y,z1)],.016,k,8,1); pipe("body",[(sg*x,y+h,z0+.10),(sg*x,y+h,z1)],.014,k,8,1); [pipe("body",[(sg*x,y-.07,z),(sg*x,y+h,z)],.011,k,6,1) for z in np.linspace(z0+.10,z1,posts)]; pipe("body",[(sg*x,y,z0),(sg*x,y+h,z0+.10)],.014,k,8,1)
    [pipe("body",[(-x,y,z),(x,y,z)],.010,k,6,1) for z in np.linspace(z0,z1,n)]; [pipe("body",[(-x,y+h,z),(x,y+h,z)],.014,k,8,1) for z in(z0+.10,z1)]
def spare(s,c,ax,R=None,p="body",cover=None,rim=.60,sg=1,w=.10):
    """A wheel hung somewhere: axis x, y or z."""
    R=R or s.R; q={"x":0,"y":1,"z":2}[ax]; n=[0,0,0]; n[q]=sg; o=c[q]; C_=tuple(0 if i==q else v for i,v in enumerate(c)); f=lambda L,k,m=28:lathe(p,[(o+sg*a,r) for a,r in L],k,m,ax,C_,tuple(n))
    if cover: f([(-w,R*.55),(-w,R*.93),(-w*.7,R*1.01),(w*.7,R*1.01),(w*.98,R*.95),(w*1.06,R*.80),(w*1.10,R*.4),(w*1.10,.002)],cover); return
    f([(-w,R*rim),(-w,R*.93),(-w*.7,R),(w*.7,R),(w,R*.93),(w,R*rim)],"rubber",36); f([(w*.92,R*rim),(w*.80,R*rim*.94),(w*.25,R*rim*.86),(w*.45,R*.30),(w*.60,R*.20),(w*.60,.002)],"steelrim"); [f([(w*.62,.018),(w*.80,.016),(w*.82,.002)],"chrome",8) for _ in range(1)]
def cans(x,y,z): pass
def hooks(s,x,y,z,o=-1,k="caliper"): [torus("body",(sg*x,y,z),.034,.012,k,(1,0,0),14,6) for sg in(-1,1)]
def strut(a,b,r=.014,k="black",m=8,p="body"): pipe(p,[a,b],r,k,m,1)
def bench2(s,x,y,z0,z1,kind="seat",sg=1,back=.42,p="inside"):
    """A bench along the wall, looking inwards."""
    m,h=(z0+z1)/2,(z1-z0)/2; rbox(p,(x,y-.14,m),(.21,.045,h),kind,.03); rbox(p,(x+sg*.20,y+back*.5-.02,m),(.035,back*.5,h),kind,.03,rot((0,0,1),-sg*8)); [strut((x-sg*.16,y-.18,z),(x-sg*.12,y-.42,z),.013,"steel",6,p) for z in(z0+.12,z1-.12)]; [strut((x+sg*.12,y-.18,z),(x+sg*.12,y-.42,z),.013,"steel",6,p) for z in(z0+.12,z1-.12)]
@body
def taiga(s):
    s.W_=.905; ring=curves(W=[(-2.06,.80),(-1.9,.845),(-1.4,.880),(-.8,.900),(0,.905),(1.4,.905),(1.9,.895),(2.1,.87)],y0=[(-2.1,.50),(-1.,.44),(1.,.44),(2.1,.54)],sh=[(-2.06,1.055),(-1.7,1.075),(-.9,1.105),(-.78,1.115),(0,1.125),(2.1,1.130)],
        top=[(-2.06,1.075),(-1.8,1.115),(-1.2,1.155),(-.82,1.190),(-.62,1.62),(-.46,1.905),(-.10,1.965),(.6,1.985),(1.4,1.980),(1.9,1.955),(2.1,1.915)],wt=[(-2.06,.60),(-.82,.73),(-.50,.745),(0,.755),(1.9,.755),(2.1,.735)],drop=[(-2.06,.02),(-.82,.030),(-.45,.075),(.2,.080),(2.0,.080)],bow=[(-2.06,-.03),(-.9,-.05),(-.45,-.03),(.4,0),(2.1,.02)],tuck=.045,crease=.014,edge=.040,mid=.62,n6=.62)
    Z=[-2.02,-1.90,-1.42,-.96,-.78,-.50,-.12,.36,.86,1.36,1.80,2.02]
    s.shell(Z,lambda i:ring(Z[i]),5,bulge=((.0,.02,.025,.02,.02,.02),(.0,.03,.035,.03,.02,.01)),long={3:(1.2,0,11),4:(1.5,0,11),5:(.9,5,11)},across={4:(1.0,4,99)},corner=(1.6,1.6),edge=(1.4,1.2)); s.archkind="black"; s.arch("black",.055,.075,.36); s.lining(-.84,2.1,1.17)
    s.window("body","z",[(-.70,1.235),(0,1.250),(.70,1.235),(.665,1.845),(0,1.870),(-.665,1.845)],-1,.05,w=.020)
    f1=[(-.515,1.215),(-.375,1.815),(.415,1.835),(.425,1.215)]; f2=[(.535,1.215),(.525,1.835),(1.20,1.835),(1.225,1.215)]
    d1=[(-.655,.52),(-.690,.90),(-.655,1.15),(-.455,1.880),(.470,1.900),(.485,1.15),(.485,.52)]; d2=[(.490,.52),(.490,1.15),(.475,1.900),(1.255,1.900),(1.285,1.17),(1.24,.98),(1.03,.78),(.92,.52)]
    side4(s,(f1,f2),(d1,d2),lambda z:1.165,((-.60,.44,.58,1.15),(.54,1.18,.62,1.15)),((.36,1.045),(1.10,1.045)),(-.47,1.180),esize=(.10,.105,.05))
    for sg in(-1,1):
        s.window("body","x",[(1.355,1.215),(1.345,1.825),(1.90,1.810),(1.93,1.215)],sg,.05); s.strip("body","x",[(z,.985) for z in np.linspace(-.92,-.70,3)],.012,.008,"black",sg)
        rbox("body",(sg*.93,.475,-.03),(.085,.022,.74),"black",.016); [strut((sg*.72,.50,z),(sg*.90,.475,z),.018) for z in(-.55,.0,.50)]; [rbox("body",(sg*.935,.499,-.62+.135*i),(.062,.004,.012),"steel",.003) for i in range(10)]
    s.gap("y",[(-.70,-.80),(-.72,-1.4),(-.70,-1.97),(.70,-1.97),(.72,-1.4),(.70,-.80)],1,.005,False); [s.strip("body","y",[(sg*.34,-1.88),(sg*.38,-1.0)],.030,.012,"paint",1) for sg in(-1,1)]; [torus("body",(sg*.775,1.115,-1.72),.022,.007,"black",(0,0,1),12,5) for sg in(-1,1)]
    # snorkel up the right pillar
    pipe("body",[(.885,1.03,-1.02),(.965,1.05,-.98),(.965,1.22,-.80),(.880,1.75,-.56),(.860,2.02,-.50)],.034,"black",12,4); rbox("body",(.86,2.075,-.525),(.055,.060,.075),"black",.03,None,1); [rbox("body",(.86,2.045+.02*i,-.602),(.042,.005,.004),"plastic",.002) for i in range(4)]
    # face: slots, two round eyes, a winch in the bumper
    zf=s.at("z",0,.9,-1)[0][2]
    for i in range(7): x=-.27+.09*i; s.well("body","z",[(x-.026,.800),(x+.026,.800),(x+.026,1.000),(x-.026,1.000)],-1,.045,.86,"black","black",.012,None,"black",.005)
    for sg in(-1,1): s.well("body","z",[(sg*.575+.108*math.cos(a),.900+.108*math.sin(a)) for a in np.linspace(0,2*math.pi,17)[:-1]],-1,.05,.9,"lampback","black",0,None,"chrome",.012); bulb("headlight",(sg*.575,.900,zf+.036),.098,"lamp",-1,.05); lathe("body",[(zf+.004,.100),(zf-.012,.055),(zf-.016,.002)],"clear",22,"z",(sg*.575,.900,0),(0,0,-1)); lathe("body",[(zf+.01,.036),(zf-.022,.034),(zf-.028,.002)],"amber",14,"z",(sg*.755,.985,0),(0,0,-1))
    rbox("body",(0,.600,-2.18),(.90,.085,.075),"black",.03); [rbox("body",(sg*.90,.625,-2.08),(.055,.075,.15),"black",.03) for sg in(-1,1)]; [pipe("body",[(sg*.44,.66,-2.20),(sg*.42,.92,-2.22),(sg*.34,1.03,-2.20),(0,1.045,-2.20)],.022,"black",10,5) for sg in(-1,1)]; rbox("body",(0,.705,-2.17),(.30,.022,.07),"black",.01); cyl("body",(-.18,.765,-2.17),(.18,.765,-2.17),.050,"steel",14); [cyl("body",(sg*.18,.765,-2.17),(sg*.285,.765,-2.17),.068,"black",14) for sg in(-1,1)]; [cyl("body",(-.15+.03*i,.765,-2.17),(-.135+.03*i,.765,-2.17),.056,"alloy",12) for i in range(10)]; rbox("body",(0,.615,-2.262),(.125,.034,.010),"steel",.01); torus("body",(0,.585,-2.29),.034,.010,"caliper",(1,0,0),14,6)
    [torus("body",(sg*.80,.565,-2.275),.040,.013,"caliper",(1,0,0),16,6) for sg in(-1,1)]; rbox("body",(-.52,.690,-2.235),(.045,.045,.03),"black",.012); [(rbox("body",(sg*.68,.735,-2.20),(.052,.052,.045),"black",.02),lathe("headlight",[(-2.246,.042),(-2.248,.002)],"lamp",16,"z",(sg*.68,.735,0),(0,0,-1))) for sg in(-1,1)]
    P_=(0,.50,-2.262); pass
    # rack with a light bar, boxes, a spade, cans
    yt=2.055; rack(s,.70,-.30,1.95,yt,9); rbox("body",(0,yt+.055,-.335),(.60,.045,.035),"black",.014); [(rbox("headlight",(x,yt+.055,-.372),(.052,.030,.006),"led",.004)) for x in np.linspace(-.53,.53,9)]; part("headlight") if "headlight" not in M.PARTS else 0
    rbox("body",(-.30,yt+.145,.42),(.34,.125,.24),"crate",.02); [rbox("body",(-.30+q,yt+.145,.42),(.018,.130,.246),"belt",.006) for q in(-.2,.2)]; [rbox("body",(-.30+q,yt+.20,.178),(.022,.03,.010),"steel",.004) for q in(-.12,.12)]; loft("body",[[(x*a+.36,yt+.02+h*b,z) for x,h in((-1,.15),(-.85,.7),(-.4,1),(.4,1),(.85,.7),(1,.15),(.7,0),(-.7,0))] for z,a,b in((.16,.20,.14),(.24,.27,.22),(.62,.28,.23),(1.0,.27,.22),(1.08,.20,.14))],"canvas",1); [pipe("body",[(.07,yt+.03,z),(.13,yt+.20,z),(.36,yt+.262,z),(.59,yt+.20,z),(.65,yt+.03,z)],.010,"belt",5,3) for z in(.36,.86)]
    [jerry("body",-.50+.20*i,yt+.01,1.48,"caliper" if i==0 else "crate") for i in range(3)]; pipe("body",[(.60,yt+.06,.95),(.60,yt+.06,1.75)],.016,"wood",8,1); rbox("body",(.60,yt+.06,1.86),(.085,.008,.12),"steel",.006)
    # the back door with the spare wheel
    n=part("tailgate",(-.80,1.1,2.05),(0,1,0)); s.window("tailgate","z",[(-.62,1.235),(.62,1.235),(.60,1.80),(-.60,1.80)],1,.06,w=.018); s.door("tailgate","z",[(-.74,.62),(.74,.62),(.74,1.20),(.70,1.88),(-.70,1.88),(-.74,1.20)],1); z=s.at("z",0,.95,1)[0][2]; rbox("tailgate",(.10,.93,z+.02),(.12,.12,.05),"black",.02); spare(s,(.10,.93,z+.155),"z",s.R*.98,"tailgate",w=.105); rbox("tailgate",(.62,1.02,z+.015),(.045,.022,.018),"black",.01); [cyl("body",(-.765,y,z+.012),(-.765,y+.10,z+.012),.016,"black",8) for y in(.75,1.10)]
    part("taillight")
    for sg in(-1,1): zz=s.at("z",sg*.80,.90,1)[0][2]; rbox("body",(sg*.805,.90,zz+.008),(.050,.125,.022),"black",.012); [rbox("taillight" if k=="redlamp" else "body",(sg*.805,y,zz+.031),(.036,.030,.006),k,.005) for y,k in((.975,"redlamp"),(.900,"amber"),(.830,"lens"))]
    rbox("body",(0,.575,2.14),(.88,.075,.060),"black",.03); [torus("body",(sg*.82,.545,2.22),.040,.013,"caliper",(1,0,0),16,6) for sg in(-1,1)]; rbox("body",(0,.50,2.20),(.035,.030,.07),"steel",.008); lathe("body",[(.52,.012),(.56,.012),(.575,.028),(.60,.030),(.62,.018),(.625,.002)],"chrome",14,"y",(0,0,2.25))
    quad("body",(-.52-.24,.52,2.202),(-.52+.24,.52,2.202),(-.52+.24,.628,2.202),(-.52-.24,.628,2.202),"number",(0,0,1),4.); quad("body",(-.24,.545,-2.274+.018),(.24,.545,-2.274+.018),(.24,.655,-2.274+.018),(-.24,.655,-2.274+.018),"number",(0,0,-1),4.) if 0 else quad("body",(.22,.548,-2.257),(.70-.0,.548,-2.257),(.70,.655,-2.257),(.22,.655,-2.257),"number",(0,0,-1),4.)
    s.wiper(-.46,.44,1.28,1,"z",.16); s.wiper(.06,.42,1.285,1,"z",.18)
    s.planks(.80,.62,-.86,2.0); s.seat(-.40,.82,.02,"cloth",.25,.62); s.seat(.40,.82,.02,"cloth",.25,.62); s.bench_seat(-.74,.74,.82,.84,"cloth",.56,(-.40,.40)); s.dash(.80,1.215,-.58,-.40,low=.36,deep=.18,flat=True); s.helm(-.40,1.16,-.36,.19,30,4); s.pedals(-.40,.74,-.74); s.console(.62,.86,-.56,.36); liner(s,[(-.62,-.30),(.62,-.30),(.62,1.85),(-.62,1.85)]); s.chassis(-1.95,2.0,.44); lathe("inside",[(z,.0) for z in(0,1)],"trim",3) if 0 else None; rbox("inside",(0,1.80,-.30),(.115,.034,.013),"black",.012); quad("inside",(-.105,1.770,-.285),(.105,1.770,-.285),(.105,1.830,-.285),(-.105,1.830,-.285),"mirror",(0,0,1))
    alloy(s.R,s.tw,.52,"steel","mud",bolts=6); return dict(base=(62,70,50),metal=.1,matt=.35,number="К 412 ТА",style="old",kinds=dict(steelrim=(206,208,204)),marks=[("x",sg,"ТАЙГА",-.85 if 0 else 0.0,.87,.105,(226,226,214)) for sg in(-1,1)])
def tablet(p,x,y,z,w,h,o,k="number",den=4.): quad(p,(x-w,y-h,z),(x+w,y-h,z),(x+w,y+h,z),(x-w,y+h,z),k,(0,0,o),den)
def boxring(w,y0,y1,r=.10,tuck=.02,crown=.02,mid=.55,low=.30):
    """Half of a box with round edges at the top."""
    h=y1-y0; return [(w-tuck,y0,0.),(w,y0+low*h,0.),(w,y0+mid*h,0.),(w,y1-r,0.),(w-r*.29,y1-r*.29,0.),(w-r,y1,0.),(w*.5,y1+crown,0.),(0,y1+crown*1.25,0.)]
def busseat(x,y,z,kind="cloth",w=.215,h=.62,o=1,handle="yellow",p="inside"):
    """A slim shell with two pads; o=1 looks forward."""
    y-=.10; rbox(p,(x,y+.005,z),(w,.035,.215),kind,.03); rbox(p,(x,y+h*.5,z+o*.215),(w,h*.5,.035),kind,.03,rot((1,0,0),o*9)); rbox(p,(x,y+h*.52,z+o*.262),(w*1.02,h*.46,.012),"plastic",.02,rot((1,0,0),o*9)); [strut((x+a,y-.03,z),(x+a,y-.34,z),.016,"steel",6,p) for a in(-w*.55,w*.55)]
    if handle: pipe(p,[(x-w*.7,y+h*.98,z+o*.29),(x-w*.6,y+h*1.07,z+o*.30),(x+w*.6,y+h*1.07,z+o*.30),(x+w*.7,y+h*.98,z+o*.29)],.013,handle,6,2)
def roundlamp(s,x,y,r=.095,sg_=-1,part_="headlight",k="lamp",ring="chrome",d=.05):
    """A round eye let into the skin, both sides."""
    for sg in(-1,1): z=s.at("z",sg*x,y,sg_)[0][2]; s.hole("z",[(sg*x+(r+.006)*math.cos(a),y+(r+.006)*math.sin(a)) for a in np.linspace(0,2*math.pi,21)[:-1]],sg_); o=sg_; lathe("body",[(z-o*.045,r*1.02),(z+o*.004,r*1.10),(z+o*.014,r*1.04),(z+o*.004,r*.97)],ring,26,"z",(sg*x,y,0),(0,0,o)); bulb(part_,(sg*x,y,z+o*.000),r*.97,k,o,d); lathe("body",[(z+o*.002,r*.97),(z+o*.018,r*.55),(z+o*.022,.002)],"clear" if sg_<0 else "clearred",22,"z",(sg*x,y,0),(0,0,o))
def tail3(s,x,y,o=1,w=.045,h=.040,ks=("redlamp","amber","lens"),frame="black",vert=True):
    """Three lights in a frame, both sides."""
    for sg in(-1,1):
        n=len(ks); z=s.at("z",sg*x,y,o)[0][2]; rbox("body",(sg*x,y,z+o*.010),(w+.014,h*n+.012,.022) if vert else (w*n+.012,h+.014,.022),frame,.012)
        for i,k in enumerate(ks): q=(n-1)/2-i; c=(sg*x,y+q*2*h,z+o*.034) if vert else (sg*(x-q*2*w),y,z+o*.034); rbox("taillight" if k=="redlamp" else "body",c,(w,h*.88,.006) if vert else (w*.92,h,.006),k,.005); part("taillight") if "taillight" not in M.PARTS else 0
@body
def baton(s):
    s.W_=.955; ring=curves(W=[(-2.14,.74),(-2.02,.86),(-1.8,.925),(-1.4,.950),(-.8,.955),(1.6,.955),(1.95,.925),(2.10,.87),(2.20,.76)],y0=[(-2.2,.50),(-1.8,.45),(0,.44),(1.8,.46),(2.2,.52)],sh=[(-2.14,1.205),(-1.9,1.255),(-1.6,1.285),(-1.2,1.300),(2.2,1.300)],
        top=[(-2.14,1.235),(-2.03,1.330),(-1.92,1.660),(-1.80,1.920),(-1.60,2.035),(-1.2,2.080),(0,2.095),(1.6,2.085),(1.95,2.030),(2.10,1.930),(2.20,1.780)],wt=[(-2.14,.55),(-1.9,.70),(-1.6,.770),(-1.2,.800),(1.6,.800),(2.0,.74),(2.2,.62)],drop=[(-2.14,.03),(-1.9,.060),(-1.6,.120),(-1.2,.160),(1.7,.160),(2.2,.12)],bow=[(-2.14,-.07),(-1.8,-.06),(-1.2,-.02),(0,0),(1.8,.03),(2.2,.06)],tuck=.050,crease=.012,edge=.030,mid=.60,n6=.60)
    Z=[-2.10,-2.02,-1.91,-1.78,-1.56,-1.20,-.80,-.2,.5,1.1,1.62,1.92,2.08,2.16]
    s.shell(Z,lambda i:ring(Z[i]),4,bulge=((.0,.045,.06,.05,.035),(.0,.02,.03,.03,.03)),long={3:(.8,2,12)},corner=(0,0)); s.arch("paint",.018,.030,.34); s.lining(-2.2,2.3,1.33,(196,190,176),(92,112,116))
    s.window("body","z",[(-.690,1.375),(-.04,1.395),(-.04,1.880),(-.30,1.880),(-.605,1.820)],-1,(.06,.02,.02,.06,.08),w=.020,kind="rubber"); s.window("body","z",[(.690,1.375),(.04,1.395),(.04,1.880),(.30,1.880),(.605,1.820)][::-1],-1,(.08,.06,.02,.02,.06),w=.020,kind="rubber")
    fw=[(-1.660,1.375),(-1.545,1.800),(-1.36,1.835),(-.905,1.835),(-.895,1.375)]; fd=[(-1.745,.98),(-1.735,1.30),(-1.600,1.850),(-1.42,1.905),(-.840,1.905),(-.830,1.30),(-.830,.52),(-.86,.50)]
    fd=[(-1.76,1.00),(-1.745,1.30),(-1.605,1.850),(-1.42,1.905),(-.840,1.905),(-.830,1.30),(-.830,.72),(-.90,.86),(-1.22,1.00)]
    for sg,l in((-1,"l"),(1,"r")):
        n="door_f"+l; s.window(n,"x",fw,sg,.05,w=.018); part(n,(sg*s.W_,.8,-1.72),(0,1,0)); s.door(n,"x",fd,sg); s.pull(n,-.955,1.215,sg,kind="chrome"); s.card(n,sg,-1.66,-.90,.98,1.31,belt=lambda z:1.33,rest=False); s.ears(n,-1.60,1.330,sg,"black",(.075,.115,.035),.13); rbox("body",(sg*.90,.40,-.72),(.06,.018,.20),"steel",.010)
        for a,b in((-.66,.04),(.16,.86),(.98,1.62)): s.window("body","x",[(a,1.385),(b,1.385),(b,1.825),(a,1.825)],sg,.07,w=.020)
        s.strip("body","x",[(z,1.245) for z in np.linspace(-1.98,2.02,26)],.014,.012,"paint",sg); s.strip("body","x",[(z,1.160) for z in np.linspace(-.80,1.95,16)],.006,.007,"chrome",sg); s.strip("body","x",[(z,.545) for z in np.linspace(-.70,.72,8)],.010,.008,"paint",sg); s.strip("body","x",[(z,1.962) for z in np.linspace(-1.50,1.75,18)],.012,.022,"paint",sg)
    # the sliding door on the right, filler, vents
    s.gap("x",rounded([(-.72,.52),(.10,.52),(.10,1.89),(-.72,1.89)],.05),1,.005); s.pull("body",.02,1.10,1,kind="chrome"); s.gap("x",rounded([(1.68,.98),(1.84,.98),(1.84,1.12),(1.68,1.12)],.04),-1,.0035); s.well("body","x",[(1.70,1.42),(1.86,1.42),(1.83,1.76),(1.70,1.76)],1,.03,.92,"black","black",.02,None,"paint",.008); slats(s,"x",1,[[(1.715,1.455+.045*i),(1.845-.004*i,1.455+.045*i)] for i in range(7)],.012,.004,"paint"); s.well("body","x",[(1.70,1.42),(1.86,1.42),(1.83,1.76),(1.70,1.76)],-1,.03,.92,"black","black",.02,None,"paint",.008); slats(s,"x",-1,[[(1.715,1.455+.045*i),(1.845-.004*i,1.455+.045*i)] for i in range(7)],.012,.004,"paint")
    # face
    roundlamp(s,.585,.895,.100); s.well("body","z",[(-.36,.780),(.36,.780),(.40,.840),(.36,.965),(-.36,.965),(-.40,.840)],-1,.05,.94,"black","black",.03,None,"chrome",.010); [pipe("body",[(x,.815+.038*i,s.at("z",x,.815+.038*i,-1)[0][2]+.012) for x in np.linspace(-.37,.37,9)],.0075,"paint",6,1) for i in range(4)]; P_,N=s.at("z",0,1.125,-1); lathe("body",[(P_[2]+.01,.062),(P_[2]-.010,.058),(P_[2]-.016,.040),(P_[2]-.014,.002)],"chrome",24,"z",(0,1.125,0),(0,0,-1)); rbox("body",(0,1.125,P_[2]-.018),(.030,.012,.004),"caliper",.004)
    for sg in(-1,1): P_,N=s.at("z",sg*.64,1.110,-1); lathe("body",[(P_[2]+.012,.040),(P_[2]-.012,.038),(P_[2]-.020,.026),(P_[2]-.022,.002)],"amber",18,"z",(sg*.64,1.110,0),(0,0,-1)); s.strip("body","z",[(sg*.06,1.195),(sg*.30,1.155),(sg*.62,1.215)],.008,.008,"chrome",-1)
    W_=lambda z,o:[[(x,y+dy,z-o*d+o*q) for dy,q in((-.065,-.03),(-.075,.0),(-.030,.030),(.030,.030),(.075,.0),(.065,-.03),(0,-.05))+((.0,-.05),)] for x,y,d in((-.93,.56,.34),(-.92,.56,.12),(-.80,.56,.030),(-.4,.56,0),(0,.56,-.012),(.4,.56,0),(.80,.56,.030),(.92,.56,.12),(.93,.56,.34))]
    loft("body",W_(-2.235,-1),"chrome",1,ends=1.); loft("body",W_(2.265,1),"chrome",1,ends=1.); tablet("body",0,.560,-2.285,.25,.054,-1); rbox("body",(0,.560,-2.279),(.262,.064,.004),"black",.003); tablet("body",-.42,.900,s.at("z",-.42,.90,1)[0][2]+.020,.25,.054,1); rbox("body",(-.42,.900,s.at("z",-.42,.9,1)[0][2]+.010),(.262,.064,.008),"black",.005); [torus("body",(sg*.44,.47,-2.24),.036,.012,"caliper",(1,0,0),14,6) for sg in(-1,1)]
    # back: two leaves, round lights, a ladder, a spare on the roof
    for a in(-1,1): s.window("tailgate" if a>0 else "body","z",[(a*.05,1.395),(a*.60,1.395),(a*.56,1.80),(a*.05,1.80)][::a],1,.06,w=.018)
    part("tailgate",(.70,1.1,2.10),(0,1,0)); s.door("tailgate","z",[(.005,.60),(.70,.60),(.72,1.30),(.655,1.85),(.005,1.85)],1); s.gap("z",[(-.005,.60),(-.70,.60),(-.72,1.30),(-.655,1.85),(-.005,1.85)],1,.005); rbox("tailgate",(.07,1.18,s.at("z",.07,1.18,1)[0][2]+.018),(.045,.014,.016),"chrome",.01)
    [ (lambda z:(rbox("body",(sg*.76,1.02,z+.008),(.050,.115,.020),"black",.02),lathe("taillight",[(z+.026,.042),(z+.036,.034),(z+.038,.002)],"redlamp",18,"z",(sg*.76,1.075,0),(0,0,1)),lathe("body",[(z+.026,.040),(z+.034,.030),(z+.036,.002)],"amber",18,"z",(sg*.76,.970,0),(0,0,1))))(s.at("z",sg*.76,1.02,1)[0][2]) for sg in(-1,1)]; part("taillight") if "taillight" not in M.PARTS else 0
    yt=2.150; rack(s,.60,-.70,1.55,yt,8,.09,4); spare(s,(.0,yt+.085,1.02),"y",s.R*.97,w=.085); loft("body",[[(x*a-.24,yt+.02+h*b,z) for x,h in((-1,.15),(-.85,.7),(-.4,1),(.4,1),(.85,.7),(1,.15),(.7,0),(-.7,0))] for z,a,b in((-.48,.22,.12),(-.40,.30,.19),(.0,.31,.20),(.36,.30,.19),(.44,.22,.12))],"canvas",1); rbox("body",(.30,yt+.12,-.05),(.20,.10,.30),"crate",.02); [pipe("body",[(x,.70,2.27),(x,1.95,2.24),(x,2.16,1.98),(x,yt,1.60)],.013,"black",7,3) for x in(-.62,-.34)]; [pipe("body",[(-.62,y,2.262-.012*i),(-.34,y,2.262-.012*i)],.010,"black",6,1) for i,y in enumerate(np.linspace(.80,1.90,6))]
    rbox("body",(0,2.115,-1.15),(.17,.020,.20),"paint",.02); lathe("body",[(2.09,.075),(2.13,.075),(2.15,.095),(2.165,.09),(2.17,.002)],"black",18,"y",(.45,0,-1.05))
    s.wiper(-.42,.36,1.425,1,"z",.10); s.wiper(.12,.36,1.440,1,"z",.10)
    D_=s.seats[0]; s.planks(.88,.68,-1.96,2.05); s.seat(-.44,D_[2],D_[3],"leather",.23,.56,True,.02,8); s.seat(.44,D_[2],D_[3],"leather",.23,.56,True,.02,8); loft("inside",[[(x*w,y,z) for x,y in((-1,.70),(-1,.98),(-.7,1.07),(.7,1.07),(1,.98),(1,.70))] for z,w in((-1.86,.17),(-1.60,.19),(-1.0,.20),(-.72,.18))],"trim",1,ends=1.); s.dash(.82,1.235,-1.66,-.44,low=.30,deep=.16,flat=True,screen=False); s.helm(-.44,1.20,-1.52,.205,46,2); s.pedals(-.44,.82,-1.86); [bench2(s,sg*.66,.90,-.10,1.95,"leather",sg,.44) for sg in(-1,1)]; [quad("inside",(-.9,.68,z),(.9,.68,z),(.9,1.30,z),(-.9,1.30,z),"trim",(0,0,o)) for z,o in((-.70,1),(-.72,-1))] if 0 else None; liner(s,[(-.62,-1.5),(.62,-1.5),(.62,1.7),(-.62,1.7)]); s.chassis(-1.95,2.0,.42)
    B_=np.array((192,190,178.))
    def two(X,Y,Z,N,p_,k): q=np.clip((Y-1.245-.0*Z)/.006+.5,0,1); q=np.where(np.abs(Z)<2.6,q,0); return np.array((80,98,102.))*(1-q[...,None])+B_*q[...,None]
    alloy(s.R,s.tw,.56,"steel","road",bolts=5,ring="chrome"); return dict(base=(80,98,102),two=two,metal=.1,number="О 452 УА",style="old",kinds=dict(steelrim=(222,222,212),leather=(96,62,42)),marks=[("x",sg,"БАТОН",.30,.86,.13,(226,226,216)) for sg in(-1,1)])
def ledsign(text,col=(255,170,30)):
    """Painter of a dot display."""
    def f(c,g,k,X,Y,Z,N,U,V,px):
        if k!="led_": return c
        im=_txt(text,90); a=(X-X.min())/max(1e-6,np.ptp(X)); a=a if N[...,2].mean()>0 else 1-a; b=(Y-Y.min())/max(1e-6,np.ptp(Y)); u=(a-.04)/.92; v=1-(b-.16)/.68; m=(u>0)&(u<1)&(v>0)&(v<1); t_=np.zeros(X.shape); t_[m]=im[np.clip((v[m]*im.shape[0]).astype(int),0,im.shape[0]-1),np.clip((u[m]*im.shape[1]).astype(int),0,im.shape[1]-1)]; return np.array((14,14,16.))*(1-t_[...,None])+np.array(col,float)*t_[...,None]
    return f
@body
def marshrut(s):
    s.W_=1.268; f=[M.smooth(q) for q in([(-5.02,1.06),(-4.90,1.185),(-4.70,1.250),(-4.4,1.268),(4.2,1.270),(4.52,1.255),(4.66,1.205),(4.74,1.10)],[(-5.02,2.80),(-4.86,2.90),(-4.5,2.965),(-4.,2.98),(4.3,2.98),(4.6,2.94),(4.74,2.86)],[(-5.02,.42),(-4.4,.36),(4.2,.36),(4.74,.44)])]
    Z=[-4.98,-4.89,-4.72,-4.40,-3.4,-2.2,-.8,.8,2.2,3.4,4.24,4.52,4.65,4.72]
    s.shell(Z,lambda i:boxring(f[0](Z[i]),f[2](Z[i]),f[1](Z[i]),.16,.03,.03,.50,.24),5,bulge=((.02,.065,.075,.0,-.03,-.03),(.0,.025,.03,.01,.0,.0)),long={0:(2,1,12)}); s.arch("black",.004,.018,.40); s.lining(-5.1,4.8,1.28,(206,206,200),(96,104,112))
    ws=[(-1.06,1.270),(-.55,1.225),(0,1.215),(.55,1.225),(1.06,1.270),(1.055,2.40),(.55,2.425),(0,2.43),(-.55,2.425),(-1.055,2.40)]; s.window("body","z",ws,-1,.08,w=.022,kind="rubber"); s.strip("body","z",[(0,y) for y in np.linspace(1.225,2.425,10)],.008,.006,"rubber",-1)
    s.window("body","z",[(-.92,2.500),(.92,2.500),(.90,2.760),(-.90,2.760)],-1,.05,w=.014,glass="black"); P_,N=s.at("z",0,2.63,-1); [quad("headlight" if 0 else "body",(-.82,2.535,P_[2]-.004),(.82,2.535,P_[2]-.004),(.82,2.725,P_[2]+.020),(-.82,2.725,P_[2]+.020),"led_",(0,.1,-1),4.)]
    # side windows, a door of two leaves in front on the right
    wl=[(-4.50,-3.52),(-3.38,-2.16),(-2.06,-.84),(-.74,.48),(.58,1.80),(1.90,3.12),(3.22,4.36)]
    for sg in(-1,1):
        for i,(a,b) in enumerate(wl):
            if sg>0 and i==0: continue
            s.window("body","x",[(a,1.330 if i else 1.22),(b,1.330),(b,2.430),(a,2.430)],sg,.07,w=.014); 
            if i: s.strip("body","x",[(z,2.10) for z in np.linspace(a+.02,b-.02,4)],.007,.004,"rubber",sg)
        s.strip("body","x",[(z,.700) for z in np.linspace(-4.2,-3.42,4)],.012,.008,"plastic",sg) if sg<0 else None; [s.strip("body","x",[(z,.700) for z in np.linspace(a,b,int((b-a)/.4)+2)],.012,.008,"plastic",sg) for a,b in((-2.08,2.08),(3.42,4.40))]
        for a,b in((-1.9,-.8),(-.7,.4),(.5,1.6)): s.gap("x",rounded([(a,.40),(b,.40),(b,.66),(a,.66)],.03),sg,.004)
        for z in(-4.55,-1.95,0.0,1.95,4.35): P_,N=s.at("x",z,.90,sg); rbox("body",tuple(P_+N*.004),(.006,.018,.045),"amber",.004)
        for a,b in((-4.42,-3.5),): s.gap("x",[(a,.42),(a,1.20),(b,1.20)],sg,.004,False) if sg<0 else None
        s.gap("x",rounded([(3.55,.75),(4.30,.75),(4.30,1.18),(3.55,1.18)],.03),sg,.004); slats(s,"x",sg,[[(z,.83+.07*i) for z in np.linspace(3.62,4.23,5)] for i in range(5)],.012,.006)
    n=part("door_fr",(1.25,1.4,-4.55),(0,1,0)); 
    for a,b in((-4.545,-4.075),(-4.055,-3.585)): s.window("door_fr","x",[(a+.06,.62),(b-.05,.62),(b-.05,2.36),(a+.06,2.36)],1,.05,w=.016); s.gap("x",[(b,.42),(b,2.44)],1,.006,False)
    s.door("door_fr","x",[(-4.56,.42),(-3.57,.42),(-3.57,2.45),(-4.56,2.45)],1); [pipe("door_fr",[(1.215,1.05,z),(1.175,1.08,z),(1.175,1.60,z),(1.215,1.63,z)],.014,"yellow",8,2) for z in(-4.16,-3.97)]
    # face
    L=lamps(s,[(.46,.760),(1.00,.770),(1.075,.850),(1.060,.985),(.60,.965),(.45,.880)],.07,r=.03)
    for c,sg in zip(L,(1,-1)):
        z=c[2]-.02
        for x in(.60,.76,.92): bulb("headlight",(sg*x,.862,z+.004+.02*(x-.6)),.066,"lamp",-1,.04)
        rbox("body",(sg*1.02,.885,z+.03),(.026,.060,.006),"amber",.005)
    s.gap("z",[(-1.10,.700),(0,.690),(1.10,.700)],-1,.005,False); s.well("body","z",[(-.60,.480),(.60,.480),(.62,.620),(-.62,.620)],-1,.05,.94,"black","black",.03,None,"black",.010); [pipe("body",[(x,.515+.035*i,s.at("z",x,.52,-1)[0][2]+.014) for x in(-.58,0,.58)],.006,"plastic",6,1) for i in range(3)]; s.plate("z",0,.80,-1); P_,N=s.at("z",0,1.02,-1); rbox("body",(0,1.02,P_[2]-.004),(.17,.045,.010),"chrome",.012); s.strip("body","z",[(x,1.165) for x in np.linspace(-1.0,1.0,13)],.012,.006,"chrome",-1)
    for sg in(-1,1): s.well("body","z",[(sg*.72,.480),(sg*.96,.500),(sg*.96,.610),(sg*.72,.600)][::sg],-1,.03,.86,"black","black",.02,"clear","black",.006); bulb("headlight",(sg*.84,.55,s.at("z",sg*.84,.55,-1)[0][2]+.022),.040)
    for sg in(-1,1): pipe("body",[(sg*1.02,2.74,-4.96),(sg*1.12,2.70,-5.16),(sg*1.20,2.52,-5.26),(sg*1.22,2.36,-5.26)],.022,"black",8,3); rbox("body",(sg*1.225,2.10,-5.25),(.105,.24,.055),"black",.04,None,1); quad("body",(sg*1.225-.085,1.89,-5.192),(sg*1.225+.085,1.89,-5.192),(sg*1.225+.085,2.30,-5.192),(sg*1.225-.085,2.30,-5.192),"mirror",(0,0,1))
    s.wiper(-.95,.80,1.275,1,"z",.12); s.wiper(.95,.80,1.275,-1,"z",.12)
    # back
    s.window("body","z",[(-.98,1.55),(.98,1.55),(.96,2.38),(-.96,2.38)],1,.08,w=.018); s.gap("z",rounded([(-.92,.55),(.92,.55),(.92,1.40),(-.92,1.40)],.05),1,.005); s.well("body","z",[(-.50,1.02),(.50,1.02),(.50,1.32),(-.50,1.32)],1,.04,.95,"black","black",.03,None,"black",.008); [pipe("body",[(x,1.06+.045*i,s.at("z",x,1.06,1)[0][2]-.010) for x in(-.48,0,.48)],.010,"plastic",6,1) for i in range(6)]
    tail3(s,1.02,1.12,1,.055,.062,("redlamp","amber","lens")); tail3(s,.92,2.68,1,.05,.030,("redlamp",)); s.plate("z",0,.74,1); rbox("body",(0,.45,4.755),(1.05,.075,.035),"plastic",.03); [lathe("body",[(4.60,.045),(4.80,.045),(4.80,.038),(4.66,.036),(4.66,.002)],"steel",16,"z",(-.80,.42,0),(0,0,1))]
    P_,N=s.at("z",0,2.60,1); quad("body",(-.24,2.52,P_[2]+.012),(.24,2.52,P_[2]+.012),(.24,2.68,P_[2]-.004),(-.24,2.68,P_[2]-.004),"led_",(0,.1,1),4.)
    # roof
    for z,l in((-2.6,.75),(1.7,.85)): loft("body",[[(x*w,y,zz) for x,y in((-1,2.96),(-1,3.10+h*.3),(-.85,3.10+h),(.85,3.10+h),(1,3.10+h*.3),(1,2.96))] for zz,w,h in((z-l,.60,.0),(z-l*.86,.66,.075),(z+l*.86,.66,.075),(z+l,.60,.0))],"white",1); [s.fills.append(None)]; [rbox("body",(x,3.192,z+q),(.24,.012,.20),"black",.004) for x in(-.32,.32) for q in(-.3,.3)]
    [rbox("body",(0,3.02,z),(.34,.025,.30),"white",.02) for z in(-4.0,-.45,3.9)]
    # inside
    s.planks(1.20,.72,-4.80,4.60,"grey"); liner(s,[(-.98,-4.55),(.98,-4.55),(.98,4.4),(-.98,4.4)],.05); D_=s.seats[0]; s.seat(D_[1],D_[2],D_[3],"cloth",.24,.66); s.dash(1.12,1.270,-4.62,-.74,low=.40,deep=.16,flat=True); s.helm(-.74,1.235,-4.44,.235,52,4); s.pedals(-.74,.86,-4.74); rbox("inside",(-.28,1.20,-3.62),(.02,.46,.02),"yellow",.01); quad("inside",(-1.2,.72,-3.66),(-.28,.72,-3.66),(-.28,1.62,-3.66),(-1.2,1.62,-3.66),"trim",(0,0,-1)); quad("inside",(-1.2,.72,-3.64),(-.28,.72,-3.64),(-.28,1.62,-3.64),(-1.2,1.62,-3.64),"trim",(0,0,1))
    [busseat(a[1],a[2],a[3],"cloth",.215 if abs(a[1])>.5 else .20) for a in s.seats[1:]]
    for z in(-3.2,-1.4,.1,1.6,2.7): [strut((sg*.44,.72,z),(sg*.44,2.86,z),.016,"yellow",8,"inside") for sg in(-1,1)]
    [pipe("inside",[(sg*.44,2.42,z) for z in(-3.2,-.3,2.7)],.014,"yellow",8,2) for sg in(-1,1)]; [torus("inside",(sg*.44,2.31,z),.045,.009,"black",(0,0,1),12,5) for sg in(-1,1) for z in np.linspace(-2.8,2.3,7)]; rbox("inside",(.44,1.45,-3.2),(.07,.11,.05),"orange",.02); [quad("inside",(sg*.30-.06,2.885,-4.2),(sg*.30+.06,2.885,-4.2),(sg*.30+.06,2.885,4.2),(sg*.30-.06,2.885,4.2),"led",(0,-1,0)) for sg in(-1,1)]
    pass
    s.chassis(-4.6,4.5,.55)
    B_=np.array((34,66,106.)); W2=np.array((202,204,202.)); K_=np.array((22,24,27.)); O_=np.array((190,116,34.)); lb=ledsign("12  МОНОЛИТ - ЦЕНТР")
    def two(X,Y,Z,N,p_,k):
        c=np.ones(X.shape+(3,))*B_; u=np.clip((Y-2.475)/.006+.5,0,1)[...,None]; c=c*(1-u)+W2*u; b=rim_(Y,1.275,2.475,.006)*np.clip((np.abs(N[...,0])-.3)*6,0,1)*rim_(Z,-4.66,4.46,.006); b=np.maximum(b,rim_(Y,1.20,2.475,.006)*np.clip((-N[...,2]-.3)*6,0,1)); b=np.maximum(b,rim_(Y,1.50,2.44,.006)*np.clip((N[...,2]-.5)*6,0,1))[...,None]; c=c*(1-b)+K_*b
        w=.10*np.sin(Z*.65+.6)+.04*Z; q=rim_(Y-w,.94,1.02,.005)*np.clip((np.abs(N[...,0])-.5)*6,0,1); c=c*(1-q[...,None])+O_*q[...,None]; q=rim_(Y-w,1.03,1.05,.005)*np.clip((np.abs(N[...,0])-.5)*6,0,1); return c*(1-q[...,None])+W2*q[...,None]
    alloy(s.R,s.tw,.60,"steel","road",bolts=10); return dict(base=(34,66,106),two=two,metal=.2,number="АВ 412 77",over=lb,signs=dict(led_=("12 МОНОЛИТ-ЦЕНТР",(14,14,16),(255,170,30))),style="civil",kinds=dict(led_=(14,14,16),cloth=(44,70,112),steelrim=(188,190,192)),marks=[("x",sg,"МОНОЛИТ ТРАНС",.05,.560+.0,.150,(240,240,236)) for sg in(-1,1)])
@body
def ulitka(s):
    s.W_=1.03; ring=curves(W=[(-3.30,.82),(-3.12,.93),(-2.7,.99),(-1.95,1.02),(-1.0,1.03)],y0=[(-3.3,.38),(-2.7,.34),(-1.0,.34)],sh=[(-3.30,.985),(-3.0,1.045),(-2.4,1.130),(-1.9,1.175),(-1.0,1.19)],top=[(-3.30,1.005),(-3.05,1.090),(-2.62,1.230),(-2.42,1.310),(-2.02,1.80),(-1.72,2.065),(-1.4,2.13),(-1.0,2.14)],
        wt=[(-3.30,.58),(-2.45,.80),(-1.9,.84),(-1.0,.86)],drop=[(-3.3,.02),(-2.45,.04),(-1.9,.07),(-1.0,.08)],bow=[(-3.3,-.09),(-2.45,-.10),(-1.7,-.06),(-1.0,0)],tuck=.045,crease=.018,edge=.050,mid=.60,n6=.60)
    Z=[-3.24,-3.12,-2.86,-2.50,-2.38,-2.02,-1.74,-1.40,-.96]
    s.shell(Z,lambda i:ring(Z[i]),4,bulge=((.02,.075,.075,.045,.04),0),caps=(1,0),long={2:(1.0,1,9),4:(.8,0,9)}); s.lining(-2.56,-.9,1.26)
    zb=[-1.02,-.96,-.40,.6,1.6,2.6,3.42,3.50]; w=1.165
    s.shell(zb,lambda i:[(x*(1 if 0<i<7 else .985),y,z) for x,y,z in boxring(w,.52,3.02 if 0<i<7 else 3.0,.10,.0,.03,.5,.25)],5,bulge=((0,)*6,(0,.004,.008,.008,.004,0)),long={0:(2,0,99),4:(.6,0,99),5:(.6,0,99)},corner=(1.5,1.5),edge=(1.5,1.5),bottom=True); s.arch("black",.006,.020,.36); s.lining(-1.1,3.6,1.42,(224,216,200),(150,112,76))
    za=[-2.60,-2.50,-2.20,-1.60,-.94]; s.shell(za,lambda i:[(x,y,z) for x,y,z in boxring(1.11-(.05 if i==0 else 0),2.10+(.12,.05,.0,.0,.0)[i],3.00-(.10,.02,0,0,0)[i],.13,.0,.03,.5,.25)],5,caps=(1,0),bulge=((0,.03,.05,.05,.04,.02),0),long={0:(1.2,1,9)},corner=(.4,0),bottom=True); s.lining(-2.7,-.9,1.0,(224,216,200),(224,216,200))
    s.window("body","y",[(-.735,-2.285),(-.37,-2.375),(0,-2.405),(.37,-2.375),(.735,-2.285),(.735,-1.80),(.37,-1.84),(0,-1.85),(-.37,-1.84),(-.735,-1.80)],1,.05,w=.020) if 0 else s.window("body","z",[(-.775,1.335),(0,1.355),(.775,1.335),(.745,1.985),(0,2.025),(-.745,1.985)],-1,.06,w=.020)
    fw=[(-2.265,1.300),(-1.80,1.845),(-1.60,1.985),(-1.235,1.995),(-1.225,1.300)]; fd=[(-2.10,.78),(-2.20,1.02),(-2.36,1.24),(-1.86,1.895),(-1.63,2.050),(-1.180,2.060),(-1.165,1.24),(-1.165,.42),(-1.40,.42),(-1.46,.62),(-1.62,.80),(-1.85,.88)]
    fd=[(-2.375,1.18),(-2.36,1.26),(-1.86,1.895),(-1.63,2.050),(-1.180,2.060),(-1.165,1.24),(-1.165,.42),(-1.38,.42),(-1.48,.66),(-1.68,.86),(-1.95,.93),(-2.20,.88)]
    for sg,l in((-1,"l"),(1,"r")):
        n="door_f"+l; s.window(n,"x",fw,sg,(.02,.04,.05,.04,.04),w=.016); part(n,(sg*s.W_,.8,-2.34),(0,1,0)); s.door(n,"x",fd,sg); s.pull(n,-1.30,1.14,sg); s.card(n,sg,-2.15,-1.22,.98,1.24,belt=lambda z:1.262,rest=False); s.ears(n,-2.10,1.275,sg,"plastic",(.115,.135,.055),.10)
        [s.strip("body","x",[(z,.60) for z in np.linspace(a_,b_,12)],.030,.012,"plastic",sg) for a_,b_ in((-.92,1.44),(2.46,3.40))]; s.strip("body","x",[(z,2.88) for z in np.linspace(-.92,3.42,20)],.010,.014,"alloy",sg)
        for a,b in((.55,.95),(2.62,3.06)): s.gap("x",rounded([(a,.70),(b,.70),(b,1.04),(a,1.04)],.03),sg,.004)
    win=lambda sg,a,b,y0,y1:(s.window("body","x",[(a,y0),(b,y0),(b,y1),(a,y1)],sg,.07,w=.030,kind="black"),s.strip("body","x",[(z,y1-.10) for z in np.linspace(a+.03,b-.03,4)],.006,.004,"alloy",sg))
    win(-1,-.55,.30,1.55,2.25); win(-1,.70,1.40,1.55,2.25); win(-1,2.20,3.05,1.60,2.20); win(1,-.62,.10,1.55,2.25); win(1,2.20,3.05,1.60,2.20); [s.window("body","x",[(a,2.42),(b,2.42),(b,2.70),(a,2.70)],sg,.06,w=.022,kind="black") for sg,a,b in((-1,-2.10,-1.55),(1,-2.10,-1.55))]
    # the door of the house with its step, an awning rolled up over it
    n=part("door_rr",(w+.002,1.3,.30),(0,1,0)); s.window("door_rr","x",[(.42,1.62),(.88,1.62),(.88,2.20),(.42,2.20)],1,.06,w=.020,kind="black"); s.door("door_rr","x",rounded([(.32,.62),(.98,.62),(.98,2.45),(.32,2.45)],.07),1); s.pull("door_rr",.90,1.36,1,l=.05,kind="chrome"); s.card("door_rr",1,.36,.94,.68,1.56,rest=False); rbox("body",(w+.10,.42,.65),(.16,.018,.30),"alloy",.01); [strut((w-.05,.52,z),(w+.04,.42,z),.012,"steel") for z in(.42,.88)]
    cyl("body",(w+.055,2.78,-.70),(w+.055,2.78,3.20),.055,"white",14); [rbox("body",(w+.050,2.78,z),(.062,.066,.035),"plastic",.02) for z in(-.72,1.2,3.22)]; rbox("body",(w+.012,2.55,.65),(.014,.030,.10),"led",.01)
    # face
    L=lamps(s,[(.52,.735),(.80,.750),(.90,.800),(.905,.940),(.66,.930),(.53,.870)],.06,r=.03)
    for c,sg in zip(L,(1,-1)): bulb("headlight",(sg*.70,.835,c[2]-.014),.062); rbox("body",(sg*.855,.850,c[2]+.020),(.024,.050,.006),"amber",.005); rbox("body",(sg*.575,.80,c[2]-.006),(.025,.034,.006),"amber",.005) if 0 else None
    s.well("body","z",[(-.46,.720),(.46,.720),(.49,.800),(.44,.920),(-.44,.920),(-.49,.800)],-1,.05,.94,"black","black",.03,None,"chrome",.008); [pipe("body",[(x,.750+.036*i,s.at("z",x,.750+.036*i,-1)[0][2]+.014) for x in np.linspace(-.44,.44,7)],.0065,"plastic",6,1) for i in range(5)]; P_,N=s.at("z",0,.82,-1); lathe("body",[(P_[2]+.01,.050),(P_[2]-.006,.046),(P_[2]-.010,.002)],"chrome",22,"z",(0,.82,0),(0,0,-1))
    rbox("body",(0,.520,-3.36),(.80,.125,.045),"plastic",.04); [rbox("body",(sg*.86,.520,-3.18),(.075,.125,.17),"plastic",.05) for sg in(-1,1)]; tablet("body",0,.545,-3.412,.25,.054,-1); [bulb("headlight",(sg*.60,.520,-3.40),.042,"lamp",-1,.02) for sg in(-1,1)]; quad("body",(-.40,.40,-3.408),(.40,.40,-3.408),(.40,.455,-3.408),(-.40,.455,-3.408),"black",(0,0,-1)); s.gap("y",[(-.73,-2.62),(-.74,-2.8),(-.58,-3.14),(0,-3.24),(.58,-3.14),(.74,-2.8),(.73,-2.62)],1,.004,False)
    # back: bikes, a ladder, lights
    tail3(s,1.02,.92,1,.045,.060,("redlamp","amber","lens")); s.window("body","z",[(-.55,1.62),(.55,1.62),(.55,2.22),(-.55,2.22)],1,.07,w=.030,kind="black"); s.plate("z",-.55,.86,1); rbox("body",(0,.60,3.53),(1.10,.060,.030),"plastic",.03); [pipe("body",[(x,.80,3.56),(x,2.95,3.56),(x,3.14,3.44),(x,3.10,3.10)],.014,"alloy",8,3) for x in(.70,1.0)]; [pipe("body",[(.70,y,3.56),(1.0,y,3.56)],.011,"alloy",7,1) for y in np.linspace(.92,2.9,8)]; [tail3(s,.95,2.90,1,.04,.022,("redlamp",))]
    for sg in(-1,1): pipe("body",[(sg*.30-.1,1.02,3.52),(sg*.30-.1,1.02,3.90),(sg*.30-.1,1.10,3.94)],.013,"black",7,1); strut((sg*.30-.1,1.02,3.86),(sg*.30-.1,1.42,3.52),.010)
    for zz,k in((3.70,"caliper"),(3.84,"blue")):
        for x in(-.62,.42): torus("body",(x,1.36,zz),.315,.014,"black",(0,0,1),26,6); torus("body",(x,1.36,zz),.298,.006,"alloy",(0,0,1),26,4); lathe("body",[(zz-.03,.022),(zz+.03,.022)],"alloy",8,"z",(x,1.36,0),"radial"); [pipe("body",[(x,1.36,zz),(x+.295*math.cos(a),1.36+.295*math.sin(a),zz)],.002,"chrome",3,1) for a in np.linspace(0,2*math.pi,11)[:-1]]
        F_=lambda *q:pipe("body",[(x,y,zz) for x,y in q],.016,k,8,1); F_((-.14,1.33),(-.30,1.78)); F_((-.14,1.33),(.20,1.76)); F_((-.28,1.72),(.19,1.79)); F_((-.62,1.36),(-.14,1.33)); F_((-.62,1.36),(-.28,1.72)); F_((.20,1.80),(.42,1.36)); rbox("body",(-.31,1.83,zz),(.12,.022,.05),"black",.02); pipe("body",[(.19,1.80,zz),(.18,1.92,zz),(.28,1.95,zz)],.012,"black",6,2); lathe("body",[(zz-.02,.085),(zz-.028,.085)],"steel",18,"z",(-.14,1.33,0),"radial")
    # roof: panel, hatch, dish, box
    y=3.055; rbox("body",(.38,y+.03,1.05),(.48,.018,.72),"black",.012); quad("body",(-.08,y+.050,.36),(.84,y+.050,.36),(.84,y+.050,1.74),(-.08,y+.050,1.74),"solar",(0,1,0),2.); [rbox("body",(-.55,y+.055,z),(.30,.045,.28),"white",.04) for z in(.2,2.6)]; loft("body",[[(x*a-.58,y+h*b,z) for x,h in((-1,.0),(-1,.7),(-.8,1),(.8,1),(1,.7),(1,0))] for z,a,b in((.98,.22,.12),(1.12,.32,.28),(2.02,.34,.30),(2.16,.24,.14))],"white",1); lathe("body",[(y+.30,.24),(y+.27,.17),(y+.25,.10),(y+.245,.002)],"white",22,"y",(.62,0,2.6),(0,1,0)); cyl("body",(.62,y,2.6),(.62,y+.25,2.6),.022,"steel",8); strut((.62,y+.27,2.6),(.62,y+.42,2.52),.008,"steel")
    s.wiper(-.55,.52,1.365,1,"z",.10); s.wiper(.02,.50,1.375,1,"z",.12)
    # inside: cab, a table with two sofas, a kitchen, a bed over the cab
    s.planks(.96,.62,-2.7,-1.0); s.planks(1.12,.80,-1.0,3.42,"wood"); D_=s.seats[0]; [s.seat(q*.50,D_[2],D_[3],"cloth",.24,.66,True,.05,12) for q in(-1,1)]; s.dash(.92,1.300,-2.12,-.50,low=.36,deep=.24); s.helm(-.50,1.245,-1.92,.195,34,4); s.pedals(-.50,.76,-2.36)
    bench2(s,-.88,1.05,-.20,1.0,"cloth",-1,.46); rbox("inside",(-.40,1.42,.40),(.26,.018,.44),"wood",.012); cyl("inside",(-.40,.80,.40),(-.40,1.40,.40),.03,"steel",10); rbox("inside",(.84,1.25,1.75),(.27,.45,.55),"white",.02); rbox("inside",(.84,1.715,1.75),(.28,.018,.56),"wood",.01); [torus("inside",(.80,1.74,1.55+q),.07,.009,"black",(0,1,0),14,5) for q in(0,.22)]; lathe("inside",[(1.735,.13),(1.68,.10),(1.67,.002)],"steel",18,"y",(.84,0,2.12),(0,1,0)); pipe("inside",[(1.02,1.73,2.12),(1.02,1.92,2.12),(.88,1.94,2.12),(.88,1.88,2.12)],.010,"chrome",7,3); rbox("inside",(.95,2.52,1.7),(.16,.24,.75),"wood",.02)
    rbox("inside",(-.30,.96,2.75),(.80,.14,.62),"cloth",.06); rbox("inside",(-.30,1.13,3.18),(.60,.06,.17),"white",.05); rbox("inside",(0,2.24,-1.75),(.95,.09,.72),"white",.06); liner(s,[(-1.0,-.8),(1.0,-.8),(1.0,3.3),(-1.0,3.3)],.05)
    for x,o in((-1,1),(1,-1)):
        for a,b,y0,y1 in((-.96,3.42,.80,1.52),): pass
    s.chassis(-3.0,3.3,.44)
    C_=np.array((200,194,178.)); B2=np.array((150,84,40.)); D2=np.array((120,62,34.))
    def two(X,Y,Z,N,p_,k):
        c=np.ones(X.shape+(3,))*C_; side=np.clip((np.abs(N[...,0])-.4)*6,0,1); w_=1.20+.10*np.clip((Z+1.2)/4.5,0,1)+.22*np.clip((Z-1.6)/1.9,0,1)**2; q=rim_(Y-w_,0,.12,.005)*side; r_=rim_(Y-w_,.145,.175,.005)*side; c=c*(1-q[...,None])+B2*q[...,None]; return c*(1-r_[...,None])+D2*r_[...,None]
    alloy(s.R,s.tw,.62,"cap","road",bolts=5); return dict(base=C_,two=two,metal=.1,number="У 555 ЛК",style="civil",kinds=dict(solar=(18,26,54),cloth=(150,120,92),wood=(150,108,68)),marks=[("x",-1,"УЛИТКА",2.62,1.10 if 0 else 2.50,.20,(120,62,34)),("x",1,"УЛИТКА",2.62,2.50,.20,(120,62,34))],over=lambda c,g,k,X,Y,Z,N,U,V,px:c*(1+.55*((np.abs((X*6.1)%1-.5)>.47)|(np.abs((Z*6.1)%1-.5)>.47)))[...,None] if k=="solar" else c)
# ================================================================================
def build(k):
    M.PARTS.clear(); M.GRIDS.clear(); c,f=F[k]; s=Auto(**{a:b for a,b in c.__dict__.items()}); s.cuts,s.moves,s.lines,s.fills,s.skins,s._sk=[],[],[],[],[],None; s.linkeys=None; s.lin=None; part("body"); o=dict(A_[k](s)); st=o.pop("style","civil"); tx=o.pop("tex",2048); al=o.pop("alpha",116); finish(k,s,painter(s,**o),al,tx,style=st); live(k,s)
def live(k,s):
    """Where the painted dials and the screen of this car are: gen_cabins.py puts living ones there."""
    p=os.path.join(K._H,"h_live.json"); j=json.load(open(p)) if os.path.exists(p) else {}
    if getattr(s,"live",None): j[k]=dict(clock=[round(float(q),4) for q in s.live["clock"]],seat=[round(float(q),3) for q in s.seats[0][1:4]],style=s.__dict__.get("livestyle","civil"))
    elif k in j: del j[k]
    json.dump(j,open(p,"w"),indent=0,sort_keys=True)
if __name__=="__main__": sys.argv=["h_new.py"]+_a; import h_new
