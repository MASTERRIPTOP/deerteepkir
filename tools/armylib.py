"""Army transport: folded-plate hulls, cabs, tilts, guns. Metres, y above ground, front is -Z, z = 0 at the mean of the axles."""
from pickuplib import *
M.TEX=1536
FLAT.update(canvas=(84,84,60),crate=(92,96,66),amberlamp=(206,120,26),cross=(236,238,234),yellow=(196,150,40))
def lerp(a,b,t): return a+(b-a)*t
class Car:
    def __init__(s,**k): s.__dict__.update(k)
    # ------------------------------------------------------------------ plates
    def arcs(s,z0,z1,n=2):
        z=set(np.linspace(z0,z1,n).tolist())
        for a in s.axles:
            for t in np.linspace(0,math.pi,13):
                v=a+math.cos(t)*s.Ra
                if z0<v<z1: z.add(float(v))
        z=sorted(z); return [v for i,v in enumerate(z) if i==0 or v-z[i-1]>1e-4]
    def cut(s,z,y):
        for a in s.axles:
            q=s.Ra**2-(z-a)**2
            if q>0: y=max(y,s.R+s.up+math.sqrt(q))
        return y
    def hull(s,p,secs,kinds={},holes={},doors={},arch=(),kind="paint",caps=(1,1),inset=.02):
        """secs: [(z,[(x,y) from the bottom edge to the top edge])]. Cells are (i,j) on the flanks, (i,'t') top, (i,'b') belly, ('f',j) and ('r',j) ends."""
        K=lambda c:kinds.get(c,kind)
        for i in range(len(secs)-1):
            (zA,A),(zB,B)=secs[i],secs[i+1]; cen=V3((0,np.mean([q[1] for q in A+B]),(zA+zB)/2))
            for j in range(len(A)-1):
                k=K((i,j))
                if k is None: continue
                for sg in(-1,1):
                    q=[(sg*A[j][0],A[j][1],zA),(sg*B[j][0],B[j][1],zB),(sg*B[j+1][0],B[j+1][1],zB),(sg*A[j+1][0],A[j+1][1],zA)]
                    n=np.cross(V3(q[2])-V3(q[0]),V3(q[3])-V3(q[1])); m=sum(map(V3,q))/4-cen; m[2]*=.2; n=n*np.sign(n@m)
                    P=p; d=doors.get((i,j))
                    if d:
                        P=d+("l" if sg<0 else "r"); c=sum(map(V3,q))/4
                        if P not in M.PARTS: part(P,(q[0][0]*.985,1.,min(zA,zB)),(0,1,0))
                        q=[tuple(V3(v)+(c-V3(v))*.004) for v in q]
                    if j in arch:
                        R=[]
                        for f in np.linspace(0,1,5):
                            r=[]
                            for z in s.arcs(q[0][2],q[1][2],5):
                                t=(z-q[0][2])/(q[1][2]-q[0][2]); a,b=lerp(V3(q[0]),V3(q[1]),t),lerp(V3(q[3]),V3(q[2]),t); y0=min(s.cut(z,a[1]),b[1]); y=lerp(y0,b[1],f); g=(y-a[1])/max(1e-6,b[1]-a[1]); r.append((lerp(a[0],b[0],g),y,z))
                            R.append(r)
                        grid(P,R,out=tuple(n),kind=k)
                    else: face(P,q,holes.get((i,j),[]),n,k,inset=inset)
            for c,j in(("t",-1),("b",0)):
                k=K((i,c)); (xa,ya),(xb,yb)=A[j],B[j]
                if k is None or max(xa,xb)<1e-3: continue
                q=[(-xa,ya,zA),(xa,ya,zA),(xb,yb,zB),(-xb,yb,zB)]; n=np.cross(V3(q[2])-V3(q[0]),V3(q[3])-V3(q[1])); n=n*np.sign(n@(sum(map(V3,q))/4-cen)); face(p,q,holes.get((i,c),[]),n,k,inset=inset)
        for e,(z,A),o in(("f",secs[0],-1),("r",secs[-1],1)):
            if not caps[0 if e=="f" else 1]: continue
            for j in range(len(A)-1):
                k=K((e,j))
                if k is None or abs(A[j+1][1]-A[j][1])<1e-4: continue
                P=doors.get((e,j),p); sh=.985 if P!=p else 1; face(P,[(-A[j][0]*sh,A[j][1],z),(A[j][0]*sh,A[j][1],z),(A[j+1][0]*sh,A[j+1][1],z),(-A[j+1][0]*sh,A[j+1][1],z)],holes.get((e,j),[]),(0,0,o),k,inset=inset)
    def lips(s,x,trim=.05,depth=.40,kind="dark",w=.06):
        """Fender lips and closed wheel wells; x(z,y) is the flank."""
        for a in s.axles:
            for sg in(-1,1):
                T=np.linspace(0,math.pi,17); y0=s.R+s.up; q=lambda t,r,d:(sg*(x(a-math.cos(t)*r,y0+math.sin(t)*r)+d),y0+math.sin(t)*r,a-math.cos(t)*r); c=x(a,y0+s.Ra)-depth
                if trim: grid("body",[[q(t,s.Ra+w,-.002) for t in T],[q(t,s.Ra+w,trim) for t in T],[q(t,s.Ra,trim) for t in T],[q(t,s.Ra,-.06) for t in T]],kind=kind,out=(sg,0,0))
                grid("body",[[q(t,s.Ra,-.02) for t in T],[(sg*c,)+q(t,s.Ra,0)[1:] for t in T]],kind="dark",out="in"); grid("body",[[(sg*c,)+q(t,s.Ra,0)[1:] for t in T],[(sg*c,y0,a)]*1*1+[(sg*c,y0,a)]*16],kind="dark",out=(sg,0,0))
    def mudguard(s,a,x0,x1,r,t0=10,t1=170,kind="dark"):
        """A separate curved guard over one wheel."""
        for sg in(-1,1):
            T=[math.radians(t) for t in np.linspace(t0,t1,12)]; q=lambda t,x,d=0:(sg*x,s.R+.02+math.sin(t)*(r+d),a-math.cos(t)*(r+d)); grid("body",[[q(t,x0) for t in T],[q(t,x1) for t in T]],kind=kind); grid("body",[[q(t,x1,-.05) for t in T],[q(t,x1) for t in T]],kind=kind,out=(sg,0,0))
    # ------------------------------------------------------------------ running gear
    def gear(s,z0,z1,y=None,w=.40,tank=True,tele=None):
        y=y or s.R+.22
        for sg in(-1,1):
            box("body",(sg*w,y,(z0+z1)/2),(.045,.085,(z1-z0)/2),"dark")
            for a in s.axles: cyl("body",(sg*w,y,a),(sg*(s.tx-s.tw),s.R+.04,a),.04,"steel",7); cyl("body",(sg*(w+.12),s.R-.06,a+.12),(sg*(w+.10),y+.20,a+.16),.034,"steel",8)
        for a in s.axles: cyl("body",(-s.tx+s.tw,s.R,a),(s.tx-s.tw,s.R,a),s.R*.13,"dark",9); M.blob("body",(.06,s.R,a),(s.R*.40,)*3,"dark",10,7)
        cyl("body",(.06,s.R+.05,s.axles[0]),(.06,s.R+.05,s.axles[-1]),.035,"steel",7); box("body",(0,y-.05,(s.axles[0]+s.axles[-1])/2-.4),(.22,.14,.34),"dark",bev=.04)
        if tank:
            z=(s.axles[0]+s.axles[1])/2 if len(s.axles)<4 else (s.axles[1]+s.axles[2])/2
            for sg in(-1,1): lathe("body",[(z-.36,.002),(z-.36,.17),(z+.36,.17),(z+.36,.002)],"dark" if sg<0 else "steel",18,"z",(sg*(w+.36),y-.12,0))
    def tyres(s,rim=.55,bolts=8): tyre_wheel(s.R,s.tw,rim,s.__dict__.get("lugs",18),bolts)
    # ------------------------------------------------------------------ inside
    def chair(s,x,y,z,k="cloth",h=.62):
        """y: where the hips are."""
        y-=.07; box("body",(x,y-.07,z),(.22,.06,.23),k,bev=.03); box("body",(x,y+h/2,z+.25),(.21,h/2,.05),k,rot((1,0,0),8),bev=.03); box("body",(x,y+h+.08,z+.30),(.11,.06,.035),k,bev=.02); 
        lo=getattr(s,"floor",None)
        if lo is None: box("body",(x,y-.24,z),(.15,.11,.15),"dark")
        elif y-.13-lo>.03: box("body",(x,(y-.13+lo)/2,z),(.15,(y-.13-lo)/2,.15),"dark")
    def office(s,x,yh,z,W,yd,zd,co=True,wheel=True,r=.20):
        """Driver's place: hips at (x,yh,z), dashboard top yd at zd."""
        s.chair(x,yh,z)
        if co: s.chair(-x,yh,z)
        prism("body",[(zd-.25,yd-.02),(zd-.02,yd),(zd+.05,yd-.05),(zd+.02,yd-.30),(zd-.25,yd-.34)],-W,W,"dark"); quad("body",(x-.18,yd-.17,zd+.052),(x+.18,yd-.17,zd+.052),(x+.18,yd-.06,zd+.055),(x-.18,yd-.06,zd+.055),"screen",(0,.2,1)); quad("body",(-.16,yd-.26,zd+.048),(.16,yd-.26,zd+.048),(.16,yd-.05,zd+.056),(-.16,yd-.05,zd+.056),"screen",(0,.2,1))
        if wheel: s.wheelat(x,yh+.27,zd+.20,r,28)
        cyl("body",(0,max(yh-.30,getattr(s,"floor",None) or -9),z-.30),(.02,yh+.05,z-.34),.012,"steel",6); M.blob("body",(.02,yh+.07,z-.34),(.028,)*3,"dark",8,6)
    def wheelat(s,x,y,z,r,tilt):
        a=math.radians(tilt); n=part("swheel",(x,y,z),(0,math.sin(a),math.cos(a))); R=rot((1,0,0),-0+tilt*0)@rot((1,0,0),-tilt); c=V3((x,y,z)); o=lambda t,q,d:tuple(c+R@V3((math.cos(t)*q,math.sin(t)*q,d)))
        grid(n,[[o(t,r+.014*math.cos(b),.014*math.sin(b)) for t in np.linspace(0,2*math.pi,21)[:-1]] for b in np.linspace(0,2*math.pi,6)],True,"dark"); box(n,tuple(c),(.045,.045,.02),"dark",R,bev=.01)
        for t in(math.pi/2,math.radians(210),math.radians(330)): cyl(n,o(t,.03,0),o(t,r,0),.011,"steel",5)
        cyl("body",tuple(c),tuple(c+R@V3((0,0,-.32))),.022,"dark",6)
    def bench(s,x,y,z0,z1,face=1):
        """Along the side: hips at y, back to the wall."""
        box("body",(x,y-.12,(z0+z1)/2),(.20,.03,(z1-z0)/2),"wood",bev=.008); box("body",(x+face*.19,y+.22,(z0+z1)/2),(.018,.16,(z1-z0)/2),"wood")
        for z in np.linspace(z0+.1,z1-.1,4): box("body",(x,y-.28,z),(.16,.13,.02),"dark")
    # ------------------------------------------------------------------ bodies
    def bed(s,z0,z1,y,w,h,slats=3,kind="paint",gate=True):
        """Load bed: floor at y, boards of height h, tail board hinged at the bottom."""
        quad("body",(-w,y,z0),(w,y,z0),(w,y,z1),(-w,y,z1),"wood",(0,1,0)); box("body",(0,y-.07,(z0+z1)/2),(w-.02,.065,(z1-z0)/2),"dark")
        for z in np.arange(z0+.2,z1,.62): box("body",(0,y-.17,z),(w-.05,.05,.04),"dark")
        hb=h/slats
        def boards(P,q0,q1,ax):
            for i in range(slats):
                c=y+hb*(i+.5)
                if ax=="x": box(P,(q0,c,(z0+z1)/2),(.022,hb/2-.008,(z1-z0)/2),kind,bev=.006)
                else: box(P,(0,c,q0),(w,hb/2-.008,.022),kind,bev=.006)
        for sg in(-1,1):
            boards("body",sg*w,0,"x")
            for z in np.linspace(z0+.05,z1-.05,max(3,int((z1-z0)/.75)+1)): box("body",(sg*(w+.026),y+h/2-.03,z),(.018,h/2+.05,.032),"dark")
        boards("body",z0,0,"z")
        if gate:
            n=part("tailgate",(0,y,z1),(1,0,0)); boards(n,z1,0,"z")
            for x in(-w*.6,0,w*.6): box(n,(x,y+h/2,z1+.026),(.032,h/2,.012),"dark")
    def tilt(s,z0,z1,y,w,top,bows=5,flap=True):
        """Canvas over hoops, open at the back."""
        P=lambda d:[(w+.03,y),(w+.02-d,top-.42),(w*.86-d,top-.13-d),(w*.52,top-.02-d),(0,top-d)]; Z=np.linspace(z0,z1,bows*2-1); sec=[P(0 if i%2==0 else .022) for i in range(len(Z))]
        for sg in(-1,1): grid("body",[[(sg*c[0],c[1],z) for c in q] for z,q in zip(Z,sec)],kind="canvas",out=(sg,.6,0))
        fr=[(sg*c[0],c[1],z0) for sg,L in((-1,sec[0]),(1,sec[0][::-1])) for c in L]; grid("body",[fr,[(0,(y+top)/2,z0)]*len(fr)],kind="canvas",out=(0,0,-1))
        for z in Z[::2]:
            q=[(c[0]-.045,c[1]-.03,z) for c in P(0)]
            for sg in(-1,1):
                for a,b in zip(q,q[1:]): cyl("body",(sg*a[0],a[1],z),(sg*b[0],b[1],z),.016,"steel",5,cap=False)
        if flap: cyl("body",(-w*.80,top-.14,z1+.03),(w*.80,top-.14,z1+.03),.065,"canvas",10); [box("body",(x,top-.14,z1+.03),(.02,.075,.075),"dark") for x in(-w*.5,w*.5)]
        for sg in(-1,1):
            for z in np.linspace(z0+.15,z1-.15,9): cyl("body",(sg*(w+.035),y+.04,z),(sg*(w+.045),y-.13,z),.007,"dark",4)
    # ------------------------------------------------------------------ fittings
    def lamp(s,x,y,z,r=.085,guard=True,sq=False,o=-1):
        p="headlight"
        if p not in M.PARTS: part(p)
        for sg in(-1,1):
            X=sg*x
            if sq: box("body",(X,y,z),(r*1.25,r*1.05,.05),"bore",bev=.0); box(p,(X,y,z+o*.052),(r*1.1,r*.88,.008),"lamp")
            else: lathe("body",[(z-o*.05,r*1.05),(z+o*.02,r*1.15),(z+o*.03,r*1.0)],"dark",18,"z",(X,y,0)); lathe(p,[(z+o*.022,r),(z+o*.045,r*.7),(z+o*.052,.002)],"lamp",18,"z",(X,y,0),(0,0,o))
            if guard:
                for d in(-.5,0,.5): cyl("body",(X+d*r,y-r*1.1,z+o*.075),(X+d*r,y+r*1.1,z+o*.075),.006,"dark",4)
                for d in(-1.1,1.1): cyl("body",(X-r*.6,y+d*r,z+o*.075),(X+r*.6,y+d*r,z+o*.075),.006,"dark",4)
    def rears(s,x,y,z,vert=False):
        if "taillight" not in M.PARTS: part("taillight")
        for sg in(-1,1):
            box("body",(sg*x,y,z),(.05 if vert else .115,.105 if vert else .05,.03),"bore",bev=.008)
            for d,k,p in((-1,"amber","body"),(.35,"redlamp","taillight")): box(p,(sg*x+(0 if vert else sg*d*-.055),y+(d*.05 if vert else 0),z+.032),(.036,.036 if d<0 else .045,.008) if vert else (.040 if d<0 else .050,.036,.008),k,bev=.004)
    def mirror(s,p,sg,x,y,z,arm=.18,h=.17,w=.085):
        cyl(p,(sg*x,y-h*.8,z),(sg*(x+arm),y-h*.7,z-.03),.012,"dark",6); cyl(p,(sg*x,y+h*.8,z),(sg*(x+arm),y+h*.7,z-.03),.012,"dark",6); box(p,(sg*(x+arm+.02),y,z-.03),(w,h,.030),"dark",bev=.012); quad(p,(sg*(x+arm+.02)-w*.85,y-h*.85,z+.002),(sg*(x+arm+.02)+w*.85,y-h*.85,z+.002),(sg*(x+arm+.02)+w*.85,y+h*.85,z+.002),(sg*(x+arm+.02)-w*.85,y+h*.85,z+.002),"mirror",(0,0,1))
    def handle(s,p,sg,x,y,z): box(p,(sg*(x+.022),y,z),(.012,.016,.08),"dark",bev=.005); [box(p,(sg*(x+.006),y,z+d),(.016,.013,.011),"dark") for d in(-.065,.065)]
    def hooks(s,x,y,z,o=-1): [box("body",(sg*x,y,z+o*.05),(.03,.05,.07),"red",bev=.01) for sg in(-1,1)]
    def can(s,x,y,z,yaw=0): R=rot((0,1,0),yaw); box("body",(x,y+.20,z),(.085,.20,.17),"can",R,bev=.03); box("body",(x,y+.42,z),(.014,.018,.09),"can",R)
    def tyre5(s,c,ax="z",o=1):
        r,w=s.R*.96,s.tw*.9; q={"z":2,"x":0,"y":1}[ax]; k=c[q]; c=list(c); c[q]=0
        lathe("body",[(k-w,r*.55),(k-w,r*.86),(k-w*.7,r),(k+w*.7,r),(k+w,r*.86),(k+w,r*.55)],"tyre",26,ax,tuple(c)); d=[0,0,0]; d[q]=o
        lathe("body",[(k+o*w*.8,r*.56),(k+o*w*.3,r*.45),(k+o*w*.45,r*.2),(k+o*w*.45,.002)],"rim",22,ax,tuple(c),tuple(d)); d[q]=-o; lathe("body",[(k-o*w*.5,r*.56),(k-o*w*.5,.002)],"dark",16,ax,tuple(c),tuple(d))
    def whip(s,x,y,z,h=1.6,lean=.18): part("whip"); cyl("whip",(x,y,z),(x,y+.10,z),.024,"dark",7); cyl("whip",(x,y+.10,z),(x,y+h,z+lean),.006,"dark",4,r2=.003)
    def stripes(s,p,x0,x1,y0,y1,z,n,kind="bore",o=-1,vert=False):
        for i in range(n):
            if vert: w=(x1-x0)/n; quad(p,(x0+w*(i+.2),y0,z),(x0+w*(i+.8),y0,z),(x0+w*(i+.8),y1,z),(x0+w*(i+.2),y1,z),kind,(0,0,o))
            else: h=(y1-y0)/n; quad(p,(x0,y0+h*(i+.2),z),(x1,y0+h*(i+.2),z),(x1,y0+h*(i+.8),z),(x0,y0+h*(i+.8),z),kind,(0,0,o))
    def steps(s,x,y0,y1,z,n=2,w=.20):
        for sg in(-1,1):
            for i in range(n): box("body",(sg*x,lerp(y0,y1,i/max(1,n-1)),z),(.06,.014,w),"dark",bev=.004)
            for d in(-w,w): cyl("body",(sg*x,y0,z+d),(sg*(x-.03),y1+.18,z+d),.012,"dark",5)
    def hatch(s,x,y,z,r=.27,open=0):
        lathe("body",[(0,r+.03),(.03,r+.03),(.03,r)],"dark",22,"y",(x,y,z)); R=rot((1,0,0),open)
        if open:
            c=V3((x,y+.03,z+r+.02)); f=lambda t,q,d:tuple(c+R@V3((math.cos(t)*q,d,math.sin(t)*q-r)))
            for d,o in((0,-1),(.03,1)): grid("body",[[f(t,r,d) for t in np.linspace(0,2*math.pi,21)[:-1]],[f(t,.002,d) for t in np.linspace(0,2*math.pi,21)[:-1]]],True,"paint",tuple(R@V3((0,o,0))))
            grid("body",[[f(t,r,d) for t in np.linspace(0,2*math.pi,21)[:-1]] for d in(0,.03)],True,"paint"); lathe("body",[(.028,r),(.026,.002)],"bore",18,"y",(x,y,z),(0,1,0))
        else: lathe("body",[(.03,r),(.055,r-.03),(.055,.002)],"paint",22,"y",(x,y,z),(0,1,0)); box("body",(x,y+.065,z),(.07,.012,.014),"steel")
    # ------------------------------------------------------------------ 12.7 mm
    def hmg(s,Y,Z,short=0.,grips=True,box_=True):
        """The gun itself; hinge at (0,Y,Z)."""
        n=part("gun",(0,Y,Z),(1,0,0)); y=Y+.025; e=1.42-short
        box(n,(0,y,Z+.05),(.058,.070,.34),"dark",bev=.018); box(n,(0,y+.082,Z-.02),(.050,.018,.16),"dark",bev=.012); cyl(n,(0,y,Z-.28),(0,y,Z-.42),.050,"dark",16); cyl(n,(0,y,Z-.40),(0,y,Z-e),.022,"steel",12,r2=.018)
        for k in range(12): z=Z-.44-k*.046; lathe(n,[(z,.022),(z-.005,.037),(z-.020,.037),(z-.025,.022)],"steel",14,"z",(0,y,0))
        lathe(n,[(Z-e+.02,.020),(Z-e,.036),(Z-e-.08,.036),(Z-e-.10,.030),(Z-e-.18,.040),(Z-e-.185,.002)],"dark",16,"z",(0,y,0)); lathe(n,[(Z-e-.187,.016),(Z-e-.188,.002)],"bore",10,"z",(0,y,0),(0,0,-1))
        if grips:
            for sg in(-1,1): cyl(n,(sg*.05,y-.02,Z+.38),(sg*.115,y-.02,Z+.45),.012,"steel",7); cyl(n,(sg*.115,y-.09,Z+.455),(sg*.115,y+.055,Z+.455),.021,"wood",10)
        if box_: box(n,(-.185,y-.06,Z-.02),(.095,.135,.165),"era",bev=.012); box(n,(-.185,y+.078,Z-.02),(.097,.010,.168),"dark"); [cyl(n,(-.10+u*.05,y+.085+.03*math.sin(u*3.14),Z-.10),(-.10+u*.05,y+.085+.03*math.sin(u*3.14),Z+.05),.0085,"brass",6) for u in np.linspace(0,1,5)]
        lathe(n,[(-.004,.050),(.004,.050),(.004,.044),(-.004,.044),(-.004,.050)],"steel",18,"z",(0,y+.21,Z-.62)); cyl(n,(0,y+.03,Z-.62),(0,y+.16,Z-.62),.007,"steel",5)
        for a in(0,90): r=math.radians(a); cyl(n,(-.045*math.cos(r),y+.21-.045*math.sin(r),Z-.62),(.045*math.cos(r),y+.21+.045*math.sin(r),Z-.62),.003,"steel",4)
        return Y,Z-e-.18
    def ring(s,y,z,Y,fwd=.62,r=.46,plates=True,h=.46):
        """A ring in the roof, the gun on its front edge, armour around the gunner."""
        n=part("mount",(0,y,z),(0,1,0)); lathe(n,[(y,r+.05),(y+.05,r+.05),(y+.05,r-.03),(y,r-.03)],"dark",32,"y",(0,0,z)); lathe("body",[(y+.004,r),(y+.004,.002)],"bore",28,"y",(0,0,z),(0,1,0))
        Z=z-fwd; box(n,(0,y+.05,z-(r+fwd)/2),(.07,.035,abs(fwd-r)/2+.09),"dark",bev=.01); cyl(n,(0,y+.05,Z),(0,Y-.05,Z),.038,"dark",12); 
        for sg in(-1,1): box(n,(sg*.078,Y-.05,Z),(.012,.11,.05),"steel"); box(n,(sg*.04,Y-.15,Z),(.05,.012,.05),"steel")
        if plates:
            C=[(.13,fwd-.02),(.50,.40),(.56,-.05),(.50,-.42)]
            for sg in(-1,1):
                for (x0,d0),(x1,d1) in zip(C,C[1:]):
                    q=[(sg*x0,y+.06,z-d0),(sg*x1,y+.06,z-d1),(sg*x1*.97,y+h,z-d1*.97),(sg*x0,y+h,z-d0*.97)]; o=(sg*(d0-d1)*1.,.05,-(x1-x0)); m=(sg*(x0+x1)/2,0,-(d0+d1)/2)
                    for w,oo in((0,m),(.02,tuple(-v for v in m))): quad(n,*[(a-sg*w*(abs(m[0])>.3),b,c+w) for a,b,c in q],"paint",oo)
                    quad(n,q[3],q[2],(q[2][0]-sg*.02,q[2][1],q[2][2]+.02),(q[3][0]-sg*.02,q[3][1],q[3][2]+.02),"dark",(0,1,0))
                    if d1<.3: u=[bil(q,a,b) for a,b in((.25,.45),(.75,.45),(.75,.85),(.25,.85))]; quad(n,*[tuple(v+V3(m)/np.linalg.norm(m)*.012) for v in u],"lens",m)
        return s.hmg(Y,Z)
    def turret(s,y,z,r=.62,h=.36,Y=None):
        """A small welded turret, crew inside."""
        Y=Y or y+h*.55; n=part("mount",(0,y,z),(0,1,0)); k=10; f=lambda R,yy:[(math.sin(a)*R,yy,z+math.cos(a)*R) for a in np.linspace(0,2*math.pi,k+1)]
        A,B,C=f(r,y),f(r*.96,y+.07),f(r*.62,y+h)
        for i in range(k):
            for P,Q in((A,B),(B,C)): m=(P[i][0]+P[i+1][0],r*.8,P[i][2]+P[i+1][2]-2*z); quad(n,P[i],P[i+1],Q[i+1],Q[i],"paint",m)
        grid(n,[C,[(0,y+h,z)]*(k+1)],kind="paint",out=(0,1,0)); lathe(n,[(y+h,.21),(y+h+.03,.21),(y+h+.04,.18),(y+h+.04,.002)],"paint",20,"y",(.10,0,z+.05),(0,1,0)); box(n,(-.24,y+h*.98,z-.18),(.07,.09,.08),"dark",bev=.015); quad(n,(-.29,y+h*.92,z-.262),(-.19,y+h*.92,z-.262),(-.19,y+h*1.15,z-.262),(-.29,y+h*1.15,z-.262),"lens",(0,0,-1))
        for i in range(3):
            for sg in(-1,1): a=(sg*(r*.72),y+h*.40,z+.02+i*.11); cyl(n,a,(a[0]+sg*.10,a[1]+.09,a[2]-.13),.038,"dark",9)
        Z=z-r*.62; g=part("gun",(0,Y,Z),(1,0,0)); cyl(g,(-.12,Y,Z),(.12,Y,Z),.10,"dark",14); cyl(g,(0,Y,Z-.05),(0,Y,Z-.45),.045,"dark",12); cyl(g,(0,Y,Z-.4),(0,Y,Z-1.45),.026,"steel",12,r2=.021); lathe(g,[(Z-1.40,.022),(Z-1.44,.045),(Z-1.60,.055),(Z-1.61,.002)],"dark",14,"z",(0,Y,0)); cyl(g,(.10,Y-.02,Z),(.10,Y-.02,Z-.55),.016,"dark",8)
        return Y,Z,Y,Z-1.60
    def remote(s,y,z,Y=None):
        """Remote weapon station: gun and sight on a post."""
        Y=Y or y+.42; n=part("mount",(0,y,z),(0,1,0)); lathe(n,[(y,.30),(y+.06,.30),(y+.08,.24),(y+.08,.002)],"dark",26,"y",(0,0,z),(0,1,0)); box(n,(0,y+.17,z+.02),(.17,.10,.19),"paint",bev=.03)
        for sg in(-1,1): box(n,(sg*.15,Y-.05,z),(.022,.17,.10),"paint",bev=.01)
        box(n,(.31,Y+.02,z+.0),(.13,.14,.17),"paint",bev=.03); quad(n,(.21,Y-.07,z-.172),(.41,Y-.07,z-.172),(.41,Y+.09,z-.172),(.21,Y+.09,z-.172),"lens",(0,0,-1)); box(n,(.31,Y+.16,z-.02),(.14,.012,.20),"dark")
        for i in range(4):
            for sg in(-1,1): cyl(n,(sg*(.17+i*.02),y+.13,z+.12+i*.05),(sg*(.32+i*.02),y+.27,z-.02+i*.05),.034,"dark",9)
        a,b=s.hmg(Y,z,.10,False); return Y,z,a,b
def paint_of(s,extra=None):
    m=[(p,t,z,w,y,h,.3,s.ink) for p,t,z,w,y,h in s.__dict__.get("marks",[])]
    return make_painter(*s.paint,cover=s.__dict__.get("cover",(.45,.85)),rim=s.__dict__.get("rim",None),marks=m,extra=extra,dust=s.__dict__.get("dust",(112,100,76)),scale=s.__dict__.get("camo",.8))
