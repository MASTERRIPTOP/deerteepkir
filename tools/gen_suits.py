# -*- coding: utf-8 -*-
"""Armour of monolith-arsenal.com, helmets, and the exclusive line. python3 gen_suits.py [keys]"""
import sys
from suitkit import *
S={}
def st(f): S[f.__name__]=f; return f
def base(k,top,leg,glove,boot,i=.35,tm="cloth",lm=None,gm="leather",sole="17171a",high=3.4):
    """What is worn under the plates: jacket, trousers with a knee joint, gloves, boots."""
    lm=lm or tm
    k.box("torso",(-4,12,-2),(8,12,4),tm,top,infl=i,skip=("bottom",)); k.pair("arm",(4,14.6,-2),(4,9.4,4),tm,top,infl=i-.05,skip=("bottom",)); k.pair("arm",(4,12,-2),(4,3.0,4),gm,glove,infl=i+.08)
    k.pair("arm",(7.75,12.4,-1.8),(.75,1.5,3.6),"rubber",glove); k.pair("thigh",(-.1,5.8,-2),(4,6.4,4),lm,leg,infl=i-.10,skip=("top",)); k.pair("shin",(-.1,.4,-2),(4,5.9,4),lm,leg,infl=i-.02,skip=("bottom",))
    k.pair("shin",(-.1,.55,-2),(4,high,4),"leather",boot,infl=i+.16,on={"front":lines("0c0c0e",(.10,.25,.40,.55),m=4)}); k.pair("shin",(-.25,0,-3.1),(4.3,1.9,5.6),"leather",boot,taper=(.92,.80),shift=(0,.35)); k.pair("shin",(-.4,-.02,-3.3),(4.6,.62,6.0),"rubber",sole)
def carrier(k,mat,c,y=14.6,h=7.6,w=7.2,t=1.25,strap="2a2c2a",side=None,of=None,ob=None,i=0):
    k.box("torso",(-w/2,y,-2.4-t),(w,h,t),mat,c,on={"front":of},taper=(.90,1)); k.box("torso",(-w/2,y,2.4),(w,h+.5,t),mat,c,on={"back":ob},taper=(.90,1)); k.pair("torso",(1.35,y+h-.6,-3.2),(1.9,24.75-y-h+.6,6.5),"web",strap); k.box("torso",(-4,y+.3,-2),(8,3.8,4),"web",side or strap,infl=.72,skip=("top","bottom","front","back"))
def mags(k,c,n=3,y=13.4,z=-5.0,w=1.95,h=3.6,mat="pouch",mag="1d1f21",d=1.5,gap=.25):
    W=n*w+(n-1)*gap
    for i in range(n): x=-W/2+i*(w+gap); k.box("torso",(x+.3,y+h-.5,z+.3),(w-.6,1.1,d-.55),"metal",mag); k.box("torso",(x,y,z),(w,h,d),mat,c)
def belt(k,c,buckle="8d8f90",pouch=None,i=.62):
    k.box("torso",(-4,11.7,-2),(8,1.6,4),"web",c,infl=i,skip=("top","bottom")); k.box("torso",(-1.1,11.35,-3.05),(2.2,1.7,.5),"metal",buckle)
    if pouch: k.pair("torso",(4.35,10.3,-1.6),(1.25,2.9,3.1),"pouch",pouch); k.box("torso",(-3.4,10.6,2.5),(3.0,2.5,1.4),"pouch",pouch); k.box("torso",(.5,10.6,2.5),(3.0,2.5,1.4),"pouch",pouch)
def pauldron(k,mat,c,tiers=2,w=5.2,y=20.2,tilt=10,on={},trim=None,h=3.6):
    k.pair("arm",(3.95,y,-2.75),(w,h,5.5),mat,c,rot=(("z",tilt),),taper=(.72,.80),on=on)
    if trim: k.pair("arm",(3.9,y-.25,-2.9),(w+.2,.6,5.8),"metal",trim,rot=(("z",tilt),),piv=(3.95+w/2,y+h/2,0))
    for i in range(1,tiers): k.pair("arm",(6.6,y-1.7*i,-2.55),(2.05-.2*i,2.0,5.1),mat,c,rot=(("z",tilt*.6),),taper=(.85,.95))
def bracer(k,mat,c,elbow=None,on={},y=13.9,h=3.9): 
    k.pair("arm",(3.6,y,-2.4),(4.9,h,4.8),mat,c,on=on,taper=(1.03,1.03))
    if elbow: k.pair("arm",(6.9,y+h+.1,-1.6),(1.7,2.0,3.9),*elbow,taper=(.8,.8))
def knees(k,mat,c,shin=None,on={},thigh=None):
    k.pair("shin",(.35,4.7,-3.45),(3.1,3.0,1.4),mat,c,taper=(.78,.7),on=on); k.pair("shin",(-.2,5.2,-2.3),(4.3,.9,4.7),"web","202220")
    if shin: k.pair("shin",(.25,1.5,-3.0),(3.3,3.3,.9),*shin,taper=(1.05,1))
    if thigh: k.pair("thigh",(.2,7.4,-2.95),(3.5,3.6,.9),*thigh,taper=(1.04,1)); k.pair("thigh",(3.75,7.2,-1.6),(.75,4.0,3.3),*thigh)
def exo(k,c,joint,lit,y0=0,arms=True,hard="metal"):
    """The frame outside the limbs: hips, struts with pistons, a spine."""
    k.pair("thigh",(4.15,10.2,-1.5),(1.5,3.0,3.0),"metal",joint,rot=(("x",45),),on={"right":ring(lit,r=.42,lit=True)}); k.pair("thigh",(4.35,5.6,-.85),(1.0,5.4,1.7),hard,c); k.pair("thigh",(4.55,5.8,1.15),(.65,4.2,.65),"metal","c4c8cb")
    k.pair("shin",(4.05,4.9,-1.35),(1.55,2.6,2.7),"metal",joint,rot=(("x",45),),on={"right":ring(lit,r=.42,lit=True)}); k.pair("shin",(4.3,.6,-.85),(.95,4.8,1.7),hard,c); k.pair("shin",(4.5,1.2,1.1),(.6,3.4,.6),"metal","c4c8cb"); k.pair("shin",(3.6,-.05,-1.9),(1.7,.8,4.2),"metal",joint)
    for i in range(5): k.box("torso",(-1.1,12.6+i*2.2,3.7),(2.2,1.7,1.1),hard,c,on={"back":rows("LL",{"L":lit})})
    if arms: k.pair("arm",(8.25,20.2,-1.2),(1.0,2.4,2.4),"metal",joint,rot=(("x",45),)); k.pair("arm",(8.35,15.2,-.75),(.8,5.2,1.5),hard,c); k.pair("arm",(8.5,16.0,.95),(.55,3.6,.55),"metal","c4c8cb"); k.pair("arm",(8.2,13.9,-1.2),(1.1,1.9,2.4),"metal",joint,on={"right":ring(lit,r=.4,lit=True)})
def cape(k,mat,c,y=2,w=9.4,top=23.2,back=None,hem=None,z=3.5): k.box("cape",(-w/2,y,z),(w,top-y,.45),mat,c,on={"back":[*(back if isinstance(back,list) else [back]),hem],"front":hem},skip=("right","left","bottom"),taper=(.86,1))
def tank(k,x,y,z,r,h,c,cap="9a9da0",part="torso"):          # an upright bottle: two boxes make an octagon
    k.box(part,(x-r,y,z-r*.62),(2*r,h,1.24*r),"metal",c); k.box(part,(x-r*.62,y,z-r),(1.24*r,h,2*r),"metal",c); k.box(part,(x-r*.5,y+h,z-r*.5),(r,.7,r),"metal",cap)
# ================================================================= made by hand
@st
def cloth_s():
    k=Kit("cloth"); base(k,"8a7a5c","5e5344","6b5339","4a3a2a",tm="cloth",high=2.6); k.box("torso",(-4,13.2,-2),(8,10.6,4),"cloth","a08c66",infl=.85,on={"front":[lines("6a5a40",xs=(.25,.5,.75)),rows("s.s/.s./s.s",{"s":"5a3a28"},.78,.35,2)],"back":lines("6a5a40",xs=(.25,.5,.75))})
    k.box("torso",(-4,10.0,-2),(8,3.6,4),"rag","96835e",infl=.95,on={f:tatter(5,.35,3) for f in("front","back","right","left")},skip=("top","bottom")); k.box("torso",(-4,12.6,-2),(8,.9,4),"leather","5b3d22",infl=1.1); k.box("torso",(1.2,10.1,-3.5),(.7,2.9,.45),"leather","5b3d22"); k.box("torso",(-2.9,11.6,-3.9),(2.2,2.0,1.1),"pouch","6e5434")
    k.pair("arm",(4,19.8,-2),(4,4.0,4),"cloth","a08c66",infl=.75,taper=(.9,.9)); k.pair("arm",(4,13.8,-2),(4,2.4,4),"rag","c4b590",infl=.5,on={"right":lines("8f8160",(.3,.62)),"front":lines("8f8160",(.3,.62))}); k.box("torso",(-4.4,22.6,-2.9),(8.8,2.0,5.8),"rag","7a3b2c",taper=(.75,.75)); k.pair("shin",(-.1,3.2,-2),(4,1.9,4),"rag","c4b590",infl=.55); return k
