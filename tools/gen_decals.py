# -*- coding: utf-8 -*-
"""Finds a flat clean spot on both sides of every vehicle (and on top of what flies) and cuts a decal out of the hull itself, so that a flag lies on it like paint.
Writes meshes/<name>_decal.obj: groups named after the part they stick to, texture coordinates 0..1 over the flag. python3 gen_decals.py [names] [sheet]"""
import shrink
import sys,os,glob,re,math
import numpy as np
from PIL import Image,ImageDraw
import suitkit as sk
from suitkit import A,clib,ptr,f32
dc=clib("decal")
NO=re.compile(r"(wheel|road|sprocket|idler|roller|link|track|rotor|trotor|prop|pusher|hub|disc|barrel|gun|stores|ramp|booster|missile|rocket|cap|jack|ram\d|noz|hatch|hullhatch|pano|rws|lamps|hlamps|glamps|slamps|.*glow|cells|charge|beam|bolt|inside|hold|canopy|swheel|door|rdoor|mount|whip|lid|troop|mast|chute|gear|cloth|strut|bay|st\d|ball|dome|radar|emp|tow$|atgm|spade|thigh|shin|foot|fort|clamps|head|taillight|headlight|tailgate|windows|drone|arm|boom|hook|flap|ail|elev|rudder|gland|mg|screen|lamp|wiper|visor|nozzle|cargo|k_|bow|stern|cab$|cut)")
FLY=set("tu95 tu22m f14 mig21 f18 f117 ac130 v22 c17 a10 an124 b2 f22 f35b fantom il76 j20 rafale su25 su47 su57 tu160 typhoon su35 su34 mig29 mig31 f16 f15 gripen me262 spitfire il2 an2 sr71 b52 vulcan mirage4 h6 an225 bober geran2 geran3 geran4 geran5 filin harop kosa lancet lis liutyi lucas mq9 orlan palianytsia tb2 tu141 lun".split())
SKIP=set("catapult rocket sats sams carbine ewgun flag igla javelin stores terminal quad agro switchblade".split())
BIG={"admiral":6.0,"gorshkov":4.5,"karakurt":3.4,"an124":3.4,"an225":3.4,"lun":3.2,"c17":3.2}                 # giants: a flag the size of a tank's is a speck on them
STRICT=set("lyagushka patriot granit ulitka dalny rys baton mamont maxxpro skorpion taiga an124 an225 lun c17".split())           # these carry their name in big letters: the flag keeps off them
def load(n):
    V=[];T=[];N=[];G={};g="mesh"
    for l in open(A+"/meshes/%s.obj"%n):
        if l.startswith("v "): V.append(l.split()[1:4])
        elif l.startswith("vt "): T.append(l.split()[1:3])
        elif l.startswith("vn "): N.append(l.split()[1:4])
        elif l.startswith("g "): g=l.split()[1]
        elif l.startswith("f "):
            q=[tuple(map(int,a.split("/"))) for a in l.split()[1:]]
            if len(q)>=4: G.setdefault(g,[]).append(q[:4])
    return np.array(V,np.float32),np.array(T,np.float32),np.array(N,np.float32),{k:np.array(v) for k,v in G.items() if k[-1:]!="~"}
