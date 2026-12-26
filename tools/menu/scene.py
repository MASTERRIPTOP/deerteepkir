"""A scene for rt.c: machines of the mod in a world of blocks."""
import numpy as np, ctypes, math, cv2, os, time
L=ctypes.CDLL("/tmp/rt/rt.so"); c_=lambda a:np.ascontiguousarray(a).ctypes.data_as(ctypes.c_void_p); rng=np.random.default_rng(11)
D,GLASS,COAT,WET,CUT,VEIL,GLOSS=range(7)
def noise(h,w,base,k=.10,coarse=.05,cell=4):
    a=np.ones((h,w,1))*np.array(base,float); n=(rng.random((h,w,1))-.5)*2*k; m=(np.kron(rng.random((h//cell+1,w//cell+1)),np.ones((cell,cell)))[:h,:w,None]-.5)*2*coarse; q=1+n+m; q=np.round(q*24)/24; return np.clip(a*q,0,255)
def rgba(a,al=255): return np.dstack([np.clip(a,0,255),np.full(a.shape[:2],al)]).astype(np.uint8)
class Scene:
    def __init__(s): s.P=[];s.U=[];s.T=[];s.F=[];s.E=[];s.tx=[];s.L=[];s.name={}; s.blocks()
    def tex(s,a,n=None):
        s.tx.append(np.ascontiguousarray(a)); 
        if n: s.name[n]=len(s.tx)-1
        return len(s.tx)-1
    def blocks(s):
        B=64
        g=noise(B,B,(94,120,62),.12,.07); s.tex(rgba(g),"grass"); d=noise(B,B,(116,90,68),.13,.07); s.tex(rgba(d),"dirt"); q=d.copy()
        for i in range(4):
            lip=3+rng.integers(0,3,B); 
            for x in range(B): q[i*16:i*16+lip[x],x]=g[:lip[x],x]
        s.tex(rgba(q),"grass_side"); s.tex(rgba(noise(B,B,(82,66,54),.15,.10)),"mud"); s.tex(rgba(noise(B,B,(122,120,116),.09,.07)),"stone"); s.tex(rgba(noise(B,B,(112,106,98),.20,.10,2)),"gravel"); s.tex(rgba(noise(B,B,(214,200,152),.06,.04)),"sand")
        a=noise(B,B,(62,64,68),.10,.05); s.tex(rgba(a),"asphalt"); a=noise(B,B,(150,148,142),.05,.04); a[::16]*=.80; a[:,::16]*=.80; s.tex(rgba(a),"slab"); a=noise(B,B,(104,106,108),.07,.05); a[::16]*=.72; a[:,::16]*=.72; s.tex(rgba(a),"apron")
        a=noise(B,B,(148,144,136),.07,.06)
        for _ in range(26): 
            x,y=rng.integers(0,B,2)
            for k in range(rng.integers(3,9)): a[y%B,x%B]*=.62; x+=rng.integers(-1,2); y+=rng.integers(0,2)
        s.tex(rgba(a),"concrete")
        a=noise(B,B,(126,130,132),.04,.03); w=np.array([1.12,1.05,.86,.72])[np.arange(B)%4]; a*=w[None,:,None]; a[::16]*=.8; r=noise(B,B,(132,96,72),.10,.12)*w[None,:,None]; m=np.kron(rng.random((16,16)),np.ones((4,4)))<.07; m&=rng.random((B,B))<.8; a[m]=r[m]; s.tex(rgba(a),"iron")
        a=noise(B,B,(72,76,80),.05,.04); a[::16]*=.7; a[8::16]*=.85; s.tex(rgba(a),"beam"); a=noise(B,B,(150,74,54),.08,.07); a[::4]=(168,160,150)
        for y in range(0,B,4): a[y:y+4,(0 if (y//4)%2 else 4)::8]=(168,160,150)
        s.tex(rgba(a),"brick"); a=noise(B,B,(162,124,74),.06,.05); a[::4]*=.72; s.tex(rgba(a),"planks"); a=noise(B,B,(70,82,54),.06,.05); a[:2]*=.7; a[-2:]*=.7; a[:, :2]*=.7; a[:, -2:]*=.7; s.tex(rgba(a),"crate")
        s.tex(np.full((4,4,4),255,np.uint8),"white"); a=np.zeros((B,B,3)); a[:]=(255,250,240); s.tex(rgba(a),"lamp"); a=noise(B,B,(232,196,60),.08,.05); s.tex(rgba(a),"yellow"); s.tex(rgba(noise(B,B,(226,226,222),.05,.04)),"paint"); s.tex(rgba(noise(B,B,(40,56,72),.05,.05)),"window")
        s.tex(rgba(noise(B,B,(255,255,255),.0,.0)),"cloud"); s.tex(rgba(noise(B,B,(70,110,48),.20,.12,2)),"leaves"); s.tex(rgba(noise(B,B,(92,72,48),.12,.08)),"log")
        for i in range(4):                                                       # puffs of smoke, square pixels, strength in steps
            n=24; yy,xx=np.mgrid[:n,:n]-(n-1)/2; r_=np.hypot(xx,yy)/(n/2)+(cv2.resize(rng.random((6,6)).astype(np.float32),(n,n))-.5)*.7; al=np.clip((1-r_)*2.4,0,1); al=np.round(al*4)/4*.78; g_=60+50*cv2.resize(rng.random((5,5)).astype(np.float32),(n,n)); s.tex(np.dstack([g_,g_*.96,g_*.92,al*255]).astype(np.uint8),"smoke%d"%i)
        for i in range(3):
            n=16; yy,xx=np.mgrid[:n,:n]; h=1-(yy+.5)/n; w=np.abs(xx-(n-1)/2)/(n/2); k=(1-w*1.15)*1.25-h*.95+(rng.random((n,n))-.5)*.35; al=(k>0)*255; c=np.where(k[...,None]>.62,(255,238,150),np.where(k[...,None]>.34,(255,176,56),(236,92,24))); s.tex(np.dstack([c,al]).astype(np.uint8),"fire%d"%i)
    def add(s,P,U,t,f=D,e=0.):
        P=np.asarray(P,np.float32).reshape(-1,3,3); n=len(P); s.P.append(P); s.U.append(np.asarray(U,np.float32).reshape(-1,3,2)); s.T.append(np.full(n,t if not isinstance(t,str) else s.name[t],np.int32)); s.F.append(np.full(n,f,np.uint8) if np.isscalar(f) else np.asarray(f,np.uint8)); s.E.append(np.full(n,e,np.float32))
    def quad(s,o,a,b,t,uv=None,f=D,e=0.,tint=None):
        o,a,b=[np.array(q,float) for q in(o,a,b)]; c=np.array([o,o+a,o+a+b,o+b]); u=np.array(uv if uv is not None else [(0,1),(1,1),(1,0),(0,0)],float); s.add([[c[0],c[1],c[2]],[c[0],c[2],c[3]]],[[u[0],u[1],u[2]],[u[0],u[2],u[3]]],t,f,e)
    def slab(s,lo,hi,t,f=D,e=0.,top=None,sides=None,skip=()):
        """A box of any size; the picture runs on at 16 pixels to a block."""
        (x0,y0,z0),(x1,y1,z1)=lo,hi; K=4.; r=rng.integers(0,4,2)/4.
        def q(o,a,b,la,lb,t_,ua,ub): u0,v0=ua/K+r[0],ub/K+r[1]; s.quad(o,a,b,t_,[(u0,v0),(u0+la/K,v0),(u0+la/K,v0+lb/K),(u0,v0+lb/K)],f,e)
        X,Y,Z=x1-x0,y1-y0,z1-z0; S=sides or t
        if "t" not in skip: q((x0,y1,z0),(X,0,0),(0,0,Z),X,Z,top or t,x0,z0)
        if "b" not in skip: q((x0,y0,z0),(X,0,0),(0,0,Z),X,Z,t,x0,z0)
        if "n" not in skip: q((x0,y1,z0),(X,0,0),(0,-Y,0),X,Y,S,x0,-y1)
        if "s" not in skip: q((x0,y1,z1),(X,0,0),(0,-Y,0),X,Y,S,x0,-y1)
        if "w" not in skip: q((x0,y1,z0),(0,0,Z),(0,-Y,0),Z,Y,S,z0,-y1)
        if "e" not in skip: q((x1,y1,z0),(0,0,Z),(0,-Y,0),Z,Y,S,z0,-y1)
    def lamp(s,o,a,b,col,k):
        """A shining plate: seen as white, lights in the direction a x b."""
        o,a,b=[np.array(q,float) for q in(o,a,b)]; n=np.cross(a,b); ar=np.linalg.norm(n); n/=ar; col=np.array(col,float)*k; w=(col@(.3,.59,.11))*ar; s.L.append(np.concatenate([o,a,b,n,col,[w+(s.L[-1][15] if s.L else 0)]])); t=s.tex(np.full((2,2,4),255,np.uint8)); s.tx[t][...,:3]=np.clip(255*(np.array(col)/max(col))**(1/2.2),0,255); s.quad(o,a,b,t,f=D,e=max(col))
    def machine(s,key,pos,yaw=0,pitch=0,roll=0,hide=(),turn={},coat=True,drop=0.):
        z=np.load("/tmp/rt/%s.npz"%key); P,U,G,T,nm=z["P"].astype(float),z["U"],z["G"],z["tex"],z["names"]; keep=~np.isin(nm,list(hide)); 
        for part,(piv,deg) in turn.items():
            m=np.isin(nm,part if isinstance(part,tuple) else (part,)); a=math.radians(deg); c,q=math.cos(a),math.sin(a); R=np.array([[c,0,q],[0,1,0],[-q,0,c]]); P[m]=(P[m]-piv)@R.T+piv
        y,p,r=[math.radians(v) for v in(yaw,pitch,roll)]; Ry=np.array([[math.cos(y),0,math.sin(y)],[0,1,0],[-math.sin(y),0,math.cos(y)]]); Rx=np.array([[1,0,0],[0,math.cos(p),-math.sin(p)],[0,math.sin(p),math.cos(p)]]); Rz=np.array([[math.cos(r),-math.sin(r),0],[math.sin(r),math.cos(r),0],[0,0,1]]); P=P@(Ry@Rx@Rz).T+np.array(pos,float)-(0,drop,0); s.add(P[keep],U[keep],s.tex(T),np.where(G[keep],GLASS,COAT if coat else D)); return s
    def world(s,H,top,under="dirt",x0=0,z0=0,wet=None,low=-4):
        """A ground of blocks: H heights, top names per column."""
        n,m=H.shape
        for i in range(n):
            for j in range(m):
                y=float(H[i,j]); x,z=x0+i,z0+j; t=top[i,j]; w=wet is not None and wet[i,j]; K=4.; u,v=(x%4)/K,(z%4)/K
                s.quad((x,y,z),(1,0,0),(0,0,1),t,[(u,v),(u+.25,v),(u+.25,v+.25),(u,v+.25)],WET if w else D)
                for dx,dz in((1,0),(-1,0),(0,1),(0,-1)):
                    a,b=i+dx,j+dz; h=H[a,b] if 0<=a<n and 0<=b<m else low
                    for k in range(int(h),int(y)):
                        side="grass_side" if t=="grass" and k==int(y)-1 else under if t in("grass","mud") else t; U_=[(0,.25*(k%4)),(.25,.25*(k%4)),(.25,.25*(k%4)+.25),(0,.25*(k%4)+.25)]; yy=k+1
                        if dx: X=x+(dx>0); s.quad((X,yy,z),(0,0,1),(0,-1,0),side,U_)
                        else: Z=z+(dz>0); s.quad((x,yy,Z),(1,0,0),(0,-1,0),side,U_)
    def cube(s,x,y,z,t,**k): s.slab((x,y,z),(x+1,y+1,z+1),t,**k)
    def smoke(s,x,y,z,n=26,rise=1.1,w=2.2,wind=(.35,0,.1),glow=0,seed=1,dark=1.):
        r=np.random.default_rng(seed)
        for i in range(n):
            k=i/n; q=w*(.5+1.9*k)*r.uniform(.8,1.2); c=np.array((x,y,z))+np.array((r.normal(0,.35*(1+3*k)),i*rise,r.normal(0,.35*(1+3*k))))+np.array(wind)*i*(1+k*1.5); s.board(c,q,q,"smoke%d"%r.integers(0,4))
    def fire(s,x,y,z,n=5,w=1.3,h=1.9,e=9.,seed=2):
        r=np.random.default_rng(seed)
        for i in range(n): a=r.uniform(0,3.14); d=np.array((math.cos(a),0,math.sin(a)))*w; o=np.array((x+r.normal(0,.5),y,z+r.normal(0,.5)))-d/2; s.quad(o,d,(0,h*r.uniform(.6,1.2),0),"fire%d"%r.integers(0,3),[(0,1),(1,1),(1,0),(0,0)],CUT,e)
    def board(s,c,w,h,t,f=VEIL,e=0.):
        d=np.array(c)-s.cam; d[1]=0; d/=np.linalg.norm(d); r=np.array((-d[2],0,d[0])); s.quad(np.array(c)-r*w/2-(0,h/2,0),r*w,(0,h,0),t,[(0,1),(1,1),(1,0),(0,0)],f,e)
    def view(s,cam,look,fov): s.cam=np.array(cam,float); s.look=np.array(look,float); s.fov=fov
    def clouds(s,y=95,n=70,span=420,seed=4,col=1.,far=-420):
        r=np.random.default_rng(seed); g=cv2.resize(r.random((14,14)).astype(np.float32),(n,n),interpolation=cv2.INTER_CUBIC)+.35*r.random((n,n)); th=np.quantile(g,.72); q=span*2/n
        for i in range(n):
            for j in range(n):
                if g[i,j]>th: x,z=s.cam[0]-span+i*q,s.cam[2]+far-span+j*q+span*.9; s.slab((x,y,z),(x+q,y+4.5,z+q),"cloud")
    def render(s,out,W=1920,H=864,spp=64,sun=((.2,.12,-1),(9,5.2,2.6),.012),sky=((1.1,.55,.25),(.16,.22,.40)),fog=(.004,3,160,(1.,.55,.3)),wet=.5,aper=0.,focus=12.,expo=1.,den=1.,post=None):
        t0=time.time(); P=np.concatenate(s.P); U=np.concatenate(s.U); T=np.concatenate(s.T); F=np.concatenate(s.F); E=np.concatenate(s.E); off=np.cumsum([0]+[t.size for t in s.tx[:-1]]).astype(np.int64); TD=np.concatenate([t.reshape(-1) for t in s.tx]); tw=np.array([t.shape[1] for t in s.tx],np.int32); th=np.array([t.shape[0] for t in s.tx],np.int32); LG=np.array(s.L,np.float32) if s.L else np.zeros((1,16),np.float32)
        f=s.look-s.cam; f/=np.linalg.norm(f); r=np.cross(f,(0,1,0)); r/=np.linalg.norm(r); u=np.cross(r,f); k=math.tan(math.radians(s.fov)/2); g=np.array([*s.cam,*f,*(r*k*W/H),*(u*k),*sun[0],*sun[1],sun[2],*sky[0],*sky[1],fog[0],fog[1],fog[2],wet,aper,focus],np.float32)
        z=lambda c:np.zeros((H,W,c),np.float32); oc,oa,on,oz,os_,oh=z(3),z(3),z(3),np.zeros((H,W),np.float32),z(3),z(3); L.render(len(P),c_(P),c_(U),c_(T),c_(F),c_(E),c_(TD),c_(off),c_(tw),c_(th),c_(LG),len(s.L),c_(g),W,H,spp,2,*[a.ctypes.data_as(ctypes.c_void_p) for a in(oc,oa,on,oz,os_,oh)]); t1=time.time()
        for a in(oc,oa,on,oz,os_,oh):
            m=(a.view(np.uint32)&0x7f800000)==0x7f800000; bad=int(m.sum()); a[m]=0; bad and print('broken',bad)
        def smooth(c,n,it,sl):
            a=np.ascontiguousarray(c)
            for i in range(it): b=np.zeros_like(a); L.atrous(W,H,c_(a),c_(n),c_(oz),b.ctypes.data_as(ctypes.c_void_p),1<<i,ctypes.c_float(sl)); a=b
            return a
        ir=smooth(oc/(oa+.01),on,4,2.2*den) if den else oc/(oa+.01); sp=smooth(os_,on,3,1.1*den) if den else os_; hz=smooth(oh,np.zeros_like(on),6,9.) if den else oh; hz=cv2.GaussianBlur(hz,(0,0),3)
        c=ir*(oa+.01)+sp; ex=np.exp(-fog[0]*np.minimum(oz,1200))[...,None]; ex=np.where(oz[...,None]>9e4,1,ex); c=c*ex+np.array(fog[3])*(1-ex)+hz
        c=c*expo; b=np.maximum(c-1.1,0); bl=sum(cv2.GaussianBlur(b,(0,0),q)*w for q,w in((4,.30),(14,.22),(44,.16))); c=c+bl; yy,xx=np.mgrid[:H,:W]; v=1-.30*np.clip(((xx/W-.5)*1.7)**2+((yy/H-.5)*1.5)**2,0,1); c*=v[...,None]
        if post is not None: c=post(c)
        a=c*(2.51*c+.03)/(c*(2.43*c+.59)+.14); a=np.clip(a,0,1)**(1/2.2); a=np.clip(a*255+np.random.default_rng(1).normal(0,1.1,a.shape[:2])[...,None],0,255).astype(np.uint8); cv2.imwrite(out,a[...,::-1]); print(out,len(P),"triangles, %.0f s of rays, %.0f s after"%(t1-t0,time.time()-t1))
