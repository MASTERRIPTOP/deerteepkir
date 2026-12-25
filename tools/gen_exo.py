# -*- coding: utf-8 -*-
"""Exoskeletons worn over any armour, their folded shape as an item, injectors and modules. python3 gen_exo.py [sheet]"""
import sys, suitkit, gen_suits as gs
from suitkit import *
DK="1f2224"; STEEL="8a9296"; S={}; JOINT["front"]=JOINT["torso"]; C_=dict(scout=("4b545a","23272a","5fd0ff"),assault=("565c44","24281f","ff9a3a"),heavy=("6a4a30","7a8084","58d888"),engineer=("c89a34","2a2a26","ffe08a"))
def fr(f): S[f.__name__]=f; return f
def feet(k,c,big=0): k.pair("shin",(-.2-big,-.2,-3.4-big),(4.5+2*big,.7,6.4+2*big),"rubber","17191a"); k.pair("shin",(3.9,.4,-1.6),(1.1,1.6,3.2),"metal",c); k.pair("shin",(-.2,1.6,-2.5),(4.4,.6,5),"strap","25282a")
def harness(k,c="2b2e2f",y=13): k.pair("front",(1.6,y,-2.9),(1.1,11,.6),"strap",c); k.box("front",(-3.6,18.6,-3),(7.2,.8,.6),"strap",c); k.box("front",(-.9,18.2,-3.4),(1.8,1.6,.8),"poly",DK); k.pair("front",(1.6,23.8,-2.6),(1.1,.6,5.6),"strap",c)
@fr
def scout(k):
    C="4b545a"; gs.exo(k,C,"23272a",lit="5fd0ff",big=.8); feet(k,C); harness(k); k.box("torso",(-2.4,15.2,4.6),(4.8,5,1.8),"hard",C,on={"back":[area(.35,.12,.65,.22,"5fd0ff",True),slots(5,.5,.85)]}); k.pair("torso",(1,13.6,4.6),(1.2,1.8,1.4),"poly",DK)
    k.pair("arm",(8.7,19.4,-1.2),(.6,2.2,2.4),"hard","5a646a"); k.pair("thigh",(5.1,8,-1),(.6,2.4,2),"hard","5a646a")
@fr
def assault(k):
    C="565c44"; gs.exo(k,C,"24281f",lit="ff9a3a",big=1.); feet(k,C); harness(k,"3a3d30"); k.box("torso",(-3,13.8,4.6),(6,7.6,2.4),"hard",C,on={"back":[seam((.33,.66)),area(.12,.1,.3,.22,"ff9a3a",True),slots(6,.72,.92)]}); k.pair("torso",(3,14.6,4.4),(1.2,6,1.6),"metal","6a7276"); k.pair("torso",(1,21.2,4.8),(1.4,1.4,1.4),"metal",DK)
    k.pair("arm",(4.4,22.2,-2.6),(4.8,1.6,5.2),"hard",C); k.pair("arm",(8.2,19.6,-2),(1.2,3,4),"hard",C,on={"right":bolts()}); k.pair("arm",(8.5,13.4,-1.6),(.9,3,3.2),"hard",C); k.pair("shin",(.4,3.2,-3),(3.4,3.2,1),"hard",C,on={"front":seam((.5,))}); k.pair("thigh",(5,7.4,-1.4),(.9,3.2,2.8),"hard",C)
    gs.hoses(k,[[(2.6,21.6,5.6),(4.4,22.8,4),(6.4,23,2)],[(-2.6,21.6,5.6),(-4.4,22.8,4),(-6.4,23,2)]],.5)
