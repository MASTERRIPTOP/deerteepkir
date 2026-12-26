# -*- coding: utf-8 -*-
"""Paints the one texture all cabins share: materials, switch panels, instrument faces, screens and the letters the screens write with."""
import math,os,json
import numpy as np
from PIL import Image,ImageDraw,ImageFont,ImageFilter
H=os.path.dirname(os.path.abspath(__file__)); A=os.path.normpath(os.path.join(H,"..","src","main","resources","assets","monolith_f35b"))
N,NH=2080,2112; R={}; ITEMS={}; TILES={}
FB="/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed-Bold.ttf"
if not os.path.exists(FB): FB="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
font=lambda s:ImageFont.truetype(FB,s)
def noise(w,h,seed,octs=(4,8,16,32,64)):
    r=np.random.default_rng(seed); o=np.zeros((h,w),np.float32)
    for k in octs:
        a=r.normal(size=(k,k)).astype(np.float32); a=np.concatenate([a,a[:1]],0); a=np.concatenate([a,a[:,:1]],1)
        y=np.arange(h)*k/h; x=np.arange(w)*k/w; yi,xi=y.astype(int),x.astype(int); fy,fx=(y-yi)[:,None],(x-xi)[None]; fy,fx=fy*fy*(3-2*fy),fx*fx*(3-2*fx)
        o+=(a[yi][:,xi]*(1-fy)*(1-fx)+a[yi][:,xi+1]*(1-fy)*fx+a[yi+1][:,xi]*fy*(1-fx)+a[yi+1][:,xi+1]*fy*fx)/math.sqrt(len(octs))
    return o
PX=32                                                     # pixels on a side of a tile: the cabins are painted in the manner of the game, only what has to be read stays sharp
def tile(name,c,seed,rough=.05,wear=0.,wearc=(150,150,146),fine=.03,f=None,s=256):
    r=np.random.default_rng(seed+900); n=noise(s,s,seed); g=np.ones((s,s,1))*np.array(c,float); g*=(1+rough*n+fine*r.normal(size=(s,s)))[...,None]
    if wear>0:                                            # paint gone at random scratches, brightest where hands and boots pass
        m=noise(s,s,seed+5,(8,16,32,64)); k=np.clip((m-2.05+wear)*3,0,1)[...,None]; g=g*(1-k)+np.array(wearc)*k
        im=Image.new("L",(s,s)); d=ImageDraw.Draw(im)
        for _ in range(int(90*wear)): x,y,a,l=r.uniform(0,s),r.uniform(0,s),r.uniform(0,6.28),r.uniform(5,40); d.line((x,y,x+math.cos(a)*l,y+math.sin(a)*l),fill=int(r.uniform(20,80)))
        q=np.array(im)[...,None]/255.; g=g*(1-q)+np.array(wearc)*q
    if f is not None: g=f(g,s)
    k=s//PX; q=np.clip(g,0,255).reshape(PX,k,PX,k,3).mean((1,3)); m=q.mean((0,1)); q=(m+(q-m)*1.35)*(1+(r.random((PX,PX,1))-.5)*.11); q=(np.floor(q/7)+.5)*7; g=np.repeat(np.repeat(q,k,0),k,1)
    TILES[name]=Image.fromarray(np.clip(g,0,255).astype(np.uint8)).convert("RGBA")
XY=np.meshgrid(np.arange(256),np.arange(256))
def weave(g,s):
    X,Y=XY; return g*(1+.13*np.sin(X*math.pi/2)*np.cos(Y*math.pi/4)+.10*np.sin((X+Y)*math.pi/4))[...,None]
def quiltf(g,s):
    X,Y=XY; a=((X+Y)%64)/64.; b=((X-Y)%64)/64.; e=np.minimum(np.minimum(a,1-a),np.minimum(b,1-b)); h=np.clip(e*5,0,1)**.6; g=g*(.62+.42*h)[...,None]; st=(e<.02)&(((X)%6)<3); return np.where(st[...,None],g*1.7,g)
def plate(g,s):
    X,Y=XY; o=np.zeros((256,256))
    for k,(dx,dy) in enumerate(((0,0),(16,16))):
        u=((X+dx)%32)-16; v=((Y+dy)%32)-16; a=math.radians(45 if k==0 else -45); p=u*math.cos(a)+v*math.sin(a); q=-u*math.sin(a)+v*math.cos(a); d=np.sqrt((p/9.)**2+(q/2.7)**2); o=np.maximum(o,np.clip(1.4-d,0,1)*(1+.6*np.sign(-q)*(d>.55)))
    return g*(.86+.42*o)[...,None]
