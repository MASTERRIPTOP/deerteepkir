"""Preview with the vanilla entity lighting formula and moving parts posed like the renderer does."""
import json,math,os,ctypes,sys,shrink
import numpy as np
KEY=os.environ.get("JET","su57")
from PIL import Image
H=os.path.dirname(os.path.abspath(__file__)); A=os.path.join(H,"..","src/main/resources/assets/monolith_f35b")
if not os.path.isdir(A): A="/home/claude/monolith_f35b/src/main/resources/assets/monolith_f35b"
if not os.path.exists(H+"/librast.so"): os.system("gcc -O3 -ffast-math -shared -fPIC %s/rast.c -o %s/librast.so -lm"%(H,H))
lib=ctypes.CDLL(H+"/librast.so"); tex=np.ascontiguousarray(np.array(shrink.load(A+"/textures/entity/"+KEY+"_mesh.skin")))
meta=json.load(open(A+"/meshes/"+KEY+"_parts.json"))["parts"]; V,T,N,F=[],[],[],{}
for l in open(A+"/meshes/"+KEY+".obj"):
    q=l.split()
    if q[0]=="v":V.append(list(map(float,q[1:])))
    elif q[0]=="vt":T.append(list(map(float,q[1:])))
    elif q[0]=="vn":N.append(list(map(float,q[1:])))
    elif q[0]=="g":g=q[1];F.setdefault(g,[])
    elif q[0]=="f":F[g].append([tuple(int(i)-1 for i in k.split("/")) for k in q[1:]])
for g in [g for g in F if g.endswith("~")]:                                # what is drawn from afar; AFAR=1 shows it
    q=F.pop(g)
    if os.environ.get("AFAR"): F[g[:-1]]=q
V,T,N=map(np.array,(V,T,N)); IX={}
for g in F: F[g]=[[IX.setdefault(k,len(IX)) for k in f] for f in F[g]]          # one index for place, picture and normal
K_=np.array(list(IX)); V,T,N=V[K_[:,0]],T[K_[:,1]],N[K_[:,2]]
CHAIN={"nozzle2":("nozzle1",),"nozzle3":("nozzle1","nozzle2"),"flame":("nozzle1","nozzle2","nozzle3")}
def rod(ax,d):
    a=np.array(ax);c,s=math.cos(math.radians(d)),math.sin(math.radians(d));K=np.array([[0,-a[2],a[1]],[a[2],0,-a[0]],[-a[1],a[0],0]]);return np.eye(3)+s*K+(1-c)*K@K
def view(yaw,pitch,WW,HH,gear=True,pose={},ab=False,bg=(172,188,206),zoom=1,cen=None,ss=2):
    W,Hh=WW*ss,HH*ss; P,NN,UV,AL=[],[],[],[]
    pose=dict(pose)
    if gear:
        for s,d in((1,"l"),(-1,"r")): pose["noseDoor_"+d]=-88*s; pose["mainDoor_"+d]=-85*s
    for g in sorted(F,key=lambda k:"@glass" in k):
        b=g.split("@")[0]
        if b.startswith("flame") and not ab: continue
        if not gear and KEY!="an124" and (b.startswith("gear") or b.startswith("wheel")): continue
        q=np.array(F[g]); v,n=V,N;todo=[]
        for par in CHAIN.get(b,()):                       # parents first, exactly like the renderer
            if par in pose: R=rod(meta[par]["axis"],pose[par]);p=np.array(meta[par]["pivot"]);todo.append((R,p))
        if b in pose: R=rod(meta[g]["axis"],pose[b]);todo.append((R,np.array(meta[g]["pivot"])))
        for R,p in todo[::-1]: v=(v-p)@R.T+p;n=n@R.T
        t=np.concatenate([q[:,[0,1,2]],q[:,[0,2,3]]]); P.append(v[t]);NN.append(n[t]);UV.append(T[t]);AL.append(np.full(len(t),"@glass" in g,np.uint8))
    P,NN,UV,AL=map(np.concatenate,(P,NN,UV,AL))
    y,p=math.radians(yaw),math.radians(pitch); f=np.array((math.sin(y)*math.cos(p),-math.sin(p),math.cos(y)*math.cos(p)))   # look direction
    r=np.cross(f,(0,1,0)) if abs(p)<1.55 else np.array((1.,0,0)); r=r/np.linalg.norm(r); u=np.cross(r,f)
    X,Y,Z=P@r,P@u,P@f; mn=(X.min(),Y.min());mx=(X.max(),Y.max()); s=min(W*.95/(mx[0]-mn[0]),Hh*.93/(mx[1]-mn[1]))*zoom
    cx,cy=((mn[0]+mx[0])/2,(mn[1]+mx[1])/2) if cen is None else (np.array(cen)@r,np.array(cen)@u)
    S=np.stack([(X-cx)*s+W/2,Hh/2-(Y-cy)*s,Z],2).astype(np.float32); img=np.ones((Hh,W,3),np.float32)*np.array(bg,np.float32); zb=np.full((Hh,W),1e9,np.float32)
    c=lambda a:np.ascontiguousarray(a).ctypes.data_as(ctypes.c_void_p); arr=[np.ascontiguousarray(a) for a in(S,NN.astype(np.float32),UV.astype(np.float32),AL)]
    lib.rast(len(S),*[a.ctypes.data_as(ctypes.c_void_p) for a in arr],W,Hh,c(tex),tex.shape[0],img.ctypes.data_as(ctypes.c_void_p),zb.ctypes.data_as(ctypes.c_void_p))
    return Image.fromarray(np.uint8(np.clip(img,0,255))).resize((WW,HH),Image.BOX)
def sheet(path,ims,w):
    y=0;o=Image.new("RGB",(w,sum(max(i.height for i in r) for r in ims)))
    for r in ims:
        x=0
        for i in r:o.paste(i,(x,y));x+=i.width
        y+=max(i.height for i in r)
    o.save(path)
HOVER={"fanDoor":66,"auxDoor_l":70,"auxDoor_r":-70,"fanExit_l":-80,"fanExit_r":80,"nozzle1":30,"nozzle2":30,"nozzle3":30,"rollpost_l":80,"rollpost_r":-80,"flap_l":20,"flap_r":20}
if __name__=="__main__" and KEY=="f35b":
    sheet(sys.argv[1],[[view(-38,20,1200,620,pose=HOVER)],[view(145,-22,1200,600,pose=HOVER)],[view(215,18,1200,600,gear=False)],[view(180,89.9,600,800,gear=False),view(180,-89.9,600,800,gear=False)],[view(90,0,1200,390)],[view(180,2,600,330),view(0,2,600,330)]],1200)
    if len(sys.argv)>2: sheet(sys.argv[2],[[view(-60,8,1000,700,gear=False,zoom=5,cen=(0,1.8,-6.5))],[view(150,-10,1000,700,pose=HOVER,zoom=2.2,cen=(0,1.6,5))],[view(-40,30,1000,700,pose={**HOVER,"canopy":-50},zoom=2.2,cen=(0,2.2,-2.5))]],1000)
elif __name__=="__main__":
    out=sys.argv[1] if len(sys.argv)>1 else "/tmp/su57_new.png"
    sheet(out,[[view(215+0,16,1200,600)],[view(180,89.9,600,800,gear=False),view(180,-89.9,600,800,gear=False)],[view(90,0,1200,340)],[view(180,2,600,330),view(0,2,600,330)],[view(38,22,1200,600,gear=False,ab=True)]],1200)
