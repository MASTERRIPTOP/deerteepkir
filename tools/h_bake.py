# -*- coding: utf-8 -*-
"""Life for a skin: corners that light does not reach, dust and mud from below, runs of dirt, paint worn off the edges.
python3 h_bake.py <style> <id> [id ...]    styles: army civil plane ship work old
The clean skin is kept in $RAW (/tmp/raw), so that it can be done again and again."""
import sys,os,json,ctypes,subprocess,time
import numpy as np, cv2
from PIL import Image
H=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,H)
import shrink
A=os.path.normpath(os.path.join(H,"../src/main/resources/assets/monolith_f35b")); RAW=os.environ.get("RAW","/tmp/raw"); os.makedirs(RAW,exist_ok=True)
SO="/tmp/bake.so"
if not os.path.exists(SO) or os.path.getmtime(SO)<os.path.getmtime(H+"/bake.c"): subprocess.check_call(["gcc","-O3","-march=native","-ffast-math","-shared","-fPIC","-o",SO,H+"/bake.c","-lpthread","-lm"])
L=ctypes.CDLL(SO); ptr=lambda a:a.ctypes.data_as(ctypes.c_void_p); F=ctypes.c_float
ALONE={"tool","bucket","reel","wheelr","arm0","arm1","arm2","tele1","tele2","hook","cable","span0","span1","road","idler","sprocket","roller","link","cap","missile","swheelx","blade","disc","tdisc","trotor","hub","wheel","wheel2","rwheel","fwheel","shin","thigh"}
WHEELS={"wheel","wheelr","wheel2","rwheel","fwheel"}
#            ao  dust colour      dust  mud  runs wear chip colour     along
STYLE=dict(army=(.86,(128,112,84),.42,.60,.42,.85,(136,132,120),0),work=(.86,(134,116,88),.46,.62,.40,.95,(128,122,112),0),civil=(.80,(112,104,92),.16,.26,.14,.16,(176,178,180),0),clean=(.80,(112,104,92),.09,.14,.06,.06,(190,192,194),0),
 old=(.86,(120,100,74),.40,.52,.48,1.0,(120,108,96),0),plane=(.72,(74,70,64),.20,.10,.42,.55,(150,152,152),1),ship=(.80,(96,84,72),.20,.0,.55,.40,(150,140,130),0))
NOT=("glass","clear","armg","lamp","led","led2","amber","redlamp","redbeam","bluebeam","screen","reflect","mirror","mirr","window","lens","sign")
SOFT=("rubber","tyre","cloth","leather","seat","canvas","net","wood","teak","cushion")
def load(key):
    V=[];T=[];N=[];G={};g="mesh"
    for l in open(A+"/meshes/%s.obj"%key):
        if l[:2]=="v ": V.append(l[2:].split())
        elif l[:3]=="vt ": T.append(l[3:].split())
        elif l[:3]=="vn ": N.append(l[3:].split())
        elif l[:2]=="g ": g=l[2:].strip()
        elif l[:2]=="f ": G.setdefault(g,[]).append([q.split("/") for q in l[2:].split()])
    V,T,N=[np.array(q,np.float32) for q in (V,T,N)]; R={}
    for g,F_ in G.items():
        if g.endswith("~"): continue                                          # what is drawn from afar
        L_=[]
        for f in F_: L_+=[(f[0],f[i],f[i+1]) for i in range(1,len(f)-1)]
        I=np.array(L_,int)-1; R[g]=np.concatenate([T[I[...,1]]*np.array((1,-1),np.float32)+np.array((0,1),np.float32),V[I[...,0]],N[I[...,2]]],-1).astype(np.float32)      # n, 3, (u v x y z nx ny nz)
    return R
# how much a surface shines (0..1) and of what sort it is: 0 plain, 1 metal, 2 paint under lacquer. It travels in the alpha of the opaque places, see machine.fsh
SHINE=dict(chrome=(.97,1),chromep=(.9,1),reflect=(.97,1),mirror=(1.,1),mirr=(1.,1),alloy=(.70,1),steel=(.42,1),disc=(.55,1),gold=(.72,1),brass=(.72,1),rimc=(.62,1),lampback=(.75,1),steelrim=(.38,0),bucketp=(.35,1),worn=(.38,1),cap=(.6,1),burnt=(.45,1),chrome2=(.95,1),rimw=(.55,1),
 rubber=(.10,0),tyre=(.10,0),wall=(.13,0),road=(.09,0),mud=(.05,0),slick=(.2,0),black=(.30,0),plastic=(.34,0),dark=(.26,0),trim=(.20,0),leather=(.36,0),seat=(.04,0),seatc=(.18,0),cloth=(.03,0),canvas=(.03,0),carpet=(.02,0),lining=(.05,0),liner=(.05,0),liner2=(.08,0),belt=(.1,0),under=(.05,0),well=(.04,0),soot=(.02,0),bore=(.05,0),mesh=(.12,0),wood=(.18,0),crate=(.12,0),grain=(.05,0),net=(.02,0),
 lamp=(.92,0),led=(.9,0),led2=(.9,0),lens=(.92,0),clearred=(.95,0),redlamp=(.92,0),redback=(.92,0),amber=(.92,0),number=(.5,0),clocks=(.9,0),nav=(.92,0),led_=(.8,0),glassd=(.97,0),screen=(.92,0),caliper=(.5,0),carbon=(.75,2),solar=(.92,0),sign=(.35,0),bluebeam=(.9,0),redbeam=(.9,0),adr=(.4,0),haz=(.4,0),chev=(.4,0),chevr=(.4,0),chevz=(.4,0))
