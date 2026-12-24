#include <math.h>
void rast(int n,const float*p,const float*nr,const float*uv,const unsigned char*al,int W,int H,const unsigned char*tex,int T,float*img,float*zb){
 for(int t=0;t<n;t++){const float*a=p+9*t,*b=a+3,*c=a+6;
  float d=(b[1]-c[1])*(a[0]-c[0])+(c[0]-b[0])*(a[1]-c[1]); if(fabsf(d)<1e-7f)continue;
  int x0=fmaxf(0,floorf(fminf(a[0],fminf(b[0],c[0])))),x1=fminf(W-1,ceilf(fmaxf(a[0],fmaxf(b[0],c[0]))));
  int y0=fmaxf(0,floorf(fminf(a[1],fminf(b[1],c[1])))),y1=fminf(H-1,ceilf(fmaxf(a[1],fmaxf(b[1],c[1]))));
  for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){float X=x+.5f,Y=y+.5f;
   float u=((b[1]-c[1])*(X-c[0])+(c[0]-b[0])*(Y-c[1]))/d,v=((c[1]-a[1])*(X-c[0])+(a[0]-c[0])*(Y-c[1]))/d,w=1-u-v;
   if(u<-1e-5f||v<-1e-5f||w<-1e-5f)continue; float z=u*a[2]+v*b[2]+w*c[2]; int i=y*W+x; if(z>=zb[i])continue;
   const float*N=nr+9*t,*q=uv+6*t; float m[3];for(int k=0;k<3;k++)m[k]=u*N[k]+v*N[3+k]+w*N[6+k];
   float l=sqrtf(m[0]*m[0]+m[1]*m[1]+m[2]*m[2])+1e-9f;for(int k=0;k<3;k++)m[k]/=l;
   int tx=(u*q[0]+v*q[2]+w*q[4])*T,ty=(1-(u*q[1]+v*q[3]+w*q[5]))*T; if(tx<0)tx=0;if(ty<0)ty=0;if(tx>=T)tx=T-1;if(ty>=T)ty=T-1;
   const unsigned char*C=tex+4*(ty*T+tx); if(C[3]<8)continue;
   /* vanilla entity light: ambient .4 + .6*two directional lamps, light space = world */
   float L0=m[0]*.1617f+m[1]*.8085f-m[2]*.5659f,L1=-m[0]*.1617f+m[1]*.8085f+m[2]*.5659f; if(L0<0)L0=0;if(L1<0)L1=0;
   float s=.4f+.6f*(L0+L1); if(s>1)s=1; float A=al[t]?C[3]/255.f:1; if(!al[t])zb[i]=z;
   for(int k=0;k<3;k++)img[3*i+k]=img[3*i+k]*(1-A)+A*s*C[k];}}}
