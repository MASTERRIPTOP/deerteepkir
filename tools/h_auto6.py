# -*- coding: utf-8 -*-
"""Pit bikes: eight of our own, from a child's one to a scout's. Built by h_new.py; what they weigh and how fast they are is in h_pit.py."""
from h_auto import *
from h_auto import _txt
from h_auto2 import *
from h_auto3 import ringx,bikewheel,springs
import h_auto3
HANDS=[]
def bars_(b,L,fork,y,z,w,up,back,k="black",grip=.10,*a):
    """The bars; where the hands lie on them is written into the cockpit by h_bikes.py."""
    HANDS[:]=[w-grip*.5,y+up,z+back*.82]; h_auto3.bars_(b,L,fork,y,z,w,up,back,k,grip,*a)
def T(*q,r=.012,k="black",p="body",m=9,n=3): pipe(p,list(q),r,k,m,n)
def head(s,fork):
    """Fork and bars turn about the line from the axle to the top of the fork."""
    L=np.array((0,fork[0]-s.R,fork[1]-s.axles[0]),float); L/=np.linalg.norm(L); ax=tuple(L); return part("fork",(0,fork[0],fork[1]),ax),part("swheel",(0,fork[0],fork[1]),ax),L
def forks(s,n,L,fork,x=.075,top=.03,r=(.019,.023),up="gold",low="black",split=.50,brake=.115):
    A=V3((0,fork[0],fork[1]))+L*top; B=V3((0,s.R,s.axles[0])); R_=rot((1,0,0),math.degrees(math.atan2(L[2],L[1])))
    for g in(-1,1):
        q=V3((g*x,0,0)); m=A+(B-A)*split; cyl(n,tuple(A+q),tuple(m+q),r[1],up,14); cyl(n,tuple(m+q),tuple(B+q),r[0],low,14); cyl(n,tuple(m+q+L*.010),tuple(m+q-L*.014),r[1]*1.12,"black",14); cyl(n,tuple(A+q),tuple(A+q+L*.012),r[1]*.7,"blue",10); rbox(n,(g*x,s.R,s.axles[0]),(.015,.028,.024),"alloy",.008)
        if low!="black": pass
        rbox(n,tuple(B+q+L*.16+V3((g*.016,0,-.014))),(.006,.085,.020),"paint2",.004,R_)                       # guard of the slider
    if brake: rbox(n,(-x+.014,s.R+brake*.72,s.axles[0]+brake*.62),(.018,.036,.024),"caliper",.010,rot((1,0,0),-38)); T((-x+.012,s.R+brake*.9,s.axles[0]+brake*.7),(-x-.004,s.R+.20,s.axles[0]+.12),tuple(A+V3((-x+.02,-.03,.02))),r=.004,p=n,m=5)
    for t in(.012,.130): c=A-L*t; rbox(n,tuple(c),(x+.024,.011,.028),"black",.009,R_)
def pot(c,u,h,r=.055,n=7,k="grey",fin="steel",head_="grey",plug=True):
    """An air-cooled pot, standing or lying."""
    c=V3(c); u=unit(V3(u)); a=unit(np.cross(u,(1,0,0))); R_=np.stack([V3((1,0,0)),u,a],1); cyl("body",tuple(c),tuple(c+u*h),r*.84,k,16)
    [rbox("body",tuple(c+u*h*(i+.5)/n),(r*1.14,.0032,r*1.10),fin,.003,R_) for i in range(n)]; rbox("body",tuple(c+u*(h+.026)),(r*.96,.026,r*1.0),head_,.016,R_); [rbox("body",tuple(c+u*(h+.026)+V3((g*r*.98,0,0))),(.006,.017,r*.55),"steel",.005,R_) for g in(-1,1)]
    if plug: q=c+u*(h+.02)-a*0+V3((-r*1.0,0,0)); cyl("body",tuple(q),tuple(q+V3((-.030,.010,0))),.008,"white",7); T(tuple(q+V3((-.030,.010,0))),tuple(q+V3((-.055,.06,.05))),tuple(q+V3((-.030,.13,.10))),r=.0045,m=5)
    return c+u*(h+.03)
def frame(top=(.79,-.35),piv=(.335,.150),sub=(.70,.52),k="frame",r=.0150,w=.078,low=.235):
    y,z=top; T((0,y+.030,z-.008),(0,y-.115,z+.036),r=.026,k=k,m=12)
    for g in(-1,1):
        T((g*.014,y+.004,z+.014),(g*.060,y-.030,z+.130),(g*w,y-.110,z+.300),(g*w,y-.24,piv[1]-.03),(g*(w-.006),piv[0]+.02,piv[1]),(g*(w-.010),low+.03,piv[1]-.03),r=r,k=k)
        T((g*.012,y-.095,z+.034),(g*.040,y-.27,z+.075),(g*.054,low+.06,z+.150),(g*.058,low,z+.250),(g*.060,low,piv[1]-.09),(g*(w-.012),low+.04,piv[1]-.02),r=r*.80,k=k)
        T((g*w,y-.120,z+.330),(g*.062,sub[0]-.035,.20),(g*.046,sub[0]+.022,sub[1]),r=r*.62,k=k); T((g*(w-.002),piv[0]+.13,piv[1]-.01),(g*.060,sub[0]-.16,.27),(g*.047,sub[0]-.005,sub[1]-.10),r=r*.55,k=k)
        lathe("body",[(g*(w+.004),.022),(g*(w+.012),.020),(g*(w+.013),.004)],"alloy",14,"x",(0,piv[0],piv[1]),(g,0,0))
    T((-.046,sub[0]+.020,sub[1]-.01),(.046,sub[0]+.020,sub[1]-.01),r=r*.55,k=k)
def swing(s,piv=(.335,.150),big=.88,k="alloy",x=.070,h=.026,brake=.10,cog=.075,sp=(.020,.022)):
    """Swing arm, chain, rear brake, the axle with its bolts."""
    y1,z1=s.R*big,s.axles[1]
    for g in(-1,1):
        loft("body",[[(g*(X+a*.012),y+b_*H,z) for a,b_ in((-1,-1),(-1,1),(1,1),(1,-1))] for X,y,H,z in((x*.86,piv[0],h*1.15,piv[1]-.01),(x*1.0,lerp(piv[0],y1,.35)-.004,h,lerp(piv[1],z1,.35)),(x*1.08,lerp(piv[0],y1,.75),h*.80,lerp(piv[1],z1,.75)),(x*1.08,y1,h*.95,z1+.030))],k,1)
        lathe("body",[(g*(x*1.08+.012),.016),(g*(x*1.08+.026),.014),(g*(x*1.08+.027),.002)],"steel",8,"x",(0,y1,z1),(g,0,0)); rbox("body",(g*x*1.08,y1,z1+.040),(.010,.010,.014),"blue",.004)
    rbox("body",(0,piv[0]-.004,piv[1]+.055),(x*.95,h*.8,.026),k,.010)
    X=-x*.72
    if cog: [cyl("body",(X,piv[0]+.012+g*sp[0],piv[1]-.075),(X,y1+g*cog*.92,z1),.0050,"chain",5) for g in(-1,1)]; lathe("body",[(X-.003,sp[1]),(X+.003,sp[1])],"steel",14,"x",(0,piv[0]+.012,piv[1]-.075),"radial"); lathe("body",[(X-.003,cog),(X+.003,cog),(X+.003,cog*.72),(X-.003,cog*.72),(X-.003,cog)],"gold",30,"x",(0,y1,z1),"radial"); rbox("body",(X,lerp(piv[0],y1,.92)-cog*.8,lerp(piv[1],z1,.92)),(.012,.020,.032),"black",.006)
    if brake: rbox("body",(x*.74,y1+brake*.55,z1-brake*.62),(.015,.022,.030),"caliper",.009,rot((1,0,0),32))
