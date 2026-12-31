// Which of the rays from a point get away between the triangles. gcc -O3 -march=native -ffast-math -shared -fPIC -o leak.so leak.c -lm
#include <math.h>
int away(const float*p,int m,const float*T,int rays,const float*dir,unsigned char*out){
 int n=0;
 for(int r=0;r<rays;r++){const float*d=dir+3*r;int hit=0;
  for(int j=0;j<m&&!hit;j++){const float*t=T+9*j,*a=t+3,*b=t+6;
   float hx=d[1]*b[2]-d[2]*b[1],hy=d[2]*b[0]-d[0]*b[2],hz=d[0]*b[1]-d[1]*b[0],D=a[0]*hx+a[1]*hy+a[2]*hz;if(fabsf(D)<1e-12f)continue;float f=1/D;
   float sx=p[0]-t[0],sy=p[1]-t[1],sz=p[2]-t[2],u=f*(sx*hx+sy*hy+sz*hz);if(u<-1e-4f||u>1.0001f)continue;
   float qx=sy*a[2]-sz*a[1],qy=sz*a[0]-sx*a[2],qz=sx*a[1]-sy*a[0],v=f*(d[0]*qx+d[1]*qy+d[2]*qz);if(v<-1e-4f||u+v>1.0001f)continue;
   float w=f*(b[0]*qx+b[1]*qy+b[2]*qz);if(w>1e-4f)hit=1;}
  out[r]=!hit;n+=!hit;}
 return n;}
// Which points are seen from e: nothing lies between.
void seen(const float*e,int m,const float*T,int k,const float*pt,unsigned char*out){
 for(int r=0;r<k;r++){const float d[3]={pt[3*r]-e[0],pt[3*r+1]-e[1],pt[3*r+2]-e[2]};int hit=0;
  for(int j=0;j<m&&!hit;j++){const float*t=T+9*j,*a=t+3,*b=t+6;
   float hx=d[1]*b[2]-d[2]*b[1],hy=d[2]*b[0]-d[0]*b[2],hz=d[0]*b[1]-d[1]*b[0],D=a[0]*hx+a[1]*hy+a[2]*hz;if(fabsf(D)<1e-14f)continue;float f=1/D;
   float sx=e[0]-t[0],sy=e[1]-t[1],sz=e[2]-t[2],u=f*(sx*hx+sy*hy+sz*hz);if(u<0||u>1)continue;
   float qx=sy*a[2]-sz*a[1],qy=sz*a[0]-sx*a[2],qz=sx*a[1]-sy*a[0],v=f*(d[0]*qx+d[1]*qy+d[2]*qz);if(v<0||u+v>1)continue;
   float w=f*(b[0]*qx+b[1]*qy+b[2]*qz);if(w>1e-3f&&w<.9985f)hit=1;}
  out[r]=!hit;}}
