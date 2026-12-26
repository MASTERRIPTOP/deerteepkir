# -*- coding: utf-8 -*-
"""A-10C Thunderbolt II in metres: length 16.3, span 17.5, height 4.5. s = distance from the nose, x = half span, y over the wing root."""
from hardlib import *
M.CG_S,M.WL=7.6,1.95
G=-M.WL
W =smooth([(0,.05),(.18,.30),(.5,.45),(1.0,.55),(1.8,.62),(3,.66),(5,.68),(9,.68),(11,.62),(13,.48),(14.6,.34),(15.7,.16),(16.1,.03)])
YC=smooth([(0,-.22),(1.5,-.12),(3,0),(9,.06),(13,.18),(16.1,.32)])
TC=smooth([(0,-.17),(.18,.04),(.5,.17),(1.0,.31),(1.8,.46),(2.6,.60),(3.6,.78),(4.6,.90),(6,.92),(9,.86),(11,.80),(13,.70),(14.8,.56),(15.8,.42),(16.1,.34)])
BC=smooth([(0,-.27),(.18,-.52),(.5,-.68),(1.0,-.78),(1.8,-.84),(3,-.86),(8,-.84),(10,-.72),(12,-.46),(14,-.16),(15.4,.08),(16.1,.30)])
def rib(s,n=36):
    w=W(s); yc=YC(s); r=[]; e=2/2.7
    for k in range(n):
        a=2*math.pi*k/n; c,q=math.cos(a),math.sin(a); u=math.copysign(abs(c)**e,c); v=math.copysign(abs(q)**(e if q<0 else .92),q)
        r.append(P(u*w,yc+(v*(TC(s)-yc) if v>0 else v*(yc-BC(s))),s))
    return r
part("body")
grid("body",[rib(s) for s in (0,.05,.18,.35,.6,1,1.5,2,2.5,3,3.6,4.2,4.8,5.5,6.2,7,7.8,8.6,9.4,10.2,11,11.8,12.6,13.4,14.2,14.9,15.5,15.9,16.1)],True,"skin",den=1.5)
def topy(x,s):
    w=W(s); yc=YC(s); u=min(.999,abs(x)/w); c=u**(2.7/2); q=math.sqrt(1-c*c); return yc+q**.92*(TC(s)-yc)
# ------------------------------------------------------------------ the gun: seven barrels, a little left of the middle line
part("gun",P(-.06,-.60,.2),(0,0,1)); gx,gy=-.06,-.60
box("body",P(gx,-.55,.62),(.24,.20,.55),"gunbay",bev=.06)
for k in range(7):
    a=2*math.pi*k/7; cyl("gun",P(gx+math.cos(a)*.095,gy+math.sin(a)*.095,-.62),P(gx+math.cos(a)*.095,gy+math.sin(a)*.095,.4),.034,"steel",10); lathe("gun",[(0,.024),(.03,.004)],"bore",8,"z",P(gx+math.cos(a)*.095,gy+math.sin(a)*.095,-.625),(0,0,-1))
cyl("gun",P(gx,gy,-.50),P(gx,gy,-.42),.145,"gunm",20); cyl("gun",P(gx,gy,-.12),P(gx,gy,.30),.150,"gunm",20)
# ------------------------------------------------------------------ straight wing
B=2.95; dih=math.tan(math.radians(7))
wl=lambda x:6.05 if x<=B else 6.05+.118*(x-B); wt=lambda x:9.08 if x<=B else 9.08-.052*(x-B)
wy=lambda x:-.46+.0*x if x<=B else -.46+dih*(x-B)
def skew(name,xs,fa,fb,m=7,tc=.15,kt="top",kb="belly",prof=None,y=None):
    prof=prof or (lambda x:(wl(x),wt(x))); y=y or wy; U,L=[],[]; sg=1 if xs[-1]>0 else -1
    for x in xs:
        l,t=prof(abs(x)); c=t-l; a,b=fa(abs(x)),fb(abs(x)); fs=[a+(b-a)*(1-math.cos(math.pi*i/m))/2 for i in range(m+1)]
        U.append([P(x,y(abs(x))+M.T(f)*tc*c*.62+.004,l+c*f) for f in fs]); L.append([P(x,y(abs(x))-M.T(f)*tc*c*.38-.004,l+c*f) for f in fs])
    grid(name,U,out=(0,1,0),kind=kt); grid(name,L,out=(0,-1,0),kind=kb)
    for A0,B0,o in ((U[0],L[0],(-sg,0,0)),(U[-1],L[-1],(sg,0,0)),([r[0] for r in U],[r[0] for r in L],(0,0,-1)),([r[-1] for r in U],[r[-1] for r in L],(0,0,1))): grid(name,[A0,B0],out=o,kind="edge")
