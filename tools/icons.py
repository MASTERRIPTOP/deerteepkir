"""Inventory icons rendered from the models: JET=<key> python3 icons.py"""
import os,sys
from preview_mesh import *
import fleet
import json as _j
if KEY in fleet.K and "wheel" in F:
    import preview_tank as T, h_sheet; k_=fleet.K[KEY]; h_sheet.roll(T.PM,k_["wheels"],k_["tx"],k_["rw"],2)
elif KEY in fleet.K or KEY in("t90m","m2a3","raskol","centurion","prigovor","jagdtiger","fv4005","sprut"):
    import preview_tank as T; T.PM.F.pop("bolt",None); T.instance()
if KEY=="ka52":
    import preview_heli as T; T.rotors()
if KEY in("mi24","ah64","rah66","ec665","grom","mi26"):
    import preview_single as T; T.rotors(40)
if KEY=="himars":
    import preview_truck as T; T.build(-40,48)
if KEY in("topol","pantsir","tos","s400","gepard","dome","iskander"):
    import preview_rig as T; T.build(**{"iskander":dict(el=62,jack=1),"topol":dict(el=38,jack=1),"pantsir":dict(az=35,el=30,radar=60),"tos":dict(az=20,el=30),"s400":dict(el=52,jack=1,radar=60),"gepard":dict(az=25,el=30,radar=50),"dome":dict(az=0,el=50,radar=60)}[KEY])
if KEY in("palianytsia","bober","lucas","geran2","geran3","geran4","geran5","filin","lancet","switchblade","harop","tb2","mq9"):
    import preview_uav as PU; PU.hang(); [PU.PM.F.pop(k,None) for k in("ramp","booster")]
if KEY in("liutyi","kosa","lis","tu141","quad","agro","orlan"):
    import preview_mesh as PM; [PM.F.pop(k,None) for k in("ramp","chute","rocket")]
if KEY in("v9","shakal","shershen"):
    import preview_pickup as T; T.build(20,*{"shakal":(-25,14),"shershen":(-20,18)}.get(KEY,()))
if KEY=="an124": [F.pop(k,None) for k in ("rampf1","rampf2","pilot_l","pilot_r")]
if KEY=="pumpjack": F.pop("pitman",None)
import h_rigs
if KEY in h_rigs.R_:
    import preview_hrig as T; e_=T.k_["mount"]; T.build(0 if not e_[3] else 25,min(35,e_[6]) if e_[6]<80 or T.k_["kin"]!="S400" else 45,12,1 if T.k_.get("jackZ") else 0)
import h_helis2 as h_helis
if KEY in h_helis.H_:
    import preview_hheli as T; T.rotors(40,2,.62)
import convoy
if KEY in convoy.F:
    import preview_convoy as T; T.PM.F.pop("whip",None); T.build(20,-20,8)
if KEY=="rybak": F.pop("net",None)
POSE={}
if os.environ.get("PARTS"): keep_=set(os.environ["PARTS"].split(",")); [F.pop(k,None) for k in list(F) if k.split("~")[0] not in keep_]          # only some parts of a shape, under a name of their own
if KEY=="v22":
    import preview_mesh as PM; PM.CHAIN.update(rot_l=("vnoz_l",),rot_r=("vnoz_r",)); POSE=dict(pose={"vnoz_l":92,"vnoz_r":92})                     # it stands with its propellers up
if os.environ.get("ANGLE"): POSE=dict(POSE); at_=[float(v) for v in os.environ["ANGLE"].split(",")]          # for a picture that is no icon: yaw, pitch
shot=lambda bg:np.array(view(at_[0] if os.environ.get("ANGLE") else {**dict.fromkeys(("admiral","gorshkov","burlak","rybak","lazur","strela"),40),"t90m":-125,"ka52":-135,"mi24":-135,"ah64":-135,"rah66":-135,"ec665":-135,"grom":-135,"mi26":-135,"lun":-140,"himars":-140,"m2a3":40,"v9":40,"shakal":40,"shershen":40,"raskol":-125,"centurion":-125,"prigovor":-125,"jagdtiger":-125,"fv4005":-125,"sprut":-125,"terminal":205,"nemesis":40,"jetski":40,"utes":40,**{k:-135 for k in h_helis.H_}}.get(KEY,40 if KEY in convoy.F or KEY in h_rigs.R_ or KEY in fleet.K and fleet.K[KEY].get("wheeled") else -125 if KEY in fleet.K else -140 if KEY not in("javelin","igla","ewgun","carbine") else 62),at_[1] if os.environ.get("ANGLE") else 24,512,512,bg=bg,ss=1,**POSE)).astype(int)
m=np.abs(shot((0,0,0))-shot((255,255,255))).max(2)<250; a=np.clip(shot((90,110,125))*(1.0 if KEY in("harop","tb2","mq9","lancet","lucas","palianytsia") else 1.2)+4,0,255)
im=Image.fromarray(np.uint8(np.dstack([a,m*255])),"RGBA"); b=im.getbbox(); im=im.crop(b)
def sprite(im,n):
    """A picture of n by n pixels as the game draws its own things: few tones, a dark rim, no half transparent edge."""
    s=max(im.size); q=Image.new("RGBA",(s,s)); q.paste(im,((s-im.width)//2,(s-im.height)//2)); f=np.array(q).astype(np.float32); f[...,:3]*=f[...,3:]/255
    ch=[np.asarray(Image.fromarray(f[...,c]).resize((n,n),Image.BOX)) for c in range(4)]; al=ch[3]; rgb=np.stack(ch[:3],-1)*255/np.maximum(al,1)[...,None]
    on=al>96; thin=al>52                                                          # barrels, blades and masts are thinner than a pixel and must not go
    nb=np.zeros_like(on,int); P=np.pad(on,1).astype(int)
    for dy in(-1,0,1):
        for dx in(-1,0,1): nb+=P[1+dy:n+1+dy,1+dx:n+1+dx]
    on=on|thin&(nb<=4)
    lum=rgb@np.array([.3,.59,.11],np.float32); L=lum[on]; lo,hi=np.percentile(L,3),np.percentile(L,97); k=max(1.0,min(1.6,150/max(20,hi-lo)))
    rgb=(rgb-L.mean())*k+L.mean()*1.04                                             # a little more light and shade than the model has
    P=np.pad(on,1); edge=on&~(P[:-2,1:-1]&P[2:,1:-1]&P[1:-1,:-2]&P[1:-1,2:]); low=on&~P[2:,1:-1]
    rgb[edge]*=.80; rgb[low]*=.80; rgb=np.clip(rgb,0,255).astype(np.uint8)
    flat=Image.fromarray(rgb[on][None]); pal=flat.quantize(20,method=Image.Quantize.MEDIANCUT,dither=Image.Dither.NONE).convert("RGB")
    o=np.zeros((n,n,4),np.uint8); o[on,:3]=np.asarray(pal)[0]; o[on,3]=255; return Image.fromarray(o)
sprite(im,int(os.environ.get("SIDE","32"))).save((os.environ.get("ICONS") or A+"/textures/item")+"/%s.png"%os.environ.get("NAME",KEY))
