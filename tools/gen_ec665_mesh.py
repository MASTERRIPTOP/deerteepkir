# -*- coding: utf-8 -*-
"""Eurocopter Tiger HAD in metres: fuselage 14.1, rotor 13.0 with four blades. Slim as a knife, the sight on the roof, end plates on the tailplane."""
from helipaint import *
setup(4.85); R=6.5; MY=3.86
B=Body([(.3,.10),(.55,.25),(1.0,.39),(1.6,.47),(2.6,.51),(4.0,.54),(5.6,.55),(6.8,.46),(8.2,.32),(10,.24),(12,.19),(13.5,.13)],
       [(.3,1.48),(.55,1.66),(1.0,1.80),(1.6,1.92),(2.6,2.08),(3.6,2.38),(4.3,2.60),(5.4,2.64),(6.6,2.55),(7.6,2.36),(8.4,2.22),(10,2.18),(12,2.22),(13.5,2.28)],
       [(.3,1.30),(.55,1.12),(1.0,.97),(1.6,.87),(2.6,.80),(4.0,.78),(5.6,.80),(6.8,.96),(8.2,1.34),(10,1.60),(12,1.78),(13.5,1.94)],mid=.5,eu=3.0,el=3.4,n=34)
part("body"); ribs("body",B,(.3,.4,.55,.75,1.0,1.3,1.6,2.1,2.6,3.1,3.6,4.1,4.6,5.2,5.8,6.4,7.0,7.6,8.2,9,10,11,12,12.8,13.5),c0="dark")
cyl("body",Pt(-.05,1.42,.30),Pt(-.05,1.42,-.55),.018,"steel",8)
# canopy: flat panes, the pilot in front, the gunner above him
cw=lambda s:float(np.interp(s,(1.10,1.8,2.9,3.95),(.36,.445,.485,.42))); sill=smooth([(1.10,1.80),(1.8,1.90),(2.6,2.04),(3.3,2.24),(3.95,2.50)]); top=lambda s:float(np.interp(s,(1.10,1.80,2.42,2.50,3.0,3.62,3.95),(1.86,2.46,2.64,2.66,3.02,3.08,2.94)))
def crib(s,o=0.):
    w,b,t=cw(s)+o,sill(s),top(s)+o; k=.78 if s>1.9 else .90; h=b+(t-b)*.86; return [Pt(-w,b,s),Pt(-w*(.55+.45*k),b+(h-b)*.55,s),Pt(-w*k,h,s),Pt(-w*k*.70,t,s),Pt(0,t+.014,s),Pt(w*k*.70,t,s),Pt(w*k,h,s),Pt(w*(.55+.45*k),b+(h-b)*.55,s),Pt(w,b,s)]
part("canopy"); ST=(1.10,1.80,2.42,2.50,3.0,3.62,3.95)
for a,b in zip(ST[:-1],ST[1:]):
    k="glass" if b<3.7 and a!=2.42 else "skin"; ra,rb=crib(a),crib(b)
    for lo,hi,o in ((0,2,(-1,.2,0)),(2,3,(-.6,1,0)),(3,5,(0,1,-.4)),(5,6,(.6,1,0)),(6,8,(1,.2,0))): grid("canopy",[ra[lo:hi+1],rb[lo:hi+1]],kind=k,out=o,den=1.3)
for s in (1.12,1.79,2.42,2.99,3.61): grid("canopy",[crib(s-.026,.012),crib(s+.026,.012)],kind="frame",out=(0,1,0))
for a,b in zip(ST[:-1],ST[1:]):
    for i in (2,6,3,5): grid("canopy",[[tuple(V3(crib(s,.010)[i])+V3((0,o,0))) for s in (a,b)] for o in (-.018,.018)],kind="frame",out=(-1 if i<4 else 1,.6,0))
    for i in (0,8): grid("canopy",[[tuple(V3(crib(s,.012)[i])+V3((0,o,0))) for s in (a,b)] for o in (-.05,.035)],kind="frame",out=(-1 if i<4 else 1,0,0))
