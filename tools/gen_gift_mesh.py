# -*- coding: utf-8 -*-
"""What came as a present from Walter (the mod «Rockets», all rights to it given to the owner of this one, 31.12.2026), in the manner of our own machines:
Geran-3, Geran-4, Geran-5 and the jet «Filin» with the catapult they start from.   python3 gen_gift_mesh.py <id>, then pixel.py <id>
The present itself is not kept here: GIFT names the folder of its shapes."""
import sys,os,json
KEY=sys.argv[1]
from uavlib import *
GIFT=os.environ.get("GIFT","/home/claude/work/gift2/fab/assets/rockets/mesh/"); B="body"
FLAT.update(edge=(110,114,116),tip=(206,92,30),case=(62,68,54),rocket=(92,96,92))
def load(n): d=json.load(open(GIFT+n+".json")); return np.array(d["vertices"],float).reshape(-1,3,12)
def tone(c):
    """a flat colour becomes a paint of its own"""
    c=tuple(int(round(min(1,max(0,v))*255/6)*6) for v in c[:3]); k="g%02x%02x%02x"%c; FLAT.setdefault(k,c); return k
def gift(p,n,at=(0,0,0),s=1.,turn=True,keep=None,paint=None,mirror=False):
    """Their nose looks along +Z, ours along -Z. Two halves of a face are put together again. keep(centre, colour): what to take; paint(colour): the name of our own paint for it."""
    T=load(n); P=T[:,:,:3].copy(); N=T[:,:,3:6].mean(1); C=T[:,:,8:11].mean(1)
    if turn: P[...,0]*=-1; P[...,2]*=-1; N[:,0]*=-1; N[:,2]*=-1
    P=P*s+np.array(at,float); i=0; made=0
    while i<len(P):
        a=P[i]; q=None
        if i+1<len(P) and np.abs(C[i]-C[i+1]).max()<.004 and N[i]@N[i+1]>.999:
            b=P[i+1]; same=[(j,k) for j in range(3) for k in range(3) if np.abs(a[j]-b[k]).max()<1e-5]
            if len(same)==2:
                ja=({0,1,2}-{same[0][0],same[1][0]}).pop(); kb=({0,1,2}-{same[0][1],same[1][1]}).pop(); q=(a[ja],a[(ja+1)%3],b[kb],a[(ja+2)%3])
        pts=q if q is not None else (a[0],a[1],a[2],a[2]); c=C[i]; m=np.mean(pts,0)
        if keep is None or keep(m,c): quad(p,*[tuple(v) for v in pts],(paint(c) if paint and paint(c) else tone(c)),tuple(N[i])); made+=1
        i+=2 if q is not None else 1
    return made
# height and z of the airframe's centre, rail pitch (deg), rail length; copied by hand into physics/DroneModel.java
FLAT.update(army_a=(104,116,74),army_b=(72,82,52))
def army(c):
    """The red frame of the launcher in the green of our army."""
    return None if c[0]<1.8*max(c[1],c[2]) or c[0]<.3 else "army_a" if c[0]>.5 else "army_b"
RAMP={"geran3":(1.40,1.1,14,3.6),"geran4":(1.40,1.1,14,3.6),"geran5":(1.62,1.5,13,5.4),"filin":(2.04,.2,11.2,2.6)}
# --------------------------------------------------------------------------------------------- what the air defence fires, each its own
FLAT.update(m_grey=(150,154,150),m_green=(96,108,78),m_white=(226,228,224),m_sand=(196,178,138),m_dark=(48,50,52),m_black=(26,27,29),m_red=(176,44,36),m_yel=(222,176,52),m_nose=(206,204,192),m_steel=(120,124,126),m_radome=(232,226,206),m_blue=(108,124,138))
def shaft(p,L,r,body,nose="m_nose",ogive=2.6,bands=(),noz=.72,n=14,z0=None,z1=None):
    """A body of revolution: pointed at -z, a nozzle at +z. ogive: length of the nose in diameters; bands: (from, to, kind) as shares of the length."""
    a=-L/2 if z0 is None else z0; b=L/2 if z1 is None else z1; o=ogive*2*r if nose else 0
    if nose: lathe(p,[(a+o*t,max(.004,r*math.sin(math.pi/2*t**.72))) for t in np.linspace(0,1,8)],nose,n,"z")
    cuts=sorted({0.,1.,*[q for x in bands for q in x[:2]]}); zz=lambda t:a+o+(b-a-o)*t
    for u,v in zip(cuts,cuts[1:]):
        k=next((x[2] for x in bands if x[0]<=(u+v)/2<=x[1]),body); lathe(p,[(zz(u),r),(zz(v),r)],k,n,"z")
    lathe(p,[(b,r),(b+.01,r*.93),(b+.01,r*noz)],"m_dark",n,"z"); lathe(p,[(b+.01,r*noz),(b-r*1.2,r*.45),(b-r*1.2,.003)],"m_black",n,"z",(0,0,0),(0,0,1))
