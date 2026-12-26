# -*- coding: utf-8 -*-
"""MONOLITH AH-64D Longbow, in METRES: fuselage 14.6, rotor 14.6 across with four blades, chain gun, Hellfire and Hydra, radar above the mast."""
from helilib import *
import helilib as L
setup(5.15); R=7.32; MY=3.92
B=Body([(.45,.24),(.7,.36),(1.0,.44),(1.6,.50),(2.6,.53),(4.0,.56),(6.0,.56),(7.2,.48),(8.4,.37),(10,.30),(12,.24),(13.6,.17),(14.5,.10)],
       [(.45,1.62),(.7,1.76),(1.0,1.84),(1.6,1.90),(2.6,2.06),(3.6,2.40),(4.1,2.62),(5.2,2.66),(6.4,2.60),(7.4,2.42),(8.4,2.28),(10,2.20),(12,2.14),(13.6,2.10),(14.5,2.04)],
       [(.45,1.24),(.7,1.08),(1.0,.98),(1.6,.88),(2.6,.82),(4.0,.80),(6.0,.82),(7.0,.95),(8.4,1.24),(10,1.44),(12,1.58),(13.6,1.62),(14.5,1.70)],mid=.5,eu=3.6,el=3.8,n=36)
part("body"); grid("body",[B.rib(s) for s in (.45,.55,.7,.85,1.0,1.3,1.6,2.1,2.6,3.1,3.6,3.85,4.1,4.6,5.2,5.8,6.4,6.9,7.4,7.9,8.4,9.2,10,11,12,13,13.6,14.1,14.5)],True,"skin",den=1.2); caps("body",B.rib(.45),"dark"); caps("body",B.rib(14.5),"skin",(0,0,1))
# ---------------------------------------------------------------- avionics bays along both flanks
for sg in (-1,1):
    def bay(s,w,b,t): return [Pt(sg*(.42+(w-.42)*x),b+(t-b)*y,s) for x,y in ((0,1),(.55,1),(.88,.93),(1,.74),(1,.28),(.86,.07),(.5,0),(0,0))]
    rows=[(1.35,.50,1.22,1.52),(1.55,.68,1.10,1.60),(1.9,.80,1.02,1.66),(2.6,.84,.98,1.68),(4.0,.86,.96,1.70),(5.6,.86,.98,1.70),(6.3,.80,1.06,1.68),(6.9,.62,1.18,1.60),(7.3,.46,1.28,1.52)]
    grid("body",[bay(*r) for r in rows],kind="skin",out=(sg,0,0),den=1.2)
# ---------------------------------------------------------------- canopy: seven flat panes, the pilot sits above the gunner
cw=lambda s:float(np.interp(s,(1.32,2.0,3.0,4.05),(.40,.47,.50,.44))); sill=smooth([(1.32,1.84),(2.0,1.90),(2.75,2.04),(3.4,2.26),(4.05,2.54)])
top=lambda s:float(np.interp(s,(1.32,1.98,2.55,2.62,3.12,3.75,4.05),(1.90,2.48,2.62,2.64,3.02,3.06,2.92)))
def crib(s,o=0.):
    w,b,t=cw(s)+o,sill(s),top(s)+o; k=.80 if s>1.9 else .92; h=b+(t-b)*.86; return [Pt(-w,b,s),Pt(-w*(.55+.45*k),b+(h-b)*.55,s),Pt(-w*k,h,s),Pt(-w*k*.72,t,s),Pt(0,t+.012,s),Pt(w*k*.72,t,s),Pt(w*k,h,s),Pt(w*(.55+.45*k),b+(h-b)*.55,s),Pt(w,b,s)]
part("canopy"); ST=(1.32,1.98,2.55,2.62,3.12,3.75,4.05)
for a,b in zip(ST[:-1],ST[1:]):
    k="glass" if b<3.8 and not a==2.55 else "paint"; ra,rb=crib(a),crib(b)
    for lo,hi,o in ((0,2,(-1,.2,0)),(2,3,(-.6,1,0)),(3,5,(0,1,-.4)),(5,6,(.6,1,0)),(6,8,(1,.2,0))): grid("canopy",[ra[lo:hi+1],rb[lo:hi+1]],kind=k,out=o,den=1.3)
for s in (1.34,1.97,2.55,3.11,3.73): grid("canopy",[crib(s-.028,.012),crib(s+.028,.012)],kind="frame",out=(0,1,0))
for a,b in zip(ST[:-1],ST[1:]):
    for i in (2,6,3,5): grid("canopy",[[tuple(V3(crib(s,.010)[i])+V3((0,o,0)) + V3((0,0,0))) for s in (a,b)] for o in (-.020,.020)],kind="frame",out=(-1 if i<4 else 1,.6,0))
    for i in (0,8): grid("canopy",[[tuple(V3(crib(s,.012)[i])+V3((0,o,0))) for s in (a,b)] for o in (-.05,.035)],kind="frame",out=(-1 if i<4 else 1,0,0))