caps("canopy",crib(3.945),"skin",(0,0,1))
# engine deck, exhausts turned up and out, mast with its fairing
grid("body",[[Pt(math.copysign(abs(math.cos(t))**.6,math.cos(t))*w,2.10+max(0,math.sin(t))**.6*(h-2.10) if math.sin(t)>0 else 2.0,s) for t in np.linspace(0,2*math.pi,29)[:-1]] for s,w,h in ((3.75,.40,2.86),(4.1,.60,3.14),(4.7,.70,3.24),(5.6,.72,3.22),(6.4,.66,3.08),(7.1,.50,2.84),(7.9,.28,2.54),(8.7,.08,2.30))],True,"skin")
for sg in (-1,1):
    quad("body",Pt(sg*.62,3.02,3.98),Pt(sg*.62,2.55,3.98),Pt(sg*.735,2.55,4.75),Pt(sg*.735,3.02,4.75),"dark",(sg,0,-.2)); a,b=V3(Pt(sg*.56,2.92,6.35)),V3(Pt(sg*.86,3.12,7.05)); g=lambda c,w,h:[tuple(c+V3((math.cos(t)*w,math.sin(t)*h,0))) for t in np.linspace(0,2*math.pi,17)[:-1]]
    grid("body",[g(a,.20,.18),g((a+b)/2,.20,.17),g(b,.17,.14)],True,"burnt"); caps("body",g(b+V3((0,0,-.004)),.15,.12),"bore",(sg*.4,.2,1))
lathe("body",[(3.14,.32),(3.24,.24),(3.42,.16)],"dark",22,"y"); part("mast",Pt(0,3.2,4.85),(0,1,0)); lathe("mast",[(3.36,.13),(3.52,.12),(3.54,.25),(3.61,.25),(3.63,.12),(MY-.1,.11)],"steel",18,"y"); rotor(R,4,.50,.62,tip="swept",hr=.24)
part("ball",Pt(0,3.30,3.72),(0,1,0)); box("body",Pt(0,3.10,3.75),(.16,.10,.20),"skin",bev=.04); lathe("ball",[(3.16,.17),(3.20,.22),(3.46,.22),(3.52,.14),(3.53,.002)],"dark",24,"y",(0,0,3.72-4.85)); box("ball",Pt(0,3.33,3.53),(.15,.10,.06),"dark",bev=.02); quad("ball",Pt(-.12,3.41,3.466),Pt(.12,3.41,3.466),Pt(.12,3.26,3.466),Pt(-.12,3.26,3.466),"lens",(0,0,-1))
for sg,d in ((-1,"l"),(1,"r")):                            # stub wings droop; pods inside, Hellfires outside, Mistrals at the tips
    wy=1.72; plane("body",[(Pt(sg*x,wy-.10*(x-.5),LE),Pt(sg*x,wy-.10*(x-.5)-.03,LE+c),t) for x,LE,c,t in ((.50,4.45,1.08,.15),(1.4,4.55,.94,.13),(2.28,4.66,.80,.11))]); n=part("stores_"+d,Pt(sg*1.8,wy-.15,4.95),(1,0,0)); y0=wy-.10*(1.25-.5)
    x=1.20; box(n,Pt(sg*x,y0-.20,4.98),(.045,.14,.42),"skin",bev=.03); rocketpod(n,sg*x,y0-.55,4.10,5.80,.215,((.0,1,0),(.085,7,0),(.165,14,.2)),tail=.9)
    x=1.98; box(n,Pt(sg*x,y0-.26,4.98),(.045,.14,.50),"dark",bev=.02)
    for iy,y in enumerate((y0-.42,y0-.70)):
        box(n,Pt(sg*x,y,4.98),(.18,.02,.55),"dark")
        for iq,q in enumerate((-.16,.16)): hellfire(part("hf_%d"%((iy*2+iq)*2+(sg<0)),Pt(sg*1.8,wy-.15,4.95)),sg*x+q,y-.12,4.18)
    tubes("body",[(sg*2.36,wy-.18+.10*k) for k in (-.9,.9)],4.35,6.15,.055); M.blob("body",(sg*2.34,wy-.18,4.62),(.03,.035,.06),"navl" if sg<0 else "navr",8,5)
    n="gear_"+d; part(n,Pt(sg*.70,1.02,3.30)); cyl(n,Pt(sg*.50,.98,3.15),Pt(sg*1.02,.62,3.45),.075,"skin",12); cyl(n,Pt(sg*1.02,.64,3.43),Pt(sg*1.10,.33,3.65),.06,"skin",12); cyl(n,Pt(sg*1.0,.68,3.45),Pt(sg*.72,1.40,3.75),.042,"chrome",10); cyl(n,Pt(sg*.92,.33,3.65),Pt(sg*1.14,.33,3.65),.045,"steel",8); part("wheel_"+d,Pt(sg*1.10,.33,3.65)); M.wheel("wheel_"+d,sg*1.14,3.65,.33,.12)
    plane("body",[(Pt(sg*x,2.10,11.72),Pt(sg*x,2.08,12.50),.09) for x in (.05,.9,1.78)],"fin"); plane("body",[(Pt(sg*1.80,2.10+h,11.62+.30*abs(h)+.10),Pt(sg*1.80,2.10+h,12.62-.02*abs(h)),.06) for h in (-.55,-.2,.2,.62)],"fin")
    for i in range(4): box("body",Pt(sg*(B.W(9)-.01),1.72,8.75+i*.14),(.03,.10,.045),"dark")
