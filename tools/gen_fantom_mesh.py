# -*- coding: utf-8 -*-
"""SR-35 "Phantom" of the MONOLITH arsenal: a black hypersonic arrow, 19.4 by 11.8 m, that can stand still in the air. Flat nozzles swing down, a fan breathes behind the pilot."""
from jetlib import *
start(10.6,2.05)
B=Body("body",[(0,.01,-.16,-.15,-.17,2,2),(.5,.20,-.15,-.03,-.27,1.35,1.5),(1.5,.50,-.11,.17,-.44,1.3,1.5),(3.0,.86,-.05,.40,-.58,1.3,1.55),(5.0,1.24,.01,.60,-.68,1.35,1.7),(7.0,1.62,.04,.72,-.74,1.4,2.1),(9.5,2.0,.04,.76,-.76,1.5,2.8),(12.5,2.22,.03,.72,-.72,1.7,3.2),(15.5,2.20,.01,.56,-.58,2.0,3.4),(17.5,2.0,.0,.40,-.42,2.3,3.4)],step=.7,n=22)
for sg,d in SIDES:
    rib=pod("nacelle_"+d,[(6.6,1.62,-.40,.50,.40,.46,6),(7.8,1.66,-.38,.58,.44,.52,6),(10,1.62,-.34,.66,.50,.54,5),(13,1.40,-.24,.72,.54,.50,4.4),(15.5,1.10,-.14,.72,.50,.46,4.4),(17.3,.90,-.04,.68,.42,.42,5)],n=32,flip=sg,rake=lambda u,v:.55*u-.55*v,fade=2.0,extra=(6.9,7.3)); mouth("nacelle_"+d,rib,6.6,t=.05,depth=2.6,fan=.38)
    flat_nozzle(d,sg*.86,-.04,17.25,2.0,.62,.40,name="vnoz",wedge=.30); z="vnoz_"+d; [box(z,P(sg*.86,q*.40,18.0),(.05,.012,.6),"glow") for q in (-1,1)]
wing=edges([(1.0,4.7),(1.9,8.3),(3.0,11.3),(5.5,14.35),(5.9,15.25)],[(1.0,17.4),(3.3,17.9),(5.9,16.55)])
for sg,d in SIDES:
    lifting("wing",sg,d,wing,1.0,5.9,[("lef",3.1,5.4,"l",.62,.42),("flap",2.1,3.7,"t",1.30,1.20),("aileron",3.75,5.4,"t",1.15,.72)],y=lambda x:.02-.03*max(0,x-2),tc=lambda x:.040-.002*x,m=13)
    fin(sg,d,2.62,.10,-21,lambda h:(13.7+1.18*h,17.7+.40*h),[0,.4,.9,1.4,1.75,1.95],tc=.045,pivot=16.2)
    box("body",P(sg*2.62,.08,16.0),(.13,.13,1.9),"skin",bev=.05)
C=Canopy([(3.0,.05,.40),(3.4,.34,.62),(4.0,.50,.90),(4.7,.565,1.12),(5.4,.56,1.20),(6.0,.48,1.14),(6.6,.32,.98),(7.1,.10,.80)],lambda x,s:B.y(x,s),0,one_piece=True,glass_end=6.65,slide=P(0,.72,6.8),n=20)
PARTS["canopy"]["axis"]=[-1.,0.,0.]
C.cockpit("fantom",5.10,.84,6.35,ru=True,lay="wide",wall="black",throttles=1,side=True,hudy=False)
# lift fan: a lid above, two doors below, a well through the body
FS,FR=8.35,.66; w=part("fanWell"); lathe(w,[(-.80,FR+.04),(.76,FR+.04)],"dark",26,"y",P(0,0,FS),"in"); cyl(w,P(0,-.35,FS),P(0,-.55,FS),.20,"metal",14)
f=part("liftfan",P(0,-.1,FS),(0,1,0)); lathe(f,[(.0,.17),(.10,.15),(.16,.02)],"metal",14,"y",P(0,-.1,FS)); lathe(f,[(-.12,.17),(.0,.17)],"metal",14,"y",P(0,-.1,FS))
for i in range(18):
    a=2*math.pi*i/18; c,s=math.cos(a),math.sin(a); q=[(c*r-s*o,-.1+h,FS+s*r+c*o) for r,o,h in ((.16,-.05,.05),(FR,-.09,.05),(FR,.09,-.05),(.16,.05,-.05))]; quad(f,*[P(*v) for v in q],"blade",(0,1,0)); quad(f,*[P(*v) for v in q],"blade",(0,-1,0))
