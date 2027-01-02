# -*- coding: utf-8 -*-
"""Under the armour: the fighting compartments of tanks, howitzers and fighting vehicles, put together from what the machine itself is (inside_spec.py).
<key>.bin/json is what turns with the hull (driver, floor, engine wall, hold), <key>_t what turns with the turret (gun, crew, racks, roof).
   python3 gen_inside.py [key ...]"""
import sys
from types import SimpleNamespace as NS
from cabinkit import *
from cabinlib import _r,_fine
import inside_spec as IS
from PIL import Image
T=IS.table()
# ------------------------------------------------------------------ paints of their own, laid into the empty field of the atlas
def paints():
    """Cream, primer, brass, amber: added once to cabin.png and atlas.json; nothing that is there moves."""
    j=json.load(open(A+"/cabins/atlas.json")); new=dict(cream=(206,196,164),primer=(116,58,44),brass=(190,152,72),mint=(150,168,152),steelo=(86,90,92),paper=(222,214,190),amberl=(255,196,96),shellg=(96,112,74))
    if all(k in j["uv"] for k in new): return
    im=Image.open(A+"/textures/entity/cabin.png").convert("RGBA"); x0,y0=540,280
    for i,(k,col) in enumerate(new.items()):
        r=np.random.default_rng(50+i); g=np.ones((16,16,3))*np.array(col,float)*(1+(r.random((16,16,1))-.5)*(.13 if k!="amberl" else .03)); g=np.repeat(np.repeat(np.floor(g/6)*6,8,0),8,1); x,y=x0+(i%8)*140,y0; im.paste(Image.fromarray(np.clip(g,0,255).astype(np.uint8)).convert("RGBA"),(x,y)); j["uv"][k]=[x,y,128,128]
    im.save(A+"/textures/entity/cabin.png",optimize=True); json.dump(j,open(A+"/cabins/atlas.json","w"),separators=(",",":"))
paints(); UV.update({k:v for k,v in json.load(open(A+"/cabins/atlas.json"))["uv"].items() if k not in UV})
# ------------------------------------------------------------------ holes in what is already there
def carve(c,parts,f,w,h,d0=-.6,d1=.05):
    """Takes everything out of the parts that lies in the shaft w by h round the axis of f, from d0 behind it to d1 before it."""
    pl=[(f.r,-(f.r@f.o)-w/2),(-f.r,(f.r@f.o)-w/2),(f.u,-(f.u@f.o)-h/2),(-f.u,(f.u@f.o)-h/2),(f.n,-(f.n@f.o)-d1),(-f.n,(f.n@f.o)+d0)]
    for p in parts:
        N=[]
        for P4,U,Nn in c.q.get(p,[]):
            q=np.concatenate([P4,U,Nn],1); D=[q[:,:3]@n+d for n,d in pl]
            if any((e>-1e-5).all() for e in D): N.append((P4,U,Nn)); continue
            poly=q; out=[]
            for n,d in pl:
                e=poly[:,:3]@n+d
                if (e<=1e-5).all(): continue
                I,X=[],[]
                for i in range(len(poly)):
                    j=(i+1)%len(poly); a,b,ea,eb=poly[i],poly[j],e[i],e[j]; (X if ea>0 else I).append(a)
                    if (ea>0)!=(eb>0): m=a+(b-a)*(ea/(ea-eb)); I.append(m); X.append(m)
                if len(X)>2: out.append(np.array(X))
                poly=np.array(I)
                if len(poly)<3: break
            if len(poly)<3: N.append((P4,U,Nn)); continue
            for X in out:
                for i in range(1,len(X)-1,2): m=np.stack([X[0],X[i],X[i+1],X[min(i+2,len(X)-1)]]); N.append((m[:,:3],m[:,3:5],m[:,5:8]))
        if p in c.q: c.q[p]=N
def rim(c,p,f,w,h,out=.035,deep=.10,t=.018,mat="rubber"):
    """What sits round a vision block: a raised frame, the dark shaft behind it, thick glass."""
    c.__dict__.setdefault("wins",[]).append([f.at(a*(w/2+.02),b*(h/2+.02),-deep*.6) for a,b in ((-1,1),(1,1),(1,-1),(-1,-1))])
    for sg in (-1,1):
        c.box(p,f.at(sg*(w/2+t/2),0,out/2),(t/2,h/2+t,out/2+.004),mat,f.R,.003); c.box(p,f.at(0,sg*(h/2+t/2),out/2),(w/2,t/2,out/2+.004),mat,f.R,.003)
        c.quad(p,f.at(sg*w/2,h/2,0),f.at(sg*w/2,h/2,-deep),f.at(sg*w/2,-h/2,-deep),f.at(sg*w/2,-h/2,0),"black",out=-f.r*sg); c.quad(p,f.at(-w/2,sg*h/2,0),f.at(w/2,sg*h/2,0),f.at(w/2,sg*h/2,-deep),f.at(-w/2,sg*h/2,-deep),"black",out=-f.u*sg)
    for sx in (-1,1): c.lathe("fine",f.at(sx*(w/2+t/2),h/2+t*.45,out+.002),f.n,[(0,.0045),(.003,.0035),(.0032,1e-4)],"metal",6)
def pane(c,p,f,W,H,w,h,mat,cell=None,dy=0.):
    """A wall W by H on frame f with a window w by h in it."""
    q=lambda x0,y0,x1,y1:c.quad(p,f.at(x0,y1),f.at(x1,y1),f.at(x1,y0),f.at(x0,y0),mat,out=f.n,cell=cell)
    if H/2-dy-h/2>1e-4: q(-W/2,dy+h/2,W/2,H/2)
    if H/2+dy-h/2>1e-4: q(-W/2,-H/2,W/2,dy-h/2)
    if W>w+1e-4: q(-W/2,dy-h/2,-w/2,dy+h/2); q(w/2,dy-h/2,W/2,dy+h/2)
    rim(c,p,f.sub(0,dy),w,h)
# ------------------------------------------------------------------ who is who
S_=lambda t:set(t.split())
RUS=S_("t14 t90m t72b3 t80bvm t64bv t62m t55a terminator bmp2 bmp3 bmd4m t15 btr82 kurganets derivatsia msta koalitsiya akatsiya gvozdika malka sprut raskol prigovor centurion goliaf oplot btr4 obj279 is3 kv1 kv2 t34 t35 isu152")
WW=S_("t34 kv1 kv2 is3 t35 isu152 tiger1 tiger2 panther pz4 maus ferdinand jagdtiger sherman ft17"); GER=S_("tiger1 tiger2 panther pz4 maus ferdinand jagdtiger")
OLD=S_("leopard1 m60a3 chieftain type74 t62m t55a strv103 obj279 t64bv leo2a4 type90 fv4005 m113 marder warrior bmp2 gvozdika akatsiya as90 malka lav25 btr82")
CAPS=S_("t14 malka prigovor goliaf t15 kurganets terminator puma stryker boxer btr4 lynx")          # nobody sits in the turret: the crew is in the hull before screens
CASE=S_("ferdinand isu152 jagdtiger strv103")                                                  # no turret at all
CARO=S_("t90m t72b3 t80bvm t64bv oplot type99a sprut raskol bmp3 bmd4m")                       # rounds lie in a ring under the floor
def params(k):
    q=T[k]; B,P,Vv,I=IS.mesh(k); s=NS(k=k,q=q,B=B,P=P); cg=q["cg"]; s.ru=k in RUS; s.ww=k in WW; s.ger=k in GER; s.old=k in OLD; s.new=not s.ww and not s.old; s.L="_ru" if s.ru else "_en"
    s.fy=B["hull"][0][1]+.07; s.ry=q["hullHi"][1]+cg-.05; s.ty=q["turretHi"][1]+cg-.07; w=q["trackX"]-(B["link"][1][0]+.08 if "link" in B else .32); s.hw=max(.50,w); s.W=max(s.hw,B["hull"][1][0]-.20)
    s.piv=P.get("turret",np.zeros(3)); s.tx,s.tz=float(s.piv[0]),float(s.piv[2]); s.py=max(float(s.piv[1]),s.ry+.03); g=P["gun"]; s.g=g; h=q["turretHi"]; l=q["turretLo"]; hx=(h[0]-l[0])/2; s.tw=hx-max(.07,min(.32,hx*.2)); s.rr=max(.40,min(s.hw-.03,s.tw+.05,1.08))
    bz=(B["turret"][0][2],B["turret"][1][2]) if "turret" in B else (l[2],h[2]); s.tf=min(max(g[2]+.06,bz[0]+.12),s.tz-.42*s.rr) if k not in CASE else max(g[2]+.06,l[2]+.10); s.tb=max(min(h[2],bz[1])-.32*min(1.,s.rr),s.tz+s.rr*.55); s.cal=float(np.clip(B["barrel"][1][0]/.16 if "barrel" in B else 1,.32,1.35)); s.cal=1.1 if k=="maus" else s.cal; s.sd=1. if q["eye"][0]>=s.tx else -1.
    s.wall="cream" if s.ger else "white"; s.low="primer" if s.ger or k in("ft17",) else "olive" if s.ww else "turq" if s.ru and q["ifv"] else "mint" if q["ifv"] and k in("m2a3","m113","stryker","lav25") else "grey" if not s.ru else "greym"; s.gear="steelo" if not s.ww else "greym"
    s.cell=q["arty"] or q["ifv"] or k in("merkava4",) ; hh=B.get("hullhatch"); s.dx=float((hh[0]+hh[1])[0]/2) if hh else 0.; s.dz=float((hh[0]+hh[1])[2]/2) if hh else float(q["hullLo"][2]*.55)
    if s.dz>s.tz-s.rr-.15 and not s.cell: s.dz=s.tz-s.rr-.45
    if q["ifv"] and hh is None: s.dx=-.55
    s.dx=float(np.clip(s.dx,-s.hw+.36,s.hw-.36)) if s.hw>.42 else 0.
    return s
def cables(c,p,a,b,n=3,r=.007,seed=0,sag=.03):
    a,b=np.asarray(a,float),np.asarray(b,float); g=np.random.default_rng(seed+int(abs(a[2]*100)))
    for k in range(min(3,n)): o=V(0,(k-1)*r*2.4,0); q=(a+b)/2+o-V(0,g.uniform(.2,1)*sag*.6,0); c.tube(p,[a+o,q,b+o],r,("rubber","dark","orange")[k] if n>3 else ("rubber","dark","rubber")[k],5,2)
    for t in (.2,.5,.8): q=a+(b-a)*t; c.box(p,q-V(0,sag*.3*(1-abs(t-.5)*2),0),(.012,r*4.2,.010),"metal",bev=0.)
def rackf(c,p,f,names,w=.21):
    """A wireless rack: flat fronts in a frame."""
    y=0
    for n in names: _,_,pw,ph=UV[n]; h=w*ph/pw; c.box(p,f.at(0,y+h/2,-.05),(w/2+.008,h/2,.055),"dark",f.R,.005,skip="z"); c.decal(p,f.sub(0,y+h/2,.0062),w-.008,h-.008,n,2); y+=h+.012
    for sg in (-1,1): handle(c,p,F(f.at(sg*(w/2-.022),y/2,.006),f.u,-f.r),.09,.03)
    return y
def light(c,p,f,r=.042,col=(255,236,196)): c.lathe(p,f.o,f.n,[(-.02,r*1.7),(.004,r*1.7),(.014,r*1.45),(.014,r*1.15),(.004,r*1.05)],"greym",14); c.lamps.append(dict(kind="on",c=_r(f.at(0,0,.008)),u=_r(f.r*r),v=_r(f.u*r),col=list(col)))
def nut(c,f,n=6,r=.007): c.lathe("fine",f.o,f.n,[(0,r),(.004,r*.9),(.0042,1e-4)],"metal",n)
def shell(c,p,o,ax,L,r,nose="black",case="brass",n=9):
    """A round: rim, case, shoulder, head."""
    c.lathe(p,o,ax,[(0,1e-4),(0,r*1.06),(L*.02,r*1.06),(L*.022,r),(L*.60,r*.97),(L*.64,r*.84)],case,n); c.lathe(p,np.asarray(o,float)+nz(ax)*L*.64,ax,[(0,r*.82),(L*.17,r*.82),(L*.30,r*.40),(L*.36,1e-4)],nose,n)
def crate(c,p,o,h,mat,f=None,lid=True):
    """An apparatus box: feet, a lid line, two catches."""
    c.box(p,o,h,mat,None,.008)
    if lid: c.box(p,(o[0],o[1]+h[1]*.45,o[2]),(h[0]+.003,.004,h[2]+.003),"dark",bev=.001)
