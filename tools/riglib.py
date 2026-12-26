"""Pieces shared by the big launchers: convex prisms, faces with windows, wheels, three-tone paint."""
from hardlib import *
M.CG_S,M.WL=0.,0.
def prism(p,prof,x0,x1,kind="paint",cap=None):
    """Convex (z,y) outline extruded across x, both ends closed."""
    sweep(p,prof,x0,x1,kind); c=[np.mean([q[0] for q in prof]),np.mean([q[1] for q in prof])]
    for x,s in ((min(x0,x1),-1),(max(x0,x1),1)):
        grid(p,[[(x,q[1],q[0]) for q in prof],[(x,c[1]+(q[1]-c[1])*.01,c[0]+(q[0]-c[0])*.01) for q in prof]],True,cap or kind,(s,0,0))
def face(p,q,holes,out,kind="paint",glass=None,inset=.03,gkind="glass"):
    """Quad a-b/d-c with rectangular windows (u0,u1,v0,v1); v runs from the a-b edge to d-c. Panes go to part `glass`."""
    o=V3(out)/np.linalg.norm(out); us=sorted({0,1,*[h[0] for h in holes],*[h[1] for h in holes]}); vs=sorted({0,1,*[h[2] for h in holes],*[h[3] for h in holes]})
    f=lambda u,v,d=0.:tuple(bil(q,u,v)-o*d)
    for i in range(len(us)-1):
        for j in range(len(vs)-1):
            um,vm=(us[i]+us[i+1])/2,(vs[j]+vs[j+1])/2
            if any(h[0]<um<h[1] and h[2]<vm<h[3] for h in holes): continue
            quad(p,f(us[i],vs[j]),f(us[i+1],vs[j]),f(us[i+1],vs[j+1]),f(us[i],vs[j+1]),kind,out)
    for a,b,c,d in holes:
        w=[(a,c),(b,c),(b,d),(a,d)]; quad(glass or p,*[f(u,v,inset) for u,v in w],gkind,out)
        for k in range(4):
            A,B=w[k],w[(k+1)%4]; m=bil(q,(a+b)/2,(c+d)/2)-bil(q,(A[0]+B[0])/2,(A[1]+B[1])/2); quad(p,f(*A),f(*B),f(*B,inset),f(*A,inset),"dark",m)
def rails(p,x,y,z0,z1,h=.10,n=4,kind="steel",r=.014,ax="z"):
    P=(lambda z,yy:(x,yy,z)) if ax=="z" else (lambda z,yy:(z,yy,x)); cyl(p,P(z0,y+h),P(z1,y+h),r,kind,6)
    for z in np.linspace(z0,z1,n): cyl(p,P(z,y),P(z,y+h),r,kind,6)
def tyre_wheel(R,w,rim=.56,lugs=22,bolts=10,name="wheel"):
    """Origin at the hub, outside is +X."""
    part(name); r=R*rim
    lathe(name,[(-w*.8,r),(-w,r*1.18),(-w,R*.84),(-w*.86,R*.93),(-w*.7,R*.955),(w*.7,R*.955),(w*.86,R*.93),(w,R*.84),(w,r*1.18),(w*.8,r)],"tyre",30)
    for k in range(lugs):
        a=2*math.pi*k/lugs
        for sg in (-1,1): t=a+(0 if sg<0 else math.pi/lugs); box(name,(sg*w*.5,math.sin(t)*R*.968,math.cos(t)*R*.968),(w*.46,R*.037,R*.082),"tread",rot((1,0,0),90-math.degrees(t)))
    lathe(name,[(w*.8,r*1.01),(w*.55,r*.93),(w*.45,r*.72),(w*.62,r*.50),(w*.95,r*.42),(w*1.02,r*.28),(w*1.04,.002)],"rim",30,out=(1,0,0)); lathe(name,[(-w*.8,r),(-w*.2,r*.9),(-w*.2,.002)],"dark",30,out=(-1,0,0))
    for k in range(bolts): t=2*math.pi*k/bolts; cyl(name,(w*.45,math.sin(t)*r*.62,math.cos(t)*r*.62),(w*.72,math.sin(t)*r*.62,math.cos(t)*r*.62),r*.055,"steel",6)
# ---------------------------------------------------------------- paint
rng=np.random.default_rng(77); Kv=rng.normal(size=(26,3));Kv/=np.linalg.norm(Kv,axis=1,keepdims=True);Kf=rng.uniform(.9,2.6,26);Ph=rng.uniform(0,6.28,26)
def wave(X,Y,Z,a,b,sc=1.): return sum(np.sin((X*Kv[i,0]+Y*Kv[i,1]+Z*Kv[i,2])*Kf[i]*sc+Ph[i]) for i in range(a,b))/math.sqrt(b-a)
def label(t,h=72):
    f=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",h); wd=int(f.getlength(t)); im=Image.new("L",(wd,h+16),0); ImageDraw.Draw(im).text((0,0),t,255,font=f); return np.array(im)/255.
