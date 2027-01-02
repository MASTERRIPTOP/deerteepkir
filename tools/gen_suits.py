# -*- coding: utf-8 -*-
"""Armour of monolith-arsenal.com, helmets, and the exclusive line, as army kit. python3 gen_suits.py [keys] [sheet] [noicon]"""
import sys
from suitkit import *
S={}
def st(f): S[f.__name__]=f; return f
G_="23252a"; BK="1c1e20"
# ----------------------------------------------------------------- clothes
def base(k,top,leg,glove="26282a",boot="2a2622",mat="fab",sole="141414",puff=.14):
    k.box("torso",(-4.1,11.6,-2.15),(8.2,12.4,4.3),mat,top,r=1.1,puff=puff); k.box("torso",(-2.5,23.5,-2.5),(5,1.0,5),mat,top,r=.45)
    k.pair("arm",(4.0,16.6,-2.1),(4.0,7.5,4.2),mat,top,r=1.35,puff=puff); k.pair("arm",(4.12,13.3,-1.98),(3.76,4.1,3.96),mat,top,r=1.15,puff=puff*.7); k.pair("arm",(4.0,13.0,-2.08),(4.0,.85,4.16),"strap","2a2c2c",r=.4)
    k.pair("arm",(4.3,11.7,-1.85),(3.4,1.75,3.7),"leather",glove,r=.7,on=FINGERS); k.pair("arm",(7.35,12.0,-1.6),(.55,1.0,3.2),"poly","18191b",r=.25,on={"right":seam(xs=(.3,.62))}); pass
    k.pair("thigh",(-.0,5.4,-2.1),(3.95,6.9,4.2),mat,leg,r=1.15,puff=puff*.8); k.pair("shin",(.1,1.6,-1.95),(3.78,4.9,3.9),mat,leg,r=1.1,puff=puff*.6); k.pair("thigh",(3.7,6.6,-1.5),(.62,2.8,3.0),"pouch",leg if not str(leg).startswith("camo") else leg,r=.28)
    k.pair("shin",(.0,1.0,-2.12),(3.95,2.7,4.25),"leather",boot,r=.85,on={"front":[area(.30,.05,.70,1,"16140f",k=.55),*[area(.24,y,.76,y+.05,"8a7f68",k=.55) for y in(.12,.27,.42,.57,.72)]]}); k.pair("shin",(-.05,.3,-3.45),(4.05,1.75,5.65),"leather",boot,r=.75,taper=(.90,.80),shift=(0,.42)); k.pair("shin",(-.12,-.02,-3.55),(4.2,.52,5.9),"rubber",sole,r=.18)
# one's own hand is before one's eyes all day: fingers on the glove, something buckled round the wrist
FINGERS={"right":[area(x,.30,x+.01,1,"0c0d0e",k=.62) for x in(.27,.52,.78)],"left":[area(x,.30,x+.01,1,"0c0d0e",k=.62) for x in(.27,.52,.78)],"front":area(.48,.45,.49,1,"0c0d0e",k=.5),"back":area(.48,.45,.49,1,"0c0d0e",k=.5)}
def cuff(k,strap_="2a2c2c",buckle="6a6f71",y=14.3,c=None,mat="strap"):
    """A strap with a buckle round the forearm, over a pad if there is one."""
    if c: k.pair("arm",(6.9,13.9,-1.75),(1.35,2.9,3.5),"hard",c,r=.5,on={"right":[seam((.5,)),bolts(.15,.8)]})
    k.pair("arm",(3.9,y,-2.2),(4.25,.7,4.4),mat,strap_,r=.3); k.pair("arm",(7.95,y-.15,-.75),(.55,1.0,1.5),"metal",buckle,r=.12)
def belt(k,c="33352f",y=11.4,buckle="3a3c3d"): k.box("torso",(-4.35,y,-2.42),(8.7,1.35,4.84),"strap",c,r=.42); k.box("torso",(-.95,y-.05,-2.72),(1.9,1.45,.5),"poly",buckle,r=.2)
def vest(k,c,mat="molle",w=7.3,y=13.7,h=9.0,t=2.0,straps="34362f",back=None,front=(),rear=(),side=None,collar=None,groin=None):
    k.box("torso",(-w/2,y,-2.05-t),(w,h,t),mat,c,r=.62,taper=(.86,1),on={"front":front}); k.box("torso",(-w/2,y,2.05),(w,h+.3,t if back is None else back),mat,c,r=.62,taper=(.90,1),on={"back":rear}); k.pair("torso",(3.75,y+.4,-2.15),(1.05,4.3,4.3),"molle" if mat=="molle" else mat,side or c,r=.35)
    k.pair("torso",(1.25,y+h-.7,-3.55),(1.95,24.75-(y+h-.7),1.3),"strap",straps,r=.4); k.pair("torso",(1.15,23.75,-3.1),(2.15,.95,6.2),"fab",c,r=.4); k.pair("torso",(1.35,y+h-.5,2.3),(1.9,24.6-(y+h-.5),1.2),"strap",straps,r=.4)
    if collar: k.box("torso",(-4.3,23.1,-3.5),(8.6,2.0,.95),collar[0],collar[1],r=.42,taper=(.9,1)); k.box("torso",(-4.3,23.1,2.55),(8.6,2.4,.95),collar[0],collar[1],r=.42,taper=(.9,1)); k.pair("torso",(3.5,23.1,-3.3),(.95,2.2,6.6),collar[0],collar[1],r=.42,taper=(1,.9))
    if groin: k.box("torso",(-2.5,8.1,-3.35),(5,4.0,1.0),groin[0],groin[1],r=.45,taper=(1.18,1),on={"front":seam((.12,))})
def mags(k,c,n=3,y=13.0,z=-5.35,w=1.95,h=3.5,mag="25272a",x0=None,d=1.45):
    x=-(n*w+(n-1)*.18)/2 if x0 is None else x0
    for i in range(n): k.box("torso",(x+.28,y+h-.9,z+.35),(w-.56,1.75,d-.6),"poly",mag,r=.18,on={"front":seam((.35,.6))}); k.box("torso",(x,y,z),(w,h,d),"pouch",c,r=.32); x+=w+.18
def radio(k,x,y,z,c="25282a",ant=6,part="torso",pc="3c3e34"): k.box(part,(x,y,z),(1.5,2.9,1.1),"poly",c,r=.2,on={"front":[area(.2,.12,.8,.30,"0e1210"),slots(4,.45,.8,.06)]}); k.box(part,(x-.12,y-.1,z-.1),(1.74,1.7,1.3),"pouch",pc,r=.25); k.tube(part,[(x+.35,y+2.8,z+.55),(x+.35,y+3.6,z+.55),(x+.3,y+2.8+ant,z+.8)],[.2,.12,.07],"rubber","121314",n=6); k.tube(part,[(x+1.1,y+2.8,z+.5),(x+1.2,y+3.4,z+.3),(x+.7,y+4.6,z-.1)],.13,"rubber","131415",n=6,cap=False,solid=False)
def ptt(k,x=-2.2,y=20.4,z=-4.55): k.box("torso",(x,y,z),(1.1,1.3,.6),"poly","1a1b1c",r=.22,on={"front":holes(1,1,.28,.5,.5)}); k.tube("torso",[(x+.5,y+1.2,z+.3),(x+.2,y+2.4,z+.7),(x+.9,y+3.6,z+1.2),(x+1.6,y+4.2,z+2.4)],.13,"rubber","131415",n=6,cap=False,solid=False)
def tq(k,x,y,z,rot=0): k.box("torso",(x,y,z),(.75,2.5,.65),"strap","1b1c1d",r=.2,rot=(("z",rot),)); k.box("torso",(x+.1,y+.6,z-.15),(.55,.4,.4),"poly","9a4a2a",r=.1,rot=(("z",rot),),solid=False)
def ifak(k,c,x=1.0,y=10.6,z=2.6): k.box("torso",(x,y,z),(3.0,2.7,1.5),"pouch",c,r=.35,on={"back":[area(.42,.52,.58,.86,"7a2a24"),area(.33,.61,.67,.77,"7a2a24")]})
def deltoid(k,mat,c,h=4.7,y=18.3,w=4.55,t=0,on={}): 
    k.pair("arm",(4.05,y,-2.62),(w,h,5.24),mat,c,r=1.25,rot=(("z",5),),taper=(.86,.90),on=on)
    for i in range(t): k.pair("arm",(7.3,y-1.4*(i+1),-2.35+.1*i),(1.15,1.9,4.7-.2*i),mat,c,r=.4,rot=(("z",4),))
def forearm(k,mat,c,elbow=None,on={}): k.pair("arm",(5.9,13.6,-2.35),(2.35,3.6,4.7),mat,c,r=.6,on=on); elbow and k.pair("arm",(6.6,16.3,-1.75),(1.75,2.5,3.5),*elbow,r=.75,taper=(.8,.85))
def knee(k,mat,c,shin=None,thigh=None):
    k.pair("shin",(.5,4.45,-3.05),(2.95,3.0,1.35),mat,c,r=.6,puff=.22,taper=(.86,1),on={"front":seam((.32,.68))}); k.pair("shin",(-.02,5.6,-2.2),(3.98,.55,4.4),"strap","25272a",r=.2); k.pair("shin",(-.02,4.5,-2.15),(3.98,.5,4.3),"strap","25272a",r=.2)
    if shin: k.pair("shin",(.4,1.9,-2.85),(3.1,3.0,1.0),*shin,r=.45,taper=(1.06,1))
    if thigh: k.pair("thigh",(.25,7.2,-2.95),(3.45,4.1,1.05),*thigh,r=.5,taper=(1.05,1)); k.pair("thigh",(3.45,7.0,-1.9),(1.05,4.3,3.8),*thigh,r=.42)
def holster(k,c="1d1f20"): k.box("thighR",(3.95,5.6,-1.25),(1.15,4.0,2.3),"poly",c,r=.3); k.box("thighR",(4.15,9.0,-.35),(.75,2.3,1.35),"poly","17181a",r=.2,rot=(("x",-14),),on={"right":seam((.3,.5,.7))}); k.box("thighR",(-.05,8.6,-2.25),(4.05,.6,4.5),"strap","25272a",r=.2); k.box("thighR",(-.05,6.4,-2.25),(4.05,.6,4.5),"strap","25272a",r=.2)
def pack(k,c,w=6.8,h=7.0,y=14.2,z=4.05,d=2.6,mat="fab",roll=None):
    k.box("torso",(-w/2,y,z),(w,h,d),mat,c,r=.8,taper=(.92,.9),puff=.15); k.box("torso",(-w/2+.5,y+.4,z+d-.25),(w-1,h*.48,1.2),"pouch",c,r=.45); k.pair("torso",(w/2-.15,y+.6,z+.4),(.95,3.6,1.7),"pouch",c,r=.3); [k.pair("torso",(1.3,y-.02,z-.05),(.55,h+.05,d+.12),"strap","2c2e2a",r=.15,solid=False)]
    if roll: k.tube("torso",[(-w/2-.4,y-.7,z+1.2),(w/2+.4,y-.7,z+1.2)],1.05,"fab",roll,n=10)
def patch(k,t="МОНОЛИТ",c="a09c86",bg="2b2d28",h=.55): k.box("armR",(8.0,20.0,-1.45),(.25,1.3,2.9),"cloth",bg,r=.08,on={"right":text(t,h,c)},solid=False)
def exo(k,c="3a3d40",dark="1f2123",lit=None,pad=None,big=1.):
    """A working frame outside the limbs: hip and knee motors, links, hydraulic rams, a spine with a battery."""
    b=big; k.box("torso",(-4.7,10.7,-2.6),(9.4,1.6,5.4),"metal",c,r=.4)
    k.pair("thigh",(4.45,6.3,-.8*b),(.85,4.8,1.6*b),"hard",c,r=.3,on={"right":[holes(3,1,.24,.25,.75)]}); k.tube("thighR",[(4.0,11.2,0),(5.65,11.2,0)],1.35*b,"metal",dark,n=14,two=True); k.tube("thighR",[(5.5,11.2,0),(5.85,11.2,0)],.75*b,"metal",c,n=12,two=True)
    k.tube("shinR",[(4.0,6.0,0),(5.5,6.0,0)],1.15*b,"metal",dark,n=14,two=True); k.tube("shinR",[(5.4,6.0,0),(5.7,6.0,0)],.62*b,"metal",c,n=12,two=True); k.pair("shin",(4.35,1.1,-.75*b),(.8,4.4,1.5*b),"hard",c,r=.28); k.tube("shinR",[(4.75,.9,.2),(4.75,3.2,1.35),(4.75,5.2,1.2)],[.2,.34,.34],"metal","6a6f71",n=8,two=True); k.tube("thighR",[(4.85,6.7,1.35),(4.85,8.4,1.5),(4.85,10.4,1.2)],[.2,.36,.36],"metal","6a6f71",n=8,two=True); k.pair("shin",(3.75,.0,-1.7),(1.35,.95,3.6),"metal",dark,r=.3)
    k.pair("thigh",(-.1,8.2,-2.35),(4.6,.75,4.7),"strap",dark,r=.25); k.pair("shin",(-.1,3.3,-2.3),(4.5,.75,4.6),"strap",dark,r=.25)
    k.box("torso",(-1.15,11.6,4.0),(2.3,12.2,1.0),"hard",c,r=.35,on={"back":seam([.1*i for i in range(1,10)])}); k.pair("torso",(2.3,22.3,2.9),(2.9,1.1,1.6),"metal",c,r=.35); k.tube("armR",[(4.6,22.6,2.6),(8.6,22.4,1.2)],.5,"metal",dark,n=10,two=True)
    k.tube("armR",[(8.1,21.8,0),(9.1,21.8,0)],1.05,"metal",dark,n=12,two=True); k.pair("arm",(8.2,17.0,-.6),(.7,4.4,1.2),"hard",c,r=.25); k.tube("armR",[(8.1,16.8,0),(8.95,16.8,0)],.85,"metal",dark,n=12,two=True); k.pair("arm",(8.15,13.6,-.55),(.6,3.0,1.1),"hard",c,r=.22); k.tube("armR",[(8.5,17.2,.95),(8.5,19,1.1),(8.5,20.9,.9)],[.17,.28,.28],"metal","6a6f71",n=8,two=True); k.pair("arm",(3.95,14.6,-2.3),(4.6,.7,4.6),"strap",dark,r=.22)
    if lit: k.pair("thigh",(5.8,11.0,-.2),(.14,.4,.4),"led",lit,r=.03,solid=False); k.pair("shin",(5.66,5.82,-.18),(.12,.36,.36),"led",lit,r=.03,solid=False)
