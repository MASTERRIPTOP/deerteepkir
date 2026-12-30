# -*- coding: utf-8 -*-
"""Backpacks with a body: every bag, flap, strap and buckle stands off the one under it. python3 gen_packs.py [keys] [noicon] [camo] [sheet FILE]
Same kit, same pixels as the armour (suitkit.py). z runs back from the wearer; "cape" is what lies on him, "torso" is what moves back over a vest."""
import sys
import gen_suits as G
from gen_suits import *
T="torso"
def pocket(k,x,y,z,w,h,d,c,strap="2c2e2a",flap=.36,buck="17181a",mat="fab",two=False,n=1):
    """A bag with a flap over it, a strap down the middle and a buckle."""
    f=max(1.,round(h*flap*2)/2); k.box(T,(x,y,z),(w,h-.5,d),mat,c,two=two); k.box(T,(x-.25,y+h-f,z-.1),(w+.5,f,d+.6),mat,c,infl=.02,two=two)
    for i in range(n):
        q=x+w*(i+.5)/n-.5; k.box(T,(q,y+.5,z+d),(1,h-f,.5),"strap",strap,two=two); k.box(T,(q-.25,y+h-f-.75,z+d+.25),(1.5,1,.75),"poly",buck,two=two)
def web(k,x,y,z,w,rows,c,step=1.5,part=T):                  # webbing: raised bands sewn down in loops
    for i in range(rows): k.box(part,(x,y+i*step,z),(w,.5,.5),"strap",c,on={"back":ticks()})
def ticks():
    def f(s,a,g): a[:,3::4]*=.55
    return f
def tie(k,x,z0,z1,y0,y1,c,buck="1b1c1d",two=True):          # a strap over the lid and down the back
    k.box(T,(x,y1,z0),(1,.5,z1-z0+.5),"strap",c,two=two); k.box(T,(x,y0,z1),(1,y1-y0+.5,.5),"strap",c,two=two); k.box(T,(x-.25,(y0+y1)/2+.5,z1+.25),(1.5,1.5,.75),"poly",buck,two=two)
def cinch(k,w,z0,z1,y,c,buck="1b1c1d"):                      # a strap round the sides
    k.pair(T,(w/2-.02,y,z0),(.5,1,z1-z0),"strap",c); k.pair(T,(w/2+.2,y-.25,(z0+z1)/2-.5),(.5,1.5,1.5),"poly",buck)
def harness(k,c,pad="2a2c28",belt=True):
    """What lies on the wearer: padded shoulder straps, the strap across the chest, the belt."""
    k.pair("cape",(1.25,23.6,-2.6),(2.0,.9,5.4),"strap",pad); k.pair("cape",(1.25,17.0,-2.9),(2.0,7.0,.8),"strap",pad); k.pair("cape",(1.75,17.0,-3.2),(1.0,6.4,.5),"strap",c); k.pair("cape",(1.5,18.2,-3.4),(1.5,1.0,.6),"poly","1b1c1d")
    k.pair("cape",(3.6,15.2,-2.4),(.6,1.0,5.0),"strap",c); k.box("cape",(-1.5,20.0,-3.3),(3.0,.6,.5),"strap",c); k.box("cape",(-.5,19.75,-3.5),(1.0,1.1,.5),"poly","1b1c1d")
    if belt: k.pair("cape",(3.7,11.6,-1.6),(.8,1.8,4.0),"strap",pad); k.box("cape",(-4.2,12.0,-2.55),(8.4,1.0,.5),"strap",c); k.box("cape",(-.75,11.75,-2.85),(1.5,1.5,.6),"poly","1b1c1d")