FACE=dict(right=((0,0,-1),(0,1,0),(1,0,0)),left=((0,0,1),(0,1,0),(-1,0,0)),top=((-1,0,0),(0,0,1),(0,1,0)))      # right and up as the onlooker sees them, and towards him; on top the flag is read from the front
def rects(n,sheet=None):
    V,T,N,G=load(n); tex=np.array(shrink.load(A+"/textures/entity/%s_mesh.skin"%n).convert("RGB"),np.float32); names=[g for g in G if "@glass" not in g and not re.match(r"(rotor|prop|disc|hub|trotor|ramp$)",g)]
    tri=[];part=[]
    for k,g in enumerate(names):
        q=G[g]; t=np.concatenate([q[:,[0,1,2]],q[:,[0,2,3]]]); tri.append(t); part+= [k]*len(t)
    tri=np.concatenate(tri); part=np.array(part); P=V[tri[...,0]-1]; UV=T[tri[...,1]-1]; NN=np.cross(P[:,1]-P[:,0],P[:,2]-P[:,0]); L=np.linalg.norm(NN,axis=1,keepdims=True); NN=NN/np.maximum(L,1e-9); vn=N[tri[...,2]-1].mean(1); NN=np.where((NN*vn).sum(1,keepdims=True)<0,-NN,NN)
    ok=np.array([not NO.match(g) and (n!="obj279" or g=="turret") for g in names]); out=[]; size=P.reshape(-1,3).max(0)-P.reshape(-1,3).min(0); body=np.isin(part,np.flatnonzero(ok)); H=P[body].reshape(-1,3); H=H.max(0)-H.min(0); done={}
    for face in(["right","left"]+(["top"] if n in FLY else [])):
        r,u,w=[np.array(q,float) for q in FACE[face]]; x,y,d=P@r,P@u,P@w; res=min(.04,max(.006,max(np.ptp(x),np.ptp(y))/1100)); x0,y1=x.min(),y.max(); W,Hh=int(np.ptp(x)/res)+2,int(np.ptp(y)/res)+2
        S=np.stack([(x-x0)/res+1,(y1-y)/res+1,d,UV[...,0],1-UV[...,1]],-1); z=np.empty((Hh,W),np.float32); idx=np.empty((Hh,W),np.int32); uv=np.zeros((Hh,W,2),np.float32); dc.ortho(len(S),ptr(f32(S)),W,Hh,ptr(z),ptr(idx),ptr(uv))
        hit=idx>=0; pa=np.where(hit,part[idx],-1); nz=np.where(hit,(NN@w)[idx],0); col=tex[np.clip((uv[...,1]*tex.shape[0]).astype(int),0,tex.shape[0]-1),np.clip((uv[...,0]*tex.shape[1]).astype(int),0,tex.shape[1]-1)]; lum=col.mean(-1); med=np.median(lum[hit&np.isin(pa,np.flatnonzero(ok))]) if hit.any() else 1
        hmax=min(2.4,.24*(H[1] if face!="top" else .8*H[0]*.6)) if n not in("f35b",) else .75
        if n in("karakurt","zubr","varshavyanka","admiral","gorshkov","burlak","rybak","lazur"): hmax=min(2.4,.3*H[1])
        if n in BIG: hmax=BIG[n]
        letters=None
        if n in STRICT:                                                                                         # what stands out of the paint around it by a third of its brightness, in strokes thinner than half a metre
            import cv2
            l8=np.clip(lum,0,255).astype(np.uint8); k=min(255,max(5,int(.55/res))|1); bg=cv2.medianBlur(l8,k).astype(np.float32)
            letters=cv2.dilate((hit&(np.abs(lum-bg)>.30*np.maximum(bg,24))).astype(np.uint8),np.ones((2*max(1,int(.035/res))+1,)*2,np.uint8))>0
        I=lambda a:np.pad(np.cumsum(np.cumsum(a.astype(np.float64),0),1),((1,0),(1,0))); best=None
        def box(J,h,ww): return J[h:,ww:]-J[:-h,ww:]-J[h:,:-ww]+J[:-h,:-ww]
        for nzl,lo,cov,flat,worse in((.80,.45,.985,.11,0),(.62,.22,.94,.20,.22))+(((.35,.2,.94,.6,.3),) if n=="obj279" else ()):                              # a clean spot; else over seams, bolts and dark patches
            good=hit&ok[pa]&(nz>nzl)&(lum>med*lo)&(lum<max(med*2.6,130))
            if letters is not None: good&=~letters
            gI=I(good); zI=I(np.where(good,z,0)); z2=I(np.where(good,z.astype(np.float64)**2,0)); lI=I(np.where(good,lum,0)); l2=I(np.where(good,lum.astype(np.float64)**2,0)); pI=I(np.where(good,pa,0)); p2=I(np.where(good,pa.astype(np.float64)**2,0)); h=hmax
            while h>max(.045,hmax*.16):
                hp,wp=max(4,int(h/res)),max(6,int(h*5/3/res))
                if hp<Hh and wp<W:
                    a=hp*wp; c=box(gI,hp,wp); m=c>=cov*a; c=np.maximum(c,1); zs=np.sqrt(np.maximum(0,box(z2,hp,wp)/c-(box(zI,hp,wp)/c)**2)); ls=np.sqrt(np.maximum(0,box(l2,hp,wp)/c-(box(lI,hp,wp)/c)**2)); pm=box(pI,hp,wp)/c; ps=box(p2,hp,wp)/c-pm**2; m&=(ps<1e-6)&(zs<flat*h)
                    if m.any():
                        yy,xx=np.mgrid[0:m.shape[0],0:m.shape[1]]; yc=1-(yy+hp/2)/Hh; tur=np.array([.18 if g=="turret" else .06 if g in("body","hull") else 0 for g in names]+[0])[np.clip(np.round(pm).astype(int),0,len(names)-1)]
                        s=1.15*h/hmax-1.6*zs/h-.9*ls/max(med,30)+tur+(.12*yc if face!="top" else -.35*np.abs((xx+wp/2)/W-.28))
                        if face=="left" and "right" in done: s=s+.25*np.exp(-((done["right"][0]-(y1-(yy+hp/2)*res))**2+(done["right"][1]+(x0+(xx+wp/2)*res)*-1)**2)/(.5*h)**2)
                        s=np.where(m,s,-9); k=np.unravel_index(s.argmax(),s.shape)
                        if best is None or s[k]-worse>best[0]: best=(s[k]-worse,k[0],k[1],hp,wp,h)
                h*=.86
        if best is None: print("%-14s %-5s nothing"%(n,face)); continue
        _,ky,kx,hp,wp,h=best; X0,Y1=x0+(kx-1)*res,y1-(ky-1)*res; w_=wp*res; h_=hp*res; g=names[int(np.round(np.median(pa[ky:ky+hp,kx:kx+wp])))]
        if face=="right": done["right"]=(Y1-h_/2,-(X0+w_/2)*-1*-1)
        out.append((face,g,X0,Y1,w_,h_)); near=(x.max(1)>X0)&(x.min(1)<X0+w_)&(y.max(1)>Y1-h_)&(y.min(1)<Y1)&(part==names.index(g))&((NN@w)>.35); polys=[]
        for i in np.flatnonzero(near):
            q=[np.concatenate([P[i,j],N[tri[i,j,2]-1]]) for j in range(3)]
            for ax,lim,sg in((r,X0,1),(r,X0+w_,-1),(u,Y1-h_,1),(u,Y1,-1)):
                o=[]
                for j in range(len(q)):
                    a,b=q[j],q[(j+1)%len(q)]; da,db=sg*(a[:3]@ax-lim),sg*(b[:3]@ax-lim)
                    if da>=0: o.append(a)
                    if da*db<0: o.append(a+(b-a)*(da/(da-db)))
                q=o
                if len(q)<3: break
            if len(q)<3: continue
            c=np.mean(q,0)[:3]; cx,cy=int((c@r-x0)/res+1),int((y1-c@u)/res+1)
            if 0<=cx<W and 0<=cy<Hh and z[cy,cx]-c@w>max(.02,.03*h): continue                                       # behind something
            polys.append(q)
        out[-1]+=(polys,)
    lift=.006+.0011*max(size)
    with open(A+"/meshes/%s_decal.obj"%n,"w") as f:
        k=0
        for face,g,X0,Y1,w_,h_,polys in out:
            r,u,w=[np.array(q,float) for q in FACE[face]]; f.write("g %s\n"%g)
            for q in polys:
                for j in range(1,len(q)-1,2):
                    c=[q[0],q[j],q[j+1],q[min(j+2,len(q)-1)]]
                    for v in c:
                        nn=v[3:]/max(1e-6,np.linalg.norm(v[3:])); p=v[:3]+w*lift; f.write("v %.4f %.4f %.4f\nvt %.4f %.4f\nvn %.2f %.2f %.2f\n"%(*p,(v[:3]@r-X0)/w_,1-(Y1-v[:3]@u)/h_,*nn))
                    f.write("f %s\n"%" ".join("%d/%d/%d"%(k+i,)*1 if 0 else "%d/%d/%d"%(k+i,k+i,k+i) for i in(1,2,3,4))); k+=4
    print("%-14s "%n+"  ".join("%s %s %.2fx%.2f (%d)"%(o[0],o[1],o[4],o[5],len(o[6])) for o in out)); return out
