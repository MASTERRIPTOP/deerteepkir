# -*- coding: utf-8 -*-
"""Fire, smoke and sparks of our own: soft pictures instead of the game's square ones. python3 gen_fx.py"""
import os,json
import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter,zoom
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b/"); T=R+"textures/particle/"; os.makedirs(T,exist_ok=True); os.makedirs(R+"particles",exist_ok=True)
rg=np.random.default_rng(76)
def fbm(n,o=5,f=3):
    a=np.zeros((n,n)); k=1
    for i in range(o): q=f*2**i+3; z=zoom(rg.random((q,q)),(n*1.0+2*n/(q-3))/q,order=3)[:n,:n]; a+=z*k; k*=.52
    a-=a.min(); return a/a.max()
def warp(a,u,v,s): 
    from scipy.ndimage import map_coordinates
    n=len(a); y,x=np.mgrid[0:n,0:n]; return map_coordinates(a,[y+(v-.5)*s,x+(u-.5)*s],order=1,mode="reflect")
S=lambda a,b,x:(lambda t:t*t*(3-2*t))(np.clip((x-a)/(b-a),0,1))
RAMP=np.array([[0,34,27,24],[.16,70,30,18],[.32,168,48,12],[.52,240,112,24],[.72,255,186,64],[.88,255,232,150],[1,255,250,224]],float)
def hot(t): return np.stack([np.interp(t,RAMP[:,0],RAMP[:,i]) for i in(1,2,3)],-1)
def save(n,rgb,a): Image.fromarray(np.uint8(np.clip(np.dstack([rgb,a*255]),0,255)),"RGBA").save(T+n+".png",optimize=True)
def grid(n): y,x=np.mgrid[0:n,0:n]; return (x+.5)/n*2-1,(y+.5)/n*2-1
def ball(name,n,frames):
    x,y=grid(n); r=np.hypot(x,y); N=fbm(n,5,3); U=fbm(n,4,2); V=fbm(n,4,2)
    for i in range(frames):
        t=i/(frames-1); d=warp(N,U,V,n*(.25+.55*t)); e=S(1.0,.30,r+(d-.5)*.75)                                        # a ragged edge
        body=e*(1-S(.45,1.05,t+(1-d)*.55)*.96); heat=np.clip((1.18-1.05*t)*(.42+.75*d)*(1-.35*r)+.10*(1-t),0,1)
        save("%s_%d"%(name,i),hot(heat),gaussian_filter(np.clip(body*1.25,0,1),n/110)*S(1.0,.86,r))
def flame(name,n,frames):
    x,y=grid(n); h=(1-y)/2                                                                                              # 0 at the foot, 1 at the tip
    N=fbm(n*3,5,9); U=fbm(n,4,3); V=fbm(n,3,3)
    for i in range(frames):
        t=i/(frames-1); s=int(n*1.6*t); d=warp(N[s:s+n,:n],U,V,n*.35); e=warp(N[s:s+n,n:2*n],V,U,n*.35); k=np.zeros((n,n))
        for cx,ht,w in((0,.98,.44),(-.36,.62,.30),(.34,.74,.32),(-.12,.80,.26)):                                        # several tongues out of one bed
            ht=ht*(1-.35*t)*(.86+.3*np.sin(3*cx+5*t)); q=np.clip(h/ht,0,1.3); ww=w*(1-.35*t)*np.sqrt(np.clip(1-q**1.5,0,1))*S(-.12,.22,h); k=np.maximum(k,S(1,.1,np.abs(x-cx*(1-.5*h)+(e-.5)*1.1*h)/np.maximum(ww,.02))*S(1.1,.7,q))
        k=np.clip(k*(.55+.95*d),0,1)*S(.0,.20,h); heat=np.clip(k*(1.02-.70*h)*(1.05-.5*t)+.10,.30,.97); save("%s_%d"%(name,i),hot(heat),gaussian_filter(np.clip(k*1.6*(1-.6*t),0,1),n/70))
def smoke(name,n,k):
    x,y=grid(n); r=np.hypot(x,y)
    for i in range(k):
        d=warp(fbm(n,4,3),fbm(n,3,2),fbm(n,3,2),n*.22); m=np.zeros((n,n))
        for _ in range(9): a,b=rg.random()*6.28,rg.random()*.42; q=.30+.25*rg.random(); z=1-np.hypot(x-np.cos(a)*b,y-np.sin(a)*b)/q; m=np.maximum(m,np.clip(z,0,1)**.6)      # round puffs in a heap
        g=gaussian_filter(m,n/40)+.35*d; sh=g-np.roll(np.roll(g,-n//14,0),-n//20,1); e=S(.12,.62,m*(.72+.55*d)); light=np.clip(.80-gaussian_filter(sh,n/60)*1.1-y*.10,.45,1)
        save("%s_%d"%(name,i),np.stack([light*255]*3,-1),gaussian_filter(e,n/45)*S(1.0,.72,r)*.92)
ball("fx_ball",96,14); flame("fx_flame",64,10); smoke("fx_smoke",96,5)
x,y=grid(32); r=np.hypot(x,y); save("fx_spark",hot(np.clip(1.15-r*1.1,.45,1)),S(1,.05,r)**1.6+S(.35,.1,r)*.6)
x,y=grid(64); r=np.hypot(x,y); save("fx_flash",hot(np.clip(1.2-r*.75,.4,1)),S(1,0,r)**1.7)
F=lambda n,k:["monolith_f35b:%s_%d"%(n,i) for i in range(k)]
for n,t in dict(flame=F("fx_flame",10),ball=F("fx_ball",14),great=F("fx_ball",14),cloud=F("fx_smoke",5),burst=["monolith_f35b:fx_flash"],smoke=F("fx_smoke",5),soot=F("fx_smoke",5),thin=F("fx_smoke",5),haze=F("fx_smoke",5),column=F("fx_smoke",5),dust=F("fx_smoke",5),ember=["monolith_f35b:fx_spark"],spark=["monolith_f35b:fx_spark"]).items(): json.dump({"textures":t},open(R+"particles/fx_%s.json"%n,"w"),indent=1)
if __name__=="__main__":
    o=Image.new("RGB",(14*96,4*100),(120,160,220))
    for j,(n,k) in enumerate((("fx_ball",14),("fx_flame",10),("fx_smoke",5),("fx_spark",0))):
        for i in range(k): im=Image.open(T+"%s_%d.png"%(n,i)); o.paste(im,(i*96,j*100),im)
    for i,n in enumerate(("fx_spark","fx_flash")): im=Image.open(T+n+".png"); o.paste(im,(i*96,300),im)
    o.save("/tmp/pv/fx.png")
