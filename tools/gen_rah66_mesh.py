# -*- coding: utf-8 -*-
"""MONOLITH RAH-66 Comanche, in METRES: faceted hull 13.2, rotor 11.9 across with five blades, shrouded tail fan, weapons behind doors."""
from helilib import *
import helilib as L
setup(5.0); R=5.95; MY=3.52
S=smooth
wm=S([(0,.08),(.4,.34),(1,.50),(2,.64),(3,.82),(4,1.02),(5.5,1.06),(6.5,.96),(7.5,.70),(9,.45),(11.6,.32)]); ym=S([(0,1.24),(1,1.28),(3,1.42),(5,1.52),(7,1.74),(9,1.98),(11.6,2.16)])
wt=S([(0,.05),(.4,.18),(1,.27),(2,.36),(3,.43),(4,.52),(5.5,.52),(6.5,.44),(7.5,.32),(9,.20),(11.6,.14)]); yt=S([(0,1.30),(.4,1.47),(1,1.60),(2,1.76),(3,2.04),(3.8,2.42),(4.4,2.62),(5.5,2.66),(6.5,2.58),(7.5,2.46),(9,2.42),(11.6,2.50)])
wb=S([(0,.04),(.4,.18),(1,.28),(2,.38),(3,.50),(4,.66),(5.5,.68),(6.5,.56),(7.5,.36),(9,.20),(11.6,.12)]); yb=S([(0,1.18),(.4,1.02),(1,.92),(2,.82),(3,.76),(5.5,.76),(6.5,.90),(7.5,1.18),(9,1.52),(11.6,1.78)])
C=lambda s,i,sg:[(0,yb(s)),(wb(s)*sg,yb(s)),(wm(s)*sg,ym(s)),(wt(s)*sg,yt(s)),(0,yt(s)+.03)][i]
def facet(ss,i,sg,p="body",kind="skin",n=4,o=0.):
    out=[(0,-1,0),(sg,-.5,0),(sg,.6,0),(0,1,0)][i]; nn=V3(out)/np.linalg.norm(out)*o
    grid(p,[[tuple(V3(Pt(*(np.array(C(s,i,sg))*(1-t)+np.array(C(s,i+1,sg))*t),s))+nn) for t in np.linspace(0,1,n+1)] for s in ss],kind=kind,out=out,den=1.25)
B0,B1=4.22,6.06; ss=[0,.15,.4,.7,1,1.5,2,2.5,3,3.4,3.8,B0,4.6,5.1,5.6,B1,6.5,7,7.5,8.2,9,10,11,11.42]
part("body")
for sg in (-1,1):
    for i in (0,2,3): facet(ss,i,sg)
    facet([s for s in ss if s<=B0],1,sg); facet([s for s in ss if s>=B1],1,sg)