@st
def leather_s():
    k=Kit("leather"); base(k,"3f4437","4a3b2b","3b2818","2f2118",tm="cloth"); k.box("torso",(-4,13,-2),(8,10.6,4),"leather","7a4c2a",infl=.9,on={"front":[lines("40240f",xs=(.5,)),rows("m.m/.../m.m/.../m.m",{"m":"c9b083"},.5,.4,2)],"back":lines("40240f",(.33,.66))}); carrier(k,"leather","8c5930",y=15.2,h=6.2,w=6.6,t=.7,strap="4a2d17",of=star("c9b083",r=.24,y=.35))
    k.box("torso",(-4,10.2,-2),(8,3.0,4),"leather","6a4023",infl=.95,on={f:slots(4,"2a170b",.2,1.) for f in("front","back","right","left")},skip=("top","bottom")); belt(k,"33200f","c9a24a","5b3a20",i=1.1); pauldron(k,"leather","8c5930",3,trim="c9a24a"); bracer(k,"leather","6a4023",on={"right":lines("c9b083",(.2,.8))}); knees(k,"leather","7a4c2a",("leather","6a4023"))
    k.box("torso",(-4.6,22.3,-3.1),(9.2,2.3,6.2),"fur","6d5a46",taper=(.8,.8)); k.box("torso",(2.9,14.8,-4.1),(1.1,4.2,.8),"leather","2a1a10"); k.box("torso",(3.0,18.6,-4.0),(.9,1.6,.6),"metal","b8bcc0"); return k
@st
def iron_s():
    k=Kit("iron"); base(k,"5c6064","5c6064","4a3d30","3a3029",tm="mail",lm="mail"); k.box("torso",(-4,14.2,-2),(8,9.4,4),"plate","9ba0a4",infl=.95,on={"front":lines("6c7175",xs=(.5,))},taper=(1.02,1.02)); k.box("torso",(-2.4,15.4,-3.5),(4.8,6.4,.8),"plate","aeb3b7",taper=(1.25,1)); k.box("torso",(-4,10.4,-2),(8,3.6,4),"mail","6b7074",infl=.9,on={f:tatter(4,.18,2) for f in("front","back","right","left")},skip=("top","bottom"))
    belt(k,"4a3220","b4b8bb","5b3f28",i=1.1); pauldron(k,"plate","a3a8ac",2,trim="6e5a3a"); bracer(k,"plate","8f9498",("plate","a3a8ac")); knees(k,"plate","a3a8ac",("plate","8f9498"),thigh=("plate","8f9498")); k.box("torso",(-4.3,22.7,-2.8),(8.6,1.7,5.6),"mail","6b7074",taper=(.82,.82)); return k
@st
def steel_s():
    k=Kit("steel"); base(k,"2c3440","2c3440","3b4048","2c2f35",tm="cloth"); k.box("torso",(-4,14.4,-2),(8,9.3,4),"plate","a9b6c4",infl=1.0); k.box("torso",(-3.6,16.4,-4.0),(7.2,6.6,1.3),"metal","c3ced9",taper=(1.0,.6),on={"front":[lines("5f6e7f",(.08,.92),(.5,)),rows("..b../.bbb./bbBbb/.bbb./..b..",{"b":"3a6ea8","B":"8fd0ff"},.5,.4,2)]}); k.box("torso",(-3.2,15,2.9),(6.4,8,1.0),"metal","b4c0cc",on={"back":lines("5f6e7f",(.3,.6),(.5,))})
    for i in range(3): k.box("torso",(-4.05+.1*i,14.0-1.5*i,-3.15-.1*i),(8.1-.2*i,1.7,6.3+.2*i),"metal","9aa8b7",on={"front":lines("4c5a69",(.95,))})
    belt(k,"2a2f38","d8dde2",i=1.25); pauldron(k,"metal","b4c0cc",4,w=5.7,trim="3a6ea8",h=4.0); bracer(k,"metal","9aa8b7",("metal","c3ced9"),on={"right":lines("3a6ea8",(.5,))}); knees(k,"metal","c3ced9",("metal","9aa8b7"),thigh=("metal","9aa8b7")); k.box("torso",(-4.2,23.0,-2.9),(8.4,1.8,5.8),"metal","b4c0cc",taper=(.9,.9)); return k
@st
def tanker_s():
    k=Kit("tanker"); base(k,"23272c","23272c","2a2420","1c1a19",tm="cloth"); k.box("torso",(-4,12.6,-2),(8,11,4),"cloth","2b3037",infl=.8,on={"front":[lines("8d9196",xs=(.5,)),lines("171a1e",(.33,.66))],"back":[text("МОНОЛИТ","d6d2c0",.25),lines("171a1e",(.5,))]})
    for y in(14.2,16.4,18.6,20.8): k.box("torso",(-4.05,y,-2.95),(8.1,1.5,5.9),"cloth","333a43",skip=("top",))
    k.box("torso",(-3.0,15.6,-4.0),(6,5.6,1.2),"plate","4a4f3a",on={"front":[star("b33025",r=.30,y=.45)]},taper=(.95,.8)); k.pair("torso",(1.9,13,-3.35),(.9,11.4,6.7),"web","6a5a3c"); belt(k,"4a3a26","a8925a","3a3a30",i=.95)
    pauldron(k,"plate","4a4f3a",2,w=4.9); bracer(k,"leather","3a2c22",("rubber","1c1e20")); knees(k,"rubber","1f2124",("cloth","333a43")); k.pair("arm",(7.95,17.4,-1.2),(.55,2.4,2.4),"cloth","b33025",on={"right":star("f0d060",r=.36)})
    k.box("torso",(-2.3,14.0,2.9),(4.6,6.4,1.7),"plate","4a4f3a",on={"back":[lines("23261b",(.35,.7)),rows("G",{"G":"ff9a30"},.85,.15,2)]}); k.box("torso",(2.6,19,2.8),(.7,5.6,.7),"rubber","121315",rot=(("x",-14),)); k.box("thighR",(4.05,6.4,-1.7),(1.1,4.0,2.6),"leather","2c1f15"); k.box("thighR",(4.3,9.8,-1.3),(.8,1.4,1.4),"metal","2c2e31"); return k
E=("4a5238","2f3626","6b6a46","23261e")
@st
def assault_s():
    k=Kit("assault"); base(k,E,E,"2c2f27","25221d",tm=("camo",{"digi":True})); carrier(k,"plate","454c38",t=1.7,strap="33382a",ob=text("РЭБ"[:0] or "МОНОЛИТ","c9c5a8",.12),i=0); mags(k,"4c5340",4,w=1.65,z=-5.3); belt(k,"33382a","55584c","4c5340"); pauldron(k,"plate","454c38",3,w=5.4,trim="2c3024"); bracer(k,"plate","3c4331",("plate","454c38")); knees(k,"plate","3c4331",("plate","454c38"),thigh=("plate","454c38"))
    k.box("torso",(-4.4,22.4,-3.4),(8.8,2.6,6.8),"plate","454c38",taper=(.84,.84),skip=("top",)); k.box("torso",(-3.0,19.0,-4.5),(2.4,1.7,.8),"pouch","4c5340"); k.box("torso",(1.0,19.2,-4.6),(1.6,2.6,.9),"metal","26292a",on={"front":rows("G",{"G":"7cff70"},.5,.2)}); k.box("torso",(1.7,21.6,-4.3),(.35,4.0,.35),"rubber","101112")
    k.box("torso",(-3.6,13.4,3.6),(7.2,7.4,2.4),"camo",E,on={"back":lines("1f2219",(.34,.36))}); k.box("torso",(-3.2,20.6,3.7),(6.4,1.8,1.8),"cloth","55593f"); return k
