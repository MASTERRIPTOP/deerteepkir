# -*- coding: utf-8 -*-
"""MONOLITH M142 HIMARS, in METRES: 7.0 long, 2.4 wide, 3.2 high, 6x6. y above ground, z = 0 at the
hull centre, front is -Z. Wheels and tube caps are modelled once and instanced by the renderer."""
from hardlib import *
M.CG_S,M.WL=0.,0.
def q4(p,a,b,c,d,kind,out,den=1.): quad(p,a,b,c,d,kind,out,den)
part("body")
# ------------------------------------------------------------------ frame, axles, bumper
for sg in (-1,1):
    box("body",(sg*.43,.98,.15),(.05,.12,3.40),"dark"); 
    for z in (-2.35,1.15,2.55): box("body",(sg*.72,.60,z),(.24,.09,.10),"dark",bev=.02); cyl("body",(sg*.55,.62,z-.05),(sg*.55,1.0,z+.18),.045,"steel",8); lathe("body",[(sg*.62-.05,.17),(sg*.62+.05,.17)],"dark",14,"x",(0,.60,z))
for z in (-2.35,1.15,2.55): cyl("body",(-.6,.60,z),(.6,.60,z),.085,"dark",10); M.blob("body",(0,.60,z),(.20,.20,.22),"dark",12,8)
cyl("body",(0,.72,-1.2),(0,.64,1.0),.05,"steel",10)
for z in (-.9,.3,3.3): box("body",(0,.98,z),(.42,.08,.06),"dark")
box("body",(0,.92,-3.50),(1.20,.17,.13),"paint",bev=.04); 
for sg in (-1,1):
    box("body",(sg*.98,.95,-3.635),(.13,.09,.02),"dark"); lathe("body",[(-3.66,.002),(-3.66,.06),(-3.64,.07)],"lamp",16,"z",(sg*1.03,.95,0),(0,0,-1)); lathe("body",[(-3.66,.002),(-3.66,.03),(-3.64,.035)],"amber",10,"z",(sg*.91,.95,0),(0,0,-1))
    cyl("body",(sg*.5,.80,-3.60),(sg*.5,.80,-3.76),.045,"steel",10); lathe("body",[(sg*.5-.025,.045),(sg*.5-.025,.085),(sg*.5+.025,.085),(sg*.5+.025,.045)],"steel",12,"x",(0,.80,-3.76))
# ------------------------------------------------------------------ armoured cab over the engine
def ring(y0,z): return z
F0,F1,F2=(1.12,-3.46),(1.92,-3.44),(2.72,-3.10); RB=-1.42; W0,W1,W2=1.20,1.20,1.06; RY=2.80
for a,b,wa,wb in ((F0,F1,W0,W1),):
    q4("body",(-wa,a[0],a[1]),(wa,a[0],a[1]),(wb,b[0],b[1]),(-wb,b[0],b[1]),"paint",(0,0,-1))
# windscreen frame with three deep panes
fr=lambda u,v:((-1+2*u)*(W1+(W2-W1)*v),F1[0]+(F2[0]-F1[0])*v,F1[1]+(F2[1]-F1[1])*v)
cu=[0,.055,.335,.365,.635,.665,.945,1]; cv=[0,.13,.88,1]
for i in range(7):
    for j in range(3):
        if i in (1,3,5) and j==1: continue
        q4("body",fr(cu[i],cv[j]),fr(cu[i+1],cv[j]),fr(cu[i+1],cv[j+1]),fr(cu[i],cv[j+1]),"paint",(0,.3,-1))