M.blob("body",(0,1.24,0.0),(.075,.06,.05),"dark",12,7)
# ---------------------------------------------------------------- weapon bays: the door swings up and becomes a wing
for sg,d in ((-1,"l"),(1,"r")):
    h=lambda s:np.array(C(s,2,sg)); lo=lambda s:np.array(C(s,1,sg)); sm=(B0+B1)/2; u=lo(sm)-h(sm); ln=np.linalg.norm(u); u=u/ln; inn=np.array((u[1],-u[0])); inn=inn*(1 if inn[0]*sg<0 else -1)
    n=part("bay_"+d,Pt(h(sm)[0],h(sm)[1],sm),(0,0,1)); bs=[B0,4.6,5.1,5.6,B1]; facet(bs,1,sg,n)
    grid(n,[[Pt(*(h(s)*(1-t)+lo(s)*t+inn*.045),s) for t in (0,.5,1)] for s in bs],kind="inner",out=(inn[0],inn[1],0))
    for a in (0,1): grid(n,[[Pt(*(h(s)*(1-a)+lo(s)*a+inn*q),s) for s in (B0,B1)] for q in (0,.045)],kind="inner",out=(u[0]*(1 if a else -1),u[1]*(1 if a else -1),0))
    for it,t in enumerate((.27,.60)): c=h(sm)+u*ln*t+inn*.20; hellfire(part("hf_%d"%(it*2+(sg<0)),Pt(h(sm)[0],h(sm)[1],sm),(0,0,1)),c[0],c[1],4.31); c=h(sm)+u*ln*t+inn*.075; box(n,Pt(c[0],c[1],5.15),(.03,.03,.55),"dark")
    for q in (0,.11): c=h(sm)+u*ln*(.84+0*q)+inn*(.10+q); tubes(n,[(c[0],c[1])],4.35,5.92,.052,"missile")
    f=lambda t,q,s:Pt(*(h(s)*(1-t)+lo(s)*t+inn*q),s)                              # the hollow behind it
    quad("body",f(0,.40,B0),f(1,.40,B0),f(1,.40,B1),f(0,.40,B1),"inner",(sg,-.3,0)); quad("body",f(0,.04,B0),f(0,.40,B0),f(0,.40,B1),f(0,.04,B1),"inner",(0,-1,0)); quad("body",f(1,.04,B0),f(1,.40,B0),f(1,.40,B1),f(1,.04,B1),"inner",(0,1,0))
    quad("body",f(0,.04,B0),f(1,.04,B0),f(1,.40,B0),f(0,.40,B0),"inner",(0,0,1)); quad("body",f(0,.04,B1),f(1,.04,B1),f(1,.40,B1),f(0,.40,B1),"inner",(0,0,-1))
# ---------------------------------------------------------------- canopy: flat panes
CS=(1.42,2.15,2.85,3.55,4.25); cw=dict(zip(CS,(.30,.43,.48,.50,.46))); sl=dict(zip(CS,(1.65,1.83,2.02,2.34,2.62))); tp=dict(zip(CS,(1.71,2.34,2.66,2.94,2.92)))
def crib(s,o=0.):
    w,b,t=cw[s]+o,sl[s]-.02,tp[s]+o; h=b+(t-b)*.80; k=.72; return [Pt(-w,b,s),Pt(-w*k,h,s),Pt(-w*k*.62,t,s),Pt(w*k*.62,t,s),Pt(w*k,h,s),Pt(w,b,s)]
part("canopy")
for a,b in zip(CS[:-1],CS[1:]):
    for i,o in enumerate(((-1,.3,0),(-.6,1,0),(0,1,-.4),(.6,1,0),(1,.3,0))):
        if a==CS[0] or True: grid("canopy",[crib(a)[i:i+2],crib(b)[i:i+2]],kind="glass",out=o,den=1.3)
    for i in range(6): grid("canopy",[[tuple(V3(crib(s,.010)[i])+V3((0,q,0))) for s in (a,b)] for q in ((-.045,.03) if i in(0,5) else (-.018,.018))],kind="frame",out=(-1 if i<3 else 1,.5,0))
for s in CS[1:]:
    q=crib(s,.012); grid("canopy",[[tuple(V3(p)+V3((0,0,z))) for p in q] for z in (-.03,.03)],kind="frame",out=(0,1,0))
caps("canopy",crib(CS[-1]),"paint",(0,0,1))
part("seat"); panel("seat",0,1.83,1.80,.26); seat("seat",0,2.16,2.42); panel("seat",0,2.26,3.02,.28); seat("seat",0,2.62,3.66); crew("pilot_l",0,2.16,2.40); crew("pilot_r",0,2.62,3.64)
# ---------------------------------------------------------------- engine deck, flush intakes, mast fairing
def prism(p,rows,kind="skin"):
    """Trapezoid sections (s, half-width below, half-width on top, y below, y on top)."""
    q=lambda r:[Pt(-r[1],r[3],r[0]),Pt(-r[2],r[4],r[0]),Pt(r[2],r[4],r[0]),Pt(r[1],r[3],r[0])]
    for i,o in enumerate(((-1,.5,0),(0,1,0),(1,.5,0))): grid(p,[q(r)[i:i+2] for r in rows],kind=kind,out=o,den=1.2)
    caps(p,q(rows[0]),kind); caps(p,q(rows[-1]),kind,(0,0,1))
