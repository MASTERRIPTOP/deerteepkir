# -*- coding: utf-8 -*-
"""J-20 in metres: length 21.2, span 13.0, height 4.7. Canards, a delta, bumps instead of splitters at the intakes, small fins that turn as a whole."""
from jetlib import *
start(12.3,2.15)
B=Body("body",[(0,.015,-.30,-.28,-.32,2,2),(.4,.17,-.27,-.12,-.42,1.7,1.7),(1.2,.42,-.22,.08,-.60,1.55,1.7),(2.4,.70,-.12,.32,-.78,1.5,1.75),(3.8,.92,-.03,.55,-.90,1.5,1.8),(5.4,1.05,.05,.70,-1.0,1.55,2.0),(7.2,1.18,.12,.84,-1.06,1.6,2.6),(9,1.42,.16,.95,-1.06,1.7,3.6),(11.5,1.60,.16,.94,-1.04,1.8,4),(14.5,1.55,.14,.80,-.94,2.0,4),(17.5,1.40,.10,.56,-.72,2.2,4),(19.6,1.22,.02,.34,-.42,2.4,4)],step=.75,n=20)
for sg,d in SIDES:
    rib=pod("nacelle_"+d,[(7.55,1.48,-.24,.50,.52,.66,4.6),(8.6,1.55,-.24,.56,.54,.72,4.6),(10.5,1.58,-.24,.62,.56,.74,4.4),(13,1.46,-.20,.72,.60,.70,4),(15.5,1.22,-.14,.78,.62,.62,3.4),(17.8,.92,-.08,.70,.60,.58,2.6),(19.35,.74,-.06,.62,.60,.60,2.1)],n=32,flip=sg,rake=lambda u,v:-.30*u-.45*v+.25*u*u,fade=1.8,extra=(7.75,8.1))
    mouth("nacelle_"+d,rib,7.55,t=.05,depth=2.6,fan=.4); blob("nacelle_"+d,(sg*1.12,-.24,8.0),(.24,.46,1.15),"skin",14,9)               # the bump
    nozzle(d,sg*.74,-.06,19.3,1.45,.60,.47)
wing=edges([(1.3,10.2),(2.05,11.55),(6.1,15.95),(6.5,16.75)],[(1.3,18.35),(2.05,18.30),(6.5,17.62)])
can=edges([(1.45,8.75),(3.85,11.25)],[(1.45,11.05),(3.85,11.78)])
fn=lambda h:(16.55+1.02*h,19.55+.12*h)
for sg,d in SIDES:
    lifting("wing",sg,d,wing,1.3,6.5,[("lef",2.2,6.05,"l",.85,.42),("flap",2.2,4.5,"t",1.30,1.05),("aileron",4.5,6.15,"t",1.05,.82)],y=lambda x:.06-.035*max(0,x-2),tc=lambda x:.045-.0025*x,m=12)
    part("canard_"+d,P(sg*1.5,.42,10.0)); panel("canard_"+d,can,[sg*x for x in np.linspace(1.45,3.85,6)],zero,one,10,.045,y=lambda x:.42+.12*(x-1.45))
    fin(sg,d,1.62,.34,28,fn,[0,.4,.9,1.4,1.85,2.1],tc=.05,pivot=18.3)
    k=math.radians(28); up=np.array((sg*math.sin(k),-math.cos(k),0)); nv=np.array((sg*math.cos(k),math.sin(k),0)); base=np.array(P(sg*1.55,-.52,0)); surface("body",[(tuple(base+up*h+np.array((0,0,17.6+.95*h))),1.95-.80*h,tuple(nv)) for h in (0,.45,.92)],0,1,8,"fin","fin",tc=.05)
    box("body",P(sg*1.66,.20,18.3),(.12,.11,1.35),"skin",bev=.03)
C=Canopy([(4.05,.05,.58),(4.45,.36,.84),(5.0,.52,1.14),(5.6,.60,1.36),(6.3,.61,1.45),(7.0,.56,1.40),(7.7,.42,1.24),(8.3,.20,1.04),(8.6,.06,.95)],lambda x,s:B.y(x,s),0,one_piece=True,glass_end=8.15,slide=P(0,.93,8.2),n=20,frames=(5.05,))
PARTS["canopy"]["axis"]=[-1.,0.,0.]
C.cockpit("j20",6.25,1.06,7.7,ru=False,lay="wide",wall="dark",throttles=2,side=True,hudy=True)
nose_gear(6.6,-.86,R=.31,w=.11,twin=.18,door=.32,L=(-.35,1.35),body=B,lean=-.05)
for sg,d in SIDES: main_gear(sg,d,1.55,13.15,-.70,R=.49,w=.18,foot=1.78,door=(1.12,2.08,12.45,13.95,-.98))
bay(B,8.9,13.1,1.02,.46)
for i,(x,s) in enumerate(((-.74,9.1),(.74,9.1),(-.30,9.1),(.30,9.1))): missile("st1_%d"%i,x,-.84,s,3.85,.10,((.50,.12,.45,.25),(.88,.17,.32,.12)))
box("body",P(0,-.96,4.6),(.19,.10,.40),"black",rot((0,0,1),180),bev=.07)                                                     # electro-optical window under the nose
for sg in (-1,1): blob("body",(sg*.98,.10,4.0),(.10,.09,.18),"irst",10,6)
MK=Marks(); st=cn_star(); MK.add(st,"top",(4.55,15.6),1.15,parts=("wing_l","wing_r")); MK.add(st,"bottom",(4.55,15.6),1.15,parts=("wing_l","wing_r")); MK.add(text("78231",(226,204,60)),"side",(6.0,-.36),1.35,parts=("body",)); MK.add(st,"side",(18.25,1.00),.62,kinds=("fin",)); MK.add(text("J-20",(150,156,162),70),"side",(13.6,.02),.62,parts=("nacelle_*",))
COL=((76,84,94),(90,98,108),(64,71,80))
def camo(X,Y,Z,Ny,p,k):
    c=splinter(X,Y,Z,COL,seed=9,fin=k=="fin"); return c*.15+np.array((116,124,133.))*.85 if k=="belly" else c
done("j20",painter((86,94,104),(116,124,133),lines=(2.35,3.7,5.2,6.9,8.7,10.4,12.1,13.8,15.4,17.0,18.6),butts=(.6,1.2,2.2,3.3,4.5,5.6),fin_lines=(.7,1.4),marks=MK,nose=(2.35,(64,70,78)),camo=camo,glass=((70,74,60),(140,138,104)),hot=18.7,nbutt=8,nozzle=((128,126,122),(80,72,68)),edge=.7),glass_alpha=112)
cut("j20")