part("cab")
for i in (1,3,5): q=[fr(cu[i],cv[1]),fr(cu[i+1],cv[1]),fr(cu[i+1],cv[2]),fr(cu[i],cv[2])]; q4("cab",*[(x,y-.008,z+.02) for x,y,z in q],"glass",(0,.3,-1))
q4("body",(-W2,F2[0],F2[1]),(W2,F2[0],F2[1]),(W2,RY,F2[1]+.12),(-W2,RY,F2[1]+.12),"paint",(0,1,-.6)); q4("body",(-W2,RY,F2[1]+.12),(W2,RY,F2[1]+.12),(W2,RY,RB),(-W2,RY,RB),"paint",(0,1,0),1.)
q4("body",(-W0,1.12,RB),(W0,1.12,RB),(W2,RY,RB),(-W2,RY,RB),"paint",(0,0,1)); q4("body",(-W0,1.12,F0[1]),(W0,1.12,F0[1]),(W0,1.12,RB),(-W0,1.12,RB),"dark",(0,-1,0))
sd=lambda sg,z,y:(sg*(W1 if y<=1.92 else W1+(W2-W1)*min(1,(y-1.92)/.80)),y,z)
for sg,d in ((-1,"l"),(1,"r")):
    o=(sg,.15,0)
    q4("body",sd(sg,-3.46,1.12),sd(sg,-3.05,1.12),sd(sg,-3.05,1.92),sd(sg,-3.44,1.92),"paint",o); q4("body",sd(sg,-3.44,1.92),sd(sg,-3.05,1.92),sd(sg,-3.05,2.72),sd(sg,-3.10,2.72),"paint",o); q4("body",sd(sg,-3.10,2.72),sd(sg,-3.05,2.72),sd(sg,-2.98,2.80),sd(sg,-2.99,2.80),"paint",o)
    q4("body",sd(sg,-1.90,1.12),sd(sg,RB,1.12),sd(sg,RB,1.92),sd(sg,-1.90,1.92),"paint",o); q4("body",sd(sg,-1.90,1.92),sd(sg,RB,1.92),(sg*W2,RY,RB),(sg*W2,RY,-1.90),"paint",o); q4("body",sd(sg,-3.05,2.66),sd(sg,-1.90,2.66),(sg*W2,RY,-1.90),(sg*W2,RY,-2.98),"paint",o)
    n=part("door_"+d,(sg*1.2,1.8,-3.05),(0,1,0)); X=.012*sg
    Q=lambda z0,z1,y0,y1,k,dx=0.:q4(n,*[(p[0]+X+dx*sg,p[1],p[2]) for p in (sd(sg,z0,y0),sd(sg,z1,y0),sd(sg,z1,y1),sd(sg,z0,y1))],k,o)
    Q(-3.075,-1.875,1.11,1.92,"paint"); Q(-3.075,-2.86,1.92,2.69,"paint"); Q(-2.09,-1.875,1.92,2.69,"paint"); Q(-2.86,-2.09,1.92,2.02,"paint"); Q(-2.86,-2.09,2.52,2.69,"paint"); Q(-2.86,-2.09,2.02,2.52,"glass",-.02)
    q4(n,*[(p[0]-.06*sg,p[1],p[2]) for p in (sd(sg,-3.05,1.12),sd(sg,-1.90,1.12),sd(sg,-1.90,1.92),sd(sg,-3.05,1.92))],"dark",(-sg,0,0)); box(n,(sg*1.235,1.72,-2.06),(.02,.025,.09),"steel"); 
    for y in (1.35,1.78): box(n,(sg*1.225,y,-3.0),(.02,.05,.05),"paint",bev=.008)
    box("body",(sg*1.10,.86,-2.98 if 0 else -1.62),(.10,.03,.18),"steel"); box("body",(sg*1.06,1.02,-3.16),(.14,.10,.26),"paint",bev=.02)
    # arches over the front wheels
    for a0 in range(6):
        t0,t1=[math.radians(8+a0*27.4+k*27.4) for k in (0,1)]; f=lambda t,x:(x,.62+math.sin(t)*.74,-2.35-math.cos(t)*.74); q4("body",f(t0,sg*.82),f(t0,sg*1.21),f(t1,sg*1.21),f(t1,sg*.82),"dark",(0,-math.sin((t0+t1)/2),math.cos((t0+t1)/2)))
    cyl("body",(sg*1.18,2.36,-3.30),(sg*1.47,2.44,-3.42),.014,"steel",6); box("body",(sg*1.50,2.28,-3.42),(.09,.20,.025),"dark",bev=.01); q4("body",(sg*1.42,2.12,-3.392),(sg*1.58,2.12,-3.392),(sg*1.58,2.45,-3.392),(sg*1.42,2.45,-3.392),"mirror",(0,0,1))
    box("body",(sg*.55,2.86,-3.02),(.05,.04,.03),"amber")
