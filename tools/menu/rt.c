// gcc -O3 -march=native -ffast-math -shared -fPIC rt.c -o rt.so -lm -lpthread
// A small path tracer for pictures of a world of blocks: textures stay in pixels, low sun, haze, lamps, puddles, glass.
#include <math.h>
#include <pthread.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
typedef struct{float x,y,z;}V; typedef struct{float lo[3],hi[3];int a,n;}Node; // inner: a = right child, left is next; leaf: a = first, n > 0
static inline V v3(float x,float y,float z){V r={x,y,z};return r;} static inline V add(V a,V b){return v3(a.x+b.x,a.y+b.y,a.z+b.z);} static inline V sub(V a,V b){return v3(a.x-b.x,a.y-b.y,a.z-b.z);} static inline V mul(V a,float s){return v3(a.x*s,a.y*s,a.z*s);} static inline V had(V a,V b){return v3(a.x*b.x,a.y*b.y,a.z*b.z);}
static inline float dot(V a,V b){return a.x*b.x+a.y*b.y+a.z*b.z;} static inline V cross(V a,V b){return v3(a.y*b.z-a.z*b.y,a.z*b.x-a.x*b.z,a.x*b.y-a.y*b.x);} static inline V norm(V a){return mul(a,1.f/sqrtf(dot(a,a)+1e-20f));} static inline float lum(V a){return .3f*a.x+.59f*a.y+.11f*a.z;}
static int NT; static const float*P,*UV; static const int*TX; static const uint8_t*FL; static const float*EM; static Node*N; static int NN; static int*IX; static float*TP; // TP: v0,e1,e2 per triangle in leaf order
static const uint8_t*TD; static const int64_t*TO; static const int*TW,*TH; static V SUN,SUNC,SKYH,SKYZ,FOGC; static float SUNR,FOG,FOGY,FOGMAX; static int CLOUD; static const float*LG; static int NL; static float LTOT; static float WET;
typedef struct{uint32_t s;}Rng; static inline float rnd(Rng*r){r->s^=r->s<<13;r->s^=r->s>>17;r->s^=r->s<<5;return (r->s>>8)*(1.f/16777216.f);}
static float*CB; static int cmpax; 
static int build(int lo,int hi,int*ix,const float*bb){
  int me=NN++; Node*n=&N[me]; float cl[3]={1e30f,1e30f,1e30f},ch[3]={-1e30f,-1e30f,-1e30f}; for(int k=0;k<3;k++){n->lo[k]=1e30f;n->hi[k]=-1e30f;}
  for(int i=lo;i<hi;i++){const float*b=bb+ix[i]*6; for(int k=0;k<3;k++){ if(b[k]<n->lo[k])n->lo[k]=b[k]; if(b[k+3]>n->hi[k])n->hi[k]=b[k+3]; float c=(b[k]+b[k+3])*.5f; if(c<cl[k])cl[k]=c; if(c>ch[k])ch[k]=c; }}
  int cnt=hi-lo; if(cnt<=3){n->a=lo;n->n=cnt;return me;}
  float best=1e30f; int bax=-1,bs=0; enum{B=16};
  for(int ax=0;ax<3;ax++){ float w=ch[ax]-cl[ax]; if(w<1e-6f) continue; int c[B]={0}; float bl[B][6]; for(int i=0;i<B;i++) for(int k=0;k<3;k++){bl[i][k]=1e30f;bl[i][k+3]=-1e30f;}
    for(int i=lo;i<hi;i++){const float*b=bb+ix[i]*6; int q=(int)(((b[ax]+b[ax+3])*.5f-cl[ax])/w*B); if(q>=B)q=B-1; c[q]++; for(int k=0;k<3;k++){if(b[k]<bl[q][k])bl[q][k]=b[k]; if(b[k+3]>bl[q][k+3])bl[q][k+3]=b[k+3];}}
    float ra[B]; int rc[B]; float r[6]={1e30f,1e30f,1e30f,-1e30f,-1e30f,-1e30f}; int s=0; for(int i=B-1;i>0;i--){ s+=c[i]; for(int k=0;k<3;k++){if(bl[i][k]<r[k])r[k]=bl[i][k]; if(bl[i][k+3]>r[k+3])r[k+3]=bl[i][k+3];} float dx=r[3]-r[0],dy=r[4]-r[1],dz=r[5]-r[2]; ra[i]=s?dx*dy+dy*dz+dz*dx:0; rc[i]=s; }
    float l[6]={1e30f,1e30f,1e30f,-1e30f,-1e30f,-1e30f}; s=0; for(int i=0;i<B-1;i++){ s+=c[i]; for(int k=0;k<3;k++){if(bl[i][k]<l[k])l[k]=bl[i][k]; if(bl[i][k+3]>l[k+3])l[k+3]=bl[i][k+3];} if(!s||!rc[i+1])continue; float dx=l[3]-l[0],dy=l[4]-l[1],dz=l[5]-l[2]; float cost=(dx*dy+dy*dz+dz*dx)*s+ra[i+1]*rc[i+1]; if(cost<best){best=cost;bax=ax;bs=i;} } }
  int m; if(bax<0) m=(lo+hi)/2; else { float w=ch[bax]-cl[bax]; int i=lo,j=hi-1; while(i<=j){ const float*b=bb+ix[i]*6; int q=(int)(((b[bax]+b[bax+3])*.5f-cl[bax])/w*B); if(q>=B)q=B-1; if(q<=bs)i++; else{int t=ix[i];ix[i]=ix[j];ix[j]=t;j--;} } m=i; if(m==lo||m==hi) m=(lo+hi)/2; }
  n->n=0; build(lo,m,ix,bb); int r=build(m,hi,ix,bb); N[me].a=r; return me; }
