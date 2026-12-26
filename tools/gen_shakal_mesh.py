# -*- coding: utf-8 -*-
"""MONOLITH "Shakal": a lifted light pickup with a 12.7 mm machine gun on a ring in the bed. 5.2 long, 1.86 wide."""
from pickuplib import *
t=Truck(wb=3.09,W=.915,flare=.022,sill=.60,waist=.88,yh0=1.13,yb=1.235,rise=.0,yr=1.815,crown=.05,zs=-2.05,zc=-1.06,zf=-2.42,zr=2.72,lean=.10,square=2.9,R=.43,Ra=.49,tx=.79,tw=.13,rim=.52,trimw=.045,
 zw0=-1.12,zw1=-.36,wc=.15,gb=.825,gt=.655,zb0=1.00,zb1=.88,zd0=-.93,zd1=.11,zd2=.90,zd2t=.78,mz=.12,handle="dark",darkmirror=True,seat=.74,zs1=-.06,zs2=.55,floor=.83,shocks=True)
part("body"); part("headlight"); part("taillight")
t.front(); t.bonnet(.055,.018); t.glasshouse(); t.doors(); t.arches(); t.bed(); t.rear_bumper("steel",.12); t.chassis(); t.cabin(); t.bumper(.50,.78,.06)
for x in np.linspace(-.42,.42,2): pass
t.patch("body",-.47,.47,.83,1.06,"bore",.003,X0=-.52,X1=.52,n=13)
for y in(.86,.925,.99): t.patch("body",-.47,.47,y,y+.030,"dark",.004,n=13,h=.018)
t.patch("body",-.15,.15,.885,1.005,"dark",.012,n=5,h=.022,den=2.5)
for sg in(-1,1):
    t.lampbox(sg,.55,.84,.90,1.045); lathe("headlight",[(0,.050),(-.02,.045),(-.024,.002)],"led",18,"z",(sg*.66,.975,t.nose(sg*.66,.975,.016)[2]),(0,0,-1)); a,b=sorted((sg*.76,sg*.84)); t.patch("body",a,b,.915,1.03,"amber",.012,n=4,h=.012)
# bull bar with winch and spare lamps, snorkel, roof rack with jerrycans, light bar
zb=-2.60; B=lambda a,b,r=.032,k="dark":cyl("body",a,b,r,k,12)
for sg in(-1,1):
    B((sg*.34,.56,zb),(sg*.34,1.17,zb-.02)); B((sg*.34,1.17,zb-.02),(sg*.26,1.24,zb+.0)); B((sg*.34,.98,zb-.01),(sg*.74,.94,zb+.15)); B((sg*.74,.94,zb+.15),(sg*.86,.66,zb+.33)); B((sg*.34,.62,zb),(sg*.34,.60,-2.3),.04)
    lathe("headlight",[(zb-.09,.085),(zb-.105,.075),(zb-.110,.002)],"lamp",22,"z",(sg*.19,1.06,0),(0,0,-1)); lathe("body",[(zb+.03,.03),(zb-.03,.075),(zb-.09,.095),(zb-.10,.088)],"dark",22,"z",(sg*.19,1.06,0)); box("body",(sg*.42,.52,zb-.02),(.028,.05,.05),"red",bev=.01)
B((-.26,1.24,zb),(.26,1.24,zb)); B((-.34,.96,zb-.01),(.34,.96,zb-.01)); B((-.34,.62,zb),(.34,.62,zb))
box("body",(0,.70,zb+.03),(.24,.065,.07),"dark",bev=.02); lathe("body",[(-.13,.045),(.13,.045)],"steel",14,"x",(0,.70,zb-.03)); box("body",(0,.61,zb-.05),(.05,.03,.015),"red")
B((.88,1.16,-1.30),(.90,1.30,-1.18),.036); B((.90,1.30,-1.18),(.755,1.86,-.36),.036); box("body",(.75,1.93,-.38),(.050,.075,.060),"dark",bev=.02)
y=1.955; 
for sg in(-1,1):
    B((sg*.60,y,-.20),(sg*.60,y,.84),.018); B((sg*.60,y+.13,-.20),(sg*.60,y+.13,.84),.018)
    for z in(-.20,.32,.84): B((sg*.60,1.83,z),(sg*.60,y+.13,z),.014)
