# -*- coding: utf-8 -*-
"""Accessories: every one a small mesh of its own, grey where the player picks the colour. python3 gen_style.py [keys] [sheet]"""
import sys, suitkit
from suitkit import *
for j in list(JOINT): JOINT[j+"Tint"]=JOINT[j]
JOINT.update(spin=(0,34.5,0),spinTint=(0,34.5,0),wingR=(1.5,20,2.6),wingL=(-1.5,20,2.6),wingRTint=(1.5,20,2.6),wingLTint=(-1.5,20,2.6),keyTurn=(0,18,2),pal=(0,0,0),palTint=(0,0,0),rotorA=(-3,1.6,0),rotorB=(3,1.6,0),flapR=(.8,2,0),flapL=(-.8,2,0))
S={}
def acc(f): S[f.__name__.strip("_")]=f; return f
W="e6e6e2"; G1="cfcfca"; DK="17191b"; GOLD="d9a93a"; STEEL="9aa2a8"
def T(p): return p+("R" if p in("arm","thigh","shin") else "")+"Tint"
# ================================================================= head
@acc
def cap(k):
    k.box(T("head"),(-4.6,28.8,-4.6),(9.2,4.2,9.2),"cloth",W); k.box(T("head"),(-3.6,32.6,-3.6),(7.2,.8,7.2),"cloth",W); k.box(T("head"),(-3.9,28.8,-8.2),(7.8,.6,4),"cloth",G1); k.box("head",(-.5,33.2,-.5),(1,.5,1),"poly",DK); k.box("head",(-1.4,30.2,-5.0),(2.8,1.8,.5),"poly","2b2e31",on={"front":area(.2,.25,.8,.75,"6fb4d0")}); k.box(T("head"),(-2.2,29.2,4.3),(4.4,1,.6),"strap",G1)
@acc
def beret(k):
    k.box("head",(-4.6,28.9,-4.6),(9.2,1.1,9.2),"leather","1d1c1b"); k.box(T("head"),(-5,29.8,-5),(10.4,2.2,10.2),"cloth",W); k.box(T("head"),(-3.8,31.8,-3.8),(9.8,1.1,8.2),"cloth",W); k.box(T("head"),(4.8,29.4,-3.6),(1.4,2.6,7),"cloth",G1); k.box("head",(-3.4,30.2,-5.5),(1.8,1.8,.6),"metal",GOLD,on={"front":area(.3,.3,.7,.7,"b02a22")})
@acc
def peaked(k):
    """An officer's cap: a band round the head, a crown that is wider than the band and stands up in front, a short black peak, a cockade."""
    k.box(T("head"),(-4.55,29.6,-4.55),(9.1,2.9,9.1),"cloth",W); k.box("head",(-4.9,30.4,-4.9),(9.8,.8,9.8),"cloth","b02a22")
    k.box(T("head"),(-5.7,32.5,-6),(11.4,1.3,11.6),"cloth",W); k.box(T("head"),(-5.1,33.8,-6.2),(10.2,1.1,6.4),"cloth",W); k.box(T("head"),(-4,34.9,-6.1),(8,.7,3.6),"cloth",G1)
    k.box("head",(-4.1,29.2,-8.6),(8.2,.55,4.1),"poly",DK); k.box("head",(-.9,32.9,-6.5),(1.8,1.9,.5),"metal",GOLD,on={"front":area(.25,.25,.75,.75,"b02a22")})
@acc
def ushanka(k):
    k.box("head",(-4.8,30.6,-4.8),(9.6,3.4,9.6),"cloth","4a4f3a"); k.box("head",(-4,33.8,-4),(8,.8,8),"cloth","4a4f3a"); k.box(T("head"),(-4.9,28.6,-5.6),(9.8,3.2,1.2),"grass_",W); k.pair(T("head"),(4.6,25.2,-2.6),(1.2,6.4,5.2),"grass_",W); k.box(T("head"),(-4.9,27.4,4.5),(9.8,4.2,1.2),"grass_",W)
    k.box("head",(-.8,29.4,-6.1),(1.6,1.6,.6),"metal","b02a22",on={"front":area(.33,.33,.67,.67,GOLD)})
@acc
def boonie(k):
    k.box(T("head"),(-4.6,29.4,-4.6),(9.2,3.6,9.2),"cloth",W); k.box(T("head"),(-3.8,32.8,-3.8),(7.6,.7,7.6),"cloth",G1); k.box(T("head"),(-7.2,28.8,-7.2),(14.4,.7,14.4),"cloth",W); k.box("head",(-4.8,29.4,-4.8),(9.6,.9,9.6),"strap","3b3d33")
@acc
def bandana(k):
    k.box(T("head"),(-4.6,28.4,-4.6),(9.2,4.2,9.2),"cloth",W,on={"front":holes(3,6,0,.2,.8),"right":holes(3,6,0,.2,.8),"left":holes(3,6,0,.2,.8)}); k.box(T("head"),(-3.8,32.4,-3.8),(7.6,.5,7.6),"cloth",W); k.box(T("head"),(-1.1,28.4,4.4),(2.2,1.6,1.2),"cloth",G1); k.box(T("head"),(-1.6,24.8,4.9),(1.2,4,.6),"cloth",G1); k.box(T("head"),(.4,25.8,4.9),(1.2,3,.6),"cloth",W)