def loop(k,y,z,c="2c2e2a"): k.pair(T,(.75,y,z),(.5,1.25,1),"strap",c); k.box(T,(-1.25,y+1,z),(2.5,.5,1),"strap",c)
def mat_(k,x,y,z,r,c,mat="fab",band="2b2d29",n=2):          # something rolled up, with bands round it
    k.box(T,(-x,y-r,z-r),(2*x,2*r,2*r),mat,c); k.box(T,(-x-.01,y-r-.25,z-r+.5),(2*x+.02,2*r+.5,2*r-1),mat,c); k.box(T,(-x-.01,y-r+.5,z-r-.25),(2*x+.02,2*r-1,2*r+.5),mat,c)
    k.pair(T,(x-.02,y-r+.6,z-r+.6),(.25,2*r-1.2,2*r-1.2),mat,"24261f"); [k.box(T,(sx*x*.55-.5,y-r-.4,z-r-.4),(1,2*r+.8,2*r+.8),"strap",band) for sx in(-1,1)][:n]
def bottle(k,x,y,z,c="4a5540",cap="1d1f20",net="24261f"): k.box(T,(x,y,z),(2,5.5,2),"poly",c); k.box(T,(x+.5,y+5.5,z+.5),(1,1,1),"poly",cap); k.box(T,(x-.25,y-.25,z-.25),(2.5,3,2.5),"strap",net,on={"right":ticks(),"left":ticks(),"back":ticks()})
def hose(k,c="17181a"): k.box("cape",(3.0,23.9,-1.0),(.75,.75,4.0),"rubber",c); k.box("cape",(3.0,18.5,-3.45),(.75,5.75,.75),"rubber",c); k.box("cape",(2.9,17.6,-3.6),(1,1.2,1),"poly","2f5f8c")
def whip(k,x,y,z,n=3,h=4,c="121314"):                        # an antenna that thins out
    k.box(T,(x-.5,y,z-.5),(1.5,1.25,1.5),"metal","3c3f40"); [k.box(T,(x,y+1+i*h,z+i*.25),(.5,h+.01,.5),"rubber",c) for i in range(n)]
def coil(k,x,y,z,c="b0a070",dark="7f7250"):                   # rope, hung in a loop
    k.box(T,(x,y,z),(1,5,.75),"cloth",c); k.box(T,(x+2.5,y,z),(1,5,.75),"cloth",c); k.box(T,(x+.5,y-.5,z),(2.5,1,.75),"cloth",dark); k.box(T,(x+.5,y+4.5,z),(2.5,1,.75),"cloth",c); k.box(T,(x+1,y+1.5,z+.1),(1.5,2.5,.75),"cloth",dark)
def carab(k,x,y,z,c="8d9396"): k.box(T,(x,y,z),(.5,2,.5),"metal",c); k.box(T,(x+1,y,z),(.5,2,.5),"metal",c); k.box(T,(x,y+1.75,z),(1.5,.5,.5),"metal",c); k.box(T,(x,y-.25,z),(1.5,.5,.5),"metal","b0402c")
def led_(k,x,y,z,w,h,c): k.box(T,(x,y,z),(w,h,.5),"led",c,solid=False)
def spade(k,x,y,z,sheath="3a3d30"): k.box(T,(x,y,z),(1,9,1),"leather","7a5230"); k.box(T,(x-.5,y+8.5,z-.25),(2,1,1.5),"leather","5f3f25"); k.box(T,(x-1,y-3,z-.25),(3,4,1.25),"metal","565b52"); k.box(T,(x-1.25,y-3.25,z-.4),(3.5,2.5,1.5),"fab",sheath)
def cross(k,x,y,z,w=5,c="c8342c",bg="e6e4da"): k.box(T,(x-w/2,y-w/2,z),(w,w,.5),"cloth",bg); k.box(T,(x-w/2+.75,y-.75,z+.25),(w-1.5,1.5,.5),"cloth",c); k.box(T,(x-.75,y-w/2+.75,z+.26),(1.5,w-1.5,.5),"cloth",c)

