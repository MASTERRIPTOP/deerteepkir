# -*- coding: utf-8 -*-
"""Cloaks: the cloth is painted here and hung by the game (physics/Cloth), collars, hoods and clasps are small meshes. python3 gen_cloaks.py [ids] [sheet FILE]
A sheet is 192 by 96 texels: grey to be dyed, colour that stays, what glows; the upper half is the outside, the lower half the lining. Across: from the right front edge round the back to the left one. Down: neck, shoulder at 10, hem."""
import sys,os,math,json
import numpy as np
from PIL import Image
import suitkit
from suitkit import *
import gen_style as ST
W_,H_=64,48; GOLD="d8a83c"; ERM="f2efe6"; T="torso"
def col(c): return np.array(hx(c),float)
class Sheet:
    def __init__(s,seed):
        s.r=np.random.default_rng(seed); s.tint=np.zeros((2*H_,W_,4)); s.over=np.zeros((2*H_,W_,4)); s.glow=np.zeros((2*H_,W_,4)); s.x,s.y=np.meshgrid(np.arange(W_),np.arange(H_))
    def noise(s,sx,sy,k=1.):
        a=s.r.random((H_//max(1,int(sy))+3,W_//max(1,int(sx))+3)); yy=s.y/sy; xx=s.x/sx; i,j=yy.astype(int),xx.astype(int); u,v=xx-j,yy-i; u=u*u*(3-2*u); v=v*v*(3-2*v)
        return ((a[i,j]*(1-u)+a[i,j+1]*u)*(1-v)+(a[i+1,j]*(1-u)+a[i+1,j+1]*u)*v-.5)*2*k
    def folds(s,n=7,k=.13,ph=0):                             # the cloth falls in folds that open towards the hem
        t=s.x/W_; d=np.clip((s.y-8)/(H_-8),0,1); q=np.sin(t*2*np.pi*n+ph+.5*np.sin(s.y*.09))*d; return 1+k*q-.10*np.clip(-q,0,1)
    def wool(s,rough=.07,folds=(7,.13,0),inside=.62):         # both faces in grey
        for half,b in((0,1.),(1,inside)):
            g=b*(s.folds(*folds)+s.noise(5,7,.05)+s.noise(2,2,.03)+rough*s.r.normal(0,.5,(H_,W_))); g*=np.where(s.y<2,.80,1)*np.where(s.y==10,.93,1)*np.where(s.y>=H_-1,.74,1); g=np.round(np.clip(g,.15,1.18)*16)/16; s.tint[half*H_:(half+1)*H_]=np.dstack([np.clip(232*g,0,255)]*3+[np.full((H_,W_),255.)])
    def lining(s,c,k=1.):                                    # another colour inside, which is not dyed
        g=k*(s.folds(9,.12,1)+s.noise(4,6,.06)+.05*s.r.normal(0,.5,(H_,W_))); a=np.clip(col(c)[None,None]*g[...,None],0,255); s.over[H_:]=np.dstack([a,np.full((H_,W_),255.)])
    def lay(s,m,c,half=0,k=None):                            # a colour where the mask says so
        k=1+.05*s.r.normal(0,1,(H_,W_)) if k is None else k; a=np.clip(col(c)[None,None]*k[...,None],0,255); q=s.over[half*H_:(half+1)*H_]; q[m]=np.dstack([a,np.full((H_,W_),255.)])[m]
    def shine(s,m,c): s.glow[:H_][m]=(*col(c),255); s.lay(m,c)
    def dark(s,m,k):                                         # shade of the dyed cloth
        for h in(0,1): q=s.tint[h*H_:(h+1)*H_]; q[m,:3]*=k
    def hole(s,m):
        for h in(0,1):
            for a in(s.tint,s.over,s.glow): a[h*H_:(h+1)*H_][m]=0
    def hem(s,deep,step=3,tooth=.5):                         # a worn edge
        n=s.r.integers(0,deep+1,W_//step+2); d=np.array([n[x//step]+(s.r.random()<tooth) for x in range(W_)]); s.hole(s.y>=H_-d[None,:]); return d
    def edge(s,w=1): return (s.x<w)|(s.x>=W_-w)|(s.y>=H_-w)
    def save(s,n):
        a=np.clip(np.concatenate([s.tint,s.over,s.glow],1),0,255).round().astype(np.uint8); a[a[...,3]==0]=0; os.makedirs(A+"/textures/entity",exist_ok=True); Image.fromarray(a).save(A+"/textures/entity/cloak_%s.png"%n,optimize=True)
def paint(s,rows,x0,y0,pal,k=1,glow=False):                  # a badge, texel by texel; one letter one colour
    for j,l in enumerate(rows):
        for i,ch in enumerate(l):
            if ch in pal:
                m=(s.x>=x0+i*k)&(s.x<x0+i*k+k)&(s.y>=y0+j*k)&(s.y<y0+j*k+k); (s.shine if glow else s.lay)(m,pal[ch])
C={}
def cloak(f): C[f.__name__]=f; return f
W="ffffff"; G1="d0d0d0"
def clasp(k,c=GOLD,y=22.3,z=-3.1): k.pair(T,(1.9,y,z),(1.4,1.4,.7),"metal",c); k.box(T,(-2,y+.4,z-.05),(4,.5,.5),"metal",c); 
def hood(k,mat="cloth",c=W,part="torsoTint"):                 # thrown back, it lies on the shoulders
    k.box(part,(-4.6,22.6,2.6),(9.2,3.0,2.6),mat,c); k.box(part,(-3.8,21.2,3.4),(7.6,2.4,2.0),mat,c); k.box(part,(-2.4,19.8,3.8),(4.8,1.8,1.4),mat,c); k.box(part,(-5.0,23.4,-2.4),(1.4,1.8,5.6),mat,c); k.box(part,(3.6,23.4,-2.4),(1.4,1.8,5.6),mat,c)
def collar(k,h=3,mat="cloth",c=W,part="torsoTint",open_=1.6): # stands round the neck
    k.box(part,(-4.7,23.2,2.4),(9.4,h,1),mat,c); k.pair(part,(4.1,23.2,-2.6),(1,h,5.4),mat,c); k.pair(part,(open_,23.0,-3.2),(4.4-open_,h*.7,.9),mat,c)
def fur(k,c=ERM): 
    k.box(T,(-5.2,22.8,1.8),(10.4,2.6,2.4),"grass",(c,"e2ddd0","cfc9ba","f8f6f0")); k.pair(T,(3.6,22.8,-3.0),(1.8,2.6,5.4),"grass",(c,"e2ddd0","cfc9ba","f8f6f0")); k.pair(T,(1.4,22.4,-3.6),(3.2,2.4,1.4),"grass",(c,"e2ddd0","cfc9ba","f8f6f0"))
@cloak
def poncho(s,k):                                             # the soldier's cape: tarpaulin, seams, buttons, stains of two kinds, a hood
    s.wool(.05,(5,.10,0),.70); n=s.noise(9,8)+.5*s.noise(4,3); s.dark(n>.34,.72); s.dark(n<-.42,1.12); s.dark((s.x==31)|(s.y==26)&(s.x>14)&(s.x<50),.70); s.lay((s.x%62==1)&(s.y>12)&(s.y%7==0),"2b2d27"); s.lay((s.y==H_-2)&(s.x%9<2),"3a3c33"); s.hem(1,8,.1)
    hood(k,"cloth"); k.pair(T,(1.2,20.6,-3.0),(.6,2.6,.6),"strap","3a3c33"); k.pair(T,(1.1,19.9,-3.1),(.8,.8,.7),"metal","6c716c")
@cloak
def cape(s,k): s.wool(.08,(7,.15,0),.60); s.dark(s.y>H_-5,.86); s.dark((s.x+s.y*3)%23==0,.93); s.hem(1,4,.35); collar(k,1.4); clasp(k,"9a8a60")
@cloak
def ragged(s,k):                                             # has seen the Zone: holes, a patch, a hem in shreds
    s.wool(.14,(6,.16,.8),.55); s.dark(s.noise(8,9)>.30,.76); m=(s.x>38)&(s.x<48)&(s.y>24)&(s.y<33); s.lay(m,"6b5a42"); s.lay(m&((s.x<40)|(s.x>46)|(s.y<26)|(s.y>31))&((s.x+s.y)%2==0),"c8b890")
    d=s.hem(9,3,.6); [s.hole(((s.x-a)**2/(w*w)+(s.y-b)**2/(h*h))<1) for a,b,w,h in((14,30,2.2,3.4),(24,38,1.6,2.8),(52,28,1.8,2.4),(33,18,1.3,1.6))]; s.dark(s.y>H_-14,.82); hood(k,"cloth"); k.box(T,(-2.4,21.9,-3.0),(4.8,.7,.6),"leather","5a4630"); k.box(T,(-.6,21.7,-3.3),(1.2,1.1,.6),"metal","7c7a70")
@cloak
def officer(s,k):                                            # parade: gold braid, red silk inside
    s.wool(.03,(8,.12,0)); s.lining("a01f24"); e=s.edge(3)&~s.edge(1); s.lay(e&((s.x+s.y)%4<3),GOLD); s.lay((s.y==10)|(s.y==12),GOLD); s.lay((s.y>10)&(s.y<12)&(s.x%4<2),"8a6420"); collar(k,2.6); k.pair("torsoTint",(4.4,24.0,-2.4),(4.6,.8,4.8),"cloth",W); k.pair(T,(5.0,24.5,-1.8),(3.4,.6,3.6),"cloth",GOLD); k.pair(T,(8.2,22.8,-2),(.9,1.8,4),"grass",(GOLD,"b88a2c","e8c25a","8a6420")); clasp(k)
@cloak
def winter(s,k):                                             # white sheepskin, fur all round
    s.wool(.06,(6,.10,0),.80); n=s.noise(8,7); s.dark(n>.36,.86); f=s.edge(4); s.lay(f,ERM,k=.90+.16*s.r.random((H_,W_))); s.lining("cfc4ae"); s.lay(s.edge(3),ERM,1,k=.84+.16*s.r.random((H_,W_))); s.hem(1,2,.5); fur(k); hood(k,"cloth"); k.pair(T,(1.2,20.4,-3.2),(.7,2.6,.6),"leather","7a5230")
@cloak
def leshy(s,k):                                              # strips of net and grass: he is a bush
    r=s.r; P=("5a6a34","46552a","6f6a3a","39452a","7c7a44","4c4a2a"); s.wool(.15,(5,.05,0),.5); s.tint[...,:3]*=.55; L=np.full((H_,W_),-1)
    for y in range(-4,H_,3):
        for x in range(0,W_,2): n=int(r.integers(6,13)); c=int(r.integers(0,6)); L[max(0,y):max(0,y+n),x:x+2]=c
    for c in range(6): s.lay(L==c,P[c],k=.78+.42*r.random((H_,W_)))
    s.lay(r.random((H_,W_))<.025,"a8a258"); s.hem(8,2,.7); g=lambda *b:k.box(T,*b,"grass",P[:4]); g((-5.6,22.2,1.8),(11.2,3.4,3.2)); g((-8.8,23.4,-2.8),(4.6,1.8,6)); g((4.2,23.4,-2.8),(4.6,1.8,6)); g((-3.6,20.6,3.4),(7.2,2.4,2.2)); k.pair(T,(1.0,21.4,-3.4),(3.6,2.4,1.2),"grass",P[:4])
@cloak
def banner(s,k): s.wool(.04,(6,.10,0),.72); s.dark(s.edge(1),.70); s.lay((s.y==9)&(s.x%6==0),GOLD); collar(k,1.2); clasp(k,"c8ccd0")          # the own flag is sewn on by the game
@cloak
def knight(s,k):                                             # quartered, a sword on a shield
    s.wool(.04,(6,.12,0)); s.lining("3a3e44"); q=((s.x<32)^(s.y<27)); s.lay(q,"d8d4c4",k=s.folds(6,.12,0)*(1+.04*s.r.normal(0,1,(H_,W_)))); s.lay(s.edge(2),GOLD); s.lay(((s.x==31)|(s.x==32)|(s.y==26)|(s.y==27))&(s.y>10),GOLD)
    R=["..aaaaaaaaaa..",".abbbbbbbbbba.",".abbbbwwbbbba.",".abbbbwwbbbba.",".abbbbwwbbbba.",".abbbbwwbbbba.",".abbbbwwbbbba.",".abbbbwwbbbba.",".abggggggggba.",".abbbbggbbbba.","..abbbggbbba..","...abbggbba...","....abbbba....",".....aaaa....."]; paint(s,R,25,17,dict(a="2b2d31",b="7a1f22",w="e8ecee",g=GOLD)); k.pair(T,(4.0,23.6,-2.8),(5.2,1.6,5.8),"metal","8d9599"); k.pair(T,(8.4,21.6,-2.6),(1.0,2.6,5.4),"metal","7b8387"); collar(k,1.2); clasp(k,"c8ccd0")
@cloak
def night(s,k): s.wool(.02,(9,.16,0)); s.lining("a8141c",1.05); s.dark(s.y>H_-8,.80); d=[3+int(5*abs(math.sin(x*math.pi/9.14))) for x in range(W_)]; s.hole(s.y>=H_-np.array(d)[None,:]+2); collar(k,5.0,"cloth",W,"torsoTint",2.2); k.box(T,(-4.2,23.4,1.9),(8.4,4.4,.6),"cloth","a8141c"); k.pair(T,(3.6,23.4,-2.2),(.6,4.4,4.2),"cloth","a8141c"); clasp(k,"c8ccd0"); k.box(T,(-.8,22.2,-3.5),(1.6,1.6,.6),"led","c8141c",solid=False)      # high collar, blood red inside
@cloak
def royal(s,k):                                              # velvet and ermine
    s.wool(.05,(8,.16,0)); s.dark((s.x*7+s.y*5)%31==0,1.14); s.lining(ERM); sp=(s.y%6==2)&((s.x+(s.y//6%2)*4)%8==3)|(s.y%6==3)&((s.x+(s.y//6%2)*4)%8==3); s.lay(sp,"1c1c1e",1); m=s.edge(5); s.lay(m,ERM,k=.92+.12*s.r.random((H_,W_))); s.lay(m&sp,"1c1c1e"); s.lay(s.edge(6)&~m,GOLD); s.lay((s.y<=11),ERM,k=.92+.12*s.r.random((H_,W_))); s.lay((s.y<=11)&sp,"1c1c1e"); s.lay(s.y==12,GOLD)
    R=["g.g.g.g","ggggggg",".ggrgg.",".ggggg."]; [paint(s,R,x,y,dict(g=GOLD,r="c8342c")) for x,y in((14,20),(28,18),(43,20),(21,31),(36,31))]; fur(k); k.pair(T,(4.6,23.8,-3),(4.8,1.4,6.2),"grass",(ERM,"e2ddd0","cfc9ba","f8f6f0")); clasp(k); k.box(T,(-1.2,21.8,-3.7),(2.4,2.4,.8),"metal",GOLD); k.box(T,(-.6,22.4,-4.0),(1.2,1.2,.6),"led","c8342c",solid=False)
@cloak
def monocloak(s,k):                                          # MONOLITH: black, edges of light, the stone on the back
    L="58b8ff"; s.wool(.03,(7,.12,0),.6); s.lining("14161a"); s.lay(s.edge(3)&~s.edge(1),"15171b"); s.shine((s.edge(2)&~s.edge(1))&((s.x+s.y)%5<4),L); s.lay((s.y>=9)&(s.y<=12),"15171b"); s.shine((s.y==11)&(s.x%8<6),L)
    R=["......d......",".....dLd.....",".....dLd.....","....dLLLd....","....dLwLd....","...dLLwLLd...","...dLLwLLd...","..dLLLwLLLd..","..dLLwwwLLd..","..ddLLwLLdd..","....ddddd....","..dLLLLLLLd..","...ddddddd..."]
    for j,l in enumerate(R):
        for i,ch in enumerate(l):
            m=(s.x==26+i)&(s.y==18+j)
            if ch=="d": s.lay(m,"0c0e11")
            if ch in"Lw": s.shine(m,L if ch=="L" else "dff2ff")
    k.pair(T,(4.0,23.7,-2.7),(5.0,1.3,5.6),"hard","23262b"); k.pair(T,(5.4,24.7,-1.8),(2.4,.6,3.8),"led",L,solid=False); k.pair(T,(8.4,21.4,-2.5),(.9,2.7,5.2),"hard","2c3036"); collar(k,3,"hard","1b1d21",T); k.box(T,(-1.2,22.0,-3.6),(2.4,1.2,.7),"hard","2c3036"); k.box(T,(-.7,22.3,-3.9),(1.4,.6,.5),"led",L,solid=False)
def make(n):
    s=Sheet(sum(map(ord,n))*7); k=Kit("a_"+n); C[n](s,k); s.save(n); return s,k.write()
DYE=dict(poncho=(107,112,72),cape=(150,104,62),ragged=(110,108,98),officer=(38,52,92),winter=(232,232,228),leshy=(107,112,72),banner=(232,232,228),knight=(47,85,176),night=(28,30,33),royal=(168,28,44),monocloak=(34,37,42))
if __name__=="__main__":
    todo=[a for a in sys.argv[1:] if a in C] or list(C); [make(n) for n in todo]