def cups(k,mat,c,part="head"): k.pair(part,(4.4,25.6,-1.9),(1.7,4,3.8),mat,c)
@acc
def headset(k):
    k.box("head",(-4.7,31.9,-.7),(9.4,.8,1.4),"poly",DK); k.pair("head",(4.3,28.8,-.6),(.7,3.4,1.2),"poly",DK); cups(k,"poly",W,T("head")); k.pair("head",(5.9,26.6,-1),(.6,2,2),"poly","25282a"); k.box("head",(-5.6,25.6,-4.6),(.6,.6,3.4),"rubber",DK); k.box("head",(-4.8,25.2,-5.4),(2.8,.9,.9),"rubber",DK); k.box("head",(5.2,29.4,.2),(.5,5.2,.5),"rubber",DK)
@acc
def phones(k):
    k.box(T("head"),(-5,32.2,-1.1),(10,1.1,2.2),"poly",W); k.pair(T("head"),(4.5,28.8,-1),(.9,3.8,2),"poly",W); k.pair("head",(4.2,25.4,-2.4),(1,4.6,4.8),"rubber","202326"); k.pair(T("head"),(5,25.6,-2.1),(1.4,4.2,4.2),"poly",W); k.pair(T("head"),(6.2,26.7,-1),(.4,2,2),"led",W,solid=False)
@acc
def santa(k):
    k.box("head",(-4.9,28.8,-4.9),(9.8,1.9,9.8),"grass_","f2f2ee"); k.box(T("head"),(-4.4,30.6,-4.4),(8.8,2.3,8.8),"cloth",W); k.box(T("head"),(-3.2,32.8,-3.2),(7,2,6.4),"cloth",W); k.box(T("head"),(-1.4,34.6,-2),(5.2,1.8,4),"cloth",W); k.box(T("head"),(1.6,35.2,-1.4),(4,1.4,2.8),"cloth",G1); k.box("head",(5,33.8,-1.2),(2.4,2.4,2.4),"grass_","f6f6f2")
@acc
def tophat(k):
    k.box("head",(-6.2,29.6,-6.2),(12.4,.7,12.4),"cloth","1b1c1f"); k.box("head",(-4.6,30.2,-4.6),(9.2,7.4,9.2),"cloth","1b1c1f"); k.box(T("head"),(-4.8,30.2,-4.8),(9.6,1.6,9.6),"strap",W)
@acc
def cowboy(k):
    k.box(T("head"),(-6.4,29.4,-7),(12.8,.7,14),"leather",W); k.pair(T("head"),(5.8,30,-5.4),(1.2,1.3,10.8),"leather",G1); k.box(T("head"),(-4.6,30,-4.6),(9.2,4,9.2),"leather",W); k.pair(T("head"),(1.2,33.8,-4.2),(3,1,8.4),"leather",W); k.box("head",(-4.8,30.1,-4.8),(9.6,1,9.6),"strap","2c211a"); k.box("head",(-.8,30,-5.3),(1.6,1.3,.5),"metal",GOLD)
@acc
def crown(k):
    k.box("head",(-4.8,30.4,-4.8),(9.6,1.8,9.6),"metal",GOLD); k.box("head",(-4.2,31.6,-4.2),(8.4,1.4,8.4),"cloth","7a1f2c")
    for a in(-4.8,-1,2.8):
        for z in(-4.8,3.8): k.box("head",(a,32,z),(2,1.8,1),"metal",GOLD); k.box("head",(a+.5,33.6,z),(1,1.4,1),"metal","f0c85a")
    for z in(-1,): k.pair("head",(3.8,32,z),(1,1.8,2),"metal",GOLD); k.pair("head",(3.8,33.6,z+.5),(1,1.4,1),"metal","f0c85a")
    k.box("head",(-1,30.8,-5.3),(2,1,.6),"led","e8483c",solid=False); k.pair("head",(2.6,30.8,-5.3),(1,1,.6),"led","4ca8f0",solid=False); k.pair("head",(4.7,30.8,-1),(.6,1,2),"led","58d088",solid=False); k.box("head",(-1,30.8,4.7),(2,1,.6),"led","e8483c",solid=False)
@acc
def propeller(k):
    k.box(T("head"),(-4.6,29.2,-4.6),(9.2,3.6,9.2),"cloth",W,on={"front":area(.5,0,1,1,"9a9a96",k=.55),"back":area(.5,0,1,1,"9a9a96",k=.55)}); k.box(T("head"),(-3.6,32.6,-3.6),(7.2,.8,7.2),"cloth",G1); k.box("head",(-3.4,29.2,-7.2),(6.8,.6,3),"cloth","f0c94a"); k.box("head",(-.4,33.2,-.4),(.8,1.6,.8),"metal",STEEL)
    k.box("spin",(-5,34.4,-.7),(4.6,.5,1.4),"poly","e8483c"); k.box("spin",(.4,34.4,-.7),(4.6,.5,1.4),"poly","4ca8f0"); k.box("spin",(-.6,34.2,-.6),(1.2,1,1.2),"poly","f0c94a")
@acc
def horns(k):
    for x,y,z,w,h in((2.4,31.6,-3.6,1.8,1.8),(3.2,33,-4,1.6,1.8),(3.9,34.4,-3.8,1.2,1.6),(4.1,35.6,-3.2,.8,1.4)): k.pair(T("head"),(x,y,z),(w,h,w),"leather",W)
    k.pair("head",(2.2,31.4,-3.8),(2.2,.7,2.2),"leather","2a1a18")
