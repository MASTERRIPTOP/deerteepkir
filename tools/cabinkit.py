# -*- coding: utf-8 -*-
"""Seats, controls and whole cockpits put together from cabinlib. E is always the eye of the one who sits there; sizes suit a player drawn at S = 0.86."""
from cabinlib import *
from cabinlib import _r
S=.86; HIP,LAP,CUSH,BACK=.789,.69,.885,.105        # below and behind the eye: hip joint, top of the thighs, seat cushion, back rest
def lerp(t):
    t=sorted(t); xs,ys=[a for a,_ in t],[b for _,b in t]; return lambda z:float(np.interp(z,xs,ys))
def crew(c,E,helmet,r=None,l=None,yaw=0.,scale=.80): c.crew.append(dict(eye=_r(E),yaw=yaw,scale=scale,helmet=helmet,**({"r":dict(part=r[0],at=_r(r[1]))} if r else {}),**({"l":dict(part=l[0],at=_r(l[1]))} if l else {})))
def belts(c,p,E,back,lap=True,mat="strap",top=.02,buck="metal"):
    x,y,z=E; f=lambda h:V(0,y-h,back(h))
    for sg in (-1,1):
        P=[V(sg*.05,0,0)+f(-top)+V(0,0,.01),V(sg*.075,0,0)+f(.16),V(sg*.095,0,0)+f(.38),V(sg*.085,0,0)+f(.60),V(sg*.04,0,-.03)+f(.80)]; c.strap(p,[q+V(x,0,0) for q in P],.045,mat); q=V(x+sg*.093,0,-.007)+f(.36); c.box(p,q,(.028,.018,.004),buck,rot((1,0,0),-6),.002); c.box(p,q+V(0,-.03,-.001),(.024,.004,.006),buck,bev=.001)
    if lap:
        yy=y-CUSH+.008
        for sg in (-1,1): c.strap(p,[V(x+sg*.215,yy-.02,z+.06),V(x+sg*.16,yy+.012,z+.0),V(x+sg*.07,yy+.016,z-.05),V(x+sg*.03,yy+.016,z-.07)],.045,mat,side=(0,0,1),out=(0,1,0)); 
        c.box(p,(x,yy+.02,z-.075),(.030,.008,.024),buck,bev=.004); c.cyl(p,(x,yy+.026,z-.075),(x,yy+.034,z-.075),.015,"red",12)
def seat_heli(c,E,p="body",mat="fabric",shell="dark",floor=1.10,armour=True):
    x,y,z=E; b=lambda h:z+BACK+.02+(h-.5)*-.10; R=rot((1,0,0),5.7)
    c.pillow(p,(x,y-CUSH-.045,z-.045),(.215,.055,.235),mat,e=(.35,.5)); c.box(p,(x,y-CUSH-.115,z-.03),(.235,.035,.245),shell,bev=.015)
    for i,(h,hh) in enumerate(((.70,.115),(.485,.105),(.285,.10))): c.pillow(p,(x,y-h,b(h)+.045),(.195,hh,.048),mat,R,(.35,.45))
    c.box(p,(x,y-.46,z+BACK+.135),(.225,.38,.028),shell,R,.015); c.box(p,(x,y+.04,z+BACK+.165),(.15,.13,.025),shell,R,.02); c.pillow(p,(x,y+.02,z+BACK+.118),(.125,.085,.036),"leather",R,(.4,.5))
    for sg in (-1,1):
        if armour: c.box(p,(x+sg*.245,y-.52,z+BACK+.05),(.014,.30,.095),shell,R@rot((0,1,0),sg*-8),.010); c.box(p,(x+sg*.243,y-.93,z+.0),(.013,.075,.20),shell,bev=.010)
        c.cyl(p,(x+sg*.19,y-floor,z+BACK+.19),(x+sg*.17,y+.05,z+BACK+.205),.020,"metal",10); c.box(p,(x+sg*.16,y-floor+.012,z+.0),(.022,.014,.30),"metal",bev=.004)
        c.cyl(p,(x+sg*.16,y-floor+.02,z-.14),(x+sg*.17,y-CUSH-.14,z-.10),.016,"dark",8); c.cyl(p,(x+sg*.16,y-floor+.02,z+.16),(x+sg*.17,y-CUSH-.14,z+.12),.016,"dark",8)
    c.cyl(p,(x-.20,y-CUSH-.10,z-.27),(x-.12,y-CUSH-.10,z-.29),.008,"yellow",8); belts(c,p,E,b)