@fr
def heavy(k):
    C="6a4a30"; P="7a8084"; gs.exo(k,P,"2a2c2c",lit="58d888",big=1.25); feet(k,P,.4); harness(k,"2e2a24",12.6); k.box("torso",(-3.6,13,4.6),(7.2,9.4,2),"hard",P,on={"back":[seam((.3,.7)),bolts()]})
    k.tube("torso",[(2.2,13.2,7.4),(2.2,21.6,7.4)],1.4,"hard",C); k.tube("torso",[(-2.2,13.2,7.4),(-2.2,21.6,7.4)],1.4,"hard",C); k.pair("torso",(1.6,21.6,6.8),(1.2,1.2,1.2),"metal",STEEL); k.box("torso",(-1,14.4,6.4),(2,1.4,3),"strap","1d1f20"); k.box("torso",(-1.2,18.6,6.4),(2.4,1.8,1.2),"poly",DK,on={"back":area(.2,.25,.8,.7,"58d888",True)})
    k.pair("arm",(4,22.4,-3.2),(5.8,2.2,6.4),"hard",P,on={"right":seam((.5,))}); k.pair("arm",(8.6,18.4,-2.6),(1.6,4.6,5.2),"hard",P,on={"right":[bolts(),area(.0,.8,1,.92,"d8a83a")]}); k.pair("arm",(8.4,12.6,-2.4),(1.6,4.2,4.8),"hard",C,on={"right":bolts()}); k.pair("arm",(4,12.4,-2.9),(4.6,3,.8),"hard",P)
    k.pair("thigh",(5.2,6.8,-2),(1.4,4.4,4),"hard",C,on={"right":bolts()}); k.pair("thigh",(.4,7.6,-3.1),(3.6,3.6,1),"hard",P); k.pair("shin",(.2,2.4,-3.4),(3.8,4.2,1.4),"hard",P,on={"front":[seam((.4,)),area(0,.82,1,.94,"d8a83a")]}); k.pair("shin",(5,1.4,-1.6),(1.2,3.6,3.2),"hard",C)
    k.box("front",(-3.2,13.6,-4),(6.4,4,1.2),"hard",P,on={"front":[seam((.45,)),bolts()]}); k.box("front",(-2.4,11.4,-3.8),(4.8,1.8,1),"hard",C)
    gs.hoses(k,[[(2.2,22.8,7.4),(4,24.2,5),(7,24.4,2)],[(-2.2,22.8,7.4),(-4,24.2,5),(-7,24.4,2)],[(3.4,13.4,6.6),(5,12,5),(5.6,11.2,2)],[(-3.4,13.4,6.6),(-5,12,5),(-5.6,11.2,2)]],.5)
@fr
def engineer(k):
    C="c89a34"; gs.exo(k,C,"2a2a26",lit="ffe08a",big=1.); feet(k,C); harness(k,"33352c"); k.box("torso",(-3.2,13.4,4.6),(6.4,6.4,2.8),"hard","4a5054",on={"back":[area(.1,.12,.9,.5,"3a4044"),area(.44,.55,.56,.92,"58d888"),area(.32,.67,.68,.8,"58d888")]}); k.pair("torso",(3.1,14,4.8),(1.4,3.4,2.2),"pouch","4a5038")
    k.box("torso",(3.6,20.4,4.2),(1.6,2,1.6),"metal",DK); k.box("torso",(4,22.2,4.4),(1,8,1),"metal",C); k.box("torso",(3.6,29.6,4),(1.8,1.6,1.8),"metal",DK); k.box("torso",(4,30,-3.6),(1,1,7.8),"metal",C); k.box("torso",(3.6,29.7,-4.8),(1.8,1.6,1.6),"metal",DK); k.pair("torso",(0,0,0),(0,0,0),"metal",C) if 0 else None; k.box("torso",(3.7,28.2,-4.6),(.6,1.8,.6),"metal",STEEL); k.box("torso",(4.7,28.2,-4.6),(.6,1.8,.6),"metal",STEEL)
    k.box("torso",(-5.4,22.4,2.6),(1.8,1.8,2),"poly",DK); k.box("torso",(-5.2,22.6,2.3),(1.4,1.4,.6),"led","ffe9b0",solid=False); k.pair("arm",(8.4,13.4,-1.8),(1,3.2,3.6),"hard",C); k.pair("shin",(.6,4.6,-3),(2.9,2,1),"hard",C)
