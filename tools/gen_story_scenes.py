"""The pictures of the ten chapters, 240 by 80: skies of a few tones, hills in layers, the mod's own machines drawn small. python3 gen_story_scenes.py [preview.png]
The small pictures in tools/story: JET=<model> NAME=<name> SIDE=<pixels> ANGLE=<yaw,pitch> PARTS=<parts> ICONS=<folder> python3 icons.py"""
import os,sys,math
import numpy as np
from PIL import Image
HERE=os.path.dirname(os.path.abspath(__file__)); OUT=os.path.join(HERE,"..","src/main/resources/assets/monolith_f35b/textures/os/story"); SPR=os.environ.get("SPR",os.path.join(HERE,"story"))
W,H=240,80; YY,XX=np.mgrid[0:H,0:W].astype(np.float32); BAY=np.array([[0,8,2,10],[12,4,14,6],[3,11,1,9],[15,7,13,5]],np.float32)/16-.47
def rnd(s): return np.random.RandomState(s)
class Pic:
    def __init__(s,*stops,y1=62,steps=9):
        """The sky from above downwards, in steps with a soft pattern between them."""
        t=np.clip(YY/y1,0,1)*(len(stops)-1); q=np.round(t*steps+BAY[YY.astype(int)%4,XX.astype(int)%4]*.9)/steps; q=np.clip(q,0,len(stops)-1); i=np.minimum(q.astype(int),len(stops)-2); f=(q-i)[...,None]; c=np.array(stops,np.float32); s.a=c[i]*(1-f)+c[i+1]*f
    def stars(s,n,seed,y=44,c=(230,236,255)):
        r=rnd(seed)
        for _ in range(n): x,q=r.randint(W),r.randint(y); s.a[q,x]=s.a[q,x]*.3+np.array(c)*(.35+.6*r.rand())*(1-q/y*.6)
    def disc(s,x,y,r,c): s.a[(XX-x)**2+(YY-y)**2<=r*r]=c
    def glow(s,x,y,r,c,k=1,flat=1):
        d=np.sqrt((XX-x)**2+((YY-y)*flat)**2)/r; g=np.clip(1-d,0,1)**2*k; g=np.round(g*8+BAY[YY.astype(int)%4,XX.astype(int)%4]*.8)/8; s.a+=np.clip(g,0,2)[...,None]*np.array(c,np.float32)
    def line(s,y0,amp,seed,rough=3):
        r=rnd(seed); x=np.arange(W); y=np.full(W,float(y0))
        for o in range(rough): f=(1.3+o*1.9)*(1+r.rand()*.4); y+=np.sin(x/W*math.tau*f+r.rand()*9)*amp/(1+o*1.1)
        return np.round(y)
    def hills(s,y0,amp,seed,c,rough=3,rim=None):
        l=s.line(y0,amp,seed,rough); m=YY>=l[None,:]; s.a[m]=np.array(c,np.float32)
        if rim is not None: s.a[np.abs(YY-l[None,:])<.5]=rim
        return l
    def ground(s,y0,c,seed,amp=1.2,grain=.10):
        l=s.hills(y0,amp,seed,c,2); m=YY>=l[None,:]; n=rnd(seed+1).rand(H,W); n=np.round(n*3)/3-.5; s.a[m]*=(1+n[m]*grain*2)[:,None]; d=np.clip((YY-l[None,:])/(H-y0+1),0,1); s.a[m]*=(1-.35*d[m])[:,None]; return l
    def trees(s,l,n,seed,c,h=9):
        r=rnd(seed)
        for _ in range(n):
            x=r.randint(W); t=int(h*(.6+.6*r.rand())); y=int(l[x])
            for k in range(t):
                w=int((k/t)*t*.36*(1 if k%3 else .6)); a,b=max(0,x-w),min(W,x+w+1); q=y-t+k
                if 0<=q<H: s.a[q,a:b]=c
    def put(s,name,x,y,light=(1,1,1),turn=0,flip=False,dark=0,size=None):
        """Its middle at x, its lowest pixel at y."""
        m=Image.open(os.path.join(SPR,name+".png")).convert("RGBA")
        if size: m=m.resize((size,size),Image.NEAREST)
        if flip: m=m.transpose(Image.FLIP_LEFT_RIGHT)
        if turn: m=m.rotate(turn,Image.NEAREST,expand=True)
        m=m.crop(m.getbbox()); q=np.asarray(m).astype(np.float32); x0=int(x-m.width/2); y0=int(y-m.height+1)
        for j in range(m.height):
            for i in range(m.width):
                a,b=x0+i,y0+j
                if q[j,i,3]>128 and 0<=a<W and 0<=b<H: s.a[b,a]=q[j,i,:3]*np.array(light)*(1-dark)
        return x0,y0,m.width,m.height
    def smoke(s,x,y,h,lean,seed,c0,c1,w=5,k=.8):
        r=rnd(seed)
        for i in range(int(h*1.6)):
            t=i/(h*1.6); R=w*(.4+1.5*t)*(.7+.6*r.rand()); cx=x+lean*t**1.4*h+(r.rand()-.5)*w*1.2; cy=y-t*h+(r.rand()-.5)*3; d=((XX-cx)**2+(YY-cy)**2)<=R*R; c=np.array(c0,np.float32)*(1-t)+np.array(c1,np.float32)*t; c=c*(.8+.4*r.rand()); kk=k*(1-t*.75); s.a[d]=s.a[d]*(1-kk)+c*kk
    def fire(s,x,y,w,h,seed):
        r=rnd(seed)
        for i in range(int(w*h*1.1)):
            t=r.rand(); q=x+(r.rand()-.5)*w*(1-t*.8); p=y-t*h; c=((255,244,190),(255,190,70),(244,110,30),(170,44,20))[min(3,int(t*3.2+r.rand()))]; a,b=int(q),int(p)
            if 0<=a<W and 0<=b<H: s.a[b,a]=c
    def trail(s,x0,y0,x1,y1,c,w=1.2,k=.85,bend=0):
        n=int(math.hypot(x1-x0,y1-y0)*2)+1
        for i in range(n):
            t=i/n; x=x0+(x1-x0)*t+math.sin(t*math.pi)*bend; y=y0+(y1-y0)*t; d=((XX-x)**2+(YY-y)**2)<=(w*(1.7-t))**2; kk=k*(.15+.85*t); s.a[d]=s.a[d]*(1-kk)+np.array(c,np.float32)*kk
    def man(s,x,y,c,gun=1,head=None,h=9):
        """A man as a shadow, his gun to the right or to the left."""
        def b(x0,y0,x1,y1,q=c): s.a[max(0,y0):max(0,y1),max(0,x0):max(0,x1)]=q
        b(x-1,y-3,x,y+1); b(x+1,y-3,x+2,y+1); b(x-1,y-7,x+2,y-2); b(x-1,y-10,x+2,y-7,head or c)
        if gun: b(x+(0 if gun>0 else -4),y-6,x+(6 if gun>0 else 2),y-5)
    def rect(s,x0,y0,x1,y1,c): s.a[max(0,int(y0)):int(y1),max(0,int(x0)):int(x1)]=c
    pins=()
    def pin(s,x0,y0,x1,y1,c): s.rect(x0,y0,x1,y1,c); s.pins=s.pins+((x0,y0,x1,y1,c),)          # few pixels of a colour of their own: they are not to be lost among the others
    def save(s,n):
        a=s.a.copy(); v=1-.34*np.clip(np.hypot((XX-W/2)/(W/2),(YY-H/2)/(H/2))-.62,0,1); a*=v[...,None]; im=Image.fromarray(np.uint8(np.clip(a,0,255))).quantize(150,method=Image.Quantize.MEDIANCUT,dither=Image.Dither.NONE).convert("RGB")
        for x0,y0,x1,y1,c in s.pins: im.paste(c,(x0,y0,x1,y1))
        os.makedirs(OUT,exist_ok=True); im.save(os.path.join(OUT,"chapter_%d.png"%n)); return im