@st
def reb_s():
    k=Kit("reb"); base(k,"6c6656","5b564a","2b2d2f","2e2a25"); carrier(k,"plate","7b7462",t=1.4,strap="3a3a36",of=lines("4c483c",(.5,))); belt(k,"3a3a36","55584c","5b564a"); pauldron(k,"plate","7b7462",2,trim="d08a28"); knees(k,"plate","5e594b"); bracer(k,"plate","3a3d40",("plate","7b7462"),on={"left":rows("GGGGGG/G.gG.G/GgG.GG/GGGGGG",{"G":"46f0c0","g":"0c3a30"},.5,.5,2),"right":rows("GGGGGG/G.gG.G/GgG.GG/GGGGGG",{"G":"46f0c0","g":"0c3a30"},.5,.5,2)})
    k.box("torso",(-3.0,15.2,-5.0),(6.0,3.6,1.3),"metal","2b2e31",on={"front":rows("CCCCCCCC/C.c.C..C/Cc.C.CcC/CCCCCCCC",{"C":"46f0c0","c":"1c7a62"},.5,.5,2)}); k.box("torso",(-3.7,13.2,3.6),(7.4,9.6,2.9),"plate","3a3d40",on={"back":[lines("d08a28",(.10,.90)),rows("A.G.A.G/......./GGGGGGG",{"A":"ffb040","G":"46f0c0"},.5,.3,2),text("РЭБ","d6d2c0",.72,k=1)]})
    for x,h,r in((-3.0,9,-6),(3.0,9,6),(0,6.5,0)): k.box("torso",(x-.3,22.4,4.6),(.6,h,.6),"metal","1c1e20",rot=(("z",-r),)); [k.box("torso",(x-.75-r*-.012*j,23.6+j*1.6,4.15),(1.5,.45,1.5),"metal","d08a28",rot=(("z",-r),),piv=(x,22.4,4.9)) for j in range(3)]
    k.pair("torso",(3.4,17,2.4),(.55,6,3.2),"rubber","141618"); k.pair("arm",(8.1,16.2,-1.4),(1.0,4.2,2.8),"metal","2b2e31",on={"right":rows("G/./G/./A",{"G":"46f0c0","A":"ffb040"},.5,.5,1)}); return k
MC=("6f6a4e","8a7f5c","4b4f36","3a3326")
@st
def delta1_s():
    k=Kit("delta1"); base(k,"5a5a45",MC,"3a3a34","5a4a34",tm="cloth",lm="camo"); carrier(k,"camo",MC,y=15,h=6.6,w=6.4,t=1.0,strap="6a6248",of=lines("3c3828",(.3,.5,.7)),ob=lines("3c3828",(.3,.5,.7))); mags(k,"7a7152",3,y=14.0,z=-4.6,mag="8a7a50"); belt(k,"6a6248","3a3a3a","7a7152"); knees(k,"rubber","3a3a34"); k.pair("arm",(7.95,18.6,-1.4),(.45,2.6,2.8),"cloth","4b4f36",on={"right":rows("dd/dd",{"d":"c8b070"},.5,.5,3)})
    k.box("torso",(-3.6,19.4,-4.1),(1.5,2.8,.9),"metal","26292a"); k.box("torso",(-3.0,21.8,-3.9),(.35,5.4,.35),"rubber","101112"); k.box("torso",(-2.6,14.6,3.3),(5.2,6.6,1.4),"pouch","7a7152",on={"back":lines("3c3828",xs=(.5,))}); k.box("torso",(-4.3,22.8,-2.9),(8.6,1.7,5.8),"rag","7d7354",taper=(.8,.8)); return k
@st
def delta2_s():
    k=Kit("delta2"); base(k,"4f523f",MC,"2f302c","4a3c2a",tm="cloth",lm="camo"); carrier(k,"plate","6d6a4f",y=14.2,h=8.6,w=7.8,t=2.1,strap="4b4a38",ob=text("-2-","d8d0b0",.2,k=2)); k.box("torso",(-2.6,17.6,-5.1),(5.2,4.2,.8),"plate","7b775a",taper=(.86,1)); mags(k,"7a7152",3,y=13.0,z=-5.8,mag="26292a"); belt(k,"4b4a38","3a3a3a","7a7152",i=.9)
    k.box("torso",(-4.7,22.2,-3.9),(9.4,3.3,7.6),"plate","6d6a4f",taper=(.88,.88),skip=("top",)); pauldron(k,"plate","6d6a4f",4,w=5.8,h=4.2,trim="3d3c2c"); bracer(k,"plate","5d5b45",("plate","6d6a4f")); knees(k,"plate","6d6a4f",("plate","5d5b45"),thigh=("plate","6d6a4f")); k.box("torso",(-2.6,8.4,-3.4),(5.2,3.8,1.0),"plate","5d5b45",taper=(1.25,1)); k.box("torso",(-3.4,14.4,4.4),(6.8,7.2,1.6),"plate","5d5b45",on={"back":slots(5)}); return k
@st
def ops1_s():
    k=Kit("ops1"); base(k,"1d2024","1a1c20","141517","121214"); carrier(k,"carbon","2a2e33",y=15.2,h=6.6,w=6.6,t=.9,strap="17191c",of=lines("4fd2ff",(.12,),lit=True)); mags(k,"24272b",3,y=14.0,z=-4.4,h=2.9); belt(k,"121316","3a3e44","24272b"); pauldron(k,"carbon","2a2e33",1,w=4.8); bracer(k,"carbon","24272b",("rubber","1a1b1d"),on={"right":lines("4fd2ff",(.2,),lit=True)}); knees(k,"carbon","2a2e33",("carbon","24272b"))
    k.box("torso",(-4.2,22.8,-2.8),(8.4,2.0,5.6),"rag","1b1d21",taper=(.8,.8)); k.box("torso",(-1.9,14.6,3.2),(3.8,6.8,1.1),"carbon","24272b",on={"back":rows("G/./G/./G",{"G":"4fd2ff"},.5,.4,1)}); k.box("torso",(-5.2,17.4,3.1),(10.4,1.0,.6),"leather","0e0f11",rot=(("z",38),)); k.box("torso",(2.7,21.4,3.0),(1.0,3.6,.8),"metal","33383e",rot=(("z",-38),)); return k
@st
def ops3_s():
    G="78ff64"; k=Kit("ops3"); base(k,"15181a","15181a","121415","101113"); carrier(k,"carbon","23292b",y=14.4,h=8.4,w=7.6,t=1.7,strap="121415",of=[lines(G,(.10,),lit=True),lines(G,xs=(.18,.82),lit=True)],ob=[text("МОНОЛИТ",G,.16,lit=True)]); k.box("torso",(-1.5,17.6,-5.0),(3.0,3.0,1.1),"metal","2d3436",on={"front":[ring(G,r=.46,lit=True),shape(lambda u,v:u*u+v*v<1,"d8ffd0",r=.18,lit=True)]},rot=(("z",45),))
    belt(k,"0f1112",G,"1c2123"); pauldron(k,"carbon","2a3133",4,w=5.6,h=4.0,on={"right":lines(G,(.75,),lit=True)},trim="3a4446"); bracer(k,"carbon","23292b",("carbon","2a3133"),on={"right":lines(G,(.2,.8),lit=True)}); knees(k,"carbon","2a3133",("carbon","23292b"),thigh=("carbon","23292b"),on={"front":rows("G",{"G":G},.5,.3,2)}); exo(k,"2d3436","1b1f21",G)
    k.box("torso",(-3.6,14.2,4.0),(7.2,8.6,2.0),"carbon","1c2123",on={"back":[lines(G,xs=(.12,.88),lit=True),slots(4,"060707",.55,.9)]}); k.pair("torso",(2.5,21,4.2),(1.8,4.2,2.2),"carbon","2a3133",on={"back":lines(G,(.3,),lit=True)},taper=(.6,.6)); k.box("torso",(-4.4,22.6,-3.3),(8.8,2.4,6.6),"carbon","23292b",taper=(.86,.86),skip=("top",)); return k
def ribs(k,c,y0=13.6,n=5):
    for i in range(n):
        y=y0+i*1.75; w=2.2+.35*min(i,3); k.pair("torso",(.55,y,-3.6-.12*i),(w+.8,1.05,1.0),"bone",c,rot=(("z",10),),taper=(1,.8)); k.pair("torso",(3.6,y+.3,-3.2),(1.35,1.0,5.6),"bone",c)
    k.box("torso",(-.75,y0-.3,-4.3),(1.5,n*1.75+.6,1.1),"bone",c)
@st
def reaper_s():
    R="ff3420"; k=Kit("reaper"); base(k,"1c1a1e","1a181b","29252a","161417",tm="rag",lm="rag"); ribs(k,"cfc39c"); k.box("torso",(-1.2,19.0,-4.9),(2.4,2.4,1.0),"glow",R,rot=(("z",45),)); [k.box("torso",(-.9,13+i*1.9,2.4),(1.8,1.5,1.9-.1*i),"bone","cfc39c",taper=(1,.5)) for i in range(5)]
    belt(k,"3a2a22","8c7a58",i=.9); k.box("torso",(-1.5,9.6,-4.0),(3,3,1.2),"bone","ded2ac",on={"front":rows("..bbbb../.bbbbbb./.RRbbRR./.RRbbRR./.bb..bb./..b..b..",{"b":"efe6c8","R":R},.5,.5,2)}); pauldron(k,"bone","cfc39c",1,w=5.4,h=3.8)
    for z,h,x in((-2.3,3.2,7.4),(-.5,4.6,7.8),(1.4,3.2,7.4)): k.pair("arm",(x-.5,23.0,z),(1.1,h,1.1),"bone","b8ab86",taper=(.15,.15),rot=(("z",-22),))
    k.pair("arm",(4,15.8,-2),(4,2.6,4),"rag","2f2a33",infl=.7); bracer(k,"bone","b8ab86",("bone","cfc39c"),y=12.8); [k.pair("arm",(4.2+i*1.05,11.0,-2.7),(.7,2.4,.7),"bone","ded2ac",taper=(1,1)) for i in range(4)]
    knees(k,"bone","cfc39c",("bone","b8ab86"),thigh=("bone","a89b78")); k.box("torso",(-4.9,21.9,-3.3),(9.8,2.8,6.8),"rag","2f2a33",taper=(.80,.80)); cape(k,"rag","29242d",y=1.0,w=10.4,hem=tatter(5,.32,7),back=lines("1b171e",xs=(.2,.45,.7))); k.box("torso",(-4,8.0,-2),(8,4.2,4),"rag","221e25",infl=.8,on={f:tatter(4,.5,i) for i,f in enumerate(("front","back","right","left"))},skip=("top","bottom")); return k