typedef struct{float t,u,v;int i;}Hit;
static inline int texel(int i,float u,float v,float*c){ const float*q=UV+i*6; float a=q[0]*(1-u-v)+q[2]*u+q[4]*v,b=q[1]*(1-u-v)+q[3]*u+q[5]*v; int t=TX[i],w=TW[t],h=TH[t]; int x=(int)floorf(a*w),y=(int)floorf(b*h); x%=w; if(x<0)x+=w; y%=h; if(y<0)y+=h; const uint8_t*p=TD+TO[t]+((int64_t)y*w+x)*4; c[0]=p[0];c[1]=p[1];c[2]=p[2]; return p[3]; }
static inline int box(const Node*n,const float*o,const float*id,float tm,float*tn){ float a=0,b=tm; for(int k=0;k<3;k++){ float t0=(n->lo[k]-o[k])*id[k],t1=(n->hi[k]-o[k])*id[k]; float mn=t0<t1?t0:t1,mx=t0<t1?t1:t0; if(mn>a)a=mn; if(mx<b)b=mx; } *tn=a; return a<=b; }
// any: returns light that gets through (glass takes a little)
static int trace(V o,V d,float tmax,Hit*h,int any,float*thru){
  float O[3]={o.x,o.y,o.z},I[3]={1.f/(fabsf(d.x)<1e-9f?1e-9f:d.x),1.f/(fabsf(d.y)<1e-9f?1e-9f:d.y),1.f/(fabsf(d.z)<1e-9f?1e-9f:d.z)}; int st[64],sp=0,c=0; float tn; h->t=tmax; h->i=-1; if(!box(&N[0],O,I,h->t,&tn)) return 0;
  for(;;){ const Node*n=&N[c]; if(n->n){ for(int k=n->a;k<n->a+n->n;k++){ const float*q=TP+k*9; V e1=v3(q[3],q[4],q[5]),e2=v3(q[6],q[7],q[8]),p=cross(d,e2); float det=dot(e1,p); if(fabsf(det)<1e-12f)continue; float iv=1.f/det; V s=v3(o.x-q[0],o.y-q[1],o.z-q[2]); float u=dot(s,p)*iv; if(u<0||u>1)continue; V r=cross(s,e1); float v=dot(d,r)*iv; if(v<0||u+v>1)continue; float t=dot(e2,r)*iv; if(t<=1e-4f||t>=h->t)continue; int id=IX[k]; uint8_t f=FL[id];
          if(any){ if(f==1){*thru*=.72f;continue;} if(f==4||f==5){float cc[3]; int al=texel(id,u,v,cc); if(al<8)continue; if(al<250){*thru*=1-al/255.f*.9f; if(*thru<.02f)return 1; continue;}} return 1; }
          if(f==4||f==5){float cc[3]; if(texel(id,u,v,cc)<8)continue;} h->t=t;h->u=u;h->v=v;h->i=id; } if(!sp)break; c=st[--sp]; continue; }
    int a=c+1,b=n->a; float ta,tb; int ha=box(&N[a],O,I,h->t,&ta),hb=box(&N[b],O,I,h->t,&tb); if(ha&&hb){ if(ta<=tb){st[sp++]=b;c=a;}else{st[sp++]=a;c=b;} } else if(ha)c=a; else if(hb)c=b; else { if(!sp)break; c=st[--sp]; } }
  return h->i>=0; }
