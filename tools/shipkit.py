# -*- coding: utf-8 -*-
"""Big ships, close up: walls are pictures drawn at 32 pixels to a block and shared between the places that look alike, nets and rails are cut out of pictures, everything else is small solid things.
A Pic is one picture in metres, a Ship collects faces and writes the mesh, the sheet and the list of parts."""
import sys,os,io,json,math,zlib
import numpy as np, cv2
from PIL import Image,ImageDraw,ImageFont
H=os.path.dirname(os.path.abspath(__file__)); PPM=32; SS=3; BOLD="/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed-Bold.ttf"
V=lambda *a:np.array(a,float); unit=lambda v:np.asarray(v,float)/max(1e-12,np.linalg.norm(v)); tint=lambda c,f:tuple(int(max(0,min(255,q*f))) for q in c)
COL=dict(hull=(134,146,155),house=(170,179,185),white=(224,226,224),dark=(44,48,53),black=(26,28,31),steel=(116,122,127),rail=(168,174,178),yellow=(222,178,42),red=(188,40,36),orange=(224,98,34),green=(52,142,78),blue=(48,92,160),rubber=(36,37,39),bronze=(152,112,60),wood=(128,98,68),deck=(66,69,73),grey=(132,140,146),brown=(104,78,56),olive=(92,98,72),sand=(190,176,138),cream=(214,208,188),navy=(40,54,82),teal=(60,120,124),brass=(176,142,66),gun=(74,79,84),cloth=(70,84,104),under=(118,40,36),lamp=(255,244,214),lampr=(255,70,60),lampg=(90,255,140),lampb=(110,180,255),amber=(255,178,60),cable=(38,40,43))
class Pic:
    """A wall in metres, x to the right, y down from the upper edge."""
    def __init__(s,w,h,base=(150,160,168),ppm=PPM,seed=0,ss=SS):
        s.w,s.h,s.ppm,s.ss=w,h,ppm,ss; s.W,s.H=max(1,int(round(w*ppm))),max(1,int(round(h*ppm))); s.kx,s.ky=s.W*ss/w,s.H*ss/h; s.im=Image.new("RGB",(s.W*ss,s.H*ss),tuple(int(q) for q in base)); s.d=ImageDraw.Draw(s.im); s.base=tuple(base); s.rs=np.random.default_rng(seed); s.run=[]; s.alpha=None
    def X(s,x,y): return (x*s.kx,y*s.ky)
    def rect(s,x,y,w,h,c): a,b=s.X(x,y); e,f=s.X(x+w,y+h); s.d.rectangle((a,b,max(a,e-1),max(b,f-1)),fill=tuple(int(q) for q in c)); return s
    def poly(s,P,c): s.d.polygon([s.X(*q) for q in P],fill=tuple(int(q) for q in c)); return s
    def line(s,x0,y0,x1,y1,w,c): s.d.line([s.X(x0,y0),s.X(x1,y1)],fill=tuple(int(q) for q in c),width=max(1,int(round(w*s.kx)))); return s
    def disc(s,x,y,r,c): a,b=s.X(x-r,y-r); e,f=s.X(x+r,y+r); s.d.ellipse((a,b,e,f),fill=tuple(int(q) for q in c)); return s
    def raised(s,x,y,w,h,c=None,e=.03,sh=.05):
        c=c or s.base
        if sh: s.rect(x+.015,y+h,w,sh,tint(s.base,.62)); s.rect(x+w,y+.02,sh*.6,h,tint(s.base,.78))
        s.rect(x,y,w,h,c); s.rect(x,y,w,e,tint(c,1.22)); s.rect(x,y,e,h,tint(c,1.10)); s.rect(x,y+h-e,w,e,tint(c,.72)); s.rect(x+w-e,y,e,h,tint(c,.82)); return s
    def sunk(s,x,y,w,h,c=None,e=.035): c=c or tint(s.base,.8); s.rect(x,y,w,h,c); s.rect(x,y,w,e,tint(c,.55)); s.rect(x,y,e,h,tint(c,.68)); s.rect(x,y+h-e*.8,w,e*.8,tint(c,1.35)); return s
    def seamh(s,y,x0=0,x1=None): x1=s.w if x1 is None else x1; s.rect(x0,y,x1-x0,.034,tint(s.base,.80)); s.rect(x0,y+.034,x1-x0,.030,tint(s.base,1.09)); return s
    def seamv(s,x,y0=0,y1=None): y1=s.h if y1 is None else y1; s.rect(x,y0,.034,y1-y0,tint(s.base,.82)); s.rect(x+.034,y0,.030,y1-y0,tint(s.base,1.07)); return s
    def plates(s,dy=1.55,dx=3.1,y0=0.):
        k=0; y=y0
        while y<s.h:
            if y>.1: s.seamh(y)
            x=(k%2)*dx/2+.6
            while x<s.w: s.seamv(x,y+.03,min(s.h,y+dy)); x+=dx
            y+=dy; k+=1
        return s
    def bolt(s,x,y,r=.022,c=None): c=c or s.base; s.disc(x+.006,y+.010,r*1.15,tint(c,.55)); s.disc(x,y,r,tint(c,1.18)); return s
    def bolts(s,x,y,w,h,g=.3,c=None,r=.02):
        for i in range(int(w/g)+1):
            for yy in (y,y+h): s.bolt(x+w*i/max(1,int(w/g)),yy,r,c)
        for i in range(1,int(h/g)):
            for xx in (x,x+w): s.bolt(xx,y+h*i/max(1,int(h/g)),r,c)
        return s
    def port(s,x,y,r=.16,lit=False): s.disc(x+.01,y+.03,r+.07,tint(s.base,.6)); s.disc(x,y,r+.055,tint(s.base,1.18)); s.disc(x,y,r+.012,tint(s.base,.5)); s.disc(x,y,r,(250,226,160) if lit else (26,38,48)); (s.disc(x-.05,y-.05,r*.38,(74,98,114)) if not lit else 0); s.run.append((x,y+r+.05,.8,.05,(96,70,52),.35)); return s
    def louvre(s,x,y,w,h,c=None):
        c=c or tint(s.base,.92); s.raised(x-.05,y-.05,w+.1,h+.1,c); n=max(2,int(h/.10))
        for i in range(n): yy=y+h*i/n; s.rect(x,yy,w,h/n*.55,tint(c,.38)); s.rect(x,yy+h/n*.55,w,h/n*.3,tint(c,1.15))
        return s
    def box(s,x,y,w,h,c=None,mark=None): c=c or tint(s.base,1.06); s.raised(x,y,w,h,c); s.rect(x+w*.12,y+h*.5-.02,.035,.09,tint(c,.45)); (s.rect(x+w*.5-.05,y+h*.18,.10,.08,mark) if mark else 0); return s
    def pipeh(s,x0,x1,y,r=.05,c=None,clips=1.2):
        c=c or tint(s.base,.95); s.rect(x0,y+r,x1-x0,r*1.1,tint(s.base,.66))
        for i,f in enumerate((.95,1.25,1.12,.92,.68)): s.rect(x0,y-r+2*r*i/5,x1-x0,2*r/5+.004,tint(c,f))
        x=x0+.3
        while clips and x<x1: s.rect(x,y-r-.02,.05,2*r+.04,tint(s.base,.70)); x+=clips
        return s
    def pipev(s,x,y0,y1,r=.05,c=None,clips=1.2):
        c=c or tint(s.base,.95); s.rect(x+r,y0,r*.9,y1-y0,tint(s.base,.70))
        for i,f in enumerate((1.05,1.24,1.08,.88,.68)): s.rect(x-r+2*r*i/5,y0,2*r/5+.004,y1-y0,tint(c,f))
        y=y0+.3
        while clips and y<y1: s.rect(x-r-.02,y,2*r+.04,.05,tint(s.base,.70)); y+=clips
        return s
    def cables(s,x0,x1,y,n=4):
        s.rect(x0,y-.03,x1-x0,.035*n+.09,tint(s.base,.72))
        for i in range(n): s.rect(x0,y+.035*i,x1-x0,.022,((42,44,48),(70,60,52),(48,56,70),(34,36,38))[i%4])
        x=x0+.2
        while x<x1: s.rect(x,y-.05,.05,.035*n+.11,tint(s.base,1.1)); x+=.8
        return s
    def text(s,x,y,h,t,c,anchor="mm",font=BOLD,sx=1.):
        f=ImageFont.truetype(font,max(4,int(h*s.ky*1.37))); b=f.getbbox(t); w,hh=b[2]-b[0],b[3]-b[1]; im=Image.new("L",(w+2,hh+2),0); ImageDraw.Draw(im).text((-b[0]+1,-b[1]+1),t,255,font=f); im=im.resize((max(1,int((w+2)*sx*s.kx/s.ky)),hh+2)); a,bb=s.X(x,y); a-=im.width*dict(l=0,m=.5,r=1)[anchor[0]]; bb-=im.height*dict(t=0,m=.5,b=1)[anchor[1]]; s.im.paste(Image.new("RGB",im.size,tuple(int(q) for q in c)),(int(a),int(bb)),im); return s
    def sign(s,x,y,w,h,t,bg=(206,50,42),fg=(240,240,236)): s.raised(x,y,w,h,bg,.015,.03); L=t.split("|"); [s.text(x+w/2,y+h*(i+.5)/len(L),min(h/len(L)*.52,w/max(1,len(q))*1.35),q,fg) for i,q in enumerate(L)]; return s
    def hazard(s,x,y,w,h,p=.28,a=(222,178,42),b=(30,30,32)):
        k=Image.new("L",s.im.size,0); d=ImageDraw.Draw(k); d.rectangle((*s.X(x,y),s.X(x+w,y+h)[0]-1,s.X(x+w,y+h)[1]-1),fill=255); o=Image.new("RGB",s.im.size,a); e=ImageDraw.Draw(o); n=int((w+h)/p)+3
        for i in range(-1,n): u=x-h+i*p*1.0; e.polygon([s.X(u,y+h),s.X(u+p/2,y+h),s.X(u+p/2+h,y),s.X(u+h,y)],fill=b)
        s.im.paste(o,(0,0),k); s.d=ImageDraw.Draw(s.im); return s
    def door(s,x,y,w=.9,h=1.9,c=None,label=None):
        """x, y: the middle of the sill."""
        c=c or tint(s.base,1.04); x0,y0=x-w/2,y-h; s.raised(x0-.09,y0-.09,w+.18,h+.15,tint(s.base,.92),.03,.05); s.rect(x0-.02,y0-.02,w+.04,h+.04,tint(s.base,.45)); s.raised(x0,y0,w,h,c,.03,0); s.rect(x0+.1,y0+.12,w-.2,.03,tint(c,.8)); s.rect(x0+.1,y0+h-.16,w-.2,.03,tint(c,.8))
        for yy in (.18,.5,.82):
            for sg in (-1,1): s.rect(x+sg*(w/2-.05)-.045,y0+h*yy,.09,.05,tint(c,.55))
        s.disc(x,y0+h*.52,.13,tint(c,.55)); s.disc(x,y0+h*.52,.09,c); s.line(x-.1,y0+h*.52,x+.1,y0+h*.52,.03,tint(c,.55)); s.line(x,y0+h*.52-.1,x,y0+h*.52+.1,.03,tint(c,.55))
        if label: s.text(x,y0+h*.26,.13,label,(40,44,48))
        return s
    def fire(s,x,y): s.raised(x,y,.5,.62,(186,38,34)); s.rect(x+.07,y+.10,.36,.34,(150,26,24)); s.text(x+.25,y+.27,.2,"ПК",(240,236,230)); return s
    def buoy(s,x,y,r=.34): s.disc(x+.02,y+.04,r,tint(s.base,.55)); s.disc(x,y,r,(222,96,38)); [s.d.pieslice((*s.X(x-r,y-r),*s.X(x+r,y+r)),a,a+28,fill=(236,236,230)) for a in (31,121,211,301)]; s.disc(x,y,r*.55,tint(s.base,.95)); return s
    def drip(s,x,y,l=1.2,w=.07,c=(110,74,50),a=.5): s.run.append((x,y,l,w,c,a)); return s
    def grime(s,n=10,c=(70,64,58),a=.28): [s.drip(s.rs.random()*s.w,s.rs.random()*s.h*.7,.5+s.rs.random()*1.5,.03+.05*s.rs.random(),c,a*(.4+.6*s.rs.random())) for _ in range(n)]; return s
    def img(s,noise=.018,top=.0,bottom=.0,mottle=.03,per=False):
        a=np.asarray(s.im.resize((s.W,s.H),Image.BOX),np.float32).copy(); rs=s.rs; bd=cv2.BORDER_WRAP if per else cv2.BORDER_REFLECT
        for x,y,l,w,c,al in s.run:
            x0,x1,y0,y1=int((x-w/2)*s.ppm),int(math.ceil((x+w/2)*s.ppm)),int(y*s.ppm),int((y+l)*s.ppm)
            for i in range(max(0,x0),min(s.W,max(x1,x0+1))):
                e=min(s.H,y1-int(rs.integers(0,max(1,(y1-y0)//3+1))))
                if e<=max(0,y0): continue
                t=np.linspace(1,0,e-max(0,y0))[:,None]*al*(.6+.4*rs.random()); a[max(0,y0):e,i]=a[max(0,y0):e,i]*(1-t)+np.array(c,np.float32)*t
        if mottle:
            z=rs.random((s.H//10+4,s.W//10+4)).astype(np.float32); z=cv2.resize(z,(s.W,s.H),interpolation=cv2.INTER_CUBIC).reshape(s.H,s.W); a*=(1+(z-.5)*2*mottle)[...,None]
        if noise: a*=(1+(rs.random((s.H,s.W,1))-.5)*2*noise)
        yy=(np.arange(s.H)+.5)/s.ppm
        if top: a*=(1-top*np.clip(1-yy/.9,0,1)**1.5)[:,None,None]
        if bottom: a*=(1-bottom*np.clip(1-(s.h-yy)/.8,0,1)**1.5)[:,None,None]
        return np.clip(a,0,255).astype(np.float32)
def cut(w,h,draw,ppm=PPM,ss=SS):
    """A picture with holes in it: draw(d, K) paints on a clear ground."""
    W,H_=max(1,int(round(w*ppm))),max(1,int(round(h*ppm))); im=Image.new("RGBA",(W*ss,H_*ss),(0,0,0,0)); draw(ImageDraw.Draw(im),ppm*ss); a=np.asarray(im,np.float32); al=a[...,3:]/255; f=lambda z:z.reshape(H_,ss,W,ss,-1).sum((1,3)); q=f(al); c=f(a[...,:3]*al)/np.maximum(q,1e-3); o=np.zeros((H_,W,4),np.float32); o[...,:3]=c; o[...,3]=np.where(q[...,0]>=ss*ss*.42,255,0); return o
class Ship:
    def __init__(s): s.F=[]; s.T={}; s.parts={}; s.where={}
    def tile(s,n,a):
        if isinstance(a,Pic): a=a.img()
        a=np.asarray(a,np.float32); k=a.shape+(zlib.crc32(np.round(a).astype(np.uint8).tobytes()),); s.T[n]=s.T[s.where[k]] if k in s.where else a; s.where.setdefault(k,n); return n
    def part(s,n,pivot=(0,0,0),axis=(1,0,0),**k): s.parts[n]=dict(pivot=[round(float(q),4) for q in pivot],axis=[round(float(q),5) for q in unit(axis)],**k); return n
    def quad(s,g,A,B,C,D,t,uv=None,n=None,lod=1,two=0,N=None):
        """A left above, B right above, C right below, D left below, as the one who looks at it sees them."""
        P=np.array([A,B,C,D],float); uv=((0,0),(1,0),(1,1),(0,1)) if uv is None else uv
        if N is None:
            n=np.cross(P[2]-P[0],P[1]-P[3]) if n is None else np.array(n,float); l=np.linalg.norm(n)
            if l<1e-9: return
            N=np.repeat((n/l)[None],4,0)
        s.F.append((g,P,np.array(N,float),t,np.array(uv,float),lod,two))
    def grid(s,g,P,t,N=None,uv=None,lod=1,two=0):
        """Rows from above down, in every row from left to right. t: a name, or a function of row and column; uv of the whole sheet unless every cell is a picture of its own (uv='cell')."""
        P=np.array(P,float); r,c=P.shape[:2]
        for i in range(r-1):
            for j in range(c-1):
                u=((0,0),(1,0),(1,1),(0,1)) if uv=="cell" else ((j/(c-1),i/(r-1)),((j+1)/(c-1),i/(r-1)),((j+1)/(c-1),(i+1)/(r-1)),(j/(c-1),(i+1)/(r-1))); q=t(i,j) if callable(t) else t
                if q: s.quad(g,P[i,j],P[i,j+1],P[i+1,j+1],P[i+1,j],q,u,None,lod,two,None if N is None else [N[i][j],N[i][j+1],N[i+1][j+1],N[i+1][j]])
    def wall(s,g,A,B,C,D,t,holes=(),lod=1,cols=1,rows=1,uv=(0,0,1,1),two=0):
        """One picture on a four-sided wall, with openings (u0,u1,v0,v1 from the upper left corner)."""
        A,B,C,D=[np.array(q,float) for q in(A,B,C,D)]; U=sorted({0.,1.,*[k/cols for k in range(cols+1)],*[q for h in holes for q in h[:2]]}); W=sorted({0.,1.,*[k/rows for k in range(rows+1)],*[q for h in holes for q in h[2:]]}); f=lambda u,v:(A*(1-u)+B*u)*(1-v)+(D*(1-u)+C*u)*v; z=lambda u,v:(uv[0]+(uv[2]-uv[0])*u,uv[1]+(uv[3]-uv[1])*v)
        for a,b in zip(U,U[1:]):
            for c,d in zip(W,W[1:]):
                m,n=(a+b)/2,(c+d)/2
                if any(h[0]<m<h[1] and h[2]<n<h[3] for h in holes): continue
                s.quad(g,f(a,c),f(b,c),f(b,d),f(a,d),t,(z(a,c),z(b,c),z(b,d),z(a,d)),None,lod,two)
    # ---- solid things
    def box(s,g,c,h,m="grey",R=None,lod=1,skip="",tex={}):
        """c: middle, h: half sizes. skip: sides nobody sees (t b l r f k), tex: pictures for some of them. l r: -x +x, f k: -z +z"""
        c=np.array(c,float); R=np.eye(3) if R is None else R; a,b,e=h; f=lambda x,y,z:c+R@V(x*a,y*b,z*e); m=s.mat(m)
        for k,q in dict(t=((-1,1,-1),(1,1,-1),(1,1,1),(-1,1,1)),b=((-1,-1,1),(1,-1,1),(1,-1,-1),(-1,-1,-1)),k=((-1,1,1),(1,1,1),(1,-1,1),(-1,-1,1)),f=((1,1,-1),(-1,1,-1),(-1,-1,-1),(1,-1,-1)),r=((1,1,1),(1,1,-1),(1,-1,-1),(1,-1,1)),l=((-1,1,-1),(-1,1,1),(-1,-1,1),(-1,-1,-1))).items():
            if k not in skip: s.quad(g,*[f(*p) for p in q],tex.get(k,m),None,None,lod)
    def cyl(s,g,a,b,r,m="steel",n=8,r2=None,cap=3,lod=1,t=None):
        a,b=np.array(a,float),np.array(b,float); d=unit(b-a); u=unit(np.cross(d,(1,0,0) if abs(d[0])<.9 else (0,1,0))); v=np.cross(d,u); r2=r if r2 is None else r2; m=t or s.mat(m,"c"); C=[(math.cos(q),math.sin(q)) for q in np.linspace(0,2*math.pi,n+1)]; sl=(r-r2)/max(1e-9,np.linalg.norm(b-a))
        for i,((c0,s0),(c1,s1)) in enumerate(zip(C,C[1:])): e0,e1=u*c0+v*s0,u*c1+v*s1; n0,n1=unit(e0+d*sl),unit(e1+d*sl); s.quad(g,b+e0*r2,b+e1*r2,a+e1*r,a+e0*r,m,((i/n,0),((i+1)/n,0),((i+1)/n,1),(i/n,1)),None,lod,0,[n0,n1,n1,n0])
        for w,(o,R,dd) in enumerate(((a,r,-d),(b,r2,d))):
            if not cap>>w&1 or R<.004: continue
            E=[o+(u*c+v*q)*R for c,q in C[:-1]]; E=E if w else E[::-1]
            for i in range(1,n-1,2): j=min(i+2,n-1); s.quad(g,E[0],E[j],E[i+1],E[i],m,((.5,.5),(.9,.5),(.7,.8),(.5,.9)),dd,lod)
    def turn(s,g,c,pr,m="white",n=12,lod=1,ax="y",t=None):
        """A turned piece: pr = (height, radius) from below up."""
        c=np.array(c,float); m=t or s.mat(m,"c"); A=dict(y=(V(1,0,0),V(0,0,-1),V(0,1,0)),z=(V(1,0,0),V(0,1,0),V(0,0,1)),x=(V(0,0,1),V(0,1,0),V(-1,0,0)))[ax]; C=[(math.cos(q),math.sin(q)) for q in np.linspace(0,2*math.pi,n+1)]; L=[]
        for k in range(len(pr)): i,j=max(0,k-1),min(len(pr)-1,k+1); dy,dr=pr[j][0]-pr[i][0],pr[j][1]-pr[i][1]; L.append((dy,-dr))
        pt=lambda k,q:c+(A[0]*q[0]+A[1]*q[1])*pr[k][1]+A[2]*pr[k][0]; nn=lambda k,q:unit((A[0]*q[0]+A[1]*q[1])*L[k][0]+A[2]*L[k][1]+1e-9)
        for k in range(len(pr)-1):
            for i in range(n):
                p,q=C[i],C[i+1]; s.quad(g,pt(k+1,p),pt(k+1,q),pt(k,q),pt(k,p),m,((i/n,0),((i+1)/n,0),((i+1)/n,1),(i/n,1)),None,lod,0,[nn(k+1,p),nn(k+1,q),nn(k,q),nn(k,p)])
    def mat(s,m,k="b"):
        """Plain stuff: for boxes with a light upper and a dark lower edge, for round things without."""
        if m in s.T: return m
        n=k+":"+m
        if n not in s.T:
            c=np.array(COL[m],np.float32); rs=np.random.default_rng(zlib.crc32(n.encode())); S=16 if k=="b" else 8; a=np.tile(c,(S,S,1))*(1+(rs.random((S,S,1))-.5)*.022).astype(np.float32)
            if m.startswith("lamp") or m=="amber": a=np.tile(c,(4,4,1))
            elif k=="b": a[0]*=1.20; a[:,0]*=1.08; a[-1]*=.74; a[:,-1]*=.86; a[1:4,1:-1]*=1.05
            s.T[n]=np.clip(a,0,255)
        return n
    def rail(s,g,P,h=1.0,lod=1,t="rail",w=2.):
        for a,b in zip(P,P[1:]):
            a,b=np.array(a,float),np.array(b,float); L=np.linalg.norm(b-a); n=max(1,int(round(L/w))); U=V(0,h,0)
            for i in range(n): p,q=a+(b-a)*i/n,a+(b-a)*(i+1)/n; f=min(1,L/n/w); s.quad(g,p+U,q+U,q,p,t,((0,0),(f,0),(f,1),(0,1)),None,lod,1)
    def steps(s,g,a,b,side,w,n,m="grey",t=None,cheek="steel",lod=1,rails=True,solid=False):
        """A flight of stairs from a up to b (the middle of the edge below and above), side: direction across, w: width"""
        a,b=np.array(a,float),np.array(b,float); k=unit(side)*w/2; d=(b-a)/n; up=V(0,d[1],0); fw=d-up; t=t or "tread"
        for i in range(n):
            o=a+d*i; s.quad(g,o+up+fw-k,o+up+fw+k,o+up+k,o+up-k,t,None,(0,1,0),lod); s.quad(g,o+up-k,o+up+k,o+k,o-k,"riser",None,-fw,lod)
        dn=V(0,-.30,0); f0=unit(np.cross(V(0,1,0),fw)) 
        for q in (-1,1):
            e=k*q; s.quad(g,a+e*1.03+up*1.2,b+e*1.03+up*.4,b+e*1.03+dn,a+e*1.03+dn*(0 if solid else .2),s.mat(cheek),None,e,lod,1)
            if rails: s.quad(g,a+e+V(0,1.0,0),b+e+V(0,1.0,0),b+e,a+e,"rail",((0,0),(min(1,np.linalg.norm(b-a)/2.2),0),(min(1,np.linalg.norm(b-a)/2.2),1),(0,1)),None,lod,1)
        s.quad(g,b-k+dn,b+k+dn,a+k+dn*.3,a-k+dn*.3,s.mat("grey"),None,-np.cross(unit(k),b-a) if np.cross(unit(k),b-a)[1]>0 else np.cross(unit(k),b-a),lod)
    def write(s,folder,key,far=.0,Z=(4096,2048),jq=90):
        """Every picture begins on a block of eight pixels and fills whole blocks: a JPEG then mixes no colours of neighbours."""
        sys.path.insert(0,"/home/claude/work/hd")
        try: import pix
        except ImportError: import pixel as pix
        use=[]; seen={}; idx={}
        for f in s.F:
            a=s.T[f[3]]; i=id(a)
            if i not in seen: seen[i]=len(use); use.append(a)
            idx[f[3]]=seen[i]
        wh=np.array([(a.shape[1],a.shape[0]) for a in use]); turn=(wh[:,1]>wh[:,0]); w2=np.where(turn[:,None],wh[:,::-1],wh); w2=(w2+7)//8*8; W,H_=Z; o=np.lexsort((-w2[:,0],-w2[:,1])); at=np.zeros((len(use),2),int); x=y=row=0
        for i in o:
            w,h=w2[i]
            if x+w>W: x=0; y+=row; row=0
            if y+h>H_ or w>W: raise SystemExit("sheet too small: %d pictures, %.0f%% of it, stopped at %s"%(len(use),100*w2.prod(1).sum()/W/H_,[k for k,v in idx.items() if v==i][:2]))
            at[i]=(x,y); x+=w; row=max(row,h)
        print("sheet %dx%d, %d pictures, %.0f%% full, used to line %d"%(W,H_,len(use),100*w2.prod(1).sum()/W/H_,y+row)); sheet=np.zeros((H_,W,4),np.float32); sheet[...,3]=255; sheet[...,:3]=90
        for i,a in enumerate(use):
            a=a if a.shape[2]==4 else np.concatenate([a,np.full(a.shape[:2]+(1,),255,np.float32)],2); a=a.transpose(1,0,2) if turn[i] else a; X,Y=at[i]; w,h=w2[i]; sheet[Y:Y+h,X:X+w]=np.pad(a,((0,h-a.shape[0]),(0,w-a.shape[1]),(0,0)),"edge")
        G={}; n=[0,0]
        for g,P,N,t,uv,lod,two in s.F:
            i=idx[t]; w,h=wh[i]; u=np.clip(uv,0,1)*(w,h); u=np.clip(u,.04,np.array((w,h))-.04); u=u[:,::-1] if turn[i] else u; u=(u+at[i])/(W,H_); G.setdefault((g,0 if two else 1),[]).append((P,N,u)); n[0]+=1
            if lod==0 or lod==-1: G.setdefault((g+"~",0 if two else 1),[]).append((P,N,u)); n[1]+=1
        if any(f[5]==-1 for f in s.F): pass
        L=[]; names=[]
        for (g,k),q in G.items():
            if g not in names: names.append(g)
        o=io.StringIO(); vi={}; ti={}; ni={}; vs=[]; ts=[]; ns=[]; body=[]
        def put(d,l,r):
            if r not in d: d[r]=len(l)+1; l.append(r)
            return d[r]
        for g in names:
            body.append("g %s"%g)
            for k in (0,1):
                q=G.get((g,k))
                if not q: continue
                body.append("s %d"%k)
                for P,N,u in q: body.append("f "+" ".join("%d/%d/%d"%(put(vi,vs,tuple(np.round(P[c],4))),put(ti,ts,tuple(np.round((u[c,0],1-u[c,1]),6))),put(ni,ns,tuple(np.round(N[c],2)))) for c in (3,2,1,0)))
        os.makedirs(folder+"/meshes",exist_ok=True); os.makedirs(folder+"/textures/entity",exist_ok=True)
        with open(folder+"/meshes/%s.obj"%key,"w") as f:
            f.write("".join("v %.4f %.4f %.4f\n"%v for v in vs)+"".join("vt %.6f %.6f\n"%v for v in ts)+"".join("vn %.2f %.2f %.2f\n"%v for v in ns)+"\n".join(body)+"\n")
        P={}
        for g in names:
            b=g.rstrip("~").split("@")[0]; P.setdefault(g if g.endswith("~") else g,s.parts.get(b,dict(pivot=[0,0,0],axis=[1,0,0])))
        J={"parts":P}
        if far: J["afar"]=far
        J["walls"]=True
        json.dump(J,open(folder+"/meshes/%s_parts.json"%key,"w"),indent=1); sheet=np.clip(sheet,0,255).astype(np.uint8); o=io.BytesIO(); Image.fromarray(sheet[...,:3]).save(o,"JPEG",quality=jq,optimize=True,progressive=True,subsampling=0); b=o.getvalue(); m=b""
        if (sheet[...,3]<255).any(): o=io.BytesIO(); Image.fromarray(sheet[...,3]).save(o,"PNG",optimize=True); m=o.getvalue()
        open(folder+"/textures/entity/%s_mesh.skin"%key,"wb").write(b+m+len(m).to_bytes(4,"big")+b"MSKN")
        print("%s: %d faces, %d from afar, %d KB mesh, %d KB sheet"%(key,n[0],n[1],os.path.getsize(folder+"/meshes/%s.obj"%key)>>10,os.path.getsize(folder+"/textures/entity/%s_mesh.skin"%key)>>10))