def seat_eject(c,E,ru=False,p="body",floor=1.10,mat="fabric",tubes=True):
    """ru: K-36 with drogue tubes and the loops between the knees; else ACES II with yellow handles at the sides."""
    x,y,z=E; R=rot((1,0,0),9); b=lambda h:z+BACK+.02-(h-.5)*.158; sh="grey" if ru else "black"
    c.pillow(p,(x,y-CUSH-.04,z-.045),(.20,.05,.225),mat,rot((1,0,0),-3),(.3,.5)); c.box(p,(x,y-CUSH-.14,z-.02),(.225,.065,.255),sh,bev=.018)
    for h,hh in ((.665,.13),(.42,.115)): c.pillow(p,(x,y-h,b(h)+.04),(.18,hh,.042),mat,R,(.3,.45))
    c.box(p,(x,y-.44,z+BACK+.125),(.205,.44,.035),sh,R,.014)
    for sg in (-1,1):
        c.box(p,(x+sg*.218,y-CUSH-.055,z-.03),(.016,.095,.235),sh,bev=.010,top=(1,.92)); c.box(p,(x+sg*.215,y-.60,z+BACK+.055),(.012,.20,.06),sh,R,.010); c.box(p,(x+sg*.10,y-.50,z+BACK+.205),(.022,.58,.022),"metal",R,.005)
        if ru and tubes: c.cyl(p,(x+sg*.185,y-.36,z+BACK+.205),(x+sg*.185,y+.13,z+BACK+.275),.034,"greym",14,.034,bev=.012); c.lathe(p,(x+sg*.185,y+.13,z+BACK+.275),(0,1,.15),[(0,.034),(.02,.028),(.032,.012),(.034,1e-4)],"red",14)
        elif not ru: c.tube(p,[(x+sg*.222,y-CUSH+.02,z-.02),(x+sg*.232,y-CUSH+.06,z-.06),(x+sg*.232,y-CUSH+.06,z-.15),(x+sg*.222,y-CUSH+.02,z-.18)],.011,"hazard",8)
        c.tube(p,[(x+sg*.21,y-.80,z+.10),(x+sg*.25,y-.70,z+.02),(x+sg*.24,y-.62,z+.10),(x+sg*.19,y-.50,z+BACK+.09)],.012,"rubber",7)
    if ru:
        k=.055; c.box(p,(x,y+.09-k,z+BACK+.205),(.150,.165-k*.6,.075),"red",R,.03); c.pillow(p,(x,y+.01,z+BACK+.13),(.125,.10,.035),"leather",R,(.35,.5)); c.box(p,(x,y+.09-k*1.4+.04*(k>0),z+BACK+.130),(.13,.012,.012),"white",R,.003)
        for sg in (-1,1): c.tube(p,[(x+sg*.030,y-CUSH-.02,z-.285),(x+sg*.055,y-CUSH+.045,z-.30),(x+sg*.030,y-CUSH+.075,z-.30),(x+sg*.008,y-CUSH+.045,z-.30),(x+sg*.012,y-CUSH-.02,z-.285)],.008,"red",8)
    else:
        c.box(p,(x,y+.040,z+BACK+.195),(.165,.13,.075),"black",R,.022); c.box(p,(x,y+.16,z+BACK+.21),(.10,.02,.05),"dark",R,.010); c.pillow(p,(x,y+.0,z+BACK+.122),(.12,.085,.032),"leather",R,(.35,.5)); c.decal(p,F((x,y+.125,z+BACK+.112),(-1,0,0) if 0 else (1,0,0),R@V(0,1,0)),.16,.03,"hazard",1)
        for sg in (-1,1): c.cyl(p,(x+sg*.17,y-.02,z+BACK+.22),(x+sg*.19,y+.15,z+BACK+.26),.009,"metal",8)
    belts(c,p,E,b,mat="strap",top=-.02)