def hin(sg,x0,x1,F,prof=None,y=None):
    prof=prof or (lambda x:(wl(x),wt(x))); y=y or wy; q=[np.array(P(sg*x,y(x),prof(x)[0]+F(x)*(prof(x)[1]-prof(x)[0]))) for x in(x0,x1)]; a=q[1]-q[0]; return tuple(q[0]),tuple(a if a[0]>0 else -a)
z0=lambda x:0.; z1=lambda x:1.; TF=lambda x:.72
def bomb(nm,x,y,s,L,r,k="bomb",fin=1.55,band=None):
    part(nm); lathe(nm,[(0,.003),(.05*L,r*.35),(.18*L,r*.85),(.32*L,r),(.55*L,r),(.78*L,r*.62),(.9*L,r*.42),(.905*L,.003)],k,14,"z",P(x,y,s))
    for q in range(4):
        b=math.radians(45+90*q); c,sn=math.cos(b),math.sin(b); quad(nm,*[P(x+c*R,y+sn*R,s+z*L) for R,z in((r*.4,.74),(r*fin,.84),(r*fin,1.0),(r*.35,1.0))],k,(-sn,c,0))
for sg,d in ((-1,"l"),(1,"r")):
    S=lambda a,b,k:[sg*x for x in np.linspace(a,b,k)]
    n=part("wing_"+d); skew(n,S(.45,.95,2),z0,z1,12); skew(n,S(.95,B,4),z0,TF,11); skew(n,S(B,8.05,8),z0,TF,11); skew(n,S(8.05,8.45,3),z0,z1,12)
    # drooped tip
    tip=[]; 
    for q in np.linspace(0,1,5): x=8.45+.33*math.sin(q*math.pi/2); y=wy(8.45)-.38*(1-math.cos(q*math.pi/2)); l=wl(8.45)+.18*q; t=wt(8.45)-.05*q; c=t-l; tip.append((x,y,l,c,1-.8*q))
    for up,k in((1,"top"),(-1,"belly")): grid(n,[[P(sg*x,y+up*(M.T(f)*.15*c*(.62 if up>0 else .38)*h+.004),l+c*f) for f in [(1-math.cos(math.pi*i/12))/2 for i in range(13)]] for x,y,l,c,h in tip],out=(sg*.6,up,0),kind=k)
    p,a=hin(sg,.95,4.55,TF); p2=P(sg*B,wy(B),wl(B)+.72*(wt(B)-wl(B)))
    part("flap_"+d,p2,(1,0,0)); skew("flap_"+d,S(.97,B,4),lambda x:.722,z1,5); skew("flap_"+d,S(B,4.53,3),lambda x:.722,z1,5)
    p,a=hin(sg,4.57,8.05,TF); part("aileron_"+d,p,a); skew("aileron_"+d,S(4.57,8.03,5),lambda x:.722,z1,5)
    # gear pod under the wing, wheel half out even when retracted
    n=part("pod_"+d); px=2.62; pw=smooth([(4.75,.03),(5.1,.22),(5.7,.31),(8,.31),(9.0,.24),(9.9,.03)]); pu=smooth([(4.75,-.62),(5.3,-.44),(6,-.36),(9.0,-.42),(9.9,-.56)]); pd=smooth([(4.75,-.68),(5.1,-.86),(5.7,-.98),(8,-.98),(9,-.86),(9.9,-.60)])
    grid(n,[[P(sg*px+math.cos(t)*pw(s),(pu(s)+pd(s))/2+math.sin(t)*(pu(s)-pd(s))/2,s) for t in np.linspace(0,2*math.pi,19)[:-1]] for s in (4.75,4.9,5.1,5.4,5.7,6.2,7,7.8,8.4,9,9.5,9.9)],True,"skin")
    # tailplane, elevator, end-plate fin and rudder
    tp=lambda x:(13.55,15.55); ty=lambda x:.30; n=part("tailplane_"+d); skew(n,S(.10,2.80,5),z0,lambda x:.66,9,tc=.11,prof=tp,y=ty)
    p,a=hin(sg,.3,2.7,lambda x:.66,tp,ty); part("elevator_"+d,p,a); skew("elevator_"+d,S(.36,2.72,4),lambda x:.663,z1,5,tc=.11,prof=tp,y=ty)
    fl=lambda y:(13.35+.13*(y+.45)+(.35*max(0,(y-1.95)/.5)**2),16.05-.06*(y+.45)); Hs=[-.62,-.45,0,.5,1.0,1.5,2.0,2.35,2.45]; nv=(sg,0,0)
    fr=lambda y:(P(sg*2.86,y,fl(y)[0]),fl(y)[1]-fl(y)[0],nv)
    n=part("tail_"+d); surface(n,[fr(y) for y in Hs[:3]],0,1,10,"fin","fin",tc=.09); surface(n,[fr(y) for y in Hs[2:7]],0,.66,8,"fin","fin",tc=.09); surface(n,[fr(y) for y in Hs[6:]],0,1,10,"fin","fin",tc=.09)
    h0,h1=[np.array(P(sg*2.86,y,fl(y)[0]+.66*(fl(y)[1]-fl(y)[0]))) for y in(0,2)]; part("rudder_"+d,tuple(h0),tuple(h1-h0)); surface("rudder_"+d,[fr(y) for y in(.02,.7,1.4,1.98)],.664,1,5,"fin","fin",tc=.09)
    # ---------------------------------------------------------- turbofan high on the back
    n=part("engine_"+d); cx,cy=1.36,1.18; tilt=.06
    ring=lambda s,r,m=30:[P(sg*cx+math.cos(2*math.pi*k/m)*r,cy+tilt*(s-9.4)+math.sin(2*math.pi*k/m)*r,s) for k in range(m)]
    grid(n,[ring(s,r) for s,r in((9.30,.60),(9.33,.655),(9.50,.72),(9.9,.77),(10.5,.78),(11.1,.74),(11.7,.64),(12.0,.575))],True,"nac",den=1.3)
    grid(n,[ring(9.30,.60),ring(9.36,.565),ring(9.6,.56),ring(10.0,.57)],True,"duct","in"); lathe(n,[(9.62-7.6,.002),(9.72-7.6,.10),(9.86-7.6,.16),(10.0-7.6,.17)],"spin",18,"z",(sg*cx,M.WL+cy+.02,0)); 
    fan=part("fan_"+d,P(sg*cx,cy+tilt*.55,9.95),(0,0,1)); m=18
    for k in range(m):
        a=2*math.pi*k/m; f=lambda r,da,s:P(sg*cx+math.cos(a+da)*r,cy+.033+math.sin(a+da)*r,s); quad(fan,f(.16,0,9.90),f(.555,.05,9.86),f(.555,.05+.26,10.0),f(.16,.26,10.0),"blade",(0,0,-1))
    grid(n,[ring(10.02,.57),ring(10.02,.05)],True,"bore",(0,0,-1))
    grid(n,[ring(12.0,.575),ring(11.99,.545),ring(11.6,.50)],True,"hot","in"); grid(n,[ring(s,r) for s,r in((11.5,.38),(12.0,.355),(12.35,.30))],True,"core"); grid(n,[ring(11.62,.52),ring(11.62,.36)],True,"bore",(0,0,1)); grid(n,[ring(12.35,.30),ring(12.34,.27),ring(12.1,.26)],True,"hot","in"); grid(n,[ring(12.12,.27),ring(12.12,.01)],True,"burner",(0,0,1))
    # pylon to the fuselage
    py=[]
    for x,y in((sg*.35,.70),(sg*.62,.80),(sg*.95,.94)): py.append((P(x,y,9.75+.0*x),2.35,(-sg*.35,1,0)))
    surface(n,py,0,1,8,"skin","skin",tc=.17)
    # ---------------------------------------------------------- stores: 1 = Maverick on triple rails, 2 = Mk-82
    i0=0 if sg<0 else 1
    def pylon(x,dy=.26): box("wing_"+d,P(sg*x,wy(x)-.20-dy/2,7.35),(.045,dy/2+.06,.95),"skin",bev=.02)
    x=3.95; pylon(x,.24); y=wy(x)-.52; box("wing_"+d,P(sg*x,y+.05,7.4),(.10,.06,1.0),"gunm",bev=.02)
    for j,(dx,dy) in enumerate(((0,-.24),(-.27,.0),(.27,.0))):
        nm=part("st1_%d"%(i0+2*j)); c=P(sg*x+dx,y+dy,6.25); lathe(nm,[(0,.003),(.03,.08),(.12,.14),(.22,.150),(2.4,.150),(2.45,.12),(2.455,.003)],"agm",16,"z",c); lathe(nm,[(-.002,.075),(.03,.001)],"lens",14,"z",c,(0,0,-1))
        for q in range(4):
            b=math.radians(45+90*q); cc,sn=math.cos(b),math.sin(b); quad(nm,*[P(sg*x+dx+cc*R,y+dy+sn*R,6.25+z) for R,z in((.14,.9),(.34,1.9),(.34,2.25),(.14,2.25))],"agm",(-sn,cc,0))
    for j,x in enumerate((1.55,5.2,6.2)): pylon(x,.18); bomb("st2_%d"%(i0+2*j),sg*x,wy(x)-.52,6.3,2.2,.14)
    x=.0