box("body",(0,1.52,-3.462),(.62,.24,.012),"dark"); 
for k in range(7): box("body",(0,1.32+k*.067,-3.475),(.60,.018,.012),"paint")
box("body",(0,1.13,-3.49),(1.0,.05,.04),"paint")
lathe("body",[(RY,.34),(RY+.07,.33),(RY+.10,.26),(RY+.11,.002)],"paint",26,"y",(.42,0,-2.15)); cyl("body",(-.75,RY,-1.62),(-.75,RY+1.35,-1.55),.011,"dark",6,r2=.004); cyl("body",(-.75,RY,-1.62),(-.75,RY+.14,-1.62),.03,"dark",8); box("body",(-.32,RY+.05,-1.75),(.16,.05,.14),"dark",bev=.02)
lathe("body",[(RY,.10),(RY+.05,.10),(RY+.09,.05),(RY+.095,.002)],"white",18,"y",(.0,0,-1.62))
# inside
part("inside"); box("inside",(0,1.72,-3.12),(1.08,.18,.20),"dark",bev=.05); quad("inside",(-.10,1.88,-2.915),(.62,1.88,-2.915),(.62,1.58,-2.915),(-.10,1.58,-2.915),"screen",(0,0,1))
for x in (-.72,0,.72): box("inside",(x,1.45,-2.12),(.24,.08,.24),"dark",bev=.03); box("inside",(x,1.86,-1.84),(.24,.38,.06),"dark",bev=.03)
lathe("inside",[(-.02,.19),(0,.205),(.02,.19),(0,.175),(-.02,.19)],"dark",22,"y",(-.72,1.80,-2.74))
n=part("driver"); M.blob(n,(-.72,1.84,-2.06),(.22,.30,.16),"suit"); M.blob(n,(-.72,2.24,-2.08),(.13,.15,.15),"helmet"); M.blob(n,(-.72,2.22,-2.17),(.10,.06,.09),"visor")
# ------------------------------------------------------------------ behind the cab: power pack, spare, tanks, deck
box("body",(-.55,1.58,-1.12),(.55,.46,.24),"paint",bev=.04); 
for k in range(6): box("body",(-.55,1.36+k*.09,-.872),(.42,.018,.012),"dark")
M.TYR=1
lathe("body",[(.18,.30),(.18,.50),(.24,.57),(.46,.57),(.52,.50),(.52,.30)],"tyre",30,"x",(.12,1.68,-1.12)); lathe("body",[(.52,.31),(.44,.24),(.47,.10),(.47,.002)],"paint",30,"x",(.12,1.68,-1.12),(1,0,0)); lathe("body",[(.18,.31),(.22,.002)],"paint",30,"x",(.12,1.68,-1.12),(-1,0,0))
cyl("body",(1.02,1.2,-1.30),(1.02,2.95,-1.30),.065,"burnt",14); cyl("body",(1.02,2.95,-1.30),(1.05,3.06,-1.20),.065,"burnt",14); cyl("body",(1.02,1.45,-1.30),(1.02,2.35,-1.30),.10,"steel",16)
box("body",(0,1.17,1.25),(1.16,.055,2.25),"paint",bev=.02)
for sg in (-1,1):
    lathe("body",[(-.62,.002),(-.62,.24),(-.58,.27),(.42,.27),(.46,.24),(.46,.002)],"paint" if sg<0 else "steel",22,"z",(sg*.86,.82,-.15)); 
    for z in (-.5,.05): lathe("body",[(z-.03,.28),(z+.03,.28)],"dark",22,"z",(sg*.86,.82,-.15))
    for z in (-.55,.30,1.85,3.15): box("body",(sg*1.165,1.17,z),(.02,.075,.03),"steel")
    box("body",(sg*1.02,1.33,.05),(.14,.10,.62),"paint",bev=.02); box("body",(sg*1.03,1.36,3.25),(.13,.13,.22),"paint",bev=.02)
    box("body",(sg*.98,.98,3.47),(.17,.09,.03),"dark"); box("body",(sg*.98,.98,3.505),(.07,.05,.008),"redlamp"); box("body",(sg*.86,.98,3.505),(.03,.04,.008),"amber")
    box("body",(sg*1.02,.72,3.18),(.18,.28,.012),"rubber",rot((1,0,0),8)); box("body",(sg*1.02,.72,.42),(.18,.24,.012),"rubber",rot((1,0,0),-8))
box("body",(0,1.02,3.46),(1.18,.08,.05),"paint",bev=.02); cyl("body",(0,.92,3.48),(0,.92,3.66),.05,"steel",10)
# ------------------------------------------------------------------ launcher: turntable, cage, pod
TT=(0,1.225,2.05); part("table",TT,(0,1,0)); lathe("table",[(1.225,.82),(1.30,.82),(1.32,.74)],"dark",40,"y",(0,0,TT[2])); lathe("table",[(1.32,.76),(1.40,.74),(1.40,.002)],"paint",40,"y",(0,0,TT[2]),(0,1,0))
HP=(0,1.66,2.82)
for sg in (-1,1):
    box("table",(sg*.66,1.54,2.62),(.075,.22,.34),"paint",bev=.03); lathe("table",[(sg*.66-.10,.13),(sg*.66+.10,.13)],"steel",18,"x",(0,HP[1],HP[2])); lathe("table",[(sg*.66+sg*.10,.13),(sg*.66+sg*.10,.002)],"steel",18,"x",(0,HP[1],HP[2]),(sg,0,0))