def seat_truck(c,E,p="body",mat="tanseat",floor=1.10,arm=True):
    x,y,z=E; b=lambda h:z+BACK+.02-(h-.5)*.12; R=rot((1,0,0),7)
    c.pillow(p,(x,y-CUSH-.06,z-.05),(.235,.07,.245),mat,rot((1,0,0),-4),(.35,.5))
    for sg in (-1,1): c.pillow(p,(x+sg*.215,y-CUSH-.035,z-.05),(.045,.065,.235),"leather",rot((1,0,0),-4),(.6,.4)); c.pillow(p,(x+sg*.205,y-.48,z+BACK+.055),(.045,.27,.065),"leather",R,(.6,.4))
    for h,hh in ((.70,.10),(.51,.095),(.33,.095)): c.pillow(p,(x,y-h,b(h)+.05),(.18,hh,.05),mat,R,(.35,.45))
    c.box(p,(x,y-.47,z+BACK+.14),(.225,.32,.022),"dark",R,.012); c.pillow(p,(x,y-.02,z+BACK+.14),(.14,.085,.045),"leather",R,(.4,.5))
    for sg in (-1,1): c.cyl(p,(x+sg*.06,y-.19,z+BACK+.13),(x+sg*.06,y-.04,z+BACK+.14),.008,"metal",8)
    c.box(p,(x,y-CUSH-.15,z-.03),(.22,.03,.24),"dark",bev=.01); (c.lathe(p,(x,y-floor,z),(0,1,0),[(0,.17),(.02,.17),(.03,.13),(.05,.15),(.07,.12),(.09,.14),(floor-CUSH-.18,.12)],"rubber",18) if floor-CUSH-.18>.1 else [c.box(p,(x+sg*.17,y-floor+.018,z-.03),(.020,.018,.26),"metal",bev=.004) for sg in(-1,1)])          # low in a car: rails
    if arm: c.pillow(p,(x+.27,y-.63,z+.02),(.032,.028,.15),"leather",e=(.6,.4)); c.box(p,(x+.27,y-.66,z+.12),(.014,.06,.02),"dark",bev=.006)
    c.strap(p,[(x-.25,y-.05,z+BACK+.17),(x-.15,y-.30,b(.30)-.01),(x+.02,y-.60,b(.60)-.012),(x+.20,y-CUSH+.02,z+.06)],.046,"rubber"); c.box(p,(x+.22,y-CUSH+.01,z+.05),(.012,.04,.018),"dark",bev=.004); c.box(p,(x+.22,y-CUSH+.045,z+.05),(.010,.006,.014),"red",bev=.002)
def grip(c,p,o,up=(0,1,0),fwd=(0,0,-1),mat="gripr",flip=1):
    """Pistol grip of a stick: o is where the palm closes."""
    u=nz(up); f=nz(np.asarray(fwd,float)-u*(np.asarray(fwd,float)@u)); r=np.cross(f,u)*flip; o=np.asarray(o,float); R=np.stack([r*flip,u,-f],1)
    c.pillow(p,o,(.021,.062,.026),mat,R,(.7,.45),14,8); 
    for k in range(3): c.pillow(p,o+f*.017+u*(.022-k*.021),(.020,.0115,.017),mat,R,(.8,.8),10,5)
    c.pillow(p,o+u*.066+f*.006,(.030,.026,.034),"dark",R@rot((1,0,0),14),(.45,.55),14,8); c.pillow(p,o-u*.060-f*.004,(.030,.012,.036),"dark",R,(.6,.6),12,6)
    for a,b,m in ((-.013,.010,"red"),(.012,.012,"metal"),(0,-.012,"gripr")): q=o+u*.088+r*a+f*b; c.cyl(p,q-u*.004,q+u*.008,.0062,m,8,.0050)
    c.box(p,o+u*.036+f*.046,(.006,.015,.004),"red",R@rot((1,0,0),-16),.002); c.tube(p,[o+u*.058+f*.036,o+u*.050+f*.060,o+u*.020+f*.058,o+u*.008+f*.034],.003,"metal",6)