static float hash(int x,int z){ uint32_t h=x*374761393u+z*668265263u; h=(h^(h>>13))*1274126177u; return ((h^(h>>16))&0xffffff)/16777216.f; }
static float vn(float x,float z){ int i=(int)floorf(x),j=(int)floorf(z); float a=x-i,b=z-j; a=a*a*(3-2*a);b=b*b*(3-2*b); return (hash(i,j)*(1-a)+hash(i+1,j)*a)*(1-b)+(hash(i,j+1)*(1-a)+hash(i+1,j+1)*a)*b; }
static V sky(V d){ float y=d.y<0?0:d.y>1?1:d.y; float k=(1-y)*(1-y)*(1-y)*(1-y)*(1-y); V c=add(mul(SKYH,k),mul(SKYZ,1-k)); float s=dot(d,SUN); if(s<0)s=0; if(s>1)s=1; float g=.55f*powf(s,6)+1.6f*powf(s,48)+5.f*powf(s,900); c=add(c,mul(SUNC,g*.045f)); return c; }
static V onb(V n,float a,float b,float c){ V t=fabsf(n.y)<.99f?norm(cross(v3(0,1,0),n)):v3(1,0,0),s=cross(n,t); return add(add(mul(t,a),mul(s,b)),mul(n,c)); }
static V cosd(V n,Rng*r){ float a=6.2831853f*rnd(r),q=sqrtf(rnd(r)); return onb(n,cosf(a)*q,sinf(a)*q,sqrtf(1-q*q)); }
static V sunlight(V p,V n,Rng*r){ float a=6.2831853f*rnd(r),q=SUNR*sqrtf(rnd(r)); V d=norm(onb(SUN,cosf(a)*q,sinf(a)*q,1)); float k=n.x==0&&n.y==0&&n.z==0?1:dot(n,d); if(k<=0||SUNC.x<=0) return v3(0,0,0); Hit h; float th=1; if(trace(p,d,1e9f,&h,1,&th)) return v3(0,0,0); return mul(SUNC,k*th); }
static V lamps(V p,V n,Rng*r){ if(!NL) return v3(0,0,0); float w=rnd(r)*LTOT; int i=0; while(i<NL-1&&w>LG[i*16+15]) i++; const float*l=LG+i*16; float a=rnd(r),b=rnd(r); V q=v3(l[0]+l[3]*a+l[6]*b,l[1]+l[4]*a+l[7]*b,l[2]+l[5]*a+l[8]*b),d=sub(q,p); float d2=dot(d,d),D=sqrtf(d2); d=mul(d,1/D); V ln=v3(l[9],l[10],l[11]); float c1=n.x==0&&n.y==0&&n.z==0?1:dot(n,d),c2=-dot(ln,d); if(c1<=0||c2<=0) return v3(0,0,0); Hit h; float th=1; if(trace(p,d,D-.02f,&h,1,&th)) return v3(0,0,0); V c=v3(l[12],l[13],l[14]); float area=sqrtf(dot(cross(v3(l[3],l[4],l[5]),v3(l[6],l[7],l[8])),cross(v3(l[3],l[4],l[5]),v3(l[6],l[7],l[8])))); float prob=lum(c)*area/LTOT; return mul(c,c1*c2/(d2+.05f)*area/prob*th/3.14159f); }
// colour along a ray. a0,n0,z0: albedo, normal and depth of what one sees first; sp: the part that is a reflection
static V path(V o,V d,Rng*r,V*a0,V*n0,float*z0,V*spec,V*haze){
  V L=v3(0,0,0),T=v3(1,1,1); *a0=v3(1,1,1); *n0=v3(0,0,0); *z0=1e5f; *spec=v3(0,0,0); *haze=v3(0,0,0); int mirror=0,seen=0;
  for(int b=0;b<6;b++){ Hit h; float th; int hit=trace(o,d,1e9f,&h,0,&th); float t=hit?h.t:1e5f;
    if(b==0&&FOG>0){ float m=t<FOGMAX?t:FOGMAX,s=rnd(r)*m; V p=add(o,mul(d,s)); float dn=FOG*(p.y>FOGY?expf(-(p.y-FOGY)*.12f):1); V in=sunlight(p,v3(0,0,0),r); float c=dot(d,SUN),g=.62f,gb=1+g*g-2*g*c,ph; gb=gb<1e-3f?1e-3f:gb; ph=(1-g*g)/(4*3.14159f*gb*sqrtf(gb)); V lm=lamps(p,v3(0,0,0),r); *haze=add(mul(in,ph*dn*m*expf(-FOG*s)),mul(lm,.08f*dn*m)); }
    if(!hit){ V s=sky(d); if(b==0||mirror){} V c=had(T,s); if(!seen){*a0=v3(1,1,1);} if(mirror&&seen)*spec=add(*spec,c); else L=add(L,c); if(!seen)*z0=1e5f; return L; }
    int i=h.i; V p=add(o,mul(d,h.t)); const float*q=P+i*9; V e1=v3(q[3]-q[0],q[4]-q[1],q[5]-q[2]),e2=v3(q[6]-q[0],q[7]-q[1],q[8]-q[2]),n=norm(cross(e1,e2)); if(dot(n,d)>0) n=mul(n,-1); float c[3]; int al=texel(i,h.u,h.v,c); V alb=v3(powf(c[0]/255.f,2.2f),powf(c[1]/255.f,2.2f),powf(c[2]/255.f,2.2f)); uint8_t f=FL[i];
    float cs=-dot(n,d),ck=1-cs; ck=ck<0?0:ck; float fr=.04f+.96f*ck*ck*ck*ck*ck;
    if(f==1){ if(rnd(r)<fr*1.3f){ o=add(p,mul(n,1e-3f)); d=norm(sub(d,mul(n,2*dot(d,n)))); mirror=1; if(!seen){*n0=n;*z0=t;*a0=v3(1,1,1);seen=1;} } else { float k=al/255.f; T=had(T,add(mul(v3(1,1,1),1-k*.75f),mul(alb,k*.75f))); o=add(p,mul(d,1e-3f)); b-=(b>0&&rnd(r)<.5f); } continue; }
    if(f==5&&al<250){ // smoke and fire: a veil
      float k=al/255.f; if(rnd(r)>=k){ o=add(p,mul(d,1e-3f)); if(b)b--; continue; } }
    if(EM[i]>0){ V e=mul(alb,EM[i]); if(b==0||mirror||!NL||f==5){ V x=had(T,e); if(!seen){*a0=v3(1,1,1);*z0=t;*n0=n;} if(mirror&&seen)*spec=add(*spec,x); else L=add(L,x); } if(f!=5||1) return L; }
    float gl=0,ro=0,dk=1; if(f==3){ float w=vn(p.x*.23f+7,p.z*.23f)*.65f+vn(p.x*.9f,p.z*.9f+3)*.35f; w=(w-(1-WET))*9; w=w<0?0:w>1?1:w; gl=.25f+.75f*w; ro=.30f*(1-w)+.012f; dk=1-.55f*w; } else if(f==2){ gl=.55f; ro=.30f; } else if(f==6){ gl=1; ro=.18f; }
    if(!seen){ *a0=mul(alb,dk); *n0=n; *z0=t; }
    if(gl>0&&rnd(r)<fr*gl*(b?1:1)){ V m=norm(add(n,mul(v3(rnd(r)-.5f,rnd(r)-.5f,rnd(r)-.5f),ro*1.4f))); V rd=sub(d,mul(m,2*dot(d,m))); if(dot(rd,n)<=0) rd=sub(d,mul(n,2*dot(d,n))); o=add(p,mul(n,1.5e-3f)); d=norm(rd); if(!seen||mirror)mirror=1; seen=1; if(b>3)return L; continue; }
    seen=1; T=had(T,mul(alb,dk)); V po=add(p,mul(n,1.5e-3f)); V li=add(sunlight(po,n,r),lamps(po,n,r)); V x=had(T,li); if(b>0){ float m=lum(x); if(m>6) x=mul(x,6/m); } if(mirror)*spec=add(*spec,x); else L=add(L,x);
    float pr=lum(T); pr=pr>.95f?.95f:pr<.08f?.08f:pr; if(b>1){ if(rnd(r)>pr) return L; T=mul(T,1/pr); } o=po; d=cosd(n,r); if(mirror&&b>0){} }
  return L; }