def shock(a,b,r=.030,k="yellow"): springs("body",a,b,r,.0062,k,6); cyl("body",tuple(V3(b)+V3((0,-.02,.034))),tuple(V3(b)+V3((0,-.085,.044))),.014,"gold",10)
def cases(y=.375,z=.02,k="grey",cover="cover",w=.072,l=.125,h=.066,kick=True):
    """Crankcase with its round covers, gear lever, kick starter, foot pegs."""
    rbox("body",(0,y,z),(w,h,l),k,.026,None,1); rbox("body",(0,y-.012,z+.045),(w*.92,h*1.02,l*.62),k,.024,None,1)
    lathe("body",[(-w,.056),(-w-.020,.052),(-w-.024,.040),(-w-.026,.002)],cover,22,"x",(0,y+.004,z-.045),(-1,0,0)); lathe("body",[(w,.060),(w+.022,.055),(w+.027,.036),(w+.028,.002)],cover,22,"x",(0,y,z-.030),(1,0,0)); [cyl("body",(g*(w+.018),y+math.sin(t)*.050,z-.036+math.cos(t)*.050),(g*(w+.024),y+math.sin(t)*.050,z-.036+math.cos(t)*.050),.0045,"steel",6) for g in(-1,1) for t in np.linspace(.4,6.7,7)[:-1]]
    lathe("body",[(w,.038),(w+.014,.036),(w+.016,.002)],cover,18,"x",(0,y-.012,z+.065),(1,0,0)); T((-w-.012,y-.030,z+.060),(-w-.022,y-.026,z-.020),(-w-.034,y-.034,z-.055),r=.0055,k="alloy",m=6); cyl("body",(-w-.032,y-.034,z-.055),(-w-.062,y-.034,z-.055),.0075,"rubber",8)
    if kick: T((w+.014,y+.018,z+.070),(w+.022,y+.075,z+.085),(w+.030,y+.150,z+.070),r=.0075,k="alloy",m=7); cyl("body",(w+.026,y+.150,z+.070),(w+.068,y+.152,z+.068),.009,"rubber",8)
def pegs(y=.285,z=.115,x=.105,l=.060,k="steel"):
    for g in(-1,1): T((g*.060,y+.02,z),(g*x,y,z),r=.009,k=k,m=7); rbox("body",(g*(x+l*.55),y+.004,z),(l*.55,.009,.020),k,.005); [rbox("body",(g*(x+l*(.10+.30*i)),y+.016,z+e*.015),(.006,.005,.004),k,.002) for i in range(4) for e in(-1,1)]
def pedals(y=.285,z=.10): T((.082,y+.03,z+.02),(.100,y+.012,z-.07),(.108,y+.018,z-.135),r=.0060,k="alloy",m=6); rbox("body",(.112,y+.022,z-.140),(.020,.006,.012),"alloy",.004)
def filter_(c,d=(0,.2,1),r=.034,l=.085,k="red"): c=V3(c); d=unit(V3(d)); cyl("body",tuple(c-d*.050),tuple(c),.017,"grey",12); cyl("body",tuple(c),tuple(c+d*l),r,k,18,r*.80); [cyl("body",tuple(c+d*l*t),tuple(c+d*(l*t+.004)),r*(1.06-.2*t),"black",18) for t in(.0,.95)]
def sit(z0,z1,y,rise=.045,w=.082,k="seatc",thick=.060,step=0.):
    l=z1-z0; loft("body",[ringx(z0+l*t,w*a,y-thick*b_+rise*c,w*a*1.07,y-thick*b_*.42+rise*c,w*a*.78,y+rise*c-.004,.006) for t,a,b_,c in((0,.42,.45,.55),(.09,.62,.75,.30),(.26,.90,1.0,.05),(.50,1.02,1.0,.0),(.72,.98,.92,.18+step*.6),(.90,.78,.70,.62+step*.4),(1,.52,.42,.95))],k,1)
def tail(z0,z1,y0,y1,w=.074,k="paint",thin=.010):
    l=z1-z0; loft("body",[[(x*w*a,lerp(y0,y1,t**1.25)+h*.8*a-b_*thin,z0+l*t) for x,h,b_ in((-1,-.030,0),(-.72,.010,0),(-.30,.018,0),(.30,.018,0),(.72,.010,0),(1,-.030,0),(.70,.0,1),(-.70,.0,1))] for t,a in((0,1.05),(.28,1.02),(.60,.92),(.86,.80),(1,.55))],k,1)
def sides(z0,z1,y0,y1,x=.088,k="paint2",g_=(-1,1),slant=.10):
    """The number panels beside the seat."""
    for g in g_: loft("body",[[(g*(X+a*.005),lo+(hi-lo)*v,z+(v-.5)*.05) for a,v in((-1,0),(-1,.5),(-1,1),(1,1),(1,.5),(1,0))] for X,lo,hi,z in((x*.88,y0+.045,y1-.020,z0),(x*1.04,y0+.010,y1-.004,lerp(z0,z1,.28)),(x*1.02,y0+slant*.35,y1+.004,lerp(z0,z1,.66)),(x*.72,y0+slant,y1+.010,z1))],k,1,kinds=lambda t,k=k:"black" if t[0]=="s" and t[2] in(0,1) else k)
def shroud(z0,z1,y0,y1,x=.150,k="paint",vent=True):
    """Wings beside the tank, open in front so that air gets to the engine."""
    for g in(-1,1):
        loft("body",[[(g*(X+a*.006),lo+(hi-lo)*v,z+(1-v)*sl) for a,v in((-1,0),(-1,.5),(-1,1),(1,1),(1,.5),(1,0))] for X,lo,hi,z,sl in((x,lerp(y0,y1,.42),y1-.050,z0,.060),(x*.98,y0+.010,y1-.012,lerp(z0,z1,.24),.050),(x*.84,y0-.010,y1,lerp(z0,z1,.52),.020),(x*.66,lerp(y0,y1,.34),y1+.004,lerp(z0,z1,.80),.0),(x*.56,lerp(y0,y1,.62),y1,z1,.0))],k,1,kinds=lambda t,k=k:"black" if t[0]=="s" and t[2] in(0,1) else k)
        if vent: [rbox("body",(g*(x*.965-.030*i),lerp(y0,y1,.46)-.010*i,lerp(z0,z1,.20+.13*i)),(.004,.036,.010),"black",.003,rot((1,0,0),24)) for i in range(3)]
def tank(z0,z1,y0,y1,w=.085,k="paint",cap=True):
    l=z1-z0; loft("body",[ringx(z0+l*t,w*a*.62,lerp(y0,y1,.20),w*a,lerp(y0,y1,.62),w*a*.70,y1-d,.012) for t,a,d in((0,.55,.055),(.16,.88,.016),(.42,1.05,.0),(.72,.98,.020),(1,.62,.060))],k,2,fit=1)
    if cap: lathe("body",[(y1+.004,.026),(y1+.014,.026),(y1+.018,.020),(y1+.019,.002)],"black",18,"y",(0,0,z0+l*.34),(0,1,0)); T((0,y1+.016,z0+l*.34),(0,y1+.045,z0+l*.22),(0,y1+.050,z0+l*.02),r=.0038,k="black",m=5)
def guard(s,n,over=.055,z0=-.40,z1=.30,w=.056,k="paint",up=.0,point=.010):
    """Front mudguard, high above the tyre as on cross bikes. z0, z1: how far it reaches before and behind the axle."""
    y=s.R*2+over; c=s.axles[0]; L_=[(z0,-.020-up,.45),(z0*.72,.018,.86),(z0*.25,.050,1.02),(.18*z1/.3,.046,1.0),(z1*.80,.020,.80),(z1,-.014,.55)]
    loft(n,[[(x*w*a,y+h+q*.9,c+z) for x,q in((-1,-.018),(-1,-.006),(-.62,.008),(.62,.008),(1,-.006),(1,-.018),(.55,-.004),(-.55,-.004))] for z,h,a in L_],k,1)