def gost(k,p,q,t,cl,li,lit):
    base(k,cl,cl,"232226","1f1e21"); carrier(k,"plate",p,y=13.8,h=9.2,w=7.8,t=1.9,strap="29282b",ob=text("ГОСТ",t,.14,k=1)); k.box("torso",(-2.9,17.4,-5.1),(5.8,4.6,1.0),"plate",q,taper=(.82,1),on={"front":[lines(t,(.06,.94)),rows("..t../.ttt./tt.tt/.ttt./..t..",{"t":t},.5,.5,2)]}); mags(k,"33302c",4,y=12.6,z=-5.4,w=1.6,h=3.4); belt(k,"232226",t,"33302c",i=.9)
    k.box("torso",(-4.8,22.1,-3.9),(9.6,3.1,7.6),"plate",p,taper=(.86,.86),skip=("top",),on={"front":lines(t,(.15,))}); pauldron(k,"plate",q,4,w=5.8,h=4.2,trim=t,on={"right":star(t,r=.30,y=.45)}); bracer(k,"plate",p,("plate",q),on={"right":lines(t,(.12,.88))}); knees(k,"plate",q,("plate",p),thigh=("plate",p),on={"front":lines(t,(.5,))}); k.box("torso",(-2.7,8.2,-3.5),(5.4,4.0,1.0),"plate",p,taper=(1.2,1),on={"front":lines(t,(.9,))})
    cape(k,"rag",li,y=2.4,w=9.6,z=4.75,back=[lines(t,(.90,)),star(t,r=.24,y=.30)]); return k
@st
def gost_gold_s(): return gost(Kit("gost_gold"),"5a4a38","7a5f34","e0a83a","3d3226","5a2018","ffe9a0")
@st
def gost_black_s():
    k=gost(Kit("gost_black"),"33353c","464954","a9aeb8","232428","191a1e","eef6ff"); k.pair("torso",(2.7,19.4,-4.7),(1.5,.7,.5),"glow","dfeeff"); return k
def cryst(k,part,x,y,z,h,w,c="3f9ae0",rz=0,rx=0,lit=False,pair=False):
    f=k.pair if pair else k.box; f(part,(x-w/2,y,z-w/2),(w,h,w),"crystal",c,rot=(("z",rz),("x",rx)),piv=(x,y,z),taper=(.82,.82),skip=("top",),lit=lit); f(part,(x-w*.41,y+h,z-w*.41),(w*.82,w*1.2,w*.82),"crystal","c8f0ff",rot=(("z",rz),("x",rx)),piv=(x,y,z),taper=(.05,.05),skip=("top","bottom"),lit=True)
@st
def monolith_s():
    G="6ee6ff"; k=Kit("monolith"); base(k,"20242f","1d212b","2a3040","191c25",tm="cloth"); carrier(k,"plate","2f3850",y=13.8,h=9.2,w=7.8,t=1.8,strap="1c2030",of=[lines(G,(.12,.88),lit=True)],ob=[lines(G,xs=(.5,),lit=True),text("МОНОЛИТ",G,.12,lit=True)])
    k.box("torso",(-1.7,16.4,-5.3),(3.4,4.6,1.7),"crystal","58c8ff",lit=True,taper=(.5,.6)); k.box("torso",(-1.7,14.4,-5.3),(3.4,2.0,1.7),"crystal","3f9ae0",lit=True,rot=(("z",180),),taper=(.2,.4)); [k.pair("torso",(2.3,15.2+i*2.2,-4.7),(1.6,1.2,.8),"plate","3d4866",on={"front":rows("GG",{"G":G})}) for i in range(3)]
    belt(k,"191c25",G,i=.9); pauldron(k,"plate","3d4866",3,w=5.8,h=4.2,trim="7c8aa4",on={"right":lines(G,(.7,),lit=True)}); bracer(k,"plate","2f3850",("plate","3d4866"),on={"right":[lines(G,(.5,),lit=True)]}); knees(k,"plate","3d4866",("plate","2f3850"),thigh=("plate","2f3850"),on={"front":rows("G/G/G",{"G":G},.5,.4,2)})
    for z,h,w,r in((-1.6,2.6,1.2,-24),(.3,4.6,1.5,-18),(2.0,2.8,1.1,-28)): cryst(k,"arm",7.6,23.2,z,h,w,rz=r,pair=True)
    for x,h,r in((-3.4,4.0,16),(-1.7,5.6,8),(0,6.8,0),(1.7,5.6,-8),(3.4,4.0,-16)): cryst(k,"torso",x,19.6,3.7,h,1.5,rz=r,rx=16)
    k.pair("shin",(4.0,2.2,-.7),(1.0,3.0,1.4),"crystal","3f9ae0",lit=True,taper=(.3,.3)); k.box("torso",(-4.6,22.3,-3.6),(9.2,2.6,7.0),"plate","2f3850",taper=(.86,.86),skip=("top",),on={"front":lines(G,(.2,),lit=True)})
    for i in range(10):
        t=i*36; x,y=8.6*math.sin(math.radians(t)),21+8.6*math.cos(math.radians(t)); w=1.5 if i%2==0 else .9; h=2.6 if i%2==0 else 1.4; k.box("halo",(x-w/2,y-h/2,6.0),(w,h,w*.7),"crystal","58c8ff",rot=(("z",-t),),lit=True,taper=(.35,.6))
    return k
# ================================================================= exclusive line: own designs, the heavy worn look of zone shooters
@st
def sarcophagus_s():
    O="ff9a2e"; k=Kit("sarcophagus"); base(k,"2f2d2a","2f2d2a","26241f","211f1c",tm="rubber",gm="rubber"); exo(k,"8a7038","3a3936",O,hard="hazard"); carrier(k,"plate","5f6258",y=13.4,h=9.8,w=8.6,t=2.6,strap="26241f",of=[text("-4-","d8d2bc",.10,k=2)],ob=lines("2a2b27",(.5,)))
    k.box("torso",(-3.1,16.2,-6.0),(6.2,4.4,1.3),"plate","70736a",taper=(.9,.8),on={"front":trefoil(r=.40)}); k.box("torso",(-3.9,12.6,-5.2),(7.8,2.4,1.2),"hazard","d9a92c"); k.box("torso",(-5.4,21.6,-4.6),(10.8,4.2,9.4),"plate","5f6258",taper=(.82,.84),skip=("top",),on={"front":rows("O.O",{"O":O},.5,.25,2)}); [k.box("torso",(x,24.4,-5.0),(.5,3.4,.5),"metal","3a3936") for x in(-4.3,3.8)]
    pauldron(k,"plate","5f6258",3,w=6.6,h=5.0,y=20.0,trim="d9a92c",tilt=6,on={"right":text("04","d8d2bc",.45,k=2)}); k.pair("arm",(3.2,12.6,-2.9),(5.8,5.0,5.8),"plate","55574e",on={"right":lines("2a2b27",(.3,)),"front":slots(3)}); k.pair("arm",(3.8,10.8,-2.6),(4.8,2.0,5.2),"metal","3a3936")
    k.pair("thigh",(-.1,6.8,-3.2),(4.3,4.8,1.3),"plate","5f6258",on={"front":lines("2a2b27",(.5,))}); k.pair("shin",(-.2,4.2,-3.9),(4.3,3.6,1.8),"plate","70736a",taper=(.8,.7)); k.pair("shin",(-.4,.7,-3.2),(4.7,3.6,6.0),"plate","55574e",taper=(.92,.92)); k.pair("shin",(-.6,-.05,-4.0),(5.1,1.5,7.6),"plate","3a3936",taper=(.94,.86))
    k.box("torso",(-4.4,12.8,4.8),(8.8,9.4,3.6),"plate","4b4d46",on={"back":[rows("ooo.ooo",{"o":"1a1a18"},.5,.9,2),lines(O,(.2,),lit=True)]}); tank(k,-2.6,14.2,9.2,1.35,7.4,"b8552a"); tank(k,2.6,14.2,9.2,1.35,7.4,"b8552a"); k.pair("torso",(3.9,20,5.6),(1.4,6.0,1.4),"metal","2c2b28",on={"front":lines(O,(.1,),lit=True)}); k.pair("torso",(4.6,15,-2.6),(.8,5.2,6.6),"rubber","161614"); belt(k,"26241f","d9a92c",i=1.3); return k
