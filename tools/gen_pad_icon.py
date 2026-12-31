"""The launch pad in the inventory: a small picture of the pad as it is laid out of blocks, with the rocket's place between the arms. python3 gen_pad_icon.py"""
import os
import numpy as np
from PIL import Image,ImageDraw
B={}
def fill(x0,y0,z0,x1,y1,z1,c):
    for x in range(x0,x1+1):
        for y in range(y0,y1+1):
            for z in range(z0,z1+1): B[x,y,z]=c
G,S,Y,R,W,D,L,O,F=(92,98,104),(158,160,158),(240,196,60),(196,52,44),(228,230,228),(58,62,68),(96,170,220),(236,130,40),(255,240,190)
fill(-9,-1,-9,9,-1,9,G); fill(-5,-1,-5,5,-1,5,S); fill(-1,-1,2,1,-1,7,(34,34,38)); [fill(i,-1,z,i,-1,z,Y if i%4<2 else D) for i in range(-9,10) for z in(-9,9)]; [fill(x,-1,i,x,-1,i,Y if i%4<2 else D) for i in range(-9,10) for x in(-9,9)]
[fill(x,0,z,x,1,z,Y) for x in(-3,3) for z in(-3,3)]
for y in range(0,29):
    c=R if y//4%2==0 else W; [fill(x,y,z,x,y,z,c) for x in(5,7) for z in(-1,1)]; fill(6,y,0,7,y,0,G)
    if y%7==0: fill(5,y,-1,7,y,1,S)
for y in(7,14,22): fill(2,y,0,4,y,0,Y)
fill(-8,0,-7,-6,3,-5,W); fill(-8,1,-7,-6,1,-5,O); fill(-8,0,-3,-6,3,-1,L); [fill(x,0,z,x,6,z,D) for x in(-8,8) for z in(-8,8)]; [fill(x,7,z,x,7,z,F) for x in(-8,8) for z in(-8,8)]
k=14; im=Image.new("RGBA",(44*k,52*k)); d=ImageDraw.Draw(im); P=lambda x,y,z:((x-z)*k*.87+22*k,(x+z)*k*.5-y*k+36*k)
for (x,y,z),c in sorted(B.items(),key=lambda q:(q[0][0]+q[0][2],q[0][1])):
    sh=lambda f:tuple(int(min(255,v*f)) for v in c); a=lambda *q:P(x+q[0],y+q[1],z+q[2])
    d.polygon([a(0,1,0),a(1,1,0),a(1,1,1),a(0,1,1)],fill=sh(1.12)); d.polygon([a(0,0,1),a(1,0,1),a(1,1,1),a(0,1,1)],fill=sh(.86)); d.polygon([a(1,0,0),a(1,0,1),a(1,1,1),a(1,1,0)],fill=sh(.66))
im=im.crop(im.getbbox()); src=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),"icons.py"),encoding="utf-8").read(); g={"np":np,"Image":Image}; exec(src[src.index("def sprite("):src.index("sprite(im,int(")],g)
g["sprite"](im,32).save(os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b/textures/item/launch_pad.png"))