def hoses(k,L,r=.22,c="17181a",part="torso"): [k.tube(part,p,r,"rubber",c,n=7,cap=False,solid=False) for p in L]
# ================================================================= from the site
@st
def cloth_s():                                              # quilted jacket of the rear
    k=Kit("cloth"); base(k,"5b5a42","4a4a3a","4a3c2c","2c231b",mat="cloth"); k.box("torso",(-4.4,11.0,-2.5),(8.8,12.6,5.0),"quilt","5f5d45",r=1.0,puff=.12,on={"front":seam(xs=(.5,))}); k.pair("arm",(3.95,13.2,-2.25),(4.2,10.9,4.5),"quilt","5f5d45",r=1.3); k.box("torso",(-3.1,22.9,-2.9),(6.2,1.7,5.8),"cloth","4d4b38",r=.6); belt(k,"4a3625",12.2,"8a7a48")
    k.pair("torso",(1.7,14.0,-2.95),(2.1,2.4,.7),"pouch","5a583f",r=.25); k.box("torso",(-4.4,12.9,2.4),(1,1,1),"cloth","5a583f"); [k.box("torso",(-.2,14.6+i*2.0,-2.85),(.42,.42,.3),"poly","2a2720",r=.12,solid=False) for i in range(5)]; k.box("torso",(-3.2,13.6,2.6),(6.4,7.0,2.5),"fab","4c4d38",r=1.1,puff=.35,taper=(.8,.8)); k.pair("torso",(2.0,13.4,-2.85),(.75,10.6,.35),"strap","4a4230",r=.12); return k
@st
def leather_s():                                            # leather coat with a bandolier harness
    k=Kit("leather"); base(k,"3f3a30","3b3c33","3a2c20","241c16",mat="cloth"); k.box("torso",(-4.4,10.6,-2.5),(8.8,13.0,5.0),"leather","4a3425",r=.9,puff=.1,on={"front":[seam(xs=(.42,)),area(.40,0,.44,1,"77715f",k=.5)],"back":seam((.35,),(.5,))}); k.pair("arm",(3.95,13.1,-2.25),(4.2,11.0,4.5),"leather","4a3425",r=1.3,on={"right":seam((.55,))}); k.box("torso",(-3.2,22.8,-3.0),(6.4,1.9,6.0),"leather","3a281c",r=.6)
    belt(k,"2a1e15",11.8,"7d6c3e"); mags(k,"4b4632",3,y=12.8,z=-4.1,w=1.9,h=3.1); k.pair("torso",(1.7,12.6,-2.95),(1.0,11.6,.45),"strap","2f2419",r=.15); k.pair("torso",(1.7,12.6,2.5),(1.0,11.6,.45),"strap","2f2419",r=.15); knee(k,"leather","3a281c"); deltoid(k,"leather","3f2c1f",h=3.4,y=20.4); k.box("torso",(-4.0,10.2,2.4),(3.4,2.9,1.6),"pouch","4b4632",r=.4); holster(k,"2f2117"); return k
@st
def iron_s():                                               # steel breastplate of the assault engineers
    k=Kit("iron"); base(k,"5a5b41","50513a","3d3226","2a2119",mat="cloth"); k.box("torso",(-3.9,14.6,-3.45),(7.8,8.6,1.4),"hard","4d5340",r=.6,taper=(.86,1),puff=.45,on={"front":[seam((.62,),(.5,)),bolts()]}); k.box("torso",(-3.7,10.9,-3.6),(7.4,3.9,1.4),"hard","4a503d",r=.5,taper=(1.04,1),puff=.25,on={"front":[seam((.5,)),bolts()]}); k.box("torso",(-2.6,8.0,-3.35),(5.2,3.0,1.1),"hard","4a503d",r=.45,taper=(1.2,1)); k.box("torso",(-3.7,14.4,2.1),(7.4,8.8,1.2),"hard","4d5340",r=.5,on={"back":[seam((.5,)),bolts()]})
    k.pair("torso",(1.8,22.5,-3.2),(1.2,1.9,6.4),"leather","3b2b1e",r=.35); k.pair("torso",(3.9,16.4,-2.2),(.5,1.1,4.4),"leather","3b2b1e",r=.15); belt(k,"3b2b1e",12.0,"85794c"); deltoid(k,"hard","4d5340",h=3.6,y=20.2); knee(k,"hard","4a503d",("hard","4a503d")); k.box("torso",(-3.4,13.6,3.4),(6.8,6.0,2.4),"fab","565740",r=.9,puff=.2); cuff(k,"3b2b1e","85794c",mat="leather"); return k
@st
def steel_s():                                              # welded plates over a dark uniform
    k=Kit("steel"); base(k,"33373a","2e3133","27231f","201d1a",mat="cloth"); vest(k,"4a5054","hard",t=1.8,h=9.2,straps="26282a",front=(seam((.40,),),bolts()),rear=(bolts(),text("МОНОЛИТ",.9,"8d9190",y=.2)),collar=("hard","42484b"),groin=("hard","454b4e")); k.box("torso",(-2.9,15.2,-4.5),(5.8,4.4,.9),"hard","525a5e",r=.4,taper=(.9,1),on={"front":bolts(.15,.45)}); belt(k,"25272a"); deltoid(k,"hard","4a5054",t=2,on={"right":bolts(.15,.6)}); forearm(k,"hard","454b4e",("hard","4a5054")); knee(k,"hard","4a5054",("hard","454b4e"),("hard","454b4e")); k.pair("torso",(4.3,9.2,-1.6),(1.1,2.9,3.2),"pouch","33363a",r=.35); return k
@st
def tanker_s():                                             # fire-proof coverall with a light vest
    k=Kit("tanker"); base(k,"24272b","24272b","2b2520","1d1a18",mat="cloth"); k.box("torso",(-4.2,11.4,-2.3),(8.4,12.4,4.6),"cloth","272b30",r=1.1,on={"front":[area(.485,0,.515,1,"6f7274",k=.6),seam((.62,))]}); vest(k,"33382f","molle",y=15.6,h=6.8,w=6.8,t=1.3,straps="2a2d28",rear=(text("ЭКИПАЖ",.8,"9c987f",y=.15),)); mags(k,"33382f",2,y=15.2,z=-4.55,w=1.9,h=2.9,x0=-3.3); radio(k,1.3,15.6,-4.6,ant=4); belt(k,"2a2d28"); deltoid(k,"fab","2d3136",h=3.2,y=20.6); knee(k,"poly","1f2123"); holster(k)
    k.box("torso",(-1.3,12.9,-2.75),(2.6,1.6,.5),"pouch","2b2f34",r=.2); k.pair("thigh",(.7,7.6,-2.6),(2.5,2.9,.8),"pouch","272b30",r=.3); hoses(k,[[(2.4,18.6,-4.1),(3.2,20.6,-3.7),(3.0,23.2,-2.9),(3.6,24.4,-1.6)]],.16); patch(k,"ТВ",h=.9); cuff(k,"2a2d28",c="1f2123"); k.box("torso",(-2.0,15.8,3.2),(4,4.6,1.1),"pouch","2d312b",r=.4); return k
@st
def assault_s():                                            # the full modern set in digital flora
    C="camo:emr"; k=Kit("assault"); base(k,C,C,"2b2d29","2a251f"); vest(k,C,t=2.1,straps="3a3f30",rear=(text("МОНОЛИТ",.8,"a8a58e",y=.10,bg="2b2f25"),),collar=("fab",C),groin=("fab",C)); mags(k,"4a5038",4,w=1.72,z=-5.5); k.box("torso",(-3.3,18.1,-4.9),(3.0,2.6,1.0),"pouch","4a5038",r=.3); radio(k,1.5,17.4,-5.1); ptt(k); belt(k,"3a3f30"); deltoid(k,"fab",C,t=0); forearm(k,"poly","2b2e28",("poly","33372c")); knee(k,"poly","33372c"); holster(k,"2a2d26"); pack(k,C,h=6.0,y=15.0); k.pair("torso",(4.35,9.4,-1.7),(1.35,3.0,3.4),"pouch","4a5038",r=.35); k.box("torso",(-4.0,9.6,2.5),(3.4,2.8,1.6),"pouch","4a5038",r=.4); ifak(k,"4a5038",.8,9.7,2.5); tq(k,3.0,18.6,-4.6,8); patch(k); return k
@st
def reb_s():                                                # operator of the jammers
    C="camo:gray"; k=Kit("reb"); base(k,C,C,"27292b","242220"); cuff(k,"2b2e30",c="2f3335"); vest(k,"3f4447",t=1.8,straps="2b2e30",collar=("fab","3f4447")); belt(k,"2b2e30"); knee(k,"poly","2a2d2f"); deltoid(k,"fab","3f4447",h=3.8,y=19.6)
    k.box("torso",(-3.0,15.0,-5.4),(6.0,3.9,1.5),"poly","24272a",r=.35,on={"front":[area(.08,.12,.66,.88,"10191a"),area(.10,.62,.64,.66,"3f8f86"),area(.14,.40,.17,.62,"3f8f86"),area(.26,.28,.29,.62,"3f8f86"),area(.36,.48,.39,.62,"3f8f86"),area(.48,.20,.51,.62,"b07a34"),area(.58,.44,.60,.62,"3f8f86"),holes(3,1,.2,.25,.75)]}); k.box("torso",(2.0,15.4,-5.65),(.7,2.9,.4),"poly","36393b",r=.12,on={"front":seam((.3,.6))})
    k.box("torso",(-3.7,13.4,4.05),(7.4,9.6,3.2),"hard","3b4043",r=.55,on={"back":[slots(9,.62,.90,.10),area(.12,.10,.88,.14,"1b1d1f"),text("РЭБ",1.3,"a5a698",y=.30)],"right":slots(4,.2,.8,.12),"left":slots(4,.2,.8,.12)}); [k.tube("torso",[(x,22.6,z),(x,23.6,z),(x,23.7,z),(x*1.12,h,z+.3)],[.42,.42,.24,.16],"poly","1b1d1f",n=8) for x,z,h in((-2.9,5.0,36),(-1.0,6.2,32),(1.0,5.0,34),(2.9,6.2,30))]; k.pair("torso",(3.65,14.4,4.5),(.8,5.0,2.2),"poly","2b2e30",r=.25)
    hoses(k,[[(3.4,14.2,5.0),(4.9,14.4,3.0),(4.9,15.4,-1.0),(3.2,16.0,-4.6)],[(-3.4,14.2,5.0),(-4.9,14.0,3.0),(-4.9,15.0,-1.0),(-3.1,16.0,-4.6)]],.24); k.box("armL",(-8.55,14.0,-1.5),(.95,3.0,3.0),"poly","232628",r=.22,on={"left":[area(.12,.14,.88,.8,"0f1a1a"),area(.2,.3,.8,.34,"3f8f86"),area(.2,.45,.6,.49,"3f8f86"),area(.2,.6,.7,.64,"3f8f86")]}); mags(k,"3f4447",2,y=12.4,z=-4.9,w=1.8,h=2.6,x0=-3.8); patch(k,"РЭБ",h=.9); return k
@st
def delta1_s():                                             # light raid set
    C="camo:multi"; k=Kit("delta1"); base(k,"6a6450",C,"3a352a","5a4a35"); cuff(k,"5c5740","8a7d58",c="4d4936"); vest(k,"6b664d",y=15.0,h=7.0,w=6.6,t=1.5,straps="5c5740"); mags(k,C[0:0] or "6b664d",3,y=14.2,z=-4.95,mag="8b7a55"); radio(k,-4.75,15.6,-1.0,pc="6b664d"); ptt(k,-2.3,20.0,-4.0); belt(k,"5c5740"); knee(k,"poly","4d4936"); holster(k,"3a372c"); k.pair("arm",(4.0,17.2,-2.12),(4.05,6.9,4.24),"fab",C,r=1.3); k.box("torso",(-2.0,15.4,3.5),(4.0,6.0,1.3),"fab","6b664d",r=.5); k.pair("torso",(4.35,9.7,-1.4),(1.2,2.7,2.8),"pouch","6b664d",r=.3); ifak(k,"6b664d",-1.5,9.9,2.4); tq(k,2.4,17.2,-4.2); patch(k,"Д-1",h=.8,bg="4a4634"); k.box("torso",(-3.0,23.0,-3.0),(6,1.3,6),"cloth","5d5842",r=.55); return k
@st
def delta2_s():                                             # heavy: plates everywhere
    C="camo:multi"; k=Kit("delta2"); base(k,C,C,"3a352a","51432f"); vest(k,C,t=2.6,h=9.4,w=7.7,straps="5c5740",collar=("fab",C),groin=("fab",C)); k.box("torso",(-2.9,17.8,-5.2),(5.8,3.6,.9),"fab","6b664d",r=.4,on={"front":text("МОНОЛИТ",.75,"2f2c22",bg="7d775c")}); mags(k,"6b664d",3,z=-6.0,w=2.1,mag="8b7a55"); radio(k,2.9,16.8,-5.3,pc="6b664d"); belt(k,"5c5740"); deltoid(k,"fab",C,h=5.6,y=17.6,w=4.9); forearm(k,"hard","5f5a44",("hard","655f48")); knee(k,"hard","655f48",("hard","5f5a44"),("fab",C)); pack(k,"6b664d",h=7.4,y=14.6,z=4.6,d=2.4); k.pair("torso",(4.7,9.0,-1.8),(1.4,3.4,3.6),"pouch","6b664d",r=.35); ifak(k,"6b664d",-1.5,9.4,2.6); patch(k,"Д-2",h=.8,bg="4a4634"); return k
@st
def ops1_s():                                               # night set
    C="camo:night"; k=Kit("ops1"); base(k,"24282c","22262a","17181a","18181a"); cuff(k,"1c1f22","4a4f53",c="1e2022"); vest(k,"262a2e",y=14.8,h=7.4,w=6.8,t=1.5,straps="1c1f22"); mags(k,"262a2e",3,y=14.0,z=-4.95); belt(k,"1c1f22"); knee(k,"poly","1e2022"); deltoid(k,"fab","24282c",h=3.0,y=20.8); holster(k); ptt(k,-2.4,20.0,-4.0); radio(k,-4.8,15.4,-1.1,pc="262a2e",ant=5); k.box("torso",(-1.9,15.2,3.5),(3.8,6.2,1.2),"fab","262a2e",r=.5); k.box("torso",(1.6,17.2,-4.4),(.8,3.6,.7),"poly","141516",r=.15,rot=(("z",-8),)); k.tube("torso",[(2.1,20.6,-4.1),(2.3,22.0,-4.0)],.32,"rubber","121314",n=8); k.pair("torso",(4.35,9.8,-1.3),(1.1,2.5,2.6),"pouch","262a2e",r=.3); patch(k,"МОНОЛИТ","5c6468","1a1c1e"); return k
