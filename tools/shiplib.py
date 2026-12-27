# -*- coding: utf-8 -*-
"""Ships: hulls from a table of sections, houses with leaning walls, turrets, launchers, masts and the paint of a navy.
s = metres from the bow, x = half beam, y = height above the waterline. z = s - middle."""
from hardlib import *
import jetlib as J
MID=0.
def setup(mid,tex=3072): global MID; MID=mid; M.CG_S,M.WL,M.TEX=mid,0.,tex
Pt=lambda x,y,s:(x,y,s-MID)
class Hull:
    """rows: (s, half width of the deck, height of the deck, half width at the water, draught, fullness of the bottom)"""
    def __init__(h,p,rows,step=2.2,nu=5,nd=6,deck="deck",flare=1.6,kinds=("side","under"),build=True):
        h.f=[smooth([(r[0],r[i]) for r in rows]) for i in range(1,6)]; h.s0,h.s1=rows[0][0],rows[-1][0]; h.fl=flare; h.S=J.span_(rows,step)
        if not build: return
        part(p) if p not in PARTS else 0
        for sg in (-1,1):
            grid(p,[[h.pt(sg,s,t) for t in np.linspace(0,1,nu)] for s in h.S],out=(sg,.15,0),kind=kinds[0]); grid(p,[[h.pt(sg,s,-t) for t in np.linspace(0,1,nd)] for s in h.S],out=(sg,-.6,0),kind=kinds[1],den=.42)
        if deck: grid(p,[[Pt(c*h.f[0](s),h.f[1](s)+.04*(1-c*c),s) for c in np.linspace(-1,1,9)] for s in h.S],out=(0,1,0),kind=deck)
        s=h.S[-1]                                                      # transom
        for sg in (-1,1): L=[h.pt(sg,s,t) for t in np.linspace(-1,1,nu+nd)]; grid(p,[L,[(0,q[1],q[2]) for q in L]],out=(0,0,1),kind=kinds[0])
        s=h.S[0]
        for sg in (-1,1): L=[h.pt(sg,s,t) for t in np.linspace(-1,1,nu+nd)]; grid(p,[L,[(0,q[1],q[2]) for q in L]],out=(0,0,-1),kind=kinds[0])
    def pt(h,sg,s,t):
        wd,hd,ww,d,fu=[f(s) for f in h.f]
        if t>=0: return Pt(sg*(ww+(wd-ww)*t**h.fl),hd*t,s)
        q=-t; return Pt(sg*ww*max(0,1-q**fu)**(1/fu) if ww>0 else 0,-d*q,s)
    def deck(h,s): return h.f[1](s)
    def half(h,s): return h.f[0](s)
def house(p,y0,y1,bot,top,kind="house",roof=None,win=None,skip="",fit="bridge"):
    """bot, top = (half width front, half width back, s front, s back): a block with leaning walls. win = (from, to, 'fsb') band of glass by share of the height."""
    if win and "f" in win[2] and (win[1]-win[0])*(y1-y0)>.55 and y1-y0>1.7 and not skip.replace("t",""): return room(p,y0,y1,bot,top,win,kind,roof,fit)      # the windows of a bridge are real: somebody stands behind them
    a,b,c,d=bot; e,f,g,h=top; B=[Pt(-a,y0,c),Pt(a,y0,c),Pt(b,y0,d),Pt(-b,y0,d)]; T=[Pt(-e,y1,g),Pt(e,y1,g),Pt(f,y1,h),Pt(-f,y1,h)]
    for i,(q,n) in enumerate((("f",(0,.2,-1)),("r",(1,.2,0)),("b",(0,.2,1)),("l",(-1,.2,0)))):
        if q in skip: continue
        j=(i+1)%4; quad(p,B[i],B[j],T[j],T[i],kind,n)
        if win and ("s" if q in "rl" else q) in win[2]:
            u=lambda x,v,o=.03:tuple((V3(B[i])*(1-x)+V3(B[j])*x)*(1-v)+(V3(T[i])*(1-x)+V3(T[j])*x)*v+V3(n)/np.linalg.norm(n)*o); L=np.linalg.norm(V3(B[j])-V3(B[i])); k=max(1,int(L/1.05)); m=.04
            for w in range(k): x0,x1=m+(1-2*m)*w/k+.012,m+(1-2*m)*(w+1)/k-.012; quad(p,u(x0,win[0]),u(x1,win[0]),u(x1,win[1]),u(x0,win[1]),"window",n)
    if "t" not in skip: quad(p,*T,roof or kind,(0,1,0))