@acc
def ears(k):
    k.box("head",(-4.6,31.9,-1),(9.2,.6,1),"poly",DK)
    for x,y,w,h in((1.8,32.2,3,1.4),(2.3,33.4,2.2,1.2),(2.8,34.4,1.2,1)): k.pair(T("head"),(x,y,-1),(w,h,1.4),"grass_",W)
    k.pair("head",(2.6,32.5,-1.3),(1.4,1.6,.5),"cloth","e8a0a8")
@acc
def halo(k):
    for a,b in(((-4.5,36,-4.5),(9,.7,1.1)),((-4.5,36,3.4),(9,.7,1.1)),((-4.5,36,-3.6),(1.1,.7,7.2)),((3.4,36,-3.6),(1.1,.7,7.2))): k.box(T("head"),a,b,"led",W,solid=False)
@acc
def hardhat(k):
    k.box(T("head"),(-4.7,29.4,-4.7),(9.4,3.4,9.4),"hard",W); k.box(T("head"),(-3.7,32.6,-3.7),(7.4,.9,7.4),"hard",W); k.box(T("head"),(-1,33,-4.4),(2,1,8.8),"hard",W); k.box(T("head"),(-5.1,29,-6.2),(10.2,.7,11.4),"hard",W); k.box("head",(-1.4,30.4,-5.9),(2.8,2,1.4),"poly","25282a",on={"front":area(.2,.15,.8,.85,"fff2c0",True)})
@acc
def mohawk(k):
    for z,h in((-4.4,2.4),(-2.6,3.4),(-.8,3.8),(1,3.4),(2.8,2.4)): k.box(T("head"),(-.8,31.8,z),(1.6,h,1.7),"grass_",W)
# ================================================================= face
@acc
def aviator(k):
    k.pair("head",(.5,26.9,-4.9),(3.3,2.2,.6),"lens","2c3a34"); k.box("head",(-3.9,29,-5),(7.8,.5,.6),"metal",GOLD); k.pair("head",(3.8,28.6,-4.6),(.7,.5,4.8),"metal",GOLD)
@acc
def visor(k):
    k.box("head",(-4.7,27,-5.4),(9.4,2.4,1.6),"poly",DK); k.box(T("head"),(-4.2,27.6,-5.7),(8.4,1.1,.6),"led",W,solid=False); k.pair("head",(4.2,27.2,-4),(.9,2,5),"poly","24272a"); k.pair(T("head"),(4.9,27.9,-2.4),(.4,.6,1.6),"led",W,solid=False)
@acc
def ski(k): k.box("head",(-4.4,26.4,-5.8),(8.8,3.4,1.8),"rubber",DK); k.box(T("head"),(-3.9,26.8,-6.6),(7.8,2.6,.7),"lens",W); k.box("head",(-4.7,27.6,-4.6),(9.4,1.2,9.3),"strap","2c2f31")
@acc
def balaclava(k): k.box(T("head"),(-4.5,23.9,-4.5),(9,3.1,9),"cloth",W); k.box(T("head"),(-4.5,29.4,-4.5),(9,3.1,9),"cloth",W); k.pair(T("head"),(3.6,26.8,-4.5),(.9,2.8,9),"cloth",W); k.box(T("head"),(-4,26.8,3.8),(8,2.8,.7),"cloth",W); k.box(T("head"),(-.7,26.8,-4.6),(1.4,1,.6),"cloth",G1)
@acc
def shemagh(k):
    on={q:holes(4,8,0,.15,.85) for q in("front","right","left","back")}; k.box(T("head"),(-4.8,23.4,-5),(9.6,3.6,10),"cloth",W,on=on); k.box(T("torso"),(-3.6,20.4,-3.2),(7.2,3.6,1.4),"cloth",W,on=on); k.box(T("torso"),(-2.2,18.4,-3),(4.4,2.2,1),"cloth",G1); k.box(T("torso"),(-4.6,22.4,-3),(9.2,2,6),"cloth",W)
@acc
def gp5(k):
    k.box(T("head"),(-4.6,23.8,-4.6),(9.2,9,9.2),"rubber",W); k.pair("head",(.8,27,-5.2),(2.6,2.6,.9),"rubber",DK); k.pair("head",(1.2,27.4,-5.5),(1.8,1.8,.6),"lens","5a6a64"); k.box("head",(-1.6,23.6,-6.4),(3.2,2.8,2),"poly","3a4034"); k.box("head",(-2,22.8,-8.4),(4,3.6,2.4),"hard","4e5540",on={"front":holes(2,3,0,.3,.7)})
def skullface(s,a,g):
    h,w=a.shape[:2]; P=["................",".######..######.",".######..######.",".#####....#####.","..###......###..",".......##.......","......####......","................","..#.#.#..#.#.#..","..#.#.#..#.#.#..","................"]
    for j,q in enumerate(P):
        for i,c in enumerate(q):
            y,x=int((j+.5)/len(P)*h),int((i+.5)/16*w)
            if c=="#": a[y,x]=(20,20,22)
    if w>=16:
        yy=(np.arange(h)+.5)/h*len(P); xx=(np.arange(w)+.5)/w*16
        for y in range(h):
            for x in range(w):
                if P[min(len(P)-1,int(yy[y]))][min(15,int(xx[x]))]=="#": a[y,x]=(20,20,22)
