# -*- coding: utf-8 -*-
"""The aircraft carrier «Адмирал Монолит», drawn anew: flight deck, island with stairs and rooms one walks through, two lifts, the hangar under the deck.
Metres; s from the bow, x to starboard, y above the waterline. python3 carrier.py <folder> writes the mesh, the sheet and the parts."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from shipkit import *
S=Ship(); Pt=lambda x,y,s:V(x,y,s-80.); RS=np.random.default_rng(63)
# ---------------------------------------------------------------- outlines: the same numbers as ShipMore.flight, the catapults and the wires in Deck.java
CVZ=(0,8,40,70,92,125,150,160); CVL=(-8,-10.5,-13,-15,-23.5,-23.5,-17,-15); CVR=(8,10.5,13,17,18.2,18.5,17,15); DK=13.2; TH=.75
Ld=lambda s:float(np.interp(s,CVZ,CVL)); Rd=lambda s:float(np.interp(s,CVZ,CVR)); Yd=lambda s:DK+(4.6*((34-s)/34)**2 if s<34 else 0); ANG=math.atan2(18,96); cx=lambda s:1.0-(158-s)*math.tan(ANG)
LIFTS=((6.4,17.6,48.,68.),(6.0,18.4,108.,128.)); HF=5.0; HC=12.0; HX=10.4; HS=(47.,136.); DROP=DK-HF; PIT=4.13
def smooth(tab):
    X=np.array([t[0] for t in tab],float); Y=np.array([t[1] for t in tab],float); h=np.diff(X); d=np.diff(Y)/h; m=np.zeros(len(X)); m[0],m[-1]=d[0],d[-1]
    for i in range(1,len(X)-1):
        if d[i-1]*d[i]>0: a=2*h[i]+h[i-1]; b=h[i]+2*h[i-1]; m[i]=(a+b)/(a/d[i-1]+b/d[i])
    def f(s): s=min(max(s,X[0]),X[-1]); i=min(int(np.searchsorted(X,s,side='right'))-1,len(h)-1); t=(s-X[i])/h[i]; return float((2*t**3-3*t*t+1)*Y[i]+(t**3-2*t*t+t)*h[i]*m[i]+(3*t*t-2*t**3)*Y[i+1]+(t**3-t*t)*h[i]*m[i+1])
    return f
ROWS=[(0,3.0,12.4,.15,1.5,1.6),(5,7.0,12.4,1.2,4.0,1.6),(14,10.2,12.4,3.4,6.2,1.8),(30,12.2,12.4,7.6,7.0,2.2),(55,12.8,12.4,10.8,7.0,2.8),(95,12.8,12.4,11.4,7.0,3.2),(130,12.4,12.4,10.6,6.2,3.2),(150,11.4,12.4,9.2,4.6,3.4),(160,10.6,12.4,8.4,3.4,3.5)]
Hf=[smooth([(r[0],r[i]) for r in ROWS]) for i in range(1,6)]
def hull(sg,s,t):
    """t: 0 at the waterline, 1 at the edge of the hull, -1 at the keel"""
    wd,hd,ww,d,fu=[f(s) for f in Hf]
    if t>=0: return Pt(sg*(ww+(wd-ww)*t**1.6),hd*t,s)
    q=-t; return Pt(sg*ww*max(0,1-q**fu)**(1/fu),-d*q,s)
hx=lambda s,y:hull(1,s,max(0,min(1,y/12.4)))[0]
# ================================================================ the flight deck: one picture of all of it, cut into squares of four metres; squares that look alike are kept once
P_=32; X0=-24; NX=44; AX=(np.arange(NX*P_)+.5)/P_+X0; AS=(np.arange(160*P_)+.5)/P_
def deckpicture():
    rs=np.random.default_rng(5); B=[]
    for k in range(7):                                                        # steel with grit on it, rings to lash machines to
        q=np.tile(np.array((68,71,75),np.float32),(128,128,1)); z=cv2.resize(np.pad(rs.random((8,8)),((0,1),(0,1)),mode="wrap").astype(np.float32),(128,128),interpolation=cv2.INTER_LINEAR); g=rs.random((128,128)).astype(np.float32); g=cv2.blur(g,(2,2),borderType=cv2.BORDER_WRAP) if 0 else g; q*=(1+(z-.5)*.07+(g-.5)*.085+(rs.random((128,128))>.985)*.10)[...,None]
        q[0]*=.80; q[1]*=1.07; q[:,0]*=.82; q[:,1]*=1.05; q[64]*=.90
        for a in (32,96):
            for b in (32,96): cv2.circle(q,(a,b),4,(40,42,45),-1); cv2.circle(q,(a,b),4,(92,95,99),1); q[b-3:b+4,a]=(98,101,105); q[b,a-3:a+4]=(98,101,105)
        if k>=3:
            for _ in range(k-1): x,y=rs.integers(16,112,2); r=int(rs.integers(4,13)); m=np.zeros((128,128),np.float32); cv2.ellipse(m,(int(x),int(y)),(r,max(3,int(r*.6))),float(rs.integers(0,180)),0,360,1.,-1); m=cv2.GaussianBlur(m,(0,0),2.2); q*=(1-.26*m)[...,None]
        if k==5: q[40:88,20:76]*=.95; cv2.rectangle(q,(20,40),(76,88),(48,50,54),1); cv2.rectangle(q,(21,41),(77,89),(86,89,93),1); [cv2.circle(q,(a,b),1,(96,99,103),-1) for a in range(25,76,10) for b in (44,84)]
        B.append(q)
    img=np.zeros((160*P_,NX*P_,3),np.float32); order=rs.integers(0,3,(40,NX//4)); special=rs.random((40,NX//4)); order=np.where(special<.05,5,np.where(special<.16,3+(special*1000).astype(int)%2,order))
    for i in range(40):
        for j in range(NX//4): img[i*128:(i+1)*128,j*128:(j+1)*128]=B[order[i,j]]
    S_,X=np.meshgrid(AS,AX,indexing="ij"); S_=S_.astype(np.float32); X=X.astype(np.float32); W=np.array((222,224,221),np.float32); Y=np.array((224,180,44),np.float32); K=np.array((32,33,35),np.float32); R=np.array((196,44,38),np.float32); wear=np.ones((32,32),np.float32)*.9; rw=np.random.default_rng(9); wear=np.where(rw.random((128,128))<.10,.45,.93).astype(np.float32); wear=np.tile(wear,(40,NX//4))
    def paint(c,col,a=1.): c=np.clip(c,0,1)*a*wear; img[:]=img*(1-c[...,None])+col*c[...,None]
    line=lambda d,w:np.clip(.5+(w/2-np.abs(d))*P_,0,1); band=lambda v,a,b:np.clip((v-a)*P_+.5,0,1)*np.clip((b-v)*P_+.5,0,1)
    d=(X-(1.0-(158-S_)*math.tan(ANG)))*math.cos(ANG); al=(S_-60)/math.cos(ANG)
    # tyres and exhausts first, paint over them
    t=np.zeros_like(X)
    for c,w,a in ((-2.6,.55,.30),(2.6,.55,.30),(0,.35,.22),(-3.3,.3,.16),(3.3,.3,.16),(-1.9,.3,.16),(1.9,.3,.14)): t+=np.exp(-((d-c)/w)**2)*a
    t*=np.clip((S_-108)/10,0,1)*np.clip((152-S_)/10,0,1); img*=(1-np.clip(t,0,.55))[...,None]
    for x in (-5,5): q=np.exp(-((X-x)/1.5)**2)*np.exp(-((S_-88.5)/3.0)**2)*.5; q=np.where(q<.02,0,q); img*=(1-q)[...,None]
    # catapults: the slot, its covers, the line the nose wheel follows, the limits for the wings
    for x in (-5,5):
        m=(S_>3)&(S_<90); e=X-x; img[:]=np.where((m&(np.abs(e)<.42))[...,None],np.array((92,95,98),np.float32)*(1+.05*np.sign(np.sin(S_*np.pi*2)))[...,None],img); img[:]=np.where((m&(np.abs(np.abs(e)-.42)<.02))[...,None],K*1.2,img); img[:]=np.where((m&(np.abs(e)<.055))[...,None],K*.6,img); img[:]=np.where((m&(np.abs(e)<.42)&((S_%2)<.045))[...,None],K*1.2,img)
        paint(line(np.abs(e)-2.7,.14)*band(S_,6,88)*(((S_)%4)<2.6),W)
    paint(line(X,.12)*band(S_,8,60)*((S_%2)<1.2),Y)
    # the landing path
    on=band(S_,60,159); paint(line(np.abs(d)-10.6,.34)*on*(X>-23.1),W); paint(line(d,.30)*on*((al%6)<4.0),W); paint(line(np.abs(d)-11.05,.16)*on*(X>-23.1)*((al%1.6)<.8),R); paint(line(np.abs(d)-11.05,.16)*on*(X>-23.1)*((al%1.6)>=.8),W)
    paint(band(np.abs(d),9.5,10.35)*band(S_,131,154)*(((al+np.abs(d))%2.0)<1.0),Y)
    for s in (118,): paint(line(al-(s-60)/math.cos(ANG),.5)*band(np.abs(d),0,10.4),W)
    for k in range(6):
        for sg in (-1,1): paint(band(d*sg,2.0+k*1.25,2.75+k*1.25)*band(al,(156.2-60)/math.cos(ANG)-4.,(156.2-60)/math.cos(ANG))*(S_<159),W)         # the piano keys at the stern
    paint(band(S_,0,1.15)*((X%1.6)<.8),R); paint(band(S_,0,1.15)*((X%1.6)>=.8),W)
    # round the lifts, and what they are
    for (a,b,e,f) in LIFTS:
        r=np.minimum(np.minimum(X-a,b-X),np.minimum(S_-e,f-S_)); ring=band(r,0,.45)+band(-np.maximum(np.maximum(a-X,X-b),np.maximum(e-S_,S_-f))*-1,-9,-8.9)*0; out=np.maximum(np.maximum(a-X,X-b),np.maximum(e-S_,S_-f)); ring2=band(out,.02,.40)*(out>0); z=((X+S_)%1.0)<.5
        paint((ring+ring2)*z,Y); paint((ring+ring2)*~z,K); paint(line(r-.9,.10),W)
    # where helicopters come down, places with their numbers
    def word(t,x,s,h,col,turn=0,a=1.):
        f=ImageFont.truetype(BOLD,int(h*P_*1.37)); b=f.getbbox(t); im=Image.new("L",(b[2]-b[0]+4,b[3]-b[1]+4),0); ImageDraw.Draw(im).text((2-b[0],2-b[1]),t,255,font=f); im=im.rotate(turn,expand=True,resample=Image.BICUBIC); q=np.zeros_like(X); w=np.asarray(im,np.float32)/255; u,v=int((x-X0)*P_-w.shape[1]/2),int(s*P_-w.shape[0]/2); u0,v0=max(0,u),max(0,v); u1,v1=min(q.shape[1],u+w.shape[1]),min(q.shape[0],v+w.shape[0]); q[v0:v1,u0:u1]=w[v0-v:v1-v,u0-u:u1-u]; paint(q,col,a)
    for n,(x,z) in enumerate(((-9.4,57),(-11.4,74))):
        r=np.hypot(X-x,S_-z); paint(line(r-3.6,.26),W); paint(line(r-.2,.3)*0,W); word("H",x,z,2.3,W); word("%d"%(n+1),x+2.9,z+3.9,1.1,Y)
    word("063",0,17,6.4,W);
    # the sign of Monolith: a hexagon with an M
    def emblem(x,s,h,col,a=.9):
        im=Image.new("L",(int(h*P_),int(h*P_)),0); dr=ImageDraw.Draw(im); c=h*P_/2; pg=lambda r:[(c+r*c*math.sin(k*math.pi/3),c-r*c*math.cos(k*math.pi/3)) for k in range(6)]; dr.polygon(pg(.98),fill=255); dr.polygon(pg(.84),fill=0); f=ImageFont.truetype(BOLD,int(h*P_*.56)); b=f.getbbox("М"); dr.text((c-(b[0]+b[2])/2,c-(b[1]+b[3])/2),"М",255,font=f); w=np.asarray(im,np.float32)/255; q=np.zeros_like(X); u,v=int((x-X0)*P_-w.shape[1]/2),int(s*P_-w.shape[0]/2); q[v:v+w.shape[0],u:u+w.shape[1]]=w; paint(q,col,a)
    emblem(-3.4,104,9.6,R)
    word("ПОДЪЁМНИК 1",12,58,1.15,W,90); word("ПОДЪЁМНИК 2",12.2,118,1.15,W,90); word("1",9.3,58,3.2,Y,90); word("2",9.2,118,3.2,Y,90)
    for x in (-5,5): word("СТРУЯ",x,98.6,1.0,R); paint(band(np.abs(X-x),0,3.1)*band(S_,95.0,95.45)*(((X)%1.0)<.5),R); paint(band(np.abs(X-x),0,3.1)*band(S_,95.0,95.45)*(((X)%1.0)>=.5),W)
    # lids of the silos stand in a field of their own
    r=np.maximum(np.abs(X)-4.3,np.abs(S_-43.4)-2.5); paint(line(r,.16),Y); word("ОПАСНО · ПУСК",0,46.7,.55,Y)
    return np.clip(img,0,255)
DI=deckpicture()
def dtile(i,j): return S.tile("dk_%d_%d"%(i,j),DI[i*128:(i+1)*128,j*128:(j+1)*128])
def decks(g,sa,sb,xl,xr,y,lod=0):
    """The deck between two stations; xl, xr: its edges there as functions of s."""
    i=int(sa//4+1e-9); k=sorted({sa,sb})
    for j in range(NX//4):
        a,b=X0+4*j,X0+4*j+4; l0,l1,r0,r1=max(a,xl(sa)),max(a,xl(sb)),min(b,xr(sa)),min(b,xr(sb))
        if r0<=l0+1e-6 and r1<=l1+1e-6: continue
        if r0<l0: l0=r0=min(max(l0,a),b)
        if r1<l1: l1=r1=min(max(l1,a),b)
        u=lambda x,s:((x-a)/4,(s-4*i)/4); S.quad(g,Pt(l0,y(sa),sa),Pt(r0,y(sa),sa),Pt(r1,y(sb),sb),Pt(l1,y(sb),sb),dtile(i,j),(u(l0,sa),u(r0,sa),u(r1,sb),u(l1,sb)),None,lod)
def breaks():
    b=set(range(0,161,4))|set(range(0,34,2))|{34}|set(CVZ)|{73.2,104.}
    for f in (CVL,CVR):
        for (s0,x0),(s1,x1) in zip(zip(CVZ,f),zip(CVZ[1:],f[1:])):
            for x in range(-24,24,4):
                if (x-x0)*(x-x1)<0: b.add(round(s0+(s1-s0)*(x-x0)/(x1-x0),4))
    return sorted(b)
SB=breaks(); sect=lambda s:"fore" if s<48 else "body" if s<106 else "aft"
for sa,sb in zip(SB,SB[1:]):
    m=(sa+sb)/2; cutx=next((l[0] for l in LIFTS if l[2]<m<l[3]),None); decks(sect(m),sa,sb,Ld,(lambda s,c=cutx:min(c,Rd(s))) if cutx else (lambda s:11.7) if 73.2<m<104 else Rd,Yd)
    if 73.2<m<104: decks(sect(m),sa,sb,(lambda s:16.92),Rd,Yd)

# ---------------------------------------------------------------- what is cut out of pictures
S.T["rail"]=cut(2,1.05,lambda d,K:[d.rectangle((0,y*K,2*K,(y+w)*K),fill=c) for y,w,c in((0,.055,(190,196,200,255)),(.36,.04,(158,164,168,255)),(.70,.04,(158,164,168,255)))]+[d.rectangle((x*K,0,(x+.055)*K,1.05*K),fill=(176,182,186,255)) for x in(0,1.)])
S.T["net"]=cut(2,1.4,lambda d,K:[d.line((a*K,0,a*K,1.4*K),fill=(70,74,70,255),width=int(.045*K)) for a in np.arange(0,2.01,.25)]+[d.line((0,a*K,2*K,a*K),fill=(70,74,70,255),width=int(.045*K)) for a in np.arange(.02,1.4,.25)]+[d.rectangle((0,0,2*K,.06*K),fill=(150,156,158,255)),d.rectangle((0,1.33*K,2*K,1.4*K),fill=(150,156,158,255)),d.rectangle((0,0,.06*K,1.4*K),fill=(150,156,158,255)),d.rectangle((1.*K,0,1.06*K,1.4*K),fill=(150,156,158,255))])
S.T["rungs"]=cut(.5,2,lambda d,K:[d.rectangle((0,0,.05*K,2*K),fill=(176,182,186,255)),d.rectangle((.45*K,0,.5*K,2*K),fill=(176,182,186,255))]+[d.rectangle((0,y*K,.5*K,(y+.045)*K),fill=(150,156,160,255)) for y in np.arange(.1,2,.25)])
S.T["truss"]=cut(1,1,lambda d,K:[d.rectangle((0,0,K,.10*K),fill=(168,174,178,255)),d.rectangle((0,.90*K,K,K),fill=(120,126,130,255)),d.line((0,.95*K,.5*K,.05*K),fill=(150,156,160,255),width=int(.08*K)),d.line((.5*K,.05*K,K,.95*K),fill=(140,146,150,255),width=int(.08*K))])
S.tile("grate",(lambda a:(a.__setitem__((slice(None,None,4),),a[::4]*.55),a.__setitem__((slice(None),slice(None,None,4)),a[:,::4]*.62),a)[-1])(np.tile(np.array((126,132,136),np.float32),(32,32,1))))
S.tile("tread",(lambda p:(p.rect(0,.0,1.2,.05,(222,178,42)),[p.rect(x,.1,.03,.16,(96,102,106)) for x in np.arange(.05,1.2,.09)],p.img(.03))[-1])(Pic(1.2,.3,(122,128,132)))); S.tile("riser",Pic(1.2,.25,(78,83,88)).img())
# ================================================================ the hull
BH=12.4/3; B1=BH*2                                                            # three bands of plates, the uppermost lies in the shadow of the deck
def side(b,k):
    """Four metres of the ship's side, band b from below, kind k."""
    p=Pic(4,BH,COL["hull"],seed=100*b+k); p.seamh(0); p.seamh(BH/2); p.seamv(.0); p.seamv(2.0,0,BH/2); p.seamv(1.0,BH/2,BH); p.seamv(3.0,BH/2,BH)
    if b==0:
        for q in range(9): p.drip(.2+q*.43+p.rs.random()*.2,.2+p.rs.random()*1.2,1.2+p.rs.random()*1.4,.05+.06*p.rs.random(),(96,72,52),.34)
        if k==1: p.disc(1.3,1.0,.10,(24,26,28)); p.rect(1.14,.84,.32,.05,tint(p.base,1.2)); p.drip(1.3,1.1,2.4,.22,(112,76,48),.62)
        if k==2: [p.rect(2.4,.3+.3*q,.42,.05,tint(p.base,1.28)) or p.rect(2.4,.35+.3*q,.42,.03,tint(p.base,.55)) for q in range(11)]
        if k==3: p.raised(1.0,.9,1.3,.9,tint(p.base,.95)); p.bolts(1.1,1.0,1.1,.7,.22); p.text(1.65,2.1,.16,"ЗАБОР ВОДЫ",(206,210,212))
    else:
        if k in(0,1): [p.port(x,1.15) for x in((.7,1.5,2.5,3.3) if k==0 else (1.0,3.0))]
        if k==2: p.louvre(.5,.9,1.1,.7); p.louvre(2.3,.9,1.1,.7); p.drip(1.0,1.7,1.5,.5,(60,58,56),.3)
        if k==3: p.disc(.9,3.2,.09,(24,26,28)); p.drip(.9,3.3,.9,.2,(112,76,48),.6); p.pipev(3.3,0,BH,.07); p.box(2.1,1.0,.6,.8); p.cables(0,4,.35)
        if k==4: p.door(2.0,3.3,.9,1.75); p.port(.7,1.3); p.port(3.3,1.3); p.rect(1.45,3.35,1.1,.06,tint(p.base,.5))
        if k==5: p.raised(.4,.6,3.2,2.3,tint(p.base,.97)); p.bolts(.5,.7,3.0,2.1,.3); p.text(2,1.0,.22,"ПРИЁМ ТОПЛИВА",(214,210,170)); [p.disc(x,1.9,.34,tint(p.base,.5)) and p.disc(x,1.9,.27,(150,44,38)) and p.disc(x,1.9,.10,tint(p.base,.6)) for x in(1.1,2.0,2.9)]; p.drip(1.1,2.3,1.6,.25,(70,60,50),.4); p.drip(2.9,2.3,1.6,.2,(70,60,50),.4)
        p.grime(5)
    a=p.img(noise=.02,mottle=.0)
    if b==0: y=(np.arange(a.shape[0])+.5)/PPM; up=BH-y; a[up<.55]=(27,29,31); a[(up>=.55)&(up<.64)]=(214,216,214); m=np.clip(1-(up-.64)/.9,0,1)*(up>.64)*.28; a=a*(1-m[:,None,None])+np.array((86,84,66),np.float32)*m[:,None,None]; a*=(1+(p.rs.random(a.shape[:2])-.5)*.05)[...,None]
    return np.clip(a,0,255)