ROOMS=[]                                                       # where the man at the helm stands in every bridge that was built: for the seats
def _bil(B,T,i,j,n):
    Bi,Bj,Ti,Tj=V3(B[i]),V3(B[j]),V3(T[i]),V3(T[j]); nn=V3(n)/np.linalg.norm(n)
    return lambda u,v,o=0.:tuple((Bi*(1-u)+Bj*u)*(1-v)+(Ti*(1-u)+Tj*u)*v+nn*o)
def room(p,y0,y1,bot,top,win,kind="house",roof=None,fit="bridge"):
    """A deckhouse to stand in and look out of: walls with a band of real glass between posts, a lining inside, floor, ceiling with lamps, and the things of a bridge:
    the desk under the front windows with its screens, the wheel, the levers, a radar stand, chairs, the chart table, a door."""
    a,b,c,d=bot; e,f,g,h=top; lo,hi,sides=win; H=y1-y0; G="windows@glass"; part("windows") if "windows" not in PARTS else 0; IN=.06
    B=[Pt(-a,y0,c),Pt(a,y0,c),Pt(b,y0,d),Pt(-b,y0,d)]; T=[Pt(-e,y1,g),Pt(e,y1,g),Pt(f,y1,h),Pt(-f,y1,h)]
    for i,(q,n) in enumerate((("f",(0,.2,-1)),("r",(1,.2,0)),("b",(0,.2,1)),("l",(-1,.2,0)))):
        j=(i+1)%4; P=_bil(B,T,i,j,n); L=float(np.linalg.norm(V3(B[j])-V3(B[i]))); m=tuple(-V3(n)); k=max(1,int(round(L/1.3))); U=np.linspace(0,1,k+1)
        if ("s" if q in "rl" else q) not in sides:
            grid(p,[[P(u,v) for v in (0,.5,1)] for u in U],out=n,kind=kind); grid(p,[[P(u,v,-IN) for v in (0,.5,1)] for u in U],out=m,kind="lining"); continue
        for v0,v1 in ((0,lo),(hi,1)): grid(p,[[P(u,v0),P(u,v1)] for u in U],out=n,kind=kind); grid(p,[[P(u,v0,-IN),P(u,v1,-IN)] for u in U],out=m,kind="lining")
        quad(p,P(0,lo),P(1,lo),P(1,lo,-IN),P(0,lo,-IN),"dark",(0,1,0)); quad(p,P(0,hi),P(1,hi),P(1,hi,-IN),P(0,hi,-IN),"dark",(0,-1,0))
        pw=min(.25/k,.055/L)
        for t in range(k+1):
            u0,u1=max(0,U[t]-pw),min(1,U[t]+pw); quad(p,P(u0,lo),P(u1,lo),P(u1,hi),P(u0,hi),kind,n); quad(p,P(u0,lo,-IN),P(u1,lo,-IN),P(u1,hi,-IN),P(u0,hi,-IN),"dark",m)
            if t<k: quad(G,P(U[t]+pw,lo,-IN/2),P(U[t+1]-pw,lo,-IN/2),P(U[t+1]-pw,hi,-IN/2),P(U[t]+pw,hi,-IN/2),"glass",n)
    quad(p,*T,roof or kind,(0,1,0))
    if fit=="shell":                                                                  # only the glazed top of a cabin whose floor lies deeper: the boat builds the rest herself
        C_=[(x-math.copysign(.05,x),y1-.08,z+(.05 if k_<2 else -.05)) for k_,(x,_,z) in enumerate(T)]; quad(p,C_[0],C_[3],C_[2],C_[1],"lining",(0,-1,0)); return
    yf,yc=y0+.10,y1-.08; q=lambda P_,y,i=.05:[(x-math.copysign(i,x),y,z+(i if k_<2 else -i)) for k_,(x,_,z) in enumerate(P_)]
    F_=q(B,yf); C_=q(T,yc); quad(p,*F_,"floorb",(0,1,0)); quad(p,C_[0],C_[3],C_[2],C_[1],"lining",(0,-1,0))
    # ---- what stands in it. x across, y above the floor, t metres behind the foot of the front wall
    R=lambda x,y,t:Pt(x,yf+y,c+t); t0=max(0.,(g-c)*hi)+.14; wf=min(a,e)-.12; lg=min(d-c,h-g)-t0
    if fit=="saloon": return saloon(p,R,t0,wf,min(b,f)-.12,lg,H,yf,c)
    hc=min(1.02,max(lo*H-.10,.84)); cw=min(wf*.82,2.6); box(p,R(0,hc/2,t0+.30),(cw,hc/2,.28),"console",bev=.03)
    n=max(2,int(cw*2/.62))
    for i in range(n):                                                              # screens standing on the desk, leaning back
        x=-cw+.31+(2*cw-.62)*i/max(1,n-1); M_=rot((1,0,0),-22); o=V3(R(x,hc+.15,t0+.20)); box(p,tuple(o),(.25,.15,.022),"dark",M_,.01)
        quad(p,*[tuple(o+M_@V3((sx*.22,sy*.12,.024))) for sx,sy in ((-1,1),(1,1),(1,-1),(-1,-1))],"screen" if i%3 else "chartk",(0,.35,1))
    for i in range(max(2,int(cw/.28))):                                                # buttons and lamps along the edge of the desk
        x=-cw+.18+(2*cw-.36)*i/max(1,int(cw/.28)-1); box(p,R(x,hc+.012,t0+.50),(.035,.012,.035),("green","red","lampw","orange")[i%4],bev=.005)
    w0=R(0,hc+.11,t0+.60); cyl(p,R(0,hc-.08,t0+.52),w0,.032,"dark",8); lathe(p,[(-.016,.160),(0,.185),(.016,.160),(0,.138),(-.016,.160)],"dark",16,"z",w0)       # the wheel
    for s3 in range(3): box(p,w0,(.013,.155,.010),"steel",rot((0,0,1),60*s3))
    for sg in (-1,1):                                                                # engine levers either side of the wheel
        x=sg*min(.46,cw*.4); box(p,R(x,hc+.03,t0+.44),(.09,.03,.10),"dark",bev=.01); [cyl(p,R(x+o_,hc+.04,t0+.44),R(x+o_,hc+.24,t0+.40+.03*sg),.014,"steel",6) for o_ in (-.04,.04)]; [box(p,R(x+o_,hc+.26,t0+.40+.03*sg),(.022,.026,.022),"red" if o_<0 else "green",bev=.008) for o_ in (-.04,.04)]
    eye=R(0,1.50,t0+1.32); mate=R(min(.95,wf*.5),1.50,t0+1.42); ROOMS.append(dict(eye=eye,mate=mate,floor=yf,front=c,back=d,half=wf,top=yc))
    if wf>1.35 and lg>2.6:                                                           # a radar stand and a high chair for the captain
        x=-min(1.25,wf*.62); cyl(p,R(x,0,t0+1.15),R(x,.86,t0+1.15),.16,"console",12); cyl(p,R(x,.86,t0+1.15),R(x,.98,t0+1.12),.26,"dark",16); lathe(p,[(.985,.002),(.985,.23)],"screen",16,"y",Pt(x,yf,c+t0+1.12))
    if wf>1.7 and lg>3.4:
        for sg in (-1,1):
            x=sg*min(wf-.55,1.9); cyl(p,R(x,0,t0+1.9),R(x,.62,t0+1.9),.055,"steel",8); box(p,R(x,.68,t0+1.9),(.25,.06,.25),"seatb",bev=.03); box(p,R(x,1.02,t0+2.15),(.25,.32,.05),"seatb",rot((1,0,0),-8),.03); [box(p,R(x+o_*.27,.86,t0+1.92),(.03,.025,.20),"dark",bev=.01) for o_ in (-1,1)]
    if lg>4.2:                                                                       # the chart table at the back, a lamp over it
        zt=min(d-c,h-g)-.62; x=min(wf-.75,1.2)*(1 if wf>1.6 else 0); box(p,R(x,.42,zt),(.62,.42,.45),"console",bev=.02); quad(p,R(x-.55,.85,zt-.38),R(x+.55,.85,zt-.38),R(x+.55,.85,zt+.38),R(x-.55,.85,zt+.38),"chartk",(0,1,0)); cyl(p,R(x-.5,.84,zt+.3),R(x-.5,1.25,zt+.15),.012,"steel",5); box(p,R(x-.5,1.27,zt+.08),(.05,.02,.09),"lampw",bev=.008)
    xd=-min(wf*.5,.9); zb=min(d-c,h-g)-IN-.02; quad(p,R(xd-.38,.04,zb),R(xd+.38,.04,zb),R(xd+.38,1.92,zb),R(xd-.38,1.92,zb),"doork",(0,0,-1)); box(p,R(xd+.30,1.0,zb-.03),(.03,.05,.02),"steel",bev=.008)   # the way out, and a fire extinguisher by it
    cyl(p,R(xd+.62,.25,zb-.10),R(xd+.62,.72,zb-.10),.07,"red",10); cyl(p,R(xd+.62,.72,zb-.10),R(xd+.62,.80,zb-.10),.03,"dark",8)
    for i in range(max(1,int(lg/2.2))):
        for sg in ((-1,1) if wf>1.3 else (0,)): box(p,R(sg*wf*.5,H-.20,t0+.9+2.2*i),(.22,.025,.11),"lampw",bev=.01)