def stick(c,n,base,g,boot=True):
    base,g=np.asarray(base,float),np.asarray(g,float); c.part(n,base); d=nz(g-base); k=g-V(0,.07,0)
    c.tube(n,[base,base*.6+k*.4+V(0,0,.022),k],.014,"metal",10); c.cyl(n,k-V(0,.022,0),k+V(0,.008,0),.022,"dark",12,bev=.004); grip(c,n,g,nz(d*.4+V(0,1,0))); c.tube(n,[g-V(0,.06,.02),g-V(-.012,.12,.03),base*.4+g*.6-V(-.018,.10,.0),base+V(.012,.05,0)],.0045,"rubber",6)
    if boot: c.lathe("body",base-V(0,.012,0),(0,1,0),[(0,.075),(.012,.075),(.018,.058),(.030,.066),(.040,.046),(.052,.053),(.062,.034),(.075,.038),(.085,.018)],"rubber",18); c.lathe("body",base-V(0,.014,0),(0,1,0),[(0,.088),(.006,.088),(.007,.07)],"metal",18)
def sidestick(c,n,base,g): base,g=np.asarray(base,float),np.asarray(g,float); c.part(n,base); c.cyl(n,base,g-V(0,.05,0),.017,"dark",12,.013); grip(c,n,g); c.lathe("body",base-V(0,.004,0),(0,1,0),[(0,.045),(.01,.045),(.015,.034),(.024,.040),(.033,.024)],"rubber",16)
def collective(c,n,pivot,g):
    pivot,g=np.asarray(pivot,float),np.asarray(g,float); c.part(n,pivot); d=nz(g-pivot); c.cyl(n,pivot,g-d*.02,.016,"metal",12); c.cyl(n,pivot-V(.03,0,0),pivot+V(.03,0,0),.030,"dark",14,bev=.005); c.cyl(n,g-d*.09,g+d*.05,.023,"gripr",14,bev=.004); c.cyl(n,g-d*.10,g-d*.085,.027,"yellow",14)
    u=nz(np.cross(np.cross(d,(0,1,0)),d)); R=np.stack([np.cross(u,-d),u,-d],1); q=g+d*.085+u*.008; c.box(n,q,(.034,.022,.042),"dark",R,.008)
    f=F(q+u*.0222,np.cross(d,u),d)
    for a,b,k in ((-.018,.02,0),(.018,.02,1),(-.018,-.016,1),(.018,-.016,0)):
        if k: c.toggle(n,f.sub(a,b),.7)
        else: c.cyl(n,f.at(a,b),f.at(a,b,.008),.007,"red" if b>0 else "metal",8)
    c.box("body",pivot-V(0,.05,-.02),(.05,.04,.09),"dark",bev=.012)
def throttle(c,n,axis,g,levers=1,col="gripr"):
    axis,g=np.asarray(axis,float),np.asarray(g,float); c.part(n,axis); c.box(n,(axis+g)/2-V(0,.01,0),(.006,np.linalg.norm(g-axis)/2-.01,.013),"metal",bev=.002)
    for k in range(levers): o=g+V((k-(levers-1)/2)*.05,0,0); c.pillow(n,o,(.026 if levers>1 else .034,.030,.050),col,rot((1,0,0),10),(.5,.5),14,8); c.cyl(n,o+V(.012 if g[0]<0 else -.012,.026,-.018),o+V(.012 if g[0]<0 else -.012,.036,-.018),.007,"red",8); c.cyl(n,o+V(0,.024,.012),o+V(0,.036,.012),.0085,"metal",8)
def pedals(c,x,y,z,mat="metal",w=.055,gap=.115):
    """Rudder pedals: y the floor, z their plates."""
    for sg,n in ((-1,"pedal_l"),(1,"pedal_r")):
        n=c.part(n); q=V(x+sg*gap,y+.13,z); R=rot((1,0,0),-28); c.box(n,q,(w,.075,.007),mat,R,.003); 
        for k in range(4): c.box(n,q+R@V(0,-.05+k*.034,.009),(w*.86,.006,.003),"rubber",R,.001)
        c.box(n,q+R@V(0,-.080,.022),(w,.006,.022),mat,R,.002); c.cyl(n,q+V(0,-.02,-.01),q+V(-sg*.05,-.06,-.16),.010,"metal",8)
    c.cyl("body",(x-gap-.08,y+.07,z-.17),(x+gap+.08,y+.07,z-.17),.016,"dark",10)