part("fanDoor",P(0,B.y(0,FS+FR+.08),FS+FR+.08)); L=np.linspace(-1,1,7)
for up,kd in ((1,"top"),(-1,"dark")): grid("fanDoor",[[P(x*(FR+.06),B.y(x*(FR+.06),s)+(.014 if up>0 else -.03),s) for x in L] for s in np.linspace(FS-FR-.08,FS+FR+.08,6)],out=(0,up,0),kind=kd)
for sg,d in SIDES:
    part("fanExit_"+d,P(sg*(FR+.05),B.y(FR,FS,False),FS),(0,0,1))
    for up,kd in ((-1,"belly"),(1,"dark")): grid("fanExit_"+d,[[P(sg*x,B.y(x,s,False)-(.014 if up<0 else -.03),s) for x in np.linspace(.01,FR+.05,4)] for s in np.linspace(FS-FR-.06,FS+FR+.06,5)],out=(0,up,0),kind=kd)
CUT.append((-FR,M.WL+.3,FS-FR-M.CG_S,FR,M.WL+1.2,FS+FR-M.CG_S,("body",))); CUT.append((-FR,M.WL-1.2,FS-FR-M.CG_S,FR,M.WL-.3,FS+FR-M.CG_S,("body",)))
bay(B,9.5,13.3,.94,.50)
for i,(x,s) in enumerate(((-.66,9.7),(.66,9.7),(-.24,9.7),(.24,9.7))): missile("st1_%d"%i,x,-.58,s,3.4,.10,((.50,.12,.45,.25),(.88,.16,.32,.12)),"black")
nose_gear(4.4,-.56,R=.30,w=.11,twin=.17,door=.28,L=(-.35,1.2),body=B)
for sg,d in SIDES: main_gear(sg,d,1.75,11.6,-.55,R=.46,w=.17,foot=2.0,door=(1.18,2.26,10.95,12.4,-.86))
RED=np.array((226,34,38.))
MK=Marks(); em=monolith((226,34,38)); MK.add(em,"top",(3.55,14.6),1.25,parts=("wing_*",)); MK.add(em,"bottom",(3.55,14.6),1.25,parts=("wing_*",)); MK.add(text("СР-35",(206,208,212)),"side",(5.1,.17),1.0,parts=("body",)); MK.add(em,"side",(17.0,1.05),.72,kinds=("fin",)); MK.add(text("МОНОЛИТ",(206,208,212)),"side",(10.4,-.16),1.7,parts=("nacelle_*",)); MK.add(text("ФАНТОМ",(120,124,130),90),"side",(16.7,.50),.95,kinds=("fin",))
def after(c,g,k,X,Y,Z,ax,Ny,U,V,px):
    p=g["part"]
    if k in("top","belly","skin","nac","fin"):
        a=X if k!="fin" else Y; h=.26; r=np.floor(Z/(h*1.5)).astype(int); q=np.abs(((a+(r%2)*h*.866)/(h*1.732))%1-.5); z=np.abs((Z/(h*1.5))%1-.5); e=np.maximum(q*1.05,z*.98); c=np.where((e>.475)[...,None],c*.80,c)   # tiles
        if p.startswith("wing") or p.startswith("lef"): le=np.interp(ax,[1.0,1.9,3.0,5.5,5.9],[4.7,8.3,11.3,14.35,15.25]); d=Z-le; c=np.where(((d>.10)&(d<.155)&(ax>1.95))[...,None],RED,c)
        if p.startswith("tail"): h=(Y-.10)/math.cos(math.radians(21)); d=Z-(13.7+1.18*h); c=np.where(((d>.10)&(d<.15))[...,None],RED,c)
        if p=="body" and k=="top": w=np.interp(Z,[0,.5,1.5,3,5,7,9.5,12.5,15.5,17.5],[.01,.20,.50,.86,1.24,1.62,2.0,2.22,2.2,2.0]); d=w-ax; c=np.where(((d>.045)&(d<.085)&(Z>.9)&(Z<8.2))[...,None],RED,c)
    return c
done("fantom",painter((38,40,44),(32,33,37),lines=(1.5,2.9,4.6,6.4,8.0,9.6,11.2,12.8,14.4,16.0),butts=(.7,1.4,2.2,3.2,4.3),fin_lines=(.9,),marks=MK,nose=(1.5,(24,25,28)),flat=dict(glow=(236,40,44),blade=(96,100,106),frame=(30,30,34),lip=(150,30,34)),glass=((92,54,20),(190,120,50)),hot=16.8,after=after,dark=.60,edge=.75,nozzle=((86,84,84),(48,44,44)),flame=((150,190,255),(210,60,220))),glass_alpha=130)
cut("fantom")