def saloon(p,R,t0,wf,wb,lg,H,yf,c):
    """The lounge of a yacht: sofas along the walls, low tables, a bar with stools at the back, a screen, a carpet."""
    W=lambda t:wf+(wb-wf)*max(0,min(1,(t-t0)/max(.1,lg)))                           # half width of the room so far back
    quad(p,R(-wf*.55,.012,t0+.8),R(wf*.55,.012,t0+.8),R(W(t0+lg*.62)*.55,.012,t0+lg*.62),R(-W(t0+lg*.62)*.55,.012,t0+lg*.62),"carpet",(0,1,0))
    n=max(1,int((lg*.62-1.2)/2.3))
    for i in range(n):
        t=t0+1.4+2.3*i
        for sg in (-1,1):
            x=sg*(W(t)-.42); box(p,R(x,.22,t+.75),(.36,.22,.95),"sofa",bev=.06); box(p,R(x+sg*.27,.62,t+.75),(.10,.22,.95),"sofa",bev=.05); [box(p,R(x,.32,t+.75+o_*.98),(.36,.30,.07),"sofa",bev=.04) for o_ in (-1,1)]
        box(p,R(0,.36,t+.75),(.42,.025,.62),"wood",bev=.012); [cyl(p,R(sx*.32,0,t+.75+sz*.5),R(sx*.32,.34,t+.75+sz*.5),.025,"steel",6) for sx in (-1,1) for sz in (-1,1)]; box(p,R(.12,.41,t+.6),(.10,.03,.14),"chartk",bev=.01)
    tb=t0+lg*.78; hw=W(tb)*.62; box(p,R(0,.52,tb),(hw,.52,.26),"wood",bev=.03); box(p,R(0,1.06,tb),(hw+.06,.025,.32),"console",bev=.012)             # the bar
    for i in range(max(2,int(hw*2/.7))): x=-hw+.35+(2*hw-.7)*i/max(1,int(hw*2/.7)-1); cyl(p,R(x,0,tb-.62),R(x,.66,tb-.62),.03,"steel",6); cyl(p,R(x,.66,tb-.62),R(x,.72,tb-.62),.17,"seatb",12); cyl(p,R(x*.9,1.09,tb+.04),R(x*.9,1.30,tb+.04),.035,("green","glassy","orange")[i%3],8)
    box(p,R(0,1.35,t0+lg-.12),(.95,.52,.03),"dark",bev=.01); quad(p,R(-.88,.88,t0+lg-.16),R(.88,.88,t0+lg-.16),R(.88,1.82,t0+lg-.16),R(-.88,1.82,t0+lg-.16),"screen",(0,0,-1))
    for i in range(max(1,int(lg/2.6))):
        for sg in (-1,1): box(p,R(sg*W(t0+1+2.6*i)*.5,H-.20,t0+1.0+2.6*i),(.20,.025,.20),"lampw",bev=.01)
    ROOMS.append(dict(eye=R(0,1.50,t0+1.0),mate=R(.9,1.50,t0+1.6),floor=yf,front=c,back=c+lg+t0,half=wf,top=yf+H,fit="saloon"))
