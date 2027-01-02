# -*- coding: utf-8 -*-
"""Two helicopters of the third hundred: the Black Shark with one man in it and the Little Bird that carries men on its boards. python3 h_helis2.py <id>; python3 h_helis2.py java writes the table of all of them."""
from h_helis import *
import h_helis as HH
@heli("ka50","Ка-50 «Чёрная акула»","Ka-50 Black Shark",4.85,7.25,mass=9800,ix=5.8e4,iy=5.4e4,iz=1.25e4,cg=1.72,low=3.56,top=4.78,blades=3,coax=1,vFwd=92,vSide=32,vBack=27,climb=16.2,accel=5.1,agile=1.55,yawRate=2.3,wheels=(-2.85,1.34,1.55),
      hull=[(0,1.4,-4.7),(0,.80,-3.4),(0,.72,1.4),(0,1.6,7.2),(0,4.0,8.0),(-3.4,1.7,.3),(3.4,1.7,.3),(0,2.9,-2)],names=("gun30","s8","vikhr"),kinds=(3,4,5),max=(460,40,12),crate=(120,10,3),gunSpread=.0024,barrel=2.4,gunArc=(.16,.62,.07),podArc=(.05,.40,.09),
      gun=(.80,1.10,-1.3),eye=(0,2.36,-2.35),sight=(0,1.24,-4.5),rockets=[(1.75,1.22,-.7)],missiles=[(2.42,1.36,-.9),(2.66,1.36,-.9),(2.42,1.14,-.9),(2.66,1.14,-.9),(2.42,.92,-.9),(2.66,.92,-.9)],seats=[],box=(1.1,-1.1,1.6,-4.8,8.6),soft=.60,flares=16,camera=17,tone=1.0,exit=(-2.0,0,-2.6))
