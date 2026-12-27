# -*- coding: utf-8 -*-
"""Every army block from one table: pictures, models, states, drops, recipes, names, and the list the mod registers them from. python3 gen_army_blocks.py"""
import json,os,sys
from armytex import *
RS=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/"); A=RS+"assets/monolith_f35b/"; D=RS+"data/monolith_f35b/"; N="monolith_f35b:"
def put(p,o): os.makedirs(os.path.dirname(p),exist_ok=True); open(p,"w").write(json.dumps(o,ensure_ascii=False,separators=(",",":"))+"\n")
def tex(n,a): save(A+"textures/block/"+n+".png",a)
B=[]; LANG={}; CUT=[]; LAYER={}
Q=lambda t:t if ":" in t else N+"block/"+t
def model(n,o): put(A+"models/block/%s.json"%n,o)
def item_block(n,m=None): put(A+"items/%s.json"%n,{"model":{"type":"minecraft:model","model":N+"block/"+(m or n)}})
def item_flat(n,t): put(A+"models/item/%s.json"%n,{"parent":"minecraft:item/generated","textures":{"layer0":Q(t)}}); put(A+"items/%s.json"%n,{"model":{"type":"minecraft:model","model":N+"item/"+n}})
def state(n,o): put(A+"blockstates/%s.json"%n,o)
V=lambda m,x=0,y=0,lock=False:{"model":N+"block/"+m,**({"x":x} if x else {}),**({"y":y%360} if y%360 else {}),**({"uvlock":True} if lock else {})}
def add(n,kind,ru,en,hard=2.5,blast=8.,sound="stone",light=0,shape="",drop=True,layer=None):
    B.append((n,kind,hard,blast,sound,light,shape)); LANG["block.monolith_f35b."+n]=(ru,en)
    if layer: LAYER[n]=layer
    if drop is True: loot(n)
def loot(n,cond=None,fn=None):
    e={"type":"minecraft:item","name":N+n}
    if fn: e["functions"]=fn
    if cond: e["conditions"]=cond
    put(D+"loot_table/blocks/%s.json"%n,{"type":"minecraft:block","pools":[{"rolls":1,"bonus_rolls":0,"entries":[e],"conditions":[{"condition":"minecraft:survives_explosion"}]}]})
def craft(n,out,pat,/,**k): put(D+"recipe/%s.json"%n,{"type":"minecraft:crafting_shaped","category":"building","pattern":pat,"key":{a:(v if ":" in v else N+v) for a,v in k.items()},"result":{"id":N+n,"count":out}})
def cut(src,dst,k=1): put(D+"recipe/%s_from_cutting_%s.json"%(dst,src),{"type":"minecraft:stonecutting","ingredient":N+src,"result":{"id":N+dst,"count":k}})
# ------------------------------------------------------------------ families
def stairs(n,ru,en,h,b,s):
    m=n+"_stairs"; add(m,"stairs:"+n,ru+": ступени",en+" stairs",h,b,s); T={"bottom":Q(TB[n][0]),"top":Q(TB[n][1]),"side":Q(TB[n][2])}
    for a,p in (("","stairs"),("_inner","inner_stairs"),("_outer","outer_stairs")): model(m+a,{"parent":"minecraft:block/"+p,"textures":T})
    v={}
    for f,y in (("east",0),("south",90),("west",180),("north",270)):
        for half in ("bottom","top"):
            for sh in ("straight","inner_left","inner_right","outer_left","outer_right"):
                r=y+((-90 if sh.endswith("left") else 0) if half=="bottom" else (90 if sh.endswith("right") else 0)); x=0 if half=="bottom" else 180
                v["facing=%s,half=%s,shape=%s"%(f,half,sh)]=V(m+("_inner" if sh[0]=="i" else "_outer" if sh[0]=="o" else ""),x,r,bool(x or r%360))
    state(m,{"variants":v}); item_block(m); cut(n,m)
def slab(n,ru,en,h,b,s):
    m=n+"_slab"; add(m,"slab",ru+": плита",en+" slab",h,b,s,drop=False); T={"bottom":Q(TB[n][0]),"top":Q(TB[n][1]),"side":Q(TB[n][2])}; model(m,{"parent":"minecraft:block/slab","textures":T}); model(m+"_top",{"parent":"minecraft:block/slab_top","textures":T})
    state(m,{"variants":{"type=bottom":V(m),"type=top":V(m+"_top"),"type=double":V(n)}}); item_block(m); cut(n,m,2)
    loot(m,fn=[{"function":"minecraft:set_count","count":2,"add":False,"conditions":[{"condition":"minecraft:block_state_property","block":N+m,"properties":{"type":"double"}}]}])
def wall(n,ru,en,h,b,s):
    m=n+"_wall"; add(m,"wall",ru+": ограда",en+" wall",h,b,s); T={"wall":Q(TB[n][2])}
    for a,p in (("_post","template_wall_post"),("_side","template_wall_side"),("_side_tall","template_wall_side_tall"),("_inventory","wall_inventory")): model(m+a,{"parent":"minecraft:block/"+p,"textures":T})
    mp=[{"when":{"up":"true"},"apply":V(m+"_post")}]
    for d,y in (("north",0),("east",90),("south",180),("west",270)): mp+=[{"when":{d:"low"},"apply":V(m+"_side",0,y,True)},{"when":{d:"tall"},"apply":V(m+"_side_tall",0,y,True)}]
    state(m,{"multipart":mp}); item_block(m,m+"_inventory"); cut(n,m); WALLS.append(m)
TB={}; WALLS=[]
def cube(n,ru,en,pic,top=None,bottom=None,hard=2.5,blast=8.,sound="stone",light=0,more="",layer=None,kind="cube",front=None):
    tex(n,pic); t=n
    if top is not None: tex(n+"_top",top); t=n+"_top"
    b=t
    if bottom is not None: tex(n+"_bottom",bottom); b=n+"_bottom"
    TB[n]=(b,t,n); add(n,kind,ru,en,hard,blast,sound,light,layer=layer)
    if front is not None: tex(n+"_front",front); model(n,{"parent":"minecraft:block/orientable_with_bottom","textures":{"top":Q(t),"bottom":Q(b),"side":Q(n),"front":Q(n+"_front")}}); facing(n)
    else: model(n,{"parent":"minecraft:block/cube_bottom_top","textures":{"top":Q(t),"bottom":Q(b),"side":Q(n)}} if t!=n else {"parent":"minecraft:block/cube_all","textures":{"all":Q(n)}}); state(n,{"variants":{"":V(n)}})
    item_block(n)
    for q in more: {"s":stairs,"l":slab,"w":wall}[q](n,ru,en,hard,blast,sound)
def facing(n,on=None):
    v={}
    for f,y in (("north",0),("east",90),("south",180),("west",270)):
        if on: v["facing=%s,lit=false"%f]=V(n,0,y); v["facing=%s,lit=true"%f]=V(on,0,y)
        else: v["facing=%s"%f]=V(n,0,y)
    state(n,{"variants":v})
def pane(n,ru,en,face,edge,layer="cutout",hard=3.,blast=6.,sound="metal"):
    tex(n,face); tex(n+"_edge",edge); add(n,"pane",ru,en,hard,blast,sound,layer=layer); T={"pane":Q(n),"edge":Q(n+"_edge"),"particle":Q(n)}
    for a in ("post","side","side_alt","noside","noside_alt"): model(n+"_"+a,{"parent":"minecraft:block/template_glass_pane_"+a,"textures":T})
    m=[{"apply":V(n+"_post")}]
    for d,a,y in (("north","side",0),("east","side",90),("south","side_alt",0),("west","side_alt",90)): m.append({"when":{d:"true"},"apply":V(n+"_"+a,0,y)})
    for d,a,y in (("north","noside",0),("east","noside_alt",0),("south","noside_alt",90),("west","noside",270)): m.append({"when":{d:"false"},"apply":V(n+"_"+a,0,y)})
    state(n,{"multipart":m}); item_flat(n,n)
