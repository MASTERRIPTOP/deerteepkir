# -*- coding: utf-8 -*-
"""Lorries of the second hundred with proper cabs. Built by h_new.py."""
from h_auto import *
from h_auto import _txt
def cabover(s,z0,z1,w,y0,y1,belt,rake=.12,r=.15,shield=None,crown=.03,part_="body",tw=.0):
    """A flat-nosed cab: round corners, raked windscreen. -> its stations."""
    n=[z0+.03,z0+.075,z0+.19,z0+.42]; Z=n+list(np.linspace(z0+.42,z1-.14,max(3,int((z1-z0)/.55)))[1:])+[z1-.045,z1-.01]; K=len(Z); wi=lambda i:(w-.17,w-.065,w-.010)[i] if i<3 else (w-.05,w-.015)[K-1-i] if i>K-3 else w
    def ring(i):
        h=y1-((.13,.05,.012)[i] if i<3 else (.05,.012)[K-1-i] if i>K-3 else 0); k=max(0,1-i/4.); R=boxring(wi(i),y0,h,r,.02,crown,.52,.26); return [(x-tw*max(0,(y-belt)/(y1-belt)),y,rake*k*max(0,(y-belt)/(y1-belt))) for x,y,_ in R]
    s.shell(Z,ring,5,part_=part_,bulge=((.0,.045,.055,.02,.01,0),(0,.0,.0,.0,.0,0)),corner=(0,.6),edge=(0,.6)); s.lining(z0-.1,z1+.1,belt-.03); return Z
def steps_(s,x,y,z,n=3,w=.30,dz=.0,dx=.05,dy=.30):
    for g in(-1,1):
        for i in range(n): rbox("body",(g*(x+dx*(n-1-i)*-1+.0),y-dy*i*-1,z),(.10,.014,w),"steel",.008); quad("body",(g*(x-dx*(n-1-i)-.09),y+dy*i+.0155,z-w*.9),(g*(x-dx*(n-1-i)+.09),y+dy*i+.0155,z-w*.9),(g*(x-dx*(n-1-i)+.09),y+dy*i+.0155,z+w*.9),(g*(x-dx*(n-1-i)-.09),y+dy*i+.0155,z+w*.9),"black",(0,1,0))
def grab(s,x,y0,y1,z,sg,k="chrome",p="body",d=.045): pipe(p,[(sg*x,y0,z),(sg*(x+d),y0+.03,z),(sg*(x+d),y1-.03,z),(sg*x,y1,z)],.012,k,7,2)
def bigears(s,p,x,y,z,sg,h=.27,w=.105,arm=.20,kind="black"):
    """Two mirrors one over the other on a bracket."""
    pipe(p,[(sg*x,y+h*1.15,z+.03),(sg*(x+arm),y+h*1.2,z-.04),(sg*(x+arm),y-h*1.3,z-.04),(sg*x,y-h*1.35,z+.05)],.013,kind,7,2); rbox(p,(sg*(x+arm+.015),y+.05,z-.05),(w,h*.74,.045),kind,.03,None,1); rbox(p,(sg*(x+arm+.015),y-h*.98,z-.05),(w,h*.26,.045),kind,.025); [quad(p,(sg*(x+arm+.015)-w*.84,y+a,z-.003),(sg*(x+arm+.015)+w*.84,y+a,z-.003),(sg*(x+arm+.015)+w*.84,y+b,z-.003),(sg*(x+arm+.015)-w*.84,y+b,z-.003),"mirror",(0,0,1)) for a,b in((.05-h*.64,.05+h*.64),(-h*1.18,-h*.78))]
def flap(x,y,z,w=.26,h=.20,k="rubber"): [rbox("body",(sg*x,y,z),(w,h,.010),k,.008) for sg in(-1,1)]
def fender(s,a,x0,x1,r,t0=0,t1=180,k="black",lip=.05,y=None):
    """A mudguard over a wheel."""
    y=y or s.R; T=[math.radians(t) for t in np.linspace(t0,t1,int((t1-t0)/11)+2)]; f=lambda q,x,g:(g*x,y+math.sin(q)*r,a-math.cos(q)*r)
    for g in(-1,1):
        N=[(0,math.sin(q),-math.cos(q)) for q in T]; emit("body",[[f(q,x0,g) for q in T],[f(q,x1,g) for q in T]],[N,N],k); E=[[f(q,x1,g) for q in T],[(g*x1,y+math.sin(q)*(r-lip),a-math.cos(q)*(r-lip)) for q in T]]; emit("body",E,[[(g,0,0)]*len(T)]*2,k); emit("body",[[f(q,x0,g) for q in T],[f(q,x1,g) for q in T]],[[(0,-n[1],-n[2]) for n in N]]*2,"under") if 0 else None
def frame(s,z0,z1,x=.42,y=None,h=.11,cross=5):
    """The ladder frame of a lorry with axles, springs, a drive shaft."""
    y=y or s.R+.30; [rbox("body",(g*x,y,(z0+z1)/2),(.045,h,(z1-z0)/2),"under",.012) for g in(-1,1)]; [rbox("body",(0,y,z),(x,.05,.05),"under",.01) for z in np.linspace(z0+.2,z1-.15,cross)]
    for i,a in enumerate(s.axles):
        cyl("body",(-s.tx+s.tw,s.R,a),(s.tx-s.tw,s.R,a),.055,"under",10); 
        if i: M.blob("body",(0,s.R,a),(.20,.19,.21),"under",12,8)
        for g in(-1,1): loft("body",[[(g*(x+.10)+q*.040,yy+d,zz) for q,d in((-1,-.03),(1,-.03),(1,.03),(-1,.03))] for yy,zz in((s.R+.21,a-.62),(s.R+.10,a-.3),(s.R+.06,a),(s.R+.10,a+.3),(s.R+.21,a+.62))],"steel",0,fit=0); lathe("body",[(g*(s.tx-s.tw*.42),s.R*.36),(g*(s.tx-s.tw*.2),s.R*.36),(g*(s.tx-s.tw*.2),.03)],"steel",18,"x",(0,s.R,a),(g,0,0))
    cyl("body",(0,s.R+.12,s.axles[0]+.6),(0,s.R+.02,s.axles[-1]-.2),.045,"under",8)
def airtank(x,y,z,r=.14,l=.40,k="black",strap="steel"): lathe("body",[(z-l,.002),(z-l-.0,r*.55),(z-l+.03,r*.9),(z-l+.07,r),(z+l-.07,r),(z+l-.03,r*.9),(z+l,r*.55),(z+l,.002)],k,18,"z",(x,y,0),"radial"); [lathe("body",[(z+q-.02,r*1.03),(z+q+.02,r*1.03)],strap,18,"z",(x,y,0),"radial") for q in(-l*.5,l*.5)]
def fueltank(x,y,z,w=.24,h=.26,l=.55,k="alloy"): rbox("body",(x,y,z),(w,h,l),k,.09,None,1); [rbox("body",(x,y,z+q),(w+.006,h+.006,.022),"black",.09) for q in(-l*.55,l*.55)]; cyl("body",(x,y+h*.9,z-l*.75),(x,y+h+.03,z-l*.75),.045,"black",12)
def slatpaint(pitch=.05):
    def f(c,g,k,X,Y,Z,N,U,V,px):
        if k!="shutter": return c
        q=((Y/pitch)%1); return np.array((184,188,190.))*(.72+.34*np.sin(q*math.pi)[...,None])*np.where(q<.08,.55,1.)[...,None]
    return f