def ka50(k):
    begin(k); m=k["mast"]; B=Body([(0,.06),(.3,.26),(.9,.40),(1.8,.52),(3.2,.60),(6.2,.62),(7.8,.52),(9.6,.36),(11.6,.24),(13.2,.12)],[(0,1.42),(.3,1.62),(.9,1.80),(1.6,1.96),(2.6,2.30),(3.6,2.72),(5.8,2.78),(7.4,2.62),(9.4,2.40),(11.4,2.32),(13.2,2.30)],[(0,1.30),(.3,1.08),(.9,.92),(1.8,.80),(3.4,.72),(6.2,.74),(7.8,1.02),(9.6,1.42),(11.6,1.74),(13.2,2.02)],mid=.5,eu=2.8,el=3.4,n=34)
    ribs("body",B,(0,.12,.3,.6,.9,1.3,1.8,2.3,2.8,3.3,3.9,4.6,5.4,6.2,7,7.8,8.8,9.8,10.8,11.8,12.6,13.2)); part("canopy")
    # one cockpit, plates of flat armoured glass
    lo=[Pt(-.40,1.90,1.55),Pt(.40,1.90,1.55),Pt(.47,2.50,3.62),Pt(-.47,2.50,3.62)]; hi=[Pt(-.29,2.80,2.36),Pt(.29,2.80,2.36),Pt(.33,2.92,3.16),Pt(-.33,2.92,3.16)]; q=lambda a,b,c,d,o,kd="glass":quad("canopy",a,b,c,d,kd,o)
    q(lo[0],lo[1],hi[1],hi[0],(0,.5,-1)); q(hi[0],hi[1],hi[2],hi[3],(0,1,0),"skin"); q(lo[3],lo[2],hi[2],hi[3],(0,.4,1),"skin")
    for a,b in((0,3),(1,2)): q(lo[a],lo[b],hi[b],hi[a],(-1 if a==0 else 1,.3,0))
    for a,b in((lo[0],hi[0]),(lo[1],hi[1]),(lo[2],hi[2]),(lo[3],hi[3]),(hi[0],hi[1]),(hi[1],hi[2]),(hi[2],hi[3]),(hi[3],hi[0]),(lo[0],lo[1]),(lo[1],lo[2]),(lo[3],lo[0])): cyl("canopy",a,b,.030,"frame",6)
    hump([(3.3,.30,2.98),(3.8,.50,3.24),(4.8,.58,3.32),(6.0,.50,3.22),(7.2,.32,2.92),(8.6,.10,2.56)],2.62)
    for sg in(-1,1):
        d="l" if sg<0 else "r"; oval("body",.92,[(3.35,0,2.76,.26,.27),(3.6,0,2.76,.32,.33),(4.8,0,2.76,.35,.35),(6.0,0,2.72,.32,.33),(6.6,0,2.68,.23,.25)],"skin",sg); z=3.30-m; lathe("body",[(z,.26),(z-.12,.24),(z-.24,.12),(z-.26,.002)],"dark",18,"z",(sg*.92,2.76,0),(0,0,-1)); exhaust((sg*1.02,2.72,6.0),(sg*1.40,2.74,6.6),.21,.23)
        wy=1.82; plane("body",[(Pt(sg*x,wy-.07*(x-.5),LE),Pt(sg*x,wy-.07*(x-.5)-.03,LE+c),t) for x,LE,c,t in((.55,4.35,1.30,.17),(1.8,4.48,1.10,.14),(3.35,4.66,.86,.10))]); n=part("stores_"+d,Pt(sg*2.0,wy-.2,5.0),(1,0,0)); box(n,Pt(sg*1.75,1.58,5.05),(.05,.15,.42),"skin",bev=.03); rocketpod(n,sg*1.75,1.22,4.2,5.9,.225,((.0,1,0),(.085,7,0),(.17,12,.2)),tail=.85); box(n,Pt(sg*2.54,1.56,5.05),(.05,.12,.42),"dark",bev=.02)
        for iy,y in enumerate((1.36,1.14,.92)): box(n,Pt(sg*2.54,y+.105,5.0),(.22,.016,.50),"dark"); [tubes(part("hf_%d"%((iy*2+iq)*2+(sg<0)),Pt(sg*2.0,wy-.2,5.0)),[(sg*x,y)],3.95,6.35,.078) for iq,x in enumerate((2.42,2.66))]
        lathe("body",[(4.42-m,.02),(4.55-m,.09),(5.6-m,.09),(5.85-m,.03)],"skin",16,"z",(sg*3.40,1.62,0)); M.blob("body",(sg*3.44,1.62,4.75),(.07,.05,.10),"navl" if sg<0 else "navr",10,6)
        n="gear_"+d; part(n,Pt(sg*.62,1.0,6.3)); cyl(n,Pt(sg*.60,1.05,6.2),Pt(sg*1.20,.44,6.4),.06,"skin",12); cyl(n,Pt(sg*.62,1.62,6.3),Pt(sg*1.18,.52,6.4),.05,"chrome",12); part("wheel_"+d,Pt(sg*1.30,.40,6.4)); M.wheel("wheel_"+d,sg*1.33,6.4,.40,.14)
        plane("body",[(Pt(sg*x,2.28,9.7+.10*x),Pt(sg*x,2.28,10.7),t) for x,t in((.2,.10),(1.0,.09),(1.72,.07))],"fin"); plane("body",[(Pt(sg*1.74,2.28+h,9.72+.36*abs(h)),Pt(sg*1.74,2.28+h,11.0+.05*h),.07) for h in(-.62,0,.55,1.05)],"fin")
    n=part("gear_nose",Pt(0,1.0,2.0)); cyl(n,Pt(0,1.0,2.0),Pt(0,.30,2.0),.05,"chrome",12); [M.wheel(part("wheel_nose",Pt(0,.28,2.0)) if sg<0 else "wheel_nose",sg*.13,2.0,.28,.09) for sg in(-1,1)]
    fin_([(2.2,11.2,13.0,.14),(3.0,11.9,13.4,.12),(3.8,12.5,13.7,.09),(4.25,12.9,13.8,.07)]); fin_([(1.86,11.6,13.0,.10),(1.45,12.2,13.0,.06)]); lathe("body",[(3.24,.44),(3.38,.30),(3.48,.22)],"dark",22,"y"); part("mast",Pt(0,3.34,m),(0,1,0)); lathe("mast",[(3.36,.19),(3.5,.16),(4.0,.15),(4.64,.13)],"steel",18,"y"); rotor(k["r"],3,.52,.92,tip="swept",hr=.34)
    # the window of the sight in the nose, the gun on the right side
    box("body",Pt(0,1.62,.62),(.20,.15,.30),"skin",bev=.05); quad("body",Pt(-.15,1.72,.312),Pt(.15,1.72,.312),Pt(.15,1.52,.312),Pt(-.15,1.52,.312),"lens",(0,0,-1)); cyl("body",Pt(0,1.34,.2),Pt(0,1.32,-1.15),.022,"steel",8); part("ball",Pt(0,.98,.95),(0,1,0)); lathe("ball",[(.86,.10),(.90,.15),(1.02,.15),(1.05,.002)],"dark",18,"y",(0,0,.95-m)); quad("ball",Pt(-.08,1.0,.80),Pt(.08,1.0,.80),Pt(.08,.91,.80),Pt(-.08,.91,.80),"lens",(0,0,-1))
    part("turret",Pt(.80,1.12,3.9),(0,1,0)); box("turret",Pt(.72,1.12,3.9),(.10,.22,.36),"dark",bev=.04); part("gun",Pt(.86,1.10,3.8),(1,0,0)); box("gun",Pt(.86,1.10,3.75),(.09,.11,.46),"steel",bev=.03); cyl("gun",Pt(.86,1.10,3.3),Pt(.86,1.10,1.48),.036,"steel",14,r2=.029); cyl("gun",Pt(.86,1.10,1.50),Pt(.86,1.10,1.28),.050,"dark",14); [box("body",Pt(sg*.30,2.56,8.4+i*.5),(.10,.03,.18),"dark",rot((0,0,1),-sg*30),.01) for sg in(-1,1) for i in range(2)]
    MK=J.Marks(); MK.add(STAR(),"side",(8.3,1.96),.50,parts=("body",)); MK.add(J.text("ЧЁРНАЯ АКУЛА",(196,200,202)),"side",(10.0,1.96),1.6,parts=("body",)); MK.add(J.text("50",(206,40,44),stroke=6,edge=(210,212,212)),"side",(2.55,1.36),.44,parts=("body",)); MK.add(J.monolith((200,40,44)),"side",(5.4,1.36),.44,parts=("body",))
    def camo(X,Y,Z,Ny,p,kd):
        c=np.ones(X.shape+(3,))*np.array((50,54,60.))                               # teeth of a shark under the nose
        mouth=(np.abs(Y-(1.20+.05*(Z-.9)))<.17*np.clip((Z-.25)*2.2,0,1)*np.clip((2.0-Z)*2.2,0,1))&(Z>.25)&(Z<2.0)&(np.abs(X)>.12); up=Y-(1.20+.05*(Z-.9)); t=np.abs(((Z*7.5)%1)-.5)*2; teeth=mouth&((up>.17*(1-t*.75)-.02)|(up<-.17*(1-t*.75)+.02)); c=np.where(mouth[...,None],np.array((168,30,34.)),c); return np.where(teeth[...,None],np.array((232,232,226.)),c)
    M.finish("ka50",mix((50,54,60),(50,54,60),k["r"],50,lines=tuple(np.arange(.9,13,.95)),butts=(1.0,1.7,2.4),fin_lines=(2.9,3.5),camo=camo,marks=MK,flat=dict(glass=(56,66,74),frame=(40,43,47),pod=(58,62,66),missile=(78,82,84)),wear=.7,dark=.72),120)