plane("body",[((0,2.05+h,12.05+.62*h-4.85),(0,2.05+h,13.55+.38*h-4.85),.20-.05*h) for h in (0,.45,.9,1.35)],"fin"); plane("body",[((0,2.0-h,12.6+.35*h-4.85),(0,2.0-h,13.6+.10*h-4.85),.14) for h in (0,.6,1.1)],"fin")
cyl("body",Pt(0,3.02,13.15),Pt(.36,3.02,13.15),.09,"steel",14); M.blob("body",(.02,3.02,13.12),(.13,.15,.24),"fin",14,8); tailrotor(Pt(.44,3.02,13.15),1.35,(0,120,240),.24,sg=1)
n=part("gear_nose",Pt(0,1.2,12.75)); cyl(n,Pt(0,1.10,12.72),Pt(0,.40,13.10),.045,"skin",12); cyl(n,Pt(-.08,.21,13.16),Pt(.08,.21,13.16),.03,"steel",8); cyl(n,Pt(0,.45,13.06),Pt(0,.21,13.16),.045,"steel",8); part("wheel_nose",Pt(0,.21,13.16)); M.wheel("wheel_nose",0,13.16,.21,.07)
part("turret",Pt(0,.82,1.55),(0,1,0)); lathe("body",[(.92,.25),(.82,.23)],"dark",22,"y",(0,0,1.55-4.85)); box("turret",Pt(0,.73,1.58),(.17,.10,.20),"dark",bev=.04); part("gun",Pt(0,.62,1.45),(1,0,0)); box("gun",Pt(0,.62,1.50),(.08,.075,.30),"steel",bev=.02); cyl("gun",Pt(0,.62,1.22),Pt(0,.62,.10),.028,"steel",14); cyl("gun",Pt(0,.62,1.22),Pt(0,.62,.90),.046,"dark",14); cyl("gun",Pt(0,.62,.16),Pt(0,.62,-.02),.042,"dark",14)
for s in (9.4,11.0): box("body",Pt(0,B.TP(s)+.08,s),(.012,.09,.10),"dark",rot((1,0,0),-20),0)
J.COCK.clear(); MK=J.Marks(); MK.add(J.kreuz(),"side",(9.6,1.92),.42,parts=("body",)); MK.add(J.text("74+31",(28,30,28)),"side",(10.7,1.94),.78,parts=("body",)); MK.add(J.text("HEER",(28,30,28)),"side",(3.0,1.44),.5,parts=("body",))
def camo(X,Y,Z,Ny,p,k):
    n=J.noise3(X*1.2,Z+Y,3.6,61); m=J.noise3(X+5,Z-Y,3.1,62); return np.where((n>.06)[...,None],np.array((70,80,60.)),np.where((m>.10)[...,None],np.array((46,48,46.)),np.array((104,92,70.))))
if __name__=="__main__": M.finish("ec665",mix((84,88,68),(84,88,68),R,65,lines=(.9,1.7,2.55,3.4,4.3,5.2,6.2,7.2,8.3,9.4,10.6,11.8,12.8),butts=(1.0,1.8),fin_lines=(2.5,3.0),camo=camo,marks=MK,flat=dict(frame=(44,50,42),glass=(70,88,82),pod=(74,82,62)),wear=.8),96)