@st
def ops3_s():                                               # hard shells with a powered back
    k=Kit("ops3"); base(k,"1d2023","1d2023","151617","151516"); vest(k,"262a2c","hard",t=2.2,h=9.4,w=7.6,straps="17191b",front=(seam((.34,),(.5,)),),rear=(text("МОНОЛИТ",.8,"5b6265",y=.14),),collar=("hard","23272a"),groin=("hard","23272a")); k.pair("torso",(.35,16.4,-4.75),(3.0,4.0,.8),"hard","2c3134",r=.35,taper=(.9,1)); mags(k,"1f2326",3,y=12.6,z=-5.5,h=3.1); belt(k,"17191b"); deltoid(k,"hard","2a2f32",t=3,h=5.0,w=4.9); forearm(k,"hard","262a2c",("hard","2a2f32")); knee(k,"hard","2a2f32",("hard","262a2c"),("hard","262a2c"))
    k.box("torso",(-3.4,14.4,4.2),(6.8,7.6,2.1),"hard","212528",r=.5,taper=(.9,.8),on={"back":[slots(6,.52,.86,.12),area(.40,.12,.60,.16,"6fae5c",True)]}); k.pair("torso",(2.7,14.8,4.4),(1.3,6.6,1.6),"metal","2f3437",r=.45); hoses(k,[[(2.8,21.2,5.2),(3.9,23.2,3.6),(3.6,24.6,1.4)],[(-2.8,21.2,5.2),(-3.9,23.2,3.6),(-3.6,24.6,1.4)]],.26); holster(k); k.box("armL",(-8.65,14.0,-1.3),(.6,2.6,2.6),"poly","15181a",r=.15,on={"left":[area(.14,.14,.86,.86,"0d1512"),area(.24,.36,.76,.42,"6fae5c",True),area(.24,.58,.56,.64,"6fae5c",True)]}); return k
@st
def reaper_s():                                             # long-range killer: cape, dark plates, a string of match rounds
    k=Kit("reaper"); base(k,"222325","202123","151515","161514"); vest(k,"27292b",y=14.2,h=8.4,w=7.0,t=1.9,straps="1b1c1e",groin=("fab","242628")); mags(k,"2b2d2e",2,y=13.2,z=-5.3,w=2.3,h=3.8,x0=-3.6); [k.box("torso",(.9+i*.72,14.6,-4.75),(.6,2.6,.75),"metal","8a713e",r=.26,taper=(.6,.6)) for i in range(4)]; k.box("torso",(.7,14.0,-4.9),(3.0,1.5,1.0),"strap","1e2022",r=.2); belt(k,"1b1c1e"); deltoid(k,"hard","2c2f31",t=2,h=4.6); forearm(k,"hard","27292b",("hard","2c2f31")); knee(k,"hard","2c2f31",("hard","27292b")); holster(k)
    k.box("torso",(-5.0,21.4,-3.3),(10,2.9,6.8),"cloth","262627",r=1.2,taper=(.70,.76),puff=.2); [k.box("cape",(-4.7+i*3.2,1.8+abs(i-1)*.5,3.5+.12*(i==1)),(3.05,21.0,.35),"cloth","262627" if i!=1 else "232324",r=.16,on={"back":ragged(1.6,i),"front":ragged(1.6,i),"right":ragged(1.0,i),"left":ragged(1.0,i)},taper=(.86,1),skip=("bottom",)) for i in range(3)]; k.tube("torso",[(-3.2,13.6,3.2),(3.4,23.6,3.0)],.55,"cloth","1c1d1e",n=8); k.box("torso",(-2.4,18.2,-4.35),(2.6,1.6,.5),"cloth","1d1e1f",r=.15,on={"front":text("ЖНЕЦ",.75,"8f3a30")}); tq(k,2.7,18.8,-4.2,8); patch(k,"РИП","8f3a30","1a1b1c",.8); return k
def gost(k,p,q,cl,mark,cap):
    base(k,cl,cl,"26282a","211f1d"); vest(k,p,"hard",t=2.6,h=9.6,w=7.9,straps="222426",front=(seam((.36,.70)),bolts(.2,.6)),rear=(seam((.45,)),text("ГОСТ",1.2,mark,y=.12),bolts(.2,.6)),collar=("hard",p),groin=("hard",p)); k.box("torso",(-2.7,17.6,-5.3),(5.4,3.9,.95),"hard",q,r=.4,taper=(.88,1),on={"front":[text("5",1.1,mark,y=.5),bolts(.14,.42)]}); mags(k,cap,3,z=-6.1,w=2.1); belt(k,"222426"); deltoid(k,"hard",p,t=3,h=5.4,w=5.1,y=18.2,on={"right":bolts(.18,.8)}); forearm(k,"hard",p,("hard",q)); knee(k,"hard",q,("hard",p),("hard",p)); holster(k); pack(k,cap,h=6.4,y=14.8,z=4.6,d=2.0); k.pair("torso",(4.7,9.0,-1.8),(1.3,3.2,3.6),"pouch",cap,r=.35); radio(k,2.9,16.6,-5.2,pc=cap); return k
@st
def gost_gold_s(): return gost(Kit("gost_gold"),"554932","675638","36342b","26211a","45412f")
@st
def gost_black_s(): return gost(Kit("gost_black"),"2c2f33","363a3f","212327","8f949a","25282b")
@st
def monolith_s():                                           # guard of the server: graphite plates, a powered frame, one cold blue line
    B="5fa8c8"; k=Kit("monolith"); base(k,"25282d","25282d","17181b","18181b"); vest(k,"3a3f47","hard",t=2.5,h=9.6,w=7.9,straps="1d1f23",front=(seam((.30,),(.5,)),bolts(.17,.55)),rear=(seam((.4,)),),collar=("hard","343941"),groin=("hard","343941")); k.pair("torso",(.3,15.4,-5.25),(3.2,5.0,.95),"hard","434952",r=.4,taper=(.92,1)); k.box("torso",(-1.5,20.6,-4.95),(3.0,.24,.3),"led",B,r=.08,solid=False); k.box("torso",(-2.8,18.2,-5.45),(2.4,.8,.25),"cloth","20242a",r=.06,on={"front":text("МОНОЛИТ",.42,"9aa4ad")},solid=False); mags(k,"2a2e34",3,y=12.5,z=-5.9,h=3.0); belt(k,"1d1f23")
    exo(k,"4a5058","202327",B); deltoid(k,"hard","3f454d",t=3,h=5.4,w=5.1); forearm(k,"hard","3a3f47",("hard","434952")); knee(k,"hard","434952",("hard","3a3f47"),("hard","3a3f47")); k.box("torso",(-3.5,14.6,4.6),(7.0,7.8,2.4),"hard","31363d",r=.55,taper=(.9,.82),on={"back":[text("МОНОЛИТ",.85,"98a2ab",y=.16),slots(7,.55,.88,.12)]}); k.pair("torso",(2.8,20.6,5.0),(1.4,3.0,1.6),"metal","2a2e33",r=.45); hoses(k,[[(2.6,14.8,5.8),(4.9,13.2,4.4),(5.1,11.6,2.2)],[(-2.6,14.8,5.8),(-4.9,13.2,4.4),(-5.1,11.6,2.2)]],.26); holster(k); patch(k,bg="1c2025",c="9aa4ad"); return k
# ================================================================= the exclusive line
@st
def redforest_s():                                          # scout of the red forest: autumn camouflage, long patrol
    C="camo:autumn"; k=Kit("redforest"); base(k,C,C,"33291f","2f241a"); vest(k,"4a3d2c",y=14.4,h=8.2,w=7.1,t=1.9,straps="3a3022",groin=("fab",C)); mags(k,"4a3d2c",4,w=1.7,z=-5.3); k.box("torso",(-3.0,18.6,-4.75),(2.7,2.4,1.0),"pouch","4a3d2c",r=.3); radio(k,1.3,17.8,-4.9,pc="4a3d2c"); belt(k,"3a3022"); deltoid(k,"fab",C,h=4.4); forearm(k,"leather","3f2f22",("poly","3a3228")); knee(k,"poly","3f372b",("fab",C)); holster(k,"33291f"); pack(k,C,h=8.0,y=14.0,z=4.0,d=3.2,roll="4d4a35"); k.box("torso",(-5.0,21.3,-3.4),(10,2.8,7.0),"fab",C,r=1.2,taper=(.72,.76),puff=.2); k.box("torso",(-2.6,18.4,-5.3),(1.9,1.2,.5),"poly","2a2a24",r=.15,on={"front":area(.15,.25,.85,.75,"141d14")})
    k.box("torso",(-4.75,14.0,-2.8),(.9,4.4,1.0),"leather","33261b",r=.25); k.box("torso",(-4.7,18.0,-2.65),(.7,2.0,.7),"poly","1d1c19",r=.2); k.box("torso",(4.1,13.6,4.4),(1.9,4.2,2.0),"metal","4c5240",r=.8); ifak(k,"4a3d2c",-1.5,9.6,2.5); patch(k,"РАЗВЕДКА","a08c66","332a1e",.45); return k
@st
def polyn_s():                                              # ghillie over a light set
    k=Kit("polyn"); base(k,"camo:emr","camo:emr","2b2d26","2a261f"); vest(k,"3d422f",y=14.8,h=7.2,w=6.8,t=1.5,straps="33372a"); mags(k,"3d422f",3,y=14.0,z=-5.0); belt(k,"33372a"); knee(k,"poly","33362b"); holster(k,"2b2d26"); r=np.random.default_rng(4); al4={f:ragged(1.4,3) for f in("front","back","right","left")}
    k.box("torso",(-5.1,20.2,-3.7),(10.2,4.3,7.5),"grass",None,r=1.4,taper=(.70,.72),on=al4); k.box("torso",(-4.9,15.6,2.5),(9.8,7.2,1.6),"grass",None,r=.7,on={"back":ragged(2,5)}); k.pair("arm",(4.0,17.4,-2.55),(4.5,6.6,5.1),"grass",None,r=1.3,on=al4); k.pair("thigh",(2.6,5.2,-2.5),(1.9,6.2,5.0),"grass",None,r=.7,on=al4)
    [k.box("cape",(-4.9+i*2.45,2.6+(i%2)*1.2,3.7+.25*(i%2)),(2.7,19.6,.6),"grass",None,r=.25,on={"back":ragged(2.6,i+7),"front":ragged(2.6,i+7),"right":ragged(1.5,i),"left":ragged(1.5,i)},taper=(.9,1),skip=("bottom",)) for i in range(4)]
    for i in range(34):                                     # tufts
        a=r.uniform(0,2*math.pi); y=r.uniform(16.5,23.5); q=4.6 if y>20 else 4.4; x,z=q*math.sin(a)*1.05,q*math.cos(a)*.72; 
        if z<-2.0 and y<21: continue
        k.box("torso",(x-.5,y-2.2,z-.25),(1.0,2.6,.5),"grass",None,r=.2,rot=(("z",r.uniform(-26,26)),("x",r.uniform(-14,14))),taper=(.5,.6),solid=False)
    [k.pair("arm",(7.7+r.uniform(-.3,.3),r.uniform(14.5,20),r.uniform(-2.4,1.6)),(.8,2.8,.9),"grass",None,r=.2,rot=(("z",r.uniform(4,24)),),taper=(.5,.6),solid=False) for _ in range(12)]; [k.box("cape",(r.uniform(-4.8,3.8),r.uniform(5,20),4.2),(1.0,3.0,.7),"grass",None,r=.2,rot=(("z",r.uniform(-24,24)),),taper=(.5,.6),solid=False) for _ in range(20)]; return k
