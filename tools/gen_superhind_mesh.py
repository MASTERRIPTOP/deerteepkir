# -*- coding: utf-8 -*-
"""The Mi-24 as they rebuilt it in the south of Africa, "Super Hind": a long nose with a shelf, under it an eye in a ball and a twenty millimetre gun that has two belts, filters before the engines, four long tubes at the end of each wing. In METRES."""
from helilib import *
import helilib as L
setup(6.4); R=8.65
B=Body([(-.62,.30),(-.5,.38),(-.2,.43),(.2,.47),(.7,.53),(1.2,.585),(2,.66),(3,.76),(4,.86),(7.2,.86),(8.4,.72),(9.6,.50),(11.5,.37),(14,.27),(15.6,.17),(16.4,.05)],
       [(-.62,1.45),(-.5,1.475),(-.2,1.50),(.2,1.53),(.7,1.60),(1.2,1.68),(2,1.74),(2.6,1.86),(3.3,2.10),(3.85,2.46),(4.4,2.52),(7,2.56),(8.4,2.54),(9.6,2.48),(11.5,2.42),(14,2.38),(15.6,2.36),(16.4,2.34)],
       [(-.62,1.34),(-.5,1.31),(-.2,1.25),(.2,1.14),(.55,1.00),(.9,.85),(1.3,.74),(2,.66),(3,.62),(6.8,.62),(7.6,.72),(8.6,1.00),(9.6,1.30),(11.5,1.62),(14,1.86),(15.6,1.98),(16.4,2.16)],
       mid=.5,eu=lambda s:(4.2-1.6*min(1,max(0,(s+.2)/1.2)))+2.4*min(1,max(0,(s-2.6)/1.4))-2.2*min(1,max(0,(s-7.4)/2.5)),el=lambda s:(3.6-.8*min(1,max(0,(s+.2)/1.2)))+2.2*min(1,max(0,(s-1.5)/2.2))-2.2*min(1,max(0,(s-7.2)/2.5)),n=36)
D0,D1=4.42,5.72
part("body")
def ring(ss): grid("body",[B.rib(s) for s in ss],True,"skin",den=1.15)
ring([-.62,-.5,-.35,-.2,0,.2,.45,.7,.95,1.2,1.6,2,2.5,2.9,3.3,3.6,3.85,4.1,D0]); ring([D1,6.2,6.8,7.2,7.6,8,8.4,8.9,9.6,10.4,11.5,12.7,14,15,15.6,16.1,16.4]); caps("body",B.rib(-.62),"black"); caps("body",B.rib(16.4),"skin",(0,0,1))
dss=[D0,D0+.32,(D0+D1)/2,D1-.32,D1]
B.strip(dss,5,13,"body",out=(0,1,0)); B.strip(dss,23,31,"body",out=(0,-1,0))
# ---------------------------------------------------------------- cabin with doors on both sides, split along the middle
for sg,d,j in ((1,"r",0),(-1,"l",18)):
    f=lambda k:(j+k) if sg>0 else (j-k)
    for nm,k0,k1 in (("up",0,5),("lo",-5,0)):
        hinge=B.pt((D0+D1)/2,f(5 if nm=="up" else -5)); p=part("cab%s_%s"%(nm,d),tuple(hinge),(0,0,1)); a,b=sorted((f(k0),f(k1)))
        B.strip(dss,a,b,p,out=(sg,0,0),den=1.3); B.strip(dss,a,b,p,"inner",-.045,(-sg,0,0))
        e=[B.pt(s,f(k1 if nm=="up" else k0),0) for s in (D0,D1)]
    for k in range(3): box("cablo_"+d,tuple(V3(B.pt(D0+.65,f(-2)))+V3((-sg*.075,(-.32+.27*k),0))),(.03,.012,.30),"steel")
    for s in (D0,D1): B.strip([s-.02,s+.02],*sorted((f(-5),f(5))),"body","frame",.006,(sg,0,0))