def stamp(c,u,v,ok,im,col,a=.9):
    h,wd=im.shape; i=np.clip((v*h).astype(int),0,h-1); j=np.clip((u*wd).astype(int),0,wd-1); m=(im[i,j]*(ok&(u>0)&(u<1)&(v>0)&(v<1))*a)[...,None]; return c*(1-m)+np.array(col,float)*m
FLAT=dict(dark=(42,44,39),steel=(92,92,88),chrome=(168,170,170),burnt=(70,58,50),bore=(15,15,15),tyre=(38,38,37),tread=(31,31,30),rubber=(36,36,35),lamp=(214,210,192),amber=(206,120,26),redlamp=(140,26,20),mirror=(120,140,150),white=(208,208,202),red=(150,40,32),screen=(26,84,66),suit=(84,88,62),helmet=(70,74,54),visor=(26,28,30),glass=(52,70,74),lens=(30,58,70),bar=(66,74,52),wood=(112,84,54),track=(70,66,60),pad=(33,33,32),radar=(196,198,190))
def make_painter(green,second,dark,scale=1.,cover=(.32,.62),rim=None,marks=None,extra=None,dust=(112,100,76),plain=()):
    """marks: list of (part prefix, text, z centre, width, y top, height, min |x|, colour)."""
    G,S,D=[np.array(v,float) for v in (green,second,dark)]; L=[(m,label(m[1])) for m in (marks or [])]; du=np.array(dust,float); nd=du if du.max()-du.min()<62 else np.array((104.,96.,80.))
    def camo(X,Y,Z):
        a=wave(X,Y*1.2,Z,0,9,1.2*scale); b=wave(X,Y*1.2,Z,9,18,1.15*scale); e=lambda v:np.clip(v*11,0,1)[...,None]
        c=G*(1-e(a-cover[0]))+S*e(a-cover[0]); k=e(b-cover[1]); return c*(1-k)+D*k
    def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
        r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); grain=r.normal(0,1,X.shape)[...,None]; pt=g["part"]
        lu,lv=max(g["w"],1e-3),max(g["h"],1e-3); e=np.minimum(np.minimum(U,1-U)*lu if not g["closed"] else 9,np.minimum(V,1-V)*lv)
        if k in("paint","rim","wheel","era","tube","barrel"):
            c=camo(X,Y,Z) if k in("paint","era","tube") and pt not in plain else np.ones(X.shape+(3,))*(np.array(rim,float) if rim is not None and k in("rim","wheel") else G*.95)
            if min(lu,lv)>.10:
                w=max(.009,px*1.1); c=c*np.where(e<w,.70,1.)[...,None]; wv=np.exp(-((e-w*1.5)/(w*.7))**2)*np.clip(wave(X,Y,Z,14,22,9)*.9,0,1); c=c+(c*1.55+18-c)*(wv*.4)[...,None]
            c=c*(1+.05*wave(X,Y,Z,14,24,2.7))[...,None]
            d=np.clip((1.7-Y)/1.2,0,1)*np.clip(.5+.35*wave(X,Y,Z,2,12,2.4),0,1) if k not in("rim","wheel") else .30*np.clip(.5+wave(X,Y,Z,2,12,6),0,1)
            c=c+(du-c)*(d*.55)[...,None]; s=np.where(X>0,-1,1)
            for (pp,tx,zc,wd,yt,ht,mx,col),im in L:
                if pt.startswith(pp) and k in("paint","tube"): c=stamp(c,(s*(Z-zc)+wd/2)/wd,(yt-Y)/ht,(ax>mx)&(np.abs(Ny)<.75),im,col,.88)
            if extra: c=extra(c,pt,k,X,Y,Z,ax,Ny)
            return c+grain*1.5
        c=np.ones(X.shape+(3,))*np.array(FLAT[k],float)
        if k in("tyre","tread"): d=np.clip(.45+.4*wave(X,Y,Z,2,12,7),0,1); c=c+(nd-c)*(d*.34)[...,None]
        if k=="screen": c=c*(.8+.6*(((V*11)%1<.15)|((U*13)%1<.10)))[...,None]
        if k in("glass","lens"): c=c*(.75+.6*np.clip(1-V,0,1))[...,None]
        if k=="track": c=c*(1+.10*wave(X,Y,Z,2,12,30))[...,None]; c=np.where((e<.006)[...,None],c*1.45,c)
        if k=="radar": c=c*np.where(((U*lu/.09)%1<.10)|((V*lv/.09)%1<.10),.80,1.)[...,None]
        if k=="dark" and pt in("body","hull"): d=np.clip((1.3-Y)/.8,0,1); c=c+(nd*.8-c)*(d*.5)[...,None]
        if extra: c=extra(c,pt,k,X,Y,Z,ax,Ny)
        return c+grain*2
    painter.marks=list(marks or []); return painter