@st
def cherenkov_s():                                          # sealed protective suit with a closed breathing loop
    k=Kit("cherenkov"); base(k,"4f5544","4f5544","1d1e1f","1b1b1b",mat="cloth",puff=.22); k.box("torso",(-4.3,11.0,-2.4),(8.6,12.6,4.8),"rubber","565c49",r=1.2,puff=.25,on={"front":[seam(xs=(.62,)),area(.60,0,.64,1,"24261f",k=.7)]}); k.pair("arm",(3.95,14.8,-2.3),(4.3,9.2,4.6),"rubber","565c49",r=1.45,puff=.2); k.pair("arm",(4.05,10.9,-2.15),(3.9,4.4,4.3),"rubber","1c1d1e",r=.9,on={"right":[area(x,.66,x+.01,1,"070808",k=.7) for x in(.25,.5,.75)]+[seam((.12,.26,.40),k=.72)],"front":[area(.48,.72,.49,1,"070808",k=.6),seam((.12,.26,.40),k=.72)],"left":[area(x,.66,x+.01,1,"070808",k=.7) for x in(.25,.5,.75)],"back":seam((.12,.26,.40),k=.72)}); k.pair("arm",(7.75,11.6,-1.75),(.7,1.3,3.5),"hard","3c4238",r=.25,on={"right":[seam(xs=(.3,.66)),bolts(.1,.2)]}); k.pair("thigh",(-.1,5.2,-2.35),(4.3,7.2,4.7),"rubber","4f5544",r=1.25,puff=.2); k.pair("shin",(-.12,-.05,-2.45),(4.25,4.9,4.9),"rubber","1b1c1c",r=.9); k.pair("shin",(-.18,-.08,-3.6),(4.35,2.1,6.0),"rubber","191a1a",r=.7,taper=(.9,.8),shift=(0,.4))
    k.pair("arm",(3.75,14.75,-2.5),(4.7,.95,5.0),"metal","596059",r=.35,on={"right":[slots(3,.35,.75)],"front":[slots(3,.35,.75)]}); k.pair("arm",(3.85,16.3,-2.42),(4.5,.55,4.84),"strap","a8954c",r=.2); k.pair("arm",(8.0,14.55,-.8),(.75,1.35,1.6),"hard","2a2d2a",r=.15,on={"right":bolts(.1,.2)})      # the glove is clamped to the sleeve, air does not pass
    k.box("armR",(8.15,17.1,-1.3),(.6,2.3,2.6),"poly","1a1c1c",r=.15,on={"right":[area(.12,.12,.88,.66,"12191a"),area(.22,.26,.62,.34,"c9b45a",True),area(.22,.44,.78,.52,"7fa8b8",True),area(.2,.78,.36,.9,"9a3a2a"),area(.62,.78,.8,.9,"5c6468")]}); k.tube("armR",[(8.1,15.3,1.75),(8.55,17.0,2.05),(8.35,19.2,2.1),(7.2,21.6,2.3)],.34,"rubber","17181a",n=7,two=True,cap=False,solid=False)
    vest(k,"3f4538",t=1.6,y=14.0,h=8.4,w=7.2,straps="2b2e26",groin=None); belt(k,"2b2e26"); k.box("torso",(-2.6,16.4,-5.2),(5.2,3.6,1.7),"hard","5a5f55",r=.4,on={"front":[area(.08,.16,.54,.62,"121a1c"),area(.12,.44,.50,.48,"7fa8b8"),area(.16,.28,.36,.32,"7fa8b8"),holes(2,1,.3,.3,.7),bolts(.13,.4)]}); k.tube("torso",[(1.6,18.4,-5.1),(1.6,18.4,-5.6)],.75,"metal","2a2c2c",n=12,lens_="c9c6b0"); k.box("torso",(-3.7,17.0,-4.9),(.9,2.8,1.1),"poly","8a5a26",r=.3)
    k.box("torso",(-3.8,12.8,4.0),(7.6,10.0,3.4),"hard","4d5349",r=.9,taper=(.94,.9),on={"back":[text("МОНОЛИТ",.75,"a9a98f",y=.10),slots(8,.70,.90,.11),bolts(.17,.7)]}); [k.tube("torso",[(x,13.2,7.6),(x,20.0,7.6),(x,20.7,7.6),(x,21.4,7.6)],[1.25,1.25,.7,.45],"metal","5c6468",n=14) for x in(-1.9,1.9)]; k.pair("torso",(3.6,13.6,4.4),(.9,6.4,2.4),"poly","2a2d28",r=.35)
    for sg in(-1,1): k.tube("torso",[(sg*3.0,22.4,5.2),(sg*4.9,23.4,3.2),(sg*4.7,23.6,-.4),(sg*3.0,23.2,-3.4),(sg*1.4,23.0,-4.6)],.62,"rubber","17181a",n=9,on=seam([i/26 for i in range(26)],k=.5,w=.13),cap=False)
    knee(k,"rubber","202222"); k.box("torso",(-4.2,23.2,-3.0),(8.4,1.6,6.0),"rubber","33372c",r=.6); k.pair("torso",(4.5,9.4,-1.7),(1.3,3.0,3.4),"pouch","3f4538",r=.35); patch(k,"РХБЗ","c9b45a","2b2e26",.8); k.box("armL",(-8.7,14.6,-1.3),(.6,2.4,2.6),"poly","1a1c1c",r=.15,on={"left":[area(.14,.14,.86,.86,"12191a"),area(.25,.42,.75,.48,"7fa8b8",True)]}); return k
@st
def sarcophagus_s():                                        # bomb suit on an exoskeleton
    A_="c9902e"; k=Kit("sarcophagus"); base(k,"3c4034","3c4034","24262a","211f1c",puff=.25); vest(k,"4a4f41","hard",t=3.3,h=10.2,w=8.6,y=13.2,straps="23251f",front=(seam((.30,.66)),bolts(.24,.7)),rear=(seam((.5,)),),groin=("fab","42473a")); k.box("torso",(-3.3,16.6,-6.5),(6.6,5.0,1.2),"hard","555a4b",r=.45,taper=(.9,1),on={"front":[text("САРКОФАГ-4",.72,"b9b49a",y=.18),seam((.42,)),bolts(.18,.5)]}); k.box("torso",(-4.9,22.2,-4.9),(9.8,3.8,2.2),"hard","4a4f41",r=.7,taper=(.92,.9)); k.box("torso",(-4.9,22.2,2.6),(9.8,4.0,2.0),"hard","4a4f41",r=.7,taper=(.92,.9)); k.pair("torso",(4.1,22.2,-4.2),(1.5,3.4,8.0),"hard","4a4f41",r=.6)
    exo(k,"5a5a50","26272a",A_,big=1.18); deltoid(k,"hard","4a4f41",t=2,h=6.6,w=5.9,y=17.4,on={"right":[text("04",1.6,"b9b49a",y=.4),bolts(.22,.9)]}); k.pair("arm",(3.75,12.9,-2.75),(4.8,4.5,5.5),"hard","454a3c",r=.8,on={"right":seam((.5,)),"front":seam((.5,))}); knee(k,"hard","555a4b"); k.pair("thigh",(-.05,6.6,-3.4),(4.2,5.0,1.7),"hard","4a4f41",r=.6,on={"front":[seam((.5,)),bolts(.18,.55)]}); k.pair("shin",(-.1,.9,-3.3),(4.2,3.9,1.7),"hard","454a3c",r=.6); k.pair("shin",(-.25,-.05,-4.1),(4.5,1.9,6.8),"hard","3a3d33",r=.6,taper=(.9,.8),shift=(0,.4))
    k.box("torso",(-4.1,13.0,5.0),(8.2,9.6,3.3),"hard","41463a",r=.7,on={"back":[slots(9,.58,.86,.12),text("МОНОЛИТ",.9,"b9b49a",y=.14),bolts(.2,.7)]}); k.pair("torso",(2.6,20.8,6.0),(1.5,3.8,1.5),"metal","2c2d2b",r=.5); hoses(k,[[(3.6,14.0,7.0),(5.8,13.0,5.0),(5.9,11.6,2.0)],[(-3.6,14.0,7.0),(-5.8,13.0,5.0),(-5.9,11.6,2.0)],[(3.4,22.0,6.4),(5.6,23.0,4.2),(6.6,22.0,2.6)],[(-3.4,22.0,6.4),(-5.6,23.0,4.2),(-6.6,22.0,2.6)]],.34); mags(k,"3a3e32",3,y=12.6,z=-6.7,w=2.3,h=3.2); return k
@st
def obelisk_s():                                            # powered armour, the best there is
    V="9a7fd0"; k=Kit("obelisk"); base(k,"1b1c1f","1b1c1f","131315","131314",puff=.1); vest(k,"2b2d32","hard",t=2.9,h=10.0,w=8.3,y=13.4,straps="151618",front=(seam((.28,.62),(.5,)),bolts(.18,.6)),rear=(seam((.35,)),),collar=("hard","26282c"),groin=("hard","26282c")); k.pair("torso",(.25,17.2,-5.75),(3.5,4.4,1.0),"hard","36393f",r=.42,taper=(.86,1),shift=(-.15,.1)); k.pair("torso",(.25,14.0,-5.6),(3.2,3.0,.9),"hard","313439",r=.4); k.box("torso",(-.22,17.6,-5.9),(.3,1.5,.3),"led",V,r=.08,solid=False); exo(k,"3d4046","191a1d",V,big=1.1)
    k.pair("arm",(3.95,18.2,-3.0),(5.6,5.8,6.0),"hard","303338",r=1.0,rot=(("z",6),),taper=(.80,.86),on={"right":[seam((.55,)),bolts(.2,.8),text("МОНОЛИТ",.5,"8b8f98",y=.30)]}); k.pair("arm",(7.7,16.2,-2.6),(1.5,2.6,5.2),"hard","2b2d32",r=.45); forearm(k,"hard","2b2d32",("hard","36393f")); k.pair("arm",(3.85,13.4,-2.7),(4.3,3.6,5.3),"hard","2b2d32",r=.7,on={"right":seam((.3,.7))}); knee(k,"hard","36393f",("hard","2b2d32"),("hard","2b2d32")); k.pair("shin",(-.12,.0,-3.8),(4.3,1.9,6.4),"hard","26282c",r=.6,taper=(.9,.8),shift=(0,.4))
    k.box("torso",(-3.9,13.6,5.0),(7.8,9.4,2.8),"hard","26282c",r=.6,taper=(.86,.8),on={"back":[text("ОБЕЛИСК",.70,"8b8f98",y=.13),slots(9,.60,.88,.12),bolts(.18,.6)]}); k.pair("torso",(2.7,17.4,7.0),(1.7,5.0,1.5),"metal","1f2124",r=.55,on={"back":slots(2,.1,.9,.14)}); k.pair("torso",(3.9,21.0,5.2),(2.4,3.6,1.2),"hard","303338",r=.4,rot=(("z",-20),)); hoses(k,[[(3.4,14.4,6.6),(5.4,13.2,4.8),(5.5,11.8,2.0)],[(-3.4,14.4,6.6),(-5.4,13.2,4.8),(-5.5,11.8,2.0)]],.3); mags(k,"1f2124",3,y=12.3,z=-6.1,h=2.8); holster(k); return k
# ================================================================= those who guard the stone: torn concrete for a camouflage, red glass for eyes
RED_="ff3a1e"
@st
def zoneexo_s():                                            # the frame: everything it carries is as thick as a door, and a furnace on the back drives it
    C="camo:zone"; k=Kit("zoneexo"); base(k,"24272a","24272a","141517","161617",puff=.12); vest(k,C,"hard",t=3.2,h=10.4,w=8.8,y=13.0,straps="1a1c1e",front=(seam((.64,)),bolts(.24,.7)),rear=(seam((.5,)),),collar=("hard",C),groin=("hard",C))
    k.pair("torso",(.35,17.4,-6.2),(3.7,4.6,1.1),"hard",C,r=.4,on={"front":bolts(.2,.6)}); k.box("torso",(-.5,17.0,-6.4),(1.0,5.2,.6),"metal","3c4143",r=.2); k.box("torso",(-2.7,14.0,-6.4),(5.4,2.8,1.5),"poly","1d2022",r=.3,on={"front":[slots(3,.5,.86),area(.10,.14,.30,.30,RED_,True),area(.40,.14,.90,.28,"0e1012")]})
    k.box("torso",(-5.2,22.0,-4.7),(10.4,3.6,2.0),"hard",C,r=.5); k.box("torso",(-5.2,22.0,2.7),(10.4,4.2,2.2),"hard",C,r=.5); k.pair("torso",(4.2,22.0,-4.0),(1.6,3.2,8.2),"hard",C,r=.5)
    exo(k,"8b9293","1e2123",RED_,big=1.45); deltoid(k,"hard",C,t=1,h=5.2,w=5.3,y=19.2,on={"right":bolts(.22,.9)}); k.pair("arm",(3.75,12.9,-2.75),(4.6,4.2,5.5),"hard",C,r=.6,on={"right":seam((.5,)),"front":seam((.5,))}); k.pair("arm",(4.1,10.6,-2.2),(4.0,1.8,4.4),"metal","2a2e30",r=.3)
    k.pair("arm",(9.2,20.0,-1.6),(1.3,3.2,3.2),"metal","1e2123",r=.3,on={"right":[bolts(),area(.38,.38,.62,.62,"9aa1a2")]}); k.pair("arm",(9.3,16.9,-1.3),(1.2,2.4,2.6),"metal","1e2123",r=.3,on={"right":area(.34,.34,.66,.66,RED_,True)}); k.pair("arm",(9.5,19.0,-.7),(.9,1.6,1.4),"metal","8b9293",r=.2); k.pair("arm",(9.4,11.6,-.8),(.9,5.4,1.6),"metal","8b9293",r=.2); k.pair("arm",(8.7,17.4,1.6),(1.0,4.8,1.0),"metal","b3babb",r=.2); k.pair("arm",(8.7,12.4,1.7),(1.0,3.6,1.0),"metal","b3babb",r=.2); k.pair("arm",(8.5,10.6,-1.7),(1.5,1.4,3.4),"metal","1e2123",r=.2)          # the frame of the arm, its two joints, its rams
    k.pair("thigh",(5.9,6.9,1.3),(1.0,4.2,1.0),"metal","b3babb",r=.2); k.pair("shin",(5.6,1.4,1.3),(1.0,3.6,1.0),"metal","b3babb",r=.2); k.pair("torso",(4.6,22.4,3.6),(2.6,1.4,1.6),"metal","8b9293",r=.3)
    knee(k,"hard",C); k.pair("thigh",(-.05,6.5,-3.5),(4.3,5.2,1.8),"hard",C,r=.5,on={"front":[seam((.5,)),bolts(.18,.55)]}); k.pair("shin",(-.1,.9,-3.4),(4.3,4.0,1.9),"hard",C,r=.5,on={"front":seam((.4,))}); k.pair("shin",(-.3,-.05,-4.3),(4.7,2.0,7.2),"hard","3c4143",r=.5); k.pair("shin",(.3,-.05,-5.0),(3.5,1.0,1.0),"metal","6a7071",r=.2)
    k.box("torso",(-4.2,12.6,5.0),(8.4,8.8,3.4),"hard",C,r=.5,on={"back":[slots(9,.60,.90,.12),area(.34,.18,.66,.30,RED_,True),bolts(.2,.7)]}); [k.tube("torso",[(x,13.0,9.2),(x,20.6,9.2)],1.3,"metal","555b5c",n=12) for x in(-2.4,2.4)]; [k.box("torso",(x-1.35,16.2,7.9),(2.7,.8,2.8),"strap","1a1c1e",r=.1) for x in(-2.4,2.4)]
    k.pair("torso",(1.5,20.6,6.0),(2.2,6.6,1.8),"metal","2a2e30",r=.3,on={"back":slots(3,.2,.8),"top":area(.2,.2,.8,.8,"ff7a30",True)}); k.tube("torso",[(3.9,21.4,7.0),(3.9,31.5,7.0)],.25,"rubber","121314",n=6); hoses(k,[[(3.7,14.0,7.2),(6.0,13.0,5.0),(6.1,11.6,2.0)],[(-3.7,14.0,7.2),(-6.0,13.0,5.0),(-6.1,11.6,2.0)],[(3.4,22.0,6.6),(5.8,23.4,4.4),(6.9,22.2,2.6)],[(-3.4,22.0,6.6),(-5.8,23.4,4.4),(-6.9,22.2,2.6)]],.5); mags(k,"3c4143",3,y=10.6,z=-5.6,w=2.3,h=3.0); return k