def seat_t(c,p,E,floor,mat="leather",yaw=0.,post=True):
    """A crew seat on a post: cushion, back, no more than there is room for. yaw: to the left, degrees."""
    M=rot((0,1,0),yaw); o=V(*E); at=lambda x,y,z:o+M@V(x,y,z); cu=min(CUSH-.03,E[1]-floor-.075)
    c.pillow(p,at(0,-cu-.04,-.05),(.205,.045,.20),mat,M,(.35,.5)); c.box(p,at(0,-cu-.093,-.04),(.20,.012,.19),"dark",M,.006); c.pillow(p,at(0,-.50,.155),(.19,.20,.042),mat,M@rot((1,0,0),7),(.35,.45)); c.box(p,at(0,-.50,.205),(.18,.19,.010),"dark",M@rot((1,0,0),7),.006)
    for sg in (-1,1): c.cyl(p,at(sg*.13,-cu-.08,.12),at(sg*.13,-.42,.215),.013,"metal",7)
    if post and E[1]-cu-.10>floor+.03: c.cyl(p,at(0,-cu-.10,-.02),(at(0,0,-.02)[0],floor,at(0,0,-.02)[2]),.034,"metal",10); c.lathe(p,(at(0,0,-.02)[0],floor,at(0,0,-.02)[2]),(0,1,0),[(0,.095),(.012,.095),(.02,.05)],"dark",12)
def handle(c,p,f,w=.10,out=.035,mat="metal"): c.tube(p,[f.at(-w/2,0,0),f.at(-w/2,0,out),f.at(w/2,0,out),f.at(w/2,0,0)],.006,mat,6,1)
def hatch(c,p,o,r,mat="white"):
    """The underside of a closed lid: padding, spring, handle, hinge."""
    o=np.asarray(o,float); c.lathe(p,o,(0,-1,0),[(-.01,r*1.10),(.018,r*1.10),(.022,r),(.010,r*.97),(.012,r*.80)],"dark",24); c.lathe(p,o-V(0,.010,0),(0,-1,0),[(0,r*.82),(.022,r*.78),(.026,r*.60),(.026,1e-4)],"leather",18); f=F(o-V(0,.036,0),(1,0,0),(0,0,-1)); f.n=V(0,-1,0); handle(c,p,f.sub(r*.35,0),.13,.045); c.cyl(p,o+V(-r*.55,-.03,r*.98),o+V(r*.55,-.03,r*.98),.020,"metal",9); c.tube(p,[o+V(-r*.2,-.03,r*.98),o+V(-r*.2,-.06,r*.6),o+V(-r*.15,-.04,r*.2)],.008,"metal",6)
def cupola(c,s,x,z,y,mat,r=.30,n=8,high=.26):
    """The commander's ring of glass: a low drum on the roof, a window in every side of it, the lid on top. Returns the height of the windows."""
    for i in range(n):
        a=2*math.pi*(i+.5)/n; d=V(math.sin(a),0,-math.cos(a)); f=F(V(x,y+high/2,z)+d*r,(math.cos(a),0,math.sin(a))); W=2*r*math.tan(math.pi/n); pane(c,"body",f,W+.002,high,W*.70,.088,mat,cell=.3,dy=.078-high/2)
    c.lathe("body",(x,y-.004,z),(0,1,0),[(0,r*1.30),(-.022,r*1.28),(-.024,r*1.06),(.0,r*1.05)],"dark",24); c.lathe("body",(x,y+high+.030,z),(0,-1,0),[(0,1e-4),(0,r*.80),(.004,r*.84)],"leather",18); c.lathe("body",(x,y+high,z),(0,1,0),[(-.004,r*1.12),(.001,r*1.12),(.001,r*.93),(.030,r*.84)],"dark",24); f=F((x,y+high+.026,z+r*.62),(1,0,0),(0,0,-1)); f.n=V(0,-1,0); handle(c,"body",f,.12,.03); return y+.078
# ------------------------------------------------------------------ the hull
def slab(c,p,x0,x1,z0,z1,y,mat,up,cell=.24):
    if x1-x0>1e-3 and z1-z0>1e-3: c.quad(p,(x0,y,z0),(x1,y,z0),(x1,y,z1),(x0,y,z1),mat,out=(0,up,0),cell=cell)
def wall(c,p,a,b,y0,y1,mat,out,cell=.24):
    """Upright, from a to b on the plan."""
    c.quad(p,(a[0],y1,a[1]),(b[0],y1,b[1]),(b[0],y0,b[1]),(a[0],y0,a[1]),mat,out=(out[0],0,out[1]),cell=cell)
def holed(c,p,x0,x1,z0,z1,cx,cz,r,y,mat,up,n=40):
    """A plate with a round hole."""
    t=np.unique(np.concatenate([np.linspace(0,2*math.pi,n+1)[:-1]]+[[math.atan2(X-cx,-(Z-cz))%(2*math.pi)] for X in (x0,x1) for Z in (z0,z1)])); O=[]
    for a in t:
        d=V(math.sin(a),0,-math.cos(a)); k=min([ (x1-cx)/d[0] if d[0]>1e-9 else (x0-cx)/d[0] if d[0]<-1e-9 else 1e9,(z1-cz)/d[2] if d[2]>1e-9 else (z0-cz)/d[2] if d[2]<-1e-9 else 1e9]); O.append((V(cx,y,cz)+d*max(r,k),V(cx,y,cz)+d*r))
    for i in range(len(O)):
        (a,b),(e,f)=O[i],O[(i+1)%len(O)]
        if np.linalg.norm(a-b)+np.linalg.norm(e-f)>1e-3: c.quad(p,a,e,f,b,mat,out=(0,up,0),cell=.4)
def driver(c,s,x0,x1,zb):
    """The place of the one who steers, in a box from x0 to x1, closed behind at zb (None: open into the fighting compartment). Returns his eyes."""
    k=s.k; p="body"; E=V(s.dx,s.ry-.180,s.dz); bz=E[2]-.40; z0=max(s.B["hull"][0][2]+.30,bz-.95); m=s.wall; low=s.low; yb=s.ry-.325; s.E=E; fy=s.fy
    a=[(x0,bz+.30),(max(x0,s.dx-.56),bz+.30),(max(x0+.001,s.dx-.24),bz),(min(x1-.001,s.dx+.24),bz),(min(x1,s.dx+.56),bz+.30),(x1,bz+.30)]; ym=s.ry-.1625; H=.325
    for i in range(5):                                      # the brow: three windows before him, blind plates beside
        A0,B0=V(a[i][0],ym,a[i][1]),V(a[i+1][0],ym,a[i+1][1]); W=np.linalg.norm(B0-A0)
        if W<.02: continue
        f=F((A0+B0)/2,nz(B0-A0)); (pane(c,p,f,W,H,.31 if i==2 else min(.24,W*.62),.125 if i==2 else .105,m,cell=.3,dy=-.012) if 1<=i<=3 and W>.18 else c.quad(p,f.at(-W/2,H/2),f.at(W/2,H/2),f.at(W/2,-H/2),f.at(-W/2,-H/2),m,out=f.n))
        g0,g1=V(a[i][0],yb,a[i][1]),V(a[i+1][0],yb,a[i+1][1]); c.quad(p,g0,g1,(a[i+1][0],fy+.36,z0),(a[i][0],fy+.36,z0),m,out=(0,-.3,1),cell=.24)
        if i in(0,1): c.quad(p,(a[i][0],s.ry,a[i][1]),(a[i+1][0],s.ry,a[i+1][1]),(a[i+1][0],s.ry,bz+.301),(a[i][0],s.ry,bz+.301),m,out=(0,-1,0))
        if i in(3,4): c.quad(p,(a[i][0],s.ry,a[i][1]),(a[i+1][0],s.ry,a[i+1][1]),(a[i+1][0],s.ry,bz+.301),(a[i][0],s.ry,bz+.301),m,out=(0,-1,0))
    slab(c,p,a[2][0],a[3][0],bz,bz+.301,s.ry,m,-1); c.quad(p,(x0,fy+.36,z0),(x1,fy+.36,z0),(x1,fy,z0+.30),(x0,fy,z0+.30),low,out=(0,.4,1),cell=.24)
    hatch(c,p,(E[0],s.ry-.002,E[2]+.02),.25,m); light(c,p,(lambda g:(setattr(g,"n",V(0,-1,0)),g)[1])(F((min(x1-.12,E[0]+.42),s.ry-.004,E[2]+.10),(1,0,0),(0,0,-1))))
    # what he drives with
    bk=-22; f=tilted((E[0],yb-.155,bz+.095),bk); W=min(.62,(min(x1-E[0],E[0]-x0)-.02)*2); c.box(p,f.at(0,0,-.03),(W/2,.135,.03),"dark" if s.new else "greym" if not s.ww else low,f.R,.008); r=.043
    if s.new:
        c.mfd(p,f.sub(0,.012,.004),.20,"txt",.20); c.gauge(p,f.sub(-.165,.055,.001),r,"kmh"); c.gauge(p,f.sub(-.165,-.050,.001),r,"trpm"); c.gauge(p,f.sub(.165,.055,.001),r,"fuel"); c.gauge(p,f.sub(.165,-.050,.001),r,"temp")
        if W>.60: c.panel(p,f.sub(-.262,0,.001),.088,"lights"+s.L,.20); c.panel(p,f.sub(.262,0,.001),.088,"elec"+s.L,.20)
    else:
        c.gauge(p,f.sub(-.085,.045,.001),.058,"kmh"); c.gauge(p,f.sub(.085,.045,.001),.058,"trpm")
        for i,n in enumerate(("temp","oil","fuel","volt")): c.gauge(p,f.sub(-.12+i*.08,-.075,.001),.032,n)
        if W>.60: c.panel(p,f.sub(-.245,0,.001),.115,"lights"+s.L,.20); c.panel(p,f.sub(.245,0,.001),.115,"elec"+s.L,.20)
    seat_t(c,p,E,fy,"leather" if not s.ww else "tanseat",post=False); cu=min(CUSH-.03,E[1]-fy-.075); c.box(p,(E[0],fy+max(.02,(E[1]-cu-.10-fy)/2),E[2]-.04),(.17,max(.02,(E[1]-cu-.10-fy)/2),.16),"dark",bev=.01)
    hy=min(.42,E[1]-fy-.23); o=V(E[0],E[1]-hy,E[2]-.25); rh=lh=None
    if k in("t34","kv1","kv2","is3","t35","isu152","t55a","t62m","t64bv","t80bvm","t72b3","ft17","sherman","m113","gvozdika","akatsiya","msta","malka","bmp2") and k not in("bmp2",):     # two levers
        for sg,n in ((-1,"tlev_l"),(1,"tlev_r")): q=V(E[0]+sg*.20,fy+.05,E[2]-.42); g=V(E[0]+sg*.19,E[1]-hy-.02,E[2]-.29); c.part(n,q); c.cyl(n,q,g,.012,"metal",8); c.cyl(n,g-V(0,.06,0),g+V(0,.05,0),.017,"gripr",10,bev=.004); c.lathe(p,q-V(0,.04,0),(0,1,0),[(0,.05),(.02,.045),(.045,.02)],"rubber",12)
        rh,lh=("tlev_r",V(E[0]+.19,E[1]-hy-.02,E[2]-.29)),("tlev_l",V(E[0]-.19,E[1]-hy-.02,E[2]-.29))
    elif s.ger or s.q["wheeled"]: ax=nz(V(0,.62,.78)); at=wheel(c,"swheel",o-V(0,.0,.02),ax,.165); c.cyl(p,o-ax*.04,(o[0],fy+.12,o[2]-.34),.020,"dark",9); rh,lh=("swheel",at(20)),("swheel",at(160))
    else: b=V(E[0],max(fy+.07,o[1]-.16),o[2]-.20); r1,l1=yoke(c,"yoke_l",b,o,.15); c.cyl(p,b,(b[0],fy+.02,b[2]-.06),.026,"dark",9); rh,lh=("yoke_lh",r1),("yoke_lh",l1)
    pedals(c,E[0],fy+.0,max(z0+.34,E[2]-.98),gap=.10,w=.05); crew(c,E,"tank",rh,lh,scale=.76)
    side=1 if x1-E[0]>E[0]-x0 else -1; xs=(x1 if side>0 else x0)
    # to his sides: tanks and rounds, panels, the gear lever
    lever(c,p,(E[0]+side*.29,fy+.30,E[2]-.18),(E[0]+side*.29,fy+.52,E[2]-.20)); c.box(p,(E[0]+side*.30,fy+.14,E[2]-.10),(.05,.15,.20),low,bev=.012)
    for sg in (-1,1):
        rm=(x1-E[0]-.36) if sg>0 else (E[0]-.36-x0)
        if rm<.12: 
            X=x1-.012 if sg>0 else x0+.012; f=F((X,E[1]-.36,E[2]-.12),(0,0,sg),(0,1,0)); c.panel(p,f,.20,"cb"+s.L); cables(c,p,(X-sg*.01,E[1]-.55,E[2]-.6),(X-sg*.01,E[1]-.55,E[2]+.25),3,.007,5); continue
        w=min(rm,.62); X=E[0]+sg*(.36+w/2); hgt=min(.62,(s.ry-fy)*.62); L0=E[2]-.62; L1=E[2]+.30
        if s.ru and sg<0 or s.ger and sg<0 or not s.ru and sg>0 and not s.cell:       # a tank for fuel, ribbed, with its filler and pipe
            c.box(p,(X,fy+hgt/2+.02,(L0+L1)/2),(w/2,hgt/2,(L1-L0)/2),low,bev=.03)
            for i in range(4): c.box(p,(X,fy+hgt/2+.02,L0+.12+i*(L1-L0-.24)/3),(w/2+.006,hgt/2+.006,.012),low,bev=.004)
            c.cyl(p,(X,fy+hgt+.02,E[2]-.2),(X,fy+hgt+.07,E[2]-.2),.05,"metal",14,bev=.008); c.tube(p,[(X,fy+hgt+.06,E[2]-.2),(X,fy+hgt+.12,E[2]-.05),(X,fy+hgt*.8,E[2]+.33)],.014,"metal",7)
        elif not s.cell:                                                              # a rack of rounds, their bases towards him
            nr=.052*min(1,s.cal)+.012; cols=max(1,int(w/(2*nr+.012))); rows=max(1,int(hgt/(2*nr+.012))); st=2*nr+.012
            c.box(p,(X,fy+hgt/2+.02,L0+.20),(w/2,hgt/2+.02,.012),"dark",bev=.004)
            for i in range(cols):
                for j in range(rows): shell(c,p,V(X+(i-(cols-1)/2)*st,fy+.05+nr+j*st,L0+.52),(0,0,-1),.5,nr,"black" if (i+j)%2 else "olive","brass" if s.ww or s.old else "steelo",8)
            for i in range(cols+1): c.box(p,(X+(i-cols/2)*st,fy+hgt/2+.02,L0+.42),(.004,hgt/2,.05),"metal",bev=.001)
        else: crate(c,p,(X,fy+.22,E[2]-.05),(w/2,.20,.30),low); c.box(p,(X,fy+.52,E[2]-.05),(w/2*.8,.07,.22),"dark",bev=.01); c.panel(p,F((X,fy+.595,E[2]-.05),(1,0,0),(0,0,-1)),min(.20,w*.8),"cb"+s.L)
    extinguisher(c,p,(E[0]+side*.33,fy+.02,E[2]+.32),.30,.045)
    if zb is not None: wall(c,p,(x0,zb),(x1,zb),fy,s.ry,m,(0,-1)); c.box(p,((x0+x1)/2,fy+.55,zb-.012),((x1-x0)*.32,.36,.012),low,bev=.01); handle(c,p,F(((x0+x1)/2+(x1-x0)*.2,fy+.6,zb-.024),(-1,0,0)),.12)
    return E,z0,bz