# ------------------------------------------------------------------ things built of boxes
def bx(x0,y0,z0,x1,y1,z1,t,rot=None,faces="nsewud",shade=True,**uv):
    """t: one picture for all sides or a dict by side; rot: (axis, angle, origin)"""
    F={"n":"north","s":"south","e":"east","w":"west","u":"up","d":"down"}; o={"from":[x0,y0,z0],"to":[x1,y1,z1],"faces":{}}
    for f in faces:
        q=t if isinstance(t,str) else t.get(f,t.get("*")); g={"texture":"#"+q}
        c={"n":(16-x1,16-y1,16-x0,16-y0),"s":(x0,16-y1,x1,16-y0),"e":(16-z1,16-y1,16-z0,16-y0),"w":(z0,16-y1,z1,16-y0),"u":(x0,z0,x1,z1),"d":(x0,16-z1,x1,16-z0)}[f]
        if f in uv: c=uv[f]
        else:
            a,b,c1,d=c; w=min(16,abs(c1-a)); h=min(16,abs(d-b)); a=max(0,min(16-w,a)); b=max(0,min(16-h,b)); c=(a,b,a+w,b+h)
        g["uv"]=[round(q_,3) for q_ in c]; o["faces"][F[f]]=g
    if rot: o["rotation"]={"axis":rot[0],"angle":rot[1],"origin":list(rot[2])}
    if not shade: o["shade"]=False
    return o
GUI={"display":{"gui":{"rotation":[30,225,0],"scale":[.625]*3},"ground":{"translation":[0,3,0],"scale":[.25]*3},"fixed":{"scale":[.5]*3},"thirdperson_righthand":{"rotation":[75,45,0],"translation":[0,2.5,0],"scale":[.375]*3},"firstperson_righthand":{"rotation":[0,45,0],"scale":[.4]*3},"firstperson_lefthand":{"rotation":[0,225,0],"scale":[.4]*3}}}
def thing(n,ru,en,texs,el,kind="facing",shape="",hard=2.5,blast=6.,sound="metal",light=0,layer="cutout",lit=None,gui=.625,ty=0):
    """texs: name -> picture file; lit: other pictures while it is switched on"""
    add(n,kind,ru,en,hard,blast,sound,light,shape,layer=layer); g=json.loads(json.dumps(GUI)); g["display"]["gui"]["scale"]=[gui]*3; g["display"]["gui"]["translation"]=[0,ty,0]
    T={k:Q(v) for k,v in texs.items()}; T["particle"]=T.get("particle",list(T.values())[0]); model(n,{"ambientocclusion":False,"textures":T,"elements":el,**g})
    if lit: model(n+"_on",{"ambientocclusion":False,"textures":{**T,**{k:Q(v) for k,v in lit.items()}},"elements":el,**g})
    if kind.startswith(("facing","lamp","crate","siren","desk","radioset","tvset","camera","poster","gate","standard")): facing(n,n+"_on" if lit else None)
    else: state(n,{"variants":{"":V(n)}})
    item_block(n)
C1,C2,C3=(134,136,132),(116,124,96),(150,152,150)
# ================================================================== concrete
def concretes():
    c=concrete(C1,1); cube("mil_concrete","Военный бетон","Military concrete",c,more="slw",hard=3,blast=12)
    cube("olive_concrete","Бетон цвета хаки","Olive concrete",concrete(C2,5),more="slw",hard=3,blast=12)
    cube("sand_concrete","Песочный бетон","Sand concrete",concrete((190,172,134),8),more="slw",hard=3,blast=12)
    cube("cracked_concrete","Битый бетон","Cracked concrete",cracks(concrete(C1,1),4),more="slw",hard=2.6,blast=9)
    cube("rebar_concrete","Железобетон","Reinforced concrete",rebar(C1,12),more="slw",hard=6,blast=60)
    cube("bunker_concrete","Бункерный бетон","Bunker concrete",plate(concrete((98,102,100),21,14)),more="slw",hard=18,blast=1200)
    cube("bunker_olive","Бункерный бетон, хаки","Olive bunker concrete",plate(concrete((92,100,74),24,14)),hard=18,blast=1200,more="sl")
    cube("concrete_plate","Бетонная плита аэродрома","Airfield slab",plate(concrete((158,158,152),31)),hard=3,blast=12,more="l")
    cube("concrete_tiles","Бетонная плитка","Concrete tiles",plate(concrete(C1,33),2),hard=3,blast=12,more="sl")
    cube("hazard_concrete","Сигнальные полосы, жёлтые","Yellow hazard stripes",stripes(c,(226,176,36),(36,36,36),8,2),hard=3,blast=12,more="l")
    cube("redwhite_concrete","Сигнальные полосы, красные","Red hazard stripes",stripes(c,(196,42,36),(232,230,222),8,3),hard=3,blast=12,more="l")
    cube("bunker_wall","Бункер: полоса по стене","Bunker wall with a line",paint(paint(concrete((150,152,144),40),yy>17,(78,98,82),1,.93),(yy>=16)&(yy<18),(190,60,44),2,.9),hard=8,blast=300)
    for n,ru,en,cc,sd in (("embrasure","Амбразура","Embrasure",(98,102,100),21),("embrasure_olive","Амбразура, хаки","Olive embrasure",(92,100,74),24)):
        e=concrete(cc,sd,14); tex(n,plate(e)); tex(n+"_in",e*.45)
        thing(n,ru,en,dict(a=n,i=n+"_in"),[bx(0,0,0,16,6,16,"a"),bx(0,10,0,16,16,16,"a"),bx(0,6,0,2,10,16,{"*":"a","e":"i"}),bx(14,6,0,16,10,16,{"*":"a","w":"i"})],shape="0,0,0,16,6,16;0,10,0,16,16,16;0,6,0,2,10,16;14,6,0,16,10,16",hard=18,blast=1200,sound="stone",layer=None)
    thing("dragon_teeth","Надолб","Dragon's tooth",dict(a="mil_concrete"),[bx(0,0,0,16,3,16,"a"),bx(2,3,2,14,7,14,"a"),bx(3.5,7,3.5,12.5,12,12.5,"a"),bx(5,12,5,11,17,11,"a"),bx(6.2,17,6.2,9.8,20,9.8,"a")],kind="block",shape="0,0,0,16,3,16;2,3,2,14,7,14;3.5,7,3.5,12.5,24,12.5",hard=5,blast=40,sound="stone",layer=None,gui=.5,ty=-1)
    tex("jersey",stripes(concrete((166,166,160),44),(226,176,36),(150,150,144),8,6,20,27))
    thing("jersey_barrier","Бетонный отбойник","Jersey barrier",dict(a="mil_concrete",f="jersey"),[bx(0,0,2,16,3,14,"a"),bx(0,3,3.6,16,6,12.4,"a"),bx(0,6,5.4,16,16,10.6,{"*":"a","n":"f","s":"f"})],shape="0,0,2,16,6,14;0,6,5,16,24,11",hard=4,blast=30,sound="stone",layer=None)
    tex("po2_fence",po2(46)); thing("po2_fence","Забор ПО-2","PO-2 concrete fence",dict(a="po2_fence",e="mil_concrete"),[bx(0,0,6,16,16,10,{"*":"e","n":"a","s":"a"},n=(0,0,16,16),s=(0,0,16,16))],shape="0,0,6,16,16,10",hard=4,blast=20,sound="stone",layer=None)
    craft("mil_concrete",8,["sgs","gcg","sgs"],s="minecraft:sand",g="minecraft:gravel",c="minecraft:clay_ball"); craft("olive_concrete",8,["ccc","cdc","ccc"],c="mil_concrete",d="minecraft:green_dye"); craft("sand_concrete",8,["ccc","cdc","ccc"],c="mil_concrete",d="minecraft:yellow_dye")
    craft("rebar_concrete",4,[" c ","cic"," c "],c="mil_concrete",i="minecraft:iron_ingot"); craft("bunker_concrete",4,["rcr","csc","rcr"],r="rebar_concrete",c="minecraft:obsidian",s="part_steel"); craft("bunker_olive",8,["ccc","cdc","ccc"],c="bunker_concrete",d="minecraft:green_dye")
    for t in ("cracked_concrete","concrete_plate","concrete_tiles","hazard_concrete","redwhite_concrete","bunker_wall","dragon_teeth","jersey_barrier"): cut("mil_concrete",t)
    cut("mil_concrete","po2_fence",2); cut("bunker_concrete","embrasure"); cut("bunker_olive","embrasure_olive")