# ------------------------------------------------------------------ bubble canopy, titanium tub
CW=smooth([(1.95,.10),(2.25,.36),(2.8,.46),(3.6,.50),(4.3,.44),(4.9,.26),(5.2,.12)]); CT=smooth([(1.95,.49),(2.25,.72),(2.8,1.06),(3.4,1.26),(4.0,1.27),(4.6,1.10),(5.2,.92)])
def crib(s,o=0,n=18):
    w=CW(s)+o; b=topy(w,s)-.05; return [P(-math.cos(math.pi*k/n)*w,b+math.sin(math.pi*k/n)**.80*(CT(s)+o-b),s) for k in range(n+1)]
part("windscreen"); grid("windscreen",[crib(s) for s in(1.95,2.05,2.25,2.5,2.75)],kind="glass",out=(0,1,0),den=1.5)
part("canopy",P(0,.92,5.15)); grid("canopy",[crib(s) for s in(2.75,3.05,3.4,3.75,4.1,4.45,4.8)],kind="glass",out=(0,1,0),den=1.5); grid("canopy",[crib(s,.006) for s in(4.8,5.0,5.2)],kind="skin",out=(0,1,0))
part("frame"); grid("frame",[crib(s,.014) for s in(2.68,2.75)],kind="frame",out=(0,1,0)); grid("canopy",[crib(s,.014) for s in(2.76,2.83)],kind="frame",out=(0,1,0)); grid("canopy",[crib(s,.012) for s in(4.72,4.81)],kind="frame",out=(0,1,0))
part("pilot"); yy=.04; ss=3.75
slab("pilot",(0,.72+yy,ss+.24),(.22,.26,.07),"seat"); slab("pilot",(0,1.02+yy,ss+.24),(.13,.08,.08),"seat"); slab("pilot",(0,.64+yy,ss-.86),(.33,.12,.09),"seat"); blob("pilot",(0,.68+yy,ss),(.24,.22,.15),"suit"); blob("pilot",(0,.95+yy,ss-.02),(.13,.14,.15),"helmet"); blob("pilot",(0,.94+yy,ss-.09),(.112,.075,.13),"visor")
box("body",P(0,1.0,7.0),(.02,.12,.18),"gunbay",bev=.01); box("body",P(.52,-.74,1.9),(.10,.12,.45),"gunm",bev=.05); box("body",P(0,.45,1.35),(.06,.06,.16),"frame",bev=.02)
# ------------------------------------------------------------------ landing gear: the nose leg sits to the right of the gun
g=part("gear_nose",P(.32,-.55,2.35)); tube(g,(.32,-.55,2.35),(.32,-1.15,2.35),.075); tube(g,(.32,-1.1,2.35),(.32,G+.31,2.35),.05,"chrome"); tube(g,(.20,G+.31,2.35),(.44,G+.31,2.35),.04); tube(g,(.32,-1.05,2.38),(.32,-.6,3.1),.035); slab(g,(.32,-1.0,2.26),(.11,.05,.04),"lamp")
w=part("wheel_nose",P(.32,G+.31,2.35)); wheel(w,.32,2.35,.31,.11)
part("noseDoor_r",P(.55,-.80,2.7),(0,0,1)); grid("noseDoor_r",[[P(x,-.86+.10*max(0,x-.35)**1.2,s) for x in(.18,.36,.55)] for s in(2.0,2.7,3.4)],kind="skin",out=(0,-1,0))
for sg,d in ((-1,"l"),(1,"r")):
    g=part("gear_"+d,P(sg*2.62,-.62,8.05)); tube(g,(sg*2.62,-.6,8.05),(sg*2.62,-1.05,8.05),.10); tube(g,(sg*2.62,-1.0,8.05),(sg*2.62,G+.46,8.05),.07,"chrome"); tube(g,(sg*2.50,G+.46,8.05),(sg*2.74,G+.46,8.05),.06); tube(g,(sg*2.62,-.95,8.05),(sg*2.62,-.7,7.1),.04)
    w=part("wheel_"+d,P(sg*2.62,G+.46,8.05)); wheel(w,sg*2.62,8.05,.46,.16)
