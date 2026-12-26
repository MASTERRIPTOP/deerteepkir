"""Inventory pictures of the Bulldog and its four grenades, rendered from the model."""
import os; os.environ["JET"]="bulldog"
import numpy as np
from PIL import Image
import preview_mesh as PM
A=PM.A
def cut(view,size,gain=1.5,turn=0):
    shot=lambda bg:np.array(view(bg),float)
    m=np.abs(shot((0,0,0))-shot((255,255,255))).max(2)<250; a=np.clip(shot((90,110,125))*gain+10,0,255)
    im=Image.fromarray(np.uint8(np.dstack([a,m*255])),"RGBA")
    if turn: im=im.rotate(turn,expand=True,resample=Image.BICUBIC)
    im=im.crop(im.getbbox()); s=max(im.size); q=Image.new("RGBA",(s,s)); q.paste(im,((s-im.width)//2,(s-im.height)//2)); q=q.resize((size,size),Image.BOX)
    p=np.array(q); p[...,3]=np.where(p[...,3]>90,255,0); return p
p=cut(lambda bg:PM.view(52,14,640,640,gear=False,pose={"sight":-90},bg=bg),64,1.9); Image.fromarray(p).save(A+"/textures/item/bulldog.png")
ALL=dict(PM.F); PM.F.clear(); PM.F["round_0"]=ALL["round_0"]
TINT={"vog25":(.62,.68,.50),"vog25p":(.98,.82,.28),"vg40tb":(.95,.30,.24),"gdm40":(.55,.78,1.)}
for k,t in TINT.items():
    p=cut(lambda bg:PM.view(90,8,480,480,gear=False,bg=bg),32,1.25,turn=-45).astype(float); p[...,:3]=np.clip(p[...,:3]*np.array(t),0,255); Image.fromarray(np.uint8(p)).save(A+"/textures/item/%s.png"%k)
PM.F.clear(); PM.F.update(ALL)