def rail(p,pts,h=1.0,gap=2.4,r=.022,kind="rail"):
    for a,b in zip(pts,pts[1:]):
        a,b=V3(a),V3(b); L=np.linalg.norm(b-a)
        if L<.2: continue
        for q in (.5,1.): box(p,tuple((a+b)/2+V3((0,h*q,0))),(r,r,L/2),kind,_turn(b-a))
        for i in range(max(1,int(L/gap))+1): c=a+(b-a)*i/max(1,int(L/gap)); box(p,tuple(c+V3((0,h/2,0))),(r,h/2,r),kind)
def _turn(d): d=V3(d); d=d/np.linalg.norm(d); u=np.cross((0,1.,0),d); u/=np.linalg.norm(u); return np.stack([u,np.cross(d,u),d],1)
def mastpole(p,x,y0,y1,s,r=.10,r2=None,kind="house"): cyl(p,Pt(x,y0,s),Pt(x,y1,s),r,kind,10,r2 or r*.5)
def turret(n,c,build):
    """parts n_t (turns about the upright axis at c) and n_b (rises about its own)"""
    part(n+"_t",Pt(*c),(0,1,0)); build(n+"_t",n+"_b")
def ring(p,x,y0,y1,s,r0,r1,kind="house",n=24): lathe(p,[(y0,r0),(y1,r1),(y1,.002)],kind,n,"y",Pt(x,0,s))
def hatch(p,x,y,s,a,b,kind="house"): box(p,Pt(x,y+.05,s),(a,.05,b),kind,bev=.02)
def louvre(p,x,y,s,l,h,sg,n=5,kind="dark"):
    for i in range(n): box(p,Pt(x,y-h/2+h*(i+.5)/n,s),(.035,h/n*.28,l/2),kind)
