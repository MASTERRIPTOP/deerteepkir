# -*- coding: utf-8 -*-
"""Pictures of the army blocks: 32 by 32 pixels, drawn by rule, nothing taken from the game."""
import numpy as np, math, os
from PIL import Image
from scipy import ndimage as nd
S=32
def R(s): return np.random.default_rng(s)
def noise(s,sig,n=S,m=None):
    a=nd.gaussian_filter(R(s).normal(size=(n,m or n)),sig,mode="wrap"); a-=a.min(); return a/a.max()
def col(c,h=S,w=S): return np.ones((h,w,3))*np.array(c,float)
def grit(a,s,k=4.): return a+R(s).normal(0,k,a.shape[:2])[...,None]
def quant(a,q=6): return np.round(a/q)*q
def rgba(a,m=None): return np.dstack([a,np.full(a.shape[:2],255.) if m is None else m*255.])
yy,xx=np.mgrid[:S,:S]
def bevel(a,x0,y0,x1,y1,hi=1.22,lo=.70):
    """light above and on the left, dark below and on the right; x1,y1 not included"""
    a[y0,x0:x1]*=hi; a[y0:y1,x0]*=(hi+1)/2; a[y1-1,x0:x1]*=lo; a[y0:y1,x1-1]*=(lo+1)/2; return a
def bolt(a,x,y,c=1.35): a[y:y+2,x:x+2]*=.72; a[y,x]*=c/.72*1.15; return a
def concrete(c,s,pores=22,k=.13):
    a=col(c)*(1+k*(noise(s,3.2)-.5)*2+.10*(noise(s+1,.8)-.5)*2)[...,None]; r=R(s+2)
    for _ in range(pores): y,x=r.integers(0,S,2); a[y,x]*=.74; a[(y+1)%S,x]*=1.08
    return quant(grit(a,s+3,2.5),4)
def plate(a,n=1):
    q=S//n
    for i in range(n):
        for j in range(n): bevel(a,i*q,j*q,i*q+q,j*q+q,1.14,.66)
    return a
def cracks(a,s,n=5,L=26):
    r=R(s)
    for _ in range(n):
        y,x=r.uniform(0,S,2); t=r.uniform(0,6.3)
        for _ in range(L):
            i,j=int(y)%S,int(x)%S; a[i,j]*=.52; a[(i+1)%S,j]*=1.12; t+=r.normal(0,.55); y+=math.sin(t); x+=math.cos(t)
    return a
def rebar(c,s):
    a=concrete(c,s); h=noise(s+9,2.6)>.60; e=h^nd.binary_erosion(h,border_value=1); d=a.copy(); d[h]=np.array((58,54,50)); d[h]+=R(s).normal(0,5,(int(h.sum()),1)); a=d
    for k in (5,6,15,16,25,26):
        c1=np.array((150,84,46))*(1.12 if k%10==5 else .72)
        m=h[:,k]; a[m,k]=c1*(1+.18*np.sin(np.arange(S)[m]*1.6))[:,None]; m=h[k,:]; a[k,m]=c1*(1+.18*np.sin(np.arange(S)[m]*1.6))[:,None]
    a[e]=a[e]*.8; return a