box("table",(0,1.46,1.55),(.42,.07,.30),"paint",bev=.02); box("table",(0,1.44,2.55),(.58,.06,.22),"dark")
part("cage",HP,(1,0,0)); Z0,Z1=-1.02,3.12; CY=1.98; HW,HH=.72,.52
for sg in (-1,1):
    for u in (-1,1): box("cage",(sg*HW,CY+u*HH,(Z0+Z1)/2),(.045,.045,(Z1-Z0)/2),"paint",bev=.01)
    for z in (Z0+.05,.35,1.7,Z1-.05): box("cage",(sg*HW,CY,z),(.04,HH,.045),"paint",bev=.01)
    for a,b in ((Z0+.05,.35),(.35,1.7)): cyl("cage",(sg*HW,CY-HH,a),(sg*HW,CY+HH,b),.025,"paint",8)
    box("cage",(sg*(HW+.05),CY+.10,2.45),(.05,.24,.42),"paint",bev=.02)
for z in (Z0+.05,.35,1.7,Z1-.05):
    for u in (-1,1): box("cage",(0,CY+u*HH,z),(HW,.04,.045),"paint",bev=.01)
box("cage",(0,CY+HH+.09,.9),(.09,.07,1.35),"dark",bev=.02); cyl("cage",(-.09,CY+HH+.16,-.35),(.09,CY+HH+.16,-.35),.05,"steel",10)
part("pod",HP,(1,0,0)); PW,PH=.60,.415; p0,p1=-.92,3.05
for sg in (-1,1): box("pod",(sg*(PW-.01),CY,(p0+p1)/2),(.012,PH,(p1-p0)/2),"pod"); 
for u in (-1,1): box("pod",(0,CY+u*(PH-.01),(p0+p1)/2),(PW,.012,(p1-p0)/2),"pod")
for z in np.linspace(p0+.12,p1-.12,7):
    for sg in (-1,1): box("pod",(sg*(PW+.012),CY,z),(.014,PH-.03,.035),"pod")
    for u in (-1,1): box("pod",(0,CY+u*(PH+.012),z),(PW-.03,.014,.035),"pod")
cent=[((i-1)*.385,CY+(.5-j)*.385) for j in range(2) for i in range(3)]
for F,z in ((-1,p0),(1,p1)):
    quad("pod",(-PW,CY-PH,z+F*-.03),(PW,CY-PH,z+F*-.03),(PW,CY+PH,z+F*-.03),(-PW,CY+PH,z+F*-.03),"podface",(0,0,F))
    for x,y in cent:
        lathe("pod",[(z-F*.03,.168),(z+F*.012,.168),(z+F*.012,.148),(z-F*.03,.148)],"steel",20,"z",(x,y,0))
        lathe("pod",[(z-F*.025,.148),(z-F*.025,.002)],"bore",20,"z",(x,y,0),(0,0,F))
# instanced: tube cap (rocket still in) and wheel
part("cap"); lathe("cap",[(0,.146),(-.018,.13),(-.022,.002)],"cap",20,"z",(0,0,0),(0,0,-1)); box("cap",(0,0,-.022),(.10,.012,.006),"cap"); box("cap",(0,0,-.022),(.012,.10,.006),"cap")
part("wheel"); R=.60; w=.19
lathe("wheel",[(-w*.8,.33),(-w,.40),(-w,.50),(-w*.86,.56),(-w*.7,.575),(w*.7,.575),(w*.86,.56),(w,.50),(w,.40),(w*.8,.33)],"tyre",32)
for k in range(20):
    a=2*math.pi*k/20
    for sg in (-1,1): t=a+(0 if sg<0 else math.pi/20); box("wheel",(sg*w*.5,math.sin(t)*.582,math.cos(t)*.582),(w*.46,.022,.05),"tread",rot((1,0,0),90-math.degrees(t)))