def field():
    cube("sandbags","Мешки с песком","Sandbags",bags((186,162,116),50),hard=1.6,blast=30,sound="sand",more="slw"); cube("sandbags_olive","Мешки с песком, хаки","Olive sandbags",bags((126,128,88),53),hard=1.6,blast=30,sound="sand",more="slw"); cube("sandbags_snow","Мешки с песком в снегу","Snowy sandbags",bags((186,168,130),56,True),top=grit(col((238,243,247))*(.95+.07*noise(5,2))[...,None],3,2),bottom=bags((186,168,130),56),hard=1.6,blast=30,sound="sand",more="sl")
    cube("hesco","Габион HESCO","HESCO bastion",hesco(60),top=dirt(61),bottom=dirt(62),hard=2.4,blast=60,sound="gravel")
    cube("trench_planks","Траншейная обшивка","Trench planks",planks((118,90,58),63),hard=2,blast=5,sound="wood",more="sl")
    tex("duckboard",planks((128,100,66),67,5,gap=True)); thing("duckboard","Траншейный настил","Duckboard",dict(a="duckboard",b="trench_planks"),[bx(0,1,0,16,2,16,"a"),bx(2,0,0,4,1,16,"b"),bx(12,0,0,14,1,16,"b")],shape="0,0,0,16,2,16",hard=1.2,blast=2,sound="wood")
    cube("canvas_olive","Брезент, хаки","Olive canvas",canvas((104,110,76),70),hard=.8,blast=1,sound="wool",more="sl"); cube("canvas_sand","Брезент, песочный","Sand canvas",canvas((188,168,126),73),hard=.8,blast=1,sound="wool",more="sl"); cube("canvas_white","Брезент, белый","White canvas",canvas((224,226,224),76),hard=.8,blast=1,sound="wool",more="sl")
    craft("sandbags",4,["ss","tt","ss"],s="minecraft:sand",t="minecraft:string"); craft("sandbags_olive",8,["ccc","cdc","ccc"],c="sandbags",d="minecraft:green_dye"); craft("sandbags_snow",4,["bbb","cc "],b="minecraft:snowball",c="sandbags")
    craft("hesco",4,["ndn","dsd","ndn"],n="minecraft:iron_nugget",d="minecraft:dirt",s="minecraft:sand"); craft("trench_planks",8,["ppp","pnp","ppp"],p="minecraft:spruce_planks",n="minecraft:iron_nugget"); cut("trench_planks","duckboard",3)
    for i,d in (("olive","green"),("sand","yellow"),("white","white")): craft("canvas_"+i,8,["ww","dw"],w="minecraft:white_wool",d="minecraft:%s_dye"%d)
RUC=dict(forest="лес",desert="пустыня",winter="зима",urban="город",digital="цифра",multicam="мультикам",navy="флот",night="ночь"); DYE=dict(forest="green",desert="yellow",winter="white",urban="gray",digital="lime",multicam="brown",navy="blue",night="black")
def camos():
    for k,(c,s,sc,b) in CAMO.items():
        cube("camo_"+k,"Камуфляж: "+RUC[k],"Camouflage: "+k,camo(c,s,sc,b),hard=2.5,blast=10,more="sl"); craft("camo_"+k,8,["ccc","cdc","ccc"],c="olive_concrete",d="minecraft:%s_dye"%DYE[k])
    for k in ("forest","desert","winter"):
        n="camo_net_"+k; c,s,_,_=CAMO[k]; tex(n,net(c,s)); thing(n,"Маскировочная сеть: "+RUC[k],"Camouflage net: "+k,dict(a=n),[bx(0,14.6,0,16,14.8,16,"a",faces="ud")],kind="net",shape="0,14,0,16,15,16",hard=.4,blast=.2,sound="wool")
        pane(n+"_side","Маскировочная сеть, навесная: "+RUC[k],"Hanging net: "+k,net(c,s),net(c,s+1),hard=.4,blast=.2,sound="wool"); craft(n,6,["sls","lsl","sls"],s="minecraft:string",l="camo_"+k); cut_net(n)
def cut_net(n): craft(n+"_side",6,["nn","nn","nn"],n=n)
def steelworks():
    cube("armor_steel","Броневая сталь","Armour steel",armor((112,118,122),80),hard=12,blast=1200,sound="metal",more="slw"); cube("armor_olive","Броневая сталь, хаки","Olive armour steel",armor((90,98,68),83),hard=12,blast=1200,sound="metal",more="slw"); cube("armor_plates","Листовая броня","Armour plates",armor((104,110,114),86,2),hard=12,blast=1200,sound="metal"); cube("armor_rust","Ржавая броня","Rusty armour",armor((110,108,104),89,1,90),hard=9,blast=200,sound="metal",more="sl")
    cube("era_block","Динамическая защита","Reactive armour",era(92),hard=8,blast=1200,sound="metal"); cube("steel_floor","Рифлёная сталь","Tread plate",tread((128,132,134),95),hard=5,blast=40,sound="metal",more="sl")
    tex("steel_grate",grate()); thing("steel_grate","Решётчатый настил","Steel grating",dict(a="steel_grate",e="armor_steel"),[bx(0,14,0,16,16,16,{"*":"e","u":"a","d":"a"}),bx(0,13.98,0,16,14,16,"a",faces="u")],kind="block",shape="0,14,0,16,16,16",hard=4,blast=20)
    for k,ru,en,c,r in (("olive","хаки","Olive",(88,98,66),None),("blue","синий","Blue",(44,78,118),None),("red","красный","Red",(146,52,40),102)): cube("container_"+k,"Контейнер: "+ru,en+" container",ribs(c,100+len(k),r),top=plate(steel(c,104)),hard=4,blast=20,sound="metal"); craft("container_"+k,8,["iii","idi","iii"],i="minecraft:iron_ingot",d="minecraft:%s_dye"%dict(olive="green").get(k,k))
    cube("armor_glass","Бронестекло","Armoured glass",glass(),hard=6,blast=400,sound="glass",kind="glass",layer="translucent"); g=glass(); e=np.dstack([steel((92,100,96),4),np.full((32,32),255.)]); tex("armor_glass_edge0",e); pane("armor_glass_pane","Бронестекло, панель","Armoured glass pane",g,e,"translucent",6,400,"glass")
    craft("armor_steel",8,["iii","isi","iii"],i="minecraft:iron_ingot",s="part_steel"); craft("armor_olive",8,["ccc","cdc","ccc"],c="armor_steel",d="minecraft:green_dye"); craft("era_block",4,["sgs","gsg","sgs"],s="armor_olive",g="minecraft:gunpowder")
    for t,k in (("armor_plates",1),("armor_rust",1),("steel_floor",2),("steel_grate",4)): cut("armor_steel",t,k)
    craft("armor_glass",4,["gsg","g g","gsg"],g="minecraft:glass",s="minecraft:iron_ingot"); craft("armor_glass_pane",16,["ggg","ggg"],g="armor_glass")
    t,b=door(True,110),door(False,111); tex("bunker_door_top",t); tex("bunker_door_bottom",b); n="bunker_door"; add(n,"door","Бункерная дверь","Bunker door",10,1200,"metal",drop=False); loot(n,[{"condition":"minecraft:block_state_property","block":N+n,"properties":{"half":"lower"}}])
    for h in ("bottom","top"):
        for q in ("left","left_open","right","right_open"): model("%s_%s_%s"%(n,h,q),{"parent":"minecraft:block/door_%s_%s"%(h,q),"textures":{"bottom":Q("bunker_door_bottom"),"top":Q("bunker_door_top")}})
    v={}
    for f,y in (("east",0),("south",90),("west",180),("north",270)):
        for h,hh in (("lower","bottom"),("upper","top")):
            for g_ in ("left","right"): v["facing=%s,half=%s,hinge=%s,open=false"%(f,h,g_)]=V("%s_%s_%s"%(n,hh,g_),0,y); v["facing=%s,half=%s,hinge=%s,open=true"%(f,h,g_)]=V("%s_%s_%s_open"%(n,hh,g_),0,y+(90 if g_=="left" else 270))
    state(n,{"variants":v}); ic=np.zeros((32,32,4)); full=np.concatenate([t,b]); ic[:,8:24,:3]=full[::2,::2]; ic[:,8:24,3]=255; save(A+"textures/item/bunker_door.png",ic); put(A+"models/item/bunker_door.json",{"parent":"minecraft:item/generated","textures":{"layer0":N+"item/bunker_door"}}); put(A+"items/bunker_door.json",{"model":{"type":"minecraft:model","model":N+"item/bunker_door"}})
    n="bunker_hatch"; tex(n,hatch(112)); add(n,"hatch","Бункерный люк","Bunker hatch",10,1200,"metal"); [model(n+"_"+q,{"parent":"minecraft:block/template_orientable_trapdoor_"+q,"textures":{"texture":Q(n)}}) for q in ("bottom","top","open")]; v={}
    for f,y in (("north",0),("east",90),("south",180),("west",270)): v["facing=%s,half=bottom,open=false"%f]=V(n+"_bottom",0,y); v["facing=%s,half=top,open=false"%f]=V(n+"_top",0,y); v["facing=%s,half=bottom,open=true"%f]=V(n+"_open",0,y); v["facing=%s,half=top,open=true"%f]=V(n+"_open",180,y+180)
    state(n,{"variants":v}); item_block(n,n+"_bottom"); craft("bunker_door",2,["aa","aa","aa"],a="armor_olive"); craft("bunker_hatch",2,["aaa","aaa"],a="armor_olive")
