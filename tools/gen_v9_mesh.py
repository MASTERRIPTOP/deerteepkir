# -*- coding: utf-8 -*-
"""MONOLITH V9: a full-size double cab of our own design. 5.6 long, 2.0 wide, 1.93 high, 3.36 between the axles."""
from pickuplib import *
t=Truck(wb=3.36,W=.985,flare=.018,sill=.55,waist=.86,yh0=1.135,yb=1.245,rise=.03,yr=1.865,crown=.055,zs=-2.20,zc=-1.17,zf=-2.60,zr=2.93,lean=.05,square=3.6,R=.41,Ra=.475,tx=.83,tw=.135,rim=.60,trimw=.022,
 zw0=-1.23,zw1=-.42,wc=.14,gb=.885,gt=.70,zb0=1.13,zb1=.98,zd0=-1.02,zd1=.12,zd2=1.02,zd2t=.86,mz=.12,handle="dark",darkmirror=True,seat=.76,zs1=-.10,zs2=.66,floor=.84,shocks=False)
part("body"); part("headlight"); part("taillight")
t.front(); t.bonnet(.045,.022); t.glasshouse(); t.doors(); t.arches(); t.bed(); t.rear_bumper(); t.chassis(); t.cabin(); t.bumper(.42,.74,.055)
# face: a wide framed grille with the name across it, stacked light bars at the corners
t.patch("body",-.60,.60,.77,1.085,"bore",.002,X0=-.64,X1=.64,n=15)
for y in(.785,.84,.895,1.045): t.patch("body",-.60,.60,y,y+.022,"dark",.004,n=15,h=.022)
for x in np.linspace(-.56,.56,15): t.patch("body",x-.006,x+.006,.80,.94,"dark",.003,n=2,h=.010)
t.patch("body",-.62,.62,.945,1.030,"dark",.010,n=15,h=.028,den=2.5); t.patch("body",-.645,.645,1.068,1.095,"rim",.006,n=15,h=.026); t.patch("body",-.605,.605,.755,.775,"rim",.006,n=15,h=.022)
for sg in(-1,1):
    t.patch("body",*sorted((sg*.602,sg*.628)),.765,1.075,"rim",.006,X0=min(sg*.634,sg*.66),X1=max(sg*.634,sg*.66),n=3,h=.024)
    t.lampbox(sg,.675,.915,.965,1.065,bars=2); t.lampbox(sg,.690,.915,.80,.935,kind="led",bars=3)
    a,b=sorted((sg*.66,sg*.86)); t.patch("body",a,b,.50,.60,"bore",.060); lathe("headlight",[(0,.045),(-.012,.042),(-.016,.002)],"lamp",18,"z",(sg*.74,.55,t.nose(sg*.74,.55,.058)[2]),(0,0,-1))
    box("body",(sg*.38,.40,-2.60),(.030,.045,.05),"red",bev=.01)
t.patch("body",-.46,.46,.45,.66,"bore",.058,n=9)
for y in(.49,.55,.61): t.patch("body",-.45,.45,y,y+.016,"dark",.058,n=9,h=.014)
t.patch("body",-.26,.26,.665,.735,"plate",.057,n=5,den=2.5)
# stacked tail lamps, sports bar, steps, roof bar and rails, tow cover
for sg in(-1,1):
    z=t.zr; x=t.W-.095; box("body",(sg*x,1.03,z-.02),(.062,.20,.028),"bore",bev=.01); 
    for y in(.90,1.03,1.16): box("taillight",(sg*x,y,z+.012),(.050,.050,.010),"redlamp",bev=.006)
    box("body",(sg*x,.965,z+.012),(.050,.010,.008),"white")
    box("body",(sg*(t.W+.045),.415,.03),(.075,.022,1.02),"dark",bev=.012); box("body",(sg*(t.W+.045),.438,.03),(.050,.004,.95),"rubber")
    for zz in(-.7,.1,.85): cyl("body",(sg*.44,.52,zz),(sg*(t.W+.02),.42,zz),.022,"dark",8)
    xi=t.W-.115; yb=t.belt(1.4)
    pr=[(1.26,yb),(1.26,yb+.10),(1.36,yb+.34),(1.52,yb+.34),(1.95,yb+.06),(2.05,yb)]; prism("body",[(1.24,yb),(1.36,yb+.44),(1.50,yb+.44),(1.44,yb)],sg*(xi-.03),sg*(xi+.035),"dark"); prism("body",[(1.44,yb+.34),(1.50,yb+.40),(2.32,yb+.045),(2.36,yb)],sg*(xi-.025),sg*(xi+.03),"dark")
    cyl("body",(sg*.60,1.925,-.20),(sg*.60,1.925,.86),.016,"dark",8)
    for zz in(-.20,.33,.86): box("body",(sg*.60,1.905,zz),(.016,.018,.03),"dark")
    s=sg; box("body",(sg*.45,t.yh0+.082,-1.62),(.060,.007,.16),"dark",bev=.004)                    # bonnet vents
prism("body",[(1.37,yb+.37),(1.38,yb+.45),(1.49,yb+.45),(1.50,yb+.37)],-(xi+.03),xi+.03,"dark"); box("body",(0,yb+.47,1.43),(.34,.022,.03),"bore",bev=.008)
for x in np.linspace(-.27,.27,6): box("taillight",(x,yb+.47,1.462),(.035,.012,.004),"redlamp")
box("body",(0,1.945,-.235),(.50,.028,.035),"dark",bev=.012)
for x in np.linspace(-.44,.44,9): box("headlight",(x,1.945,-.273),(.040,.018,.004),"led")
lathe("body",[(1.925,.05),(1.95,.045),(1.99,.012),(1.995,.002)],"dark",14,"y",(0,0,.80))
t.wheel(6)
C=(82,92,102); _p=make_painter(C,C,C,dust=(96,90,78),rim=(104,106,110),plain=("body",))
NAME,GR=label("V9"),label("MONOLITH")
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    if k=="plate": return stamp(np.ones(X.shape+(3,))*205.,(X+.24)/.48 if 0 else (.24-X)/.48,(.728-Y)/.055,ax<.25,GR,(30,30,34))
    c=_p(g,k,X,Y,Z,ax,Ny,U,V,px)
    if k=="paint":
        c=c*(1.0+.20*np.clip(Ny,0,1))[...,None]
        if g["part"]=="tailgate": c=stamp(c,(X+.60)/1.20,(1.10-Y)/.13,Z>t.zr+.02,GR,(176,180,184),.95)
        if g["part"].startswith("door_f"): s=np.where(X>0,-1,1); c=stamp(c,(s*(Z+.66)+.11)/.22,(.80-Y)/.10,ax>.9,NAME,(182,60,36),.95)
    if k=="dark" and g["part"]=="body": c=stamp(c,(.50-X)/1.0,(1.022-Y)/.070,(Z<-2.5)&(Y>.95)&(Y<1.03),GR,(214,218,220),1.)
    return c
if __name__=="__main__": M.finish("v9",painter,120)
