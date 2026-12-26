import sys; sys.path.insert(0,"/tmp/rt"); from scene import *
W,H,SPP,out=int(sys.argv[1]),int(sys.argv[2]),int(sys.argv[3]),sys.argv[4]; s=Scene(); s.view((0,2.1,12),(1.4,3.2,-14),44); r=np.random.default_rng(21)
n,m=150,130; X0,Z0=-75,-112; g=cv2.resize(r.random((12,12)).astype(np.float32),(m,n),interpolation=cv2.INTER_CUBIC); xs=np.arange(n)+X0; zs=np.arange(m)+Z0; XX,ZZ=np.meshgrid(xs,zs,indexing="ij")
road=np.abs(XX-3.5-6*np.sin((ZZ-6)*.035))<5.2+1.2*np.sin(ZZ*.31); H_=np.round(np.clip((g-.42)*7,-1,5)*np.clip((np.abs(XX-2)-7)/16,0,1)+np.clip((-ZZ-70)/9,0,6)*(g>.3)).astype(int); H_[road]=0; H_=np.maximum(H_,0)
top=np.where(road,"mud",np.where(r.random((n,m))<.22,"dirt","grass")); top=np.where((r.random((n,m))<.05)&road,"gravel",top)
for cx,cz,q in((-9,-6,3.2),(11,-19,3.6),(-4,-27,4.2),(16,-6,2.4),(-20,-20,5)):                     # craters
    d=np.hypot(XX+.5-cx,ZZ+.5-cz); H_=np.where(d<q,H_-np.round((1-(d/q)**2)*2.2).astype(int),H_); top=np.where(d<q+1,"dirt",top)
wet=road|(H_<0); s.world(H_,top,x0=X0,z0=Z0,wet=wet,low=-5)
def ruin(x,z,w,d,h,mat="concrete",seed=0,keep=.62):
    q=np.random.default_rng(seed); hh=lambda i:int(np.clip(h*(.45+.55*keep_[i%len(keep_)]),2,h)); keep_=np.clip(np.cumsum(q.normal(0,.28,64))*.4+.6,0,1); i=0
    for a,b,e in([(x+k,z,0) for k in range(w)]+[(x+w-1,z+k,1) for k in range(1,d)]+[(x+w-1-k,z+d-1,2) for k in range(1,w)]+[(x,z+d-1-k,3) for k in range(1,d-1)]):
        i+=1; t=hh(i); k=(a-x) if e in(0,2) else (b-z)
        for y in range(t):
            if (y%4 in(1,2)) and (k%4 in(1,2)): continue
            if y>t-3 and q.random()<.3: continue
            s.cube(a,y,b,mat if q.random()<.93 else "stone")
    for y in range(4,int(h*.8),4):
        f=cv2.resize(q.random((4,4)).astype(np.float32),(d-2,w-2),interpolation=cv2.INTER_CUBIC)
        for a in range(w-2):
            for b in range(d-2):
                edge=min(a,b,w-3-a,d-3-b)
                if f[a,b]+.5*(edge<2)-y/h*.5>.38: s.slab((x+1+a,y-.5,z+1+b),(x+2+a,y,z+2+b),"slab")
    for _ in range(w*2): a,b=x+q.integers(-3,w+3),z+q.integers(-3,d+3); s.slab((a,0,b),(a+1,q.choice([.5,1]),b+1),q.choice([mat,"stone","gravel"]))
ruin(-31,-34,13,10,17,"concrete",3); ruin(-48,-52,14,12,22,"brick",4); ruin(17,-46,12,10,15,"brick",6); ruin(33,-60,16,12,21,"concrete",7); ruin(-20,-66,12,10,14,"concrete",9); ruin(-6,-84,14,9,12,"brick",12)
def hedgehog(x,z,a):
    for u,v in(((1,1,.2),0),((-1,1,.35),1),((.1,1,-1),2)):
        d=np.array(u,float); d/=np.linalg.norm(d); c=np.array((x,.95,z)); p=np.cross(d,(0,1,0)); p/=np.linalg.norm(p); q=np.cross(d,p); L_=1.35; k=.11
        for sg,ax,bx in((1,p,q),(-1,p,q),(1,q,p),(-1,q,p)): s.quad(c-d*L_+ax*k*sg-bx*k,d*2*L_,bx*2*k,"beam",[(0,0),(1,0),(1,.08),(0,.08)])
hedgehog(-7.4,1.5,0); hedgehog(-10.2,-1.6,1); hedgehog(-5.2,-9,1); hedgehog(13.4,-3.2,2)
s.machine("t90m",(5.0,0,-1.2),yaw=180-16); s.machine("t72b3",(-1.2,0,-23),yaw=180+20); s.machine("leopard2a7",(9.0,0,-40),yaw=180-30); s.machine("humvee",(-14.5,0,-13),yaw=180+58)
s.machine("mi28",(-10.5,9.6,-26),yaw=180+22,pitch=-7,roll=5); s.machine("mi8",(13,17.5,-62),yaw=180-12,pitch=-6)
s.clouds(y=105,seed=5,n=60)
s.fire(-26,8,-28,7,2.2,2.8,14); s.fire(-24,0,-24,5,1.6,2.2,14,3); s.fire(23,0,-37,6,1.8,2.4,14,4); s.fire(-40,12,-46,6,2.4,3.2,14,5)
s.smoke(-26,10,-29,34,1.5,3.4,(.55,0,-.1),seed=1); s.smoke(23,2,-38,30,1.4,2.8,(.5,0,-.1),seed=2); s.smoke(-40,15,-47,34,1.7,4,(.6,0,-.1),seed=3); s.smoke(44,14,-70,34,2.0,5,(.65,0,0),seed=4)
s.render(out,W,H,SPP,sun=((-.42,.135,-1),(13,6.6,2.7),.012),sky=((1.35,.60,.24),(.20,.21,.34)),fog=(.0034,2,150,(.95,.44,.19)),wet=.40,expo=1.05)