prism("body",[(4.15,.42,.26,2.50,2.88),(4.6,.52,.30,2.52,3.02),(5.4,.52,.30,2.55,3.04),(6.3,.44,.22,2.50,2.90),(7.6,.28,.10,2.40,2.62),(8.2,.20,.05,2.36,2.48)])
for sg in (-1,1):
    q=lambda s,x0,x1,y0,y1:[Pt(sg*x0,y0,s),Pt(sg*x1,y0,s),Pt(sg*(x1-.05),y1,s-(.10 if s<4.7 else 0)),Pt(sg*x0,y1,s-(.10 if s<4.7 else 0))]
    rows=[(4.55,.46,.88,2.02,2.42),(5.2,.46,.90,2.04,2.50),(6.2,.42,.80,2.10,2.48),(7.2,.32,.52,2.18,2.40),(7.8,.24,.30,2.26,2.34)]
    for i,o in ((0,(0,-1,0)),(1,(sg,.2,0)),(2,(0,1,0))): grid("body",[[q(*r)[i],q(*r)[i+1]] for r in rows],kind="skin",out=o,den=1.2)
    e=q(4.56,.47,.855,2.045,2.395); quad("body",*e,"bore",(0,0,-1)); e=q(4.55,.46,.88,2.02,2.42)
    for i in range(4): cyl("body",e[i],e[(i+1)%4],.022,"dark",6)
lathe("body",[(2.98,.30),(3.10,.26),(3.22,.17)],"skin",10,"y",(0,0,0)); part("mast",Pt(0,3.1,5.0),(0,1,0)); lathe("mast",[(3.18,.12),(3.26,.12),(3.28,.20),(3.34,.20),(MY-.1,.12)],"dark",16,"y")
rotor(R,5,.38,.66,tip="swept",hub="dark",cuff="frame",hr=.25)
# ---------------------------------------------------------------- tail: fan in a shroud, T-tail
FC=(2.36,12.15); r0,r1=.69,.97; th=np.linspace(0,2*math.pi,41)[:-1]; ring=lambda r,x:[Pt(x,FC[0]+math.sin(t)*r,FC[1]+math.cos(t)*r) for t in th]
for u in (-1,1): grid("body",[ring(r0,u*.17),ring(r0+.05,u*.19),ring(r1-.10,u*.15),ring(r1,u*.03)],True,"fin",(u,0,0))
grid("body",[ring(r1,-.03),ring(r1,.03)],True,"fin","radial"); grid("body",[ring(r0,-.17),ring(r0,.17)],True,"dark","in")
for a in (90,210,330): t=math.radians(a); cyl("body",Pt(.10,FC[0]+math.sin(t)*.1,FC[1]+math.cos(t)*.1),Pt(.10,FC[0]+math.sin(t)*r0,FC[1]+math.cos(t)*r0),.025,"dark",6)
tailrotor(Pt(0,*FC),.66,tuple(range(0,360,45)),.13,-1,.17,"fan")
plane("body",[((0,y,LE-5),(0,y,TE-5),.20-.02*i) for i,(y,LE,TE) in enumerate(((3.14,11.95,13.02),(3.35,12.12,13.12),(3.62,12.34,13.25)))],"fin")
plane("body",[((0,1.72,11.75-5),(0,1.72,12.75-5),.16),((0,1.36,12.35-5),(0,1.36,12.85-5),.10)],"fin")
for sg in (-1,1): plane("body",[(Pt(sg*x,3.62+.02*x,12.34+.42*x),Pt(sg*x,3.60+.02*x,13.25+.10*x),.12-.04*x) for x in (0,.7,1.38)],"fin")
# ---------------------------------------------------------------- sensors, gun, undercarriage
part("ball",Pt(0,1.62,.62),(0,1,0)); box("body",Pt(0,1.52,.62),(.15,.06,.18),"dark",bev=.02)
for a in range(8):
    t0,t1=math.radians(45*a-22.5),math.radians(45*a+22.5); p=lambda t,r,y:Pt(math.sin(t)*r,y,.62-math.cos(t)*r); quad("ball",p(t0,.15,1.58),p(t1,.15,1.58),p(t1,.13,1.76),p(t0,.13,1.76),"lens" if a==0 else "dark",(math.sin((t0+t1)/2),0,-math.cos((t0+t1)/2))); quad("ball",p(t0,.13,1.76),p(t1,.13,1.76),p(t1,.05,1.80),p(t0,.05,1.80),"dark",(0,1,0))