@body
def pozharka(s):
    s.W_=1.235; w=1.235; cabover(s,-3.66,-1.12,1.215,.66,2.70,1.62,.13)
    s.window("body","z",[(-1.06,1.600),(0,1.565),(1.06,1.600),(1.045,2.450),(0,2.500),(-1.045,2.450)],-1,.08,w=.022)
    f1=[(-3.27,1.60),(-3.20,2.42),(-2.44,2.42),(-2.44,1.60)]; f2=[(-2.02,1.60),(-2.02,2.42),(-1.40,2.42),(-1.40,1.60)]; d1=[(-3.38,.74),(-3.38,1.55),(-3.28,2.52),(-2.34,2.52),(-2.34,.90),(-2.34,.74)]; d2=[(-2.13,.74),(-2.13,2.52),(-1.29,2.52),(-1.29,.74)]
    for sg,l in((-1,"l"),(1,"r")):
        for n,a,b,q,c in(("door_f"+l,f1,d1,-2.45,(-3.24,-2.42)),("door_r"+l,f2,d2,-1.40,(-2.05,-1.38))): s.window(n,"x",a,sg,.05,w=.018); part(n,(sg*w,1.2,b[0][0]+.02),(0,1,0)); s.door(n,"x",b,sg); s.pull(n,q,1.42,sg,kind="black"); s.card(n,sg,c[0],c[1],1.0,1.52,belt=lambda z:1.55)
        [grab(s,1.225,1.05,2.05,z,sg) for z in(-3.44,-2.235,-1.215)]; bigears(s,"door_f"+l,1.22,2.12,-3.40,sg)
    L=lamps(s,[(.60,.900),(1.02,.910),(1.075,1.000),(1.050,1.110),(.62,1.110)],.07,r=.03,back="lampback")
    for c,sg in zip(L,(1,-1)): [bulb("headlight",(sg*x,1.004,c[2]-.018+.03*(x-.7)),.075,"lamp",-1,.04) for x in(.74,.92)]; rbox("body",(sg*1.025,1.004,c[2]+.014),(.022,.070,.006),"amber",.005)
    s.well("body","z",[(-.50,.905),(.50,.905),(.52,1.40),(-.52,1.40)],-1,.05,.96,"black","black",.04,None,"chrome",.010); [pipe("body",[(x,.96+.085*i,s.at("z",x,.96+.085*i,-1)[0][2]+.012) for x in np.linspace(-.49,.49,7)],.016,"white",7,1) for i in range(5)]; rbox("body",(0,1.13,s.at("z",0,1.13,-1)[0][2]-.012),(.16,.045,.014),"chrome",.012)
    rbox("body",(0,.63,-3.76),(1.16,.155,.10),"white",.05); [rbox("body",(sg*1.14,.63,-3.60),(.075,.155,.20),"white",.06) for sg in(-1,1)]; tablet("body",0,.66,-3.864,.25,.054,-1); [(rbox("body",(sg*.78,.63,-3.855),(.075,.060,.012),"black",.02),bulb("headlight",(sg*.78,.63,-3.858),.050,"lamp",-1,.01)) for sg in(-1,1)]; [torus("body",(sg*.44,.50,-3.87),.045,.015,"caliper",(1,0,0),14,6) for sg in(-1,1)]
    [quad("body",(sg*1.14-.13,.50,-3.8625+.0),(sg*1.14+.0,.50,-3.8625),(sg*1.14+.0,.76,-3.8625),(sg*1.14-.13,.76,-3.8625),"chev",(0,0,-1)) for sg in(-1,1)] if 0 else None
    lightbar(s,-2.75,.92,.15,2.735); rbox("body",(0,2.55,-3.66),(.95,.012,.12),"black",.01,rot((1,0,0),14)); [ (lathe("body",[(z,.055),(z+.16,.030),(z+.30,.022)],"chrome",16,"z",(x,2.80,0),"radial"),lathe("body",[(z-.004,.055),(z+.02,.03),(z+.021,.002)],"black",16,"z",(x,2.80,0),(0,0,-1))) for x,z in((-.30,-3.34),(.30,-3.34))]
    s.wiper(-.98,.62,1.635,1,"z",.14); s.wiper(-.30,.62,1.615,1,"z",.14); s.wiper(.38,.60,1.620,1,"z",.14)
    # superstructure
    zb=[-1.00,-.95,-.4,.6,1.6,2.6,3.70,3.75]; s.shell(zb,lambda i:boxring(w-(0 if 0<i<7 else .015),.92,2.52-(0 if 0<i<7 else .015),.05,.0,.02,.5,.25),5,bulge=((0,)*6,(0,)*6),long={0:(3,0,99),4:(1.2,0,99),5:(1.2,0,99)},corner=(2,2),edge=(2,2),bottom=True); s.arch("black",.010,.030,.40)
    for sg in(-1,1):
        for i,(a,b,y0) in enumerate(((-.88,.40,1.06),(.52,1.62,1.06),(2.98,3.62,1.06),(1.72,2.90,1.56))):
            if sg>0 and i==1:
                s.well("body","x",[(a,y0),(b,y0),(b,2.12),(a,2.12)],sg,.42,.98,"grey","grey",.02,None,"alloy",.014); x=1.14
                for j in range(6): cy,cz=1.27+.40*(j//3),.74+.33*(j%3); [lathe("body",[(x-.10,r_),(x+.0,r_),(x+.012,r_-.012),(x,r_-.022)],k,22,"x",(0,cy,cz),"radial") for r_,k in((.150,"white" if j%2 else "caliper"),(.118,"white" if j%2 else "caliper"),(.086,"white" if j%2 else "caliper"))]; lathe("body",[(x-.02,.055),(x+.03,.050),(x+.032,.002)],"alloy",14,"x",(0,cy,cz),(1,0,0))
                rbox("body",(1.05,1.465,(a+b)/2),(.14,.010,(b-a)/2-.02),"alloy",.006); [cyl("body",(1.10,2.00,a+.08),(1.10,2.00,b-.08),.022,"caliper",10)]
            else: s.well("body","x",[(a,y0),(b,y0),(b,2.12),(a,2.12)],sg,.022,.995,"black","shutter",.02,None,"alloy",.014); P_,N=s.at("x",(a+b)/2,y0+.05,sg); rbox("body",tuple(P_+N*.004),(.018,.022,(b-a)/2-.03),"black",.012)
        for z in np.linspace(-.90,3.60,8): cyl("body",(sg*(w-.10),2.52,z),(sg*(w-.10),2.70,z),.013,"alloy",7)
        pipe("body",[(sg*(w-.10),2.70,-.90),(sg*(w-.10),2.70,3.60)],.017,"alloy",8,1); pipe("body",[(sg*(w-.10),2.61,-.90),(sg*(w-.10),2.61,3.60)],.011,"alloy",7,1); [tail3(s,1.12,2.32,1,.055,.040,("bluebeam",))] if sg>0 else None
        [ (lambda P_,N:rbox("body",tuple(P_+N*.006),(.008,.022,.055),"amber",.005))(*s.at("x",z,2.24,sg)) for z in(-.5,1.0,2.4,3.5)]
    quad("body",(-1.10,2.548,-.92),(1.10,2.548,-.92),(1.10,2.548,3.66),(-1.10,2.548,3.66),"deckp",(0,1,0))
    for sg in(-1,1): pipe("body",[(-.62+sg*.22,2.80,-.75),(-.62+sg*.22,2.80,3.95)],.030,"alloy",8,1); pipe("body",[(-.62+sg*.16,2.72,-.60),(-.62+sg*.16,2.72,3.75)],.024,"alloy",8,1)
    [cyl("body",(-.84,2.80,z),(-.40,2.80,z),.014,"alloy",7) for z in np.linspace(-.6,3.8,17)]; [rbox("body",(-.62,2.66,z),(.30,.020,.04),"caliper",.01) for z in(-.3,3.2)]; [cyl("body",(-.62+q,2.56,z),(-.62+q,2.68,z),.02,"caliper",8) for z in(-.3,3.2) for q in(-.22,.22)]
    rbox("body",(.62,2.68,2.55),(.26,.13,.85),"paint",.05); [rbox("body",(.62+q,2.82,2.55+z),(.05,.012,.03),"chrome",.008) for q in(0,) for z in(-.5,.5)]; [cyl("body",(.62+q,2.61,-.55),(.62+q,2.61,1.55),.065,"black",12) for q in(-.16,.0,.16)]
    n=part("mount",(0,2.52,.95),(0,1,0)); lathe(n,[(2.54,.24),(2.60,.24),(2.62,.13),(2.80,.12),(2.84,.10),(2.845,.002)],"caliper",24,"y",(0,0,.95)); [loft(n,[[(sg*.11+a*.022,y,.95+b*q) for a,b in((-1,-1),(1,-1),(1,1),(-1,1))] for y,q in((2.78,.09),(2.92,.07),(3.02,.045))],"caliper",0,fit=0) for sg in(-1,1)]; torus(n,(.20,2.86,1.05),.085,.012,"black",(1,0,0),18,6); cyl(n,(.12,2.86,1.05),(.20,2.86,1.05),.014,"steel",8)
    g=part("gun",(0,2.96,.95),(1,0,0)); lathe(g,[(1.16,.03),(1.16,.075),(1.05,.085),(.80,.085),(.74,.078),(.70,.080),(.40,.062),(.36,.070),(.32,.070),(.30,.056),(-.02,.042),(-.03,.058),(-.09,.072),(-.16,.066),(-.16,.044),(.02,.036),(.02,.002)],"caliper",22,"z",(0,2.96,0),"radial"); lathe(g,[(-.03,.0585),(-.09,.0725),(-.16,.0665)],"chrome",22,"z",(0,2.96,0),"radial"); [pipe(g,[(sg*.05,2.96,1.12),(sg*.16,2.98,1.24),(sg*.16,3.03,1.36)],.012,"black",7) for sg in(-1,1)]; cyl(g,(-.13,2.96,.95),(.13,2.96,.95),.030,"steel",12); s.gun=(2.96,.95,2.96,-.16)
    # the back: pump panel behind a roller door, two reels, ladder, lights
    n=part("tailgate",(0,1.10,3.76),(1,0,0)); rbox(n,(0,1.60,3.768),(.66,.50,.012),"shutter",.01); rbox(n,(0,1.14,3.79),(.60,.02,.016),"black",.01)
    s.strip("body","z",[(-.70,1.06),(-.70,2.14)],.022,.014,"alloy",1); s.strip("body","z",[(.70,1.06),(.70,2.14)],.022,.014,"alloy",1); tail3(s,1.10,1.34,1,.060,.062,("redlamp","amber","lens")); [tail3(s,1.08,2.36,1,.065,.045,("bluebeam",))]; pipe("body",[(.84,1.02,3.86),(.84,2.60,3.86),(.84,2.76,3.70)],.018,"alloy",8,2); pipe("body",[(1.14-.14,1.02,3.86),(1.14-.14,2.60,3.86),(1.0,2.76,3.70)],.018,"alloy",8,2); [cyl("body",(.84,y,3.86),(1.0,y,3.86),.012,"alloy",7) for y in np.linspace(1.1,2.5,7)]
    rbox("body",(0,.74,3.80),(1.18,.075,.060),"black",.03); s.plate("z",-.90,.98,1); [torus("body",(sg*.44,.62,3.86),.045,.015,"caliper",(1,0,0),14,6) for sg in(-1,1)]; [quad("body",(sg*.98-.14,.68,3.8625),(sg*.98+.14,.68,3.8625),(sg*.98+.14,.80,3.8625),(sg*.98-.14,.80,3.8625),"chev",(0,0,1)) for sg in(-1,1)]
    # below
    frame(s,-3.4,3.6); steps_(s,1.12,.36,-3.17,2,.17,dy=.26); steps_(s,1.12,.36,-1.42,2,.20,dy=.26); fueltank(-1.0,.74,-.45,.20,.18,.44); airtank(1.02,.76,-.60); airtank(1.02,.76,.35,.13,.34); flap(1.0,.34,2.98,.22,.17); flap(1.0,.40,-1.62,.20,.14); fender(s,2.30,.80,1.18,.66,0,180,"black"); 
    # inside
    s.planks(1.14,1.02,-3.50,-1.20,"rubber"); [s.seat(sg*.62,1.58,-2.62,"seat",.25,.70,True,.05,10) for sg in(-1,1)]; [s.seat(sg*.62,1.58,-1.70,"seat",.24,.62,True,.03,8) for sg in(-1,1)]; s.dash(1.08,1.600,-3.18,-.62,low=.42,deep=.20,flat=True); s.helm(-.62,1.565,-3.00,.225,46,4); s.pedals(-.62,1.16,-3.36); rbox("inside",(0,1.22,-2.75),(.26,.20,.45),"trim",.06); liner(s,[(-1.0,-3.2),(1.0,-3.2),(1.0,-1.3),(-1.0,-1.3)],.045)
    R_=np.array((140,20,18.)); W2=np.array((206,206,200.)); Y_=np.array((196,160,40.)); sp=slatpaint()
    def two(X,Y,Z,N,p_,k):
        c=np.ones(X.shape+(3,))*R_; side=np.clip((np.abs(N[...,0])-.45)*6,0,1); fr=np.clip((-N[...,2]-.45)*6,0,1); a=rim_(Y,2.150,2.235,.005)*side*rim_(Z,-.98,3.73,.005); b=rim_(Y,1.42-.0,1.52,.005)*np.maximum(side*rim_(Z,-3.6,-1.14,.005),fr*rim_(np.abs(X),.56,3,.005)); y_=rim_(Y,.965,1.005,.005)*side*rim_(Z,-1.0,3.73,.005); q=np.maximum(a,b)[...,None]; c=c*(1-q)+W2*q; return c*(1-y_[...,None])+Y_*y_[...,None]
    def over(c,g,k,X,Y,Z,N,U,V,px):
        c=sp(c,g,k,X,Y,Z,N,U,V,px)
        if k=="chev": q=(((X*np.sign(X)+Y)/.09)%1<.5)[...,None]; c=np.where(q,np.array((200,24,20.)),np.array((236,220,60.)))
        if k=="deckp": c=np.array((96,98,100.))*(1+.10*np.sign(np.sin((X+Z)*110)*np.sin((X-Z)*110)))[...,None]
        return c
    alloy(s.R,s.tw,.58,"steel","road",bolts=10); return dict(base=R_,two=two,metal=.3,over=over,number="А 001 МЧ",style="civil",kinds=dict(shutter=(184,188,190),chev=(236,220,60),deckp=(96,98,100),steelrim=(210,212,212),caliper=(140,24,20),white=(206,206,200)),marks=[("x",sg,"ПОЖАРНАЯ",1.30,2.345,.150,(240,240,236)) for sg in(-1,1)]+[("x",sg,"01",-2.84,1.20,.20,(240,240,236)) for sg in(-1,1)])

def tube_(p,pr,z0,z1,k,cx,cy,n=36,e=2.,stations=None,sc=None,caps=True):
    """A lying tank: half axes pr=(a,b), e: how square the section is."""
    A=np.linspace(0,2*math.pi,n+1); sp=lambda v:np.sign(v)*np.abs(v)**(2/e); X=sp(np.sin(A))*pr[0]; Y=sp(np.cos(A))*pr[1]; nx=np.gradient(Y); ny=-np.gradient(X); q=np.hypot(nx,ny); nx,ny=nx/q,ny/q; s_=np.sign((nx*X+ny*Y).sum()); nx,ny=nx*s_,ny*s_
    zs=stations or [z0,z1]; ks=sc or [1.]*len(zs); emit(p,[[(cx+x*f,cy+y*f,z) for x,y in zip(X,Y)] for z,f in zip(zs,ks)],[[(a,b,0) for a,b in zip(nx,ny)] for _ in zs],k)
    if caps:
        for z,o in((z0,-1),(z1,1)): L=((1,0,.0),(.96,.035,.45),(.80,.085,.80),(.45,.125,.95),(.001,.135,1.)); emit(p,[[(cx+x*f,cy+y*f,z+o*d) for x,y in zip(X,Y)] for f,d,m in L],[[tuple(unit(V3((a*(1-m),b*(1-m),o*m+1e-6)))) for a,b in zip(nx,ny)] for f,d,m in L],k)
@body
def kaplya(s):
    s.W_=1.225; cabover(s,-3.86,-1.98,1.205,.66,2.66,1.62,.13); w=1.205
    s.window("body","z",[(-1.05,1.600),(0,1.565),(1.05,1.600),(1.035,2.410),(0,2.460),(-1.035,2.410)],-1,.08,w=.022)
    f1=[(-3.47,1.60),(-3.40,2.38),(-2.56,2.38),(-2.56,1.60)]; d1=[(-3.58,.74),(-3.58,1.55),(-3.48,2.48),(-2.46,2.48),(-2.46,1.24),(-2.52,1.12),(-2.62,.74)]
    for sg,l in((-1,"l"),(1,"r")):
        n="door_f"+l; s.window(n,"x",f1,sg,.05,w=.018); part(n,(sg*w,1.2,-3.56),(0,1,0)); s.door(n,"x",d1,sg); s.pull(n,-2.58,1.42,sg,kind="black"); s.card(n,sg,-3.44,-2.55,1.0,1.52,belt=lambda z:1.55); [grab(s,1.215,1.10,2.05,z,sg) for z in(-3.66,-2.36)]; bigears(s,n,1.21,2.10,-3.60,sg)
        s.well("body","x",[(-2.32,1.70),(-2.08,1.70),(-2.08,2.36),(-2.32,2.36)],sg,.03,.95,"black","black",.03,None,"paint",.008); slats(s,"x",sg,[[(-2.31,1.76+.075*i),(-2.09,1.76+.075*i)] for i in range(8)],.018,.006,"paint")
    L=lamps(s,[(.56,.880),(1.00,.885),(1.065,.960),(1.045,1.090),(.58,1.090)],.07,r=.03,back="lampback")
    for c,sg in zip(L,(1,-1)): rbox("headlight",(sg*.72,.985,c[2]-.020),(.080,.065,.012),"lamp",.02); bulb("headlight",(sg*.90,.985,c[2]-.010),.066,"lamp",-1,.04); rbox("body",(sg*1.015,.985,c[2]+.014),(.022,.066,.006),"amber",.005)
    s.well("body","z",[(-.46,.885),(.46,.885),(.50,1.33),(-.50,1.33)],-1,.05,.96,"black","black",.04,None,"black",.012); [pipe("body",[(x,.935+.07*i,s.at("z",x,.935+.07*i,-1)[0][2]+.014) for x in np.linspace(-.46,.46,7)],.011,"plastic",7,1) for i in range(6)]; P_,N=s.at("z",0,1.45,-1); rbox("body",(0,1.45,P_[2]-.006),(.24,.030,.010),"chrome",.012)
    rbox("body",(0,.63,-3.95),(1.15,.150,.10),"plastic",.05); [rbox("body",(sg*1.13,.63,-3.80),(.075,.150,.19),"plastic",.06) for sg in(-1,1)]; tablet("body",0,.66,-4.054,.25,.054,-1); [(rbox("body",(sg*.78,.63,-4.045),(.075,.060,.012),"black",.02),bulb("headlight",(sg*.78,.63,-4.048),.050,"lamp",-1,.01)) for sg in(-1,1)]; [torus("body",(sg*.44,.50,-4.06),.045,.015,"caliper",(1,0,0),14,6) for sg in(-1,1)]
    s.wiper(-.97,.62,1.635,1,"z",.14); s.wiper(-.30,.62,1.615,1,"z",.14); s.wiper(.38,.60,1.620,1,"z",.14); rbox("body",(0,2.52,-3.90),(1.0,.012,.13),"clear",.01,rot((1,0,0),14)); y=s.at("y",0,-3.1)[0][1]; lathe("body",[(y,.085),(y+.03,.085),(y+.03,.07)],"black",18,"y",(0,0,-3.1),(0,1,0)); lathe("headlight",[(y+.03,.068),(y+.13,.060),(y+.16,.040),(y+.17,.002)],"amber",18,"y",(0,0,-3.1),"radial"); rbox("body",(-.62,y+.03,-2.9),(.26,.030,.30),"white",.03)
    # the tank: shell, bands, walkway, manholes, handrail that folds, cabinet with hoses, ladder
    z0,z1=-1.78,3.62; cy=1.92; tube_("body",(1.20,.80),z0,z1,"paint",0,cy,44,2.3,list(np.linspace(z0,z1,7))); [tube_("body",(1.212,.812),0,0,"alloy",0,cy,44,2.3,[z-.045,z-.042,z+.042,z+.045],[.99,1.,1.,.99],False) for z in(z0+.10,z0+1.14,z1-1.14,z1-.10)]
    rbox("body",(0,2.735,.92),(.36,.022,2.55),"meshw",.01); [rbox("body",(sg*.36,2.775,.92),(.012,.045,2.55),"alloy",.006) for sg in(-1,1)]
    for z in(-.95,.55,2.05): lathe("body",[(2.72,.29),(2.80,.29),(2.82,.27),(2.82,.25),(2.86,.24),(2.885,.15),(2.89,.002)],"alloy",26,"y",(0,0,z),"radial"); [lathe("body",[(2.80,.022),(2.845,.022),(2.85,.002)],"steel",8,"y",(math.cos(a)*.265,0,z+math.sin(a)*.265),"radial") for a in np.linspace(0,2*math.pi,9)[:-1]]; pipe("body",[(-.10,2.88,z),(-.10,2.93,z),(.10,2.93,z),(.10,2.88,z)],.010,"caliper",6,2)
    for z in np.linspace(-1.50,3.35,8): cyl("body",(.44,2.70,z),(.44,3.10,z),.014,"alloy",7)
    [pipe("body",[(.44,y,-1.50),(.44,y,3.35)],.014,"alloy",7,1) for y in(2.92,3.10)]
    for x in(.34,.70): pipe("body",[(x,.80,3.86),(x,2.72,3.86),(x,2.88,3.70),(x-.0,2.78,3.40)],.018,"alloy",8,2)
    [cyl("body",(.34,y,3.86),(.70,y,3.86),.013,"alloy",7) for y in np.linspace(.92,2.62,7)]
    for sg in(-1,1):
        [loft("body",[[(sg*.95+a*.10,y,z+b*.09*k) for a,b in((-1,-1),(1,-1),(1,1),(-1,1))] for y,k in((.98,1.),(1.10,1.),(1.34 if 1 else 0,1.6))],"black",0,fit=0) for z in(-1.45,-.10,1.35,3.25)]
        lathe("body",[(-1.62,.105),(.58,.105)],"plastic",16,"z",(sg*1.115,1.06,0),"radial"); [lathe("body",[(z-.012,.112),(z+.012,.112)],"steel",16,"z",(sg*1.115,1.06,0),"radial") for z in(-1.4,-.5,.4)]; [lathe("body",[(z,.105),(z+o*.02,.095),(z+o*.021,.002)],"caliper",16,"z",(sg*1.115,1.06,0),(0,0,o)) for z,o in((-1.62,-1),(.58,1))]
        [ (lambda x_,z:rbox("body",(sg*1.216,2.02 if 0 else 1.62,z),(.006,.020,.050),"amber",.004))(0,z) for z in(-1.2,.6,2.4)]
    # pump cabinet on the right, extinguishers on the left
    rbox("body",(1.02,.72,-1.22),(.22,.26,.46),"white",.03); quad("body",(1.243,.50,-1.62),(1.243,.50,-.82),(1.243,.94,-.82),(1.243,.94,-1.62),"shutter",(1,0,0)); [ (rbox("body",(1.246,.955,-1.22),(.006,.012,.42),"black",.004)) ]
    for z in(.02,.20): lathe("body",[(.52,.002),(.52,.070),(.55,.078),(.90,.078),(.96,.05),(.98,.025),(1.03,.022)],"caliper",18,"y",(-1.10,0,z),"radial"); cyl("body",(-1.10,1.03,z),(-1.10,1.07,z-.05),.016,"black",8)
    rbox("body",(-1.06,.74,-1.25),(.20,.22,.40),"plastic",.03); airtank(-1.02,.72,-.42,.13,.28); fueltank(1.02,.74,.02,.20,.20,.36)
    n=[(0,.17),(.17,0),(0,-.17),(-.17,0)]; quad("body",*[(-.50+a,1.98+b,z1+.128) for a,b in n],"haz",(0,0,1),4.); rbox("body",(0,1.50,z1+.13),(.40,.13,.012),"orange",.01); quad("body",(-.38,1.385,z1+.1435),(.38,1.385,z1+.1435),(.38,1.615,z1+.1435),(-.38,1.615,z1+.1435),"adr",(0,0,1),4.); tail3(s,.0,.0) if 0 else None
    for sg in(-1,1):
        rbox("body",(sg*.92,.86,3.845),(.175,.060,.022),"black",.012); [rbox("taillight" if k=="redlamp" else "body",(sg*(.92+q),.86,3.870),(.050,.048,.006),k,.005) for q,k in((.112,"redlamp"),(0,"amber"),(-.112,"lens"))]; torus("body",(sg*.44,.62,3.86),.045,.015,"caliper",(1,0,0),14,6); quad("body",(sg*.98-.14,.70,3.8455),(sg*.98+.14,.70,3.8455),(sg*.98+.14,.79,3.8455),(sg*.98-.14,.79,3.8455),"chev",(0,0,1))
    rbox("body",(0,.72,3.80),(1.17,.062,.045),"black",.03); tablet("body",-.40,.86,3.850,.25,.054,1); rbox("body",(-.40,.86,3.843),(.26,.064,.005),"black",.004); pipe("body",[(-.05,.62,3.5),(-.05,.30,3.62),(-.05,.05,3.75)],.008,"steel",5)
    frame(s,-3.6,3.75); steps_(s,1.12,.36,-3.38,2,.16,dy=.26); fender(s,-2.70,.80,1.18,.66,-5,20,"black"); [fender(s,a,.72,1.20,.63,8,172,"black") for a in s.axles[1:]]; flap(.96,.36,2.64,.24,.18)
    s.arch("black",.006,.020,.40,axles=s.axles[:1])
    s.planks(1.13,1.02,-3.70,-2.06,"rubber"); [s.seat(sg*.62,1.58,-2.95,"seat",.25,.70,True,.05,10) for sg in(-1,1)]; s.dash(1.07,1.600,-3.40,-.62,low=.42,deep=.20,flat=True); s.helm(-.62,1.565,-3.22,.225,46,4); s.pedals(-.62,1.16,-3.56); rbox("inside",(0,1.20,-3.0),(.26,.18,.45),"trim",.06); liner(s,[(-1.0,-3.4),(1.0,-3.4),(1.0,-2.2),(-1.0,-2.2)],.045)
    W2=np.array((202,204,202.)); R_=np.array((150,28,24.)); K_=np.array((40,42,46.)); sp=slatpaint()
    def two(X,Y,Z,N,p_,k):
        c=np.ones(X.shape+(3,))*W2; cab=Z<-1.95; a=np.where(cab,rim_(Y,1.36,1.52,.005)*np.clip((np.abs(N[...,0])-.45)*6,0,1),0); b=np.where(cab,rim_(Y,1.545,1.565,.005)*np.clip((np.abs(N[...,0])-.45)*6,0,1),0); t_=np.where(~cab,rim_(Y,1.60,1.78,.005),0); u=np.where(~cab,rim_(Y,1.555,1.580,.005),0); q=np.maximum(a,t_)[...,None]; c=c*(1-q)+R_*q; q=np.maximum(b,u)[...,None]; c=c*(1-q)+K_*q; low=np.where(cab,np.clip((.93-Y)/.006+.5,0,1),0)[...,None]; return c*(1-low)+K_*low
    def over(c,g,k,X,Y,Z,N,U,V,px):
        c=sp(c,g,k,X,Y,Z,N,U,V,px)
        if k=="chev": c=np.where((((np.abs(X)+Y)/.09)%1<.5)[...,None],np.array((200,24,20.)),np.array((236,220,60.)))
        if k=="meshw": c=np.where((((np.abs((X*16)%1-.5)<.16)|(np.abs((Z*16)%1-.5)<.16)))[...,None],np.array((150,154,156.)),np.array((46,48,50.)))
        if k=="haz":
            a,b=X+.50,Y-1.98; d=np.abs(a)+np.abs(b); c=np.ones_like(c)*np.array((214,30,24.)); c=np.where((np.abs(d-.150)<.004)[...,None],250.,c); fl=(np.hypot(a*1.3,(b-.02)*.9)<.045+.012*np.sin(a*90))&(b>-.05); c=np.where(fl[...,None],np.array((20,20,20.)),c); c=np.where(((np.abs(b+.062)<.006)&(np.abs(a)<.05))[...,None],np.array((20,20,20.)),c)
        if k=="adr":
            u=(X+.38)/.76; v=(Y-1.385)/.23; c=np.ones_like(c)*np.array((240,130,20.)); e=(u<.02)|(u>.98)|(v<.06)|(v>.94)|(np.abs(v-.5)<.025)
            for tx,v0 in(("33",.55),("1203",.10)): im=_txt(tx,90); r=im.shape[1]/im.shape[0]*.36*.23/.76; a=(u-.5)/r+.5; b=1-(v-v0)/.36; m=(a>0)&(a<1)&(b>0)&(b<1); t_=np.zeros(X.shape); t_[m]=im[np.clip((b[m]*im.shape[0]).astype(int),0,im.shape[0]-1),np.clip((a[m]*im.shape[1]).astype(int),0,im.shape[1]-1)]; c=c*(1-t_[...,None])+20*t_[...,None]
            c=np.where(e[...,None],np.array((20,20,20.)),c)
        return c
    alloy(s.R,s.tw,.58,"steel","road",bolts=10); return dict(base=W2,two=two,metal=.3,over=over,number="Н 203 ВЗ",style="civil",kinds=dict(meshw=(150,154,156),chev=(236,220,60),haz=(214,30,24),adr=(240,130,20),steelrim=(150,152,154),caliper=(190,30,24)),marks=[("x",sg,"ОГНЕОПАСНО",1.0,2.13,.24,(196,26,22)) for sg in(-1,1)])

def mudwing(a,cy,x0,x1,R_,t0,t1,k="paint",lip=.10,round_=.09,nose=0.,n=22,p="body",sides=(-1,1)):
    """A wing over a front wheel, with a round outer edge. nose: how far it reaches down in front."""
    P_=[(x0,0.),(x0+(x1-x0)*.55,.012),(x1-round_,.0),(x1-round_*.35,-round_*.22),(x1,-round_),(x1,-round_-lip)]
    for g in sides:
        T=np.radians(np.linspace(t0,t1,n)); G=[]
        for x,d in P_: G.append([(g*x,cy+math.sin(t)*(R_+d+nose*max(0,math.cos(t))**2),a-math.cos(t)*(R_+d+nose*max(0,math.cos(t))**2)) for t in T])
        G=np.array(G); du=np.gradient(G,axis=0); dv=np.gradient(G,axis=1); N=unit(np.cross(du,dv)); m=G-np.array((g*(x0-.1),cy,a)); N*=np.sign((N*m).sum(-1,keepdims=True)+1e-9); emit(p,G,N,k)
def stack(x,z,y0,y1,k="chrome",r=.075):
    cyl("body",(x,y0,z),(x,y1,z),r,k,18); lathe("body",[(y0+.25,r*1.12),(y0+.27,r*1.5),(y1-.75,r*1.5),(y1-.73,r*1.12)],"chromep",18,"y",(x,0,z),"radial"); P_=[(x,y1,z),(x,y1+.10,z+.01),(x,y1+.20,z+.09)]; pipe("body",P_,r,k,14,3); lathe("body",[(.0,r*.86),(.001,.002)],"soot",12,"y",(x,y1+.21,z+.10),(0,1,0))
@body
def dalny(s):
    s.W_=1.16; ring=curves(W=[(-6.86,.62),(-6.6,.67),(-5.6,.76),(-4.62,.92)],y0=[(-6.86,1.00),(-4.6,1.00)],sh=[(-6.86,1.86),(-5.6,1.93),(-4.62,2.03)],top=[(-6.86,1.885),(-6.7,1.93),(-5.6,2.03),(-4.62,2.17)],wt=[(-6.86,.42),(-5.6,.50),(-4.62,.62)],drop=[(-6.86,.02),(-4.62,.03)],bow=((-9,0),(9,0)),tuck=.0,crease=.012,edge=.055,mid=.62,n6=.55)
    Z=[-6.84,-6.76,-6.40,-5.60,-5.0,-4.60]; s.shell(Z,lambda i:ring(Z[i]),4,bulge=((0,.01,.015,.01,.01),0),caps=(1,0),long={4:(.9,0,9)},corner=(1.2,0),edge=(1.2,0))
    zc=[-4.72,-4.66,-4.50,-4.10,-3.70,-3.36]; s.shell(zc,lambda i:[(x-.10*max(0,(y-2.10)/.9),y,z+(.40,.40,.36,.18,0,0)[i]*max(0,(y-2.10)/.90)) for x,y,z in boxring((.98,1.07,1.10,1.115,1.12,1.12)[i],1.0,(2.96,2.99,3.0,3.01,3.02,3.02)[i],.15,.0,.03,.52,.26)],5,bulge=((0,.03,.05,.06,.05,.04),0),caps=(1,0),corner=(0,0)); s.lining(-4.9,-3.3,2.12,(120,86,58),(66,46,34))
    zs=[-3.42,-3.38,-3.10,-2.84,-2.60,-2.47,-2.42]; yt=(3.06,3.13,3.48,3.62,3.64,3.60,3.50); s.shell(zs,lambda i:boxring((1.10,1.155,1.165,1.165,1.165,1.15,1.10)[i],1.0,yt[i],.20,.0,.04,.45,.22),5,corner=(0,0),bulge=((0,)*6,(0,.02,.03,.03,.02,.0)))
    s.window("body","z",[(-.925,2.215),(-.03,2.235),(-.03,2.830),(-.86,2.800)],-1,(.05,.02,.02,.07),w=.020); s.window("body","z",[(.925,2.215),(.03,2.235),(.03,2.830),(.86,2.800)][::-1],-1,(.07,.02,.02,.05),w=.020)
    d1=[(-4.50,1.04),(-4.52,2.10),(-4.18,2.90),(-3.46,2.92),(-3.46,1.04)]; f1=[(-4.36,2.17),(-4.13,2.80),(-3.55,2.82),(-3.55,2.17)]
    for sg,l in((-1,"l"),(1,"r")):
        n="door_f"+l; s.window(n,"x",f1,sg,.05,w=.018); part(n,(sg*1.12,1.5,-4.50),(0,1,0)); s.door(n,"x",d1,sg); s.pull(n,-3.58,2.00,sg,kind="chrome"); s.card(n,sg,-4.42,-3.52,1.2,2.08,belt=lambda z:2.11); grab(s,1.13,1.45,2.35,-3.40,sg); bigears(s,n,1.10,2.52,-4.42,sg,.30,.11,.22,"chrome")
        s.window("body","x",[(-3.12,2.17),(-2.72,2.17),(-2.72,2.52),(-3.12,2.52)],sg,.06,w=.018); s.gap("x",rounded([(-3.28,1.10),(-2.56,1.10),(-2.56,1.86),(-3.28,1.86)],.04),sg,.005); s.pull("body",-2.68,1.62,sg,l=.06,kind="chrome")
        # vents of the bonnet, the wing, tank, steps, stack, air cleaner
        s.well("body","x",[(-5.70,1.42),(-4.95,1.42),(-4.95,1.74),(-5.70,1.74)],sg,.03,.96,"black","black",.02,None,"chrome",.008); slats(s,"x",sg,[[(z,1.46+.042*i) for z in np.linspace(-5.66,-4.99,4)] for i in range(7)],.011,.006,"chrome")
        rbox("body",(sg*1.02,.66,-4.05),(.16,.13,.62),"chrome",.05); [quad("body",(sg*1.02-.13,y,-4.05-.5),(sg*1.02+.13,y,-4.05-.5),(sg*1.02+.13,y,-4.05+.5),(sg*1.02-.13,y,-4.05+.5),"treadp",(0,1,0)) for y in(.792,)]; rbox("body",(sg*1.06,.34,-4.05),(.12,.018,.42),"chrome",.012); [strut((sg*1.02,.54,z),(sg*1.06,.34,z),.012,"steel") for z in(-4.35,-3.75)]
        lathe("body",[(-3.34,.002),(-3.34,.25),(-3.32,.275),(-2.36,.275),(-2.34,.25),(-2.34,.002)],"chrome",26,"z",(sg*.99,.80,0),"radial"); [lathe("body",[(z-.022,.283),(z+.022,.283)],"black",26,"z",(sg*.99,.80,0),"radial") for z in(-3.16,-2.52)]; cyl("body",(sg*.99,1.04,-2.95),(sg*.99,1.10,-2.95),.05,"steel",12); quad("body",(sg*.99-.10,1.0765,-3.20),(sg*.99+.10,1.0765,-3.20),(sg*.99+.10,1.0765,-3.02),(sg*.99-.10,1.0765,-3.02),"treadp",(0,1,0))
        stack(sg*1.20,-2.30,1.05,3.62); airt=lathe("body",[(1.30,.002),(1.30,.13),(1.34,.165),(1.98,.165),(2.06,.12),(2.08,.06),(2.14,.05)],"chrome",22,"y",(sg*1.06,0,-4.90),"radial"); [lathe("body",[(y-.015,.170),(y+.015,.170)],"steel",22,"y",(sg*1.06,0,-4.90),"radial") for y in(1.42,1.86)]
        # lamps on the wing
        z=-6.52; lathe("body",[(z+.30,.03),(z+.20,.09),(z+.04,.135),(z-.02,.140),(z-.035,.128),(z-.01,.118)],"chrome",24,"z",(sg*.93,1.30,0),"radial"); bulb("headlight",(sg*.93,1.30,z-.005),.122,"lamp",-1,.05); lathe("body",[(z-.02,.122),(z-.045,.06),(z-.05,.002)],"clear",22,"z",(sg*.93,1.30,0),(0,0,-1)); cyl("body",(sg*.70,1.24,z+.10),(sg*.93,1.26,z+.10),.030,"chrome",10); rbox("body",(sg*1.12,1.335,-5.90 if 0 else -6.28),(.035,.030,.055),"amber",.012)
    mudwing(-5.73,s.R+.05,.66,1.235,.655,-12,172,"paint",.12,.11,.10)
    # grille, bumper, horns, visor, marker lamps
    zf=s.at("z",0,1.45,-1)[0][2]; s.well("body","z",[(-.50,1.06),(.50,1.06),(.50,1.76),(-.50,1.76)],-1,.05,.99,"black","mesh",.04,None,"chrome",.026); [rbox("body",(-.46+.0708*i,1.41,zf+.010),(.0085,.345,.014),"chrome",.006) for i in range(14)]; rbox("body",(0,1.80,zf-.010),(.12,.026,.012),"caliper",.01)
    rbox("body",(0,.66,-6.98),(1.18,.20,.055),"chrome",.05,None,1); [rbox("body",(sg*1.16,.66,-6.82),(.05,.20,.20),"chrome",.045) for sg in(-1,1)]; tablet("body",0,.62,-7.042,.25,.054,-1); [(rbox("body",(sg*.76,.66,-7.032),(.10,.055,.010),"black",.02),rbox("headlight",(sg*.76,.66,-7.040),(.084,.040,.006),"lamp",.012)) for sg in(-1,1)]; [torus("body",(sg*.44,.80,-7.02),.045,.014,"steel",(1,0,0),14,6) for sg in(-1,1)]; [rbox("body",(x,.50,-7.037),(.030,.012,.006),"amber",.005) for x in(-.95,-.5,.5,.95)]
    y=s.at("y",0,-4.05)[0][1]; [(rbox("body",(x,y+.02,-4.14),(.075,.018,.035),"chrome",.01),loft("headlight",[[(x+a*.055*k,y+.03+b*.045*k,zz) for a,b in((-1,0),(-1,.7),(-.5,1.2),(.5,1.2),(1,.7),(1,0))] for zz,k in((-4.20,.35),(-4.17,.85),(-4.09,1.),(-4.05,.8))],"amber",1)) for x in(-.76,-.38,0,.38,.76)]
    for sg in(-1,1): lathe("body",[(-4.52,.055),(-4.50,.045),(-4.36,.022),(-3.90,.020)],"chrome",16,"z",(sg*.18,y+.10,0),"radial"); lathe("body",[(-4.522,.054),(-4.46,.03),(-4.459,.002)],"soot",14,"z",(sg*.18,y+.10,0),(0,0,-1)); rbox("body",(sg*.18,y+.05,-4.05),(.018,.05,.02),"chrome",.008)
    loft("body",[[(x,yy,zz) for yy,zz in((2.90,-4.40),(2.93,-4.44),(2.81,-4.72),(2.79,-4.71),(2.83,-4.60),(2.87,-4.44))] for x in(-.90,-.86,-.4,0,.4,.86,.90)],"chrome",1,ends=1.); s.wiper(-.80,.60,2.255,1,"z",.12); s.wiper(.10,.60,2.265,1,"z",.12)
    # frame, coupling, the box
    frame(s,-6.7,4.55,.42,.96,.13,7); lathe("body",[(1.06,.44),(1.14,.44),(1.16,.40),(1.16,.002)],"steel",26,"y",(0,0,-1.70),"radial"); fender(s,-1.70,.74,1.26,.62,12,168,"black",y=.56); flap(1.0,.40,-1.02,.24,.20); [fender(s,a,.74,1.26,.60,25,155,"black",y=.55) for a in s.axles[2:]]; flap(1.0,.36,4.18,.24,.20)
    z0,z1=-2.14,4.60; zb=[z0,z0+.06,-1.4,0,1.5,3.0,z1-.06,z1]; s.shell(zb,lambda i:boxring(1.27-(0 if 0<i<7 else .012),1.18,3.93-(0 if 0<i<7 else .012),.05,.0,.012,.5,.25),5,bulge=((0,)*6,(0,)*6),long={0:(3,0,99),4:(1.2,0,99),5:(1.2,0,99)},corner=(2.4,2.4),edge=(2.4,2.4),bottom=True)
    for sg in(-1,1):
        s.strip("body","x",[(z,1.235) for z in np.linspace(z0+.05,z1-.05,24)],.045,.014,"alloy",sg); s.strip("body","x",[(z,3.86) for z in np.linspace(z0+.05,z1-.05,24)],.035,.012,"alloy",sg)
        [rbox("body",(sg*1.288,1.235,z),(.006,.020,.055),"amber",.004) for z in(-1.6,-.3,1.0,2.4,3.8)]; [pipe("body",[(sg*1.16,yy,-.55),(sg*1.16,yy,1.50)],.030,"alloy",8,1) for yy in(.62,.86)]; [rbox("body",(sg*1.13,.86,z),(.02,.34,.03),"alloy",.008) for z in(-.35,.48,1.30)]
        for z in(-.62,): rbox("body",(sg*.62,.72,z),(.055,.42,.055),"steel",.01); rbox("body",(sg*.62,.27,z),(.13,.02,.12),"steel",.01)
        rbox("body",(sg*.92,.92,1.86),(.20,.17,.22) if 0 else (.18,.15,.20),"plastic",.03)
    # cooler on the front wall
    rbox("body",(0,3.28,z0-.09),(.86,.46,.085),"white",.05,None,1); quad("body",(-.70,2.96,z0-.1765),(.70,2.96,z0-.1765),(.70,3.40,z0-.1765),(-.70,3.40,z0-.1765),"mesh",(0,0,-1)); rbox("body",(-.45,3.56,z0-.18),(.20,.045,.006),"black",.004); [pipe("body",[(q,1.28,z0+.0),(q,1.10,z0-.12),(q*.8,1.16,z0-.24),(q*.8,1.45,-2.44)],.016,k,6,3) for q,k in((-.12,"caliper"),(0,"yellow"),(.12,"blue"))]
    # doors at the back
    n=part("tailgate",(0,1.30,z1+.01),(1,0,0)); zz=z1+.012; [rbox(n,(sg*.625,2.56,zz),(.605,1.30,.012),"white",.01) for sg in(-1,1)]; [cyl(n,(x,1.26,zz+.040),(x,3.88,zz+.040),.017,"alloy",9) for x in(-.95,-.22,.22,.95)]; [(rbox(n,(x,yy,zz+.034),(.036,.030,.024),"steel",.008)) for x in(-.95,-.22,.22,.95) for yy in(1.32,2.2,3.0,3.82)]; [(rbox(n,(x+o*.12,1.86,zz+.052),(.15,.018,.012),"steel",.008),rbox(n,(x+o*.22,1.86,zz+.030),(.03,.045,.016),"black",.008)) for x,o in((-.22,-1),(.22,1),(-.95,1),(.95,-1))]; [rbox(n,(sg*1.215,yy,zz+.012),(.035,.055,.020),"steel",.008) for sg in(-1,1) for yy in(1.45,2.1,2.8,3.5)]; quad(n,(-1.20,1.305,zz+.0135),(1.20,1.305,zz+.0135),(1.20,1.385,zz+.0135),(-1.20,1.385,zz+.0135),"chev",(0,0,1))
    rbox("body",(0,.66,4.56),(1.17,.062,.045),"white",.02); quad("body",(-1.12,.61,4.6065),(1.12,.61,4.6065),(1.12,.71,4.6065),(-1.12,.71,4.6065),"chev",(0,0,1)); rbox("body",(0,1.02,4.56),(1.17,.075,.035),"black",.02); tablet("body",0,1.02,4.600,.25,.054,1); [strut((sg*.7,.70,4.52),(sg*.7,1.18,4.48),.03,"steel") for sg in(-1,1)]
    for sg in(-1,1): [rbox("taillight" if k=="redlamp" else "body",(sg*x,1.02,4.600),(.055,.048,.010),k,.008) for x,k in((1.06,"redlamp"),(.93,"redlamp"),(.80,"amber"),(.67,"lens"))]; [rbox("taillight",(sg*x,3.955,4.56),(.045,.020,.020),"redlamp",.008) for x in(1.1,.12)]
    # inside
    s.planks(1.04,1.18,-4.70,-3.40,"carpet"); s.planks(1.10,1.30,-3.40,-2.46,"carpet"); [s.seat(sg*.58,1.86,-4.0,"leather",.25,.74,True,.06,10) for sg in(-1,1)]; s.dash(1.0,2.150,-4.50,-.58,"wood",low=.45,deep=.10,flat=True); s.helm(-.58,2.06,-4.30,.235,40,4); s.pedals(-.58,1.34,-4.62); rbox("inside",(0,1.38,-4.0),(.16,.18,.40),"trim",.05); pipe("inside",[(.0,1.50,-4.15),(.0,1.95,-4.10)],.012,"chrome",7,1); M.blob("inside",(0,1.98,-4.10),(.035,.045,.035),"leather",10,8); rbox("inside",(0,1.80,-2.92),(1.06,.13,.42),"cloth",.06); rbox("inside",(-.72,1.98,-2.92),(.26,.065,.32),"white",.05); liner(s,[(-.85,-4.0),(.85,-4.0),(.85,-3.5),(-.85,-3.5)],.045,"leather")
    G_=np.array((22,52,46.)); O_=np.array((168,92,34.)); W2=np.array((202,204,202.)); C2=np.array((200,190,164.))
    def two(X,Y,Z,N,p_,k):
        c=np.ones(X.shape+(3,))*G_; tr=Z>-2.20; side=np.clip((np.abs(N[...,0])-.45)*6,0,1); w_=.05*np.clip((Z+5.5)/3,0,1); a=rim_(Y-w_,1.62,1.76,.005)*side*(~tr)*(Z>-4.6); b=rim_(Y-w_,1.785,1.810,.005)*side*(~tr)*(Z>-4.6); c=c*(1-a[...,None])+O_*a[...,None]; c=c*(1-b[...,None])+C2*b[...,None]
        rib=1-.10*(np.abs(((Z*3.2)%1)-.5)<.05)+.05*(np.abs(((Z*3.2)%1)-.60)<.04); t_=W2*np.where(side>.5,rib,1.)[...,None]; q=rim_(Y-.35*np.clip((Z-1.0)/3.6,-1,1),1.42,1.72,.006)*side; q2=rim_(Y-.35*np.clip((Z-1.0)/3.6,-1,1),1.76,1.80,.006)*side; t_=t_*(1-q[...,None])+G_*q[...,None]; t_=t_*(1-q2[...,None])+O_*q2[...,None]; return np.where(tr[...,None],t_,c)
    def over(c,g,k,X,Y,Z,N,U,V,px):
        if k=="chev": c=np.where((((np.abs(X)+Y)/.10)%1<.5)[...,None],np.array((200,24,20.)),np.array((238,238,234.)))
        if k=="mesh": c=np.where((((np.abs((X*30)%1-.5)<.20)|(np.abs((Y*30)%1-.5)<.20)))[...,None],np.array((70,72,76.)),np.array((14,14,15.)))
        if k in("treadp",): c=np.array((170,174,178.))*(1+.12*np.sign(np.sin((X+Z)*150)*np.sin((X-Z)*150)))[...,None]
        if k=="chromep": c=np.where((((Y*22)%1<.45)&((np.arctan2(X-np.sign(X)*1.20,Z+2.30)*4/math.pi)%1<.45))[...,None],np.array((30,30,32.)),c)
        return c
    alloy(s.R,s.tw,.60,"cap","road",bolts=10); return dict(base=G_,two=two,metal=.6,over=over,number="Т 100 РК",style="civil",kinds=dict(mesh=(20,20,22),chev=(236,236,232),treadp=(170,174,178),chromep=(196,200,204),alloy=(196,200,204),wood=(112,70,40),leather=(92,60,38)),marks=[("x",sg,"MONOLITH TRANS",1.25,2.92,.46,(16,78,66)) for sg in(-1,1)])
def rail(pts,ys,r=.020,k="sign",posts=None):
    """Handrails along a broken line on a floor y0: ys = (floor, heights...)."""
    P=[V3((a[0],0,a[1])) for a in pts]
    for y in ys[1:]: pipe("body",[tuple(q+V3((0,y,0))) for q in P],r*.85,k,7,1)
    for q in P: cyl("body",(q[0],ys[0],q[2]),(q[0],ys[-1],q[2]),r,k,8)
    for a,b in zip(P,P[1:]):
        m=int(np.linalg.norm(b-a)/1.1)
        for i in range(1,m+1): q=a+(b-a)*i/(m+1); cyl("body",(q[0],ys[0],q[2]),(q[0],ys[-1],q[2]),r,k,8)
def beam(p,a,b,w,h,k="paint",bev=.02,up=(0,1,0)):
    """A box girder between two points."""
    a,b=V3(a),V3(b); d=b-a; l=np.linalg.norm(d); d/=l; x=unit(np.cross(V3(up),d)); y=np.cross(d,x); rbox(p,tuple((a+b)/2),(w,h,l/2),k,bev,np.stack([x,y,d],1))
def ram(p,a,b,r=.09,rod=.6,k="paint",k2="chrome",t=.55):
    """A hydraulic cylinder with its rod."""
    a,b=V3(a),V3(b); m=a+(b-a)*t; cyl(p,tuple(a),tuple(m),r,k,16); cyl(p,tuple(m-(b-a)*.01),tuple(m+(b-a)*.012),r*1.12,"black",16); cyl(p,tuple(m),tuple(b),r*rod,k2,14); [M.blob(p,tuple(q),(r*1.1,)*3,"steel",10,8) for q in(a,b)]
@body
def granit(s):
    s.W_=1.98; R=s.R; Y="paint"
    # frame, axles, struts, hoist, tanks
    for g in(-1,1):
        beam("body",(g*.62,1.46,-4.0),(g*.62,1.46,3.95),.13,.27,"paint",.03); beam("body",(g*.62,1.62,-3.2),(g*.95,2.45,-2.2),.09,.12,"paint"); ram("body",(g*1.02,1.05,-2.15),(g*.86,2.25,-2.10),.15,.62,"paint","chrome",.62); ram("body",(g*1.02,1.10,2.45),(g*.72,1.92,2.75),.13,.62,"paint","chrome",.6)
        M.blob("body",(g*.95,1.02,2.15),(.30,.42,.42),"paint",16,12); lathe("body",[(g*1.02,.60),(g*1.28,.60),(g*1.30,.50),(g*1.30,.10)],"steel",26,"x",(0,R,2.15),(g,0,0)); lathe("body",[(g*1.02,.50),(g*1.28,.50),(g*1.30,.40),(g*1.30,.10)],"steel",24,"x",(0,R,-2.15),(g,0,0)); lathe("body",[(1.10,.002),(1.10,.30),(1.14,.34),(2.06,.34),(2.10,.30),(2.10,.002)],"paint" if g<0 else "black",22,"z",(g*1.05,1.58,-.95+.0),"radial") if 0 else None
    M.blob("body",(0,1.02,2.15),(.52,.52,.56),"paint",20,14); cyl("body",(-.95,1.02,2.15),(.95,1.02,2.15),.34,"paint",20); cyl("body",(-1.05,1.02,-2.15),(1.05,1.02,-2.15),.20,"paint",18); [beam("body",(-.62,1.46,z),(.62,1.46,z),.12,.18,"paint") for z in(-3.4,-1.0,.6,2.0,3.8)]; cyl("body",(0,1.30,-1.4),(0,1.12,1.7),.10,"steel",14)
    for g in(-1,1): airtank(g*1.02,1.50,-.28 if g>0 else -.28,.30,.62,"paint" if g>0 else "black"); rbox("body",(g*1.02,1.12,-.28),(.12,.12,.45),"paint",.03)
    # bonnet and radiator
    ring=lambda z,w=1.02:[(w,1.18,0.),(w,1.62,0.),(w,2.06,0.),(w,2.42,0.),(w-.05,2.54,0.),(w-.16,2.60,0.),(w*.5,2.63,0.),(0,2.64,0.)]
    s.shell([-4.28,-4.22,-3.9,-3.0,-2.1,-1.62],lambda i:ring(0,(.99,1.03,1.04,1.04,1.04,1.04)[i]),5,caps=(1,1),bulge=((0,.01,.015,.015,.01,0),(0,)*6),long={4:(1,0,9)},corner=(1.4,1.4),edge=(1.4,1.4))
    s.well("body","z",[(-.84,1.28),(.84,1.28),(.84,2.40),(-.84,2.40)],-1,.07,.985,"black","mesh",.05,None,"black",.030); [rbox("body",(x,1.84,-4.292),(.016,.55,.016),"black",.008) for x in np.linspace(-.72,.72,9)]; [rbox("body",(0,y,-4.300),(.82,.014,.012),"black",.006) for y in np.linspace(1.42,2.26,5)]; rbox("body",(0,2.50,-4.30),(.34,.055,.014),"black",.02)
    for g in(-1,1): s.well("body","x",[(-3.1,1.40),(-1.85,1.40),(-1.85,2.30),(-3.1,2.30)],g,.05,.98,"black","mesh",.04,None,"black",.02)
    beam("body",(-1.96,.90,-4.34),(1.96,.90,-4.34),.17,.14,"black",.05,(0,1,0)); [rbox("body",(g*1.30,1.36,-4.26),(.22,.17,.10),"black",.04) for g in(-1,1)]; [bulb("headlight",(g*x,1.36,-4.352),.085,"lamp",-1,.035) for g in(-1,1) for x in(1.20,1.40)]; [torus("body",(g*.72,.80,-4.48),.075,.026,"caliper",(1,0,0),16,7) for g in(-1,1)]; quad("body",(-1.9,.78,-4.4825),(-1.0,.78,-4.4825),(-1.0,1.02,-4.4825),(-1.9,1.02,-4.4825),"chev",(0,0,-1)); quad("body",(1.0,.78,-4.4825),(1.9,.78,-4.4825),(1.9,1.02,-4.4825),(1.0,1.02,-4.4825),"chev",(0,0,-1))
    # wings, deck, stairs, rails
    mudwing(-2.15,R,1.06,2.03,1.22,8,164,"paint",.10,.06,.0,20); rbox("body",(0,2.68,-2.74),(2.0,.055,1.38),"paint",.03); quad("body",(-1.97,2.7375,-4.09),(1.97,2.7375,-4.09),(1.97,2.7375,-1.38),(-1.97,2.7375,-1.38),"treadp",(0,1,0)); [beam("body",(g*1.45,1.95,-4.05),(g*1.45,2.66,-3.95),.05,.05,"paint") for g in(-1,1)]
    for i in range(7): x=.38+.0; rbox("body",(1.62,.66+.30*i,-4.40+.042*i),(.31,.018,.12),"steel",.008)
    [pipe("body",[(1.62+d,.55,-4.52),(1.62+d,2.68,-4.24),(1.62+d,3.60,-4.14)],.024,"sign",8,1) for d in(-.33,.33)]; rail([(1.95,-1.42),(1.95,-4.06),(1.97,-4.06)],(2.70,3.18,3.62)); rail([(1.28,-4.06),(-.46,-4.06)],(2.70,3.18,3.62)); rail([(.0,-1.40),(1.95,-1.40)],(2.70,3.18,3.62))
    # cab on the left
    cx=-1.18; W=.66; zc=[-3.70,-3.64,-3.50,-3.1,-2.6,-2.1,-1.80,-1.76]; hh=(4.38,4.46,4.52,4.54,4.54,4.54,4.50,4.42); sh=lambda i:[(x-.03*max(0,(y-3.4)/1.1),y,z+(.16,.16,.12,.05,0,0,0,0)[i]*max(0,(y-3.40)/1.1)) for x,y,z in boxring((.60,.645,.66,.66,.66,.66,.645,.60)[i],2.74,hh[i],.10,.0,.03,.5,.25)]
    n0=len(M.GRIDS); s.shell(zc,sh,5,corner=(0,0),bulge=((0,.01,.02,.02,.01,0),(0,)*6)); s.lining(-3.8,-1.7,3.30)
    def move(gs):
        for g in gs: g["G"]=np.asarray(g["G"],float)+np.array((cx,0,0))
    move(M.GRIDS[n0:]); s.skins[-1]=[(t,P_+np.array((cx,0,0)),N) for t,P_,N in s.skins[-1]]; s._sk=None
    s.window("body","z",[(cx-.54,3.36),(cx+.54,3.36),(cx+.50,4.34),(cx-.50,4.34)],-1,.06,w=.022); s.window("body","z",[(cx-.48,3.50),(cx+.48,3.50),(cx+.46,4.30),(cx-.46,4.30)],1,.06,w=.022)
    s.window("door_fl","x",[(-2.94,3.30),(-2.94,4.32),(-2.16,4.32),(-2.16,3.30)],-1,.05,w=.020); part("door_fl",(cx-W,3.4,-3.05),(0,1,0)); s.door("door_fl","x",[(-3.04,2.80),(-3.04,4.42),(-2.06,4.42),(-2.06,2.80)],-1); s.pull("door_fl",-2.18,3.16,-1,kind="black"); s.window("body","x",[(-3.52,3.42),(-3.46,4.30),(-3.14,4.32),(-3.14,3.42)],-1,.05,w=.018)
    for z0,z1 in((-3.50,-2.75),(-2.66,-1.92)): s.window("body","x",[(z0,3.40),(z0,4.32),(z1,4.32),(z1,3.40)],1,.05,w=.020) if 0 else None
    rbox("body",(cx,4.60,-2.74),(W+.10,.035,1.08),"paint",.03); [grab(s,-(cx-W)-.0,3.0,3.9,z,-1,"sign") for z in(-3.12,-1.96)]; lathe("body",[(4.63,.075),(4.67,.075)],"black",16,"y",(cx-.4,0,-2.2),"radial"); lathe("headlight",[(4.67,.062),(4.78,.056),(4.82,.03),(4.825,.002)],"amber",16,"y",(cx-.4,0,-2.2),"radial"); bigears(s,"body",-(cx-W)-.02,3.95,-3.62,-1,.30,.11,.24); bigears(s,"body",1.90,3.85,-4.02,1,.30,.11,.12); [ (rbox("body",(x,4.66,-3.76),(.07,.045,.04),"black",.015),bulb("headlight",(x,4.66,-3.795),.036,"lamp",-1,.01)) for x in(cx-.45,cx+.45)]
    s.wiper(cx-.30,.55,3.42,1,"z",.10)
    # engine room behind the bonnet: air cleaners, exhausts, cabinet
    rbox("body",(1.18,3.10,-2.30),(.52,.36,.62),"paint",.05); s.fills.append(None); quad("body",(1.703,2.85,-2.80),(1.703,2.85,-1.80),(1.703,3.36,-1.80),(1.703,3.36,-2.80),"mesh",(1,0,0)); [ (lathe("body",[(2.74,.17),(3.62,.17),(3.68,.12),(3.72,.12),(3.74,.19),(3.80,.19),(3.84,.05),(3.845,.002)],"black",20,"y",(x,0,-3.55),"radial")) for x in(.25,.68)]
    for x in(.05,.32): cyl("body",(x,2.70,-1.62),(x,4.05,-1.62),.095,"steel",16); lathe("body",[(3.0,.125),(3.75,.125)],"chromep",16,"y",(x,0,-1.62),"radial"); pipe("body",[(x,4.05,-1.62),(x,4.18,-1.60),(x,4.26,-1.50)],.09,"steel",14,3)
    rbox("body",(-.10,2.98,-2.10),(.20,.22,.35),"paint",.04)
    # the body: floor and flanks with ribs, canopy over the cab, hinged at the back
    n=part("tool",(0,2.05,3.45),(1,0,0)); 
    for g in(-1,1):
        Z=[-1.62,-1.0,1.6,3.95]; top=[4.34,4.30,4.14,4.00]; low=[2.74,2.12,2.04,3.0]
        for i in range(3):
            for x,k_,o in((1.94,"paint",g),(1.82,"worn",-g)): quad(n,(g*x,low[i],Z[i]),(g*x,low[i+1],Z[i+1]),(g*x,top[i+1],Z[i+1]),(g*x,top[i],Z[i]),k_,(o,0,0))
        beam(n,(g*1.90,4.36,-1.66),(g*1.90,4.01,3.98),.085,.055,"paint",.02); beam(n,(g*1.94,2.10,-1.0),(g*1.94,2.02,1.6),.05,.07,"paint",.02); beam(n,(g*1.94,2.02,1.6),(g*1.94,2.98,3.95),.05,.07,"paint",.02); beam(n,(g*1.94,2.74,-1.62),(g*1.94,2.12,-1.0),.05,.07,"paint",.02); beam(n,(g*1.96,3.05,-1.62),(g*1.96,3.40,3.95),.05,.06,"paint",.02)
        for z,a,b in((-1.30,2.44,4.28),(-.45,2.14,4.24),(.50,2.10,4.18),(1.50,2.08,4.12),(2.45,2.42,4.06),(3.35,2.78,4.02)): beam(n,(g*2.00,a,z),(g*2.00,b,z),.07,.09,"paint",.02,(0,0,1))
    X=lambda y0,z0,y1,z1,k,o,x=1.94:quad(n,(-x,y0,z0),(x,y0,z0),(x,y1,z1),(-x,y1,z1),k,o)
    X(2.12,-1.0,2.04,1.6,"paint",(0,-1,0)); X(2.04,1.6,3.0,3.95,"paint",(0,-1,-.2)); X(2.74,-1.62,2.12,-1.0,"paint",(0,-1,-1)); X(2.74,-1.62,4.34,-1.62,"paint",(0,0,-1)); X(2.24,-1.0,2.16,1.6,"worn",(0,1,0),1.82); X(2.16,1.6,3.12,3.95,"worn",(0,1,-.2),1.82); X(2.80,-1.52,2.24,-1.0,"worn",(0,1,1),1.82); X(2.80,-1.52,4.30,-1.52,"worn",(0,0,1),1.82); X(3.0,3.95,3.12,3.95,"paint",(0,0,1),1.94)
    [beam(n,(-1.90,y,z),(1.90,y,z),.06,.07,"paint",.02) for y,z in((2.05,-.4),(2.03,.5),(2.02,1.3),(2.42,2.55),(2.80,3.45))]; [beam(n,(x,2.80,-1.66),(x,4.30,-1.66),.07,.05,"paint",.02,(0,0,1)) for x in(-1.2,-.4,.4,1.2)]
    # canopy
    loft(n,[[(x,4.34+d,z) for z,d in((-1.55,-.04),(-1.62,.07),(-3.4,.21),(-4.10,.27),(-4.16,.22),(-4.10,.17),(-3.4,.11),(-1.62,-.05))] for x in(-1.94,-1.90,-.6,.6,1.90,1.94)],"paint",0,fit=0); [beam(n,(x,4.43,-1.70),(x,4.62,-4.05),.05,.05,"paint",.015) for x in(-1.6,-.8,0,.8,1.6)]; quad(n,(-1.90,4.565,-4.168),(1.90,4.565,-4.168),(1.90,4.605,-4.160),(-1.90,4.605,-4.160),"chev",(0,0,-1))
    [ram("body",(g*.46,1.55,.10),(g*.46,2.02,.95),.15,.7,"paint","chrome",.75) for g in(-1,1)]
    [ (rbox("body",(g*.86,1.42,3.99),(.17,.075,.03),"black",.02),[rbox("taillight" if k=="redlamp" else "body",(g*(.86+q),1.42,4.022),(.046,.055,.008),k,.008) for q,k in((.10,"redlamp"),(0,"amber"),(-.10,"lens"))]) for g in(-1,1)]; part("taillight") if "taillight" not in M.PARTS else 0; [torus("body",(g*.62,1.10,4.0),.07,.024,"caliper",(1,0,0),16,7) for g in(-1,1)]; [flap(1.45,1.05,3.28,.36,.42)]
    # inside the cab
    quad("inside",(cx-.62,2.80,-3.62),(cx+.62,2.80,-3.62),(cx+.62,2.80,-1.80),(cx-.62,2.80,-1.80),"rubber",(0,1,0)); s.seat(-1.10,3.02,-2.55,"seat",.24,.66,True,.05,8); s.seat(-.30-.42,3.02,-2.35,"seat",.18,.45,False,.02,6,False) if 0 else None; loft("inside",[[(x,y,z) for y,z in((2.86,-3.60),(3.34,-3.60),(3.40,-3.50),(3.36,-3.24),(3.18,-3.18),(2.86,-3.22))] for x in(cx-.60,cx-.56,cx,cx+.56,cx+.60)],"trim",1,ends=1.); quad("inside",(-1.30,3.215,-3.176),(-.90,3.215,-3.176),(-.90,3.335,-3.226),(-1.30,3.335,-3.226),"clocks",(0,.3,1),4.); s.live=dict(clock=[-1.10,3.275,-3.198,.195,.062]); s.helm(-1.10,3.36,-3.02,.215,38,3); s.pedals(-1.10,2.92,-3.44); rbox("inside",(-.70,3.02,-2.75),(.10,.16,.35),"trim",.04)
    Y_=np.array((190,138,34.)); K_=np.array((30,30,32.))
    def over(c,g,k,X,Y,Z,N,U,V,px):
        if k=="chev": c=np.where((((np.abs(X)+Y)/.16)%1<.5)[...,None],np.array((26,26,28.)),np.array((236,190,30.)))
        if k=="mesh": c=np.where((((np.abs(((X+Z)*22)%1-.5)<.18)|(np.abs((Y*22)%1-.5)<.18)))[...,None],np.array((66,68,70.)),np.array((13,13,14.)))
        if k=="treadp": c=np.array((92,94,96.))*(1+.14*np.sign(np.sin((X+Z)*95)*np.sin((X-Z)*95)))[...,None]
        if k=="chromep": c=np.where((((Y*18)%1<.45)&((np.arctan2(X-.18,Z+1.62)*5/math.pi)%1<.45))[...,None],np.array((26,26,28.)),c*.7)
        if k=="worn": r=noise3_(X*2.2,Y*2.2,Z*2.2) if "noise3_" in globals() else 0; c=np.array((112,104,92.))*(1+.16*np.sin(Z*46+3*np.sin(X*3))[...,None]*.35)+(r[...,None]*14 if hasattr(r,"shape") else 0)
        return c
    alloy(s.R,s.tw,.56,"steel","mud",bolts=12); return dict(base=Y_,metal=.05,matt=.3,over=over,style="work",number="К 001",kinds=dict(mesh=(20,20,22),chev=(236,190,30),treadp=(92,94,96),chromep=(112,116,120),steelrim=(190,138,34),worn=(112,104,92),sign=(240,196,40)),marks=[("x",g,q,z,3.62,.42,(30,30,32)) for g in(-1,1) for q,z in zip("ГРАНИТ"[::-g],(-.875,.025,1.0,1.975,2.90,3.66))])      # a letter between every two ribs