def wires():
    e=np.dstack([steel((120,124,126),120),np.where((xx>13)&(xx<18),255.,0)]); pane("chain_fence","Сетка-рабица","Chain-link fence",chain(),e); pane("wire_fence","Забор из колючей проволоки","Barbed wire fence",wire_fence(),np.dstack([planks((112,88,60),121,1,True),np.where((xx>12)&(xx<19),255.,0)])); pane("steel_bars","Стальная решётка","Steel bars",rgba(steel((110,114,116),122)*np.where((xx%8<3)|(yy%16<2),1.,1.)[...,None],((xx%8<3)|(yy%16<2)).astype(float)),e)
    tex("barbed_coil",coil()); tex("barbed_side",coil_side()); el=[bx(x,0,.5,x+.02,15,15.5,"a",("y",a,(x,8,8)),"ew",e=(0,0,16,16),w=(0,0,16,16)) for x,a in ((2,22.5),(6,-22.5),(10,22.5),(14,-22.5))]+[bx(0,0,z,16,15,z+.02,"b",faces="ns",n=(0,0,16,16),s=(0,0,16,16)) for z in (3,13)]
    thing("barbed_coil","Спираль колючей проволоки","Barbed wire coil",dict(a="barbed_coil",b="barbed_side"),el,kind="facingwire",shape="0,0,1,16,14,15",hard=2,blast=3)
    tex("hedgehog",rust(steel((92,90,88),125),126,.52)); I=lambda x0,x1,rot,ax:[bx(*(q[:3]+q[3:]),"a",rot) for q in ([[6.4,x0,6.2,9.6,x1,6.9],[6.4,x0,9.1,9.6,x1,9.8],[7.7,x0,6.9,8.3,x1,9.1]] if ax=="y" else [[x0,6.4,6.2,x1,9.6,6.9],[x0,6.4,9.1,x1,9.6,9.8],[x0,7.7,6.9,x1,8.3,9.1]])]
    thing("hedgehog","Противотанковый ёж","Czech hedgehog",dict(a="hedgehog"),I(-3,20,("z",45,(8,8,8)),"y")+I(-3,20,("x",45,(8,8,8)),"y")+I(-3,20,("z",-45,(8,8,8)),"y"),kind="block",shape="1,0,1,15,24,15",hard=6,blast=60,layer=None,gui=.5)
    craft("chain_fence",16,["iii","iii"],i="minecraft:iron_nugget"); craft("wire_fence",8,["sns","sns"],s="minecraft:stick",n="minecraft:iron_nugget"); craft("steel_bars",16,["n n","nin","n n"],n="minecraft:iron_nugget",i="minecraft:iron_ingot"); craft("barbed_coil",4,["nin","i i","nin"],n="minecraft:iron_nugget",i="minecraft:iron_ingot"); craft("hedgehog",2,["i i"," s ","i i"],i="minecraft:iron_ingot",s="part_steel")
def airfield():
    a=asphalt(130); cube("asphalt","Асфальт","Asphalt",a,hard=2.5,blast=10,more="sl"); cube("asphalt_worn","Старый асфальт","Worn asphalt",cracks(asphalt(133,(82,83,84)),134,6),hard=2.2,blast=8)
    def road(n,ru,en,m,c=(228,228,220)): tex(n,paint(a,m,c,len(n))); add(n,"facing",ru,en,2.5,10.); model(n,{"parent":"minecraft:block/cube_bottom_top","textures":{"top":Q(n),"bottom":Q("asphalt"),"side":Q("asphalt")}}); facing(n); item_block(n); cut("asphalt",n)
    road("asphalt_line","Разметка: сплошная","Marking: line",(xx>13)&(xx<18)); road("asphalt_dash","Разметка: прерывистая","Marking: dashes",(xx>13)&(xx<18)&(yy>6)&(yy<25)); road("asphalt_edge","Разметка: край полосы","Marking: edge",xx<4); road("asphalt_zebra","Разметка: порог полосы","Marking: threshold",xx%16<9); road("asphalt_yellow","Разметка: рулёжная линия","Marking: taxiway line",((xx>12)&(xx<15))|((xx>16)&(xx<19)),(230,180,44)); road("asphalt_arrow","Разметка: стрелка","Marking: arrow",((yy<16)&(np.abs(xx-15.5)<=yy*.62)&(yy>2))|((yy>=16)&(yy<30)&(np.abs(xx-15.5)<3)))
    tex("helipad",helipad()); n="helipad"; add(n,"helipad","Вертолётная площадка 5×5","Helipad 5×5",2,30.,shape="0,0,0,16,1,16",drop=False); v={}
    for z in range(5):
        for x in range(5): u=[x*3.2,z*3.2,(x+1)*3.2,(z+1)*3.2]; model("helipad_%d"%(z*5+x),{"parent":"minecraft:block/block","textures":{"top":Q(n),"side":Q("asphalt"),"particle":Q("asphalt")},"elements":[bx(0,0,0,16,1,16,{"*":"side","u":"top"},u=tuple(u))]}); v["part=%d"%(z*5+x)]=V("helipad_%d"%(z*5+x))
    state(n,{"variants":v}); save(A+"textures/item/helipad.png",np.dstack([np.asarray(Image.fromarray(np.uint8(np.clip(helipad(),0,255))).resize((32,32),Image.BOX),float),np.full((32,32),255.)])); put(A+"models/item/helipad.json",{"parent":"minecraft:item/generated","textures":{"layer0":N+"item/helipad"}}); put(A+"items/helipad.json",{"model":{"type":"minecraft:model","model":N+"item/helipad"}})
    tex("lamp_metal",steel((84,88,88),140))
    for k,ru,en,c in (("white","белый","White",(255,250,224)),("blue","синий","Blue",(90,150,255)),("green","зелёный","Green",(90,240,130)),("red","красный","Red",(255,80,64))):
        tex("lens_"+k,dome(c)); thing("runway_light_"+k,"Огонь полосы: "+ru,en+" runway light",dict(a="lamp_metal",l="lens_"+k),[bx(4.5,0,4.5,11.5,1.4,11.5,"a"),bx(5.8,1.4,5.8,10.2,3.6,10.2,"l",shade=False),bx(5.2,3.6,5.2,10.8,4.2,10.8,"a")],kind="block",shape="4.5,0,4.5,11.5,4.2,11.5",light=13 if k=="white" else 10,hard=.8,blast=2); craft("runway_light_"+k,4,["gdg","iri"],g="minecraft:glass_pane",d="minecraft:%s_dye"%k,i="minecraft:iron_nugget",r="minecraft:glowstone_dust")
    craft("asphalt",8,["gcg","cgc","gcg"],g="minecraft:gravel",c="minecraft:coal"); cut("asphalt","asphalt_worn"); craft("helipad",1,["aaa","aya","aaa"],a="asphalt",y="minecraft:yellow_dye")