# instrument panel for the pilot's own eyes
def panel(s,y,w):
    part("dash"); box("dash",P(0,y,s),(w,.10,.10),"dash",rot((1,0,0),-12),.02); box("dash",P(0,y+.115,s-.06),(w*1.02,.018,.17),"dash",bev=.012)
    R=rot((1,0,0),-12)
    for x in (-w*.62,0,w*.62): quad("dash",*[tuple(np.array(P(x,y,s))+R@V3((a*.10,b*.075,.103))) for a,b in((-1,1),(1,1),(1,-1),(-1,-1))],"mfd",(0,.2,1),4.)
    box("dash",P(0,y+.17,s-.12),(.09,.045,.10),"dash",bev=.01)
    for sg in(-1,1): quad("dash",*[P(sg*.075,y+a,s-.13+b) for a,b in((.20,.0),(.20,.05),(.40,.13),(.40,.08))],"dash",(sg,0,0)) if False else None
    quad("dash",P(-.10,y+.215,s-.15),P(.10,y+.215,s-.15),P(.10,y+.36,s-.03),P(-.10,y+.36,s-.03),"glass",(0,.4,1))
panel(2.98,.72,.40)
# ------------------------------------------------------------------ paint: two greys and the shark mouth
UP,DN=np.array((112,120,128.)),np.array((146,153,160.))
flat=dict(dash=(38,40,44),mfd=(18,58,42),metal=(188,192,196),chrome=(222,226,230),duct=(196,200,202),edge=(92,99,106),seat=(50,54,52),suit=(74,84,66),helmet=(226,229,232),visor=(24,28,36),tyre=(38,38,40),hub=(206,208,206),lamp=(250,246,220),frame=(84,91,98),burner=(70,48,40),hot=(74,68,64),core=(112,104,98),steel=(58,60,62),bore=(18,18,20),gunm=(70,74,78),gunbay=(88,95,102),agm=(204,206,200),lens=(150,120,40),bomb=(86,96,66),spin=(60,62,66),blade=(96,100,106))
font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",100)
def lab(t): w=int(font.getlength(t)); im=Image.new("L",(w,120),0); ImageDraw.Draw(im).text((0,0),t,255,font=font); return np.array(im)/255.
AF,TC2=lab("MONOLITH"),lab("МА")
def stamp(c,u,v,ok,im,col,a=.85):
    h,w=im.shape; m=(im[np.clip((v*h).astype(int),0,h-1),np.clip((u*w).astype(int),0,w-1)]*(ok&(u>0)&(u<1)&(v>0)&(v<1))*a)[...,None]; return c*(1-m)+np.array(col,float)*m
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    r=np.random.default_rng(int(abs(g["G"]).sum()*100)%2**31); p=g["part"]
    if k in("top","belly","skin","nac","fin"):
        m=np.clip(((Y-(-.05 if p=="body" else (-.62 if p.startswith("pod") else .95 if p.startswith("eng") else .6)))+.16*np.sin(Z*1.3)+.10*np.sin(Z*2.9+1))*9,0,1) if k in("skin","nac","fin") else np.full(X.shape,1. if k=="top" else 0.)
        m=m[...,None]; c=UP*m+DN*(1-m); c=c*(1+.045*np.sin(Z*2.1+X*1.3)+.035*np.sin(Z*.8-X*2.4))[...,None]
        ln=np.zeros(X.shape,bool); q0=max(px,.009)
        for q in((1.2,3.0,4.6,5.9,7.4,8.8,10.2,11.6,13.0,14.4) if k!="fin" else(14.3,15.1)): ln|=np.abs(Z-q)<q0
        if k in("top","belly"): 
            for q in(1.0,2.95,4.55,6.3,8.05): ln|=np.abs(ax-q)<q0
        if k=="skin" and p=="body": ln|=(np.abs(Y-.12)<q0)
        c=np.where(ln[...,None],c*.76,c)
        if p=="body":                                                            # shark mouth
            t=(Z-.10)/2.45; mid=-.40+.36*np.clip(t,0,1)**2*1.0; hh=.30*np.clip(np.sin(np.clip(t,0,1)*math.pi*.93+.20),0,1)**.8*(1-.25*t); side=(np.abs(Ny)<.97)&(t>0)&(t<1)
            dd=(Y-mid)/np.maximum(hh,1e-3); inn=side&(np.abs(dd)<1); rim=side&(np.abs(Y-mid)<hh+.045); tooth=np.abs(((Z*4.1)%1)*2-1); teeth=inn&(np.abs(dd)>.40+.52*tooth)
            c=np.where(rim[...,None],np.array((26,26,28.)),c); c=np.where(inn[...,None],np.array((168,30,30.)),c); c=np.where(teeth[...,None],np.array((238,238,232.)),c)
            e=np.hypot((Z-1.30)/.24,(Y-.22-.12*(Z-1.3))/.105); c=np.where((e<1.25)[...,None],np.array((26,26,28.)),c); c=np.where((e<1)[...,None],np.array((238,238,232.)),c); e2=np.hypot(Z-1.24,Y-.215); c=np.where((e2<.068)[...,None],np.array((168,30,30.)),c); c=np.where((e2<.035)[...,None],np.array((20,20,20.)),c)
            u=(Z-10.3)/1.9; c=stamp(c,np.where(X<0,u,1-u),1-(Y-.10)/.26,np.abs(Ny)<.9,AF,(58,63,70))
            q=(ax<.40)&(Z>2.4)&(Z<4.9)&(Ny>.5); c=np.where(q[...,None],np.array((40,43,46.)),c)
            sm=np.clip(1-Z/3.2,0,1)*np.clip((-Y-.35)*2.5,0,1); c=np.where((inn|rim)[...,None],c,c*(1-.30*sm[...,None]))
        if k=="fin": u=(Z-14.0)/1.1; c=stamp(c,np.where(X*g["out"][0]<0,1-u,u) if False else np.where(np.array(g["out"][0])<0,u,1-u),1-(Y-1.35)/.42,Y>0,TC2,(48,52,58)); 
        if k=="fin": n=np.clip((Y-2.18)*40,0,1)[...,None]; c=c*(1-n)+np.array((150,44,40.))*n
        if k=="nac": c=c*(1-.35*np.clip((Z-11.2)/.8,0,1))[...,None]
        if k in("skin",) and p.startswith("pod"): pass
        e=(np.minimum(U,1-U)*g["w"]<.012)|(np.minimum(V,1-V)*g["h"]<.012)
        if any(p.startswith(q) for q in("flap","ail","elev","rudd","noseD")): c=np.where(e[...,None],c*.62,c)
        return c+r.normal(0,1.2,X.shape)[...,None]
    if k=="glass": t=np.clip((Y-.6)/.6,0,1)[...,None]; return np.array((74,84,88.))*(1-t)+np.array((150,166,172.))*t
    c=np.ones(X.shape+(3,))*np.array(flat[k],float)
    if k=="mfd": c=c*(1+1.5*((np.sin(U*31)*np.sin(V*23))>.35))[...,None]+(((np.abs(U-.5)<.02)|(np.abs(V-.5)<.02))[...,None]*np.array((40,150,90)))
    if k=="tyre": c=c*np.where(np.abs((V*9)%1-.5)<.08,.6,1.)[...,None]
    if k=="duct": c=c*np.clip(1.05-(Z-9.3)/1.6,.4,1)[...,None]
    if k=="bomb": c=np.where((np.abs(V-.22)<.03)[...,None],(212,178,58),c)
    if k=="agm": c=np.where((np.abs(V-.62)<.02)[...,None],(176,150,60),c)
    return c+r.normal(0,1.5,X.shape)[...,None]
M.finish("a10",painter,glass_alpha=100)