@st
def polyn_s():
    V="8fe3a0"; k=Kit("polyn"); base(k,"2b332c","262d28","1f2320","1b1d1a",tm="cloth"); carrier(k,"carbon","2c342f",y=15,h=7,w=6.8,t=1.0,strap="1d221e",of=lines(V,(.9,),lit=True)); mags(k,"333c33",3,y=13.8,z=-4.6,h=3.0); belt(k,"1b1f1b","55604f","333c33"); knees(k,"carbon","2c342f",("carbon","262d28")); bracer(k,"carbon","262d28",("rubber","1a1d1a"),on={"right":rows("VVVV/V..V/VVVV",{"V":V},.5,.4,2)})
    r=np.random.default_rng(4)
    for y in(22.2,20.2,18.0): [k.pair("arm",(6.7+r.uniform(-.2,.5),y-2.6,z),(1.6,3.2,1.5),"rag",c,rot=(("z",r.uniform(6,24)),("x",r.uniform(-12,12))),on={f:tatter(3,.6,int(y*7+z)) for f in("right","left","front","back")},skip=("bottom",)) for z,c in((-2.6,"48533c"),(-.8,"39442f"),(1.0,"545b40"))]
    k.box("torso",(-5.2,21.4,-3.7),(10.4,3.2,7.6),"rag","3b4634",taper=(.74,.74),on={"front":tatter(5,.35,2),"back":tatter(5,.35,3)}); cape(k,"rag","36412f",y=3.2,w=10.6,hem=tatter(5,.45,11),back=lines("2a3325",xs=(.15,.38,.62,.85)))
    for i in range(9): x=r.uniform(-4.4,3.0); y=r.uniform(6,20); k.box("cape",(x,y,3.9),(1.6,3.4,.7),"rag",("48533c","39442f","545b40")[i%3],rot=(("z",r.uniform(-22,22)),),on={"back":tatter(3,.6,i),"front":tatter(3,.6,i)},skip=("bottom",))
    k.pair("thigh",(3.7,6.6,-1.7),(.95,4.6,3.2),"rag","48533c",on={"right":tatter(3,.5,5)}); k.box("torso",(2.2,18.8,-4.4),(1.5,3.0,.9),"metal","1c1f1d",on={"front":rows("V",{"V":V},.5,.2)}); return k
@st
def cherenkov_s():
    B="58b8ff"; k=Kit("cherenkov"); base(k,"c9a43a","c9a43a","26282b","26282b",tm="cloth",gm="rubber",high=4.4); k.box("torso",(-4,12.4,-2),(8,11.2,4),"cloth","d8b142",infl=.8,on={"front":lines("8a6c1e",(.96,),(.5,)),"back":trefoil(r=.26,y=.2)}); k.box("torso",(-3.3,14.4,-4.6),(6.6,7.4,1.9),"plate","d9dcd6",taper=(.9,.8),on={"front":[lines("7e8480",(.52,)),text("МОНОЛИТ","26282b",.93)]})
    k.box("torso",(-2.1,17.7,-5.5),(4.2,3.4,1.1),"metal","33373a"); k.box("torso",(-1.55,18.2,-5.9),(3.1,2.4,.6),"glow",B); [k.box("torso",(-2.6+i*1.85,14.9,-5.2),(1.3,1.9,.8),"metal","55595c",on={"front":rows(q,{"B":B,"R":"ff5040","G":"70ff80"},.5,.4,2)}) for i,q in enumerate(("B","R","G"))]
    k.box("torso",(-5.2,22.0,-4.2),(10.4,2.4,8.6),"metal","aab0b2",taper=(.95,.95),on={"front":lines(B,(.5,),lit=True),"right":lines(B,(.5,),lit=True),"left":lines(B,(.5,),lit=True),"back":lines(B,(.5,),lit=True)}); belt(k,"26282b","aab0b2","a88a30",i=1.05); pauldron(k,"plate","d9dcd6",2,w=5.2,trim=None,on={"right":trefoil(r=.36,y=.5)}); bracer(k,"plate","d9dcd6",("rubber","26282b"),on={"right":rows("BBBBB/B.b.B/BBBBB",{"B":B,"b":"1c4a70"},.5,.5,2)}); knees(k,"plate","d9dcd6",("rubber","33373a"))
    k.box("torso",(-4.2,12.8,3.0),(8.4,9.8,2.0),"plate","aab0b2")
    for x in(-2.7,0,2.7): k.box("torso",(x-1.15,14.6,4.8),(2.3,6.2,2.3),"crystal",B,lit=True); [k.box("torso",(x-1.35,y,4.6),(2.7,.9,2.7),"metal","33373a") for y in(13.9,17.2,20.6)]
    k.pair("torso",(4.0,14.2,-2.8),(.8,.8,6.4),"rubber","26282b"); k.pair("torso",(3.6,13.6,-4.2),(.9,5.8,.9),"rubber","26282b"); k.pair("shin",(-.1,3.9,-2),(4,.7,4),"rubber","26282b",infl=.75); k.pair("arm",(4,17.6,-2),(4,.7,4),"rubber","26282b",infl=.6); return k
@st
def redforest_s():
    C=("6e3a22","8a4c28","46301f","2f2a1c"); k=Kit("redforest"); base(k,C,C,"3a2a1e","2e2118",tm="camo"); carrier(k,"leather","6a3f24",y=14.4,h=8,w=7.4,t=1.5,strap="3a2618",of=lines("2c1a0f",(.35,.7)),ob=lines("2c1a0f",(.35,.7))); k.box("torso",(-2.8,17.4,-4.7),(5.6,3.8,1.0),"plate","7d6a55",taper=(.9,1)); mags(k,"55402a",4,w=1.6,z=-5.2,mag="a58a4a"); belt(k,"33200f","a58a4a","55402a",i=.9)
    k.box("torso",(-5.0,21.6,-3.5),(10,3.2,7.4),"fur","4a3a2c",taper=(.80,.80)); k.box("armR",(3.7,20.2,-2.9),(5.6,4.4,5.8),"fur","5a4634",taper=(.8,.8)); k.box("armL",(-9.3,20.0,-2.9),(5.6,4.2,5.8),"plate","7a4a30",taper=(.75,.8),on={"left":text("7","d8b88a",.5,k=2)}); [k.box("armL",(-8.6+i*1.5,23.6,-.6),(1.0,2.4,1.0),"bone","b7a684",taper=(.15,.15)) for i in range(3)]
    bracer(k,"leather","55331d",("plate","7d6a55"),on={"right":lines("a58a4a",(.2,.8))}); knees(k,"plate","7d6a55",("leather","6a3f24"),thigh=("leather","55331d")); k.box("torso",(-4.0,13.2,3.6),(8.0,8.0,3.0),"pouch","5b4b2e",on={"back":lines("2c2414",xs=(.3,.7))}); k.box("torso",(-4.8,20.8,3.8),(9.6,2.4,2.4),"fur","6b5138"); k.box("torso",(-4.8,11.6,3.7),(9.6,1.9,2.0),"cloth","3f4a33"); k.box("torso",(4.0,14,4.0),(1.6,3.4,2.0),"metal","6e7b52")
    [k.box("torso",(-2.4+i*1.2,21.0-abs(i-2)*-.35,-4.9),(.6,1.5,.5),"bone","e2d6b4",taper=(1,1)) for i in range(5)]; k.box("thighR",(4.0,5.4,-1.2),(1.0,5.4,2.0),"leather","2c1a0f"); k.box("thighR",(4.15,10.4,-.8),(.7,1.8,1.2),"bone","b7a684"); k.box("torso",(-4,8.4,-2),(8,3.8,4),"rag","5a3320",infl=.95,on={f:tatter(4,.4,i+3) for i,f in enumerate(("front","back","right","left"))},skip=("top","bottom")); return k
