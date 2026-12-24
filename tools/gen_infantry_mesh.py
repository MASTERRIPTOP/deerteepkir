# -*- coding: utf-8 -*-
"""Things a soldier carries, in metres, muzzle to -Z, origin in the right hand; and the garrison flag, origin on the ground.
KEY=javelin|igla|ewgun|carbine|flag python3 gen_infantry_mesh.py"""
from hardlib import *
import os
KEY=os.environ["KEY"]; M.CG_S,M.WL=0.,0.
def handle(p,y,z,k="black"): box(p,(0,y-.055,z),(.016,.055,.021),k,rot((1,0,0),-14),.008); box(p,(0,y-.028,z-.055),(.004,.022,.004),"steel")
if KEY=="javelin":
    part("body"); Y,X=.135,.0
    lathe("body",[(-.66,.071),(.50,.071)],"tube",28,"z",(X,Y,0)); 
    for z in (-.40,-.05,.30): lathe("body",[(z-.012,.071),(z-.010,.077),(z+.010,.077),(z+.012,.071)],"ring",28,"z",(X,Y,0))
    lathe("body",[(-.80,.002),(-.80,.086),(-.785,.098),(-.665,.098),(-.65,.071)],"cap",28,"z",(X,Y,0),"radial"); lathe("body",[(-.80,.086),(-.80,.002)],"cap",28,"z",(X,Y,0),(0,0,-1))
    lathe("body",[(.49,.071),(.505,.096),(.62,.096),(.635,.084)],"cap",28,"z",(X,Y,0)); lathe("body",[(.635,.084),(.635,.002)],"cap",28,"z",(X,Y,0),(0,0,1))
    # command launch unit on the left side of the tube, eyepiece back, thermal lens forward
    box("body",(-.185,Y+.005,-.10),(.105,.082,.130),"clu",bev=.022); box("body",(-.185,Y+.100,-.13),(.060,.022,.085),"clu",bev=.012)
    lathe("body",[(-.255,.050),(-.240,.058),(-.226,.058)],"black",22,"z",(-.215,Y+.015,0)); lathe("body",[(-.250,.048),(-.246,.002)],"lens",22,"z",(-.215,Y+.015,0),(0,0,-1))
    lathe("body",[(-.236,.022),(-.226,.026)],"black",16,"z",(-.130,Y+.045,0)); lathe("body",[(-.234,.021),(-.232,.002)],"lens",16,"z",(-.130,Y+.045,0),(0,0,-1))
    lathe("body",[(.030,.034),(.075,.036),(.090,.028)],"black",18,"z",(-.185,Y+.02,0)); lathe("body",[(.082,.026),(.080,.002)],"lens",18,"z",(-.185,Y+.02,0),(0,0,1))
    box("body",(-.068,Y,-.10),(.020,.045,.06),"black")
    for x in (-.265,-.105): box("body",(x,Y-.115,-.10),(.016,.052,.020),"black",rot((1,0,0),-12),.008)
    box("body",(0,Y-.085,.20),(.038,.030,.085),"rubber",bev=.015); box("body",(0,Y-.10,-.36),(.030,.045,.045),"black",bev=.012); handle("body",Y-.075,0)
if KEY=="igla":
    part("body"); Y=.115
    lathe("body",[(-.92,.036),(.62,.036)],"tube",24,"z",(0,Y,0)); lathe("body",[(-.98,.034),(-.975,.044),(-.90,.044),(-.89,.036)],"ring",24,"z",(0,Y,0)); lathe("body",[(-.978,.040),(-.978,.002)],"lens",24,"z",(0,Y,0),(0,0,-1))
    for z in (-.60,-.20,.25): lathe("body",[(z-.02,.036),(z-.018,.041),(z+.018,.041),(z+.02,.036)],"black",24,"z",(0,Y,0))
    lathe("body",[(.61,.036),(.64,.050),(.70,.053)],"ring",24,"z",(0,Y,0)); lathe("body",[(.70,.050),(.66,.002)],"bore",24,"z",(0,Y,0),(0,0,1))
    box("body",(0,Y-.068,-.10),(.024,.030,.13),"black",bev=.010); handle("body",Y-.075,0); box("body",(0,Y-.060,-.42),(.020,.024,.05),"black",bev=.01)
    lathe("body",[(math.sin(a)*.046,max(.002,math.cos(a)*.046)) for a in np.linspace(-1.57,1.57,11)],"cap",20,"y",(0,Y-.105,-.47)); cyl("body",(0,Y-.105,-.53),(0,Y-.105,-.64),.026,"ring",16)
    for z,h in ((-.70,.050),(.02,.050)): box("body",(-.050,Y+.030,z),(.004,h*.6,.012),"steel"); box("body",(-.050,Y+.066,z),(.014,.003,.004),"steel")
    box("body",(0,Y-.05,.30),(.022,.022,.06),"rubber",bev=.01); box("body",(.044,Y,-.30),(.006,.016,.20),"rubber")
