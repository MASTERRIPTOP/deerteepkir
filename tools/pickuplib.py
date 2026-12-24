"""Pickup trucks: smooth lofted bodies with real openings. Metres, y above ground, z = 0 between the axles, front is -Z.
A truck is a dict of dimensions; everything that has to meet (fascia, wings, bonnet, glass, bed) is cut from the same few functions."""
from riglib import *
class Truck:
    def __init__(s,**k): s.__dict__.update(k); s.ZA=(-s.wb/2,s.wb/2)
    # ---------------------------------------------------------------- outer skin
    def belt(s,z):                               # upper edge of the side: bonnet edge, window line, bed rail
        t=min(max((z-s.zs)/(s.zc-s.zs),0),1); return s.yh0+(s.yb-s.yh0)*t if z<s.zc else s.yb+s.rise*min(1,(z-s.zc)/2.)
    def sx(s,z,y):
        b=s.belt(z); d=b-y; w=s.W-.055*math.exp(-d/.035)-.016*math.exp(-((y-s.waist)/.05)**2)-.030*max(0,(s.waist-y)/(s.waist-s.sill))**2
        for a in s.ZA: w+=s.flare*math.exp(-((z-a)/.52)**4)*(1/(1+math.exp((d<.16)*30*(.16-d)-0)) if d<.16 else .5)*2*(1 if d>=.16 else 1)
        return w-.05*max(0,(s.zc-z)/(s.zc-s.zs)-.35)**2-.02*max(0,(z-s.zr+.5)/.5)**2
    def low(s,z):
        y=s.sill
        for a in s.ZA:
            q=s.Ra**2-(z-a)**2
            if q>0: y=max(y,s.R+.02+math.sqrt(q))
        return y
    def stations(s,z0,z1,n=9):
        z=set(np.linspace(z0,z1,n).tolist())
        for a in s.ZA:
            for t in np.linspace(0,math.pi,17):
                v=a+math.cos(t)*s.Ra
                if z0<=v<=z1: z.add(float(v))
        z=sorted(z); return [v for i,v in enumerate(z) if i==0 or v-z[i-1]>1e-4]
    def side(s,p,sg,z0,z1,kind="paint",off=0.,n=9):
        """One panel of the flank, wheel arch cut out."""
        R=[]
        for f in list(np.linspace(0,1,9))+[1.35,1.7,2.0]:
            r=[]
            for z in s.stations(z0,z1,n):
                b=s.belt(z); e=.07; y0=s.low(z); y=y0+(b-e-y0)*f if f<=1 else b-e*(2-f)
                r.append((sg*(s.sx(z,y)+off),y,z))
            R.append(r)
        grid(p,R,out=(sg,.05,0),kind=kind)
    def arches(s,trim="dark"):
        for a in s.ZA:
            for sg in(-1,1):
                T=[t for t in np.linspace(-.12,math.pi+.12,25)]; q=lambda t,r,x:(sg*x,s.R+.02+math.sin(t)*r,a-math.cos(t)*r)
                X=lambda t,r:s.sx(a-math.cos(t)*r,max(s.sill,s.R+.02+math.sin(t)*r))
                grid("body",[[q(t,s.Ra+.075,X(t,s.Ra+.07)-.004) for t in T],[q(t,s.Ra+.070,X(t,s.Ra+.07)+s.trimw) for t in T],[q(t,s.Ra+.01,X(t,s.Ra+.01)+s.trimw+.012) for t in T],[q(t,s.Ra-.012,X(t,s.Ra)+s.trimw-.01) for t in T],[q(t,s.Ra-.012,X(t,s.Ra)-.10) for t in T]],kind=trim,out=(sg,0,0))
                grid("body",[[q(t,s.Ra,s.W-.07) for t in np.linspace(0,math.pi,15)],[q(t,s.Ra,s.W-.42) for t in np.linspace(0,math.pi,15)]],kind="dark",out="in")
                c=(sg*(s.W-.42),s.R+.02,a); grid("body",[[q(t,s.Ra,s.W-.42) for t in np.linspace(0,math.pi,15)],[c]*15],kind="dark",out=(sg,0,0))
    # ---------------------------------------------------------------- nose: a plan curve from wheel arch to wheel arch
    def fz(s,y): return s.zf+(s.lean*max(0,(y-.55)/(s.yh0-.55))**2+.05*max(0,(y-s.yh0+.10)/.10)**2)
    def nose(s,x,y,o=0.):
        W=s.sx(s.zs,y); c=min(1,abs(x)/W); n=s.square; k=(1-c**n)**(1/n); z0=s.fz(y); z=s.zs-(s.zs-z0)*k
        nx=(c**(n-1)/W) ; nz=k**(n-1)/(s.zs-z0); l=math.hypot(nx,nz) or 1
        return (x+math.copysign(1,x)*nx/l*o,y,z-nz/l*o)
    def xs(s,y,n=21): W=s.sx(s.zs,y); return [W*math.copysign(abs(math.sin(a))**(2/s.square),a) for a in np.linspace(-math.pi/2,math.pi/2,n)]
    def patch(s,p,x0,x1,y0,y1,kind,o=.006,X0=None,X1=None,n=9,m=3,h=0.,den=1.):
        """Something lying on the nose; h > 0 raises it with closed edges."""
        X0=x0 if X0 is None else X0; X1=x1 if X1 is None else X1; f=lambda u,v,d:s.nose((x0+(x1-x0)*u)*(1-v)+(X0+(X1-X0)*u)*v,y0+(y1-y0)*v,d)
        U=np.linspace(0,1,n); V=np.linspace(0,1,m); grid(p,[[f(u,v,o+h) for u in U] for v in V],kind=kind,out=(math.copysign(.3,x0+x1) if abs(x0+x1)>.4 else 0,0,-1),den=den)
        if h:
            for v,d in((0,-1),(1,1)): grid(p,[[f(u,v,o) for u in U],[f(u,v,o+h) for u in U]],kind=kind,out=(0,d,0))
            for u,d in((0,-1),(1,1)): grid(p,[[f(u,v,o) for v in V],[f(u,v,o+h) for v in V]],kind=kind,out=(d*math.copysign(1,x1-x0),0,-.2))
    def front(s):
        ys=[s.sill+.02,.62,s.yh0-.32,s.yh0-.20,s.yh0-.10,s.yh0-.05,s.yh0-.018,s.yh0]; ys=sorted(set(ys))
        grid("body",[[s.nose(x,y) for x in s.xs(y)] for y in ys],kind="paint",out=(0,0,-1))
    def bumper(s,y0,y1,o=.07,kind="dark"):
        pr=[(y0,-.02),(y0+.01,o*.7),(y0+.05,o),(y1-.05,o),(y1-.01,o*.75),(y1,-.01)]
        grid("body",[[s.nose(x,y,d) for x in s.xs(y,25)] for y,d in pr],kind=kind,out=(0,0,-1))
        for sg in(-1,1): grid("body",[[(sg*(s.sx(s.zs,y)+d),y,s.zs) for y,d in pr],[(sg*(s.W-.2),y,s.zs) for y,d in pr]],kind="dark",out=(0,0,1))
    def bonnet(s,dome=.05,rib=.0):
        W=s.sx(s.zs,s.yh0); U=[math.copysign(abs(math.sin(a))**(2/s.square),a) for a in np.linspace(-math.pi/2,math.pi/2,25)]; R=[]
        for t in np.linspace(0,1,12):
            r=[]
            for u in U:
                z0=s.nose(u*W,s.yh0)[2]; z=z0+(s.zc-z0)*t; w=s.sx(z,s.belt(z)); a=abs(u); f=min(1,t*6)*(1-(1-min(1,t*6))**2*0)
                y=s.belt(z)+dome*(1-a**3)*math.sin(min(1,t*4)*math.pi/2)+rib*(1/(1+math.exp((a-.52)*40)))*(1/(1+math.exp(-(a-.18)*30)))*math.sin(min(1,t*3)*math.pi/2)
                r.append((u*w,y,z))
            R.append(r)
        grid("body",R,kind="paint",out=(0,1,0)); s.cowl=R[-1]
    # ---------------------------------------------------------------- glasshouse
    def gx(s,y): t=(y-s.yb)/(s.yr-s.yb); return s.gb+(s.gt-s.gb)*t-.012*math.sin(max(0,min(1,t))*math.pi)*-1
    def ws(s,u,v): y=s.yb-.01+(s.yr-s.yb+.01)*v; return (u*s.gx(y),y,s.zw0+(s.zw1-s.zw0)*v+s.wc*u*u)
    def glasshouse(s):
        us=[-1,-.945]+list(np.linspace(-.945,.945,9)[1:-1])+[.945,1]; vs=[0,.05,.93,1]
        for i in range(len(us)-1):
            for j in range(3):
                pane=0<i<len(us)-2 and j==1
                if not pane: quad("body",*[s.ws(a,b) for a,b in((us[i],vs[j]),(us[i+1],vs[j]),(us[i+1],vs[j+1]),(us[i],vs[j+1]))],"dark" if 0<i<len(us)-2 else "paint",(0,.5,-1))
        grid("body",[[s.ws(u,v) for u in np.linspace(-.945,.945,9)] for v in(.05,.93)],kind="glass",out=(0,.5,-1))
        grid("body",[s.cowl,[(c[0],s.yb+.012*(1-abs(c[0])),s.zw0+s.wc*min(1,abs(c[0])/s.gb)**2+.02) for c in s.cowl]],kind="dark",out=(0,1,0))
        # roof: rounded across, gently crowned
        R=[]
        for t in np.linspace(0,1,9):
            r=[]
            for u in(-1,-.985,-.95,-.88,-.7,-.4,0,.4,.7,.88,.95,.985,1):
                z=s.zw1+s.wc*u*u; z=z+(s.zb1-z)*t; r.append((u*s.gt,s.yr+s.crown*(1-abs(u)**5)*(.55+.45*math.sin(math.pi*(.12+.80*t))),z))
            R.append(r)
        grid("body",R,kind="paint",out=(0,1,0)); grid("inside",[[(c[0]*.96,s.yr-.015,c[2]) for c in r] for r in(R[0],R[-1])],kind="liner",out=(0,-1,0))
        # rear wall with its window
        a=[(-s.gb,s.yb,s.zb0),(s.gb,s.yb,s.zb0),(s.gt,s.yr,s.zb1),(-s.gt,s.yr,s.zb1)]; face("body",a,[(.09,.91,.12,.82)],(0,.2,1),"paint")
        grid("body",[[(c[0],c[1],c[2]) for c in R[-1]],[(c[0],s.yr,s.zb1) for c in R[-1]]],kind="paint",out=(0,0,1))
        W=s.W-.05; quad("body",(-W,s.sill,s.zb0),(W,s.sill,s.zb0),(W,s.yb,s.zb0),(-W,s.yb,s.zb0),"paint",(0,0,1)); quad("inside",(-W,s.sill,s.zb0-.03),(W,s.sill,s.zb0-.03),(W,s.yb+.02,s.zb0-.03),(-W,s.yb+.02,s.zb0-.03),"liner",(0,0,-1))
        for sg in(-1,1): quad("body",(sg*s.gb,s.yb,s.zb0),(sg*W,s.yb+.0,s.zb0),(sg*W,s.yb,s.zd2),(sg*s.gb,s.yb,s.zd2),"paint",(0,1,0))
    def sq(s,sg,z,y,d=0.): return (sg*(s.gx(y)+d),y,z)
    def doors(s):
        yb,yr=s.yb-.012,s.yr-.012; A=lambda y:s.ws(1,(y-s.yb+.01)/(s.yr-s.yb+.01))[2]
        for sg,l in((-1,"l"),(1,"r")):
            o=(sg,.25,0); body=lambda *q,k="paint":quad("body",*[s.sq(sg,*a) for a in q],k,o)
            body((A(yb),yb),(s.zd0,yb),(max(s.zd0,A(yr)+.05),yr),(A(yr),yr))
            s.side("body",sg,s.zs,s.zd0,n=13)
            for d,z0,z1,zt0,zt1 in(("f",s.zd0,s.zd1,max(s.zd0,A(yr)+.05),s.zd1),("r",s.zd1,s.zd2,s.zd1,s.zd2t)):
                n=part("door_"+d+l,(sg*(s.W-.03),1.,z0),(0,1,0)); s.side(n,sg,z0+.006,z1-.006,n=7)
                face(n,[s.sq(sg,z0+.006,yb,.006),s.sq(sg,z1-.006,yb,.006),s.sq(sg,zt1-.006,yr,.006),s.sq(sg,zt0+.006,yr,.006)],[(.075,.93,.055,.90)],o,"paint",inset=.018)
                quad(n,(sg*s.gb,yb,z0+.006),(sg*s.gb,yb,z1-.006),(sg*(s.sx(z1,s.belt(z1))),s.belt(z1),z1-.006),(sg*(s.sx(z0,s.belt(z0))),s.belt(z0),z0+.006),"dark",(0,1,0))
                xi=s.W-.13; quad(n,(sg*xi,s.sill+.06,max(z0+.02,0 if 0 else z0+.02)),(sg*xi,s.sill+.06,z1-.05),(sg*(s.gb-.03),s.yb+.01,z1-.03),(sg*(s.gb-.03),s.yb+.01,z0+.02),"liner",(-sg,0,0))
                for a,b in((z0+.006,-1),(z1-.006,1)): grid(n,[[(sg*s.sx(a,y),y,a) for y in np.linspace(s.low(a),s.belt(a),6)],[(sg*xi,y,a) for y in np.linspace(s.low(a),s.belt(a),6)]],kind="paint",out=(0,0,b))
                box(n,(sg*(xi-.03),.92,(z0+z1)/2),(.035,.03,.22),"dark",bev=.012); hy=s.yb-.13; hz=z1-.17
                box(n,(sg*(s.sx(hz,hy)+.022),hy,hz),(.012,.017,.095),s.handle,bev=.006)
                for q in(-.08,.08): box(n,(sg*(s.sx(hz,hy)+.005),hy,hz+q),(.018,.014,.012),s.handle)
            # quarter panel behind the rear door
            body((s.zd2,yb),(s.zb0,yb),(s.zb1,yr),(s.zd2t,yr)); s.side("body",sg,s.zd2,s.zb0+.012,n=3)
            body((A(yr),yr),(s.zb1,yr),(s.zb1,s.yr+.001),(A(yr),s.yr+.001))
            # sills, pillar between the doors; dark backing behind every gap
            for z in(s.zd0,s.zd1,s.zd2): box("body",(sg*(s.W-.10),(s.sill+s.yb)/2-.02,z),(.030,(s.yb-s.sill)/2-.03,.022),"bore")
            for a,b in((s.zd0,max(s.zd0,A(yr)+.05)),(s.zd1,s.zd1),(s.zd2,s.zd2t)): quad("body",s.sq(sg,a-.022,yb,-.012),s.sq(sg,a+.022,yb,-.012),s.sq(sg,b+.022,yr,-.012),s.sq(sg,b-.022,yr,-.012),"bore",o)
            quad("body",s.sq(sg,A(yb)-.0,yb,-.012),s.sq(sg,A(yb)+.13,yb,-.012),s.sq(sg,A(yr)+.12,yr,-.012),s.sq(sg,A(yr)+.02,yr,-.012),"bore",o)
            box("body",(sg*(s.W-.11),s.sill+.02,(s.zd0+s.zb0)/2),(.07,.045,(s.zb0-s.zd0)/2),"dark"); quad("body",(sg*(s.gb-.015),s.sill,s.zd1-.06),(sg*(s.gb-.015),s.sill,s.zd1+.06),(sg*(s.gt-.02),s.yr,s.zd1+.05),(sg*(s.gt-.02),s.yr,s.zd1-.05),"liner",(-sg,0,0))
            # mirror on the front door
            n="door_f"+l; my,mz=s.yb+.10,s.zd0+.13+s.mz; X=s.gb; box(n,(sg*(X+.05),my-.05,mz+.02),(.07,.018,.03),"dark",bev=.006); box(n,(sg*(X+.17),my+.03,mz+.012),(.108,.092,.050),"dark" if s.darkmirror else "paint",bev=.028); grid(n,[[(sg*(X+.17)+math.copysign(abs(math.cos(a))**.5,math.cos(a))*.108*k,my+.03+math.copysign(abs(math.sin(a))**.5,math.sin(a))*.090*k,mz-.034-d) for a in np.linspace(0,2*math.pi,21)[:-1]] for k,d in((1,0),(.93,.025),(.7,.040),(.02,.045))],True,"dark" if s.darkmirror else "paint",(0,0,-1)); quad(n,(sg*(X+.08),my-.04,mz+.066),(sg*(X+.26),my-.04,mz+.066),(sg*(X+.26),my+.10,mz+.066),(sg*(X+.08),my+.10,mz+.066),"mirror",(0,0,1))
    # ---------------------------------------------------------------- bed
    def bed(s,rails=True):
        z0,z1=s.zb0+.035,s.zr; f=s.floor; xi=s.W-.16
        for sg in(-1,1):
            s.side("body",sg,z0,z1,n=9); X=lambda z:s.sx(z,s.belt(z)); Z=np.linspace(z0,z1,9)
            grid("body",[[(sg*X(z),s.belt(z),z) for z in Z],[(sg*xi,s.belt(z),z) for z in Z]],kind="dark" if rails else "paint",out=(0,1,0)); grid("body",[[(sg*xi,s.belt(z),z) for z in Z],[(sg*xi,f,z) for z in Z]],kind="bed",out=(-sg,0,0))
            for z in np.linspace(z0+.12,z1-.12,7): box("body",(sg*(xi-.008),(f+s.yb)/2-.02,z),(.012,(s.yb-f)/2-.05,.03),"bed")
            zw=s.ZA[1]; box("body",(sg*(xi-.09),f+.10,zw),(.11,.10,.42),"bed",bev=.05)
            quad("body",(sg*(s.W-.05),s.sill+.02,z1),(sg*(xi-.02),s.sill+.02,z1),(sg*(xi-.02),s.belt(z1),z1),(sg*(s.sx(z1,s.belt(z1))),s.belt(z1),z1),"paint",(0,0,1))
        quad("body",(-xi,f,z0),(xi,f,z0),(xi,f,z1),(-xi,f,z1),"bed",(0,1,0),1.)
        for x in np.linspace(-xi+.12,xi-.12,11): box("body",(x,f+.006,(z0+z1)/2),(.026,.007,(z1-z0)/2-.03),"bed")
        W=s.W-.05; quad("body",(-W,s.sill,z0),(W,s.sill,z0),(W,s.belt(z0),z0),(-W,s.belt(z0),z0),"paint",(0,0,-1)); quad("body",(-xi,f,z0+.03),(xi,f,z0+.03),(xi,s.belt(z0),z0+.03),(-xi,s.belt(z0),z0+.03),"bed",(0,0,1)); quad("body",(-W,s.belt(z0),z0),(W,s.belt(z0),z0),(W,s.belt(z0),z0+.03),(-W,s.belt(z0),z0+.03),"dark",(0,1,0))
        quad("body",(-W,f-.05,z0),(W,f-.05,z0),(W,f-.05,z1),(-W,f-.05,z1),"dark",(0,-1,0)); quad("body",(-W,s.sill+.05,z1-.02),(W,s.sill+.05,z1-.02),(W,f,z1-.02),(-W,f,z1-.02),"dark",(0,0,1))
        box("body",(0,(s.sill+s.yb)/2-.03,z0-.017),(W-.09,(s.yb-s.sill)/2-.04,.016),"bore")
        n=part("tailgate",(0,f+.01,z1-.01),(1,0,0)); t=s.belt(z1)-.008; w=xi-.022
        prism(n,[(z1-.045,f+.012),(z1-.045,t),(z1+.010,t),(z1+.022,t-.04),(z1+.012,f+.012)],-w,w,"paint"); face(n,[(-w+.07,f+.08,z1+.026),(w-.07,f+.08,z1+.026),(w-.07,t-.12,z1+.028),(-w+.07,t-.12,z1+.028)],[],(0,0,1),"paint"); box(n,(0,t-.085,z1+.030),(.13,.026,.010),"dark",bev=.005)
        quad(n,(-w+.03,f+.03,z1-.048),(w-.03,f+.03,z1-.048),(w-.03,t-.03,z1-.048),(-w+.03,t-.03,z1-.048),"bed",(0,0,-1))
    def rear_bumper(s,kind="dark",o=.10):
        z=s.zr; y=s.sill+.02; W=s.W-.04; pr=[(z-.12,y-.10),(z-.12,y+.075),(z+o-.02,y+.075),(z+o,y+.05),(z+o,y-.08),(z+o-.03,y-.10)]; prism("body",pr,-W,W,kind); box("body",(0,y+.078,z+.045),(.34,.006,.04),"rubber")
        box("body",(0,y,z+o+.004),(.26,.058,.004),"white"); cyl("body",(0,y-.13,z-.1),(0,y-.13,z+o+.10),.026,"steel",10); M.blob("body",(0,y-.09,z+o+.10),(.028,.028,.028),"steel",10,7)
        for sg in(-1,1): lathe("body",[(z+o-.004,.028),(z+o+.03,.028),(z+o+.03,.018)],"steel",10,"z",(sg*.55,y-.02,0))
    # ---------------------------------------------------------------- what is underneath and inside
    def chassis(s):
        for sg in(-1,1):
            box("body",(sg*.42,.55,.1),(.045,.07,(s.zr-s.zf)/2-.22),"dark")
            for a in s.ZA: cyl("body",(sg*.40,.60,a-.02),(sg*(s.tx-.13),s.R+.05,a),.035,"steel",8); cyl("body",(sg*.52,.50,a+.10),(sg*.50,.86,a+.14),.030,"amber" if s.shocks else "steel",10)
            for k in range(3): cyl("body",(sg*.55,s.R-.03-k*.018,s.ZA[1]-.55+k*.12),(sg*.55,s.R-.03-k*.018,s.ZA[1]+.55-k*.12),.012,"steel",6)
        for a in s.ZA: cyl("body",(-s.tx+.12,s.R,a),(s.tx-.12,s.R,a),.042,"dark",10); M.blob("body",(.10,s.R,a),(.14,.14,.17),"dark",12,8)
        cyl("body",(.10,s.R+.03,s.ZA[0]),(.05,.52,-.2),.028,"steel",8); cyl("body",(.05,.52,-.2),(.10,s.R+.03,s.ZA[1]),.032,"steel",8); box("body",(0,.50,-.35),(.19,.10,.32),"dark",bev=.04)
        lathe("body",[(.35,.002),(.35,.095),(.95,.095),(.95,.002)],"steel",14,"z",(-.30,.47,0)); cyl("body",(-.30,.47,-1.2),(-.30,.47,.36),.028,"burnt",8); cyl("body",(-.30,.47,.95),(-.62,.45,s.zr-.02),.030,"burnt",8); box("body",(.34,.47,.55),(.17,.10,.42),"dark",bev=.04)
        W=s.W-.12; quad("body",(-W,s.sill,s.ZA[0]+s.Ra),(W,s.sill,s.ZA[0]+s.Ra),(W,s.sill,s.zb0),(-W,s.sill,s.zb0),"dark",(0,-1,0)); quad("body",(-.5,.44,s.zf+.12),(.5,.44,s.zf+.12),(.5,.42,s.ZA[0]+.5),(-.5,.42,s.ZA[0]+.5),"steel",(0,-1,-.1))
    def cabin(s,rear=True):
        part("inside"); W=s.W-.13; f=s.sill+.03; zf=s.zd0-.20; quad("inside",(-W,f,zf),(W,f,zf),(W,f,s.zb0-.03),(-W,f,s.zb0-.03),"rubber",(0,1,0)); quad("inside",(-W,f,zf),(W,f,zf),(W,s.yb,zf-.06),(-W,s.yb,zf-.06),"dark",(0,0,1))
        zd=s.zd0+.10; D=[(zf-.05,s.yb-.03),(zd-.02,s.yb+.015),(zd+.05,s.yb-.03),(zd+.04,s.yb-.20),(zd-.03,s.yb-.36),(zf,s.yb-.36)]; prism("inside",D,-W,W,"dark")
        quad("inside",(-.14,s.yb-.17,zd+.055),(.15,s.yb-.17,zd+.055),(.15,s.yb+.05,zd+.045),(-.14,s.yb+.05,zd+.045),"screen",(0,0,1)); quad("inside",(-.60,s.yb-.10,zd+.052),(-.24,s.yb-.10,zd+.052),(-.24,s.yb+.0,zd+.047),(-.60,s.yb+.0,zd+.047),"screen",(0,.2,1))
        box("inside",(0,s.seat-.02,zd+.45),(.12,.11,.40),"dark",bev=.03); cyl("inside",(.0,s.seat+.08,zd+.30),(.0,s.seat+.22,zd+.33),.014,"steel",8); M.blob("inside",(0,s.seat+.25,zd+.33),(.028,.035,.028),"dark",10,7)
        for x in(-.42,.42): s.chair(x,s.zs1)
        if rear:
            box("inside",(0,s.seat-.08,s.zs2),(W-.06,.075,.24),"cloth",bev=.04)
            for x in(-.42,0,.42): box("inside",(x,s.seat+.25,s.zs2+.29),(.20,.29,.06),"cloth",rot((1,0,0),8),bev=.03); box("inside",(x,s.seat+.61,s.zs2+.33),(.11,.06,.035),"cloth",bev=.02)
        n=part("swheel",(-.42,s.yb-.06,zd+.17),(0,.42,.91)); c,R=V3((-.42,s.yb-.06,zd+.17)),rot((1,0,0),24.8); o=lambda t,r,d:tuple(c+R@V3((math.cos(t)*r,math.sin(t)*r,d)))
        grid(n,[[o(t,.185+.016*math.cos(b),.016*math.sin(b)) for t in np.linspace(0,2*math.pi,29)[:-1]] for b in np.linspace(0,2*math.pi,8)],True,"dark"); box(n,tuple(c),(.06,.05,.02),"dark",R,bev=.01)
        for a in(0,math.pi,-math.pi/2): cyl(n,o(a,.05,0),o(a,.18,0),.013,"steel",6)
        cyl("inside",tuple(c),(-.42,s.yb-.16,zd),.03,"dark",8)
    def chair(s,x,z):
        box("inside",(x,s.seat-.08,z),(.24,.075,.25),"cloth",bev=.04); box("inside",(x,s.seat+.25,z+.27),(.23,.31,.055),"cloth",rot((1,0,0),10),bev=.03); box("inside",(x,s.seat+.64,z+.34),(.12,.07,.04),"cloth",bev=.02); box("inside",(x,s.sill+.08,z),(.18,.05,.20),"steel")
        for q in(-1,1): box("inside",(x+q*.22,s.seat+.02,z),(.035,.045,.20),"cloth",bev=.02); box("inside",(x+q*.205,s.seat+.25,z+.24),(.032,.24,.05),"cloth",rot((1,0,0),10),bev=.02)
    def wheel(s,spokes=6,style="alloy"):
        """Origin at the hub, outside is +X."""
        R,w=s.R,s.tw; n=part("wheel"); r=R*s.rim
        lathe(n,[(-w*.8,r),(-w,r*1.15),(-w*1.02,R*.82),(-w*.93,R*.93),(-w*.75,R*.965),(w*.75,R*.965),(w*.93,R*.93),(w*1.02,R*.82),(w,r*1.15),(w*.8,r)],"tyre",36)
        L=30
        for k in range(L):
            a=2*math.pi*k/L
            for q,b in((-.62,.0),(0,.5),(.62,0.)): t=a+b*2*math.pi/L; box(n,(q*w,math.sin(t)*R*.975,math.cos(t)*R*.975),(w*.27,R*.026,R*.066),"tread",rot((1,0,0),90-math.degrees(t)))
            for q in(-1,1): box(n,(q*w*.97,math.sin(a)*R*.88,math.cos(a)*R*.88),(w*.05,R*.05,R*.045),"tread",rot((1,0,0),90-math.degrees(a)))
        lathe(n,[(w*.82,r*1.02),(w*.86,r*.99),(w*.80,r*.94),(w*.30,r*.90),(w*.05,r*.86),(w*.0,.002)],"dark",36,out=(1,0,0)); lathe(n,[(-w*.8,r),(-w*.4,r*.9),(-w*.4,.002)],"dark",30,out=(-1,0,0)); lathe(n,[(w*.84,r*1.03),(w*.92,r*1.0),(w*.86,r*.93)],"rim",36,out=(1,0,0))
        lathe(n,[(w*.10,r*.62),(w*.16,r*.62),(w*.16,r*.30)],"steel",30,out=(1,0,0))
        if style=="steel":
            lathe(n,[(w*.80,r*.94),(w*.50,r*.86),(w*.42,r*.66),(w*.62,r*.46),(w*.66,r*.34)],"rim",36,out=(1,0,0))
            for k in range(8): t=2*math.pi*(k+.5)/8; lathe(n,[(w*.545,.002),(w*.55,r*.085)],"bore",10,"x",(0,math.sin(t)*r*.72,math.cos(t)*r*.72),(1,0,0))
        else:
            for k in range(spokes):
                for q in(-.17,.17):
                    t=2*math.pi*k/spokes; c=lambda rr,d,x:(x,math.sin(t+d/rr)*rr,math.cos(t+d/rr)*rr)
                    a0,a1,b=r*.26,r*.97,r*.085; D=q*r*1.0
                    P0=[c(a0,D*.8-b,w*.72),c(a0,D*.8+b,w*.72),c(a1,D*1.7+b*.8,w*.82),c(a1,D*1.7-b*.8,w*.82)]; P1=[(x-w*.30,y,z) for x,y,z in P0]; quad(n,*P0,"rim",(1,0,0))
                    for i in range(4): j=(i+1)%4; m=(V3(P0[i])+V3(P0[j]))/2-sum(map(V3,P0))/4; quad(n,P0[i],P0[j],P1[j],P1[i],"rim",m)
        lathe(n,[(w*.60,r*.36),(w*.76,r*.33),(w*.80,r*.20),(w*.86,r*.16),(w*.88,.002)],"rim",24,out=(1,0,0))
        for k in range(6): t=2*math.pi*k/6; cyl(n,(w*.72,math.sin(t)*r*.26,math.cos(t)*r*.26),(w*.86,math.sin(t)*r*.26,math.cos(t)*r*.26),r*.035,"steel",6)
    def lampbox(s,sg,x0,x1,y0,y1,kind="lamp",p="headlight",bars=0):
        a,b=(x0,x1) if sg>0 else(-x1,-x0); s.patch("body",a,b,y0,y1,"bore",.003); 
        if bars:
            for i in range(bars): h=(y1-y0)/bars; s.patch(p,a+.012,b-.012,y0+h*(i+.22),y0+h*(i+.78),kind,.008,h=.012)
        else: s.patch(p,a+.012,b-.012,y0+.012,y1-.012,kind,.008,h=.012)
FLAT.update(liner=(74,73,70),cloth=(50,48,46),bed=(44,45,44),lamp=(226,228,222),redlamp=(150,22,18),led=(235,240,245),mirror=(150,156,160),screen=(58,72,80),plate=(208,208,202))
def rubbed(c,pt,k,X,Y,Z,ax,Ny): return c