def pack(n):
    k=Kit("p_"+n); C,P,_,_,S=ARMY.get(n,("3b3f38","454a41",0,0,"262825")); D_="262822"
    if n=="ru":                                             # a raid pack: wide, deep, a spade in its case, a mat under it
        harness(k,S); hose(k); k.box(T,(-4.75,12.5,2),(9.5,11,5.5),"fab",C); k.box(T,(-4.25,12,2.5),(8.5,1,4.5),"fab",C); k.box(T,(-5,22.5,1.75),(10,2.5,6.5),"fab",C); k.box(T,(-3.5,24.75,2.5),(7,1,4.5),"fab",C); loop(k,23.5,1.5)
        pocket(k,-3,13,7.5,6,5.5,2,C,S); pocket(k,-2.5,19,7.5,5,2.5,1.25,C,S,flap=.5); web(k,-3,14,9.75,6,2,"4c5238"); tie(k,3.25,2.5,8,14,24.6,S); k.pair(T,(4.5,13,2.75),(2,6.5,3.75),"fab",C); k.pair(T,(4.25,18.5,2.5),(2.5,1.5,4.25),"fab",C); cinch(k,9.5,2.5,7.5,21,S)
        mat_(k,5.5,10.4,5,1.5,"4a4d3a"); spade(k,-7.5,14.5,4.25); bottle(k,5,13.5,6.6); carab(k,3.4,17.2,8.6); k.box(T,(-2.25,21.9,8.25),(4.5,1.25,.5),"fab","2b2f25",on={"back":text("МОНОЛИТ",.8,"c0bda4",y=.3,bg="2b2f25")})
    if n=="us":                                             # a plastic frame, two great pouches, the sleeping gear slung below
        harness(k,S); hose(k); k.pair(T,(4.25,11,1.5),(1,13.5,1),"poly","8b7a55"); k.box(T,(-4.5,24,1.5),(9,1,1),"poly","8b7a55"); k.box(T,(-4.5,17.5,1.5),(9,1,1),"poly","8b7a55"); k.box(T,(-4.5,14,2.25),(9,9.5,5.5),"fab",C); k.box(T,(-4.75,22.5,2),(9.5,2.5,6.25),"fab",C); loop(k,24.5,2,"6b664d")
        k.box(T,(-5,9,2.5),(10,4.5,5.5),"fab",P); k.box(T,(-5.1,10.25,2.4),(10.2,1,5.7),"strap",S); tie(k,2.5,2.5,8,9.5,13.5,S); web(k,-3.5,15,7.75,7,5,"6b664d"); pocket(k,-3.25,14.5,8,6.5,5,2,C,S,n=2); pocket(k,-2.75,20.25,7.75,5.5,2.75,1.5,P,S,flap=.45)
        k.pair(T,(4.5,14,2.75),(2.5,7.5,4.25),"fab",C); k.pair(T,(4.25,20.5,2.5),(3,1.5,4.75),"fab",C); k.pair(T,(5.25,14.5,7),(1,6,.5),"strap",S); k.pair(T,(5,18.25,7),(1.5,1,1),"poly","1b1c1d"); tie(k,3.5,2.5,8.25,20.5,24.8,S); k.box(T,(-1.5,25,3.5),(3,.5,3),"led","9a4a2a",solid=False)
    if n=="ua":                                             # an assault pack, a jacket rolled on top, a mat along the side
        harness(k,S,belt=False); k.box(T,(-4.5,13,2),(9,10,5),"fab",C); k.box(T,(-4.75,21.5,1.75),(9.5,2,6),"fab",C); k.box(T,(-4,12.5,2.5),(8,1,4),"fab",P); loop(k,22.5,1.5); mat_(k,5,24.9,4.75,1.5,"67674b"); web(k,-3.75,18.75,7,7.5,2,"5a563f")
        pocket(k,-3.5,13.5,7,7,4.75,2,C,S,n=2); k.box(T,(-2.25,18.75,7.25),(4.5,2.25,.5),"cloth","22241c",on={"back":[area(.08,.12,.92,.50,"3f7fd0"),area(.08,.50,.92,.88,"f0c83c")]}); k.box(T,(4.5,12,3),(3,12,3),"rubber","5c6a4c"); k.box(T,(4.75,11.75,2.75),(2.5,12.5,3.5),"rubber","5c6a4c"); [k.box(T,(4.4,y,2.6),(3.3,1,3.8),"strap",S) for y in(14.5,20.5)]
        pocket(k,-6.5,13.5,3,2,5,3,P,S); tq(k,-4.4,18.6,7.1); tie(k,3.25,2.25,7.5,17.5,23.4,S); carab(k,-6.4,19,5)
    if n=="de":                                             # the big one of the Bundeswehr: side bags as large as others' packs, folding spade on the back
        harness(k,S); k.box(T,(-4.25,11.5,2),(8.5,12,5.5),"fab",C); k.box(T,(-4.75,23,1.5),(9.5,3,7),"fab",C); k.box(T,(-3.5,25.75,2.5),(7,1,5),"fab",C); loop(k,24,1.25); k.pair(T,(4,12,2.5),(3.25,8.5,4.75),"fab",C); k.pair(T,(3.75,19.5,2.25),(3.75,2,5.5),"fab",C); k.pair(T,(5,13,7),(1,7,.5),"strap",S); k.pair(T,(4.75,17.75,7),(1.5,1.5,1),"poly","1b1c1d")
        pocket(k,-2.75,12.25,7.5,5.5,5,2,C,S); k.box(T,(-.5,17.5,8),(1,5,1),"leather","6a4a2c"); k.box(T,(-1.5,17.25,7.75),(3,3,1.25),"fab","33382a"); k.box(T,(-1.25,21.75,7.9),(2.5,.75,1.25),"metal","4a4e50"); k.box(T,(-5.5,9.75,2.75),(11,2,4.5),"rubber","39402f"); [k.box(T,(x,9.5,2.5),(1,2.5,5),"strap",S) for x in(-3.5,2.5)]; tie(k,2.75,2,8.5,18.5,25.9,S)
        k.box(T,(-2.5,24,8.4),(5,1.25,.5),"cloth","1a1b1a",on={"back":[area(.02,.0,.98,.34,"141516"),area(.02,.34,.98,.67,"b8322a"),area(.02,.67,.98,1,"e6bc34")]})
    if n=="gb":                                             # the Bergen: tall, two rockets at the sides, a shock cord in zigzag
        harness(k,S); k.box(T,(-4,11.5,2),(8,13.5,5.5),"fab",C); k.box(T,(-4.5,24.5,1.5),(9,3,7),"fab",C); k.box(T,(-3,27.25,3),(6,.75,4),"fab",P); loop(k,25.5,1.25); k.pair(T,(3.75,12,2.25),(3.5,12,5),"fab",C); k.pair(T,(3.5,22.75,2),(4,2,5.75),"fab",C); k.pair(T,(4.75,13,7.25),(1.5,8,1),"fab",P); k.pair(T,(5,15,8),(1,1,.75),"poly","1b1c1d")
        pocket(k,-3,12,7.5,6,6,2.25,C,S,n=2); [k.box(T,(x,18.75+i*1.25,7.5),(3,.5,.5),"rubber","2a2c22") for i,x in enumerate((-3,0,-3,0))]; k.pair(T,(2.75,18.5,7.5),(.5,5,.75),"rubber","2a2c22"); tie(k,1.5,2,8.5,21,27.2,S); mat_(k,4.5,10,4.75,1.25,"5b5540"); k.box(T,(-1.5,18.75,7.9),(3,2.5,.75),"metal","6c716c"); carab(k,6.2,20.4,7.1)
    if n=="fr":                                             # a mountaineer's: a blue mat across the top, a signal panel, rope
        harness(k,S); hose(k); k.box(T,(-4.25,13.5,2),(8.5,10,5.5),"fab",C); k.box(T,(-3.75,11.5,2),(7.5,2.5,4.5),"fab",C); k.box(T,(-4.5,22.5,1.75),(9,2,6.5),"fab",C); loop(k,23.5,1.5); mat_(k,6,25.75,4.75,1.5,"4a5a62","rubber"); pocket(k,-3,12.75,7.25,6,5.25,2,C,S)
        k.pair(T,(4,13.5,2.5),(2.25,6,4),"fab",C); k.pair(T,(3.75,18.75,2.25),(2.75,1.5,4.75),"fab",C); k.box(T,(-3,19,7.5),(3.5,3,.75),"cloth","d86a2a"); k.box(T,(-3,19,7.6),(3.5,.75,.9),"cloth","9a4a1c"); coil(k,1,17.25,7.6); tie(k,3,2.25,8,18.5,24.4,S); cinch(k,8.5,2.5,7,20.75,S); k.pair(T,(2.25,10.75,3),(1,1.5,3.5),"strap",S)
        k.box(T,(-7.25,13,3.25),(1,10.5,1),"leather","a8743c"); k.box(T,(-7.5,22.75,1.75),(1.5,1,4),"metal","8a9094"); k.box(T,(-7.4,12.5,3.1),(1.3,1,1.3),"metal","8a9094")
    if n=="cn":                                             # the signaller's: a radio with its face to the back, two antennas, a handset on a coil
        harness(k,S); k.box(T,(-4,13,2),(8,9.5,4.5),"fab",C); k.box(T,(-4.25,12.5,2.25),(8.5,1.5,4),"fab",P); k.box(T,(-3.5,17.5,6),(7,6.5,2),"poly","2b2d27"); k.pair(T,(3.25,17.25,5.75),(.75,7,2.5),"metal","4a4d46"); k.box(T,(-3,21,7.75),(3.5,2.25,.5),"poly","101511",on={"back":area(.12,.22,.88,.78,"4fd08a",True)})
        k.box(T,(1,21,7.75),(2,2.25,.75),"poly","1b1c1a",on={"back":holes(2,3,.2,.2,.7)}); [k.box(T,(x,18.25,8),(1.25,1.25,.75),"metal","8c9290") for x in(-3,-1,1)]; led_(k,2.5,18.5,8,.5,.5,"e0502c"); led_(k,2.5,19.5,8,.5,.5,"4fd08a"); pocket(k,-3.25,13,6.5,6.5,4,1.75,C,S); whip(k,3,24,4,4,4); whip(k,-3.5,24,4,2,3.5); loop(k,22.25,1.5)
        k.pair(T,(3.75,13.25,2.5),(2.25,5,3.5),"fab",C); k.pair(T,(3.5,17.5,2.25),(2.75,1.5,4.25),"fab",C); k.box(T,(-6.75,18,4),(1.25,5,1.75),"poly","1c1e1b"); k.box(T,(-7,21.75,3.75),(1.75,1.5,2.25),"poly","1c1e1b"); k.box(T,(-7,17.5,3.75),(1.75,1.5,2.25),"poly","1c1e1b"); [k.box(T,(-6.25+.25*(i%2),13.5+i,5.9),(1,.75,1),"rubber","141514") for i in range(5)]; mat_(k,4.5,11,4.25,1.25,"5c5a3e")
    if n=="il":                                             # canvas, everything tied on outside: net, canister, helmet cover
        harness(k,S,belt=False); k.box(T,(-4.25,13,2),(8.5,9.5,5),"fab",C); k.box(T,(-4.5,21.5,1.75),(9,2,6),"fab",C); loop(k,22.5,1.5); k.box(T,(-5,23.25,2),(10,2.5,5.5),"grass",("6a6844","585838","77744e","4c4c30")); k.box(T,(-5.4,24,3.2),(10.8,1.5,3.4),"grass",("6a6844","585838","77744e","4c4c30")); [k.box(T,(x,22.9,1.8),(.75,3.2,6),"strap",S) for x in(-3,2.25)]
        pocket(k,-3.25,13.5,7,6.5,5,2,C,S,n=2); k.pair(T,(4,13.5,2.75),(2.25,6.5,3.5),"fab",C); k.pair(T,(3.75,18.75,2.5),(2.75,1.5,4.25),"fab",C); k.box(T,(-4,9.5,2.5),(3.5,3.5,4),"metal","5a5c4a"); k.box(T,(-3,12.75,3.5),(1.5,1,1.5),"metal","3f4136"); k.box(T,(.5,9.5,2.5),(3.5,3.5,4),"fab",P); k.box(T,(-4.2,10.75,2.3),(8.4,1,4.4),"strap",S); k.box(T,(-2,19.25,7),(4,2,.75),"cloth","e4e4dc",on={"back":[area(0,.0,1,.26,"3b6fc4"),area(0,.74,1,1,"3b6fc4"),area(.40,.36,.60,.64,"3b6fc4")]}); tie(k,3.25,2.25,7.5,18.5,23.4,S); bottle(k,4.6,14,6.4,"5a5c4a")
    # ----------------------------------------------------------------- four that belong to a trade
    if n=="med":                                            # the medic's: white crosses, a red stretcher below, a lamp
        C,P,S="4e5a48","5b6854","2a2e29"; harness(k,S,"8c2a24"); k.box(T,(-4.75,12.5,2),(9.5,11.5,5.5),"fab",C); k.box(T,(-5,23,1.75),(10,2.25,6.5),"fab","8c2a24"); loop(k,24.75,1.75); k.box(T,(-4.25,13,7.25),(8.5,9.5,1.75),"fab",P); k.box(T,(-4.35,17.4,7.1),(8.7,.5,2.1),"strap","c9c4b0"); cross(k,0,17.75,9,6); k.pair(T,(4.5,13,2.5),(2.25,8,4.5),"fab","8c2a24"); k.pair(T,(4.25,20,2.25),(2.75,1.75,5.25),"fab","8c2a24"); k.pair(T,(6.5,15,3.25),(.5,3,3),"cloth","e6e4da",on={"right":[area(.40,.12,.60,.88,"c8342c"),area(.12,.38,.88,.62,"c8342c")]})
        mat_(k,6.5,10.75,5,1.5,"b8541c"); k.pair(T,(6.5,10.25,4.5),(1.5,1,1),"metal","9aa0a2"); tie(k,3.25,2.25,8.25,21,25,S); led_(k,-1,25.25,6.5,2,.75,"f2f4ff"); k.box(T,(-1.25,25,6),(2.5,1.25,.75),"poly","1b1c1d"); carab(k,3.8,14,9)
    if n=="drone":                                          # the operator's: a hard case, a quadcopter strapped on, four antennas, a screen that glows
        C,P,S="3a3f3a","2f332f","1d1f1e"; harness(k,S); k.box(T,(-4.75,12,2),(9.5,12,5.5),"hard",C); k.box(T,(-5,17.5,1.8),(10,1,5.9),"poly",P); k.pair(T,(4.5,12.5,2.5),(1.5,3.5,4.5),"poly","1d1f1e"); k.pair(T,(4.5,20,2.5),(1.5,3.5,4.5),"poly","1d1f1e"); loop(k,23.75,3.5,"1d1f1e"); k.box(T,(-3.5,12.75,7.5),(7,3.75,1.25),"poly","1a1c1b"); k.box(T,(-3,13.25,8.4),(4.5,2.75,.5),"poly","0c1512",on={"back":[area(.06,.10,.94,.90,"2f8f7a",True),area(.45,.10,.55,.90,"8ff0d0",True),area(.06,.44,.94,.56,"8ff0d0",True)]}); [led_(k,2,13.4+i,8.4,1,.5,c) for i,c in enumerate(("e0502c","f0c94a","4fd08a"))]
        k.box(T,(-1.5,19.5,7.6),(3,3,2),"poly","4a5054"); k.box(T,(-.75,20.25,9.5),(1.5,1.5,.75),"lens","1f3a52"); [k.box(T,(x,y,8),(3.25,1,.75),"poly","2b2e30") for x in(-4.5,1.25) for y in(18.75,22.25)]; [k.box(T,(x,y,7.75),(1.5,1.5,1.75),"metal","17181a") for x in(-5.25,3.75) for y in(18.5,22)]; [k.box(T,(x,y+.6,9.4),(4.5,.5,.5),"poly","0f1011") for x in(-6.75,2.25) for y in(18.5,22)]; [led_(k,x,18.2,8.9,.5,.5,c) for x,c in((-1,"4fd08a"),(.5,"e0502c"))]
        [whip(k,x,24,z,q,3.5) for x,z,q in((-4.25,3,4),(3.75,3,4),(-2.25,5.5,2),(1.75,5.5,2))]; k.box(T,(-6.75,24.25,2.5),(2,4,.75),"poly","22262a",on={"back":slots(4,.1,.9)}); k.box(T,(4.75,24.25,2.5),(2,4,.75),"poly","22262a",on={"back":slots(4,.1,.9)})
    if n=="mono":                                           # the raid pack of MONOLITH: black, plated, its heart glows
        C,P,S,L="23262b","2c3036","15171a","58b8ff"; harness(k,S,"1b1d21"); k.box(T,(-4.75,12,2),(9.5,12.5,5.5),"fab",C); k.box(T,(-5.25,23.5,1.5),(10.5,2.5,7),"hard",P); k.box(T,(-4,25.75,2.5),(8,.75,5),"hard","383d45"); loop(k,25.25,1.25,"15171a"); k.box(T,(-4,13,7.4),(8,9.5,1.5),"hard",P); k.box(T,(-3,14,8.7),(6,7.5,1),"hard","383d45"); k.box(T,(-1.5,15.5,9.5),(3,4.5,.75),"metal","17191c"); k.box(T,(-.75,16.25,10),(1.5,3,.5),"led",L,solid=False)
        [k.box(T,(x,14.25,8.6),(.5,7,.75),"led",L,solid=False) for x in(-3.75,3.25)]; k.box(T,(-3.5,24.5,8.4),(7,.5,.5),"led",L,solid=False); k.pair(T,(4.5,12.5,2.5),(2.5,9.5,4.5),"hard",P); k.pair(T,(4.25,21,2.25),(3,1.75,5),"hard","383d45"); k.pair(T,(6.75,14,3.5),(.5,5.5,2.5),"metal","17191c"); k.pair(T,(7,15,4.5),(.5,3.5,.5),"led",L,solid=False)
        k.box(T,(-5.5,9.25,2.5),(11,2.75,4.75),"fab","1a1c20"); [k.box(T,(x,9,2.25),(1,3.25,5.25),"strap","0f1012") for x in(-4,3)]; whip(k,-4.5,26.25,3.5,3,4); tie(k,3.75,2,8.5,22,26,S,"383d45")
    if n=="trek":                                           # a hundred litres for a long way: higher than the head, pots, a lantern, a rope, a tent
        C,P,S="6a4a2e","59412b","2f2418"; harness(k,S,"3d3022"); k.box(T,(-4.75,11,2),(9.5,14.5,6),"fab",C); k.box(T,(-5,24.75,1.5),(10,3,7.5),"leather","4a3222"); k.box(T,(-4,27.5,2.5),(8,1,5.5),"leather","5a3e2a"); loop(k,26.5,1.25,"2f2418"); mat_(k,6.5,30,5,1.75,"5f6a48"); mat_(k,6,9,5.25,1.75,"7a3a2a","cloth"); pocket(k,-3.25,11.75,8,6.5,6,2.25,P,S,n=2); pocket(k,-2.75,18.75,8,5.5,4,1.75,P,S)
        k.pair(T,(4.5,11.75,2.5),(2.75,8.5,5),"fab",P); k.pair(T,(4.25,19.25,2.25),(3.25,2,5.75),"leather","4a3222"); k.pair(T,(5.25,13,7.5),(1,6,.5),"strap",S); tie(k,3.25,2,9,21.5,28.2,S,"8a7a4c"); k.box(T,(-7.25,22,5),(2.5,2.5,2.5),"metal","7c8286"); k.box(T,(-7.5,24.25,4.75),(3,.75,3),"metal","5a6064"); k.box(T,(-6.25,21.5,7.5),(.5,3.5,.5),"metal","5a6064")
        k.box(T,(5.5,21.5,6.75),(2.5,.75,2.5),"metal","3a3530"); k.box(T,(5.75,22.25,7),(2,2.25,2),"led","ffc860",solid=False); k.box(T,(5.5,24.5,6.75),(2.5,.75,2.5),"metal","3a3530"); k.box(T,(6.5,25.25,7.75),(.5,1.25,.5),"metal","3a3530"); coil(k,-1.75,24.6,9.1); k.box(T,(-7.75,11.5,3.5),(1,12,1),"leather","a8743c"); k.box(T,(-8.25,22.5,2),(2,1.5,4),"metal","8a9094")
    if G.ICON and n in ARMY: y0=dict(ru=19.5,us=17.2,ua=15.5,de=15,gb=15,fr=15,cn=15,il=16)[n]; h=len(BIG[n])/2; k.box(T,(-3,y0-h/2,9.6 if n=="cn" else 10.8),(6,h+1,.5),"cloth","17191a",on={"back":grid_(BIG[n])})
    return k
