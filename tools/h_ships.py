# -*- coding: utf-8 -*-
"""Six ships of the second hundred, in metres. python3 h_ships.py <id> builds the mesh, python3 h_ships.py java writes physics/ShipMore.java with names and item files.
s = metres from the bow, x = half beam, y = height above the waterline."""
import sys,json,os
from shiplib import *
import shiplib as SL
Sh={}
_house=SL.house
def house(p,y0,y1,bot,top,kind="house",roof=None,win=None,skip="",fit="bridge"):
    if win and "f" in win[2] and (win[1]-win[0])*(y1-y0)>.55 and y1-y0>1.7 and not skip: return SL.room(p,y0,y1,bot,top,win,kind,roof,fit)
    a,b,c,d=bot; e,f,g,h=top; B=[Pt(-a,y0,c),Pt(a,y0,c),Pt(b,y0,d),Pt(-b,y0,d)]; T=[Pt(-e,y1,g),Pt(e,y1,g),Pt(f,y1,h),Pt(-f,y1,h)]; bent=abs((a-b)-(e-f))>.03 or abs((a-b)-(e-f)*(d-c)/max(.1,h-g))>.03
    _house(p,y0,y1,bot,top,kind,roof,win,skip+("lr" if bent else ""))
    if not bent: return
    for i,n in ((1,(1,.2,0)),(3,(-1,.2,0))):
        j=(i+1)%4; P=lambda u,v,o=0.:tuple((V3(B[i])*(1-u)+V3(B[j])*u)*(1-v)+(V3(T[i])*(1-u)+V3(T[j])*u)*v+V3(n)/np.linalg.norm(n)*o); grid(p,[[P(u,v) for v in (0,.5,1)] for u in np.linspace(0,1,9)],out=n,kind=kind)
        if win and "s" in win[2]:
            L=np.linalg.norm(V3(B[j])-V3(B[i])); k=max(1,int(L/1.05)); m=.04
            for w in range(k): x0,x1=m+(1-2*m)*w/k+.012,m+(1-2*m)*(w+1)/k-.012; quad(p,P(x0,win[0],.035),P(x1,win[0],.035),P(x1,win[1],.035),P(x0,win[1],.035),"window",n)
def ship(id,ru,en,**k):
    def deco(f): Sh[id]=(dict(id=id,ru=ru,en=en,**k),f); return f
    return deco
def props(xs,y,s,r=.85,n=4):
    for x,d in xs:
        q=part("prop_"+d,Pt(x,y,s),(0,0,1)); lathe(q,[(0,.16*r),(.3,.2*r),(.55,.04)],"bronze",12,"z",Pt(x,y,s-.2))
        for i in range(n): a=2*math.pi*i/n; c,z_=math.cos(a),math.sin(a); quad(q,*[tuple(V3(Pt(x,y,s))+V3((c*R-z_*o,z_*R+c*o,z))) for R,o,z in ((.14*r,-.10*r,-.08),(r,-.30*r,-.12),(r,.30*r,.12),(.14*r,.10*r,.08))],"bronze",(0,0,1))
def rudder(n,x,y0,y1,s,l): p=part(n,Pt(x,(y0+y1)/2,s),(0,1,0)); box(p,Pt(x,(y0+y1)/2,s+l*.35),(.07,(y1-y0)/2,l/2),"under",bev=.03)
def ciws(x,y,s,k=1.):
    """Six barrels under a dome, with its own radar."""
    def f(t,b):
        ring("body",x,y-.15,y+.25*k,s,.95*k,.90*k); ring(t,x,y+.25*k,y+1.15*k,s,.82*k,.72*k); lathe(t,[(y+1.15*k,.72*k),(y+1.45*k,.60*k),(y+1.65*k,.30*k),(y+1.70*k,.01)],"white",20,"y",Pt(x,0,s)); part(b,Pt(x,y+.85*k,s-.3*k),(1,0,0)); box(b,Pt(x,y+.85*k,s-.7*k),(.22*k,.22*k,.5*k),"house",bev=.05); [cyl(b,Pt(x+math.cos(a)*.09*k,y+.85*k+math.sin(a)*.09*k,s-1.1*k),Pt(x+math.cos(a)*.09*k,y+.85*k+math.sin(a)*.09*k,s-2.6*k),.035*k,"gun",7) for a in np.linspace(0,2*math.pi,7)[:-1]]; lathe(b,[(s-SL.MID-2.5*k,.15*k),(s-SL.MID-2.42*k,.15*k)],"dark",14,"z",(x,y+.85*k,0))
    return f
def monitor(x,y,s):
    """A water cannon on a pedestal."""
    def f(t,b): cyl("body",Pt(x,y-.4,s),Pt(x,y,s),.10,"steel",12); cyl(t,Pt(x,y,s),Pt(x,y+.42,s),.09,"red",12); part(b,Pt(x,y+.5,s),(1,0,0)); cyl(b,Pt(x,y+.5,s+.3),Pt(x,y+.5,s-.7),.075,"red",12); cyl(b,Pt(x,y+.5,s-.7),Pt(x,y+.5,s-1.35),.085,"steel",12,.05); box(b,Pt(x,y+.5,s+.4),(.14,.02,.02),"dark")
    return f
def tyres(p,H,ss,y,r=.42):
    for sg in (-1,1):
        for s in ss: x=H.pt(sg,s,max(.05,min(1,y/H.deck(s))))[0]; lathe(p,[(-.12*sg,r*.6),(-.10*sg,r*.92),(.02*sg,r),(.12*sg,r*.92),(.14*sg,r*.58)],"tyre",16,"x",Pt(x+sg*.12,y,s)); cyl(p,Pt(x+sg*.12,y+r,s),Pt(x,H.deck(s)+.1,s),.018,"dark",5)