def plate(n,c,w=.082,h=.092,k="paint2",tilt=-20,lamp=True,rim="paint"):
    """The shield in front of the bars, with a narrow lamp below the number."""
    R_=rot((1,0,0),tilt); c=V3(c); f=lambda x,y,z:tuple(c+R_@V3((x*w,y*h,z)))
    O_=[(-.62,-1),(-.96,-.42),(-1.0,.40),(-.72,1.0),(.72,1.0),(1.0,.40),(.96,-.42),(.62,-1)]
    loft(n,[[f(x*q,y*q,z+abs(x)**2*.022) for x,y in O_] for q,z in((1.0,.010),(1.02,.0),(.97,-.007),(.86,-.009))],k,1)
    if rim: T(*[f(x*1.02,y*1.02,-.001+abs(x)**2*.022) for x,y in(O_+O_[:1])],r=.0052,k=rim,p=n,m=6,n=2)
    if lamp:
        rbox(n,f(0,-.62,-.012),(w*.52,h*.19,.007),"black",.005,R_); part("headlight"); [rbox("headlight",f(x,-.62,-.020),(w*.135,h*.10,.004),"led",.003,R_) for x in(-.33,0,.33)]; part("body")
def handguards(b,L,w,y,z,k="paint2"):
    for g in(-1,1): loft(b,[[(g*x,y+v*h+dy,z_+e) for v,e in((-1,0),(0,-.006),(1,0),(1,.006),(0,.002),(-1,.006))] for x,h,dy,z_ in((w+.022,.024,.0,z+.012),(w+.004,.038,.004,z-.050),(w*.80,.040,.004,z-.080),(w*.60,.026,.0,z-.074))],k,1)
def redlight(y,z,w=.036): part("taillight"); rbox("taillight",(0,y,z),(w,.010,.009),"redlamp",.005,rot((1,0,0),12)); part("body")
def plateno(y,z,w=.070,h=.045): quad("body",(-w,y-h,z+.012),(w,y-h,z+.012),(w,y+h,z-.006),(-w,y+h,z-.006),"number",(0,.2,1)); quad("body",(-w,y-h,z+.010),(w,y-h,z+.010),(w,y+h,z-.008),(-w,y+h,z-.008),"black",(0,-.2,-1))
def lugs_(R,w,n=42,rows=(-.6,0,.6),h=.013,l=.011,k="rubber"):
    """Knobs of a cross tyre."""
    p="wheel"
    for i,a in enumerate(np.linspace(0,2*math.pi,n+1)[:-1]):
        for j,x in enumerate(rows):
            if (i+j)%2: continue
            rbox(p,(x*w,math.sin(a)*(R-.002-.010*abs(x)),math.cos(a)*(R-.002-.010*abs(x))),(w*.26,h,l),k,.003,rot((1,0,0),-math.degrees(a)+90))
MESH=lambda c,g,k,X,Y,Z,N,U,V,px:np.where((((np.abs((X*42)%1-.5)<.2)|(np.abs((Y*42)%1-.5)<.2)))[...,None],np.array((70,72,76.)),np.array((14,14,15.))) if k=="mesh" else c
def out(base,two,number,style="clean",metal=.2,marks=(),**k): return dict(base=np.array(base,float),two=two,metal=metal,over=MESH,number=number,style=style,kinds={**dict(rimc=(40,42,46),burnt=(150,104,70),mesh=(20,20,22),seatc=(30,30,33),stitch=(58,58,62),cover=(92,96,102),chain=(96,92,84),frame=(196,34,30),red=(196,36,32)),**k},marks=list(marks))
A3=lambda *q:np.array(q,float)
def mix(c,t,col): return c*(1-t[...,None])+np.array(col,float)*t[...,None]
def band(d,a,b_,s=.004): return np.clip((d-a)/s,0,1)*np.clip((b_-d)/s,0,1)
# ====================================================================== 1. the usual one
@body
def komar(s):
    fork=(.83,-.385); n,b,L=head(s,fork); forks(s,n,L,fork,up="alloy"); part("body"); frame(); swing(s); shock((0,.405,.255),(0,.640,.130))
    cases(); q=pot((0,.395,-.085),(0,.16,-1),.105,.050); pegs(); pedals(); filter_((.0,.500,.02),(0,.35,1))
    # pipe: out of the head below, up along the right side into a round can
    T((0,.385,-.215),(.020,.330,-.255),(.070,.285,-.225),(.098,.300,-.10),(.108,.400,.05),(.112,.500,.20),r=.0165,k="burnt",m=11,n=5); cyl("body",(.112,.495,.19),(.116,.645,.52),.040,"chrome",20); cyl("body",(.116,.645,.52),(.117,.668,.57),.040,"black",20,.026); [cyl("body",tuple(lerp(V3((.112,.495,.19)),V3((.116,.645,.52)),t)),tuple(lerp(V3((.112,.495,.19)),V3((.116,.645,.52)),t+.03)),.0425,"black",20) for t in(.05,.62)]
    tank(-.300,.020,.640,.800,.078); sit(-.115,.560,.790,.055,.080); shroud(-.330,.080,.470,.770,.138); sides(.150,.560,.560,.745,.082); tail(.420,.860,.765,.850,.074)
    guard(s,n,.050); plate(n,(0,.850,-.500)); bars_(b,L,fork,.905,-.375,.340,.090,.075,"black",.105,True,True,.46);
    redlight(.822,.855); plateno(.755,.835)
    bikewheel(s.R,s.tw,.73,"","rimc","mud",(.105,-1),28,.026); lugs_(s.R,s.tw,40); W=A3(238,238,234)
    def two(X,Y,Z,N,p_,k):
        if k=="paint2": return None
        c=np.ones(X.shape+(3,))*A3(206,34,30); d=Y-.615-.42*(Z+.13); side=(np.abs(X)>.070)&(p_=="body"); return mix(mix(c,band(d,-.050,.006)*side,(240,240,236)),band(d,.022,.040)*side,(28,28,30))
    return out((206,34,30),two,"12 ПБ",marks=[("x",g,"12",.345,.655,.095,(26,26,28)) for g in(-1,1)]+[("z",-1,"12",0,.872,.085,(26,26,28))])
