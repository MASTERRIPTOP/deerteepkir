# -*- coding: utf-8 -*-
"""Parts of the self-propelled howitzers: slotted muzzle brake, recoil cylinders, travel lock, tall turret doors."""
from tanklib import *
def brake(k,z0,r,n=4,wide=1.35):
    """Muzzle brake of n baffles with side ports, from z0 to the muzzle."""
    L=(z0-k.mz)/n
    for i in range(n):
        a=z0-L*i; b=a-L*.52; box("barrel",(0,k.gy,(a+b)/2),(r*wide,r*.98,(a-b)/2),"barrel",bev=r*.25); lathe("barrel",[(b+.01,r*.72),(a-L+.0,r*.72)],"barrel",18,"z",(0,k.gy,0))
        for s in (-1,1): box("barrel",(s*r*.80,k.gy,b-L*.24),(r*.10,r*.55,L*.20),"bore")
def howitzer(k,pr,z_brake,rb,n=4,bore=.0775,wide=1.35):
    part("barrel",(0,k.gy,k.gz),(1,0,0)); gun(k.mz,0,k.gy,pr,bore,"barrel",depth=.6); brake(k,z_brake,rb,n,wide)
def cradle(k,zf,w,h,L=1.3):
    """Gun part in a tall slot: shield, sleeve and recoil cylinders round the barrel."""
    part("gun",(0,k.gy,k.gz),(1,0,0)); prism("gun",[(zf,k.gy-h),(zf,k.gy+h*.8),(zf+.30,k.gy+h),(k.gz+.45,k.gy+h),(k.gz+.45,k.gy-h),(zf+.25,k.gy-h)],-w,w); lathe("gun",[(zf+.02,.25),(zf-.35,.23),(zf-.40,.205),(zf-L,.195),(zf-L-.02,.13)],"paint",28,"z",(0,k.gy,0))
    for x,y in ((-.17,.19),(.17,.19),(0,-.23)): cyl("gun",(x,k.gy+y,zf+.05),(x,k.gy+y,zf-L*.92),.060,"paint",14); cyl("gun",(x,k.gy+y,zf-L*.92),(x,k.gy+y,zf-L*1.02),.035,"steel",10)
    lathe("gun",[(zf-L*.62,.30),(zf-L*.70,.30)],"paint",24,"z",(0,k.gy+.02,0)); part(T,TP[0],(0,1,0))
def lock(x,y,z,h,w=.26):
    """Travel lock folded down on the glacis."""
    for s in (-1,1): cyl(B,(x+s*w,y,z),(x+s*w*.55,y+.10,z+h),.030,"steel",10)
    lathe(B,[(z+h-.05,.13),(z+h+.05,.13),(z+h+.05,.17),(z+h-.05,.17),(z+h-.05,.13)],"paint",20,"z",(x,y+.14,0))
def door(sg,x,z,y0,y1,w,p=T):
    """Side door with hinges and a handle."""
    q=[(sg*x,y0,z-w),(sg*x,y0,z+w),(sg*x,y1,z+w),(sg*x,y1,z-w)]; plate(p,q,(sg,0,0),1,1,.035,"paint",gap=0,bev=.015); [cyl(p,(sg*(x+.05),y,z+w-.02),(sg*(x+.05),y+.12,z+w-.02),.018,"steel",8) for y in (y0+.10,y1-.24)]; box(p,(sg*(x+.05),(y0+y1)/2,z-w+.10),(.012,.05,.018),"steel")
def floor(f,y):
    """Dark plate closing the gap between the tower and the deck."""
    q=[(x-.10 if x>.5 else x,z) for x,z in f]; shell(T,[(q,y+.004),(q,y+.075)],kind="dark")
