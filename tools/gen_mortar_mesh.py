# -*- coding: utf-8 -*-
"""The 82 mm mortar 2B14 and the 120 mm 2S12, in metres, y up from the ground, firing towards +z. The tube stands upright in its own part and is leaned by the game; the legs hang from the collar.
python3 gen_mortar_mesh.py"""
from gen_oil_mesh import *
import os,subprocess,sys
FL.update(olive=(86,94,62),olive2=(70,78,52),tubek=(74,82,56),bomb=(66,74,58),brass=(176,138,62),wood=(120,92,58),fuse=(150,152,150),rubberk=(34,34,33))
def bomb(p,a,d,k):
    """One bomb: body like a drop, fins behind. a its middle, d where the nose looks."""
    a=np.array(a,float); d=np.array(d,float); d/=np.linalg.norm(d); q=lambda t:tuple(a+d*t*k)
    for (t0,r0),(t1,r1),c in (((-.10,.016),(-.03,.030),"bomb"),((-.03,.030),(.03,.041),"bomb"),((.03,.041),(.075,.041),"brass"),((.075,.041),(.12,.030),"bomb"),((.12,.030),(.155,.018),"fuse"),((.155,.018),(.17,.004),"fuse")): cyl(p,q(t0),q(t1),r0*k,c,14,r1*k,False)
    cyl(p,q(-.17),q(-.10),.013*k,"fuse",10); u=np.cross(d,(0,1,0) if abs(d[1])<.9 else (1,0,0)); u/=np.linalg.norm(u); v=np.cross(d,u)
    for s in range(3):
        w=u*math.cos(s*math.pi/3)+v*math.sin(s*math.pi/3); n=np.cross(w,d)
        for o in (-1,1): quad(p,tuple(a+(d*-.17+w*-.036+n*.0015*o)*k),tuple(a+(d*-.17+w*.036+n*.0015*o)*k),tuple(a+(d*-.12+w*.036+n*.0015*o)*k),tuple(a+(d*-.12+w*-.036+n*.0015*o)*k),"olive2",tuple(n*o))