# ====================================================================== 2. the racer
@body
def osa(s):
    fork=(.87,-.390); n,b,L=head(s,fork); forks(s,n,L,fork,.080,.035,(.021,.026),"gold","black",.50,.125); part("body"); frame((.83,-.355),k="frame"); swing(s,k="black",brake=.11,cog=.080); shock((0,.405,.262),(0,.665,.130),.033,"yellow")
    cases(cover="gold"); pot((0,.400,-.085),(0,.28,-1),.110,.058); pegs(l=.066,k="alloy"); pedals(); filter_((.0,.520,.02),(0,.38,1),.038,.090)
    # two pots of the pipe one behind the other on the right, an oil cooler under the head
    T((0,.375,-.220),(.022,.315,-.262),(.075,.270,-.215),(.104,.300,-.07),(.112,.420,.07),(.114,.560,.20),(.112,.640,.32),r=.0190,k="burnt",m=12,n=5)
    loft("body",[[(.112+a*w,.668+.10*t+b_*h,.30+.34*t) for a,b_ in((-1,-.5),(-1,.5),(-.5,1),(.5,1),(1,.5),(1,-.5),(.5,-1),(-.5,-1))] for t,w,h in((-.12,.018,.020),(.0,.034,.044),(.12,.038,.050),(.80,.040,.052),(.94,.038,.048),(1.0,.022,.026))],"carbon",1); cyl("body",(.112,.768,.638),(.112,.780,.690),.022,"burnt",16); rbox("body",(.153,.722,.46),(.003,.020,.060),"gold",.002,rot((1,0,0),-16))
    rbox("body",(0,.600,-.305),(.075,.045,.012),"black",.005,rot((1,0,0),-14)); [rbox("body",(0,.568+.013*i,-.319+.0032*i),(.072,.0025,.006),"alloy",.001) for i in range(6)]; [T((g*.070,.575,-.300),(g*.082,.50,-.22),(g*.078,.43,-.10),r=.006,k="blue",m=6) for g in(-1,1)]
    tank(-.305,.010,.670,.835,.082); sit(-.150,.545,.822,.062,.076,step=.35); shroud(-.385,.095,.470,.815,.158); sides(.130,.575,.575,.780,.084); tail(.400,.900,.800,.905,.070)
    # knee wings of the shroud in the second colour
    for g in(-1,1): loft("body",[[(g*(X+a*.005),lo+(hi-lo)*v,z) for a,v in((-1,0),(-1,.5),(-1,1),(1,1),(1,.5),(1,0))] for X,lo,hi,z in((.164,.700,.735,-.350),(.166,.640,.745,-.250),(.150,.610,.720,-.110),(.118,.615,.685,.030))],"dark2",1)
    guard(s,n,.060,-.42,.30,.058); plate(n,(0,.900,-.515),.090,.105,rim="dark2",lamp=False); part("headlight"); rbox("headlight",(0,.812,-.505),(.026,.010,.006),"led",.004); part("body"); bars_(b,L,fork,.950,-.380,.365,.095,.075,"gold",.105,True,True,.44); handguards(b,L,.365,1.045,-.305,"paint")
    redlight(.875,.893,.024); bikewheel(s.R,s.tw,.74,"","rimc","mud",(.120,-1),32,.028); lugs_(s.R,s.tw,40)
    Y_=A3(246,190,16); K_=(24,24,26)
    def two(X,Y,Z,N,p_,k):
        if k!="paint": return None
        c=np.ones(X.shape+(3,))*Y_; side=np.abs(N[...,0])>.45
        if p_=="body": d=(Z*.92+(Y-.70)*.55); return mix(c,((np.abs((d*7.2)%1-.5)<.20)&(Z<.06)&(Z>-.36)&(Y<.70)&side).astype(float),K_)
        if p_=="fork": return mix(c,((np.abs((Z*6.5)%1-.5)<.16)&(N[...,1]>.2)&(np.abs(X)<.035)).astype(float),K_)
        return c
    return out((246,190,16),two,"07 ОС",rimc=(24,25,28),frame=(34,35,38),dark2=(28,28,31),red=(60,150,60),paint2=(236,236,232),marks=[("x",g,"7",.350,.680,.130,(24,24,26)) for g in(-1,1)]+[("z",-1,"7",0,.905,.130,(24,24,26))])
# ====================================================================== 3. slicks and a mask, for asphalt
@body
def yula(s):
    fork=(.80,-.390); n,b,L=head(s,fork); forks(s,n,L,fork,.080,.030,(.021,.026),"blue","black",.46,.150); part("body"); frame((.765,-.355),sub=(.69,.52)); swing(s,big=1.0,k="alloy",brake=.11,cog=.072); shock((0,.405,.250),(0,.625,.120),.031,"white")
    cases(y=.365); pot((0,.445,-.060),(0,1,-.55),.130,.056); pegs(.270); pedals(.270); filter_((.0,.600,.04),(0,.10,1),.032,.075,"blue")
    T((0,.515,-.170),(.010,.470,-.250),(.030,.340,-.270),(.050,.225,-.170),(.055,.205,-.02),(.040,.215,.10),r=.0190,k="burnt",m=12,n=5); loft("body",[[(.030+a*w,.215+b_*h,z) for a,b_ in((-1,-.4),(-1,.6),(-.5,1),(.5,1),(1,.6),(1,-.4),(.6,-1),(-.6,-1))] for z,w,h in((.055,.030,.022),(.090,.078,.032),(.220,.080,.034),(.262,.062,.026))],"chrome",1); [cyl("body",(.030+x,.222,.255),(.040+x*1.1,.240,.330),.015,"black",12) for x in(-.022,.022)]
    tank(-.300,.030,.630,.795,.092); sit(-.090,.500,.775,.050,.086,step=.3); shroud(-.330,.070,.480,.760,.136,vent=False); sides(.150,.540,.560,.730,.084,"paint"); tail(.430,.800,.755,.860,.066)
    # belly pan
    loft("body",[[(x*w,y0+h*q,z) for x,q in((-1,1),(-1,.45),(-.62,.0),(.62,.0),(1,.45),(1,1),(.8,.9),(-.8,.9))] for z,w,y0,h in((-.300,.050,.250,.10),(-.220,.095,.185,.15),(-.02,.108,.160,.13),(.130,.090,.168,.09))],"paint",1)
    # low mudguard that follows the tyre
    TT=np.radians(np.linspace(20,142,13)); R=s.R; P_=[[(x,R+math.sin(t)*(R+.026-abs(x)*.55),s.axles[0]-math.cos(t)*(R+.026-abs(x)*.55)) for t in TT] for x in(-.066,-.050,-.022,0,.022,.050,.066)]; N=[[(x*9,math.sin(t),-math.cos(t)) for t in TT] for x in(-.066,-.050,-.022,0,.022,.050,.066)]; emit(n,P_,unit(np.array(N,float)),"paint"); [rbox(n,(g*.074,R+.150,s.axles[0]+.035),(.006,.075,.030),"paint",.004,rot((1,0,0),20)) for g in(-1,1)]
    # mask with one round eye and two lines of light
    f=lambda x,y,z:(x,.835+y,-.515+z+y*.36); loft(n,[[f(x*w,y*h+dy,z) for x,y in((-.45,-1),(-.95,-.35),(-1,.45),(-.55,1),(.55,1),(1,.45),(.95,-.35),(.45,-1))] for z,w,h,dy in((.055,.105,.112,.0),(.0,.100,.108,.0),(-.030,.078,.086,-.004),(-.040,.052,.058,-.006))],"paint",1)
    lathe(n,[(-.046,.046),(-.054,.050),(-.056,.044)],"black",22,"z",(0,.822,-.508),(0,0,-1)); part("headlight"); lathe("headlight",[(-.050,.044),(-.057,.030),(-.059,.002)],"lamp",20,"z",(0,.822,-.508),(0,0,-1)); [rbox("headlight",(g*.066,.866,-.530),(.018,.005,.005),"led",.002,rot((0,0,1),g*24)) for g in(-1,1)]; part("body")
    quad(n,(-.060,.945,-.478),(.060,.945,-.478),(.046,1.025,-.435),(-.046,1.025,-.435),"smoke",(0,.4,-1)); quad(n,(-.060,.944,-.474),(.060,.944,-.474),(.046,1.024,-.431),(-.046,1.024,-.431),"smoke",(0,-.4,1))
    bars_(b,L,fork,.870,-.380,.330,.070,.065,"black",.105,True,True,.44); redlight(.842,.798); plateno(.770,.800)
    bikewheel(s.R,s.tw,.76,"s5","rimc","road",(.150,-1),0,.032)
    def two(X,Y,Z,N,p_,k):
        c=np.ones(X.shape+(3,))*A3(236,238,240)
        if p_!="body": return mix(c,band(np.abs(X),.020,.036,.003)*(N[...,1]>.0),(210,40,36))
        d=Y-.625-.30*(Z+.05); side=np.abs(X)>.055; return mix(mix(c,np.clip((-d-.010)/.004,0,1)*side,(24,72,176)),band(d,.0,.022)*side,(210,40,36))
    return out((236,238,240),two,"19 ЮЛ",metal=.5,rimc=(28,76,180),frame=(44,46,52),smoke=(62,78,92),marks=[("x",g,"ЮЛА",.330,.635,.062,(236,238,240)) for g in(-1,1)])