part("seat"); panel("seat",0,2.02,1.62,.28); seat("seat",0,2.26,2.24); panel("seat",0,2.38,2.86,.30); seat("seat",0,2.76,3.40); crew("pilot_r",0,2.26,2.22); crew("pilot_l",0,2.76,3.38)
caps("canopy",crib(4.045),"paint",(0,0,1)); quad("canopy",Pt(-.42,1.96,2.60),Pt(.42,1.96,2.60),Pt(.36,2.52,2.60),Pt(-.36,2.52,2.60),"dark",(0,0,-1))
# ---------------------------------------------------------------- engines on the shoulders with the cooled exhausts
for sg in (-1,1):
    oval("body",.92,[(4.92,0,2.34,.17,.19),(4.98,0,2.34,.25,.27),(5.15,0,2.34,.31,.33),(5.7,0,2.35,.34,.36),(6.6,0,2.35,.34,.36),(7.0,.0,2.35,.31,.33)],"skin",sg)
    M.blob("body",(sg*.92,2.34,4.96),(.11,.12,.22),"dark",16,9); caps("body",[Pt(sg*.92+math.cos(t)*.20,2.34+math.sin(t)*.22,4.975) for t in np.linspace(0,2*math.pi,21)[:-1]],"bore")
    for i,(x0,y0) in enumerate(((.82,2.52),(1.02,2.38),(.90,2.18))):                        # three flattened nozzles, bent outwards
        a=V3(Pt(sg*x0,y0,6.85)); b=V3(Pt(sg*(x0+.16),y0-.02,7.45)); g=lambda c,w,h:[tuple(c+V3((math.cos(t)*w,math.sin(t)*h,0))) for t in np.linspace(0,2*math.pi,17)[:-1]]
        grid("body",[g(a,.17,.13),g((a+b)/2,.17,.12),g(b,.15,.10)],True,"burnt"); caps("body",g(b+V3((0,0,-.004)),.13,.085),"bore",(sg*.3,0,1))
    box("body",Pt(sg*.58,2.34,5.75),(.10,.20,.62),"skin",bev=.05)
    for z in (5.45,5.75,6.05): box("body",Pt(sg*1.262,2.36,z),(.006,.10,.09),"dark")
grid("body",[[Pt(math.copysign(abs(math.cos(t))**.75,math.cos(t))*w,2.18+max(0,math.sin(t))**.75*(h-2.18) if math.sin(t)>0 else 2.05,s) for t in np.linspace(0,2*math.pi,25)[:-1]] for s,w,h in ((3.95,.36,2.86),(4.3,.42,3.02),(4.8,.44,3.10),(5.5,.44,3.10),(6.2,.40,3.00),(7.0,.30,2.80),(7.9,.18,2.56),(8.7,.06,2.34))],True,"skin")
lathe("body",[(3.06,.34),(3.16,.28),(3.40,.18)],"dark",22,"y",(0,0,0)); part("mast",Pt(0,3.2,5.15),(0,1,0)); lathe("mast",[(3.36,.13),(3.52,.12),(3.54,.27),(3.62,.27),(3.64,.13),(MY-.1,.12)],"steel",18,"y")
rotor(R,4,.533,.72,tip="swept",hr=.27)
part("dome",Pt(0,4.4,5.15),(0,1,0)); lathe("dome",[(MY+.12,.09),(4.24,.085)],"steel",14,"y"); lathe("dome",[(4.22,.10),(4.25,.34),(4.33,.53),(4.44,.60),(4.55,.55),(4.64,.40),(4.69,.20),(4.70,.002)],"radar",32,"y")
# ---------------------------------------------------------------- wings and stores
for sg,d in ((-1,"l"),(1,"r")):
    wy=1.74; plane("body",[(Pt(sg*x,wy+.05,LE),Pt(sg*x,wy,LE+c),t) for x,LE,c,t in ((.60,4.62,1.12,.16),(1.6,4.70,1.00,.14),(2.56,4.80,.88,.12))]); n=part("stores_"+d,Pt(sg*2.0,wy,5.2),(1,0,0))
    for x in (1.42,2.24): box(n,Pt(sg*x,wy-.20,5.24),(.05,.16,.44),"skin",bev=.03)
    x=1.42; rocketpod(n,sg*x,wy-.58,4.42,6.05,.205,((0,1,0),(.082,6,0),(.158,12,.26)),tail=.9)
    x=2.24; box(n,Pt(sg*x,wy-.52,5.24),(.045,.17,.66),"dark",bev=.02)
    for iy,y in enumerate((wy-.40,wy-.68)):
        box(n,Pt(sg*x,y,5.24),(.20,.022,.60),"dark")
        for iq,q in enumerate((-.17,.17)): hellfire(part("hf_%d"%((iy*2+iq)*2+(sg<0)),Pt(sg*2.0,wy,5.2)),sg*x+q,y-.12,4.42)
    box("body",Pt(sg*2.59,wy+.02,5.2),(.035,.07,.34),"skin",bev=.02); M.blob("body",(sg*2.62,wy+.03,4.90),(.035,.04,.07),"navl" if sg<0 else "navr",8,5)
    # fixed main leg with a trailing arm
    n="gear_"+d; part(n,Pt(sg*.70,1.05,3.55)); cyl(n,Pt(sg*.52,1.00,3.40),Pt(sg*.98,.60,3.72),.075,"skin",12); cyl(n,Pt(sg*.98,.62,3.70),Pt(sg*1.02,.34,3.95),.065,"skin",12); cyl(n,Pt(sg*.98,.66,3.72),Pt(sg*.80,1.40,3.98),.045,"chrome",10); cyl(n,Pt(sg*.85,.34,3.95),Pt(sg*1.05,.34,3.95),.045,"steel",8)
    part("wheel_"+d,Pt(sg*1.02,.34,3.95)); M.wheel("wheel_"+d,sg*1.06,3.95,.34,.12)
    # stabilator
    plane("body",[(Pt(sg*x,1.86,13.75+.06*x),Pt(sg*x,1.84,14.75),.10-.02*x) for x in (.06,.9,1.72)],"fin")
