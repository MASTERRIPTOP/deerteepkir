#include <math.h>
#include <stdlib.h>
#include <string.h>
/* Perspective rasteriser for the cabin previews: near clipping, perspective correct texture, vertex shade. v: x y z u v s (camera space, looking down -Z) */
typedef struct{float x,y,z,u,v,s;}P;
static void tri(P a,P b,P c,float f,int W,int H,const unsigned char*tex,int TW,int TH,int mode,float*img,float*zb){
 float iz[3]={-1/a.z,-1/b.z,-1/c.z}; float X[3]={W*.5f+f*a.x*iz[0],W*.5f+f*b.x*iz[1],W*.5f+f*c.x*iz[2]},Y[3]={H*.5f-f*a.y*iz[0],H*.5f-f*b.y*iz[1],H*.5f-f*c.y*iz[2]};
 float d=(Y[1]-Y[2])*(X[0]-X[2])+(X[2]-X[1])*(Y[0]-Y[2]); if(fabsf(d)<1e-6f)return;
 int x0=fmaxf(0,floorf(fminf(X[0],fminf(X[1],X[2])))),x1=fminf(W-1,ceilf(fmaxf(X[0],fmaxf(X[1],X[2]))));
 int y0=fmaxf(0,floorf(fminf(Y[0],fminf(Y[1],Y[2])))),y1=fminf(H-1,ceilf(fmaxf(Y[0],fmaxf(Y[1],Y[2]))));
 for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){float px=x+.5f,py=y+.5f;
  float u=((Y[1]-Y[2])*(px-X[2])+(X[2]-X[1])*(py-Y[2]))/d,v=((Y[2]-Y[0])*(px-X[2])+(X[0]-X[2])*(py-Y[2]))/d,w=1-u-v; if(u<-1e-5f||v<-1e-5f||w<-1e-5f)continue;
  float q=u*iz[0]+v*iz[1]+w*iz[2]; int i=y*W+x; if(q<=zb[i])continue; float A=u*iz[0]/q,B=v*iz[1]/q,C=w*iz[2]/q;
  int tx=(A*a.u+B*b.u+C*c.u)*TW,ty=(A*a.v+B*b.v+C*c.v)*TH; if(tx<0)tx=0;if(ty<0)ty=0;if(tx>=TW)tx=TW-1;if(ty>=TH)ty=TH-1; const unsigned char*T=tex+4*(ty*TW+tx);
  float s=A*a.s+B*b.s+C*c.s; if(mode==0){if(T[3]<26)continue; zb[i]=q; for(int k=0;k<3;k++)img[3*i+k]=s*T[k];}
  else{float al=T[3]/255.f; for(int k=0;k<3;k++)img[3*i+k]=img[3*i+k]*(1-al)+al*s*T[k];}}}
void draw(int n,const float*V,float f,int W,int H,const unsigned char*tex,int TW,int TH,int mode,float*img,float*zb){
 for(int t=0;t<n;t++){P p[3],o[4];memcpy(p,V+18*t,72);int m=0;const float N=-.03f;
  for(int i=0;i<3;i++){P a=p[i],b=p[(i+1)%3];int ia=a.z<N,ib=b.z<N;if(ia)o[m++]=a;if(ia!=ib){float k=(N-a.z)/(b.z-a.z);P c={a.x+(b.x-a.x)*k,a.y+(b.y-a.y)*k,N,a.u+(b.u-a.u)*k,a.v+(b.v-a.v)*k,a.s+(b.s-a.s)*k};o[m++]=c;}}
  if(m<3)continue;tri(o[0],o[1],o[2],f,W,H,tex,TW,TH,mode,img,zb);if(m==4)tri(o[0],o[2],o[3],f,W,H,tex,TW,TH,mode,img,zb);}}
/* ambient occlusion: share of the hemisphere that is open within reach, for n points with normals against m triangles */
static float hit(const float*o,const float*d,const float*T,float R){const float*a=T,*e1=T+3,*e2=T+6;float px=d[1]*e2[2]-d[2]*e2[1],py=d[2]*e2[0]-d[0]*e2[2],pz=d[0]*e2[1]-d[1]*e2[0];
 float det=e1[0]*px+e1[1]*py+e1[2]*pz;if(fabsf(det)<1e-12f)return R;float inv=1/det,tx=o[0]-a[0],ty=o[1]-a[1],tz=o[2]-a[2];float u=(tx*px+ty*py+tz*pz)*inv;if(u<0||u>1)return R;
 float qx=ty*e1[2]-tz*e1[1],qy=tz*e1[0]-tx*e1[2],qz=tx*e1[1]-ty*e1[0];float v=(d[0]*qx+d[1]*qy+d[2]*qz)*inv;if(v<0||u+v>1)return R;float t=(e2[0]*qx+e2[1]*qy+e2[2]*qz)*inv;return t>.002f&&t<R?t:R;}
void ao(int n,const float*P0,const float*N0,int m,const float*tris,const float*c,int rays,const float*dir,float R,float*out){
 int*near=malloc(sizeof(int)*m);
 for(int i=0;i<n;i++){const float*p=P0+3*i,*nn=N0+3*i;int k=0;for(int j=0;j<m;j++){float dx=c[4*j]-p[0],dy=c[4*j+1]-p[1],dz=c[4*j+2]-p[2],r=R+c[4*j+3];if(dx*dx+dy*dy+dz*dz<r*r)near[k++]=j;}
  float o[3]={p[0]+nn[0]*.004f,p[1]+nn[1]*.004f,p[2]+nn[2]*.004f},sum=0,tot=0;
  for(int r=0;r<rays;r++){const float*d=dir+3*r;float w=d[0]*nn[0]+d[1]*nn[1]+d[2]*nn[2];if(w<=.02f)continue;float t=R;for(int j=0;j<k;j++){float h=hit(o,d,tris+9*near[j],t);if(h<t){t=h;if(t<.02f)break;}}sum+=w*t/R;tot+=w;}
  out[i]=tot>0?sum/tot:1;}
 free(near);}