if KEY=="ewgun":
    part("body"); Y=.075
    box("body",(0,Y,-.14),(.030,.048,.21),"poly",bev=.014); box("body",(0,Y-.012,.20),(.020,.030,.14),"poly",bev=.010); box("body",(0,Y-.020,.36),(.022,.062,.024),"rubber",bev=.008); handle("body",Y-.045,0); box("body",(0,Y-.095,-.235),(.022,.062,.034),"batt",rot((1,0,0),8),.008)
    box("body",(0,Y+.072,-.12),(.034,.026,.052),"black",bev=.008); quad("body",(-.027,Y+.092,-.066),(.027,Y+.092,-.066),(.027,Y+.052,-.066),(-.027,Y+.052,-.066),"screen",(0,0,1)); box("body",(0,Y+.054,-.26),(.010,.007,.085),"steel")
    box("body",(0,Y,-.385),(.120,.075,.032),"poly",bev=.016)
    # three antennas: a flat panel and two yagi booms
    box("body",(0,Y,-.62),(.036,.052,.200),"white",bev=.016)
    for sg in (-1,1):
        cyl("body",(sg*.090,Y,-.40),(sg*.090,Y,-.90),.007,"steel",10)
        for i in range(7): z=-.46-.070*i; cyl("body",(sg*.090,Y-.068+.004*i,z),(sg*.090,Y+.068-.004*i,z),.0045,"orange" if i in(0,6) else "steel",8)
    for x in (-.055,.055): box("body",(x,Y+.082,-.385),(.012,.012,.02),"led",bev=.004)
    cyl("body",(.032,Y-.02,-.02),(.060,Y-.14,.16),.007,"black",8,cap=False); cyl("body",(0,Y-.05,-.33),(0,Y-.15,-.335),.016,"black",12)
if KEY=="carbine":
    part("body"); Y=.075
    box("body",(0,Y,-.075),(.022,.034,.115),"black",bev=.008); box("body",(0,Y+.004,-.29),(.024,.026,.115),"poly",bev=.008); cyl("body",(0,Y+.01,-.40),(0,Y+.01,-.62),.0095,"steel",12); cyl("body",(0,Y+.01,-.62),(0,Y+.01,-.67),.015,"black",12)
    cyl("body",(0,Y+.006,.03),(0,Y+.006,.17),.014,"black",12); box("body",(0,Y-.012,.22),(.017,.045,.062),"poly",bev=.01); box("body",(0,Y-.095,-.125),(.012,.072,.028),"black",rot((1,0,0),12)); handle("body",Y-.030,0)
    box("body",(0,Y+.055,-.06),(.018,.022,.050),"black",bev=.008); lathe("body",[(-.111,.002),(-.111,.013)],"lens",12,"z",(0,Y+.055,0),(0,0,-1)); box("body",(0,Y-.035,-.33),(.012,.022,.025),"black")
if KEY=="flag":
    part("base"); rng=np.random.default_rng(5)
    lathe("base",[(0,.036),(4.22,.026)],"pole",16,"y"); lathe("base",[(4.20,.028),(4.23,.058),(4.29,.062),(4.33,.036),(4.335,.002)],"gold",18,"y")
    lathe("base",[(0,.30),(.05,.30),(.07,.26),(.09,.06),(.16,.05)],"steel",24,"y")
    n=13
    for ly in range(3):
        for i in range(n-ly):
            a=math.radians(20+320*(i+.5*(ly%2)+.5)/n); rr=.92-.03*ly; c=(math.sin(a)*rr,.085+.150*ly,math.cos(a)*rr); box("base",c,(.205,.078,.120),"sand",rot((0,1,0),math.degrees(a)+rng.uniform(-5,5))@rot((0,0,1),rng.uniform(-3,3)),.035)
    box("base",(-.40,.20,-.30),(.26,.20,.17),"green",rot((0,1,0),28),.02); box("base",(-.40,.52,-.30),(.17,.12,.11),"radio",rot((0,1,0),28),.015); Rr=rot((0,1,0),28)
    for i in range(3): c=V3((-.40,.52,-.30))+Rr@V3((-.10+.08*i,.04,.112)); cyl("base",c,c+Rr@V3((0,0,.022)),.020,"black",12)
    c=V3((-.40,.52,-.30))+Rr@V3((.0,-.045,.113)); quad("base",*[tuple(c+Rr@V3(v)) for v in((-.12,.03,0),(.12,.03,0),(.12,-.03,0),(-.12,-.03,0))],"screen",tuple(Rr@V3((0,0,1)))); cyl("base",(-.52,.62,-.36),(-.52,1.75,-.36),.006,"black",6)
    part("cloth",(0,3.6,0)); xs=np.linspace(.03,1.65,25)
    for o in ((0,0,1),(0,0,-1)): grid("cloth",[[(x,y,.0015*o[2]) for x in xs] for y in np.linspace(4.12,3.10,7)],out=o,kind="cloth")