def supplies():
    for k,ru,en,c,g,gc,h in (("ammo","Ящик с боеприпасами","Ammunition crate",(98,108,66),G_AMMO,(226,196,110),10),("weapon","Оружейный ящик","Weapon crate",(84,94,62),G_GUN,(230,226,200),12),("med","Медицинский ящик","Medical crate",(206,208,200),G_MED,(244,246,242),12),("food","Ящик с пайками","Ration crate",(168,140,92),G_FOOD,(212,206,186),12)):
        n=k+"_crate"; tex(n,crate(c,150+len(k),g,gc=gc)); tex(n+"_top",crate(c,155+len(k),None,True)); y=h
        thing(n,ru,en,dict(f=n,t=n+"_top",m="lamp_metal"),[bx(.5,0,2,15.5,y-2,14,{"*":"t","n":"f","s":"f"},n=(0,3,16,14),s=(0,3,16,14)),bx(0,y-2,1.5,16,y,14.5,"t",u=(0,2,16,14)),bx(3,y-3.4,1.2,5,y-1,2,"m"),bx(11,y-3.4,1.2,13,y-1,2,"m"),bx(-.4,y*.45,6,.5,y*.45+1.2,10,"m"),bx(15.5,y*.45,6,16.4,y*.45+1.2,10,"m")],kind="crate",shape="0,0,1.5,16,%d,14.5"%y,hard=2,blast=6,sound="wood",layer=None)
        craft(n,1,["ppp","p p","pdp"],p="trench_planks",d="minecraft:%s"%dict(ammo="gunpowder",weapon="iron_ingot",med="white_dye",food="wheat")[k])
    oct_=lambda t,y0,y1,w:[bx(8-w,y0,8-w*.4142,8+w,y1,8+w*.4142,t,("y",a,(8,8,8)) if a else None,**({"u":(8-w,8-w*.4142,8+w,8+w*.4142)})) for a in (0,45,-45)]+[bx(8-w*.4142,y0,8-w,8+w*.4142,y1,8+w,t)]
    for k,ru,en,c,r in (("olive","хаки","Olive",(92,102,66),None),("blue","синяя","Blue",(46,84,132),None),("rust","ржавая","Rusty",(120,96,78),160),("red","с горючим","Fuel",(176,46,36),None)):
        n="drum_"+k; a=drum(c,161,r); tex(n,mark_drum(a,"fire") if k=="red" else a); tex(n+"_top",drum_top(c,163,r)); el=oct_(dict([("*","s"),("u","t"),("d","t")]),0,15.6,6.3)
        thing(n,"Бочка: "+ru,en+" drum",dict(s=n,t=n+"_top"),el,kind="drum" if k=="red" else "block",shape="1.7,0,1.7,14.3,15.6,14.3",hard=2,blast=.5 if k=="red" else 4,layer=None); 
        craft(n,2,["idi","i i","iii"],i="minecraft:iron_ingot",d="minecraft:%s"%dict(olive="green_dye",blue="blue_dye",rust="brown_dye",red="gunpowder")[k])
    tex("shell_brass",steel((196,156,72),165)*(.7+.4*np.sin((xx+2)/32*math.pi))[...,None]); tex("shell_green",steel((84,96,62),166)*(.7+.4*np.sin((xx+2)/32*math.pi))[...,None]); tex("shell_tip",steel((60,62,62),167))
    el=[bx(0,0,2,16,1.5,14,"w"),bx(0,8,2,16,9,3,"w"),bx(0,8,13,16,9,14,"w"),bx(0,0,2,1,16,3.5,"w"),bx(15,0,2,16,16,3.5,"w"),bx(0,0,12.5,1,16,14,"w"),bx(15,0,12.5,16,16,14,"w")]
    for i in range(4):
        for j in range(3): x,z=1.4+i*3.5,3.4+j*3.3; el+=[bx(x,1.5,z,x+2.6,8.5,z+2.6,"b"),bx(x+.1,8.5,z+.1,x+2.5,13,z+2.5,"g"),bx(x+.6,13,z+.6,x+2,15,z+2,"k")]
    thing("shell_rack","Стеллаж со снарядами","Shell rack",dict(w="trench_planks",b="shell_brass",g="shell_green",k="shell_tip"),el,shape="0,0,2,16,15,14",hard=2,blast=4,layer=None); craft("shell_rack",1,["ccc","ggg","ppp"],c="minecraft:copper_ingot",g="minecraft:gunpowder",p="trench_planks")
def spike_plate():
    a=panel((58,60,62),211).copy(); h,w=a.shape[:2]
    for y in range(h):
        for x in range(w):
            if y*16//h in (4,5,10,11): a[y,x,:3]=(214,172,44) if ((x+y)*16//w//3)%2 else (34,34,34)
    return a
def spike_tip():
    a=panel((158,164,168),212).copy(); return a
