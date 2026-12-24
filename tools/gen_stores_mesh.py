"""Bombs and a missile in flight, nose to -Z, origin in the middle."""
from hardlib import *
M.CG_S,M.WL=0.,0.
def fins(p,r,R,z,k,n=4):
    for q in range(n):
        b=math.radians(45+360/n*q); c,s=math.cos(b),math.sin(b); quad(p,*[(c*(r*.4 if i in(0,3) else R),s*(r*.4 if i in(0,3) else R),v) for i,v in enumerate(z)],k,(-s,c,0))
def bomb(p,L,r,k,R):
    part(p); lathe(p,[((a-.5)*L,max(.002,b*r)) for a,b in((0,0),(.03,.22),(.10,.55),(.20,.85),(.33,1),(.55,1),(.75,.72),(.92,.42),(.93,.0))],k,18,"z"); fins(p,r,R,(.20*L,.32*L,.5*L,.5*L),k)
bomb("mk82",2.2,.15,"green",.25); bomb("gbu",3.6,.21,"grey",.36); bomb("mop",6.2,.42,"mop",.70); fins("mop",.8,.62,(-.18*6.2,-.10*6.2,.02*6.2,.04*6.2),"mop")
bomb("fab",3.4,.42,"olive",.60); bomb("foab",6.8,.95,"red",1.35); fins("foab",1.5,1.45,(.10*6.8,.20*6.8,.30*6.8,.32*6.8),"white")
part("kh101"); lathe("kh101",[(-3.6,.003),(-3.5,.13),(-3.2,.27),(-2.7,.36),(-2.0,.38),(2.6,.38),(3.2,.30),(3.6,.17),(3.61,.003)],"pale",20,"z"); fins("kh101",.55,.72,(2.7,3.0,3.45,3.45),"pale",3)
for sg in (-1,1): quad("kh101",(sg*.30,.05,-.35),(sg*2.05,.05,.35),(sg*2.05,.05,.72),(sg*.30,.05,.35),"pale",(0,1,0)); quad("kh101",(sg*.30,.03,-.35),(sg*2.05,.03,.35),(sg*2.05,.03,.72),(sg*.30,.03,.35),"pale",(0,-1,0))
part("torpedo"); lathe("torpedo",[(-3.9,.003),(-3.86,.15),(-3.7,.24),(-3.45,.267),(2.9,.267),(3.5,.17),(3.8,.09),(3.81,.003)],"green",20,"z"); fins("torpedo",.40,.27,(3.0,3.2,3.6,3.6),"brass"); [quad("torpedo",*[(math.cos(b+d)*r,math.sin(b+d)*r,z) for r,d,z in ((.06,0,3.72),(.25,.35,3.68),(.25,.85,3.86),(.06,.6,3.84))],"brass",(0,0,1)) for b in np.arange(5)*2*math.pi/5]
part("agm"); lathe("agm",[(-1.2,.003),(-1.16,.08),(-1.08,.14),(-.98,.15),(1.2,.15),(1.24,.11),(1.245,.003)],"white",18,"z"); fins("agm",.35,.34,(-.3,.7,1.05,1.05),"white")
C=dict(olive=(92,98,80),red=(196,54,40),pale=(206,210,212),brass=(168,136,60),green=(88,98,66),grey=(128,136,138),mop=(196,198,192),white=(208,210,204))
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    c=np.ones(X.shape+(3,))*np.array(C[k],float); p=g["part"]
    if p in("mk82","gbu"): c=np.where((np.abs(Z+(.62 if p=="mk82" else 1.0))<.045)[...,None],(214,180,60),c)
    if p=="fab": c=np.where((np.abs(Z+1.0)<.06)[...,None],(214,180,60),c)
    if p=="foab": c=np.where(((np.abs(Z+1.6)<.10)|(np.abs(Z+1.2)<.05))[...,None],(236,232,220),c)
    if p=="kh101": c=np.where((Z<-3.2)[...,None],(60,64,70),c); c=np.where((np.abs(Z+1.2)<.05)[...,None],(188,44,40),c)
    if p=="torpedo": c=np.where((Z<-3.35)[...,None],(150,40,34),c); c=np.where((np.abs(Z+1.7)<.04)[...,None],(210,200,160),c)
    if p=="mop": c=np.where(((np.abs(Z+1.7)<.06)|(np.abs(Z+1.45)<.03))[...,None],(214,180,60),c); c=np.where((Z<-2.75)[...,None],(70,72,76),c)
    if p=="agm": c=np.where((Z<-1.07)[...,None],(140,112,40),c); c=np.where((np.abs(Z-.2)<.05)[...,None],(176,150,60),c)
    return c+np.random.default_rng(1).normal(0,2,X.shape)[...,None]
M.TEX=768; M.finish("stores",painter,kmax=8)