SIDE={(b,k):side(b,k) for b in(0,1) for k in range(4 if b==0 else 7)}; h0=SIDE[0,0].shape[0]
def hullpicture(sg):
    """The whole side as the one sees it who sails beside it."""
    rs=np.random.default_rng(77); o=np.zeros((2*h0,160*PPM,3),np.float32); pick={1:(0,6,1,2,6,3,0,1,6,4,0,6,5,1,6,2,0,3,6,1,0,6,2,6,0,1,3,6,0,4,6,2,0,6,1,3,6,0,6,1),0:(0,1,0,0,2,0,1,0,3,0,0,1,0,0,1,0,0,3,0,1,0,2,0,0,1,0,0,0,1,0,3,0,0,1,0,0,1,0,0,2)}
    for i in range(40): o[:h0,i*128:(i+1)*128]=SIDE[1,pick[1][i]]; o[h0:,i*128:(i+1)*128]=SIDE[0,pick[0][i]]
    def put(t,s,y,h,col,a=.92,gap=1.):
        f=ImageFont.truetype(BOLD,int(h*PPM*1.37)); b=f.getbbox(t); im=Image.new("L",(b[2]-b[0]+2,b[3]-b[1]+2),0); ImageDraw.Draw(im).text((1-b[0],1-b[1]),t,255,font=f); w=np.asarray(im.resize((int(im.width*gap),im.height)),np.float32)/255*a; u=int(((160-s) if sg>0 else s)*PPM-w.shape[1]/2); v=int((B1-y)*PPM-w.shape[0]/2); q=o[v:v+w.shape[0],u:u+w.shape[1]]; q[:]=q*(1-w[...,None])+np.array(col,np.float32)*w[...,None]
    W_=(226,230,230); put("063",148 if sg>0 else 146,5.6,3.6,W_); put("МОНОЛИТ",30,6.4,1.5,W_,.9,1.25)
    for s,k in ((4.5,0),(156.5,0)):                                           # how deep she lies
        for j in range(5): put("%d"%(72+2*j),s,.9+j*.62,.34,W_)
    return np.clip(o,0,255)