@st
def zoneexohelm_h():                                        # two red eyes in a closed mask under a brow of steel, hoses down to the chest
    C="camo:zone"; k=Kit("h_zoneexo"); k.box("head",(-4,24,-4),(8,8,8),"poly","131516",r=.9,infl=.45); shell(k,"hard",C,low(30.4,25.0,24.4,54,12),(5.7,6.7,6.0),27.9); k.box("head",(-4.7,23.2,-6.6),(9.4,6.6,2.8),"hard","2b2f31",r=.7); k.box("head",(-5.2,29.6,-7.4),(10.4,1.9,2.6),"hard",C,r=.5); k.pair("head",(.55,26.6,-7.0),(3.3,2.2,.9),"rubber","0d0e0f",r=.3); k.pair("head",(.95,27.0,-7.35),(2.4,1.4,.5),"led",RED_,r=.1,solid=False)
    k.box("head",(-1.6,23.0,-8.0),(3.2,3.1,1.6),"poly","1c1f20",r=.4,on={"front":slots(3,.25,.8)}); [k.tube("head",[(sg*2.9,24.6,-6.6),(sg*4.6,24.0,-8.0)],[1.25,1.25],"metal","4a5051",n=14,on=seam((.4,.7))) for sg in(-1,1)]; k.pair("head",(5.0,25.6,-2.8),(1.3,4.6,5.2),"hard",C,r=.5,on={"right":[bolts(),seam((.5,))]}); k.box("head",(-1.2,33.7,-5.0),(2.4,1.1,9.6),"hard","3c4143",r=.4); k.box("head",(-2.8,26.6,5.4),(5.6,5.0,1.5),"hard","3c4143",r=.4,on={"back":slots(5,.3,.75)}); k.box("head",(3.6,32.0,-6.6),(2.0,1.7,2.4),"metal","25282a",r=.3); k.tube("head",[(4.6,32.8,-6.6),(4.6,32.8,-7.2)],.7,"metal","25282a",n=12,lens_="f4e6c0"); return k
@st
def zonearmor_s():                                          # the same cloth on those who walk: a coat of plates, a hood, a mask with a filter
    C="camo:zone"; k=Kit("zonearmor"); base(k,C,C,"1b1d1f","1a1a1b",puff=.2); vest(k,"4a5052","molle",t=2.4,h=9.4,w=7.8,y=13.6,straps="24282a",collar=("fab",C),groin=("hard","565c5e")); k.pair("torso",(.3,17.0,-5.2),(3.2,4.4,.9),"hard","747a7b",r=.35,on={"front":bolts()}); mags(k,"3c4143",3,y=12.8,z=-5.9,w=2.1); belt(k,"24282a"); radio(k,2.7,17.6,-5.9,pc="3c4143"); deltoid(k,"hard",C,t=1,h=5.0,w=4.9); forearm(k,"hard","565c5e",("hard","3c4143")); knee(k,"hard","565c5e",("hard",C),("hard",C)); holster(k); ifak(k,"3c4143",-1.5,9.4,2.6)
    pack(k,"4a5052",h=6.8,y=14.8,z=4.4,d=2.2); [k.tube("torso",[(x,14.6,7.4),(x,20.2,7.4)],.95,"metal","6a7071",n=12) for x in(-1.5,1.5)]; hoses(k,[[(1.5,20.4,7.4),(3.6,23.6,5.0),(4.8,23.4,-.6),(2.6,23.2,-4.2)]],.5); k.box("torso",(-5.0,21.4,-3.5),(10,2.9,7.1),"fab",C,r=1.2,puff=.2); return k
@st
def zonearmorhelm_h():
    C="camo:zone"; k=Kit("h_zonearmor"); gasmask(k,"1f2224",RED_,side=1,filt="565c5e"); k.pair("head",(1.05,27.1,-6.05),(1.6,1.6,.5),"led",RED_,r=.1,solid=False); shell(k,"fab",C,low(29.6,26.0,25.0),(5.3,6.1,5.6)); k.box("head",(-4.4,30.0,-6.5),(8.8,1.4,1.3),"rubber","1c1e20",r=.4); k.pair("head",(4.9,25.0,-2.4),(1.1,3.9,4.4),"hard","565c5e",r=.5,on={"right":bolts()}); k.box("head",(-4.7,23.0,1.0),(9.4,4.4,4.6),"fab",C,r=.8); return k
# ================================================================= armies of the world: a vest over one's own skin
def marks(k,n,z,arms=8.5,y=20.0):
    """Only for the icons: in the game flags and ranks belong to the wearer, see Marks.java."""
    if not ICON: return
    h=len(BIG[n])/2; k.box("armR",(arms,21.5-h/2-.5,-3),(.5,h+1,6),"cloth","17191a",on={"right":grid_(BIG[n])}); k.box("torso",(-2.5,y,z),(5,h,1),"cloth","17191a",on={"front":grid_(BIG[n])})
ICON=False
def arm_flag(k,n): marks(k,n,dict(ru=-5,us=-5.5,ua=-5,de=-5.5,gb=-5.5,fr=-4.5,cn=-4.5,il=-5.5)[n]-.5)
@st
def ru_s():                                                 # 6B45
    C="camo:emr"; k=Kit("ru"); vest(k,C,w=8,t=2.0,y=13,h=10,straps="3a3f30",collar=("fab",C),groin=("fab",C)); mags(k,"4a5038",4,w=1.75,z=-5.4); k.box("torso",(-3.4,18.0,-4.8),(3.0,2.6,1.0),"pouch","4a5038"); radio(k,1.5,17.4,-5.1); deltoid(k,"fab",C,h=6.0); belt(k,"3a3f30"); k.box("torso",(-3.0,15.0,4.0),(6,6,1.5),"fab",C,on={"back":text("МОНОЛИТ",.8,"a8a58e",y=.15)}); k.pair("torso",(4.5,11.0,-1.6),(1.3,3.0,3.3),"pouch","4a5038"); arm_flag(k,"ru"); return k
@st
def us_s():                                                 # IOTV: broad, high collar, plate pocket in front
    C="camo:multi"; k=Kit("us"); vest(k,C,w=8.6,t=2.3,y=12.5,h=10.5,straps="6b664d",collar=("fab",C),groin=("molle","6b664d")); k.box("torso",(-3.2,17.0,-5.0),(6.4,5.0,1.0),"molle","7a7355"); mags(k,"7a7355",3,y=12.8,z=-5.8,w=2.2,mag="8b7a55"); k.pair("torso",(4.4,13.5,-2.4),(1.1,6.5,4.8),"molle",C); deltoid(k,"fab",C,h=3.8,y=20.0); ifak(k,"7a7355",.6,12.6,4.2); k.box("torso",(-3.6,12.8,4.2),(3.6,3.4,1.6),"pouch","7a7355"); radio(k,-4.9,17.0,-1.2,pc="7a7355"); arm_flag(k,"us"); return k
@st
def ua_s():                                                 # Korsar: a close plate carrier with a wide side band
    C="camo:mm14"; k=Kit("ua"); vest(k,C,w=7.2,t=1.7,y=14,h=8.6,straps="6b674f"); k.pair("torso",(3.8,14.5,-2.6),(1.0,4.0,5.2),"molle",C); mags(k,"7a7458",3,y=13.6,z=-5.1); k.box("torso",(-2.6,19.6,-4.4),(5.2,2.2,.8),"fab","7a7458",on={"front":text("МОНОЛИТ",.7,"2f2c22",y=.4)}); belt(k,"5a563f"); k.pair("torso",(4.4,10.6,-1.6),(1.3,3.0,3.2),"pouch","7a7458"); k.box("torso",(-1.8,15,3.7),(3.6,6,1.2),"fab","7a7458"); tq(k,2.6,17.6,-4.5); ptt(k); arm_flag(k,"ua"); return k
@st
def de_s():                                                 # Bundeswehr: flecktarn, round collar, a row of large pockets
    C="camo:fleck"; k=Kit("de"); vest(k,C,mat="fab",w=8.2,t=1.9,y=13,h=10,straps="3b4030",collar=("fab",C)); k.box("torso",(-.5,13,-4.6),(1,9.5,.7),"strap","2b2f24"); k.pair("torso",(.7,13.2,-5.4),(3.2,3.8,1.6),"pouch",C); k.pair("torso",(.9,18.0,-4.9),(2.8,2.6,1.1),"pouch",C); belt(k,"33382a"); k.pair("torso",(4.4,10.4,-1.8),(1.5,3.3,3.6),"pouch","4a5038"); k.box("torso",(-3.2,14,3.8),(6.4,7.6,1.8),"fab",C); deltoid(k,"fab",C,h=2.8,y=21.0); arm_flag(k,"de"); return k
@st
def gb_s():                                                 # Osprey: plates in outer pockets, tall collar, long brassards
    C="camo:mtp"; k=Kit("gb"); vest(k,C,w=8.0,t=1.6,y=13,h=10,straps="6b6447",collar=("fab",C)); k.box("torso",(-3.0,15.6,-5.0),(6,6.4,1.6),"fab",C,on={"front":seam((.12,),())}); k.box("torso",(-3.0,15.2,3.4),(6,6.8,1.6),"fab",C); mags(k,"756c4c",4,y=12.4,z=-5.5,w=1.75,h=3.2,mag="26282a"); deltoid(k,"fab",C,h=8.0,y=16.4,w=4.7); k.box("torso",(-4.4,23.6,-3.8),(8.8,1.8,1.0),"fab",C); belt(k,"5c5639"); k.pair("torso",(4.4,11.2,-1.6),(1.3,2.8,3.2),"pouch","756c4c"); arm_flag(k,"gb"); return k
@st
def fr_s():                                                 # SMB: modular, broad shoulders, pistol on the chest
    C="camo:cce"; k=Kit("fr"); vest(k,C,w=7.6,t=1.8,y=13.5,h=9.3,straps="5f5640"); k.pair("torso",(3.2,22.4,-3.2),(1.9,1.8,6.4),"fab",C); mags(k,"6e6046",3,y=13.0,z=-5.3,w=1.9); k.box("torso",(.6,17.6,-4.9),(3.0,1.8,1.1),"poly","232524"); k.box("torso",(2.6,16.6,-4.8),(1.2,1.6,1.0),"poly","1b1c1c"); k.box("torso",(-3.4,18.0,-4.7),(2.8,2.8,.9),"pouch","6e6046"); belt(k,"4d4632"); k.pair("torso",(4.4,10.8,-1.7),(1.4,3.0,3.4),"pouch","6e6046"); k.box("torso",(-2.8,14.2,3.9),(5.6,7.0,2.2),"fab",C); arm_flag(k,"fr"); return k
@st
def cn_s():                                                 # Type 19: starry digital, light, quick release
    C="camo:xing"; k=Kit("cn"); vest(k,C,w=7.0,t=1.5,y=14.2,h=8.2,straps="4b4a35"); k.pair("torso",(3.6,14.6,-2.4),(1.0,3.2,4.8),"molle","5c5a3e"); mags(k,"5c5a3e",4,y=13.4,z=-5.0,w=1.6,h=3.2); k.box("torso",(-1.2,21.0,-4.2),(2.4,1.2,.7),"poly","25261f"); radio(k,1.6,17.6,-4.7,pc="5c5a3e",ant=7); k.box("torso",(-3.2,18.2,-4.4),(2.4,2.2,.8),"poly","202220",on={"front":area(.2,.2,.8,.7,"3f5a4a")}); belt(k,"4b4a35"); k.box("torso",(-2.4,14.6,3.5),(4.8,6.6,1.6),"fab",C); arm_flag(k,"cn"); return k
@st
def il_s():                                                 # plain olive, ceramic in front, everything on the vest
    C="camo:olive"; k=Kit("il"); vest(k,C,mat="fab",w=7.8,t=1.9,y=13.2,h=9.8,straps="44462e"); mags(k,"4e5034",3,y=12.8,z=-5.4,w=2.3,h=4.2); k.pair("torso",(1.0,18.6,-4.8),(2.4,2.4,1.0),"pouch","4e5034"); k.pair("torso",(3.9,13.2,-2.4),(1.8,3.6,4.8),"pouch","4e5034"); k.box("torso",(-3.0,13.4,3.9),(6,5.4,2.4),"pouch","4e5034"); k.box("torso",(-2.0,19.2,3.9),(4,2.6,1.2),"pouch","4e5034"); belt(k,"3c3e28"); radio(k,-4.8,17.6,-1.0,pc="4e5034",ant=8); arm_flag(k,"il"); return k
# ================================================================= the rest of a soldier: uniform, boots, pack
ARMY=dict(ru=("camo:emr","4a5038","2b2d29","2a251f","3a3f30"),us=("camo:multi","7a7355","5a5038","6e5a3e","6b664d"),ua=("camo:mm14","7a7458","3a3a30","5c4a34","5a563f"),de=("camo:fleck","4a5038","2a2c26","1f1c19","33382a"),gb=("camo:mtp","756c4c","4a4130","4a3626","5c5639"),fr=("camo:cce","6e6046","3a342a","5a4630","4d4632"),cn=("camo:xing","5c5a3e","2c2d28","4a3e2c","4b4a35"),il=("camo:olive","4e5034","3a3a2c","5a2c1c","3c3e28"))
def zipper(k,z=-2.5): k.box("torso",(-.5,12.5,z),(1,11,.5),"strap","2b2c26",solid=False)
def uniform(n):
    C,P,G,B,S=ARMY[n]; k=Kit("l_"+n); m="fab"
    k.box("torso",(-4,11.5,-2),(8,12.5,4),m,C,on={"front":seam((),(.5,))}); k.box("torso",(-2.5,23.5,-2.5),(5,1,5),m,C); k.pair("torso",(1,18.5,-2.5),(2.5,2.5,.5),"pouch",C)
    k.pair("arm",(4,13,-2),(4,11,4),m,C,on={"right":seam((.45,))}); k.pair("arm",(4,13,-2),(4,.5,4),"strap",S,infl=.06); k.pair("arm",(4,12,-2),(4,1.5,4),"leather",G,infl=.05,on=FINGERS); k.pair("arm",(7.5,12,-1.5),(1,1,3),"poly","1b1c1d",on={"right":seam(xs=(.34,.67))}); k.pair("arm",(7.5,14,-.5),(1,1,1.5),"metal","6a6f71")
    k.pair("arm",(7.5,17,-1.5),(1,2.5,3),"pouch",C); marks(k,n,-3,arms=8,y=20.5 if n!="gb" else 20.5); k.pair("arm",(7,14.5,-1.5),(1.5,2,3),"poly",G) if n in("us","cn","ua") else k.pair("arm",(4,15.5,-2),(4,1,4),m,C,infl=.12)
    k.pair("thigh",(0,5.5,-2),(4,7,4),m,C); k.pair("shin",(0,1,-2),(4,5,4),m,C); k.pair("shin",(0,0,-2),(4,1,4),"leather","26221d"); k.pair("thigh",(3.5,6.5,-1.5),(1,3,3),"pouch",C)
    pad=dict(ru="33372c",us="5a5340",ua="3a3a30",de="2a2c26",gb="4a4334",fr="3a342a",cn="2c2d28",il="2c2d24")[n]
    k.pair("shin",(.5,4,-3),(3,2.5,1),"poly",pad,on={"front":seam((.5,))}); k.pair("shin",(0,5,-2),(4,.5,4),"strap","25272a",infl=.1); k.pair("shin",(0,4,-2),(4,.5,4),"strap","25272a",infl=.1)
    k.box("torso",(-4,11.5,-2),(8,1,4),"strap",S,infl=.12); k.box("torso",(-1,11.5,-2.5),(2,1,.5),"metal","4a4a44"); return k