def door(p,x,y,s,sg,w=.42,h=.95): quad(p,Pt(x+sg*.03,y,s-w),Pt(x+sg*.03,y,s+w),Pt(x+sg*.03,y+2*h,s+w),Pt(x+sg*.03,y+2*h,s-w),"doork",(sg,0,0))
def raft(p,x,y,s,sg): cyl(p,Pt(x,y,s-.62),Pt(x,y,s+.62),.30,"white",12); [cyl(p,Pt(x,y,s+q),Pt(x,y,s+q+.05),.31,"dark",12) for q in (-.35,.30)]
def flagstaff(p,s,y,img=None,h=2.6): cyl(p,Pt(0,y,s),Pt(0,y+h,s+.25),.03,"rail",8); [quad(p,Pt(o,y+h,s+.28),Pt(o,y+h-.95,s+.20),Pt(o,y+h-1.0,s+1.75),Pt(o,y+h-.05,s+1.80),"flag",(1 if o>0 else -1,0,0)) for o in (.012,-.012)]
FL=dict(sofa=(226,218,200),carpet=(58,84,112),wood_=(120,92,66),glass=(60,84,100),lining=(206,210,204),console=(74,80,88),screen=(34,120,132),chartk=(214,206,176),seatb=(40,46,60),floorb=(70,84,80),house=(142,152,160),rail=(176,182,186),window=(26,36,46),dark=(44,48,52),steel=(112,118,122),gun=(70,75,80),white=(222,224,222),doork=(116,126,134),orange=(222,96,34),black=(24,25,27),rubber=(34,35,36),bronze=(150,110,58),glassy=(36,60,76),red=(190,36,34),flag=(236,238,240),green=(40,150,70),radar=(196,202,204),floor=(92,96,98),holdw=(150,158,158),lampw=(248,240,210),glow=(236,40,44),yellow=(214,176,44),seatk=(58,62,66),wood=(120,92,66))
def paint(side,under,deck,marks=None,boot=(28,28,30),wave=.35,flat=None,stripe=(226,228,228),rust=.5,house=None,lines=2.4,after=None,camo=None,bh=.55):
    F={**J.FLAT,**FL,**(flat or {})}; F["house"]=house or F["house"]; side,under,deck=[np.array(q,float) for q in (side,under,deck)]
    def f(g,k,X,Y,Z,ax,Ny,U,V,px):
        r=np.random.default_rng(int(abs(g["G"]).sum()*100)%2**31); c=np.ones(X.shape+(3,))
        if k in("side","under","deck","house"):
            c=c*(side if k=="side" else under if k=="under" else deck if k=="deck" else np.array(F["house"],float))
            if camo is not None and k in("side","house"):
                q=camo(X,Y,Z,Ny,g["part"],k)
                if q is not None: c=q*1.
            c=c*(1+.04*J.noise3(X+Y,Z,5.2,3)+.03*J.noise3(X-Y,Z,1.7,5))[...,None]
            if k=="side":
                b=(Y<bh); c=np.where(b[...,None],np.array(boot,float),c); s=(Y>=bh)&(Y<bh+.13); c=np.where(s[...,None],np.array(stripe,float),c)
                ln=(np.abs((Z/lines)%1-.5)>.5-max(px,.010)/lines)|(np.abs((Y/1.45)%1-.5)>.5-max(px,.010)/1.45); c=np.where((ln&~b)[...,None],c*.86,c)
                w=np.clip(J.noise3(Z*1.6,Y*.25,2.3,7)*3-.35,0,1)*np.clip(1-(Y-bh)/2.4,0,1)*rust*(Y>bh+.13); c=c*(1-.35*w[...,None])+np.array((120,72,44.))*(.35*w)[...,None]
            elif k=="under": c=c*(1+.10*J.noise3(X*1.5,Z,2.2,9))[...,None]; c=np.where((np.abs((Z/lines)%1-.5)>.5-max(px,.012)/lines)[...,None],c*.85,c)
            elif k=="deck":
                ln=(np.abs((Z/lines)%1-.5)>.5-max(px,.012)/lines); c=np.where(ln[...,None],c*.82,c); c=c*(1+.05*np.sign(np.sin(X*34)*np.sin(Z*34)))[...,None]
            else:
                e=(np.minimum(U,1-U)*g["w"]<.03)|(np.minimum(V,1-V)*g["h"]<.03); c=np.where(e[...,None],c*.86,c); ln=(np.abs((V*g["h"]/1.3)%1-.5)>.5-.010/1.3); c=np.where(ln[...,None],c*.92,c)
            if marks: c=marks.put(c,g,"fin" if k=="house" and abs(g["N"][...,0].mean())>.3 else k,X,Y,Z,Ny)
            if after: c=after(c,g,k,X,Y,Z,ax,Ny,U,V,px)
            return c+r.normal(0,1.1,X.shape)[...,None]
        c=c*np.array(F[k],float)
        if k=="flag":
            c[:]=(236,238,240); u,v=U,V; d=np.minimum(np.abs((u-v)),np.abs(u+v-1)); c=np.where((d<.10)[...,None],np.array((36,70,150.)),c)
        if k=="window": c=c*(1.0+.9*np.clip(.9-V,0,1))[...,None]
        if k=="screen": r_=np.hypot(U-.5,V-.5); c=np.where((((r_*9)%1<.13)|(np.abs(U-.5)<.012)|(np.abs(V-.5)<.016))[...,None],c*1.75,c*.72)
        if k=="gaugek": r_=np.hypot((U*3)%1-.5,(V*2)%1-.5); c=np.where(((np.abs(r_-.36)<.05)|((r_<.36)&(np.abs(((U*3)%1-.5)-((V*2)%1-.5)*.6)<.03)&(((V*2)%1)>.5)))[...,None],np.array((226,228,220.)),c)
        if k=="chartk": c=np.where((((U*7)%1<.06)|((V*5)%1<.07))[...,None],c*.80,c)*(1+.06*J.noise3(X*3,Z*3,1.3,3))[...,None]
        if k=="lining": c=np.where((np.abs((V*g["h"]/1.2)%1-.5)>.5-.012/1.2)[...,None],c*.90,c)
        if k=="glass": t=np.clip(Ny*.5+.5,0,1)[...,None]; c=np.array((30,42,52.))*(1-t)+np.array((92,116,130.))*t
        if k=="rubber": c=c*(1+.22*np.sin(U*g["w"]*7))[...,None]*(1+.12*J.noise3(X+Z,Y,1.4,5))[...,None]
        if k=="radar": c=np.where(((np.minimum(U,1-U)*g["w"]<.09)|(np.minimum(V,1-V)*g["h"]<.09)|(np.abs(U-.5)*g["w"]<.03))[...,None],c*.70,c)
        if k=="tyre": c=c*np.where(np.abs((V*9)%1-.5)<.08,.6,1.)[...,None]
        if after: c=after(c,g,k,X,Y,Z,ax,Ny,U,V,px)
        return c+r.normal(0,1.2,X.shape)[...,None]
    return f
PARTS=M.PARTS
_fin=M.finish
def _finish(key,*a,**k):
    os.makedirs("/tmp/rooms",exist_ok=True); json.dump([{q:[round(float(x),3) for x in v] if isinstance(v,tuple) else v if isinstance(v,str) else round(float(v),3) for q,v in r.items()} for r in ROOMS],open("/tmp/rooms/%s.json"%key,"w")); return _fin(key,*a,**k)
M.finish=_finish
