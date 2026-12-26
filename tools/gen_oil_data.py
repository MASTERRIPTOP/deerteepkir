# -*- coding: utf-8 -*-
"""Ores, ingots and oil rock: 16 by 16 pictures of our own, and every json that goes with them. python3 gen_oil_data.py"""
import os,json
import numpy as np
from PIL import Image
from scipy import ndimage as nd
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/"); A=R+"assets/monolith_f35b/"; D=R+"data/monolith_f35b/"; N="monolith_f35b:"
def put(p,o): os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(o,open(p,"w"),indent=2,ensure_ascii=False); open(p,"a").write("\n")
def pic(p,a): os.makedirs(os.path.dirname(p),exist_ok=True); Image.fromarray(np.uint8(np.clip(a,0,255))).save(p)
def noise(r,s,n=16): a=r.normal(size=(n,n)); a=nd.gaussian_filter(a,s,mode="wrap"); a-=a.min(); return a/a.max()
def steps(a,cols): i=np.clip((a*len(cols)).astype(int),0,len(cols)-1); return np.array(cols,float)[i]
def stone(seed): r=np.random.default_rng(seed); return steps(noise(r,(.7,1.5))*.75+r.random((16,16))*.25,[(104,104,104),(116,116,116),(125,125,125),(127,127,127),(136,136,136),(143,143,143)])
def slate(seed): r=np.random.default_rng(seed); return steps(noise(r,(.6,2.6))*.8+r.random((16,16))*.2,[(52,52,56),(66,66,70),(77,77,82),(84,84,90),(97,97,103),(112,112,118)])
def ore(base,cols,seed,n=7,size=(3,6)):
    """Nuggets with a light and a dark side, as the game's own ores have them."""
    r=np.random.default_rng(seed); o=base.copy(); used=np.zeros((16,16),bool)
    for _ in range(200):
        if n==0: break
        y,x=r.integers(1,15,2); b=[(y,x)]
        for _ in range(r.integers(*size)):
            q=b[r.integers(len(b))]; d=[(0,1),(1,0),(0,-1),(-1,0)][r.integers(4)]; b.append((min(14,max(1,q[0]+d[0])),min(14,max(1,q[1]+d[1]))))
        b=list(dict.fromkeys(b))
        if any(used[max(0,p[0]-1):p[0]+2,max(0,p[1]-1):p[1]+2].any() for p in b): continue
        n-=1; ys=[p[0] for p in b]; xs=[p[1] for p in b]
        for p in b: used[p]=True
        for p in b:
            k=(p[0]-min(ys)+p[1]-min(xs))/max(1,max(ys)-min(ys)+max(xs)-min(xs)); o[p]=cols[min(len(cols)-1,int(k*len(cols)))]
            for d in ((1,0),(0,1)):
                q=(min(15,p[0]+d[0]),min(15,p[1]+d[1]))
                if q not in b: o[q]=o[q]*.72
    return o
M={"bauxite":[(236,170,120),(206,122,74),(166,84,48),(120,58,36)],"titanium":[(236,244,252),(176,196,220),(120,142,176),(74,90,122)],"tungsten":[(232,226,150),(150,150,120),(96,100,96),(52,56,60)]}
LAB={"bauxite":"aluminium","titanium":"titanium","tungsten":"tungsten"}
for i,(m,c) in enumerate(M.items()): pic(A+"textures/block/%s_ore.png"%m,ore(stone(5),c,40+i,7 if m!="tungsten" else 6)); pic(A+"textures/block/deepslate_%s_ore.png"%m,ore(slate(9),c,40+i,7 if m!="tungsten" else 6))
r=np.random.default_rng(3); o=stone(5)*.62; n=noise(r,1.4); o=np.where((n>.43)[...,None],np.array((22,20,24.))+18*r.random((16,16,1)),o); o=np.where(((n>.66)&(r.random((16,16))>.72))[...,None],np.array((96,84,120.)),o); o=np.where(((n>.60)&(r.random((16,16))>.90))[...,None],np.array((150,130,90.)),o); pic(A+"textures/block/oil_rock.png",o)
def rgba(a,m): return np.dstack([a,m*255.])
def raw(c,seed):
    r=np.random.default_rng(seed); y,x=np.mgrid[:16,:16]; m=np.zeros((16,16),bool)
    for cy,cx,q in ((9,8,5.2),(6,6,3.4),(6,11,3.0),(11,11,3.2)): m|=np.hypot((y-cy)*1.05,x-cx)+r.normal(0,.35,(16,16))<q
    m=nd.binary_opening(m); s=np.clip(((x+y)-8)/16+r.normal(0,.13,(16,16)),0,.999); a=steps(s,c); e=m&~nd.binary_erosion(m); a[e]=a[e]*.55; return rgba(a,m)
def ingot(c):
    a=np.zeros((16,16,3)); m=np.zeros((16,16),bool); hi,mid,lo,dk=[np.array(q,float) for q in c]
    for y in range(4,13):                                  # a bar seen from above at an angle
        for x in range(16):
            t=x+ (y-4)*0; u=y+x*.42
            if 1<=x<=14 and 8.4<=u<=16.2: m[y,x]=True; a[y,x]=hi if u<9.6 else mid if u<12.6 else lo if u<14.6 else dk
    e=m&~nd.binary_erosion(m); a[e]=a[e]*.62; k=m&(np.roll(m,1,0)==False); a[k]=np.minimum(255,hi*1.05); return rgba(a,m)