for z in np.linspace(-.20,.84,8):
    for sg in(-1,1): B((sg*.60,y,z),(sg*(.60 if z<.1 else 0)*0+sg*(.02 if z<.1 else .15),y,z),.012)
B((-.60,y+.13,-.20),(.60,y+.13,-.20),.018)
for sg in(-1,1): B((sg*.60,y+.13,.84),(sg*.17,y+.13,.84),.018); B((sg*.17,y+.13,.84),(sg*.17,y,.84),.014); B((sg*.15,y,.10),(sg*.15,y,.84),.012)
for x in(-.48,-.27): box("body",(x,y+.18,.55),(.085,.165,.23),"can",bev=.03); box("body",(x,y+.36,.50),(.016,.018,.10),"can"); lathe("body",[(y+.33,.035),(y+.375,.035),(y+.38,.002)],"steel",12,"y",(x,0,.70))
box("body",(.37,y+.11,.44),(.20,.095,.32),"wood",bev=.01); box("body",(.37,y+.11,.44),(.205,.02,.325),"dark"); 
box("body",(0,y+.075,-.235),(.50,.032,.035),"dark",bev=.012)
for x in np.linspace(-.44,.44,9): box("headlight",(x,y+.075,-.273),(.040,.022,.004),"led")
for sg in(-1,1):
    x=t.W-.09; z=t.zr; box("body",(sg*x,1.04,z-.01),(.058,.13,.022),"bore",bev=.01); box("taillight",(sg*x,1.09,z+.014),(.047,.062,.008),"redlamp",bev=.005); box("body",(sg*x,.995,z+.014),(.047,.026,.008),"amber",bev=.005); box("body",(sg*x,.945,z+.014),(.047,.018,.008),"white",bev=.005)
    box("body",(sg*(t.W-.10),.53,-.02),(.045,.035,.86),"dark",bev=.012)
    for zz in(-1.545,1.545): box("body",(sg*.79,.55,zz+.60),(.14,.20,.010),"rubber")