def ribs(g,s):
    X,Y=XY; v=((Y%32)/32.); return g*(.80+.30*np.sin(v*math.pi))[...,None]
def webbing(g,s):
    X,Y=XY; return g*(1+.16*np.sign(np.sin((X+Y*.5)*math.pi/3))*np.abs(np.sin(Y*math.pi/3)))[...,None]
def grip(g,s):
    X,Y=XY; return g*(.82+.35*((X%8<5)&(Y%8<5)))[...,None]
def leather(g,s):
    n=noise(256,256,77,(32,64)); return g*(1+.10*np.abs(n))[...,None]
def hazardf(g,s):
    X,Y=XY; m=((X+Y)%64)<32; return np.where(m[...,None],g,np.array((26,26,26.)))
def rivet(step):
    def f(g,s):
        X,Y=XY; u=((X+step//2)%step)-step//2; v=((Y+step//2)%step)-step//2; d=np.hypot(u,v); return g*(1-.30*((d<3.2)&(d>2.1))+.14*(d<=2.1))[...,None]
    return f
def materials():
    tile("grey",(98,104,108),1,.04,.25); tile("black",(33,35,37),2,.05,.18,(70,72,72),.05,leather); tile("dark",(50,53,56),3,.05,.35,(108,108,106)); tile("turq",(72,128,124),4,.05,.35,(150,160,152),.025)
    tile("fabric",(82,88,62),5,.07,0,f=weave); tile("leather",(38,36,35),6,.08,.10,(88,80,72),.03,leather); tile("strap",(112,106,78),7,.05,0,f=webbing); tile("metal",(140,144,146),8,.06,.5,(196,198,198),.04)
    tile("rubber",(29,29,30),9,.05,0,fine=.05,f=ribs); tile("floor",(70,73,74),10,.06,.5,(140,140,136),.03,plate); tile("quilt",(92,98,86),11,.05,0,f=quiltf); tile("olive",(84,92,64),12,.05,.4,(140,142,130))
    tile("sand",(172,150,108),13,.04,.3,(120,110,92)); tile("skin",(118,124,126),14,.04,.4,(176,178,176),f=rivet(42)); tile("turqr",(68,122,118),15,.05,.4,(150,160,152),f=rivet(42)); tile("oliver",(80,88,62),16,.05,.4,(140,142,130),f=rivet(42))
    tile("orange",(214,98,32),17,.05,.2); tile("red",(170,32,26),18,.05,.2); tile("yellow",(214,172,38),19,.05,.2); tile("hazard",(214,172,38),20,.05,0,f=hazardf)
    tile("white",(206,206,198),21,.04,.2,(120,120,116)); tile("gripr",(36,37,39),22,.04,0,f=grip); tile("tanseat",(126,112,84),23,.07,0,f=weave); tile("helmet",(92,98,78),24,.05,.25,(140,140,128)); tile("helmetg",(150,154,156),25,.04,.25,(96,98,100)); tile("tanker",(40,38,37),26,.08,.12,(82,74,66),.04,leather); tile("greym",(150,154,154),27,.03,.2,(100,102,104)); tile("suit",(74,82,58),28,.06,0,f=weave)
# ------------------------------------------------------------------ panels
S=3                                                       # everything finely drawn is drawn three times as large first
W,HH=256,192
class Pan:
    def __init__(p,name,bg,title,w=W,h=HH,ink=(222,224,216)):
        p.n,p.w,p.h,p.ink=name,w,h,ink; base=noise(w*S//2,h*S//2,abs(hash(title))%997+3); g=np.ones((h*S//2,w*S//2,1))*np.array(bg,float)*(1+.05*base[...,None]); p.im=Image.fromarray(np.clip(g,0,255).astype(np.uint8)).resize((w*S,h*S),Image.BILINEAR); p.d=ImageDraw.Draw(p.im); p.it=[]
        e=tuple(int(c*.55) for c in bg); l=tuple(min(255,int(c*1.35)) for c in bg); p.d.rectangle((0,0,w*S-1,h*S-1),outline=e,width=2*S); p.d.line((2*S,2*S,(w-2)*S,2*S),fill=l,width=S); p.d.line((2*S,2*S,2*S,(h-2)*S),fill=l,width=S)
        for x in (9,w-9):
            for y in (9,h-9): p.screw(x,y)
        if title: p.text(w/2,11,title,12)
    def screw(p,x,y,r=4.2):
        p.c(x,y,r+.8,(24,25,26)); p.c(x,y,r,(128,130,130)); a=math.radians((x*37+y*17)%180); p.d.line(((x-math.cos(a)*r*.8)*S,(y-math.sin(a)*r*.8)*S,(x+math.cos(a)*r*.8)*S,(y+math.sin(a)*r*.8)*S),fill=(40,40,40),width=S)
    def c(p,x,y,r,col,out=None): p.d.ellipse(((x-r)*S,(y-r)*S,(x+r)*S,(y+r)*S),fill=col,outline=out,width=S)
    def r(p,x0,y0,x1,y1,col=None,out=None,w=1,rad=0): p.d.rounded_rectangle((x0*S,y0*S,x1*S,y1*S),rad*S,fill=col,outline=out,width=w*S)
    def text(p,x,y,t,s=9,col=None,an="mm"): p.d.text((x*S,y*S),t,fill=col or p.ink,font=font(int(s*S)),anchor=an)
    def line(p,*q,col=None,w=1): p.d.line([v*S for v in q],fill=col or p.ink,width=w*S)
    def toggle(p,x,y,t="",g=False):
        p.c(x,y,6.5,(60,62,63)); p.c(x,y,5,(150,152,150)); p.c(x,y,2.8,(40,41,42)); p.it.append(["guard" if g else "toggle",x/p.w,y/p.h,6/p.w]); 
        if t: p.text(x,y-15,t,8)
    def knob(p,x,y,r,t="",marks=9):
        for k in range(marks): a=math.radians(-225+270*k/(marks-1)); p.line(x+math.cos(a)*(r+2),y+math.sin(a)*(r+2),x+math.cos(a)*(r+6),y+math.sin(a)*(r+6))
        p.c(x,y,r,(28,29,30)); p.it.append(["knob",x/p.w,y/p.h,r/p.w]); 
        if t: p.text(x,y+r+12,t,8)
    def button(p,x,y,w,h,t="",col=(52,54,56),tc=None): p.r(x-w/2,y-h/2,x+w/2,y+h/2,(18,18,19),rad=1); p.r(x-w/2+1,y-h/2+1,x+w/2-1,y+h/2-1,col,rad=1); p.text(x,y,t,min(9,h*.62),tc); p.it.append(["button",x/p.w,y/p.h,w/p.w,h/p.h])
    def window(p,x0,y0,x1,y1,t,col=(255,150,40)): p.r(x0,y0,x1,y1,(12,12,12),(90,92,92)); p.text((x0+x1)/2,(y0+y1)/2,t,(y1-y0)*.72,col)
    def done(p): R[p.n]=p.im.resize((p.w,p.h),Image.LANCZOS).convert("RGBA"); ITEMS[p.n]=p.it
def panels():
    L={"ru":dict(bg=(66,112,110),el=("ЭЛЕКТРО",["АКК","ГЕН 1","ГЕН 2","ВСУ","ПТ","ПО","РЕЗ","СЕТЬ"]),ra=("Р-863 УКВ","ГРОМК","ПШ"),li=("ОСВЕЩЕНИЕ",["ПРИБ","ПУЛЬТ","АНО","ФАРА","СТРОЙ","МАЯК"]),we=("СУО",["ГЛАВН","ПУСК","РС","АВАР"],["НР","ПТУР","ПУ","ППУ"]),fu=("ТОПЛИВО",["НАС 1","НАС 2","ПЕРЕК","СЛИВ"],"КГ"),wa=["ПОЖАР","МАСЛО","ГИДР 1","ГИДР 2","ТОПЛ","РЕДУКТ","СТРУЖ","ЛЬДЫ","ГЕН 1","ГЕН 2","АКК","ШАССИ","ВИБР","САУ","РЭБ","ОТКАЗ","КИСЛ","ЗАХВАТ"],br="АЗС",cd=("ПВИ-800","ВВОД"),ox=("КИСЛОРОД",["ПОДАЧА","СМЕСЬ"])),
       "en":dict(bg=(78,83,87),el=("ELEC PWR",["BATT","GEN 1","GEN 2","APU","DC","AC","EMER","BUS"]),ra=("UHF ARC-164","VOL","SQL"),li=("LIGHTING",["INST","CNSL","NAV","LDG","FORM","A-COL"]),we=("ARMAMENT",["MASTER","LASER","ECM","JETT"],["GUN","AGM","BOMB","AIM"]),fu=("FUEL QTY",["BST 1","BST 2","XFEED","DUMP"],"LBS"),wa=["FIRE","OIL PR","HYD 1","HYD 2","FUEL","XMSN","CHIP","ICE","GEN 1","GEN 2","BATT","GEAR","VIB","FCS","ECM","CANOPY","OXY","LOCK"],br="CB PANEL",cd=("CDU","ENT"),ox=("OXYGEN",["SUPPLY","DILUTER"]))}
    L["rg"]=dict(L["ru"],bg=(84,90,95))
    for l,q in L.items():
        bg=q["bg"]
        p=Pan("elec_"+l,bg,q["el"][0])
        for i,t in enumerate(q["el"][1]): p.toggle(38+i%4*60,68+i//4*74,t)
        p.line(10,96,246,96); p.done()
        p=Pan("radio_"+l,(44,46,48),q["ra"][0]); p.window(56,26,200,56,"243.000"); p.knob(38,100,15,q["ra"][1]); p.knob(218,100,15,q["ra"][2])
        for i in range(4): p.knob(84+i*30,96,10,"",5)
        for i,t in enumerate(("T/R","ADF","GD","TN")): p.button(46+i*55,158,42,20,t)
        p.done()
        p=Pan("lights_"+l,bg,q["li"][0])
        for i,t in enumerate(q["li"][1]): p.knob(46+i%3*82,56+i//3*78,15,t)
        p.done()
        p=Pan("arms_"+l,(52,55,57),q["we"][0]); p.r(8,24,248,84,None,(200,60,40),2)
        for i,t in enumerate(q["we"][1]): p.toggle(38+i*60,64,t,True)
        for i,t in enumerate(q["we"][2]): p.button(38+i*60,112,48,24,t,(30,64,40),(150,240,160))
        p.knob(70,154,13,"",7); p.knob(186,154,13,"",7); p.window(106,144,150,166,"888",(120,255,140)); p.done()
        p=Pan("fuel_"+l,bg,q["fu"][0]); p.c(76,92,46,(14,15,16),(140,142,140))
        for k in range(11): a=math.radians(-225+27*k); p.line(76+math.cos(a)*36,92+math.sin(a)*36,76+math.cos(a)*43,92+math.sin(a)*43,w=2)
        p.text(76,112,q["fu"][2],10); p.line(76,92,76+30*math.cos(-.5),92+30*math.sin(-.5),w=3); p.c(76,92,5,(80,82,82))
        for i,t in enumerate(q["fu"][1]): p.toggle(156+i%2*56,66+i//2*66,t)
        p.done()
        p=Pan("warn_"+l,(36,38,40),"",256,160)
        cols=[(92,20,16)]*2+[(96,72,16)]*12+[(22,70,34)]*4
        for i,t in enumerate(q["wa"]): x,y=46+i%3*82,24+i//3*23; p.r(x-37,y-9.5,x+37,y+9.5,cols[i],(12,12,12)); p.text(x,y,t,10,tuple(min(255,int(c*2.1+30)) for c in cols[i]))
        p.it=[]; p.done()
        p=Pan("cb_"+l,(58,61,63),q["br"])
        for j in range(5):
            p.line(14,46+j*30,242,46+j*30,col=(110,112,110))
            for i in range(9): x,y=26+i*25.5,42+j*30; p.c(x,y,7,(150,150,146)); p.c(x,y,5.2,(22,22,23)); p.text(x,y,str([5,10,2,15,5,20,3][(i*3+j)%7]),6.5); 
        p.it=[["cb",(26+i*25.5)/256,(42+j*30)/192,5/256] for j in range(5) for i in range(9)]; p.done()
        p=Pan("cdu_"+l,(46,49,51),""); p.r(20,8,236,84,(6,20,12),(100,102,102)); 
        for i,t in enumerate((q["cd"][0],"N 48 35.7","E 038 00.1","WPT 04  12.6")): p.text(28,18+i*17,t,12,(90,255,130),"lm")
        for i,t in enumerate("123456789<0>"): p.button(40+i%3*28,102+i//3*21,22,16,t)
        for i,t in enumerate(("NAV","COM","FPL","TGT","MSN","CLR","MENU",q["cd"][1])): p.button(148+i%2*52,102+i//2*21,44,16,t)
        p.done()
        p=Pan("oxy_"+l,bg,q["ox"][0]); p.c(70,96,40,(14,15,16),(140,142,140)); p.text(70,118,"100%",10); p.line(70,96,44,78,w=3)
        for k in range(9): a=math.radians(-225+33*k); p.line(70+math.cos(a)*30,96+math.sin(a)*30,70+math.cos(a)*37,96+math.sin(a)*37,w=2)
        p.toggle(160,70,q["ox"][1][0]); p.toggle(214,70,q["ox"][1][1]); p.knob(188,132,17); p.done()
    for k in ("radio","arms","warn","cb","cdu"): R.pop(k+"_rg"); ITEMS.pop(k+"_rg")
    # screens' frame with keys all round; the picture goes on top of the middle
    p=Pan("bezel",(34,36,38),"",256,256); p.r(30,26,226,222,(4,8,8),(12,12,12),2)
    for k in range(5): 
        for x in (14,242): p.button(x,56+k*34,18,18)
        for y in (12,244): p.button(60+k*34,y,20,15)
    p.done()
    p=Pan("plate",(40,42,44),"",256,128); p.done(); ITEMS["plate"]=[]
    p=Pan("radar_ctl",(58,60,58),"BOEING"[:0]+"RADAR CTL")
    for i in range(3): p.knob(50+i*78,66,18,("GAIN","RANGE","TILT")[i])
    for i in range(4): p.button(42+i*58,144,46,24,("STBY","SRCH","TRK","TEST")[i],(64,60,30),(255,220,110))
    p.done()
    p=Pan("fire_ctl",(62,66,52),"FIRE CONTROL"); p.r(16,24,150,110,(6,20,12),(100,102,102))
    for i,t in enumerate(("MSN  READY","RKT  6/6","AZ   -002.4","EL   +34.8")): p.text(24,36+i*18,t,11,(90,255,130),"lm")
    for i,t in enumerate("123456789"): p.button(172+i%3*27,38+i//3*24,22,18,t)
    p.toggle(40,154,"ARM",True); p.toggle(86,154,"SAFE"); p.button(196,148,76,40,"FIRE",(150,24,18),(255,230,220)); p.done()
    p=Pan("truck_ru",(40,42,44),"",256,96)
    for i in range(6): p.button(28+i*40,30,32,26,("ФАРЫ","ПЕЧЬ","ДВО","БЛОК","ТУМАН","АВАР")[i],(28,29,30) if i<5 else (130,22,18))
    for i in range(3): p.knob(48+i*80,70,13)
    p.done()
    p=Pan("truck_en",(40,42,44),"",256,96)
    for i in range(6): p.button(28+i*40,30,32,26,("LAMP","HEAT","A/C","DIFF","FOG","HAZ")[i],(28,29,30) if i<5 else (130,22,18))
    for i in range(3): p.knob(48+i*80,70,13)
    p.done()
def gauge(name,lab,mk,n0=0,n1=1,arc=(-225,45),ticks=5,col=(236,238,230),bg=(15,16,17),band=()):
    s=128*S; im=Image.new("RGBA",(s,s)); d=ImageDraw.Draw(im); c=s/2
    d.ellipse((2,2,s-2,s-2),fill=(62,64,66)); d.ellipse((9*S,9*S,s-9*S,s-9*S),fill=(24,25,26)); d.ellipse((12*S,12*S,s-12*S,s-12*S),fill=bg)
    for a,b,k in band: d.arc((15*S,15*S,s-15*S,s-15*S),arc[0]+(arc[1]-arc[0])*a,arc[0]+(arc[1]-arc[0])*b,fill=k,width=4*S)
    M=len(mk)-1 if arc[1]-arc[0]<359 else len(mk)
    for k in range(M*ticks+1):
        a=math.radians(arc[0]+(arc[1]-arc[0])*k/(M*ticks)); big=k%ticks==0; r0=(40 if big else 44)*S; d.line((c+math.cos(a)*r0,c+math.sin(a)*r0,c+math.cos(a)*50*S,c+math.sin(a)*50*S),fill=col,width=(2 if big else 1)*S)
    for k,t in enumerate(mk): a=math.radians(arc[0]+(arc[1]-arc[0])*k/M); d.text((c+math.cos(a)*31*S,c+math.sin(a)*31*S),str(t),fill=col,font=font(12*S),anchor="mm")
    d.text((c,c+19*S),lab,fill=(190,192,186),font=font(9*S),anchor="mm"); R["g_"+name]=im.resize((128,128),Image.LANCZOS)
def gauges():
    G,Y,X=(40,170,70),(220,180,40),(200,40,30)
    gauge("spd","KM/H",[0,1,2,3,4],band=((.1,.7,G),(.7,.88,Y),(.88,1,X))); gauge("alt","M x100",list(range(10)),arc=(-90,270)); gauge("vs","M/S",[-20,-10,0,10,20],arc=(-360,0) if 0 else (-300,-60) if 0 else (45,315))
    gauge("rpm","RPM %",[0,2,4,6,8,10,11],band=((.72,.93,G),(.93,1,X))); gauge("temp","T°C",[0,2,4,6,8,9],band=((.3,.75,G),(.75,.9,Y),(.9,1,X))); gauge("fuel","FUEL",["E","1/2","F"],arc=(-210,30),band=((0,.12,X),(.12,.25,Y)))
    gauge("oil","OIL",[0,2,4,6,8],band=((.25,.75,G),(.9,1,X))); gauge("g","G",[-2,0,2,4,6,8,9]); gauge("clock","",[12,1,2,3,4,5,6,7,8,9,10,11],arc=(-90,270)); gauge("torq","TORQ %",[0,2,4,6,8,10,12],band=((.2,.8,G),(.8,.9,Y),(.9,1,X)))
    gauge("mach","MACH",[0,".5",1,"1.5",2,"2.5"],band=((.92,1,X),)); gauge("volt","V",[0,10,20,30],band=((.75,.95,G),)); gauge("kmh","km/h",[0,20,40,60,80,100,120]); gauge("trpm","x100",[0,5,10,15,20,25,30],band=((.4,.72,G),(.85,1,X))); gauge("air","BAR",[0,2,4,6,8,10],band=((0,.5,X),(.6,.9,G)))
def screens():
    # attitude: 5.6 pixels to a degree, sky above
    w,h=256,1024; im=Image.new("RGB",(w*2,h*2)); d=ImageDraw.Draw(im); g=np.zeros((h*2,w*2,3),np.uint8); y=np.arange(h*2)[:,None]; k=np.clip(np.abs(y-h)/h,0,1)
    g[:]=np.where((y<h)[...,None],np.stack([30+20*(1-k),92+60*(1-k),190+30*(1-k)],-1),np.stack([112-40*k,70-26*k,30-12*k],-1)); im=Image.fromarray(g); d=ImageDraw.Draw(im); d.line((0,h,w*2,h),fill=(250,250,250),width=5)
    for a in range(-90,91,5):
        if a==0: continue
        yy=h-a*5.6*2; l=92 if a%10==0 else 46
        if a>0: d.line((w-l,yy,w-30,yy),fill=(250,250,250),width=4); d.line((w+30,yy,w+l,yy),fill=(250,250,250),width=4)
        else:
            for q in range(30,l,24): d.line((w-q-14,yy,w-q,yy),fill=(250,250,250),width=4); d.line((w+q,yy,w+q+14,yy),fill=(250,250,250),width=4)
        if a%10==0:
            for sg in (-1,1): d.text((w+sg*(l+26),yy),str(abs(a)),fill=(250,250,250),font=font(30),anchor="mm")
    R["adi"]=im.resize((w,h),Image.LANCZOS).convert("RGBA")
    def cl(s,bg=(0,0,0,0)): i=Image.new("RGBA",(s*S,s*S),bg); return i,ImageDraw.Draw(i),s*S
    # compass card and everything that lies over a moving picture; clear outside
    i,d,s=cl(256); c=s/2; d.ellipse((6*S,6*S,s-6*S,s-6*S),fill=(6,12,14,255),outline=(220,230,230,255),width=2*S)
    for k in range(72):
        a=math.radians(k*5-90); r0=(106 if k%2==0 else 112)*S; d.line((c+math.cos(a)*r0,c+math.sin(a)*r0,c+math.cos(a)*120*S,c+math.sin(a)*120*S),fill=(230,240,240,255),width=2*S)
        if k%6==0:
            t={0:"N",18:"E",36:"S",54:"W"}.get(k,str(k//2)); q=Image.new("RGBA",(60*S,40*S)); ImageDraw.Draw(q).text((30*S,20*S),t,fill=(255,200,60,255) if t in "NESW" else (230,240,240,255),font=font(19*S),anchor="mm"); q=q.rotate(-k*5,expand=True,resample=Image.BICUBIC); i.alpha_composite(q,(int(c+math.cos(a)*88*S-q.width/2),int(c+math.sin(a)*88*S-q.height/2)))
    for r in (30,60): d.ellipse((c-r*S,c-r*S,c+r*S,c+r*S),outline=(60,110,80,255),width=S)
    R["rose"]=i.resize((256,256),Image.LANCZOS)
    i,d,s=cl(128); c=s/2; y=(255,210,50,255); d.line((c-46*S,c,c-18*S,c),fill=y,width=5*S); d.line((c-18*S,c,c-18*S,c+9*S),fill=y,width=5*S); d.line((c+46*S,c,c+18*S,c),fill=y,width=5*S); d.line((c+18*S,c,c+18*S,c+9*S),fill=y,width=5*S); d.rectangle((c-3*S,c-3*S,c+3*S,c+3*S),fill=y)
    for a in (-60,-45,-30,-20,-10,0,10,20,30,45,60): q=math.radians(a-90); d.line((c+math.cos(q)*56*S,c+math.sin(q)*56*S,c+math.cos(q)*(63 if a%30==0 else 60)*S,c+math.sin(q)*(63 if a%30==0 else 60)*S),fill=(250,250,250,255),width=2*S)
    R["wings"]=i.resize((128,128),Image.LANCZOS)
    i,d,s=cl(64); c=s/2; w=(240,245,245,255); d.polygon([(c,4*S),(c+4*S,14*S),(c+4*S,26*S),(c+28*S,40*S),(c+28*S,45*S),(c+4*S,38*S),(c+3*S,52*S),(c+11*S,58*S),(c+11*S,61*S),(c-11*S,61*S),(c-11*S,58*S),(c-3*S,52*S),(c-4*S,38*S),(c-28*S,45*S),(c-28*S,40*S),(c-4*S,26*S),(c-4*S,14*S)],fill=w); R["plane"]=i.resize((64,64),Image.LANCZOS)
    i,d,s=cl(256,(3,14,8,255)); c=s/2; gr=(40,150,70,255)
    for r in (30,60,90,120): d.ellipse((c-r*S,c-r*S,c+r*S,c+r*S),outline=gr,width=int(1.6*S))
    for a in range(0,180,30): q=math.radians(a); d.line((c-math.cos(q)*120*S,c-math.sin(q)*120*S,c+math.cos(q)*120*S,c+math.sin(q)*120*S),fill=(24,86,44,255),width=S)
    R["scope"]=i.resize((256,256),Image.LANCZOS)
    n=256; Y,X=np.mgrid[0:n,0:n]-n/2+.5; a=np.arctan2(-X,-Y)%(2*math.pi); r=np.hypot(X,Y); k=np.clip(1-a/.62,0,1)*(r<n*.468); im=np.zeros((n,n,4),np.uint8); im[...,:3]=np.array((3,14,8))+k[...,None]**1.4*np.array((60,225,110)); im[...,3]=(k>.02)*255; R["sweep"]=Image.fromarray(im)
    # moving map: fields, woods, a river, roads
    n=512; q=noise(n,n,41,(4,8,16)); f=noise(n,n,43,(8,16,32)); im=np.ones((n,n,3))*np.array((46,64,42.)); im=np.where((q>.5)[...,None],np.array((30,50,32.)),im); im=np.where((q<-.7)[...,None],np.array((66,70,44.)),im); im*=(1+.10*f)[...,None]; lv=np.abs((q*3)%1-.5); im=np.where((lv<.035)[...,None],im*1.5,im); rv=np.abs(noise(n,n,47,(4,))); im=np.where((rv<.055)[...,None],np.array((40,96,150.)),im)
    im=Image.fromarray(np.clip(im,0,255).astype(np.uint8)); d=ImageDraw.Draw(im); rr=np.random.default_rng(4)
    for _ in range(7): x,y,a=rr.uniform(0,n),rr.uniform(0,n),rr.uniform(0,3.1); d.line((x-900*math.cos(a),y-900*math.sin(a),x+900*math.cos(a),y+900*math.sin(a)),fill=(190,170,110),width=2)
    for _ in range(26):
        x,y=rr.uniform(10,n-10),rr.uniform(10,n-10)
        for _ in range(9): u,v=x+rr.normal()*9,y+rr.normal()*9; d.rectangle((u,v,u+3,v+3),fill=(200,196,180))
    for k in range(0,n,64): d.line((k,0,k,n),fill=(70,86,70)); d.line((0,k,n,k),fill=(70,86,70))
    R["map"]=im.convert("RGBA")
    g=noise(256,128,71,(4,8,16,32)); g=np.clip(96+34*g,0,255); y=np.arange(128)[:,None]; g=np.where(y<46,48+8*noise(256,128,73,(2,4)),g*(.7+.3*(y/128))); R["flir"]=Image.fromarray(np.stack([g*.8,g,g*.82],-1).clip(0,255).astype(np.uint8)).convert("RGBA")
    R["solid"]=Image.new("RGBA",(16,16),(255,255,255,255)); R["lens"]=Image.fromarray(np.stack([(40+60*np.clip(1-(np.mgrid[0:64,0:64][0]+np.mgrid[0:64,0:64][1])/70,0,1)+k*8) for k in (0,2,5)]+[np.full((64,64),70.)],-1).astype(np.uint8)); R["visor"]=Image.fromarray(np.stack([(18+170*np.clip(1-np.abs((np.mgrid[0:64,0:64][0]-16)/9.),0,1)*.6+k) for k in (0,4,10)]+[np.full((64,64),255.)],-1).clip(0,255).astype(np.uint8))
    m=Image.new("RGB",(64,96),(120,140,160)); d=ImageDraw.Draw(m); d.rectangle((0,56,64,96),fill=(84,92,70)); d.polygon([(0,40),(24,52),(0,96)],fill=(70,74,60)); R["mirror"]=m.convert("RGBA")
GL="0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ.-+:/%°<>=*АБВГДЕЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ "
def letters():
    cw,ch,nc=16,24,32; im=Image.new("RGBA",(cw*nc*S,ch*3*S)); d=ImageDraw.Draw(im)
    for i,c in enumerate(GL): d.text(((i%nc+.5)*cw*S,(i//nc+.5)*ch*S),c,fill=(255,255,255,255),font=font(20*S),anchor="mm")
    R["font"]=im.resize((cw*nc,ch*3),Image.LANCZOS)
def pack(save=True):
    materials(); panels(); gauges(); screens(); letters()
    for k,v in TILES.items(): R[k]=v if k in("grey","black","turq","turqr","skin","olive","oliver","floor","quilt","fabric","leather") else v.crop((0,0,128,128))
    im=Image.new("RGBA",(N,NH),(20,20,20,255)); UV={}; x=y=row=0; adi=R["adi"]; im.paste(adi,(N-258,2)); UV["adi"]=[N-258,2,256,1024]
    for k in sorted(set(R)-{"adi"},key=lambda k:(-R[k].height,-R[k].width,k)):
        q=R[k]; P=2; w,h=q.width+2*P,q.height+2*P
        if x+w>(N-260 if y<1028 else N): x=0; y+=row; row=0
        assert y+h<=NH,("atlas full",k,y); e=Image.new("RGBA",(w,h)); e.paste(q,(P,P)); a=np.array(e); a[:P]=a[P:P+1]; a[-P:]=a[-P-1:-P]; a[:,:P]=a[:,P:P+1]; a[:,-P:]=a[:,-P-1:-P]; im.paste(Image.fromarray(a),(x,y)); UV[k]=[x+P,y+P,q.width,q.height]; x+=w; row=max(row,h)
    if save: im.save(A+"/textures/entity/cabin.png"); os.makedirs(A+"/cabins",exist_ok=True); json.dump(dict(size=[N,NH],glyphs=GL,uv={k:v for k,v in UV.items() if k not in TILES or k in("white","dark")}),open(A+"/cabins/atlas.json","w"),ensure_ascii=False,separators=(",",":")); json.dump(dict(uv=UV,items=ITEMS),open("/tmp/cab/atlas.json","w"))
    print("atlas used to y",y+row); return im,UV,ITEMS
if __name__=="__main__": pack()[0].resize((1400,1400),Image.LANCZOS).save("/tmp/cab/atlas_small.png")
