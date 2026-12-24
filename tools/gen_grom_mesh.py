# -*- coding: utf-8 -*-
"""MONOLITH "Grom-50" from the arsenal: two rigid rotors one above the other, a pusher propeller behind, a 30 mm Smerch gun in the nose; black, faceted, red seams."""
from helipaint import *
setup(5.1); R=6.7; LOW,TOP=3.62,4.66
B=Body([(.1,.05),(.5,.28),(1.1,.50),(2.0,.68),(3.2,.80),(5.0,.92),(6.8,.88),(8.6,.62),(10.4,.40),(12.2,.28),(13.4,.20),(13.9,.14)],
       [(.1,1.36),(.5,1.58),(1.1,1.78),(2.0,1.98),(3.2,2.20),(4.2,2.46),(5.4,2.62),(7.0,2.58),(8.6,2.40),(10.4,2.28),(12.2,2.24),(13.4,2.20),(13.9,2.12)],
       [(.1,1.24),(.5,1.02),(1.1,.86),(2.0,.74),(3.2,.66),(5.0,.64),(6.8,.72),(8.6,1.10),(10.4,1.40),(12.2,1.58),(13.4,1.70),(13.9,1.80)],mid=.46,eu=1.45,el=1.55,n=36)
part("body"); ribs("body",B,(.1,.25,.5,.8,1.1,1.5,2.0,2.6,3.2,3.8,4.4,5.0,5.8,6.8,7.7,8.6,9.5,10.4,11.3,12.2,12.9,13.4,13.9),c0="dark",c1="dark")
cw=smooth([(1.3,.06),(1.8,.36),(2.6,.50),(3.4,.54),(4.1,.50),(4.7,.36),(5.1,.12)]); ct=smooth([(1.3,1.84),(1.8,2.22),(2.6,2.68),(3.3,2.92),(4.0,2.96),(4.7,2.84),(5.1,2.72)]); cs=lambda s:B.TP(s)-.26*(cw(s)/max(.2,B.W(s)))-.05
part("canopy"); dome("canopy",[1.3,1.45,1.8,2.2,2.6,3.0,3.4,3.8,4.2],cw,cs,ct,"glass",e=2.1); dome("canopy",[4.2,4.45,4.7,5.1],cw,cs,ct,"skin",e=2.1,o=.008,out=(0,1,.2))
for s in (2.62,3.42,4.20): dome("canopy",[s-.03,s+.03],cw,cs,ct,"frame",e=2.1,o=.014)
# engines hidden in the shoulders, slit intakes, flat exhausts
for sg in (-1,1):
    rows=((4.3,.52,2.38,.16,.10),(4.7,.62,2.46,.36,.26),(5.6,.66,2.50,.42,.34),(6.8,.62,2.48,.40,.32),(8.0,.52,2.36,.30,.22),(8.9,.42,2.26,.18,.10)); sq=lambda s,x,y,w,h:[Pt(sg*(x+math.copysign(abs(math.cos(t))**.75,math.cos(t))*w),y+math.copysign(abs(math.sin(t))**.75,math.sin(t))*h,s) for t in np.linspace(0,2*math.pi,25)[:-1]]
    grid("body",[sq(*r) for r in rows],True,"skin"); a=[Pt(sg*x,y,s) for x,y,s in ((.66,2.62,4.42),(.96,2.52,4.66),(.96,2.34,4.66),(.66,2.28,4.42))]; quad("body",*a,"duct",(sg*.5,0,-1)); quad("body",Pt(sg*.55,2.52,8.55),Pt(sg*.80,2.44,8.35),Pt(sg*.80,2.28,8.35),Pt(sg*.55,2.20,8.55),"burnt",(sg,0,1)); quad("body",Pt(sg*.99,2.72,4.9),Pt(sg*1.045,2.60,4.9),Pt(sg*1.045,2.60,7.0),Pt(sg*.99,2.72,7.0),"glow",(sg,1,0))
lathe("body",[(2.62,.52),(2.85,.40),(3.10,.27),(3.36,.20)],"skin",24,"y"); part("mast",Pt(0,3.2,5.1),(0,1,0)); lathe("mast",[(3.30,.17),(3.50,.16),(3.54,.13),(4.80,.12),(4.86,.20),(4.94,.18),(4.99,.002)],"steel",18,"y"); lathe("body",[(3.80,.16),(3.90,.24),(4.36,.24),(4.46,.16)],"dark",20,"y")
rotor(R,4,.52,.58,tip="swept",hr=.22,cuff="dark")
# tail: butterfly fins, keel, and the propeller that gives the speed
for sg,d in ((-1,"l"),(1,"r")):
    k=math.radians(38); up=V3((sg*math.sin(k),math.cos(k),0)); plane("body",[(tuple(V3(Pt(sg*.16,1.98,11.7+.62*h))+up*h),tuple(V3(Pt(sg*.16,1.98,13.35+.18*h))+up*h),.12-.03*h) for h in (0,.6,1.2,1.8)],"fin")
    wy=1.46; plane("body",[(Pt(sg*x,wy-.06*(x-.8),LE),Pt(sg*x,wy-.06*(x-.8)-.03,LE+c),t) for x,LE,c,t in ((.70,4.55,1.65,.18),(1.7,4.85,1.30,.15),(2.72,5.15,.95,.11))]); n=part("stores_"+d,Pt(sg*2.0,wy,5.5),(1,0,0))
    x=1.45; box(n,Pt(sg*x,wy-.20,5.5),(.05,.12,.42),"skin",bev=.03); rocketpod(n,sg*x,wy-.56,4.55,6.20,.24,((.075,5,0),(.165,12,.26)),tail=.85)
    x=2.30; box(n,Pt(sg*x,wy-.22,5.5),(.045,.12,.42),"skin",bev=.03)
    for iy,y in enumerate((-.46,-.72)):
        for iq,q in enumerate((-.15,.15)): tubes(part("hf_%d"%((iy*2+iq)*2+(sg<0)),Pt(sg*2.0,wy,5.5)),[(sg*x+q,wy+y)],4.45,6.35,.105)
    box("body",Pt(sg*2.76,wy-.12,5.62),(.05,.07,.5),"skin",bev=.03); M.blob("body",(sg*2.78,wy-.12,5.10),(.035,.04,.07),"navl" if sg<0 else "navr",8,5)
    leg(d,sg*1.05,6.35,1.05,.36,.15,lean=-.05); quad("body",Pt(sg*.30,.80,5.6),Pt(sg*.62,.86,5.6),Pt(sg*.62,.90,6.9),Pt(sg*.30,.78,6.9),"dark",(0,-1,0))