def posts():
    P=lambda n,a:tex(n,a); P("radio_front",radio(170)); P("panel_olive",panel((82,92,64),171)); P("rack_front",rack(172)); P("panel_dark",panel((44,48,52),173)); P("desk_front",desk(174)); P("panel_grey",panel((78,84,80),175)); P("gen_front",generator(176)); P("map_top",mapping(177)); P("target",target()); P("minesign",minesign())
    F=(0,0,16,16)
    thing("radio","Радиостанция","Field radio",dict(f="radio_front",s="panel_olive",m="lamp_metal"),[bx(1.5,0,4,14.5,10,13,{"*":"s","n":"f"},n=F),bx(12.6,10,11,13.2,24,11.6,"m"),bx(3,10,6,8,11,11,"m")],kind="radioset",shape="1.5,0,4,14.5,10,13",hard=1.5,layer=None,gui=.6)
    thing("command_desk","Пульт оператора","Command desk",dict(f="desk_front",s="panel_grey",m="panel_dark"),[bx(0,0,3,16,9,16,"m"),bx(0,9,1,16,10.5,16,"s"),bx(0,10.5,9,16,20,13,{"*":"s","n":"f"},n=(0,0,16,10)),bx(2,10.5,2.6,14,11.1,7,"m",u=(2,9.5,14,13.5))],kind="desk",shape="0,0,1,16,10.5,16;0,10.5,9,16,16,13",hard=2,light=5,layer=None,gui=.55,ty=-1)
    cube("server_rack","Серверная стойка","Server rack",panel((44,48,52),173),top=panel((44,48,52),178),front=rack(172),hard=3,blast=6,sound="metal",light=4,kind="facing")
    thing("generator","Генератор","Generator",dict(f="gen_front",s="panel_olive",m="lamp_metal"),[bx(0,1.5,2,16,13,14,{"*":"s","n":"f","s":"f"},n=F,s=F),bx(1,0,3,15,1.5,13,"m"),bx(11,13,9,13,17,11,"m"),bx(2,13,5,8,14,11,"m")],shape="0,0,2,16,13,14",hard=3,layer=None)
    thing("map_table","Стол с картой","Map table",dict(t="map_top",w="trench_planks"),[bx(0,11,0,16,12.5,16,{"*":"w","u":"t"},u=F)]+[bx(x,0,z,x+2,11,z+2,"w") for x in (1,13) for z in (1,13)],shape="0,11,0,16,12.5,16;1,0,1,3,11,3;13,0,1,15,11,3;1,0,13,3,11,15;13,0,13,15,11,15",hard=2,sound="wood",layer=None)
    thing("target","Мишень","Shooting target",dict(f="target",w="trench_planks"),[bx(1,1,7.4,15,15,8.6,{"*":"w","n":"f","s":"f"},n=F,s=F),bx(3,0,8.6,4.4,15,10,"w"),bx(11.6,0,8.6,13,15,10,"w")],shape="1,0,7,15,15,10",hard=1,sound="wood",layer=None); thing("mine_sign","Табличка «Мины»","Mine warning sign",dict(f="minesign",w="trench_planks"),[bx(7.4,0,8,8.6,10,9.2,"w"),bx(2,5,7.8,14,17,8,"f",faces="ns",n=F,s=F)],shape="3,0,7,13,16,9",hard=.6,sound="wood")
    P("search_on",lens()); P("search_off",lens((150,154,150))); P("bunk_on",dome((255,236,178))); P("bunk_off",dome((150,146,128))); P("alarm_on",dome((255,60,46))); P("alarm_off",dome((120,30,26))); m="lamp_metal"
    thing("searchlight","Прожектор","Searchlight",dict(l="search_off",m=m,s="panel_olive"),[bx(4,0,4,12,2,12,m[:0]+"m"),bx(1.6,2,7,2.6,11,9,"m"),bx(13.4,2,7,14.4,11,9,"m"),bx(1.6,1.6,7,14.4,2.6,9,"m"),bx(2.8,3.4,4,13.2,13.8,13,"s"),bx(2.2,2.8,2.6,13.8,14.4,4,{"*":"s","n":"l"},n=F)],kind="lamp",shape="1.6,0,2.6,14.4,14.4,13",light=15,hard=1.5,layer=None,lit=dict(l="search_on"))
    thing("bunker_lamp","Бункерный светильник","Bunker lamp",dict(l="bunk_off",m=m),[bx(3,5,15,13,11,16,"m"),bx(4,6,12.4,12,10,15,"l",shade=False)]+[bx(x,5.4,12,x+.6,10.6,15,"m") for x in (4.6,7.7,10.8)]+[bx(3.6,7.7,12,12.4,8.3,15,"m")],kind="lamp",shape="3,5,12,13,11,16",light=14,hard=1,layer=None,lit=dict(l="bunk_on"))
    thing("alarm_lamp","Аварийная лампа","Alarm lamp",dict(l="alarm_off",m=m),[bx(4.5,0,4.5,11.5,2,11.5,"m"),bx(5.4,2,5.4,10.6,8,10.6,"l",shade=False),bx(6.2,8,6.2,9.8,8.8,9.8,"m")],kind="lamp",shape="4.5,0,4.5,11.5,8.8,11.5",light=9,hard=1,layer=None,lit=dict(l="alarm_on"))
    thing("siren","Сирена воздушной тревоги","Air raid siren",dict(s="panel_grey",m=m,d="panel_dark"),[bx(7,0,7,9,8,9,"m"),bx(5,0,5,11,1,11,"m"),bx(5,8,5,11,14,11,"s"),bx(3.6,7,2,12.4,15,5,{"*":"s","n":"d"}),bx(3.6,7,11,12.4,15,14,{"*":"s","s":"d"})],kind="siren",shape="3.6,0,2,12.4,15,14",hard=2,layer=None)
    steel_=dict(m="minetop",s="lamp_metal"); P("minetop",drum_top((86,96,62),180)); 
    thing("at_mine","Противотанковая мина","Anti-tank mine",steel_,[bx(3,0,3,13,2.2,13,{"*":"s","u":"m"},u=F),bx(5.5,2.2,5.5,10.5,3,10.5,{"*":"s","u":"m"},u=(4,4,12,12))],kind="mine",shape="3,0,3,13,3,13",hard=.5,blast=1,layer=None,gui=.8); thing("ap_mine","Противопехотная мина","Anti-personnel mine",steel_,[bx(5.5,0,5.5,10.5,1.4,10.5,{"*":"s","u":"m"},u=F),bx(7,1.4,7,9,2,9,"s")],kind="mine",shape="5.5,0,5.5,10.5,2,10.5",hard=.5,blast=1,layer=None,gui=1)
    P("spike_plate",spike_plate()); P("spike_tip",spike_tip())
    thing("spikes","Шипы для колёс","Road spikes",dict(p="spike_plate",t="spike_tip"),[bx(0,0,4.5,16,.7,11.5,{"*":"p","u":"p"},u=(0,4.5,16,11.5))]+[bx(x+d*k,.7+h,z+d*k,x+2-d*k,.7+h+1.05,z+2-d*k,"t",("y",22.5 if (x+z)%2 else -22.5,(x+1,0,z+1))) for x in (1,5,9,13) for z in (5.2,8.8) for k,h in ((0,0),(1,1.05),(2,2.1)) for d in (.36,)],kind="facingspikes",shape="0,0,4,16,2,12",hard=.8,blast=3,layer=None,gui=.8)
    craft("spikes",6,["nnn","iii"],n="minecraft:iron_nugget",i="minecraft:iron_ingot")
    I="minecraft:iron_ingot"
    craft("radio",1,["i  ","ibi","iri"],i=I,b="part_board",r="minecraft:redstone"); craft("command_desk",1,["gbg","iii","i i"],g="minecraft:glass_pane",b="part_board",i=I); craft("server_rack",1,["ibi","ibi","iri"],i=I,b="part_board",r="minecraft:redstone"); craft("generator",1,["ici","iri","iii"],i=I,c="minecraft:copper_ingot",r="minecraft:redstone_block"); craft("map_table",1,["ppp","w w"],p="minecraft:paper",w="trench_planks"); craft("target",2,["www","wrw","s s"],w="minecraft:wheat",r="minecraft:red_dye",s="minecraft:stick"); craft("mine_sign",4,["p","r","s"],p="minecraft:paper",r="minecraft:red_dye",s="minecraft:stick")
    craft("searchlight",1,["igi","ili"," i "],i=I,g="minecraft:glass",l="minecraft:glowstone"); craft("bunker_lamp",2,["iii","glg"],i="minecraft:iron_nugget",g="minecraft:glass_pane",l="minecraft:glowstone_dust"); craft("alarm_lamp",2,["rgr","ili"],i="minecraft:iron_nugget",r="minecraft:red_dye",g="minecraft:glass",l="minecraft:glowstone_dust"); craft("siren",1,["ini"," r "," i "],i=I,n="minecraft:note_block",r="minecraft:redstone"); craft("at_mine",2,["ipi","ggg","iii"],i=I,p="minecraft:heavy_weighted_pressure_plate",g="minecraft:gunpowder"); craft("ap_mine",4,[" p ","igi"],i="minecraft:iron_nugget",p="minecraft:stone_pressure_plate",g="minecraft:gunpowder")
def walls_():
    """Pictures and sliding doors: the game draws what is on them, here are the board behind and the plate for the hand."""
    tex("poster_back",panel((92,78,60),210)); tex("poster_front",posterfront(211)); [tex("gate_"+n,a) for n,a in gates_().items()]
    thing("poster","Картина","Picture",dict(f="poster_front",s="poster_back"),[bx(0,0,15,16,16,16,{"*":"s","n":"f"},n=(0,0,16,16))],kind="poster",shape="0,0,15,16,16,16",hard=.6,blast=2,sound="wood",layer=None,gui=.75)
    thing("gate","Сдвижная дверь","Sliding door",dict(f="gate_steel"),[bx(0,0,6,16,16,10,"f")],kind="gate",shape="0,0,6,16,16,10",hard=12,blast=1100,sound="metal",layer=None,gui=.7)
    craft("poster",4,["sss","ppp","sss"],s="minecraft:stick",p="minecraft:paper"); craft("gate",4,["iii","sbs","iii"],i="minecraft:iron_ingot",s="part_steel",b="part_board")