def wheel(c,n,o,ax,r=.21,mat="leather",spokes=(90,210,330),horn=True):
    """Steering wheel round axis ax, which points at the driver; returns the point on the rim at an angle, degrees from the right, anticlockwise."""
    o=np.asarray(o,float); ax=nz(ax); e=nz(np.cross((0,1,0),ax)); f=np.cross(ax,e); c.part(n,o,ax); m=32; G=[]
    for i in range(m): a=2*math.pi*i/m; d=e*math.cos(a)+f*math.sin(a); rr=.0155; G.append([o+d*(r+math.cos(b)*rr)+ax*math.sin(b)*rr*1.05 for b in np.linspace(0,2*math.pi,10)[:-1]])
    for i in range(m):
        A0,B0=G[i],G[(i+1)%m]; ca=np.mean(A0,0); cb=np.mean(B0,0)
        for j in range(9): k=(j+1)%9; c.quad(n,A0[j],A0[k],B0[k],B0[j],mat,N=[nz(A0[j]-ca),nz(A0[k]-ca),nz(B0[k]-cb),nz(B0[j]-cb)],cell=.3)
    for a in spokes: a=math.radians(a-90+0); d=e*math.cos(a)+f*math.sin(a); s=np.cross(ax,d); c.box(n,o+d*r*.55-ax*.018,(r*.46,.016,.005),"metal",np.stack([d,s,ax],1),.002)
    c.lathe(n,o-ax*.045,ax,[(0,.03),(.01,.055),(.035,.060),(.05,.052),(.056,.03),(.057,1e-4)],"dark",18); 
    if horn: c.lathe(n,o+ax*.010,ax,[(0,.028),(.005,.026),(.006,1e-4)],"metal",14)
    return lambda deg:o+(e*math.cos(math.radians(deg))+f*math.sin(math.radians(deg)))*r
def hud(c,x,y,z,w=.17,h=.17,ru=False):
    """Collimator: y is the top of the coaming, the glass leans back over it."""
    c.box("body",(x,y+.02,z+.02),(w*.46,.028,.10),"black",bev=.012,top=(.86,.8)); c.lathe("body",(x,y+.046,z+.01),(0,1,.0),[(0,w*.30),(.006,w*.30),(.006,w*.26),(.001,1e-4)],"metal",18)
    for sg in (-1,1): c.box("body",(x+sg*w*.53,y+h*.55,z-.01),(.005,h*.62,.014),"dark",rot((1,0,0),-24),.002); c.box("body",(x+sg*w*.50,y+.01,z+.02),(.008,.03,.06),"dark",bev=.004)
    f=tilted((x,y+h*.72,z-.02),back=-24 if 0 else 24); c.decal(c.part("hud@glass"),f,w*1.02,h*.95,"lens",1)
def cables(c,p,a,b,n=4,r=.007,seed=0,sag=.03,mat="rubber"):
    a,b=np.asarray(a,float),np.asarray(b,float); g=np.random.default_rng(seed); s=nz(np.cross(b-a,(0,1,0))); 
    for k in range(n): o=s*0+V(0,1,0)*((k-(n-1)/2)*r*2.2); c.tube(p,[a+o]+[a+(b-a)*t+o+V(0,g.uniform(-sag,sag)*.4-sag*.3,0) for t in (.33,.66)]+[b+o],r,mat if k%3 else "dark",6)
    for t in (.25,.75): q=a+(b-a)*t; c.box(p,q,(.012,n*r*1.25,.010),"metal",bev=.002)