def mortar(name,L,r,plate,leg,k,posed=None):
    new(); B="body"; t=0 if posed is None else math.pi/2-posed; c,s=math.cos(t),math.sin(t); P=.12
    up=lambda y,x=0,z=0:(x,P+(y-P)*c-z*s,(y-P)*s+z*c)                                 # out of the upright tube into the world
    lathe(B,[(0,plate*.94),(.012,plate),(.03,plate),(.042,plate*.90),(.050,plate*.42),(.075,plate*.30),(.095,.01)],"olive",40,"y"); lathe(B,[(.075,.060*k),(.115,.066*k),(.150,.050*k)],"steel",20,"y")
    for i in range(10):
        a=i*math.pi/5; w=np.array((math.cos(a),0,math.sin(a))); n=np.array((-w[2],0,w[0])); h=lambda q,y,o:tuple(w*q+np.array((0,y,0))+n*o)
        for o in (-1,1): quad(B,h(plate*.28,.044,.008*o),h(plate*.90,.030,.008*o),h(plate*.90,.052,.008*o),h(plate*.28,.082,.008*o),"olive2",tuple(n*o))
        quad(B,h(plate*.28,.082,-.008),h(plate*.90,.052,-.008),h(plate*.90,.052,.008),h(plate*.28,.082,.008),"olive2",(0,1,0))
    [cyl(B,(q*plate*.62,.05,-.05),(q*plate*.62,.105,0),.009,"steel",6) or cyl(B,(q*plate*.62,.105,0),(q*plate*.62,.05,.05),.009,"steel",6) for q in (-1,1)]
    # bombs ready at the side: a case with three, two more on the ground
    X=plate+.34*k; Z=-.10; box(B,(X,.10*k,Z),(.20*k,.10*k,.25*k),"wood",bev=.012); [box(B,(X,.10*k,Z+q*.17*k),(.206*k,.104*k,.012),"olive2") for q in (-1,1)]; box(B,(X,.203*k,Z),(.18*k,.004,.23*k),"dark")
    [bomb(B,(X-.11*k+i*.11*k,.235*k,Z),(0,0,1),k) for i in range(3)]; [bomb(B,(X-.05*k+i*.16*k,.19*k,Z+.40*k),(.12*i,1,-.06),k) for i in range(2)]
    n=B if posed is not None else part("tube",(0,P,0),(1,0,0)); cy=lambda a,b,R,K,q=16,R2=None,cap=True:cyl(n,up(*a) if isinstance(a,tuple) else up(a),up(*b) if isinstance(b,tuple) else up(b),R,K,q,R2,cap)
    cy(P,P+.10*k,r*.75,"steel",18,r*1.28); cy(P+.10*k,P+.26*k,r*1.28,"olive2",20); cy(P+.26*k,P+L*.55,r*1.10,"tubek",22,r*1.06,False); cy(P+L*.55,P+L,r*1.06,"tubek",22,r*1.02,False); cy(P+L-.05*k,P+L,r*1.16,"steel",22); cy(P+L-.004,P+L+.002,r*.84,"rubberk",22)
    [cy(P+L*f_,P+L*f_+.018,r*1.20,"olive2",20) for f_ in (.34,.52)]
    C=P+L*.66; cy(C-.05*k,C+.05*k,r*1.34,"olive2",20); [cy((C-.01,q*(r*1.34),0),(C-.01,q*(r*1.34+.05*k),0),.014*k,"steel",10) for q in (-1,1)]                       # collar with the dampers
    [cy((C-.20*k,q*r*1.55,r*1.2),(C+.07*k,q*r*1.55,r*1.2),.020*k,"steel",12) for q in (-1,1)]
    cy((C,-r*1.34,0),(C,-r*1.34-.12*k,0),.012*k,"steel",8); b=lambda y,x,z,h,K:box(n,up(y,x,z),h,K,rot_x(t),bev=.004)                                          # sight on its arm
    b(C+.03*k,-r*1.34-.13*k,0,(.030*k,.055*k,.030*k),"olive2"); b(C+.095*k,-r*1.34-.13*k,.0,(.020*k,.022*k,.040*k),"dark"); cy((C+.095*k,-r*1.34-.13*k,-.045*k),(C+.095*k,-r*1.34-.13*k,-.070*k),.018*k,"rubberk",12)
    if posed is None: n=part("legs",(0,0,0),(1,0,0)); O=np.zeros(3); g=lambda x,y,z:(x,y,z)
    else:
        O=np.array(up(C)); f_=math.sqrt(leg*leg-O[1]**2); a=math.atan2(f_,O[1]); g=lambda x,y,z:(x,O[1]+y*math.cos(a)-z*math.sin(a)*1,O[2]-y*math.sin(a)+z*math.cos(a))
    W_=.36*k; cyl(n,g(0,-.02,.03),g(0,-.42*k,.03),.026*k,"olive",16); cyl(n,g(0,-.42*k,.03),g(0,-.50*k,.03),.034*k,"olive2",16); cyl(n,g(0,-.46*k,.03),g(.16*k,-.46*k,.03),.010,"steel",8); cyl(n,g(.16*k,-.50*k,.03),g(.16*k,-.40*k,.03),.011,"rubberk",8)
    cyl(n,g(-.14*k,-.03,.03),g(.14*k,-.03,.03),.017*k,"steel",12); cyl(n,g(.14*k,-.03,.03),g(.185*k,-.03,.03),.030*k,"rubberk",14)
    for q in (-1,1): cyl(n,g(q*.02,-.46*k,.03),g(q*W_,-leg+.02,0),.020*k,"olive",14); cyl(n,g(q*W_,-leg+.05,0),g(q*W_,-leg-.0,0),.036*k,"olive2",14); cyl(n,g(q*W_,-leg+.0,0),g(q*W_,-leg-.05,0),.012*k,"steel",8,.003)
    cyl(n,g(-W_*.52,-leg*.72,.01),g(W_*.52,-leg*.72,.01),.007,"steel",6)
    finish(name,(),1024,300)
def rot_x(t): c,s=math.cos(t),math.sin(t); return np.array(((1,0,0),(0,c,-s),(0,s,c)))
SETS=(("mortar82",1.22,.045,.30,1.10,1.0),("mortar120",1.72,.066,.46,1.52,1.38))
if __name__=="__main__":
    H=os.path.dirname(os.path.abspath(__file__))
    for q in SETS: mortar(*q,posed=math.radians(66)); subprocess.run([sys.executable,"icons.py"],env={**os.environ,"JET":q[0]},cwd=H,check=True); mortar(*q)