# ================================================================= the Little Bird
@heli("ah6","AH-6 «Литтл Бёрд»","AH-6 Little Bird",2.05,4.17,mass=1900,ix=5.2e3,iy=5.0e3,iz=1.3e3,cg=1.12,low=2.52,top=2.52,blades=5,retracts=0,vFwd=74,vSide=32,vBack=25,climb=12.5,accel=5.6,agile=2.1,yawRate=2.9,drag=.4,wheels=(-1.1,1.02,.95),
      hull=[(0,.95,-1.95),(0,.50,-1.3),(0,.42,.6),(0,1.5,4.2),(0,2.3,4.9),(-1.2,.75,0),(1.2,.75,0),(0,1.9,-.6)],tail=(-.30,1.72,4.95),tailGear=6.2,names=("minigun","hydra","hellfire"),kinds=(2,4,19),max=(2000,14,4),crate=(500,7,2),gunEvery=1,gunSpread=.0055,barrel=.7,gunArc=(.10,.40,.14),podArc=(.05,.34,.09),
      gun=(1.02,.86,-1.1),eye=(-.32,1.42,-1.10),sight=(0,.62,-1.75),rockets=[(1.34,.88,-.55)],missiles=[(1.60,.96,-.45),(1.60,.78,-.45)],seats=[(.32,1.42,-1.10)]+[(sg*.98,1.15,-.45+i*.62) for i in range(2) for sg in(-1,1)],troops=4,open=1,side=0,box=(.85,-.6,.95,-2.0,5.4),soft=1.35,flares=6,camera=11,loud=.92,tone=1.28,exit=(-1.7,0,-1.0))