static int W,H,SPP,ROW; static V CO,CF,CR,CU; static float*OC,*OA,*ON_,*OZ,*OS,*OH; static pthread_mutex_t MX=PTHREAD_MUTEX_INITIALIZER; static float APER,FOCUS;
static void*work(void*z){ for(;;){ pthread_mutex_lock(&MX); int y=ROW++; pthread_mutex_unlock(&MX); if(y>=H) return 0; Rng r={(uint32_t)(y*7919+17)*2654435761u|1}; for(int k=0;k<9;k++)rnd(&r);
    for(int x=0;x<W;x++){ V c=v3(0,0,0),a=c,n=c,s=c,hz=c; float zz=0; for(int k=0;k<SPP;k++){ float jx=rnd(&r)+rnd(&r)-.5f,jy=rnd(&r)+rnd(&r)-.5f; V d=add(CF,add(mul(CR,(x+jx)/W*2-1),mul(CU,1-(y+jy)/H*2))); V o=CO; if(APER>0){ V f=add(CO,mul(d,FOCUS)); float an=6.2831853f*rnd(&r),q=APER*sqrtf(rnd(&r)); o=add(o,add(mul(norm(CR),cosf(an)*q),mul(norm(CU),sinf(an)*q))); d=sub(f,o); } d=norm(d); V a0,n0,sp,ha; float z0; V l=path(o,d,&r,&a0,&n0,&z0,&sp,&ha); float m=lum(l); if(m>40) l=mul(l,40/m); m=lum(sp); if(m>3.5f) sp=mul(sp,3.5f/m); c=add(c,l); a=add(a,a0); n=add(n,n0); s=add(s,sp); hz=add(hz,ha); zz+=z0; }
      int64_t i=(int64_t)y*W+x; float q=1.f/SPP; OC[i*3]=c.x*q;OC[i*3+1]=c.y*q;OC[i*3+2]=c.z*q; OA[i*3]=a.x*q;OA[i*3+1]=a.y*q;OA[i*3+2]=a.z*q; ON_[i*3]=n.x*q;ON_[i*3+1]=n.y*q;ON_[i*3+2]=n.z*q; OS[i*3]=s.x*q;OS[i*3+1]=s.y*q;OS[i*3+2]=s.z*q; OH[i*3]=hz.x*q;OH[i*3+1]=hz.y*q;OH[i*3+2]=hz.z*q; OZ[i]=zz*q; } } }