C={"bauxite":[(250,252,254),(214,220,226),(172,180,188),(120,128,138)],"titanium":[(220,232,248),(150,170,198),(104,122,152),(66,80,106)],"tungsten":[(170,172,168),(108,112,112),(74,78,82),(44,48,54)]}
for i,m in enumerate(M): pic(A+"textures/item/raw_%s.png"%m,raw(M[m],70+i)); pic(A+"textures/item/%s_ingot.png"%LAB[m],ingot(C[m]))
flat=["raw_"+m for m in M]+[LAB[m]+"_ingot" for m in M]+["can_empty","can_oil","can_gasoline","can_diesel","can_kerosene","oil_probe","pumpjack","refinery","c17","iskander"]
for i in flat: put(A+"items/%s.json"%i,{"model":{"type":"minecraft:model","model":N+"item/"+i}}); put(A+"models/item/%s.json"%i,{"parent":"minecraft:item/generated","textures":{"layer0":N+"item/"+i}})
B=[p+m+"_ore" for m in M for p in ("","deepslate_")]+["oil_rock"]
silk={"condition":"minecraft:match_tool","predicate":{"predicates":{"minecraft:enchantments":[{"enchantments":"minecraft:silk_touch","levels":{"min":1}}]}}}
for b in B:
    put(A+"blockstates/%s.json"%b,{"variants":{"":{"model":N+"block/"+b}}}); put(A+"models/block/%s.json"%b,{"parent":"minecraft:block/cube_all","textures":{"all":N+"block/"+b}}); put(A+"items/%s.json"%b,{"model":{"type":"minecraft:model","model":N+"block/"+b}})
    if b=="oil_rock": e={"type":"minecraft:item","name":N+b,"conditions":[{"condition":"minecraft:survives_explosion"}]}
    else: e={"type":"minecraft:alternatives","children":[{"type":"minecraft:item","name":N+b,"conditions":[silk]},{"type":"minecraft:item","name":N+"raw_"+b.replace("deepslate_","").replace("_ore",""),"functions":[{"function":"minecraft:apply_bonus","enchantment":"minecraft:fortune","formula":"minecraft:ore_drops"},{"function":"minecraft:explosion_decay"}]}]}
    put(D+"loot_table/blocks/%s.json"%b,{"type":"minecraft:block","pools":[{"rolls":1,"bonus_rolls":0,"entries":[e]}],"random_sequence":N+"blocks/"+b})
T=R+"data/minecraft/tags/block/"; put(T+"mineable/pickaxe.json",{"replace":False,"values":[N+b for b in B]}); put(T+"needs_stone_tool.json",{"replace":False,"values":[N+b for b in B if "bauxite" in b]}); put(T+"needs_iron_tool.json",{"replace":False,"values":[N+b for b in B if "titanium" in b or "tungsten" in b]})
# in the ground: size of a vein, veins in a chunk (or one chunk in so many), from, to, shape
W={"bauxite_ore":("bauxite_ore",10,14,None,-16,120,"uniform"),"titanium_ore":("titanium_ore",7,7,None,-48,56,"trapezoid"),"tungsten_ore":("tungsten_ore",6,5,None,-64,8,"trapezoid"),"oil_rock":("oil_rock",56,None,16,0,44,"uniform"),"oil_rock_deep":("oil_rock",64,None,11,-56,0,"uniform")}
for f,(b,size,cnt,rare,lo,hi,sh) in W.items():
    st=lambda n:{"Name":N+n}; deep=b if b=="oil_rock" else "deepslate_"+b
    put(D+"worldgen/configured_feature/%s.json"%f,{"type":"minecraft:ore","config":{"size":size,"discard_chance_on_air_exposure":0.0,"targets":[{"target":{"predicate_type":"minecraft:tag_match","tag":"minecraft:"+t},"state":st(n)} for t,n in (("stone_ore_replaceables",b),("deepslate_ore_replaceables",deep))]}})
    put(D+"worldgen/placed_feature/%s.json"%f,{"feature":N+f,"placement":[{"type":"minecraft:count","count":cnt} if cnt else {"type":"minecraft:rarity_filter","chance":rare},{"type":"minecraft:in_square"},{"type":"minecraft:height_range","height":{"type":"minecraft:"+sh,"min_inclusive":{"absolute":lo},"max_inclusive":{"absolute":hi}}},{"type":"minecraft:biome"}]})
for m in M:
    g=LAB[m]+"_ingot"
    for src in ("raw_"+m,m+"_ore","deepslate_"+m+"_ore"):
        for kind,t in (("smelting",200),("blasting",100)): put(D+"recipe/%s_from_%s_%s.json"%(g,kind,src),{"type":"minecraft:"+kind,"category":"misc","group":g,"ingredient":N+src,"result":{"id":N+g},"experience":.8,"cookingtime":t})
put(D+"recipe/can_empty.json",{"type":"minecraft:crafting_shaped","category":"misc","pattern":[" N ","I I","III"],"key":{"N":"minecraft:iron_nugget","I":"minecraft:iron_ingot"},"result":{"id":N+"can_empty","count":4}})
put(D+"recipe/oil_probe.json",{"type":"minecraft:crafting_shaped","category":"equipment","pattern":["  I","GRG","ICI"],"key":{"I":"minecraft:iron_ingot","G":"minecraft:glass_pane","R":"minecraft:redstone","C":"minecraft:compass"},"result":{"id":N+"oil_probe","count":1}})
if __name__=="__main__":
    S=8; L=["textures/block/"+b for b in B]+["textures/item/"+i for i in flat[:6]]; im=Image.new("RGB",(len(L)*17*S,16*S),(60,70,64))
    for i,p in enumerate(L): q=Image.open(A+p+".png").convert("RGBA").resize((16*S,16*S),0); im.paste(q,(i*17*S,0),q)
    im.save("/tmp/ores.png")