def make(n): k=Kit("x_"+n); S[n](k); return k.write()
# ================================================================= things in the hand and on the ground: the same boxes as a model of the game
FACE={(0,0,-1):"north",(0,0,1):"south",(1,0,0):"east",(-1,0,0):"west",(0,1,0):"up",(0,-1,0):"down"}
def model(k,name,display,tex=None):
    """Every quad becomes an element with one face."""
    E=[]
    for g,q in k.G.items():
        for f in q:
            v=[k.V[i-1]*16 for i in f]; u=[k.U[i-1] for i in f]; n=tuple(int(round(c)) for c in k.N[f[0]-1]); lo=np.min(v,0)+(8,0,8); hi=np.max(v,0)+(8,0,8); fc={"uv":[round(float(u[0][0]*16),4),round(float((1-u[0][1])*16),4),round(float(u[2][0]*16),4),round(float((1-u[2][1])*16),4)],"texture":"#0"}
            if n[1]: fc["rotation"]=180
            e={"from":[round(float(c),3) for c in lo],"to":[round(float(c),3) for c in hi],"faces":{FACE[n]:fc}}
            if g.endswith("Glow"): e["light_emission"]=15; e["shade"]=False
            E.append(e)
    json.dump({"textures":{"particle":tex,"0":tex},"display":display,"elements":E},open(A+"/models/item/%s.json"%name,"w"),separators=(",",":")); return len(E)
def item(name,mod): json.dump({"model":{"type":"minecraft:model","model":"monolith_f35b:item/"+mod}},open(A+"/items/%s.json"%name,"w"))
def tr(r=(0,0,0),t=(0,0,0),s=1): return {"rotation":list(r),"translation":list(t),"scale":[s]*3}
FOLD=dict(gui=tr((18,205,0),(0,-.4,0),.98),ground=tr((0,0,0),(0,3.4,0),1.25),fixed=tr((0,180,0),(0,0,0),.9),thirdperson_righthand=tr((60,0,0),(0,2,2),.55),firstperson_righthand=tr((0,160,0),(0,2.4,-1),.62),firstperson_lefthand=tr((0,160,0),(0,2.4,-1),.62))
def folded(n):
    """The frame as it stands on the ground: shins against thighs, arms round the back unit, tied with its own belts."""
    C,D_,L=C_[n]; P=C if n!="heavy" else "7a8084"; k=Kit("xf_"+n); b=k.box; big=n=="heavy"
    b("pal",(-3.5,2.6,.5),(7,8.4,3.6),"hard",P,on={"back":[seam((.33,.7)),slots(6,.74,.92),area(.12,.08,.34,.2,L,True)]}); b("pal",(-1.2,10.6,1),(2.4,2,1.6),"metal",D_); b("pal",(-5.6,11.4,1.2),(11.2,1.2,1.4),"metal",P)
    for s in(-1,1):
        x=lambda v,w:(v if s>0 else -v-w); q=lambda v,y,z,w,h,d,m,c,**kw:b("pal",(x(v,w),y,z),(w,h,d),m,c,**kw)
        q(3.8,3.4,-.2,1.4,7.4,1.8,"hard",C); q(3.6,1.8,-.8,1.8,2.4,2.6,"metal",D_); q(5.3,2.3,-.1,.5,1.2,1.2,"led",L,solid=False); q(3.9,3.4,-2.6,1.2,7.2,1.6,"hard",C); q(3.4,10,-2.8,2,1.4,2.2,"metal",D_); q(1,.2,-3.6,3.2,.8,6.4,"rubber","17191a"); q(1.8,.8,-1.8,1.4,2.2,2,"metal",P); q(4.1,4.4,1.8,.7,6,.7,"metal","8a9296")
        q(1.2,5.2,-2.2,1,5.6,1.2,"hard",C); q(.9,10.2,-2.4,1.6,1.6,1.6,"metal",D_); q(.9,4,-2.4,1.6,1.6,1.6,"metal",D_); q(4.6,12,.2,2,1.6,3.4,"hard",C if not big else P)
        if big: q(1,3.4,4.1,2.2,7.6,2.2,"hard",C)
        if n=="engineer" and s>0: q(2,12.4,2.6,1,3.4,1,"metal",C); q(1.6,15.4,2.2,1.8,1,1.8,"metal",D_)
    b("pal",(-5.6,7,-3),(11.2,1,.6),"strap","25282a"); b("pal",(-1,6.6,-3.4),(2,1.8,.8),"poly",DK); b("pal",(-5.6,7,3.9),(11.2,1,.5),"strap","25282a")
    if n=="engineer": b("pal",(-1,6,4),(2,.8,.5),"led","58d888",solid=False); b("pal",(-.4,5.4,4),(.8,2,.5),"led","58d888",solid=False)
    return k