plane("body",[((0,1.75-h,11.9+.8*h-5.1),(0,1.75-h,13.3+.1*h-5.1),.14) for h in (0,.45,.85)],"fin"); leg("nose",0,1.75,.95,.28,.10,twin=.13)
part("pusher",Pt(0,1.96,14.05),(0,0,1)); lathe("pusher",[(8.76,.13),(8.86,.19),(9.12,.17),(9.36,.02)],"steel",18,"z",(0,1.96,0))
for i in range(7):
    a=2*math.pi*i/7; d=V3((math.cos(a),math.sin(a),0)); e=V3((-math.sin(a),math.cos(a),0)); c=V3(Pt(0,1.96,14.08))
    for u in (1,-1): grid("pusher",[[tuple(c+d*r+e*(.24*k*(q-.45))+V3((0,0,u*.012+(q-.45)*.22*k*(1.15-.45*r)))) for q in (0,.3,.65,1)] for r,k in ((.18,.6),(.4,1),(.85,1),(1.12,.7),(1.18,.4))],kind="blade",out=(0,0,u))
part("turret",Pt(0,.80,1.35),(0,1,0)); lathe("body",[(.96,.27),(.80,.25)],"dark",24,"y",(0,0,1.35-5.1)); M.blob("turret",(0,.72,1.35),(.25,.17,.27),"dark",20,10); part("gun",Pt(0,.66,1.25),(1,0,0)); box("gun",Pt(0,.66,1.30),(.10,.10,.30),"steel",bev=.03)
for i in range(3): a=2*math.pi*i/3+.5; cyl("gun",Pt(math.cos(a)*.045,.66+math.sin(a)*.045,1.02),Pt(math.cos(a)*.045,.66+math.sin(a)*.045,-.12),.024,"steel",10)
for s in (.72,.30,-.02): cyl("gun",Pt(0,.66,s),Pt(0,.66,s-.04),.085,"dark",16)
part("ball",Pt(0,1.12,.42),(0,1,0)); M.blob("ball",(0,1.10,.36),(.19,.19,.19),"dark",20,12); quad("ball",Pt(-.10,1.18,.175),Pt(.10,1.18,.175),Pt(.10,1.05,.17),Pt(-.10,1.05,.17),"lens",(0,0,-1))
RED=np.array((228,34,38.)); em=J.monolith((228,34,38)); MK=J.Marks(); MK.add(em,"side",(6.3,1.62),.72,parts=("body",)); MK.add(J.text("ГРОМ-50",(206,208,212)),"side",(10.1,1.96),1.35,parts=("body",)); MK.add(J.text("МОНОЛИТ",(150,154,160),90),"side",(2.55,1.30),.95,parts=("body",)); MK.add(em,"top",(1.9,5.6),.55,parts=("body",))
def extra(c,g,k,X,Y,Z,ax,Ny,U,V,px):
    p=g["part"]
    if k in("skin","fin"):
        h=.20; r=np.floor(Z/(h*1.5)).astype(int); q=np.abs(((X+Y+(r%2)*h*.866)/(h*1.732))%1-.5); z=np.abs((Z/(h*1.5))%1-.5); c=np.where((np.maximum(q*1.05,z*.98)>.475)[...,None],c*.82,c)
        if p=="body" and k=="skin": w=np.array([B.BT(s)+(B.TP(s)-B.BT(s))*.46 for s in np.linspace(.1,13.9,60)]); y0=np.interp(Z,np.linspace(.1,13.9,60),w); c=np.where(((np.abs(Y-y0-.035)<.014)&(Z>.8)&(Z<12.6)&(ax>.12))[...,None],RED,c)
    return c
if __name__=="__main__": M.finish("grom",mix((40,42,46),(34,35,39),R,71,lines=(1.0,1.9,2.9,4.0,5.2,6.5,7.8,9.1,10.4,11.7,12.8),butts=(1.2,2.0),fin_lines=(2.6,3.2),marks=MK,flat=dict(glow=(236,40,44),frame=(28,30,34),glass=(96,60,30),pod=(44,46,50),tube=(48,50,54),cap=(150,32,34),blade=(34,36,40)),dark=.62,wear=.8,extra=extra),120)