flat=dict(tube=(84,92,62),ring=(66,72,50),cap=(58,62,46),clu=(78,84,58),black=(36,37,38),steel=(96,97,96),lens=(28,52,74),rubber=(42,42,41),bore=(16,16,16),poly=(58,62,60),batt=(44,46,48),white=(206,208,204),orange=(214,104,28),led=(60,220,110),screen=(24,120,82),pole=(150,152,152),gold=(206,170,74),sand=(164,146,108),green=(78,86,60),radio=(66,72,54))
rg=np.random.default_rng(3); Kv=rg.normal(size=(20,3));Kv/=np.linalg.norm(Kv,axis=1,keepdims=True);Kf=rg.uniform(8,36,20);Ph=rg.uniform(0,6.28,20)
def wave(X,Y,Z,a,b): return sum(np.sin((X*Kv[i,0]+Y*Kv[i,1]+Z*Kv[i,2])*Kf[i]+Ph[i]) for i in range(a,b))/math.sqrt(b-a)
def label(t,h=90):
    f=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",h); w=int(f.getlength(t)); im=Image.new("L",(w,h+20),0); ImageDraw.Draw(im).text((0,0),t,255,font=f); return np.array(im)/255.
def stamp(c,u,v,ok,im,col,a=.9):
    h,w=im.shape; i=np.clip((v*h).astype(int),0,h-1); j=np.clip((u*w).astype(int),0,w-1); m=(im[i,j]*(ok&(u>0)&(u<1)&(v>0)&(v<1))*a)[...,None]; return c*(1-m)+np.array(col,float)*m
TXT={"javelin":"FGM-148 JAVELIN","igla":"9К338 ИГЛА-С","ewgun":"МОНОЛИТ РЭБ","carbine":"MONOLITH","flag":"MONOLITH"}[KEY]; LB=label(TXT)
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    grain=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31).normal(0,1,X.shape)[...,None]
    if k=="cloth":                                         # white with grey; the renderer tints it
        c=np.ones(X.shape+(3,))*232.; r=np.hypot(X-.82,Y-3.61); back=g["out"][2]<0; ang=np.arctan2(Y-3.61,X-.82)
        c=np.where(((Y>4.02)|(Y<3.20))[...,None],150.,c); tri=(np.abs(X-.82)<(4.0-Y)*.52)&(Y>3.36)&(Y<3.93); inn=(np.abs(X-.82)<(3.80-Y)*.40)&(Y>3.44)
        c=np.where((tri&~inn)[...,None],np.array((30,30,32.)),c); c=np.where((inn&(np.abs(X-.82)<.035))[...,None],np.array((30,30,32.)),c)
        return c+grain*2+6*np.sin(X*160)[...,None]*np.sin(Y*160)[...,None]
    c=np.ones(X.shape+(3,))*np.array(flat[k],float); lu,lv=max(g["w"],1e-3),max(g["h"],1e-3); e=np.minimum(np.minimum(U,1-U)*lu if not g["closed"] else 9,np.minimum(V,1-V)*lv)
    if k in("tube","ring","cap","clu","poly","green","radio","batt","white"):
        c=c*(1+.06*wave(X,Y,Z,0,10))[...,None]; w=np.clip(1-e/.004,0,1)*np.clip(.5+wave(X,Y,Z,10,20),0,1); c=c+(np.array((150,150,140.))-c)*(w*.5)[...,None]
    if k=="tube":
        s=.62 if KEY=="javelin" else .50; h=s*LB.shape[0]/LB.shape[1]; z0=-.02 if KEY=="javelin" else -.10; y0=(.135 if KEY=="javelin" else .115)
        c=stamp(c,(np.where(X>0,-1,1)*(Z-z0)+s/2)/s,(y0+h/2-Y)/h,ax>.02,LB,(222,206,120) if KEY=="javelin" else (226,226,214)); 
        if KEY=="javelin": c=np.where((np.abs(Z+.56)<.018)[...,None],np.array((214,176,40.)),c)
        else: c=np.where((np.abs(Z-.42)<.012)[...,None],np.array((190,40,30.)),c)
    if k=="poly" and KEY=="ewgun": s=.27; h=s*LB.shape[0]/LB.shape[1]; c=stamp(c,(np.where(X>0,-1,1)*(Z+.14)+s/2)/s,(.088+h/2-Y)/h,(ax>.028)&(Z>-.33),LB,(230,120,40))
    if k=="lens": c=c*(.6+1.2*np.clip(1-V-.3*U,0,1))[...,None]
    if k=="sand": c=c*(1+.09*wave(X,Y,Z,0,20))[...,None]*(1+.05*np.sin((X+Z)*230)*np.sin(Y*230))[...,None]*np.where(e<.006,.8,1)[...,None]
    if k=="screen": c=c*(.75+.5*(np.sin(U*40)*np.sin(V*22)>.3))[...,None]
    return c+grain*1.8
M.finish(KEY,painter,kmax=14 if KEY!="flag" else 5)
