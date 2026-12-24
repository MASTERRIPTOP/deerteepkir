# -*- coding: utf-8 -*-
"""Building kit for the armour: every shape is a box, sixteen model pixels to the metre, four texels to a model pixel.
Feet at 0, front is -Z, +X is the right hand. Parts hang on the joints of the vanilla player."""
import json,math,os,zlib,ctypes
import numpy as np
from PIL import Image
H=os.path.dirname(os.path.abspath(__file__)); A=os.path.join(H,"../src/main/resources/assets/monolith_f35b"); D=4
JOINT=dict(head=(0,24,0),torso=(0,24,0),armR=(5,22,0),armL=(-5,22,0),thighR=(1.9,12,0),thighL=(-1.9,12,0),shinR=(1.9,6,0),shinL=(-1.9,6,0),cape=(0,23,3.4),halo=(0,21,6.5))
hx=lambda s:np.array([int(s[i:i+2],16) for i in(0,2,4)],float)
def nz(r,w,h,s,sy=None):                                    # smooth noise, -1..1, blobs of s texels
    sy=sy or s; a=r.random((max(2,int(h/sy)+2),max(2,int(w/s)+2)),np.float32)
    b=np.asarray(Image.fromarray(a).resize((w+int(s)+2,h+int(sy)+2),Image.BICUBIC)); return (b[:h,:w]-.5)*2
def edge(a,t=1.25,l=1.12,b=.62,ri=.74):
    h,w=a.shape[:2]
    if h>2: a[0]*=t; a[-1]*=b
    if w>2: a[:,0]*=l; a[:,-1]*=ri
    return a
# ------------------------------------------------------------------ materials: (w,h,colour,rng) -> picture
def cloth(w,h,c,r):
    y,x=np.mgrid[:h,:w]; k=1+.13*nz(r,w,h,9,5)+.10*nz(r,w,h,3.2,12)+.045*(((x+y)&1)*2-1)+.04*r.normal(0,1,(h,w)); a=c*k[...,None]; a[-1]*=.72; return a
def camo(w,h,cs,r,digi=False,s=9.):
    q=2 if digi else 1; W,Hh=w//q+1,h//q+1; n=nz(r,W,Hh,s/q)+.35*nz(r,W,Hh,s/q*.4); m=nz(r,W,Hh,s/q*.9)+.3*nz(r,W,Hh,s/q*.4); i=np.zeros((Hh,W),int); i[n>.18]=1; i[m>.38]=2; i[(n<-.52)]=min(3,len(cs)-1)
    a=np.array(cs)[i].repeat(q,0).repeat(q,1)[:h,:w].astype(float); y,x=np.mgrid[:h,:w]; a*=(1+.09*nz(r,w,h,4,11)+.035*(((x+y)&1)*2-1)+.03*r.normal(0,1,(h,w)))[...,None]; a[-1]*=.75; return a
def plate(w,h,c,r,worn=1.,bare=(172,176,180)):
    k=1+.05*nz(r,w,h,8)+.03*r.normal(0,1,(h,w)); a=c*k[...,None]*np.linspace(1.14,.84,h)[:,None,None]
    if w>=11 and h>=11: a[2,2:-2]*=.70; a[-3,2:-2]*=1.22; a[2:-2,2]*=.76; a[2:-2,-3]*=1.16; [(a.__setitem__((yy,xx),a[yy,xx]*1.75+18),a.__setitem__((yy+1,xx),a[yy+1,xx]*.55)) for yy in(4,h-6) for xx in(4,w-5)]
    edge(a)
    for _ in range(int(worn*w*h/90)):                       # scratches down to the metal
        x,y,n,d=r.integers(0,w),r.integers(0,h),r.integers(2,5),r.choice((-1,1)); f=r.uniform(.25,.6)
        for i in range(n):
            if 0<=x+i*d<w and y+i<h: a[y+i,x+i*d]=a[y+i,x+i*d]*(1-f)+np.array(bare)*f*.85
    if worn>0: m=r.random((h,w))<.16*worn; e=np.zeros((h,w),bool); e[0]=e[:,0]=True; e[-1]=e[:,-1]=True; a[m&e]=np.array(bare)*.72
    return a
def metal(w,h,c,r):
    k=1+.07*nz(r,w,h,14,1.2)+.03*r.normal(0,1,(h,w)); u=np.linspace(0,1,w); sh=.80+.42*np.exp(-((u-.32)/.16)**2)+.16*np.exp(-((u-.80)/.07)**2); a=c*k[...,None]*sh[None,:,None]*np.linspace(1.08,.86,h)[:,None,None]; return edge(a,1.3,1.1,.55,.7)