@st
def obelisk_s():
    P="c070ff"; k=Kit("obelisk"); base(k,"14121a","14121a","1a1722","121018",tm="carbon",gm="carbon"); exo(k,"26222f","17141d",P,hard="carbon"); carrier(k,"plate","262230",y=13.6,h=9.6,w=8.2,t=2.0,strap="17141d",of=[lines("d6b25a",(.05,.95)),lines(P,xs=(.12,.88),lit=True)],ob=lines(P,xs=(.5,),lit=True)); k.box("torso",(-1.5,14.6,-5.4),(3.0,7.4,1.4),"crystal",P,lit=True,taper=(.45,.7)); [k.pair("torso",(1.9,14.8+i*2.1,-5.0+i*.12),(2.2,1.5,.9),"plate","342e42",rot=(("z",14),),on={"front":lines("d6b25a",(.85,))}) for i in range(4)]
    pauldron(k,"plate","342e42",3,w=6.2,h=4.6,trim="d6b25a",on={"right":rows("..P../.PPP./PP.PP/.PPP./..P..",{"P":P},.5,.4,2)}); [cryst(k,"arm",x,23.4,z,h,w,c="8a3fe0",rz=r,pair=True) for x,z,h,w,r in((8.4,-1.4,3.0,1.2,-34),(7.4,.4,5.4,1.5,-24),(8.4,2.0,3.2,1.1,-38))]; bracer(k,"plate","342e42",("plate","262230"),on={"right":[lines("d6b25a",(.08,.92)),rows("P.P.P",{"P":P},.5,.5,2)]}); knees(k,"plate","342e42",("plate","262230"),thigh=("plate","342e42"),on={"front":rows(".P./PPP/.P.",{"P":P},.5,.4,2)})
    belt(k,"17141d","d6b25a",i=1.0); k.box("torso",(-4.9,22.0,-4.0),(9.8,3.8,8.0),"plate","262230",taper=(.90,.90),skip=("top",),on={"front":[lines("d6b25a",(.08,)),lines(P,(.5,),lit=True)]}); cape(k,"rag","1c1726",y=1.6,w=10,z=5.1,hem=tatter(4,.22,5),back=[lines("d6b25a",xs=(.06,.94)),rows("..P../..P../.PPP./.PPP./.PPP./PPPPP/PPPPP/PPPPP",{"P":P},.5,.28,3)])
    for i in range(6): t=i*60+30; x,y=9.6*math.sin(math.radians(t)),21+9.6*math.cos(math.radians(t)); k.box("halo",(x-1,y-2.1,6.2),(2,4.2,1.2),"plate","1a1722",rot=(("z",-t),),taper=(.3,.6),on={"back":lines(P,xs=(.5,),lit=True),"front":lines(P,xs=(.5,),lit=True)}); t+=30; x,y=9.6*math.sin(math.radians(t)),21+9.6*math.cos(math.radians(t)); k.box("halo",(x-.5,y-.5,6.4),(1,1,.8),"glow",P,rot=(("z",45-t),))
    return k
# ================================================================= helmets
def cap(k,mat,c,i=.75,low=26.2,on={},**q): k.box("head",(-4,low,-4),(8,32-low,8),mat,c,infl=i,on=on,skip=("bottom",),**q)
def dome(k,mat,c,w=6.8,h=1.0,y=32.6,on={}): k.box("head",(-w/2,y,-w/2),(w,h,w),mat,c,taper=(.80,.80),on=on)
def strap(k,c="2a241c"): k.pair("head",(4.02,24.2,-1.6),(.35,3.4,.8),"web",c); k.box("head",(-4.3,23.7,-1.7),(8.6,.6,1.0),"web",c)
def mask(k,c,lens,filt,dark="1a1c1e",lit=False,tube=False):   # gas mask: two panes, a snout with a filter
    k.box("head",(-4,24,-4),(8,8,8),"rubber",c,infl=.42); k.pair("head",(.45,27.2,-5.15),(3.0,2.8,.9),"metal",dark); k.pair("head",(.85,27.55,-5.3),(2.2,2.1,.4),"glow" if lit else "glass",lens); k.box("head",(-1.5,24.3,-5.7),(3.0,2.7,1.5),"rubber",c,taper=(.75,1)); k.box("head",(-1.05,24.6,-6.5),(2.1,1.9,1.0),"metal",dark,on={"front":slots(3)})
    k.pair("head",(1.6,23.6,-6.4),(2.0,2.0,2.6),"metal",filt,rot=(("y",-32),),on={"front":slots(3)})
    if tube: [k.box("head",(-.8,22.6-i*1.0,-6.3+i*.15),(1.6,.8,1.6),"rubber",dark) for i in range(3)]
def nvg(k,c,lit,n=2,y=28.2):                                # tubes in front of the eyes
    k.box("head",(-1.1,30.6,-5.9),(2.2,2.0,1.2),"metal",c); k.box("head",(-n*1.05,y+1.4,-6.6),(n*2.1,.8,1.3),"metal",c); x=-n*1.05
    for i in range(n): k.box("head",(x+.1,y,-8.6),(1.9,1.9,3.3),"metal",c); k.box("head",(x+.4,y+.3,-8.8),(1.3,1.3,.4),"glow",lit); x+=2.1
@st
def kaska_h(): k=Kit("h_kaska"); cap(k,"plate","5a6045",.85,27.2); dome(k,"plate","5a6045",7.6); k.box("head",(-5.2,27.0,-5.4),(10.4,.7,10.6),"plate","4c5239"); k.box("head",(-3,27.5,-5.6),(6,1.4,.6),"plate","5a6045",on={"front":star("b33025",r=.55)}); strap(k); return k
@st
def steelhelm_h():
    k=Kit("h_steel"); cap(k,"metal","a9b6c4",.85,24.4,on={"front":lines("39424d",(.98,))}); dome(k,"metal","b8c4d0",7.4); k.box("head",(-.5,30,-5.6),(1,3.8,10.8),"metal","c8d3dd"); k.box("head",(-4.3,27.6,-5.6),(8.6,1.5,.9),"rubber","101215",on={"front":slots(4,"d8e2ea",0,1)}); k.box("head",(-3.6,24.2,-5.9),(7.2,3.3,1.3),"metal","b8c4d0",taper=(1,.7),on={"front":slots(5,"181b1f",.35,.8)}); k.pair("head",(4.7,28.4,-1),(.6,2,2),"metal","3a6ea8",rot=(("x",45),)); k.box("head",(-4.4,23.6,-3.8),(8.8,1.2,8.6),"metal","9aa8b7",taper=(.96,.96)); return k
@st
def pilot_h():
    k=Kit("h_pilot"); cap(k,"plate","d4d8d6",.85,25.6,on={"right":lines("c23a2a",(.35,)),"left":lines("c23a2a",(.35,)),"back":text("МОНОЛИТ","2a3038",.4)}); dome(k,"plate","d4d8d6",7.4,1.2,on={"top":lines("c23a2a",xs=(.45,.5))}); k.box("head",(-4.4,27.0,-5.9),(8.8,3.6,1.6),"glass","2e6a8c",taper=(.96,.7),on={"front":rows("....c....../c...c...c../....c......",{"c":"70ffb0"},.5,.5,2)}); k.box("head",(-4.6,30.4,-6.0),(9.2,1.6,2.0),"plate","c23a2a",taper=(.94,.7))
    k.box("head",(-2.0,23.7,-6.0),(4.0,3.5,2.2),"rubber","33383c",taper=(.7,.9)); k.box("head",(-.9,23.2,-6.6),(1.8,1.8,1.0),"metal","1c1f22",on={"front":slots(2)}); [k.box("head",(-.7,22.4-i*.95,-6.2+i*.3),(1.4,.75,1.4),"rubber","24282b") for i in range(4)]; k.pair("head",(4.6,25.2,-1.8),(1.2,3.8,3.8),"plate","b8bdbb",taper=(.7,.9)); return k
@st
def tankerhelm_h():
    k=Kit("h_tanker"); cap(k,"cloth","25282c",.72,25.2)
    for x in(-3.7,-1.9,0,1.9,3.7): k.box("head",(x-.55,32.3,-4.4),(1.1,1.3,9.0),"cloth","2e3237",taper=(.8,.94)); k.box("head",(x-.55,26.2,4.4),(1.1,6.6,1.0),"cloth","2e3237")
    k.box("head",(-4.5,30.8,-5.5),(9,1.6,1.2),"cloth","2e3237"); k.pair("head",(4.5,25.0,-2),(1.4,3.8,4.0),"leather","1c1a19",taper=(.75,.9),on={"right":ring("55585c",r=.40)}); k.pair("head",(.4,30.3,-6.3),(3.4,2.4,1.2),"rubber","15171a"); k.pair("head",(.8,30.7,-6.6),(2.6,1.6,.5),"glass","6a4a1c"); k.box("head",(-4.75,31.1,-4.8),(9.5,.9,9.8),"web","3a2f22",skip=("top","bottom")); strap(k,"1c1a19"); k.box("head",(4.6,24.4,-5.0),(.5,.5,3.6),"rubber","101112"); k.box("head",(1.2,24.2,-5.6),(3.4,.6,.6),"rubber","101112"); return k
@st
def assaulthelm_h():
    k=Kit("h_assault"); mask(k,"2b2e28","2c3a30","3a3f33"); cap(k,"camo",E,1.0,28.0); dome(k,"camo",E,7.8,1.1); k.box("head",(-3.6,30.0,-5.6),(7.2,1.6,.8),"plate","3c4331",on={"front":text("МОНОЛИТ","c9c5a8",.5)}); k.pair("head",(4.85,28.4,-3.2),(.7,1.0,6.6),"metal","26292a"); k.pair("head",(4.8,25.4,-1.8),(1.4,3.6,3.8),"plate","3c4331",taper=(.8,.9)); nvg(k,"26292a","8dff70",2,y=31.6); k.box("head",(5.4,28.2,-4.4),(1.0,1.0,2.6),"metal","1c1e1f",on={"front":rows("W",{"W":"ffffe0"},k=2)}); k.box("head",(-2,28.6,4.9),(4,2.4,1.0),"pouch","454c38"); return k