def fins(p,r,z,cr,ct,span,sweep=0.,k="m_grey",count=4,turn=45,th=.02,at=(0,0)):
    """Flat fins round the body: z of the leading edge at the root."""
    for i in range(count):
        a=math.radians(turn+360*i/count); u=np.array((math.cos(a),math.sin(a),0.)); v=np.array((-math.sin(a),math.cos(a),0.)); q=[(r*.92,z),(r+span,z+sweep),(r+span,z+sweep+ct),(r*.92,z+cr)]
        for sg in(-1,1): quad(p,*[tuple(u*x+v*sg*th/2*(1 if x<r+span*.5 else .5)+np.array((at[0],at[1],zz))) for x,zz in q],k,tuple(v*sg))
        for (x0,z0_),(x1,z1_) in zip(q[:3],q[1:4]):
            m=u*(x0+x1)/2+np.array((0,0,(z0_+z1_)/2)); c=u*(r+span*.5)+np.array((0,0,z+cr*.5)); w=lambda x:th/2*(1 if x<r+span*.5 else .5); quad(p,tuple(u*x0-v*w(x0)+np.array((at[0],at[1],z0_))),tuple(u*x0+v*w(x0)+np.array((at[0],at[1],z0_))),tuple(u*x1+v*w(x1)+np.array((at[0],at[1],z1_))),tuple(u*x1-v*w(x1)+np.array((at[0],at[1],z1_))),k,tuple(m-c))
