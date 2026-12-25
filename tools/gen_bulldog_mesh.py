# -*- coding: utf-8 -*-
"""RG-6 (6G30) "Bulldog": a six-shot 40 mm revolver grenade launcher, in metres, muzzle to -Z, origin in the right hand.
Parts: body, drum (turns about the axis), round_0..5 (grenades in the chambers, the first at the top under the barrel),
front (barrel, bracket and fore grip: swings aside for loading), sight (the ladder leaf, folds back onto the strap).
python3 gen_bulldog_mesh.py"""
from hardlib import *
KEY="bulldog"; M.CG_S,M.WL=0.,0.
AX=.105                       # height of the cylinder axis over the hand
ZF,ZR=-.175,-.030             # front and rear face of the cylinder
RC,RH=.046,.0203              # chambers sit on this circle; bore of a chamber
part("body")
box("body",(0,AX-.006,.018),(.031,.064,.034),"steel",bev=.010)                                   # the frame behind the cylinder: hammer and spring inside
box("body",(0,AX+.060,.024),(.016,.012,.030),"steel",bev=.005)
box("body",(0,AX+.084,-.090),(.0135,.0065,.104),"steel",bev=.003)                                 # the strap over the cylinder
for z in np.arange(-.180,-.004,.0125): box("body",(0,AX+.0925,z),(.0105,.0022,.0036),"rail")      # ribs for the sight
box("body",(0,AX-.084,-.090),(.011,.0055,.104),"steel",bev=.003)                                  # and the one under it
box("body",(0,AX-.050,-.187),(.011,.040,.0055),"steel",bev=.002)                                  # front post, below the axis only: the barrel is above
cyl("body",(0,AX,-.196),(0,AX,ZR+.002),.0095,"axle",14); lathe("body",[(-.214,.002),(-.214,.017),(-.208,.021),(-.196,.021),(-.194,.012)],"knob",18,"z",(0,AX,0))   # the axle and the knob that winds the spring
box("body",(0,.034-.055,.012),(.0165,.056,.0215),"grip",rot((1,0,0),-14),.008)                    # pistol grip
box("body",(0,.040,-.034),(.004,.011,.004),"axle",rot((1,0,0),18))                                # trigger
for c,h in (((0,.020,-.068),(.004,.0030,.036)),((0,.036,-.100),(.004,.018,.0030))): box("body",c,h,"steel")   # guard
cyl("body",(0,AX-.022,.050),(0,AX-.022,.250),.0135,"tube",16); cyl("body",(0,AX-.022,.250),(0,AX-.022,.352),.0105,"axle",14)   # the stock slides in its sleeve
lathe("body",[(.244,.0135),(.246,.0165),(.258,.0165),(.260,.0135)],"rail",16,"z",(0,AX-.022,0))
box("body",(0,AX-.034,.368),(.0185,.058,.016),"rubber",bev=.008)                                  # butt pad on its spring
box("body",(0,AX-.022,.356),(.010,.030,.006),"steel",bev=.003)
lathe("body",[(ZR+.002,.012),(ZR+.002,.0735),(ZR+.006,.0755),(ZR+.012,.0755),(ZR+.014,.070)],"shield",36,"z",(0,AX,0))               # the plate the grenades rest against
for z in (.045,-.170): lathe("body",[(-.004,.0045),(.004,.0045)],"axle",8,"x",(-.036 if z>0 else -.016,AX+(.02 if z>0 else .084),z))   # sling swivels
part("drum",(0,AX,-.10),(0,0,1))
lathe("drum",[(ZF,.0700),(ZF+.004,.0725),(ZR-.004,.0725),(ZR,.0700)],"drum",36,"z",(0,AX,0))
lathe("drum",[(ZF,.0700),(ZF,.0100)],"face",36,"z",(0,AX,0),(0,0,-1)); lathe("drum",[(ZR,.0700),(ZR,.0100)],"back",36,"z",(0,AX,0),(0,0,1))
for i in range(6):                                                                                 # ribs between the chambers: something for the eye to follow when it turns
    a=math.radians(60+60*i); box("drum",(math.cos(a)*.0722,AX+math.sin(a)*.0722,(ZF+ZR)/2),(.0022,.0050,.046),"rib",rot((0,0,1),math.degrees(a)-90),.0015)
SPOT=[(math.cos(math.radians(90+60*i))*RC,AX+math.sin(math.radians(90+60*i))*RC) for i in range(6)]
for i,(x,y) in enumerate(SPOT):
    p=part("round_%d"%i,(x,y,-.125),(0,0,1))
    lathe(p,[(-.0745,.002),(-.0745,.0188),(-.080,.0198),(-.150,.0198),(-.160,.0190),(-.169,.0155),(-.175,.0100),(-.1785,.0040),(-.179,.0012)],"round",16,"z",(x,y,0))