def stripes(a,c1,c2,w=8,s=0,y0=0,y1=S,k=1):
    m=((xx+k*yy)//w)%2==0; b=np.where(m[...,None],np.array(c1,float),np.array(c2,float)); b=b*(.86+.22*noise(s+4,1.6))[...,None]; worn=noise(s+5,1.)>.80
    b=np.where(worn[...,None],a,b); a=a.copy(); a[y0:y1]=b[y0:y1]; return a
def bags(c,s,snow=False,top=False):
    a=np.zeros((S,S,3)); r=R(s); weave=((xx+yy)%2)*.05
    for row in range(4):
        for k in range(3):
            x0=k*16-(8 if row%2 else 0); t=r.uniform(.90,1.10); y=np.arange(8)+row*8
            for dx in range(16):
                for dy in range(8):
                    u,v=(dx+.5)/16*2-1,(dy+.5)/8*2-1; d=abs(u)**5+abs(v)**3.2; x=(x0+dx)%S
                    if x0+dx>=S or x0+dx<0 and k!=0: continue
                    l=1.10-.30*v-.12*abs(u)-.42*max(0,d-.35); a[row*8+dy,x]=np.array(c)*t*l*(1-weave[row*8+dy,x])
                    if d>1.02: a[row*8+dy,x]*=.55
                    if dx in(2,) and dy in(2,4): a[row*8+dy,x]*=.7
                    if snow and v<-.30: a[row*8+dy,x]=np.array((236,242,246))*(1-.06*abs(u))
    return quant(grit(a,s+1,3),3)
def camo(cols,s,sc=2.6,block=1):
    n=S//block; a=np.zeros((n,n),int)
    for i in range(1,len(cols)): a[noise(s+i*7,sc/block*1.0,n)>(.60 if i<len(cols)-1 else .70)]=i
    a=a.repeat(block,0).repeat(block,1); return grit(np.array(cols,float)[a]*(.95+.10*noise(s+99,1.2))[...,None],s,2.)
CAMO=dict(forest=([(86,98,58),(52,66,40),(110,88,58),(34,36,30)],3,2.6,1),desert=([(200,176,130),(172,140,96),(222,204,164),(138,108,76)],11,2.8,1),winter=([(232,236,238),(196,204,210),(150,160,168),(214,220,224)],19,2.8,1),urban=([(142,146,148),(98,102,106),(180,184,186),(58,60,64)],27,2.4,1),
    digital=([(104,112,78),(74,82,56),(140,136,102),(52,54,42)],35,2.6,2),multicam=([(154,142,104),(114,112,74),(120,92,62),(196,184,148)],43,2.0,1),navy=([(74,92,118),(44,58,84),(112,130,152),(30,38,56)],51,2.6,2),night=([(46,50,56),(30,33,38),(64,68,72),(20,22,26)],59,2.6,1))
def net(cols,s):
    a=camo(cols,s,2.0); a=a*(.80+.45*noise(s+3,.7))[...,None]; h=noise(s+77,1.15); m=(h<.56).astype(float); g=((xx%8==0)|(yy%8==0)); a[g&(m==0)]=np.array(cols[1])*.62; m[g]=1; e=(m>0)&(nd.uniform_filter(m,3)<.75)&~g; a[e]*=.72; return rgba(a,m)
def steel(c,s,k=.08): a=col(c)*(1+k*(noise(s,(.5,5))-.5)*2+.06*(noise(s+1,3)-.5)*2)[...,None]; return grit(a,s+2,2.)
def rust(a,s,th=.62):
    h=noise(s,2.2); r=np.where((noise(s+1,.8)>.5)[...,None],np.array((150,82,44.)),np.array((112,60,36.))); m=np.clip((h-th)*9,0,1)[...,None]; return grit(a*(1-m)+r*m,s+3,3)
def armor(c,s,n=1,rs=None):
    a=steel(c,s); a=rust(a,rs,.66) if rs else a; a=plate(a,n); q=S//n
    for i in range(n):
        for j in range(n): [bolt(a,i*q+x,j*q+y) for x in (3,q-5) for y in (3,q-5)]
    return a
def era(s):
    a=steel((48,52,42),s)*.75
    for j in range(2):
        for i in range(2):
            x0,y0=i*16+1,j*16+1; a[y0:y0+14,x0:x0+14]=steel((98,106,72),s+i+2*j)[y0:y0+14,x0:x0+14]; bevel(a,x0,y0,x0+14,y0+14,1.3,.6); bolt(a,x0+2,y0+6); bolt(a,x0+10,y0+6); a[y0+5:y0+9,x0+5:x0+9]*=.86
    return a
def tread(c,s):
    a=steel(c,s)
    for j in range(4):
        for i in range(4):
            x,y=i*8+1,j*8+1
            for k in range(5):
                p=(y+k,x+(k if (i+j)%2 else 4-k)); a[p]*=1.42; a[(p[0]+1)%S,p[1]]*=.70
    return a
def grate():
    a=steel((112,116,118),5); m=np.zeros((S,S)); b=(xx%8<2)|(yy%8<2); m[b]=1; a[(xx%8==1)|(yy%8==1)]*=.62; a[:2]*=1.2; return rgba(a,m)
def ribs(c,s,rs=None):
    p=np.array([1.16,1.16,1.10,.92,.72,.66,.72,.92]); a=steel(c,s)*p[xx%8][...,None]; a[:3]=steel(c,s+1)[:3]*1.12; a[3]*=.6; a[-3:]=steel(c,s+1)[-3:]*.92; a[-4]*=.6
    if rs: a=rust(a,rs,.74)
    return a
def asphalt(s,c=(66,68,71)):
    a=col(c)*(1+.10*(noise(s,3)-.5)*2)[...,None]; r=R(s+1); g=r.random((S,S)); a[g>.93]*=1.32; a[g<.09]*=.74; return grit(a,s+2,3.)
def paint(a,m,c=(228,228,220),s=0,wear=.76): w=(noise(s+8,.9)<wear)&m; a=a.copy(); a[w]=np.array(c,float)*(.90+.14*noise(s+9,1.))[w][:,None]; return a
def planks(c,s,n=4,vert=False,gap=False):
    a=np.zeros((S,S,3)); m=np.ones((S,S)); h=S//n; r=R(s)
    for i in range(n):
        g=noise(s+i,(.5,4.)); t=r.uniform(.88,1.10); q=col(c)*(t*(1+.22*(g-.5)*2))[...,None]; a[i*h:i*h+h]=q[i*h:i*h+h]; a[i*h]*=1.16; a[i*h+h-1]*=.52
        if gap: m[i*h+h-2:i*h+h]=0; a[i*h+h-3]*=.62
        for x in (3,28): a[i*h+h//2,x]=(74,74,76); a[i*h+h//2+1,x]*=.7
    a=grit(a,s+20,2.5)
    if vert: a,m=a.transpose(1,0,2),m.T
    return rgba(a,m) if gap else a
def canvas(c,s): a=col(c)*(1+.05*(((xx+yy)%2)*2-1)+.13*(noise(s,(4,2.))-.5)*2)[...,None]; a[:, 15]*=.74; a[:,16]*=1.12; a[::4,14]*=.72; a[::4,17]*=.72; return grit(a,s+1,2)
def glass(): a=col((150,196,190))*(.96+.08*noise(3,3))[...,None]; m=np.full((S,S),.34); d=((xx+yy)%23<3); a[d]=(222,240,238); m[d]=.55; b=(xx<2)|(yy<2)|(xx>29)|(yy>29); a[b]=steel((92,100,96),4)[b]; m[b]=1; a[1,1:-1]*=1.2; a[-1]*=.7; return rgba(a,m)
def crate(c,s,glyph=None,top=False,gc=(232,226,190)):
    a=planks(c,s,4); f=planks(tuple(q*.82 for q in c),s+50,1)
    b=(xx<4)|(xx>27)|(yy<4)|(yy>27); a[b]=f[b]*1.02; bevel(a,0,0,32,32,1.2,.6); a[4,4:28]*=.62; a[4:28,4]*=.72
    if top: a[14:18,:]=f[14:18]; a[13]*=.7; a[18]*=.7
    for x,y in ((1,1),(29,1),(1,29),(29,29)): a[y:y+2,x:x+2]=(96,98,98); a[y+1,x+1]=(50,52,52)
    if glyph is not None:
        for j,l in enumerate(glyph):
            for i,q in enumerate(l):
                if q!='.': a[(S-len(glyph))//2+j,(S-len(l))//2+i]=gc if q=='#' else (60,150,80) if q=='g' else (30,32,28)
    return a
G_AMMO=["...#...#...#...","..###.###.###..","..###.###.###..","..###.###.###..",".....x...x.....","..###.###.###..","..###.###.###..","..###.###.###..","..###.###.###..","..###.###.###..","..xxx.xxx.xxx.."]
G_GUN=["................","##############..",".#.#########.##.","...###..#..#.###","..###..##.....##","..##...##.......","................"]
G_MED=["##########","####gg####","####gg####","#gggggggg#","#gggggggg#","####gg####","####gg####","##########"]
G_FOOD=["..######..",".#xxxxxx#.",".########.",".#......#.",".#.####.#.",".#.####.#.",".#......#.",".########.",".#xxxxxx#.","..######.."]
def drum(c,s,rs=None):
    a=steel(c,s,.05); sh=.72+.42*np.sin((xx+2)/S*math.pi); a=a*sh[...,None]
    for y in (0,10,21,31): a[y]*=1.28; a[(y+1)%S]*=.66
    return rust(a,rs,.60) if rs else a
def drum_top(c,s,rs=None):
    a=steel(c,s,.05); d=np.hypot(xx-15.5,yy-15.5); a[(d>12.5)]*=1.2; a[(d>11.2)&(d<12.6)]*=.60
    for x,y,r in ((10,9,2.6),(21,21,1.8)): q=np.hypot(xx-x,yy-y); a[q<r+.8]*=.6; a[q<r]=(168,170,168); a[(q<r)&(yy<y)]=(208,210,208)
    return rust(a,rs,.60) if rs else a
def mark_drum(a,kind):
    a=a.copy(); y0=12
    if kind=="fire":
        for y in range(9):
            w=[0,1,1,2,3,3,4,3,2][y]
            for x in range(-w,w+1): a[y0-1+y,16+x]=(250,206,60) if abs(x)<w-1 and y>3 else (240,232,214)
    return a
def door(top,s,c=(86,94,80)):
    a=steel(c,s); bevel(a,0,0 if top else -0,32,32,1.2 if top else 1.,.62 if not top else 1.); a[:,0:3]*=.84; a[:,29:]*=.84
    for y in range(3,32,7): bolt(a,1,y); bolt(a,29,y)
    if top:
        q=(xx>10)&(xx<21)&(yy>7)&(yy<13); a[q]=(24,30,30); a[7,10:22]*=.6; a[13,10:22]*=1.25; a[9,12:16]=(92,120,118)
        d=np.hypot(xx-15.5,yy-26); a[(d>4)&(d<6)]=(146,150,148); a[(d>4)&(d<6)&(yy>26)]=(92,96,94); a[26,11:21]=(130,134,132); a[21:31,15]=(130,134,132)
    else: stripe=stripes(a,(224,176,40),(34,34,34),5,s,22,28); a=stripe; a[4:18,6:26]*=.94; bevel(a,6,4,26,18,.7,1.25)
    return a
def hatch(s): a=steel((86,94,80),s); plate(a); d=np.hypot(xx-15.5,yy-15.5); a[(d>10.5)&(d<12)]*=.6; a[(d>=12)&(d<13)]*=1.2; a[(d>4)&(d<6)]=(150,154,152); a[(d>4)&(d<6)&(yy>16)]=(96,100,98); a[15:17,10:22]=(132,136,134); a[10:22,15:17]=(132,136,134); [bolt(a,x,y) for x in (2,28) for y in (2,28)]; return a
def chain():
    m=((xx+yy)%8==0)|((xx-yy)%8==0); a=col((150,154,156)); a[((xx+yy)%8==0)]*=.80; m=m.copy(); m[:2]=True; a[:2]=steel((130,134,136),3)[:2]; a[1]*=.7; return rgba(a,m.astype(float))
def barb(a,m,x,y,c=(170,172,170)):
    for dx,dy in ((-1,-1),(1,1),(1,-1),(-1,1),(0,0)): i,j=(y+dy)%S,(x+dx)%S; m[i,j]=1; a[i,j]=np.array(c)*(1.1 if dy<0 else .75)
def wire_fence():
    a=col((118,120,118)); m=np.zeros((S,S))
    for k,y in enumerate((3,10,17,24)):
        for x in range(S): q=y+(1 if (x//4)%2 else 0); m[q,x]=1; a[q,x]=np.array((124,124,120))*(1.12 if x%4<2 else .82)
        for x in range(3+k%2*4,S,8): barb(a,m,x,y)
    for x0 in (0,): 
        for y in range(S): x=(y+x0)%S; m[y,x]=1; a[y,x]=(108,108,104)
    return rgba(a,m)
def coil():
    a=col((130,132,130)); m=np.zeros((S,S)); d=np.hypot(xx-15.5,yy-15.5); q=(d>12.6)&(d<14.3); m[q]=1; a[q]*=np.where((yy<16),1.18,.78)[q][:,None]
    for k in range(12): t=k*math.pi/6; barb(a,m,int(round(15.5+13.4*math.cos(t))),int(round(15.5+13.4*math.sin(t))))
    return rgba(a,m)
def coil_side():
    a=col((130,132,130)); m=np.zeros((S,S))
    for k in range(4):
        for y in range(2,30): x=int(round(k*8+3+2.6*math.sin(y/30*math.pi*1.0))); m[y,x%S]=1; a[y,x%S]*=1.15 if y<16 else .8
        for y in (6,13,20,27): barb(a,m,k*8+4,y)
    return rgba(a,m)
def hesco(s): b=np.array((178,154,112.)); a=col(b)*(1+.16*(noise(s,2.4)-.5)*2+.05*(((xx+yy)%2)*2-1))[...,None]; a*=(1.04-.22*np.abs((xx%16)/7.5-1))[...,None]; g=(xx%4==0)|(yy%4==0); a[g]*=.80; w=(xx%16==0)|(yy%16==0); a[w]=(134,138,138); a[(xx%16==1)|(yy%16==1)]*=.72; return grit(a,s,2)
def dirt(s): a=col((122,100,72))*(1+.30*(noise(s,1.3)-.5)*2)[...,None]; r=R(s).random((S,S)); a[r>.93]=(150,140,124); a[r<.06]*=.66; return grit(a,s+1,4)
def po2(s):
    a=concrete((168,168,162),s,14,.08); v=((xx%16)-7.5); w=((yy%16)-7.5); d=np.abs(v)+np.abs(w); k=np.where(d<7.5,np.where(np.abs(v)>np.abs(w),np.where(v<0,1.12,.80),np.where(w<0,1.20,.70)),.90); return quant(a*k[...,None],4)
def panel(c,s): a=steel(c,s); plate(a); return a
def screen_(a,x0,y0,x1,y1,c=(18,60,44),s=1,kind="wave"):
    a[y0-1:y1+1,x0-1:x1+1]=(26,28,28); a[y0:y1,x0:x1]=c; r=R(s)
    for x in range(x0,x1):
        if kind=="wave": y=int((y0+y1)/2+math.sin(x*.9)*((y1-y0)*.3)); a[y,x]=(120,255,180)
        elif kind=="text" and r.random()<.0: pass
    if kind=="text":
        for y in range(y0+1,y1-1,2): n=r.integers(2,x1-x0-1); a[y,x0+1:x0+1+n]=(120,235,170)
    if kind=="radar":
        q=np.hypot(xx-(x0+x1-1)/2,yy-(y0+y1-1)/2); rr=(x1-x0)/2; i=(xx>=x0)&(xx<x1)&(yy>=y0)&(yy<y1); a[i&(np.abs(q-rr*.85)<.55)]=(60,190,120); a[i&(np.abs(q-rr*.45)<.5)]=(40,130,86); a[y0+2,x1-4]=(230,255,200); a[y1-4,x0+4]=(230,255,200)
    return a
def knobs(a,pts): 
    for x,y,c in pts: a[y:y+2,x:x+2]=c; a[y+1,x+1]=np.array(c)*.6
    return a
def radio(s): a=panel((82,92,64),s); screen_(a,4,5,14,11,kind="wave"); knobs(a,[(18,6,(210,206,190)),(23,6,(210,206,190)),(18,11,(200,60,44)),(23,11,(90,200,110)),(5,15,(180,176,160)),(10,15,(180,176,160))]); a[20:28:2,4:16]*=.5; d=np.hypot(xx-23,yy-23); a[d<5]=(44,46,44); a[(d<4)&((xx+yy)%2==0)]=(20,22,20); return a
def rack(s):
    a=panel((44,48,52),s)
    for j in range(5):
        y=3+j*6; a[y:y+5,3:29]=(62,66,72); a[y,3:29]=(92,98,104); a[y+4,3:29]=(34,36,40); a[y+2,5:15:2]=(28,30,32); r=R(s+j)
        for x in range(18,28,2): a[y+2,x]=[(90,230,130),(240,180,60),(80,160,240),(60,64,68)][r.integers(4)]
    return a
def desk(s): a=panel((70,76,72),s); screen_(a,3,4,16,15,(14,44,60),s,"radar"); screen_(a,18,4,29,15,(16,50,38),s,"text"); a[19:27,4:28]=(48,52,52); a[20:26:2,5:27:2]=(170,174,172); return a
def generator(s): a=panel((92,102,66),s); a[5:20,4:18]*=.55; a[5:20:3,4:18]=(118,128,86); screen_(a,21,5,28,11,(22,24,24),s,"wave"); knobs(a,[(21,14,(210,60,44)),(25,14,(90,200,110))]); a[23:28,4:28]=stripes(a,(224,176,40),(34,34,34),4,s)[23:28,4:28]; return a
def mapping(s):
    h=noise(s,3.4); a=np.where((h<.34)[...,None],np.array((108,150,178.)),np.where((h<.60)[...,None],np.array((170,184,128.)),np.where((h<.80)[...,None],np.array((198,188,138.)),np.array((166,138,100.))))); l=np.abs((h*9)%1-.5)>.44; a[l]*=.80; a[(xx%8==0)|(yy%8==0)]*=.88
    for x,y,c in ((9,8,(200,40,36)),(21,13,(200,40,36)),(14,22,(40,70,170)),(25,24,(40,70,170))): a[y-1:y+2,x-1:x+2]=c; a[y,x]=(250,250,250)
    a[:1]=a[-1:]=(110,84,54); a[:,:1]=a[:,-1:]=(110,84,54); return a
def lens(c=(255,250,214)): d=np.hypot(xx-15.5,yy-15.5); a=col((52,54,54)); a[d<14.5]=(96,100,100); q=d<13; a[q]=(np.array(c)*(1.06-.30*(d/13)**2)[...,None])[q]; g=q&((xx%6==0)|(np.abs(d-7)<.6)); a[g]*=.84; return a
def dome(c): a=col(c)*(.80+.34*noise(3,3))[...,None]; a[:, ::6]*=.78; a[2:6,4:12]=np.minimum(255,np.array(c)*1.3+50); return a
def helipad(n=128):
    y,x=np.mgrid[:n,:n]; r=R(5); a=np.ones((n,n,3))*np.array((66,68,71.))*(1+.10*(noise(5,8,n)-.5)*2)[...,None]; g=r.random((n,n)); a[g>.94]*=1.3; a[g<.08]*=.75; d=np.hypot(x-n/2+.5,y-n/2+.5); w=noise(6,2.2,n)<.80; W=(230,230,222); Y=(226,178,44)
    def p(m,c): a[m&w]=np.array(c)*(.9+.14*noise(7,2,n))[m&w][:,None]
    p((d>54)&(d<60),Y); X,Z=np.abs(x-n/2+.5),np.abs(y-n/2+.5); p((X>15)&(X<24)&(Z<28),W); p((X<16)&(Z<4.6),W); return a+r.normal(0,3,(n,n))[...,None]
def target():
    d=np.hypot(xx-15.5,yy-15.5); a=col((214,206,186)); a[d<14]=(236,234,226); 
    for r0,c in ((14,(30,30,30)),(11.5,(236,234,226)),(9,(30,30,30)),(6.5,(236,234,226)),(4,(196,40,34))): a[d<r0]=c
    [a.__setitem__((slice(y,y+2),slice(x,x+2)),(20,18,16)) for x,y in ((18,12),(11,19),(22,21))]; return grit(a,3,3)
def minesign(): 
    a=col((190,34,30)); m=np.zeros((S,S)); t=(yy>=2)&(yy<=29)&(np.abs(xx-15.5)<=(29-yy)*.55+.6); m[t]=1; e=t&~nd.binary_erosion(t,iterations=2); a[e]=(236,232,220); d=np.hypot(xx-15.5,yy-10); a[d<4.6]=(240,238,230); a[14:17,13:19]=(240,238,230); a[9:11,13:15]=a[9:11,17:19]=(30,24,22); a[13,15:17]=(30,24,22); a[15:17,14]=a[15:17,17]=(120,30,28); return rgba(a,m)
def posterfront(s):
    """What an empty picture looks like: a hill, a sun, a frame of paper."""
    a=col((206,196,170)); g=(yy[3:29,3:29]-3)/26.; a[3:29,3:29]=np.dstack([96+90*g,150+60*g,206+20*g]); y,x=yy[3:29,3:29],xx[3:29,3:29]
    for k,(h,am,w,c) in enumerate(((15,3.,.42,(92,128,96)),(20,2.4,.6,(58,92,62)))): m=y>h+am*np.sin(x*w+k*2); a[3:29,3:29][m]=c
    a[np.hypot(xx-22,yy-9)<3.2]=(250,220,120); a[2,2:30]=a[29,2:30]=(120,104,80); a[2:30,2]=a[2:30,29]=(120,104,80); return a
def gates_():
    def plate_(c,s,k=1.):
        a=panel(c,s); a[0]=a[:,0]=np.minimum(255,a[0].mean(0)*1.25); a[-1]=a[:,-1]=a[-1].mean(0)*.6
        for q in ((3,3),(3,28),(28,3),(28,28)): a[q]=np.array(c)*1.5; a[q[0]+1,q[1]]=np.array(c)*.5
        a[10:12,4:28]=np.array(c)*.72; a[12,4:28]=np.array(c)*1.2; a[20:22,4:28]=np.array(c)*.72; a[22,4:28]=np.array(c)*1.2; return a
    o=dict(steel=plate_((112,118,122),220),dark=plate_((52,57,62),221),olive=plate_((88,96,66),222),rust=plate_((126,84,58),223)); h=plate_((112,118,122),224); st=((xx+yy)//5)%2==0; h[11:21][st[11:21]]=(228,176,34); h[11:21][~st[11:21]]=(32,33,34); o["hazard"]=h
    r=R(225); w=col((128,94,58)); 
    for i in range(4): w[:,i*8:i*8+8]*=(.86+.2*r.random()); w[:,i*8]*=.55
    w*=(1+.10*np.sin(yy*.9+xx//8*2.1+np.sin(xx*1.7)*1.4))[...,None]; w[5:8]=w[24:27]=(70,74,78); w[6,2::8]=w[25,2::8]=(150,154,158); o["wood"]=w; return o
def desktop(s,frame=(30,33,36)):
    """A small picture of the desktop: wall, icons, a window, the bar."""
    a=col(frame); g=(yy[2:30,1:31]-2)/28.; a[2:30,1:31]=np.dstack([14+10*g,46+30*(1-g),50+22*(1-g)]); r=R(s)
    for j in range(3):
        for i in range(2): a[4+j*6:7+j*6,3+i*5:6+i*5]=[(240,170,60),(90,210,140),(90,160,250),(230,90,80),(180,120,240),(240,230,200)][j*2+i]
    a[6:22,14:29]=(222,230,226); a[6:8,14:29]=(38,120,92); a[6,27]=(240,90,80)
    for q in range(10,21,2): n=r.integers(4,13); a[q,16:16+n]=(120,136,130)
    a[27:30,1:31]=(18,24,26); a[28,2:5]=(90,230,150); a[28,24:30]=(170,190,186); return a
def tower(s): a=panel((40,44,48),s); a[3:7,2:10]=(24,26,28); a[4,3:9]=(90,96,100); a[9:10,2:10]=(70,76,80); a[12:14,3:5]=(90,240,150); a[12:14,7:9]=(60,130,250); a[17:29:2,2:10]=(20,22,24); return a
def keys_(s):
    a=col((40,44,46)); r=R(s)
    for j in range(5):
        for i in range(10): a[2+j*2:3+j*2,1+i*3:3+i*3]=np.array((92,98,100))*(.9+.2*r.random())
    a[14:20,12:21]=(56,60,64); a[2,28:30]=(230,80,70); return a
def tvfront(s): a=col((16,18,20)); a[1:31,1:31]=(10,12,14); a[1:31,1:31]*=(1+.5*np.clip((xx[1:31,1:31]-yy[1:31,1:31])/32.,0,1))[...,None]; a[0]=a[-1]=(44,48,52); a[:,0]=a[:,-1]=(44,48,52); return a
def camlens(s): d=np.hypot(xx-15.5,yy-15.5); a=col((206,208,204)); a[d<13]=(24,26,28); a[d<9]=(30,44,70); a[d<5]=(12,16,30); a[8:12,8:12]=(150,190,230); a[2:5,26:29]=(240,60,50); return a
def save(p,a): os.makedirs(os.path.dirname(p),exist_ok=True); a=np.asarray(a); Image.fromarray(np.uint8(np.clip(a,0,255))).save(p)