def windows(p,x,y,ss,w,h,sg,lean=0.): [quad(p,Pt(sg*(x+.02),y-h/2,s-w/2),Pt(sg*(x+.02),y-h/2,s+w/2),Pt(sg*(x+.02-lean*h),y+h/2,s+w/2),Pt(sg*(x+.02-lean*h),y+h/2,s-w/2),"window",(sg,.1,0)) for s in ss]
def bridge(p,y0,y1,b,t,lo=.42,hi=.86,roof="deck"): house(p,y0,y1,b,t,win=(lo,hi,"fsb"),roof=roof)
def sat(p,x,y,s,r=.6): lathe(p,[(-r,.02),(-r*.8,r*.62),(0,r),(r*.8,r*.62),(r,.02)],"white",16,"y",Pt(x,y,s)); cyl(p,Pt(x,y-r-.4,s),Pt(x,y-r*.8,s),r*.25,"steel",8)
# ================================================================= the carrier
CVZ=(0,8,40,70,92,125,150,160); CVL=(-8,-10.5,-13,-15,-23.5,-23.5,-17,-15); CVR=(8,10.5,13,17,18.2,18.5,17,15); CVY=13.2
@ship("admiral","Авианосец «Адмирал Монолит»","Admiral Monolith, aircraft carrier",mid=80)
def admiral():
    setup(80,4096); H=Hull("body",[(0,3.0,12.4,.15,1.5,1.6),(5,7.0,12.4,1.2,4.0,1.6),(14,10.2,12.4,3.4,6.2,1.8),(30,12.2,12.4,7.6,7.0,2.2),(55,12.8,12.4,10.8,7.0,2.8),(95,12.8,12.4,11.4,7.0,3.2),(130,12.4,12.4,10.6,6.2,3.2),(150,11.4,12.4,9.2,4.6,3.4),(160,10.6,12.4,8.4,3.4,3.5)],step=5,deck=None)
    L=lambda s:float(np.interp(s,CVZ,CVL)); R=lambda s:float(np.interp(s,CVZ,CVR)); Y=lambda s:CVY+(4.6*((34-s)/34)**2 if s<34 else 0); SS=sorted(set(list(np.linspace(0,34,12))+list(np.arange(34,160,5))+[70,92,125,150,160]))
    grid("body",[[Pt(L(s)+(R(s)-L(s))*c,Y(s),s) for c in np.linspace(0,1,13)] for s in SS],out=(0,1,0),kind="deck",den=1.25); grid("body",[[Pt(L(s)+(R(s)-L(s))*c,Y(s)-.75,s) for c in np.linspace(0,1,5)] for s in SS],out=(0,-1,0),kind="dark",den=.25)
    for e,sg in ((L,-1),(R,1)):
        grid("body",[[Pt(e(s),Y(s),s),Pt(e(s),Y(s)-.75,s)] for s in SS],out=(sg,0,0),kind="side"); grid("body",[[Pt(e(s)*.985,Y(s)-.75,s),Pt(sg*max(H.pt(1,s,.72)[0],.1),8.6,s)] for s in SS],out=(sg,-.7,0),kind="side",den=.6)
        for a,b in ((20,38),(44,66),(100,122) if sg>0 else (74,90),(128,148)): grid("body",[[Pt(e(s)+sg*q,Y(s)-1.6,s) for q in (-1.,1.1)] for s in (a,(a+b)/2,b)],out=(0,1,0),kind="deck"); rail("body",[Pt(e(s)+sg*1.05,Y(s)-1.6,s) for s in (a,(a+b)/2,b)],1.0,3.2,.03)
    for s,o in ((0,-1),(160,1)): quad("body",Pt(L(s),Y(s),s),Pt(R(s),Y(s),s),Pt(R(s),Y(s)-.75,s),Pt(L(s),Y(s)-.75,s),"side",(0,0,o))
    # the island: bridge, mast with four radar faces, funnel
    house("body",CVY-.1,19.6,(2.9,3.0,74,104),(2.7,2.8,75,103.4),roof="deck") if False else None
    def isl(y0,y1,b,t,**k):
        n0=len(M.GRIDS); house("body",y0,y1,b,t,**k)
        for g in M.GRIDS[n0:]: g["G"]=g["G"]+np.array((14.3,0,0))
    isl(CVY-.1,19.4,(2.9,3.1,72,105),(2.6,2.8,73.4,104.2),roof="deck",win=(.62,.78,"s")); isl(19.3,22.6,(2.7,2.7,74.6,92),(3.2,2.9,73.6,91.4),win=(.36,.80,"fs"),roof="deck"); isl(22.5,25.2,(2.0,2.2,76,88.5),(2.3,2.3,75.4,88),win=(.34,.80,"fsb"),roof="deck"); isl(25.1,31.5,(1.9,1.9,78.2,86.4),(1.0,1.0,80,84.8)); isl(19.3,25.6,(2.3,2.3,94.6,103),(1.7,1.7,95.8,102.4),kind="house"); isl(25.5,26.6,(1.6,1.6,96.2,102),(1.6,1.6,96.6,102.2),kind="dark")
    for a in range(4): t=math.pi/2*a; d=V3((math.sin(t),0,-math.cos(t))); r=V3((math.cos(t),0,math.sin(t))); c=V3(Pt(14.3,28.2,82.3))+d*(1.62 if a%2 else 3.45); q=lambda x,y,o:tuple(c+r*x+V3((0,y,0))+d*(o-.16*y)); quad("body",q(-1.2,-1.5,.12),q(1.2,-1.5,.12),q(.95,1.5,.12),q(-.95,1.5,.12),"radar",tuple(d))
    part("radar",Pt(14.3,33.4,82.4),(0,1,0)); box("radar",Pt(14.3,33.9,82.4),(2.9,.65,.18),"radar",bev=.06); cyl("body",Pt(14.3,31.4,82.4),Pt(14.3,33.3,82.4),.32,"steel",14); mastpole("body",14.3,31.3,39.5,84.4,.18); [mastpole("body",14.3+x,31,36.5,84.0,.08) for x in (-.9,.9)]; [box("body",Pt(14.3,y,84.4),(w,.06,.06),"steel") for y,w in ((35,2.2),(37,1.5))]; sat("body",12.6,27.0,90.3,.85); sat("body",16.0,27.0,90.3,.85)
    [door("body",14.3-2.92,CVY+.1,s,-1,.5,1.05) for s in (78,86,98)]; [raft("body",17.6,CVY+.6,s,1) for s in (76,78,80,100,102)]; box("body",Pt(11.25,16.3,90),(.05,.9,2.6),"window")
    # arrestor wires, blast shields, lamps, silos in the deck, cranes, boats
    ang=math.atan2(18,96); cx=lambda s:1.0-(158-s)*math.tan(ang)
    for s in (126,132,138,144): cyl("body",Pt(cx(s)-11,CVY+.035,s-2.0),Pt(cx(s)+11,CVY+.035,s+2.0),.028,"dark",6)
    for x in (-5,5): box("body",Pt(x,CVY+.03,92.5),(3.0,.03,1.7),"steel",bev=.01)
    for i in range(8): x,s=(-3.0+2.0*(i%4)),42.2+2.4*(i//4); quad("body",Pt(x-.7,CVY+.012,s-.7),Pt(x+.7,CVY+.012,s-.7),Pt(x+.7,CVY+.012,s+.7),Pt(x-.7,CVY+.012,s+.7),"black",(0,1,0)); n=part("lid_%d"%i,Pt(x+(-.8 if x<0 else .8),CVY+.03,s),(0,0,1 if x<0 else -1)); box(n,Pt(x,CVY+.035,s),(.82,.03,.82),"house",bev=.012)
    turret("gun0",(-17.6,11.0,147),ciws(-17.6,11.0,147,1.3)); turret("gun1",(15.2,11.0,22),ciws(15.2,11.0,22,1.3)); box("body",Pt(-17.2,10.6,147),(2.0,.25,2.2),"side",bev=.1); box("body",Pt(14.6,10.6,22),(2.4,.25,2.2),"side",bev=.1)
    for s in (108,): cyl("body",Pt(16.8,CVY,s),Pt(16.8,CVY+4.2,s),.35,"house",12); box("body",Pt(16.8,CVY+4.4,s-3.4),(.22,.25,4.2),"yellow",bev=.05); cyl("body",Pt(16.8,CVY+4.2,s-7.2),Pt(16.8,CVY+1.6,s-7.2),.03,"dark",6)
    for sg in (-1,1): props([(sg*5.2,"l" if sg<0 else "r")],-4.6,157.5,2.1,5); cyl("body",Pt(sg*5.2,-4.0,146),Pt(sg*5.2,-4.6,157.3),.28,"steel",10); rudder("rudder_"+("l" if sg<0 else "r"),sg*5.2,-6.4,-2.4,160.5,3.6)
    for sg in (-1,1): box("body",Pt(sg*(H.pt(1,9,.55)[0]+.05),7.2,9),(.10,1.1,.7),"dark",bev=.04)
    flagstaff("body",159,CVY,h=5)
    # ---- what a working deck carries: nets and lamps round its edge, tractors, the crash cart, the lens that shows the glide path, the officer's platform, aerials
    for e,sg in ((L,-1),(R,1)):
        for s in np.arange(5,158,4.0): box("body",Pt(e(s)+sg*.62,Y(s)-.42,s),(.66,.025,1.85),"netk",rot((0,0,1),sg*14))
        for s in np.arange(4,158,5.0): box("body",Pt(e(s)-sg*.30,Y(s)+.03,s),(.08,.035,.08),"lampw" if int(s)%2 else "green",bev=.015)
        for s,o in ((3,1.),(12,1.),(150,1.),(157,1.)): cyl("body",Pt(e(s),Y(s)-.5,s),Pt(e(s)+sg*3.4*o,Y(s)+2.4,s),.035,"steel",5)
    for s in np.arange(64,156,4.0): box("body",Pt(cx(s),CVY+.008,s),(.07,.008,.30),"lampw")                    # the line to land on
    def tractor(x,s,turn=0.,kind="yellow"):
        Rm=rot((0,1,0),turn); o=V3(Pt(x,CVY,s)); q=lambda a,b,c:tuple(o+Rm@V3((a,b,c)))
        box("body",q(0,.52,0),(.72,.24,1.30),kind,Rm,.06); box("body",q(0,.92,.45),(.50,.20,.45),"dark",Rm,.05); box("body",q(0,.80,-.95),(.45,.05,.22),"dark",Rm,.02); cyl("body",q(0,.40,1.30),q(0,.40,1.75),.035,"steel",5)
        for a in (-.72,.72):
            for c in (-.80,.80): cyl("body",q(a-.10*np.sign(a),.26,c),q(a+.10*np.sign(a),.26,c),.26,"rubber",10)
    tractor(9.5,71.5,.3); tractor(-10.3,30,2.9); tractor(11.6,127,1.2); tractor(15.6,57,1.57,"red"); tractor(-11.6,44,.1,"white")           # all of them off the catapults and off the landing strip
    box("body",Pt(L(104)-.9,CVY-.30,104),(1.0,.05,1.6),"deck",bev=.02); box("body",Pt(L(104)-1.2,CVY+.75,104),(.12,.80,.90),"dark",bev=.03)          # the lens: a wall of lamps the pilot flies by
    [box("body",Pt(L(104)-1.06,CVY+.75,104+z),(.03,.06,.06),"green",bev=.01) for z in (-.75,-.55,-.35,.35,.55,.75)]; box("body",Pt(L(104)-1.06,CVY+.78,104),(.03,.10,.10),"orange",bev=.02); [box("body",Pt(L(104)-1.06,CVY+1.25,104+z),(.03,.05,.05),"red",bev=.01) for z in (-.2,.2)]
    box("body",Pt(L(140)-1.1,CVY-.85,140),(1.15,.05,1.7),"deck",bev=.02); rail("body",[Pt(L(140)-2.2,CVY-.85,138.4),Pt(L(140)-2.2,CVY-.85,141.6)],1.0,1.6,.025); quad("body",Pt(L(140)-.5,CVY-.80,138.4),Pt(L(140)-2.1,CVY-.80,138.4),Pt(L(140)-2.1,CVY+.55,138.4),Pt(L(140)-.5,CVY+.55,138.4),"window",(0,0,-1))   # where the landing officer stands, behind his screen
    # ---- the island: rails round every roof, ladders, lamps, pipes of the funnel, yards with their lines
    for y,(x0,x1,s0,s1) in ((19.45,(11.55,17.05,73.6,104.0)),(22.65,(11.2,17.4,73.8,91.2)),(25.25,(12.1,16.5,75.6,87.8))):
        rail("body",[Pt(x0,y,s0),Pt(x1,y,s0),Pt(x1,y,s1),Pt(x0,y,s1),Pt(x0,y,s0)],1.0,2.2,.022)
    for i in range(14): box("body",Pt(11.36,CVY+.5+.42*i,93.2),(.03,.02,.22),"steel")
    for sg in (-1,1): cyl("body",Pt(14.3+sg*2.4,25.9,77.0),Pt(14.3+sg*2.4,26.3,76.6),.22,"dark",10); quad("body",*[Pt(14.3+sg*2.4+a*.18,26.3+b*.18,76.58) for a,b in ((-1,1),(1,1),(1,-1),(-1,-1))],"lampw",(0,0,-1))
    for x in (-.8,0,.8): cyl("body",Pt(14.3+x,26.5,99.2),Pt(14.3+x,27.6,99.6),.30,"dark",10)
    for y,w in ((34.2,3.4),(36.2,2.4)): box("body",Pt(14.3,y,84.4),(w,.05,.05),"steel"); [cyl("body",Pt(14.3+q*w,y,84.4),Pt(14.3+q*w*.25,31.6,86.0),.012,"dark",4) for q in (-1,1)]
    for sg,k_ in ((-1,"red"),(1,"green")): box("body",Pt(14.3+sg*3.05,22.2,80.0),(.10,.16,.24),k_,bev=.03)
    # ---- the hull: anchors in their pockets, the doors of the hangar in the sides, the boat deck under the stern
    for sg in (-1,1):
        xa=H.pt(sg,9,.62)[0]; box("body",Pt(xa+sg*.10,7.9,9),(.16,.9,.75),"dark",bev=.06); box("body",Pt(xa+sg*.30,7.5,9),(.10,.75,.10),"steel",bev=.02); box("body",Pt(xa+sg*.30,6.9,9),(.10,.12,.60),"steel",bev=.03); cyl("body",Pt(xa+sg*.2,8.5,9),Pt(sg*6.0,12.3,7.5),.10,"steel",6)
        for a_,b_ in ((48,68),(104,124)):
            SSd=np.linspace(a_,b_,6); grid("body",[[tuple(V3(H.pt(sg,q,t))+V3((sg*.05,0,0))) for t in (.34,.50,.66)] for q in SSd],out=(sg,0,0),kind="doork"); [box("body",tuple(V3(H.pt(sg,q,.50))+V3((sg*.09,0,0))),(.05,1.05,.09),"dark") for q in SSd]
    quad("body",Pt(-7.5,7.2,160.06),Pt(7.5,7.2,160.06),Pt(7.5,10.6,160.06),Pt(-7.5,10.6,160.06),"black",(0,0,1)); box("body",Pt(0,7.15,160.6),(7.6,.10,.7),"deck",bev=.03); rail("body",[Pt(-7.5,7.25,161.2),Pt(7.5,7.25,161.2)],1.0,2.4,.025)
    MK=J.Marks(); MK.add(J.text("МОНОЛИТ",(236,238,238)),"side",(24,8.6),12,parts=("body",),kinds=("side",)); MK.add(J.text("063",(236,238,238)),"side",(146,8.2),7,parts=("body",),kinds=("side",)); MK.add(J.monolith((214,40,44)),"side",(98.8,22.6),3.6,kinds=("fin",)); MK.add(J.text("063",(236,238,238)),"top",(0,17),7.5,kinds=("deck",),sides=(-1,1,0)); MK.add(J.monolith((214,40,44)),"top",(0,112),9,kinds=("deck",),sides=(-1,1,0),a=.75)
    def after(c,g,k,X,Y_,Z,ax,Ny,U,V,px):
        if k!="deck" or Y_.mean()<CVY-.4: return c
        s=Z; w=np.array((226,228,226.)); y=np.array((222,180,40.)); d=(X-(1.0-(158-s)*math.tan(ang)))*math.cos(ang); on=(s>60)&(s<159); f=lambda m,col:np.where(m[...,None],col,c)
        c=f(on&(np.abs(np.abs(d)-10.6)<.18)&(X>-23.2),w); c=f(on&(np.abs(d)<.16)&((s%6)<3.6),w); c=f((s>126)&(s<154)&(np.abs(d)<10.4)&(np.abs(d)>9.6)&((s%2.4)<1.2),y)
        for x in (-5,5): c=f((np.abs(np.abs(X-x)-.10)<.07)&(s>3)&(s<90),np.array((34,36,38.))); c=f((np.abs(np.abs(X-x)-2.6)<.10)&(s>6)&(s<88)&((s%5)<3.2),w)
        c=f((s<1.1)&((X%1.6)<.8),np.array((200,40,36.))); c=f((s<1.1)&((X%1.6)>=.8),w)
        for a,b,e,q in ((13.2,17.4,51,67),(13.4,18.0,108,123)):
            m=(X>a)&(X<b)&(s>e)&(s<q); r=np.minimum(np.minimum(X-a,b-X),np.minimum(s-e,q-s)); c=f(m&(r<.32)&(((X+s)%1.2)<.6),y); c=f(m&(r<.32)&(((X+s)%1.2)>=.6),np.array((30,30,32.)))
        for x,z in ((-8.5,60),(-9.5,76)): r=np.hypot(X-x,s-z); c=f(np.abs(r-3.6)<.16,w); c=f((np.abs(X-x)<.9)&(np.abs(s-z)<1.4)&((np.abs(np.abs(X-x)-.75)<.16)|(np.abs(s-z)<.16)),w)
        return c
    M.finish("admiral",paint((112,124,134),(120,42,36),(70,74,78),MK,lines=6,after=after,rust=.35,flat=dict(yellow=(222,180,40),netk=(96,104,110))),90)
# ================================================================= the frigate
@ship("gorshkov","Фрегат «Адмирал Горшков»","Admiral Gorshkov, frigate",mid=54)
def gorshkov():
    setup(54,3072); H=Hull("body",[(0,.12,8.4,.02,.9,1.6),(4,2.1,8.0,.5,3.0,1.6),(10,4.0,7.4,1.5,4.0,1.7),(20,5.7,6.5,3.6,4.3,2),(34,6.4,5.8,5.4,4.3,2.5),(55,6.5,5.5,6.0,4.2,3),(80,6.4,5.3,5.9,3.9,3.1),(98,6.0,5.2,5.4,3.0,3.3),(108,5.5,5.2,5.0,2.4,3.5)],step=3.4); D=H.deck
    for sg in (-1,1): grid("body",[[Pt(sg*(H.half(s)-.02),D(s)+q*(1.1 if s<15 else max(.05,1.1-(s-15)/8)),s) for q in (0,1)] for s in np.linspace(.5,23,12)],out=(sg,0,0),kind="side"); grid("body",[[Pt(sg*(H.half(s)-.12),D(s)+q*(1.1 if s<15 else max(.05,1.1-(s-15)/8)),s) for q in (0,1)] for s in np.linspace(1,23,12)],out=(-sg,0,0),kind="house")
    house("body",D(36)-.2,8.6,(5.4,6.2,33.6,88),(5.0,5.7,35.2,87.6),roof="deck"); house("body",8.5,11.6,(4.8,5.2,36,58),(4.2,4.6,37.2,57.2),roof="deck",win=(.62,.80,"s")); house("body",11.5,14.4,(4.4,4.4,37.6,48.5),(3.9,3.9,38.4,47.8),win=(.34,.80,"fs"),roof="deck"); house("body",14.3,23.0,(3.4,3.4,40,50),(1.7,1.7,42.4,47.6)); house("body",22.9,27.5,(1.4,1.4,43.2,46.8),(.8,.8,44,46))
    for a in range(4): t=math.pi/2*a; d=V3((math.sin(t),0,-math.cos(t))); r=V3((math.cos(t),0,math.sin(t))); c=V3(Pt(0,19.2,45))+d*(2.55 if a%2 else 3.7); q=lambda x,y,o:tuple(c+r*x+V3((0,y,0))+d*(o-(.19 if a%2 else .27)*y)); quad("body",q(-1.5,-2.0,.12),q(1.5,-2.0,.12),q(1.15,2.0,.12),q(-1.15,2.0,.12),"radar",tuple(d))
    part("radar",Pt(0,28.0,45),(0,1,0)); box("radar",Pt(0,28.3,45),(1.9,.35,.16),"radar",bev=.05); cyl("body",Pt(0,27.4,45),Pt(0,28,45),.24,"steel",12); mastpole("body",0,27.4,34.5,46.2,.14); [box("body",Pt(0,y,46.2),(w,.05,.05),"steel") for y,w in ((30.5,1.8),(32.4,1.2))]; sat("body",-2.9,13.0,53,.8); sat("body",2.9,13.0,53,.8)
    house("body",8.5,13.6,(3.0,3.0,61,70),(2.2,2.2,62.2,69.2)); house("body",13.5,14.5,(2.0,2.0,62.6,68.8),(2.0,2.0,63,69),kind="dark"); house("body",8.5,11.8,(5.2,5.2,74,88),(4.9,4.9,74.6,87.8),roof="deck"); quad("body",Pt(-3.2,5.5,88.05),Pt(3.2,5.5,88.05),Pt(3.2,10.6,87.9),Pt(-3.2,10.6,87.9),"doork",(0,0,1))
    def a192(t,b):
        s=18.5; y=D(s)+.35; ring("body",0,y-.5,y,s,2.0,1.9); house(t,y,y+1.0,(1.5,1.8,16,20.6),(1.8,2.0,15.6,20.8)); house(t,y+1.0,y+3.0,(1.8,2.0,15.6,20.8),(.8,1.2,17.4,20.2)); part(b,Pt(0,y+1.6,17.2),(1,0,0)); box(b,Pt(0,y+1.6,16.4),(.30,.30,1.0),"house",bev=.06); cyl(b,Pt(0,y+1.6,15.6),Pt(0,y+1.6,9.2),.14,"gun",14,.11); cyl(b,Pt(0,y+1.6,9.6),Pt(0,y+1.6,9.0),.17,"gun",14)
    turret("gun0",(0,D(18.5)+.35,18.5),a192); turret("gun1",(-4.0,12.0,79),ciws(-4.0,12.0,79)); turret("gun2",(4.0,12.0,79),ciws(4.0,12.0,79))
    box("body",Pt(0,D(29)+.35,29),(2.9,.40,3.4),"steel",bev=.06)
    for i in range(8): x,s=(-2.0+1.33*(i%4)),27.4+3.0*(i//4); quad("body",Pt(x-.55,D(29)+.765,s-1.1),Pt(x+.55,D(29)+.765,s-1.1),Pt(x+.55,D(29)+.765,s+1.1),Pt(x-.55,D(29)+.765,s+1.1),"black",(0,1,0)); n=part("lid_%d"%i,Pt(x+(-.6 if x<0 else .6),D(29)+.80,s),(0,0,1 if x<0 else -1)); box(n,Pt(x,D(29)+.82,s),(.58,.05,1.15),"house",bev=.03)
    for sg in (-1,1):
        [door("body",sg*(5.52+(s-34)*.012),D(s)+.2,s,sg) for s in (40,52,64,78)]; [raft("body",sg*5.0,8.95,s,sg) for s in (59,60.6,71,72.6)]; rail("body",[Pt(sg*(H.half(s)-.2),D(s),s) for s in (23,40,60,80,89)],1.05); [rail("body",[Pt(sg*5.35,8.6,s) for s in (59,73.5)],1.0)]
        props([(sg*2.6,"l" if sg<0 else "r")],-2.7,103,1.5,5); cyl("body",Pt(sg*2.6,-2.3,92),Pt(sg*2.6,-2.7,102.8),.16,"steel",8); rudder("rudder_"+("l" if sg<0 else "r"),sg*2.6,-3.9,-1.2,105.6,2.2); box("body",Pt(sg*(H.pt(1,6,.45)[0]+.05),4.0,6),(.07,.8,.5),"dark",bev=.03)
        for i in range(4): cyl("body",Pt(sg*(3.2),12.2,54.4+i*.5),Pt(sg*(4.0),12.9,54.1+i*.5),.10,"steel",8)
    flagstaff("body",107.4,D(107)); MK=J.Marks(); MK.add(J.text("454",(236,238,238)),"side",(16,3.6),4.6,parts=("body",),kinds=("side",)); MK.add(J.text("АДМИРАЛ ГОРШКОВ",(200,170,80)),"side",(99,3.6),8.5,parts=("body",),kinds=("side",)); MK.add(J.monolith((214,40,44)),"side",(65.4,11.2),2.2,kinds=("fin",)); MK.add(J.text("МОНОЛИТ",(232,234,234)),"side",(81,7.2),5,kinds=("fin",))
    def after(c,g,k,X,Y_,Z,ax,Ny,U,V,px):
        if k!="deck" or Y_.mean()>6 or Z.mean()<40: return c
        r=np.hypot(X,Z-98); w=np.array((226,228,226.)); m=((np.abs(r-3.9)<.14)|(np.abs(ax-4.9)<.12)|((np.abs(ax-1.0)<.18)&(np.abs(Z-98)<1.7))|((np.abs(Z-98)<.18)&(ax<1.0)))&(Z>89)&(Z<107.4); return np.where(m[...,None],w,c)
    M.finish("gorshkov",paint((126,137,146),(122,44,38),(88,72,64),MK,lines=3.2,after=after),110)
# ================================================================= those that work
@ship("burlak","Буксир «Бурлак»","Burlak, tug",mid=14)
def burlak():
    setup(14,2560); H=Hull("body",[(0,1.0,3.5,.3,1.6,1.8),(1.5,2.6,3.35,1.4,2.3,2),(5,4.1,2.8,3.4,2.9,2.4),(12,4.5,2.1,4.1,3.1,2.8),(20,4.4,1.8,4.0,2.9,3),(28,3.8,1.9,3.3,2.0,3.2)],step=1.5); D=H.deck
    for sg in (-1,1): grid("body",[[Pt(sg*(H.half(s)-.02),D(s)+q*.85,s) for q in (0,1)] for s in np.linspace(.2,27.9,16)],out=(sg,0,0),kind="side"); grid("body",[[Pt(sg*(H.half(s)-.14),D(s)+q*.85,s) for q in (0,1)] for s in np.linspace(.4,27.8,16)],out=(-sg,0,0),kind="house"); grid("body",[[Pt(sg*(H.half(s)-q),D(s)+.86,s) for q in (-.02,.16)] for s in np.linspace(.2,27.9,16)],out=(0,1,0),kind="rail"); grid("body",[[tuple(V3(H.pt(sg,s,.86))+V3((sg*q,y,0))) for q,y in ((0,.22),(.20,.14),(.24,0),(.20,-.14),(0,-.22))] for s in H.S],out=(sg,0,0),kind="rubber")
    tyres("body",H,(3,6,9,12,15,18,21,24),1.15); cyl("body",Pt(-1.6,2.9,.05),Pt(1.6,2.9,.05),.42,"rubber",14); quad("body",Pt(-3.7,D(28)+.85,27.95),Pt(3.7,D(28)+.85,27.95),Pt(3.7,D(28),27.95),Pt(-3.7,D(28),27.95),"side",(0,0,1))
    house("body",D(7)-.3,4.9,(3.0,3.2,4.6,15.5),(2.8,3.0,5.2,15.2),roof="deck",win=(.52,.74,"s")); house("body",4.8,6.9,(2.6,2.6,5.8,12.2),(2.4,2.4,6.2,12),roof="deck",win=(.42,.74,"fs")); bridge("body",6.8,9.4,(2.2,2.2,6.3,10.6),(2.5,2.4,5.8,10.7),.30,.86); house("body",9.35,9.6,(2.7,2.6,5.6,11),(2.5,2.4,5.8,10.8),roof="deck",kind="orange")
    n0=len(M.GRIDS); house("body",4.8,8.8,(.62,.62,13.0,14.8),(.5,.5,13.2,14.7),kind="orange"); house("body",8.7,9.2,(.5,.5,13.2,14.7),(.48,.48,13.25,14.7),kind="black")
    for g in M.GRIDS[n0:]: g["G"]=g["G"]+np.array((1.7,0,0))
    n0=len(M.GRIDS); house("body",4.8,8.8,(.62,.62,13.0,14.8),(.5,.5,13.2,14.7),kind="orange"); house("body",8.7,9.2,(.5,.5,13.2,14.7),(.48,.48,13.25,14.7),kind="black")
    for g in M.GRIDS[n0:]: g["G"]=g["G"]-np.array((1.7,0,0))
    mastpole("body",0,9.5,15.2,9.2,.14); part("radar",Pt(0,13.0,9.0),(0,1,0)); box("radar",Pt(0,13.1,9.0),(1.0,.09,.09),"radar",bev=.02); [box("body",Pt(0,y,9.2),(w,.05,.05),"steel") for y,w in ((11.6,1.4),(14.2,.8))]; blob_=lambda x,y,s,k:M.blob("body",Pt(x,y,s+0)[:2]+(s,),(.12,.12,.12),k,10,6); [blob_(0,y,9.2,"red") for y in (12.2,14.6)]
    turret("gun0",(-1.9,9.9,6.6),monitor(-1.9,9.9,6.6)); turret("gun1",(1.9,9.9,6.6),monitor(1.9,9.9,6.6))
    cyl("body",Pt(-1.3,D(18)+.95,18),Pt(1.3,D(18)+.95,18),.75,"steel",22); [lathe("body",[(q,.95),(q+.10,.95)],"orange",22,"x",Pt(0,D(18)+.95,18)) for q in (-1.4,1.3)]; cyl("body",Pt(-1.15,D(18)+.95,18),Pt(1.15,D(18)+.95,18),.86,"tyre",22); [box("body",Pt(sg*1.65,D(18)+.6,18),(.16,.65,.8),"orange",bev=.05) for sg in (-1,1)]
    [cyl("body",Pt(sg*.55,D(22),22),Pt(sg*.55,D(22)+1.1,22),.16,"dark",12) for sg in (-1,1)]; cyl("body",Pt(-1.1,D(22)+.75,22),Pt(1.1,D(22)+.75,22),.12,"dark",12); [cyl("body",Pt(sg*2.6,D(24),23.6+q),Pt(sg*2.6,D(24)+.7,23.6+q),.15,"dark",10) for sg in (-1,1) for q in (-.35,.35)]; rail("body",[Pt(-2.8,4.9,15.1),Pt(2.8,4.9,15.1)],1.0,1.4); [rail("body",[Pt(sg*2.8,4.9,12.3),Pt(sg*2.95,4.9,15.1)],1.0,1.4) for sg in (-1,1)]; [raft("body",sg*2.55,5.4,11.2,sg) for sg in (-1,1)]; [door("body",sg*3.06,D(9)+.0,9.6,sg,.4,.9) for sg in (-1,1)]
    for sg in (-1,1): props([(sg*1.7,"l" if sg<0 else "r")],-1.9,26.0,1.0,4); rudder("rudder_"+("l" if sg<0 else "r"),sg*1.7,-2.7,-.8,27.0,1.1)
    MK=J.Marks(); MK.add(J.text("БУРЛАК",(236,238,238)),"side",(6.6,1.72),2.5,parts=("body",),kinds=("side",)); MK.add(J.text("МОНОЛИТ ПОРТ",(236,238,238)),"side",(22.5,1.95),4.4,parts=("body",),kinds=("side",)); MK.add(J.monolith((236,238,238)),"side",(13.9,7.0),1.2,kinds=("fin",))
    M.finish("burlak",paint((34,40,48),(140,46,38),(58,92,74),MK,boot=(150,40,34),house=(232,232,226),lines=2.2,bh=.35,rust=.6),110)
@ship("rybak","Траулер «Рыбак»","Rybak, trawler",mid=18)
def rybak():
    setup(18,2560); H=Hull("body",[(0,.5,5.4,.05,1.2,1.6),(2,2.2,5.1,.7,2.2,1.7),(6,3.7,4.5,2.2,3.0,2),(13,4.3,3.4,3.6,3.2,2.5),(24,4.3,2.6,3.9,3.0,2.8),(32,4.1,2.6,3.6,2.4,3),(36,3.8,2.7,3.2,1.9,3.1)],step=1.8); D=H.deck
    for sg in (-1,1): grid("body",[[Pt(sg*(H.half(s)-.02),D(s)+q*1.05,s) for q in (0,1)] for s in np.linspace(.3,35.9,18)],out=(sg,0,0),kind="side"); grid("body",[[Pt(sg*(H.half(s)-.14),D(s)+q*1.05,s) for q in (0,1)] for s in np.linspace(.5,35.8,18)],out=(-sg,0,0),kind="house"); grid("body",[[Pt(sg*(H.half(s)-q),D(s)+1.06,s) for q in (-.02,.16)] for s in np.linspace(.3,35.9,18)],out=(0,1,0),kind="rail")
    house("body",D(8)-.6,6.4,(3.0,3.3,7,17.5),(2.8,3.1,7.6,17.2),roof="deck",win=(.62,.80,"s")); house("body",6.3,8.4,(2.7,2.7,7.8,15.6),(2.6,2.6,8.2,15.4),roof="deck",win=(.45,.75,"s")); bridge("body",8.3,10.8,(2.4,2.4,8.2,13),(2.65,2.5,7.6,13),.34,.84); house("body",10.75,10.95,(2.8,2.6,7.4,13.2),(2.7,2.5,7.6,13),roof="deck",kind="house"); house("body",6.3,10.2,(.55,.55,15.8,17.2),(.45,.45,16,17.1),kind="orange"); house("body",10.1,10.6,(.45,.45,16,17.1),(.45,.45,16.05,17.1),kind="black")
    mastpole("body",0,10.8,17.6,11.6,.15); part("radar",Pt(0,14.4,11.4),(0,1,0)); box("radar",Pt(0,14.5,11.4),(1.1,.09,.09),"radar",bev=.02); [box("body",Pt(0,y,11.6),(w,.05,.05),"steel") for y,w in ((13.0,1.5),(16.4,.9))]; sat("body",-1.7,11.9,12,.45)
    for x in (-2.9,2.9): cyl("body",Pt(x,D(33.6),33.6),Pt(x*.9,8.6,34.2),.20,"orange",12)
    cyl("body",Pt(-2.7,8.6,34.2),Pt(2.7,8.6,34.2),.22,"orange",12); [cyl("body",Pt(x,D(33.6),30.2),Pt(x*.95,6.4,33.9),.12,"orange",10) for x in (-2.9,2.9)]; [cyl("body",Pt(x,8.6,34.2),Pt(x*.5,10.2,15.5),.02,"dark",5) for x in (-2.4,2.4)]
    cyl("body",Pt(-2.0,D(21)+1.05,21),Pt(2.0,D(21)+1.05,21),.85,"net",24); [lathe("body",[(q,1.12),(q+.12,1.12)],"orange",24,"x",Pt(0,D(21)+1.05,21)) for q in (-2.15,2.05)]; [box("body",Pt(sg*2.3,D(21)+.6,21),(.15,.65,.75),"steel",bev=.05) for sg in (-1,1)]
    cyl("body",Pt(2.7,D(19),18.6),Pt(2.7,7.4,18.6),.24,"orange",12); cyl("body",Pt(2.7,7.2,18.6),Pt(1.2,9.6,25.5),.16,"orange",10); cyl("body",Pt(1.2,9.6,25.5),Pt(1.2,5.6,25.5),.02,"dark",5); [box("body",Pt(x,D(26)+.28,s),(.55,.28,.42),k,bev=.04) for x,s,k in ((-2.6,24.4,"blue"),(-2.6,25.5,"blue"),(-1.3,24.4,"white"),(-2.6,26.6,"white"))]; hatch("body",.4,D(27),27.6,1.2,1.2,"steel")
    n=part("netup",Pt(0,8.4,34.2)); lathe(n,[(0,.05),(-.4,.35),(-1.6,.55),(-3.2,.60),(-4.2,.45),(-4.6,.05)],"net",14,"y",Pt(0,8.4,34.4)); n=part("net",Pt(0,8.4,34.2)); g=lambda t,r:[Pt(math.cos(a)*r*1.5,8.4-9.6*t+math.sin(a)*r*.55,34.4+10.5*t) for a in np.linspace(0,2*math.pi,15)[:-1]]
    [cyl(n,Pt(x,8.5,34.2),g(.72,1.9)[i],.03,"dark",5) for x,i in ((-2.4,7),(2.4,0))]; grid(n,[g(t,r) for t,r in ((.72,1.9),(.80,1.8),(.90,1.4),(1.0,.8),(1.08,.15))],True,"net")
    [raft("body",sg*2.4,6.9,14.8,sg) for sg in (-1,1)]; [door("body",sg*3.14,D(12)+.1,14.2,sg,.4,.9) for sg in (-1,1)]; [rail("body",[Pt(sg*2.75,6.4,s) for s in (15.7,17.2)],1.0,1.4) for sg in (-1,1)]; [M.blob("body",(sg*x,D(s)+.35,s),(.28,.28,.28),"orange",10,7) for sg in (-1,1) for x,s in ((3.5,20),(3.4,23.4),(3.5,29))]
    props([(0,"r")],-1.75,34.2,1.1,4); rudder("rudder_r",0,-2.6,-.6,35.2,1.3); flagstaff("body",35.6,D(35.6),h=2.2); MK=J.Marks(); MK.add(J.text("РЫБАК",(236,238,238)),"side",(4.6,3.6),2.9,parts=("body",),kinds=("side",)); MK.add(J.text("М-0216",(236,238,238)),"side",(30.5,2.5),2.6,parts=("body",),kinds=("side",)); MK.add(J.monolith((236,238,238)),"side",(10.4,7.3),1.1,kinds=("fin",))
    def after(c,g,k,X,Y_,Z,ax,Ny,U,V,px): return np.where(((((U*g["w"]*3.2)%1<.22)|((V*g["h"]*3.2)%1<.22)))[...,None],np.array((36,110,78.)),np.array((16,40,34.))) if k=="net" else c
    M.finish("rybak",paint((28,72,116),(136,48,40),(116,96,70),MK,house=(234,236,232),lines=2.2,bh=.4,rust=.8,after=after,flat=dict(blue=(44,96,150),net=(36,110,78),orange=(222,96,34))),105)
# ================================================================= those for pleasure
@ship("lazur","Яхта «Лазурь»","Lazur, yacht",mid=22)
def lazur():
    setup(22,2560); H=Hull("body",[(0,.08,4.7,.02,.6,1.5),(2.5,1.6,4.55,.35,1.2,1.5),(7,3.2,4.2,1.7,1.7,1.7),(15,4.2,3.6,3.2,1.9,2.1),(26,4.4,3.1,3.8,1.8,2.5),(37,4.3,2.7,3.8,1.5,2.8),(40.5,4.2,2.6,3.7,1.3,2.9)],step=2.0,flare=1.35); D=H.deck
    for sg in (-1,1):
        grid("body",[[Pt(sg*(H.half(s)-.02),D(s)+q*.75,s) for q in (0,1)] for s in np.linspace(.3,34,16)],out=(sg,0,0),kind="side"); grid("body",[[Pt(sg*(H.half(s)-.14),D(s)+q*.75,s) for q in (0,1)] for s in np.linspace(.5,34,16)],out=(-sg,0,0),kind="house"); windows("body",0,0,(),1,1,sg)
        for a,b in ((13.5,17.5),(18.5,23.5),(24.5,29.5)): grid("body",[[tuple(V3(H.pt(sg,s,t))+V3((sg*.02,0,0))) for t in (.44,.66)] for s in np.linspace(a,b,5)],out=(sg,0,0),kind="window")
    box("body",Pt(0,.62,41.8),(3.9,.12,1.6),"teak",bev=.04); [box("body",Pt(sg*3.0,1.0+.35*i,40.9-.35*i),(.75,.17,.25),"teak",bev=.02) for sg in (-1,1) for i in range(5)]
    n=lambda *a,**k:house("body",*a,**k); n(D(12)-.2,6.3,(2.6,3.6,10.5,33),(2.0,3.4,13,32.6),win=(.36,.80,"fsb"),roof="deck",fit="saloon"); n(6.25,6.45,(2.6,4.0,12.2,35.5),(2.5,3.95,12.4,35.4),roof="teak"); n(6.4,8.8,(1.9,2.9,14.5,28),(1.5,2.7,17,27.4),win=(.28,.80,"fsb"),roof="deck"); n(8.75,8.95,(1.9,3.1,16.2,30.5),(1.8,3.05,16.4,30.4),roof="teak"); n(8.9,10.0,(1.3,1.5,19,22.5),(1.0,1.2,20.2,22.3),win=(.25,.85,"f")); n(8.9,11.6,(.35,1.9,24,27.5),(.3,1.6,25.2,27.6)); n(11.5,11.75,(1.5,2.3,23.6,28.4),(1.4,2.2,23.8,28.3))
    part("radar",Pt(0,12.4,25.6),(0,1,0)); box("radar",Pt(0,12.5,25.6),(.85,.07,.08),"radar",bev=.02); cyl("body",Pt(0,11.7,25.6),Pt(0,12.4,25.6),.10,"white",10); [sat("body",sg*1.3,12.5,27.0,.42) for sg in (-1,1)]; mastpole("body",0,11.7,14.6,26.6,.05)
    # helipad over the stern lounge, sunbeds, a pool with bubbles
    lathe("body",[(6.46,3.9),(6.62,3.9),(6.62,.002)],"pad",32,"y",Pt(0,0,34.2)) if False else None; box("body",Pt(0,6.55,33.2),(3.95,.10,4.2),"pad",bev=.04); [cyl("body",Pt(sg*3.6,D(37)+.0,36.8),Pt(sg*3.6,6.45,36.8),.09,"steel",10) for sg in (-1,1)]
    lathe("body",[(8.95,1.05),(9.35,1.05),(9.35,.88),(9.05,.88)],"white",24,"y",Pt(0,0,29.0)); lathe("body",[(9.26,.88),(9.26,.002)],"water",24,"y",Pt(0,0,29.0),(0,1,0)); [box("body",Pt(x,D(s)+.30,s),(.36,.10,.95),"cushion",bev=.05) for x in (-1.5,-.5,.5,1.5) for s in (8.6,)]; [box("body",Pt(x,D(38)+.32,38.3),(.42,.12,.8),"cushion",bev=.05) for x in (-2.6,-1.6,1.6,2.6)]; box("body",Pt(0,D(35)+.35,35.2),(1.3,.05,.6),"teak",bev=.02); cyl("body",Pt(0,D(35),35.2),Pt(0,D(35)+.32,35.2),.10,"steel",10); [box("body",Pt(sg*2.0,D(35)+.28,35.2),(.32,.28,1.2),"cushion",bev=.06) for sg in (-1,1)]
    for sg in (-1,1): rail("body",[Pt(sg*(H.half(s)-.12),D(s)+.7,s) for s in (.8,4,8,12)],.55,1.6,.018); rail("body",[Pt(sg*3.85,6.45,s) for s in (13,20,28)],.95,2.2,.016); rail("body",[Pt(sg*2.95,8.95,s) for s in (23,30.3)],.95,2,.016); props([(sg*1.7,"l" if sg<0 else "r")],-1.2,38.6,.62,4); rudder("rudder_"+("l" if sg<0 else "r"),sg*1.7,-1.8,-.5,39.4,.8)
    rail("body",[Pt(-2.95,8.95,30.3),Pt(2.95,8.95,30.3)],.95,2,.016); flagstaff("body",40.2,D(40),h=1.8); MK=J.Marks(); MK.add(J.text("ЛАЗУРЬ",(28,60,110)),"side",(36.6,2.0),3.2,parts=("body",),kinds=("side",)); MK.add(J.monolith((200,164,72)),"side",(26.2,10.6),1.0,kinds=("fin",))
    def after(c,g,k,X,Y_,Z,ax,Ny,U,V,px):
        if k=="pad": r=np.hypot(X,Z-33.2); w=np.array((236,238,238.)); c=np.where(((np.abs(r-3.3)<.12)|((np.abs(ax-.8)<.16)&(np.abs(Z-33.2)<1.4))|((np.abs(Z-33.2)<.16)&(ax<.8)))[...,None],w,c)
        if k in("teak","deck"): c=np.where((((X*7)%1)<.10)[...,None],c*.72,c)
        return c
    M.finish("lazur",paint((240,242,243),(26,58,110),(176,134,86),MK,boot=(26,58,110),stripe=(200,164,72),house=(242,243,243),lines=9,bh=.28,rust=0,after=after,flat=dict(teak=(176,134,86),pad=(70,80,90),cushion=(232,226,212),water=(60,170,190),window=(20,28,38),white=(240,242,242))),120)
def words(key,L,on):
    """Words that pixel.py sets in its own letters: text, place along and height, height of the letters, colour; on which kinds of surface."""
    os.makedirs("/tmp/raw",exist_ok=True); json.dump(dict(signs={},on=on,marks=[dict(t=t,i=2,j=1,n=0,sg=g,x=z,y=y,h=h,turn=False,fl=-g,up=1,col=c) for t,z,y,h,c in L for g in(-1,1)]),open("/tmp/raw/%s.words.json"%key,"w"),ensure_ascii=False)
@ship("strela","Катер «Стрела»","Strela, speedboat",mid=4.1)
def strela():
    setup(4.1,2048); H=Hull("body",[(0,.05,1.28,.01,.05,1.25),(.7,.55,1.26,.12,.30,1.25),(1.8,.98,1.18,.62,.48,1.3),(3.4,1.22,1.05,.95,.50,1.35),(5.6,1.26,.95,1.04,.45,1.4),(8.0,1.20,.92,1.02,.38,1.45)],step=.45,flare=1.3,deck=None); D=H.deck
    F0=.34; well=lambda s:H.half(s)-.24
    grid("body",[[Pt(c*H.half(s),D(s)+.07*(1-c*c),s) for c in np.linspace(-1,1,9)] for s in np.linspace(0,3.0,9)],out=(0,1,0),kind="deck"); [grid("body",[[Pt(sg*q,D(s),s) for q in (well(s),H.half(s))] for s in np.linspace(3.0,7.2,8)],out=(0,1,0),kind="deck") for sg in (-1,1)]; [grid("body",[[Pt(sg*well(s),y,s) for y in (F0,D(s))] for s in np.linspace(3.0,7.2,8)],out=(-sg,0,0),kind="cushion") for sg in (-1,1)]
    grid("body",[[Pt(c*well(s),F0,s) for c in (-1,0,1)] for s in np.linspace(3.0,7.2,5)],out=(0,1,0),kind="teak"); quad("body",Pt(-well(3),F0,3.0),Pt(well(3),F0,3.0),Pt(well(3),D(3),3.0),Pt(-well(3),D(3),3.0),"cushion",(0,0,1)); quad("body",Pt(-well(7.2),F0,7.2),Pt(well(7.2),F0,7.2),Pt(well(7.2),D(7.2),7.2),Pt(-well(7.2),D(7.2),7.2),"cushion",(0,0,-1)); grid("body",[[Pt(c*H.half(s),D(s)+.02,s) for c in np.linspace(-1,1,5)] for s in (7.2,8.0)],out=(0,1,0),kind="teak")
    for sg in (-1,1): grid("body",[[tuple(V3(H.pt(sg,s,1))+V3((sg*q,y,0))) for q,y in ((0,.04),(.05,.02),(.06,-.03),(0,-.07))] for s in H.S],out=(sg,.2,0),kind="rail")
    q=lambda x,y,s:Pt(x,y,s); W=[(1.02,3.45),(.72,2.85),(0,2.62)]; pts=[(-1.04,3.75),(-.92,3.1),(-.5,2.72),(0,2.62),(.5,2.72),(.92,3.1),(1.04,3.75)]; grid("windscreen",[[Pt(x*(1-.10*t),D(3)+.04+.48*t,s+.36*t) for t in (0,.5,1)] for x,s in pts],out=(0,.3,-1),kind="glass") if part("windscreen") else 0; [cyl("body",Pt(a[0]*.9,D(3)+.52,a[1]+.36),Pt(b[0]*.9,D(3)+.52,b[1]+.36),.018,"rail",6) for a,b in zip(pts,pts[1:])]
    box("body",Pt(-.45,F0+.52,3.62),(.42,.34,.16),"dark",bev=.05); box("body",Pt(.45,F0+.50,3.62),(.42,.32,.16),"cushion",bev=.05); [lathe("body",[(0,.055),(.01,.05),(.011,.002)],"white",12,"z",Pt(-.45+x,F0+.72,3.785)) for x in (-.22,0,.22)]; w=part("wheel",Pt(-.45,F0+.62,3.86),(0,-.25,1)); lathe(w,[(-.012,.16),(0,.175),(.012,.16),(0,.145)],"dark",20,"z",Pt(-.45,F0+.62,3.86)); [box(w,Pt(-.45,F0+.62,3.86),(.155,.012,.008),"rail",rot((0,0,1),a)) for a in (0,60,120)]
    def seat(x,s,w=.30,l=.28): box("body",Pt(x,F0+.30,s),(w,.14,l),"cushion",bev=.05); box("body",Pt(x,F0+.62,s+l+.02),(w,.26,.07),"cushion",rot((1,0,0),12),.04); box("body",Pt(x,F0+.10,s),(w*.6,.10,l*.6),"dark")
    seat(-.45,4.45); seat(.45,4.45); box("body",Pt(0,F0+.28,6.65),(well(6.6)-.02,.16,.34),"cushion",bev=.05); box("body",Pt(0,F0+.60,7.05),(well(6.9)-.02,.26,.08),"cushion",bev=.04); [box("body",Pt(sg*(well(5.7)-.20),F0+.26,5.75),(.18,.14,.50),"cushion",bev=.04) for sg in (-1,1)]
    for sg in (-1,1):
        x=sg*.42; box("body",Pt(x,1.42,8.22),(.20,.32,.30),"dark",bev=.09); box("body",Pt(x,1.08,8.20),(.17,.10,.26),"red",bev=.03); box("body",Pt(x,.36,8.28),(.07,.68,.16),"dark",bev=.03); lathe("body",[(-.28,.01),(-.2,.075),(.18,.085),(.30,.05)],"dark",12,"z",Pt(x,-.36,8.30)); props([(x,"l" if sg<0 else "r")],-.36,8.66,.24,3)
    [cyl("body",Pt(sg*(H.half(1.6)-.1),D(1.6),1.6),Pt(sg*(H.half(1.6)-.1),D(1.6)+.12,1.6),.02,"rail",6) for sg in (-1,1)]; rail("body",[Pt(sg*x,D(s),s) for sg,x,s in ((-1,.85,2.0),(-1,.45,.9),(1,.45,.9),(1,.85,2.0))],.30,.9,.014)
    MK=J.Marks(); words("strela",[("СТРЕЛА",1.5,.72,.31,(236,238,238))],("side",)); MK.add(J.monolith((236,238,238)),"side",(3.7,.68),.34,parts=("body",),kinds=("side",)); MK.add(J.monolith((200,40,44)),"top",(0,1.6),.62,kinds=("deck",),sides=(-1,1,0))
    def after(c,g,k,X,Y_,Z,ax,Ny,U,V,px):
        if k=="side": m=(Y_>.42+.10*np.sin(Z*.5))&(Z>-.1)&((Y_-.2*Z)<.70); c=np.where(((Y_>.30)&(Y_<.36))[...,None],np.array((236,238,238.)),c)
        if k=="deck" and g["kind"]=="deck": c=np.ones_like(c)*np.array((240,242,242.)); c=np.where(((np.abs(ax-.30)<.07)&(Z<-1.1))[...,None],np.array((200,40,44.)),c)
        if k=="teak": c=np.where((((X*9)%1)<.12)[...,None],c*.72,c)
        return c
    M.finish("strela",paint((200,40,44),(236,238,238),(240,242,242),MK,boot=(236,238,238),stripe=(236,238,238),lines=99,bh=.08,rust=0,after=after,flat=dict(teak=(168,126,80),cushion=(236,230,218),rail=(206,210,214),dark=(30,32,36),glass=(40,56,66))),90)
if __name__=="__main__":
    if sys.argv[1]=="java": exec(compile(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),"h_ships2.py"),encoding="utf-8").read(),"h_ships2.py","exec"))
    elif sys.argv[1]=="list": print(*Sh)
    else: Sh[sys.argv[1]][1]()