def rubber(w,h,c,r): return edge(c*(1+.05*nz(r,w,h,6)+.03*r.normal(0,1,(h,w)))[...,None]*np.linspace(1.12,.85,h)[:,None,None],1.18,1.08,.7,.8)
def web(w,h,c,r):                                          # rows of webbing with stitches
    a=cloth(w,h,c,r); y,x=np.mgrid[:h,:w]; a*=np.where(y%5==0,.58,np.where(y%5==1,1.20,1.))[...,None]; a*=np.where((x%7==3)&(y%5>0),.72,1.)[...,None]; return a
def pouch(w,h,c,r):
    a=edge(cloth(w,h,c,r),1.2,1.1,.6,.72)
    if h>7:
        f=max(3,int(h*.40)); a[f]*=.50; a[f+1:f+2]*=.78; a[f-1]*=1.12; m=w//2; a[f-1:f+3,max(0,m-2):m+2]=c*.42; a[f,max(0,m-1):m+1]=c*1.5+20
    return a
def leather(w,h,c,r):
    a=edge(c*(1+.10*nz(r,w,h,7)+.06*nz(r,w,h,2.4)+.03*r.normal(0,1,(h,w)))[...,None]*np.linspace(1.10,.86,h)[:,None,None],1.2,1.1,.6,.74); y,x=np.mgrid[:h,:w]
    if w>8 and h>8: s=((y==2)|(y==h-3))&(x%3!=0)&(x>1)&(x<w-2)|((x==2)|(x==w-3))&(y%3!=0)&(y>1)&(y<h-2); a[s]=a[s]*.6+np.array((190,164,120))*.4
    return a