# ====================================================================== 4. the child's one
@body
def bloha(s):
    R=s.R; fork=(.515,-.245); n,b,L=head(s,fork); forks(s,n,L,fork,.052,.020,(.013,.0165),"orange","black",.46,.070); part("body")
    # one thick tube from the head to the seat, a loop under the engine
    T((0,.530,-.245),(0,.455,-.225),r=.021,k="frame",m=12); T((0,.505,-.225),(0,.450,-.08),(0,.420,.06),(0,.470,.20),(0,.520,.36),r=.0165,k="frame",m=10)
    for g in(-1,1): T((g*.008,.470,-.218),(g*.036,.330,-.190),(g*.042,.185,-.120),(g*.044,.165,.0),(g*.044,.185,.085),(g*.040,.300,.130),(g*.010,.440,.115),r=.0100,k="frame",m=8); T((g*.040,.300,.130),(g*.038,.400,.26),(g*.024,.500,.340),r=.0075,k="frame",m=7)
    swing(s,(.205,.090),1.0,"alloy",.052,.016,.060,.044,(.014,.015)); shock((0,.240,.175),(0,.405,.105),.021,"orange")
    # a pull-start two-stroke: the pot stands, round starter with its handle on the left, a tiny chamber on the right
    rbox("body",(0,.225,-.030),(.050,.045,.062),"grey",.018,None,1); lathe("body",[(-.050,.052),(-.072,.050),(-.080,.034),(-.082,.002)],"black",24,"x",(0,.235,-.030),(-1,0,0)); [rbox("body",(-.0815,.235+math.sin(a)*.030,-.030+math.cos(a)*.030),(.002,.010,.0035),"grey",.001,rot((1,0,0),-math.degrees(a)+90)) for a in np.linspace(0,2*math.pi,9)[:-1]]; T((-.078,.270,-.062),(-.090,.290,-.085),r=.004,k="black",m=5); rbox("body",(-.092,.296,-.090),(.008,.022,.007),"orange",.005,rot((1,0,0),20))
    pot((0,.262,-.045),(0,1,-.10),.075,.040,5); cyl("body",(.050,.300,-.055),(.050,.300,-.030),.012,"grey",10); filter_((0,.300,.030),(0,.15,1),.024,.045,"orange"); lathe("body",[(.050,.034),(.066,.030),(.068,.002)],"cover",20,"x",(0,.222,-.020),(1,0,0))
    T((0,.305,-.090),(.022,.255,-.135),(.055,.205,-.120),r=.012,k="burnt",m=9,n=4); loft("body",[[(.066+a*w,y+b_*w,z) for a,b_ in((-1,-.5),(-1,.5),(-.5,1),(.5,1),(1,.5),(1,-.5),(.5,-1),(-.5,-1))] for z,y,w in((-.125,.205,.011),(-.075,.202,.027),(.0,.214,.030),(.070,.240,.019),(.110,.262,.012))],"chrome",1); cyl("body",(.066,.258,.105),(.074,.330,.225),.017,"black",14)
    pegs(.175,.055,.080,.040); tank(-.200,.040,.440,.545,.064); sit(-.080,.350,.535,.035,.066,"seatc",.045); shroud(-.225,.055,.330,.530,.098,vent=False); sides(.090,.350,.390,.515,.062,"paint2",slant=.06); tail(.260,.560,.520,.590,.054)
    guard(s,n,.030,-.250,.180,.044); plate(n,(0,.560,-.330),.066,.070); bars_(b,L,fork,.580,-.238,.240,.075,.050,"black",.075,True,True,.46); redlight(.560,.555,.020)
    # little ribbons on the grips
    [T((g*.252,.655,-.188),(g*(.262+.010*i),.625-.020*(i%2),-.176+.012*i),(g*(.268+.012*i),.575,-.165+.016*i),r=.0028,k=("paint","orange","paint2")[i%3],m=4,p=b) for g in(-1,1) for i in range(3)]
    bikewheel(R,s.tw,.66,"s3","rimc","mud",(.066,-1),0,.022); lugs_(R,s.tw,26,(-.55,.55),.007,.008)
    def two(X,Y,Z,N,p_,k):
        if k!="paint": return None
        c=np.ones(X.shape+(3,))*A3(106,196,40); a=np.zeros(X.shape)
        for y0,z0,r in((.44,-.15,.030),(.495,-.06,.022),(.40,-.05,.024),(.50,-.17,.018),(.36,-.11,.020),(.555,.44,.022),(.545,.35,.016)): a=np.maximum(a,np.clip((r-np.hypot(Y-y0,Z-z0))/.004+.5,0,1)*(p_=="body"))
        return mix(c,a,(250,214,40))
    return out((106,196,40),two,"01 БЛ",style="clean",rimc=(250,206,36),frame=(250,206,36),orange=(240,110,24),red=(240,110,24),paint2=(240,240,236),seatc=(36,38,60),marks=[("x",g,"1",.225,.450,.075,(214,40,34)) for g in(-1,1)]+[("z",-1,"1",0,.573,.082,(214,40,34))])