void render(int nt,const float*p,const float*uv,const int*tx,const uint8_t*fl,const float*em,const uint8_t*td,const int64_t*to,const int*tw,const int*thh,const float*lg,int nl,const float*g,int w,int h,int spp,int threads,float*oc,float*oa,float*on,float*oz,float*os,float*oh){
  NT=nt;P=p;UV=uv;TX=tx;FL=fl;EM=em;TD=td;TO=to;TW=tw;TH=thh;LG=lg;NL=nl;LTOT=nl?lg[(nl-1)*16+15]:0; CO=v3(g[0],g[1],g[2]);CF=v3(g[3],g[4],g[5]);CR=v3(g[6],g[7],g[8]);CU=v3(g[9],g[10],g[11]); SUN=norm(v3(g[12],g[13],g[14]));SUNC=v3(g[15],g[16],g[17]);SUNR=g[18];SKYH=v3(g[19],g[20],g[21]);SKYZ=v3(g[22],g[23],g[24]);FOG=g[25];FOGY=g[26];FOGMAX=g[27];WET=g[28];APER=g[29];FOCUS=g[30];
  W=w;H=h;SPP=spp;ROW=0;OC=oc;OA=oa;ON_=on;OZ=oz;OS=os;OH=oh; float*bb=malloc(sizeof(float)*6*nt); IX=malloc(sizeof(int)*nt); N=malloc(sizeof(Node)*(2*nt+4)); NN=0;
  for(int i=0;i<nt;i++){ IX[i]=i; for(int k=0;k<3;k++){ float a=p[i*9+k],b=p[i*9+3+k],c=p[i*9+6+k]; bb[i*6+k]=fminf(a,fminf(b,c))-1e-5f; bb[i*6+3+k]=fmaxf(a,fmaxf(b,c))+1e-5f; } } build(0,nt,IX,bb); TP=malloc(sizeof(float)*9*nt); for(int k=0;k<nt;k++){ const float*q=p+IX[k]*9; for(int j=0;j<3;j++){TP[k*9+j]=q[j];TP[k*9+3+j]=q[3+j]-q[j];TP[k*9+6+j]=q[6+j]-q[j];} } free(bb);
  pthread_t t[16]; for(int i=0;i<threads;i++) pthread_create(t+i,0,work,0); for(int i=0;i<threads;i++) pthread_join(t[i],0); free(IX);free(N);free(TP); }
