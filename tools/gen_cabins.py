# -*- coding: utf-8 -*-
"""Cabins of all vehicles. Cuts the old make-believe cockpit out of the hull mesh, then builds the real one.
   python3 gen_cabins.py [key ...]      run after any gen_<key>_mesh.py, it may be run again and again"""
import sys
from cabinkit import *
from preview_cabin import obj,_cache
CAB={}
def cab(f): CAB[f.__name__]=f; return f
def clip(key,drop=(),prisms=(),boxes=()):
    """Removes parts by name and whatever of the other parts lies inside a prism (outline in x z, from y0 to y1) or a box, cutting faces at its walls. Writes the mesh back."""
    path=A+"/meshes/"+key+".obj"; R=obj(key); O={}; n0=sum(map(len,R.values())); touched=False
    pr=[dict(p) for p in prisms]+[dict(poly=[(b[0],b[2]),(b[3],b[2]),(b[3],b[5]),(b[0],b[5])],y0=b[1],y1=b[4],only=b[6] if len(b)>6 else None) for b in boxes]
    for g,Q in R.items():
        if g in drop or any(d.endswith("*") and g.startswith(d[:-1]) for d in drop): touched=True; continue
        L=[q for q in Q.astype(np.float64)]
        for p in pr:
            if p.get("only") and g not in p["only"] or p.get("not") and g in p["not"]: continue
            planes=[]
            if "planes" in p: planes=p["planes"]
            else:
                P=np.array(p["poly"],float); cc=P.mean(0)
                for a,b in zip(P,np.roll(P,-1,0)): n=np.array([b[1]-a[1],0,-(b[0]-a[0])]); n/=np.linalg.norm(n); d=-(n[0]*a[0]+n[2]*a[1]); s=1 if n[0]*cc[0]+n[2]*cc[1]+d<0 else -1; planes.append((n*s,d*s))
                planes+=[(np.array([0,-1.,0]),p["y0"]),(np.array([0,1.,0]),-p["y1"])]
            N=[]
            for q in L:
                D=[q[:,:3]@n+d for n,d in planes]
                if any((e>-1e-4).all() for e in D): N.append(q); continue
                poly=q; out=[]                                  # peel off what lies beyond each wall; the rest is inside and goes
                for n,d in planes:
                    e=poly[:,:3]@n+d
                    if (e<=1e-4).all(): continue
                    I,X=[],[]
                    for i in range(len(poly)):
                        j=(i+1)%len(poly); a,b,ea,eb=poly[i],poly[j],e[i],e[j]; (X if ea>0 else I).append(a)
                        if (ea>0)!=(eb>0): m=a+(b-a)*(ea/(ea-eb)); I.append(m); X.append(m)
                    if len(X)>2: out.append(np.array(X))
                    poly=np.array(I)
                    if len(poly)<3: break
                if len(poly)<3: N.append(q); continue
                touched=True
                for X in out:
                    for i in range(1,len(X)-1,2): N.append(np.stack([X[0],X[i],X[i+1],X[min(i+2,len(X)-1)]]))
            L=N
        if L: O[g]=np.array(L)
    if not touched: return
    with open(path,"w") as f:
        f.write("# MONOLITH ARSENAL\n"); D=({},{},{})
        for g,Q in O.items():
            f.write("g %s\n"%g)
            for q in Q:
                I=[]
                for v in q:
                    t=[]
                    for w,(tag,x) in enumerate((("v","%.4f %.4f %.4f"%tuple(v[:3])),("vt","%.5f %.5f"%(v[3],1-v[4])),("vn","%.4f %.4f %.4f"%tuple(nz(v[5:8]))))):
                        if x not in D[w]: D[w][x]=len(D[w])+1; f.write(tag+" "+x+"\n")
                        t.append(str(D[w][x]))
                    I.append("/".join(t))
                f.write("f "+" ".join(I)+"\n")
    m=A+"/meshes/"+key+"_parts.json"; j=json.load(open(m)); t=j.get("parts",j)
    for g in list(t):
        if g not in O and g in R: del t[g]
    json.dump(j,open(m,"w"),indent=1); _cache.pop(("o",key),None); print(key,"hull quads",n0,"->",sum(map(len,O.values())))
def panes(key,glass,only=("body",),depth=.07,grow=.0):
    """Cutters for whatever of the hull lies right behind a pane of glass, so that the crew can see out."""
    out=[]
    for g in glass:
        for q in obj(key).get(g,[]):
            q=q[:,:3].astype(float); c=q.mean(0); n=np.cross(q[2]-q[0],q[3]-q[1]); L=np.linalg.norm(n)
            if L<1e-6: continue
            n/=L; pl=[(n,-(n@c)-depth),(-n,(n@c)-depth)]
            for a,b in zip(q,np.roll(q,-1,0)):
                m=np.cross(b-a,n); l=np.linalg.norm(m)
                if l<1e-6: continue
                m/=l
                if m@(c-a)>0: m=-m
                pl.append((m,-(m@a)-grow))
            out.append(dict(planes=pl,only=only))
    return out
def outline(W,z0,z1,n=9,ins=.012): Z=np.linspace(z0,z1,n); return [(W(z)-ins,z) for z in Z]+[(-W(z)+ins,z) for z in Z[::-1]]
def hull(key,lo,hi,skip=()):
    """Triangles of the hull round the cabin: they keep the light out."""
    T=[]
    for g,q in obj(key).items():
        if "@glass" in g or g.endswith("~") or g.split("_")[0] in("hub","blade","disc","gear","wheel","pilot")+tuple(skip): continue
        p=q[...,:3]; m=p.mean(1); q=p[((m>np.array(lo))&(m<np.array(hi))).all(1)]; T+=[q[:,[0,1,2]],q[:,[0,2,3]]]
    return np.concatenate(T) if T else None