HP={sg:hullpicture(sg) for sg in(-1,1)}
S.tile("under",(lambda p:(p.seamh(2),p.seamv(0),p.seamv(2,0,2),p.seamh(0),p.grime(8,(60,52,40),.35),p.img(.03,mottle=.0))[-1])(Pic(4,4,COL["under"],seed=3)))
S.tile("under2",(lambda p:(p.seamh(2),p.seamv(0),p.seamv(2,2,4),p.seamh(0),p.grime(5,(60,52,40),.3),[p.raised(1.0+q*.9,1.0,.5,.16,(150,152,150)) for q in(0,1)],p.img(.03,mottle=.0))[-1])(Pic(4,4,COL["under"],seed=4)))
def hnorm(sg,s,t): e=.05; a=hull(sg,min(160,s+.5),t)-hull(sg,max(0,s-.5),t); b=hull(sg,s,min(1,t+e))-hull(sg,s,max(-.999,t-e)); n=np.cross(a,b); n=n if n[0]*sg>0 else -n; return unit(n+1e-9)
HSL=sorted(set(range(0,161,4))|{2,6,10,14}|{48,68,108,128})
for sg in(-1,1):
    for sa,sb in zip(HSL,HSL[1:]):
        m=(sa+sb)/2; bay=sg>0 and any(l[2]<m<l[3] for l in LIFTS); i=int(m//4); g=sect(m); ul,ur=((160-sb),(160-sa)) if sg>0 else (sa,sb); s0,s1=(sb,sa) if sg>0 else (sa,sb); ci=int((ul+1e-6)//4); fu=lambda u:(u-4*ci)/4
        for b in(0,1):
            if b==1 and (bay or sg>0 and 76<m<96): continue                    # the lifts have openings there, and the box with the stairs stands before it
            t="hs_%d_%d_%d"%(sg,b,ci); S.tile(t,HP[sg][(1-b)*h0:(2-b)*h0,ci*128:(ci+1)*128]); n=2 if sa<40 else 1
            for k in range(n):
                y1,y0=BH*(b+1-k/n),BH*(b+1-(k+1)/n); P=[hull(sg,s0,y1/12.4),hull(sg,s1,y1/12.4),hull(sg,s1,y0/12.4),hull(sg,s0,y0/12.4)]; N=[hnorm(sg,s0,y1/12.4),hnorm(sg,s1,y1/12.4),hnorm(sg,s1,y0/12.4),hnorm(sg,s0,y0/12.4)]; S.quad(g,*P,t,((fu(ul),k/n),(fu(ur),k/n),(fu(ur),(k+1)/n),(fu(ul),(k+1)/n)),None,0,0,N)
        T=(0,-.18,-.42,-.70,-.90,-1.)
        for k in range(5): P=[hull(sg,s0,T[k]),hull(sg,s1,T[k]),hull(sg,s1,T[k+1]),hull(sg,s0,T[k+1])]; N=[hnorm(sg,s0,T[k]),hnorm(sg,s1,T[k]),hnorm(sg,s1,T[k+1]),hnorm(sg,s0,T[k+1])]; S.quad(g,*P,"under" if (i+k)%4 else "under2",((fu(ul),0),(fu(ur),0),(fu(ur),1),(fu(ul),1)),None,0,0,N)
# ---- the overhang of the deck: plates, ribs, pipes, lamps
def over(k):
    p=Pic(4,4,tint(COL["hull"],.80),seed=300+k); p.seamh(0); p.seamh(2); p.seamv(0); p.seamv(2)
    if k==1: p.pipeh(0,4,1.0,.08); p.pipeh(0,4,1.35,.05); p.raised(1.5,2.5,.9,.8,tint(p.base,.95)); p.bolts(1.56,2.56,.78,.68,.25)
    if k==2: p.cables(0,4,.8); p.louvre(1.2,2.3,1.5,.9)
    p.grime(4); return p.img(.02,mottle=0)
for k in range(3): S.tile("over%d"%k,over(k))
e=Pic(4,TH,(88,94,99),seed=12); e.seamv(0); e.rect(0,0,4,.07,(150,154,156)); e.rect(0,TH-.06,4,.06,(48,51,54)); [e.raised(x,.24,.34,.20,(60,64,68)) and e.rect(x+.08,.29,.18,.09,(255,240,190)) for x in(.5,2.5)]; e.disc(1.6,.42,.07,(20,22,24)); e.drip(1.6,.48,.3,.1,(110,74,48),.5); [e.bolt(x,.16) for x in np.arange(.2,4,.4)]; S.tile("edge",e)
OV=lambda sg,s:(Pt(sg*abs(Ld(s) if sg<0 else Rd(s)),Yd(s)-TH,s),Pt(sg*hx(s,B1),B1,s))
for sa,sb in zip(SB,SB[1:]):
    m=(sa+sb)/2; i=int(m//4); g=sect(m)
    for sg in(-1,1):
        if sg>0 and any(l[2]<m<l[3] for l in LIFTS): continue
        e=Ld if sg<0 else Rd; s0,s1=(sb,sa) if sg>0 else (sa,sb); f=lambda s:((160-s) if sg>0 else s)%4/4; u0,u1=f(s0),f(s1); u1=u1 or 1.
        S.quad(g,Pt(e(s0),Yd(s0),s0),Pt(e(s1),Yd(s1),s1),Pt(e(s1),Yd(s1)-TH,s1),Pt(e(s0),Yd(s0)-TH,s0),"edge",((u0,0),(u1,0),(u1,1),(u0,1)),None,0)
        a0,b0=OV(sg,s0); a1,b1=OV(sg,s1)
        if sg>0 and 76<m<96: k_=lambda a,b:b+(a-b)*((13.9-b[0])/(a[0]-b[0])); b0,b1=k_(a0,b0),k_(a1,b1)      # only what shows outside of the box with the stairs
        L=np.linalg.norm(a0-b0); n=max(1,int(round(L/4)))
        for k in range(n): h=lambda a,b,t:a+(b-a)*t; S.quad(g,h(a0,b0,k/n),h(a1,b1,k/n),h(a1,b1,(k+1)/n),h(a0,b0,(k+1)/n),"over%d"%((i*7+k*5)%11%3 if (i*7+k*5)%11<3 else 0),((u0,0),(u1,0),(u1,1),(u0,1)),None,0)
CU=Pic(4,.16,(206,208,204),seed=13); [CU.rect(x,0,1.,.16,(222,178,42)) for x in(0,2)]; S.tile("curb",CU.img(.03))
for sa,sb in zip(SB,SB[1:]):                                                  # a low coaming all along the edge, painted so that one sees it at night
    m=(sa+sb)/2; g=sect(m)
    for sg in(-1,1):
        if sg>0 and any(l[2]<m<l[3] for l in LIFTS): continue
        e=Ld if sg<0 else Rd; h=V(0,.13,0); f=lambda s:s%4/4; u0,u1=f(sa),f(sb) or 1.; o0,o1=Pt(e(sa),Yd(sa),sa),Pt(e(sb),Yd(sb),sb); i0,i1=Pt(e(sa)-sg*.18,Yd(sa),sa),Pt(e(sb)-sg*.18,Yd(sb),sb)
        q=(o0+h,i0+h,i1+h,o1+h) if sg>0 else (i0+h,o0+h,o1+h,i1+h); S.quad(g,*q,"curb",((u0,0),(u0,1),(u1,1),(u1,0)),(0,1,0),0); S.quad(g,*((i1+h,i0+h,i0,i1) if sg<0 else (i0+h,i1+h,i1,i0)),"curb",((u0,0),(u1,0),(u1,1),(u0,1)),(-sg,0,0),1); S.quad(g,*((o0+h,o1+h,o1,o0) if sg<0 else (o1+h,o0+h,o0,o1)),"curb",((u0,0),(u1,0),(u1,1),(u0,1)),(sg,0,0),1)
for s in range(10,160,8):                                                     # ribs under it
    for sg in(-1,1):
        if sg>0 and any(l[2]-1<s<l[3]+1 for l in LIFTS): continue
        a,b=OV(sg,s); d=V(0,-.55,0); q=V(0,0,.09); [S.quad(sect(s),*( (a-q*w,b-q*w,b-q*w+d*.2,a-q*w+d) if w*sg>0 else (b-q*w,a-q*w,a-q*w+d,b-q*w+d*.2) ),S.mat("grey"),None,(0,0,-w),1) for w in(-1,1)]; S.quad(sect(s),a+d-q,a+d+q,b+d*.2+q,b+d*.2-q,S.mat("grey"),None,(sg*.5,-1,0),1)
# ---- the bow: the plate between the sides with the sign of the ship, the stem, the bulb
bw,tw=hx(0,B1),8.; yt=Yd(0)-TH; p=Pic(2*tw,yt-B1,COL["hull"],seed=41); p.plates(1.5,3.0); c_=tw
for sx in(-1,1): p.sunk(c_+sx*4.3-.55,3.0,1.1,.7,(40,44,48)); p.raised(c_+sx*4.3-.75,2.85,1.5,.14,tint(p.base,1.1)); p.drip(c_+sx*4.3,3.7,2.0,.6,(104,74,50),.5); p.port(c_+sx*2.7,1.2); p.port(c_+sx*5.6,1.0)
p.disc(c_,3.4,1.62,tint(p.base,.72)); p.poly([(c_+1.5*math.sin(k*math.pi/3),3.4-1.5*math.cos(k*math.pi/3)) for k in range(6)],(192,42,38)); p.poly([(c_+1.24*math.sin(k*math.pi/3),3.4-1.24*math.cos(k*math.pi/3)) for k in range(6)],(222,226,226)); p.text(c_,3.4,1.25,"М",(192,42,38)); p.grime(20); S.tile("bow",p.img(.02,top=.35))
f=lambda x,y:((x+tw)/(2*tw),(yt-y)/(yt-B1)); S.quad("fore",Pt(tw,yt,0),Pt(-tw,yt,0),Pt(-bw,B1,0),Pt(bw,B1,0),"bow",((0,0),(1,0),((tw+bw)/2/tw,1),((tw-bw)/2/tw,1)),(0,0,-1),0); S.quad("fore",Pt(8,Yd(0),0),Pt(-8,Yd(0),0),Pt(-8,Yd(0)-TH,0),Pt(8,Yd(0)-TH,0),"edge",None,(0,0,-1),0)
for k in range(4): y1,y0=B1*(1-k/4),B1*(1-(k+1)/4); S.quad("fore",Pt(hx(0,y1),y1,0),Pt(-hx(0,y1),y1,0),Pt(-hx(0,y0),y0,0),Pt(hx(0,y0),y0,0),S.mat("dark" if k==3 else "grey","c"),None,(0,0,-1),0)
S.turn("fore",Pt(0,-3.5,0),[(-3.4,.02),(-3.1,.75),(-2.2,1.35),(-.5,1.72),(2.5,1.80),(7.,1.5),(11.,.4)],"under",12,0,"z",t="under")
# ---- the stern: name, a deck open to the water with the mooring gear, lamps, the steps in the plates
xw=8.3; yt=DK-TH; HO=(-7.0,7.0,7.3,10.9); p=Pic(2*xw,yt,COL["hull"],seed=43); p.plates(1.55,3.1); p.rect(0,yt-.55,2*xw,.55,(27,29,31)); p.rect(0,yt-.64,2*xw,.09,(214,216,214)); p.text(xw,yt-5.9,.95,"АДМИРАЛ МОНОЛИТ",(226,230,230),sx=1.1); p.text(xw,yt-4.55,.62,"ПОРТ МОНОЛИТ",(206,210,210))
[p.port(xw+x,.9) for x in(-6,-3,3,6)]; [p.rect(xw+6.9,5.9+.32*k,.5,.06,tint(p.base,1.3)) or p.rect(xw+6.9,5.96+.32*k,.5,.04,tint(p.base,.5)) for k in range(18)]; p.door(xw-5.6,yt-1.6,1.5,2.3,None,"ВОДОЛАЗЫ"); p.door(xw+4.4,yt-1.6,1.1,2.0); p.grime(26); S.tile("stern",p.img(.02,top=.2,bottom=0))
hu=lambda x:(x+xw)/2/xw; hv=lambda y:(yt-y)/yt; S.wall("aft",Pt(-xw,yt,160),Pt(xw,yt,160),Pt(xw,0,160),Pt(-xw,0,160),"stern",[(hu(HO[0]),hu(HO[1]),hv(HO[3]),hv(HO[2]))],0)
for sg in(-1,1):
    q=[Pt(sg*xw,yt,160),Pt(sg*15,yt,160),Pt(sg*hx(160,B1),B1,160),Pt(sg*xw,B1,160)]; S.quad("aft",*(q if sg>0 else [q[1],q[0],q[3],q[2]]),"over0",None,(0,0,1),0); q=[Pt(sg*xw,B1,160),Pt(sg*hx(160,B1),B1,160),Pt(sg*hx(160,0),0,160),Pt(sg*xw,0,160)]; S.quad("aft",*(q if sg>0 else [q[1],q[0],q[3],q[2]]),"over0",((0,0),(.3,0),(.3,1),(0,1)),(0,0,1),0)
S.quad("aft",Pt(-15,DK,160),Pt(15,DK,160),Pt(15,DK-TH,160),Pt(-15,DK-TH,160),"edge",None,(0,0,1),0)
T=(0,-.18,-.42,-.70,-.90,-1.)
for k in range(5): a,b=hull(1,160,T[k]),hull(1,160,T[k+1]); S.quad("aft",a*V(-1,1,1),a,b,b*V(-1,1,1),"under",None,(0,0,1),0)
a0,a1,y0,y1=HO; z0=154.5; R_=lambda w,h,sd,f=None:(lambda p:((f(p) if f else None),p.img(.02,top=.25))[-1])(Pic(w,h,(118,126,134),seed=sd))
S.tile("moorb",R_(14,3.6,44,lambda p:(p.plates(1.8,2.8),p.door(3,3.5,.95,1.95),p.door(11,3.5,.95,1.95),p.pipeh(0,14,.5,.07),p.pipeh(0,14,.72,.05),p.cables(0,14,1.0),p.fire(4.6,1.9),p.buoy(6.0,2.0),p.sign(7.6,1.5,2.2,.6,"ШВАРТОВНАЯ ПАЛУБА",(40,60,104)),p.box(10.0-3,1.5,.5,.7),p.grime(12)))); S.tile("moors",R_(5.5,3.6,45,lambda p:(p.plates(1.8,2.8),p.pipeh(0,5.5,.6,.07),p.box(2,1.6,.6,.8),p.grime(6)))); S.tile("moorf",(lambda p:(p.plates(2.,2.),[p.rect(x,0,.10,5.5,(224,178,42)) for x in(.5,13.4)],p.img(.05))[-1])(Pic(14,5.5,(74,82,80),seed=46)))
S.quad("aft",Pt(a0,y1,z0),Pt(a1,y1,z0),Pt(a1,y0,z0),Pt(a0,y0,z0),"moorb",None,(0,0,1),0); S.quad("aft",Pt(a0,y1,160),Pt(a0,y1,z0),Pt(a0,y0,z0),Pt(a0,y0,160),"moors",None,(1,0,0),0); S.quad("aft",Pt(a1,y1,z0),Pt(a1,y1,160),Pt(a1,y0,160),Pt(a1,y0,z0),"moors",None,(-1,0,0),0); S.quad("aft",Pt(a0,y0,z0),Pt(a1,y0,z0),Pt(a1,y0,160),Pt(a0,y0,160),"moorf",None,(0,1,0),0); S.quad("aft",Pt(a0,y1,160),Pt(a1,y1,160),Pt(a1,y1,z0),Pt(a0,y1,z0),"moors",None,(0,-1,0),0)
for x in(-5.5,-2.2,2.2,5.5): [S.cyl("aft",Pt(x+q,y0,159.2),Pt(x+q,y0+.62,159.2),.16,"dark",8) for q in(-.28,.28)]; S.box("aft",Pt(x,y0+.05,159.2),(.65,.05,.3),"steel")
for x in(-3.6,3.6): S.cyl("aft",Pt(x-.9,y0+.75,157),Pt(x+.9,y0+.75,157),.42,"cable",10); [S.cyl("aft",Pt(x+q,y0+.75,157),Pt(x+q*1.06,y0+.75,157),.66,"steel",12) for q in(-.95,.9)]; S.box("aft",Pt(x,y0+.25,157),(1.3,.25,.5),"grey"); S.box("aft",Pt(x+1.35,y0+.6,157),(.3,.45,.35),"green")
S.rail("aft",[Pt(a0,y0,159.9),Pt(a1,y0,159.9)],1.0); [S.box("aft",Pt(x,y1-.08,157.5),(.5,.05,.12),"lamp",lod=1) for x in(-4.5,0,4.5)]

# ================================================================ the island
IX=14.3
def pts(y0,y1,bot,top,cx_=IX):
    a,b,c,d=bot; e,f,g,h=top; P=lambda x,y,s:Pt(cx_+x,y,s)
    return dict(l=(P(-e,y1,g),P(-f,y1,h),P(-b,y0,d),P(-a,y0,c)),r=(P(f,y1,h),P(e,y1,g),P(a,y0,c),P(b,y0,d)),f=(P(e,y1,g),P(-e,y1,g),P(-a,y0,c),P(a,y0,c)),b=(P(-f,y1,h),P(f,y1,h),P(b,y0,d),P(-b,y0,d)),t=(P(-e,y1,g),P(e,y1,g),P(f,y1,h),P(-f,y1,h)))
def size(q): return np.linalg.norm(q[1]-q[0])*.5+np.linalg.norm(q[2]-q[3])*.5,np.linalg.norm(q[0]-q[3])*.5+np.linalg.norm(q[1]-q[2])*.5
def painted(g,q,name,draw,seed=1,holes=(),lod=0,top=.0,base=COL["house"],dx=3.1,dy=1.55,cols=1,ppm=PPM):
    w,h=size(q); p=Pic(w,h,base,seed=seed,ppm=ppm); p.plates(dy,dx); draw(p); S.tile(name,p.img(.02,top=top,bottom=.10)); S.wall(g,*q,name,holes,lod,cols)
roofpic=lambda w,h,sd,dr=None:(lambda p:(p.plates(2.,2.),dr(p) if dr else None,p.img(.05,mottle=.03))[-1])(Pic(w,h,(92,98,102),seed=sd))
# ---- the lowest house: doors, pipes, ducts, hoses, the number of the ship
Q1=pts(DK-.1,19.4,(2.9,3.1,72,105),(2.6,2.8,73.4,104.2)); WL,HL=size(Q1["l"]); sl=lambda s:s-72.; yl=lambda y:(19.4-y)
def port1(p):
    for x in (3.0,4.6,6.2,14.0,15.6,24.6,26.2,27.8,29.4): p.port(x,1.05)
    for x in (3.0,6.2,9.6,11.2,25.2,28.6): p.port(x,3.35,lit=x in(6.2,11.2))
    p.pipeh(.4,32,.28,.06); p.pipeh(.4,20,.46,.045,(170,60,52)); p.cables(8,32,1.95,5); p.text(8.17,2.63,2.3,"063",(62,70,78)); p.text(8.1,2.55,2.3,"063",(236,240,241))
    p.door(1.6,6.1,.95,1.95,None,"12"); p.door(14.6,6.1,1.0,2.0,None,"МЕДПУНКТ"); p.door(28.9,6.1,.95,1.95,None,"СКЛАД"); p.louvre(17.2,.75,1.6,.9); p.louvre(19.3,.75,1.6,.9); p.louvre(30.4,2.9,1.5,1.2)
    for x in (3.4,16.2,26.4): p.fire(x,4.6)
    for x in (5.2,18.4,30.6): p.buoy(x,4.9)
    p.box(12.4,4.2,.7,1.1,None,(222,178,42)); p.box(13.2,4.5,.45,.7); p.box(24.2,4.1,.9,1.2,None,(188,40,36)); p.pipev(12.1,.4,4.2,.05); p.pipev(24.0,2.0,6.1,.07); p.pipev(27.4,.4,6.1,.05); p.sign(9.4,5.0,2.2,.62,"БЕРЕГИСЬ|ВИНТОВ И СТРУИ"); p.sign(18.9,2.6,1.9,.5,"НЕ КУРИТЬ",(224,178,42),(30,30,32)); [p.rect(23.15,.9+.3*k,.5,.055,tint(p.base,1.22)) or p.rect(23.15,.955+.3*k,.5,.04,tint(p.base,.5)) for k in range(16)]
    p.text(21.9,3.3,.28,"ВХОД",(40,46,52)); p.hazard(20.9,5.95,1.9,.25) if 0 else None; p.grime(34)
DOOR=(93.1,94.6); u_=lambda s,v:(s-(73.4+(72-73.4)*v))/((104.2-73.4)+((105-72)-(104.2-73.4))*v); vd=(19.4-15.45)/6.3; painted("isle",Q1["l"],"is1l",port1,51,[(u_(DOOR[0],.82),u_(DOOR[1],.82),vd,(19.4-DK)/6.3)],cols=8)
def star1(p):
    for x in np.arange(2.2,31,1.9): p.port(x,1.1)
    for x in (4.1,7.9,11.7,19.3,23.1,26.9): p.port(x,3.2)
    p.pipeh(.4,32,.3,.07); p.pipeh(.4,32,.5,.05); p.cables(1,31,2.1,4); p.louvre(13.4,2.9,1.8,1.1); p.louvre(15.6,2.9,1.8,1.1); p.door(9.6,6.1); p.door(21.2,6.1); p.fire(11.0,4.6); p.fire(24.6,4.6); p.buoy(13.0,5.1); p.buoy(28.6,4.9); p.box(17.9,4.1,.8,1.2); p.pipev(6.1,2.3,6.1,.06); p.pipev(25.9,2.3,6.1,.08); p.grime(34)
painted("isle",Q1["r"],"is1r",star1,52,cols=8)
def front1(p):
    w=p.w; p.text(w/2,1.0,.42,"АДМИРАЛ МОНОЛИТ",(222,178,42),sx=.92); [p.port(w/2+x,2.1) for x in(-1.9,-.95,.95,1.9)]; p.port(w/2,2.1,.16,True); p.door(w/2-1.5,6.1,.95,1.95); p.fire(w/2-.45,4.6); p.louvre(w/2+.7,3.3,1.4,1.0); p.box(w/2+.5,4.7,.6,.8); p.pipev(w/2+2.35,.3,6.1,.06); [p.rect(w/2-1.7+k*.42,1.42,.38,.16,c) for k,c in enumerate(((188,40,36),(222,178,42),(48,92,160),(52,142,78),(188,40,36),(224,226,224),(222,178,42),(48,92,160),(188,40,36)))]; p.grime(8)
painted("isle",Q1["f"],"is1f",front1,53)
def back1(p): w=p.w; [p.port(w/2+x,1.2) for x in(-1.8,0,1.8)]; p.door(w/2+1.4,6.1,.95,1.95); p.louvre(w/2-2.2,2.6,1.5,1.5); p.text(w/2-.16,5.04,.8,"063",(62,70,78)); p.text(w/2-.2,5.0,.8,"063",(236,240,241)); p.fire(w/2-2.3,4.9); p.pipev(w/2+2.5,.3,6.1,.07); p.grime(8)
painted("isle",Q1["b"],"is1b",back1,54)
S.tile("roof1",roofpic(5.6,30.8,55)); S.wall("isle",*Q1["t"],"roof1",[(0,1,(75-73.4)/30.8,(91-73.4)/30.8)],0)
# ---- houses with windows all round: walls that have a thickness, glass between posts, a lining inside
S.T["gl"]=np.tile(np.array((150,190,205,70),np.float32),(4,4,1)); GL="windows@glass"; S.part("windows")
def lining(w,h,sd,f=None,low=1.05): p=Pic(w,h,(206,208,202),seed=sd); p.rect(0,h-low,w,low,(112,130,124)); p.rect(0,h-low,w,.04,(52,58,60)); p.rect(0,h-.12,w,.12,(58,62,66)); [p.seamv(x,0,h-.12) for x in np.arange(1.2,w,1.2)]; (f(p) if f else None); return p.img(.012,mottle=.02,bottom=.12,top=.10)
def glazed(g,inn,q,lo,hi,name,sides,draw,seed,door=None,base=COL["house"],lod=0,step=1.25,inp=None):
    """q: the four walls of pts(); lo, hi: where the glass begins and ends, by share of the height"""
    for i,k in enumerate("lrfb"):
        A,B,C,D=q[k]; nn=unit(np.cross(C-A,B-D)); w,h=size(q[k]); f=lambda u,v,o=0.:(A*(1-u)+B*u)*(1-v)+(D*(1-u)+C*u)*v+nn*o; T=.09; n=max(1,int(round(w/step))); full=k not in sides; holes=[door[1:]] if door and door[0]==k else []
        p=Pic(w,h,base,seed=seed+i); p.plates(1.5,2.6); draw(p,k); nm="%s_%s"%(name,k); S.tile(nm,p.img(.02,bottom=.12,top=.06)); S.tile(nm+"i",lining(w,h,seed+40+i,(lambda p_,k=k:inp(p_,k)) if inp else None)); v0,v1=(1-hi),(1-lo)
        for a,b in (((0,1),) if full else ((0,v0),(v1,1))):
            hh=[(x0,x1,max(0,(y0-a)/(b-a)),min(1,(y1-a)/(b-a))) for x0,x1,y0,y1 in holes if y1>a and y0<b]
            S.wall(g,f(0,a),f(1,a),f(1,b),f(0,b),nm,hh,lod,1,1,(0,a,1,b)); hi_=[(1-x1,1-x0,y0,y1) for x0,x1,y0,y1 in hh]; S.wall(inn,f(1,a,-T),f(0,a,-T),f(0,b,-T),f(1,b,-T),nm+"i",hi_,1,1,1,(0,a,1,b))
        for x0,x1,y0,y1 in holes: doorway(inn,f,x0,x1,y0,y1,-T,h)
        if full: continue
        dk=S.mat("dark"); S.quad(g,f(0,v1,-T),f(1,v1,-T),f(1,v1),f(0,v1),dk,None,(0,1,0),1); S.quad(g,f(0,v0),f(1,v0),f(1,v0,-T),f(0,v0,-T),dk,None,(0,-1,0),1)
        for j in range(n+1):
            u=j/n; d=.055/w; u0,u1=max(0,u-d),min(1,u+d); S.quad(g,f(u0,v0,.01),f(u1,v0,.01),f(u1,v1,.01),f(u0,v1,.01),S.mat("house"),None,nn,lod); S.quad(inn,f(u1,v0,-T),f(u0,v0,-T),f(u0,v1,-T),f(u1,v1,-T),dk,None,-nn,1)
            if j<n: S.quad(GL,f(u+d,v0,-.04),f((j+1)/n-d,v0,-.04),f((j+1)/n-d,v1,-.04),f(u+d,v1,-.04),"gl",None,nn,lod,1)
def doorway(g,f,x0,x1,y0,y1,T,h,c="steel"):
    """The thickness of a wall round an opening, and a frame on both sides of it."""
    m=S.mat(c); S.quad(g,f(x0,y0,0),f(x0,y0,T),f(x0,y1,T),f(x0,y1,0),m,None,f(1,.5)-f(0,.5)); S.quad(g,f(x1,y0,T),f(x1,y0,0),f(x1,y1,0),f(x1,y1,T),m,None,f(0,.5)-f(1,.5)); S.quad(g,f(x0,y0,0),f(x1,y0,0),f(x1,y0,T),f(x0,y0,T),m,None,(0,-1,0))
Q2=pts(19.3,22.6,(2.7,2.7,74.6,92),(3.2,2.9,73.6,91.4)); Q3=pts(22.5,25.2,(2.0,2.2,76,88.5),(2.3,2.3,75.4,88))
def d2(p,k):
    if k in "lr": p.cables(.3,p.w-.3,p.h-.34,3); [p.fire(x,p.h-1.02) for x in(3.0,11.5)]; p.text(p.w/2,.26,.30,"063  МОНОЛИТ  063",(60,68,74)); [p.bolt(x,p.h-.12) for x in np.arange(.3,p.w,.6)]
    if k=="b": p.louvre(3.9,1.0,1.1,.9); p.pipev(.35,0,p.h,.06); p.text(1.35,.42,.2,"МОСТИК",(40,46,52)); p.fire(2.2,1.5); p.grime(5)
    if k=="f": p.text(p.w/2,p.h-.55,.36,"МОНОЛИТ",(60,68,74)); [p.bolt(x,.12) for x in np.arange(.3,p.w,.6)]
def d3(p,k):
    if k in "lr": p.cables(.3,p.w-.3,p.h-.30,2); p.fire(4.0,p.h-.9); [p.bolt(x,p.h-.1) for x in np.arange(.3,p.w,.6)]
def i2(p,k):
    if k=="b": p.sign(1.0,.5,1.5,.5,"МОСТИК|ФЛАГМАНА",(40,60,104)); p.box(3.6,1.3,.6,.9); p.fire(2.9,1.6)
glazed("isle","in_rooms",Q2,.36,.80,"h2","lrf",d2,60,("b",.155,.345,(3.3-2.18)/3.3,1-.05),inp=i2); glazed("isle","in_rooms",Q3,.34,.80,"h3","lrfb",d3,70)
S.tile("roof2",roofpic(6,17.8,56)); S.wall("isle",*Q2["t"],"roof2",[(0,1,(76.2-73.6)/17.8,(87.8-73.6)/17.8)],0); S.tile("roof3",roofpic(4.6,12.6,57)); S.wall("isle",*Q3["t"],"roof3",(),0)
# the edge of every roof stands out a little
for Q,y in((Q2,22.6),(Q3,25.2)):
    a,b,c,d=Q["t"]; o=V(0,0,0); ce=(a+b+c+d)/4; E=[q+(q-ce)*V(.10,0,.03) for q in(a,b,c,d)]
    for i in range(4): p0,p1=E[i],E[(i+1)%4]; S.quad("isle",p1+V(0,.12,0),p0+V(0,.12,0),p0-V(0,.10,0),p1-V(0,.10,0),S.mat("house"),None,np.cross(p1-p0,(0,1,0))*(1 if np.cross(p1-p0,(0,1,0))@((p0+p1)/2-ce)>0 else -1),0); q0,q1=[(a,b,c,d)[i],(a,b,c,d)[(i+1)%4]]; S.quad("isle",p0+V(0,.12,0),p1+V(0,.12,0),q1+V(0,.12,0),q0+V(0,.12,0),S.mat("house"),None,(0,1,0),0); S.quad("isle",p0-V(0,.1,0),p1-V(0,.1,0),q1-V(0,.1,0),q0-V(0,.1,0),S.mat("dark"),None,(0,-1,0),0)
# ---- the tower of the radars: four big faces, feeders, platforms, the turning aerial
Q4=pts(25.1,31.5,(1.9,1.9,78.2,86.4),(1.0,1.0,80,84.8))
def d4(p,k): p.pipev(.5,0,p.h,.05); p.cables(.3,p.w-.3,p.h-.5,3); p.grime(6)
for i,k in enumerate("lrfb"): painted("isle",Q4[k],"is4"+k,lambda p,k=k:d4(p,k),80+i)
S.wall("isle",*Q4["t"],"roof3",(),0)
p=Pic(2.6,3.0,(196,200,196),seed=85); p.raised(0,0,2.6,3.0,(196,200,196),.06,0); p.sunk(.18,.18,2.24,2.64,(170,176,172)); [p.rect(.22+.19*i,.22+.19*j,.15,.15,(206,210,206)) for i in range(12) for j in range(14)]; p.bolts(.09,.09,2.42,2.82,.3); S.tile("array",p)
for k in "lrfb":
    A,B,C,D=Q4[k]; n=unit(np.cross(C-A,B-D)); m=(A+B)*.5*.42+(C+D)*.5*.58+n*.16; r=unit(B-A); u=np.cross(n,r); u=u if u[1]>0 else -u; w=1.3 if k in "lr" else .95
    c=[m-r*w+u*1.5,m+r*w+u*1.5,m+r*w-u*1.5,m-r*w-u*1.5]; S.quad("isle",*c,"array",None,n,0); [S.quad("isle",c[i],c[(i+1)%4],c[(i+1)%4]-n*.16,c[i]-n*.16,S.mat("grey"),None,np.cross(c[(i+1)%4]-c[i],n),1) for i in range(4)]
S.part("radar",Pt(IX,33.4,82.4),(0,1,0)); S.cyl("isle",Pt(IX,31.4,82.4),Pt(IX,33.3,82.4),.32,"house",10,lod=0); S.turn("isle",Pt(IX,32.9,82.4),[(0,.34),(.1,.55),(.25,.55),(.3,.3)],"steel",10)
S.tile("dish",(lambda p:(p.raised(0,0,6.0,1.5,(200,204,202),.05,0),[p.rect(.1+.25*i,.12,.18,1.26,(168,174,172)) for i in range(23)],[p.rect(0,y,6,.05,(120,126,128)) for y in(.45,1.0)],p.img(.02))[-1])(Pic(6.0,1.5,(200,204,202))))
S.box("radar",Pt(IX,34.05,82.28),(3.0,.75,.10),"white",lod=0,tex=dict(f="dish",k="dish")); S.box("radar",Pt(IX,33.45,82.5),(.5,.25,.35),"steel",lod=0); S.box("radar",Pt(IX,34.95,82.3),(1.9,.08,.14),"white"); [S.cyl("radar",Pt(IX+x,34.05,82.4),Pt(IX+x*.25,33.4,82.9),.05,"steel",5) for x in(-2.2,2.2,-1.1,1.1)]
# the mast: a lattice, yards, lamps, aerials
for a,b in ((0,1),(1,2),(2,3),(3,0)):
    q=[(-.45,86.0),(.45,86.0),(.45,86.9),(-.45,86.9)]; (x0,s0),(x1,s1)=q[a],q[b]; f=lambda x,s,y:Pt(IX+x*(1-.55*(y-25.2)/14),y,86.45+(s-86.45)*(1-.55*(y-25.2)/14)); [S.quad("isle",f(x1,s1,25.2+1.4*(k+1)),f(x0,s0,25.2+1.4*(k+1)),f(x0,s0,25.2+1.4*k),f(x1,s1,25.2+1.4*k),"truss",None,None,0 if k%2==0 else 0,1) for k in range(10)]
S.cyl("isle",Pt(IX,39.0,86.45),Pt(IX,43.0,86.45),.05,"white",5,lod=0)
for y,w in((31.0,2.6),(34.0,2.1),(37.0,1.5)):
    S.box("isle",Pt(IX,y,86.45),(w,.06,.06),"steel",lod=0)
    for x in(-w,-w*.5,w*.5,w): S.cyl("isle",Pt(IX+x,y,86.45),Pt(IX+x,y+.9+.3*(x==w),86.45),.028,"white",4); S.box("isle",Pt(IX+x,y-.14,86.45),(.07,.10,.07),"dark")
    for sg in(-1,1): S.cyl("isle",Pt(IX+sg*w,y,86.45),Pt(IX+sg*.4,y-2.2,86.45),.014,"cable",3,cap=0)
S.turn("isle",Pt(IX,37.3,85.9),[(-.45,.02),(-.3,.34),(0,.46),(.3,.34),(.45,.02)],"white",10); S.box("isle",Pt(IX,28.9,87.3),(1.1,.06,.55),"grate"); S.rail("isle",[Pt(IX-1.1,28.95,86.8),Pt(IX-1.1,28.95,87.85),Pt(IX+1.1,28.95,87.85),Pt(IX+1.1,28.95,86.8)],.9)
# ---- the funnel
FX=14.9; Q5=pts(19.3,25.6,(2.05,2.05,95.2,103),(1.6,1.6,96.2,102.4),FX); Q6=pts(25.5,26.6,(1.55,1.55,96.5,102.1),(1.5,1.5,96.8,102.2),FX)
def d5(p,k):
    w=p.w
    if k in "lr": r=1.75; c=(w/2,2.9); [p.poly([(c[0]+q*math.sin(i*math.pi/3),c[1]-q*math.cos(i*math.pi/3)) for i in range(6)],col) for q,col in((r,(188,40,36)),(r*.85,p.base))]; p.text(c[0],c[1],1.45,"М",(188,40,36)); p.louvre(.5,4.9,1.5,.9); p.louvre(w-2.0,4.9,1.5,.9); p.rect(0,0,w,.55,(40,42,45)); p.rect(0,.55,w,.10,(188,40,36)); [p.rect(w*.5-.25,5.0+.28*i,.5,.05,tint(p.base,1.2)) for i in range(5)]
    else: p.rect(0,0,w,.55,(40,42,45)); p.rect(0,.55,w,.10,(188,40,36)); p.louvre(w/2-1.0,1.2,2.0,1.4); p.door(w/2,6.1,.85,1.8); p.box(w/2+.75,4.6,.5,.7)
    p.grime(8)
for i,k in enumerate("lrfb"): painted("isle",Q5[k],"is5"+k,lambda p,k=k:d5(p,k),90+i); S.quad("isle",*Q6[k],S.mat("dark"),None,None,0)
S.quad("isle",*Q5["t"],"roof3",None,None,0); S.quad("isle",*Q6["t"],S.mat("black","c"),None,None,0)
for x in(-.75,.75):
    for z in(97.9,99.5,101.0): S.cyl("isle",Pt(FX+x,26.5,z),Pt(FX+x,27.5,z+.35),.34,"dark",10,.38,cap=0,lod=0); S.cyl("isle",Pt(FX+x,26.9,z+.14),Pt(FX+x,26.95,z+.16),.33,"black",10,cap=2)
S.cyl("isle",Pt(FX-1.75,19.4,104),Pt(FX-1.75,25.4,102.6),.16,"steel",8); S.cyl("isle",Pt(FX-1.3,19.4,104),Pt(FX-1.3,25.4,102.6),.11,"steel",8)

# ================================================================ inside: pictures
def inwall(w,h,sd,f=None,low=1.15,up=(214,216,210),lo=(104,124,120),step=2.): p=Pic(w,h,up,64,seed=sd); p.rect(0,h-low,w,low,lo); p.rect(0,h-low,w,.045,(52,58,60)); p.rect(0,h-.13,w,.13,(54,58,62)); [p.seamv(x,0,h-.13) for x in np.arange(step,w-.2,step)]; (f(p) if f else None); p.grime(int(w),a=.16); return p.img(.014,mottle=.02,top=.16,bottom=.12)
def lino(w,h,sd,c=(104,112,108)):
    p=Pic(w,h,c,seed=sd); [p.rect(x,0,.02,h,tint(c,.9)) for x in np.arange(0,w,.5)]; [p.rect(0,y,w,.02,tint(c,.9)) for y in np.arange(0,h,.5)]; return p.img(.03,mottle=.035)
S.tile("lino",lino(4,4,201)); S.tile("ceil",(lambda p:([p.seamv(x) for x in(0,2)],[p.seamh(y) for y in(0,2)],p.pipeh(0,4,.5,.06),p.cables(0,4,3.1,4),p.img(.015,mottle=.02))[-1])(Pic(4,4,(188,192,190),seed=202))); S.T["glow"]=np.tile(np.array((255,248,226),np.float32),(4,4,1))
def screen(n,f,w=.8,h=.5,bg=(10,22,26)): p=Pic(w,h,bg,64,seed=len(n)); f(p); S.tile("scr_"+n,p.img(0,mottle=0)); return "scr_"+n
def s_rad(p): c=(p.w/2,p.h/2); [p.d.ellipse((*p.X(c[0]-r,c[1]-r),*p.X(c[0]+r,c[1]+r)),outline=(30,150,96),width=4) for r in(.08,.15,.22)]; p.line(c[0]-.22,c[1],c[0]+.22,c[1],.008,(26,120,80)); p.line(c[0],c[1]-.22,c[0],c[1]+.22,.008,(26,120,80)); p.poly([c,(c[0]+.20,c[1]-.10),(c[0]+.14,c[1]-.17)],(40,170,104)); [p.disc(c[0]+x,c[1]+y,.014,(170,255,190)) for x,y in((.07,.05),(-.12,-.06),(-.03,.16),(.15,-.02))]; [p.rect(.03,.06+.05*i,.10+.03*(i%3),.016,(60,190,130)) for i in range(7)]
def s_map(p): p.rect(0,0,p.w,p.h,(16,44,70)); p.poly([(0,.08),(.2,.03),(.34,.16),(.26,.30),(.10,.34),(0,.28)],(70,92,62)); p.poly([(.55,.5),(.62,.33),(.8,.30),(.8,.5)],(70,92,62)); p.line(.3,.44,.62,.12,.008,(240,200,90)); [p.disc(x,y,.014,c) for x,y,c in((.3,.44,(90,220,255)),(.46,.28,(90,220,255)),(.62,.12,(255,90,70)))]; p.rect(.56,.03,.21,.10,(20,60,90)); p.rect(.58,.05,.12,.014,(150,210,240)); p.rect(.58,.08,.16,.014,(150,210,240))
def s_hor(p): p.rect(0,0,p.w,p.h/2,(60,120,190)); p.rect(0,p.h/2,p.w,p.h/2,(120,86,52)); p.rect(0,p.h/2-.005,p.w,.01,(240,240,240)); [p.rect(.4-.06,.25+.06*k,.12,.007,(240,240,240)) for k in(-3,-2,-1,1,2,3)]; p.rect(.03,.05,.09,.4,(20,24,28)); p.rect(.68,.05,.09,.4,(20,24,28)); [p.rect(.045,.08+.06*i,.05,.01,(150,255,170)) or p.rect(.70,.08+.06*i,.05,.01,(150,255,170)) for i in range(6)]
def s_txt(p): [p.rect(.04,.05+.042*i,.15+.5*((i*37)%11)/11,.016,(80,230,150) if i%4 else (255,200,90)) for i in range(10)]
def s_cam(p): p.rect(0,0,p.w,p.h*.45,(150,170,186)); p.rect(0,p.h*.45,p.w,p.h*.55,(70,74,80)); p.poly([(.36,.225),(.42,.225),(.62,.5),(.14,.5)],(84,88,94)); p.line(.39,.24,.38,.5,.01,(226,226,220)); p.rect(.03,.03,.03,.03,(230,50,40)); p.rect(.08,.035,.12,.018,(240,240,240))
def s_eng(p): [p.rect(.05+.1*i,.45-.06-.3*((i*29)%7)/7,.06,.06+.3*((i*29)%7)/7,((90,220,140),(240,200,80),(90,180,240))[i%3]) for i in range(7)]; p.rect(.04,.455,.72,.008,(160,200,200)); p.rect(.04,.04,.3,.02,(200,230,230))
SCR=[screen(n,f) for n,f in(("rad",s_rad),("map",s_map),("hor",s_hor),("txt",s_txt),("cam",s_cam),("eng",s_eng))]
def deskpic(sd):
    p=Pic(1.2,.6,(58,64,70),64,seed=sd); p.raised(.02,.02,1.16,.56,(66,73,80),.012,0); rs=p.rs
    for i in range(9):
        for j in range(3): c=((210,60,48),(70,190,110),(232,190,70),(190,196,200),(80,140,210),(120,128,134))[int(rs.integers(0,6))]; p.raised(.07+.07*i,.08+.075*j,.045,.045,c,.008,.008)
    p.sunk(.76,.07,.38,.20,(18,40,44),.01); [p.rect(.79,.10+.035*i,.1+.2*rs.random(),.012,(90,220,150)) for i in range(4)]; [p.disc(.10+.13*i,.44,.034,(30,33,36)) or p.disc(.10+.13*i,.44,.024,(150,156,160)) for i in range(4)]; p.rect(.64,.36,.5,.15,(36,40,44)); [p.rect(.66+.05*i,.375+.045*j,.036,.032,(186,190,192)) for i in range(9) for j in range(3)]; return p.img(.01,mottle=0)
for i in range(3): S.tile("desk%d"%i,deskpic(210+i))
fr=Pic(1.2,.8,(74,81,88),64,seed=214); fr.raised(.03,.03,1.14,.70,(78,86,93),.015,0); [fr.raised(.09+.36*i,.10,.30,.52,(84,92,99),.012,.01) or fr.louvre(.14+.36*i,.42,.2,.13) for i in range(3)]; S.tile("deskf",fr.img(.01,mottle=0))
def rotY(a): c,s_=math.cos(a),math.sin(a); return np.array(((c,0,s_),(0,1,0),(-s_,0,c)))
def console(g,o,a,w=1.2,scr=(0,),h=.92,k=0,gl="lit_rooms"):
    """A desk somebody stands at: o the middle of its foot, a: which way its back looks (0: to the bow)."""
    R=rotY(a); f=lambda x,y,z:o+R@V(x,y,z); t=S.mat("dark"); hw=w/2
    S.quad(g,f(-hw,h+.16,-.30),f(hw,h+.16,-.30),f(hw,h-.04,.30),f(-hw,h-.04,.30),"desk%d"%(k%3),None,None); S.quad(g,f(-hw,h-.04,.30),f(hw,h-.04,.30),f(hw,0,.22),f(-hw,0,.22),"deskf"); S.quad(g,f(hw,h+.16,-.30),f(-hw,h+.16,-.30),f(-hw,0,-.30),f(hw,0,-.30),"deskf"); S.quad(g,f(-hw,h+.16,-.30),f(-hw,h-.04,.30),f(-hw,0,.22),f(-hw,0,-.30),t); S.quad(g,f(hw,h-.04,.30),f(hw,h+.16,-.30),f(hw,0,-.30),f(hw,0,.22),t)
    n=len(scr)
    for i,q in enumerate(scr):
        x=(i-(n-1)/2)*(w/n); m=min(.84,w/n-.06)/2; y=h+.20; S.box(g,f(x,y+m*.62,-.24),(m+.025,m*.66,.03),"black",R); A=[f(x-m,y+m*1.25,-.205),f(x+m,y+m*1.25,-.205),f(x+m,y,-.205),f(x-m,y,-.205)]; S.quad(gl,*A,SCR[q%6],None,R@V(0,0,1))
def chair(g,o,a,c="navy"):
    R=rotY(a); f=lambda x,y,z:o+R@V(x,y,z); S.cyl(g,f(0,0,0),f(0,.42,0),.05,"steel",6); S.cyl(g,f(0,.0,0),f(0,.05,0),.26,"dark",8,.20); S.box(g,f(0,.47,0),(.25,.05,.25),c,R); S.box(g,f(0,.84,.24),(.24,.33,.04),c,R); [S.box(g,f(x,.66,.03),(.03,.025,.19),"dark",R) for x in(-.27,.27)]
def lamps(g,P,w=.6,d=.16):
    for q in P: S.box(g,q+V(0,.03,0),(w+.04,.03,d+.04),"grey"); S.quad("lit_rooms" if "rooms" in g else "lit_hangar",q+V(-w,-.005,d),q+V(w,-.005,d),q+V(w,-.005,-d),q+V(-w,-.005,-d),"glow",None,(0,-1,0))
def plane(g,x0,x1,s0,s1,y,t,holes=(),up=True,lod=1,cell=4.):
    """A floor or a ceiling of four metre squares with openings (x0,x1,s0,s1)."""
    X=sorted({x0,x1,*[q for q in np.arange(math.floor(x0/cell)*cell,x1,cell) if x0<q<x1],*[q for h in holes for q in h[:2] if x0<q<x1]}); Z=sorted({s0,s1,*[q for q in np.arange(math.floor(s0/cell)*cell,s1,cell) if s0<q<s1],*[q for h in holes for q in h[2:] if s0<q<s1]})
    for a,b in zip(X,X[1:]):
        for c,d in zip(Z,Z[1:]):
            m,n=(a+b)/2,(c+d)/2
            if any(h[0]<m<h[1] and h[2]<n<h[3] for h in holes): continue
            i,j=math.floor(m/cell),math.floor(n/cell); u=lambda x,s_:(x/cell-i,s_/cell-j); q=t(i,j) if callable(t) else t
            if up: S.quad(g,Pt(a,y,c),Pt(b,y,c),Pt(b,y,d),Pt(a,y,d),q,(u(a,c),u(b,c),u(b,d),u(a,d)),(0,1,0),lod)
            else: S.quad(g,Pt(a,y,d),Pt(b,y,d),Pt(b,y,c),Pt(a,y,c),q,(u(a,d),u(b,d),u(b,c),u(a,c)),(0,-1,0),lod)
def vwall(g,x0,s0,x1,s1,y0,y1,t,holes=(),lod=1,cols=1):
    """An upright wall seen from the side where x0,s0 is to the left. holes: metres along, and up from its foot."""
    L=math.hypot(x1-x0,s1-s0); H_=y1-y0; S.wall(g,Pt(x0,y1,s0),Pt(x1,y1,s1),Pt(x1,y0,s1),Pt(x0,y0,s0),t,[(a/L,b/L,1-d/H_,1-c/H_) for a,b,c,d in holes],lod,cols)
# ---------------------------------------------------------------- the lowest house inside: pilots, lobby with the stairs, sick bay
G="in_rooms"; a0,a1=11.72,16.88; y0,y1=DK+.02,16.0; s0,s1=73.3,103.9; PA,PB=80.5,95.5; H1=(11.65,13.05,87.6,91.5); H2=(15.35,16.75,83.0,90.0); DY=2.1
plane(G,a0,a1,s0,s1,y0,"lino",[H1]); plane(G,a0,a1,s0,s1,y1,"ceil",[H2],False)
def wl(p):                                                                    # the wall towards the deck, seen from inside: the bow to the right
    L=p.w; X=lambda s:L-(s-s0); p.cables(.2,L-.2,.22,4); p.pipeh(.2,L-.2,.12,.045); p.fire(X(96.3)-.5,1.3); p.sign(X(92.2)-1.6,.62,1.5,.32,"ВЫХОД НА ПАЛУБУ",(46,140,80)); p.sign(X(86)-1.0,.9,1.6,.5,"ВНИЗ · АНГАР",(40,60,104)); p.raised(X(79)-2.6,.7,2.4,1.25,(232,232,226),.03); [p.rect(X(79)-2.5+.38*i,.8+.28*j,.32,.22,c) for i,c in enumerate(((120,160,200),(190,180,140),(150,190,150),(210,170,150),(170,170,200),(200,200,160))) for j in range(4)]; p.box(X(84.2)-.6,1.1,.6,.8); p.text(X(100.2),.9,.3,"МЕДПУНКТ",(188,40,36))
    for s_ in(75,76.6,82,98,99.6,102): p.port(X(s_),1.0 if s_<99 or s_>101 else 1.5,.17)
S.tile("lw1",inwall(s1-s0,y1-y0,221,wl)); vwall(G,a0,s1,a0,s0,y0,y1,"lw1",[(s1-DOOR[1],s1-DOOR[0],0,DY)],cols=6)
def wr(p):
    p.cables(.2,p.w-.2,.22,4); [p.raised(.5+.62*i,.72,.58,1.9,(92,112,128),.02) or p.louvre(.66+.62*i,.95,.26,.22) or p.rect(.96+.62*i,1.7,.04,.14,(40,44,48)) for i in range(11)]; p.sign(10.9,.7,1.7,.45,"НАВЕРХ · МОСТИК",(40,60,104)); p.fire(13.2,1.3); p.raised(23.0,.7,.9,1.0,(238,238,234),.02); p.rect(23.35,.85,.2,.66,(200,40,36)); p.rect(23.12,1.08,.66,.2,(200,40,36)); p.box(25.0,.9,.7,.9,(226,228,226)); [p.port(x,1.0,.17) for x in(19.0,20.4,27.0,28.4)]
S.tile("lw2",inwall(s1-s0,y1-y0,222,wr)); vwall(G,a1,s0,a1,s1,y0,y1,"lw2",cols=6)
S.tile("lwf",inwall(a1-a0,y1-y0,223,lambda p:(p.raised(.7,.35,3.76,1.75,(24,27,30),.05),p.box(.12,1.2,.4,.6)))); vwall(G,a0,s0,a1,s0,y0,y1,"lwf") if 0 else S.wall(G,Pt(a0,y1,s0),Pt(a1,y1,s0),Pt(a1,y0,s0),Pt(a0,y0,s0),"lwf")
S.quad("lit_rooms",Pt(a0+.8,y1-.42,s0+.02),Pt(a1-.8,y1-.42,s0+.02),Pt(a1-.8,y1-2.02,s0+.02),Pt(a0+.8,y1-2.02,s0+.02),(lambda p:(s_map(p),S.tile("bigmap",p.img(0,mottle=0)))[-1])(Pic(.8,.5,(16,44,70),150)),None,(0,0,1))
S.tile("lwb",inwall(a1-a0,y1-y0,224,lambda p:(p.raised(.5,.7,2.0,1.1,(236,236,230),.03),[p.rect(.6,.82+.13*i,1.1+.5*(i%3)/2,.05,(120,140,160)) for i in range(7)],p.fire(3.4,1.3)))); S.wall(G,Pt(a1,y1,s1),Pt(a0,y1,s1),Pt(a0,y0,s1),Pt(a1,y0,s1),"lwb")
S.tile("part1",inwall(a1-a0,y1-y0,225,lambda p:(p.sign(.35,.45,1.35,.4,"ЛЁТЧИКИ",(40,60,104)),p.box(3.9,1.2,.5,.7)))); S.tile("part2",inwall(a1-a0,y1-y0,226,lambda p:(p.sign(3.4,.45,1.4,.4,"МЕДПУНКТ",(200,44,38)),p.box(.5,1.2,.5,.7))))
for s_,t in((PA,"part1"),(PB,"part2")):
    w=a1-a0; h_=[(2.0,3.1,0,DY)]; S.wall(G,Pt(a0,y1,s_+.05),Pt(a1,y1,s_+.05),Pt(a1,y0,s_+.05),Pt(a0,y0,s_+.05),t,[(2.0/w,3.1/w,1-DY/(y1-y0),1)]); S.wall(G,Pt(a1,y1,s_-.05),Pt(a0,y1,s_-.05),Pt(a0,y0,s_-.05),Pt(a1,y0,s_-.05),t,[(1-3.1/w,1-2.0/w,1-DY/(y1-y0),1)]); [S.box(G,Pt(x,y0+DY/2,s_),(.035,DY/2,.09),"steel") for x in(a0+2.0,a0+3.1)]; S.box(G,Pt(a0+2.55,y0+DY+.03,s_),(.6,.035,.09),"steel")
# the way out to the deck: through the whole thickness of the wall
xo=lambda y:11.4+(y-DK)*.048; m=S.mat("steel")
for s_,d in((DOOR[0],1),(DOOR[1],-1)): q=[Pt(xo(y0+DY),y0+DY,s_),Pt(a0,y0+DY,s_),Pt(a0,y0,s_),Pt(xo(y0),y0,s_)]; S.quad(G,*(q if d>0 else [q[1],q[0],q[3],q[2]]),m,None,(0,0,d)); S.box("isle",Pt(xo(y0+1)-.03,y0+DY/2,s_-d*.06),(.07,DY/2+.06,.06),"yellow")
S.quad(G,Pt(xo(y0+DY),y0+DY,DOOR[1]),Pt(a0,y0+DY,DOOR[1]),Pt(a0,y0+DY,DOOR[0]),Pt(xo(y0+DY),y0+DY,DOOR[0]),m,None,(0,-1,0)); S.quad(G,Pt(11.3,y0,DOOR[0]),Pt(a0,y0,DOOR[0]),Pt(a0,y0,DOOR[1]),Pt(11.3,y0,DOOR[1]),"grate",None,(0,1,0)); S.box("isle",Pt(xo(y0+DY)-.03,y0+DY+.06,sum(DOOR)/2),(.07,.06,(DOOR[1]-DOOR[0])/2+.12),"yellow"); S.box("isle",Pt(11.15,y0+DY+.34,sum(DOOR)/2),(.10,.07,.35),"lampg")
lamps(G,[Pt(14.3,y1,s_) for s_ in(75,78.4,82.3,92.4,97.5,101.5)]); lamps(G,[Pt(13.9,y1,86)])
# the pilots: two rows of chairs, a desk for the briefing, helmets on hooks
for i,s_ in enumerate((76.4,77.9,79.3)):
    for x in(12.5,13.5,15.1,16.1): chair(G,Pt(x,y0,s_),0,"olive" if i%2 else "navy")
console(G,Pt(14.3,y0,74.6),math.pi,1.4,(3,4),.9,1); [S.turn(G,Pt(16.7,y0+1.75,74.2+.5*i),[(-.14,.10),(-.05,.15),(.06,.14),(.13,.07),(.15,.01)],("white","olive","grey")[i%3],8) for i in range(4)]
# the sick bay: two beds, a table with a lamp, a cabinet
for s_ in(97.2,100.4): S.box(G,Pt(12.45,y0+.32,s_+.9),(.48,.08,1.0),"steel"); S.box(G,Pt(12.45,y0+.47,s_+.9),(.46,.08,.98),"white"); S.box(G,Pt(12.45,y0+.58,s_+.1),(.36,.06,.2),"cream"); S.box(G,Pt(12.45,y0+.56,s_+1.2),(.47,.02,.6),"red"); [S.box(G,Pt(12.45+a,y0+.13,s_+.9+b),(.03,.13,.03),"steel") for a in(-.4,.4) for b in(-.9,.9)]
S.box(G,Pt(16.4,y0+.45,99.4),(.42,.45,.9),"white"); S.box(G,Pt(16.55,y0+1.4,101.6),(.28,.95,.5),"white",tex=dict(l=S.tile("medc",(lambda p:(p.raised(0,0,1,1.9,(236,238,236),.03,0),p.rect(.42,.35,.16,.5,(200,40,36)),p.rect(.25,.52,.5,.16,(200,40,36)),p.rect(.48,0,.03,1.9,(150,154,156)),p.img(.01))[-1])(Pic(1,1.9,(236,238,236),64)))))
S.cyl(G,Pt(14.9,y1,99.4),Pt(14.9,y1-.5,99.4),.03,"steel",5); S.cyl(G,Pt(14.9,y1-.5,99.4),Pt(14.9,y1-.62,99.4),.30,"white",10); chair(G,Pt(15.6,y0,99.0),-math.pi/2,"white")
# the stairs: down to the hangar, up to the bridge
x1=12.35; S.steps(G,Pt(x1,HF,82),Pt(x1,DK+.02,91.5),(1,0,0),1.3,33,"grey",rails=True); S.rail(G,[Pt(13.05,y0,91.5),Pt(13.05,y0,87.6),Pt(11.72,y0,87.6)],1.0)
x2=16.05; S.steps(G,Pt(x2,y0,83.6),Pt(x2,19.45,90.),(1,0,0),1.3,25,"grey",rails=True)
S.tile("shaft",inwall(6.4,3.5,227,lambda p:(p.cables(0,6.4,.5),p.sign(2.4,1.2,1.6,.4,"МОСТИК",(40,60,104))),0)); vwall(G,H2[0],90.,H2[0],84.,16.0,19.42,"shaft") if 0 else S.wall(G,Pt(H2[0],19.42,90),Pt(H2[0],19.42,83),Pt(H2[0],16,83),Pt(H2[0],16,90),"shaft"); S.wall(G,Pt(H2[1],19.42,83),Pt(H2[1],19.42,90),Pt(H2[1],16,90),Pt(H2[1],16,83),"shaft"); S.wall(G,Pt(H2[0],19.42,83),Pt(H2[1],19.42,83),Pt(H2[1],16,83),Pt(H2[0],16,83),"shaft",(),1,1,1,(0,0,.22,1)); S.wall(G,Pt(H2[1],19.42,90),Pt(H2[0],19.42,90),Pt(H2[0],16,90),Pt(H2[1],16,90),"shaft",(),1,1,1,(0,0,.22,1))
for s_ in(88.3,89.5): S.box(G,Pt(16.2,y0+.3,s_),(.5,.3,.5),"olive")
# ---------------------------------------------------------------- the bridge of the flag: consoles, the table with the sea on it, the stairs from below and on
yA=19.45; yB=22.6; KA=(15.35,16.75,86.4,90.0); KB=(15.15,16.35,81.9,85.65)
plane(G,11.66,16.94,74.75,91.35,yA,"lino",[KA]); plane(G,11.2,17.35,73.75,91.3,22.44,"ceil",[KB],False)
S.rail(G,[Pt(15.35,yA,90.0),Pt(15.35,yA,86.4),Pt(16.75,yA,86.4)],1.0)
x3=15.75; S.steps(G,Pt(x3,yA,85.2),Pt(x3,yB,81.9),(1,0,0),1.1,13,"grey",rails=True)
for i,x in enumerate((12.5,13.75,15.0,16.2)): console(G,Pt(x,yA,75.25),0,1.2,((0,),(1,),(4,),(3,))[i],.9,i)
for i,s_ in enumerate((78.6,80.2,81.8)): console(G,Pt(12.0,yA,s_),math.pi/2,1.45,((3,5),(0,1),(2,3))[i],.9,i); chair(G,Pt(13.0,yA,s_),math.pi/2+math.pi*0,"navy") if 0 else chair(G,Pt(13.0,yA,s_),math.pi/2,"navy")
T=Pt(14.7,yA,80.2); S.box(G,T+V(0,.42,0),(.75,.42,1.1),"dark"); S.box(G,T+V(0,.88,0),(.85,.05,1.2),"steel"); S.quad("lit_rooms",T+V(-.75,.935,-1.1),T+V(.75,.935,-1.1),T+V(.75,.935,1.1),T+V(-.75,.935,1.1),"bigmap",((0,1),(0,0),(1,0),(1,1)),(0,1,0))
for x,s_ in((16.3,77.6),(12.3,77.2)): chair(G,Pt(x,yA,s_),0,"red" if x>14 else "navy")
console(G,Pt(13.2,yA,88.9),math.pi/2+0,1.4,(5,3),.9,2) if 0 else None; S.box(G,Pt(12.15,yA+.95,88.2),(.35,.95,.9),"grey",tex=dict(r=S.tile("rack",(lambda p:(p.raised(0,0,1.8,1.9,(70,78,86),.03,0),[p.sunk(.1+.56*i,.12+.43*j,.48,.36,(40,46,52),.02) or [p.disc(.18+.56*i+.07*k,.24+.43*j,.015,((90,230,130),(255,190,80),(255,80,60))[(i+j+k)%3]) for k in range(4)] or p.rect(.16+.56*i,.33+.43*j,.3,.03,(130,140,148)) for i in range(3) for j in range(4)],p.img(.01,mottle=0))[-1])(Pic(1.8,1.9,(70,78,86),48)))))
lamps(G,[Pt(14.3,22.44,s_) for s_ in(76.5,80.2,88.5)],.5); lamps(G,[Pt(13.2,22.44,84.5)],.4)
# ---------------------------------------------------------------- the bridge of the captain: wheel, levers, radar, charts
plane(G,12.32,16.28,76.1,88.35,yB+.02,"lino",[KB]); plane(G,12.05,16.55,75.5,87.95,25.04,"ceil",(),False); S.rail(G,[Pt(15.15,yB,81.9),Pt(15.15,yB,85.65),Pt(16.3,yB,85.65)],1.0)
for i,x in enumerate((12.98,14.3,15.62)): console(G,Pt(x,yB,76.55),0,1.28,((0,),(2,),(1,))[i],.88,i)
w0=Pt(14.3,yB+1.02,77.02); S.cyl(G,w0+V(0,-.10,-.24),w0,.03,"dark",6); W=[(math.cos(a)*.19,math.sin(a)*.19) for a in np.linspace(0,2*math.pi,13)]; [S.cyl(G,w0+V(a,b,0),w0+V(c,d,0),.02,"black",5,cap=0) for (a,b),(c,d) in zip(W,W[1:])]; [S.cyl(G,w0,w0+V(*W[k],0),.012,"steel",4,cap=0) for k in(0,4,8)]
for sg in(-1,1): S.box(G,Pt(14.3+sg*.45,yB+.98,76.72),(.07,.03,.10),"dark"); [S.cyl(G,Pt(14.3+sg*.45+o,yB+.98,76.74),Pt(14.3+sg*.45+o,yB+1.18,76.70),.014,"steel",4) or S.box(G,Pt(14.3+sg*.45+o,yB+1.20,76.70),(.022,.026,.022),"red" if o<0 else "green") for o in(-.035,.035)]
chair(G,Pt(12.9,yB+.02,79.2),0,"red"); S.cyl(G,Pt(15.7,yB,79.3),Pt(15.7,yB+.9,79.3),.15,"grey",8); S.cyl(G,Pt(15.7,yB+.9,79.3),Pt(15.7,yB+1.0,79.3),.27,"dark",12); S.quad("lit_rooms",*[Pt(15.7+a*.2,yB+1.005,79.3+b*.2) for a,b in((-1,-1),(1,-1),(1,1),(-1,1))],"scr_rad",((.2,0),(.8,0),(.8,1),(.2,1)),(0,1,0))
S.box(G,Pt(13.1,yB+.45,86.9),(.7,.45,.5),"grey"); S.box(G,Pt(13.1,yB+.92,86.9),(.78,.03,.56),"wood"); S.quad(G,Pt(12.45,yB+.955,86.45),Pt(13.75,yB+.955,86.45),Pt(13.75,yB+.955,87.35),Pt(12.45,yB+.955,87.35),S.tile("chart",(lambda p:(p.rect(0,0,1.3,.9,(150,190,206)),p.poly([(0,0),(.5,0),(.4,.3),(.1,.5),(0,.4)],(222,206,160)),p.poly([(.8,.9),(.95,.55),(1.3,.5),(1.3,.9)],(222,206,160)),[p.rect(x,0,.008,.9,(110,150,170)) for x in np.arange(.1,1.3,.2)],[p.rect(0,y,1.3,.008,(110,150,170)) for y in np.arange(.1,.9,.2)],p.line(.3,.7,1.0,.2,.012,(200,50,40)),p.img(.01,mottle=0))[-1])(Pic(1.3,.9,(150,190,206),64))),None,(0,1,0))
lamps(G,[Pt(14.3,25.04,s_) for s_ in(77.6,81,86)],.45); [S.box(G,Pt(x,24.85,76.1),(.16,.12,.05),"black") or S.quad("lit_rooms",*[Pt(x+a*.14,24.85+b*.10,76.155) for a,b in((-1,1),(1,1),(1,-1),(-1,-1))],"scr_txt",None,(0,0,1)) for x in(13.3,14.3,15.3)]

# ================================================================ the hangar
G="in_hangar"; GR=(150,160,158); DS=(80.,81.4); DT=2.25                       # the door to the stairs
def hfloor(k):
    p=Pic(4,4,(118,128,126) if k<4 else (96,104,104),seed=400+k); p.seamh(0); p.seamv(0)
    for a in(1,3):
        for b in(1,3): p.disc(a,b,.13,(66,72,74)); p.disc(a,b,.09,(150,156,158)); p.rect(a-.09,b-.015,.18,.03,(66,72,74)); p.rect(a-.015,b-.09,.03,.18,(66,72,74))
    if k in(1,2): [p.disc(p.rs.random()*3.4+.3,p.rs.random()*3.4+.3,.10+.2*p.rs.random(),(92,98,98)) for _ in range(3)]
    if k==3: p.line(0,2,4,2,.14,(222,178,42))
    if k==4: p.rect(3.84,0,.16,4,(222,178,42)); [p.poly([(1.6,y+.5),(2.0,y),(2.4,y+.5),(2.4,y+.8),(2.0,y+.3),(1.6,y+.8)],(214,216,212)) for y in(.6,2.6)]
    if k==5: p.rect(0,0,.16,4,(222,178,42)); [p.poly([(1.6,y+.5),(2.0,y),(2.4,y+.5),(2.4,y+.8),(2.0,y+.3),(1.6,y+.8)],(214,216,212)) for y in(.6,2.6)]
    return p.img(.03,mottle=.0)
for k in range(6): S.tile("hf%d"%k,hfloor(k))
S.tile("hfL",(lambda p:(p.rect(0,0,.16,4,(222,178,42)),p.img(.03,mottle=0))[-1])(Pic(4,4,(118,128,126),seed=409)))
pits=[(l[0],HX,l[2],l[3]) for l in LIFTS]; ft=lambda i,j:"hf4" if i<-2 or i==-3 else "hf5" if i>=2 else "hf3" if i in(-1,0) and False else "hf%d"%((i*3+j*5)%7%3 if (i*3+j*5)%7<3 else 0)
plane(G,-HX,HX,HS[0],HS[1],HF,ft,pits,lod=0)
def hwall(k):
    p=Pic(4,HC-HF,GR,seed=420+k); h=p.h; p.rect(0,h-1.6,4,1.6,(92,112,110)); p.rect(0,h-1.6,4,.06,(226,228,222)); p.seamh(1.9); p.seamh(3.8); p.seamv(2,0,h-1.6); p.raised(-.02,0,.30,h,(128,138,138),.04,.0); p.raised(3.72,0,.30,h,(128,138,138),.04,0); p.cables(0,4,.75,5); p.pipeh(0,4,1.35,.09,(170,60,50)); p.pipeh(0,4,1.65,.06)
    if k==1: p.door(2.0,h-.05,1.0,2.0,None,"07"); p.sign(1.35,h-2.75,1.3,.35,"НАСОСНАЯ",(40,60,104)); p.box(3.0,h-1.5,.5,.7)
    if k==2: p.raised(.55,h-2.7,2.9,2.3,(70,84,92),.03); [p.rect(.65+.28*i,h-2.6+.5*j,.18,.36,c) for i in range(10) for j,c in enumerate(((168,172,174),(200,70,50),(150,154,156),(220,180,60))) if (i*7+j*3)%4]; p.text(2,h-2.95,.2,"ИНСТРУМЕНТ",(40,46,50))
    if k==3: p.fire(.6,h-1.9); p.fire(1.2,h-1.9); p.sign(2.0,h-2.3,1.5,.7,"НЕ КУРИТЬ|КЕРОСИН",(222,178,42),(30,30,32)); p.raised(2.1,h-1.4,1.1,1.0,(188,40,36)); p.text(2.65,h-.9,.24,"ПЕНА",(240,240,236))
    if k==4: p.louvre(.7,2.3,1.1,1.0); p.louvre(2.2,2.3,1.1,1.0); p.box(1.0,h-2.6,.9,1.3); p.box(2.1,h-2.5,.7,1.0,None,(222,178,42)); p.pipev(1.4,1.8,h-2.6,.05); p.pipev(2.5,1.8,h-2.5,.05)
    if k==5: p.raised(.6,h-3.3,2.8,1.9,(236,238,232),.03); p.rect(.7,h-3.2,2.6,.36,(40,60,104)); p.text(2,h-3.02,.2,"СХЕМА АНГАРА",(240,240,236)); p.rect(.9,h-2.6,2.2,.8,(200,210,206)); p.poly([(.9,h-2.2),(1.3,h-2.55),(3.0,h-2.55),(3.1,h-2.2),(3.0,h-1.85),(1.3,h-1.85)],(120,150,170)); p.rect(1.7,h-2.35,.3,.3,(222,178,42)); p.rect(2.4,h-2.35,.3,.3,(222,178,42))
    if k==6: p.text(2,h-3.2,1.5,"1",(226,228,222)); 
    if k==7: p.text(2,h-3.2,1.5,"2",(226,228,222))
    p.grime(7,a=.22); return p.img(.016,mottle=0,top=.18,bottom=.10)
for k in range(8): S.tile("hw%d"%k,hwall(k))
def sidewall(x,sg,sa,sb,kinds,holes=()):
    """Port or starboard wall of the hangar between two stations, in pictures of four metres."""
    i=int(sa//4)
    while i*4<sb-1e-6:
        a,b=max(sa,i*4.),min(sb,i*4.+4); t="hw%d"%kinds[i%len(kinds)]; u=lambda s:(s/4-i); h=[q for q in holes if q[0]<b and q[1]>a]
        if sg<0: f=[((q[1]*0+max(q[0],a)-a)/(b-a),(min(q[1],b)-a)/(b-a),1-q[2]/(HC-HF),1) for q in h]; S.wall(G,Pt(x,HC,b),Pt(x,HC,a),Pt(x,HF,a),Pt(x,HF,b),t,[(1-f1,1-f0,c,d) for f0,f1,c,d in f],0,1,1,(1-u(b),0,1-u(a),1))
        else: f=[((max(q[0],a)-a)/(b-a),(min(q[1],b)-a)/(b-a),1-q[2]/(HC-HF),1) for q in h]; S.wall(G,Pt(x,HC,a),Pt(x,HC,b),Pt(x,HF,b),Pt(x,HF,a),t,f,0,1,1,(u(a),0,u(b),1))
        i+=1
sidewall(-HX,-1,47.,136.,(0,2,0,3,1,0,4,0,2,5,0,3,0,1,0,4,2,0,3,0)); sidewall(HX,1,47.,48.,(0,)); sidewall(HX,1,68.,108.,(6,3,0,1,0,5,0,2,4,0),[(DS[0],DS[1],DT)]); sidewall(HX,1,128.,136.,(0,3,7))
p=Pic(2*HX,HC-HF,GR,seed=440); h=p.h; p.rect(0,h-1.6,p.w,1.6,(92,112,110)); p.rect(0,h-1.6,p.w,.06,(226,228,222)); p.plates(1.9,2.6); c=p.w/2; p.disc(c,2.9,2.35,(126,136,136)); [p.poly([(c+r*math.sin(i*math.pi/3),2.9-r*math.cos(i*math.pi/3)) for i in range(6)],q) for r,q in((2.15,(188,40,36)),(1.82,GR))]; p.text(c,2.9,1.8,"М",(188,40,36)); p.text(c,h-.95,.62,"АДМИРАЛ МОНОЛИТ",(226,228,222)); [p.door(x,h-.05,1.0,2.0) for x in(2.2,p.w-2.2)]; [p.louvre(x,1.2,2.2,1.4) for x in(1.2,p.w-3.4)]; p.cables(0,p.w,.5,5); p.grime(14); S.tile("hend1",p.img(.016,top=.15)); S.wall(G,Pt(-HX,HC,HS[0]),Pt(HX,HC,HS[0]),Pt(HX,HF,HS[0]),Pt(-HX,HF,HS[0]),"hend1",(),0,4)
p=Pic(2*HX,HC-HF,GR,seed=441); p.rect(0,h-1.6,p.w,1.6,(92,112,110)); p.rect(0,h-1.6,p.w,.06,(226,228,222)); p.plates(1.9,2.6); p.sunk(3.2,1.5,6.2,1.7,(34,44,52),.05); [p.rect(3.2+1.24*i,1.5,.06,1.7,(128,138,138)) for i in range(6)]; [p.rect(3.3+1.24*i,1.62,1.06,.5,(70,92,108)) for i in range(5)]; p.sign(4.3,.75,4.0,.55,"ДИСПЕТЧЕР АНГАРА",(40,60,104)); p.raised(11.2,h-3.9,5.4,3.85,(222,178,42),.06); [p.rect(11.3,h-3.8+.3*i,5.2,.2,(206,164,38)) for i in range(12)]; p.hazard(11.2,h-.55,5.4,.5); p.text(13.9,h-4.35,.5,"МАСТЕРСКАЯ",(40,46,50)); p.door(2.0,h-.05,1.0,2.0); p.door(18.6,h-.05,1.0,2.0,None,"АРСЕНАЛ"); p.cables(0,p.w,.4,5); p.fire(9.8,h-1.9); p.fire(10.4,h-1.9); p.grime(14); S.tile("hend2",p.img(.016,top=.15)); S.wall(G,Pt(HX,HC,HS[1]),Pt(-HX,HC,HS[1]),Pt(-HX,HF,HS[1]),Pt(HX,HF,HS[1]),"hend2",(),0,4)
def hceil(k):
    p=Pic(4,4,(126,136,138),seed=450+k); p.seamh(0); p.seamv(0); p.seamh(2)
    if k==1: p.pipeh(0,4,1.0,.12,(150,158,160)); p.pipeh(0,4,1.4,.07,(170,60,50))
    if k==2: p.raised(.6,1.0,2.8,1.1,(146,154,156),.05); p.louvre(1.2,1.3,1.6,.5); p.cables(0,4,3.0,5)
    return p.img(.02,mottle=0)
for k in range(3): S.tile("hc%d"%k,hceil(k))
plane(G,-HX,HX,HS[0],HS[1],HC,lambda i,j:"hc%d"%(1 if i==-2 else 2 if i==1 and j%2 else 0),[(l[0],HX,l[2],l[3]) for l in LIFTS],False,0)
for s_ in np.arange(50,136,4.):                                               # beams
    x1=HX if not any(l[2]-.3<s_<l[3]+.3 for l in LIFTS) else 6.0; S.box(G,Pt((x1-HX)/2,HC-.26,s_),((x1+HX)/2,.26,.14),"grey",lod=0,skip="tlr"); S.box(G,Pt((x1-HX)/2,HC-.55,s_),((x1+HX)/2,.035,.30),"grey",lod=0,skip="lr")
for x in(-3.6,3.6): S.box(G,Pt(x,HC-.72,(HS[0]+HS[1])/2),(.12,.12,(HS[1]-HS[0])/2),"yellow",skip="tfk")   # rails of the crane that runs under the ceiling
S.box(G,Pt(0,HC-1.0,98),(3.9,.16,.35),"yellow"); S.box(G,Pt(1.2,HC-1.32,98),(.5,.22,.45),"yellow"); S.cyl(G,Pt(1.2,HC-1.5,98),Pt(1.2,HC-3.0,98),.03,"cable",4,cap=0); S.box(G,Pt(1.2,HC-3.15,98),(.14,.16,.08),"red")
for s_ in np.arange(52,134,8.): [lamps(G,[Pt(x,HC-.60,s_)],.9,.22) for x in(-7.2,0,7.2) if not(x>0 and any(l[2]-1<s_<l[3]+1 for l in LIFTS))]
# the fire doors half way: they stand open
for sg in(-1,1):
    for n,sz in((1,98.),):
        x=sg*8.9; t=S.tile("fdoor%d"%(sg>0),(lambda p:(p.raised(0,0,3,7,(168,60,48),.06,0),[p.raised(.15,.2+1.34*i,2.7,1.2,(180,66,54),.04,.03) for i in range(5)],p.text(1.5,2.2,1.2,"ОГОНЬ" if 0 else ("II" if sg>0 else "I"),(232,230,222)),p.hazard(2.62 if sg<0 else 0,0,.38,7,.4),p.img(.02))[-1])(Pic(3,7,(168,60,48),seed=460+sg))); S.box(G,Pt(x,(HF+HC)/2,sz),(1.5,(HC-HF)/2,.22),"red",skip="tb",tex=dict(f=t,k=t),lod=0)
S.box(G,Pt(0,HF+.02,98),(7.4,.012,.10),"steel",skip="blrfk")
# ---------------------------------------------------------------- the lifts: pits, the openings in the side, the platforms
S.tile("pitf",(lambda p:(p.plates(2,2),p.louvre(1.2,1.5,1.6,1.0),p.grime(8),p.img(.04))[-1])(Pic(4,4,(70,78,80),seed=470))); S.tile("pits",(lambda p:(p.hazard(0,0,4,.30,.4),p.pipeh(0,4,.55,.05),p.img(.02))[-1])(Pic(4,HF-PIT,(96,104,106),seed=471)))
jam=lambda w,h,sd:(lambda p:(p.plates(2.,2.),p.pipev(.5,0,h,.09),p.pipev(.8,0,h,.05),p.cables(0,w,h*.45,4),p.hazard(0,0,.28,h,.5),p.grime(10),p.img(.02,top=.1))[-1])(Pic(w,h,(128,138,142),seed=sd)); S.tile("jam",jam(6,8.3,472))
for n,(xa,xb,sa,sb) in enumerate(LIFTS):
    R_=lambda s:max(Rd(s),hx(s,B1)+.3)
    plane(G,xa,hx(sa,PIT)-.02,sa,sb,PIT,"pitf",lod=0)
    for i in range(5): c,d=sb-4*i,sb-4*i-4; S.quad(G,Pt(xa,HF,c),Pt(xa,HF,d),Pt(xa,PIT,d),Pt(xa,PIT,c),"pits",None,(1,0,0),0)
    for s_,d in((sa,1),(sb,-1)):
        A,B,C,D=Pt(xa,HF,s_),Pt(hx(s_,HF),HF,s_),Pt(hx(s_,PIT),PIT,s_),Pt(xa,PIT,s_); q=(A,B,C,D) if d>0 else (B,A,D,C); S.quad(G,*q,"pits",None,(0,0,d),0)
        e=R_(s_); y_=DK-TH; P=[(HX,y_),(e,y_),(hx(s_,B1),B1),(hx(s_,PIT),HF),(HX,HF)]; f=lambda x,y:((x-HX)/8.,(y_-y)/(y_-HF)) if d>0 else (1-(x-HX)/8.,(y_-y)/(y_-HF))
        for q in((P[0],P[1],P[2],(HX,B1)),((HX,B1),P[2],P[3],P[4])): q=q if d>0 else (q[1],q[0],q[3],q[2]); S.quad("body" if s_<107 and s_>47 else "aft",*[Pt(x,y,s_) for x,y in q],"jam",[f(*v) for v in q],(0,0,d),0)
    # the inner edge of the deck round the hole, and the side of the hole between ceiling and deck
    for i in range(5): c,d=sb-4*i,sb-4*i-4; S.quad(G,Pt(xa,DK,c),Pt(xa,DK,d),Pt(xa,HC,d),Pt(xa,HC,c),"edge",None,(1,0,0),0)
    for s_,d in((sa,1),(sb,-1)): x1=min(Rd(s_),xb); q=(Pt(xa,DK,s_),Pt(x1,DK,s_),Pt(x1,HC,s_),Pt(xa,HC,s_)); S.quad(G,*(q if d>0 else (q[1],q[0],q[3],q[2])),"edge",((0,0),(1,0),(1,1),(0,1)),(0,0,d),0)
    # guides, ropes, the drum of the shutter
    for s_ in(sa+.35,sb-.35): S.box("aft" if n else "body",Pt(HX+.25,(PIT+DK-TH)/2,s_),(.14,(DK-TH-PIT)/2,.20),"yellow",lod=0); S.box("aft" if n else "body",Pt(HX+.62,(PIT+DK-TH)/2,s_),(.10,(DK-TH-PIT)/2,.10),"steel"); [S.cyl("aft" if n else "body",Pt(HX+.95+.16*q,PIT,s_),Pt(HX+.95+.16*q,DK-TH,s_),.025,"cable",4,cap=0) for q in range(3)]
    S.cyl("aft" if n else "body",Pt(HX+.1,HC-.45,sa+.6),Pt(HX+.1,HC-.45,sb-.6),.42,"grey",10); S.box("aft" if n else "body",Pt(HX+.1,HC-.05,(sa+sb)/2),(.5,.06,(sb-sa)/2-.4),"steel")
    for s_ in(sa+1.2,sb-1.2): S.cyl("aft" if n else "body",Pt(HX-.05,HC-1.2,s_),Pt(HX-.35,HC-1.2,s_),.14,"amber",8)
    g=S.part("lift%d"%n); pl=dict(Y=lambda s:DK)
    for i in range(5): a=sa+4*i; decks(g,a,a+4,(lambda s:xa),(lambda s:xb),lambda s:DK)
    b=DK-.85; t="liftside"
    if t not in S.T: S.tile(t,(lambda p:(p.hazard(0,0,4,.34,.4),p.raised(.1,.42,3.8,.38,(100,108,112),.03,0),p.bolts(.2,.5,3.6,.22,.4),p.img(.02))[-1])(Pic(4,.85,(88,96,100),seed=480)))
    for i in range(5): c,d=sa+4*i,sa+4*i+4; S.quad(g,Pt(xb,DK,d),Pt(xb,DK,c),Pt(xb,b,c),Pt(xb,b,d),t,None,(1,0,0),0); S.quad(g,Pt(xa,DK,c),Pt(xa,DK,d),Pt(xa,b,d),Pt(xa,b,c),t,None,(-1,0,0),0); [S.quad(g,Pt(x0_,b,d),Pt(x1_,b,d),Pt(x1_,b,c),Pt(x0_,b,c),"over%d"%((i+j)%3),None,(0,-1,0),0) for j,(x0_,x1_) in enumerate(((xa,(xa+xb)/2),((xa+xb)/2,xb)))]
    for i in range(3): c,d=xa+(xb-xa)*i/3,xa+(xb-xa)*(i+1)/3; S.quad(g,Pt(d,DK,sa),Pt(c,DK,sa),Pt(c,b,sa),Pt(d,b,sa),t,None,(0,0,-1),0); S.quad(g,Pt(c,DK,sb),Pt(d,DK,sb),Pt(d,b,sb),Pt(c,b,sb),t,None,(0,0,1),0)
    S.box(g,Pt(xb-.10,DK+.09,(sa+sb)/2),(.10,.09,(sb-sa)/2),"yellow",lod=0); [S.box(g,Pt(x_,b-.16,(sa+sb)/2),(.12,.16,(sb-sa)/2-.3),"grey") for x_ in(xa+2,xb-2)]
# a fence that comes up round the hole
for n,(xa,xb,sa,sb) in enumerate(LIFTS):
    g=S.part("fence%d"%n); x=xa-.45; e=min(Rd(sa),xb)-.3; e2=min(Rd(sb),xb)-.3; S.rail(g,[Pt(e,DK,sa-.45),Pt(x,DK,sa-.45),Pt(x,DK,sb+.45),Pt(e2,DK,sb+.45)],1.05); [S.cyl(g,Pt(a,DK,b),Pt(a,DK+1.1,b),.045,"yellow",5) for a,b in((e,sa-.45),(x,sa-.45),(x,(sa+sb)/2),(x,sb+.45),(e2,sb+.45))]
# ---- the posts one works the lifts from: below, on the deck, and on the platform itself
S.tile("postf",(lambda p:(p.raised(.02,.02,.56,.86,(222,178,42),.02,0),p.disc(.18,.25,.085,(40,42,44)),p.disc(.18,.25,.065,(60,200,100)),p.disc(.42,.25,.085,(40,42,44)),p.disc(.42,.25,.065,(220,50,42)),p.text(.30,.46,.07,"ПОДЪЁМНИК",(30,30,32)),p.poly([(.18,.56),(.10,.68),(.26,.68)],(30,30,32)),p.poly([(.42,.68),(.34,.56),(.50,.56)],(30,30,32)),p.img(.01,mottle=0))[-1])(Pic(.6,.9,(222,178,42),64,seed=481)))
POSTS=[]
def post(g,x,y,s_,a,n,w): R=rotY(a); o=Pt(x,y,s_); S.cyl(g,o,o+V(0,.8,0),.07,"steel",6); S.box(g,o+V(0,1.15,0),(.30,.45,.11),"yellow",R,tex=dict(k="postf")); S.box(g,o+V(0,1.68,0),(.06,.07,.06),"lampr",R); POSTS.append((n,w,round(float(o[0]),2),round(float(o[1]+1.1),2),round(float(o[2]),2)))
post(G,9.7,HF,69.0,math.pi/2*0+math.pi/2*3,0,"low"); post(G,9.7,HF,107.0,math.pi/2*3,1,"low"); post("body",10.7,DK,70.3,-math.pi/2,0,"top"); post("body",10.7,DK,106.3,-math.pi/2,1,"top")
# ---------------------------------------------------------------- the trunk of the stairs: a box that leans out of the side under the island
S.tile("tr",inwall(4,4,490,lambda p:p.cables(0,4,.9),0.)); tx0,tx1=11.65,13.05; yc=lambda s:min(DK-.02,HF+3.05+max(0,s-82.)*(DROP/9.5))
for sa,sb in((79.8,82.),(82.,84.),(84.,86.),(86.,87.6),(87.6,89.6),(89.6,91.5)):
    f=lambda s:(s/4%1,); y_=lambda s:HF+max(0,s-82.)*(DROP/9.5)-.05; a,b=yc(sa) if sa<87.6 else DK,yc(sb) if sb<=87.6 else DK
    if sa>=79.8 and not(sa<82): S.quad(G,Pt(tx0,b,sb),Pt(tx0,a,sa),Pt(tx0,y_(sa),sa),Pt(tx0,y_(sb),sb),"tr",None,(1,0,0))
    S.quad(G,Pt(tx1,a,sa),Pt(tx1,b,sb),Pt(tx1,y_(sb),sb),Pt(tx1,y_(sa),sa),"tr",None,(-1,0,0))
    if sa<87.6: S.quad(G,Pt(tx0,b,sb),Pt(tx1,b,sb),Pt(tx1,a,sa),Pt(tx0,a,sa),"tr",None,(0,-1,.4))
S.quad(G,Pt(tx0,HF+3.05,79.8),Pt(tx1,HF+3.05,79.8),Pt(tx1,HF,79.8),Pt(tx0,HF,79.8),"tr",None,(0,0,1)); S.quad(G,Pt(tx0,HF+.01,79.8),Pt(tx1,HF+.01,79.8),Pt(tx1,HF+.01,82),Pt(tx0,HF+.01,82),"lino",((0,0),(.35,0),(.35,.55),(0,.55)),(0,1,0)); S.quad(G,Pt(tx0,HF+3.05,82.),Pt(tx0,HF+3.05,DS[1]),Pt(tx0,HF,DS[1]),Pt(tx0,HF,82.),"tr",None,(1,0,0))
S.quad(G,Pt(tx0,HF+3.05,DS[1]),Pt(tx0,HF+3.05,79.8),Pt(tx0,HF+DT,79.8),Pt(tx0,HF+DT,DS[1]),"tr",((0,0),(.4,0),(.4,.1),(0,.1)),(1,0,0)); S.quad(G,Pt(tx0,HF+3.05,DS[0]),Pt(tx0,HF+3.05,79.8),Pt(tx0,HF,79.8),Pt(tx0,HF,DS[0]),"tr",((0,0),(.05,0),(.05,.6),(0,.6)),(1,0,0))
for s_,d in((DS[0],1),(DS[1],-1)): q=(Pt(HX,HF+DT,s_),Pt(tx0,HF+DT,s_),Pt(tx0,HF,s_),Pt(HX,HF,s_)); S.quad(G,*(q if d>0 else (q[1],q[0],q[3],q[2])),"tr",((0,0),(.3,0),(.3,.55),(0,.55)),(0,0,d))
S.quad(G,Pt(HX,HF+DT,DS[1]),Pt(tx0,HF+DT,DS[1]),Pt(tx0,HF+DT,DS[0]),Pt(HX,HF+DT,DS[0]),"tr",((0,0),(.3,0),(.3,.3),(0,.3)),(0,-1,0)); S.quad(G,Pt(HX,HF+.01,DS[0]),Pt(tx0,HF+.01,DS[0]),Pt(tx0,HF+.01,DS[1]),Pt(HX,HF+.01,DS[1]),"grate",None,(0,1,0))
for s_ in DS: S.box(G,Pt(HX-.03,HF+DT/2,s_),(.06,DT/2+.05,.06),"yellow")
S.box(G,Pt(HX-.03,HF+DT+.05,sum(DS)/2),(.06,.06,.76),"yellow"); S.box(G,Pt(HX-.06,HF+DT+.42,sum(DS)/2),(.05,.17,.62),"green",tex=dict(l=S.tile("exit",(lambda p:(p.text(.62,.17,.2,"НА ПАЛУБУ",(240,246,240)),p.img(0,mottle=0))[-1])(Pic(1.24,.34,(38,130,74),64)))))
lamps(G,[Pt(12.35,HF+3.03,80.8)],.35,.14)
SX=13.9; SA,SB_=75.5,97.; p=Pic(SB_-SA,5.6,COL["hull"],seed=495); p.plates(1.5,3.0); [p.port(x,y) for x in np.arange(1.5,21,1.7) for y in(1.3,3.1)]; p.louvre(9.0,3.9,2.0,1.0); p.pipeh(.3,21,.45,.07); p.grime(20); S.tile("spon",p.img(.02,top=.25)); z=S.tile("spone",(lambda p:(p.plates(1.5,2),p.port(1.0,1.4),p.grime(4),p.img(.02,top=.25))[-1])(Pic(2.2,5.6,COL["hull"],seed=496)))
S.wall("body",Pt(SX,9.7,SB_),Pt(SX,9.7,SA),Pt(SX,PIT,SA),Pt(SX,PIT,SB_),"spon",(),0,4); xh=hx(86,PIT); S.quad("body",Pt(SX,PIT,SB_),Pt(SX,PIT,SA),Pt(hx(SA,2.2),2.2,SA),Pt(hx(SB_,2.2),2.2,SB_),"over0",None,(1,-1,0),0)
for s_,d in((SA,-1),(SB_,1)): q=(Pt(SX,9.7,s_),Pt(hx(s_,9.7)-.6,9.7,s_),Pt(hx(s_,PIT)-.3,PIT,s_),Pt(SX,PIT,s_)); S.quad("body",*(q if d<0 else (q[1],q[0],q[3],q[2])),z,None,(0,0,d),0); q=(Pt(SX,PIT,s_),Pt(hx(s_,PIT)-.3,PIT,s_),Pt(hx(s_,2.2),2.2,s_),Pt(hx(s_,2.2),2.2,s_)); S.quad("body",*(q if d<0 else (q[1],q[0],q[3],q[2])),"over0",None,(0,0,d),0)

# ================================================================ things: every one in its own frame, x to the right, y up, z to its back
class At:
    def __init__(t,g,x,y,s_,a=0.): t.g=g; t.o=Pt(x,y,s_); t.R=rotY(a)
    def p(t,x,y,z): return t.o+t.R@V(x,y,z)
    def box(t,c,h,m,R=None,**k): S.box(t.g,t.p(*c),h,m,t.R if R is None else t.R@R,**k); return t
    def cyl(t,a,b,r,m="steel",n=8,**k): S.cyl(t.g,t.p(*a),t.p(*b),r,m,n,**k); return t
    def quad(t,a,b,c,d,q,**k): S.quad(t.g,t.p(*a),t.p(*b),t.p(*c),t.p(*d),q,**k); return t
    def wheels(t,xs,zs,r=.28,w=.11,m="rubber"): [t.cyl((x-w,r,z),(x+w,r,z),r,m,10) or t.cyl((x+(w+.005)*np.sign(x),r,z),(x+(w+.01)*np.sign(x),r,z),r*.5,"steel",8,cap=2 if x>0 else 1) for x in xs for z in zs]; return t
rX=lambda a:np.array(((1,0,0),(0,math.cos(a),-math.sin(a)),(0,math.sin(a),math.cos(a))))
S.tile("tug1",(lambda p:(p.raised(0,0,2.6,.5,(222,178,42),.03,0),p.hazard(0,.38,2.6,.12,.24),p.text(.9,.2,.2,"МОНОЛИТ",(40,42,44)),p.louvre(1.8,.08,.5,.24),p.img(.02,mottle=0))[-1])(Pic(2.6,.5,(222,178,42),48)))
def tractor(g,x,y,s_,a,m="yellow"):
    t=At(g,x,y,s_,a); k=dict(l="tug1",r="tug1") if m=="yellow" else {}; t.box((0,.52,0),(.74,.25,1.30),m,tex=k); t.box((0,.80,-.95),(.60,.05,.30),"dark"); t.box((0,.95,.55),(.60,.18,.55),m); t.box((-.30,.90,-.25),(.24,.05,.24),"navy"); t.box((-.30,1.14,-.02),(.24,.22,.05),"navy",rX(-.15)); t.cyl((-.30,.88,-.62),(-.30,1.10,-.48),.02,"dark",5); t.cyl((-.30,1.10,-.48),(-.30,1.12,-.46),.16,"black",10); t.wheels((-.66,.66),(-.82,.82),.30); t.cyl((0,.42,1.30),(0,.42,1.72),.04,"steel",5); t.cyl((.45,1.13,.9),(.45,1.28,.9),.06,"amber",6); [t.box((x_,.58,-1.31),(.10,.07,.02),"lamp") for x_ in(-.5,.5)]; [t.box((x_,.62,1.31),(.08,.05,.02),"lampr") for x_ in(-.55,.55)]
def forklift(g,x,y,s_,a): t=At(g,x,y,s_,a); t.box((0,.55,.1),(.50,.30,.75),"orange"); t.box((0,.75,.72),(.48,.40,.22),"dark"); t.box((0,.95,.15),(.24,.06,.24),"navy"); [t.cyl((q,.85,z),(q,2.05,z*.8),.03,"dark",5) for q in(-.45,.45) for z in(-.55,.65)]; t.box((0,2.08,.05),(.50,.03,.62),"dark"); [t.box((q,1.1,-.75),(.05,1.05,.07),"steel") for q in(-.28,.28)]; [t.box((q,.14,-1.30),(.06,.03,.52),"steel") for q in(-.25,.25)]; t.wheels((-.42,.42),(-.45,.55),.24); t.cyl((.4,2.11,.5),(.4,2.25,.5),.06,"amber",6)
S.tile("ft1",(lambda p:(p.raised(0,0,4.2,1.2,(188,40,36),.04,0),p.rect(0,.62,4.2,.14,(236,236,232)),p.text(2.4,.34,.30,"ПОЖАРНАЯ",(240,240,236)),p.louvre(.2,.15,.6,.35),p.hazard(0,1.05,4.2,.14,.3),p.img(.02,mottle=0))[-1])(Pic(4.2,1.2,(188,40,36))))
def firetruck(g,x,y,s_,a): t=At(g,x,y,s_,a); t.box((0,.95,.55),(1.05,.58,2.10),"red",tex=dict(l="ft1",r="ft1")); t.box((0,1.05,-2.05),(1.0,.68,.50),"red"); t.box((0,1.28,-2.56),(.92,.30,.02),"navy"); [t.box((q*1.01,1.28,-2.05),(.02,.28,.36),"navy") for q in(-1,1)]; t.box((0,.40,0),(.95,.10,2.5),"dark"); t.wheels((-.92,.92),(-1.75,.9,1.9),.42,.15); t.cyl((0,1.55,-1.2),(0,1.85,-1.2),.16,"dark",8); t.cyl((0,1.92,-.9),(0,2.05,-2.3),.09,"white",8); t.box((0,1.78,-1.95),(.5,.06,.10),"lampb"); [t.box((q,.72,-2.57),(.14,.08,.02),"lamp") for q in(-.7,.7)]; t.cyl((-.6,1.62,1.0),(.6,1.62,1.0),.24,"cream",10); t.quad((-1.0,1.53,2.4),(1.0,1.53,2.4),(1.0,1.53,1.4),(-1.0,1.53,1.4),"grate",n=None)
def crane(g,x,y,s_,a):
    t=At(g,x,y,s_,a); t.box((0,1.0,0),(1.30,.32,3.1),"yellow",tex=dict(l="tug1",r="tug1")); t.box((0,.62,0),(1.05,.14,2.9),"dark"); t.wheels((-1.15,1.15),(-2.1,2.1),.62,.22); t.cyl((0,1.3,.9),(0,1.55,.9),.75,"dark",12); t.box((0,2.0,1.3),(1.0,.46,1.1),"yellow"); t.box((-.62,2.25,-.35),(.36,.62,.55),"yellow"); t.box((-.62,2.45,-.91),(.30,.34,.02),"navy"); t.box((-.99,2.45,-.35),(.02,.32,.42),"navy"); R=rX(.24); t.box((.15,3.35,-2.4),(.24,.26,4.2),"yellow",R); [t.box((.15,3.35-.245*q*.0+.0,-2.4),(.26,.28,.06),"dark",R) for q in(0,)]; e=(.15,3.35+4.1*math.sin(.24),-2.4-4.1*math.cos(.24)); t.cyl((.15,2.2,.9),(.15,3.2,-1.6),.09,"steel",6); t.cyl(e,(e[0],e[1]-2.0,e[2]),.03,"cable",4,cap=0); t.box((e[0],e[1]-2.15,e[2]),(.12,.18,.12),"red"); t.box((0,2.1,2.5),(.9,.5,.25),"dark"); t.cyl((.7,2.46,1.9),(.7,2.66,1.9),.08,"amber",6)
def trolley(g,x,y,s_,a,n=3,m="olive"):
    t=At(g,x,y,s_,a); t.box((0,.34,0),(.55,.05,1.15),"yellow"); t.wheels((-.5,.5),(-.85,.85),.17,.06); t.cyl((0,.34,-1.15),(0,.75,-1.75),.03,"steel",5); t.cyl((-.2,.75,-1.75),(.2,.75,-1.75),.03,"dark",5)
    for i in range(n): q=(i-(n-1)/2)*.36; t.cyl((q,.56,-.75),(q,.56,.55),.15,m,8); t.cyl((q,.56,-.75),(q,.56,-1.10),.15,m,8,r2=.03); t.cyl((q,.56,.55),(q,.56,.95),.15,m,8,r2=.08); t.box((q,.56,.88),(.20,.01,.10),m); t.box((q,.56,.88),(.01,.20,.10),m); t.cyl((q,.56,-.55),(q,.56,-.50),.155,"yellow",8,cap=0)
def crate(g,x,y,s_,a=0.,w=.5,h=.35,d=.35,m="olive"): At(g,x,y,s_,a).box((0,h,0),(w,h,d),m,tex=dict(l="cr_"+m,r="cr_"+m,f="cr_"+m,k="cr_"+m) if "cr_"+m in S.T else {})
for m,c in(("olive",(92,98,72)),("wood",(140,108,72)),("grey",(132,140,146))): S.tile("cr_"+m,(lambda p:(p.raised(0,0,1,.7,c,.05,0),p.rect(.0,.32,1,.05,tint(c,.72)),p.rect(.12,0,.06,.7,tint(c,1.15)),p.rect(.82,0,.06,.7,tint(c,1.15)),p.text(.5,.2,.13,"МОНОЛИТ",(224,222,208)),p.text(.5,.52,.09,"23-мм · 063",(224,222,208)),p.img(.03,mottle=0))[-1])(Pic(1,.7,c,48)))
def barrel(g,x,y,s_,m="blue"): t=At(g,x,y,s_); t.cyl((0,0,0),(0,.88,0),.29,m,10); [t.cyl((0,q,0),(0,q+.04,0),.305,"dark",10,cap=0) for q in(.28,.58)]
def cabinet(g,x,y,s_,a,w=.6,h=.95,m="red"):
    k=S.tile("cab_"+m,(lambda p:(p.raised(0,0,1.2,.95,COL[m],.03,0),[p.raised(.06,.08+.14*i,1.08,.115,tint(COL[m],1.06),.012,.01) or p.rect(.35,.12+.14*i,.5,.022,(200,204,206)) for i in range(6)],p.img(.01,mottle=0))[-1])(Pic(1.2,.95,COL[m],48))); t=At(g,x,y,s_,a); t.box((0,h/2+.08,0),(w,h/2,.28),m,tex=dict(k=k)); t.box((0,h+.11,0),(w+.03,.03,.31),"dark"); [t.cyl((q,.06,z),(q+.04,.06,z),.06,"rubber",6) for q in(-w+.1,w-.14) for z in(-.2,.2)]
def bench(g,x,y,s_,a): t=At(g,x,y,s_,a); t.box((0,.88,0),(1.1,.05,.40),"wood"); [t.box((q,.43,z),(.04,.43,.04),"steel") for q in(-1.0,1.0) for z in(-.32,.32)]; t.box((0,.30,0),(1.0,.03,.34),"steel"); t.box((-.6,1.05,.0),(.22,.12,.16),"blue"); t.cyl((.35,.93,0),(.35,1.12,0),.07,"dark",6); t.box((.35,1.16,-.05),(.16,.06,.10),"dark"); t.box((.8,1.0,.1),(.2,.07,.15),"red"); t.cyl((-.95,.93,.3),(-.95,1.45,.3),.015,"steel",4); t.box((-.85,1.47,.2),(.14,.025,.06),"lamp")
def engine(g,x,y,s_,a): t=At(g,x,y,s_,a); [t.box((q,.35,z),(.05,.35,.05),"yellow") for q in(-.55,.55) for z in(-1.2,1.2)]; [t.box((0,.66,z),(.6,.05,.05),"yellow") for z in(-1.2,1.2)]; [t.box((q,.66,0),(.05,.05,1.25),"yellow") for q in(-.55,.55)]; c=1.25; [t.cyl((0,c,a_),(0,c,b_),r0,m,14,r2=r1) for a_,b_,r0,r1,m in((-1.9,-1.75,.56,.60,"steel"),(-1.75,-.9,.60,.54,"grey"),(-.9,.2,.50,.46,"steel"),(.2,.9,.52,.52,"brown"),(.9,1.9,.50,.40,"bronze"))]; t.cyl((0,c,-1.91),(0,c,-1.9),.52,"black",14); t.cyl((0,c,-2.1),(0,c,-1.9),.03,"steel",8,r2=.16); [t.cyl((math.cos(q)*.56,c+math.sin(q)*.56,-.85),(math.cos(q)*.52,c+math.sin(q)*.52,.8),.035,m,5) for q,m in((.3,"brass"),(1.2,"steel"),(2.1,"red"),(3.4,"steel"),(4.4,"brass"),(5.5,"steel"))]; t.box((.45,c-.35,-.2),(.14,.16,.3),"green")
def missiles(g,x,y,s_,a,rows=2):
    t=At(g,x,y,s_,a); [t.box((q,.9,z),(.04,.9,.04),"steel") for q in(-.7,.7) for z in(-1.3,1.3)]
    for j in range(rows): yy=.45+.62*j; [t.box((0,yy-.14,z),(.72,.03,.05),"steel") for z in(-1.0,1.0)]; [t.cyl((q,yy,-1.5),(q,yy,1.5),.09,"white",8) or t.cyl((q,yy,-1.5),(q,yy,-1.85),.09,"dark",8,r2=.02) or t.cyl((q,yy,-.9),(q,yy,-.84),.095,"yellow",8,cap=0) or t.box((q,yy,1.35),(.19,.008,.12),"white") or t.box((q,yy,1.35),(.008,.19,.12),"white") or t.box((q,yy,-.3),(.16,.008,.12),"white") for q in(-.45,0,.45)]
def raft(g,x,y,s_,a=0.): t=At(g,x,y,s_,a); t.cyl((0,.34,-.62),(0,.34,.62),.30,"white",10); [t.cyl((0,.34,q),(0,.34,q+.05),.312,"dark",10,cap=0) for q in(-.36,.31)]; [t.box((0,.06,q),(.32,.06,.05),"steel") for q in(-.4,.4)]
def vent(g,x,y,s_,r=.28,h=.9): S.cyl(g,Pt(x,y,s_),Pt(x,y+h,s_),r,"house",8); S.turn(g,Pt(x,y+h,s_),[(0,r*1.1),(.05,r*1.75),(.2,r*1.6),(.32,.02)],"house",10)
def dome(g,x,y,s_,r=.8,h=.5): S.cyl(g,Pt(x,y,s_),Pt(x,y+h,s_),r*.35,"steel",8); S.turn(g,Pt(x,y+h+r*.75,s_),[(-r*.75,r*.5),(-r*.5,r*.84),(0,r),(r*.45,r*.88),(r*.8,r*.55),(r,.02)],"white",14,0)
def flood(g,x,y,s_,a): t=At(g,x,y,s_,a); t.cyl((0,0,0),(0,.35,0),.03,"dark",5); t.box((0,.45,0),(.20,.13,.10),"dark",rX(.5)); R=t.R@rX(.5); c=t.p(0,.45,0)+R@V(0,0,-.105); S.quad("lit_ext",c+R@V(.17,.10,0),c+R@V(-.17,.10,0),c+R@V(-.17,-.10,0),c+R@V(.17,-.10,0),"glow",None,R@V(0,0,-1))
def whip(g,x,y,s_,dx,l=5.): S.cyl(g,Pt(x,y,s_),Pt(x+dx*.2,y+.5,s_),.09,"dark",5); S.cyl(g,Pt(x+dx*.2,y+.5,s_),Pt(x+dx,y+l,s_),.035,"white",4,r2=.012,cap=0)
def lifebuoy(g,x,y,s_): pass
# ---------------------------------------------------------------- on the roofs of the island
g="isle"; y_=19.42
S.rail(g,[Pt(11.72,y_,92.),Pt(11.55,y_,104.1),Pt(17.05,y_,104.1),Pt(16.95,y_,92.)],1.0,0); S.rail(g,[Pt(13.9,22.62,91.3),Pt(11.45,22.62,91.3),Pt(11.1,22.62,73.7),Pt(17.5,22.62,73.7),Pt(17.15,22.62,91.3),Pt(13.9,22.62,91.3)],1.0,0); S.rail(g,[Pt(12.05,25.25,87.9),Pt(12.05,25.25,75.5),Pt(16.55,25.25,75.5),Pt(16.55,25.25,87.9),Pt(12.05,25.25,87.9)],1.0,0)
dome(g,12.4,22.6,90.2,.85); dome(g,16.2,22.6,90.2,.85); dome(g,12.8,25.2,76.6,.5,.3); dome(g,15.8,25.2,76.6,.5,.3); vent(g,12.2,19.4,103.3); vent(g,16.6,19.4,94.0,.25,.7); raft(g,11.95,22.62,80.5); raft(g,11.95,22.62,82.2); raft(g,16.65,22.62,80.5); raft(g,16.65,22.62,82.2); raft(g,16.65,22.62,83.9)
for x,a in((11.5,math.pi/2),(17.1,-math.pi/2)): [flood(g,x,22.62,s_,a) for s_ in(75.5,79,86,89.5)]
[flood(g,x,25.25,75.7,0) for x in(13.2,14.3,15.4)]; [flood(g,11.75,y_,s_,math.pi/2) for s_ in(95,99,103.4)]; [flood(g,x,y_,103.9,math.pi) for x in(12.6,14.3,16.2)]
for x in(12.5,16.1): At(g,x,25.25,86.9).cyl((0,0,0),(0,.7,0),.06,"dark",6).box((0,.85,0),(.28,.2,.3),"dark").quad((.2,1.0,-.31),(-.2,1.0,-.31),(-.2,.7,-.31),(.2,.7,-.31),"glow")
for x in(13.0,15.6): S.cyl(g,Pt(x,25.2,79),Pt(x,26.3,79),.05,"white",5); S.box(g,Pt(x,26.4,79),(.75,.07,.09),"white")
S.box("lit_ext",Pt(11.05,22.2,76.5),(.06,.14,.20),"lampr"); S.box("lit_ext",Pt(17.55,22.2,76.5),(.06,.14,.20),"lampg"); S.box("lit_ext",Pt(IX,39.15,86.45),(.10,.12,.10),"lampr"); S.box("lit_ext",Pt(IX,31.8,79.7),(.10,.12,.10),"lamp"); [S.box("lit_ext",Pt(IX+x,34.18,86.45),(.06,.07,.06),c) for x,c in((-2.1,"lampr"),(2.1,"lampg"))]
S.box("isle",Pt(11.0,22.2,76.5),(.02,.2,.3),"dark"); [S.quad("isle",Pt(x,19.3+k*0,s_),Pt(x,19.3,s_+.5),Pt(x+dx,13.3,s_+.5),Pt(x+dx,13.3,s_),"rungs",((0,0),(1,0),(1,1),(0,1)),(-1,0,0),1,1) for k,(x,dx,s_) in enumerate(())]
# flags on their lines
for i,(c,d) in enumerate((("red","yellow"),("blue","white"),("yellow","blue"),("white","red"),("green","yellow"),("red","white"))): u=(i+.6)/7; a=Pt(IX-2.1,34.0,86.45); b=Pt(12.2,25.4,87.6); q=a+(b-a)*u; r=(b-a)/7*.62; w=V(-.25,0,.75); S.quad("isle",q,q+w,q+w+r*.5,q+r*.5,S.mat(c,"c"),None,None,1,1); S.quad("isle",q+r*.5,q+w+r*.5,q+w+r,q+r,S.mat(d,"c"),None,None,1,1)
S.cyl("isle",Pt(IX-2.1,34.0,86.45),Pt(12.2,25.3,87.6),.012,"cable",3,cap=0)
# ---------------------------------------------------------------- the edge of the deck: catwalks with steps up, nets, rafts, aerials, lamps
CAT=dict([(-1,((20,38),(44,66),(78,92),(128,142))),(1,((16,40),(72,104),(132,150)))])
for sg,L in CAT.items():
    e=Ld if sg<0 else Rd
    for a,b in L:
        n=max(1,int(round((b-a)/4))); q=[a+(b-a)*i/n for i in range(n+1)]; yy=lambda s:Yd(s)-1.62
        for s0_,s1_ in zip(q,q[1:]):
            i0,i1,o0,o1=[Pt(e(s)+sg*d,yy(s),s) for d in(-.6,1.15) for s in(s0_,s1_)]; A=(i0,o0,o1,i1) if sg>0 else (o0,i0,i1,o1); S.quad(sect((a+b)/2),*A,"grate",((0,0),(1,0),(1,1),(0,1)),(0,1,0),0,0); S.quad(sect((a+b)/2),*A[::-1],S.mat("dark"),None,(0,-1,0),0); d=V(0,-.16,0); S.quad(sect((a+b)/2),*((o1,o0,o0+d,o1+d) if sg>0 else (o0,o1,o1+d,o0+d)),S.mat("grey"),None,(sg,0,0),0)
            S.quad(sect((a+b)/2),*( (Pt(e(s0_)-sg*.6,Yd(s0_)-TH,s0_),Pt(e(s1_)-sg*.6,Yd(s1_)-TH,s1_),i1,i0) if sg>0 else (Pt(e(s1_)-sg*.6,Yd(s1_)-TH,s1_),Pt(e(s0_)-sg*.6,Yd(s0_)-TH,s0_),i0,i1) ),"over1",((0,.4),(1,.4),(1,.62),(0,.62)),(sg,0,0),1)
        S.rail(sect((a+b)/2),[Pt(e(s)+sg*1.12,yy(s),s) for s in q],1.05,0); [S.rail(sect((a+b)/2),[Pt(e(s)+sg*.25,yy(s),s),Pt(e(s)+sg*1.12,yy(s),s)],1.05) for s in(a,b)]
        for k in range(2): h=(.54,1.08)[k]; S.box(sect((a+b)/2),Pt(e(b-.6)+sg*(.35),yy(b-.6)+h/2,b-.35-.42*(1-k)),(.35,h/2,.21),"steel")           # two steps up to the deck
        for s in np.arange(a+3,b-3,5.6): raft(sect((a+b)/2),e(s)+sg*1.56,yy(s)+.02,s); [S.box(sect((a+b)/2),Pt(e(s)+sg*1.46,yy(s)-.02,s+q),(.42,.05,.05),"steel") for q in(-.4,.4)]      # outboard of the rail: the way along stays free
        for s in np.arange(a+5.6,b-3,8.): S.box(sect((a+b)/2),Pt(e(s)-sg*.34,yy(s)+.55,s),(.14,.34,.30),"red")                 # under the edge of the deck: nobody has to squeeze past them
for sg in(-1,1):
    e=Ld if sg<0 else Rd
    for s in np.arange(4,158,2.):
        m=s+1
        if any(a-1.5<m<b+1.5 for a,b in CAT[sg]) or (sg>0 and any(l[2]-1<m<l[3]+1 for l in LIFTS)) or abs(m-147)<3.6 and sg<0 or abs(m-22)<3.6 and sg>0 or 100.5<m<107.5 and sg<0: continue
        a,b=Pt(e(s),Yd(s)-.45,s),Pt(e(s+2),Yd(s+2)-.45,s+2); o=V(sg*1.35,.28,0); S.quad(sect(m),*((b+o,a+o,a,b) if sg>0 else (a+o,b+o,b,a)),"net",None,(0,1,0),1,1)
    for s in np.arange(6,158,5.): S.box("lit_ext",Pt(e(s)-sg*.34,Yd(s)+.03,s),(.07,.035,.07),"lampb" if s<100 else "lamp") if not(sg>0 and any(l[2]-1<s<l[3]+1 for l in LIFTS)) else None
    for s in(3.5,11.5,15.) if sg>0 else (3.5,11.5,16.): whip(sect(s),sg*abs(e(s)),Yd(s)-.5,s,sg*2.6)
    for s in(153,157): whip("aft",e(s),DK-.5,s,sg*2.6)
for s in np.arange(64,157,4.): S.box("lit_ext",Pt(cx(s),DK+.012,s),(.07,.014,.14),"lamp")
# pools of light under the lamps, for the night
_y,_x=np.mgrid[0:32,0:32]; _r=np.clip(1-np.hypot(_x-15.5,_y-15.5)/16,0,1); S.T["pool"]=np.dstack([np.full((32,32),255.),np.full((32,32),236.),np.full((32,32),196.),150*_r**1.5]).astype(np.float32); S.T["poolb"]=np.dstack([np.full((32,32),150.),np.full((32,32),196.),np.full((32,32),255.),170*_r**1.5]).astype(np.float32)
def pool(x,y,s_,rx,rs,t="pool"): S.quad("lit_pool@glass",Pt(x-rx,y,s_-rs),Pt(x+rx,y,s_-rs),Pt(x+rx,y,s_+rs),Pt(x-rx,y,s_+rs),t,((0,0),(1,0),(1,1),(0,1)),(0,1,0),1)
for sg in(-1,1):
    e=Ld if sg<0 else Rd
    for s in np.arange(6,158,5.):
        if not(sg>0 and(69<s<108 or any(l[2]-3<s<l[3]+3 for l in LIFTS))) and abs(Yd(s)-Yd(s+1.6))<.02: pool(e(s)-sg*2.1,Yd(s)+.05,s,1.9,1.9,"poolb" if s<100 else "pool")
for s_ in(68,77,86,95,104): pool(6.1,DK+.055,s_,4.9,5.6)
for s_ in(112,124,136,148): pool(-3.0+.2*(148-s_)*.3,DK+.06,s_,7.5,6.4)
# ---- wires, blast shields, lids
for s in(126,132,138,144):
    a,b=Pt(cx(s)-10.9,DK+.05,s-2.04),Pt(cx(s)+10.9,DK+.05,s+2.04); S.cyl("aft",a,b,.032,"black",5,cap=0,lod=0); [S.box("aft",q+V(0,.03,0),(.34,.08,.30),"yellow",rotY(-ANG)) or S.cyl("aft",q+V(0,.11,0),q+V(0,.15,0),.18,"dark",8) for q in(a,b)]; [S.box("aft",a+(b-a)*t+V(0,-.02,0),(.05,.03,.35),"steel",rotY(-ANG)) for t in(.25,.5,.75)]
S.tile("jbd",(lambda p:(p.raised(0,0,2.0,3.3,(104,110,114),.05,0),[p.seamh(y) for y in(.8,1.6,2.4)],p.bolts(.12,.12,1.76,3.06,.35),p.rect(.9,.2,.05,2.9,tint(p.base,.7)),p.disc(1.0,1.6,.7,(84,86,86)),p.disc(1.0,1.6,.5,(70,71,71)),p.hazard(0,3.1,2.0,.2,.3),p.img(.04))[-1])(Pic(2,3.3,(104,110,114),seed=520)))
for k,x in enumerate((-5,5)):
    g=S.part("jbd%d"%k,Pt(x,DK+.02,90.95),(1,0,0)); [S.box(g,Pt(x+2.02*q,DK+.045,92.6),(.99,.03,1.65),"steel",tex=dict(t="jbd",b="jbd"),lod=0) for q in(-1,0,1)]
    S.quad("body",Pt(x-3.1,DK+.006,90.9),Pt(x+3.1,DK+.006,90.9),Pt(x+3.1,DK+.006,94.3),Pt(x-3.1,DK+.006,94.3),S.mat("black"),None,(0,1,0),1); [S.cyl(g,Pt(x+q,DK+.0,92.8),Pt(x+q,DK+.0,91.2),.06,"steel",5) for q in(-2,0,2)]
S.tile("lid",(lambda p:(p.raised(0,0,1.7,1.7,(120,128,134),.05,0),p.hazard(0,0,1.7,.16,.3),p.hazard(0,1.54,1.7,.16,.3),p.bolts(.25,.28,1.2,1.14,.3),p.text(.85,.85,.5,"М",(188,40,36)),p.img(.03))[-1])(Pic(1.7,1.7,(120,128,134),seed=521)))
for i in range(8):
    x,s=(-3.0+2.0*(i%4)),42.2+2.4*(i//4); S.quad("fore",Pt(x-.74,DK+.012,s-.74),Pt(x+.74,DK+.012,s-.74),Pt(x+.74,DK+.012,s+.74),Pt(x-.74,DK+.012,s+.74),S.mat("black","c"),None,(0,1,0),1); g=S.part("lid_%d"%i,Pt(x+(-.8 if x<0 else .8),DK+.03,s),(0,0,1 if x<0 else -1)); S.box(g,Pt(x,DK+.05,s),(.84,.045,.84),"grey",tex=dict(t="lid"),lod=0)
# ---- guns: a ring, a turning house, six barrels under a dome
def ciws(n,x,y,s_,k=1.3):
    a="gun%d_t"%n; b="gun%d_b"%n; S.part(a,Pt(x,y,s_),(0,1,0)); S.part(b,Pt(x,y+.85*k,s_-.3*k),(1,0,0)); g=sect(s_); S.cyl(g,Pt(x,y-.15,s_),Pt(x,y+.25*k,s_),.98*k,"house",16,.92*k,lod=0); S.cyl(a,Pt(x,y+.25*k,s_),Pt(x,y+.45*k,s_),.84*k,"grey",16,.80*k,lod=0); t=At(a,x,y,s_); [t.box((q*.56*k,.95*k,.05*k),(.20*k,.52*k,.55*k),"house",lod=0) or t.box((q*.77*k,.95*k,.05*k),(.02,.36*k,.40*k),"grey") for q in(-1,1)]; t.box((0,.85*k,.50*k),(.40*k,.42*k,.22*k),"house",lod=0); t.box((0,1.42*k,.20*k),(.60*k,.06*k,.45*k),"grey",lod=0); S.turn(a,Pt(x,y+1.48*k,s_+.15*k),[(0,.40*k),(.12*k,.44*k),(.30*k,.40*k),(.46*k,.25*k),(.53*k,.01)],"white",14,0); t.box((.30*k,1.56*k,-.28*k),(.10*k,.10*k,.10*k),"dark"); t.quad((.38*k,1.64*k,-.39*k),(.22*k,1.64*k,-.39*k),(.22*k,1.48*k,-.39*k),(.38*k,1.48*k,-.39*k),S.mat("teal","c"))
    u=At(b,x,y+.85*k,s_-.3*k); u.box((0,0,-.10*k),(.24*k,.24*k,.50*k),"gun",lod=0); [u.cyl((math.cos(q)*.085*k,math.sin(q)*.085*k,-.55*k),(math.cos(q)*.085*k,math.sin(q)*.085*k,-2.30*k),.032*k,"gun",6,lod=1) for q in np.linspace(0,2*math.pi,7)[:-1]]; u.cyl((0,0,-.6*k),(0,0,-2.2*k),.10*k,"dark",6,lod=0); [u.cyl((0,0,q*k),(0,0,(q-.07)*k),.145*k,"dark",10) for q in(-1.2,-2.2)]
GUN=((-20.2,11.0,147.),(15.2,11.0,22.))
for n,(x,y,s_) in enumerate(GUN):
    ciws(n,x,y,s_); g=sect(s_); sg=np.sign(x); xi=(abs(Ld(s_) if sg<0 else Rd(s_))-1.5)*sg; S.box(g,Pt((x+sg*1.9+xi)/2,y-.35,s_),(abs(x+sg*1.9-xi)/2,.20,2.4),"house",lod=0); S.rail(g,[Pt(xi+sg*1.6,y-.15,s_-2.35),Pt(x+sg*1.85,y-.15,s_-2.35),Pt(x+sg*1.85,y-.15,s_+2.35),Pt(xi+sg*1.6,y-.15,s_+2.35)],1.0); [S.box(g,Pt(xi+sg*1.9,y+.25,s_+q),(.35,.4,.5),"olive") for q in(-1.5,1.5)]
    for q in(-1.6,1.6): a,b=Pt(x+sg*1.2,y-.5,s_+q),Pt(hx(s_,7.5)*sg,7.5,s_+q); S.cyl(g,a,b,.16,"house",6,lod=0)
# ---- the lens the pilot flies by, and the platform of the landing officer
S.box("body",Pt(Ld(104)-1.1,DK-.35,104),(1.3,.06,2.2),"grey",lod=0); S.rail("body",[Pt(Ld(104)-2.3,DK-.29,102),Pt(Ld(104)-2.3,DK-.29,106)],1.0); t=At("body",Ld(104)-1.3,DK-.29,104); t.box((0,.9,0),(.10,.75,.35),"dark"); t.box((0,.9,0),(.06,.14,1.7),"dark"); [t.box((0,.35,z),(.05,.35,.05),"steel") for z in(-1.2,1.2)]
[S.box("lit_ext",Pt(Ld(104)-1.18,DK-.29+.9,104+z),(.03,.07,.09),"lampg") for z in(-1.55,-1.25,-.95,-.65,.65,.95,1.25,1.55)]; [S.box("lit_ext",Pt(Ld(104)-1.18,DK-.29+.4+.22*i,104),(.03,.08,.14),("lampr","amber","amber","amber","lampg")[i]) for i in range(5)]; [S.box("lit_ext",Pt(Ld(104)-1.18,DK-.29+1.45,104+z),(.03,.06,.06),"lampr") for z in(-.25,.25)]
S.box("aft",Pt(Ld(139)-1.2,DK-.85,139) if 0 else Pt(Ld(145)-1.0,DK-.85,143.2),(1.3,.06,1.1),"grey") if 0 else None
# ---- what stands about on the deck
tractor("aft",13.2,DK,131.5,.3); tractor("aft",15.6,DK,138.2,2.9); firetruck("aft",14.4,DK,144.5,.15); crane("aft",13.9,DK,152.2,.35) if 0 else crane("aft",14.6,DK,151.6,.20); forklift("aft",12.0,DK,136.0,1.2); tractor("fore",-10.3,Yd(36),36,2.9); tractor("fore",9.6,Yd(38.5),38.5,.25); tractor("body",-13.6,DK,66.8,1.4,"white"); trolley("body",10.3,DK,98.6,.1); trolley("body",10.3,DK,101.9,-.1,2,"white"); [crate("body",10.45,DK+.70*k,96.2-.8*(k>0)*0+q*.75,math.pi/2) for k,q in((0,0),(0,1),(1,.5))]
[At("aft",x,DK,s_).box((0,.06,0),(.16,.06,.05),"yellow") for x,s_ in((12.0,140),(12.3,140),(12.0,140.3),(16.6,141.5))]; [barrel("aft",16.2,DK,s_,m) for s_,m in((133.0,"blue"),(133.7,"blue"),(134.4,"red"))]
# ---- anchors, screws, rudders, keels, a boat under the overhang on either side, the flag
for sg in(-1,1):
    a=hull(sg,9,.58); S.box("fore",a+V(sg*.08,0,0),(.22,.95,.80),"dark"); S.cyl("fore",a+V(sg*.34,.95,0),a+V(sg*.34,-.55,0),.09,"steel",6); S.box("fore",a+V(sg*.36,-.62,0),(.12,.16,.75),"steel"); [S.box("fore",a+V(sg*.40,-.40,q*.66),(.10,.34,.10),"steel",rX(q*.35)) for q in(-1,1)]
    n="l" if sg<0 else "r"; pv=Pt(sg*5.2,-4.6,157.5); g=S.part("prop_"+n,pv,(0,0,1)); S.turn(g,pv,[(-.5,.05),(-.35,.30),(0,.42),(.45,.34),(.8,.05)],"bronze",10,0,"z")
    for i in range(5):
        q=2*math.pi*i/5; c,s_=math.cos(q),math.sin(q); f=lambda R,o,z:pv+V(c*R-s_*o,s_*R+c*o,z); S.quad(g,f(.35,-.20,-.12),f(1.35,-.72,-.22),f(1.35,.62,.24),f(.35,.22,.14),S.mat("bronze","c"),None,None,0,1); S.quad(g,f(1.35,-.72,-.22),f(2.1,-.35,-.10),f(2.1,.30,.12),f(1.35,.62,.24),S.mat("bronze","c"),None,None,0,1)
    S.cyl("aft",Pt(sg*5.2,-4.0,144),Pt(sg*5.2,-4.6,157.0),.28,"steel",8,lod=0); S.box("aft",Pt(sg*5.2,-3.1,155.2),(.10,1.5,.6),"under",lod=0); g=S.part("rudder_"+n,Pt(sg*5.2,-4.4,160.5),(0,1,0)); S.box(g,Pt(sg*5.2,-4.4,161.4),(.16,2.0,1.7),"under",lod=0,tex=dict(l="under",r="under")); S.cyl("aft",Pt(sg*5.2,-2.6,160.5),Pt(sg*5.2,-1.2,160.2),.25,"steel",8)
    for a_,b_ in((56,80),(80,104)): p0,p1=hull(sg,a_,-.72),hull(sg,b_,-.72); o=V(sg*.55,-.55,0); S.quad("body",p0,p1,p1+o,p0+o,S.mat("under"),None,None,1,1)
    # a boat in its davits
    sb=150. if sg>0 else 112.; xb=(Rd(sb)-2.0) if sg>0 else Ld(sb)+4.4; yb=8.9; t=At("aft",xb,yb,sb); [t.cyl((q*.85,.35,-2.2),(q*.85,.35,2.4),.30,"orange",8) for q in(-1,1)]; [t.cyl((q*.85,.35,-2.2),(0,.50,-3.3),.30,"orange",8,r2=.22) for q in(-1,1)]; t.box((0,.20,.1),(.80,.14,2.3),"dark"); t.box((0,.85,.3),(.34,.45,.30),"grey"); t.box((0,1.25,.05),(.32,.16,.02),"navy"); t.box((0,.62,1.2),(.32,.16,.30),"navy"); t.box((0,.85,2.55),(.28,.42,.24),"dark"); t.cyl((0,.6,1.9),(0,2.2,1.9),.04,"steel",5); [t.cyl((0,.55,q),(0,DK-TH-yb,q),.03,"cable",4,cap=0) for q in(-1.6,1.6)]; [t.box((0,DK-TH-yb-.2,q),(.9,.14,.14),"yellow") for q in(-1.6,1.6)]
S.cyl("aft",Pt(0,DK,159.6),Pt(0,DK+4.4,160.1),.05,"white",5,r2=.03); S.tile("flag",(lambda p:(p.rect(0,0,2.1,1.35,(236,238,240)),[p.line(0,0,2.1,1.35,.24,(36,70,150)),p.line(0,1.35,2.1,0,.24,(36,70,150))],p.img(.02))[-1])(Pic(2.1,1.35,(236,238,240))))
for i in range(3): z=lambda k:V(0.10*math.sin(k*1.5),0,k*.70); a=Pt(0,DK+4.3,160.1); S.quad("aft",a+z(i),a+z(i+1),a+z(i+1)+V(0,-1.35,0),a+z(i)+V(0,-1.35,0),"flag",((i/3,0),((i+1)/3,0),((i+1)/3,1),(i/3,1)),None,1,1)
[S.box("lit_ext",Pt(x,y,160.08),(.10,.10,.05),c) for x,y,c in((0,DK-.35,"lamp"),(-13,DK-.35,"lampr"),(13,DK-.35,"lampg"))]
# ================================================================ things in the hangar: along the walls, the middle stays free
g="in_hangar"; y=HF
for s_ in(50.5,53.2): cabinet(g,-9.9,y,s_,-math.pi/2*3)
bench(g,-9.7,y,57.5,math.pi/2); bench(g,-9.7,y,60.4,math.pi/2); engine(g,-8.9,y,66.5,0); [crate(g,-9.6,y+.7*k,72+q,math.pi/2) for k,q in((0,0),(0,1.1),(0,2.2),(1,.5),(1,1.7))]; missiles(g,-9.3,y,79,0); trolley(g,-9.2,y,84.0,0); trolley(g,-9.2,y,88.0,0,2,"white"); [barrel(g,-9.9,y,91.5+.7*i,("blue","blue","red","green")[i]) for i in range(4)]; cabinet(g,-9.9,y,103,-math.pi/2*3,m="blue"); cabinet(g,-9.9,y,105,-math.pi/2*3,m="blue"); bench(g,-9.7,y,108,math.pi/2); missiles(g,-9.3,y,113.5,0,3); missiles(g,-9.3,y,118.2,0,3); tractor(g,-9.0,y,124.2,.0); forklift(g,-9.0,y,129.5,2.8); [crate(g,-9.7,y+.7*k,132.5+q,math.pi/2,m="wood") for k,q in((0,0),(0,1.1),(1,.4))]
[crate(g,9.7,y+.7*k,72.5+q,math.pi/2,m="wood") for k,q in((0,0),(0,1.1),(1,.6))]; cabinet(g,9.9,y,76.5,math.pi/2,m="red"); trolley(g,9.3,y,86.5,0,3,"white"); bench(g,9.7,y,91.0,-math.pi/2); [barrel(g,9.9,y,93.2+.7*i,("green","green","blue")[i]) for i in range(3)]; tractor(g,9.0,y,102.6,3.14); engine(g,9.0,y,132.6,3.14)
for i in range(4): At(g,-9.9,y,98.9+i*.0+.0).cyl((0,.45+.0,0),(0,.45,.01),.01,"dark",3) if 0 else None
[S.cyl(g,Pt(-9.8,y+.16+.26*i,46.95+.9),Pt(-9.8,y+.16+.26*i+.24,46.95+.9),.52,"rubber",12) for i in range(4)]; [S.cyl(g,Pt(-8.5,y+.16+.26*i,46.95+.9),Pt(-8.5,y+.16+.26*i+.24,46.95+.9),.52,"rubber",12) for i in range(3)]
for s_ in(70.9,104.9): S.box(g,Pt(10.1,y+1.5,s_),(.25,.5,.35),"grey")
# a ladder on wheels for the cockpits
t=At(g,6.9,y,133.5,.2); [t.box((q,1.0,0),(.03,1.0,.03),"yellow") for q in(-.35,.35)]; [t.box((0,.35+.35*i,.0+.16*(5-i)),(.35,.02,.10),"steel") for i in range(6)]; t.box((0,2.1,-.35),(.40,.03,.45),"yellow"); [t.cyl((q,2.1,-.35),(q,0,-.9),.03,"yellow",5) for q in(-.35,.35)]; [t.cyl((q,2.12,z),(q,2.95,z),.02,"yellow",4) for q in(-.37,.37) for z in(-.75,.05)]
if __name__=="__main__": S.write(sys.argv[1] if len(sys.argv)>1 else os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b"),"admiral",far=90.,Z=(4096,2560))