def ah6(k):
    begin(k); m=k["mast"]; B=Body([(0,.05),(.12,.28),(.4,.50),(.9,.67),(1.6,.72),(2.3,.66),(3.0,.48),(3.5,.29),(4.1,.17),(7.0,.09)],[(0,1.02),(.12,1.28),(.4,1.56),(.9,1.86),(1.5,2.00),(2.2,2.02),(3.0,1.94),(3.6,1.84),(4.3,1.78),(7.0,1.76)],[(0,.92),(.12,.70),(.4,.54),(.9,.44),(1.6,.42),(2.2,.52),(2.9,.90),(3.5,1.28),(4.1,1.46),(7.0,1.60)],mid=.48,eu=2.3,el=2.3,n=40)
    ribs("body",B,(0,.06,.12,.24,.4,.6,.8,1.0,1.25,1.5,1.75,2.0,2.3,2.6,2.9,3.2,3.5,3.8,4.1,4.8,5.6,6.4,7.0)); part("windows")
    for a,b in((4.4,9.7),(10.3,15.6)): pane(B,.22,1.06,a,b)
    for a,b in((-4.6,-.6),(20.6,24.6)): pane(B,.20,.72,a,b)
    winq(B,1.10,1.62,1.02,1.66); winq(B,1.80,2.30,1.06,1.60)
    [cyl("body",Pt(sg*(sidex(B,1.06,y0)+.01),y0,1.06),Pt(sg*(sidex(B,1.06,y1)+.01),y1,1.06),.014,"dark",6) for sg in(-1,1) for y0,y1 in((.62,1.0),(1.0,1.4),(1.4,1.8))]
    hump([(1.45,.18,2.14),(1.7,.32,2.30),(2.3,.34,2.32),(3.0,.24,2.14),(3.5,.08,1.92)],1.92); quad("body",Pt(-.14,2.06,1.60),Pt(.14,2.06,1.60),Pt(.12,2.22,1.66),Pt(-.12,2.22,1.66),"bore",(0,.2,-1)); exhaust((0,1.40,3.05),(0,1.30,3.62),.13,.15)
    lathe("body",[(2.26,.22),(2.34,.14),(2.40,.09)],"dark",18,"y"); mastof(2.34,2.46,.07); rotor(k["r"],5,.30,.34,hr=.17); skids(1.02,.75,3.35,.06,(1.25,2.65),.55,.040)
    for sg,d in((-1,"l"),(1,"r")):
        # the boards the men sit on, the gun and the rocket pod in front of them
        box("body",Pt(sg*.98,.70,1.95),(.20,.022,.86),"steel",bev=.01); [cyl("body",Pt(sg*.62,.62,s),Pt(sg*1.16,.68,s),.022,"dark",8) for s in(1.3,2.6)]; [box("body",Pt(sg*.98,.725,s),(.19,.006,.02),"dark") for s in(1.35,1.65,1.95,2.25,2.55)]; cyl("body",Pt(sg*.66,1.02,1.02),Pt(sg*1.62,1.00,1.02),.032,"dark",10)
        n=part("stores_"+d,Pt(sg*1.34,1.0,1.02),(1,0,0)); rocketpod(n,sg*1.34,.88,.42,1.72,.12,((.0,1,0),(.075,6,0)),tail=.8); [tubes(part("hf_%d"%(i*2+(sg<0)),Pt(sg*1.34,1.0,1.02)),[(sg*1.60,y)],.45,1.85,.075) for i,y in enumerate((.96,.78))]; box(n,Pt(sg*1.60,.87,1.05),(.02,.17,.10),"dark")
        [cyl("body",Pt(sg*(1.0+math.cos(a)*.030),.86+math.sin(a)*.030,.62),Pt(sg*(1.0+math.cos(a)*.030),.86+math.sin(a)*.030,.02),.010,"steel",6) for a in np.linspace(0,2*math.pi,7)[:-1]] if sg<0 else 0; box("body",Pt(sg*1.0,.86,.84),(.06,.065,.24),"dark",bev=.02) if sg<0 else 0
        plane("body",[(Pt(sg*x,2.52,6.35+.06*x),Pt(sg*x,2.52,6.95),t) for x,t in((.0,.07),(.5,.06),(.92,.05))],"fin"); plane("body",[(Pt(sg*.94,2.52+h,6.30+.35*abs(h)),Pt(sg*.94,2.52+h,7.0),.04) for h in(-.30,0,.30)],"fin")
    part("gun",Pt(1.0,.86,.9),(1,0,0)); box("gun",Pt(1.0,.86,.84),(.06,.065,.24),"dark",bev=.02); [cyl("gun",Pt(1.0+math.cos(a)*.030,.86+math.sin(a)*.030,.62),Pt(1.0+math.cos(a)*.030,.86+math.sin(a)*.030,.02),.010,"steel",6) for a in np.linspace(0,2*math.pi,7)[:-1]]
    fin_([(1.74,6.3,7.1,.09),(2.1,6.42,7.05,.08),(2.52,6.5,7.0,.06)]); fin_([(1.62,6.4,7.05,.07),(1.05,6.85,7.25,.04)]); lathe("body",[(6.9-m,.10),(7.1-m,.08),(7.16-m,.002)],"steel",14,"z",(0,1.70,0)); cyl("body",Pt(0,1.72,7.0),Pt(-.26,1.72,7.0),.045,"steel",12); tailrotor(Pt(-.30,1.72,7.0),.70,(0,180),.13,sg=-1,hubr=.06); part("ball",Pt(0,.50,.52),(0,1,0)); M.blob("ball",(0,.46,.50),(.13,.13,.13),"dark",18,10); quad("ball",Pt(-.07,.52,.37),Pt(.07,.52,.37),Pt(.07,.41,.37),Pt(-.07,.41,.37),"lens",(0,0,-1)); lights(.74,1.0,1.75)
    MK=J.Marks(); MK.add(J.monolith((190,40,44)),"side",(2.55,1.42),.30,parts=("body",)); MK.add(J.text("ПТИЦА",(120,124,120)),"side",(4.9,1.68),.70,parts=("body",)); MK.add(J.text("6",(120,124,120)),"side",(.80,.72),.10,parts=("body",))
    M.finish("ah6",mix((40,43,42),(36,39,38),k["r"],6,lines=tuple(np.arange(.6,7,.7)),butts=(.5,.9),fin_lines=(2.0,2.4),marks=MK,flat=dict(glass=(60,78,84),frame=(34,36,36),pod=(46,50,48),floor=(74,78,70),holdw=(96,100,92)),wear=.8,dark=.8),120)