def boots(n):
    C,P,G,B,S=ARMY[n]; k=Kit("b_"+n); hi=dict(ru=5,us=4.5,ua=4.5,de=5.5,gb=5,fr=5,cn=4.5,il=5.5)[n]; sole={"us":"3a3022","ua":"2a241c","gb":"201a14"}.get(n,"141414")
    k.pair("shin",(0,0,-2),(4,hi,4),"leather",B,on={"front":[area(.38,.05,.62,.95,"16140f",k=.6),*[area(.25,y,.75,y+.08,"9a8f76",k=.6) for y in(.15,.4,.65)]]}); k.pair("shin",(0,.5,-3.5),(4,2,1.5),"leather",B); k.pair("shin",(0,0,-3.5),(4,.5,5.5),"rubber",sole,infl=.08); k.pair("shin",(0,hi-.5,-2),(4,.5,4),"strap",S,infl=.08); k.pair("shin",(0,.5,1.5),(4,1.5,.5),"rubber",sole)
    if n in("us","ua","cn"): k.pair("shin",(3.5,1.5,-1),(.5,2,2),"cloth",S)
    if n in("ru","de"): k.pair("shin",(0,2,-2),(4,.5,4),"strap","141414",infl=.1); k.pair("shin",(3.5,2,-.5),(.5,1,1),"metal","5a5a52")
    return k
def ruck(k,n,w,h,d,y,mat="fab",lid=1.5,side=(4,2),front=(5,4)):
    """Body from the shoulder blades back, a lid, pockets, straps. The straps lie on the wearer, the bag moves back by the thickness of a vest."""
    C,P,G,B,S=ARMY[n]; z=2.0; k.box("torso",(-w/2,y,z),(w,h,d),mat,C); k.box("torso",(-w/2,y+h-1,z+.5),(w,lid+1,d),mat,C,infl=.12); k.box("torso",(-front[0]/2,y+1,z+d-.5),(front[0],front[1],1.5),"pouch",C)
    if side: k.pair("torso",(w/2-.5,y+.5,z+.5),(1.5,side[0],side[1]),"pouch",P)
    k.pair("torso",(1.5,y,z+d-.5),(.5,h,1),"strap",S); k.pair("torso",(1.5,y+h-1,z+d),(1,1,1),"poly","1b1c1d")
    k.pair("cape",(1.5,23.5,-2.5),(1.5,.5,5),"strap",S,infl=.05); k.pair("cape",(1.5,16,-2.5),(1.5,8,.5),"strap",S); k.pair("cape",(3.5,15.5,-2),(.5,1,4.5),"strap",S,infl=.05); k.box("cape",(-2,19,-3),(4,.5,.5),"strap",S)
def packs(n):
    C,P,G,B,S=ARMY[n]; k=Kit("p_"+n); T="torso"
    if n=="ru":                                             # raid pack: wide, a spade on the side, a mat below
        ruck(k,n,9,10,4,12.5); k.tube(T,[(-5,11.5,4),(5,11.5,4)],1.2,"fab","4a4d3a"); k.box(T,(-6,14,3),(.5,8,1),"leather","6a4a2c"); k.box(T,(-6.5,11.5,2.5),(1,3,2.5),"metal","4a4e44"); k.box(T,(-2,19.5,6.5),(4,1.5,.5),"fab",C,on={"back":text("МОНОЛИТ",.8,"c0bda4",y=.2,bg="2b2f25")})
    if n=="us":                                             # frame, sustainment pouches, a bag for the sleeping gear below
        ruck(k,n,9,9,4.5,13.5,side=(6,3),front=(6,5)); k.box(T,(-4.5,10.5,2.5),(9,3,4),"fab",P); k.pair(T,(1.5,10.5,2.5),(.5,3,4.5),"strap",S); k.pair(T,(4,12,1.5),(.5,12,.5),"poly","8b7a55"); k.box(T,(-1.5,20,6.5),(3,1.5,1),"pouch",P)
    if n=="ua":                                             # assault pack with a rolled jacket on top
        ruck(k,n,8,9,3.5,13,side=(3.5,2),front=(6,4)); k.tube(T,[(-4.5,23.5,5),(4.5,23.5,5)],1.2,"fab","67674b"); tq(k,3.5,19,5)
    if n=="de":                                             # two big side bags, a lid of its own
        ruck(k,n,8,10.5,4.5,12,side=None,front=(5,5)); k.pair(T,(3.5,12.5,2.5),(2.5,7,3.5),"pouch",C); k.box(T,(-3,23,3),(6,1.5,3.5),"pouch",C); k.box(T,(-5,11,3),(10,1.5,3),"strap","33382a");
    if n=="gb":                                             # Bergen: tall and narrow, rockets of pockets on both sides
        ruck(k,n,7.5,11.5,4.5,11.5,side=None,front=(5,6)); k.pair(T,(3.5,11.5,2.5),(2.5,9,3.5),"fab",C); k.pair(T,(3.5,18.5,2),(3,2,4.5),"pouch",C); k.box(T,(-3,23.5,4.5),(6,1,2.5),"pouch",P); k.pair(T,(4.5,13,5.5),(1,5,.5),"strap",S)
    if n=="fr":                                             # a mountain shape: narrow foot, mat across the top of the lid
        ruck(k,n,8,7.5,4,15,side=(4,2.5),front=(5,4)); k.box(T,(-3,12,2),(6,3,3),"fab",C); k.box(T,(-3,12,4.5),(6,1,.5),"strap",S); k.tube(T,[(-5,13,5.5),(5,13,5.5)],1.1,"rubber","4a5a62"); k.box(T,(2,19.5,5.5),(1,3,1),"poly","9a4a2a")
    if n=="cn":                                             # light, a radio inside
        ruck(k,n,7,9,3,13.5,side=(4,2),front=(5,3.5)); k.box(T,(-3,18.5,4.5),(4,2,1),"poly","24251f",on={"back":[holes(3,1,.4,.15,.85),area(.1,.6,.5,.8,"3f5a4a")]}); k.tube(T,[(2.5,22,4),(2.5,24,4),(2.5,31,4.5)],[.35,.3,.3],"rubber","121314"); k.tube(T,[(-3.5,12.5,3.5),(3.5,12.5,3.5)],1,"fab","5c5a3e")
    if n=="il":                                             # canvas, everything tied outside
        ruck(k,n,8,8,4,13.5,mat="fab",side=(5,2.5),front=(6,4)); k.pair(T,(.5,11.5,2.5),(3,2,3),"pouch",P); k.box(T,(-4.5,22.5,2.5),(9,1.5,4),"grass",("6a6844","585838","77744e","4c4c30")); k.box(T,(3.5,18,4),(1.5,4,1.5),"metal","5a5c4a");
    if ICON:
        y0,z0=dict(ru=(18.5,7),us=(18.5,7.5),ua=(18,5.5),de=(18.5,6.5),gb=(18.5,6.5),fr=(18.5,6),cn=(18,5.5),il=(18.5,6))[n]; h=len(BIG[n])/2; k.box(T,(-3,y0,z0),(6,h+1,.5),"cloth","17191a",on={"back":grid_(BIG[n])})
    return k
for _n in ARMY:
    S["l_%s_u"%_n]=(lambda n=_n:uniform(n)); S["b_%s_b"%_n]=(lambda n=_n:boots(n))
# ================================================================= helmets
def army(k,C,lo=None,rad=(5.05,5.9,5.35),strap_="33362a"): shell(k,"fab",C,lo or low(29.2,27.0,25.8),rad); chin(k,strap_); k.pair("head",(4.1,24.0,-1.6),(.5,3.4,.8),"strap",strap_); k.box("head",(-4.3,23.6,-1.7),(8.6,.6,1.0),"strap",strap_)
@st
def ruhelm_h(): C="camo:emr"; k=Kit("h_ru"); army(k,C); ears(k,"33372c"); goggles(k,30.4,-6.4,"4a4a3c"); return k
@st
def ushelm_h(): C="camo:multi"; k=Kit("h_us"); army(k,C,low(29.4,26.6,25.4),(5.2,5.9,5.5),"5c5740"); rails(k,"5a553f"); nvg(k,2,True,"25262a"); k.box("head",(-2,28,5.2),(4,2.6,1.0),"pouch","7a7355"); ears(k,"4d4a38"); return k
@st
def uahelm_h(): C="camo:mm14"; k=Kit("h_ua"); army(k,C,low(29.6,27.8,26.2),strap_="5a563f"); ears(k,"3c3a2c"); rails(k,"2a2a24"); k.box("head",(5.2,28.8,-4.6),(1,1,2.6),"poly","1c1d1c"); return k
@st
def dehelm_h(): C="camo:fleck"; k=Kit("h_de"); army(k,C,low(28.8,25.8,25.0,44,14),(5.2,6.0,5.7)); k.pair("head",(5.0,25.8,-3.0),(.8,2.4,6.4),"fab",C); k.box("head",(-5.0,28.4,-6.0),(10,.8,1.2),"fab",C); return k
@st
def gbhelm_h(): C="camo:mtp"; k=Kit("h_gb"); army(k,C,low(29.0,26.4,25.2),(5.3,6.0,5.6),"5c5639"); goggles(k,30.2,-6.6,"3a4238","2a2c26"); return k
@st
def frhelm_h(): C="camo:cce"; k=Kit("h_fr"); army(k,C,low(28.8,26.2,25.4),(5.4,5.7,5.8),"4d4632"); k.box("head",(-5.6,28.6,-6.4),(11.2,.6,1.4),"fab",C); rails(k,"2c2a22"); return k
@st
def cnhelm_h(): C="camo:xing"; k=Kit("h_cn"); army(k,C,low(29.4,27.2,25.8),strap_="4b4a35"); rails(k,"24251f"); k.tube("head",[(1.6,31.4,-6.2),(1.6,31.4,-8.6)],.9,"poly","1f211d",lens_="2f5a3a"); ears(k,"35352a"); return k
@st
def ilhelm_h():                                             # the loose cover that breaks up the outline
    k=Kit("h_il"); C=("6a6844","585838","77744e","4c4c30"); army(k,"camo:olive",low(29.0,26.8,25.6),strap_="3c3e28"); k.box("head",(-6.0,30.5,-6.0),(12,3.6,12.4),"grass",C); k.box("head",(-5.0,34.0,-4.6),(10.5,1.4,9.6),"grass",C); k.box("head",(-6.6,29.0,2.0),(13.2,3.0,4.8),"grass",C); k.pair("head",(5.2,28.0,-3.6),(1.4,3.4,6.0),"grass",C); return k
def low(fr=29.2,sd=26.6,bk=25.4,w=52,s=22):
    def f(a): d=abs(math.degrees(a)); k=max(0,min(1,(d-w)/s)); k=k*k*(3-2*k); m=max(0,min(1,(d-112)/36)); m=m*m*(3-2*m); return (fr*(1-k)+sd*k)*(1-m)+bk*m
    return f
def shell(k,mat,c,lo=None,rad=(5.05,5.9,5.35),cy=27.7,on=(),rim="232527",e=(4.,4.6),cz=0.):
    lo=lo or low(); k.dome("head",(0,cy,cz),rad,lo,mat,c,on=on,e=e)
    if rim: A_=np.linspace(-math.pi,math.pi,29); sg=lambda v,q:np.sign(v)*abs(v)**q; k.tube("head",[(sg(math.sin(a),2/e[0])*rad[0],lo(a),cz-sg(math.cos(a),2/e[0])*rad[2]) for a in A_],.16,"rubber",rim,n=5,cap=False,solid=False)
def bala(k,c="26282b",eyes=True): k.box("head",(-4,24,-4),(8,8,8),"cloth",c,r=.85,infl=.38,on={"front":cut(.15,.455,.85,.655) if eyes else ()}); k.box("head",(-3.4,23.1,-3.4),(6.8,1.6,6.8),"cloth",c,r=.6)
def chin(k,c="2b2d2a"): k.tube("head",[(4.75,27.0,-.6),(4.65,25.2,-1.6),(3.2,23.65,-2.9),(0,23.35,-3.2),(-3.2,23.65,-2.9),(-4.65,25.2,-1.6),(-4.75,27.0,-.6)],.26,"strap",c,n=6,cap=False,solid=False); k.tube("head",[(4.75,26.6,1.8),(4.6,25.2,-.4),(3.6,24.0,-2.3)],.22,"strap",c,n=6,cap=False,solid=False,two=True)
def ears(k,c="34372f",mic=True): 
    k.pair("head",(4.45,25.6,-1.75),(1.55,3.5,3.4),"poly",c,r=.7,on={"right":seam((.3,.7))}); k.tube("head",[(5.3,29.0,0),(5.4,31.2,.1),(4.2,33.4,.2)],.24,"poly","1b1c1d",n=6,cap=False,two=True)
    if mic: k.tube("head",[(-5.4,25.8,-1.4),(-4.9,24.7,-3.8),(-1.5,24.6,-5.2)],.15,"rubber","131415",n=6); k.box("head",(-1.9,24.2,-5.7),(1.2,.75,.75),"rubber","131415",r=.25)
def rails(k,c="1e2022"): k.pair("head",(4.95,27.9,-3.6),(.55,.95,6.4),"poly",c,r=.18,on={"right":slots(6,.2,.8,.12)}); k.box("head",(-1.15,30.6,-5.95),(2.3,1.9,.75),"poly",c,r=.25,on={"front":holes(1,1,.3,.5,.5)})
def nvg(k,n=2,up=False,c="1b1d1e",lens="2f5a3a",y=28.0):
    """Tubes in front of the eyes, or folded up on the forehead."""
    X=[-1.75,1.75] if n==2 else [-3.9,-1.35,1.35,3.9]; dy=4.4 if up else 0; k.box("head",(-.75,30.9,-7.0),(1.5,1.7,1.5),"metal",c,r=.25); k.tube("head",[(0,31.4,-6.6),(0,y+dy+.6,-7.3)],.4,"metal",c,n=8) if not up else None; k.box("head",(min(X)-.3,y+dy+.3,-7.9),(max(X)-min(X)+.6,.8,1.0),"poly",c,r=.3)
    for i,x in enumerate(X): a=0 if n==2 else (0 if abs(x)<2 else math.copysign(.9,x)); k.tube("head",[(x,y+dy,-5.9),(x,y+dy,-7.2),(x+a*.3,y+dy,-7.4),(x+a,y+dy,-9.3),(x+a*1.05,y+dy,-9.5)],[.85,.95,1.08,1.08,.98],"poly",c,n=12,lens_=lens)