# ====================================================================== 5. fat tyres, racks and a round lamp
@body
def kabanchik(s):
    R=s.R; fork=(.79,-.385); n,b,L=head(s,fork); forks(s,n,L,fork,.092,.030,(.022,.028),"black","chrome",.62,.110); part("body"); frame((.755,-.350),sub=(.67,.56),k="frame",r=.0165,w=.086); swing(s,k="frame",x=.092,big=1.0,brake=.10,cog=.076,h=.022)
    for g in(-1,1): shock((g*.104,.300,.440),(g*.082,.610,.350),.024,"chrome")
    cases(cover="alloy"); pot((0,.440,-.045),(0,1,-.28),.130,.060); pegs(.275,l=.062); pedals(.275); filter_((.0,.600,.03),(0,.10,1),.036,.080,"black")
    T((0,.510,-.130),(.030,.470,-.225),(.075,.330,-.215),(.105,.270,-.05),(.112,.275,.12),(.112,.290,.26),r=.0185,k="chrome",m=12,n=5); cyl("body",(.112,.288,.24),(.114,.335,.62),.034,"chrome",20,.040); cyl("body",(.114,.335,.62),(.114,.337,.632),.022,"soot",14); rbox("body",(.150,.306,.40),(.004,.022,.090),"black",.003,rot((1,0,0),-7))
    # a teardrop of a tank with rubber knee pads
    loft("body",[ringx(*k) for k in((-.320,.060,.640,.085,.690,.050,.745,.010),(-.270,.105,.625,.140,.695,.090,.790,.020),(-.170,.125,.620,.165,.700,.110,.815,.024),(-.050,.118,.620,.150,.700,.098,.800,.020),(.050,.090,.625,.110,.695,.072,.765,.012),(.110,.060,.640,.072,.690,.050,.735,.006))],"paint",2,fit=1)
    lathe("body",[(.828,.030),(.842,.030),(.847,.022),(.848,.002)],"chrome",18,"y",(0,0,-.200),(0,1,0)); [loft("body",[[(g*(X+a*.007),y+b_*h,z) for a,b_ in((-1,-1),(-1,1),(1,1),(1,-1))] for X,y,h,z in((.146,.690,.026,-.110),(.146,.690,.048,-.060),(.128,.690,.046,.010),(.106,.688,.020,.055))],"rubber",1) for g in(-1,1)]
    # flat quilted seat, brown
    loft("body",[ringx(*k) for k in((.060,.072,.675,.080,.715,.062,.748,.004),(.120,.100,.665,.108,.715,.086,.765,.006),(.300,.112,.668,.120,.720,.096,.772,.006),(.500,.108,.672,.116,.726,.092,.780,.006),(.600,.092,.685,.098,.735,.076,.778,.004),(.625,.070,.700,.074,.735,.058,.765,.002))],"leather",1)
    [T((-.090,.768+.020*i/6,.130+.070*i),(0,.777+.020*i/6,.130+.070*i),(.090,.768+.020*i/6,.130+.070*i),r=.0045,k="seam",m=5) for i in range(7)]
    # steel guards that follow the tyres
    def mud(p,c,a0,a1,w,off,k="paint"):
        TT=np.radians(np.linspace(a0,a1,14)); X=(-w,-w*.86,-w*.5,0,w*.5,w*.86,w); emit(p,[[(x,R+math.sin(t)*(R+off-max(0,abs(x)-w*.5)*.55),c-math.cos(t)*(R+off-max(0,abs(x)-w*.5)*.55)) for t in TT] for x in X],unit(np.array([[(x*6 if abs(x)>w*.6 else 0,math.sin(t),-math.cos(t)) for t in TT] for x in X],float)),k)
    mud(n,s.axles[0],28,152,.082,.046); mud("body",s.axles[1],25,140,.086,.052); [T((g*.080,R+.02,s.axles[0]+.01),(g*.088,R+.17,s.axles[0]+.055),(g*.080,R+.285,s.axles[0]+.075),r=.0065,k="chrome",p=n,m=6) for g in(-1,1)]
    # round lamp behind bars, a horn below it
    lathe(n,[(.045,.030),(.030,.062),(-.010,.078),(-.040,.082),(-.052,.080),(-.052,.070)],"black",26,"z",(0,.790,-.500),"radial"); part("headlight"); lathe("headlight",[(-.046,.072),(-.058,.050),(-.063,.002)],"lamp",24,"z",(0,.790,-.500),(0,0,-1)); part("body"); [cyl(n,(-.070,.790+y,-.566),(.070,.790+y,-.566),.0045,"black",6) for y in(-.034,0,.034)]; [T((g*.066,.735,-.566),(g*.070,.790,-.570),(g*.066,.845,-.566),r=.0045,k="black",p=n,m=5) for g in(-1,1)]; lathe(n,[(.0,.030),(-.018,.034),(-.020,.002)],"chrome",16,"z",(.050,.665,-.470),(0,0,-1))
    # front rack with a rolled canvas, back rack with a wooden box and a can beside it
    for g in(-1,1): T((g*.075,.880,-.420),(g*.085,.915,-.500),(g*.085,.915,-.690),(0,.915,-.715),r=.0070,k="black",p=n,m=6); T((g*.060,.745,-.520),(g*.085,.912,-.640),r=.0060,k="black",p=n,m=6)
    [cyl(n,(-.085,.915,z),(.085,.915,z),.0055,"black",6) for z in(-.530,-.590,-.650)]; cyl(n,(-.150,.965,-.600),(.150,.965,-.600),.046,"canvas",16); [cyl(n,(x-.007,.965,-.600),(x+.007,.965,-.600),.049,"leather",16) for x in(-.085,.085)]
    for g in(-1,1): T((g*.090,.700,.420),(g*.110,.735,.560),(g*.110,.735,.900),(0,.735,.925),r=.0080,k="black",m=7); T((g*.090,.480,.560),(g*.110,.730,.840),r=.0070,k="black",m=6)
    [cyl("body",(-.110,.735,z),(.110,.735,z),.0060,"black",6) for z in(.660,.740,.820,.900)]; box("body",(0,.835,.795),(.130,.092,.115),"wood"); [box("body",(0,.772+.063*i,.795),(.134,.022,.119),"wood2") for i in range(3)]; [box("body",(g*.110,.835,.795+e*.110),(.018,.096,.012),"wood2") for g in(-1,1) for e in(-1,1)]; quad("body",(-.118,.928,.690),(.118,.928,.690),(.118,.928,.900),(-.118,.928,.900),"soot",(0,1,0))
    rbox("body",(-.150,.560,.560),(.036,.110,.085),"can",.014); rbox("body",(-.150,.560,.560),(.039,.085,.060),"can",.012); cyl("body",(-.150,.668,.505),(-.150,.700,.495),.014,"can",10); T((-.150,.672,.545),(-.150,.700,.570),(-.150,.672,.600),r=.006,k="can",m=5); rbox("body",(-.150,.560,.560),(.041,.008,.088),"leather",.003)
    bars_(b,L,fork,.880,-.390,.360,.120,.115,"chrome",.110,True,False,.46)
    for g in(-1,1): T((g*.245,.995,-.340),(g*.285,1.085,-.355),(g*.320,1.115,-.350),r=.0055,k="chrome",p=b,m=6); lathe(b,[(-.012,.044),(.004,.046),(.006,.040)],"chrome",18,"z",(g*.345,1.135,-.350),"radial"); lathe(b,[(.005,.041),(.006,.002)],"mirror",18,"z",(g*.345,1.135,-.350),(0,0,1))
    redlight(.690,.955); plateno(.615,.930); bikewheel(s.R,s.tw,.62,"","rimc","mud",(.110,-1),24,.034); lugs_(s.R,s.tw,30,(-.72,-.26,.26,.72),.014,.016)
    def two(X,Y,Z,N,p_,k):
        c=np.ones(X.shape+(3,))*A3(92,104,62)
        if p_=="body" : d=Y-.690-.10*Z; return mix(c,band(d,-.028,.034)*(np.abs(X)>.075)*(Z<.12)*(Z>-.31),(222,206,160))
        return mix(c,band(np.abs(X),-.01,.018,.003)*(N[...,1]>.1),(222,206,160))
    return out((92,104,62),two,"55 КБ",style="work",rimc=(222,206,160),frame=(40,42,40),leather=(112,66,36),seam=(84,48,26),wood=(150,108,64),wood2=(120,82,46),can=(120,34,28),canvas=(120,110,78))
