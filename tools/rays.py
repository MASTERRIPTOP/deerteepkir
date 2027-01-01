#!/usr/bin/env python3
"""rays.py: a tree of boxes over triangles and rays through it, in C, for the checks that ask a whole fleet what is seen from where."""
import ctypes,hashlib,os,subprocess,tempfile,numpy as np
SRC=r'''
#include <stdlib.h>
#include <math.h>
#include <string.h>
typedef struct {float lo[3],hi[3]; int a,n;} Nd;
typedef struct {float*t; int*id; Nd*nd; int nn,nt;} Bv;
static int build(Bv*b,int a,int n){int k=b->nn++; Nd*d=&b->nd[k]; for(int j=0;j<3;j++){d->lo[j]=1e9;d->hi[j]=-1e9;}
 for(int i=a;i<a+n;i++){float*t=b->t+9*b->id[i]; for(int q=0;q<9;q++){int j=q%3; if(t[q]<d->lo[j])d->lo[j]=t[q]; if(t[q]>d->hi[j])d->hi[j]=t[q];}}
 if(n<=6){d->a=a;d->n=n;return k;}
 int ax=0; float e0=d->hi[0]-d->lo[0],e1=d->hi[1]-d->lo[1],e2=d->hi[2]-d->lo[2]; if(e1>e0&&e1>=e2)ax=1; else if(e2>e0&&e2>e1)ax=2;
 float mid=(d->lo[ax]+d->hi[ax])*.5f; int i=a,j=a+n-1; while(i<=j){float*t=b->t+9*b->id[i]; float c=(t[ax]+t[ax+3]+t[ax+6])/3; if(c<mid)i++; else {int s=b->id[i];b->id[i]=b->id[j];b->id[j]=s;j--;}}
 int m=i-a; if(m==0||m==n)m=n/2; build(b,a,m); int r=build(b,a+m,n-m); b->nd[k].a=r; b->nd[k].n=-1; return k;}
Bv*bv_new(const float*t,int nt){Bv*b=malloc(sizeof*b); b->t=malloc(36L*nt+36); memcpy(b->t,t,36L*nt); b->nt=nt; b->id=malloc(4L*nt+4); for(int i=0;i<nt;i++)b->id[i]=i; b->nd=malloc(sizeof(Nd)*(2L*nt+2)); b->nn=0; build(b,0,nt); return b;}
void bv_del(Bv*b){free(b->t);free(b->id);free(b->nd);free(b);}
/* the first triangle along each ray: its distance, or -1 */
void bv_cast(Bv*b,const float*o,const float*d,int n,float lo,const float*far,int any,float*dist,int*tri){
 for(int r=0;r<n;r++){const float*O=o+3*r,*D=d+3*r; float best=far?far[r]:1e9f; int bt=-1; float iv[3]; for(int j=0;j<3;j++)iv[j]=1.f/(fabsf(D[j])<1e-9f?(D[j]<0?-1e-9f:1e-9f):D[j]); int st[96],sp=0; st[sp++]=0;
  while(sp){int k=st[--sp]; Nd*q=&b->nd[k]; float t0=0,t1=best; for(int j=0;j<3;j++){float a=(q->lo[j]-1e-5f-O[j])*iv[j],c=(q->hi[j]+1e-5f-O[j])*iv[j]; if(a>c){float s=a;a=c;c=s;} if(a>t0)t0=a; if(c<t1)t1=c;} if(t0>t1)continue;
   if(q->n<0){st[sp++]=k+1; st[sp++]=q->a; continue;}
   for(int i=q->a;i<q->a+q->n;i++){float*t=b->t+9*b->id[i]; float e1[3]={t[3]-t[0],t[4]-t[1],t[5]-t[2]},e2[3]={t[6]-t[0],t[7]-t[1],t[8]-t[2]}; float p[3]={D[1]*e2[2]-D[2]*e2[1],D[2]*e2[0]-D[0]*e2[2],D[0]*e2[1]-D[1]*e2[0]};
    float det=e1[0]*p[0]+e1[1]*p[1]+e1[2]*p[2]; if(fabsf(det)<1e-12f)continue; float f=1/det; float s[3]={O[0]-t[0],O[1]-t[1],O[2]-t[2]}; float u=f*(s[0]*p[0]+s[1]*p[1]+s[2]*p[2]); if(u<-1e-5f||u>1.00001f)continue;
    float g[3]={s[1]*e1[2]-s[2]*e1[1],s[2]*e1[0]-s[0]*e1[2],s[0]*e1[1]-s[1]*e1[0]}; float v=f*(D[0]*g[0]+D[1]*g[1]+D[2]*g[2]); if(v<-1e-5f||u+v>1.00001f)continue; float w=f*(e2[0]*g[0]+e2[1]*g[1]+e2[2]*g[2]); if(w>lo&&w<best){best=w;bt=b->id[i]; if(any){sp=0;break;}}}
  }
  dist[r]=bt<0?-1:best; tri[r]=bt;}}
'''
def _lib():
    f=os.path.join(tempfile.gettempdir(),"rays_%s.so"%hashlib.sha1(SRC.encode()).hexdigest()[:10])
    if not os.path.exists(f):
        c=f[:-3]+".c"; open(c,"w").write(SRC); subprocess.check_call(["gcc","-O3","-shared","-fPIC","-o",f+".new",c,"-lm"]); os.replace(f+".new",f)
    L=ctypes.CDLL(f); L.bv_new.restype=ctypes.c_void_p; return L
_L=None; _F=ctypes.POINTER(ctypes.c_float); _I=ctypes.POINTER(ctypes.c_int)
def tri(q):
    q=np.asarray(q,float); return np.concatenate([q[:,[0,1,2],:3],q[:,[0,2,3],:3]])
class Rays:
    def __init__(s,T):
        global _L
        if _L is None: _L=_lib()
        s.T=np.ascontiguousarray(np.asarray(T,np.float32).reshape(-1,9)).copy(); s.b=ctypes.c_void_p(_L.bv_new(s.T.ctypes.data_as(_F),len(s.T)))
    def cast(s,o,d,lo=1e-3,far=None,any_=False):
        """o, d: (n,3); distance to the first triangle (-1: none) and its number."""
        o=np.asarray(o,np.float32); d=np.asarray(d,np.float32); n=max(len(o),len(d)); o=np.ascontiguousarray(np.broadcast_to(o,(n,3))).copy(); d=np.ascontiguousarray(np.broadcast_to(d,(n,3))).copy(); D=np.zeros(n,np.float32); I=np.zeros(n,np.int32)
        f=None if far is None else np.ascontiguousarray(np.broadcast_to(np.asarray(far,np.float32),(n,))).copy()
        _L.bv_cast(s.b,o.ctypes.data_as(_F),d.ctypes.data_as(_F),n,ctypes.c_float(lo),None if f is None else f.ctypes.data_as(_F),int(any_),D.ctypes.data_as(_F),I.ctypes.data_as(_I)); return D,I
    def __del__(s):
        if getattr(s,"b",None) and _L is not None: _L.bv_del(s.b); s.b=None