COAT=dict(army=(.20,0),work=(.44,0),old=(.46,2),civil=(.94,2),clean=(.97,2),plane=(.30,0),ship=(.26,0))
def noise(X,Y,Z,s,seed=0):
    """Smooth value noise in space, -1..1."""
    r=np.random.default_rng(seed); t=r.random((64,64,64),dtype=np.float32)*2-1; p=[np.asarray(q,np.float32)*s+37.3*(i+1) for i,q in enumerate((X,Y,Z))]; i=[np.floor(q).astype(np.int32) for q in p]; f=[q-j for q,j in zip(p,i)]; f=[q*q*(3-2*q) for q in f]; o=0
    for a in(0,1):
        for b in(0,1):
            for c in(0,1): o=o+t[(i[0]+a)&63,(i[1]+b)&63,(i[2]+c)&63]*(f[0] if a else 1-f[0])*(f[1] if b else 1-f[1])*(f[2] if c else 1-f[2])
    return o
def bake(key,style="army",half=2,rays=36,**over):
    t0=time.time(); ao_k,dust,k_dust,k_mud,k_run,k_wear,chip,flow=STYLE[style]; sk=A+"/textures/entity/%s_mesh.skin"%key; raw=RAW+"/%s.npy"%key; info=RAW+"/%s.json"%key
    if os.path.exists(raw): img=np.load(raw)
    else: img=np.array(shrink.load(sk)); np.save(raw,img)
    m=(img[...,0]==255)&(img[...,1]==0)&(img[...,2]==255); img[m]=(30,40,48,0)             # the windows of a flight deck are holes, see airlib.HOLE
    S=img.shape[0]; W=S//half; R=load(key); out=np.zeros((W,W,7),np.float32); allp=np.concatenate([q[...,2:5].reshape(-1,3) for g,q in R.items() if g.split("@")[0] not in ALONE]); size=np.ptp(allp,0); D=float(np.clip(size.max()*.16,.35,3.2)); E=float(np.clip(size.max()*.006,.022,.07))
    main=[g for g in R if g.split("@")[0] not in ALONE]; jobs=[main]+[[g for g in R if g.split("@")[0]==a] for a in sorted({g.split("@")[0] for g in R}&ALONE)]
    shut=np.zeros((W,W),np.float32); far=np.ones((W,W),np.float32)                                     # wheels are drawn round their own middle: less mud on the rims
    for J in jobs:
        if not J: continue
        was=out[...,6]>0
        tri=np.concatenate([R[g][...,2:5] for g in J if "@glass" not in g and g not in("whip","flame")] or [np.zeros((1,3,3),np.float32)]).astype(np.float32).copy(); rt=np.ascontiguousarray(np.concatenate([R[g] for g in J]).reshape(-1,24)); tri=np.ascontiguousarray(tri.reshape(-1,9)); L.bake(len(tri),ptr(tri),len(rt),ptr(rt),W,W,rays,F(D),F(E),ptr(out))
        if J[0].split("@")[0] in WHEELS: far[(out[...,6]>0)&~was]=.42
    hit=out[...,6]>0; ao,edge,X,Y,Z,ny=[out[...,i] for i in range(6)]
    if "inside" in R:
        for q in R["inside"]: P_=(q[:,:2]*W).astype(np.int32); cv2.fillConvexPoly(shut,P_,1.)
        shut=cv2.dilate(shut,np.ones((3,3),np.uint8))
    # the four texels round every patch belong to it too
    def spread(a,n=3):
        a=a.copy(); m=hit.copy()
        for _ in range(n):
            k=cv2.blur(m.astype(np.float32),(3,3)); b=cv2.blur(np.where(m,a,0).astype(np.float32),(3,3)); g=~m&(k>1e-3); a=np.where(g,b/np.maximum(k,1e-6),a); m|=g
        return a
    ao=spread(np.where(hit,ao,1)); ao=np.clip(ao,0,1); edge=spread(edge); X,Y,Z,ny=[spread(q) for q in (X,Y,Z,ny)]
    kind=np.full((S,S),"",object) if False else None; K=np.ones((S,S),np.uint8)
    if os.path.exists(info):
        for x,y,w,h,k in json.load(open(info)): K[max(0,y-2):y+h+2,max(0,x-2):x+w+2]=0 if k.startswith(NOT) else 2 if k.startswith(SOFT) else 1
    if (img[...,3]<255).any(): K[img[...,3]<255]=0
    up=lambda a:cv2.resize(np.asarray(a,np.float32),(S,S),interpolation=cv2.INTER_LINEAR)
    low,high=(allp[:,1].min(),allp[:,1].max()); hgt=np.clip((Y-low)/max(.3,(high-low)),0,1); n1=noise(X,Y,Z,2.1,1); n2=noise(X,Y,Z,7.3,2); n3=noise(X,Y,Z,23.,3); n4=noise(X,Y,Z,61.,4); n=n1*.45+n2*.30+n3*.17+n4*.08
    # what sits in the corners, what the wheels have thrown up, what has settled on top
    mudh=np.clip(1-(Y-low)/max(.35,.42*(high-low)),0,1); corner=np.clip((.80-ao)*1.7+n*.45,0,1); mud=np.clip(mudh*1.25-.35+n*.9,0,1)*mudh**.5; top=np.clip(ny,0,1)**2*np.clip(.38+n*1.1,0,1)
    if flow: run=np.clip(noise(X*9,Y*9,Z*.55,1.,5)*1.5-.42,0,1)*np.clip(.55+n1,0,1)*(np.abs(ny)<.98)
    else: run=np.clip(noise(X*13,Y*.75,Z*13,1.,5)*1.55-.40,0,1)*np.clip(1-np.abs(ny)*1.3,0,1)*np.clip(.6+n1,0,1)
    far=cv2.erode(far,np.ones((7,7),np.uint8)); d=np.clip((k_dust*(corner*.85+top*.75)+k_mud*mud)*far,0,.92); worn=np.clip((edge-.34)*2.6,0,1); keep=(edge<.93); worn=worn*keep*np.clip(.30+n3*.9+n4*.8+n2*.35,0,1)
    img=img.astype(np.float32); c=img[...,:3]
    if style in("army","plane","ship"): gr=c.mean(-1,keepdims=True); c=np.where((K==1)[...,None],(gr+(c-gr)*.84)*.88,c)     # paint that has stood in the sun: greyer and darker than fresh from the tin
    
    k1=(K==1).astype(np.float32); k2=(K==2).astype(np.float32); on=k1+k2; a_=up(ao); sh=1-ao_k*np.clip(1-a_,0,1)**.92*on; sh=np.where(K==0,1-.25*np.clip(1-a_,0,1),sh)
    lum=c.mean(-1,keepdims=True); w=up(worn)*k_wear*k1; hl=up(np.clip((edge-.30)*2.2,0,1)*keep)*k1*min(1,k_wear+.25)*.16; c=c*(1+hl[...,None]); chipc=np.array(chip,np.float32)*(.80+.20*lum/110); c=c*(1-w[...,None])+np.minimum(chipc,lum*1.9+26)*w[...,None]
    r=up(run)*k_run*k1; c=c*(1-.40*r[...,None])+np.array(dust,np.float32)*.45*(.30*r[...,None]); dd=up(d)*on; dc=np.array(dust,np.float32)*(.80+.28*up(n)[...,None]); c=c*(1-dd[...,None])+dc*dd[...,None]*(.62+.38*np.clip(a_,0,1)[...,None]); warm=np.array((1.0,.985,.955),np.float32); c=c*sh[...,None]*(warm+(1-warm)*np.clip(sh,0,1)[...,None])
    c=np.where(up(shut)[...,None]>.5,c*.70,c)                                  # under a roof there is less light than outside
    img[...,:3]=np.clip(c,0,255)
    if os.path.exists(info) and os.environ.get("SHINE")=="1":                 # for a shader that knows materials; the plain game has no use for it
        dull=np.clip(dd*1.5+w*.6,0,1); g=np.full((S,S),COAT[style][0],np.float32); ty=np.full((S,S),COAT[style][1],np.uint8)
        for x,y,w_,h_,k in json.load(open(info)):
            q=SHINE.get(k)
            if q: s_=(slice(max(0,y-3),y+h_+3),slice(max(0,x-3),x+w_+3)); g[s_]=q[0]; ty[s_]=q[1]
        dull=dull+up(n3)*.12+up(n4)*.10; lv=np.clip(np.round(g*np.where(dull<.38,1.,np.where(dull<.66,.55,.18))*15),0,15).astype(np.uint8); hold=img[...,3]<255; code=128+lv*8+ty*2; code[code==255]=254
        import cv2 as cv; code=np.repeat(np.repeat(code[::2,::2],2,0),2,1)[:S,:S]; img[...,3]=np.where(hold,img[...,3],code)
    shrink.save(Image.fromarray(img.astype(np.uint8)),sk); print("%-12s %s %d tri, %d px, ao %.2f, %.0f s"%(key,style,sum(map(len,R.values())),S,ao[hit].mean(),time.time()-t0),flush=True)
if __name__=="__main__":
    for i in sys.argv[2:]: bake(i,sys.argv[1])