@acc
def skull(k): k.box(T("head"),(-4.5,24.4,-5.2),(9,6.6,1.6),"hard",W,on={"front":skullface}); k.box(T("head"),(-3.6,23.4,-5),(7.2,1.2,1.4),"hard",G1); k.box("head",(-4.9,28,-3.6),(9.8,.9,8.3),"strap",DK)
@acc
def cigar(k): k.box("head",(-3,25.2,-7.6),(.9,.9,3.4),"leather","5a3a22"); k.box("head",(-3,25.2,-8.2),(.9,.9,.8),"led","ff7a2a",solid=False); k.box("head",(-3.1,25.1,-5.6),(1.1,1.1,.6),"metal",GOLD)
@acc
def beard(k): k.box(T("head"),(-3.6,22,-4.9),(7.2,2.8,1.4),"grass_",W); k.box(T("head"),(-2.4,20.2,-4.8),(4.8,2,1.2),"grass_",G1); k.pair(T("head"),(3.6,23.4,-4.7),(.9,4.2,2.2),"grass_",W); k.pair(T("head"),(2.4,24.6,-4.7),(1.4,1.2,.8),"grass_",W); k.box(T("head"),(-2.4,26,-5),(4.8,.8,.8),"grass_",G1)
@acc
def moustache(k): k.box(T("head"),(-2.6,25.5,-5),(5.2,1.1,.9),"grass_",W); k.pair(T("head"),(2.4,25.1,-4.9),(1.2,1,.8),"grass_",W); k.pair(T("head"),(3.3,25.7,-4.8),(.7,1,.7),"grass_",W)
@acc
def patch(k): k.box("head",(.6,26.8,-4.9),(3,2.6,.7),"leather","1d1a18"); k.box("head",(-4.6,29,-4.7),(9.2,.6,9.3),"strap","1d1a18")
@acc
def clown(k): k.box("head",(-1,26,-6),(2,2,1.8),"poly","d8342c")
# ================================================================= neck
@acc
def scarf(k): k.box(T("torso"),(-4.7,22.4,-3.2),(9.4,2.2,6.4),"quilt",W); k.box(T("torso"),(1.2,15.6,-3.4),(2.2,7,.9),"quilt",W); k.box(T("torso"),(1.2,14.8,-3.3),(2.2,.9,.6),"grass_",G1); k.box(T("torso"),(-1.4,17.6,2.5),(2.2,5.2,.9),"quilt",G1)
@acc
def tags(k): k.pair("torso",(1.4,20.6,-2.6),(.5,3.2,.5),"metal",STEEL); k.box("torso",(-1.4,20.4,-2.6),(2.8,.5,.5),"metal",STEEL); k.box("torso",(-1.3,17.8,-2.8),(1.4,2.6,.5),"metal","c4cace",on={"front":area(.2,.3,.8,.7,"5a6066")}); k.box("torso",(.1,17.3,-2.6),(1.4,2.6,.5),"metal","aab2b8",on={"front":area(.2,.3,.8,.7,"5a6066")})
@acc
def chain(k): 
    for i,y in enumerate((22.6,21.5,20.4,19.3)): k.pair("torso",(2.6-i*.6,y,-2.9),(1.1,1.1,.8),"metal",GOLD)
    k.box("torso",(-.9,18.4,-2.9),(1.8,1.1,.8),"metal",GOLD); k.box("torso",(-1.4,15.6,-3),(2.8,2.8,.7),"metal",GOLD,on={"front":text("М",1,"5a3c10")})