// smooths light that has been divided by the colour of the surface: normals, distance and brightness stop it
void atrous(int w,int h,const float*c,const float*n,const float*z,float*o,int step,float sl){ static const float K[3]={.375f,.25f,.0625f}; for(int y=0;y<h;y++) for(int x=0;x<w;x++){ int64_t i=(int64_t)y*w+x; float s[3]={0,0,0},ws=0,l0=.3f*c[i*3]+.59f*c[i*3+1]+.11f*c[i*3+2]; for(int b=-2;b<=2;b++) for(int a=-2;a<=2;a++){ int X=x+a*step,Y=y+b*step; if(X<0||Y<0||X>=w||Y>=h) continue; int64_t j=(int64_t)Y*w+X; float nn=n[i*3]*n[j*3]+n[i*3+1]*n[j*3+1]+n[i*3+2]*n[j*3+2],q=1; float ni=n[i*3]*n[i*3]+n[i*3+1]*n[i*3+1]+n[i*3+2]*n[i*3+2]; if(ni>.2f){ if(nn<.2f) continue; q=nn/ni; q=q>1?1:q; q=q*q*q*q; q=q*q*q*q; } else if(nn>.21f) continue; float dz=fabsf(z[i]-z[j])/(z[i]*.012f*step+.02f); float l=.3f*c[j*3]+.59f*c[j*3+1]+.11f*c[j*3+2]; float k=K[abs(a)]*K[abs(b)]*q*expf(-dz-fabsf(l-l0)/(sl*(l0+l)*.5f+.02f)); ws+=k; for(int m=0;m<3;m++) s[m]+=c[j*3+m]*k; } for(int m=0;m<3;m++) o[i*3+m]=ws>1e-12f?s[m]/ws:c[i*3+m]; } }
