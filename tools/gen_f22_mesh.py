# -*- coding: utf-8 -*-
"""F-22A Raptor in metres: length 18.92, span 13.56, height 5.08, edges swept 42 degrees, flat nozzles."""
from jetlib import *
start(10.4,2.05)
B=Body("body",[(0,.015,-.24,-.22,-.26,2,2),(.3,.15,-.215,-.09,-.35,1.7,1.7),(1,.40,-.17,.11,-.53,1.55,1.7),(2,.67,-.10,.35,-.71,1.5,1.7),(3,.87,-.03,.54,-.83,1.5,1.75),(4,1.0,.03,.66,-.92,1.5,1.9),(5.4,1.12,.08,.74,-1.0,1.6,2.4),(7,1.25,.10,.84,-1.03,1.7,3.4),(9,1.40,.12,.90,-1.03,1.8,4),(12,1.45,.12,.78,-.98,2.0,4),(15,1.40,.10,.58,-.84,2.2,4),(17.3,1.25,.04,.36,-.55,2.4,4)],step=.7,n=20)
# engines and air ducts: the outer wall leans in towards the belly, the mouth is swept both ways
for sg,d in SIDES:
    rib=pod("nacelle_"+d,[(5.9,1.52,-.30,.52,.50,.62,7),(7,1.56,-.30,.56,.50,.68,7),(8.5,1.58,-.29,.62,.50,.70,6),(11,1.50,-.26,.70,.52,.68,5),(13.5,1.34,-.20,.74,.56,.62,4.4),(15.5,1.12,-.12,.72,.54,.54,4),(17.05,.90,-.06,.62,.46,.44,5)],n=32,flip=sg,rake=lambda u,v:.42*u-.40*v,fade=1.7,extra=(6.1,6.4))
    mouth("nacelle_"+d,rib,5.9,t=.05,depth=2.6,fan=.42); flat_nozzle(d,sg*.78,-.06,17.0,1.75,.56,.42)
wing=edges([(1.2,6.35),(2.0,7.30),(6.25,11.13),(6.78,12.25)],[(1.2,15.45),(2.0,15.30),(6.78,13.84)])
stab=edges([(1.72,14.85),(4.42,17.28)],[(1.72,17.90),(2.60,18.92),(4.42,18.36)])
fn=lambda h:(12.15+.422*h,16.55-.422*h)
for sg,d in SIDES:
    lifting("wing",sg,d,wing,1.2,6.78,[("lef",2.15,6.20,"l",.95,.50),("flap",2.15,4.35,"t",1.55,1.25),("aileron",4.35,6.20,"t",1.25,1.00)],y=lambda x:.04-.057*max(0,x-2),tc=lambda x:.052-.003*x,m=12)
    part("stab_"+d,P(sg*1.75,-.02,16.9)); panel("stab_"+d,stab,[sg*x for x in (1.72,2.1,2.6,3.2,3.8,4.42)],zero,one,10,.042,y=lambda x:-.02)
    fin(sg,d,1.88,.30,28,fn,[0,.4,1.0,1.7,2.3,2.8,2.98],rud=(.30,2.80,.68),tc=.05)
    box("body",P(sg*2.02,.02,16.5),(.16,.10,1.5),"skin",bev=.03)                                              # shelf the tailplane hangs on
C=Canopy([(3.15,.05,.56),(3.5,.36,.80),(4.0,.52,1.10),(4.6,.60,1.34),(5.3,.615,1.44),(6.0,.57,1.40),(6.7,.44,1.24),(7.35,.20,.98),(7.6,.06,.88)],lambda x,s:B.y(x,s),0,one_piece=True,glass_end=7.45,slide=P(0,.86,7.4),n=20)
PARTS["canopy"]["axis"]=[-1.,0.,0.]
C.cockpit("f22",5.25,1.06,6.7,ru=False,lay="glass",wall="black",throttles=2,side=True,hudy=True)
nose_gear(5.05,-.78,R=.30,w=.10,twin=.17,door=.30,L=(-.35,1.25),body=B,lean=-.05)
for sg,d in SIDES: main_gear(sg,d,1.45,11.25,-.62,R=.47,w=.16,foot=1.62,door=(1.02,1.98,10.55,12.0,-.92))
# ------------------------------------------------------------------ bays: two under the belly, the missiles hang inside
bay(B,7.95,11.95,1.0,.46)
for i,(x,s) in enumerate(((-.72,8.25),(.72,8.25),(-.44,8.05),(.44,8.05),(-.18,8.25),(.18,8.25))): missile("st1_%d"%i,x,-.80,s,3.45,.085,((.46,.13,.42,.22),(.88,.15,.30,.10)))
box("body",P(1.28,.52,8.6),(.09,.05,.55),"dark",bev=.03)                                                      # gun door on the right shoulder
MK=Marks(); g=us_grey((92,98,106)); MK.add(g,"top",(-4.35,11.9),1.55,parts=("wing_l",),turn=0); MK.add(g,"bottom",(4.35,11.9),1.55,parts=("wing_r",)); MK.add(us_grey((86,92,100)),"side",(8.1,-.28),.95,parts=("nacelle_*",),kinds=("nac",))
MK.add(text("FF",(74,80,88)),"side",(15.0,1.62),1.05,kinds=("fin",)); MK.add(text("AF 10 193",(74,80,88),60),"side",(15.0,1.05),.95,kinds=("fin",)); MK.add(text("USAF",(86,92,100)),"bottom",(-4.3,12.0),1.6,parts=("wing_l",))
def camo(X,Y,Z,Ny,p,k):
    n=noise3(X*1.0,Z*1.0,8.5,11)+.35*noise3(X,Z+Y,3.2,12); t=np.clip((n-.02)*9+.5,0,1)[...,None]
    c=np.array((112,119,128.))*(1-t)+np.array((128,135,143.))*t
    if k=="belly": c=c*.15+np.array((138,145,153.))*.85
    return c
def after(c,g,k,X,Y,Z,ax,Ny,U,V,px):
    p=g["part"]
    if p.split("_")[0] in("wing","lef","tail","stab","flap","aileron") and k in("top","belly","fin"):      # the light band along every edge
        if p.startswith("wing") or p.startswith("lef"): q=(Z-np.interp(ax,[1.2,2.0,6.25,6.78],[6.35,7.30,11.13,12.25])<.13)&(ax>2.0)
        elif p.startswith("stab"): q=(Z-np.interp(ax,[1.72,4.42],[14.85,17.28])<.12)
        elif p.startswith("tail"): h=(Y-.30)/math.cos(math.radians(28)); q=Z-(12.15+.422*h)<.12
        else: q=np.zeros(X.shape,bool)
        c=np.where(q[...,None],np.array((150,156,163.)),c)
    return c
done("f22",painter((118,125,134),(138,145,153),lines=(1.75,3.0,4.6,6.2,7.7,9.2,10.7,12.2,13.6,15.0,16.3),butts=(.55,1.05,2.1,3.4,4.35,5.3),fin_lines=(1.1,2.1),marks=MK,nose=(1.75,(146,152,158)),camo=camo,glass=((110,92,48),(168,146,92)),hot=16.4,after=after,nbutt=6.5,nozzle=((112,112,114),(84,78,76))),glass_alpha=112)
cut("f22")