@st
def rebhelm_h():
    C="46f0c0"; k=Kit("h_reb"); k.box("head",(-4,24,-4),(8,8,8),"rubber","33363a",infl=.40); cap(k,"plate","7b7462",.95,27.6); dome(k,"plate","7b7462",7.6); k.box("head",(-4.6,26.8,-6.0),(9.2,2.8,1.8),"metal","2b2e31",on={"front":rows("CCCCCCCCCCCC/C.c..C...c.C/Cc..C.c..C.C/CCCCCCCCCCCC",{"C":C,"c":"1c7a62"},.5,.5,2)},taper=(.94,.8)); k.box("head",(-2.4,24.1,-5.3),(4.8,2.4,1.2),"rubber","24272a",on={"front":slots(4)}); k.pair("head",(4.7,26,-1.9),(1.7,4.2,4.0),"plate","5e594b",on={"right":ring(C,r=.36,lit=True)}); k.box("head",(5.0,30,.2),(.5,6.4,.5),"metal","1c1e20",rot=(("x",8),)); k.box("head",(4.65,35.4,.6),(1.2,1.2,1.2),"glow","ffb040"); k.box("head",(-6.4,31.0,-1.2),(1.0,3.4,3.4),"metal","d08a28",on={"left":ring("2b2e31",r=.42)}); k.box("head",(-2.4,33.2,-1.4),(4.8,1.4,3.6),"metal","2b2e31",on={"back":rows("G.A.G",{"G":C,"A":"ffb040"})}); return k
SK="BBBBBBBB/BbbbbbbB/B.RbbR.B/B.RbbR.B/bb.bb.bb/.bb..bb./.b.bb.b./.b.bb.b."
def skull(k,c,eye,i=.55,jaw=True):
    k.box("head",(-4,27.0,-4),(8,5.0,8),"bone",c,infl=i); k.pair("head",(.7,27.4,-5.0),(2.7,2.3,.8),"rubber","0a090b"); k.pair("head",(1.3,27.9,-5.2),(1.4,1.2,.5),"glow",eye); k.box("head",(-.5,26.2,-4.9),(1.0,1.3,.6),"rubber","0a090b"); k.pair("head",(2.9,25.8,-4.75),(1.9,1.4,3.0),"bone",c); k.box("head",(-3.0,24.7,-4.7),(6.0,1.9,3.6),"bone",c,on={"front":slots(7,"1a1614",.1,1.)})
    if jaw: k.box("head",(-3.4,23.0,-4.9),(6.8,2.0,4.2),"bone",c,on={"front":slots(7,"1a1614",0,.6)},taper=(1,.95))
    k.box("head",(-4,24.2,-1.4),(8,3.2,5.6),"rubber","141216",infl=.2)
def hood(k,mat,c,i=1.5,peak=True):
    k.pair("head",(3.9,23.4,-5.3),(1.6,9.4,10.8),mat,c); k.box("head",(-5.5,31.6,-5.6),(11,2.2,11.2),mat,c,taper=(.78,.86)); k.box("head",(-5.5,23.4,4.0),(11,9.6,1.7),mat,c); k.pair("head",(3.0,29.8,-5.7),(1.6,2.6,1.4),mat,c,rot=(("z",28),))
    if peak: k.box("head",(-2.6,32.6,-6.6),(5.2,1.5,3.0),mat,c,rot=(("x",-16),),taper=(.7,.8)); k.box("head",(-2,30.0,5.0),(4,3.6,2.6),mat,c,rot=(("x",24),),taper=(.7,.6))
@st
def reaperhelm_h(): k=Kit("h_reaper"); skull(k,"ded2ac","ff3420"); hood(k,"rag","2f2a33"); return k
@st
def reaperrip_h():
    R="ff2a18"; k=Kit("h_reaper_rip"); skull(k,"d8dde2",R); hood(k,"rag","17141a"); [k.pair("head",(x,33.0,z),(1.2,h,1.2),"metal","aab2ba",taper=(.12,.12),rot=(("z",-r),)) for x,z,h,r in((.9,-4.4,4.4,6),(3.2,-3.2,3.4,18),(4.2,-.4,2.6,28))]; k.box("head",(-.8,31.0,-6.5),(1.6,1.6,.9),"glow",R,rot=(("z",45),)); k.pair("head",(5.4,27,-1.6),(.8,3.4,3.2),"metal","30343a",on={"right":rows("R.R/RRR/.R.",{"R":R},.5,.5,2)}); k.box("head",(-1.6,29,5.9),(3.2,3.6,1.2),"metal","30343a",on={"back":rows("RRRR/R..R/R..R",{"R":R},.5,.5,2)}); k.box("head",(-5.7,31.9,-5.9),(11.4,.6,11.8),"metal","8d959e",skip=("top","bottom")); return k
@st
def monolithhelm_h():
    G="6ee6ff"; k=Kit("h_monolith"); k.box("head",(-4,24,-4),(8,8,8),"plate","2f3850",infl=.75,on={"right":lines(G,(.55,),lit=True),"left":lines(G,(.55,),lit=True)}); k.box("head",(-4.4,27.1,-5.7),(8.8,1.7,1.4),"glow",G); k.box("head",(-4.7,28.7,-6.0),(9.4,1.7,2.2),"plate","3d4866",taper=(.94,.75)); k.box("head",(-3.2,23.6,-5.9),(6.4,3.4,1.9),"plate","3d4866",taper=(1.15,.8),on={"front":[lines(G,xs=(.5,),lit=True),slots(4)]}); k.pair("head",(4.6,25.0,-2),(1.2,5,4),"plate","3d4866",taper=(.7,.8))
    for x,z,h,w,r in((0,-1.6,5.4,1.9,0),(2.1,-.8,4.0,1.5,-12),(-2.1,-.8,4.0,1.5,12),(3.8,.4,2.6,1.2,-24),(-3.8,.4,2.6,1.2,24),(0,1.9,3.6,1.4,0)): cryst(k,"head",x,32.4,z,h,w,rz=r,rx=6)
    return k
def altyn(k,p,q,t,eye):
    cap(k,"plate",p,.95,25.0); dome(k,"plate",p,7.6,1.2); k.box("head",(-4.5,23.7,-6.3),(9.0,6.8,1.7),"plate",q,taper=(.96,.8),on={"front":lines(t,(.96,),m=6)}); k.pair("head",(.5,27.0,-6.6),(3.3,1.4,.6),"rubber","0b0b0d"); k.pair("head",(.9,27.3,-6.8),(2.5,.8,.4),"glow",eye); k.box("head",(-1.9,24.2,-7.0),(3.8,2.3,1.0),"plate",q,on={"front":slots(5)},taper=(.85,1)); k.pair("head",(4.7,28.6,-2.6),(1.1,2.0,2.0),"metal",t,rot=(("x",45),)); k.box("head",(-4.9,30.3,-6.0),(9.8,1.0,3.2),"metal",t); k.box("head",(-5.0,24.2,3.4),(10,2.4,2.2),"plate",p,taper=(.9,.8)); k.box("head",(-.7,31.6,-5.3),(1.4,2.5,10.4),"plate",q)
@st
def gostblackhelm_h(): k=Kit("h_gost_black"); altyn(k,"33353c","464954","a9aeb8","e8f4ff"); return k
@st
def gostgoldhelm_h(): k=Kit("h_gost_gold"); altyn(k,"5a4a38","c8952e","f0c050","ffe48a"); return k
@st
def opshelm_h():
    G="78ff64"; k=Kit("h_ops3"); k.box("head",(-4,24,-4),(8,8,8),"cloth","15181a",infl=.40); cap(k,"carbon","2a3133",.95,28.0); dome(k,"carbon","2a3133",7.6); k.box("head",(-3.5,23.8,-5.5),(7,3.2,1.5),"carbon","23292b",on={"front":slots(5)},taper=(1.1,.8)); nvg(k,"1b1f21",G,4,y=27.2); k.pair("head",(4.8,25.6,-1.8),(1.3,4.4,3.8),"carbon","23292b",on={"right":lines(G,(.3,),lit=True)}); k.pair("head",(4.85,30.2,-3),(.6,.9,6.4),"metal","1b1f21"); k.box("head",(-2,28.4,4.8),(4,3,1.1),"carbon","1c2123",on={"back":rows("G.G",{"G":G},k=2)}); return k