@acc
def tie(k): k.box(T("torso"),(-.9,22.2,-2.9),(1.8,1.3,.9),"cloth",G1); k.box(T("torso"),(-1,14.2,-2.7),(2,8,.5),"cloth",W,on={"front":seam([.1*i for i in range(1,10)],k=.8)}); k.box("torso",(-1.3,18,-2.9),(2.6,.5,.5),"metal",GOLD)
@acc
def bowtie(k): k.pair(T("torso"),(.5,21.6,-3.1),(1.9,2,.9),"cloth",W); k.box(T("torso"),(-.6,22,-3.3),(1.2,1.2,1),"cloth",G1)
# ================================================================= chest
@acc
def medals(k):
    C=["c8342c","3a6fd0","4f9a4a","e88a2e","8a4fc8","e4e4dc"]
    for i in range(3): k.box("torso",(-3.5+i*1.3,20.4,-2.6),(1.2,1.4,.5),"cloth",C[i]); k.box("torso",(-3.5+i*1.3,19,-2.7),(1.2,1.4,.6),"metal",GOLD if i%2==0 else "c4cace")
    for i in range(6): k.box("torso",(.6+i%3*1.1,20.9-i//3*.8,-2.6),(1,.7,.5),"cloth",C[(i*2+i//3)%6])
@acc
def star(k):
    for p,z in(((-2.9,18.6,-2.8),(2.8,1,.6)),((-2,17.6,-2.8),(1,3,.6)),((-2.5,18.1,-2.9),(2,2,.6))): k.box("torso",p,z,"metal",GOLD)
    k.box("torso",(-2,18.6,-3.2),(1,1,.5),"led","e8483c",solid=False)
@acc
def gopro(k): k.pair("torso",(2.2,12.4,-2.6),(1,11.4,.5),"strap",DK); k.box("torso",(-1.6,17.2,-3.8),(3.2,2.8,1.6),"poly","25282a"); k.box("torso",(-1.1,17.6,-4.3),(1.7,1.7,.7),"lens","2a4a6a"); k.box("torso",(.9,19.1,-4),(.5,.5,.5),"led","ff4a3a",solid=False)
@acc
def handset(k): radio_(k,2.0,17.2,-3.8)
def radio_(k,x,y,z): k.box("torso",(x,y,z),(1.9,3.4,1.7),"poly","25282a",on={"front":[area(.15,.1,.85,.35,"7fd7a0",True),slots(4,.5,.85)]}); k.box("torso",(x+.2,y+3.2,z+.6),(.5,4.4,.5),"rubber",DK); k.box("torso",(x-.2,y-.3,z-.2),(2.3,1.4,2.1),"pouch","4a5038")
@acc
def reactor(k): k.box("torso",(-1.8,17.6,-2.9),(3.6,3.6,1),"metal","5a6066"); k.box(T("torso"),(-1.2,18.2,-3.3),(2.4,2.4,.8),"led",W,solid=False); k.box("torso",(-.4,17.8,-3.5),(.8,3.2,.6),"metal","3a4044"); k.box("torso",(-1.6,19,-3.5),(3.2,.8,.6),"metal","3a4044")
# ================================================================= back
@acc
def guitar(k):
    k.box(T("torso"),(-3.4,11.4,2.6),(6.2,5,1.6),"leather",W); k.box(T("torso"),(-2.7,15.8,2.6),(4.8,3.6,1.6),"leather",W); k.box("torso",(-1.1,13.6,4),(1.6,1.6,.5),"poly","1a1512"); k.box("torso",(-1.5,12.2,4),(2.4,.7,.5),"poly","2a1c14"); k.box("torso",(-.9,19.2,2.9),(1.2,9.4,1),"leather","3a2618",on={"back":seam([.1*i for i in range(1,10)],k=1.5)}); k.box("torso",(-1.2,28.4,2.9),(1.8,2.8,.9),"leather","241710"); k.pair("torso",(.3,28.9,3.1),(.9,.5,.5),"metal",STEEL); k.box("torso",(-4.4,14.6,-2.7),(8.8,1,.5),"strap",DK)
@acc
def katana(k):
    k.box("torso",(-.7,9.4,2.7),(1.4,14.6,1.2),"poly","15171a",on={"back":area(0,.9,1,1,GOLD)}); k.box("torso",(-1.5,23.8,2.3),(3,.7,2),"metal",GOLD); k.box(T("torso"),(-.6,24.4,2.8),(1.2,5.6,1),"cloth",W,on={"back":seam([.1*i for i in range(1,10)],k=.4)}); k.box("torso",(-.7,29.8,2.7),(1.4,.8,1.2),"metal",GOLD); k.box("torso",(-4.4,16.4,-2.7),(8.8,1,.5),"strap","2a1c18")
@acc
def flagpole(k): k.box("torso",(-1,12,2.4),(2,3.4,2.6),"leather","3a2a1c"); k.box("torso",(-.5,13,4),(1,27,1),"metal",STEEL); k.box("torso",(-1,39.6,3.5),(2,2,2),"metal",GOLD); k.pair("torso",(2.4,12.4,2.3),(1,11.4,.5),"strap",DK)
@acc
def shovel(k): k.box("torso",(-.5,14,2.8),(1,11.6,1),"leather","7a5432"); k.box("torso",(-1.6,25.4,2.9),(3.2,.9,.8),"leather","5a3c22"); k.box("torso",(-2.2,9.4,2.6),(4.4,5,1),"metal","6a7276",on={"back":area(.4,0,.6,.6,"8a9296")}); k.box("torso",(-1.3,8.4,2.6),(2.6,1.2,1),"metal","6a7276")
@acc
def teddy(k):
    c="9a6a3e"; k.box(T("torso"),(-2.2,13.4,2.6),(4.4,4.6,3),"grass_",W); k.box(T("torso"),(-2,17.8,2.7),(4,3.6,3.2),"grass_",W); k.pair(T("torso"),(1.3,21,3.2),(1.4,1.3,1),"grass_",G1); k.box(T("torso"),(-1,18.2,5.6),(2,1.5,.9),"grass_",G1); k.box("torso",(-.4,19.1,6.2),(.8,.6,.5),"poly",DK); k.pair("torso",(.7,19.8,5.6),(.6,.6,.5),"poly",DK); k.pair(T("torso"),(2,14.8,3.2),(1.2,2.6,1.6),"grass_",G1); k.pair(T("torso"),(.6,12.6,4.4),(1.5,1.6,2),"grass_",G1); k.box("torso",(-1,17.2,5.4),(2,.9,.6),"cloth","c8342c")
@acc
def wings(k):
    k.box("torso",(-2.6,16.4,2.2),(5.2,5.6,1.6),"metal","3a4044"); k.box(T("torso"),(-.8,18,3.6),(1.6,1.6,.5),"led",W,solid=False)
    for s,n in((1,"wingR"),(-1,"wingL")):
        b=lambda t,x,y,z,w,h,d,m,c:k.box(t,(x if s>0 else -x-w,y,z),(w,h,d),m,c)
        b(n,1.4,20.2,2.8,6.4,1.2,1.2,"metal","4a5258"); b(n,7.2,21,2.8,5,1.1,1.2,"metal","4a5258")
        for i,(x,y,h) in enumerate(((2.4,14.4,6),(4.2,13,7.4),(6,12,8.6),(7.8,12.2,9),(9.6,13.4,8),(11.2,15.4,6.2))): b(n,x,y,3,1.5,h,.6,"metal","8a949a" if i%2 else "a4aeb4"); b(n+"Tint",x+.3,y,3.4,.8,1.2,.5,"led",W)
@acc
def jetpack(k):
    k.box("torso",(-3.6,14.6,2.4),(7.2,7.6,1.4),"hard","4a5258"); k.pair(T("torso"),(.7,13.2,3.4),(3,9.4,3),"hard",W); k.pair("torso",(1.1,22.4,3.8),(2.2,1.2,2.2),"hard","c8342c"); k.pair("torso",(1.1,11.8,3.8),(2.2,1.6,2.2),"metal","2a2e30"); k.pair("torso",(1.5,11.4,4.2),(1.4,.6,1.4),"led","ff9a3a",solid=False); k.pair("torso",(2.3,12.6,-2.7),(1,11,.5),"strap",DK); k.box("torso",(-.6,17,3.4),(1.2,3,1.2),"poly","c8b04a")
@acc
def windup(k): k.box("torso",(-1.2,16.8,2),(2.4,2.4,.8),"metal","7a5a22"); k.box("keyTurn",(-.4,17.6,2.6),(.8,.8,3.2),"metal",GOLD); k.pair("keyTurn",(.6,16.6,5.4),(3,2.8,1),"metal",GOLD,on={"back":cut(.3,.3,.7,.7),"front":cut(.3,.3,.7,.7)}); k.box("keyTurn",(-.8,17.2,5.4),(1.6,1.6,1),"metal",GOLD)
@acc
def antenna(k): k.box("torso",(-3.4,13.4,2.4),(6.8,8,3),"hard","4a5038",on={"back":[area(.1,.12,.5,.4,"2a2e24"),area(.6,.15,.9,.35,"7fd7a0",True),slots(5,.6,.85)]}); k.box("torso",(2.2,21.2,4.6),(.7,15,.7),"rubber",DK); k.box("torso",(2,21.2,4.4),(1.1,2.4,1.1),"metal","5a6066"); k.box("torso",(-2.6,21.2,3),(2.6,.9,1.2),"rubber",DK); k.pair("torso",(2.3,12.4,-2.7),(1,11.4,.5),"strap","3a3f30")
@acc
def turtle(k):
    k.box(T("torso"),(-4.2,12.6,2.2),(8.4,10.4,1.4),"hard",W); k.box(T("torso"),(-3.4,13.4,3.4),(6.8,8.8,1.6),"hard",W); k.box(T("torso"),(-2.2,14.8,4.8),(4.4,6,1),"hard",G1); k.box("torso",(-4.6,12.2,2),(9.2,11.2,.7),"leather","c8a868")
# ================================================================= arm
@acc
def watch(k): k.box("armL",(-8.3,13.4,-2.3),(4.6,1.3,4.6),"rubber",DK); k.box("armL",(-8.9,12.9,-1.2),(1,2.4,2.4),"metal","4a5054"); k.box(T("armL"),(-9.1,13.2,-.9),(.5,1.8,1.8),"led",W,solid=False)
@acc
def wristpda(k): k.box("armL",(-8.4,13,-2.4),(4.8,4.6,4.8),"rubber","202326"); k.box("armL",(-9.2,12.6,-2.2),(1.2,5.4,4.4),"poly","4a5038"); k.box("armL",(-9.5,13.4,-1.7),(.6,3.6,3.4),"poly","11191a",on={"left":[area(.08,.08,.92,.92,"1f4a3c",True),area(.15,.2,.5,.3,"58d8a0",True),area(.15,.42,.8,.5,"58d8a0",True),area(.15,.62,.65,.7,"58d8a0",True)]})
@acc
def gloves(k): k.pair(T("arm"),(3.6,11.6,-2.4),(4.8,3.8,4.8),"leather",W); k.pair("arm",(8.1,12.4,-1.7),(.6,1.2,3.4),"poly",DK); k.pair("arm",(3.6,15.2,-2.4),(4.8,.7,4.8),"strap","2a2c2e")
@acc
def bracelet(k): k.box("armR",(3.7,14,-2.3),(4.6,.6,4.6),"metal",GOLD); k.box(T("armR"),(3.7,15,-2.3),(4.6,.6,4.6),"led",W,solid=False); k.box("armR",(3.7,16,-2.3),(4.6,.6,4.6),"metal",GOLD)
# ================================================================= belt
def belt_(k): k.box("torso",(-4.3,11.7,-2.4),(8.6,1.2,4.8),"strap","2c2e2a"); k.box("torso",(-.9,11.6,-2.8),(1.8,1.4,.6),"metal",STEEL)
@acc
def flask(k): belt_(k); k.box("torso",(4,8.6,-1.2),(1.6,3.8,2.8),"cloth","4a5038"); k.box("torso",(4.3,12.2,-.4),(1,.8,1.2),"metal",STEEL)
@acc
def cassette(k): belt_(k); k.box(T("torso"),(-5.6,9.8,-1.8),(1.6,3,3.8),"poly",W,on={"left":[area(.12,.15,.88,.75,"23272a"),area(.25,.35,.4,.55,"e4e4dc"),area(.6,.35,.75,.55,"e4e4dc")]}); k.box("torso",(-5.4,12.6,-.6),(.5,8,.5),"rubber",DK)
@acc
def holster(k): belt_(k); k.box("thighR",(3.9,6.6,-1.4),(1.5,4.4,2.8),"leather","3a2a1c"); k.box("thighR",(4.1,10.6,-.4),(1.1,1.8,1.8),"poly",DK); k.box("thighR",(-.2,8.4,-2.3),(4.4,.8,4.6),"strap","2a1e14")
@acc
def lantern(k): belt_(k); k.box("torso",(-5.8,11.2,-1),(1.8,.6,2),"metal","5a5040"); k.box("torso",(-5.7,8.4,-.9),(1.6,2.9,1.8),"led","ffd27a",solid=False); k.box("torso",(-5.8,7.9,-1),(1.8,.6,2),"metal","5a5040"); k.box("torso",(-5.9,8.4,-.2),(2,2.9,.4),"metal","5a5040")
# ================================================================= companions: round their own middle
@acc
def minidrone(k):
    k.box(T("pal"),(-1.6,-.6,-1.8),(3.2,1.4,3.6),"poly",W); k.box("pal",(-.6,-.9,-2.4),(1.2,1.1,.9),"lens","2a4a6a"); k.box("pal",(-3.6,.4,-.4),(7.2,.6,.8),"poly","25282a"); k.pair("pal",(2.6,.4,-.5),(1,1.1,1),"poly",DK); k.box("rotorA",(-4.8,1.5,-.3),(3.6,.4,.7),"poly","8a949a"); k.box("rotorB",(1.2,1.5,-.3),(3.6,.4,.7),"poly","8a949a"); k.box("pal",(-1.2,.7,1.2),(.5,.4,.5),"led","ff4a3a",solid=False); k.box("pal",(.7,.7,1.2),(.5,.4,.5),"led","58d888",solid=False)
@acc
def crow(k):
    c="1c1e24"; k.box("pal",(-1.2,-1,-1.8),(2.4,2.4,4),"cloth",c); k.box("pal",(-1,.8,-2.8),(2,1.9,2),"cloth",c); k.box("pal",(-.4,1.2,-4),(.8,.7,1.4),"poly","4a4a46"); k.pair("pal",(.8,1.8,-2.6),(.5,.5,.5),"led","f0d060",solid=False); k.box("pal",(-.8,-.6,2),(1.6,.7,2),"cloth",c); k.pair("pal",(.3,-1.9,-.4),(.5,1,.5),"poly","4a4a46"); k.pair("flapR",(1,-.4,-1.2),(.7,1.6,3),"cloth","262932")
@acc
def orb(k): k.box("pal",(-1.7,-1.7,-1.7),(3.4,3.4,3.4),"metal","5a6468"); k.box("pal",(-1.2,-1.2,-2.2),(2.4,2.4,.8),"poly",DK); k.box(T("pal"),(-.7,-.7,-2.5),(1.4,1.4,.6),"led",W,solid=False); k.pair("pal",(1.6,-.8,-.8),(.8,1.6,1.6),"metal","8a949a"); k.box("pal",(-.3,1.6,-.3),(.6,1.6,.6),"metal","3a4044"); k.box(T("pal"),(-.4,3,-.4),(.8,.7,.8),"led",W,solid=False)
@acc
def kitten(k):
    k.box(T("pal"),(-1.1,-1,-1.8),(2.2,2.2,4),"grass_",W); k.box(T("pal"),(-1.4,.2,-3.6),(2.8,2.4,2.2),"grass_",W); k.pair(T("pal"),(.5,2.4,-3.2),(.9,1,.6),"grass_",G1); k.pair("pal",(.5,1.2,-3.9),(.6,.7,.5),"led","9af06a",solid=False); k.box("pal",(-.3,.8,-3.9),(.6,.5,.5),"cloth","e8a0a8"); k.box(T("pal"),(-.3,.4,2),(.7,2.8,.7),"grass_",G1); k.pair(T("pal"),(.4,-1.8,-1.4),(.8,1,.8),"grass_",G1)
@acc
def ufo(k): k.box("pal",(-2.6,-.4,-2.6),(5.2,.9,5.2),"metal","8a949a"); k.box("pal",(-1.7,-.9,-1.7),(3.4,.6,3.4),"metal","5a6468"); k.box(T("pal"),(-1.2,.4,-1.2),(2.4,1.5,2.4),"lens",W); [k.box(T("pal"),(x,-.3,z),(.6,.6,.6),"led",W,solid=False) for x,z in((-2.8,-.3),(2.2,-.3),(-.3,-2.8),(-.3,2.2))]
# fur and wool: soft single texels, standing on the grid
def grass_(s,c): return hx(c)*(1+.16*s.r.normal(0,1,s.X.shape)*.8+.12*s.nz(.7,.7,.7,33))[...,None]
MATS["grass_"]=grass_
def body(full=True): return suitkit.dummy(True)
def look(k,yaw=-30,pitch=6,W_=240,H_=240,parts=None,bg=(98,104,110),skin=True,ss=2):
    """A picture with the grey turned to a colour, as the game does it."""
    return pic([k],yaw,pitch,W_,H_,parts=parts,bg=bg,body=False,ss=ss)
def make(n):
    k=Kit("a_"+n); S[n](k); return k.write()
def tinted(k,rgb):
    """The same mesh with its grey parts multiplied: for pictures only."""
    c=object.__new__(Kit); c.key=k.key; img=k.img.copy(); T_=img.shape[0]; m=np.zeros((T_,T_),bool)
    for g,q in k.G.items():
        if "Tint" not in g: continue
        for f in q: u=k.U[np.array(f)-1]; x0,x1=int(u[:,0].min()*T_),int(math.ceil(u[:,0].max()*T_)); y0,y1=int((1-u[:,1].max())*T_),int(math.ceil((1-u[:,1].min())*T_)); m[y0:y1,x0:x1]=True
    img[...,:3]=np.where(m[...,None],img[...,:3]*np.array(rgb)/255.,img[...,:3]); c.V,c.U,c.N,c.G,c.img=k.V,k.U,k.N,k.G,img; return c
COL=dict(peaked=(28,30,33),cap=(200,52,44),beret=(58,111,208),ushanka=(150,120,86),boonie=(107,112,72),bandana=(200,52,44),headset=(107,112,72),phones=(63,181,196),santa=(200,52,44),tophat=(200,52,44),cowboy=(150,104,62),propeller=(240,201,74),horns=(120,40,36),ears=(60,60,66),halo=(255,226,130),hardhat=(240,201,74),mohawk=(79,200,90),visor=(255,60,60),ski=(232,138,46),balaclava=(38,40,42),shemagh=(200,180,138),gp5=(120,130,110),skull=(232,232,228),beard=(110,70,40),moustache=(60,40,30),scarf=(200,52,44),tie=(200,52,44),bowtie=(138,79,200),reactor=(120,220,255),guitar=(200,90,44),katana=(200,52,44),teddy=(170,115,70),wings=(90,200,255),jetpack=(232,232,228),turtle=(79,154,74),watch=(120,255,170),gloves=(60,60,62),bracelet=(120,220,255),cassette=(240,201,74),minidrone=(232,138,46),orb=(255,90,70),kitten=(232,138,46),ufo=(120,255,170))
HEADS="peaked cap beret ushanka boonie bandana headset phones santa tophat cowboy crown propeller horns ears halo hardhat mohawk aviator visor ski balaclava gp5 skull cigar beard moustache patch clown".split(); BACKS="guitar katana flagpole shovel teddy wings jetpack windup antenna turtle".split()
def icon(k,n):
    c=tinted(k,COL.get(n,(255,255,255))); yaw,pit=(150,8) if n in BACKS else (-32,10) if n not in("watch","wristpda","cassette","lantern") else (40,8)
    q=lambda b:pic([c],yaw,pit,192,192,bg=b,body=False,ss=2); a,b=q((0,0,0)).astype(int),q((255,255,255)).astype(int); m=np.abs(a-b).max(2)<200; im=np.dstack([np.clip(q((60,64,70)).astype(float)*1.25+8,0,255),m*255]).astype(np.uint8); i=Image.fromarray(im,"RGBA"); i=i.crop(i.getbbox()); s=int(max(i.size)*1.06); o=Image.new("RGBA",(s,s)); o.paste(i,((s-i.width)//2,(s-i.height)//2)); o=o.resize((48,48),Image.BOX); a=np.array(o); a[...,3]=np.where(a[...,3]>110,255,0); os.makedirs(A+"/textures/os/style",exist_ok=True); Image.fromarray(a).quantize(64,dither=Image.Dither.NONE).save(A+"/textures/os/style/%s.png"%n); return Image.fromarray(a)
if __name__=="__main__":
    todo=[a for a in sys.argv[1:] if a in S] or list(S); K={n:make(n) for n in todo}; I=[icon(K[n],n) for n in todo]
    if "sheet" in sys.argv:
        R=[]
        for n in todo:
            c=tinted(K[n],COL.get(n,(255,255,255)))
            if n in("minidrone","crow","orb","kitten","ufo"): a=pic([c],-30,12,220,250,body=False)
            else:
                d=suitkit.dummy(True); c.key="xru"; pr=("head",) if n in HEADS else None
                if pr: d.G={g:q for g,q in d.G.items() if g=="head"}
                suitkit_dummy=suitkit.dummy; suitkit.dummy=lambda full=False: d; a=np.concatenate([pic([c],-30,6,220,250),pic([c],150,6,220,250)],1); suitkit.dummy=suitkit_dummy
            if a.shape[1]<440: a=np.concatenate([a,np.full_like(a,98)],1)
            im=Image.fromarray(a); ImageDraw.Draw(im).text((4,4),n,fill=(255,255,255)); R.append(np.array(im))
        c=5; [R.append(np.full_like(R[0],98)) for _ in range(-len(R)%c)]; Image.fromarray(np.concatenate([np.concatenate(R[i:i+c],1) for i in range(0,len(R),c)])).save("/tmp/style.png")
        w=Image.new("RGB",(16*52,-(-len(I)//16)*52),(34,43,47)); [w.paste(i,(j%16*52+2,j//16*52+2),i) for j,i in enumerate(I)]; w.resize((w.width*2,w.height*2),Image.NEAREST).save("/tmp/style_icons.png")
