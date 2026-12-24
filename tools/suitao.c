#include <math.h>
/* contact shade: how much of the space over a texel is taken by other pieces. s: centre 3, rows of the turn 9, half sizes 3, radius 1 */
void ao(int n,const float*p,const float*nr,int m,const float*s,float*out){
 static const float T[5]={.22f,.55f,1.1f,2.1f,3.6f},W[5]={.26f,.26f,.22f,.15f,.11f};
 for(int i=0;i<n;i++){float o=0;for(int k=0;k<5;k++){float t=T[k],q[3],best=t;for(int c=0;c<3;c++)q[c]=p[3*i+c]+nr[3*i+c]*t;
  for(int j=0;j<m;j++){const float*b=s+16*j;float d[3]={q[0]-b[0],q[1]-b[1],q[2]-b[2]};float R=b[12]+b[13]+b[14]+4;if(d[0]*d[0]+d[1]*d[1]+d[2]*d[2]>R*R)continue;
   float e[3],in=-1e9f,l=0;for(int c=0;c<3;c++){float v=fabsf(d[0]*b[3+c]+d[1]*b[6+c]+d[2]*b[9+c])-(b[12+c]-b[15]);e[c]=v;if(v>in)in=v;if(v>0)l+=v*v;}
   float f=(in<0?in:sqrtf(l))-b[15];if(f<best)best=f;}
  float h=(t-best)/t;if(h>1.25f)h=1.25f;if(h>0)o+=W[k]*h;}
  out[i]=o;}}
static float h3(int x,int y,int z,int s){unsigned h=x*374761393u+y*668265263u+z*2147483647u+s*1274126177u;h=(h^(h>>13))*1274126177u;h^=h>>16;return (h&0xffffff)/8388607.5f-1;}
void noise(int n,const float*p,float sx,float sy,float sz,int seed,float*out){for(int i=0;i<n;i++){float x=p[3*i]/sx+71.3f,y=p[3*i+1]/sy+37.7f,z=p[3*i+2]/sz+53.1f;int X=floorf(x),Y=floorf(y),Z=floorf(z);x-=X;y-=Y;z-=Z;x=x*x*(3-2*x);y=y*y*(3-2*y);z=z*z*(3-2*z);
 float r=0;for(int a=0;a<8;a++){int i1=a&1,j=a>>1&1,k=a>>2;r+=h3(X+i1,Y+j,Z+k,seed)*(i1?x:1-x)*(j?y:1-y)*(k?z:1-z);}out[i]=r;}}
