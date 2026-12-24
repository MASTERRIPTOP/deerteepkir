/* Orthographic map of a mesh: for every pixel the nearest triangle, its depth and texture coordinates. p: x y d u v, nine corners' worth per triangle. */
#include <math.h>
void ortho(int n,const float*p,int W,int H,float*z,int*id,float*uv){
 for(int i=0;i<W*H;i++){z[i]=-1e9f;id[i]=-1;}
 for(int t=0;t<n;t++){ const float*a=p+t*15,*b=a+5,*c=a+10; float A=(b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]); if(fabsf(A)<1e-9f)continue;
  int x0=(int)floorf(fminf(a[0],fminf(b[0],c[0]))),x1=(int)ceilf(fmaxf(a[0],fmaxf(b[0],c[0]))),y0=(int)floorf(fminf(a[1],fminf(b[1],c[1]))),y1=(int)ceilf(fmaxf(a[1],fmaxf(b[1],c[1])));
  if(x0<0)x0=0;if(y0<0)y0=0;if(x1>W)x1=W;if(y1>H)y1=H;
  for(int y=y0;y<y1;y++)for(int x=x0;x<x1;x++){ float X=x+.5f,Y=y+.5f,u=((b[0]-X)*(c[1]-Y)-(b[1]-Y)*(c[0]-X))/A,v=((c[0]-X)*(a[1]-Y)-(c[1]-Y)*(a[0]-X))/A,w=1-u-v; if(u<-1e-4f||v<-1e-4f||w<-1e-4f)continue;
   float d=u*a[2]+v*b[2]+w*c[2]; int i=y*W+x; if(d>z[i]){z[i]=d;id[i]=t;uv[i*2]=u*a[3]+v*b[3]+w*c[3];uv[i*2+1]=u*a[4]+v*b[4]+w*c[4];}}}
}