def sams():
    q=lambda n:part(n)
    p=q("m48n6"); shaft(p,7.2,.26,"m_grey","m_dark",3.0,((.02,.05,"m_black"),(.30,.32,"m_dark"),(.62,.64,"m_dark"),(.93,.97,"m_yel"))); fins(p,.26,2.75,.80,.42,.32,.30,"m_steel",th=.035)
    p=q("m77n6"); shaft(p,9.6,.36,"m_white","m_radome",3.4,((.0,.02,"m_black"),(.18,.20,"m_black"),(.42,.46,"m_red"),(.70,.72,"m_black"),(.95,.98,"m_black"))); fins(p,.36,3.75,1.0,.5,.40,.40,"m_grey",th=.045); fins(p,.36,-2.4,.55,.25,.16,.25,"m_grey",th=.035)
    p=q("m9m96"); shaft(p,5.6,.125,"m_white","m_dark",4.0,((.10,.13,"m_yel"),(.55,.57,"m_dark"))); fins(p,.125,-1.25,.42,.18,.20,.20,"m_steel",th=.022); fins(p,.125,2.25,.50,.26,.24,.20,"m_steel",th=.022)
    p=q("v600"); shaft(p,0,.19,"m_white","m_radome",3.4,((.35,.40,"m_red"),),z0=-3.05,z1=.75); shaft(p,0,.28,"m_green",None,0,((.0,.06,"m_dark"),(.86,.92,"m_yel")),z0=.75,z1=2.85); lathe(p,[(.60,.19),(.75,.28)],"m_dark",14,"z")
    fins(p,.19,-2.05,.34,.18,.16,.12,"m_steel",th=.022); fins(p,.19,-.85,.95,.30,.38,.62,"m_grey",th=.026); fins(p,.28,1.95,.90,.90,.62,.0,"m_grey",turn=45,th=.05)
    p=q("m9m317"); shaft(p,5.5,.20,"m_grey","m_radome",3.2,((.04,.07,"m_red"),(.52,.54,"m_dark"),(.94,.97,"m_dark"))); fins(p,.20,-.35,2.2,1.5,.13,.55,"m_steel",th=.028); fins(p,.20,2.15,.50,.28,.24,.20,"m_steel",th=.028)
    p=q("m9m338"); shaft(p,3.0,.12,"m_white","m_dark",2.8,((.30,.33,"m_yel"),(.90,.95,"m_dark"))); fins(p,.12,-1.05,.24,.10,.15,.12,"m_steel",th=.02); fins(p,.12,1.05,.34,.20,.18,.12,"m_steel",th=.02)
    p=q("m57e6"); shaft(p,0,.047,"m_grey","m_dark",4.0,((.4,.44,"m_yel"),),z0=-1.60,z1=.10,n=10); shaft(p,0,.088,"m_green",None,0,((.0,.05,"m_dark"),(.9,.95,"m_yel")),z0=.12,z1=1.60,n=12); lathe(p,[(.02,.047),(.12,.088)],"m_dark",12,"z"); fins(p,.047,-.28,.18,.10,.07,.06,"m_steel",th=.014); fins(p,.088,1.28,.28,.28,.12,.0,"m_steel",th=.018)
    p=q("m9m333"); shaft(p,2.2,.062,"m_green","m_dark",2.4,((.22,.25,"m_yel"),(.92,.96,"m_dark")),n=10); fins(p,.062,-.86,.14,.08,.09,.05,"m_steel",th=.014); fins(p,.062,.72,.34,.24,.13,.10,"m_steel",th=.016)
    p=q("pac3"); shaft(p,5.2,.165,"m_grey","m_radome",3.6,((.02,.04,"m_dark"),(.34,.36,"m_yel"),(.80,.82,"m_dark"))); fins(p,.165,.55,1.05,.62,.12,.35,"m_steel",th=.024); fins(p,.165,2.10,.46,.26,.24,.18,"m_steel",th=.024)
    p=q("tamir"); shaft(p,3.0,.085,"m_white","m_dark",2.6,((.18,.21,"m_blue"),(.60,.62,"m_dark")),n=12); fins(p,.085,-.62,.20,.12,.16,.08,"m_grey",th=.016); fins(p,.085,1.14,.30,.24,.17,.06,"m_grey",th=.016)
    p=q("irist"); shaft(p,3.5,.09,"m_white","m_dark",2.4,((.30,.32,"m_yel"),(.55,.57,"m_dark")),n=12); fins(p,.09,-.55,1.55,1.25,.06,.20,"m_grey",th=.016); fins(p,.09,1.36,.34,.22,.16,.12,"m_grey",th=.016)
    p=q("amraam"); shaft(p,3.65,.09,"m_grey","m_radome",3.6,((.20,.22,"m_yel"),(.44,.46,"m_red")),n=12); fins(p,.09,-.10,.36,.08,.18,.28,"m_steel",th=.016); fins(p,.09,1.42,.30,.16,.20,.12,"m_steel",th=.016)
    p=q("thaad"); shaft(p,0,.17,"m_white","m_dark",4.2,((.30,.32,"m_dark"),(.66,.70,"m_blue")),z0=-3.1,z1=2.65); lathe(p,[(2.65,.17),(3.10,.24)],"m_dark",14,"z"); lathe(p,[(3.10,.24),(2.9,.10),(2.9,.003)],"m_black",14,"z",(0,0,0),(0,0,1))
    p=q("sm2"); shaft(p,4.7,.17,"m_white","m_grey",3.6,((.36,.38,"m_dark"),(.90,.94,"m_dark"))); fins(p,.17,-.60,2.0,1.6,.10,.35,"m_grey",th=.024); fins(p,.17,1.85,.46,.28,.26,.16,"m_grey",th=.024)
    p=q("aam"); shaft(p,3.1,.085,"m_white","m_dark",2.6,((.16,.19,"m_yel"),(.50,.53,"m_red")),n=12); fins(p,.085,-1.05,.22,.10,.15,.12,"m_steel",th=.016); fins(p,.085,1.05,.42,.28,.19,.14,"m_steel",th=.016)
    print("zur1",gift(part("zur1"),"sam",s=1.25)); print("kinzhal",gift(part("kinzhal"),"kinzhal")); print("zircon",gift(part("zircon"),"zircon")); print("kh101",gift(part("kh101"),"kh_101"))