@st
def sarcophagushelm_h():
    O="ff9a2e"; k=Kit("h_sarcophagus"); k.box("head",(-4,24,-4),(8,8,8),"plate","5f6258",infl=1.15); dome(k,"plate","70736a",8.4,1.4,33.0); k.box("head",(-4.0,27.0,-6.6),(8.0,2.9,1.8),"plate","3a3936",taper=(.95,.8)); [k.box("head",(-3.3+i*2.35,27.6,-6.9),(1.9,1.5,.5),"glow",O) for i in range(3)]; k.box("head",(-4.4,29.8,-6.7),(8.8,1.5,2.0),"hazard","d9a92c",taper=(.94,.7)); k.box("head",(-3.0,23.2,-6.8),(6,3.6,2.2),"plate","55574e",taper=(.86,.8),on={"front":slots(6)}); k.pair("head",(3.2,22.6,-6.6),(2.4,2.6,3.0),"metal","3a3936",rot=(("y",-30),),on={"front":slots(4)}); k.pair("head",(5.0,26.4,-2.2),(1.5,4.0,4.4),"plate","4b4d46",on={"right":text("04","d8d2bc",.5,k=2)}); k.box("head",(3.2,32.8,-4.8),(2.0,2.0,3.2),"metal","2c2b28",on={"front":rows("WW/WW",{"W":"fff2d0"},k=2)}); k.box("head",(-3,25,5.0),(6,5.4,1.4),"plate","4b4d46",on={"back":slots(5)}); return k
@st
def polynhelm_h():
    V="8fe3a0"; k=Kit("h_polyn"); mask(k,"20261f",V,"2c342f",lit=True); hood(k,"rag","3b4634"); r=np.random.default_rng(9)
    for i in range(16): t=r.uniform(0,2*math.pi); x,z=4.9*math.sin(t),4.9*math.cos(t); k.box("head",(x-.8,28.6+r.uniform(-2,3.5),z-.5),(1.7,3.6,1.1),"rag",("48533c","39442f","545b40")[i%3],rot=(("z",r.uniform(-30,30)),("x",r.uniform(-20,20))),on={f:tatter(3,.6,i) for f in("front","back","right","left")},skip=("bottom",)) if z>-3.6 or abs(x)>4 else None
    return k
@st
def cherenkovhelm_h():
    B="58b8ff"; k=Kit("h_cherenkov"); k.box("head",(-4,24,-4),(8,8,8),"cloth","26282b",infl=.30); k.box("head",(-5.2,24.0,-5.4),(10.4,9.4,1.0),"glass","c89a2c",on={"front":[lines("fff0c0",(.03,)),rows("BBB..../......./....B..",{"B":"9fe0ff"},.15,.2,2)]},skip=("back",)); k.pair("head",(4.3,24.0,-5.0),(1.2,9.6,9.8),"plate","d9dcd6",on={"right":trefoil(r=.30)}); k.box("head",(-5.4,33.0,-5.6),(10.8,1.3,10.8),"plate","d9dcd6",taper=(.85,.85)); k.box("head",(-5.4,24,4.2),(10.8,9.4,1.4),"plate","d9dcd6",on={"back":[lines(B,(.2,.8),lit=True)]}); k.box("head",(-5.6,23.2,-5.8),(11.2,1.2,11.6),"metal","aab0b2"); k.pair("head",(5.3,27.6,-1.8),(1.4,3.4,3.6),"metal","55595c",on={"right":ring(B,r=.36,lit=True)}); [k.pair("head",(3.6,33.4,-6.2),(1.6,1.6,2.4),"metal","33373a",on={"front":rows("WW/WW",{"W":"eaf6ff"},k=2)})]; return k
@st
def redforesthelm_h():
    k=Kit("h_redforest"); mask(k,"4a3524","a85a20","6b6450",dark="3a3026",tube=False); hood(k,"camo",("6e3a22","8a4c28","46301f","2f2a1c")); k.box("head",(-5.6,22.4,-5.0),(11.2,1.9,10.6),"fur","5a4634"); k.box("head",(-5.6,30.2,-6.0),(11.2,1.2,11.6),"leather","33200f",skip=("top","bottom")); [k.pair("head",(5.2,31.0+i*.0,-3.0+i*2.2),(.6,2.0,.9),"bone","e2d6b4",taper=(.2,.3),rot=(("z",180),)) for i in range(3)]; k.pair("head",(2.6,33.0,-2.0),(1.3,4.6,1.3),"bone","a8977a",rot=(("z",-26),),taper=(.7,.7)); k.pair("head",(4.7,36.6,-2.0),(1.0,3.6,1.0),"bone","b7a684",rot=(("z",14),),taper=(.2,.2)); k.pair("head",(4.4,36.0,-3.6),(.8,.8,2.4),"bone","b7a684",taper=(1,1)); return k
@st
def obeliskhelm_h():
    P="c070ff"; k=Kit("h_obelisk"); k.box("head",(-4,24,-4),(8,8,8),"plate","262230",infl=.8); k.box("head",(-3.0,24.0,-6.2),(6.0,9.4,2.0),"plate","1a1722",taper=(.62,.7),on={"front":lines("d6b25a",xs=(.04,.96))}); k.box("head",(-.75,24.6,-6.6),(1.5,8.6,.7),"glow",P,taper=(.6,1)); k.pair("head",(1.7,27.4,-5.8),(2.9,1.1,.9),"glow",P,rot=(("z",-14),)); k.pair("head",(4.5,24.6,-3.4),(1.4,8.0,6.4),"plate","342e42",taper=(.6,.8),on={"right":lines("d6b25a",(.05,.95))}); dome(k,"plate","342e42",7.2,1.6)
    for x,z,h,w,r in((0,-2.6,7.0,1.7,0),(2.5,-1.8,5.0,1.4,-16),(-2.5,-1.8,5.0,1.4,16),(4.4,-.4,3.4,1.2,-30),(-4.4,-.4,3.4,1.2,30)): cryst(k,"head",x,32.6,z,h,w,c="8a3fe0",rz=r,rx=8)
    k.box("head",(-4.9,31.6,-5.2),(9.8,.8,10.2),"metal","d6b25a",skip=("top","bottom")); return k
SUITS=[n for n in S if n.endswith("_s")]; HELMS=[n for n in S if n.endswith("_h")]
def icon(k,helm):
    q=lambda b:pic([k],-28 if not helm else -32,10 if not helm else 8,192,192,bg=b,body=False,ss=2)
    a,b=q((0,0,0)).astype(int),q((255,255,255)).astype(int); m=np.abs(a-b).max(2)<200; im=np.dstack([np.clip(q((60,64,70))*1.18+8,0,255),m*255]).astype(np.uint8); i=Image.fromarray(im,"RGBA"); i=i.crop(i.getbbox()); s=max(i.size); o=Image.new("RGBA",(s,s)); o.paste(i,((s-i.width)//2,(s-i.height)//2)); o=np.array(o.resize((64,64),Image.LANCZOS)); o[...,3]=np.where(o[...,3]>100,255,0)
    Image.fromarray(o).save(A+"/textures/item/suit_%s.png"%k.key)
    for d,t in(("items",{"model":{"type":"minecraft:model","model":"monolith_f35b:item/suit_"+k.key}}),("models/item",{"parent":"minecraft:item/generated","textures":{"layer0":"monolith_f35b:item/suit_"+k.key}})): json.dump(t,open(A+"/%s/suit_%s.json"%(d,k.key),"w"))
MATCH=dict(cloth_s=None,leather_s=None,iron_s="kaska_h",steel_s="steelhelm_h",tanker_s="tankerhelm_h",assault_s="assaulthelm_h",reb_s="rebhelm_h",delta1_s=None,delta2_s="kaska_h",ops1_s=None,ops3_s="opshelm_h",reaper_s="reaperhelm_h",gost_gold_s="gostgoldhelm_h",gost_black_s="gostblackhelm_h",monolith_s="monolithhelm_h",sarcophagus_s="sarcophagushelm_h",polyn_s="polynhelm_h",cherenkov_s="cherenkovhelm_h",redforest_s="redforesthelm_h",obelisk_s="obeliskhelm_h")
if __name__=="__main__":
    B={}; todo=[a for a in sys.argv[1:] if a in S] or list(S)
    for n in todo: B[n]=S[n]().write()
    if "noicon" not in sys.argv: [icon(k,n.endswith("_h")) for n,k in B.items()]
    if "sheet" in sys.argv:
        R=[]
        for n in [t for t in todo if t.endswith("_s")]:
            h=MATCH.get(n); ks=[B[n]]+([B.get(h) or S[h]().write()] if h else []); w=dict(armR=-16,armL=12,thighR=14,thighL=-18,shinL=16)
            R.append(np.concatenate([pic(ks,-28,10,330,470,pose=w),pic(ks,152,10,330,470,pose=w)],1))
        for n in ([] if any(t.endswith("_s") for t in todo) else todo): R.append(np.concatenate([pic([B[n]],-30,8,330,330,parts=("head",)),pic([B[n]],150,14,330,330,parts=("head",))],1))
        c=3; [R.append(np.zeros_like(R[0])) for _ in range(-len(R)%c)]; Image.fromarray(np.concatenate([np.concatenate(R[i:i+c],1) for i in range(0,len(R),c)])).save("/tmp/suits.png")