def glasses(k,tint="3a3f3a",strap_=True): k.box("head",(-3.75,27.0,-5.05),(7.5,2.15,1.0),"lens",tint,r=.5,on={"front":area(.485,.62,.515,1,"15171a")}); strap_ and k.pair("head",(3.7,27.9,-4.6),(.95,.5,4.6),"strap","1c1d1f",r=.15)
def goggles(k,y=30.4,z=-6.1,tint="4a4638",c="232522"): k.box("head",(-4.0,y,z),(8.0,2.7,1.5),"rubber",c,r=.6); k.box("head",(-3.5,y+.4,z-.18),(7.0,1.95,.6),"lens",tint,r=.45); sg=lambda v:np.sign(v)*abs(v)**.5; k.tube("head",[(sg(math.sin(t))*5.0,y+1.2,-sg(math.cos(t))*5.25) for t in np.linspace(-math.pi,math.pi,33)],.34,"strap","2b2d29",n=6,cap=False,solid=False)
def gasmask(k,c="2a2d2b",tint="5a5f52",side=1,filt="454a3e",two=False,led=None):
    k.box("head",(-4,24,-4),(8,8,8),"rubber",c,r=1.2,infl=.52); k.box("head",(-3.3,23.7,-5.6),(6.6,5.8,2.0),"rubber",c,r=1.2,taper=(1.05,.8),shift=(0,.2)); [k.tube("head",[(x,27.9,-4.7),(x,27.9,-5.55),(x,27.9,-5.75)],[1.55,1.55,1.3],"rubber","1a1c1c",n=16,lens_=tint) for x in(-1.85,1.85)]
    k.tube("head",[(0,25.4,-5.2),(0,25.2,-6.4),(0,25.15,-6.7)],[1.35,1.35,1.1],"poly","1c1e1e",n=14); k.box("head",(-.7,24.6,-6.95),(1.4,1.2,.4),"vent","1c1e1e",r=.2)
    for sg in((side,) if not two else (1,-1)): k.tube("head",[(sg*2.3,25.3,-4.9),(sg*2.9,25.1,-5.6),(sg*3.0,25.05,-5.7),(sg*4.3,24.7,-7.1),(sg*4.4,24.65,-7.2)],[.9,.95,1.45,1.45,1.25],"poly",filt,n=16,on=seam((.35,.62,.8)))
    [k.tube("head",[(sg*3.6,y,-4.2),(sg*4.6,y+.3,-2.4),(sg*4.62,y+.4,3.6)],.28,"rubber","161818",n=6,cap=False,solid=False) for sg in(-1,1) for y in(26.2,30.2)]
def fullface(k,c,vis,mat="hard",vy=(27.0,2.3),jaw=None,tint="20262a",slit=None):
    """A faceplate with one pane; everything closed."""
    jaw=jaw or c; k.box("head",(-4,24,-4),(8,8,8),"poly","15171a",r=.9,infl=.35); k.box("head",(-4.55,vy[0]-.5,-6.0),(9.1,vy[1]+1.0,2.4),"poly","16181a",r=.7); k.box("head",(-4.2,vy[0],-6.25),(8.4,vy[1],1.2),"lens",vis,r=.5); k.box("head",(-3.9,23.1,-6.3),(7.8,vy[0]-23.1-.1,2.9),mat,jaw,r=.8,taper=(1.12,.92),shift=(0,.1),on={"front":[holes(2,6,.19,.45,.70)]}); k.pair("head",(3.3,23.3,-4.4),(1.95,5.4,5.0),mat,jaw,r=.7)
@st
def kaska_h(): k=Kit("h_kaska"); shell(k,"hard","4c523c",low(28.9,26.9,26.5,60,30),(5.35,5.9,5.75),on=text("Б",.1,"4c523c")); chin(k,"3d3426"); return k
@st
def steelhelm_h():
    k=Kit("h_steel"); bala(k,"2a2d2f"); shell(k,"hard","474d50",low(29.4,25.9,25.2,50,16),(5.2,6.0,5.5)); chin(k,"25272a"); k.box("head",(-4.5,29.5,-6.2),(9.0,1.3,1.4),"hard","42484b",r=.4,on={"front":bolts(.14,.4)}); k.box("head",(-4.2,26.6,-5.75),(8.4,3.1,.9),"lens","59635f",r=.4); k.pair("head",(4.5,28.6,-4.4),(.95,1.6,1.8),"metal","2c2f31",r=.35); return k
@st
def pilot_h():
    k=Kit("h_pilot"); shell(k,"hard","6d716c",low(29.6,25.2,24.8,58,14),(5.35,6.1,5.6),on=()); k.box("head",(-3.0,31.6,4.2),(6,1.2,1.2),"cloth","6d716c",r=.3); k.box("head",(-4.7,26.9,-6.35),(9.4,4.0,2.2),"lens","232a2e",r=1.0,puff=.2); k.box("head",(-4.9,30.5,-6.4),(9.8,1.6,2.8),"hard","5f635f",r=.6); k.pair("head",(4.75,28.4,-3.8),(.85,1.7,2.0),"metal","2a2c2d",r=.4); k.box("head",(-2.0,23.6,-6.5),(4.0,3.6,2.9),"rubber","2b2e2c",r=1.0,taper=(.75,.9)); k.tube("head",[(0,24.6,-6.0),(0,24.2,-7.2),(0,24.1,-7.5)],[1.0,1.0,.8],"poly","1b1d1d",n=12)
    k.tube("head",[(.2,23.9,-6.4),(.6,22.4,-6.2),(1.6,21.0,-5.6),(2.6,19.4,-5.2)],.6,"rubber","20221f",n=9,on=seam([i/16 for i in range(16)],k=.5,w=.12)); [k.tube("head",[(sg*1.9,25.4,-5.6),(sg*4.4,26.2,-4.0)],.22,"strap","2a2c2a",n=6) for sg in(-1,1)]; k.pair("head",(4.6,25.0,-2.0),(1.2,3.6,3.8),"hard","5f635f",r=.8); return k
@st
def tankerhelm_h():
    k=Kit("h_tanker"); lo=low(29.6,25.0,24.8,50,14); shell(k,"cloth","23262a",lo,(4.95,5.5,5.15),rim=None); chin(k,"1c1a18")
    for x in(-3.6,-1.8,0,1.8,3.6): w=1-abs(x)*.02; k.tube("head",[(x,29.9,-5.35*w),(x,31.8,-5.05*w),(x,33.2,-3.4),(x,33.75-abs(x)*.05,0),(x,33.2,3.4),(x,31.6,5.1*w),(x,28.6,5.45*w),(x,26.4,5.35*w)],.72,"cloth","282c31",n=8,solid=False)
    k.pair("head",(4.5,25.2,-1.9),(1.35,3.7,3.9),"leather","1b1a19",r=.75,on={"right":holes(1,1,.7,.5,.5)}); goggles(k,30.5,-6.5,"4f4a3a","1a1b1c"); k.tube("head",[(-3.2,24.4,-3.6),(3.2,24.4,-3.6)],.34,"rubber","141515",n=8); k.pair("head",(.35,23.9,-4.4),(.9,.95,1.0),"poly","191a1a",r=.3); k.tube("head",[(5.0,25.4,1.0),(5.2,24.2,2.4),(4.0,22.6,3.0)],.2,"rubber","141515",n=6); return k
@st
def assaulthelm_h():
    C="camo:emr"; k=Kit("h_assault"); bala(k,"33372c",False); glasses(k,"41463a"); shell(k,"fab",C,low(29.4,27.0,25.6)); chin(k,"3a3f30"); ears(k,"33372c"); rails(k,"25282a"); nvg(k,2,True); k.box("head",(-2.0,27.6,5.0),(4.0,2.8,1.1),"pouch","4a5038",r=.35); k.box("head",(5.2,28.6,-4.8),(1.0,1.0,2.6),"poly","1a1c1d",r=.3); return k
@st
def rebhelm_h():
    k=Kit("h_reb"); bala(k,"2a2d2f",False); glasses(k,"3d4a4c"); shell(k,"hard","3f4447",low(29.4,26.8,25.6)); chin(k); ears(k,"2c3033"); rails(k); k.box("head",(-4.6,28.9,-7.0),(4.4,2.6,1.7),"poly","1e2123",r=.35,on={"front":area(.1,.15,.9,.85,"13201f"),"back":area(.1,.15,.9,.85,"4f9a90",True)}); k.box("head",(-2.4,33.3,-1.8),(4.8,1.3,4.0),"poly","25282a",r=.35,on={"top":slots(4)}); [k.tube("head",[(sg*2.0,34.3,1.2),(sg*2.0,35.0,1.2),(sg*2.4,39.5,1.6)],[.34,.2,.12],"poly","17191a",n=8) for sg in(-1,1)]; k.box("head",(-2.2,27.4,5.0),(4.4,3.2,1.4),"poly","25282a",r=.35); return k
@st
def opshelm_h():
    k=Kit("h_ops3"); bala(k,"191b1d",False); shell(k,"hard","26292b",low(29.6,27.6,25.8,54,20)); chin(k,"17191a"); ears(k,"1d2021"); rails(k,"151718"); nvg(k,4,False,"17191a","35603f",27.9); k.box("head",(-3.6,23.4,-5.5),(7.2,3.5,1.7),"hard","232628",r=.6,taper=(1.05,.9),on={"front":holes(2,5,.16,.35,.7)}); k.box("head",(-2.2,28.0,5.1),(4.4,3.2,1.3),"poly","1b1d1f",r=.35); k.box("head",(5.3,28.6,-4.6),(.95,.95,2.4),"poly","131415",r=.3); return k
def hood(k,c,mat="cloth",seed=0,open_=.0):
    k.pair("head",(3.75,23.0,-4.9+open_),(1.55,9.8,10.0-open_),mat,c,r=.75,puff=.15); k.box("head",(-5.3,31.4,-5.2+open_),(10.6,2.3,10.6-open_),mat,c,r=1.0,taper=(.80,.86),puff=.2); k.box("head",(-5.2,22.8,3.7),(10.4,10.2,1.75),mat,c,r=.85,puff=.25); k.pair("head",(2.6,30.4,-5.3+open_),(2.0,2.2,1.5),mat,c,r=.6,rot=(("z",32),)); k.box("head",(-3.3,31.9,-6.0+open_),(6.6,1.35,2.2),mat,c,r=.6,rot=(("x",-12),))
def skullprint(s,a,g):                                      # faded print on black cloth: cheekbones and teeth, no more
    u=(s.X-s.W/2)/s.W*2; v=s.Y/s.H; n=s.nz(.4,.4,.4,91); m=((np.abs(u)<.42)&(v>.66)&(v<.90)&((s.X%.62)>.12)&(np.abs(v-.78)>.012))|((np.abs(np.abs(u)-.50)<.16)&(np.abs(v-.63+.10*(np.abs(u)-.5))<.03))|((np.abs(u)<.09)&(v>.55)&(v<.62)); m&=n>-.45; a[m]=a[m]*.45+np.array((168,164,152))*.55
@st
def reaperhelm_h(): k=Kit("h_reaper"); k.box("head",(-4,24,-4),(8,8,8),"cloth","18191a",r=.85,infl=.40); k.box("head",(-3.9,26.9,-5.3),(7.8,2.4,1.2),"rubber","1a1b1c",r=.5); k.box("head",(-3.5,27.2,-5.45),(7.0,1.8,.6),"lens","4a1f1a",r=.4); hood(k,"262627"); ears(k,"1c1d1e"); return k
@st
def reaperrip_h():
    k=Kit("h_reaper_rip"); fullface(k,"2b2e31","5a1d17",vy=(27.1,1.9),jaw="303336"); k.box("head",(-3.0,23.6,-6.75),(6.0,3.0,.8),"hard","3a3e41",r=.35,taper=(1.1,1),on={"front":[slots(7,.12,.88,.10),area(.02,.48,.98,.54,"17191a")]}); shell(k,"hard","2b2e31",low(29.3,26.4,25.2)); hood(k,"1d1e1f",open_=1.6); rails(k,"17191a"); k.box("head",(-3.9,30.6,-7.3),(2.6,2.0,2.0),"poly","191b1c",r=.45); k.tube("head",[(-2.6,31.6,-7.2),(-2.6,31.6,-7.9)],.78,"poly","191b1c",n=14,lens_="7a2018"); k.box("head",(1.5,31.2,-7.0),(.3,.3,.2),"led","c0382a",r=.05,solid=False); k.box("head",(-2.0,31.0,-5.0+.0),(4.0,.8,.4),"cloth","1a1b1c",r=.1,on={"front":text("РИП",.6,"9a3a30")}); return k
@st
def monolithhelm_h():
    k=Kit("h_monolith"); fullface(k,"3a3f47","1d3a4a",vy=(27.0,2.2),jaw="3f454d"); shell(k,"hard","3a3f47",low(29.3,26.4,25.2),on=()); rails(k,"1c1f23"); ears(k,"2a2e34",False); k.box("head",(-2.8,29.4,-6.75),(5.6,.22,.3),"led","5fa8c8",r=.08,solid=False); k.box("head",(-4.4,29.2,-6.4),(8.8,1.5,1.7),"hard","434952",r=.5); k.box("head",(-1.4,33.2,-3.6),(2.8,.9,7.4),"hard","343941",r=.4); [k.tube("head",[(sg*2.2,25.0,-5.6),(sg*3.2,24.7,-6.7)],[1.05,1.05],"poly","22252a",n=14,on=seam((.4,.7))) for sg in(-1,1)]; k.box("head",(-2.4,27.0,5.1),(4.8,3.8,1.4),"poly","25292e",r=.4,on={"back":text("МОНОЛИТ",.5,"98a2ab")}); return k