class Tub:
    """The bath between the canopy sills. W: half width of the sill, Y: its height, both by z; zf the dashboard, zb the bulkhead."""
    def __init__(t,c,E,zf,zb,W,Y,wall="skin",xi=.255,yc=None,floor=1.10,ins=.022,front=.36,rail="dark",ymin=None):
        t.c,t.E,t.zf,t.zb,t.W,t.Y,t.wall,t.xi=c,E,zf,zb,W,Y,wall,xi; t.yc=E[1]-.62 if yc is None else yc; t.fy=E[1]-floor; t.ins=ins; p="body"; x0=E[0]*0; n=max(4,int(abs(zb-zf)/.16)); Z=np.linspace(zf-front,zb,n+3)
        for sg in (-1,1):
            I=lambda z:sg*max(xi+.03,W(z)-ins); D=lambda z:sg*max(xi+.03,W(z)-ins-.012)
            for a,b in zip(Z[:-1],Z[1:]):
                ya,yb=max(Y(a),t.yc+.03),max(Y(b),t.yc+.03)
                c.quad(p,(I(a),ya,a),(I(b),yb,b),(D(b),t.yc,b),(D(a),t.yc,a),wall,out=(-sg,0,0)); c.quad(p,(sg*(W(a)-.002),ya+.004,a),(sg*(W(b)-.002),yb+.004,b),(I(b)-sg*.014,yb+.004,b),(I(a)-sg*.014,ya+.004,a),rail,out=(0,1,0)); c.quad(p,(I(a)-sg*.014,ya+.004,a),(I(b)-sg*.014,yb+.004,b),(I(b)-sg*.010,yb-.030,b),(I(a)-sg*.010,ya-.030,a),rail,out=(-sg,0,0))
                c.quad(p,(sg*xi,t.yc,a),(sg*xi,t.yc,b),(sg*xi,t.fy,b),(sg*xi,t.fy,a),wall,out=(-sg,0,0)); c.quad(p,(D(a),t.yc,a),(D(b),t.yc,b),(sg*xi,t.yc,b),(sg*xi,t.yc,a),"dark",out=(0,1,0))
            for z in np.arange(zf+.12,zb-.05,.27):          # frames of the hull
                yy=Y(z)-.032; c.box(p,(I(z)-sg*.008,(yy+t.yc)/2,z),(.010,max(.01,(yy-t.yc)/2),.014),wall,bev=.003)
            c.tube(p,[(I(z)-sg*.016,Y(z)-.075,z) for z in np.linspace(zf,zb-.03,6)],.0085,"rubber",7,2); c.tube(p,[(I(z)-sg*.014,Y(z)-.10,z) for z in np.linspace(zf,zb-.03,6)],.0055,"orange" if sg>0 else "metal",6,2)
        c.quad(p,(-xi,t.fy,zf-front),(xi,t.fy,zf-front),(xi,t.fy,zb),(-xi,t.fy,zb),"floor",out=(0,1,0)); c.quad(p,(-xi,t.yc+.3,zf-front),(xi,t.yc+.3,zf-front),(xi,t.fy,zf-front),(-xi,t.fy,zf-front),"dark",out=(0,0,1))
        for x in (-.13,.13): c.box(p,(E[0]*0+x,t.fy+.006,(zf+E[2]-.30)/2),(.018,.007,abs(zf-E[2]+.30)/2+.10),"metal",bev=.002)
    def back(t,top,mat=None,topw=None,z=None):
        """Bulkhead up to height top, half as wide there as topw."""
        c,z=t.c,t.zb if z is None else z; w=t.W(z)-.01; y=t.Y(z); tw=topw or w*.6; m=mat or t.wall
        for sg in (-1,1): c.quad("body",(0,y,z),(sg*w,y,z),(sg*w,t.yc,z),(0,t.yc,z),m,out=(0,0,-1)); c.quad("body",(0,t.yc,z),(sg*w,t.yc,z),(sg*t.xi,t.fy,z),(0,t.fy,z),m,out=(0,0,-1)); 
        if top>y: 
            for sg in (-1,1): c.quad("body",(0,top,z),(sg*tw,top,z),(sg*w,y,z),(0,y,z),m,out=(0,0,-1))
        for sg in (-1,1): c.box("body",(sg*(w-.07),(y+t.yc)/2,z-.02),(.045,.08,.02),"dark",bev=.006); cables(c,"body",(sg*(w-.10),t.yc+.02,z-.012),(sg*min(w-.12,tw-.05 if top>y else 9),max(y,top)-.06,z-.012),3,.006,3)
    def console(t,sg,names,z0=None,w=None,gap=.004,h=None):
        """Panels one behind the other on a side console, from the dashboard aft."""
        c=t.c; z=(t.zf+.02) if z0 is None else z0
        for n in names:
            if isinstance(n,(int,float)): z+=n; continue
            x0=t.xi+.012; x1=max(x0+.07,min(t.W(z)-t.ins-.016,t.W(z+.12)-t.ins-.016)); ww=min(x1-x0,w or .22); _,_,pw,ph=UV[n]; hh=h or ww*ph/pw
            if z+hh>t.zb-.02: break
            c.panel("body",F((sg*(x0+ww/2),t.yc+.007,z+hh/2),(1,0,0),(0,0,-1)),ww,n,hh); z+=hh+gap
        return z
    def coaming(t,y,lip=.045,fwd=.34,over=.012,arch=.05,w0=None,w1=None,drop=.02):
        """Padded hood over the dashboard, down to the skin in front of it."""
        c=t.c; zs=[t.zf+lip,t.zf+lip-.012,t.zf+.02,t.zf-fwd*.5,t.zf-fwd]; w0=w0 or t.W(t.zf)*.89; w1=w1 or t.W(t.zf-fwd)*.95
        t.top=lambda x:float(np.interp(x,[-t.W(t.zf)]+[q[0] for q in rib(t.zf+.02,0)]+[t.W(t.zf)],[t.Y(t.zf)+.03]+[q[1] for q in rib(t.zf+.02,0)]+[t.Y(t.zf)+.03]))
        def rib(z,k,o=0.): w=w0+(w1-w0)*max(0,min(1,(t.zf+lip-z)/(lip+fwd))); ye=max(t.Y(z)+.004,y-arch-.02); return [(w*u,ye+(y+k-ye)*(1-abs(u)**3.2)**.75 if abs(u)<1 else ye,z) for u in np.linspace(-1,1,13)]
        c.grid("body",[rib(zs[0],-.018),rib(zs[1],-.003),rib(zs[2],0),rib(zs[3],-drop*.4),rib(zs[4],-drop)],"black",out=(0,1,.1)); a,b=rib(zs[0],-.018),0; c.grid("body",[a,[(x*.985,yy-.018,z-.002) for x,yy,z in a],[(x*.985,yy-.018,t.zf) for x,yy,z in a]],"black",out=(0,-.5,1))
        for sg in (0,-1):                                   # cheeks between the hood and the sill
            for za,zb in zip(zs[1:-1],zs[2:]):
                p,q=rib(za,0 if za<t.zf+lip-.013 else -.004)[sg],rib(zb,0)[sg]
                if max(p[1]-t.Y(za),q[1]-t.Y(zb))>.006: sg2=1 if p[0]>0 else -1; c.quad("body",p,q,(sg2*(t.W(zb)-.014),t.Y(zb)-.01,zb),(sg2*(t.W(za)-.014),t.Y(za)-.01,za),"black",out=(p[0],0,0))
    def dash(t,y0,y1,back=14,mat="dark",w=None):
        """The board itself: from y0 (top) to y1; returns its frame, origin in the middle, 1 unit = 1 m."""
        c=t.c; h=(y0-y1)/math.cos(math.radians(back)); f=tilted((t.E[0]*0,(y0+y1)/2,t.zf),back); w=w or t.W(t.zf)-.014; t.h=h; t.w=w; X=np.linspace(-w,w,17); q=[]
        for x in X: yy=min(y0,t.top(x)-.034) if hasattr(t,"top") else y0; q.append((yy-(y0+y1)/2)/f.u[1])
        for i in range(16): c.quad("body",f.at(X[i],q[i]),f.at(X[i+1],q[i+1]),f.at(X[i+1],-h/2),f.at(X[i],-h/2),mat,out=f.n); 
        c.quad("body",f.at(-w,-h/2),f.at(w,-h/2),f.at(w,-h/2,-.05),f.at(-w,-h/2,-.05),mat,out=-f.u); return f