# ammunition in the bed
for i,(x,z) in enumerate(((-.60,1.22),(-.60,1.56),(.60,1.24),(.60,1.58))): box("body",(x,.95,z),(.10,.115,.155),"era",bev=.012); box("body",(x,1.07,z),(.07,.008,.02),"steel")
# ---------------------------------------------------------------- the gun
GZ=1.80; n=part("mount",(0,.84,GZ),(0,1,0)); lathe(n,[(.845,.30),(.875,.30),(.885,.22),(.885,.002)],"dark",32,"y",(0,0,GZ),(0,1,0)); cyl(n,(0,.88,GZ),(0,1.80,GZ),.052,"dark",16,r2=.042); 
for a in(0,120,240): r=math.radians(a); cyl(n,(.24*math.sin(r),.88,GZ+.24*math.cos(r)),(.04*math.sin(r),1.42,GZ+.04*math.cos(r)),.022,"dark",8)
lathe(n,[(1.78,.07),(1.86,.07),(1.88,.05)],"steel",18,"y",(0,0,GZ))
for sg in(-1,1): box(n,(sg*.078,1.96,GZ),(.012,.115,.055),"steel",bev=.0); lathe(n,[(sg*.09,.040),(sg*.115,.040),(sg*.118,.002)],"steel",14,"x",(0,2.02,GZ),(sg,0,0))
n=part("gun",(0,2.02,GZ),(1,0,0)); Y=2.045
box(n,(0,Y,GZ+.05),(.058,.070,.34),"dark",bev=.018); box(n,(0,Y+.082,GZ-.02),(.050,.018,.16),"dark",bev=.012); box(n,(0,Y-.012,GZ+.41),(.050,.060,.03),"steel",bev=.01)
lathe(n,[(GZ-.28,.050),(GZ-.40,.050),(GZ-.42,.042)],"dark",20,"z",(0,Y,0)); cyl(n,(0,Y,GZ-.40),(0,Y,GZ-1.42),.021,"steel",16,r2=.018)
for k in range(17): z=GZ-.44-k*.036; lathe(n,[(z,.022),(z-.004,.037),(z-.014,.037),(z-.018,.022)],"steel",18,"z",(0,Y,0))
lathe(n,[(GZ-1.40,.020),(GZ-1.42,.036),(GZ-1.50,.036),(GZ-1.52,.030),(GZ-1.60,.040),(GZ-1.605,.014),(GZ-1.55,.013)],"dark",20,"z",(0,Y,0)); lathe(n,[(GZ-1.56,.014),(GZ-1.56,.002)],"bore",12,"z",(0,Y,0),(0,0,-1))
cyl(n,(0,Y-.052,GZ-.30),(0,Y-.052,GZ-1.02),.015,"steel",10)
for sg in(-1,1): cyl(n,(sg*.05,Y-.02,GZ+.42),(sg*.115,Y-.02,GZ+.47),.012,"steel",8); cyl(n,(sg*.115,Y-.09,GZ+.475),(sg*.115,Y+.055,GZ+.475),.021,"wood",12)
box(n,(0,Y+.02,GZ+.445),(.03,.022,.012),"red",bev=.004)
box(n,(-.185,Y-.06,GZ-.02),(.095,.135,.165),"era",bev=.012); box(n,(-.185,Y+.078,GZ-.02),(.097,.010,.168),"dark")
for k in range(6): u=k/5; cyl(n,(-.10+u*.05,Y+.085+.03*math.sin(u*3.14),GZ-.10),(-.10+u*.05,Y+.085+.03*math.sin(u*3.14),GZ+.05),.0085,"brass",8)
cyl(n,(0,Y+.10,GZ+.10),(0,Y+.19,GZ+.10),.007,"steel",6); lathe(n,[(-.004,.050),(.004,.050),(.004,.044),(-.004,.044),(-.004,.050)],"steel",22,"z",(0,Y+.21,GZ-.62)); cyl(n,(0,Y+.03,GZ-.62),(0,Y+.16,GZ-.62),.007,"steel",6)
for a in(0,90): r=math.radians(a); cyl(n,(-.045*math.cos(r),Y+.21-.045*math.sin(r),GZ-.62),(.045*math.cos(r),Y+.21+.045*math.sin(r),GZ-.62),.003,"steel",4)
# shield: two angled plates with a slot for the sight
for sg in(-1,1):
    q=[(sg*.075,Y-.42,GZ-.30),(sg*.50,Y-.36,GZ-.14),(sg*.50,Y+.24,GZ-.10),(sg*.075,Y+.33,GZ-.26)]; 
    for d,o in((-.006,-1),(.006,1)): quad(n,*[(a,b,c+d) for a,b,c in q],"paint",(0,0,o))
    for i in range(4): A,C=q[i],q[(i+1)%4]; m=(V3(A)+V3(C))/2-sum(map(V3,q))/4; quad(n,(A[0],A[1],A[2]-.006),(C[0],C[1],C[2]-.006),(C[0],C[1],C[2]+.006),(A[0],A[1],A[2]+.006),"dark",m)
    cyl(n,(sg*.06,Y-.03,GZ-.12),(sg*.30,Y-.05,GZ-.20),.012,"steel",6)
    for u,v in((.15,.12),(.85,.12),(.85,.88),(.15,.88)): p=bil(q,u,v); M.blob(n,(p[0],p[1],p[2]-.008),(.013,.013,.008),"steel",8,5)
t.wheel(8,"steel")
FLAT.update(can=(74,82,54),brass=(176,138,62))
_p=make_painter((178,160,122),(140,118,84),(92,84,62),cover=(.55,1.05),dust=(150,130,96),rim=(58,58,54),marks=[("door_f","ШАКАЛ",-.42,.52,.82,.13,.8,(52,46,36))])
GR=label("M-12")
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    c=_p(g,k,X,Y,Z,ax,Ny,U,V,px)
    if k=="dark" and g["part"]=="body": c=stamp(c,(.13-X)/.26,(.985-Y)/.080,(Z<-2.2)&(Y>.89)&(Y<1.0)&(ax<.14),GR,(206,196,170),1.)
    return c
if __name__=="__main__": M.finish("shakal",painter,110)