def one():
    p=Pic((8,12,30),(18,28,58),(44,48,82),(92,64,84)); p.stars(70,1); p.disc(196,16,8,(226,232,240)); p.disc(199,14,7,(30,38,68)); p.hills(50,6,3,(20,26,48)); l=p.hills(57,4,5,(13,19,34)); p.trees(l,34,6,(9,14,26),12); p.ground(66,(24,34,30),7)
    p.trail(8,4,96,60,(190,120,80),1.1,.5); p.glow(112,62,46,(150,70,20),1.1,1.5); p.put("orlan",112,71,(1.0,.72,.55),turn=-24); p.fire(118,66,16,15,8); p.fire(100,69,8,7,9); p.smoke(116,56,54,.55,10,(46,40,46),(24,26,44),5); p.man(172,71,(8,10,18),0); p.man(181,72,(8,10,18),-1); return p.save(1)
def two():
    p=Pic((20,12,24),(66,24,30),(160,62,30),(244,150,60)); p.hills(52,5,13,(60,24,30)); p.hills(58,3,14,(38,18,26)); p.ground(64,(40,26,24),15); p.glow(150,56,74,(255,150,50),1.0,1.2)
    for i in range(6): p.rect(118+i*11,58-(i%2)*6,128+i*11,68,(70,62,40)); p.rect(119+i*11,59-(i%2)*6,127+i*11,61-(i%2)*6,(110,96,58)); p.rect(122+i*11,58-(i%2)*6,124+i*11,68,(48,42,30))
    p.disc(150,46,17,(255,214,120)); p.disc(144,42,10,(255,246,206)); p.disc(164,44,10,(250,150,50)); p.disc(134,50,9,(246,130,40)); p.smoke(150,34,34,.3,16,(120,50,26),(40,22,28),9,.8); r=rnd(4)
    for _ in range(46): a=r.rand()*math.pi; d=20+r.rand()*36; x,y=int(150+math.cos(a)*d*1.4),int(50-math.sin(a)*d*.9); (0<=x<W and 0<=y<H) and p.a.__setitem__((y,x),(255,210,120))
    for x in range(0,112,3): p.rect(x,64+(x//3)%2,x+2,65+(x//3)%2,(18,12,16))
    for x in (6,30,54,78,102): p.rect(x,56,x+2,70,(18,12,16))
    p.man(60,73,(14,9,14),-1); p.man(44,74,(14,9,14),-1); p.man(28,75,(14,9,14),0); return p.save(2)
def three():
    p=Pic((14,22,40),(26,48,70),(70,92,96),(150,140,104)); p.stars(24,21,26); p.hills(48,6,23,(38,62,72)); l=p.hills(56,4,24,(28,46,50)); p.trees(l,40,25,(20,36,38),13); p.ground(65,(58,60,42),26)
    for x in (62,178): p.rect(x,30,x+3,72,(46,34,24))
    r=rnd(27)
    for x in range(56,186):
        y=30+math.sin((x-56)/130*math.pi)*5
        for j in range(3): r.rand()<.72 and p.rect(x,y+j,x+1,y+j+1,((62,80,44),(82,96,54),(44,58,34))[r.randint(3)])
        if x%7==0:
            for j in range(3,3+r.randint(3,9)): r.rand()<.6 and p.rect(x,y+j,x+1,y+j+1,(58,74,42))
    p.put("btr82",120,73,(1,1,.95)); p.glow(83,62,34,(120,110,60),.7); p.man(204,72,(14,20,20),-1); p.man(38,73,(120,110,80),1,(190,150,120)); return p.save(3)
def four():
    p=Pic((46,86,130),(96,140,170),(196,180,160),(250,206,140)); p.disc(52,50,9,(255,240,190)); p.glow(52,50,60,(120,80,30),.9); p.hills(54,7,31,(110,126,140),3); p.hills(62,5,32,(74,96,100)); l=p.hills(70,3,33,(44,64,56)); p.trees(l,46,34,(32,50,44),8)
    for x,y in((174,66),(186,67),(198,66)): p.rect(x-4,y-3,x+5,y+2,(96,92,60)); p.rect(x-2,y-6,x+3,y-3,(120,114,74))
    p.put("quad",118,40,(.9,.95,1),size=62)
    c=(120,255,190)
    for sx,sy in((166,54),(207,54),(166,71),(207,71)): dx=1 if sx<180 else -1; dy=1 if sy<60 else -1; p.rect(min(sx,sx+dx*6),sy,max(sx,sx+dx*6)+1,sy+1,c); p.rect(sx,min(sy,sy+dy*5),sx+1,max(sy,sy+dy*5)+1,c)
    p.rect(184,62,190,63,c); p.rect(187,59,188,66,c); return p.save(4)
def five():
    p=Pic((8,14,18),(14,28,30),(26,44,40),(48,62,48)); p.stars(40,41); p.hills(50,5,42,(14,28,28)); p.ground(66,(34,38,26),43); p.glow(120,56,60,(170,120,50),1.0,1.1)
    for i in range(34): w=30+i*1.55; p.rect(120-w,24+i*1.3,120+w,26+i*1.3,(74-i*.5,82-i*.6,52) if i%5 else (54,62,38))
    p.rect(66,58,175,72,(62,70,44)); p.rect(96,42,145,72,(250,196,104)); p.rect(98,44,143,72,(222,160,76)); p.rect(100,60,141,63,(96,64,38)); p.rect(102,63,104,72,(80,52,32)); p.rect(137,63,139,72,(80,52,32)); p.rect(119,42,121,47,(60,44,28)); p.disc(120,49,3,(255,250,214)); p.rect(108,57,118,60,(224,214,180)); p.rect(124,56,130,60,(70,110,96))
    x,y=130,60; c=(24,22,26); p.rect(x-5,y-12,x+6,y,c); p.rect(x-3,y-19,x+4,y-12,(30,26,28)); p.rect(x-5,y-21,x+6,y-18,(16,16,20)); p.rect(x-4,y-23,x+5,y-21,(16,16,20)); p.rect(x-1,y-22,x+2,y-20,(214,60,44)); p.rect(x-6,y-12,x-3,y-10,(222,176,70)); p.rect(x+4,y-12,x+7,y-10,(222,176,70))
    p.man(74,74,(10,12,12),-1); p.man(186,73,(10,12,12),1); p.rect(206,30,208,72,(40,36,28)); p.rect(208,30,226,41,(176,34,30)); p.rect(208,34,226,36,(24,18,20)); return p.save(5)
def six():
    p=Pic((40,16,22),(110,36,34),(206,84,44),(252,176,84)); p.disc(196,44,12,(255,226,150)); p.glow(196,44,70,(110,50,10),.9); p.hills(56,5,51,(110,44,38)); p.hills(64,4,52,(64,28,30)); y=70-30*np.exp(-((np.arange(W)-104)/46.)**2); m=YY>=np.round(y)[None,:]; p.a[m]=(34,18,22); r=rnd(53)
    for i in range(9): x=80+i*6; q=int(70-30*math.exp(-((x-104)/46.)**2)); p.rect(x-3,q-4,x+3,q-1,(66,48,34)); p.rect(x-2,q-4,x+2,q-3,(96,70,46))
    p.rect(104,12,106,42,(20,12,16)); 
    for i in range(20): p.rect(106+i,13+round(math.sin(i*.55)*1.3),107+i,24+round(math.sin(i*.55)*1.3),(236,182,60) if i%7<5 else (30,24,26))
    p.man(92,37,(14,8,12),1); p.man(117,37,(14,8,12),1); p.man(83,41,(14,8,12),-1)
    for i,(x,g) in enumerate(((150,-1),(163,-1),(178,-1),(196,-1),(214,-1),(30,1),(14,1),(48,1))): q=int(70-30*math.exp(-((x-104)/46.)**2)); p.man(x,q+2,(20,8,12),g)
    for x,q in((158,58),(40,60),(186,66)): p.disc(x,q-6,3,(255,214,110)); p.trail(x,q-6,x+(-24 if x>104 else 24),q-22,(255,210,120),.6,.7)
    return p.save(6)
def seven():
    p=Pic((6,10,28),(12,22,52),(26,40,78),(52,62,96)); p.stars(90,61); p.hills(56,5,63,(16,24,44)); l=p.hills(63,3,64,(11,17,32)); p.trees(l,26,65,(8,12,24),9); p.ground(69,(26,32,30),66)
    for i,(x,y) in enumerate(((150,14),(172,24),(192,10),(212,20),(230,34))): p.put("geran",x,y+4,(.75,.78,.9),flip=False); p.glow(x+8,y,7,(200,120,60),.6)
    p.trail(74,46,146,16,(214,222,240),1.2,.8,-3); p.trail(76,48,170,30,(214,222,240),1.1,.75,4); p.disc(150,14,8,(255,190,80)); p.disc(148,13,4,(255,246,210)); p.glow(150,14,34,(255,150,60),.9); p.fire(150,22,12,8,67); p.glow(76,48,26,(210,170,110),.9); p.put("smd",56,76,(.78,.86,1.0),flip=True); p.man(98,75,(8,10,18),0); return p.save(7)
def eight():
    p=Pic((62,96,120),(120,140,140),(214,176,130),(250,196,120)); p.glow(186,50,80,(150,70,20),.8); p.hills(54,7,71,(124,118,112)); p.hills(62,4,72,(92,86,74)); p.ground(68,(96,82,56),73)
    p.put("grad",188,75,(.72,.62,.55),size=52); p.put("grad",146,72,(.62,.54,.5),size=40,flip=True); p.disc(218,58,12,(255,206,110)); p.disc(214,55,7,(255,246,206)); p.disc(226,62,7,(244,130,46)); p.smoke(219,48,40,-.25,74,(70,50,40),(110,96,88),7,.8); p.fire(188,60,14,12,75)
    for x,y in((40,26),(84,18),(98,40)): p.trail(x-60,y-16,x-10,y-3,(236,236,232),1.1,.75); p.put("kh",x,y+5,(1.05,1,.95),turn=-14,flip=True); p.glow(x-13,y-3,8,(255,170,70),.9)
    return p.save(8)
def nine():
    p=Pic((8,12,32),(20,36,72),(74,84,120),(214,140,110)); p.stars(80,81,40); p.hills(60,4,82,(24,32,54)); p.ground(68,(40,42,46),83); p.glow(118,70,90,(255,150,60),.9,1.5); p.rect(70,69,170,72,(96,98,104)); p.rect(74,72,166,76,(66,68,74)); 
    for y in range(8,69,6): p.rect(146,y,149,y+6,(200,60,48) if (y//6)%2 else (214,214,214)); p.rect(156,y,159,y+6,(200,60,48) if (y//6)%2 else (214,214,214)); p.trail(148,y,157,y+6,(150,150,156),.4,.9)
    for y in (16,34,50): p.rect(128,y,146,y+2,(150,152,158)); p.rect(126,y-1,129,y+3,(220,170,60))
    p.put("rocket",118,69,(1.05,1.02,1)); p.fire(118,74,18,9,84); p.smoke(100,74,14,-2.4,85,(236,206,180),(180,170,176),7,.85); p.smoke(136,74,14,2.6,86,(236,206,180),(180,170,176),7,.85); p.smoke(78,75,8,-3.4,87,(210,190,180),(150,146,160),6,.7); p.smoke(162,75,8,3.4,88,(210,190,180),(150,146,160),6,.7); p.man(26,74,(10,12,20),0); p.man(35,74,(10,12,20),0); p.man(205,74,(10,12,20),0); return p.save(9)
def ten():
    p=Pic((12,4,10),(40,8,16),(96,18,22),(170,46,34)); p.stars(50,91,40,(255,200,180)); p.disc(120,34,27,(226,70,50)); p.disc(120,34,23,(244,110,70)); p.glow(120,34,84,(120,20,10),.9); p.hills(60,4,92,(44,10,16)); p.ground(67,(28,12,16),93); p.rect(100,6,140,70,(16,12,18)); p.rect(100,6,107,70,(34,24,32)); p.rect(98,4,142,7,(24,18,26)); x=126
    r=rnd(94)
    for y in range(10,68): x=min(134,max(118,x+r.randint(-1,2))); p.rect(x,y,x+2,y+1,(255,96,60)); (y%9==4) and p.trail(x,y,x+(-9 if y%2 else 7),y+5,(236,60,40),.5,.9)
    p.glow(126,40,30,(190,40,20),.6)
    for i in range(4): p.pin(109,16+i*8,113,21+i*8,((86,196,255),(120,232,130),(250,200,80),(196,120,255))[i]); p.glow(111,18+i*8,7,((40,90,120),(50,110,60),(120,90,30),(90,50,120))[i],.9)                    # above the words of the title
    for x,g in((60,0),(72,1),(84,0),(158,0),(170,-1),(182,0)): p.man(x,75,(8,4,8),g)
    p.man(121,76,(8,4,8),0,(232,234,240)); return p.save(10)
if __name__=="__main__":
    ims=[f() for f in (one,two,three,four,five,six,seven,eight,nine,ten)]
    if len(sys.argv)>1:
        S=Image.new("RGB",(2*964,5*324))
        for i,m in enumerate(ims): S.paste(m.resize((960,320),0),((i%2)*964,(i//2)*324))
        S.save(sys.argv[1])