def lever(c,p,base,top,knob="black",r=.007):
    base,top=np.asarray(base,float),np.asarray(top,float); c.cyl(p,base,top,r,"metal",8); c.pillow(p,top,(.021,.026,.021),knob,e=(.9,.9)); c.lathe(p,base-V(0,.01,0),(0,1,0),[(0,.05),(.01,.05),(.02,.036),(.03,.042),(.045,.02),(.055,.012)],"rubber",14)
def extinguisher(c,p,o,h=.34,r=.052,ax=(0,1,0)): o=np.asarray(o,float); a=nz(ax); c.lathe(p,o,a,[(0,r*.8),(.01,r),(h*.80,r),(h*.90,r*.7),(h*.93,r*.35),(h,r*.35),(h,1e-4)],"red",16); c.box(p,o+a*(h+.02),(.02,.02,.045),"dark",bev=.005); c.tube(p,[o+a*(h+.01)+V(.02,0,0),o+a*(h*.7)+V(r+.03,0,.01),o+a*(h*.25)+V(r+.014,0,.01)],.008,"rubber",7); c.decal(p,F(o+a*h*.5+V(0,0,-r-.002),(-1,0,0) if 0 else (1,0,0),(0,1,0)),.05,.07,"solid",1) if 0 else None
def handset(c,p,o,R=None):
    R=np.eye(3) if R is None else R; o=np.asarray(o,float); c.box(p,o,(.022,.085,.016),"dark",R,.008); 
    for sg in (-1,1): c.pillow(p,o+R@V(0,sg*.075,.016),(.026,.024,.022),"dark",R,(.7,.7),12,7)
    c.tube(p,[o+R@V(0,-.09,.0),o+R@V(.03,-.16,.02),o+R@V(.0,-.21,.03),o+R@V(-.04,-.17,.0),o+R@V(-.05,-.10,-.02)],.006,"rubber",7)