def rail(width,legs,drop,back,kind="steel",beams=.045):
    y0,z0,deg,L=RAMP[KEY]; part("ramp"); a=math.radians(deg); at=lambda s,x,h:(x,y0-drop+s*math.sin(a)+h*math.cos(a),z0-s*math.cos(a)+h*math.sin(a)); Q=rot((1,0,0),deg)
    for sg in (-1,1): box("ramp",at(L/2-back/2,sg*width,0),(beams,beams*1.1,(L+back)/2),kind,Q)
    for s in np.arange(-back+.1,L,.55): box("ramp",at(s,0,-.02),(width,.025,.03),kind,Q)
    for s in legs:
        for sg in (-1,1): p=at(s,sg*width,-.04); e=(sg*(width+.22),.02,p[2]+(.12 if s<L/2 else -.12)); cyl("ramp",p,e,.028,kind,8); box("ramp",e,(.10,.02,.10),"dark")
        p=at(s,0,-.04); cyl("ramp",at(s,-width,-.04),(width+.22,.05,p[2]+(.12 if s<L/2 else -.12)),.016,kind,6)
def boost(z,l=.95,r=.105,y=-.30):
    p=part("booster"); lathe(p,[(z-l/2,.02),(z-l/2+.10,r*.8),(z-l/2+.20,r),(z+l/2-.05,r),(z+l/2,r*.8),(z+l/2,.002)],"rocket",16,"z",(0,y,0)); [box(p,(0,y+r+.03,z+q),(.03,.05,.05),"steel") for q in(-.25,.25)]
extra0=lambda c,*a:c
def finish(den=90,tex=1024): M.TEX=tex; M.DEN=den; M.finish(KEY,make_painter((118,122,124),(104,108,110),(88,92,94),2.0,(9,9),None,[],extra0,dust=(118,122,124)),255)
if __name__=="__main__":
    if KEY=="sams": sams(); finish(60,2048); sys.exit()
    part(B)
    if KEY in("geran3","geran4"): print(gift(B,KEY.replace("n","n_"))); boost(.55 if KEY=="geran3" else .5); rail(.42,(.2,3.0),.42,1.7); finish()
    elif KEY=="geran5": print(gift(B,"geran_5")); boost(.9,1.5,.13,-.36); rail(.34,(.3,4.6),.52,2.4); finish(70)
    elif KEY=="filin":
        print(gift(B,"filin")); part("booster"); print(gift("booster","filin_booster")); part("ramp"); print(gift("ramp","filin_launcher",paint=army)); finish(80,2048)
    elif KEY=="smd":                                         # «Pantsir-SMD»: a tower that stands by itself. The table turns, the racks rise about the axle, the search radar goes round
        HG=(0,2.15,-.10); print(gift(B,"pantsir_base")); part("table",(0,.58,0),(0,1,0)); print(gift("table","pantsir_turret")); part("racks",HG,(1,0,0)); print(gift("racks","pantsir_racks")); part("radar",(0,3.4,1.75),(0,1,0)); print(gift("radar","pantsir_radar"))
        q=part("cap"); lathe(q,[(.02,.115),(-.02,.115),(-.05,.08),(-.065,.03),(-.066,.002)],"m_red",10,"z"); finish(70,2048)
    elif KEY=="rosa":                                        # the small radar on its three legs
        print(gift(B,"rosa_hull")); part("radar",(0,1.62,0),(0,1,0)); print(gift("radar","rosa_panel",at=(0,1.66,0),s=1.15)); finish(110)
    elif KEY=="catapult":                                    # the same launcher by itself: its legs fold and its wheels turn when it is towed
        AX=.2255; wheel=lambda m:abs(m[0])>.72 and math.hypot(m[1]-.36,m[2]+AX)<.40; leg=lambda m:not wheel(m) and m[1]<.30 and abs(m[0])<.80 and abs(m[2])>.45
        print(gift(B,"filin_launcher",keep=lambda m,c:not wheel(m) and not leg(m),paint=army)); part("legs"); print(gift("legs","filin_launcher",keep=lambda m,c:leg(m),paint=army))
        for sg,n in((-1,"wheel_l"),(1,"wheel_r")): part(n,(sg*.9,.36,-AX),(1,0,0)); print(gift(n,"filin_launcher",keep=lambda m,c:wheel(m) and m[0]*sg>0,paint=army))
        finish(80,2048)