# ====================================================================== 6. electric, makes no noise
@body
def motylek(s):
    fork=(.85,-.395); n,b,L=head(s,fork); forks(s,n,L,fork,.078,.030,(.020,.025),"teal","black",.50,.125); part("body"); A_=(.335,.150)
    # two pressed beams from the head to the pivot, the battery hangs between them
    T((0,.830,-.372),(0,.690,-.325),r=.028,k="black",m=14)
    for g in(-1,1):
        loft("body",[[(g*(X+a*.013),y+b_*h,z-b_*h*sl) for a,b_ in((-1,-1),(-1,-.3),(-1,.3),(-1,1),(1,1),(1,.3),(1,-.3),(1,-1))] for X,y,h,z,sl in((.030,.775,.050,-.350,.25),(.098,.735,.048,-.220,.25),(.112,.665,.042,-.050,.45),(.108,.560,.040,.090,.9),(.090,.420,.046,.150,.35),(.084,.310,.050,.150,.0))],"alloy",1)
        T((g*.106,.690,.030),(g*.066,.720,.24),(g*.048,.760,.52),r=.0110,k="alloy",m=8); T((g*.092,.470,.160),(g*.064,.590,.30),(g*.048,.735,.46),r=.0095,k="alloy",m=8)
    rbox("body",(0,.505,-.070),(.082,.165,.135),"black",.022,rot((1,0,0),-8),1); [rbox("body",(0,.400+.030*i,-.086+.0042*i),(.090,.0055,.142),"grey",.004,rot((1,0,0),-8)) for i in range(8)]; rbox("body",(0,.680,-.110),(.070,.030,.110),"black",.014,rot((1,0,0),-10)); part("glow_"); [rbox("glow_",(g*.0925,.505,-.070),(.0025,.120,.006),"tealbeam",.002,rot((1,0,0),-8)) for g in(-1,1)]; part("body")
    # the motor sits round about the pivot; thick orange leads
    lathe("body",[(-.076,.030),(-.074,.070),(-.050,.082),(.050,.082),(.074,.070),(.082,.040),(.084,.002)],"cover",30,"x",(0,.340,.045),"radial"); [lathe("body",[(x-.0035,.089),(x+.0035,.089)],"grey",30,"x",(0,.340,.045),"radial") for x in(-.036,-.018,0,.018,.036)]; lathe("body",[(.082,.052),(.090,.048),(.091,.002)],"teal",24,"x",(0,.340,.045),(1,0,0))
    [T((g*.030,.585,.060),(g*.050,.530,.120),(g*.056,.430,.090),r=.0085,k="orange",m=8) for g in(-1,0,1)]; swing(s,k="black",brake=.11,cog=.082,sp=(.020,.022)); shock((0,.400,.262),(0,.655,.140),.031,"teal")
    # skid plate, a lid instead of a tank, a narrow seat, thin wings
    loft("body",[[(x*w,y+q*.022,z) for x,q in((-1,0),(-.8,-1),(.8,-1),(1,0),(.9,.4),(-.9,.4))] for z,w,y in((-.230,.050,.345),(-.150,.078,.262),(.020,.084,.240),(.130,.070,.262))],"alloy",0)
    loft("body",[ringx(*k) for k in((-.300,.045,.735,.062,.780,.040,.815,.006),(-.220,.070,.720,.088,.775,.062,.838,.010),(-.080,.074,.710,.090,.765,.062,.832,.008),(.030,.056,.715,.068,.755,.046,.806,.004))],"paint",2,fit=1); T((0,.846,-.235),(0,.850,-.160),(0,.846,-.090),r=.0060,k="teal",m=6); sit(-.130,.540,.812,.058,.068,"seatc",.045,step=.2)
    for g in(-1,1): loft("body",[[(g*(X+a*.0045),lo+(hi-lo)*v,z+(1-v)*.05) for a,v in((-1,0),(-1,.5),(-1,1),(1,1),(1,.5),(1,0))] for X,lo,hi,z in((.146,.690,.752,-.385),(.150,.600,.790,-.300),(.134,.610,.800,-.180),(.108,.690,.795,-.060),(.090,.745,.790,.020))],"paint",1)
    sides(.200,.560,.625,.760,.070,"paint",slant=.07); tail(.420,.890,.790,.890,.058); guard(s,n,.060,-.40,.28,.050)
    # a slit of light between two horns
    R_=rot((1,0,0),-22); f=lambda x,y,z:tuple(V3((0,.880,-.512))+R_@V3((x,y,z))); loft(n,[[f(x*w,y*h,z+abs(x)**2*.03) for x,y in((-.50,-1),(-1,-.1),(-.86,.95),(-.30,.55),(.30,.55),(.86,.95),(1,-.1),(.50,-1))] for z,w,h in((.012,.092,.098),(.0,.094,.100),(-.010,.084,.090),(-.013,.070,.076))],"paint",1)
    part("headlight"); rbox("headlight",f(0,.012,-.018),(.066,.006,.004),"led",.002,R_); [rbox("headlight",f(g*.060,.040,-.012),(.005,.030,.004),"tealbeam",.002,R_@rot((0,0,1),-g*20)) for g in(-1,1)]; part("body")
    bars_(b,L,fork,.930,-.385,.345,.080,.070,"black",.105,True,False,.44); rbox(b,(0,.968,-.375),(.042,.004,.030),"black",.003,rot((1,0,0),38)); quad(b,*[tuple(V3((0,.968,-.375))+rot((1,0,0),38)@V3((x,.0052,z))) for x,z in((-.036,-.024),(.036,-.024),(.036,.024),(-.036,.024))],"nav",(0,1,.6))
    redlight(.862,.885,.020); bikewheel(s.R,s.tw,.75,"s6","rimc","mud",(.125,-1),0,.030); lugs_(s.R,s.tw,40)
    def two(X,Y,Z,N,p_,k):
        c=np.ones(X.shape+(3,))*A3(34,36,42); d=Y-.735-.55*(Z+.18)
        if p_=="body": return mix(c,band(d,-.016,.004)*(np.abs(X)>.060),(40,206,190))
        return mix(c,band(np.abs(X),.024,.034,.003)*(N[...,1]>.2),(40,206,190))
    return out((34,36,42),two,"00 МТ",metal=.5,teal=(34,176,164),tealbeam=(120,255,240),rimc=(34,176,164),orange=(232,110,24),cover=(70,74,82),alloy=(150,156,162),marks=[("x",g,"МОТЫЛЁК",.375,.690,.036,(120,240,228)) for g in(-1,1)])
# ====================================================================== 7. for tricks: a cage, pegs, a round bar behind
@body
def sarancha(s):
    fork=(.82,-.385); n,b,L=head(s,fork); forks(s,n,L,fork,.080,.030,(.021,.026),"lime","black",.50,.130); part("body"); frame((.780,-.350),sub=(.67,.46),k="frame"); swing(s,big=1.0,k="alloy",brake=.12,cog=.090); shock((0,.405,.250),(0,.630,.120),.032,"lime")
    cases(y=.370); pot((0,.445,-.060),(0,1,-.50),.130,.060); pegs(.275,l=.070,k="alloy"); pedals(.275); filter_((.0,.600,.03),(0,.10,1),.036,.075,"lime")
    T((0,.520,-.170),(.028,.460,-.255),(.082,.330,-.240),(.106,.330,-.07),(.112,.430,.08),r=.0180,k="burnt",m=12,n=5); cyl("body",(.112,.425,.07),(.114,.560,.27),.036,"burnt",18); cyl("body",(.114,.560,.27),(.115,.588,.31),.024,"soot",14)
    # crash cage round the engine, a hoop under the tail with two small wheels
    for g in(-1,1):
        T((g*.070,.690,-.180),(g*.165,.640,-.200),(g*.205,.480,-.170),(g*.200,.330,-.100),(g*.120,.255,-.030),(g*.062,.250,.02),r=.0125,k="lime",m=10); T((g*.203,.470,-.166),(g*.170,.440,-.290),(0,.430,-.330),r=.0110,k="lime",m=9); rbox("body",(g*.212,.420,-.150),(.012,.055,.020),"black",.008)
        T((g*.052,.690,.440),(g*.066,.560,.640),(g*.074,.420,.800),(g*.078,.330,.900),r=.0120,k="lime",m=10); T((g*.080,s.R+.02,s.axles[1]+.02),(g*.080,.340,.780),(g*.078,.330,.900),r=.0100,k="lime",m=9); lathe("body",[(g*.050,.036),(g*.054,.042),(g*.076,.042),(g*.080,.036),(g*.081,.004)],"purple",18,"x",(0,.330,.905),"radial")
        cyl("body",(g*.076,s.R,s.axles[1]),(g*.190,s.R,s.axles[1]),.017,"alloy",14); [cyl("body",(g*x,s.R,s.axles[1]),(g*(x+.006),s.R,s.axles[1]),.0185,"black",14) for x in(.110,.135,.160)]; cyl(n,(g*.084,s.R,s.axles[0]),(g*.180,s.R,s.axles[0]),.016,"alloy",14)
    cyl("body",(-.080,.330,.905),(.080,.330,.905),.010,"steel",8); T((-.070,.450,.770),(.070,.450,.770),r=.0100,k="lime",m=9)
    # a tank with a hollow for the knee, a short stepped seat
    tank(-.300,.040,.640,.800,.094); shroud(-.330,.080,.500,.770,.138,vent=False); loft("body",[ringx(*k) for k in((-.030,.050,.745,.056,.780,.040,.806,.003),(.050,.078,.715,.084,.760,.064,.792,.005),(.200,.086,.700,.092,.750,.070,.778,.005),(.320,.080,.710,.086,.760,.066,.796,.005),(.370,.070,.740,.074,.790,.056,.842,.005),(.440,.058,.770,.060,.812,.046,.850,.004),(.490,.040,.800,.042,.826,.032,.850,.002))],"seatc",1)
    sides(.120,.480,.560,.735,.082,"paint"); tail(.360,.700,.745,.830,.064); guard(s,n,.040,-.30,.24,.052)
    f=rot((1,0,0),-18); loft(n,[[tuple(V3((0,.845,-.495))+f@V3((x*w,y*h,z+abs(x)**2*.02))) for x,y in((-.60,-1),(-1,-.2),(-.80,.9),(-.1,.45),(.1,.45),(.80,.9),(1,-.2),(.60,-1))] for z,w,h in((.010,.080,.080),(.0,.082,.082),(-.010,.070,.070))],"paint",1); part("headlight"); [rbox("headlight",tuple(V3((0,.845,-.495))+f@V3((g*.038,-.010,-.014))),(.024,.007,.004),"led",.002,f@rot((0,0,1),g*18)) for g in(-1,1)]; part("body")
    bars_(b,L,fork,.900,-.375,.350,.100,.070,"purple",.110,True,True,.42); redlight(.812,.695,.026); bikewheel(s.R,s.tw,.74,"s5","rimc","road",(.130,-1),0,.032)
    def two(X,Y,Z,N,p_,k):
        c=np.ones(X.shape+(3,))*A3(96,44,168)
        if p_!="body": return c
        d=Y-.655-.62*(Z+.10)+.030*np.sign(np.sin(Z*46)); return mix(c,band(d,-.040,.012)*(np.abs(X)>.060),(166,226,40))
    return out((96,44,168),two,"13 СА",metal=.4,lime=(166,226,40),purple=(110,54,190),rimc=(166,226,40),frame=(60,30,104),marks=[("x",g,"ОП",.300,.660,.062,(240,240,236)) for g in(-1,1)])