def maska(k,c,q,mark):                                      # the heavy steel mask
    k.box("head",(-4,24,-4),(8,8,8),"poly","15171a",r=.9,infl=.35); shell(k,"hard",c,low(29.8,24.9,24.6,46,14),(5.45,6.3,5.75)); k.box("head",(-5.1,23.0,-6.9),(10.2,7.9,3.9),"hard",q,r=1.2,puff=.35,taper=(1.0,.92),on={"front":[holes(3,5,.2,.68,.86),seam((.60,))]}); k.box("head",(-3.35,27.0,-7.45),(6.7,1.95,.7),"metal","1c1d1f",r=.3); k.box("head",(-2.95,27.3,-7.62),(5.9,1.35,.45),"lens","2c3430",r=.25); k.pair("head",(4.7,27.9,-4.2),(1.1,2.1,2.6),"metal","2a2c2e",r=.45,on={"right":holes(1,1,.45,.5,.5)}); k.box("head",(-4.9,30.4,-6.6),(9.8,1.0,2.4),"hard",c,r=.4); chin(k,"25272a"); k.box("head",(-1.9,31.5,-6.3),(3.8,.9,.4),"hard",q,r=.12,on={"front":text("ГОСТ",.55,mark)},solid=False)
@st
def gostblackhelm_h(): k=Kit("h_gost_black"); maska(k,"2c2f33","34383d","8f949a"); return k
@st
def gostgoldhelm_h(): k=Kit("h_gost_gold"); maska(k,"554932","6e5b38","221d15"); return k
@st
def redforesthelm_h(): k=Kit("h_redforest"); gasmask(k,"33302a","6a5a3e",filt="4e4a3a"); hood(k,"camo:autumn","fab"); k.box("head",(-4.4,30.6,-6.6),(8.8,1.5,1.5),"rubber","26241f",r=.5); k.box("head",(-3.8,30.9,-6.9),(7.6,.95,.5),"lens","5a4c33",r=.3); return k
@st
def polynhelm_h():
    k=Kit("h_polyn"); k.box("head",(-4,24,-4),(8,8,8),"fab","camo:emr",r=.85,infl=.40,on={"front":cut(.15,.455,.85,.655)}); hood(k,None,"grass"); r=np.random.default_rng(9)
    for i in range(40):
        a=r.uniform(-2.5,2.5); y=r.uniform(26,34.2); q=5.2 if y<32 else 5.2-(y-32)*1.5; x,z=q*math.sin(a),q*math.cos(a)
        if z<-3.9 and y<30.5: continue
        k.box("head",(x-.45,y-1.4,z-.25),(.9,2.7,.5),"grass",None,r=.2,rot=(("z",r.uniform(-34,34)),("x",r.uniform(-24,24))),taper=(.45,.6),solid=False)
    k.box("head",(1.2,30.6,-6.4),(2.2,1.9,1.6),"poly","25281f",r=.4); k.tube("head",[(2.3,31.5,-6.2),(2.3,31.5,-8.4)],.85,"poly","25281f",n=12,lens_="2f4a32"); return k
@st
def cherenkovhelm_h():
    k=Kit("h_cherenkov"); k.box("head",(-4,23.6,-4),(8,8.4,8),"rubber","4b5140",r=1.4,infl=1.0,puff=.2); k.box("head",(-3.9,25.9,-6.1),(7.8,4.9,1.9),"rubber","1b1d1c",r=1.0); k.box("head",(-3.4,26.4,-6.35),(6.8,4.0,1.0),"lens","6b7a78",r=.8,puff=.15); k.box("head",(-2.4,22.9,-6.5),(4.8,3.3,2.6),"rubber","232524",r=.8,taper=(1.05,.9)); k.tube("head",[(0,24.5,-6.2),(0,24.4,-7.1),(0,24.35,-7.35)],[1.25,1.25,1.0],"metal","3a3d3c",n=16,on=seam((.5,))); [k.tube("head",[(sg*1.7,24.4,-5.8),(sg*3.0,23.6,-6.3),(sg*4.3,22.6,-5.2),(sg*4.9,22.0,-3.0)],.62,"rubber","17181a",n=9,on=seam([i/18 for i in range(18)],k=.5,w=.13)) for sg in(-1,1)]; k.box("head",(-5.2,22.6,-4.4),(10.4,1.7,9.6),"rubber","33372c",r=.7); [k.pair("head",(4.7,28.2,-2.4),(.9,2.2,2.2),"poly","26292a",r=.45)]; k.tube("head",[(5.6,31.4,-4.4),(5.6,31.4,-6.6)],.75,"poly","1c1e1e",n=12,lens_="d8d4bc"); return k
@st
def sarcophagushelm_h():
    k=Kit("h_sarcophagus"); k.box("head",(-4,24,-4),(8,8,8),"poly","15171a",r=.9,infl=.4); shell(k,"hard","4a4f41",low(30.6,24.4,24.2,54,12),(6.0,6.9,6.3),27.8,e=(3.4,3.8)); k.box("head",(-5.7,24.2,-7.4),(11.4,7.2,4.4),"hard","41463a",r=1.1); k.box("head",(-4.2,26.2,-7.75),(8.4,3.9,1.2),"lens","4a5450",r=.7,puff=.2); k.box("head",(-3.0,23.4,-7.3),(6.0,2.3,1.9),"vent","2b2e28",r=.5); [k.tube("head",[(sg*3.0,24.4,-7.0),(sg*4.3,23.9,-8.3)],[1.25,1.25],"poly","33362d",n=16,on=seam((.35,.7))) for sg in(-1,1)]; k.pair("head",(5.3,26.6,-2.6),(1.3,3.8,4.6),"hard","41463a",r=.6,on={"right":[bolts(.17,.55),text("04",1.1,"b9b49a")]}); k.box("head",(3.6,32.0,-6.0),(2.2,1.9,3.4),"metal","26282a",r=.5); k.tube("head",[(4.7,32.9,-5.9),(4.7,32.9,-6.4)],.8,"metal","26282a",n=14,lens_="e2ddc6"); k.box("head",(-2.8,28.0,5.8),(5.6,4.2,1.4),"hard","41463a",r=.5,on={"back":slots(5)}); return k
@st
def obeliskhelm_h():
    V="9a7fd0"; k=Kit("h_obelisk"); fullface(k,"2b2d32","2a2536",vy=(26.9,2.0),jaw="303338"); shell(k,"hard","2b2d32",low(29.3,25.8,24.8),(5.4,6.2,5.75)); k.box("head",(-4.7,28.8,-7.0),(9.4,2.0,2.4),"hard","36393f",r=.55,taper=(.94,.8)); k.box("head",(-1.0,23.0,-7.0),(2.0,4.0,1.4),"hard","36393f",r=.4,taper=(1.5,.8)); [k.tube("head",[(x,29.9,-6.6),(x,29.9,-7.3)],r_,"poly","16171a",n=14,lens_=V if i==0 else "3a3550") for i,(x,r_) in enumerate(((2.5,.72),(.75,.5),(-.75,.5),(-2.5,.72)))]; [k.tube("head",[(sg*2.7,24.9,-6.0),(sg*4.0,24.4,-7.2)],[1.15,1.15],"poly","1c1d21",n=16,on=seam((.35,.7))) for sg in(-1,1)]; k.pair("head",(4.9,25.8,-2.6),(1.3,5.4,4.8),"hard","303338",r=.6,taper=(.7,.8),on={"right":[seam((.4,)),bolts(.15,.5)]}); k.box("head",(-1.3,33.4,-4.4),(2.6,1.0,9.0),"hard","36393f",r=.45); k.box("head",(-2.6,27.0,5.4),(5.2,4.6,1.5),"poly","1f2124",r=.45,on={"back":slots(5,.3,.75)}); k.tube("head",[(5.2,31.0,1.6),(5.3,32.0,1.7),(5.6,37.6,2.2)],[.36,.2,.11],"poly","141517",n=8); return k
SUITS=[n for n in S if n.endswith("_s")]; HELMS=[n for n in S if n.endswith("_h")]
def icon(k,helm):
    vest_=not helm and k.key in("ru","us","ua","de","gb","fr","cn","il")
    q=lambda b:pic([k],152 if k.key.startswith("p_") else -28 if not helm else -32,8,192,192,bg=b,body=False,ss=2)
    a,b=q((0,0,0)).astype(int),q((255,255,255)).astype(int); m=np.abs(a-b).max(2)<200; im=np.dstack([np.clip(q((60,64,70)).astype(float)*1.35+14,0,255),m*255]).astype(np.uint8); i=Image.fromarray(im,"RGBA"); i=i.crop(i.getbbox()); s=max(i.size); o=Image.new("RGBA",(s,s)); o.paste(i,((s-i.width)//2,(s-i.height)//2)); o=np.array(o.resize((64,64),Image.LANCZOS)); o[...,3]=np.where(o[...,3]>100,255,0)
    Image.fromarray(o).save(A+"/textures/item/suit_%s.png"%k.key)
    for d,t in(("items",{"model":{"type":"minecraft:model","model":"monolith_f35b:item/suit_"+k.key}}),("models/item",{"parent":"minecraft:item/generated","textures":{"layer0":"monolith_f35b:item/suit_"+k.key}})): json.dump(t,open(A+"/%s/suit_%s.json"%(d,k.key),"w"))
def plates():
    """Icons of the plates, thirty-two texels: the cut corners of a real plate, its material, a stripe and pips for the class."""
    C=dict(br1=("8a8768","c9c4a0"),br2=("9ea5aa","d6dbde"),br3=("6d757a","a7afb4"),br4=("8b7750","d8c48c"),br5=("566048","a9b48c"),br6=("3e4248","8d949c"),special=("2a323c","6fb4d0"))
    for i,(n,(c,m)) in enumerate(C.items()):
        r=np.random.default_rng(i); a=np.zeros((32,32,4)); c,m=hx(c),hx(m)
        for y in range(3,30):
            cutx=max(0,8-(y-3)) if y<11 else 0
            for x in range(5+cutx,27-cutx):
                k=1.12-.30*(y-3)/27+r.normal(0,.035); e=x==5+cutx or y==3; f=x==26-cutx or y==29; k*=1.35 if e else .60 if f else 1
                if n=="br1": k*=.82 if (x+y)%3==0 else 1.05
                if n in("br2","br3") and r.random()<.03: k*=1.35
                if n in("br4","br5","br6","special") and 12<y<28 and 6<x<25 and ((x-7)%6==0 or (y-13)%5==0): k*=.74
                a[y,x]=(*np.clip(c*k,0,255),255)
        a[8:11,11:21,:3]=m*.9; a[8,11:21,:3]=np.clip(m*1.15,0,255)
        for j in range(i+1): a[23:26,7+j*2+j//2]=(*np.clip(m*1.05,0,255),255)
        if n in("br2","br3"): [a.__setitem__((yy,xx),(40,42,44,255)) for yy in(14,27) for xx in(7,24)]
        Image.fromarray(a.astype(np.uint8)).save(A+"/textures/item/plate_%s.png"%n)
    a=np.zeros((32,32,4)); r=np.random.default_rng(5); c=hx("4a5038")
    for y in range(9,28):
        for x in range(4,28): k=1.12-.3*(y-9)/19+r.normal(0,.04); k*=1.3 if y==9 or x==4 else .6 if y==27 or x==27 else 1; k*=.55 if y==16 else 1; a[y,x]=(*np.clip(c*k,0,255),255)
    a[5:9,12:20]=(40,42,40,255); a[6:9,14:18]=0; a[14:19,14:18]=(28,29,30,255); a[15,15:17]=(150,152,150,255); a[19:26,9:11]=(170,172,168,255); a[19:21,7:13]=(150,152,150,255); a[19:26,21:23]=(176,122,52,255)
    Image.fromarray(a.astype(np.uint8)).save(A+"/textures/item/plate_kit.png")
    for n in[*C,"kit"]:
        for d,t in(("items",{"model":{"type":"minecraft:model","model":"monolith_f35b:item/plate_"+n}}),("models/item",{"parent":"minecraft:item/generated","textures":{"layer0":"monolith_f35b:item/plate_"+n}})): json.dump(t,open(A+"/%s/plate_%s.json"%(d,n),"w"))
MATCH=dict(ru_s="ruhelm_h",us_s="ushelm_h",ua_s="uahelm_h",de_s="dehelm_h",gb_s="gbhelm_h",fr_s="frhelm_h",cn_s="cnhelm_h",il_s="ilhelm_h",iron_s="kaska_h",steel_s="steelhelm_h",tanker_s="tankerhelm_h",assault_s="assaulthelm_h",reb_s="rebhelm_h",delta2_s="kaska_h",ops1_s="pilot_h",ops3_s="opshelm_h",reaper_s="reaperhelm_h",gost_gold_s="gostgoldhelm_h",gost_black_s="gostblackhelm_h",monolith_s="monolithhelm_h",sarcophagus_s="sarcophagushelm_h",polyn_s="polynhelm_h",cherenkov_s="cherenkovhelm_h",redforest_s="redforesthelm_h",obelisk_s="obeliskhelm_h",delta1_s="reaperrip_h")
def over(k):
    """As worn over a vest: only for the picture, in the game the renderer does it."""
    if "torso" in k.G and not getattr(k,"moved",0): i=np.unique(np.array(k.G["torso"]))-1; k.V[i,2]+=2.1/16; k.moved=1
if __name__=="__main__":
    B={}; todo=[a for a in sys.argv[1:] if a in S] or list(S)
    if "noicon" not in sys.argv: ICON=True; plates(); [icon(S[n]().write(),n.endswith("_h")) for n in todo]; ICON=False
    for n in todo: B[n]=S[n]().write()
    if "camo" in sys.argv: [variants(k) for k in B.values()]
    marks_sheet()
    if "sheet" in sys.argv:
        R=[]
        for n in [t for t in todo if t.endswith("_s")]:
            h=MATCH.get(n); ks=[B[n]]+([B.get(h) or S[h]().write()] if h else [])+([B.get(q) or S[q]().write() for q in("l_%s_u"%n[:2],"b_%s_b"%n[:2],"p_%s_p"%n[:2])] if n[:-2] in ARMY else []); [over(q) for q in ks if q.key[:2]=="p_"]; w=dict(armR=-16,armL=12,thighR=14,thighL=-18,shinL=16)
            R.append(np.concatenate([pic(ks,-28,8,330,500,pose=w),pic(ks,150,8,330,500,pose=w)],1))
        c=3; [R.append(np.full_like(R[0],98)) for _ in range(-len(R)%c)]; Image.fromarray(np.concatenate([np.concatenate(R[i:i+c],1) for i in range(0,len(R),c)])).save("/tmp/suits.png")