# ================================================================= the Hind that was rebuilt in the south of Africa; its shape is in gen_superhind_mesh.py
@heli("superhind","Ми-24 «Суперхайнд»","Mi-24 Super Hind",6.40,8.65,mass=11500,ix=9.3e4,iy=8.9e4,iz=1.7e4,cg=1.75,low=4.08,top=4.08,blades=5,clockwise=1,vFwd=91,vSide=20,vBack=14,climb=12.2,accel=3.8,agile=.94,yawRate=1.25,wheels=(-3.65,1.5,1.5),
      hull=[(0,1.35,-7.1),(0,.66,-4.9),(0,.62,.5),(0,1.4,9.5),(0,4.3,10.4),(-3.3,.9,.3),(3.3,.9,.3),(0,2.9,-3.3)],tail=(-.46,4.10,9.9),tailGear=4.6,names=("gun20","s8","ingwe"),kinds=(3,4,5),max=(550,80,8),crate=(150,20,2),gunEvery=1,gunSpread=.0034,barrel=1.75,gunArc=(1.75,.78,.30),podArc=(.05,.40,.09),
      gun=(0,.70,-6.06),eye=(0,2.63,-3.48),sight=(0,1.15,-7.02),rockets=[(1.50,1.20,-.5),(2.22,1.00,-.5)],missiles=[(2.97,.90,-.7),(3.22,.90,-.7),(2.97,.65,-.7),(3.22,.65,-.7)],seats=[(0,2.12,-4.80)]+[(sg*.42,1.98,z) for z in (0,-.68,-1.36,-2.0) for sg in (-1,1)],troops=8,box=(1.15,-1.15,1.75,-7.0,9.6),soft=.55,flares=14,camera=20,tone=.86,exit=(-2.3,0,-3.4))
def superhind(k): import runpy; runpy.run_path(os.path.join(os.path.dirname(os.path.abspath(__file__)),"gen_superhind_mesh.py"),run_name="__main__")
if __name__=="__main__":
    if sys.argv[1]=="java": HH.java()
    else:
        i=sys.argv[1]; k,f=H_[i]; f(k)
        if CUT: C=list(CUT); sys.argv=sys.argv[:1]; from gen_cabins import clip; clip(i,boxes=C)