ALL="ru us ua de gb fr cn il med drone mono trek".split()
def box_(k):                                                 # how far it reaches: what stands on the ground and what fills the frame
    P=[]
    for l in open(A+"/meshes/suit_%s.obj"%k.key):
        if l[:2]=="v ": P.append([float(x)*16 for x in l.split()[1:4]])
    P=np.array(P); return dict(low=round(float(P[:,1].min()),2),high=round(float(min(P[:,1].max(),27)),2),front=round(float(P[:,2].min()),2),rear=round(float(P[:,2].max()),2))
def data(k):                                                # flat in the pocket, a thing of its own everywhere else
    import json
    i="monolith_f35b:item/suit_%s"%k.key
    json.dump({"model":{"type":"minecraft:select","property":"minecraft:display_context","cases":[{"when":["gui","none"],"model":{"type":"minecraft:model","model":i}}],"fallback":{"type":"minecraft:special","base":"monolith_f35b:item/suit_p_held","model":dict(type="monolith_f35b:worn",mesh="suit_"+k.key,**box_(k))}}},open(A+"/items/suit_%s.json"%k.key,"w"),indent=1)
    json.dump({"parent":"minecraft:item/generated","textures":{"layer0":i}},open(A+"/models/item/suit_%s.json"%k.key,"w"))
if __name__=="__main__":
    a=sys.argv[1:]; todo=[n for n in a if n in ALL] or ALL; B={}
    if "noicon" not in a: G.ICON=True; [G.icon(pack(n).write(),False) for n in todo]; G.ICON=False
    for n in todo: B[n]=pack(n).write(); data(B[n])
    if "camo" in a: [variants(k) for k in B.values()]
    if "sheet" in a:
        R=[]
        for n,k in B.items(): u=[G.uniform(n if n in ARMY else "ru").write()] if "body" in a else []; R.append(np.concatenate([pic(u+[k],150,10,300,440),pic(u+[k],215,14,300,440),pic([k],148,14,330,440,body=False),pic([k],100,8,300,440,body=False)],1))
        c=2; [R.append(np.full_like(R[0],98)) for _ in range(-len(R)%c)]; Image.fromarray(np.concatenate([np.concatenate(R[i:i+c],1) for i in range(0,len(R),c)])).save(a[a.index("sheet")+1],quality=90)