def pull(k,to):
    """The sheet goes to the textures of items; nothing else is left of the kit on the disk."""
    os.replace(A+"/textures/entity/suit_%s.png"%k.key,A+"/textures/item/%s.png"%to); [os.remove(A+"/meshes/suit_%s%s"%(k.key,e)) for e in(".obj","_parts.json")]
SHOT=dict(heal="58d888",adren="e8483c",guard="4ca8f0",cure="9a5ae0",fire="ff8a2a",night="b8e84a",lungs="4cd8d8",light="f0d04a",empty=None)
def shot(n):
    c=SHOT[n]; k=Kit("xi"); b=k.box; b("pal",(-1.5,3,-1.5),(3,8.5,3),"poly","2a2e31"); b("pal",(-1,4.4,-2),(2,5.6,.8),"led" if c else "poly",c or "15181a",solid=False); b("pal",(-2,4.4,-1),(.8,5.6,2),"led" if c else "poly",c or "15181a",solid=False); b("pal",(1.2,4.4,-1),(.8,5.6,2),"led" if c else "poly",c or "15181a",solid=False)
    b("pal",(-2,10.4,-2),(4,1.4,4),"poly",c or "5a6066"); b("pal",(-1.5,11.6,-1.5),(3,1.6,3),"poly","e8e8e2"); b("pal",(-.5,13,-.5),(1,1.2,1),"metal",STEEL); b("pal",(-2,2.4,-2),(4,1.2,4),"poly","1c1f21"); b("pal",(-1,1,-1),(2,1.6,2),"metal","6a7276"); b("pal",(-.3,-1.2,-.3),(.6,2.4,.6),"metal","d8dee2"); return k
INJ=dict(gui=tr((25,225,-38),(0,.2,0),1.05),ground=tr((0,0,90),(0,2,0),.6),fixed=tr((0,180,0),(0,0,0),1),thirdperson_righthand=tr((0,0,0),(0,3,1),.6),firstperson_righthand=tr((0,-90,55),(1.2,3.6,1),.62),firstperson_lefthand=tr((0,90,-55),(1.2,3.6,1),.62))
def gadget(n):
    """Modules: small boxes with a face of their own."""
    k=Kit("xm_"+n); b=k.box; L=dict(auto="58d888",filter="4cd8d8",thermal="ff6a3a",shield="4ca8f0",jump="f0d04a",magnet="e8483c",medic="58d888",repair="ffb04a",battery="7fd7a0")[n]; b("pal",(-4,-4,-1.5),(8,8,3),"hard","3a4246",on={"front":bolts()}); b("pal",(-4.5,-4.5,.5),(9,9,1.6),"poly","22272a"); f=lambda x,y,w,h,c,m="led",z=-2.2:b("pal",(x,y,z),(w,h,1),m,c,solid=m!="led")
    if n=="auto": [f(-3+i*2.1,-1.8,1.4,4.4,c) for i,c in enumerate(("58d888","e8483c","4ca8f0"))]; f(-3,-3.2,6,.9,"8a9296","metal")
    if n=="filter": f(-2.6,-2.6,5.2,5.2,"5a6468","metal"); [f(-1.8,-1.8+i*1.5,3.6,.8,"17191b","poly",-2.8) for i in range(3)]; f(2.6,2.6,.8,.8,L)
    if n=="thermal": f(-3,-1,6,2,"17191b","poly"); f(-2,-.6,1.6,1.2,L,z=-2.8); f(.6,-.6,1.6,1.2,"4a5a8a",z=-2.8); f(-3,2,6,.6,L); f(-3,-2.6,6,.6,"4a5a8a")
    if n=="shield": f(-2.5,-.5,5,3,L); f(-1.5,-2,3,1.5,L); f(-.5,-3,1,1,L)
    if n=="jump": f(-.5,-3,1,5,L); f(-1.5,1,3,1,L); f(-2.5,0,1,1,L); f(1.5,0,1,1,L)
    if n=="magnet": f(-2.8,-1.5,1.7,4,L); f(1.1,-1.5,1.7,4,L); f(-2.8,2,5.6,1.4,L); f(-2.8,-3,1.7,1.5,"e8e8e4","metal"); f(1.1,-3,1.7,1.5,"e8e8e4","metal")
    if n=="medic": f(-.9,-2.7,1.8,5.4,L); f(-2.7,-.9,5.4,1.8,L)
    if n=="repair": f(-.6,-3,1.2,4.4,L); f(-1.8,1,3.6,1.2,L); f(-1.8,2.2,1.2,1,L); f(.6,2.2,1.2,1,L)
    if n=="battery": f(-1.8,-3,3.6,5.2,"17191b","poly"); f(-.9,2.2,1.8,.8,"8a9296","metal"); [f(-1.2,-2.5+i*1.6,2.4,1,L,z=-2.8) for i in range(3)]
    return k