def rack(c,p,f,names,w=.21):
    """Radio rack: panels in a frame, one above the other, on frame f (its lower middle)."""
    y=0
    for n in names: _,_,pw,ph=UV[n]; h=w*ph/pw; c.box(p,f.at(0,y+h/2,-.05),(w/2+.008,h/2,.055),"dark",f.R,.005,skip="z"); c.panel(p,f.sub(0,y+h/2,.008),w-.01,n,h-.01); y+=h+.012
    for sg in (-1,1): c.box(p,f.at(sg*(w/2+.014),y/2,-.03),(.006,y/2,.045),"metal",f.R,.002); c.tube(p,[f.at(sg*(w/2-.02),.02,.01),f.at(sg*(w/2-.02),.02,.04),f.at(sg*(w/2-.02),.09,.04),f.at(sg*(w/2-.02),.09,.01)],.005,"metal",6,1)
    return y
def yoke(c,n,base,hub,w=.17):
    """Column with a ram's-horn wheel: part n leans with the column, n+"h" turns on it. Returns the two grips."""
    base,hub=np.asarray(base,float),np.asarray(hub,float); c.part(n,base); c.tube(n,[base,base*.5+hub*.5+V(0,0,-.03),hub-V(0,.02,.05),hub-V(0,0,.03)],.024,"dark",12); c.lathe("body",base-V(0,.01,0),(0,1,0),[(0,.09),(.012,.09),(.02,.07),(.035,.08),(.05,.055),(.065,.06),(.08,.032)],"rubber",18)
    h=c.part(n+"h",hub,(0,0,1)); c.box(h,hub,(.055,.034,.026),"dark",bev=.012); c.box(h,hub+V(0,0,.027),(.032,.018,.004),"metal",bev=.002); o=[]
    for sg in (-1,1):
        c.tube(h,[hub+V(sg*.04,-.005,0),hub+V(sg*.10,-.03,0),hub+V(sg*w,-.02,.0),hub+V(sg*(w+.012),.05,.0),hub+V(sg*(w-.004),.115,-.008)],[.018]*5+[.019]*30,"gripr",10); c.box(h,hub+V(sg*(w-.006),.125,-.006),(.022,.018,.022),"dark",bev=.007); c.cyl(h,hub+V(sg*(w-.006),.14,-.006),hub+V(sg*(w-.006),.150,-.006),.007,"red" if sg<0 else "metal",8); o.append(hub+V(sg*(w+.006),.045,.0))
    return o[1],o[0]