class K: pass
def kit(n,img):
    V,T,N,G=load(n); k=K(); k.key="x"; k.V,k.N,k.G=V,N,{}; F=[]
    c=np.concatenate(list(G.values())) if G else np.zeros((0,4,3),int); k.V=V[c[...,0]-1].reshape(-1,3); k.N=N[c[...,2]-1].reshape(-1,3); k.U=T[c[...,1]-1].reshape(-1,2); k.G={"m":(np.arange(len(k.V)).reshape(-1,4)+1)}; k.img=img; return k
def flagimg():
    m=np.array(Image.open(A+"/textures/entity/marks.png").convert("RGBA").crop((13,1,23,8)).resize((280,280),0)); return m
def shot(n,yaw,pitch=12,W=460,H=300):
    t=shrink.load(A+"/textures/entity/%s_mesh.skin"%n).convert("RGBA"); t=t.resize((1024,1024),Image.BOX); a=kit(n,np.array(t)); b=kit(n+"_decal",flagimg()); return sk.pic([a,b],yaw,pitch,W,H,body=False,ss=2)
if __name__=="__main__":
    al=sorted(os.path.basename(f)[:-10] for f in glob.glob(A+"/textures/entity/*_mesh.skin")); todo=[a for a in sys.argv[1:] if a in al] or [a for a in al if a not in SKIP]
    for n in todo: rects(n)
    if "sheet" in sys.argv:
        C=[]
        for n in todo:
            i=np.concatenate([shot(n,-60),shot(n,120,35 if n in FLY else 12)],1); m=Image.fromarray(i); ImageDraw.Draw(m).text((5,3),n,fill=(255,255,0)); C.append(np.array(m))
        for s in range(0,len(C),12):
            c=C[s:s+12]; [c.append(np.full_like(C[0],98)) for _ in range(-len(c)%2)]; Image.fromarray(np.concatenate([np.concatenate(c[i:i+2],1) for i in range(0,len(c),2)])).save("/tmp/dec%d.jpg"%(s//12),quality=85)
