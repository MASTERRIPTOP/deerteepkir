# -*- coding: utf-8 -*-
"""Skins for the soldiers: ordinary 64x64 player skins, six of ours and six of theirs. python3 gen_skins.py"""
import os
import numpy as np
from PIL import Image
OUT=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b/textures/entity/npc"); os.makedirs(OUT,exist_ok=True)
SKIN=[(224,172,136),(198,140,104),(240,196,164),(150,100,70),(212,158,120),(106,70,50)]; HAIR=[(58,38,26),(28,24,22),(140,94,48),(90,60,36),(190,150,84),(40,30,28)]
EYE=[(70,110,170),(84,60,38),(74,128,80),(60,44,30),(90,120,140),(50,36,26)]
CAMO={"friend":[[(108,112,72),(84,90,56),(132,124,86),(66,60,42)],[(150,134,98),(122,108,76),(170,154,116),(98,84,60)]],"enemy":[[(66,68,70),(48,50,52),(86,88,90),(34,35,37)],[(74,52,48),(52,40,40),(94,68,60),(38,30,30)]]}
VEST={"friend":(74,78,54),"enemy":(38,39,42)}; BAND={"friend":(64,132,220),"enemy":(206,40,34)}
def box(u,v,w,h,d): return dict(top=(u+d,v,w,d),bottom=(u+d+w,v,w,d),right=(u,v+d,d,h),front=(u+d,v+d,w,h),left=(u+d+w,v+d,d,h),back=(u+2*d+w,v+d,w,h))
HEAD,HAT=box(0,0,8,8,8),box(32,0,8,8,8); BODY,JACKET=box(16,16,8,12,4),box(16,32,8,12,4)
ARMS=[(box(40,16,4,12,4),box(40,32,4,12,4)),(box(32,48,4,12,4),box(48,48,4,12,4))]; LEGS=[(box(0,16,4,12,4),box(0,32,4,12,4)),(box(16,48,4,12,4),box(0,48,4,12,4))]
SIDES=("right","front","left","back")
def make(side,n):
    r=np.random.default_rng(100*n+(7 if side=="enemy" else 0)); im=np.zeros((64,64,4),np.uint8); pal=CAMO[side][n%2]; skin,hair,eye,vest=SKIN[n],HAIR[n],EYE[n],VEST[side]
    def px(x,y,c,j=5): im[y,x]=(*np.clip(np.array(c)+r.integers(-j,j+1),0,255),255)
    def fill(f,c,x0=0,x1=None,y0=0,y1=None,j=5):
        u,v,w,h=f
        for y in range(y0,h if y1 is None else y1):
            for x in range(x0,w if x1 is None else x1): px(u+x,v+y,c,j)
    field=r.random((64,64)); 
    for _ in range(2): field=(field+np.roll(field,1,0)+np.roll(field,-1,0)+np.roll(field,1,1)+np.roll(field,-1,1))/5
    q=np.quantile(field,(.42,.72,.90))
    def camo(f,y0=0,y1=None):
        u,v,w,h=f
        for y in range(y0,h if y1 is None else y1):
            for x in range(w): px(u+x,v+y,pal[int(np.searchsorted(q,field[v+y,u+x]))],3)
    # head
    for k in HEAD: fill(HEAD[k],skin,j=4)
    for k in("right","left","back"): fill(HEAD[k],hair,y1=5 if k=="back" else 3,j=8)
    fill(HEAD["top"],hair,j=8); fill(HEAD["front"],hair,y1=1,j=8)
    u,v,_,_=HEAD["front"]; shade=lambda c,k:tuple(int(a*k) for a in c)
    for x,a in ((1,(240,240,240)),(2,eye),(5,eye),(6,(240,240,240))): px(u+x,v+4,a,0)
    for x in(1,2,5,6): px(u+x,v+3,shade(hair,.9),2)
    px(u+3,v+5,shade(skin,.86),2);px(u+4,v+5,shade(skin,.86),2); [px(u+x,v+6,shade(skin,.70),2) for x in(3,4)]
    if n in(1,3): [fill(HEAD[k],hair,y0=6,j=8) for k in("front",)]; [px(u+x,v+6,shade(skin,.6),2) for x in(3,4)]; px(u,v+5,hair);px(u+7,v+5,hair)           # beard
    if n in(4,5) or side=="enemy" and n==0:                       # balaclava
        c=(34,35,36) if side=="enemy" else (70,72,52)
        for k in SIDES: fill(HEAD[k],c,y0=5,j=3)
        for k in("right","left","back"): fill(HEAD[k],c,j=3)
    # helmet, headset or cap on the outer layer
    hc=pal[0] if n!=2 else (44,60,44) if side=="friend" else (120,28,26)
    if n==2:                                                      # beret
        fill(HAT["top"],hc,j=4)
        for k in SIDES: fill(HAT[k],hc,y1=2,j=4)
        for y in range(2,4): px(HAT["right"][0]+3,HAT["right"][1]+y,hc); px(HAT["right"][0]+4,HAT["right"][1]+y,hc)
        px(HAT["front"][0]+5,HAT["front"][1]+1,(214,180,70),0)
    else:
        camo(HAT["top"])
        for k,d in zip(SIDES,(4,2,4,4)): camo(HAT[k],0,d)
        for k in("right","left"): x=HAT[k][0]; [px(x+3,HAT[k][1]+y,(40,40,38)) for y in range(4,7)]; [px(x+a,HAT[k][1]+b,(46,47,44)) for a in(3,4) for b in(3,4)]
        fx,fy=HAT["front"][:2]; px(fx+3,fy,(30,30,30));px(fx+4,fy,(30,30,30))
        if n in(0,3): [px(fx+x,fy+1,(30,46,60) if x%3 else (60,90,110),2) for x in range(1,7)]                 # goggles pushed up
        if n==5: [px(fx+x,fy+y,(24,28,32) if y==3 else (40,70,96),2) for x in range(1,7) for y in(3,4)]        # goggles down
    # body
    for k in BODY: camo(BODY[k])
    b=BODY["front"]; px(b[0]+3,b[1],skin,3);px(b[0]+4,b[1],skin,3)
    for k in SIDES: fill(BODY[k],(44,38,30),y0=10,y1=11,j=3)
    px(b[0]+3,b[1]+10,(170,150,90),0);px(b[0]+4,b[1]+10,(170,150,90),0)
    for k in SIDES: fill(JACKET[k],vest,y0=2 if k in("right","left") else 1,y1=9,j=4)
    f=JACKET["front"]
    for x in(1,6): px(f[0]+x,f[1],vest);px(JACKET["back"][0]+x,f[1],vest)
    for x0 in(0,3,6):
        for y in range(5,8): px(f[0]+x0,f[1]+y,shade(vest,1.28),3); px(f[0]+min(7,x0+1),f[1]+y,shade(vest,1.16),3)
        px(f[0]+x0,f[1]+5,shade(vest,.7),2); px(f[0]+min(7,x0+1),f[1]+5,shade(vest,.7),2)
    px(f[0]+5,f[1]+2,BAND[side],0);px(f[0]+6,f[1]+2,BAND[side],0); px(f[0]+1,f[1]+2,(26,27,28));px(f[0]+1,f[1]+3,(26,27,28)); px(f[0]+1,f[1]+1,(26,27,28))
    k=JACKET["back"]; fill(k,shade(vest,1.12),1,7,2,8); fill(k,shade(vest,.8),1,7,5,6)
    for i,(a,s) in enumerate(ARMS):
        for k in a: camo(a[k])
        for k in SIDES: fill(a[k],(48,46,40) if n%2 else skin,y0=10,j=4); fill(s[k],BAND[side],y0=2,y1=4,j=4); fill(s[k],shade(pal[1],.9),y0=6,y1=7) if n%3==0 else None
        fill(a["bottom"],(48,46,40) if n%2 else skin,j=4)
        for k in SIDES: fill(s[k],(40,39,36),y0=9,y1=11,j=3) if n%2 else None
    for a,s in LEGS:
        for k in a: camo(a[k])
        for k in SIDES: fill(a[k],(96,72,48) if side=="friend" else (30,29,29),y0=9,j=4); fill(a[k],(34,30,27),y0=11,j=2)
        fill(a["bottom"],(34,30,27),j=2); fill(s["front"],(42,43,40),y0=4,y1=6,x0=0,x1=4,j=3)
        o=s["right"] if a is LEGS[0][0] else s["left"]; fill(o,vest,1,3,1,4,3)
    Image.fromarray(im).save(os.path.join(OUT,"%s_%d.png"%(side,n)))
def show(path):
    """Front and back of every skin, flat."""
    W=Image.new("RGBA",(12*18,2*36),(150,170,190,255))
    for i in range(12):
        s=Image.open(os.path.join(OUT,"%s_%d.png"%("friend" if i<6 else "enemy",i%6)))
        for j,k in enumerate(("front","back")):
            def put(b,o,x,y):
                for q in(b,o): u,v,w,h=q[k]; t=s.crop((u,v,u+w,v+h)); W.paste(t,(i*18+x,j*36+2+y),t)
            put(HEAD,HAT,5,0);put(BODY,JACKET,5,8);A=ARMS if k=="front" else ARMS[::-1];L=LEGS if k=="front" else LEGS[::-1];put(*A[0],1,8);put(*A[1],13,8);put(*L[0],5,20);put(*L[1],9,20)
    W.resize((W.width*8,W.height*8),0).convert("RGB").save(path)
if __name__=="__main__":
    import sys
    for side in("friend","enemy"): [make(side,n) for n in range(6)]
    if len(sys.argv)>1: show(sys.argv[1])