part("turret",Pt(0,.92,1.15),(0,1,0)); lathe("turret",[(.95,.24),(.86,.22),(.76,.14),(.755,.002)],"skin",10,"y",(0,0,1.15-5))
part("gun",Pt(0,.80,1.10),(1,0,0)); box("gun",Pt(0,.80,.98),(.08,.07,.26),"dark",bev=.03)
for a in (90,210,330): t=math.radians(a); cyl("gun",Pt(math.cos(t)*.032,.80+math.sin(t)*.032,.75),Pt(math.cos(t)*.032,.80+math.sin(t)*.032,-.42),.017,"steel",8)
for z in (.55,.10,-.32): cyl("gun",Pt(0,.80,z),Pt(0,.80,z-.05),.062,"dark",12)
for sg,d in ((-1,"l"),(1,"r")): leg(d,sg*1.12,4.05,1.30,.32,.11,lean=-.15,brace=(sg*.60,.95,3.75)); cyl("gear_"+d,Pt(sg*.62,1.20,3.80),Pt(sg*1.12,1.28,3.92),.05,"steel",8)
leg("nose",0,11.15,1.72,.20,.07,lean=-.25)
for s in (6.9,): box("body",Pt(0,yb(s)-.06,s),(.012,.09,.12),"dark")

wave=waves(66); D1c=np.array((106,112,95.)); D2c=np.array((80,88,77.)); MONO,NUM=label("MONOLITH"),label("RAH 66")
FL={**L.FLAT,"fan":(58,62,58),"paint":(96,102,86),"frame":(42,46,41),"glass":(88,84,58),"inner":(150,156,146),"blade":(40,42,42)}
def painter(g,k,X,Y,Z,ax,Ny,U,V,px):
    r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); grain=r.normal(0,1,X.shape)[...,None]; pt=g["part"]
    if k in("skin","fin","paint"):
        e=np.clip(wave(X,Y,Z,0,8,.6)*3+.3,0,1)[...,None]; c=D1c*(1-e)+D2c*e; side=np.abs(Ny)<.9
        ln=np.zeros(X.shape,bool); saw=lambda v,p,h:np.abs(((v/p)%1)-.5)*2*h                    # panel joints run in zigzags
        for z in (.75,1.38,3.05,4.12,6.18,7.35,8.6,10.1,11.3): ln|=np.abs(Z-z-saw(Y+ax,.34,.12))<px*1.3
        ln|=(np.abs(Y-1.22-saw(Z,.42,.05))<px*.8)&(Z<3.9); ln|=(np.abs(Y-2.02)<px*.7)&(Z>8.6)&(Z<11.3); c=np.where(ln[...,None],c*.55,c); sd=np.where(X>0,-1,1)
        sl=(Z>8.0)&(Z<11.0)&(Y>2.22)&(Y<2.36)&((Z*5)%1<.72)&(ax>.1)&(k=="skin"); c=np.where(sl[...,None],np.array((26,25,24.)),c)          # cooled exhaust slots along the boom
        if k=="skin": c=stamp(c,(sd*(Z-9.6)+.60)/1.2,(2.12-Y)/.17,(ax>.12)&side&(Z>8.8)&(Z<10.4),MONO,(168,176,158),.75); c=stamp(c,(sd*(Z-7.15)+.40)/.80,(1.98-Y)/.17,(ax>.3)&side&(Z>6.6)&(Z<7.7)&(pt=="body"),NUM,(168,176,158),.7)
        return c*(1+.04*wave(X,Y,Z,12,24,3.2))[...,None]+grain*1.2
    c=plain(k,g,X,Y,Z,U,V,wave,grain,R,FL,(104,100,72.))
    return c
if __name__=="__main__": M.finish("rah66",painter,140)