# ====================================================================== 8. the scout's: camouflage, a long silencer, a rifle case
CAMO=((84,92,62),(58,68,44),(128,112,78),(38,40,34))
@body
def sverchok(s):
    fork=(.84,-.385); n,b,L=head(s,fork); forks(s,n,L,fork,.078,.030,(.020,.025),"black","dark2",.52,.115); part("body"); frame((.800,-.350),k="frame",sub=(.70,.56)); swing(s,big=.95,k="frame",brake=.10); shock((0,.405,.258),(0,.645,.130),.031,"dark2")
    cases(k="dark2",cover="dark2"); pot((0,.395,-.085),(0,.16,-1),.110,.054,k="dark2",fin="dark2",head_="dark2"); pegs(k="dark2"); pedals(); filter_((.0,.500,.02),(0,.35,1),.034,.080,"black")
    # the pipe goes into a long wrapped silencer, that is why he is so quiet
    T((0,.385,-.215),(-.020,.330,-.258),(-.075,.275,-.225),(-.104,.280,-.08),(-.112,.330,.08),(-.114,.395,.20),r=.0170,k="dark2",m=11,n=5); cyl("body",(-.114,.385,.18),(-.120,.610,.740),.048,"dark2",20); [cyl("body",tuple(lerp(V3((-.114,.385,.18)),V3((-.120,.610,.740)),t)),tuple(lerp(V3((-.114,.385,.18)),V3((-.120,.610,.740)),t+.025)),.051,"canvas",20) for t in np.linspace(.08,.80,8)]; cyl("body",(-.120,.610,.740),(-.120,.614,.752),.020,"soot",12)
    tank(-.300,.020,.650,.815,.090); sit(-.110,.560,.800,.040,.084,"seatc",.060); shroud(-.330,.080,.480,.780,.140); sides(.150,.540,.585,.755,.080,"paint",(1,)); tail(.420,.800,.780,.845,.074); guard(s,n,.050)
    # lamp with a hood that leaves a slit, night light beside it, a grid
    rbox(n,(0,.850,-.500),(.082,.072,.030),"paint",.020,rot((1,0,0),-14),1); lathe(n,[(-.030,.048),(-.052,.052),(-.056,.046)],"dark2",22,"z",(-.018,.852,-.500),(0,0,-1)); rbox(n,(-.018,.868,-.562),(.050,.034,.018),"dark2",.010,rot((1,0,0),-14)); part("headlight"); rbox("headlight",(-.018,.834,-.560),(.036,.006,.004),"lamp",.002,rot((1,0,0),-14)); part("body"); lathe(n,[(-.030,.015),(-.048,.016),(-.049,.002)],"bluebeam",14,"z",(.056,.852,-.500),(0,0,-1))
    # case for the rifle along the right side, two bags, a box of cartridges on the rack, an aerial
    R_=rot((1,0,0),-24); C=V3((.158,.560,.300)); f=lambda x,y,z:tuple(C+R_@V3((x,y,z))); loft("body",[[f(a*w,b_*h+dy,z) for a,b_ in((-1,-.6),(-1,.6),(-.5,1),(.5,1),(1,.6),(1,-.6),(.5,-1),(-.5,-1))] for z,w,h,dy in((-.330,.014,.024,.0),(-.300,.022,.034,.0),(-.050,.028,.048,.0),(.170,.030,.062,-.004),(.250,.030,.066,-.006),(.262,.026,.060,-.006))],"leather",1); [rbox("body",f(0,0,z),(.034,h,.010),"dark2",.004,R_) for z,h in((-.200,.045),(.100,.064))]
    loft("body",[[f(a*.016,b_*h+dy,z) for a,b_ in((-1,-1),(-1,1),(1,1),(1,-1))] for z,h,dy in((.250,.020,.018),(.300,.022,.012),(.340,.040,.0),(.430,.052,-.016),(.440,.050,-.016))],"wood",0); rbox("body",f(0,-.018,.446),(.018,.054,.008),"rubber",.004,R_)
    rbox("body",(-.150,.690,.470),(.050,.085,.110),"canvas",.022,None,1); rbox("body",(-.196,.720,.470),(.010,.058,.098),"canvas",.008); [rbox("body",(-.203,.690,.470+z),(.005,.070,.009),"leather",.002) for z in(-.055,.055)]; [rbox("body",(-.208,.650,.470+z),(.004,.010,.013),"brass",.002) for z in(-.055,.055)]
    for g in(-1,1): T((g*.060,.770,.560),(g*.105,.850,.640),(g*.105,.850,.880),(0,.850,.900),r=.0075,k="dark2",m=7); T((g*.060,.720,.560),(g*.105,.845,.800),r=.0065,k="dark2",m=6)
    [cyl("body",(-.105,.850,z),(.105,.850,z),.0055,"dark2",6) for z in(.690,.760,.830)]; rbox("body",(0,.925,.760),(.095,.070,.130),"crate",.008); rbox("body",(0,.994,.760),(.099,.010,.134),"crate",.004); rbox("body",(0,1.008,.760),(.030,.006,.012),"dark2",.003); [rbox("body",(g*.060,.935,.760),(.008,.078,.136),"dark2",.003) for g in(-1,1)]
    T((-.085,.800,.620),(-.090,1.05,.640),(-.095,1.35,.690),(-.110,1.62,.800),r=.0040,k="black",m=5); cyl("body",(-.085,.770,.618),(-.086,.850,.622),.011,"black",10)
    bars_(b,L,fork,.915,-.380,.345,.090,.075,"dark2",.105,True,True,.46); handguards(b,L,.345,1.005,-.305,"paint"); redlight(.800,.812,.018)
    bikewheel(s.R,s.tw,.70,"","rimc","mud",(.105,-1),28,.028); lugs_(s.R,s.tw,36,(-.65,0,.65),.014,.013)
    def two(X,Y,Z,N,p_,k):
        c=np.ones(X.shape+(3,))*A3(*CAMO[0]); q=noise3_(X*5+3,Y*9,Z*6+1); w=noise3_(X*5+9,Y*8+4,Z*7); e=noise3_(X*9,Y*13+7,Z*10+5)
        c=mix(c,(q>.18).astype(float),CAMO[1]); c=mix(c,(w>.24).astype(float),CAMO[2]); return mix(c,(e>.42).astype(float),CAMO[3])
    return out(CAMO[0],two,"24 СВ",style="army",dark2=(44,46,42),frame=(52,56,44),rimc=(52,54,48),canvas=(104,98,68),crate=(80,86,56),leather=(74,52,34),wood=(122,82,46),chain=(60,58,52),marks=[("x",1,"СВ-24",.340,.690,.050,(206,200,160))])