def small(c,f,x,y,r=.034,step=None,names=("spd","alt","vs"),col=1):
    s=step or r*2.5
    for k,n in enumerate(names): c.gauge("body",f.sub(x+(k%col)*s,y-(k//col)*s,.0005),r,n)
def lights3(c,f,x,y,s=.022):
    """Three greens and the red: wheels."""
    for k,(a,b) in enumerate(((0,1),(-1,0),(1,0))): c.lamp("body",f.sub(x+a*s,y+b*s*1.1),.0055,[60,255,90],"gear")
def flood(c,p,pos,to):
    pos,to=np.asarray(pos,float),np.asarray(to,float); d=nz(to-pos); c.tube(p,[pos-V(0,.05,0),pos-V(0,.02,0)-d*.02,pos],.006,"dark",6); c.lathe(p,pos-d*.01,d,[(0,1e-4),(0,.014),(.04,.018),(.042,.015),(.036,1e-4)],"dark",10)
def scope(c,E,zf,y,x=0.):
    """Gunner's sight: a tube with a rubber eyepiece and two hand grips."""
    p="body"; o=V(x,y,zf+.10); c.box(p,o+V(0,-.04,-.05),(.11,.15,.09),"dark",rot((1,0,0),8),.02); c.lathe(p,o+V(0,.07,.03),(0,.16,1),[(0,.052),(.05,.050),(.055,.060),(.095,.064),(.10,.050),(.07,1e-4)],"rubber",18)
    for sg in (-1,1): grip(c,p,o+V(sg*.150,-.03,.05),(0,1,.1)); c.cyl(p,o+V(sg*.10,-.09,.03),o+V(sg*.15,-.09,.05),.014,"metal",8)
    c.panel(p,tilted(o+V(0,-.10,.053),-8),.15,"cdu_ru",.09); return [("body",o+V(sg*.150,-.03,.05)) for sg in (1,-1)]
def tandem(c,E,zf,zb,W,Y,ru,**k):
    """Everything one man in a narrow cockpit has around him; returns tub and dashboard frame."""
    t=Tub(c,E,zf,zb,W,Y,**{a:b for a,b in k.items() if a in("wall","xi","yc","floor","front","rail","ins")}); return t
RU=lambda *a:[n+"_ru" if isinstance(n,str) else n for n in a]
EN=lambda *a:[n+"_en" if isinstance(n,str) else n for n in a]
@cab
def ka52(key="ka52"):
    W=lerp([(-3.68,.30),(-3.45,.62),(-3.0,.86),(-2.4,.90),(-1.7,.88),(-1.35,.84)]); Y=lambda z:2.02; zf,zb=-2.78,-1.55
    clip(key,("seat","pilot_l","pilot_r"),[dict(poly=outline(W,zf-.34,zb-.0),y0=1.60,y1=2.60,only=("body",))]); c=Cabin(key); L,Rr=V(-.42,2.72,-2.12),V(.42,2.72,-2.12); c.part("body")
    t=Tub(c,V(0,2.72,-2.12),zf,zb,W,Y,"turqr",xi=.775,yc=2.10,floor=1.08,front=.30); t.coaming(2.47,.045,.34,arch=.06,drop=.215); f=t.dash(2.455,2.015,14,"turq")
    for x,pg in ((-.665,"pfd"),(-.415,"map"),(.415,"cam"),(.665,"rad")): c.mfd("body",f.sub(x,.055),.232,pg)
    c.mfd("body",f.sub(-.145,.075),.17,"eng"); c.mfd("body",f.sub(.145,.075),.17,"sto")
    c.panel("body",f.sub(0,.195,.001),.26,"plate",.035); 
    for x,n in ((-.70,"radio"),(-.53,"lights"),(.53,"arms"),(.70,"radio")): c.panel("body",f.sub(x,-.135,.001),.155,n+"_ru",.115)
    c.panel("body",f.sub(-.33,-.135,.001),.19,"warn_ru",.115,items=False); c.panel("body",f.sub(.33,-.135,.001),.19,"warn_ru",.115,items=False)
    small(c,f,-.165,-.09,.036,.088,("spd","alt","vs"),3); 
    c.box("body",(0,1.86,-2.36),(.105,.22,.42),"turq",bev=.012); z=-2.70
    for n in ("cdu_ru","fuel_ru","elec_ru","arms_ru"): c.panel("body",F((0,2.087,z+.07),(1,0,0),(0,0,-1)),.19,n); z+=.147
    t.back(2.98,"quilt",.60)
    for e,sg in ((L,-1),(Rr,1)):
        seat_eject(c,e,True,floor=1.08,tubes=False); n="_l" if sg<0 else "_r"; g=e+V(.02,-.56,-.33); stick(c,"stick"+n,e+V(0,-1.03,-.36),g); cg=e+V(-.285,-.655,-.22); collective(c,"coll"+n,e+V(-.285,-.90,.14),cg); pedals(c,e[0],e[1]-1.08,zf-.02); crew(c,e,"heli",("stick"+n,g),("coll"+n,cg))
    hud(c,-.42,2.47,-2.80,.19,.19,True); c.cyl("body",(0,2.47,-2.72),(0,2.53,-2.72),.035,"dark",16,bev=.008); t.console(-1,RU("lights"),-2.7); t.console(1,RU("lights"),-2.7)
    cables(c,"body",(-.55,2.10,-1.60),(-.55,2.80,-1.60),4,.007,2); cables(c,"body",(.55,2.10,-1.60),(.55,2.80,-1.60),4,.007,4); c.finish(extra=hull(key,(-1.2,1.3,-3.6),(1.2,3.2,-1.2)))
@cab
def mi24(key="mi24"):
    W1=lerp([(-4.28,.34),(-4.15,.42),(-4.0,.47),(-3.8,.52),(-3.55,.54),(-3.3,.55),(-3.0,.54),(-2.7,.52),(-2.4,.44)]); Y1=lerp([(-4.28,1.86),(-4.0,1.88),(-3.55,1.94),(-3.3,1.99),(-3.0,2.09),(-2.7,2.22),(-2.4,2.36)])
    W2=lerp([(-5.59,.28),(-5.54,.30),(-5.4,.40),(-5.25,.45),(-5.05,.47),(-4.8,.49),(-4.5,.50),(-4.2,.48)]); Y2=lerp([(-5.59,1.50),(-5.4,1.60),(-5.05,1.65),(-4.8,1.68),(-4.5,1.71),(-4.2,1.76)])
    P,G=V(0,2.63,-3.48),V(0,2.12,-4.80); zf1,zb1,zf2,zb2=-4.12,-3.02,-5.42,-4.36
    clip(key,("seat","pilot_l","pilot_r"),[dict(poly=outline(W1,zf1-.13,zb1),y0=1.50,y1=2.35,only=("body",)),dict(poly=outline(W2,zf2-.10,zb2),y0=1.02,y1=1.95,only=("body",))]); c=Cabin(key); c.part("body")
    t=Tub(c,P,zf1,zb1,W1,Y1,"turqr",yc=1.96,front=.22); t.coaming(2.39,.045,.14,arch=.06,drop=.10); f=t.dash(2.375,1.945,13,"turq")
    c.gauge("body",f.sub(-.30,.105),.050,"spd"); c.gauge("body",f.sub(-.30,-.012),.050,"alt"); c.gauge("body",f.sub(-.175,-.012),.044,"vs"); c.gauge("body",f.sub(-.175,.10),.040,"clock"); c.mfd("body",f.sub(-.02,.085),.165,"adi"); c.mfd("body",f.sub(-.02,-.095),.165,"hsi")
    for k,n in enumerate(("rpm","rpm","temp","temp","torq","oil","fuel","oil")): c.gauge("body",f.sub(.135+(k%2)*.092,.118-(k//2)*.088),.036,n)
    c.panel("body",f.sub(.345,.02,.001),.115,"warn_ru",.24,items=False); c.panel("body",f.sub(-.325,-.13,.001),.15,"arms_ru",.105); lights3(c,f,-.16,-.13)
    t.console(-1,RU("fuel","elec","lights","cb")); t.console(1,RU("cdu","radio","arms","oxy")); t.back(2.62,"quilt",.40); seat_heli(c,P); g=P+V(.02,-.56,-.33); stick(c,"stick_l",P+V(0,-1.04,-.36),g); cg=P+V(-.262,-.60,-.20); collective(c,"coll_l",P+V(-.262,-.72,.18),cg); pedals(c,0,P[1]-1.10,zf1-.02); crew(c,P,"heli",("stick_l",g),("coll_l",cg)); hud(c,0,2.39,-4.14,.17,.16,True); c.cyl("body",(.27,2.36,-4.10),(.27,2.44,-4.10),.032,"dark",14,bev=.008)
    t=Tub(c,G,zf2,zb2,W2,Y2,"turqr",xi=.24,yc=1.47,front=.12,floor=1.08); t.coaming(1.86,.045,.12,arch=.05,drop=.18); f=t.dash(1.845,1.43,12,"turq"); hands=scope(c,G,zf2+.02,1.70,.0)
    c.mfd("body",f.sub(-.255,.06),.19,"cam"); c.mfd("body",f.sub(.255,.06),.19,"map"); c.panel("body",f.sub(-.255,-.115,.001),.18,"arms_ru",.12); c.panel("body",f.sub(.255,-.115,.001),.18,"radio_ru",.12); t.console(-1,RU("arms","elec","cb")); t.console(1,RU("cdu","lights","cb")); t.back(2.02,"quilt",.38); seat_heli(c,G,armour=False,floor=1.08); crew(c,G,"heli",hands[0],hands[1]); pedals(c,0,G[1]-1.08,zf2-.02)
    c.finish(extra=hull(key,(-.9,.6,-6),(.9,3,-2.4)))
@cab
def superhind(): mi24("superhind")
@cab
def ah64(key="ah64"):
    W=lerp([(-3.83,.40),(-3.17,.47),(-2.6,.49),(-2.03,.49),(-1.4,.46),(-1.1,.45)]); Y=lerp([(-3.83,1.84),(-3.17,1.90),(-2.6,1.99),(-2.53,2.01),(-2.03,2.15),(-1.4,2.41),(-1.1,2.49)]); P,G=V(0,2.78,-1.86),V(0,2.28,-2.98); zf1,zb1,zf2,zb2=-2.47,-1.42,-3.58,-2.60
    clip(key,("seat","pilot_l","pilot_r"),[dict(poly=outline(W,zf2-.10,zb1),y0=1.18,y1=2.50,only=("body",))]); c=Cabin(key); c.part("body")
    t=Tub(c,P,zf1,zb1,W,Y,"grey",yc=2.06,front=.09,floor=1.10); t.coaming(2.52,.045,.12,arch=.05,drop=.30); f=t.dash(2.505,2.09,12,"dark")
    c.mfd("body",f.sub(-.175,.055),.23,"pfd"); c.mfd("body",f.sub(.175,.055),.23,"map"); c.panel("body",f.sub(-.36,.05,.001),.10,"warn_en",.22,items=False); c.panel("body",f.sub(.36,.05,.001),.10,"warn_en",.22,items=False)
    for k,n in enumerate(("spd","alt","vs","torq")): c.gauge("body",f.sub(-.15+k*.10,-.135),.038,n)
    c.panel("body",f.sub(-.33,-.135,.001),.15,"lights_en",.10); c.panel("body",f.sub(.345,-.135,.001),.15,"radio_en",.10); t.console(-1,EN("fuel","elec","lights","cb")); t.console(1,EN("cdu","radio","arms","cb")); t.back(2.96,"quilt",.36); seat_heli(c,P,mat="fabric"); g=P+V(.02,-.56,-.33); stick(c,"stick_r",P+V(0,-1.04,-.36),g); cg=P+V(-.262,-.60,-.20); collective(c,"coll_r",P+V(-.262,-.74,.18),cg); pedals(c,0,P[1]-1.10,zf1-.0); crew(c,P,"heli",("stick_r",g),("coll_r",cg))
    t=Tub(c,G,zf2,zb2,W,Y,"grey",yc=1.62,front=.10,floor=1.08); t.coaming(2.02,.045,.12,arch=.05,drop=.15); f=t.dash(2.005,1.59,12,"dark"); c.mfd("body",f.sub(-.27,.06),.215,"cam"); c.mfd("body",f.sub(.27,.06),.215,"rad"); hands=scope(c,G,zf2+.02,1.86); c.panel("body",f.sub(-.27,-.125,.001),.17,"arms_en",.115); c.panel("body",f.sub(.27,-.125,.001),.17,"cdu_en",.115)
    t.console(-1,EN("elec","arms","cb")); t.console(1,EN("cdu","lights","cb")); t.back(2.40,"quilt",.38); seat_heli(c,G,armour=False,floor=1.08); crew(c,G,"heli",hands[0],hands[1]); c.finish(extra=hull(key,(-.9,.8,-4.2),(.9,3.2,-1)))
@cab
def rah66(key="rah66"):
    W=lerp([(-3.58,.30),(-2.85,.43),(-2.15,.48),(-1.45,.50),(-.75,.46)]); Y=lerp([(-3.58,1.63),(-2.85,1.81),(-2.15,2.0),(-1.45,2.32),(-.75,2.6)]); P,G=V(0,2.18,-2.68),V(0,2.64,-1.44); c=Cabin(key); c.part("body")
    clip(key,("seat","pilot_l","pilot_r"),[dict(poly=outline(W,-3.42,-1.02),y0=1.08,y1=2.62,only=("body",))])
    for E,n,zf,zb,fr,dr,pg,top in ((P,"_l",-3.29,-2.26,.12,.14,("pfd","map"),2.32),(G,"_r",-2.08,-1.02,.16,.30,("cam","rad"),2.78)):
        t=Tub(c,E,zf,zb,W,Y,"grey",xi=.235,yc=E[1]-.70,front=fr,floor=1.07); t.coaming(E[1]-.27,.045,fr+.02,arch=.05,drop=dr); f=t.dash(E[1]-.285,E[1]-.69,12,"dark"); w=t.w; k=min(.24,w*.62)
        c.mfd("body",f.sub(-k*.56,.05),k,pg[0]); c.mfd("body",f.sub(k*.56,.05),k,pg[1]); c.mfd("body",f.sub(0,-.125),.11,"eng" if n=="_l" else "sto",frame=False); c.panel("body",f.sub(-k*.75,-.135,.001),.13,"lights_en",.095); c.panel("body",f.sub(k*.75,-.135,.001),.13,"radio_en",.095)
        t.console(-1,EN("fuel","elec","cb")); t.console(1,EN(.17,"cdu","arms","cb")); t.back(top,"quilt",.34); seat_heli(c,E,mat="fabric",shell="dark",armour=False,floor=1.07); g=E+V(.30,-.56,-.27); sidestick(c,"stick"+n,g-V(0,.135,0),g); cg=E+V(-.262,-.60,-.20); collective(c,"coll"+n,E+V(-.262,-.72,.18),cg); pedals(c,0,E[1]-1.07,zf+.0,gap=.10); crew(c,E,"heli",("stick"+n,g),("coll"+n,cg))
    c.finish(extra=hull(key,(-1,.7,-4),(1,3.2,-.6)))
GREY=lambda n,l:n+("_rg" if l=="_rg" and n in("elec","fuel","oxy","lights") else "_ru" if l=="_rg" else l)
def skin(key,x,z,part="body"):
    """Highest point of the hull over a place, or None."""
    global _SK
    if _SK.get(0)!=key: Q=obj(key).get(part); T_=np.concatenate([Q[:,[0,1,2],:3],Q[:,[0,2,3],:3]]) if Q is not None else np.zeros((0,3,3)); _SK={0:key,1:T_.astype(np.float64)}
    T=_SK[1]; a,b,c_=T[:,0],T[:,1],T[:,2]; d=(b[:,2]-c_[:,2])*(a[:,0]-c_[:,0])+(c_[:,0]-b[:,0])*(a[:,2]-c_[:,2]); d=np.where(np.abs(d)<1e-12,1e-12,d)
    u=((b[:,2]-c_[:,2])*(x-c_[:,0])+(c_[:,0]-b[:,0])*(z-c_[:,2]))/d; v=((c_[:,2]-a[:,2])*(x-c_[:,0])+(a[:,0]-c_[:,0])*(z-c_[:,2]))/d; w=1-u-v; m=(u>-1e-6)&(v>-1e-6)&(w>-1e-6)
    return float((u*a[:,1]+v*b[:,1]+w*c_[:,1])[m].max()) if m.any() else None
_SK={}
def apron(t,key,front,cutfront):
    """The black skin between the hood and the foot of the windscreen, where the hull has been opened: nobody looks into the nose."""
    c=t.c; z0=t.zf-.03; z1=min(front,t.zf-cutfront)-.03; w1=t.W(z1)+.03; U=np.linspace(-1,1,13); A_=[]
    for u in U: y=skin(key,u*w1,z1); A_.append((u*w1,(y if y is not None else t.Y(z1))+.004,z1))
    w0=t.W(t.zf)*.86; B_=[(u*w0,t.top(u*w0)-.010,z0) for u in U]; R=[]
    for k in np.linspace(0,1,7): R.append([(a[0]*(1-k)+b[0]*k,a[1]*(1-k)+b[1]*k,a[2]*(1-k)+b[2]*k) for a,b in zip(B_,A_)])
    c.grid("body",R,"black",out=(0,1,0))
def jet(key,E,zf,zb,Wt,Yt,ru,drop,deck=.24,dm=None,boxes=(),yfl=None,dy=.0,lay=None,top=None,xi=.25,hudy=True,parts=("body",),throttles=2,side=False,cutfront=.30,back=None,wall=None,mat="fabric",yc=None,bottom=1.10):
    """Single-seat fighter: tub, board, hood, ejection seat, stick, throttle."""
    W,Y=lerp(Wt),lerp(Yt); clip(key,drop,[dict(poly=outline(W,zf-cutfront,zb),y0=E[1]-bottom-.06,y1=E[1]+(back or -.05),only=parts)],boxes); c=Cabin(key); c.part("body"); l="_rg" if dm=="grey" else "_ru" if ru else "_en"; tq=dm or ("turq" if ru else "dark"); wl=wall or ("turqr" if ru else "grey")
    t=Tub(c,E,zf,zb,W,Y,wl,xi=xi,yc=yc,floor=bottom,front=cutfront-.02); t.coaming(E[1]-.25+dy,.045,cutfront+.01,arch=.055,drop=deck); apron(t,key,Wt[0][0],cutfront) if key in COCK else 0; f=t.dash(E[1]-.265+dy,E[1]-.70,13,tq); (lay or layout)(c,f,t,ru,l)
    t.console(-1,[.20,GREY("fuel",l),GREY("elec",l),GREY("oxy",l),GREY("cb",l)]); t.console(1,([.20] if side else [])+[GREY("radio",l),GREY("cdu",l),GREY("lights",l),GREY("cb",l)]); 
    if top: t.back(E[1]+top,"quilt",.30)
    seat_eject(c,E,ru,floor=bottom,mat=mat); pedals(c,0,E[1]-bottom,zf-.03,gap=.105)
    if side: g=E+V(.33,-.545,-.28); sidestick(c,"stick",g-V(0,.14,0),g); c.pillow("body",g+V(.0,-.10,.17),(.035,.022,.11),"leather",e=(.6,.4))
    else: g=E+V(.02,-.56,-.33); stick(c,"stick",E+V(0,-1.04,-.37),g)
    h=E+V(-.335,-.525,-.27); throttle(c,"thr",h-V(0,.18,0),h,throttles); c.box("body",h-V(0,.115,.0),(.055,.025,.15),"dark",bev=.01); 
    crew(c,E,"jet",("stick",g),("thr",h))
    if hudy: hud(c,0,E[1]-.255+dy,zf-.03,.18,.20 if ru else .22,ru)
    c.finish(extra=hull(key,(-1.1,E[1]-1.6,zf-1),(1.1,E[1]+.8,zb+.7),("tail","stab","canard","aileron","flap","elevator","rudder"))); return c
def tandem(key,E1,E2,Wt,Yt,ru,lay=None,wall=None,dm=None,throttles=2,cut=True,bottom=1.10,hudy=True,drop=.24,cutfront=.30,up=-.05):
    """Two seats one behind the other, each with its own board, stick and throttle."""
    W,Y=lerp(Wt),lerp(Yt); S=[(V(*e),e[2]-.65,e[2]+.52,n) for e,n in ((E1,"_l"),(E2,"_r"))]
    if cut: clip(key,("pilot","dash","dash@glass","seat"),[dict(poly=outline(W,zf-cutfront,zb),y0=E[1]-bottom-.06,y1=E[1]+up,only=("body",)) for E,zf,zb,n in S])
    c=Cabin(key); c.part("body"); l="_ru" if ru else "_en"; tq=dm or ("turq" if ru else "dark"); wl=wall or ("turqr" if ru else "grey")
    for E,zf,zb,n in S:
        t=Tub(c,E,zf,zb,W,Y,wl,xi=.25,floor=bottom,front=cutfront-.02); t.coaming(E[1]-.25,.045,cutfront+.01,arch=.055,drop=drop if n=="_l" else .16); apron(t,key,Wt[0][0],cutfront) if n=="_l" and key in COCK else 0; f=t.dash(E[1]-.265,E[1]-.70,13,tq); (lay or layout)(c,f,t,ru,l)
        t.console(-1,[.20,GREY("fuel",l),GREY("elec",l),GREY("oxy",l),GREY("cb",l)]); t.console(1,[GREY("radio",l),GREY("cdu",l),GREY("lights",l),GREY("cb",l)]); t.back(E[1]+.0,"quilt",.30)
        seat_eject(c,E,ru,floor=bottom); pedals(c,0,E[1]-bottom,zf-.03,gap=.105); g=E+V(.02,-.56,-.33); stick(c,"stick"+n,E+V(0,-1.04,-.37),g); h=E+V(-.335,-.525,-.27); throttle(c,"thr"+n,h-V(0,.18,0),h,throttles); c.box("body",h-V(0,.115,.0),(.055,.025,.15),"dark",bev=.01); crew(c,E,"jet",("stick"+n,g),("thr"+n,h))
    if hudy: hud(c,0,E1[1]-.255,S[0][1]-.03,.18,.20 if ru else .22,ru)
    c.finish(extra=hull(key,(-1.1,E1[1]-1.6,S[0][1]-1),(1.1,E1[1]+.8,S[1][2]+.7),("tail","stab","canard","aileron","flap","elevator","rudder"))); return c
def layout(c,f,t,ru,l):
    w=t.w
    if ru:                                                  # Su-47: big screens between round dials
        c.mfd("body",f.sub(-.135,.045),.205,"pfd"); c.mfd("body",f.sub(.105,.045),.205,"rad"); 
        for k,n in enumerate(("mach","alt","vs")): c.gauge("body",f.sub(-w+.075,.115-k*.085),.036,n)
        for k,n in enumerate(("rpm","rpm","temp","temp","fuel","g")): c.gauge("body",f.sub(w-.165+k%2*.083,.115-k//2*.083),.035,n)
        c.panel("body",f.sub(-.135,-.125,.001),.19,GREY("arms",l),.12); c.panel("body",f.sub(.105,-.125,.001),.19,GREY("warn",l),.12,items=False); c.panel("body",f.sub(-w+.085,-.145,.001),.13,GREY("lights",l),.09); lights3(c,f,w-.12,-.150)
    else:
        c.mfd("body",f.sub(-.205,.03),.215,"map"); c.mfd("body",f.sub(.205,.03),.215,"sto"); c.mfd("body",f.sub(0,.085),.15,"adi"); c.mfd("body",f.sub(0,-.085),.15,"hsi")
        for k,n in enumerate(("mach","alt")): c.gauge("body",f.sub(-w+.055,.10-k*.092),.037,n)
        for k,n in enumerate(("rpm","temp","rpm","temp")): c.gauge("body",f.sub(w-.05-(k%2)*0,.115-k*.075),.031,n)
        c.panel("body",f.sub(-.24,-.145,.001),.15,GREY("arms",l),.10); c.panel("body",f.sub(.215,-.145,.001),.17,GREY("warn",l),.10,items=False); lights3(c,f,-w+.06,-.12)
def glass(c,f,t,ru,l):
    """Su-57: two very large screens and a standby instrument."""
    c.mfd("body",f.sub(-.215,.035),.33,"map",.25); c.mfd("body",f.sub(.150,.035),.33,"pfd",.25); c.mfd("body",f.sub(-.035,-.145),.10,"adi",frame=False); c.panel("body",f.sub(-.215,-.15,.001),.16,GREY("arms",l),.105); c.panel("body",f.sub(.17,-.15,.001),.19,GREY("warn",l),.105,items=False)
    lights3(c,f,t.w-.06,-.13)
def wide(c,f,t,ru,l):
    """F-35: one sheet of glass from wall to wall."""
    w=min(.40,t.w-.05); c.box("body",f.at(0,.035,.004),(w+.02,.135,.010),"black",f.R,.008,skip="z"); 
    for k,(x,ww,pg) in enumerate(((-w*.75,w*.49,"map"),(-w*.25,w*.49,"rad"),(w*.25,w*.49,"pfd"),(w*.75,w*.49,"sto"))): c.screen(pg,f.sub(x,.02,.0155),ww,.20)
    c.screen("bar",f.sub(0,.138,.0155),w*2-.01,.028); c.mfd("body",f.sub(0,-.150),.095,"adi",frame=False); c.panel("body",f.sub(-.20,-.15,.001),.15,GREY("arms",l),.10); c.panel("body",f.sub(.20,-.15,.001),.15,GREY("warn",l),.10,items=False); lights3(c,f,-t.w+.05,-.14)
@cab
def a10(): jet("a10",V(0,2.95,-3.95),-4.60,-3.46,[(-5.65,.10),(-5.55,.20),(-5.35,.36),(-5.1,.42),(-4.85,.46),(-4.55,.48),(-4.2,.50),(-3.85,.50),(-3.5,.47),(-3.15,.41),(-2.8,.30)],[(-5.65,2.38),(-4.85,2.40),(-4.55,2.43),(-4.2,2.47),(-3.85,2.52),(-3.5,2.60),(-3.15,2.68),(-2.8,2.76)],False,("pilot","dash","dash@glass"),top=.0)
@cab
def su47(): jet("su47",V(0,3.29,-6.62),-7.27,-6.10,[(-8.85,.08),(-8.7,.21),(-8.5,.34),(-8.2,.42),(-7.9,.47),(-7.65,.50),(-7.35,.52),(-7,.53),(-6.6,.52),(-6.2,.50),(-5.8,.47),(-5.4,.42)],[(-8.85,2.73),(-7.9,2.73),(-7.35,2.75),(-7,2.78),(-6.6,2.82),(-6.2,2.88),(-5.8,2.94),(-5.4,3.01)],True,("pilot","dash","dash@glass"),top=.0)
@cab
def su57(): jet("su57",V(0,2.99,-5.62),-6.27,-5.10,[(-7.65,.10),(-7.5,.21),(-7.3,.34),(-7.05,.42),(-6.8,.46),(-6.6,.48),(-6.3,.51),(-6,.52),(-5.7,.52),(-5.4,.51),(-5,.50),(-4.6,.46),(-4.25,.41)],[(-7.65,2.42),(-6.3,2.41),(-6,2.43),(-5.7,2.45),(-5.4,2.47),(-5,2.51),(-4.6,2.58),(-4.25,2.65)],True,("pilot",),lay=glass,wall="grey",dm="grey",top=.0)
@cab
def f35b(): jet("f35b",V(0,2.70,-4.46),-5.09,-3.98,[(-6.25,.08),(-6.06,.24),(-5.9,.34),(-5.7,.41),(-5.45,.47),(-5.2,.51),(-4.95,.53),(-4.7,.54),(-4.45,.53),(-4.2,.51),(-3.95,.47),(-3.75,.42),(-3.55,.36)],[(-6.25,2.07),(-5.45,2.08),(-5.2,2.10),(-4.95,2.14),(-4.7,2.18),(-4.45,2.23),(-4.2,2.30),(-3.95,2.38),(-3.75,2.47),(-3.55,2.56)],False,("pilot","seat"),boxes=[(-.42,2.16,-6.1,.42,2.78,-5.05,("body",))],lay=wide,side=True,throttles=1,hudy=False,top=.0,wall="black")
COCK=json.load(open("cockpits.json"))                       # sill outlines the hull generators left behind
def fj(key,**k):
    """The bonus fighters: eyes, walls and layout come from jetlib's Canopy.cockpit."""
    j=COCK[key]; E=V(*j["E"]); a=dict(lay={"glass":glass,"wide":wide}.get(j["lay"]),wall=j["wall"] if j["wall"] in ("black","dark","grey","turqr","turq") else None,throttles=j["throttles"],side=j["side"],hudy=j["hudy"],top=.0); a.update(k); jet(key,E,E[2]-.65,E[2]+.52,j["W"],j["Y"],j["ru"],("pilot","dash","dash@glass","seat"),**a)
@cab
def f22(): fj("f22")
@cab
def j20(): fj("j20")
@cab
def rafale(): fj("rafale")
@cab
def typhoon(): fj("typhoon")
@cab
def su25(): fj("su25")
@cab
def su35(): fj("su35")
@cab
def mig29(): fj("mig29")
@cab
def f16(): fj("f16")
@cab
def gripen(): fj("gripen")
@cab
def me262(): fj("me262")
@cab
def spitfire(): fj("spitfire")
@cab
def il2(): fj("il2")
def two(key,dz,dy,**k):
    j=COCK[key]; E=V(*j["E"]); tandem(key,E,E+V(0,dy,dz),j["W"],j["Y"],j["ru"],wall=j["wall"] if j["wall"] in ("black","dark","grey","turqr","turq") else None,throttles=j["throttles"],hudy=j["hudy"],**k)
@cab
def mig31(): two("mig31",1.50,.03,up=.30)
@cab
def f15(): two("f15",1.50,.04)
@cab
def sr71(): two("sr71",1.75,.04,up=.45)
@cab
def mirage4(): tandem("mirage4",V(0,3.35,-8.4),V(0,3.35,-6.45),[(-9.6,.36),(-8,.46),(-5.8,.50)],[(-9.6,2.92),(-5.8,2.94)],False,wall="grey",cut=False)
@cab
def su34():
    W=lerp([(-10.0,.20),(-9.45,.66),(-8.8,.88),(-8.15,.94),(-7.45,.91),(-6.9,.80)]); deck("su34",V(-.42,3.56,-8.05),.92,-7.20,True,"stick",ywall=3.02,wall="dark",prisms=[dict(poly=outline(W,-9.9,-7.22,12,.03),y0=2.90,y1=4.9,only=("body","glove"))])
@cab
def an2():
    def more(c,p,l):                                        # ten folding seats along the walls
        for i in range(10):
            sg=-1 if i%2==0 else 1; e=V(sg*.56,2.40,.35+(i//2)*.72); j=i//2; fold(c,p,sg,(.565,.565,.555,.53,.475)[j],e[1]-.80,e[2],(1.345,1.345,1.345,1.43,1.57)[j],w=.20,d=(.165,.165,.165,.155,.145)[j],h=.56,legs=j<4); crew(c,e,"truck",yaw=-sg*math.pi/2,scale=.88)
    W=lerp([(-2.40,.12),(-2.0,.62),(-1.55,.86),(-1.05,.88),(-.55,.84),(-.2,.76)]); deck("an2",V(-.42,3.24,-1.02),.80,-.16,True,"yoke",ywall=2.70,more=more,prisms=[dict(poly=outline(W,-2.36,-.18,12,.03),y0=2.72,y1=4.0,only=("body",))])
@cab
def b52(): deck("b52",V(-.60,4.75,-17.6),1.26,-15.1,False,"yoke",back=((-.5,4.60,-15.9),(.5,4.60,-15.9)),ywall=4.20)
@cab
def vulcan(): deck("vulcan",V(-.42,4.75,-11.9),.86,-10.95,False,"stick",ywall=4.28)
@cab
def h6(): deck("h6",V(-.45,4.15,-10.9),.98,-8.7,False,"yoke",back=((-.45,4.05,-9.5),(.45,4.05,-9.5)),ywall=3.66)
@cab
def an225():
    def more(c,p,l):
        for i in range(22):
            sg=-1 if i%2==0 else 1; e=V(sg*2.92,3.28,-23.5+(i//2)*2.4); fold(c,p,sg,2.92,e[1]-.80,e[2],2.07,w=.22); crew(c,e,"truck",yaw=-sg*math.pi/2,scale=.9)
    deck("an225",V(-.72,8.12,-33.35),1.72,-32.25,True,"yoke",ywall=7.45,more=more)
@cab
def mig21(): fj("mig21")
@cab
def f18(): fj("f18")
@cab
def f14(): two("f14",1.55,.04)
@cab
def f117(): fj("f117")
@cab
def tu95(): deck("tu95",V(-.50,4.90,-16.65),1.10,-14.7,True,"yoke",back=((-.48,4.82,-15.2),(.48,4.82,-15.2)),ywall=4.40)
@cab
def tu22m():
    W=lerp([(-18.9,.12),(-18.4,.62),(-17.7,.86),(-16.8,.94),(-15.7,.92),(-14.9,.86)]); deck("tu22m",V(-.44,4.63,-17.05),.90,-14.95,True,"stick",back=((-.44,4.63,-15.65),(.44,4.63,-15.65)),ywall=4.12,wall="turqr",prisms=[dict(poly=outline(W,-18.8,-14.98,12,.0),y0=3.55,y1=5.9,only=("body",))])
@cab
def ac130():
    def more(c,p,l):                                        # men at the guns: seats that fold down from the right wall
        for i in range(8): sg=-1 if i%2==0 else 1; e=V(sg*1.30,2.18,1.2+(i//2)*.9); fold(c,p,sg,1.34,e[1]-.80,e[2],1.02); crew(c,e,"truck",yaw=-sg*math.pi/2,scale=.88)
    deck("ac130",V(-.62,3.98,-9.65),1.42,-7.75,False,"yoke",back=((-.9,3.90,-8.3),(.9,3.90,-8.3)),ywall=3.36,more=more)
@cab
def v22():
    def more(c,p,l):
        for i in range(12): sg=-1 if i%2==0 else 1; e=V(sg*.74,1.87,-1.3+(i//2)*.75); fold(c,p,sg,.79,e[1]-.80,e[2],.72,d=.17,h=.58); crew(c,e,"truck",yaw=-sg*math.pi/2,scale=.88)
    W=lerp([(-6.43,.12),(-5.95,.64),(-5.35,.90),(-4.65,1.04),(-4.05,1.06),(-3.6,.90)]); deck("v22",V(-.52,2.31,-5.0),1.0,-3.75,False,"heli",ywall=1.78,more=more,prisms=[dict(poly=outline(W,-6.36,-3.78,12,.0),y0=1.42,y1=3.5,only=("body",))])
@cab
def ka50():
    """One man in the Black Shark."""
    W=lerp([(-3.4,.34),(-2.9,.38),(-2.3,.42),(-1.7,.44),(-1.2,.45)]); Y=lerp([(-3.35,1.86),(-2.35,2.15),(-1.25,2.47)]); P=V(0,2.50,-2.35)
    clip("ka50",(),[dict(poly=outline(W,-3.18,-1.30),y0=1.30,y1=2.70,only=("body",))]); c=Cabin("ka50"); c.part("body"); tub2(c,"ka50",P,-3.02,-1.32,W,Y,("pfd","map"),True,True,"_l",2.72,wall="turqr",dm="turq",dr=.28); c.finish(extra=hull("ka50",(-.9,.7,-4.6),(.9,3.4,-.6)))
@cab
def ah6(): deck("ah6",V(-.32,1.42,-1.10),.62,-.30,False,"heli",ywall=.98,prisms=panes("ah6",("windows@glass",)),fit=dict(low=.84,reach=.46,ahead=.14,up=.37,top=(.62,.46),bottom=(.44,.30),board=.47))
@cab
def fantom(): fj("fantom",dm="grey")
def rows(c,p,f,names,w=.15,gap=.006,h=None):
    """Switch panels side by side, from the left, on frame f."""
    x=0
    for n in names: _,_,pw,ph=UV[n]; hh=h or w*ph/pw; ww=hh*pw/ph if h else w; c.panel(p,f.sub(x+ww/2,0,.001),ww,n,hh); x+=ww+gap
    return x
_air={}
def free(c,x,y,z,ax=1,sg=1):
    """How far it is from this place along an axis (1 up, 2 along the machine) to the glass, its frame or the roof."""
    if c.key not in _air: _air[c.key]=np.concatenate([q[...,:3] for g,q in obj(c.key).items() if not g.endswith("~") and not g.startswith(("flame","link","whip","driver"))]).astype(float)
    Q=_air[c.key]; o=(x,y,z); i,j=((1,2),(0,2),(0,1))[ax]; lo,hi=Q.min(1),Q.max(1); h=9.
    for q in Q[(lo[:,i]<=o[i])&(hi[:,i]>=o[i])&(lo[:,j]<=o[j])&(hi[:,j]>=o[j])&((hi[:,ax]>o[ax]+.006) if sg>0 else (lo[:,ax]<o[ax]-.006))]:
        for a,b,d in((q[0],q[1],q[2]),(q[0],q[2],q[3])):
            n=np.cross(b-a,d-a)
            if abs(n[ax])<1e-9: continue
            s=lambda p,r: (r[i]-p[i])*(o[j]-p[j])-(r[j]-p[j])*(o[i]-p[i]); k=(s(a,b),s(b,d),s(d,a))
            if min(k)>=-1e-9 or max(k)<=1e-9: t=(a[ax]-(n[i]*(o[i]-a[i])+n[j]*(o[j]-a[j]))/n[ax]-o[ax])*sg; h=min(h,t) if t>.006 else h
    return h
def fits(c,x,y,z,h,a,b):
    """Does a thing of this height and half width, half depth stand here without coming through the windscreen?"""
    return all(free(c,x+q*a*.95,y+r*h+.004,z+b,2,-1)>2*b+.008 for q in(-1,0,1) for r in(0,.5,1)) and all(free(c,x+q*a*.95,y,z+r*b)>h+.015 for q in(-1,0,1) for r in(-.9,0,.9)) and min(free(c,x,y+.03,z,0,1),9)>a
def thing(c,p,n,o,a,ru,pick,lean=None):
    """What men leave on top of a dashboard. o: the place it stands on, a: how it is turned."""
    R=rot((0,1,0),a) if lean is None else lean@rot((0,1,0),a); at=lambda x,y,z:V(*o)+R@V(x,y,z); flat=lambda x,y,z:F(at(x,y,z),R@V(1,0,0),R@V(0,0,-1))
    if n=="map":
        c.box(p,at(.012,.003,.006),(.118,.003,.082),"white",R@rot((0,1,0),4),.002); c.box(p,at(0,.0085,0),(.115,.0025,.080),"white",R,.002); c.decal(p,flat(0,.0115,0),.208,.138,"map",3); [c.box(p,at(q,.0118,0),(.0008,.0008,.069),"greym",R,0.,skip="") for q in(-.052,0,.052)]; c.cyl(p,at(-.05,.016,.075),at(.075,.016,.062),.0042,"red",6)
    elif n=="mug":
        m=("white","red","olive","greym")[pick%4]; c.cyl(p,at(0,0,0),at(0,.074,0),.032,m,10,bev=.004); c.cyl(p,at(0,.0742,0),at(0,.0748,0),.026,"leather",10); c.tube(p,[at(.031,.060,0),at(.054,.054,0),at(.054,.028,0),at(.031,.020,0)],.005,m,6,2)
    elif n=="gloves":
        for x,z,t in((0,0,-14),(.085,.012,22)): M=R@rot((0,1,0),t); q=at(x,.016,z); c.pillow(p,q,(.038,.016,.058),"tanseat",M,(.6,.7),10,5); c.pillow(p,q+M@V(-.040,-.002,.012),(.012,.011,.030),"tanseat",M@rot((0,1,0),-28),(.8,.8),6,4); [c.pillow(p,q+M@V(k*.019-.028,-.001,-.070),(.0098,.011,.032),"tanseat",M,(.8,.8),6,4) for k in range(4)]; c.box(p,q+M@V(0,.0,.060),(.036,.013,.014),"strap",M,.004)
    elif n=="fan":
        c.cyl(p,at(0,0,0),at(0,.012,0),.036,"dark",12,.030); c.cyl(p,at(0,.012,0),at(0,.060,0),.007,"metal",6); M=R@rot((1,0,0),-8); q=at(0,.098,0); w=lambda x,y,z:q+M@V(x,y,z); c.cyl(p,w(0,0,-.055),w(0,0,-.012),.022,"dark",10,bev=.005); c.cyl(p,w(0,0,-.012),w(0,0,.010),.011,"greym",8,bev=.003)
        for z,r in((-.016,.058),(.014,.058),(.018,.034)): c.tube(p,[w(math.cos(t)*r,math.sin(t)*r,z) for t in np.linspace(0,2*math.pi,15)],.0019,"metal",4,1)
        for t in np.linspace(0,2*math.pi,9)[:-1]: c.tube(p,[w(math.cos(t)*.012,math.sin(t)*.012,.018),w(math.cos(t)*.058,math.sin(t)*.058,.014),w(math.cos(t)*.058,math.sin(t)*.058,-.016),w(math.cos(t)*.022,math.sin(t)*.022,-.020)],.0013,"metal",3,1)
        for k in range(3): t=k*120+pick*17; B=M@rot((0,0,1),t); c.box(p,q+B@V(.030,0,0),(.021,.015,.0016),"orange",B@rot((1,0,0),28),.001)
    elif n=="radio":
        c.box(p,at(0,.017,0),(.031,.017,.070),"dark",R,.005); c.cyl(p,at(.018,.018,-.070),at(.018,.020,-.215),.0055,"rubber",7,.004); c.cyl(p,at(-.012,.018,-.070),at(-.012,.018,-.084),.008,"gripr",8); c.box(p,at(0,.0345,-.030),(.020,.0012,.014),"greym",R,.001); [c.box(p,at(0,.0345,.008+k*.008),(.019,.0010,.0018),"black",R,0.) for k in range(6)]; c.box(p,at(-.0325,.019,-.02),(.002,.007,.016),"orange",R,.001)
    elif n=="helmet":
        c.pillow(p,at(0,.028,0),(.122,.108,.145),"helmet",R,(.92,.92),16,9); c.tube(p,[at(math.cos(t)*.1235,.032,math.sin(t)*.1465) for t in np.linspace(0,2*math.pi,19)],.0055,"olive",5,1); c.strap(p,[at(-.09,.075,-.118),at(-.03,.128,-.030),at(.03,.128,.030),at(.09,.075,.118)],.018,"strap",R@V(.7,0,-.7),(0,1,0)); c.box(p,at(-.126,.040,.03),(.004,.012,.020),"dark",R,.002)
    elif n=="papers":
        c.box(p,at(0,.004,0),(.088,.004,.122),"leather",R,.002); c.box(p,at(.001,.0092,.008),(.078,.0012,.106),"white",R,.0005); [c.box(p,at(-.008-.010*(k%3),.0107,-.066+k*.016),(.052-.010*(k%3),.0006,.0017),"dark",R,0.) for k in range(8)]; c.box(p,at(.045,.0108,.088),(.018,.0006,.010),"red",R,0.); c.box(p,at(0,.0125,-.108),(.034,.0060,.012),"metal",R,.003); c.cyl(p,at(.090,.013,-.04),at(.084,.013,.085),.0040,"yellow",6)
    elif n=="cactus":
        c.cyl(p,at(0,0,0),at(0,.040,0),.023,"orange",10,.031); c.cyl(p,at(0,.036,0),at(0,.046,0),.034,"orange",10); c.cyl(p,at(0,.0462,0),at(0,.0468,0),.028,"leather",10); c.pillow(p,at(0,.080,0),(.019,.042,.019),"oliver",R,(1,.8),8,6); c.pillow(p,at(.026,.082,0),(.0095,.020,.0095),"oliver",R,(1,.8),6,5); c.pillow(p,at(.004,.121,0),(.008,.006,.008),"red",R,(1,1),6,4)
        for t in np.linspace(0,2*math.pi,7)[:-1]: [c.box(p,at(math.cos(t)*.0195,.066+.016*k,math.sin(t)*.0195),(.0012,.0012,.0012),"white",R,0.) for k in range(3)]
    elif n=="thermos":
        c.cyl(p,at(-.125,.034,0),at(.085,.034,0),.033,("olive","red","sand")[pick%3],12,bev=.006); c.cyl(p,at(.085,.034,0),at(.140,.034,0),.028,"metal",12,bev=.005); [c.cyl(p,at(q,.034,0),at(q+.008,.034,0),.0345,"metal",12) for q in(-.118,.070)]; c.tube(p,[at(-.09,.064,.010),at(-.06,.084,.016),at(.02,.084,.016),at(.05,.064,.010)],.0045,"black",6,2); [c.box(p,at(q,.006,0),(.010,.006,.036),"rubber",R,.002) for q in(-.08,.04)]
    elif n=="glass":
        for sg in(-1,1): c.cyl(p,at(sg*.033,.030,.045),at(sg*.033,.030,-.065),.020,"dark",10,.029); c.cyl(p,at(sg*.033,.030,.045),at(sg*.033,.030,.068),.015,"rubber",8,.018); c.cyl(p,at(sg*.033,.030,-.0655),at(sg*.033,.030,-.0662),.024,"lens",10)
        c.box(p,at(0,.032,.010),(.018,.008,.030),"dark",R,.003); c.cyl(p,at(0,.040,.022),at(0,.048,.022),.010,"gripr",8); c.tube(p,[at(-.05,.03,.02),at(-.09,.006,.06),at(-.02,.005,.105),at(.07,.006,.08),at(.05,.03,.02)],.0034,"strap",5,4)
    elif n=="duck":
        R=R@rot((0,1,0),180); m=("yellow","yellow","red","white")[pick%4]; at=lambda x,y,z:V(*o)+R@V(x,y,z); c.pillow(p,at(0,.021,.004),(.027,.021,.034),m,R,(.9,.85),12,7); c.pillow(p,at(0,.030,.037),(.012,.010,.012),m,R@rot((1,0,0),-35),(.9,.8),6,4); c.pillow(p,at(0,.054,-.015),(.019,.018,.019),m,R,(.95,.95),12,7); c.pillow(p,at(0,.049,-.036),(.010,.0045,.011),"orange",R,(.7,.7),8,5); [c.box(p,at(sg*.0105,.060,-.0305),(.0026,.0036,.0016),"black",R@rot((0,1,0),-sg*22),.0006) for sg in(-1,1)]; [c.pillow(p,at(sg*.026,.024,.008),(.006,.011,.018),m,R@rot((1,0,0),-14),(.8,.8),6,4) for sg in(-1,1)]
    elif n=="shades":
        m=("red","orange","white","turq")[pick%4]
        for sg in(-1,1): c.pillow(p,at(sg*.034,.018,-.03),(.027,.016,.0035),m,R,(.55,.55),10,5); c.pillow(p,at(sg*.034,.018,-.0325),(.022,.012,.0035),"visor",R,(.6,.6),10,5); c.tube(p,[at(sg*.060,.026,-.03),at(sg*.058,.020,.045),at(sg*.050,.004,.072)],.0026,m,5,3)
        c.cyl(p,at(-.010,.022,-.031),at(.010,.022,-.031),.0026,m,5)
    elif n=="phone":
        m=("red","turq","yellow","greym")[pick%4]; c.box(p,at(0,.0045,0),(.037,.0045,.077),m,R,.004); c.box(p,at(0,.0094,0),(.033,.0008,.072),"black",R,.0006); c.decal(p,flat(0,.0105,0),.060,.132,"visor",1); c.tube(p,[at(.0,.005,.078),at(.012,.004,.100),at(.050,.004,.104),at(.085,.004,.080)],.0020,"white",4,3)
    elif n=="cup":
        c.cyl(p,at(0,0,0),at(0,.092,0),.027,"white",12,.037); c.cyl(p,at(0,.030,0),at(0,.066,0),.0313,("tanseat","turq","red")[pick%3],12,.0352,cap=False); c.cyl(p,at(0,.092,0),at(0,.099,0),.039,"gripr",12,bev=.002); c.cyl(p,at(0,.099,0),at(0,.104,0),.030,"gripr",12); c.box(p,at(0,.1045,.018),(.006,.0006,.003),"black",R,0.)
    elif n=="napkins":
        m=("turq","red","yellow")[pick%3]; c.box(p,at(0,.030,0),(.062,.030,.105),m,R,.006); c.box(p,at(0,.0605,0),(.018,.0008,.060),"white",R,0.); c.pillow(p,at(0,.072,0),(.030,.020,.042),"white",R@rot((0,1,0),20),(1,1),8,5); c.pillow(p,at(.006,.086,.010),(.016,.018,.022),"white",R@rot((0,0,1),25),(1,1),6,4)
    elif n=="dog":
        m=("tanseat","leather","white")[pick%3]; R=R@rot((0,1,0),180); at=lambda x,y,z:V(*o)+R@V(x,y,z); c.box(p,at(0,.036,.018),(.018,.016,.030),m,R,.004); [c.box(p,at(sx*.012,.011,.018+sz*.022),(.0055,.011,.0055),m,R,.0015) for sx in(-1,1) for sz in(-1,1)]; c.cyl(p,at(0,.046,-.008),at(0,.058,-.016),.006,"metal",6); c.box(p,at(0,.071,-.024),(.018,.016,.017),m,R,.004); c.box(p,at(0,.064,-.046),(.009,.008,.008),m,R,.002); c.box(p,at(0,.069,-.0545),(.004,.003,.0015),"black",R,0.); [c.box(p,at(sg*.009,.077,-.0415),(.0026,.0030,.0010),"black",R,0.) for sg in(-1,1)]; [c.box(p,at(sg*.0205,.072,-.020),(.0035,.014,.008),"leather",R@rot((0,0,1),sg*10),.0015) for sg in(-1,1)]; c.box(p,at(0,.055,-.018),(.0125,.0028,.0115),"red",R,.001); c.tube(p,[at(0,.046,.047),at(0,.060,.060),at(0,.072,.060)],.004,m,5,2)
    elif n=="tin":
        c.cyl(p,at(0,0,0),at(0,.052,0),.037,"metal",12,bev=.003); c.cyl(p,at(0,.008,0),at(0,.044,0),.0378,("yellow","red","turq")[pick%3],12,cap=False); c.cyl(p,at(0,.052,0),at(0,.0525,0),.032,"greym",12); c.cyl(p,at(.010,.040,.0),at(.052,.098,-.018),.0035,"metal",5); c.pillow(p,at(.056,.104,-.020),(.009,.012,.004),"metal",R,(1,1),6,4)
THINGS=dict(map=(.01,.13,.10),mug=(.08,.05,.04),gloves=(.035,.11,.10),fan=(.165,.07,.06),radio=(.035,.05,.10),helmet=(.14,.13,.15),papers=(.015,.10,.13),cactus=(.13,.04,.04),thermos=(.085,.15,.04),glass=(.055,.07,.08),tin=(.10,.05,.05),duck=(.075,.035,.05),shades=(.036,.07,.08),phone=(.012,.05,.09),cup=(.105,.04,.04),napkins=(.10,.065,.108),dog=(.09,.03,.06))     # height, half the width, half the depth
CIVIL=("duck","shades","phone","cup","napkins","dog","papers","map","mug","cactus"); ARMYS=("map","mug","gloves","radio","papers","cactus","thermos","glass","tin","fan","helmet")
def rays(T,o,d,far):
    """Does anything stand between o and o+d*far? T: triangles."""
    e1,e2=T[:,1]-T[:,0],T[:,2]-T[:,0]; h=np.cross(d,e2); a=(e1*h).sum(1); ok=np.abs(a)>1e-10; f=np.where(ok,1/np.where(ok,a,1),0); s=o-T[:,0]; u=f*(s*h).sum(1); q=np.cross(s,e1); v=f*(q@d); t=f*(e2*q).sum(1); return bool((ok&(u>-1e-6)&(v>-1e-6)&(u+v<1+1e-6)&(t>1e-4)&(t<far)).any())
def dashtop(c,key,w,e,kind,own=False):
    """A car whose dashboard is part of its hull: the things are laid where the board is flat enough, in sight of the driver and clear of the glass."""
    R=obj(key); tri=lambda q:np.concatenate([q[:,[0,1,2]],q[:,[0,2,3]]]); A_=[(g,q[...,:3].astype(float)) for g,q in R.items() if not g.endswith("~") and not g.startswith(("flame","link","whip","driver","wheel","swheel","disc"))]; A_=A_+[("own",np.array([q[0] for q in c.q["body"]],float))] if own else A_; T=np.concatenate([tri(q) for g,q in A_]); S_=np.concatenate([tri(q) for g,q in A_ if "@glass" not in g and not g.startswith("door")])
    near=lambda Q,z0,z1:Q[(Q[...,2].max(1)>z0)&(Q[...,2].min(1)<z1)&(np.abs(Q[...,0]).min(1)<1.3)&(Q[...,1].max(1)>w[1]-.35)&(Q[...,1].min(1)<e[1]+.35)]; T=near(T,w[2]-1.0,e[2]+.1); S_=near(S_,w[2]-.9,w[2]+.1)
    n=np.cross(S_[:,1]-S_[:,0],S_[:,2]-S_[:,0]); l=np.linalg.norm(n,axis=1); n/=np.maximum(l,1e-12)[:,None]; up=(np.abs(n[:,1])>.90)&(l>1e-9); S_,n=S_[up],n[up]; n*=np.sign(n[:,1])[:,None]; st=.02; X=np.arange(-1.1,1.101,st); Z=np.arange(w[2]-.85,w[2]+.02,st); H=np.full((len(X),len(Z)),np.nan); eyes=[V(*e),V(-e[0],e[1],e[2])]
    for a,b in zip(S_,n):                                                                      # heights of everything flat that looks up
        x0,x1=a[:,0].min(),a[:,0].max(); z0,z1=a[:,2].min(),a[:,2].max(); I=np.nonzero((X>=x0)&(X<=x1))[0]; J=np.nonzero((Z>=z0)&(Z<=z1))[0]
        if not len(I) or not len(J): continue
        gx,gz=np.meshgrid(X[I],Z[J],indexing="ij"); s=lambda p,r:(r[0]-p[0])*(gz-p[2])-(r[2]-p[2])*(gx-p[0]); k0,k1,k2=s(a[0],a[1]),s(a[1],a[2]),s(a[2],a[0]); m=((k0>=-1e-9)&(k1>=-1e-9)&(k2>=-1e-9))|((k0<=1e-9)&(k1<=1e-9)&(k2<=1e-9)); y=a[0][1]-(b[0]*(gx-a[0][0])+b[2]*(gz-a[0][2]))/b[1]; m&=(y>w[1]-.16)&(y<e[1]-.10); q=H[np.ix_(I,J)]; q=np.where(m&(np.isnan(q)|(y>q)),y,q); H[np.ix_(I,J)]=q
    for i,j in zip(*np.nonzero(~np.isnan(H))):                                                 # only what is inside, in sight of a man
        o=V(X[i],H[i,j]+.02,Z[j]); ey=eyes[0] if abs(X[i]-e[0])<abs(X[i]+e[0]) else eyes[1]; d=ey-o; L_=np.linalg.norm(d)
        if rays(T,o,d/L_,L_-.05): H[i,j]=np.nan
    c.room=int((~np.isnan(H)).sum()); rng=np.random.default_rng(sum(ord(q)*(i+5) for i,q in enumerate(key))); names=[q for q in (CIVIL if kind in("civil","work") else ARMYS)]; names=[names[i] for i in rng.permutation(len(names))]; names=names if rng.random()<.4 else [q for q in names if q!="cactus"]; done=[]; spots=sorted(((i,j) for i,j in zip(*np.nonzero(~np.isnan(H)))),key=lambda q:(H[q]<w[1]-.07,-Z[q[1]]+.05*rng.random()))
    for nm in names:
        h,a,b=THINGS[nm]; best=None; flat_=nm in("map","papers","gloves","phone","shades","duck","radio")
        for turn in(0,90):
            a1,b1=(b,a) if turn else (a,b); ia,ib=max(1,int(math.ceil((a1-.01)/st))),max(1,int(math.ceil((b1-.01)/st)))
            for i,j in spots[::2]:
                x,z=X[i],Z[j]
                if abs(x-w[0])<.24+a1 and (h>.035 or own and z+b1>w[2]-.33) or abs(x)>1.05-a1 or any(abs(x-q[0])<a1+q[2]+.03 and abs(z-q[1])<b1+q[3]+.02 for q in done) or i-ia<0 or i+ia>=len(X) or j-ib<0 or j+ib>=len(Z): continue
                P=H[i-ia:i+ia+1,j-ib:j+ib+1]
                if np.isnan(P).any(): continue
                gx,gz=np.meshgrid(X[i-ia:i+ia+1]-x,Z[j-ib:j+ib+1]-z,indexing="ij"); M=np.c_[gx.ravel(),gz.ravel(),np.ones(gx.size)]; k,_,_,_=np.linalg.lstsq(M,P.ravel(),rcond=None); res=np.abs(M@k-P.ravel()).max(); tilt=math.degrees(math.atan(math.hypot(k[0],k[1])))
                if res>.009 or tilt>(17 if flat_ else 6.5) or not all(free(c,x+q*a1*.9,k[2]+.012,z+r*b1*.9)>h+.012 for q in(-1,0,1) for r in(-1,0,1)) or not all(free(c,x+q*a1*.9,k[2]+.012+r*h,z+b1,2,-1)>2*b1+.006 for q in(-1,0,1) for r in(0,1)) or min(free(c,x,k[2]+.02+r*h,z+q*b1*.8,0,sg) for sg in(-1,1) for r in(0,.9) for q in(-1,0,1))<a1+.012: continue
                best=(x,z,a1,b1,k,turn); break
            if best: break
        if not best: continue
        x,z,a1,b1,k,turn=best; N_=nz(V(-k[0],1,-k[1])); ax=np.cross((0,1,0),N_); tilt=rot(ax,math.degrees(math.asin(min(1,np.linalg.norm(ax))))) if np.linalg.norm(ax)>1e-6 else np.eye(3); thing(c,"body",nm,(x,k[2]+.0015,z),turn+rng.uniform(-13,13),True,int(rng.integers(0,12)),tilt); done.append((x,z,a1,b1))
        if len(done)>=5: break
    c.things=len(done)
def topping(c,x0,x1,E,yd,zfr,zf,roof,ru=True,mates=()):
    """The top of the dashboard: air for the windscreen, a seam, a mat and what the crew has thrown there."""
    p="body"; D=zf-.03-zfr; Y=lambda z:float(np.interp(z,(zfr+.01,(zfr+zf)/2-.04,zf-.03,zf+.012),(yd+.01,yd+.018,yd+.008,yd-.012))); mid=(x0+x1)/2; W=x1-x0; rng=np.random.default_rng(sum(ord(q)*(i+5) for i,q in enumerate(c.key)))
    if D<.085 or W<1.: return
    small=D<.165; edge=.060 if not small else .034
    z=zfr+min(.075,D*.24); w=min(.21,W*.17); hb=min(.028,D*.10)
    for _ in range(5):                                                                          # under the glass, never through it
        if all(.02<free(c,mid+sg*W*.25+q*w*.97,Y(z)+.012,z-hb)<5 for sg in(-1,1) for q in(-1,1)): break
        z+=.015
    zv=z
    for sg in(-1,1) if not small else ():
        X=mid+sg*W*.25; c.box(p,(X,Y(z)+.002,z),(w,.006,hb+.007),"floor",bev=.003); c.quad(p,(X-w+.008,Y(z)+.0086,z-hb),(X+w-.008,Y(z)+.0086,z-hb),(X+w-.008,Y(z)+.0086,z+hb),(X-w+.008,Y(z)+.0086,z+hb),"black",out=(0,1,0)); n=int((2*w-.02)/.026)
        for k in range(n): c.box(p,(X-w+.022+k*(2*w-.044)/(n-1),Y(z)+.0095,z),(.0036,.0022,hb),"floor",bev=0.)
    z=zf-edge; c.box(p,(mid,Y(z)+.0012,z),(W/2-.02,.0016,.0022),"strap",bev=0.); c.box(p,(mid,Y(z-.012)+.0012,z-.012),(W/2-.02,.0016,.0022),"strap",bev=0.)
    left=min(zv+hb+.02,zf-edge-.064) if not small else zfr+.018; z=(left+zf-edge-.020)/2; deep=(zf-edge-.020-left)/2; over=1.3 if not small else 2.2
    if deep<.018: return
    dr=E[0]; side=1 if dr<=0 else -1; far=x1-.17 if side>0 else -(x0+.17); xs=[]; u=side*dr+.36
    names=[n for n in ARMYS if ru or n!="fan"]; names=[names[i] for i in rng.permutation(len(names))]; put=set(); lie=side*(side*dr+.36+far)/2; half=(far-side*dr-.36)/2
    if half>.12: c.box(p,(lie,Y(z)+.0015,z),(half,.0032,deep),"rubber",bev=.002); top=Y(z)+.0047
    else: top=Y(z)
    for n in names+names:
        h,a,b=THINGS[n]; over=1.3 if not small or n in('map','papers','gloves','helmet') else 2.2; turn=90 if b>deep*over and a<=deep*over else 0; a,b=(b,a) if turn else (a,b); zz=min(z,zf-edge-.020-b) if b<deep else z; zz=zf-.014-b if small else max(zz,zf-edge-.020-b) if h>.07 else zz
        if n in put or b>max(deep*over,.041) or u+2*a>far+.05 or not b<=(zf-.014-left+.03)/2*1.25: continue
        zz=next((q for q in(zz,(zz+zf-.014-b)/2,zf-.014-b) if q+b<=zf-.010 and fits(c,side*(u+a),top,q,h,a,b)),None)
        if zz is None: continue
        put.add(n); thing(c,p,n,(side*(u+a),top,zz),turn+rng.uniform(-16,16)*min(1,deep/max(b,.01)),ru,int(rng.integers(0,12))); u+=2*a+.05
    if roof-E[1]>.16 and ru is not None:                                                       # a pennant under the roof
        X=mid if abs(E[0])>.4 else mid+.42; y=roof-.035; zq=next((q for q in(zf+.20,zf+.26,zf+.32,zf+.38,zf+.44) if free(c,X,roof-.20,q)>.17),zf+.44); c.cyl(p,(X-.040,y-.030,zq),(X+.040,y-.030,zq),.003,"metal",6); c.tube(p,[(X-.036,y-.030,zq),(X,y+.012,zq),(X+.036,y-.030,zq)],.0016,"strap",4,1)
        for s in(-1,1): P=[(-.036,0),(.036,0),(.036,-.075),(-.036,-.075)]; c.quad(p,*[(X+a,y-.032+b,zq+s*.0012) for a,b in P],"red",out=(0,0,s)); c.quad(p,(X-.036,y-.107,zq+s*.0012),(X+.036,y-.107,zq+s*.0012),(X+.001,y-.135,zq+s*.0012),(X-.001,y-.135,zq+s*.0012),"red",out=(0,0,s)); [c.tube(p,[(X+a,y-.068+b,zq+s*.0026) for a,b in q],.0016,"yellow",4,1) for q in([(math.sin(t)*.026,math.cos(t)*.026) for t in np.linspace(0,2*math.pi,7)],[(-.012,-.012),(-.012,.012),(0,-.002),(.012,.012),(.012,-.012)])]
def cell(c,x0,x1,E,zfr,zbk,fl,roof,win,wall="oliver",dashm="dark",ru=True,drive=True,ops=(),mates=(),door=None,cluster=True,ydash=.36,zf=None,seatmat="tanseat",roofm="quilt",back="quilt",wheelr=.205,mid=True,backtop=None,yknee=.34,ri=None,wd=0.,rz=.27):
    """Inside of a lorry's cab between x0 and x1: floor, linings, dashboard with the driver's dials, wheel, seats, roof. ops: screens of the man beside him."""
    p="body"; x,y,z=E; l="_ru" if ru else "_en"; zf=z-.63 if zf is None else zf; yd=y-ydash; m=.012
    c.quad(p,(x0,fl,zfr),(x1,fl,zfr),(x1,fl,zbk),(x0,fl,zbk),"rubber",out=(0,1,0)); ri=ri or (.10 if x1-x0>1 else .05); c.quad(p,(x0+ri,roof-.01,zf+rz),(x1-ri,roof-.01,zf+rz),(x1-ri,roof-.01,zbk),(x0+ri,roof-.01,zbk),roofm,out=(0,-1,0)); back and c.quad(p,(x0,backtop or roof,zbk),(x1,backtop or roof,zbk),(x1,fl,zbk),(x0,fl,zbk),back,out=(0,0,-1)); c.quad(p,(x0,yd-.05,zfr+m),(x1,yd-.05,zfr+m),(x1,fl,zfr+m),(x0,fl,zfr+m),"dark",out=(0,0,1))
    if back: c.box(p,((x0+x1)/2,fl+.35,zbk-.02),((x1-x0)/2-.02,.012,.012),"metal",bev=.003)
    for sg,X in ((1,x0),(-1,x1)):                           # what is not door
        d=door and door.get(-sg); a,b=(d or (0,0))[:2]
        for za,zb in ((zfr,a),(b,zbk)) if d else ((zfr,zbk),):
            if abs(zb-za)>.03: c.quad(p,(X+sg*m,win,za),(X+sg*m,win,zb),(X+sg*m,fl,zb),(X+sg*m,fl,za),wall,out=(sg,0,0))
        if d:                                              # lining, pocket, armrest and handle that swing with it
            n=c.part("door_l" if sg>0 else "door_r",d[2],(0,1,0)); X2=X+sg*.020; c.quad(n,(X2,win-.02,a+.02),(X2,win-.02,b-.02),(X2,fl+.04,b-.02),(X2,fl+.04,a+.02),wall,out=(sg,0,0)); zc=(a+b)/2; c.box(n,(X2+sg*.012,win-.05,zc),(.014,.022,(b-a)/2-.04),"dark",bev=.006); c.pillow(n,(X2+sg*.035,win-.22,zc+.05),(.035,.028,.16),"leather",e=(.6,.4)); c.box(n,(X2+sg*.012,win-.16,zc-.02),(.008,.05,.05),"dark",bev=.004); c.box(n,(X2+sg*.026,win-.145,zc-.02),(.006,.010,.045),"metal",bev=.003); c.box(n,(X2+sg*.03,fl+.20,zc),(.030,.10,(b-a)/2-.10),"dark",bev=.010,top=(1.0,1.0)); c.lathe(n,(X2+sg*.0,win-.30,a+.16),(sg,0,0),[(0,.028),(.015,.028),(.02,.012),(.03,.012)],"dark",12); c.tube(n,[(X2+sg*.028,win-.30,a+.16),(X2+sg*.030,win-.36,a+.20)],.007,"metal",7,1); c.pillow(n,(X2+sg*.04,win-.365,a+.20),(.014,.014,.014),"black",e=(1,1))
    # dashboard: one profile from wall to wall
    X=np.linspace(x0+m,x1-m,max(3,int((x1-x0)/.18))); pr=[(yd+.01,zfr+.01),(yd+.018,(zfr+zf)/2-.04),(yd+.008,zf-.03),(yd-.012,zf+.012),(yd-.032,zf+.010)]; c.grid(p,[[(q,a,b) for q in X] for a,b in pr],"black",out=(0,1,.2)); c.quad(p,(x0+m,yd-.03,zf+.008),(x1-m,yd-.03,zf+.008),(x1-m,yd-.25,zf-.045),(x0+m,yd-.25,zf-.045),dashm,out=(0,.2,1)); c.quad(p,(x0+m,yd-.25,zf-.045),(x1-m,yd-.25,zf-.045),(x1-m,yd-yknee,zfr+.05),(x0+m,yd-yknee,zfr+.05),dashm,out=(0,-1,.3))
    f=F(((x0+x1)/2,yd-.14,zf-.017)); M=rot((1,0,0),-13.5); f.r,f.u,f.n=M@f.r,M@f.u,M@f.n
    if drive:
        X0=x-f.o[0]; w=.235 if x1-x0>.8 else .22
        if cluster:                                        # hood and dials
            T=np.linspace(math.pi*.02,math.pi*.98,13); G=[[f.at(X0+math.cos(t)*(w+o),-.10+math.sin(t)**.7*(.215+o),k) for t in T] for o,k in ((.0,.0),(.004,.085),(.012,.09),(.016,.075),(.018,-.05))]; c.grid(p,G,"black",out=f.u)
            c.quad(p,f.at(X0-w,.10,.004),f.at(X0+w,.10,.004),f.at(X0+w,-.105,.004),f.at(X0-w,-.105,.004),"black",out=f.n); c.gauge(p,f.sub(X0-w*.50,.018,.006),.060 if w>.23 else .054,"kmh","spd"); c.gauge(p,f.sub(X0+w*.50,.018,.006),.060 if w>.23 else .054,"trpm","rpm")
            for k,n in enumerate(("fuel","temp","oil","air")): c.gauge(p,f.sub(X0+(k-1.5)*w*.44,-.078,.006),.026,n)
            for k,(col,kd) in enumerate((([60,255,90],"on"),([255,60,40],"brake"),([80,140,255],"lights"),([255,190,40],"fuel"))): c.lamp(p,f.sub(X0-.03+k*.020,.075,.006),.0045,col,kd)
        ax=V(0,.78,.63); o=V(x,y-.515-wd,z-.475); rim=wheel(c,"swheel",o,ax,wheelr,"leather"); c.cyl(p,o-nz(ax)*.05,o-nz(ax)*.34,.030,"dark",14,.034); c.cyl(p,o-nz(ax)*.10,o-nz(ax)*.22,.042,"dark",14,bev=.01)
        for sg in (-1,1): c.cyl(p,o-nz(ax)*.12,o-nz(ax)*.12+V(sg*.16,.015,.0),.006,"dark",7,.009)
        crew(c,E,"truck",("swheel",rim(35)),("swheel",rim(145)))
        for k,(dx,w2) in enumerate(((-.16,.035),(-.02,.040),(.12,.028))): R=rot((1,0,0),-38); q=V(x+dx,fl+.15,max(zfr+.12,z-.80)); c.box(p,q,(w2,.055,.007),"metal",R,.003); c.box(p,q+R@V(0,0,.009),(w2*.9,.048,.004),"rubber",R,.002); c.cyl(p,q,q+V(0,.10,-.12),.009,"metal",8)
        seat_truck(c,E,mat=seatmat,floor=y-fl)
    for e in mates: seat_truck(c,e,mat=seatmat,floor=e[1]-fl); crew(c,e,"truck")
    for (dx,dy,w2,h2,pg) in ops: c.mfd(p,f.sub(dx,dy,.002),w2,pg,h2)
    c.f=f
    if drive and cluster: topping(c,x0,x1,E,yd,zfr,zf,roof,ru,mates)
    for e in ([E] if drive else [])+list(mates): roof-y>.16 and c.box(p,(e[0],roof-.055,zf+rz+.06+(.06 if rz>.3 else 0)),(.19,.010,.075),"dark",rot((1,0,0),28),.008); c.box(p,(e[0] if roof-y>.16 else (x0+x1)/2,roof-.02,z-.05),(.05,.012,.03),"white",bev=.006)
    return f
def boxup(c,p,o,h,mat="dark",bev=.012): c.box(p,o,h,mat,bev=bev)
def door_of(key,n,za,zb): j=json.load(open(A+"/meshes/"+key+"_parts.json")); return (za,zb,j.get("parts",j)[n]["pivot"])
def rig(key,E,x,zfr,zbk,fl,roof,win,da,db,ru,ops,wall,dashm,mates,extra=None,**k):
    clip(key,("driver","inside")); c=Cabin(key); c.part("body"); l="_ru" if ru else "_en"
    f=cell(c,-x,x,E,zfr,zbk,fl,roof,win,wall,dashm,ru,ops=ops,mates=mates,door={-1:door_of(key,"door_l",da,db),1:door_of(key,"door_r",da,db)},**k)
    if extra: extra(c,f,l)
    seals(c,key,x,fl,roof,(da,db),win,("door_l","door_r")); c.part("body"); c.finish(extra=hull(key,(-x-.4,fl-.4,zfr-.6),(x+.4,roof+.4,zbk+.4),("table","cage","pod","cap","jack","radar","track","mast0","mast1","mast2","head"))); return c
def tunnel(c,E,l,x=0.,z0=None,z1=None,h=.30,fl=0.,names=("radio","elec"),w=.13):
    """Box between the seats: gear lever, hand brake, switches."""
    p="body"; z0=E[2]-.56 if z0 is None else z0; z1=E[2]+.10 if z1 is None else z1; c.box(p,(x,fl+h/2,(z0+z1)/2),(w,h/2,(z1-z0)/2),"dark",bev=.02); lever(c,p,(x-.03,fl+h+.01,z0+.16),(x-.06,fl+h+.30,z0+.24)); lever(c,p,(x+.07,fl+h+.01,z0+.20),(x+.075,fl+h+.18,z0+.25),"red",.006); zz=z0+.32
    for n in names: c.panel(p,F((x,fl+h+.006,zz+.075),(1,0,0),(0,0,-1)),.19,n+l); zz+=.15
@cab
def himars():
    E=V(-.72,2.34,-2.16)
    def ex(c,f,l):
        tunnel(c,E,l,-.36,fl=1.13,names=("cb",),w=.09); c.panel("body",f.sub(-.19,-.01,.002),.19,"truck_en"); c.panel("body",f.sub(-.19,-.085,.002),.15,"lights_en",.07); c.panel("body",f.sub(.16,.0,.002),.24,"fire_ctl",.19); c.panel("body",f.sub(.98,.0,.002),.15,"radio_en"); y=rack(c,"body",F((0,1.36,-1.47),(1,0,0),(0,1,0)) if 0 else rackf(0,1.40,-1.47),("radio_en","elec_en","radio_en")); extinguisher(c,"body",(-1.02,1.16,-1.50)); handset(c,"body",(.34,1.75,-1.49),rot((0,1,0),180)); c.tube("body",[(-1.05,2.76,-2.6),(-1.05,2.72,-2.0),(-1.05,2.76,-1.5)],.010,"black",8)
    rig("himars",E,1.12,-3.43,-1.43,1.13,2.78,1.93,-3.0,-1.62,False,((.62,.0,.30,.215,"map"),),"sand","dark",(V(0,2.34,-2.10),V(.72,2.34,-2.16)),ex)
def rackf(x,y,z,yaw=0): 
    g=F((x,y,z)); M=rot((0,1,0),180+yaw); g.r,g.u,g.n=M@g.r,M@g.u,M@g.n; return g
def kamaz(key,ru,ops,ex2=None):
    E=V(-.72,2.42,-3.92)
    def ex(c,f,l):
        tunnel(c,E,l,0,fl=1.19,names=("elec","cb"),w=.14); c.panel("body",f.sub(-.30,.0,.002),.20,"truck"+l); c.panel("body",f.sub(-.30,-.085,.002),.15,"lights"+l,.07); rack(c,"body",rackf(0,1.62,-3.00),("radio"+l,"cb"+l,"cdu"+l)); extinguisher(c,"body",(-1.08,1.22,-3.03)); handset(c,"body",(.22,1.95,-3.01),rot((0,1,0),180)); g=E+V(1.44+.30,-.60,-.30)
        for x in (-.72,.72): c.box("body",(x,1.45,-3.02),(.30,.25,.05),"olive" if ru else "sand",bev=.012)
        if ex2: ex2(c,f,l)
    rig(key,E,1.17,-5.02,-2.96,1.19,2.90,2.00,-4.62,-3.15,ru,ops,"oliver" if ru else "sand","olive" if ru else "dark",(V(.72,2.42,-3.92),),ex)
def joystick(c,f,l): b=V(.42,2.42-.50,-4.44); sidestick(c,"stick",b,b+V(0,.15,.02)); c.box("body",b-V(0,.03,0),(.07,.03,.08),"dark",bev=.01)
@cab
def pantsir(): kamaz("pantsir",True,((-.02,.0,.21,.21,"txt"),(.46,.0,.26,.215,"rad"),(.78,.0,.26,.215,"cam")),joystick)
@cab
def dome(): kamaz("dome",False,((-.02,.0,.21,.21,"txt"),(.46,.0,.26,.215,"rad"),(.78,.0,.26,.215,"map")),joystick)
@cab
def krasukha(): kamaz("krasukha",True,((-.02,.0,.21,.21,"txt"),(.46,.0,.26,.215,"spec"),(.78,.0,.26,.215,"map")))
@cab
def s400():
    E=V(-.80,2.62,-5.20)
    def ex(c,f,l):
        tunnel(c,E,l,-.36,fl=1.23,names=("elec",),w=.10); c.panel("body",f.sub(-.42,.0,.002),.20,"truck_ru"); c.panel("body",f.sub(-.42,-.085,.002),.15,"lights_ru",.07); rack(c,"body",rackf(-.35,1.66,-4.02),("radio_ru","cb_ru","cdu_ru")); rack(c,"body",rackf(.05,1.66,-4.02),("elec_ru","arms_ru","radio_ru")); extinguisher(c,"body",(-1.28,1.26,-4.06)); handset(c,"body",(.32,1.95,-4.0),rot((0,1,0),180)); c.panel("body",f.sub(1.22,.0,.002),.15,"radio_ru")
        for x in (-.80,.80): c.box("body",(x,1.55,-4.02),(.34,.30,.05),"olive",bev=.012)
    rig("s400",E,1.42,-6.07,-3.97,1.23,3.06,2.22,-5.55,-4.35,True,((-.14,.0,.21,.21,"txt"),(.18,.0,.28,.215,"rad"),(.51,.0,.28,.215,"map"),(.84,.0,.28,.215,"cam")),"oliver","olive",(V(.80,2.62,-5.20),),ex,zf=-5.80)
@cab
def topol():
    key="topol"; E=V(-1.36,2.62,-8.42); clip(key,("driver","inside")); c=Cabin(key); c.part("body")
    f=cell(c,-1.645,-1.035,E,-9.64,-7.62,1.66,2.97,2.24,"oliver","olive",True,door={-1:door_of(key,"door_l",-9.15,-7.95)},wheelr=.185,zf=-9.06); c.panel("body",f.sub(.215,.0,.03),.10,"warn_ru",.16,items=False); extinguisher(c,"body",(-1.14,1.68,-7.70),.30,.045); rack(c,"body",rackf(-1.36,2.05,-7.68),("radio_ru","elec_ru"),.24); lever(c,"body",(-1.115,1.72,-8.80),(-1.12,2.06,-8.72)); c.box("body",(-1.105,1.72,-8.60),(.055,.07,.32),"dark",bev=.012)
    f=cell(c,1.035,1.645,V(1.36,2.62,-8.42),-9.64,-7.62,1.66,2.97,2.24,"oliver","olive",True,drive=False,mates=(V(1.36,2.62,-8.42),),ops=((-.14,.0,.25,.215,"map"),(.14,.0,.25,.215,"txt")),door={1:door_of(key,"door_r",-9.15,-7.95)},zf=-9.06); extinguisher(c,"body",(1.14,1.68,-7.70),.30,.045); rack(c,"body",rackf(1.36,2.05,-7.68),("radio_ru","arms_ru"),.24); handset(c,"body",(1.12,2.35,-7.66),rot((0,1,0),180))
    # the launch key: a red box under the screens
    b=V(1.36,2.62-.62,-8.98); c.box("body",b,(.12,.05,.07),"olive",bev=.01); c.panel("body",F(b+V(0,.054,0),(1,0,0),(0,0,-1)),.20,"arms_ru",.12); c.finish(extra=hull(key,(-2,1.3,-10),(2,3.3,-7.4),("cage","pod","lid","jack")))
@cab
def fuchs():
    E=V(-.62,1.98,-1.62)
    def ex(c,f,l):
        tunnel(c,E,l,0,fl=.86,names=("elec","cb"),w=.13,h=.34); c.panel("body",f.sub(-.26,.0,.002),.20,"truck_en"); c.panel("body",f.sub(-.26,-.085,.002),.15,"lights_en",.07); extinguisher(c,"body",(-1.10,.90,-.76)); handset(c,"body",(.0,1.62,-.70),rot((0,1,0),180))
        for x in (-.72,-.34,.34,.72): rack(c,"body",rackf(x,1.02,-.72),("radio_en","cb_en","elec_en","cdu_en")[:4 if abs(x)<.5 else 3],.24)
    rig("fuchs",E,1.28,-2.80,-.66,.87,2.24,1.62,-2.05,-1.05,False,((-.0,.0,.20,.20,"txt"),(.42,.0,.26,.205,"spec"),(.74,.0,.26,.205,"map")),"grey","dark",(V(.62,1.98,-1.62),),ex,zf=-2.24,ydash=.38,ri=.36)
@cab
def b2(key="b2"):
    P,Q=V(-.62,3.93,-6.98),V(.62,3.93,-6.98); clip(key,("deck","pilot","copilot"),boxes=[(-1.03,2.815,-8.3,1.03,3.4,-5.6,("nosewell",))]); c=Cabin(key); c.cell=.2; p=c.part("body"); fl=2.83; zf=-7.63; W=lambda z:1.42+.06*(z+7.6)
    c.quad(p,(-1.02,2.812,-8.22),(1.02,2.812,-8.22),(1.02,2.812,-5.72),(-1.02,2.812,-5.72),"white",out=(0,-1,0)); c.quad(p,(-1.5,fl,-8.0),(1.5,fl,-8.0),(1.5,fl,-5.8),(-1.5,fl,-5.8),"floor",out=(0,1,0)); [c.quad(p,(a,ya,-5.8),(b,yb,-5.8),(b,fl,-5.8),(a,fl,-5.8),"quilt",out=(0,0,-1)) for (a,ya),(b,yb) in zip(((-1.6,3.95),(-.95,4.35),(-.4,4.56),(.4,4.56),(.95,4.35)),((-.95,4.35),(-.4,4.56),(.4,4.56),(.95,4.35),(1.6,3.95)))]; c.quad(p,(-1.5,3.4,-8.0),(1.5,3.4,-8.0),(1.5,fl,-8.0),(-1.5,fl,-8.0),"dark",out=(0,0,1))
    for sg in (-1,1):
        c.quad(p,(sg*1.52,3.62,-8.2),(sg*1.52,3.80,-5.8),(sg*1.5,fl,-5.8),(sg*1.5,fl,-8.2),"grey",out=(-sg,0,0)); c.box(p,(sg*1.20,3.07,-7.02),(.30,.24,.62),"dark",bev=.012); z=-7.58
        for n in ("fuel_en","elec_en","radio_en","lights_en","cb_en","oxy_en","cdu_en")[(0 if sg<0 else 2):][:5]: c.panel(p,F((sg*1.07,3.318,z+.085),(1,0,0),(0,0,-1)),.20,n); z+=.158; 
        for k,n in enumerate(("cb_en","warn_en","cdu_en","cb_en","elec_en")): c.panel(p,F((sg*1.34,3.318,-7.50+k*.18),(1,0,0),(0,0,-1)),.22,n,items=n!="warn_en")
        for z in (-7.6,-7.0,-6.4): c.box(p,(sg*1.50,3.3,z),(.03,.45,.022),"grey",bev=.006)
    f=tilted((0,3.93-.475,zf),13); c.box(p,f.at(0,.0,-.02),(1.36,.225,.02),"dark",f.R,.006)
    for e,sg in ((P,-1),(Q,1)):
        x=e[0]; c.mfd(p,f.sub(x-.255,.06,.002),.235,"map"); c.mfd(p,f.sub(x,.06,.002),.235,"pfd"); c.mfd(p,f.sub(x+.255,.06,.002),.235,"sto" if sg>0 else "eng")
        for k,n in enumerate(("lights_en","arms_en","radio_en")): c.panel(p,f.sub(x-.21+k*.21,-.14,.002),.18,n,.125)
        seat_eject(c,e,False,floor=1.10); g=e+V(.02,-.56,-.33); n="_l" if sg<0 else "_r"; stick(c,"stick"+n,e+V(0,-1.04,-.37),g); pedals(c,x,fl,zf-.02); h=e+V(-.335,-.535,-.27); throttle(c,"thr"+n,h-V(0,.18,0),h,2); c.box(p,h-V(0,.115,0),(.055,.03,.15),"dark",bev=.01); c.box(p,h-V(0,.33,0),(.05,.20,.12),"dark",bev=.01); crew(c,e,"jet",("stick"+n,g),("thr"+n,h))
    c.mfd(p,f.sub(0,.085,.002),.17,"adi"); c.mfd(p,f.sub(0,-.095,.002),.17,"hsi"); c.box(p,(0,3.06,-7.12),(.155,.235,.50),"dark",bev=.012); z=-7.58
    for n in ("cdu_en","arms_en","fuel_en","elec_en","cb_en"): c.panel(p,F((0,3.303,z+.10),(1,0,0),(0,0,-1)),.24,n); z+=.19
    X=np.linspace(-1.42,1.42,15); c.grid(p,[[(x,a-.03*(abs(x)/1.4)**3,b) for x in X] for a,b in ((3.665,zf+.05),(3.685,zf+.035),(3.69,zf-.05),(3.64,-8.0),(3.52,-8.4))],"black",out=(0,1,.1)); c.grid(p,[[(x,a-.03*(abs(x)/1.4)**3,b) for x in X] for a,b in ((3.665,zf+.05),(3.65,zf+.045),(3.65,zf-.03))],"black",out=(0,-1,.2))
    for x in (-1.05,-.45,.45,1.05): rack(c,p,rackf(x,3.05,-5.86),("radio_en","cb_en","elec_en","fuel_en","cdu_en")[:5],.30)
    c.box(p,(0,3.72,-5.82),(.27,.84,.02),"grey",bev=.02); c.lathe(p,(.18,3.72,-5.86),(0,0,-1),[(0,.03),(.02,.03),(.03,.02),(.032,1e-4)],"metal",12); extinguisher(c,p,(1.38,2.86,-5.92)); c.box(p,(0,4.50,-7.0),(.26,.03,.40),"dark",bev=.012)
    for k,n in enumerate(("lights_en","elec_en","cb_en","fuel_en")): g=F((-.115+k%2*.23,4.468,-7.16+k//2*.2),(1,0,0),(0,0,1)); c.panel(p,g,.21,n)
    c.finish(extra=hull(key,(-2.2,2.4,-9.4),(2.2,5.2,-5.4)))
@cab
def lun(key="lun"):
    P,Q=V(-.72,8.62,-26.1),V(.72,8.62,-26.1); clip(key,("seat","pilot_l","pilot_r")); c=Cabin(key); c.cell=.2; p=c.part("body"); fl=7.63; zf=-26.76; S=lerp([(-29.4,.75),(-28.8,1.10),(-28,1.38),(-27.5,1.46),(-26.5,1.53),(-25.5,1.55),(-24.5,1.52),(-23.6,1.40)])
    Z=np.linspace(-27.35,-24.0,12)
    for a,b in zip(Z[:-1],Z[1:]):
        c.quad(p,(-S(a)+.05,fl,a),(S(a)-.05,fl,a),(S(b)-.05,fl,b),(-S(b)+.05,fl,b),"floor",out=(0,1,0))
        for sg in (-1,1): c.quad(p,(sg*(S(a)-.03),8.02,a),(sg*(S(b)-.03),8.02,b),(sg*(S(b)-.06),fl,b),(sg*(S(a)-.06),fl,a),"turqr",out=(-sg,0,0)); c.quad(p,(sg*(S(a)-.03),8.02,a),(sg*(S(b)-.03),8.02,b),(sg*(S(b)-.12),8.03,b),(sg*(S(a)-.12),8.03,a),"dark",out=(0,1,0))
    [c.quad(p,(a,ya,-24.05),(b,yb,-24.05),(b,fl,-24.05),(a,fl,-24.05),"turqr",out=(0,0,-1)) for (a,ya),(b,yb) in zip(((-1.40,8.35),(-1.1,8.78),(-.6,8.98),(.6,8.98),(1.1,8.78)),((-1.1,8.78),(-.6,8.98),(.6,8.98),(1.1,8.78),(1.40,8.35)))]; c.box(p,(0,8.33,-24.07),(.34,.68,.025),"turq",bev=.03); c.lathe(p,(.24,8.35,-24.11),(0,0,-1),[(0,.05),(.02,.05),(.03,.03),(.05,.03),(.052,1e-4)],"metal",14)
    f=tilted((0,8.62-.49,zf),14); c.box(p,f.at(0,0,-.02),(1.40,.225,.02),"turq",f.R,.006)
    for e,sg in ((P,-1),(Q,1)):
        x=e[0]; c.gauge(p,f.sub(x-.25,.095,.001),.058,"spd"); c.gauge(p,f.sub(x+.25,.095,.001),.058,"alt"); c.gauge(p,f.sub(x-.25,-.045,.001),.055,"clock"); c.gauge(p,f.sub(x+.25,-.045,.001),.055,"vs"); c.mfd(p,f.sub(x,.08,.002),.22,"adi"); c.mfd(p,f.sub(x,-.125,.002),.16,"hsi"); c.panel(p,f.sub(x-.20,-.16,.001),.16,"lights_ru",.09); c.panel(p,f.sub(x+.20,-.16,.001),.16,"radio_ru",.09)
        seat_heli(c,e,shell="turq",floor=e[1]-fl); g=e+V(0,-.60,-.40); n="_l" if sg<0 else "_r"; r,l=yoke(c,"yoke"+n,(x,fl+.02,e[2]-.52),g); pedals(c,x,fl,zf-.05); crew(c,e,"heli",("yoke"+n+"h",r),("yoke"+n+"h",l))
        c.box(p,(sg*1.24,7.84,-26.15),(.19,.20,.72),"turq",bev=.015); z=-26.8
        for n in ("elec_ru","fuel_ru","radio_ru","cdu_ru","cb_ru","arms_ru"): c.panel(p,F((sg*1.24,8.048,z+.105),(1,0,0),(0,0,-1)),.26,n); z+=.205
    for k,n in enumerate(("rpm","rpm","rpm","rpm","rpm","rpm","rpm","rpm","temp","temp","temp","temp","oil","fuel","fuel","oil")): c.gauge(p,f.sub(-.21+k%8*.060,.155-k//8*.072,.001),.026,n)
    c.mfd(p,f.sub(-.12,-.075,.002),.20,"rad"); c.mfd(p,f.sub(.12,-.075,.002),.20,"map"); c.panel(p,f.sub(-1.24,.05,.001),.22,"warn_ru",.16,items=False); c.panel(p,f.sub(1.24,.05,.001),.22,"warn_ru",.16,items=False); c.panel(p,f.sub(-1.24,-.12,.001),.20,"arms_ru",.14); c.panel(p,f.sub(1.24,-.12,.001),.20,"arms_ru",.14)
    X=np.linspace(-1.43,1.43,13); c.grid(p,[[(x*k,a,b) for x in X] for a,b,k in ((8.355,zf+.05,1),(8.372,zf+.035,1),(8.375,zf-.04,1),(8.24,-27.5,1.0),(7.62,-28.9,.72),(7.30,-29.3,.56))],"black",out=(0,1,.1)); c.grid(p,[[(x,a,b) for x in X] for a,b in ((8.355,zf+.05),(8.340,zf+.045),(8.34,zf-.03))],"black",out=(0,-1,.2))
    c.box(p,(0,7.86,-26.28),(.17,.23,.50),"turq",bev=.015); q=c.part("thr",(0,8.02,-26.45))
    for k in range(8): x=-.112+k*.032; c.box(q,(x,8.12,-26.45),(.004,.10,.008),"metal",bev=.001); c.pillow(q,(x,8.225,-26.45),(.0135,.022,.017),"yellow",e=(.6,.6),n=10,m=7)
    c.box(p,(0,8.10,-26.45),(.145,.012,.10),"dark",bev=.005); z=-26.33
    for n in ("cdu_ru","elec_ru","arms_ru"): c.panel(p,F((0,8.098,z+.09),(1,0,0),(0,0,-1)),.24,n); z+=.19
    c.box(p,(0,9.13,-26.35),(.34,.04,.48),"turq",rot((1,0,0),-7),.015)
    for k in range(6): g=F((-.16+k%2*.32,9.085+(k//2-1)*.035,-26.60+k//2*.24),(1,0,0),(0,0,1)); g=g.sub(0,0,0,-7) if 0 else g; c.panel(p,g,.29,("elec_ru","fuel_ru","cb_ru","lights_ru","cb_ru","oxy_ru")[k])
    for sg in (-1,1): rack(c,p,rackf(sg*.85,7.72,-24.12),("radio_ru","cb_ru","arms_ru","cdu_ru","elec_ru"),.34); extinguisher(c,p,(sg*1.28,fl+.02,-24.16)); c.box(p,(sg*1.12,7.95,-25.0),(.30,.03,.42),"turq",bev=.01); c.mfd(p,rackf(sg*1.42,8.28,-25.0,sg*-90),.30,"rad" if sg<0 else "map",.24)
    c.finish(extra=hull(key,(-2.2,7,-29.6),(2.2,9.8,-23.6)))

# ------------------------------------------------------------------ bonus fleet: trucks, helicopters, flight decks
def rig2(key,E,x,zfr,zbk,fl,roof,win,da,db,ru,ops,wall,dashm,mates,extra=None,doors=("door_l","door_r"),**k):
    clip(key,("driver","inside")); c=Cabin(key); c.part("body")
    f=cell(c,-x,x,E,zfr,zbk,fl,roof,win,wall,dashm,ru,ops=ops,mates=mates,door={-1:door_of(key,doors[0],da,db),1:door_of(key,doors[1],da,db)},**k)
    if extra: extra(c,f,"_ru" if ru else "_en")
    seals(c,key,x,fl,roof,(da,db),win,doors); c.part("body"); c.finish(extra=hull(key,(-x-.4,fl-.4,zfr-.6),(x+.4,roof+.4,zbk+.4),("table","cage","pod","cap","jack","radar","ram0","ram1","ram2","crane","boom"))); return c
def wide8(key,E,ops,doors=("door_l","door_r"),mate=True,zfr=-6.07,zf=-5.80):
    """The S-400's eight-wheeler under another load."""
    def ex(c,f,l):
        tunnel(c,E,l,-.36,fl=1.23,names=("elec",),w=.10); c.panel("body",f.sub(-.42,.0,.002),.20,"truck_ru"); c.panel("body",f.sub(-.42,-.085,.002),.15,"lights_ru",.07); rack(c,"body",rackf(-.35,1.66,-4.02),("radio_ru","cb_ru","cdu_ru")); rack(c,"body",rackf(.05,1.66,-4.02),("elec_ru","arms_ru","radio_ru")); extinguisher(c,"body",(-1.28,1.26,-4.06)); handset(c,"body",(.32,1.95,-4.0),rot((0,1,0),180)); c.panel("body",f.sub(1.22,.0,.002),.15,"radio_ru")
        for x in (-.80,.80): c.box("body",(x,1.55,-4.02),(.34,.30,.05),"olive",bev=.012)
    rig2(key,E,1.42,zfr,-3.97,1.23,3.06,2.22,-5.55,-4.35,True,ops,"oliver","olive",(V(.80,2.62,E[2]),) if mate else (),ex,doors=doors,zf=zf)
@cab
def iskander(): wide8("iskander",V(-.80,2.62,-5.20),((-.14,.0,.21,.21,"txt"),(.18,.0,.28,.215,"map"),(.51,.0,.28,.215,"cam"),(.84,.0,.28,.215,"txt")))
@cab
def smerch(): wide8("smerch",V(-.80,2.62,-5.20),((-.14,.0,.21,.21,"txt"),(.18,.0,.28,.215,"map"),(.51,.0,.28,.215,"cam"),(.84,.0,.28,.215,"txt")))
@cab
def angel(): wide8("angel",V(-.80,2.62,-5.12),((-.14,.0,.21,.21,"txt"),(.18,.0,.28,.215,"cam"),(.51,.0,.28,.215,"map"),(.84,.0,.28,.215,"eng")),doors=("door_fl","door_fr"),zfr=-5.90,zf=-5.66)                                # its nose is shorter than the launcher's
@cab
def patriot():
    E=V(-.70,2.52,-4.15)
    def ex(c,f,l):
        tunnel(c,E,l,0,fl=1.20,names=("elec","cb"),w=.14); c.panel("body",f.sub(-.30,.0,.002),.20,"truck_en"); c.panel("body",f.sub(-.30,-.085,.002),.15,"lights_en",.07); rack(c,"body",rackf(0,1.62,-3.17),("radio_en","cb_en","cdu_en")); extinguisher(c,"body",(-1.10,1.23,-3.20)); handset(c,"body",(.22,1.95,-3.18),rot((0,1,0),180)); joy=V(.42,2.52-.50,-4.67); sidestick(c,"stick",joy,joy+V(0,.15,.02)); c.box("body",joy-V(0,.03,0),(.07,.03,.08),"dark",bev=.01)
        for x in (-.72,.72): c.box("body",(x,1.45,-3.19),(.30,.25,.05),"sand",bev=.012)
    rig2("patriot",E,1.20,-5.02,-3.13,1.20,2.90,2.02,-4.72,-3.70,False,((-.02,.0,.21,.21,"txt"),(.46,.0,.26,.215,"rad"),(.78,.0,.26,.215,"map")),"sand","dark",(V(.70,2.52,-4.15),),ex)
def tub2(c,key,E,zf,zb,W,Y,pages,ru,fly,name,top,wall="grey",dm="dark",fr=.12,dr=.16):
    """One of two seats behind each other in a helicopter. fly: this one has the stick; otherwise the sight."""
    l="_ru" if ru else "_en"; t=Tub(c,E,zf,zb,W,Y,wall,xi=.235,yc=E[1]-.70,front=fr,floor=1.08); t.coaming(E[1]-.27,.045,fr+.02,arch=.05,drop=dr); f=t.dash(E[1]-.285,E[1]-.69,12,dm); k=min(.23,t.w*.60)
    c.mfd("body",f.sub(-k*.56,.05),k,pages[0]); c.mfd("body",f.sub(k*.56,.05),k,pages[1]); c.panel("body",f.sub(-k*.75,-.135,.001),.13,"lights"+l,.095); c.panel("body",f.sub(k*.75,-.135,.001),.13,("arms" if not fly else "radio")+l,.095)
    if fly: small(c,f,-.05,-.13,.030,.072,("spd","alt","vs"),3)
    t.console(-1,[n+l for n in ("fuel","elec","cb")]); t.console(1,[n+l for n in ("cdu","arms","cb")]); t.back(top,"quilt",.34); seat_heli(c,E,mat="fabric",shell="dark",armour=fly,floor=1.08); pedals(c,0,E[1]-1.08,zf,gap=.10)
    if fly: g=E+V(.02,-.56,-.33); stick(c,"stick"+name,E+V(0,-1.03,-.36),g); cg=E+V(-.262,-.60,-.20); collective(c,"coll"+name,E+V(-.262,-.72,.18),cg); crew(c,E,"heli",("stick"+name,g),("coll"+name,cg))
    else: h=scope(c,E,zf+.02,E[1]-.42); crew(c,E,"heli",h[0],h[1])
@cab
def ec665(key="ec665"):
    """Tiger: the pilot sits in front and low, the gunner behind and above him."""
    W=lerp([(-3.95,.30),(-3.66,.36),(-3.17,.44),(-2.69,.46),(-2.21,.47),(-1.73,.48),(-1.24,.46),(-1.0,.45)]); Y=lerp([(-3.95,1.78),(-3.42,1.82),(-3.17,1.88),(-2.69,1.94),(-2.45,1.98),(-2.21,2.02),(-1.97,2.12),(-1.48,2.25),(-1.24,2.34)]); P,G=V(0,2.33,-2.72),V(0,2.80,-1.55)
    clip(key,("seat","pilot_l","pilot_r"),[dict(poly=outline(W,-3.50,-1.10),y0=1.22,y1=2.40,only=("body",))]); c=Cabin(key); c.part("body")
    tub2(c,key,P,-3.36,-2.28,W,Y,("pfd","map"),False,True,"_l",2.50); tub2(c,key,G,-2.14,-1.12,W,Y,("cam","rad"),False,False,"_r",2.98,dr=.30)
    c.finish(extra=hull(key,(-.9,.8,-4.3),(.9,3.3,-.8)))
@cab
def grom(key="grom"):
    """Grom-50: the pilot behind and above, the gunner in the nose."""
    W=lerp([(-3.9,.10),(-3.64,.18),(-3.38,.34),(-2.87,.44),(-2.61,.48),(-2.09,.51),(-1.83,.52),(-1.32,.50),(-.80,.47)]); Y=lerp([(-3.9,1.72),(-3.12,1.73),(-2.87,1.78),(-2.61,1.84),(-2.09,1.91),(-1.83,2.01),(-1.32,2.13),(-1.06,2.25),(-.8,2.26)]); P,G=V(0,2.68,-1.52),V(0,2.32,-2.70)
    clip(key,("seat","pilot_l","pilot_r"),[dict(poly=outline(W,-3.44,-1.02),y0=1.20,y1=2.30,only=("body",))]); c=Cabin(key); c.part("body")
    tub2(c,key,P,-2.13,-1.06,W,Y,("pfd","map"),True,True,"_l",2.86,wall="turqr",dm="turq",dr=.28); tub2(c,key,G,-3.33,-2.26,W,Y,("cam","rad"),True,False,"_r",2.50,wall="turqr",dm="turq")
    c.finish(extra=hull(key,(-1,.6,-4.3),(1,3.2,-.5)))
def fold(c,p,sg,x,y,z,fl,w=.21,d=.185,h=.60,legs=True):
    """A folding seat by the wall, as in a transport: canvas between tubes, red webbing at the back, a belt. x: the middle of the seat, y: its upper side, fl: the floor."""
    P=lambda a,b,q:V(sg*(x+a),b,z+q); lean=.040; B=lambda t,a=0.:(d+.012+lean*t+a,y+.05+(h-.05)*t); R=rot((0,0,1),-sg*math.degrees(math.atan2(lean,h-.05)))
    for a,b in((-d,y),(d,y)): c.cyl(p,P(a,b,-w-.014),P(a,b,w+.014),.012,"metal",8)
    for q in(-w-.006,w+.006): c.cyl(p,P(-d,y,q),P(d,y,q),.010,"metal",6); c.cyl(p,P(d,y,q),P(*B(1.02),q),.011,"metal",8); c.box(p,P(d,y+.004,q),(.020,.022,.010),"dark",bev=.003)
    c.cyl(p,P(*B(1.02),-w-.006),P(*B(1.02),w+.006),.011,"metal",8)
    U=np.linspace(-1,1,5); pan=lambda o:[[P(u*d,y+.010-.026*(1-u*u)*(1-.35*v*v)+o,v*w*.97) for u in U] for v in np.linspace(-1,1,3)]; c.grid(p,pan(0),"fabric",out=(0,1,0)); c.grid(p,pan(-.010),"fabric",out=(0,-1,0))
    back=lambda o:[[P(B(t)[0]+.016*(1-v*v)*math.sin(math.pi*t)+o,B(t)[1],v*w*.95) for v in U] for t in np.linspace(0,1,4)]; c.grid(p,back(0),"fabric",out=(-sg,0,0)); c.grid(p,back(.010),"fabric",out=(sg,0,0))
    for q in(-.62,0,.62): a,b=B(.5,-.008 if abs(q)>.3 else -.002); c.box(p,P(a,b,q*w),(.003,(h-.05)*.49,.015),"red",R,.001)
    for t in(.22,.55,.86): a,b=B(t,-.010); c.box(p,P(a+.003,b,0),(.003,.014,w*.93),"red",R,.001)
    for k in(-1,1): c.strap(p,[P(d-.02,y+.030,k*w*.92),P(d-.10,y+.006,k*w*.66),P(.02,y-.004,k*w*.24),P(.0,y-.005,k*.02)],.040,"strap",side=(1,0,0),out=(0,1,0))
    c.box(p,P(.0,y+.002,0),(.026,.007,.030),"metal",bev=.003); c.cyl(p,P(0,y+.008,0),P(0,y+.014,0),.012,"red",10)
    if legs:
        for q in(-w+.02,w-.02): c.cyl(p,P(-d+.01,y-.006,q),P(-d+.06,fl,q),.010,"metal",6); c.cyl(p,P(-d+.03,y-(y-fl)*.45,q),P(d-.01,y-.01,q),.007,"metal",6); c.box(p,P(-d+.06,fl+.006,q),(.024,.006,.018),"dark",bev=.002)
def tuck(c,key,eye,m=.014,least=.30):
    """Nothing of a cabin looks out of the skin of its aircraft: what would is drawn in, to the sides and under the roof."""
    T=[]
    for g,q in obj(key).items():
        if "~" in g or not(g in("body","inside","nose") or g in("windows@glass","canopy@glass","windscreen@glass")): continue
        p=q[...,:3].astype(float); T+=[p[:,[0,1,2]],p[:,[0,2,3]]]
    T=np.concatenate(T); Q=c.q["body"]; V_=np.concatenate([q[0] for q in Q]); lo,hi=V_.min(0)-.3,V_.max(0)+.3; T=T[((T.min(1)<hi)&(T.max(1)>lo)).all(1)]; u,inv=np.unique(np.round(V_,4),axis=0,return_inverse=True); inv=inv.reshape(-1); new=u.copy()
    def near(ax,o,sg):
        """How far along an axis the skin is, from the points o."""
        b,d=[i for i in range(3) if i!=ax]; best=np.full(len(o),np.inf); A=T[:,0]; e1=T[:,1]-A; e2=T[:,2]-A; D=e1[:,b]*e2[:,d]-e2[:,b]*e1[:,d]; k=np.abs(D)>1e-9; A,e1,e2,D=A[k],e1[k],e2[k],D[k]
        for i in range(0,len(o),400):
            x=o[i:i+400]; X,Y=x[:,b][:,None]-A[:,b],x[:,d][:,None]-A[:,d]; r=(X*e2[:,d]-e2[:,b]*Y)/D; w=(e1[:,b]*Y-X*e1[:,d])/D; h=A[:,ax]+r*e1[:,ax]+w*e2[:,ax]; t=(h-x[:,ax][:,None])*sg[i:i+400][:,None]; t=np.where((r>-1e-4)&(w>-1e-4)&(r+w<1.0001)&(t>least*(ax==0)),t,np.inf); best[i:i+400]=t.min(1)
        return best
    sg=np.where(u[:,0]>=0,1.,-1.); o=u.copy(); o[:,0]=0; L=near(0,o,sg); k=np.abs(u[:,0])>L-m; new[k,0]=sg[k]*(L[k]-m); n1=int(k.sum())
    o=new.copy(); up=u[:,1]>eye[1]+.02; o[:,1]=eye[1]; L=near(1,o,np.ones(len(u))); k2=up&(u[:,1]-eye[1]>L-m); new[k2,1]=eye[1]+L[k2]-m; W=new[inv]; i=0
    for j,(P4,uv,N) in enumerate(Q): n=len(P4); Q[j]=(W[i:i+n].copy(),uv,N); i+=n
    d=np.abs(new-u).max(1); print("   %s: %d corners drawn in to the skin, %d under the roof, by %.2f at most"%(key,n1,int(k2.sum()),d.max() if len(d) else 0))
def roof(key,at,y):
    """The lowest place of the skin over these points (x, z), seen from the height y up."""
    T=[]
    for g,q in obj(key).items():
        if g in("body","inside","nose","canopy","windows@glass","canopy@glass","windscreen@glass"): p=q[...,:3].astype(float); T+=[p[:,[0,1,2]],p[:,[0,2,3]]]
    T=np.concatenate(T); best=99.
    for x,z in at:
        A=T[:,0]; e1=T[:,1]-A; e2=T[:,2]-A; D=e1[:,0]*e2[:,2]-e2[:,0]*e1[:,2]; k=np.abs(D)>1e-9; A,e1,e2,D=A[k],e1[k],e2[k],D[k]; X,Y=x-A[:,0],z-A[:,2]; r=(X*e2[:,2]-e2[:,0]*Y)/D; w=(e1[:,0]*Y-X*e1[:,2])/D; h=A[:,1]+r*e1[:,1]+w*e2[:,1]; i=(r>-1e-4)&(w>-1e-4)&(r+w<1.0001)&(h>y+.02)
        if i.any(): best=min(best,float(h[i].min()))
    return best
def deck(key,P,hw,zb,ru,mode,back=(),ywall=None,cut=(),drop=(),more=None,wall=None,span=None,prisms=(),fit={}):
    """Flight deck for two side by side: floor, walls, one long board, middle console, roof panel. mode: stick, yoke or heli. back: eyes of those who sit behind."""
    low,reach,ahead,up=fit.get("low",1.10),fit.get("reach",.65),fit.get("ahead",.45),fit.get("up",.56); tr,tf=fit.get("top",(hw,hw)); br,bf=fit.get("bottom",(hw,hw))          # in a small nose the floor lies higher, the board is nearer and the walls lean inwards
    x0,y,z=abs(P[0]),P[1],P[2]; fl=y-low; zf=z-reach; l="_ru" if ru else "_en"; wl=wall or ("turqr" if ru else "grey"); dm="turq" if ru else "dark"; yw=ywall or y-.52
    if cut or drop or prisms: clip(key,drop,prisms,cut)
    c=Cabin(key); c.cell=.2; p=c.part("body"); c.quad(p,(-bf,fl,zf-ahead),(bf,fl,zf-ahead),(br,fl,zb),(-br,fl,zb),"floor",out=(0,1,0)); c.quad(p,(-tr,yw+.35,zb),(tr,yw+.35,zb),(br,fl,zb),(-br,fl,zb),"quilt",out=(0,0,-1)); c.quad(p,(-tf,yw-.10,zf-ahead),(tf,yw-.10,zf-ahead),(bf,fl,zf-ahead),(-bf,fl,zf-ahead),"dark",out=(0,0,1))
    for sg in (-1,1):
        c.quad(p,(sg*tf,yw,zf-ahead),(sg*tr,yw,zb),(sg*br,fl,zb),(sg*bf,fl,zf-ahead),wl,out=(-sg,0,0)); sw=min(.22,(hw-x0-.26)/2)
        if sw>.07:
            c.box(p,(sg*(hw-sw-.01),fl+.27,z-.04),(sw,.27,.60),dm,bev=.012); zz=z-.60
            for n in ("fuel","elec","radio","lights","cb","oxy","cdu")[(0 if sg<0 else 2):][:5]: c.panel(p,F((sg*(hw-sw-.01),fl+.548,zz+.085),(1,0,0),(0,0,-1)),min(.20,sw*1.8),n+l); zz+=.158
    f=tilted((0,y-.475,zf),13); bw=min(hw-.03,x0+.42,fit.get("board",9)); c.box(p,f.at(0,.0,-.02),(bw,.225,.02),dm,f.R,.006); k=min(.235,(bw-.12)/2.3) if x0<.6 else .235
    for sg in (-1,1):
        e=V(sg*x0,y,z); x=e[0]; n="_l" if sg<0 else "_r"
        if ru and mode!="stick":
            c.gauge(p,f.sub(x-k*1.05,.095,.001),.055,"spd"); c.gauge(p,f.sub(x+k*1.05,.095,.001),.055,"alt"); c.gauge(p,f.sub(x-k*1.05,-.045,.001),.052,"clock"); c.gauge(p,f.sub(x+k*1.05,-.045,.001),.052,"vs"); c.mfd(p,f.sub(x,.08,.002),k*.95,"adi"); c.mfd(p,f.sub(x,-.125,.002),k*.70,"hsi")
        else:
            c.mfd(p,f.sub(x-k*.55,.06,.002),k,"map" if sg<0 else "rad"); c.mfd(p,f.sub(x+k*.55,.06,.002),k,"pfd")
            for i,nm in enumerate(("lights","arms")): c.panel(p,f.sub(x-k*.5+i*k,-.14,.002),k*.80,nm+l,.115)
        if mode=="stick": seat_eject(c,e,ru,floor=low); g=e+V(.02,-.56,-.33); stick(c,"stick"+n,e+V(0,-1.04,-.37),g); h=e+V(-.335,-.535,-.27); throttle(c,"thr"+n,h-V(0,.18,0),h,2); c.box(p,h-V(0,.115,0),(.055,.03,.15),"dark",bev=.01); c.box(p,h-V(0,.33,0),(.05,.20,.12),"dark",bev=.01); crew(c,e,"jet",("stick"+n,g),("thr"+n,h))
        elif mode=="yoke": seat_heli(c,e,shell=dm,floor=low,armour=False); g=e+V(0,-.60,-.40); r,lft=yoke(c,"yoke"+n,(x,fl+.02,e[2]-.52),g); crew(c,e,"heli",("yoke"+n+"h",r),("yoke"+n+"h",lft))
        else: seat_heli(c,e,shell=dm,floor=low); g=e+V(.02,-.56,-.33); stick(c,"stick"+n,e+V(0,-1.03,-.36),g); cg=e+V(-.262,-.60,-.20); collective(c,"coll"+n,e+V(-.262,-.72,.18),cg); crew(c,e,"heli",("stick"+n,g),("coll"+n,cg))
        pedals(c,x,fl,zf-.02)
    cw=min(.155,x0-.30)
    if cw>.06:
        if not ru or mode=="stick": c.mfd(p,f.sub(0,.085,.002),min(.17,cw*1.6),"adi"); c.mfd(p,f.sub(0,-.095,.002),min(.17,cw*1.6),"hsi")
        else:
            for i,nm in enumerate(("rpm","rpm","temp","temp","torq","oil","fuel","fuel")): c.gauge(p,f.sub(-cw*.5+(i%2)*cw,.14-(i//2)*.085,.001),min(.036,cw*.42),nm)
        c.box(p,(0,fl+.235,z-.14),(cw,.235,.50),dm,bev=.012); zz=z-.60
        for n in ("cdu","arms","fuel","elec","cb"): c.panel(p,F((0,fl+.473,zz+.10),(1,0,0),(0,0,-1)),min(.24,cw*1.75),n+l); zz+=.19
        if mode=="yoke":                                    # four throttles in a row
            q=c.part("thr",(0,fl+.44,z-.30))
            for i in range(4): xx=-.05+i*.033; c.box(q,(xx,fl+.56,z-.30),(.004,.10,.008),"metal",bev=.001); c.pillow(q,(xx,fl+.665,z-.30),(.0135,.022,.017),"white",e=(.6,.6),n=10,m=7)
    X=np.linspace(-bw,bw,13); ys=y-.265; c.grid(p,[[(xx,a-.007*(abs(xx)/bw)**3,b) for xx in X] for a,b in ((ys,zf+.05),(ys+.02,zf+.035),(ys+.025,zf-.05),(ys-.02,zf-min(.42,ahead*.93)))],"black",out=(0,1,.1)); c.grid(p,[[(xx,a-.007*(abs(xx)/bw)**3,b) for xx in X] for a,b in ((ys,zf+.05),(ys-.015,zf+.045),(ys-.015,zf-.03))],"black",out=(0,-1,.2))
    for i,e in enumerate(back):
        e=V(*e); sd=1 if e[0]>0 else -1
        if mode=="stick": seat_eject(c,e,ru,floor=low)
        else: seat_heli(c,e,shell=dm,floor=low,armour=False)
        g=tilted((e[0],e[1]-.42,e[2]-.62),10); c.box(p,g.at(0,0,-.02),(.30,.20,.02),dm,g.R,.006); c.mfd(p,g.sub(-.13,.04,.002),.22,"rad" if sd<0 else "sto"); c.mfd(p,g.sub(.13,.04,.002),.22,"map" if sd<0 else "eng"); c.panel(p,g.sub(0,-.13,.002),.30,("arms" if sd>0 else "radio")+l,.10); c.box(p,(e[0],e[1]-.80,e[2]-.60),(.30,.30,.03),dm,bev=.01); crew(c,e,"jet" if mode=="stick" else "heli")
    for sg in (-1,1): extinguisher(c,p,(sg*(hw-.12),fl+.02,zb-.12)); rack(c,p,rackf(sg*min(hw-.35,.75),fl+.22,zb-.06),tuple(n+l for n in ("radio","cb","elec","cdu")),.30)
    sky=roof(key,[(q,z-.05+w) for q in (-.22,0,.22) for w in (-.34,0,.34)],y); up=min(up,sky-y-.055)                                   # the board over their heads hangs under the roof, or there is none
    if up>.27: c.box(p,(0,y+up,z-.05),(.24,.03,.36),dm,bev=.012)
    for i,n in enumerate(("lights","elec","cb","fuel") if up>.27 else ()): c.panel(p,F((-.105+i%2*.21,y+up-.032,z-.20+i//2*.2),(1,0,0),(0,0,1)),.19,n+l)
    if more: more(c,p,l)
    tuck(c,key,P)
    sp=span or (hw+.7,zb-zf+2.4); c.finish(extra=hull(key,(-sp[0],fl-.5,zf-1.6),(sp[0],y+1.3,zb+.6))); return c
@cab
def tu160():
    W=lerp([(-24.25,.14),(-23.7,.72),(-23.2,.88),(-22.7,.96),(-22.2,1.0),(-20.3,.97)]); deck("tu160",V(-.55,5.73,-22.45),1.0,-20.35,True,"stick",back=((-.55,5.73,-21.05),(.55,5.73,-21.05)),ywall=5.22,wall="turqr",prisms=[dict(poly=outline(W,-24.15,-20.36,12,.03),y0=4.60,y1=7.2,only=("body",))])
@cab
def il76():
    def more(c,p,l):                                        # folding seats along the walls of the hold
        for i in range(12):
            sg=-1 if i%2==0 else 1; e=V(sg*1.52,3.35,-10.6+(i//2)*.80); fold(c,p,sg,1.58,e[1]-.80,e[2],2.08,w=.22); crew(c,e,"truck",yaw=-sg*math.pi/2,scale=.9)
    W=lerp([(-19.6,.16),(-19.1,.84),(-18.5,1.28),(-17.8,1.50),(-17.0,1.50),(-16.5,1.40)]); deck("il76",V(-.62,5.80,-17.75),1.40,-16.55,True,"yoke",ywall=5.22,more=more,prisms=[dict(poly=outline(W,-19.5,-16.56,12,.03),y0=4.67,y1=7.2,only=("body","spine"))])
@cab
def an124(): deck("an124",V(-.72,8.12,-25.85),1.72,-24.75,True,"yoke",ywall=7.45)
@cab
def c17():
    def more(c,p,l):                                        # troop seats along the walls of the hold
        for i in range(24):
            sg=-1 if i%2==0 else 1; e=V(sg*2.30,3.07,-12.6+(i//2)*.85); crew(c,e,"truck",yaw=-sg*math.pi/2,scale=.9)
    W=lerp([(-21.6,.34),(-21.2,1.18),(-20.5,1.66),(-19.5,1.92),(-18.4,1.86),(-17.3,1.45)]); deck("c17",V(-.75,6.45,-19.3),1.82,-17.9,False,"stick",ywall=5.86,more=more,prisms=[dict(poly=outline(W,-21.5,-17.95,12,.03),y0=5.35,y1=7.9,only=("body","spine"))])
@cab
def mi26(): deck("mi26",V(-.66,3.62,-8.72),1.62,-7.35,True,"heli",ywall=3.10,prisms=panes("mi26",("windows@glass",)))
@cab
def mi8(): deck("mi8",V(-.52,2.18,-4.42),.95,-3.62,True,"heli",ywall=1.66,prisms=panes("mi8",("windows@glass",)))
@cab
def ka32(): deck("ka32",V(-.50,2.26,-3.18),.92,-2.42,True,"heli",ywall=1.74,prisms=panes("ka32",("windows@glass",)))
@cab
def uh60(): deck("uh60",V(-.50,1.98,-3.05),.97,-2.30,False,"heli",ywall=1.46,prisms=panes("uh60",("windows@glass",)))
@cab
def ch47():
    def more(c,p,l):                                       # the lining under the foot of the front rotor, between the two windscreens
        Z=((-7.12,2.215,.20),(-7.0,2.30,.30),(-6.8,2.41,.43),(-6.6,2.48,.50),(-6.4,2.56,.54),(-6.2,2.62,.55),(-5.9,2.635,.55),(-5.56,2.635,.55)); [c.grid(p,[[(w*x,y-.02*(1-x*x),z) for x in np.linspace(-1,1,9)] for z,y,w in Z[i:j]],"quilt",out=(0,-1,0)) for i,j in ((0,5),(4,8))]
        Y=lerp([(z,y) for z,y,w in Z]); t=(Y(-6.45)-Y(-6.85))/.40; n=math.hypot(1,t); c.grid(p,[[(x,Y(z)-.060,z) for x in (-.25,.25)] for z in (-6.92,-6.62,-6.30)],"dark",out=(0,-1,0)); [c.grid(p,[[(sg*.25,Y(z)-d,z) for d in (.0,.060)] for z in (-6.92,-6.62,-6.30)],"dark",out=(sg,0,0)) for sg in (-1,1)]; c.grid(p,[[(x,Y(-6.92)-d,-6.92) for x in (-.25,.25)] for d in (0,.060)],"dark",out=(0,0,-1))
        for i,q in enumerate(("lights","elec","cb","fuel","oxy","elec")): z=-6.80+.20*(i//2); c.panel(p,F((-.115+i%2*.23,Y(z)-.076,z),(1,0,0),(0,t/n,1/n)),.20,q+l)
        for sg in (-1,1): c.grid(p,[[(sg*w,y+d,z) for d in (0,.05,.11)] for z,y,w in Z],"dark",out=(sg,0,0))
    deck("ch47",V(-.55,2.28,-6.35),1.0,-5.55,False,"heli",ywall=1.76,prisms=panes("ch47",("windows@glass",)),more=more)
@cab
def uh1(): deck("uh1",V(-.55,1.94,-2.55),1.0,-1.80,False,"heli",ywall=1.42,prisms=panes("uh1",("windows@glass",)))
@cab
def mi28():
    """The gunner in front and low, the pilot behind and above him."""
    W=lerp([(-4.0,.34),(-3.7,.40),(-3.2,.43),(-2.6,.45),(-2.0,.46),(-1.4,.45),(-.8,.44)]); Y=lerp([(-3.95,1.84),(-3.2,1.98),(-2.45,2.14),(-2.30,2.20),(-1.5,2.44),(-.85,2.62)]); G,P=V(0,2.10,-3.18),V(0,2.72,-1.72)
    clip("mi28",(),[dict(poly=outline(W,-3.86,-2.44),y0=1.02,y1=2.40,only=("body",)),dict(poly=outline(W,-2.30,-.94),y0=1.60,y1=2.95,only=("body",))]); c=Cabin("mi28"); c.part("body")
    tub2(c,"mi28",P,-2.28,-.96,W,Y,("pfd","map"),True,True,"_l",2.92,wall="turqr",dm="turq"); tub2(c,"mi28",G,-3.84,-2.46,W,Y,("cam","rad"),True,False,"_r",2.32,wall="turqr",dm="turq"); c.finish(extra=hull("mi28",(-.9,.8,-4.6),(.9,3.4,-.5)))
@cab
def ah1z():
    W=lerp([(-3.95,.24),(-3.4,.34),(-2.9,.38),(-2.2,.41),(-1.6,.41),(-.9,.36)]); Y=lerp([(-3.95,1.66),(-3.05,1.80),(-2.4,1.94),(-1.75,2.08),(-.9,2.32)]); G,P=V(0,2.02,-2.98),V(0,2.42,-1.72)
    clip("ah1z",(),[dict(poly=outline(W,-3.70,-.98),y0=1.00,y1=2.50,only=("body",))]); c=Cabin("ah1z"); c.part("body")
    tub2(c,"ah1z",P,-2.30,-1.02,W,Y,("pfd","map"),False,True,"_l",2.44,dr=.26); tub2(c,"ah1z",G,-3.64,-2.40,W,Y,("cam","rad"),False,False,"_r",2.06); c.finish(extra=hull("ah1z",(-.9,.7,-4.4),(.9,3.1,-.6)))
def shell(c,n,cy,h,mat,low,e=.42,cz=.0,rows=7,rim=.018):
    """Helmet: a rounded box over the block head, open below the line low(a), a = 0 in front."""
    sp=lambda v,k:math.copysign(abs(v)**k,v); A=np.linspace(0,2*math.pi,25)[:-1]; G=[]
    def pt(a,y,s=1.): t=max(-1,min(1,(y-cy)/h[1])); r=max(0,1-abs(t)**(2/e))**(e/2) if abs(t)<1 else 0; return V(sp(math.sin(a),e)*h[0]*r*s,y,cz-sp(math.cos(a),e)*h[2]*r*s)
    top=cy+h[1]
    for i in range(rows+1): u=i/rows; G.append([pt(a,top-(top-low(a))*(1-math.cos(u*math.pi/2) if u<1 else 1)-1e-4) for a in A])
    G.insert(0,[V(0,top,cz)]*len(A)); c.grid(n,G,mat,True); c.grid(n,[G[-1],[q*V(.93,1,.93)+V(0,.012,0) for q in G[-1]]],"dark",True,out=(0,-1,0)); return pt
def band(c,n,pt,a0,a1,y0,y1,o,mat,steps=10,th=.012):
    A=np.linspace(a0,a1,steps); f=lambda y,k:[pt(a,y,k) for a in A]; c.grid(n,[f(y1,1+o),f((y0+y1)/2,1+o+.012),f(y0,1+o)],mat,out=None if 0 else (0,.0,-1)); c.grid(n,[f(y1,1+o),f(y1,1+o-th/.28)],"dark",out=(0,1,0)); c.grid(n,[f(y0,1+o),f(y0,1+o-th/.28)],"dark",out=(0,-1,0))
LIVE=json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),"h_live.json"))) if os.path.exists(os.path.join(os.path.dirname(os.path.abspath(__file__)),"h_live.json")) else {}
ONLY=[]
STYLE=dict(vega="civil",taxi="civil",patrol="civil",vihr="civil",bizon="civil",baton="civil",marshrut="civil",granit="civil",dalny="civil",ulitka="civil",lyagushka="civil",pozharka="work",kaplya="work",kovsh="work",zhuravl="work",pahar="work",kolos="work")          # what lies on the dashboard goes by who drives
CARS={}
# ------------------------------------------------------------------ the army's lorries and what rides on them: a whole cab where boxes used to stand
def gut(key,x,fl,roof,zfr,zbk,win,zf,far=0.):
    """The old seats, the board and the wheel leave the hull; every other line of the mesh stays as it is."""
    f=A+"/meshes/"+key+".obj"; L=open(f).read().rstrip("\n").split("\n"); P=np.array([l[2:].split() for l in L if l[:2]=="v "],float); g=None; F=[]; drop=set()
    for i,l in enumerate(L):
        if l[:2]=="g ":
            g=l[2:].strip()
            if g in("swheel","swheel~"): drop.add(i)
        elif g in("swheel","swheel~") and l[:2] in("f ","s "): drop.add(i)
        elif l[:2]=="f " and g=="body": F.append((i,[int(q.split("/")[0])-1 for q in l[2:].split()]))
    ids=np.unique(np.round(P,3),axis=0,return_inverse=True)[1].reshape(-1); par=np.arange(ids.max()+1)
    def up(a):
        while par[a]!=a: par[a]=par[par[a]]; a=par[a]
        return a
    for _,q in F:
        a=up(ids[q[0]])
        for b in q[1:]:
            b=up(ids[b])
            if a!=b: par[b]=a
    G={}
    for i,q in F: G.setdefault(up(ids[q[0]]),[]).append((i,q))
    n=0
    for c_ in G.values():
        p=P[[k for _,q in c_ for k in q]]; lo,hi=p.min(0),p.max(0)
        if abs(lo[0])>x+.03 or abs(hi[0])>x+.03 or lo[1]<fl-.40 or hi[1]>roof or lo[2]<zfr-.10 or hi[2]>zbk+.03+far or hi[1]<fl+.02 or lo[2]>zbk-.05+far: continue
        if lo[1]>win-.10 and hi[2]<zf+.02: continue                 # the frame of the windscreen
        if len(c_)<2 and (lo[1]>roof-.10 or min(abs(lo[0]),abs(hi[0]))>x-.02): continue          # a plate of the shell itself
        n+=len(c_); drop|={i for i,_ in c_}
    if not drop: return 0
    K=[l for i,l in enumerate(L) if i not in drop]; use=[set(),set(),set()]
    for l in K:
        if l[:2]=="f ":
            for q in l[2:].split():
                for w,a in enumerate(q.split("/")): use[w].add(int(a))
    num=[{a:i+1 for i,a in enumerate(sorted(u))} for u in use]; at=[0,0,0]; out=[]
    for l in K:
        w=("v ","vt","vn").index(l[:2]) if l[:2] in("v ","vt","vn") else -1
        if w>=0:
            at[w]+=1
            if at[w] in use[w]: out.append(l)
        elif l[:2]=="f ": out.append("f "+" ".join("/".join(str(num[w][int(a)]) for w,a in enumerate(q.split("/"))) for q in l[2:].split()))
        else: out.append(l)
    open(f,"w").write("\n".join(out)+"\n"); m=A+"/meshes/"+key+"_parts.json"; j=json.load(open(m)); j.get("parts",j).pop("swheel",None); json.dump(j,open(m,"w"),separators=(",",":")); return n
#   eye, half the width, front, back, floor, roof, sill, door from to, how far the board lies below the eye, its face; back wall up to (0: none), pictures; who else sits there
ARMY=dict(
 v9=dict(E=(-.42,1.609,.02),x=.86,z=(-1.13,.13),y=(.615,1.82,1.235),d=(-.98,.10),yd=.34,zf=-.74,top=0,dm="dark",more=((.42,1.609,.02),(-.42,1.589,.66),(.42,1.589,.66)),far=.92,ri=.18,rear=1.03),
 shakal=dict(E=(-.42,1.579,.06),x=.79,z=(-1.02,.13),y=(.635,1.775,1.225),d=(-.89,.09),yd=.335,zf=-.70,top=0,dm="dark",more=((.42,1.579,.06),(-.42,1.559,.56),(.42,1.559,.56)),far=.80,ri=.16,rear=.90),
 shershen=dict(E=(-.42,1.639,.02),x=.81,z=(-1.07,.09),y=(.655,1.835,1.265),d=(-.89,.05),yd=.345,zf=-.72,top=0,wall="sand",dm="dark",more=((.42,1.639,.02),(-.42,1.619,.55),(.42,1.619,.55)),far=.82,ri=.10,rear=.88),
 bars=dict(E=(-.62,1.64,.03),x=1.02,z=(-.86,.44),y=(.68,1.865,1.41),d=(-.55,.39),yd=.27,zf=-.60,top=0,wall="sand",dm="dark",more=((.62,1.64,.03),(-.62,1.64,1.00),(.62,1.64,1.00)),far=1.05),
 kaban=dict(E=(-.55,2.02,-.11),x=1.00,z=(-.97,.33),y=(.85,2.31,1.63),d=(-.65,.27),yd=.36,zf=-.74,top=0,wall="grey",dm="dark",more=((.55,2.02,-.11),)),
 kuznets=dict(E=(-.62,2.46,-2.71),x=1.13,z=(-3.80,-1.43),y=(1.31,2.77,2.11),d=(-3.31,-2.43),yd=.36,zf=-3.34,top=2.21,more=((.62,2.46,-2.71),(-.62,2.46,-1.80),(.62,2.46,-1.80)),hang=False),
 mamont=dict(E=(-.58,2.64,-.17),x=1.13,z=(-.88,.32),y=(1.36,2.89,2.09),d=(-.55,.19),yd=.52,zf=-.77,top=0,wall="sand",dm="dark",more=((.58,2.64,-.17),)),
 sanitar=dict(E=(-.52,2.0,-.75),x=.98,z=(-1.56,-.01),y=(.98,2.07,1.50),d=(-1.17,-.29),yd=.47,zf=-1.36,top=2.07,wall="grey",dm="dark",more=((.52,2.0,-.75),),hang=False),
 titan=dict(arch=(.84,1.41,-4.20,-2.75),E=(-.72,2.54,-3.53),x=1.22,z=(-4.67,-2.75),y=(1.33,2.85,2.15),d=(-4.16,-3.23),yd=.36,zf=-4.16,top=2.25,wall="grey",dm="dark",more=((.72,2.54,-3.53),(0,2.54,-3.45)),tun=False),
 tur=dict(E=(-.58,2.38,-1.05),x=1.05,z=(-1.90,-.73),y=(1.21,2.60,1.97),d=(-1.73,-.99),yd=.37,zf=-1.67,top=2.06,more=((.58,2.38,-1.05),)),
 utes=dict(E=(-.62,2.58,-2.77),x=1.14,z=(-3.80,-2.25),y=(1.42,3.01,2.07),d=(-3.45,-2.33),yd=.47,zf=-3.40,top=0,more=((.62,2.58,-2.77),)),
 vol=dict(E=(-.58,2.30,-1.59),x=1.05,z=(-2.70,-1.05),y=(1.19,2.51,1.90),d=(-2.19,-1.41),yd=.37,zf=-2.21,top=1.99,more=((.58,2.30,-1.59),)),
 grad=dict(E=(-.55,2.30,-1.02),x=1.05,z=(-1.78,-.69),y=(1.17,2.51,1.89),d=(-1.61,-.91),yd=.38,zf=-1.60,top=1.97,mates=((.55,2.30,-1.02),)),
 zu23=dict(E=(-.55,2.30,-1.02),x=1.05,z=(-1.78,-.69),y=(1.17,2.51,1.89),d=(-1.61,-.91),yd=.38,zf=-1.60,top=1.97,mates=((.55,2.30,-1.02),)),
 katyusha=dict(E=(-.46,2.02,-.74),x=.87,z=(-1.50,-.41),y=(.81,2.23,1.66),d=(-1.37,-.51),yd=.35,zf=-1.31,top=1.73,mates=((.46,2.02,-.74),),old=True),
 uragan=dict(arch=(.88,1.43,-4.06,-2.75),E=(-.70,2.22,-3.95),x=1.31,z=(-4.70,-2.75),y=(1.185,2.76,1.97),d=(-4.21,-3.33),yd=.26,zf=-4.56,top=2.04,mates=((.70,2.22,-3.95),),ops=("cam",)),
 nasams=dict(arch=(.78,1.27,-3.64,-2.36),E=(-.68,2.36,-3.22),x=1.20,z=(-4.27,-2.36),y=(1.185,2.83,1.92),d=(-3.95,-2.87),yd=.40,zf=-3.85,ru=False,mates=((.68,2.36,-3.22),),ops=("rad",)),
 s125=dict(E=(-.76,2.50,-3.42),x=1.37,z=(-4.55,-2.46),y=(1.41,2.91,2.05),d=(-4.09,-3.05),yd=.43,zf=-4.05,mates=((.76,2.50,-3.42),),ops=("rad",)),
 s350=dict(E=(-.80,2.60,-4.86),x=1.41,z=(-5.95,-3.64),y=(1.48,3.05,2.17),d=(-5.39,-4.29),yd=.41,zf=-5.49,mates=((.80,2.60,-4.86),),ops=("rad","cam")),
 s500=dict(E=(-.82,2.72,-6.02),x=1.49,z=(-7.25,-4.76),y=(1.60,3.19,2.28),d=(-6.69,-5.59),yd=.43,zf=-6.65,mates=((.82,2.72,-6.02),),ops=("rad","cam")),
 thaad=dict(arch=(.84,1.52,-4.91,-3.64),E=(-.62,2.62,-4.72),x=1.32,z=(-5.50,-3.64),y=(1.325,3.01,2.08),d=(-5.17,-4.19),yd=.51,zf=-5.33,ru=False,wall="sand",dm="dark",mates=((.62,2.62,-4.72),),ops=("rad",)),
 irist=dict(arch=(.82,1.39,-4.44,-3.04),E=(-.66,2.62,-4.05),x=1.20,z=(-4.84,-3.04),y=(1.262,3.07,2.14),d=(-4.55,-3.55),yd=.45,zf=-4.66,ru=False,mates=((.66,2.62,-4.05),),ops=("rad",)),
 btm3=dict(E=(-.55,2.72,-2.19),x=1.28,z=(-3.36,-1.65),y=(1.37,2.91,2.14),d=(-2.91,-2.05),yd=.54,zf=-2.82,top=2.25,more=((.55,2.72,-2.19),)))
def seals(c,key,x,fl,roof,d,win,names=("door_fl","door_fr")):
    """Rubber round each door: it lies on the gap between door and wall and swings with the door."""
    R=obj(key)
    for sg,n,m in((-1,names[0],"door_l"),(1,names[1],"door_r")):
        if n not in R: continue
        D=R[n][...,:3].astype(float); q=D.reshape(-1,3); T=np.concatenate([D[:,[0,1,2]],D[:,[0,2,3]]]); e1,e2=T[:,1]-T[:,0],T[:,2]-T[:,0]
        def far(y,z):
            o=V(sg*.55,y,z); r=V(sg,0,0); h=np.cross(r,e2); a=(e1*h).sum(1); ok=np.abs(a)>1e-9; f=np.where(ok,1/np.where(ok,a,1),0); w=o-T[:,0]; u=f*(w*h).sum(1); g=np.cross(w,e1); v=f*(g*r).sum(1); t=f*(e2*g).sum(1); k=ok&(u>-1e-4)&(v>-1e-4)&(u+v<1+1e-4)&(t>.05)&(t<1.4); return .55+t[k].min() if k.any() else None
        big=D[(np.abs(D[...,0]).mean(1)>.5)]; za,zb=door_of(key,n,0,0)[2][2],float(q[:,2].max()); up=min(roof,float(q[:,1].max())+.016); c.part(m,*c.piv[m]) if m in c.piv else None
        for z0,z1 in((za-.045,za+.030),(zb-.030,zb+.045)):              # the two sides, as the wall leans
            zm=z1+.012 if z0<za else z0-.012; Y=np.linspace(win-.06,up-.006,4); H_=[(y,far(y,zm)) for y in np.linspace(win-.04,up-.06,9)]; H_=[(y,v) for y,v in H_ if v]
            if len(H_)<3: continue
            a_,b_=np.polyfit([y for y,_ in H_],[v for _,v in H_],1); X=[a_*y+b_ for y in Y]
            for (ya,xa),(yb,xb) in zip(zip(Y,X),list(zip(Y,X))[1:]): c.quad(m,(sg*(xb-.014),yb,z0),(sg*(xb-.014),yb,z1),(sg*(xa-.014),ya,z1),(sg*(xa-.014),ya,z0),"rubber",out=(-sg,0,0))
        X=[far(up-.06,z) for z in np.linspace(za+.05,zb-.05,5)]; X=[v for v in X if v]
        if X: xr=min(X); c.quad(m,(sg*(xr-.024),up+.022,za-.045),(sg*(xr-.024),up+.022,zb+.045),(sg*(xr-.014),up-.056,zb+.045),(sg*(xr-.014),up-.056,za-.045),"rubber",out=(-sg,0,0))
        xs=[far(win-.005,z) for z in np.linspace(za+.05,zb-.05,5)]; xs=[v for v in xs if v]
        if xs: xr=min(xs); c.quad(m,(sg*(xr-.012),win+.026,za),(sg*(xr-.012),win+.026,zb),(sg*(x-.018),win-.03,zb),(sg*(x-.018),win-.03,za),"rubber",out=(-sg,0,0))
def army(key):
    """A lorry of the army: the same kit as in the big launchers, cut to its size."""
    k=ARMY[key]; E=V(*k["E"]); x=k["x"]; zfr,zbk=k["z"]; fl,roof,win=k["y"]; ru=k.get("ru",True); l="_ru" if ru else "_en"; gut(key,x,fl,roof,zfr,zbk,win,k["zf"],k.get("far",0.)); fl+=.012; c=Cabin(key); c.part("body"); p="body"; top=k.get("top",roof); m0=E[0]+.235+.155; W=x-.02
    pages=("map",)+tuple(k.get("ops",())); ops=[]; u=m0
    for pg in pages:
        if u+.13<W: ops.append((u,.0,.26,.215,pg)); u+=.29
    f=cell(c,-x,x,E,zfr,zbk,fl,roof,win,k.get("wall","oliver"),k.get("dm","olive"),ru,ops=ops,mates=[V(*e) for e in k.get("mates",())],door={-1:door_of(key,"door_fl",*k["d"]),1:door_of(key,"door_fr",*k["d"])},ydash=k["yd"],zf=k["zf"],wd=max(0,k["yd"]-.38),back="quilt" if top else None,backtop=top if top and top<roof-.02 else None,ri=k.get("ri"),rz=.27 if "rear" not in k else k.get("rz",.39))
    if "rear" in k: ri=k["ri"]; c.quad(p,(-x+.01,fl,zbk),(x-.01,fl,zbk),(x-.01,fl,k["rear"]),(-x+.01,fl,k["rear"]),"rubber",out=(0,1,0)); c.quad(p,(-x+ri,roof-.01,zbk),(x-ri,roof-.01,zbk),(x-ri,roof-.01,k["rear"]),(-x+ri,roof-.01,k["rear"]),"quilt",out=(0,-1,0)); c.box(p,(0,roof-.02,(zbk+k["rear"])/2),(.05,.012,.03),"white",bev=.006)
    for e in k.get("more",()): seat_truck(c,V(*e),floor=e[1]-fl); c.box(p,(e[0],roof-.055,k["zf"]+(.33 if "rear" not in k else k.get("rz",.39)+.12)),(.19,.010,.075),"dark",rot((1,0,0),28),.008) if e[2]<E[2]+.3 and roof-E[1]>.16 else None
    for n,h,hh in(("truck",.045,.11),("lights",-.045,.062)):                     # switches beside the screen, the radio, a box for gloves
        if u+.10<W: c.panel(p,f.sub(u-.03,h,.002),.17,n+l,hh)
    u+=.20
    if u+.10<W: c.panel(p,f.sub(u,.03,.002),.17,"radio"+l,.12); u+=.21
    if u+.16<W: c.box(p,f.at((u-.08+W)/2,-.01,.002),((W-u+.08)/2-.02,.078,.010),"dark",f.R,.006); c.box(p,f.at((u-.08+W)/2,.045,.014),(.045,.008,.005),"metal",f.R,.002)
    c.cyl(p,f.at(W-.34,.085,.045),f.at(W-.03,.085,.045),.010,"rubber",8); [c.cyl(p,f.at(W-q,.085,.0),f.at(W-q,.085,.045),.008,"metal",6) for q in(.33,.05)]        # something to hold on to
    hw=.14 if abs(E[0])>.5 else .09
    if "arch" in k:                                                                # the front wheels stand under the floor here
        a0,a1,a2,a3=k["arch"]
        for sg in(-1,1): c.box(p,(sg*(a0+x-.02)/2,(fl+a1)/2,(a2+a3)/2),((x-.02-a0)/2,(a1-fl)/2,(a3-a2)/2),"dark",bev=.03); c.quad(p,(sg*a0 if sg>0 else -x+.03,a1+.004,a2+.03),(x-.03 if sg>0 else -a0,a1+.004,a2+.03),(x-.03 if sg>0 else -a0,a1+.004,a3-.03),(sg*a0 if sg>0 else -x+.03,a1+.004,a3-.03),"rubber",out=(0,1,0))
    if k.get("tun",True): tunnel(c,E,l,0,fl=fl,names=("elec","cb"),w=hw)
    if top and k.get("hang",True):
        y0=min(fl+.44,top-.55); rack(c,p,rackf(0,y0,zbk-.05),("radio"+l,"cb"+l) if top-y0<.75 else ("radio"+l,"cb"+l,"cdu"+l)); handset(c,p,(.20,min(top-.12,y0+.42),zbk-.05),rot((0,1,0),180)); extinguisher(c,p,(-x+.12,fl+.03,zbk-.08))
        for q in(-.66*x,.66*x): c.box(p,(q,fl+.26,zbk-.06),(.22,.22,.05),"sand" if k.get("wall")=="sand" else "dark" if k.get("wall")=="grey" else "olive",bev=.012)
    else: extinguisher(c,p,(-hw-.10,fl+.02,E[2]+.28),.30,.045)
    if "rear" not in k: seals(c,key,x,fl,roof,k["d"],win)                                   # the posts of a car lean: its doors have their own edge
    c.part("body"); hx=x-.07 if "rear" not in k else x-k["ri"]-.02; hz=k["d"][0] if "rear" not in k else k["z"][1]-.50
    for sg in(-1,1): c.cyl(p,(sg*hx,roof-.10,hz+.12),(sg*hx,roof-.10,hz+.42),.011,"rubber",8); [c.cyl(p,(sg*hx,roof-.10,q),(sg*hx,roof-.02,q),.008,"metal",6) for q in(hz+.13,hz+.41)]      # a handle over each door
    c.finish(extra=hull(key,(-x-.4,fl-.4,zfr-.6),(x+.4,roof+.4,zbk+.4),("table","cage","pod","cap","jack","radar","ram0","ram1","ram2","mount","gun","tailgate","tool","reel","lid")))
for _k in ARMY: CAB[_k]=lambda _k=_k: army(_k)
CARS.update({k:(None,"army") for k in "muha rys skorpion".split()})
_a,sys.argv=sys.argv,["x"]
import h_rigs,h_all
sys.argv=_a; CARS.update({k:(None,"army") for k in h_all.D["cars"]+h_all.D["rigs"] if k not in ARMY and '"swheel"' in open(A+"/meshes/"+k+"_parts.json").read()})
@cab
def cars():
    """Dials, screen, radio and hands for the pick-ups and army lorries; their seats and dashboards are part of the hull mesh."""
    H={"v9":(.82,.02),"shakal":(.79,.06),"shershen":(.85,.02)}
    OPEN=dict(rys=(-.36,1.11,-.32,.200,28,"army"),skorpion=(-.36,.99,-.52,.182,28,"army"),shmel=(0,.50,-.20,.158,38,"sport"))             # open cars: a wheel worth holding, the rest as it was
    for key in (ONLY or CARS):
        c=Cabin(key); p="body"
        if key in OPEN: x_,y_,z_,r,tl,kd=OPEN[key]; saloons.strip(key,[],()); w=V(x_,y_,z_); ax=V(0,math.sin(math.radians(tl)),math.cos(math.radians(tl))); c.part("body"); saloons.helm(c,x_,y_,z_,r,tl,kd,saloons.PAL["red" if kd=="sport" else "army"],col=False); q=np.zeros((1,3)); r+=.014
        else: j=json.load(open(A+"/meshes/"+key+"_parts.json")); j=j.get("parts",j)["swheel"]; w=V(*j["pivot"]); ax=V(*j["axis"]); q=obj(key)["swheel"][...,:3].reshape(-1,3)-w; r=np.linalg.norm(q-(q@ax)[:,None]*ax,axis=1).max(); c.part("swheel",w,ax)
        bar=ax[1]>.9; v9=key in H
        if key in LIVE and not bar:                        # a body of the new kind: its dashboard says where the dials and the screen are
            l_=LIVE[key]; K_=l_["clock"]; e=V(l_["seat"][0],l_["seat"][1]+.79,l_["seat"][2]-.06); f=np.cross(ax,nz(np.cross((0,1,0),ax))); rim=lambda a:w+(V(1,0,0)*math.cos(math.radians(a))+f*math.sin(math.radians(a)))*(r-.014); R,L=rim(22),rim(158); g=tilted((K_[0],K_[1],K_[2]+.004),2); hw,hh=K_[3],K_[4]; c.quad(p,g.at(-hw,hh),g.at(hw,hh),g.at(hw,-hh),g.at(-hw,-hh),"black",out=g.n); rr=min(hh*.90,hw*.30)
            c.gauge(p,g.sub(-hw*.50,0,.002),rr,"kmh"); c.gauge(p,g.sub(hw*.50,0,.002),rr,"trpm")
            for k,n in enumerate(("fuel","temp")): c.gauge(p,g.sub(0,hh*(.44-.88*k),.002),rr*.42,n)
            for sg in(-1,1): c.gauge(p,g.sub(sg*hw*.90,-hh*.35,.002),rr*.30,"oil" if sg<0 else "air"); c.lamp(p,g.sub(sg*hw*.90,hh*.50,.002),.0045,[60,255,90] if sg<0 else [80,140,255],"on" if sg<0 else "lights")
            if len(K_)>5: g2=tilted((K_[5],K_[6],K_[7]+.005),2); c.mfd(p,g2.sub(0,0,0),K_[8]*2.02,"map",K_[9]*2.02,frame=False)
            dashtop(c,key,w,e,STYLE.get(key,"army")); print("   ",key,"cells",c.room,"things",c.things); crew(c,e,"truck",("swheel",R),("swheel",L)); c.finish(); continue
        if bar: R,L=[w+V(sg*(r-.07),0,0)+q[np.abs(q[:,0]-sg*r).argmin()]*V(0,1,1) for sg in (1,-1)]; e=w+V(0,.62,.60)
        else:
            f=np.cross(ax,nz(np.cross((0,1,0),ax))); rim=lambda a:w+(V(1,0,0)*math.cos(math.radians(a))+f*math.sin(math.radians(a)))*(r-.014); R,L=rim(28),rim(152); e=V(w[0],H[key][0]+.789,H[key][1]) if v9 else w+V(0,.53,.45)
            zd=w[2]-(.17 if v9 else .20); yb=w[1]+.06; T,B=(yb+.0,yb-.10) if v9 else (None,None)
            if not v9:                                     # find the old painted dials: the flat quad behind the wheel
                Q=obj(key)["body"][...,:3]; m=Q.mean(1); ok=(np.abs(m[:,0]-w[0])<.02)&(np.abs(m[:,2]-zd-.053)<.012)&(np.ptp(Q[...,0],1)>.30)&(np.ptp(Q[...,1],1)<.16)&(np.ptp(Q[...,1],1)>.06); T,B=(Q[ok][0][:,1].max(),Q[ok][0][:,1].min()) if ok.any() else (w[1]+.10,w[1]-.01); lone=not ok.any()
            g=tilted((w[0],(T+B)/2,zd+(.052 if v9 else .058)),3); hh=(T-B)/2+.012; c.quad(p,g.at(-.19,hh),g.at(.19,hh),g.at(.19,-hh),g.at(-.19,-hh),"black",out=g.n); rr=hh*.80
            c.gauge(p,g.sub(-.085,0,.002),rr,"kmh"); c.gauge(p,g.sub(.085,0,.002),rr,"trpm")
            for k,n in enumerate(("fuel","temp")): c.gauge(p,g.sub(0,hh*(.44-.88*k),.002),hh*.36,n)
            for sg in (-1,1): c.gauge(p,g.sub(sg*.168,-hh*.2,.002),.019,"oil" if sg<0 else "air"); c.lamp(p,g.sub(sg*.168,hh*.55,.002),.005,[60,255,90] if sg<0 else [80,140,255],"on" if sg<0 else "lights")
            A0=np.linspace(math.pi*.03,math.pi*.97,11); c.grid(p,[[g.at(math.cos(a)*(.195+o),-hh+math.sin(a)**.55*(2*hh+.004+o),k) for a in A0] for o,k in ((0,0),(.003,.060),(.010,.064),(.014,.05),(.016,-.03))],"black",out=g.u)
            if not v9 and lone: crew(c,e,"truck",("swheel",R),("swheel",L)); c.finish(); continue          # a seat in the middle: nothing but the dials
            x=0. if v9 else 0.; ym=yb-.06 if v9 else (T+B)/2-.035; g=tilted((x,ym,zd+(.055 if v9 else .058)),2); c.mfd(p,g.sub(0,.0 if v9 else .012,.0),.315 if v9 else .335,"map",.235 if v9 else .215)
            if not v9: c.panel(p,g.sub(0,-.130,.002),.24,"truck_ru",.052)
            g2=tilted((-w[0],(T+B)/2,zd+(.055 if v9 else .058)),2); c.panel(p,g2.sub(0,0,.001),.17,"radio_ru",.115 if not v9 else .10); 
            if not v9: handset(c,p,(-w[0]+.15,(T+B)/2-.01,zd+.085))
        if not bar and key not in h_rigs.R_: dashtop(c,key,w,e,STYLE.get(key,"army")); print("   ",key,"cells",c.room,"things",c.things)
        if key in h_rigs.R_: k_=h_rigs.R_[key][0]; e=V(*k_["cab"]); [crew(c,V(*m_),"truck") for m_ in ()]
        crew(c,e,"truck",("swheel",R),("swheel",L)); [crew(c,V(*m_),"truck") for m_ in (h_rigs.R_[key][0]["mates"] if key in h_rigs.R_ else ())]; c.finish()
@cab
def crew_kit():
    """Head-gear, in blocks, origin at the neck, for a head of eight pixels."""
    c=Cabin("crew"); D=math.radians
    def low(front,side,back,w=62,s=16):
        def f(a): d=abs((math.degrees(a)+180)%360-180); k=max(0,min(1,(d-w)/s)); k=k*k*(3-2*k); m=max(0,min(1,(d-100)/50)); return (front*(1-k)+side*k)*(1-m)+back*m
        return f
    n=c.part("helmet_heli"); pt=shell(c,n,.245,(.304,.300,.306),"helmet",low(.355,.05,.03)); band(c,n,pt,D(-66),D(66),.385,.495,.05,"visor"); 
    for sg in (-1,1): c.pillow(n,(sg*.285,.17,.01),(.040,.105,.090),"dark",e=(.6,.5)); c.cyl(n,(sg*.285,.40,-.07),(sg*.318,.40,-.07),.026,"metal",12,bev=.005)
    c.tube(n,[(-.315,.13,-.06),(-.31,.085,-.18),(-.22,.07,-.285),(-.09,.075,-.30)],.0085,"dark",7); c.pillow(n,(-.075,.078,-.298),(.026,.017,.016),"rubber",e=(.8,.8),n=10,m=6); c.box(n,(0,.45,-.318),(.040,.045,.016),"dark",bev=.006); c.tube(n,[(.26,.10,.12),(.27,.02,.20),(.20,-.12,.25),(.16,-.30,.23)],.010,"rubber",7)
    n=c.part("helmet_jet"); pt=shell(c,n,.245,(.304,.300,.306),"helmetg",low(.36,.05,.03,70,14)); band(c,n,pt,D(-82),D(82),.175,.385,.045,"visor",13)
    for sg in (-1,1): c.pillow(n,(sg*.283,.16,.02),(.032,.095,.085),"helmetg",e=(.6,.5))
    c.pillow(n,(0,.085,-.275),(.092,.098,.082),"gripr",rot((1,0,0),-10),(.7,.6)); c.cyl(n,(0,.075,-.345),(0,.070,-.372),.036,"dark",14,bev=.006); c.cyl(n,(.055,.045,-.33),(.066,.035,-.352),.018,"metal",10); c.tube(n,[(0,.03,-.335),(0,-.06,-.36),(-.05,-.16,-.31),(-.12,-.27,-.21)],.026,"rubber",10); c.box(n,(0,.515,-.13),(.022,.012,.10),"dark",bev=.005)
    n=c.part("helmet_tank"); pt=shell(c,n,.24,(.298,.292,.300),"tanker",low(.375,.05,.02,58,18))
    for x in (-.185,-.095,0,.095,.185):
        w=math.sqrt(max(0,1-(abs(x)/.34)**4)); c.tube(n,[(x,.40,-.262*w-.01),(x,.485*w+.01,-.215*w),(x,.518*w,-.06),(x,.518*w,.09),(x,.47*w+.01,.235*w),(x,.33,.285*w),(x,.16,.287*w)],.030,"tanker",8)
    for sg in (-1,1): c.pillow(n,(sg*.292,.16,.0),(.045,.105,.095),"tanker",e=(.7,.6)); c.lathe(n,(sg*.325,.16,0),(sg,0,0),[(0,.055),(.012,.052),(.02,.03),(.021,1e-4)],"dark",16); c.tube(n,[(sg*.28,.08,-.03),(sg*.235,.0,-.10),(sg*.10,-.025,-.17)],.012,"tanker",7)
    for sg in (-1,1): c.pillow(n,(sg*.092,.425,-.300),(.080,.050,.030),"rubber",e=(.6,.7)); c.pillow(n,(sg*.092,.425,-.322),(.062,.036,.018),"visor",e=(.6,.7))
    c.tube(n,[(.33,.12,-.02),(.32,.03,.02),(.25,-.10,.10),(.17,-.28,.16)],.010,"rubber",7); c.cyl(n,(-.06,-.035,-.155),(-.035,-.035,-.175),.022,"dark",10); c.cyl(n,(.06,-.035,-.155),(.035,-.035,-.175),.022,"dark",10)
    n=c.part("helmet_truck"); pt=shell(c,n,.265,(.306,.288,.308),"helmet",low(.335,.13,.09,60,30)); c.tube(n,[pt(a,.345,1.012) for a in np.linspace(0,2*math.pi,25)],.011,"strap",6,1); band(c,n,pt,D(-55),D(55),.375,.475,.055,"visor")
    for sg in (-1,1): c.tube(n,[(sg*.285,.16,-.03),(sg*.245,.05,-.10),(sg*.12,-.018,-.20),(0,-.03,-.235)],.010,"strap",7); c.box(n,(sg*.30,.31,-.02),(.012,.022,.07),"dark",bev=.005)
    c.pillow(n,(0,-.022,-.232),(.05,.02,.022),"dark",e=(.7,.7)); c.finish()
import saloons                                            # the cars for peace have rooms of their own
saloons.gc=sys.modules[__name__]
for _k,_f in saloons.SAL.items(): CAB[_k]=_f; CARS.pop(_k,None)
if __name__=="__main__":
    if sys.argv[1:2]==["cars"] and sys.argv[2:]: ONLY[:]=[k for k in sys.argv[2:] if k in CARS]; sys.argv[2:]=[]
    for k in (sys.argv[1:] or CAB): CAB[k]()