def mail(w,h,c,r):
    y,x=np.mgrid[:h,:w]; q=((x+(y//2%2))%3); a=c*(np.where(q==0,.45,np.where(y%2==0,1.25,.85))*(1+.08*nz(r,w,h,8)))[...,None]; a[-1]*=.7; return a
def bone(w,h,c,r):
    a=edge(c*(1+.09*nz(r,w,h,5)+.04*r.normal(0,1,(h,w)))[...,None]*np.linspace(1.08,.78,h)[:,None,None],1.12,1.05,.55,.66)
    for _ in range(max(1,w*h//130)):
        x,y=r.integers(0,w),r.integers(0,h)
        for i in range(r.integers(3,8)):
            if 0<=x<w and 0<=y<h: a[y,x]*=.52
            x+=r.integers(-1,2); y+=1
    return a
def fur(w,h,c,r): k=1+.30*nz(r,w,h,1.6,7)+.10*r.normal(0,1,(h,w)); return c*np.clip(k,.35,1.7)[...,None]*np.linspace(1.12,.75,h)[:,None,None]
def rag(w,h,c,r): return c*(1+.20*nz(r,w,h,3,16)+.07*nz(r,w,h,8)+.04*r.normal(0,1,(h,w)))[...,None]*np.linspace(1.05,.78,h)[:,None,None]
def glass(w,h,c,r):
    y,x=np.mgrid[:h,:w]; u=(x/max(1,w-1)+y/max(1,h-1))/2; a=c*(1.45-1.05*u)[...,None]; s=np.abs(u-.27)<.055; t=np.abs(u-.40)<.022; a[s]=a[s]*.35+np.array((235,244,250))*.65; a[t]=a[t]*.6+np.array((235,244,250))*.4; return edge(a,.45,.55,.35,.40)
def glow(w,h,c,r):
    y,x=np.mgrid[:h,:w]; d=np.maximum(np.abs(x-(w-1)/2)/max(1,w/2),np.abs(y-(h-1)/2)/max(1,h/2)); k=np.clip(1-d,0,1)[...,None]; return c*(.72+.28*k)+(255-c)*.75*k**1.3
def crystal(w,h,c,r):
    e=np.sort(r.integers(0,w+1,max(1,w//5))); i=np.searchsorted(e,np.arange(w)); b=r.uniform(.62,1.25,w+2)[i]; a=c*(b[None,:]*np.linspace(1.35,.70,h)[:,None]*(1+.05*nz(r,w,h,4)))[...,None]; a[:,[k for k in e if k<w]]=a[:,[k for k in e if k<w]]*.45+np.array((235,250,255))*.55; return a
def carbon(w,h,c,r):
    y,x=np.mgrid[:h,:w]; a=c*(np.where(((x//2+y//2)&1)==0,1.22,.80)*np.linspace(1.12,.84,h)[:,None])[...,None]; return edge(a,1.35,1.15,.55,.7)
def hazard(w,h,c,r):
    y,x=np.mgrid[:h,:w]; a=np.where((((x+y)//4)&1)[...,None]==0,c,np.array((28,28,30.))); return edge(a*(1+.05*r.normal(0,1,(h,w)))[...,None],1.1,1.05,.7,.8)
MATS=dict(cloth=cloth,camo=camo,plate=plate,metal=metal,rubber=rubber,web=web,pouch=pouch,leather=leather,mail=mail,bone=bone,fur=fur,rag=rag,glass=glass,glow=glow,crystal=crystal,carbon=carbon,hazard=hazard)
# ------------------------------------------------------------------ marks painted on a face: f(picture, light picture)
FONT={"М":"10001 11011 10101 10001 10001","О":"111 101 101 101 111","Н":"101 101 111 101 101","Л":"011 101 101 101 101","И":"1001 1011 1101 1001 1001","Т":"111 010 010 010 010","Р":"111 101 111 100 100","Э":"110 001 111 001 110","Б":"111 100 111 101 111","С":"111 100 100 100 111","А":"010 101 111 101 101",
 "Г":"111 100 100 100 100","К":"101 101 110 101 101","П":"111 101 101 101 101","Ь":"100 100 111 101 111","Ф":"111 1 1 1 1","0":"111 101 101 101 111","1":"010 110 010 010 111","2":"111 001 111 100 111","3":"111 001 011 001 111","4":"101 101 111 001 001","5":"111 100 111 001 111","7":"111 001 010 010 010","9":"111 101 111 001 111","-":"000 000 111 000 000"," ":"00 00 00 00 00"}
def text(s,c,y=.5,x=.5,lit=False,k=1):
    rows=[""]*5
    for ch in s:
        for i,q in enumerate(FONT[ch].split()): rows[i]+=q+"0"
    m=np.array([[int(v) for v in q[:-1]] for q in rows],bool).repeat(k,0).repeat(k,1)
    def f(a,g):
        h,w=a.shape[:2]; mh,mw=m.shape
        if mw>w or mh>h: return
        y0,x0=int((h-mh)*y),int((w-mw)*x); q=np.zeros((h,w),bool); q[y0:y0+mh,x0:x0+mw]=m; a[q]=a[q]*.12+hx(c)*.88
        if lit: g[q]=(*hx(c),255)
    f.once=True; return f                                   # letters are not mirrored onto the other arm
def shape(fn,c,x=.5,y=.5,r=.4,lit=False,mix=.9):          # fn(u,v): inside? u,v in -1..1 round the middle
    def f(a,g):
        h,w=a.shape[:2]; yy,xx=np.mgrid[:h,:w]; R=r*min(h,w); u,v=(xx-(w-1)*x)/R,(yy-(h-1)*y)/R; m=fn(u,v); a[m]=a[m]*(1-mix)+hx(c)*mix
        if lit: g[m]=(*np.clip(hx(c),0,255),255)
    return f
def trefoil(c="1c1a16",bg="d8b23a",**k):
    def f(a,g):
        shape(lambda u,v:u*u+v*v<1.0,bg,**k)(a,g); shape(lambda u,v:(u*u+v*v<.80)&(u*u+v*v>.16)&(np.cos(3*(np.arctan2(v,u)-math.pi/2))>0)|(u*u+v*v<.05),c,**k)(a,g)
    return f
star=lambda c,**k:shape(lambda u,v:np.hypot(u,v)<(.42+.58*np.clip((np.cos(5*(np.arctan2(v,u)+math.pi/2))+.25)/1.25,0,1)),c,**k)
ring=lambda c,**k:shape(lambda u,v:np.abs(np.hypot(u,v)-.8)<.22,c,**k)
def lines(c,ys=(),xs=(),lit=False,m=2,wd=1):               # thin lines at shares of the face
    def f(a,g):
        h,w=a.shape[:2]
        for y in ys: i=int(y*(h-1)); a[i:i+wd,m:w-m]=hx(c); lit and g.__setitem__((slice(i,i+wd),slice(m,w-m)),(*hx(c),255))
        for x in xs: i=int(x*(w-1)); a[m:h-m,i:i+wd]=hx(c); lit and g.__setitem__((slice(m,h-m),slice(i,i+wd)),(*hx(c),255))
    return f
def rows(pic,cols,x=.5,y=.5,k=1):                          # little pictures by letter, '.' nothing; upper case shines
    q=pic.split("/")
    def f(a,g):
        h,w=a.shape[:2]; mh,mw=len(q)*k,max(map(len,q))*k; y0,x0=int((h-mh)*y),int((w-mw)*x)
        for j in range(mh):
            for i in range(mw):
                c=q[j//k][i//k] if i//k<len(q[j//k]) else "."
                if c!="." and 0<=y0+j<h and 0<=x0+i<w: a[y0+j,x0+i]=hx(cols[c]); c.isupper() and g.__setitem__((y0+j,x0+i),(*hx(cols[c]),255))
    return f
def slots(n=3,c="101214",y0=.25,y1=.75):
    def f(a,g):
        h,w=a.shape[:2]
        for i in range(n): x=int(w*(i+1)/(n+1)); a[int(h*y0):int(h*y1),x:x+1]=hx(c); a[int(h*y0):int(h*y1),min(w-1,x+1)]*=1.25
    return f
def both(*fs):
    def f(a,g): [q(a,g) for q in fs]
    return f
def tatter(n=5,deep=.35,seed=1):                           # torn lower hem: holes in the picture
    def f(a,g):
        h,w=a.shape[:2]; r=np.random.default_rng(seed); e=np.repeat(r.uniform(0,1,n+w//3+2),3)[:w]*deep*h; yy=np.arange(h)[:,None]; m=yy>h-1-e[None,:]; a[m]=-1
    return f
# ------------------------------------------------------------------ the kit
FACES=("front","back","right","left","top","bottom"); FI={"front":(4,0,2,6),"back":(1,5,7,3),"right":(5,4,6,7),"left":(0,1,3,2),"top":(5,1,0,4),"bottom":(6,2,3,7)}
def Rm(ax,d):
    c,s=math.cos(math.radians(d)),math.sin(math.radians(d)); return np.array({"x":[[1,0,0],[0,c,-s],[0,s,c]],"y":[[c,0,s],[0,1,0],[-s,0,c]],"z":[[c,-s,0],[s,c,0],[0,0,1]]}[ax])
class Kit:
    def __init__(s,key,scale=1.): s.key,s.b,s.n=key,[],0
    def box(s,part,p,z,mat,col,infl=0.,rot=(),piv=None,taper=(1,1),on={},skip=(),face={},lit=False,mir=False,shift=(0,0)):
        """p: least corner, z: size. taper: how wide the top is, shift: and how far it leans. rot: ((axis, degrees),...) about piv. on: marks per face; face: another material there."""
        p,z=np.array(p,float)-infl,np.array(z,float)+2*infl; c=p+z/2; pv=c if piv is None else np.array(piv,float); R=np.eye(3)
        for a,d in rot: R=Rm(a,d)@R
        V=[]
        for i in range(8):                                  # bit 4: +x, bit 2: low, bit 1: +z
            q=np.array(((1 if i&4 else -1)*z[0]/2,(-1 if i&2 else 1)*z[1]/2,(1 if i&1 else -1)*z[2]/2))
            if not i&2: q[0]=q[0]*taper[0]+shift[0]; q[2]=q[2]*taper[1]+shift[1]
            V.append(R@(c+q-pv)+pv)
        V=np.array(V); s.n+=1; r0=zlib.crc32(("%s%d"%(s.key,s.n)).encode())
        for fi,n in enumerate(FACES):
            if n in skip: continue
            w,h={"front":(z[0],z[1]),"back":(z[0],z[1]),"right":(z[2],z[1]),"left":(z[2],z[1]),"top":(z[0],z[2]),"bottom":(z[0],z[2])}[n]; w,h=max(1,round(w*D)),max(1,round(h*D)); m,cc=face.get(n,(mat,col)); r=np.random.default_rng(r0+fi)
            kw={}
            if isinstance(m,tuple): m,kw=m
            cc=[hx(q) for q in cc] if isinstance(cc,(list,tuple)) else hx(cc); a=np.array(MATS[m](w,h,cc,r,**kw),float); g=np.zeros((h,w,4))
            if m=="glow" or lit: g[...,:3]=np.clip(a,0,255); g[...,3]=255
            for q in ((on.get(n),) if not isinstance(on.get(n),(list,tuple)) else on.get(n)):
                if q: q(a,g)
            hole=a[...,0]<0; img=np.dstack([np.clip(a,0,255),np.where(hole,0,255)]); g[hole]=0; C=V[list(FI[n])]; s.put(part,C,img,g,c if piv is None and not rot else V.mean(0),mir)
    def put(s,part,C,img,g,cen,mir):
        uv=[(0,0),(1,0),(1,1),(0,1)]
        if mir: C=C*np.array((-1,1,1)); cen=cen*np.array((-1,1,1)); C=C[[1,0,3,2]]; uv=[uv[i] for i in(1,0,3,2)]
        n=np.cross(C[1]-C[0],C[3]-C[0]); L=np.linalg.norm(n)
        if L<1e-6: n=np.cross(C[2]-C[1],C[3]-C[2]); L=np.linalg.norm(n)+1e-9
        n/=L
        if n@(C.mean(0)-cen)<0: n=-n
        s.b.append((part,C,uv,n,img.astype(np.uint8),False))
        if g[...,3].any(): s.b.append((part+"Glow",C+n*.03,uv,n,g.astype(np.uint8),True))
    def pair(s,part,p,z,mat,col,**k):                       # right side as given, the left one mirrored
        two=part in("arm","thigh","shin"); s.box(part+"R" if two else part,p,z,mat,col,**k); s.n-=1; q=dict(k)
        if "on" in q: q["on"]={n:[v for v in (f if isinstance(f,(list,tuple)) else [f]) if not getattr(v,"once",False)] for n,f in q["on"].items()}
        s.box(part+"L" if two else part,p,z,mat,col,mir=True,**q)
    def write(s):
        it=sorted(s.b,key=lambda q:-q[4].shape[0]); area=sum((q[4].shape[0]+2)*(q[4].shape[1]+2) for q in it); T=256
        seen={}; uniq=[]
        for q in it:
            h=(q[4].shape,q[4].tobytes())
            if h not in seen: seen[h]=len(uniq); uniq.append(q[4])
        while True:
            X=Y=0; row=0; P=[]; ok=True
            for a in uniq:
                h,w=a.shape[0]+2,a.shape[1]+2
                if X+w>T: X=0; Y+=row; row=0
                if Y+h>T or w>T: ok=False; break
                P.append((X+1,Y+1)); X+=w; row=max(row,h)
            if ok: break
            T*=2
        img=np.zeros((T,T,4),np.uint8)
        for a,(x,y) in zip(uniq,P): h,w=a.shape[:2]; img[y-1:y+h+1,x-1:x+w+1]=np.pad(a,((1,1),(1,1),(0,0)),"edge")
        V,U,N,G=[],[],[],{}
        for part,C,uv,n,a,_ in s.b:
            x,y=P[seen[(a.shape,a.tobytes())]]; h,w=a.shape[:2]; b=len(V)+1; e=.02
            V+=[tuple(q/16) for q in C]; U+=[((x+e+u*(w-2*e))/T,1-(y+e+v*(h-2*e))/T) for u,v in uv]; N+=[tuple(n)]*4; G.setdefault(part,[]).append((b+3,b+2,b+1,b))
        im=Image.fromarray(img); al=img[...,3]; q=Image.fromarray(img[...,:3]).quantize(255,method=Image.Quantize.MEDIANCUT,kmeans=1,dither=Image.Dither.NONE); i=np.array(q); i[al==0]=255; pal=q.getpalette()[:765]; pal+=[0]*(768-len(pal)); o=Image.fromarray(i,"P"); o.putpalette(pal); f=A+"/textures/entity/suit_%s.png"%s.key; o.save(f,transparency=255)
        with open(A+"/meshes/suit_%s.obj"%s.key,"w") as f:
            for v in V: f.write("v %.4f %.4f %.4f\n"%v)
            for t in U: f.write("vt %.5f %.5f\n"%t)
            for v in N: f.write("vn %.3f %.3f %.3f\n"%v)
            for p,L in G.items():
                f.write("g %s\n"%p)
                for q in L: f.write("f "+" ".join("%d/%d/%d"%(k,k,k) for k in q)+"\n")
        json.dump({"parts":{p:{"pivot":[v/16 for v in JOINT[p.replace("Glow","")]],"axis":[1,0,0]} for p in G}},open(A+"/meshes/suit_%s_parts.json"%s.key,"w"))
        s.V,s.U,s.N,s.G,s.img=np.array(V),np.array(U),np.array(N),G,np.dstack([np.array(o.convert("RGB")),al]); print("%-11s %4d quads  %d texture"%(s.key,len(V)//4,T)); return s
# ------------------------------------------------------------------ pictures of it
if not os.path.exists(H+"/librast.so"): os.system("gcc -O3 -ffast-math -shared -fPIC %s/rast.c -o %s/librast.so -lm"%(H,H))
lib=ctypes.CDLL(H+"/librast.so")
def pic(kits,yaw,pitch,W,HH,parts=None,bg=(62,66,72),pose={},ss=2,fit=None,body=True):
    """kits: written kits drawn together over a grey dummy."""
    img=np.ones((HH*ss,W*ss,3),np.float32)*np.array(bg,np.float32); zb=np.full((HH*ss,W*ss),1e9,np.float32); y,p=math.radians(yaw),math.radians(pitch); f=np.array((math.sin(y)*math.cos(p),-math.sin(p),math.cos(y)*math.cos(p))); r=np.cross(f,(0,1,0)); r/=np.linalg.norm(r); u=np.cross(r,f)
    J=[]
    if body:
        d=Kit("dummy"); c="8a6f5c"; d.box("head",(-4,24,-4),(8,8,8),"rubber",c); d.box("torso",(-4,12,-2),(8,12,4),"rubber",c); d.pair("arm",(4,12,-2),(4,12,4),"rubber",c); d.pair("thigh",(-.1,6,-2),(4,6,4),"rubber",c); d.pair("shin",(-.1,0,-2),(4,6,4),"rubber",c)
        V=[];N=[];G={}
        for part,C,uv,n,a,_ in d.b: b=len(V)+1; V+=[q/16 for q in C]; N+=[n]*4; G.setdefault(part,[]).append((b+3,b+2,b+1,b))
        d.V,d.N,d.U,d.G,d.img=np.array(V),np.array(N),np.full((len(V),2),.5),G,np.full((2,2,4),255,np.uint8); d.img[...,:3]=(150,118,96); J.append(d)
    J+=list(kits); L=[]
    for k in J:
        for g,q in k.G.items():
            if parts and g.replace("Glow","") not in parts: continue
            q=np.array(q)-1; v,n=k.V,k.N; b=g.replace("Glow","")
            for nm in ((("thigh"+b[-1]),b) if b.startswith("shin") else (b,)):
                if nm in pose: R=Rm("x",pose[nm]); pv=np.array(JOINT[nm])/16; v=(v-pv)@R.T+pv; n=n@R.T
            if b.startswith("shin") and "thigh"+b[-1] in pose and b in pose: v,n=k.V,k.N; [None for _ in()]; R2=Rm("x",pose[b]); p2=np.array(JOINT[b])/16; v=(v-p2)@R2.T+p2; n=n@R2.T; R1=Rm("x",pose["thigh"+b[-1]]); p1=np.array(JOINT["thigh"+b[-1]])/16; v=(v-p1)@R1.T+p1; n=n@R1.T
            if g.endswith("Glow"): n=np.tile((0,1.,0),(len(n),1))
            t=np.concatenate([q[:,[0,1,2]],q[:,[0,2,3]]]); L.append((k,v[t],n[t],k.U[t],g))
    if fit is None: P=np.concatenate([q[1].reshape(-1,3) for q in L]); X,Y=P@r,P@u; fit=(X.min(),X.max(),Y.min(),Y.max())
    s=min(W*ss*.94/(fit[1]-fit[0]),HH*ss*.94/(fit[3]-fit[2])); cx,cy=(fit[0]+fit[1])/2,(fit[2]+fit[3])/2; ptr=lambda a:np.ascontiguousarray(a).ctypes.data_as(ctypes.c_void_p)
    for k,v,n,t,g in L:
        S=np.stack([(v@r-cx)*s+W*ss/2,HH*ss/2-(v@u-cy)*s,v@f],2).astype(np.float32); im=k.img; al=np.zeros(len(t),np.uint8)
        # holes: skip fully clear texels by splitting is not needed for a preview except for capes; they are drawn blended
        if (im[...,3]<255).any(): al[:]=0
        arr=[np.ascontiguousarray(q) for q in(S,n.astype(np.float32),t.astype(np.float32),al)]; tx=np.ascontiguousarray(im)
        lib.rast(len(S),*[a.ctypes.data_as(ctypes.c_void_p) for a in arr],W*ss,HH*ss,tx.ctypes.data_as(ctypes.c_void_p),im.shape[0],img.ctypes.data_as(ctypes.c_void_p),zb.ctypes.data_as(ctypes.c_void_p))
    return np.clip(img,0,255).reshape(HH,ss,W,ss,3).mean((1,3)).astype(np.uint8)