# ---------------------------------------------------------------- fin, tail rotor of two crossed pairs, tail wheel
LEf=lambda h:12.95+.52*h; TEf=lambda h:14.35+.26*h
plane("body",[((0,2.02+h,LEf(h)-5.15),(0,2.02+h,TEf(h)-5.15),.26-.06*h) for h in (0,.5,1.0,1.5,1.78)],"fin")
cyl("body",Pt(0,3.24,13.98),Pt(-.40,3.24,13.98),.10,"steel",14); M.blob("body",(.02,3.24,13.98),(.15,.17,.26),"fin",14,8); tailrotor(Pt(-.50,3.24,13.98),1.40,(0,180,55,235),.25)
n=part("gear_nose",Pt(0,1.62,13.35)); cyl(n,Pt(0,1.66,13.10),Pt(0,.42,14.00),.055,"skin",12); cyl(n,Pt(0,1.66,13.95),Pt(0,.60,13.92),.040,"chrome",10); cyl(n,Pt(0,.45,14.0),Pt(0,.24,14.10),.05,"steel",8); cyl(n,Pt(-.09,.24,14.10),Pt(.09,.24,14.10),.03,"steel",8); part("wheel_nose",Pt(0,.24,14.10)); M.wheel("wheel_nose",0,14.10,.24,.07)
# ---------------------------------------------------------------- nose: the night-vision ball above the sight drum
part("ball",Pt(0,1.34,.36),(0,1,0)); lathe("ball",[(1.06,.16),(1.08,.27),(1.50,.27),(1.53,.18),(1.53,.002)],"dark",26,"y",(0,0,.36-5.15)); lathe("ball",[(1.06,.16),(1.06,.002)],"dark",26,"y",(0,0,.36-5.15),(0,-1,0))
for x,w,y,h in ((-.115,.085,1.29,.13),(.125,.07,1.34,.075)): box("ball",Pt(x,y,.13),(w+.02,h+.02,.05),"dark",bev=.01); quad("ball",Pt(x-w,y+h,.078),Pt(x+w,y+h,.078),Pt(x+w,y-h,.078),Pt(x-w,y-h,.078),"lens",(0,0,-1))
box("body",Pt(0,1.62,.42),(.12,.08,.14),"dark",bev=.03); M.blob("body",(0,1.76,.36),(.14,.12,.15),"dark",18,10); quad("body",Pt(-.07,1.82,.215),Pt(.07,1.82,.215),Pt(.07,1.71,.212),Pt(-.07,1.71,.212),"lens",(0,0,-1))
# ---------------------------------------------------------------- chain gun
part("turret",Pt(0,.84,2.25),(0,1,0)); lathe("body",[(.92,.26),(.80,.24)],"dark",22,"y",(0,0,2.25-5.15)); box("turret",Pt(0,.72,2.25),(.19,.10,.17),"dark",bev=.04)
for sg in (-1,1): box("turret",Pt(sg*.15,.60,2.12),(.025,.11,.22),"dark",bev=.02)
part("gun",Pt(0,.58,2.10),(1,0,0)); box("gun",Pt(0,.58,2.18),(.085,.08,.34),"steel",bev=.02); cyl("gun",Pt(0,.58,1.86),Pt(0,.58,.86),.030,"steel",14); cyl("gun",Pt(0,.58,1.86),Pt(0,.58,1.52),.052,"dark",14); cyl("gun",Pt(0,.58,.90),Pt(0,.58,.74),.045,"dark",14); lathe("gun",[(.738-5.15,.030),(.738-5.15,.002)],"bore",12,"z",(0,.58,0),(0,0,-1)); cyl("gun",Pt(.10,.62,2.32),Pt(.22,.86,2.40),.05,"dark",8)
for s in (9.0,10.6): box("body",Pt(0,B.TP(s)+.09,s),(.012,.10,.10),"dark",rot((1,0,0),-20),0)
for sg in (-1,1):
    for i in range(5):
        for j in range(3): box("body",Pt(sg*(B.W(8.9)-.012),1.66+j*.09,8.62+i*.11),(.03,.032,.040),"dark")
    M.blob("body",(sg*.52,1.62,1.25),(.07,.07,.10),"dark",10,6); box("body",Pt(sg*.62,.93,3.2),(.16,.012,.30),"steel")