lathe("wheel",[(w*.8,.335),(w*.55,.31),(w*.45,.24),(w*.65,.17),(w*1.0,.14),(w*1.08,.10),(w*1.1,.002)],"rim",32,out=(1,0,0)); lathe("wheel",[(-w*.8,.335),(-w*.2,.30),(-w*.2,.002)],"dark",32,out=(-1,0,0))
for k in range(10): t=2*math.pi*k/10; cyl("wheel",(w*.45,math.sin(t)*.205,math.cos(t)*.205),(w*.75,math.sin(t)*.205,math.cos(t)*.205),.018,"steel",6)
# ==================================================================== paint
rng=np.random.default_rng(142); Kv=rng.normal(size=(24,3));Kv/=np.linalg.norm(Kv,axis=1,keepdims=True);Kf=rng.uniform(.9,2.6,24);Ph=rng.uniform(0,6.28,24)
def wave(X,Y,Z,a,b,sc=1.): return sum(np.sin((X*Kv[i,0]+Y*Kv[i,1]+Z*Kv[i,2])*Kf[i]*sc+Ph[i]) for i in range(a,b))/math.sqrt(b-a)
TAN=np.array((176,156,118.)); POD=np.array((116,118,88.))
def label(t,h=64):
    f=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",h); wd=int(f.getlength(t)); im=Image.new("L",(wd,h+14),0); ImageDraw.Draw(im).text((0,0),t,255,font=f); return np.array(im)/255.
N1,MONO,PODT=label("142"),label("MONOLITH"),label("ROCKET POD  6x227 MM")
def stamp(c,u,v,ok,im,col,a=.9):
    h,wd=im.shape; i=np.clip((v*h).astype(int),0,h-1); j=np.clip((u*wd).astype(int),0,wd-1); m=(im[i,j]*(ok&(u>0)&(u<1)&(v>0)&(v<1))*a)[...,None]; return c*(1-m)+np.array(col,float)*m
flat=dict(dark=(48,48,44),steel=(98,97,92),burnt=(74,62,54),bore=(17,17,17),tyre=(38,38,37),tread=(31,31,30),rubber=(36,36,35),lamp=(214,210,192),amber=(206,120,26),redlamp=(140,26,20),mirror=(120,140,150),white=(210,210,204),cap=(150,58,40),podface=(84,86,66),screen=(26,84,66),suit=(104,96,70),helmet=(120,112,84),visor=(26,28,30),glass=(58,76,78))
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); grain=r.normal(0,1,X.shape)[...,None]; pt=g["part"]
    lu,lv=max(g["w"],1e-3),max(g["h"],1e-3); e=np.minimum(np.minimum(U,1-U)*lu if not g["closed"] else 9,np.minimum(V,1-V)*lv)
    if k in("paint","pod","rim"):
        c=np.ones(X.shape+(3,))*(TAN if k!="pod" else POD); 
        if min(lu,lv)>.10:
            c=c*np.where(e<.009,.74,1.)[...,None]; wv=np.exp(-((e-.012)/.006)**2)*np.clip(wave(X,Y,Z,14,22,9)*.9,0,1); c=c+(np.array((206,196,170.))-c)*(wv*.4)[...,None]
        c=c*(1+.05*wave(X,Y,Z,14,24,2.7))[...,None]
        d=np.clip((1.7-Y)/1.1,0,1)*np.clip(.5+.35*wave(X,Y,Z,2,12,2.4),0,1); d=d if pt in("body","door_l","door_r") else d*0+.25*np.clip(wave(X,Y,Z,2,12,6),0,1); c=c+(np.array((126,104,74.))-c)*(d*.55)[...,None]
        s=np.where(X>0,-1,1)
        if pt.startswith("door"): c=stamp(c,(s*(Z+2.47)+.26)/.52,(1.76-Y)/.24,(np.abs(Ny)<.5),N1,(60,54,42)); c=stamp(c,(s*(Z+2.47)+.36)/.72,(1.36-Y)/.12,(np.abs(Ny)<.5),MONO,(70,62,48),.8)
        if pt=="pod" and k=="pod": c=stamp(c,(s*(Z-1.0)+.95)/1.9,(CY+.10-Y)/.17,(ax>.58)&(np.abs(Ny)<.4),PODT,(206,196,140),.85)
        if pt=="pod" and k=="pod": c=np.where(((np.abs(Z-(p0+.30))<.035)|(np.abs(Z-(p1-.30))<.035))[...,None],np.array((190,150,50.)),c)
        return c+grain*1.5
    c=np.ones(X.shape+(3,))*np.array(flat[k],float)
    if k in("tyre","tread"): d=np.clip(.45+.4*wave(X,Y,Z,2,12,7),0,1); c=c+(np.array((112,98,74.))-c)*(d*.40)[...,None]
    if k=="screen": c=c*(.8+.6*(((V*11)%1<.15)|((U*13)%1<.10)))[...,None]
    if k=="glass": c=c*(.8+.5*np.clip(1-V,0,1))[...,None]
    if k=="dark" and pt=="body": d=np.clip((1.2-Y)/.8,0,1); c=c+(np.array((96,84,64.))-c)*(d*.5)[...,None]
    return c+grain*2
if __name__=="__main__": M.finish("himars",painter,150)