HX,HY=-.058,AX+.052                                                                                # the hinge the front turns about
part("front",(HX,HY,-.19),(0,0,1)); BY=AX+RC
lathe("front",[(-.330,.0240),(-.326,.0285),(-.300,.0285),(-.296,.0262),(-.186,.0262),(-.182,.0300),(-.178,.0300)],"barrel",24,"z",(0,BY,0))
lathe("front",[(-.330,.0240),(-.330,RH)],"barrel",24,"z",(0,BY,0),(0,0,-1)); lathe("front",[(-.330,RH),(-.180,RH)],"bore",24,"z",(0,BY,0),"in")
box("front",((HX)/2,HY+.012,-.188),(abs(HX)/2+.012,.010,.0075),"steel",bev=.003); cyl("front",(HX,HY,-.200),(HX,HY,-.176),.0085,"axle",12)   # the arm from the hinge to the barrel
box("front",(0,BY-.036,-.246),(.013,.010,.050),"steel",bev=.004); box("front",(0,BY-.036-.060,-.246),(.0155,.052,.0195),"grip",rot((1,0,0),6),.008)   # fore grip under the barrel
box("front",(0,BY+.034,-.316),(.0025,.010,.004),"steel"); box("front",(0,BY+.027,-.316),(.008,.003,.007),"steel")                 # front sight
part("sight",(-.0245,AX+.0935,-.020),(1,0,0))
for x in (-.036,-.013): box("sight",(x,AX+.0935+.040,-.020),(.0018,.040,.0022),"leaf")
for y in (.004,.022,.040,.058,.078): box("sight",(-.0245,AX+.0935+y,-.020),(.0125,.0016,.0020),"leaf")
box("sight",(-.0245,AX+.0935-.002,-.020),(.0135,.004,.006),"steel")
flat=dict(shield=(48,50,52),rib=(44,46,49),steel=(54,56,58),rail=(40,41,43),axle=(118,120,122),knob=(70,72,74),grip=(30,31,32),tube=(60,62,64),rubber=(34,34,34),drum=(70,75,82),face=(62,66,72),back=(50,52,54),
          round=(214,214,210),barrel=(50,52,54),bore=(14,14,15),leaf=(150,152,150))
from PIL import Image,ImageDraw,ImageFont
def label(t,h=90):
    f=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",h); w=int(f.getlength(t)); im=Image.new("L",(w,h+20),0); ImageDraw.Draw(im).text((0,0),t,255,font=f); return np.array(im)/255.
def stamp(c,u,v,ok,im,col,a=.85):
    h,w=im.shape; i=np.clip((v*h).astype(int),0,h-1); j=np.clip((u*w).astype(int),0,w-1); m=(im[i,j]*(ok&(u>0)&(u<1)&(v>0)&(v<1))*a)[...,None]; return c*(1-m)+np.array(col,float)*m
LB=label("6Г30")
rg=np.random.default_rng(7); Kv=rg.normal(size=(20,3));Kv/=np.linalg.norm(Kv,axis=1,keepdims=True);Kf=rg.uniform(30,140,20);Ph=rg.uniform(0,6.28,20)
def wave(X,Y,Z,a,b): return sum(np.sin((X*Kv[i,0]+Y*Kv[i,1]+Z*Kv[i,2])*Kf[i]+Ph[i]) for i in range(a,b))/math.sqrt(b-a)
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    grain=np.random.default_rng(int(abs(g["G"]).sum()*100000)%2**31).normal(0,1,X.shape)[...,None]
    c=np.ones(X.shape+(3,))*np.array(flat[k],float); lu,lv=max(g["w"],1e-3),max(g["h"],1e-3); e=np.minimum(np.minimum(U,1-U)*lu if not g["closed"] else 9,np.minimum(V,1-V)*lv)
    if k in("steel","drum","barrel","tube","knob","face","back","rail","shield","rib"):                          # parkerised steel, bright where hands and holsters rub
        c=c*(1+.07*wave(X,Y,Z,0,10))[...,None]; w=np.clip(1-e/.0016,0,1)*np.clip(.45+wave(X,Y,Z,10,20),0,1); c=c+(np.array((168,170,172.))-c)*(w*.55)[...,None]
    if k=="drum":                                                                                  # six flutes between the chambers, a groove near each end
        a=np.degrees(np.arctan2(Y-AX,X))%60; f=np.clip(1-np.abs(a-0)/7,0,1)+np.clip(1-np.abs(a-60)/7,0,1); mid=(Z>ZF+.022)&(Z<ZR-.030)
        c=c*(1-.42*np.where(mid,f,0))[...,None]; c=np.where(((np.abs(Z-ZF-.012)<.0012)|(np.abs(Z-ZR+.012)<.0012))[...,None],c*.55,c)
    if k=="steel": c=stamp(c,(np.where(X>0,-1,1)*(Z-.018)+.027)/.054,(AX+.012-Y)/(.054*LB.shape[0]/LB.shape[1]),(ax>.030)&(Z>-.02)&(Z<.056),LB,(226,226,214))
    if k=="face":
        for x,y in SPOT:
            r=np.hypot(X-x,Y-y); c=np.where((r<RH)[...,None],np.array((12,12,13.)),c); c=np.where(((r>=RH)&(r<RH+.0022))[...,None],c*1.35+18,c)
        if k=="back": c=np.where((np.hypot(X,Y-AX)<.030)[...,None],c*.8,c)
    if k=="round":                                                                                 # aluminium fuse, a copper band; the renderer tints the whole by its kind
        c=np.where((Z<-.150)[...,None],np.array((232,232,228.)),c); c=np.where((np.abs(Z+.083)<.0032)[...,None],np.array((206,150,96.)),c); c=np.where((np.abs(Z+.148)<.0012)[...,None],c*.6,c)
        c=c*(1+.03*wave(X,Y,Z,0,10))[...,None]
    if k=="grip": c=c*(1+.10*np.sign(np.sin(Y*900)*np.sin(Z*900)))[...,None]; c=np.where((e<.003)[...,None],c*1.25,c)
    if k=="rubber": c=c*(1+.12*np.sign(np.sin(Y*520)))[...,None]
    if k=="leaf": c=np.where((np.sin(Y*2200)>.6)[...,None],np.array((236,236,230.)),c*.55)
    if k=="bore": c=c*(1+.5*np.clip(np.sin(np.arctan2(Y-AX-RC,X)*12+Z*160),0,1))[...,None]         # rifling
    if k=="axle": c=c*(1+.05*wave(X,Y,Z,0,10))[...,None]
    return c+grain*1.6
M.finish(KEY,painter,kmax=30)