wave=waves(64); OD=np.array((106,106,82.)); OD2=np.array((78,82,67.)); MONO,NUM,WARN=label("MONOLITH"),label("LONGBOW 64"),label("DANGER")
FL={**L.FLAT,"radar":(98,99,82),"paint":(94,95,75),"frame":(50,53,46),"pod":(100,101,82)}
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); grain=r.normal(0,1,X.shape)[...,None]; pt=g["part"]
    if k in("skin","fin","paint"):
        e=np.clip(wave(X,Y,Z,0,8,.6)*.5+.45,0,1)[...,None]; c=OD*(1-e*.45)+OD2*e*.45
        if pt=="body":
            ln=np.zeros(X.shape,bool); side=np.abs(Ny)<.75
            for z in (1.0,1.9,2.75,3.55,4.35,5.4,6.35,7.3,8.3,9.6,11.0,12.4,13.4): ln|=np.abs(Z-z)<px*1.1
            ln|=(np.abs(Y-1.34)<px)&(Z>1.5)&(Z<6.9)&side; ln|=(np.abs(Y-2.42)<px)&(Z>4.0)&(Z<7.2)
            c=np.where(ln[...,None],c*.60,c); riv=((Z*15)%1<.16)&((Y*15)%1<.16)&side; c=np.where(riv[...,None],c*.86,c); sd=np.where(X>0,-1,1)
            for a,b,y0,y1 in ((2.0,2.65,1.10,1.58),(3.70,4.25,1.10,1.58),(4.5,5.3,1.08,1.26)): q=rrect(Z,Y,a,b,y0,y1,.05); c=np.where(((ax>.6)&side&(np.abs(q)<.010))[...,None],c*.55,c)
            c=stamp(c,(sd*(Z-10.55)+.55)/1.1,(2.00-Y)/.19,(ax>.12)&side&(Z>9.9)&(Z<11.2)&(ax<.5),MONO,(28,30,26),.85); c=stamp(c,(sd*(Z-3.18)+.34)/.68,(1.42-Y)/.12,(ax>.6)&side&(Z>2.7)&(Z<3.6)&(ax<1),NUM,(28,30,26),.85)
            c=stamp(c,(sd*(Z-12.65)+.22)/.44,(2.0-Y)/.11,(ax>.1)&side&(Z>12.3)&(Z<13)&(ax<.4),WARN,(170,60,44),.8)
            s=np.clip(1-np.abs(Z-7.9)/.8,0,1)*np.clip((ax-.2)*4,0,1)*np.clip((Y-1.9)*3,0,1); c=c*(1-.45*s[...,None])
        c=c*(1+.05*wave(X,Y,Z,12,24,3.2))[...,None]
        d=np.clip((1.25-Y)/.45,0,1)*np.clip(.5+.35*wave(X,Y,Z,2,12,3),0,1); c=c+(np.array((126,112,88.))-c)*(d*.35)[...,None]
        return c+grain*1.4
    return plain(k,g,X,Y,Z,U,V,wave,grain,R,FL)
if __name__=="__main__": M.finish("ah64",painter,96)