def standard_():
    """The foot of the pole on which the flag of a region flies; the pole and the flag are drawn by the game."""
    tex("standard_foot",plate(concrete((128,130,124),220),2)); i=np.zeros((S,S,4)); h=lambda x0,y0,x1,y1,c:i.__setitem__((slice(y0,y1),slice(x0,x1)),(*c,255)); h(8,28,24,31,(104,106,100)); h(8,28,24,29,(150,152,146)); h(11,25,21,28,(126,128,122)); h(11,25,21,26,(168,170,164)); h(13,2,15,25,(176,182,186)); h(14,2,15,25,(120,126,132)); h(12,1,16,3,(226,186,80))
    for x in range(15,29):
        o=int(round(1.4*math.sin((x-15)*.62))); h(x,4+o,x+1,15+o,tuple(int(v*(1.06-.16*math.sin((x-15)*.62+.9))) for v in (206,58,48))); h(x,8+o,x+1,11+o,tuple(int(v*(1.04-.14*math.sin((x-15)*.62+.9))) for v in (238,234,224)))
    tex("standard_icon",np.clip(i,0,255)); thing("standard","Штандарт области","Region standard",dict(c="standard_foot",m="lamp_metal"),[bx(2,0,2,14,4,14,"c"),bx(5,4,5,11,8,11,"c"),bx(7,8,7,9,16,9,"m")],kind="standard",shape="2,0,2,14,4,14;5,4,5,11,8,11;7,8,7,9,16,9",hard=20,blast=3600000,sound="stone",layer=None,gui=.8); item_flat("standard","standard_icon"); craft("standard",1,["sww","sww","ccc"],s="part_steel",w="minecraft:white_wool",c="mil_concrete")
def machines():
    """Computers, the panel of the television wall, the watching camera."""
    F=(0,0,16,16); tex("pc_dark",panel((38,42,46),190)); tex("pc_screen",desktop(191)); tex("pc_tower",tower(192)); tex("pc_keys",keys_(193)); tex("lap_screen",desktop(195,(74,90,58))); tex("tv_front",tvfront(196)); tex("tv_back",panel((44,48,52),197)); tex("cam_lens",camlens(198)); tex("cam_body",panel((206,208,204),199)); m="lamp_metal"
    thing("computer","Компьютер МОНОЛИТ","MONOLITH computer",dict(p="pc_dark",f="pc_screen",t="pc_tower",k="pc_keys",m=m),[bx(.5,3.4,8.6,11.5,11.4,9.6,{"*":"p","n":"f"},n=F),bx(5,0,8.6,7,4,10.4,"p"),bx(3,0,7,9,.6,12,"p"),bx(12,0,4.5,15.6,10.4,14.5,{"*":"p","n":"t"},n=(0,0,6,16)),bx(1,0,1.4,10.4,.8,4.6,{"*":"p","u":"k"},u=(0,0,16,6)),bx(11,0,2,12.4,.7,4,"p")],kind="desk",shape="0.5,0,7,11.5,11.4,12;12,0,4.5,15.6,10.4,14.5;1,0,1.4,12.4,0.8,4.6",hard=2,light=6,layer=None,gui=.8,ty=2)
    thing("laptop","Военный ноутбук","Rugged laptop",dict(p="panel_olive",f="lap_screen",k="pc_keys",m="pc_dark"),[bx(1.5,0,4,14.5,1.6,13,{"*":"p","u":"k"},u=(0,0,16,11)),bx(1.5,1.6,12,14.5,11.6,13.2,{"*":"p","n":"f"},n=F),bx(6.4,.3,3.4,9.6,1.2,4,"m")],kind="desk",shape="1.5,0,4,14.5,1.6,13;1.5,1.6,12,14.5,11.6,13.2",hard=1.5,light=5,layer=None,gui=.75,ty=2)
    thing("tv_panel","Панель экрана","Screen panel",dict(f="tv_front",s="tv_back"),[bx(0,0,13.2,16,16,16,{"*":"s","n":"f"},n=F)],kind="tvset",shape="0,0,13.2,16,16,16",hard=2,light=6,layer=None,gui=.7)
    thing("camera","Камера наблюдения","Security camera",dict(b="cam_body",l="cam_lens",m="pc_dark"),[bx(6.4,8,14.8,9.6,11.2,16,"m"),bx(7.4,9.2,11.6,8.6,10.4,14.8,"m"),bx(5.6,8,3.6,10.4,12.2,12,{"*":"b","n":"l"},n=F),bx(5.2,12.2,2.4,10.8,12.8,12.4,"b")],kind="camera",shape="5.2,8,2.4,10.8,12.8,16",hard=1.5,layer=None,gui=1.1,ty=-2)
    I="minecraft:iron_ingot"; R="minecraft:redstone"
    craft("computer",1,["igi","ibi","rkr"],i=I,g="minecraft:glass_pane",b="part_board",r=R,k="minecraft:stone_button"); craft("laptop",1,["ig ","ibi","rir"],i=I,g="minecraft:glass_pane",b="part_board",r=R); craft("tv_panel",2,["ggg","rbr","iii"],i=I,g="minecraft:glass_pane",b="part_board",r=R); craft("camera",1,["iii","gbr"],i=I,g="minecraft:glass_pane",b="part_board",r=R)
    # a camera that stands by itself: three legs, a column, the head at the height of a man's eyes. It looks where whoever put it down was looking
    leg=lambda ax,deg:bx(7.45,0,7.45,8.55,15.5,8.55,"m",(ax,deg,(8,15.5,8)))
    thing("tripod","Камера на штативе","Camera on a tripod",dict(b="cam_body",l="cam_lens",m="pc_dark",s="lamp_metal"),[leg("x",22.5),leg("z",22.5),leg("z",-22.5),bx(7.4,13,7.4,8.6,21.4,8.6,"s"),bx(6.2,15,6.2,9.8,16,9.8,"m"),bx(6.4,21.4,6.6,9.6,22.2,9.4,"m"),
        bx(5.6,22.2,5.4,10.4,26.6,12,{"*":"b","n":"l"},n=F),bx(5.2,26.6,4.6,10.8,27.2,12.4,"b"),bx(6.6,23,4.2,9.4,25.8,5.4,"m"),bx(10.4,23.4,8.6,11.4,24.4,13.6,"m"),bx(7.2,27.2,9,8.8,27.9,10.6,"s")],kind="cameratripod",shape="5,0,5,11,27.2,11",hard=1,layer=None,gui=.6,ty=-5)
    craft("tripod",1,[" c "," i ","i i"],c="camera",i=I)