def dome(c,p,x,y,z): g=F((x,y-.004,z),(1,0,0),(0,0,-1)); g.n=V(0,-1,0); light(c,p,g)
def floor_and_walls(c,s,z0,z1,hole,rear=True,open_front=True):
    """The hull from z0 to z1: floor, sides (over the tracks wider if there is a hold), roof with the hole of the turret ring."""
    p="body"; hw,W=s.hw,s.W; wide=s.cell and W>hw+.12; ys=s.fy+.56; m,low=s.wall,s.low; ry=s.ry
    c.quad(p,(-hw,s.fy,z0),(hw,s.fy,z0),(hw,s.fy,z1),(-hw,s.fy,z1),"floor",out=(0,1,0),cell=.24)
    for sg in (-1,1):
        if wide: wall(c,p,(sg*hw,z0),(sg*hw,z1),s.fy,ys,low,(-sg,0)); c.quad(p,(sg*hw,ys,z0),(sg*W,ys,z0),(sg*W,ys,z1),(sg*hw,ys,z1),"greym",out=(0,1,0),cell=.24); wall(c,p,(sg*W,z0),(sg*W,z1),ys,ry,m,(-sg,0))
        else: y=s.fy+(ry-s.fy)*.45; wall(c,p,(sg*hw,z0),(sg*hw,z1),s.fy,y,low,(-sg,0)); wall(c,p,(sg*hw,z0),(sg*hw,z1),y,ry,m,(-sg,0)); c.box(p,(sg*(hw-.004),y,(z0+z1)/2),(.006,.010,(z1-z0)/2),"dark",bev=.002)
    X=W if wide else hw
    if hole is None: slab(c,p,-X,X,z0,z1,ry,m,-1)
    else:
        cx,cz,r=hole; a,b=max(z0,cz-r-.06),min(z1,cz+r+.06); slab(c,p,-X,X,z0,a,ry,m,-1); slab(c,p,-X,X,b,z1,ry,m,-1); holed(c,p,-X,X,a,b,cx,cz,r,ry,m,-1)
    if not wide:
        for sg in (-1,1):
            a,b=z0+.10,z1-.10; y=s.fy+(ry-s.fy)*.45; f=F((sg*(hw-.008),(y+ry)/2-.02,(a+b)/2),(0,0,sg)); gear(c,s,f,b-a,min(.34,(ry-y)*.74),51+sg,sparse=.35)
    if wide and not open_front: wall(c,p,(-hw,z0),(hw,z0),s.fy,ys,low,(0,1)); wall(c,p,(-W,z0),(W,z0),ys,ry,m,(0,1))
    elif not open_front: wall(c,p,(-hw,z0),(hw,z0),s.fy,ry,m,(0,1))
    if rear: wall(c,p,(-hw,z1),(hw,z1),s.fy,ry,"greym" if not s.ww else low,(0,-1)); wide and wall(c,p,(-W,z1),(W,z1),ys,ry,m,(0,-1))
    return X
def engine_wall(c,s,z):
    """The bulkhead before the engine: a bolted hatch, filters, bottles, pipes."""
    p="body"; f=F((0,(s.fy+s.ry)/2,z-.004),(-1,0,0)); w=min(.95,s.hw*1.2); c.box(p,f.at(0,0,.006),(w/2,(s.ry-s.fy)*.36,.008),"grey" if not s.ww else s.low,f.R,.006)
    for i in range(8): a=-1+2*(i%4)/3; nut(c,f.sub(a*w*.46,(s.ry-s.fy)*.33*(1 if i<4 else -1),.015))
    for sg in (-1,1): extinguisher(c,p,(sg*(s.hw-.10),s.fy+.10,z-.09),.42,.055)
    c.tube(p,[(-s.hw+.05,s.ry-.10,z-.05),(-.2,s.ry-.12,z-.06),(.3,s.ry-.09,z-.05),(s.hw-.05,s.ry-.13,z-.05)],.018,"metal",8); c.tube(p,[(-s.hw+.05,s.ry-.16,z-.05),(.0,s.ry-.17,z-.05),(s.hw-.05,s.ry-.19,z-.05)],.010,"orange" if s.new else "dark",7)
def stern(c,s,z,squad):
    """The way out behind: two leaves or a ramp with a window in each, handles, a lamp. Where a squad gets out they are parts of their own and swing on their hinges."""
    p="body"; W=min(s.hw,.92); y0,y1=s.fy+.06,s.ry-.10; w=W-.06
    if squad:
        H=y1-y0; v=w+.012
        for sg,n in ((-1,"stern_l"),(1,"stern_r")):
            c.part(n,(sg*(w+.012),(y0+y1)/2,z-.004),(0,1,0)); f=F((sg*v/2,(y0+y1)/2,z-.012),(-1,0,0)); pane(c,n,f,v,H,.20,.10,"greym" if s.new else s.low,cell=.24,dy=H*.27); c.box(n,f.at(0,-H*.18,.012),(w*.36,H*.20,.012),s.low,f.R,.01); handle(c,n,f.sub(-sg*(w*.36),0,.0),.16,.05,"red"); c.cyl(n,(sg*(w-.02),y0+.10,z-.034),(sg*(w-.02),y1-.06,z-.034),.016,"metal",9)
            c.box(p,(sg*(w+.030),(y0+y1)/2,z-.018),(.018,H/2+.02,.018),"rubber",bev=.006)
            sg>0 and c.box(n,(.004,(y0+y1)/2,z-.026),(.016,H/2-.01,.008),"rubber",bev=.003)
        c.box(p,(0,y1+.012,z-.018),(w+.048,.014,.018),"rubber",bev=.006); c.box(p,(0,y0-.012,z-.018),(w+.048,.014,.018),"metal",bev=.004); dome(c,p,0,s.ry,z-.42); return
    for sg in (-1,1):
        f=F((sg*(w/2+.01),(y0+y1)/2,z-.012),(-1,0,0)); H=y1-y0; carve(c,[p],F(f.at(0,H*.27),(-1,0,0)),.20,.10,-.4,.1); pane(c,p,f,w-.02,H,.20,.10,"greym" if s.new else s.low,cell=.24,dy=H*.27); c.box(p,f.at(0,-H*.18,.012),(w*.36,H*.20,.012),s.low,f.R,.01); handle(c,p,f.sub(-sg*(w*.36),0,.0),.16,.05,"red"); c.cyl(p,f.at(sg*(w*.47),-H*.4,.02),f.at(sg*(w*.47),H*.42,.02),.016,"metal",9)
    dome(c,p,0,s.ry,z-.42)