def cell():
    k=Kit("xm_cell"); b=k.box; b("pal",(-2.5,-5,-2.5),(5,10,5),"hard","3a4246"); b("pal",(-3,-3,-3),(6,1.4,6),"poly","22272a"); b("pal",(-3,2,-3),(6,1.4,6),"poly","22272a"); b("pal",(-1.2,-1.2,-3.2),(2.4,2.8,1),"led","5fd0ff",solid=False); b("pal",(-1.5,5,-1.5),(3,1,3),"metal","c8a04a"); return k
def flat(k,name,yaw=-28,pit=14):
    """A drawing of it for the slot, thirty-two texels."""
    q=lambda b:pic([k],yaw,pit,192,192,bg=b,body=False,ss=2); a,b=q((0,0,0)).astype(int),q((255,255,255)).astype(int); m=np.abs(a-b).max(2)<200; im=np.dstack([np.clip(q((60,64,70)).astype(float)*1.2+8,0,255),m*255]).astype(np.uint8); i=Image.fromarray(im,"RGBA"); i=i.crop(i.getbbox()); s=int(max(i.size)*1.04); o=Image.new("RGBA",(s,s)); o.paste(i,((s-i.width)//2,(s-i.height)//2)); a=np.array(o.resize((32,32),Image.BOX)); a[...,3]=np.where(a[...,3]>110,255,0); Image.fromarray(a).save(A+"/textures/item/%s.png"%name)
    json.dump({"parent":"minecraft:item/generated","textures":{"layer0":"monolith_f35b:item/"+name}},open(A+"/models/item/%s.json"%name,"w")); item(name,name); [os.remove(A+"/%s"%p) for p in("textures/entity/suit_%s.png"%k.key,"meshes/suit_%s.obj"%k.key,"meshes/suit_%s_parts.json"%k.key)]
if __name__=="__main__":
    K={n:make(n) for n in S}; JOINT["pal"]=(0,0,0); I=[]
    for n in S: f=folded(n).write(); print("folded",model(f,"exo_"+n,FOLD,"monolith_f35b:item/exo_"+n),"faces"); pull(f,"exo_"+n); item("exo_"+n,"exo_"+n); I.append((f,-25,14))
    first=None
    for n in SHOT:
        f=shot(n).write(); I.append((f,-28,10))
        if first is None: first=[len(q) for q in f.G.values()]; model(f,"injector",INJ,"monolith_f35b:item/inj_heal")
        if n=="empty": model(f,"inj_empty",INJ,"monolith_f35b:item/inj_empty")
        else: json.dump({"parent":"monolith_f35b:item/injector","textures":{"particle":"monolith_f35b:item/inj_"+n,"0":"monolith_f35b:item/inj_"+n}},open(A+"/models/item/inj_%s.json"%n,"w"))
        pull(f,"inj_"+n); item("inj_"+n,"inj_"+n)
    for n in("auto","filter","thermal","shield","jump","magnet","medic","repair","battery"): f=gadget(n).write(); I.append((f,-28,14)); flat(f,"mod_"+n)
    f=cell().write(); I.append((f,-28,14)); flat(f,"exo_cell")
    if "sheet" in sys.argv:
        R=[]
        for n,k in K.items(): k.key="xru"; w=dict(armR=-14,armL=12,thighR=16,thighL=-14,shinL=14); R.append(np.concatenate([pic([k],y,8,330,470,pose=w) for y in(-32,148,90)],1))
        Image.fromarray(np.concatenate([np.concatenate(R[:2],1),np.concatenate(R[2:],1)])).save("/tmp/exo.png"); T_=[pic([k],y,p,200,200,body=False) for k,y,p in I]; [T_.append(np.full_like(T_[0],98)) for _ in range(-len(T_)%8)]; Image.fromarray(np.concatenate([np.concatenate(T_[i:i+8],1) for i in range(0,len(T_),8)])).save("/tmp/exo_items.png")