z0,z1=3.95,7.0
for a,b,c,d,k,o in ((Pt(-.74,.80,z0),Pt(.74,.80,z0),Pt(.74,.80,z1),Pt(-.74,.80,z1),"dark",(0,1,0)),(Pt(-.74,2.32,z0),Pt(.74,2.32,z0),Pt(.74,2.32,z1),Pt(-.74,2.32,z1),"inner",(0,-1,0)),
    (Pt(-.74,.80,z0),Pt(.74,.80,z0),Pt(.74,2.32,z0),Pt(-.74,2.32,z0),"inner",(0,0,1)),(Pt(-.74,.80,z1),Pt(.74,.80,z1),Pt(.74,2.32,z1),Pt(-.74,2.32,z1),"inner",(0,0,-1))): quad("body",a,b,c,d,k,o)
for sg in (-1,1):
    for a,b in ((z0,D0),(D1,z1)): quad("body",Pt(sg*.74,.80,a),Pt(sg*.74,.80,b),Pt(sg*.74,2.32,b),Pt(sg*.74,2.32,a),"inner",(-sg,0,0))
box("body",Pt(0,1.16,5.45),(.26,.03,1.35),"bench",bev=.02); box("body",Pt(0,1.62,5.45),(.03,.42,1.35),"bench",bev=.01)
for i in range(8):
    sg=1 if i%2 else -1; s=4.35+(i//2)*.68; n=part("troop_%d"%i); x=sg*.18; M.blob(n,(x,1.52,s),(.16,.30,.20),"suit"); M.blob(n,(x+sg*.02,1.93,s),(.13,.14,.13),"helmet2"); M.blob(n,(x+sg*.07,1.86,s),(.09,.09,.08),"skinc")
    for q in (-.10,.10): cyl(n,Pt(x+sg*.05,1.25,s+q),Pt(x+sg*.42,1.24,s+q),.075,"suit",8); cyl(n,Pt(x+sg*.42,1.24,s+q),Pt(x+sg*.44,.80,s+q),.06,"suit",8)
    cyl(n,Pt(x+sg*.24,1.05,s+.05),Pt(x+sg*.20,1.86,s-.10),.022,"dark",6)
# ---------------------------------------------------------------- the two bubbles, one above the other
gw=smooth([(.86,.30),(1.0,.40),(1.3,.47),(1.8,.50),(2.3,.48)]); gs=smooth([(.86,1.58),(1.3,1.64),(1.8,1.70),(2.3,1.78)]); gt=smooth([(.86,1.90),(1.0,2.10),(1.2,2.27),(1.5,2.37),(1.9,2.38),(2.3,2.30)])
pw=smooth([(2.12,.34),(2.3,.44),(2.7,.53),(3.2,.55),(3.7,.52),(4.0,.44)]); ps=smooth([(2.12,1.86),(2.6,1.90),(3.2,2.02),(4.0,2.36)]); ptp=smooth([(2.12,2.42),(2.3,2.66),(2.55,2.86),(2.95,2.97),(3.4,2.96),(3.75,2.84),(4.0,2.66)])
part("canopy")
for w,l,t,ss,fr,kn,pane in ((gw,gs,gt,[.86,1.0,1.15,1.35,1.6,1.9,2.2,2.3],(.875,1.28,2.20),"l",None),(pw,ps,ptp,[2.12,2.25,2.4,2.6,2.85,3.1,3.4,3.7,4.0],(2.135,2.60,3.45,3.93),"r",None)):
    dome("canopy",ss,w,l,t,e=2.7)
    for s in fr: dome("canopy",[s,s+.055],w,l,t,"frame",2.7,o=.012,out=(0,1,0))
    for a,b in ((0,.03),(.97,1),(.30,.325),(.675,.70)): dome("canopy",ss,w,l,t,"frame",2.7,n=2,o=.012,t0=a,t1=b,out=(0,1,-.1))
    s=ss[0]; q=[Pt(math.copysign(abs(math.cos(t0))**(2/2.7),math.cos(t0))*w(s),l(s)+abs(math.sin(t0))**(2/2.7)*(t(s)-l(s)),s) for t0 in np.linspace(0,math.pi,13)]
    grid("canopy",[q,[Pt(p[0]*.92,l(s)-.10,s-.05) for p in q]],kind="glass",out=(0,.3,-1)); s=ss[-1]
part("seat")
panel("seat",0,1.80,1.12,.30); seat("seat",0,2.10,1.72); panel("seat",0,2.10,2.42,.36,3); seat("seat",0,2.62,3.05)
crew("pilot_r",0,2.10,1.72); crew("pilot_l",0,2.62,3.05)
# ---------------------------------------------------------------- engines, dust filters, gearbox, mast
for sg in (-1,1):
    oval("body",.44,[(3.98,0,2.86,.22,.22),(4.05,0,2.86,.32,.32),(4.25,0,2.87,.38,.38),(4.7,0,2.88,.41,.41),(6.0,0,2.88,.42,.42),(6.9,.02,2.86,.41,.40),(7.6,.06,2.80,.36,.34),(8.3,.02,2.68,.26,.24),(9.1,-.12,2.54,.10,.10)],"skin",sg)
    lathe("body",[(3.66-6.4,.002),(3.67-6.4,.12),(3.73-6.4,.23),(3.84-6.4,.30),(3.96-6.4,.30),(4.02-6.4,.24),(4.04-6.4,.16)],"skin",24,"z",(sg*.44,2.86,0)); lathe("body",[(4.03-6.4,.20),(4.06-6.4,.30)],"dark",24,"z",(sg*.44,2.86,0),(0,0,-1))
    c=V3(Pt(sg*.72,2.84,7.35)); d=V3((sg*.92,-.05,.30));d/=np.linalg.norm(d); cyl("body",tuple(c-d*.1),tuple(c+d*.34),.25,"burnt",22,r2=.27,cap=False); cyl("body",tuple(c+d*.335),tuple(c+d*.02),.25,"bore",22)
    for z in (4.75,5.05,5.35,5.65): box("body",Pt(sg*.855,2.92,z),(.008,.11,.08),"dark")
grid("body",[[Pt(math.copysign(abs(math.cos(t))**.7,math.cos(t))*w,2.50+max(0,math.sin(t))**.7*(h-2.50) if math.sin(t)>0 else 2.40,s) for t in np.linspace(0,2*math.pi,25)[:-1]] for s,w,h in ((4.6,.22,2.95),(4.75,.30,3.22),(5.1,.36,3.42),(5.7,.42,3.50),(6.4,.44,3.52),(7.1,.40,3.44),(7.8,.30,3.20),(8.6,.16,2.84),(9.2,.05,2.55))],True,"skin")
caps("body",[Pt(math.cos(t)*.20,3.02+math.sin(t)*.15,4.585) for t in np.linspace(0,2*math.pi,21)[:-1]],"bore")
MY=4.08
lathe("body",[(3.40,.40),(3.52,.34),(3.60,.20)],"dark",22,"y",(0,0,0)); part("mast",Pt(0,3.6,6.4),(0,1,0)); lathe("mast",[(3.50,.13),(3.74,.12),(3.76,.26),(3.83,.26),(3.85,.13),(MY-.1,.12)],"steel",18,"y")
rotor(R,5,.58,.80,hr=.30)
# ---------------------------------------------------------------- wings: 19 degrees of incidence, drooping; stores
for sg,d in ((-1,"l"),(1,"r")):
    wy=lambda x:2.06-.285*(x-.80)
    rows=[(Pt(sg*x,wy(x)+c*.17,LE),Pt(sg*x,wy(x)-c*.17,LE+c*.96),.24*c/1.7) for x,LE,c in ((.72,5.92,1.80),(1.4,6.10,1.55),(2.2,6.32,1.27),(2.92,6.52,1.02))]
    plane("body",rows)
    n=part("stores_"+d,Pt(sg*2.0,1.7,6.9),(1,0,0))
    for x in (1.50,2.22): y=wy(x)-.33; box("body",Pt(sg*x,y+.07,6.90),(.045,.15,.44),"skin",rot((1,0,0),14),.03); rocketpod(n,sg*x,y-.33,5.98,7.72,.255,((.055,3,0),(.135,7,.2),(.205,10,0)))
    x=2.95; y=wy(x); box("body",Pt(sg*(x+.06),y-.17,6.98),(.045,.27,.46),"skin",rot((0,0,1),sg*16),.03); tubes(n,[(sg*(x+.02+i*.25),y-.55-k*.25) for i in range(2) for k in range(2)],5.72,7.66,.100)
    for i in range(2):
        for k in range(2): c=(sg*(x+.02+i*.25),y-.55-k*.25); lathe(n,[(7.60-6.4,.101),(7.80-6.4,.074),(7.86-6.4,.040),(7.865-6.4,.002)],"yellow",16,"z",(c[0],c[1],0))
    for z in (6.3,7.2): box(n,Pt(sg*(x+.145),y-.675,z),(.235,.235,.03),"dark",bev=.02)
    box(n,Pt(sg*(x+.10),y-.42,6.9),(.10,.05,.42),"dark",bev=.02)
    cyl("body",Pt(sg*(x+.01),y+.10,6.85),Pt(sg*(x+.01),y+.07,6.90),.03,"navl" if sg<0 else "navr",8)
    # tailplane
    plane("body",[(Pt(sg*x,2.22,13.35+.30*x),Pt(sg*x,2.20,14.40+.06*x),.11-.02*x) for x in (.1,.9,1.65)])
    # main leg folds into the flank behind the cabin
    n="body"; box(n,Pt(sg*.80,1.25,7.85),(.03,.34,.42),"dark",rot((0,1,0),sg*8)); leg(d,sg*1.50,7.90,1.45,.36,.13,lean=-.10,brace=(sg*.72,1.05,7.80)); cyl("gear_"+d,Pt(sg*.74,1.42,7.75),Pt(sg*1.50,1.44,7.80),.055,"steel",10)
# ---------------------------------------------------------------- fin, tail rotor on the left, skid
LEf=lambda h:14.35+.74*h; TEf=lambda h:15.95+.44*h
plane("body",[((-.0,2.10+h,LEf(h)-6.4),(-.0,2.10+h,TEf(h)-6.4),.24-.05*h) for h in (0,.6,1.2,1.8,2.32)],"fin")
part("rudder",Pt(0,2.6,16.2)); 
cyl("body",Pt(0,4.10,16.30),Pt(-.34,4.10,16.30),.12,"steel",14); M.blob("body",(0.03,4.10,16.30),(.17,.23,.34),"fin",16,9); tailrotor(Pt(-.46,4.10,16.30),1.95,(0,120,240),.27)
cyl("body",Pt(0,2.05,15.2),Pt(0,1.42,16.05),.035,"steel",10); cyl("body",Pt(0,1.98,16.0),Pt(0,1.46,16.0),.025,"steel",8); box("body",Pt(0,1.41,16.10),(.06,.02,.14),"steel"); M.blob("body",(0,4.36,16.9),(.03,.04,.06),"navl",8,5)
# ---------------------------------------------------------------- chin: turret, sight, guidance aerial, probes
# the shelf over it all, and what stands on the shelf
for s0,w,l in ((-.34,.53,.52),(-.86,.44,.10)): box("body",Pt(0,1.515,s0),(w,.040,l),"black",bev=.02)
for sg in (-1,1): box("body",Pt(sg*.50,1.50,-.80),(.10,.036,.16),"black",rot((0,1,0),sg*-38),.02); box("body",Pt(sg*.50,1.34,-.05),(.035,.15,.30),"black",bev=.02)
box("body",Pt(0,1.64,-.30),(.19,.105,.23),"black",bev=.06); quad("body",Pt(-.13,1.69,-.535),Pt(.13,1.69,-.535),Pt(.13,1.58,-.535),Pt(-.13,1.58,-.535),"lens",(0,0,-1)); box("body",Pt(-.34,1.58,-.52),(.045,.045,.10),"black",bev=.02)
# the eye: a ball in a fork
part("ball",Pt(0,1.17,-.62),(0,1,0)); cyl("body",Pt(0,1.49,-.62),Pt(0,1.42,-.62),.22,"steel",24); M.blob("ball",(0,1.15,-.62),(.275,.275,.275),"dark",26,15); box("ball",Pt(0,1.42,-.62),(.20,.03,.12),"dark",bev=.02)
for sg in (-1,1): box("ball",Pt(sg*.275,1.26,-.62),(.030,.17,.09),"dark",bev=.02)
def lens(x,y,r,o=0.): c=V3(Pt(x,y,-.62)); d=V3((x,y-1.15,-math.sqrt(max(.001,.275**2-x*x-(y-1.15)**2)))); d/=np.linalg.norm(d); q=V3(Pt(0,1.15,-.62)); cyl("ball",tuple(q+d*.245),tuple(q+d*.287),r,"black",16); cyl("ball",tuple(q+d*.283),tuple(q+d*.291),r*.78,"lens",16)
lens(.06,1.20,.105); lens(-.13,1.17,.062); lens(-.02,1.03,.058); lens(.17,1.07,.045)
# the gun: one long barrel, a ring to turn on, two belts
part("turret",Pt(0,.92,.34),(0,1,0)); lathe("body",[(1.16,.24),(.99,.25)],"black",26,"y",(0,0,.34-6.4)); lathe("turret",[(1.00,.235),(.90,.235),(.86,.17)],"dark",26,"y",(0,0,.34-6.4))
for sg in (-1,1): box("turret",Pt(sg*.135,.76,.34),(.032,.17,.13),"dark",bev=.02)
part("gun",Pt(0,.70,.34),(1,0,0)); box("gun",Pt(0,.70,.40),(.095,.095,.34),"dark",bev=.025); box("gun",Pt(0,.70,.00),(.060,.060,.16),"steel",bev=.02); cyl("gun",Pt(0,.70,.10),Pt(0,.70,-1.55),.022,"steel",12); cyl("gun",Pt(0,.70,-.1),Pt(0,.70,-.55),.034,"dark",12); cyl("gun",Pt(0,.70,-1.50),Pt(0,.70,-1.74),.036,"dark",12); lathe("gun",[(-1.742-6.4,.024),(-1.742-6.4,.002)],"bore",12,"z",(0,.70,0),(0,0,-1))
for z in (-.35,-.8,-1.2): cyl("gun",Pt(0,.70,z),Pt(0,.70,z-.035),.030,"dark",12)
for sg in (-1,1):                                                          # a belt down each side, link by link
    for j in range(13): t=j/12; a_=math.pi*(.10+.95*t); c=Pt(sg*(.17+.17*math.sin(a_)),.93+.24*math.cos(a_),.46-.05*t); box("turret",c,(.055,.017,.085),"yellow" if j%2 else "dark",rot((0,0,1),-sg*(90-math.degrees(a_)-8)),.004)
# the man who looks for wires: blades before the glass and under the nose
plane("body",[(Pt(0,2.95,2.50),Pt(0,2.92,2.86),.05),(Pt(0,3.26,2.28),Pt(0,3.24,2.40),.03)],"dark"); plane("body",[(Pt(0,.74,1.55),Pt(0,.72,1.95),.05),(Pt(0,.44,1.20),Pt(0,.42,1.34),.03)],"dark")
for sg in (-1,1):                                                          # armour beside the gunner, a warning aerial on each cheek
    box("body",Pt(sg*(B.W(1.75)+.005),1.34,1.72),(.028,.30,.44),"skin",rot((0,1,0),sg*6),.02); M.blob("body",(sg*.50,1.30,.62),(.06,.06,.07),"radome",12,7); box("body",Pt(sg*(B.W(3.0)+.03),1.62,3.05),(.05,.09,.13),"dark",bev=.03)
cyl("body",Pt(.47,1.56,.35),Pt(.55,1.66,-1.02),.014,"steel",8); cyl("body",Pt(.49,1.60,-.55),Pt(.60,1.70,-.56),.006,"steel",6)
for s0,h in ((10.05,.42),(11.9,.30)): plane("body",[(Pt(0,B.TP(s0)-.02,s0),Pt(0,B.TP(s0)-.02,s0+.20),.10),(Pt(0,B.TP(s0)+h,s0+.24),Pt(0,B.TP(s0)+h,s0+.36),.06)],"white")
M.blob("body",(0,B.TP(9.35)+.05,9.35),(.07,.08,.10),"navl",12,7)
leg("nose",0,2.75,1.0,.23,.075,twin=.15,brace=(0,.80,3.25)); box("body",Pt(0,.60,2.95),(.20,.02,.42),"dark")
for y,s in ((1.0,3.6),): box("body",Pt(-.80,y,s),(.03,.10,.10),"dark")
for s in (9.4,10.9): box("body",Pt(0,B.TP(s)+.10,s),(.012,.12,.11),"dark",rot((1,0,0),-20),0)
cyl("body",Pt(0,2.55,9.9),Pt(0,2.62,13.2),.008,"dark",6)
for sg in (-1,1):
    for i in range(4):
        for j in range(3): box("body",Pt(sg*(B.W(8.75)-.02),1.98+j*.10,8.56+i*.12),(.05,.036,.045),"dark")
M.blob("body",(0,3.60,7.55),(.10,.10,.10),"radome",12,7); cyl("body",Pt(0,3.30,7.55),Pt(0,3.55,7.55),.05,"steel",10)

wave=waves(24); SAND,GRN,BLUE=np.array((92,102,92.)),np.array((50,57,56.)),np.array((104,116,120.)); import jetlib; jetlib.letters("superhind",(("body","07",9.95-6.4,2.02,3/32,(226,224,210),.05),("body","MONOLITH",11.80-6.4,2.08,1/32,(206,206,196),.05),("body","ОПАСНО",14.47-6.4,2.03,1/32,(26,26,26),.05)),("skin",))
FL={**L.FLAT,"black":(30,33,35),"white":(206,208,202),"yellow":(176,140,52),"tube":(66,76,66),"frame":(50,57,56),"helmet2":(78,86,60),"skinc":(196,152,120),"skin2":(112,140,152)}
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    Z=Z+0.; r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); grain=r.normal(0,1,X.shape)[...,None]; pt=g["part"]
    if k in("skin","fin"):
        e=np.clip(wave(X*.5,Y*.9,Z*1.25,3,12,.62)*16+.3,0,1)[...,None]; c=SAND*(1-e)+GRN*e
        lvl=1.02+.07*np.sin(Z*1.9)+.72*np.clip((Z-7.6)/6,0,1); b=np.clip((lvl-Y)*14,0,1); b=np.where(Ny<-.75,1,b) if k=="skin" else b*0; c=c*(1-b[...,None])+BLUE*b[...,None]
        if pt=="body" or pt.startswith("cab"):
            ln=np.zeros(X.shape,bool); side=np.abs(Ny)<.75
            for z in (.55,1.5,2.35,3.3,4.05,6.3,7.1,8.1,9.0,10.2,11.6,13.0,14.4): ln|=np.abs(Z-z)<px*1.1
            for y in (1.02,): ln|=(np.abs(Y-y)<px)&(Z<8.6)&side
            ln|=(np.abs(Y-2.60)<px)&(Z>4.1)&(Z<7.6)
            c=np.where(ln[...,None],c*.62,c); riv=((Z*13)%1<.16)&((Y*13)%1<.16)&side; c=np.where(riv[...,None],c*.87,c); sd=np.where(X>0,-1,1); low=(ax>.5)&side&(Y<2.5)&(Y>.7)
            for a in (4.52,5.14,5.90,6.42):                                    # cabin windows
                q=rrect(Z,Y,a,a+.46,1.74,2.16,.09); f=low&(np.abs(q)<.022); w=low&(q<0); c=np.where(w[...,None],np.array((38,52,58.))*(1+.9*np.clip((Y-1.86)*2-(Z-a)*.6,0,.6))[...,None],c); c=np.where(f[...,None],np.array((58,64,58.)),c)
            
            band=(Z>13.9)&(Z<15.05)&(Y<2.20)&(Y>1.86)&side&(ax>.06); c=np.where(band[...,None],np.array((198,120,30.)),c)
            c=np.where(((Z<.62)&(k=="skin"))[...,None],np.array((34,37,39.)),c); c=np.where(((Z<2.2)&(Ny>.45)&(k=="skin"))[...,None],np.array((34,37,39.)),c)
            s=np.clip(1-np.abs(Z-8.2)/.95,0,1)*np.clip((ax-.30)*4,0,1)*np.clip((Y-2.2)*3,0,1); c=c*(1-.50*s[...,None])
        c=c*(1+.05*wave(X,Y,Z,12,24,3.2))[...,None]
        if k=="skin": d=np.clip((1.05-Y)/.35,0,1)*np.clip(.5+.35*wave(X,Y,Z,2,12,3),0,1); c=c+(np.array((118,106,86.))-c)*(d*.35)[...,None]
        return c+grain*1.4
    return plain(k,g,X,Y,Z,U,V,wave,grain,R,FL)
if __name__=="__main__": M.finish("superhind",painter,96)