def hold(c,s,z0,z1,squad):
    """Benches along both sides, the men face each other; between them the floor."""
    p="body"; n=[(squad+1)//2,squad//2]; W=s.W if s.W>s.hw+.12 else s.hw; ys=s.fy+.56; top=min(s.ry-.18,s.fy+1.22)
    for i,sg in enumerate((-1,1)):
        if not n[i]: continue
        st=min(.56,(z1-z0-.10)/n[i])
        for j in range(n[i]):
            E=V(sg*(min(W-.17,s.hw+.10)-.13),top,z0+.05+st*(j+.5)); seat_t(c,p,E,s.fy,"fabric" if s.ru else "tanseat",yaw=90*sg,post=False); crew(c,E,"tank",yaw=math.pi/2*sg,scale=.74)
            c.strap(p,[E+V(sg*.13,-.12,-.09),E+V(sg*.10,-.55,-.07)],.03,"strap",side=(0,0,1),out=(-sg,0,0)); c.strap(p,[E+V(sg*.13,-.12,.09),E+V(sg*.10,-.55,.07)],.03,"strap",side=(0,0,1),out=(-sg,0,0))
        for q in (.28,.74):                                   # a look out over the heads
            g=F((sg*W,s.ry-.105,z0+(z1-z0)*q),(0,0,sg)); carve(c,[p],g,.22,.085,-.3,.1); rim(c,p,g,.22,.085)
        cables(c,p,(sg*(W-.02),s.ry-.22,z0),(sg*(W-.02),s.ry-.22,z1),3,.007,7+i)
        c.box(p,(sg*(s.hw-.02),s.fy+.20,(z0+z1)/2),(.02,.16,(z1-z0)/2-.05),s.low,bev=.006)
    for j in range(2): crate(c,p,(0,s.fy+.09,z0+.35+j*.55),(.16,.085,.24),"olive" if s.ru else "oliver")
def front(c,s,seats,z1,pages=None):
    """A straight brow over the whole width with a window for everybody and a wall of screens below it: the capsule. seats: x of each; returns their eyes."""
    p="body"; X=s.hw; Ez=s.dz; bz=Ez-.62; z0=max(s.B["hull"][0][2]+.30,bz-.70); yb=s.ry-.325; ym=s.ry-.1625; m=s.wall; n=len(seats); e=[-X]+[(a+b)/2 for a,b in zip(seats[:-1],seats[1:])]+[X]; R=[]; wall(c,p,(-X,bz),(-X,z1),s.fy,s.ry,m,(1,0)); wall(c,p,(X,bz),(X,z1),s.fy,s.ry,m,(-1,0)); c.quad(p,(-X,s.fy+.3,z0),(-X,yb,bz),(-X,s.fy,bz),(-X,s.fy,z0),m,out=(1,0,0),cell=.24); c.quad(p,(X,s.fy+.3,z0),(X,yb,bz),(X,s.fy,bz),(X,s.fy,z0),m,out=(-1,0,0),cell=.24)
    slab(c,p,-X,X,bz,z1,s.ry,m,-1); c.quad(p,(-X,s.fy,z0),(X,s.fy,z0),(X,s.fy,z1),(-X,s.fy,z1),"floor",out=(0,1,0),cell=.24); c.quad(p,(-X,yb,bz),(X,yb,bz),(X,s.fy+.3,z0),(-X,s.fy+.3,z0),m,out=(0,-.3,1),cell=.24); wall(c,p,(-X,z0),(X,z0),s.fy,s.fy+.3,s.low,(0,1)); wall(c,p,(-X,z1),(X,z1),s.fy,s.ry,"quilt" if s.new else m,(0,-1))
    pages=pages or [("txt","eng"),("cam","sto"),("map","cam")]
    for i,x in enumerate(seats):
        x0,x1=e[i],e[i+1]; f=F(((x0+x1)/2,ym,bz)); w=min(.66,(x1-x0)*.70); 
        c.quad(p,(x0,s.ry,bz),(x0+(x1-x0)/2-(x1-x0)/2+1e-6,s.ry,bz),(x0,yb,bz),(x0,yb,bz),m,out=(0,0,1)); g=F((x,ym,bz)); a0,a1=x-w/2,x+w/2
        for u0,u1 in ((x0,a0),(a1,x1)): u1-u0>1e-3 and c.quad(p,(u0,s.ry,bz),(u1,s.ry,bz),(u1,yb,bz),(u0,yb,bz),m,out=(0,0,1),cell=.3)
        pane(c,p,g,w,.325,w-.05,.130,m,cell=.3,dy=-.012)
        E=V(x,s.ry-.185,Ez); R.append(E); d=tilted((x,yb-.19,bz+.115),-16); W=min(.60,x1-x0-.04); c.box(p,d.at(0,0,-.03),(W/2,.175,.03),"dark",d.R,.01); sc=min(.27,W*.46)
        c.mfd(p,d.sub(-W*.245,.03,.004),sc,pages[i%3][0],.24); c.mfd(p,d.sub(W*.245,.03,.004),sc,pages[i%3][1],.24)
        for j,nm in enumerate(("arms","cdu","lights") if i else ("lights","elec","fuel")): c.panel(p,d.sub((j-1)*W*.32,-.128,.001),W*.30,nm+s.L,.075)
        fl=max(s.fy,E[1]-1.13); seat_t(c,p,E,s.fy,"leather",post=False); cu=min(CUSH-.03,E[1]-s.fy-.075); hh=max(.02,(E[1]-cu-.10-s.fy)/2); c.box(p,(x,s.fy+hh,Ez-.04),(.17,hh,.16),"dark",bev=.01)
        o=V(x,E[1]-.50,Ez-.40)
        if i==0: b=o+V(0,-.16,-.16); r1,l1=yoke(c,"yoke_l",b,o,.14); c.cyl(p,b,(b[0],s.fy+.1,b[2]-.05),.024,"dark",9); crew(c,E,"tank",("yoke_lh",r1),("yoke_lh",l1),scale=.76); pedals(c,x,s.fy,z0+.36,gap=.10,w=.05)
        else:
            c.box(p,o+V(0,-.10,-.06),(.11,.05,.07),"dark",bev=.012); H=[]
            for sg in (-1,1): grip(c,p,o+V(sg*.125,-.02,-.02),(0,1,-.12)); c.cyl(p,o+V(sg*.09,-.10,-.05),o+V(sg*.125,-.09,-.02),.014,"metal",8); H.append((p,o+V(sg*.125,-.02,-.02)))
            c.cyl(p,o+V(0,-.14,-.06),(x,s.fy+.05,o[2]-.12),.026,"dark",9); crew(c,E,"tank",H[1],H[0],scale=.76)
        hatch(c,p,(x,s.ry-.002,Ez+.02),.24,m); i<n-1 and c.box(p,(e[i+1],s.fy+.32,Ez-.1),(.05,.22,.30),"dark",bev=.012)
    dome(c,p,e[1],s.ry,Ez-.30); n>2 and dome(c,p,e[2],s.ry,Ez-.30); dome(c,p,e[1],s.ry,Ez+.45)
    for sg in (-1,1): cables(c,p,(sg*(X-.015),s.ry-.12,bz+.05),(sg*(X-.015),s.ry-.12,z1-.05),4,.007,11); extinguisher(c,p,(sg*(X-.09),s.fy+.02,z1-.12),.34,.05)
    for sg in (-1,1): gear(c,s,F((sg*(X-.004),(s.fy+s.ry)/2-.04,(bz+z1)/2+.10),(0,0,sg)),z1-bz-.30,min(.50,(s.ry-s.fy)*.45),71+sg)
    f=F((0,(s.fy+s.ry)/2+.02,z1-.004),(-1,0,0)); rackf(c,p,f.sub(-X*.55,-.22,.06),("radio"+s.L,"cb"+s.L),.22); rackf(c,p,f.sub(X*.55,-.22,.06),("radio"+s.L,"elec"+s.L),.22); c.box(p,f.at(0,-.05,.012),(.30,(s.ry-s.fy)*.38,.012),"dark",f.R,.01); handle(c,p,f.sub(.2,0,.024),.16,.04)
    return R
# ------------------------------------------------------------------ the gun
def cannon(c,s,bx=0.,twin=False):
    """Cradle, guard, breech with its sliding block, the machine gun beside it. Everything in the frame of the laid gun; m: size against the 125 mm."""
    g=s.g+V(bx,0,0); m=s.cal**.8; at=lambda x,y,z:g+V(x*m,y*m,z*m); G,B,W="gun"+s.nr,"breech"+s.nr,"wedge"+s.nr; mt="steelo" if s.new else "greym" if not s.ww else "olive" if not s.ger else "grey"
    for n in (G,B): c.part(n,s.g)
    c.part(W,s.g); c.part("wedge_to",(0,-.235*m,0)); s.m=m
    c.cyl(G,at(-.30,0,-.02),at(.30,0,-.02),.235*m,mt,20,bev=.01); c.box(G,at(0,0,.18),(.165*m,.165*m,.20*m),mt,bev=.012*m,skip="z")
    for sg in (-1,1): c.cyl(G,at(sg*.105,.20,-.05),at(sg*.105,.20,.60),.046*m,"metal",12,bev=.006); c.cyl(G,at(sg*.105,.20,.60),at(sg*.105,.20,.66),.030*m,"metal",10)
    c.cyl(G,at(0,-.215,-.05),at(0,-.215,.52),.055*m,mt,12,bev=.006); c.box(G,at(0,-.215,.55),(.075*m,.05*m,.035*m),"dark",bev=.006)
    L=1.20
    for sg in (-1,1):                                         # the guard: whoever leans here loses an arm
        c.box(G,at(sg*.275,-.04,.30+L/2-.15),(.010*m,.115*m,L/2*m),"white" if not s.ww else mt,bev=.004); c.box(G,at(sg*.275,.08,.30+L/2-.15),(.016*m,.012*m,L/2*m),"yellow" if s.new else mt,bev=.003); c.box(G,at(sg*.235,-.10,.12),(.05*m,.03*m,.10*m),mt,bev=.004)
        for q in (.45,.75,1.05): c.quad(G,at(sg*.263,.045,q),at(sg*.263,.045,q+.12),at(sg*.263,-.11,q+.12),at(sg*.263,-.11,q),"dark",out=(-sg,0,0),cell=.4)
        w=F(at(sg*.2865,-.04,.30+L/2-.15),(0,0,-sg)); c.decal(G,w.sub(0,-.080*m),L*.94*m,.045*m,"hazard",3) if s.new else None; c.decal(G,w.sub(-.22*m,.02*m),.17*m,.085*m,"plate",1)
        for q in (-.42,.02,.44): c.box(G,w.at(q*m,.0,.004),(.007*m,.105*m,.005),"greym",w.R,.002)
    c.box(G,at(0,-.165,.30+L-.16),(.28*m,.012*m,.02*m),"white" if not s.ww else mt,bev=.003); c.pillow(G,at(0,-.04,.30+L-.12),(.245*m,.10*m,.022*m),"leather",e=(.3,.3),n=12,m=5)
    # what runs back
    c.cyl(B,at(0,0,.05),at(0,0,.36),.125*m,"metal",16); c.box(B,at(0,0,.55),(.205*m,.215*m,.205*m),mt,bev=.022*m); z=.757; f=F(at(0,.0,z))
    c.quad(B,f.at(-.128*m,.128*m,.001),f.at(.128*m,.128*m,.001),f.at(.128*m,-.128*m,.001),f.at(-.128*m,-.128*m,.001),"black",out=(0,0,1),cell=.4); c.lathe(B,f.at(0,0,.002),(0,0,1),[(0,.088*m),(.004,.086*m),(.004,.066*m),(.001,.064*m)],"metal",18)
    for sx in (-1,1): c.box(B,at(sx*.155,0,z+.012),(.022*m,.17*m,.014*m),"metal",bev=.004); c.lathe(B,at(sx*.165,.165,z),(0,0,1),[(0,.018*m),(.012*m,.016*m),(.0125*m,1e-4)],"metal",8)
    c.box(W,at(0,0,z+.016),(.126*m,.122*m,.017*m),"steelo" if not s.new else "metal",bev=.005); c.box(W,at(0,.06,z+.036),(.05*m,.012*m,.006*m),"dark",bev=.002); c.lathe(W,at(0,-.02,z+.033),(0,0,1),[(0,.022*m),(.005,.020*m),(.0055,1e-4)],"brass",12)
    c.cyl(B,at(.21,-.05,.50),at(.255,-.05,.50),.030*m,"metal",10); c.box(B,at(.255,.03,.53),(.008*m,.11*m,.018*m),"metal",rot((1,0,0),-14),.004); c.cyl(B,at(.255,.13,.555),at(.30 if not twin else .27,.13,.555),.014*m,"red",9)
    c.decal(B,F(at(0,.2152,.55),(1,0,0),(0,0,-1)),.20*m,.10*m,"plate",1)
    if bx<=0:                                                 # the machine gun, its box and belt; on the side away from the gunner
        d=-s.sd; q=lambda x,y,z_:at(d*x,y,z_); c.box(G,q(.385,.10,.22),(.045*m,.055*m,.17*m),"dark",bev=.008); c.cyl(G,q(.385,.11,-.02),q(.385,.11,.06),.020,"metal",9); c.box(G,q(.385,.17,.20),(.030*m,.014*m,.12*m),"metal",bev=.004); c.tube(G,[q(.385,.05,.40),q(.385,.0,.44),q(.385,-.03,.40)],.010,"dark",7); crate(c,G,q(.40,-.17,.22),(.07*m,.10*m,.14*m),"oliver" if s.ru else "olive"); c.strap(G,[q(.40,-.06,.20),q(.42,.0,.19),q(.39,.09,.20)],.055*m,"brass",side=(0,0,1),out=(d,0,0))
        c.tube(G,[q(-.24,.12,.10),q(-.30,.16,.25),q(-.26,.05,.42)],.009,"rubber",6); c.tube(G,[q(-.24,.08,.10),q(-.31,.10,.28),q(-.26,-.02,.42)],.007,"orange" if s.new else "rubber",6)
def autocannon(c,s):
    """The small quick gun: receiver, two belts, a buffer; the breech part is the bolt that beats."""
    g=s.g; m=max(.55,min(1.1,s.cal*1.9)); at=lambda x,y,z:g+V(x*m,y*m,z*m); G,B="gun","breech"; c.part(G,g); c.part(B,g); s.m=m; mt="steelo"
    c.cyl(G,at(-.20,0,0),at(.20,0,0),.15*m,"greym",18,bev=.01); c.box(G,at(0,0,.36),(.10*m,.115*m,.34*m),mt,bev=.012); c.box(G,at(0,.125,.34),(.075*m,.018*m,.24*m),"dark",bev=.005); c.cyl(G,at(0,-.02,.70),at(0,-.02,.84),.055*m,"metal",12,bev=.008)
    for i in range(5): c.box(G,at(0,.0,.16+i*.09),(.104*m,.119*m,.007*m),"metal",bev=.002)
    c.box(B,at(.108,.03,.42),(.010*m,.016*m,.05*m),"metal",bev=.003); c.cyl(B,at(.11,.03,.44),at(.17,.03,.44),.012*m,"red",8)
    c.quad(G,at(.1005,.055,.30),at(.1005,.055,.54),at(.1005,.0,.54),at(.1005,.0,.30),"black",out=(1,0,0),cell=.5)
    return at
# ------------------------------------------------------------------ the turret
def ray(poly,o,a):
    d=(math.sin(a),-math.cos(a)); b=1e9
    for (x0,z0),(x1,z1) in zip(poly,poly[1:]+poly[:1]):
        ex,ez=x1-x0,z1-z0; D=d[0]*ez-d[1]*ex
        if abs(D)<1e-9: continue
        t=((x0-o[0])*ez-(z0-o[1])*ex)/D; u=((x0-o[0])*d[1]-(z0-o[1])*d[0])/D
        if t>1e-6 and -1e-6<=u<=1+1e-6: b=min(b,t)
    return b
def ring_band(c,p,o,rows,mat,inward=True,cell=.24):
    """Skin between closed rows of points round o; it shows its face to the middle."""
    n=len(rows[0]); 
    for A0,B0 in zip(rows[:-1],rows[1:]):
        for i in range(n):
            a,b,e,f=A0[i],A0[(i+1)%n],B0[(i+1)%n],B0[i]; mid=(a+b+e+f)/4
            if np.linalg.norm(a-e)+np.linalg.norm(b-f)<2e-3: continue
            c.quad(p,a,b,e,f,mat,out=(V(*o)-mid) if inward else mid-V(*o),cell=cell)
def window(c,s,E,w,h,z=None,up=0.):
    """A block of glass in the front wall before somebody's eyes; the wall may stand askew."""
    x,y=E[0],E[1]+up; zs=[]
    for q in np.linspace(x-w/2,x+w/2,5):
        for a0,a1 in zip(s.poly,s.poly[1:]+s.poly[:1]):
            if min(a0[0],a1[0])-1e-6<=q<=max(a0[0],a1[0])+1e-6 and abs(a1[0]-a0[0])>1e-6: t=(q-a0[0])/(a1[0]-a0[0]); zz=a0[1]+(a1[1]-a0[1])*t; zz<E[2]-.05 and zs.append(zz)
    zz=(max(zs) if zs else s.tf)+.035; f=F((x,y,zz)); carve(c,["body"],f,w,h,-.9,.02); rim(c,"body",f,w,h,.03,.26); 
    for sg in (-1,1): c.box("body",f.at(sg*(w/2+.035),0,-.06),(.018,h/2+.04,.06),s.gear,f.R,.004); c.box("body",f.at(0,sg*(h/2+.032),-.06),(w/2+.05,.014,.06),s.gear,f.R,.004)
    return zz
def g_y(s): return float(s.g[1])
def fight(c,g,s,case=False):
    """Where the gun is served. c: the room with its people, g: what moves with the gun (the same thing in a turret)."""
    k,q=s.k,s.q; p="body"; m,low=s.wall,s.low; tx,tz,rr,py,ty=s.tx,s.tz,s.rr,s.py,s.ty; tw,tf,tb=s.tw,s.tf,s.tb; man=not q["ifv"] and not q["auto"]; quick=q["ifv"]; tiny=tw<.50
    wf=max(.30,tw*.62); tc=tf+max(.12,(tz-tf)*.55); s.poly=[(tx-wf,tf),(tx+wf,tf),(tx+tw,tc),(tx+tw,tb-.22),(tx+tw*.80,tb),(tx-tw*.80,tb),(tx-tw,tb-.22),(tx-tw,tc)]; o=(tx,(tf+tb)/2 if case else tz); oy=lambda y:(o[0],y,o[1])
    an=sorted(set([round(2*math.pi*i/32,5) for i in range(32)]+[round(math.atan2(x-o[0],-(z-o[1]))%(2*math.pi),5) for x,z in s.poly])); pt=lambda a,y,sc:V(o[0]+math.sin(a)*ray(s.poly,o,a)*sc,y,o[1]-math.cos(a)*ray(s.poly,o,a)*sc); ci=lambda a,y,r:V(o[0]+math.sin(a)*r,y,o[1]-math.cos(a)*r); yb=py+.05; mid=(yb+ty)/2
    y0=s.fy if case else yb
    ring_band(c,p,oy((y0+ty)/2),[[pt(a,y0,1.) for a in an],[pt(a,y0+(ty-y0)*.55,.985) for a in an]],m); ring_band(c,p,oy((y0+ty)/2),[[pt(a,y0+(ty-y0)*.55,.985) for a in an],[pt(a,ty-.05,.95) for a in an],[pt(a,ty,.92) for a in an]],m)
    ring_band(c,p,oy(py),[[pt(a,ty,sc) for a in an] for sc in (.92,.60,.28,.001)],m); ring_band(c,p,oy(ty-1.),[[pt(a,ty+dy,sc) for a in an] for sc,dy in ((1.36,-.24),(1.14,-.03),(.92,.012),(.60,.012),(.28,.012),(.001,.012))],skin(s),inward=False,cell=.4)
    if case: ring_band(c,p,oy(ty),[[pt(a,y0+.002,sc) for a in an] for sc in (1.,.60,.28,.001)],"floor")
    if not case:
        ring_band(c,p,oy(ty),[[pt(a,yb,1.) for a in an],[ci(a,yb,rr) for a in an]],"greym"); ring_band(c,p,oy(py),[[ci(a,yb,rr) for a in an],[ci(a,py-.07,rr) for a in an]],"steelo")
        for i in range(44): a=2*math.pi*i/44; c.box("fine",ci(a,py-.045,rr-.008),(.018,.020,.010),"metal",rot((0,1,0),-math.degrees(a)),0.)
    # eyes
    sd=s.sd; hb=s.B.get("hatch"); hx,hz=((hb[0]+hb[1])/2)[[0,2]] if hb else (tx-sd*.45,tz+.3); rc=max(.20,min(.30,tw*.42)); hx=float(np.clip(hx,tx-tw*.90+rc*1.32,tx+tw*.90-rc*1.32)) if tw*.90>rc*1.32 else tx; hi=tb-rc*1.35-.03; hz=float(np.clip(hz,min(tf+.62+rc,hi),hi)) if not tiny else (tf+tb)/2+.04
    if k=="btr82": rc=.19; hx=tx-(tw*.90-rc*1.32); s.g=V(.10,ty+.10,s.g[2])                      # its gun lies on the roof, beside the commander's glass
    if not tiny and (hx-tx)*sd>0 and hz-(tf+.60)<.50: hx=tx-sd*abs(hx-tx) if abs(hx-tx)>.12 else tx-sd*max(0.,tw*.90-rc*1.32)
    twin=abs(float((s.B["barrell"][0]+s.B["barrell"][1])[0]/2)) if "barrell" in s.B else 0.; side_=min(tw-.34,twin+.64) if twin else min(.52,max(.20,tw*.52)); xg=tx+sd*side_; Eg=V(xg,max(yb+.23,min(ty-.40,g_y(s)+.06)),tf+.60); cw=1. if hx>=tx else -1.
    if case: Eg[1]=min(ty-.42,s.fy+1.35)
    s.Eg=Eg
    if quick and tw<.62: Eg=V(tx+sd*.26,max(yb+.23,ty-.36),tf+.62); s.Eg=Eg
    # roof ring for the commander
    if ty-Eg[1]<.30: Eg[1]=max(yb+.20,ty-.30)
    # the roof opens under his glass
    for a in (0,30,60): 
        r_=rot((0,1,0),a); f=F(V(hx,ty,hz),(1,0,0),(0,0,-1)); f.r,f.u=r_@f.r,r_@f.u; f.n=V(0,1,0); carve(c,[p],f,2*rc*.866*.98,2*rc*.5*1.0,-.02,.02); carve(c,[p],f,2*rc*.5,2*rc*.866*.98,-.02,.02)
    yw=cupola(c,s,hx,hz,ty,m,rc); Ec=V(hx,yw+.004,hz+.05); fl=s.fy+.04 if case else (s.fy+.40 if k in CARO else s.fy+.05); s.fl=fl
    if tiny: crew(c,Ec,"tank",scale=.78)                       # one man does everything, his head in the ring of glass
    else: zs=window(c,s,Eg,.27,.105); H=sight(c,s,Eg,zs,fl); seat_t(c,p,Eg,fl,"leather" if not s.ww else "tanseat"); crew(c,Eg,"tank",H[0],H[1],scale=.78)
    station(c,s,Ec,hx,hz,fl,tb); crew(c,Ec,"tank",scale=.78); El=None
    if man and tw>.62 or q["arty"] and not q["auto"] or k in("pzh2000","plz05","msta","type99sp"):         # the four big howitzers load by themselves, but a fourth man rides in the tower
        lx=-sd if cw==sd else sd; lz=(tf+.62 if lx!=sd else min(tb-.42,max(tz+.55,Eg[2]+.80))); El=V(tx+lx*(side_ if twin else min(.52,tw*.52)),max(yb+.2,min(ty-.26,fl+1.50)),lz)
        if lx!=sd: window(c,s,El,.24,.10)
        else: 
            sgn=lx; w0=[a for a in (F((tx+sgn*(tw*.985),El[1],El[2]),(0,0,sgn)),)][0]; carve(c,[p],w0,.24,.10,-.3,.12); rim(c,p,w0,.24,.10,.05,.2)
        hz2=float(np.clip(El[2]+.05,tf+.42,tb-.42)); 
        if math.hypot(El[0]-hx,hz2-hz)>rc*1.35+.30: hatch(c,p,(El[0],ty-.002,hz2),.25,m)
        seat_t(c,p,El+V(0,0,.05),fl,"leather" if not s.ww else "tanseat"); crew(c,El,"tank",scale=.78)
    s.nr=""
    if quick: autocannon(g,s); belts_(c,s,fl)
    elif "barrell" in s.B:
        b=float((s.B["barrell"][0]+s.B["barrell"][1])[0]/2); s.cal=max(s.cal,float((s.B["barrell"][1]-s.B["barrell"][0])[0]/2/.16)); s.cal=min(s.cal,abs(b)/.29); s.nr=""; cannon(g,s,-abs(b),True); cannon(g,s,abs(b),True)
    else: cannon(g,s)
    loader(c,g,s,fl,quick,man); rear(c,s,fl,quick,man); walls_(c,s,fl,Eg,Ec,El,case)
    if not case: basket(c,s,fl)
    dome(c,p,tx-sd*.12*0+tx*0,ty,tf+.42); dome(c,p,tx-cw*min(.45,tw*.45),ty,min(tb-.30,hz+.10))
def hwheel(c,p,o,ax,r=.075,mat="metal"):
    """A hand wheel with a crank."""
    ax=nz(ax); e=nz(np.cross(ax,(0,1,0) if abs(ax[1])<.9 else (1,0,0))); g=np.cross(ax,e); o=np.asarray(o,float); c.tube(p,[o+(e*math.cos(t)+g*math.sin(t))*r for t in np.linspace(0,2*math.pi,15)],.008,mat,6,1); c.cyl(p,o-ax*.05,o+ax*.012,.014,"dark",9)
    for t in (.3,2.4,4.5): d=e*math.cos(t)+g*math.sin(t); c.cyl(p,o,o+d*r,.005,mat,5)
    d=e*math.cos(.3)+g*math.sin(.3); c.cyl(p,o+d*r,o+d*r+ax*.055,.011,"gripr",8); return o+d*r+ax*.035
def sight(c,s,E,zs,fl):
    """What the gunner has before him: the eyepiece, his picture, the handles. Returns what his hands hold."""
    p="body"; x,y=E[0],E[1]; z=zs+.06; g=s.gear; q=V(x,y-.175,z+.03)
    c.box(p,q,(.135,.085,.085),g,None,.014); f=F(q+V(0,0,.0855))
    if s.ww: 
        c.cyl(p,(x,y-.13,z-.05),(x,y-.115,E[2]-.13),.026,"dark",14,bev=.004); c.lathe(p,(x,y-.114,E[2]-.135),(0,.12,1),[(0,.030),(.02,.038),(.045,.042),(.047,.028),(.03,1e-4)],"rubber",16)
        a=hwheel(c,p,(x-.13,y-.47,E[2]-.34),(-.15,.25,1)); b=hwheel(c,p,(x+.13,y-.50,E[2]-.32),(.15,.35,1),.085); c.gauge(p,f.sub(-.075,.02,.001),.036,"clock","az"); c.panel(p,f.sub(.07,-.02,.001),.10,"plate",.05,items=False)
    else:
        for sx in ((-1,1) if s.new else (0,)): c.lathe(p,f.at(sx*.035,.035,-.005),(0,.10,1),[(0,.030),(.045,.028),(.05,.036),(.085,.038),(.087,.024),(.06,1e-4)],"rubber",16)
        c.pillow(p,(x,y-.078,z+.165),(.105,.020,.022),"leather",e=(.5,.6)); c.box(p,(x,y-.075,z+.125),(.09,.010,.035),"dark",bev=.004)
        d=tilted((x,y-.345,z+.10),-14); W=.30; c.box(p,d.at(0,0,-.03),(W/2,.085,.03),"dark",d.R,.008)
        if s.new: c.mfd(p,d.sub(-.055,.0,.004),.165,"cam",.150); c.gauge(p,d.sub(.085,.038,.001),.030,"clock","az"); c.panel(p,d.sub(.085,-.040,.001),.105,"arms"+s.L,.075)
        else: c.gauge(p,d.sub(-.095,.0,.001),.044,"clock","az"); c.panel(p,d.sub(.045,.0,.001),.165,"arms"+s.L,.14)
        o=V(x,y-.50,E[2]-.36); c.box(p,o+V(0,-.05,-.05),(.075,.045,.06),"dark",bev=.012); c.cyl(p,o+V(0,-.09,-.05),(x,y-.42,zs+.02),.022,"dark",9); a,b=o+V(-.115,-.005,-.01),o+V(.115,-.005,-.01)
        for e,sg in ((a,-1),(b,1)): grip(c,p,e,(0,1,-.12)); c.cyl(p,o+V(sg*.06,-.06,-.04),e+V(0,-.06,.0),.014,"metal",8)
    return ((p,b),(p,a))
def station(c,s,E,x,z,fl,tb):
    """The commander's place under his ring of glass."""
    p="body"; o=V(x,E[1]-.40,z-.46); d=tilted(o,-26); near=abs(x-(s.tx+s.sd*min(.52,max(.20,s.tw*.52))))<.34 and o[2]-(s.tf+.60)<.36
    if near:                                                  # the gunner's head is in the way: the board hangs at the side
        sg=1. if x>=s.tx else -1.; X=s.tx+sg*(s.tw*.955); d=F((X-sg*.05,E[1]-.36,z-.16),(0,0,sg)); s.ban=[(sg,z-.40,z+.08)]; 
    W=.40 if s.new else .30; c.box(p,d.at(0,0,-.022),(W/2,.095,.022),"dark" if s.new else s.gear,d.R,.008)
    if not near: c.tube(p,[d.at(0,-.05,-.04),(x,E[1]-.62,z-.62),(x,fl,z-.60)],.018,"metal",8,3); c.lathe(p,(x,fl,z-.60),(0,1,0),[(0,.06),(.01,.06),(.018,.03)],"dark",10)
    if s.new: c.mfd(p,d.sub(-W*.245,.0,.004),.175,"map",.165); c.mfd(p,d.sub(W*.245,.0,.004),.175,"txt",.165)
    else: c.panel(p,d.sub(-.06,.0,.001),.17,"radio"+s.L,.15); c.gauge(p,d.sub(.09,.035,.001),.034,"clock","az"); c.gauge(p,d.sub(.09,-.045,.001),.030,"volt")
    seat_t(c,p,E,fl,"leather" if not s.ww else "tanseat")
def belts_(c,s,fl):
    """Boxes of rounds for the small gun, and the chutes that carry the belts up to it."""
    p="body"; g=s.g; m=s.m; y0=max(fl,s.py-.45)
    for sg in (-1,1):
        X=s.tx+sg*min(s.rr-.18,.34*m+.10); z=g[2]+.34*m+.18; h=min(.20,(g[1]-y0)*.30);
        if sg==s.sd and abs(X-s.Eg[0])<.30 and -.75<z-.06-s.Eg[2]<.20:                 # its chute would hang between the gunner and his sight: this gun is fed from the other side alone
            if os.environ.get("SAY"): print("  one belt",s.k,round(X-s.Eg[0],2),round(z-.06-s.Eg[2],2))
            continue
        c.box(p,(X,y0+h+.02,z),(.085,h,.19),"oliver" if s.ru else "olive",bev=.010); c.box(p,(X,y0+2*h+.028,z),(.088,.008,.193),"dark",bev=.003); c.decal(p,F((X,y0+2*h+.037,z),(1,0,0),(0,0,-1)),.12,.06,"plate",1)
        if s.k in ("marder","btr82") and sg!=s.sd: continue                            # the commander's glass is right behind this one: a spare box and no chute
        a=V(X,y0+2*h+.03,z-.06); b=V(g[0]+sg*.10*m,g[1]+.07*m,g[2]+.38*m); mid=(a+b)/2+V(sg*.07,.10,0); c.strap(p,[a,a*.6+mid*.4+V(sg*.02,.03,0),mid,b*.6+mid*.4+V(0,.025,0),b],.085*m,"metal",side=(0,0,1),out=(sg,.6,0),th=.018)
        for i in range(5): t=(i+.5)/5; w=a*(1-t)**2+2*mid*t*(1-t)+b*t*t; c.box("fine",w,(.012,.012,.046*m),"dark",bev=.003)
def loader(c,g,s,fl,quick,man):
    """How a round gets into the gun, and where the others lie."""
    p="body"; 
    if quick: return
    m=s.m; G=s.g; L=.86*m; r=.060*m*min(1.,1.); case="brass" if s.ww or s.old else "steelo"; nose="olive" if s.ww else "black"; k=s.k; ty,yb,tb=s.ty,s.py+.05,s.tb
    y1=G[1]; z1=G[2]+.757*m+.10+L/2; z2=G[2]+.757*m-L/2+.02; deep=tb-(s.tz+s.rr*.78); caro=k in CARO
    g.part("load"); shell(g,"load",V(0,0,L/2),(0,0,-1),L,r,nose,case,10); g.part("case"); g.lathe("case",(0,0,.09),(0,0,-1),[(0,1e-4),(0,r*1.06),(.012,r*1.06),(.014,r),(.17,r*.97),(.17,r*.90),(.03,r*.88)],"brass",10)
    g.part("tray"); 
    for a in (-52,-26,0,26,52): R=rot((0,0,1),a); g.box("tray",R@V(0,-(r+.008),0),(r*.27,.004,L*.46),"metal",R,.001)
    g.box("tray",(0,-r-.045,0),(.03,.035,L*.30),"dark",bev=.006)
    z1=min(z1,tb-.12-L*.0) if deep>.5 else z1
    if caro: P0=V(G[0],fl+.10,min(z1+.05,s.tz+s.rr-.32))
    elif s.q["auto"]: P0=V(G[0],min(y1+.10,ty-.22),tb-.10)
    else: P0=V(s.tx-s.sd*min(.46,s.tw*.46),min(y1+.02,ty-.24),max(z1+.12,tb-.45))
    for n,q in (("load_0",P0),("load_1",V(G[0],y1,z1)),("load_2",V(G[0],y1,z2))): g.part(n,q)
    rounds=[]
    if caro:
        R=s.rr-.05; n=22; c.lathe(p,(s.tx,s.fy,s.tz),(0,1,0),[(0,R),(fl-s.fy-.03,R)],"greym",36); c.lathe(p,(s.tx,fl-.03,s.tz),(0,1,0),[(0,R),(0,1e-3)],"steelo",36); c.lathe(p,(s.tx,fl-.03,s.tz),(0,1,0),[(0,.20),(.03,.19),(.05,.13),(.08,.12),(.085,1e-4)],"dark",18)
        for i in range(n):
            a=2*math.pi*(i+.5)/n; d=V(math.sin(a),0,-math.cos(a)); e=V(math.cos(a),0,math.sin(a)); o=V(s.tx,fl-.022,s.tz); M=np.stack([e,V(0,1,0),-d],1); c.box(p,o+d*(R-.29)+e*(2*math.pi*(R-.3)/n*.5),(.006,.030,.24),"metal",M,.002); rounds.append((o+d*(R-.03)+V(0,.032,0),-d))
        Lr,rr_=.52,.040
    elif deep>.45:
        rr_=min(.062,.056*max(.7,m)); st=2*rr_+.024; w=s.tw*.80*2-.10; h=ty-yb-.12; cols=max(2,min(7,int(w/st))); rows=max(1,min(4,int(h/st))); Lr=min(.52,deep-.10); Z=tb-.04-Lr
        c.box(p,(s.tx,(yb+ty)/2,Z+Lr*.45),(cols*st/2+.02,rows*st/2+.015,.012),"greym",bev=.004)
        for i in range(cols+1): c.box(p,(s.tx+(i-cols/2)*st,yb+.05+rows*st/2,Z+.10),(.004,rows*st/2,.10),"metal",bev=.001)
        for j in range(rows+1): c.box(p,(s.tx,yb+.05+j*st,Z+.10),(cols*st/2,.004,.10),"metal",bev=.001)
        for j in range(rows):
            for i in range(cols): rounds.append((V(s.tx+(i-(cols-1)/2)*st,yb+.05+(j+.5)*st,Z),V(0,0,1)))
        if s.new:                                             # blast doors on rails, one pushed aside
            W=cols*st/2+.03; Hh=rows*st/2+.03; Y=yb+.05+rows*st/2; f=F((s.tx+s.sd*W*.52,Y,Z-.035)); f=F(f.o,(-1,0,0)); c.box(p,f.o,(W*.50,Hh,.014),"white",None,.006); c.decal(p,f.sub(0,-Hh*.80,.0150),W*.92,.05,"hazard",1); handle(c,p,f.sub(W*.34,0,.014),.18,.045,"red")
            for q in (-1,1): c.cyl(p,(s.tx-W,Y+q*(Hh+.015),Z-.035),(s.tx+W,Y+q*(Hh+.015),Z-.035),.012,"metal",8)
    else:                                                     # they stand along the wall on the loader's side
        rr_=.050*max(.6,min(1.05,m)); Lr=min(.62,(ty-yb)*.80); z=s.tz-.05
        while z<tb-.24 and len(rounds)<8: rounds.append((V(s.tx-s.sd*(s.tw*.93-rr_-.03),yb+.02,z),V(0,1,0))); z+=2*rr_+.022
        if rounds: zz=(rounds[0][0][2]+rounds[-1][0][2])/2; c.box(p,(rounds[0][0][0]+s.sd*(rr_+.012),yb+.02+Lr*.42,zz),(.006,.016,len(rounds)*(rr_+.011)),"metal",bev=.002)
    if rounds:
        n="rounds*%d"%len(rounds)
        for i,(o,a) in enumerate(rounds): shell(c,n,o,a,Lr,rr_,(nose,"olive" if s.new else "shellg","red")[i%3 if i%5 else 0],case,8)
def rear(c,s,fl,quick,man):
    """The wall behind their backs: wireless, cables, a box for bandages."""
    p="body"; ty,yb,tb=s.ty,s.py+.05,s.tb; h=ty-yb; w=s.tw*.80; f=F((s.tx,(yb+ty)/2,tb-.004),(-1,0,0)); deep=tb-(s.tz+s.rr*.78); full=not quick and deep>.45 and s.k not in CARO
    if full: return
    k=min(1.,h/.62); a=.24*k if w>.45 else .18*k
    for i,(x,ns) in enumerate(((-w*.52,("radio"+s.L,"cb"+s.L)),(w*.52,("radio"+s.L,"elec"+s.L)))): (tb-.23-s.Eg[2]<.24 and abs(f.at(x,0)[0]-s.Eg[0])<a/2+.20) or rackf(c,p,f.sub(x,-min(h*.40,.02+a*.85),.115),ns if h>.45 else ns[:1],a)
    c.box(p,f.at(0,0,.06),(max(.06,w*.52-a/2-.06),h*.30,.055),"quilt" if s.new else s.gear,f.R,.02); cables(c,p,f.at(-w*.9,h*.40,.03),f.at(w*.9,h*.40,.03),4,.007,9)
def walls_(c,s,fl,Eg,Ec,El,case):
    """Things along the sides: panels, apparatus, cables, a handset, the red cross."""
    p="body"; tx,tw,ty,yb=s.tx,s.tw,s.ty,(s.fy if case else s.py+.05); sd=s.sd; h=ty-yb; lean=math.degrees(math.atan2(.045*tw,h))
    zc=s.poly[2][1]; zd=s.poly[3][1]
    for sg in (-1,1):
        g=sg==sd; X=lambda y:tx+sg*tw*(1-.05*max(0,(y-yb)/h))*.992; y=yb+h*(.44 if not case else .62); H=min(.52,h*.60); z0,z1=zc+.10,zd-.06
        if El is not None and El[0]*sg>0 and abs(El[2]-(s.tf+.62))>.05: spans=[(z0,El[2]-.24),(El[2]+.24,z1)]         # his window is in this wall
        else: spans=[(z0,z1)]
        for i,(a,b) in enumerate(spans):
            if b-a<.24: continue
            f=F((X(y)-sg*.004,y,(a+b)/2),(0,0,sg)); gear(c,s,f,b-a,H,11+i+(5 if g else 0))
        cables(c,p,(X(ty-.07)-sg*.012,ty-.07,z0),(X(ty-.07)-sg*.012,ty-.07,z1),4,.007,13+sg)
        a,b=s.poly[1],s.poly[2]; d=V(b[0]-a[0],0,b[1]-a[1]); L=np.linalg.norm(d)
        if L>.34 and not (g and False):                       # the slanted cheek before them
            m=V(tx+sg*((a[0]+b[0])/2-tx),y,(a[1]+b[1])/2); r=nz(V(sg*d[0],0,d[2]))*(sg); f=F(m,r); f=F(m+f.n*.012,r)
            if not g or abs(Eg[0]-tx)+.20<abs((a[0]+b[0])/2-tx): gear(c,s,f,L*.62,H*.8,31+(3 if g else 0),sparse=.25)
    for sg in (-1,1): handset(c,p,(X(ty-.22)-sg*.030+0*sg if sg>0 else tx-tw*.962+.030,ty-.22,(Eg[2] if sg==sd else Ec[2])+.34),rot((0,1,0),-90*sg)) if h>.5 else None
    X0=tx-sd*tw*.965; o=V(X0+sd*.05,min(ty-.15,yb+h*.86),min(s.tb-.36,s.tz+.62)); c.box(p,o,(.045,.070,.095),"white",bev=.008); c.box(p,o+V(sd*.0455,0,0),(.001,.045,.013),"red",bev=0.); c.box(p,o+V(sd*.0455,0,0),(.001,.013,.045),"red",bev=0.)
    if not case:                                              # boxes on the ledge round the ring
        for i,a in enumerate((62,118,-62,-118)):
            d=V(math.sin(math.radians(a)),0,-math.cos(math.radians(a))); R=ray(s.poly,(tx,s.tz),math.radians(a)); 
            if R-s.rr>.16: c.box(p,V(tx,yb+.055,s.tz)+d*(s.rr+(R-s.rr)*.5),((R-s.rr)*.32,.05,.11),("olive","greym","dark","oliver")[i],rot((0,1,0),-a+90),.01)
SETS=("cb","elec","lights","radio","cdu","warn","fuel","oxy","arms")
def gear(c,s,f,W,H,seed,p="body",sparse=.12):
    """Apparatus on a wall: f the middle of the field on the wall, facing the crew; boxes in columns, pipes between them."""
    g=np.random.default_rng(seed*7+len(s.k)*13+ord(s.k[0])); x=-W/2+.02; box="greym" if s.new else s.gear if s.ww else "grey"; tops=[]
    ban=getattr(s,"ban",[])
    while x<W/2-.10:
        q0=f.at(x+.10,0); hit=[b for b in ban if (q0[0]-s.tx)*b[0]>0 and b[1]-.10<q0[2]<b[2]+.10 and abs(f.n[0])>.7]
        if hit: x+=.06; continue
        w=float(g.uniform(.13,.24)); w=min(w,W/2-x); y=-H/2+float(g.uniform(0,.04)); 
        while y<H/2-.07:
            h=float(g.uniform(.08,.17)); h=min(h,H/2-y); d=float(g.uniform(.022,.055)); q=g.random(); X,Y=x+w/2,y+h/2
            if q<sparse: pass
            elif q<.42:
                n=SETS[int(g.integers(len(SETS)))]+s.L; hh=min(h-.012,(w-.012)*UV[n][3]/UV[n][2]) if not s.ww else 0; c.box(p,f.at(X,Y,d),(w/2-.006,h/2-.006,d),box,f.R,.006,skip="z")
                if hh>.05: c.decal(p,f.sub(X,Y,2*d+.0012),hh*UV[n][2]/UV[n][3]-.004,hh-.004,n,1)
                else: c.decal(p,f.sub(X,Y+h*.2,2*d+.0012),min(.09,w*.6),.035,"plate",1); nut(c,f.sub(X-w*.3,Y-h*.25,2*d)); nut(c,f.sub(X+w*.3,Y-h*.25,2*d))
            elif q<.60: c.box(p,f.at(X,Y,d),(w/2-.008,h/2-.008,d),("olive" if s.ru or s.ww else "dark"),f.R,.010,skip="z"); c.box(p,f.at(X,Y+h*.22,d),(w/2-.005,.004,d+.003),"dark",f.R,0.); handle(c,p,f.sub(X,Y-h*.12,2*d-.004),min(.09,w*.5),.022)
            elif q<.72: c.box(p,f.at(X,Y,d*.8),(w/2-.008,h/2-.008,d*.8),"dark",f.R,.008,skip="z"); [c.box(p,f.at(X,Y+(i-1.5)*h*.18,d*1.6),(w*.36,.005,.004),"metal",f.R,0.) for i in range(4)]
            elif q<.82: c.pillow(p,f.at(X,Y,.035),(w/2-.012,h/2-.008,.036),"fabric" if s.ru or s.ww else "tanseat",f.R,(.35,.4),12,5); c.strap(p,[f.at(X,Y+h*.45,.02),f.at(X,Y,.074),f.at(X,Y-h*.45,.02)],.022,"strap",side=f.r,out=f.n)
            elif q<.91: a,b=f.at(X-w*.40,Y,.045),f.at(X+w*.36,Y,.045); c.cyl(p,a,b,.036,("red","greym","olive")[int(g.integers(3))],12,bev=.010); c.cyl(p,b,b+f.r*.03,.012,"brass",8); [c.box(p,f.at(X+t*w*.25,Y,.022),(.008,.040,.024),"dark",f.R,0.) for t in (-1,1)]
            else: hwheel(c,p,f.at(X,Y,.05),f.n,min(.05,h*.42),"red" if s.new else "metal"); c.tube(p,[f.at(X,Y,.02),f.at(X,-H/2-.02,.02)],.010,"metal",6,1)
            y+=h+.012
        tops.append((X,min(y,H/2)-.01)); x+=w+.018
    for (a,b),(e,d) in zip(tops[:-1],tops[1:]): 
        if g.random()<.7: c.tube(p,[f.at(a,b-.02,.03),f.at(a,H/2+.025,.018),f.at(e,H/2+.025,.018),f.at(e,d-.02,.03)],.0065,("rubber","metal","orange")[int(g.integers(3 if s.new else 2))],5,1)
def skin(s): return "sand" if s.k in("m1a2","abramsx","m2a3","m60a3","lav25","merkava4","leclerc","marder","leo2a4") else "olive"
def deck(c,s,hole=None,gap=None):
    """The top of the hull from outside, for those who look down on it from the turret: with a hole for the turret, or in two pieces round a casemate."""
    (x0,_,z0),(x1,_,z1)=s.B["hull"]; y=s.ry+.012; m=skin(s); L=lambda a,b:slab(c,"body",x0,x1,a,b,y,m,1,cell=.4)
    if hole: cx,cz,r=hole; a,b=max(z0,cz-r-.05),min(z1,cz+r+.05); L(z0,a); L(b,z1); holed(c,"body",min(x0,cx-r-.02),max(x1,cx+r+.02),a,b,cx,cz,r,y,m,1)
    else: L(z0,gap[0]); L(gap[1],z1)
def basket(c,s,fl):
    """The floor that hangs under the turret on four rods."""
    p="body"; R=s.rr-.055; o=V(s.tx,fl,s.tz)
    if s.k not in CARO: c.lathe(p,o,(0,1,0),[(-.03,R),(0,R)],"dark",32); ring_band(c,p,(s.tx,fl+9,s.tz),[[o+V(math.sin(a),0,-math.cos(a))*r for a in np.linspace(0,2*math.pi,29)[:-1]] for r in (R,R*.6,R*.25,.001)],"floor",cell=.24)
    for a in (38,142,218,322):
        d=V(math.sin(math.radians(a)),0,-math.cos(math.radians(a))); c.cyl(p,o+d*(R-.03),V(s.tx,s.py-.06,s.tz)+d*(s.rr-.04),.014,"yellow" if s.new else "metal",8)
    b=V(s.tx,fl,s.tz)+V(-s.sd*(R-.16),0,-.18*0-.30); extinguisher(c,p,b+V(0,.0,0),.30,.045) if s.rr>.7 else None
# ------------------------------------------------------------------ all of it
def build(k,rays=None):
    s=params(k); s.nr=""; out=[]; c=Cabin(k); c.cell=.2; c.part("body"); back=s.B["hull"][1][2]-.16; q=s.q
    if k in CAPS:
        s.hw=min(s.hw,1.28)
        X=s.hw; n=3 if X>=.90 else 2; xs=[0.] if X<.45 else list(np.linspace(-X*.655,X*.655,3)) if n==3 else [-X*.48,X*.48]
        if s.dz>back-1.6 or q["legs"]: s.dz=min(s.dz,s.B["hull"][0][2]+1.35)
        i=int(np.argmin([abs(x-s.dx) for x in xs])); od=[i]+[j for j in range(len(xs)) if j!=i]; z1=s.dz+.92; R=front(c,s,xs,z1); c.crew=order(c.crew,xs,od); 
        if n==2: E=V(0,s.ry-.185,s.dz+.70); crew(c,E,"tank",scale=.76); seat_t(c,"body",E,s.fy)
        if q["squad"]: a=z1+.05; b=back; X=floor_and_walls(c,s,a,b,None,rear=False,open_front=False); stern_box(c,s,b,X); stern(c,s,b,q["squad"]); c.hold=len(c.crew); hold(c,s,a+.10,b-.10,men(q)); dome(c,"body",0,s.ry,(a+b)/2)
    elif k in CASE:
        l,h=q["turretLo"],q["turretHi"]; cg=q["cg"]
        z0c=dict(jagdtiger=-.55,ferdinand=-.29,isu152=-1.30).get(k,s.g[2]+.30); E,z0,bz=driver(c,s,-s.hw,s.hw,None); zr=min(h[2]-.10,back-.05); s.tf=z0c; s.tb=max(zr-.05,z0c+1.5); s.py=s.ry-.05; s.rr=s.hw; a=bz+.301
        c.quad("body",(-s.hw,s.fy,a),(s.hw,s.fy,a),(s.hw,s.fy,s.tb),(-s.hw,s.fy,s.tb),"floor",out=(0,1,0),cell=.24)
        z00=max(s.B["hull"][0][2]+.30,s.dz-.40-.95); c.quad("body",(-s.hw,s.fy,z00),(s.hw,s.fy,z00),(s.hw,s.fy,a),(-s.hw,s.fy,a),"floor",out=(0,1,0),cell=.24)
        for sg in (-1,1): wall(c,"body",(sg*s.hw,a-.03),(sg*s.hw,z0c+.35),s.fy,s.ry,s.wall,(-sg,0)); nose(c,s,sg*s.hw,-sg,z00,a-.03)
        slab(c,"body",-s.hw,s.hw,a,z0c+.30,s.ry,s.wall,-1); t=Cabin(k+"_t"); t.cell=.2; t.part("body"); s.caseroom=True; deck(c,s,gap=(s.tf+.02,s.tb-.02)); fight(c,t,s,True); out.append(t)
    else:
        if s.cell:
            x0,x1=max(-s.W,s.dx-.52),min(s.W,s.dx+.52); zb=max(s.dz+.34,min(s.dz+.50,s.tz-s.rr-.18)); driver(c,s,x0,x1,zb); slab(c,"body",x0,x1,s.dz-.40+.301,zb,s.ry,s.wall,-1); c.quad("body",(x0,s.fy,s.dz-1.2),(x1,s.fy,s.dz-1.2),(x1,s.fy,zb),(x0,s.fy,zb),"floor",out=(0,1,0),cell=.24)
            z00=max(s.B["hull"][0][2]+.30,s.dz-.40-.95)
            for sg,X in ((1,x0),(-1,x1)): nose(c,s,X,sg,z00,s.dz-.10); wall(c,"body",(X,s.dz-.10),(X,zb),s.fy,s.ry,s.low if abs(X)<s.W-.01 else s.wall,(sg,0))
            a,b=max(zb+.05,s.tz-s.rr-.14),back
            if a>s.tz-s.rr-.02: s.rr=s.tz-a-.02
            X=floor_and_walls(c,s,a,b,(s.tx,s.tz,s.rr),rear=False,open_front=False); stern_box(c,s,b,X); stern(c,s,b,q["squad"])
            z=s.tz+s.rr+.10
            if q["squad"] and b-z>.6: c.hold=len(c.crew); hold(c,s,z,b-.10,men(q)); dome(c,"body",0,s.ry,(z+b)/2)
            elif b-z>.35:
                for sg in (-1,1):
                    for i in range(int((b-z-.10)/.16)): shell(c,"body",(sg*(s.hw-.12),s.fy+.02,z+.10+i*.16),(0,1,0),.62,.068,"olive" if i%2 else "yellow","steelo",9)
                    c.box("body",(sg*(s.hw-.20),s.fy+.36,(z+b)/2),(.008,.02,(b-z)/2-.05),"metal",bev=.002)
        else:
            a=s.dz-.40+.301; zr=min(s.tz+s.rr+.26,back-.55); s.rr=min(s.rr,s.tz-a-.05,zr-s.tz-.05); driver(c,s,-s.hw,s.hw,None); floor_and_walls(c,s,a-.03,zr,(s.tx,s.tz,s.rr)); engine_wall(c,s,zr)
            z00=max(s.B["hull"][0][2]+.30,s.dz-.40-.95)
            for sg in (-1,1): nose(c,s,sg*s.hw,-sg,z00,a-.03)
            c.quad("body",(-s.hw,s.fy,z00),(s.hw,s.fy,z00),(s.hw,s.fy,a),(-s.hw,s.fy,a),"floor",out=(0,1,0),cell=.24)
            for sg in (-1,1): dome(c,"body",sg*s.hw*.55,s.ry,(a+s.tz-s.rr)/2)
        deck(c,s,(s.tx,s.tz,s.rr+.01)); t=Cabin(k+"_t"); t.cell=.2; t.part("body"); fight(t,t,s); out.append(t)
    for q_ in leaks([c]+out): print("  LEAK",q_)
    face([c]+out,s.ry)
    for x in [c]+out:
        x.finish(rays=rays or int(os.environ.get("RAYS",48)),reach=.40); f=A+"/cabins/"+x.key+".json"; j=json.load(open(f)); j["hold"]=getattr(x,"hold",len(x.crew)); json.dump(j,open(f,"w"),separators=(",",":"))
    return s
def nose(c,s,X,out,z0,z1):
    """The side of the hull beside the driver's feet: up to the slope, no higher, or it would stand before his side windows."""
    n=5; Z=np.linspace(z0,z1,n+1); y=lambda z:s.fy+.36+(s.ry-.325-s.fy-.36)*(z-z0)/(z1-z0)
    for a,b in zip(Z[:-1],Z[1:]): c.quad("body",(X,y(a),a),(X,y(b),b),(X,s.fy,b),(X,s.fy,a),s.low if a<z0 else s.wall,out=(out,0,0),cell=.24)
def men(q): return int(min(9,max(q["squad"],q.get("seats",0)-1)))
def leaks(cs):
    """Does daylight come in anywhere but through the glass? The windows are stopped up and rays sent out from every pair of eyes; returns the share that gets away."""
    T=[]
    for c in cs:
        for n,qs in c.q.items():
            if "@glass" in n or n in("load","case","tray"): continue
            for P4,_,_ in qs: T+=[P4[[0,1,2]],P4[[0,2,3]]]
        for w in getattr(c,"wins",[]): w=np.array(w); T+=[w[[0,1,2]],w[[0,2,3]]]
    so="/tmp/cab/leak.so"
    if not os.path.exists(so): import subprocess; subprocess.check_call(["gcc","-O3","-march=native","-ffast-math","-shared","-fPIC",os.path.dirname(os.path.abspath(__file__))+"/leak.c","-o",so,"-lm"])
    K=ctypes.CDLL(so); T=np.array(T); a=np.linalg.norm(np.cross(T[:,1]-T[:,0],T[:,2]-T[:,0]),axis=1); T=T[np.argsort(-a)]; T=np.ascontiguousarray(np.concatenate([T[:,0],T[:,1]-T[:,0],T[:,2]-T[:,0]],1).astype(np.float32)); n=6000; i=np.arange(n)+.5; z=1-2*i/n; a=math.pi*(1+5**.5)*i; d=np.ascontiguousarray(np.stack([np.sqrt(1-z*z)*np.cos(a),z,np.sqrt(1-z*z)*np.sin(a)],1).astype(np.float32)); R=[]
    for c in cs:
        for j,m in enumerate(c.crew):
            e=np.array(m["eye"],np.float32); o=np.zeros(n,np.uint8); k=K.away(fp(e),len(T),fp(T),n,fp(d),o.ctypes.data_as(ctypes.POINTER(ctypes.c_ubyte)))
            if k: q=d[o>0]; w=q.mean(0); R.append("%s %d: %d of %d, mostly towards %s; such as %s"%(c.key,j,k,n,np.round(w,2),np.round(q[::max(1,len(q)//4)][:4],2).tolist()))
    return R
def face(cs,flat=None):
    """Everything shows its good side to whoever sees it, for the game leaves out what turns its back: a quad seen from behind only is turned round, one seen from both sides is made double. flat: the ceiling of the hull at this height is seen from below only, whoever else is above it."""
    so="/tmp/cab/leak2.so"
    if not os.path.exists(so): import subprocess; subprocess.check_call(["gcc","-O3","-march=native","-ffast-math","-shared","-fPIC",os.path.dirname(os.path.abspath(__file__))+"/leak.c","-o",so,"-lm"])
    K=ctypes.CDLL(so); ref=[(c,n,i) for c in cs for n,qs in c.q.items() if "@glass" not in n for i in range(len(qs))]; P=np.array([c.q[n][i][0] for c,n,i in ref],float); N=np.array([c.q[n][i][2] for c,n,i in ref],float).sum(1)
    f=np.cross(P[:,2]-P[:,0],P[:,3]-P[:,1]); f*=np.where((f*N).sum(1)<0,-1,1)[:,None]; ctr=P.mean(1); S=np.stack([ctr]+[ctr+(P[:,j]-ctr)*.82 for j in range(4)],1)
    T=np.concatenate([P[:,[0,1,2]],P[:,[0,2,3]]]); a=np.linalg.norm(np.cross(T[:,1]-T[:,0],T[:,2]-T[:,0]),axis=1); T=T[np.argsort(-a)]; T=np.ascontiguousarray(np.concatenate([T[:,0],T[:,1]-T[:,0],T[:,2]-T[:,0]],1).astype(np.float32))
    E=[np.array(m["eye"],float) for c in cs for m in c.crew]; back=np.zeros(len(P),bool); front=np.zeros(len(P),bool)
    def sees(e,ix):
        if not len(ix): return np.zeros(0,bool)
        q=np.ascontiguousarray(S[ix].reshape(-1,3).astype(np.float32)); o=np.zeros(len(q),np.uint8); K.seen(fp(np.ascontiguousarray(e.astype(np.float32))),len(T),fp(T),len(q),fp(q),o.ctypes.data_as(ctypes.POINTER(ctypes.c_ubyte))); return o.reshape(-1,5).any(1)
    side=[(f*(e-P[:,0])).sum(1) for e in E]
    for e,s in zip(E,side): ix=np.where((s<0)&~back)[0]; back[ix]|=sees(e,ix)
    for e,s in zip(E,side): ix=np.where((s>0)&back&~front)[0]; front[ix]|=sees(e,ix)
    if flat is not None: back&=~((np.abs(P[:,:,1]-flat).max(1)<.004)&(f[:,1]<0)&(np.abs(f[:,1])>.98*np.linalg.norm(f,axis=1)))
    more={}
    for j in np.where(back)[0]:
        c,n,i=ref[j]; q=c.q[n][i]; M=[-np.asarray(v,float) for v in q[2]]
        if not front[j]: c.q[n][i]=(q[0],q[1],M)
        elif "*" in n: more.setdefault((id(c),n),(c,{}))[1].setdefault(i//(len(c.q[n])//int(n.split("*")[1])),[]).append((q[0],q[1],M))
        else: c.q[n].append((q[0],q[1],M))
    for (_,n),(c,d) in more.items():                          # a row of rounds: the game takes the last ones away as they are fired, so every round has as many faces as the next one
        N=int(n.split("*")[1]); m=len(c.q[n])//N; k=max(map(len,d.values())); out=[]
        for r in range(N):
            own=c.q[n][r*m:(r+1)*m]; e=d.get(r,[]); z=own[0]; out+=own+e+[([z[0][0]]*4,[z[1][0]]*4,z[2])]*(k-len(e))
        c.q[n]=out
    return int((back&~front).sum()),int((back&front).sum())
RIGS=dict(klyatva=(1.50,-1.90,1.395),tos=(1.47,-1.95,1.395),gepard=(1.66,-1.75,1.36),tor=(1.60,-2.60,1.39),buk=(1.59,-3.0,1.39),tunguska=(1.55,-2.70,1.39),shilka=(1.46,-2.30,1.28),strela10=(1.46,-2.40,1.25))   # roof, eyes, middle of the track
def rig_room(k):
    """The two men of a launcher on tracks, side by side before their screens: driver on the left, operator with the radar on the right. <key>_r."""
    ry,dz,tx=RIGS[k]; B,P,Vv,I=IS.mesh(k); b=B.get("hull",B.get("body")); s=NS(k=k,B=dict(B,hull=b),ru=k!="gepard",ww=False,ger=False,old=k in("shilka","gepard","strela10"),fy=b[0][1]+.07,ry=ry-.04,dz=dz,dx=-.5,wall="white",low="grey" if k=="gepard" else "turq",gear="steelo",nr="",q=dict(squad=0)); s.new=True; s.L="_ru" if s.ru else "_en"; s.hw=max(.86,tx-(B["link"][1][0] if "link" in B else .28)-.08); s.W=s.hw; s.tx=0.
    c=Cabin(k+"_r"); c.cell=.2; c.part("body"); X=s.hw; front(c,s,[-X*.49,X*.49],dz+.95,[("txt","eng"),("rad","map")]); [print("  LEAK",q) for q in leaks([c])]; face([c]); c.finish(rays=int(os.environ.get("RAYS",48)),reach=.40); f=A+"/cabins/"+c.key+".json"; j=json.load(open(f)); j["hold"]=len(c.crew); json.dump(j,open(f,"w"),separators=(",",":"))
CARRY=dict(bobr=(.72,1.98,.88,1.14,-2.35,-.06,2.75,8),strazh=(.78,2.23,.92,1.22,-2.10,.60,3.10,8),shchuka=(.66,1.86,.80,1.02,-.92,.55,2.05,2),mtu72=(.50,1.40,1.00,1.00,-2.05,0,0,0),m270=(1.42,2.78,1.18,1.18,-2.35,0,0,0))   # floor, roof, half width below and above, eyes, the hold from and to, men in it
def carrier(k):
    """Our own carriers: driver and commander before their screens, the squad behind a bulkhead. <key>_r."""
    fy,ry,hw,W,dz,a,b,n=CARRY[k]; s=NS(k=k,B={"hull":((-hw,fy,dz-1.32),(hw,ry,max(b,dz+1.1)))},ru=k!="m270",ww=False,ger=False,old=False,new=True,fy=fy,ry=ry,dz=dz,dx=-.5,wall="cream" if k not in("mtu72","m270") else "white",low="oliver" if k!="mtu72" else "turq",gear="steelo",nr="",q=dict(squad=n),L="_ru" if k!="m270" else "_en",hw=hw,W=W,tx=0.,cell=n>0)
    c=Cabin(k+"_r"); c.cell=.2; c.part("body"); front(c,s,[-hw*.49,hw*.49],dz+.95,[("txt","eng"),("map","cam") if k!="m270" else ("map","sto")])
    if n: X=floor_and_walls(c,s,a,b,None,rear=False,open_front=False); stern_box(c,s,b,X); stern(c,s,b,n); hold(c,s,a+.10,b-.10,n); dome(c,"body",0,ry,(a+b)/2); gear(c,s,F((0,(fy+ry)/2+.06,a+.006)),2*hw-.24,min(.56,(ry-fy)*.46),91)
    [print("  LEAK",q) for q in leaks([c])]; face([c]); c.finish(rays=int(os.environ.get("RAYS",48)),reach=.40); f=A+"/cabins/"+c.key+".json"; j=json.load(open(f)); j["hold"]=2; json.dump(j,open(f,"w"),separators=(",",":"))
def order(cr,xs,od): return [cr[i] for i in od]
def stern_box(c,s,z,X):
    ys=s.fy+.56; p="body"; W=min(s.hw,.92); w=W-.06; y0,y1=s.fy+.06,s.ry-.10
    if s.q["squad"]:                                          # a wall round the doors
        for sg in (-1,1): wall(c,p,(sg*(w+.012),z),(sg*(s.hw+.02),z),s.fy,s.ry,s.wall,(0,-1),cell=.4)
        wall(c,p,(-w-.012,z),(w+.012,z),y1,s.ry,s.wall,(0,-1),cell=.4); wall(c,p,(-w-.012,z),(w+.012,z),s.fy,y0,s.wall,(0,-1),cell=.4)
    else: wall(c,p,(-s.hw-.02,z),(s.hw+.02,z),s.fy,s.ry,s.wall,(0,-1),cell=.4)
    if X>s.hw+.12: 
        for sg in (-1,1): wall(c,p,(sg*s.hw,z),(sg*X,z),ys,s.ry,s.wall,(0,-1))
if __name__=="__main__":
    ks=sys.argv[1:] or list(T)+list(RIGS)+list(CARRY)
    for k in ks:
        if k=="none": continue
        try: rig_room(k) if k in RIGS else carrier(k) if k in CARRY else build(k)
        except Exception as e:
            import traceback; print("!!",k,repr(e)); len(ks)<4 and traceback.print_exc()