def line_():
    """The assembly line is laid of these: the belt that the work stands on and the feet of its robot arms. The console is an entity with a picture of its own."""
    Y=(226,176,36); K=(34,34,36); O=(214,120,28)
    a=tread((52,54,58),231); a[:2]=Y; a[-2:]=Y; a[:,:2]=Y; a[:,-2:]=Y; a[2]*=.6; a[-3]*=.6; a[:,2]*=.6; a[:,-3]*=.6; tex("line_belt_top",a)
    tex("line_belt_side",stripes(steel((70,72,76),232),Y,K,8,3))
    b=panel(O,233); b[:6]=steel((52,54,58),234)[:6]; b[6]*=.6; b[-7:]=stripes(steel((70,72,76),235),Y,K,6,5)[-7:]; b[-8]*=.6; tex("line_arm_side",b)
    c=steel((60,62,66),236); d=np.hypot(xx-15.5,yy-15.5); ring=(d>7.5)&(d<12); c[ring]=np.array(O,float)*(.9+.2*noise(237,2.))[ring][:,None]; c[d<=7.5]*=.66; [bolt(c,x,y) for x,y in ((3,3),(27,3),(3,27),(27,27))]; tex("line_arm_top",c)
    thing("line_belt","Лента сборочной линии","Assembly line belt",dict(t="line_belt_top",s="line_belt_side"),[bx(0,0,0,16,4,16,{"*":"s","u":"t","d":"t"})],kind="block",shape="0,0,0,16,4,16",hard=3,blast=10,layer=None,gui=.7,ty=3)
    thing("line_arm","Основание роборуки","Robot arm foot",dict(s="line_arm_side",t="line_arm_top"),[bx(1,0,1,15,16,15,{"*":"s","u":"t","d":"t"})],kind="block",shape="1,0,1,15,16,15",hard=4,blast=12,layer=None,gui=.62)
    I="minecraft:iron_ingot"; craft("line_belt",8,["iii","iri"],i=I,r="minecraft:redstone"); craft("line_arm",1,["ipi","ibi","kkk"],i=I,p="minecraft:piston",b="part_board",k="minecraft:iron_block")
    put(D+"recipe/line.json",{"type":"minecraft:crafting_shaped","category":"misc","pattern":["IGI","RBR","IAI"],"key":{"I":"minecraft:iron_block","G":"minecraft:glass_pane","R":"minecraft:redstone","B":N+"part_board","A":"minecraft:anvil"},"result":{"id":N+"line","count":1}})
    # the console: metal, screen, keys, warning stripes, four tiles in one picture
    scr=desktop(241,(40,46,44)); m=panel((58,64,60),240); save(A+"textures/entity/line_console.png",np.vstack([np.hstack([m,scr]),np.hstack([keys_(242),stripes(steel((70,72,76),243),Y,K,8,7)])]))
    ic=np.zeros((S,S,4)); ic[10:30,3:29,:3]=panel((58,64,60),244)[10:30,3:29]; ic[10:30,3:29,3]=255; ic[2:16,6:26,:3]=desktop(245,(40,46,44))[4:18,6:26]; ic[2:16,6:26,3]=255; ic[26:30,3:29,:3]=stripes(steel((70,72,76),246),Y,K,6,9)[26:30,3:29]; save(A+"textures/item/line.png",ic); item_flat("line","monolith_f35b:item/line")
    LANG.update({"item.monolith_f35b.line":("Пульт сборочной линии «МОНОЛИТ»","MONOLITH assembly line console"),"entity.monolith_f35b.line":("Сборочная линия «МОНОЛИТ»","MONOLITH assembly line"),
     "gui.monolith_f35b.line.placed":("Пульт стоит. За ним клади ленту в один ряд: в пяти блоках, а для кораблей и больших самолётов дальше. По бокам от ленты ставь основания роборук. Свет покажет места.","The console is up. Lay the belt in one row behind it: five blocks away, farther for ships and big aircraft. Stand robot arm feet beside the belt. Light shows where."),
     "gui.monolith_f35b.line.room":("Здесь пульту тесно","No room for the console here"),
     "gui.monolith_f35b.line.short":("Лента коротка: нужно %s блоков в ряд, есть %s","The belt is too short: %s blocks in a row are needed, there are %s"),
     "gui.monolith_f35b.line.wide":("Корпус широкий и заденет пульт: лента должна лежать не ближе %s блоков от пульта, сейчас %s","This hull is wide and would hit the console: the belt has to lie at least %s blocks behind it, now it is %s"),
     "gui.monolith_f35b.line.needs":("Лента %s · от пульта %s","Belt %s · from the console %s"),
     "gui.monolith_f35b.line.needs2":("Руки в %s–%s блоках от ленты","Arm feet %s–%s blocks from the belt"),
     "gui.monolith_f35b.line.arms":("Нет роборук: поставь основания у ленты","No robot arms: stand their feet beside the belt"),
     "gui.monolith_f35b.line.idle":("Линия свободна · лента %s · роборук %s","Line is free · belt %s · arms %s"),
     "gui.monolith_f35b.line.work":("%s · %s%% · осталось %s","%s · %s%% · %s left"),
     "gui.monolith_f35b.line.wait":("%s ждёт детали: %s","%s waits for parts: %s"),
     "gui.monolith_f35b.line.reach":("Роборуки не достают до корпуса: ставь основания в %s–%s блоках от ленты, вдоль корпуса","The arms do not reach this hull: stand their feet %s to %s blocks from the belt, along the hull"),
     "gui.monolith_f35b.line.out":("%s готов и сходит с линии","%s is ready and leaves the line"),
     "gui.monolith_f35b.line.blocked":("%s готов, но место за лентой занято","%s is ready, but the place past the belt is taken"),
     "gui.monolith_f35b.line.dry":("%s готов, но за лентой нет воды: нужно %s м в длину и глубина от %s м","%s is ready, but there is no water past the belt: %s m long and at least %s m deep"),
     "gui.monolith_f35b.line.done":("Сошёл с линии: %s","Off the line: %s"),"gui.monolith_f35b.line.title":("Сборочная линия","Assembly line"),
     "gui.monolith_f35b.line.bring":("Заказ в долг: детали потом","On credit: parts come later"),"gui.monolith_f35b.line.bring2":("неси к пульту или в сундук","bring them here or to a chest"),
     "gui.monolith_f35b.line.there":("Это собирает сборочная линия","These are built on the assembly line"),"gui.monolith_f35b.line.shop":("Это собирает цех","These are built in the shop")})
if __name__=="__main__":
    for d in ("loot_table/blocks","recipe"): pass
    concretes(); field(); camos(); steelworks(); wires(); airfield(); supplies(); posts(); walls_(); standard_(); machines(); line_()
    open(D+"army_blocks.txt","w").write("# id kind hardness blast sound light layer shape; written by tools/gen_army_blocks.py\n"+"".join("%s %s %g %g %s %d %s %s\n"%(n,k,h,b,s,l,LAYER.get(n,"-"),sh or "-") for n,k,h,b,s,l,sh in B))
    T=RS+"data/minecraft/tags/block/"; j=json.load(open(T+"mineable/pickaxe.json")); soft=("sand","gravel"); wood=("wood","wool"); mine=[N+n for n,k,h,b,s,l,sh in B if s not in soft+wood]; old=[v for v in j["values"] if v.split(":")[1] not in {b[0] for b in B}]; put(T+"mineable/pickaxe.json",{"replace":False,"values":old+mine})
    put(T+"mineable/shovel.json",{"replace":False,"values":[N+b[0] for b in B if b[4] in soft]}); put(T+"mineable/axe.json",{"replace":False,"values":[N+b[0] for b in B if b[4]=="wood"]}); put(T+"walls.json",{"replace":False,"values":[N+w for w in WALLS]}); put(RS+"data/monolith_f35b/tags/block/crushable.json",{"replace":False,"values":[N+n for n in ("chain_fence","wire_fence","steel_bars","barbed_coil","camo_net_forest_side","camo_net_desert_side","camo_net_winter_side","camo_net_forest","camo_net_desert","camo_net_winter","mine_sign","target","map_table","radio","drum_olive","drum_blue","drum_rust","duckboard")]})
    LANG.update({**{"look.monolith_f35b.camo_"+k:v for k,v in dict(carbon=("Карбон","Carbon"),circuit=("Схема","Circuit"),neon=("Неон","Neon"),royal=("Королевский","Royal"),inferno=("Пламя","Inferno"),galaxy=("Галактика","Galaxy")).items()},"item.monolith_f35b.pda":("КПК МОНОЛИТ","MONOLITH pocket computer"),"item.monolith_f35b.mortar82":("Миномёт 2Б14 «Поднос», 82 мм","2B14 Podnos 82 mm mortar"),"item.monolith_f35b.mortar120":("Миномёт 2С12 «Сани», 120 мм","2S12 Sani 120 mm mortar"),"entity.monolith_f35b.mortar82":("Миномёт 82 мм","82 mm mortar"),"entity.monolith_f35b.mortar120":("Миномёт 120 мм","120 mm mortar"),"key.monolith_f35b.pda":("Открыть КПК","Open the pocket computer"),"itemGroup.monolith_f35b.blocks":("МОНОЛИТ: военные блоки","MONOLITH: army blocks"),"subtitles.monolith_f35b.air_siren":("Воет сирена","Air raid siren"),"hud.monolith_f35b.helipad_room":("Нужно место 5×5","It needs 5×5 blocks"),"hud.monolith_f35b.siren_on":("Сирена включена","Siren on"),"hud.monolith_f35b.siren_off":("Сирена выключена","Siren off")})
    for i,f in enumerate(("ru_ru","en_us")): p=A+"lang/%s.json"%f; j=json.load(open(p)); j.update({k:v[i] for k,v in LANG.items()}); json.dump(j,open(p,"w"),indent=2,ensure_ascii=False)
    print(len(B),"blocks")
