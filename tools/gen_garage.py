"""The garage: icons, the sheet for lugs, studs and the jack, sounds, recipes, words.
python3 gen_garage.py [icons|sounds|data]"""
import sys,os,json,numpy as np
from PIL import Image
HERE=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,HERE)
RES=os.path.join(HERE,"..","src","main","resources"); A=RES+"/assets/monolith_f35b/"; D=RES+"/data/monolith_f35b/"; N="monolith_f35b:"
# ================================================================== a small stage: triangles with a depth, thirty-two pixels in the end
class Stage:
    def __init__(s,turn=-38,tilt=22,size=32,over=6):
        a,b=np.radians(turn),np.radians(tilt); s.M=np.array([[1,0,0],[0,np.cos(b),-np.sin(b)],[0,np.sin(b),np.cos(b)]])@np.array([[np.cos(a),0,np.sin(a)],[0,1,0],[-np.sin(a),0,np.cos(a)]]); s.q=[]; s.size=size; s.over=over
    def quad(s,P,col): s.q.append((np.asarray(P,float)@s.M.T,np.asarray(col,float)))
    def box(s,o,x,y,z,col,faces=None):
        o,x,y,z=[np.asarray(v,float) for v in(o,x,y,z)]; a=[x,y,z]
        for i in range(3):
            for g in(-1,1): n=a[i]*g; u=a[(i+1)%3]; v=a[(i+2)%3]; s.quad([o+n-u-v,o+n+u-v,o+n+u+v,o+n-u+v],col if faces is None or (i,g) not in faces else faces[(i,g)])
    def tube(s,a,b,r,col,n=10,r2=None,cap=None):
        a,b=np.asarray(a,float),np.asarray(b,float); d=(b-a)/np.linalg.norm(b-a); u=np.cross(d,[0,1,0] if abs(d[1])<.9 else [1,0,0]); u/=np.linalg.norm(u); v=np.cross(d,u); r2=r if r2 is None else r2; p=[(np.cos(t)*u+np.sin(t)*v) for t in np.arange(n+1)*2*np.pi/n]
        for i in range(n): s.quad([a+p[i]*r,a+p[i+1]*r,b+p[i+1]*r2,b+p[i]*r2],col); s.quad([a+p[i]*r,a+p[i+1]*r,a,a],cap or col); s.quad([b+p[i]*r2,b+p[i+1]*r2,b,b],cap or col)
    def draw(s,fill=.94,edge=True):
        P=np.concatenate([q[0] for q in s.q]); lo,hi=P[:,:2].min(0),P[:,:2].max(0); S=s.size*s.over; k=S*fill/(hi-lo).max(); mid=(lo+hi)/2; Z=np.full((S,S),-1e9); C=np.zeros((S,S,3)); H=np.zeros((S,S),bool); L=np.array([.35,.80,.48]); L/=np.linalg.norm(L)
        for P,col in s.q:
            n=np.cross(P[2]-P[0],P[3]-P[1]); l=np.linalg.norm(n)
            if l<1e-12: continue
            n/=l; n=n if n[2]>0 else -n; sh=.50+.62*max(0,n@L); c=np.clip(col*sh,0,255); X=(P[:,:2]-mid)*k; X=np.stack([S/2+X[:,0],S/2-X[:,1]],1)
            for t in((0,1,2),(0,2,3)):
                a,b,d=X[t[0]],X[t[1]],X[t[2]]; w=(b[0]-a[0])*(d[1]-a[1])-(b[1]-a[1])*(d[0]-a[0])
                if abs(w)<1e-9: continue
                x0,y0=np.floor(np.minimum(np.minimum(a,b),d)).astype(int).clip(0,S-1); x1,y1=np.ceil(np.maximum(np.maximum(a,b),d)).astype(int).clip(0,S-1); yy,xx=np.mgrid[y0:y1+1,x0:x1+1]; xx=xx+.5; yy=yy+.5
                u=((xx-a[0])*(d[1]-a[1])-(yy-a[1])*(d[0]-a[0]))/w; v=((b[0]-a[0])*(yy-a[1])-(b[1]-a[1])*(xx-a[0]))/w; m=(u>=-1e-6)&(v>=-1e-6)&(u+v<=1+1e-6); z=P[t[0],2]+u*(P[t[1],2]-P[t[0],2])+v*(P[t[2],2]-P[t[0],2]); q=m&(z>Z[y0:y1+1,x0:x1+1]); Z[y0:y1+1,x0:x1+1][q]=z[q]; C[y0:y1+1,x0:x1+1][q]=c; H[y0:y1+1,x0:x1+1][q]=True
        o=s.over; h=H.reshape(s.size,o,s.size,o).mean((1,3)); c=(C*H[...,None]).reshape(s.size,o,s.size,o,3).sum((1,3))/np.maximum(H.reshape(s.size,o,s.size,o).sum((1,3)),1)[...,None]; im=np.zeros((s.size,s.size,4),np.uint8); on=h>.42
        im[...,:3]=np.where(on[...,None],np.round(c/6)*6,0).clip(0,255); im[...,3]=on*255
        if edge:                                                    # the rim of the shape a little darker, as on the other icons
            p=np.pad(on,1); e=on&~(p[:-2,1:-1]&p[2:,1:-1]&p[1:-1,:-2]&p[1:-1,2:]); im[e,:3]=(im[e,:3]*.72).astype(np.uint8)
        return Image.fromarray(im)
def wheel_icon(key,kind):
    """a wheel of the mod itself with what tells this tyre from others"""
    import gen_tyres as G
    P,U=G.wheel(key); col=G.colours(key,U); s=Stage(-52,14); R=np.hypot(P[...,1],P[...,2]).max(); P=P/R; W=np.abs(P[...,0]).max()
    for p,c in zip(P,col): s.quad(p,c*1.12)
    rd=lambda a,r:np.array([0,np.cos(a)*r,np.sin(a)*r])
    def ring(r0,r1,on,of,c):
        for i in range(24):
            if i%of<on:
                a,b=i*np.pi/12,(i+1)*np.pi/12; x=np.array([W*1.05,0,0]); s.quad([rd(a,r0)+x,rd(a,r1)+x,rd(b,r1)+x,rd(b,r0)+x],c)
    if kind=="road": ring(.80,.87,1,1,(236,236,232))
    if kind=="winter":
        ring(.77,.88,2,3,(150,214,255))
        for i in range(16):
            for g in(-.6,0,.6): a=(i+g*.4)*np.pi/8; s.box(rd(a,1.01)+[g*W,0,0],(.03,0,0),rd(a,.03),rd(a+np.pi/2,.03),(225,230,236))
    if kind=="army": ring(.74,.88,4,6,(196,190,84))
    if kind=="mud":
        for i in range(12):
            for g in(-1,1): a=(i+(.5 if g>0 else 0))*np.pi/6; s.box(rd(a,1.0)+[g*W*.56,0,0],np.array([W*.5,0,0])+rd(a+np.pi/2,.06*g),rd(a,.07),rd(a+np.pi/2,.075),(44,42,40)); s.box(rd(a,.92)+[g*W*1.02,0,0],(W*.08,0,0),rd(a,.1),rd(a+np.pi/2,.06),(44,42,40))
    return s.draw(.98)
STEEL,DARK,BLACK,RED,YEL=(176,184,190),(84,88,94),(38,38,40),(190,44,36),(232,164,34)
def wrench():
    s=Stage(-20,25); 
    for a in(np.pi/4,-np.pi/4): d=np.array([np.cos(a),np.sin(a),0]); s.tube(-d,d,.075,STEEL,8); [s.tube(d*g*.86,d*g*1.12,.15,(140,148,156),8,cap=BLACK) for g in(-1,1)]
    s.tube((0,0,-.12),(0,0,.12),.15,(196,60,44),8); return s.draw(.98)
def gun():
    s=Stage(28,12); s.box((0,.42,0),(.52,.20,.17),(0,.20,0),(0,0,.17),YEL) if False else None
    s.box((0,.40,0),(.50,0,0),(0,.21,0),(0,0,.17),YEL,{(2,1):YEL}); s.box((.10,.40,0),(.16,0,0),(0,.23,0),(0,0,.185),BLACK); s.tube((-.50,.40,0),(-.86,.40,0),.15,DARK,10,.11); s.tube((-.86,.40,0),(-1.14,.40,0),.10,STEEL,8,cap=BLACK)
    s.box((.20,-.10,0),(.13,.04,0),(.05,-.34,0),(0,0,.12),BLACK); s.box((.27,-.56,0),(.30,0,0),(0,.15,0),(0,0,.17),YEL,{(1,-1):BLACK}); s.box((.27,-.72,0),(.30,0,0),(0,.05,0),(0,0,.17),BLACK); s.box((.01,.10,0),(.03,0,0),(0,.08,0),(0,0,.05),RED); return s.draw(.98)
def kit():
    s=Stage(-34,30); s.box((0,0,0),(.62,0,0),(0,.30,0),(0,0,.36),RED); s.box((0,.32,0),(.63,0,0),(0,.05,0),(0,0,.37),(224,70,56)); s.box((0,.52,0),(.26,0,0),(0,.04,0),(0,0,.05),BLACK); [s.box((g*.26,.42,0),(.04,0,0),(0,.11,0),(0,0,.05),BLACK) for g in(-1,1)]
    for a in(.0,): s.box((0,0,.37),(.30,.0,0),(0,.055,0),(0,0,.012),(238,238,234)); [s.box((g*.30,0,.372),(.09,0,0),(0,.12,0),(0,0,.012),(238,238,234)) for g in(-1,1)]; [s.box((g*.36,0,.376),(.05,0,0),(0,.05,0),(0,0,.012),RED) for g in(-1,1)]
    [s.box((g*.42,.28,.37),(.05,0,0),(0,.05,0),(0,0,.02),STEEL) for g in(-1,1)]; return s.draw(.97)
def pump():
    s=Stage(-30,20); s.tube((-.25,-.62,0),(-.25,.22,0),.16,(46,104,190),10); s.tube((-.25,.22,0),(-.25,.62,0),.045,STEEL,6); s.tube((-.55,.66,0),(.05,.66,0),.07,BLACK,8); s.box((-.25,-.66,0),(.34,0,0),(0,.05,0),(0,0,.16),DARK)
    p=[(-.10,-.52,.05),(.25,-.60,.10),(.55,-.42,.12),(.62,-.05,.08),(.42,.20,.05)]; [s.tube(a,b,.05,BLACK,6) for a,b in zip(p,p[1:])]; s.tube(p[-1],(.30,.36,.03),.07,STEEL,6)
    for i,c in enumerate(((150,92,48),(166,104,56),(140,84,42))): s.box((.30+.17*i,-.66,.42-.05*i),(.055,0,0),(0,.05,0),(0,0,.26),c)
    return s.draw(.98)
def pane():
    s=Stage(-26,10); a=[(-.98,-.42,0),(.98,-.42,0),(.74,.44,-.28),(-.74,.44,-.28)]; s.quad(a,(150,196,214)); f=lambda i,j,t,c:s.tube(a[i],a[j],t,c,6)
    [f(i,(i+1)%4,.055,(34,36,40)) for i in range(4)]; L=lambda u,v:np.array(a[0])*(1-u)*(1-v)+np.array(a[1])*u*(1-v)+np.array(a[2])*u*v+np.array(a[3])*(1-u)*v+[0,0,.03]
    for u in(.22,.40): s.quad([L(u,.14),L(u+.08,.14),L(u+.22,.86),L(u+.14,.86)],(232,246,252))
    return s.draw(.98)
def rubber():
    s=Stage(-34,34)
    for i,(x,z,c) in enumerate(((0,0,46),(.05,.06,56),(-.05,-.04,50))): s.box((x,i*.24,z),(.62,0,0),(0,.105,0),(0,0,.42),(c,c,c+3)); [s.box((x+g*.31,i*.24+.112,z),(.03,0,0),(0,.01,0),(0,0,.42),(c+26,c+26,c+28)) for g in(-1,0,1)]
    return s.draw(.96)
def lift_icon():
    """two posts, the arms and a small car on them"""
    s=Stage(-28,16); G=(74,82,90); Y=(236,170,38)
    for g in(-1,1):
        s.box((g*.92,0,0),(.11,0,0),(0,.95,0),(0,0,.12),G); s.box((g*.92,-.80,0),(.115,0,0),(0,.07,0),(0,0,.125),Y); s.box((g*.92,-.52,0),(.115,0,0),(0,.07,0),(0,0,.125),Y); s.box((g*.92,1.0,0),(.05,0,0),(0,.05,0),(0,0,.05),(70,230,120)); s.box((g*.92,-.96,0),(.24,0,0),(0,.03,0),(0,0,.30),DARK)
        s.box((g*.78,.02,0),(.06,0,0),(0,.20,0),(0,0,.16),Y); s.tube((g*.78,-.06,.10),(g*.36,-.06,.34),.05,Y,6); s.tube((g*.78,-.06,-.10),(g*.36,-.06,-.34),.05,Y,6)
    s.box((0,-.97,0),(.92,0,0),(0,.02,0),(0,0,.14),DARK); c=(190,44,36)
    s.box((0,.16,0),(.42,0,0),(0,.14,0),(0,0,.74),c); s.box((0,.42,.04),(.35,0,0),(0,.14,0),(0,0,.40),(60,84,104)); s.box((0,.57,.04),(.33,0,0),(0,.03,0),(0,0,.34),c)
    for g in(-1,1): [s.tube((g*.32,-.02,z),(g*.46,-.02,z),.17,(34,34,36),10,cap=(150,156,162)) for z in(-.46,.46)]
    [s.box((g*.28,.20,.745),(.08,0,0),(0,.05,0),(0,0,.01),(250,240,200)) for g in(-1,1)]; return s.draw(.98)
def lift():
    """the sheet of the lift, 32 pixels to a metre, see client/mesh/LiftRenderer"""
    import letters5 as L
    r=np.random.default_rng(9); a=np.zeros((128,64,4),np.uint8)
    def fill(x,y,w,h,c,n=.05): a[y:y+h,x:x+w,:3]=np.clip(np.array(c)*(1+r.normal(0,n,(h,w,1))),0,255); a[y:y+h,x:x+w,3]=255
    def dot(x,y,w,h,c): a[y:y+h,x:x+w]=[*c,255]
    G=(70,78,86); fill(0,0,24,96,G)
    for x in(0,12):                                                 # the column: a rail on each side, stripes at the foot, rust where the paint is gone
        a[0:94,x,:3]=(a[0:94,x,:3]*.72).astype(np.uint8); a[0:94,x+9:x+12,:3]=(a[0:94,x+9:x+12,:3]*.78).astype(np.uint8); a[0:2,x:x+12,:3]=(110,118,126)
        for y in range(78,94):
            for i in range(12): dot(x+i,y,1,1,(232,176,36) if (y+i)//4%2 else (34,34,38))
        for _ in range(16): dot(x+int(r.integers(1,10)),int(r.integers(4,76)),1,int(r.integers(1,3)),(122,84,58) if r.random()<.4 else (98,106,114))
    t=np.rot90(L.word("МОНОЛИТ").astype(bool)); h,w=t.shape
    for y in range(h):
        for x in range(w):
            if t[y,x]: dot(3+x,29-h//2+y,1,1,(232,236,238))
    fill(24,0,32,32,(236,168,34)); a[0,24:56,:3]=(255,206,96); a[31,24:56,:3]=(176,116,20)
    for _ in range(46): dot(24+int(r.integers(0,32)),int(r.integers(1,31)),int(r.integers(1,3)),1,(120,112,100) if r.random()<.5 else (250,196,78))
    fill(24,32,32,16,(172,180,186),.07); a[32,24:56,:3]=(206,212,216); a[47,24:56,:3]=(118,124,130)
    fill(24,48,16,16,(40,40,42),.08); [dot(24+i,48+j,1,1,(62,62,64)) for i in range(1,16,3) for j in range(1,16,3)]
    fill(40,48,16,16,(56,62,70)); a[48,40:56,:3]=(92,100,108); a[63,40:56,:3]=(32,36,40); dot(43,51,4,4,(60,214,104)); dot(43,51,4,1,(150,255,180)); dot(49,51,4,4,(226,58,46)); dot(49,51,4,1,(255,150,136)); [dot(43,58+2*i,10-3*i,1,(200,206,210)) for i in range(2)]
    fill(24,64,32,32,(58,92,132)); a[64,24:56,:3]=(96,134,176); a[95,24:56,:3]=(34,56,84); [dot(27,y,14,1,(28,40,58)) for y in range(78,92,2)]; [dot(43,y,2,2,(200,206,210)) for y in(67,90)]; [dot(52,y,2,2,(200,206,210)) for y in(67,90)]; dot(27,68,10,5,(232,176,36)); dot(29,69,6,3,(34,34,38))
    fill(24,96,40,32,(92,98,104))
    for y in range(96,128,4):
        for x in range(24,64,4): k=(x//4+y//4)%2; dot(x+1,y+1+k,2,1,(136,142,148)); dot(x+1+k,y+1,1,2,(136,142,148))
    fill(56,0,8,64,(196,202,208),.04); a[0:64,56:58,:3]=(142,148,154); a[0:64,59,:3]=(240,244,248)
    Image.fromarray(a).save(A+"textures/entity/lift.png")
    put(A+"blockstates/lift_post.json",{"variants":{"":{"model":N+"block/lift_post"}}}); put(A+"models/block/lift_post.json",{"textures":{"particle":N+"block/lift_post"}}); Image.fromarray(a[62:78,0:16]).save(A+"textures/block/lift_post.png")
def crow():
    s=Stage(-24,20); c=(150,40,34); s.tube((-.72,-.72,0),(.46,.46,0),.075,c,6); s.tube((.46,.46,0),(.70,.62,0),.075,c,6); s.tube((.70,.62,0),(.86,.44,.05),.07,STEEL,6,.03); s.tube((.70,.62,0),(.92,.60,-.05),.07,STEEL,6,.03); s.tube((-.72,-.72,0),(-.92,-.84,0),.075,STEEL,6,.03)
    s.tube((-.30,-.30,0),(.02,.02,0),.095,BLACK,6); return s.draw(.98)
def siren():
    s=Stage(-30,24); s.box((-.18,.10,0),(.52,0,0),(0,.34,0),(0,0,.26),(44,48,54)); s.box((-.18,.46,0),(.54,0,0),(0,.05,0),(0,0,.28),(84,92,102)); s.tube((-.30,.12,.27),(-.30,.12,.42),.22,DARK,10,.27,cap=(30,32,36)); s.box((.12,.26,.27),(.08,0,0),(0,.08,0),(0,0,.03),(235,52,44)); s.box((.12,.04,.27),(.08,0,0),(0,.05,0),(0,0,.02),(60,214,104))
    s.box((.52,-.52,.20),(.24,.06,0),(-.09,.36,0),(0,0,.10),(28,30,34)); s.box((.50,-.38,.31),(.09,.02,0),(-.02,.08,0),(0,0,.02),(235,60,48)); s.box((.545,-.60,.31),(.09,.02,0),(-.02,.08,0),(0,0,.02),(70,214,110)); s.tube((.44,-.14,.20),(.42,.0,.20),.05,STEEL,6); return s.draw(.98)
def foam():
    s=Stage(-26,16); s.tube((0,-.86,0),(0,.42,0),.30,(206,40,32),12,cap=(120,24,20)); s.tube((0,.42,0),(0,.58,0),.30,(206,40,32),12,.12); s.tube((0,.58,0),(0,.74,0),.10,STEEL,8); s.box((.10,.80,0),(.26,.05,0),(0,.05,0),(0,0,.07),BLACK); s.box((.12,.94,0),(.24,.09,0),(0,.045,0),(0,0,.06),BLACK)
    p=[(-.10,.70,.05),(-.40,.66,.10),(-.56,.36,.14),(-.50,-.06,.16)]; [s.tube(a,b,.055,BLACK,6) for a,b in zip(p,p[1:])]; s.tube(p[-1],(-.46,-.42,.16),.07,BLACK,8,.12); s.box((0,-.20,.285),(.17,0,0),(0,.24,0),(0,0,.03),(240,240,232)); s.box((0,-.10,.32),(.10,0,0),(0,.07,0),(0,0,.01),(206,40,32)); return s.draw(.98)
def hose():
    s=Stage(-18,26); c=(52,52,58)
    for r,z in((.60,-.10),(.60,.08),(.46,0.)):
        p=[(r*np.cos(t)-.10,r*np.sin(t)+.08,z) for t in np.linspace(0,2*np.pi,15)]; [s.tube(a,b,.095,c,6) for a,b in zip(p,p[1:])]
    p=[(.46,-.20,.10),(.70,-.42,.12),(.80,-.72,.12)]; [s.tube(a,b,.095,c,6) for a,b in zip(p,p[1:])]; s.tube((.80,-.70,.12),(.84,-.96,.12),.12,STEEL,8,.09); s.tube((-.62,.34,.12),(-.80,.66,.16),.16,(196,42,34),8,.13); s.tube((-.80,.66,.16),(-.90,.86,.18),.07,STEEL,6); return s.draw(.98)
def icons():
    lift()
    for n,im in dict(fuel_hose=hose(),extinguisher=foam(),crowbar=crow(),car_alarm=siren(),car_lift=lift_icon(),tyre_road=wheel_icon("vega","road"),tyre_mud=wheel_icon("kovsh","mud"),tyre_winter=wheel_icon("taxi","winter"),tyre_army=wheel_icon("bars","army"),wheel_wrench=wrench(),impact_wrench=gun(),tyre_kit=pump(),repair_kit=kit(),car_glass=pane(),rubber=rubber()).items():
        im.save(A+"textures/item/%s.png"%n); put(A+"models/item/%s.json"%n,{"parent":"minecraft:item/generated","textures":{"layer0":N+"item/"+n}}); put(A+"items/%s.json"%n,{"model":{"type":"minecraft:model","model":N+"item/"+n}})
    r=np.random.default_rng(5); C=[(40,38,38),(186,192,198),(150,214,255),(186,180,78),(232,232,228),(186,40,34),(122,92,70),(70,72,76)]; a=np.zeros((16,64,4),np.uint8)
    for i in range(16): a[i//8*8:i//8*8+8,i%8*8:i%8*8+8]=[*C[i%8],255]
    a[...,:3]=np.clip(a[...,:3]*(1+r.normal(0,.06,(16,64,1))),0,255); Image.fromarray(a).save(A+"textures/entity/garage.png")
# ================================================================== what one hears
def sounds():
    import soundlib as S; from soundlib import T,f,sweep,SR; r=np.random.default_rng(77); w=lambda t:r.normal(size=len(t))
    def ping(t,fs,k,at=0.): u=np.maximum(0,t-at); return sum(a*np.sin(2*np.pi*q*u)*np.exp(-u*k*(1+i*.3)) for i,(q,a) in enumerate(fs))*(t>=at)
    t=T(1.2); S.save("tyre_burst",1.5*f(w(t),None,700)*np.exp(-t*34)+.9*w(t)*np.exp(-t*110)+.6*sweep(t,190,60,22)*np.exp(-t*16)+.42*f(w(t),2600,9000)*np.exp(-t*3.6)*(1-np.exp(-t*40)))
    t=T(.75); S.save("tyre_hiss",f(w(t),3200,10000)*np.minimum(1,t*18)*(.75+.25*np.sin(2*np.pi*17*t)),.6)
    t=T(.17); S.save("tyre_flap",1.2*sweep(t,150,58,26)*np.exp(-t*24)+.55*f(w(t),350,1500)*np.exp(-t*46),.85)
    t=T(.55); e=np.minimum(1,t*30)*np.minimum(1,(.55-t)*12); g=np.abs(f(w(t),None,55)); g/=g.max(); S.save("rim_grind",e*(.55*f(w(t),1800,6500)+.35*(.4+g)*sum(np.sin(2*np.pi*q*t+3*g) for q in(1730,2410,3170,4390))),.7)
    t=T(.62); S.save("wheel_ratchet",sum(ping(t,[(2100+40*i,.6),(3350,.4),(5200,.25)],95,.05+i*.062)+.4*f(w(t),2500,8000)*np.exp(-np.maximum(0,t-.05-i*.062)*260)*(t>=.05+i*.062) for i in range(8))+.10*f(w(t),300,900)*np.exp(-t*3),.6)
    t=T(.64); x=sum(ping(t,[(760,.8),(1490,.7),(2630,.5),(4100,.25)],70,.03+i*.0415) for i in range(14)); m=np.sign(np.sin(2*np.pi*np.cumsum(230+190*np.minimum(1,t*5))/SR))*.22; S.save("impact_wrench",x+f(m,150,1800)+.12*w(t)*np.exp(-((t*24)%1)*6),.8)
    t=T(.66); S.save("tyre_pump",f(w(t),700,3800)*(np.exp(-((t-.17)/.085)**2)+.5*np.exp(-((t-.46)/.07)**2))+ping(t,[(420,.5),(980,.3)],60,.30)*.5,.6)
    t=T(1.15); e=np.minimum(1,t*9)*np.minimum(1,(1.15-t)*9); S.save("car_lift",e*(.55*np.sin(2*np.pi*98*t)+.32*np.sin(2*np.pi*196*t+.6*np.sin(2*np.pi*7*t))+.20*np.sin(2*np.pi*294*t)+.30*f(w(t),500,2600)*(.7+.3*np.sin(2*np.pi*24*t))+.10*np.sin(2*np.pi*1180*t)),.55)
    beep=lambda t,at,d,q:np.sin(2*np.pi*q*t)*np.exp(-np.maximum(0,t-at-d)*160)*np.minimum(1,np.maximum(0,t-at)*300)*(t>=at)+.4*np.sin(2*np.pi*2*q*t)*np.exp(-np.maximum(0,t-at-d)*160)*(t>=at)
    clunk=lambda t,at:(sum(a*np.sin(2*np.pi*q*np.maximum(0,t-at)) for q,a in((180,.9),(410,.6),(1230,.3)))+.5*f(w(t),1200,5000))*np.exp(-np.maximum(0,t-at)*70)*(t>=at)
    t=T(.62); S.save("car_lock",.55*beep(t,.06,.07,1650)+.55*beep(t,.24,.07,1650)+.7*clunk(t,.02),.6); t=T(.42); S.save("car_unlock",.55*beep(t,.05,.09,2050)+.7*clunk(t,.02),.6)
    t=T(1.0); u=(t*4)%1; q=np.where((t*4).astype(int)%2==0,820+760*u,1580-760*u); x=np.sin(2*np.pi*np.cumsum(q)/SR); S.save("car_alarm",np.minimum(1,t*60)*np.minimum(1,(1-t)*60)*(.62*x+.30*np.sign(x)+.12*np.sin(4*np.pi*np.cumsum(q)/SR)),.72)
    p=A+"sounds.json"; j=json.load(open(p))
    for n in("car_lock","car_unlock","car_alarm","car_lift","tyre_burst","tyre_hiss","tyre_flap","rim_grind","wheel_ratchet","impact_wrench","tyre_pump"): j[n]={"subtitle":"subtitles.monolith_f35b."+n,"sounds":[N+n]}
    open(p,"w").write(json.dumps(j,indent=2,ensure_ascii=False))
# ================================================================== recipes and words
def put(p,o): os.makedirs(os.path.dirname(p),exist_ok=True); open(p,"w").write(json.dumps(o,ensure_ascii=False,separators=(",",":"))+"\n")
def craft(n,out,pat,/,**k): put(D+"recipe/%s.json"%n,{"type":"minecraft:crafting_shaped","category":"equipment","pattern":pat,"key":{a:(v if ":" in v else N+v) for a,v in k.items()},"result":{"id":N+n,"count":out}})
def mix(n,out,*what,name=None): put(D+"recipe/%s.json"%(name or n),{"type":"minecraft:crafting_shapeless","category":"equipment","ingredients":[v if ":" in v else N+v for v in what],"result":{"id":N+n,"count":out}})
WORDS={"item.monolith_f35b.tyre_road":("Дорожная шина","Road tyre"),"item.monolith_f35b.tyre_mud":("Грязевая шина","Mud tyre"),"item.monolith_f35b.tyre_winter":("Зимняя шина с шипами","Studded winter tyre"),"item.monolith_f35b.tyre_army":("Армейская шина","Army tyre"),
"item.monolith_f35b.wheel_wrench":("Баллонный ключ","Wheel wrench"),"item.monolith_f35b.impact_wrench":("Гайковёрт","Impact wrench"),"item.monolith_f35b.tyre_kit":("Жгуты и насос","Tyre plugs and pump"),"item.monolith_f35b.repair_kit":("Ремкомплект техники","Vehicle repair kit"),"item.monolith_f35b.car_glass":("Автостекло","Car glass"),"item.monolith_f35b.car_lift":("Автоподъёмник","Car lift"),"item.monolith_f35b.crowbar":("Лом","Crowbar"),"item.monolith_f35b.extinguisher":("Огнетушитель","Fire extinguisher"),"item.monolith_f35b.car_alarm":("Автосигнализация","Car alarm"),"block.monolith_f35b.lift_post":("Стойка подъёмника","Lift post"),"entity.monolith_f35b.car_lift":("Автоподъёмник","Car lift"),"item.monolith_f35b.rubber":("Резина","Rubber"),
"info.monolith_f35b.tyre_road":("Лучше всех держит асфальт и бетон, вязнет в грязи","Holds asphalt and concrete best, sinks into mud"),"info.monolith_f35b.tyre_mud":("Лезет через грязь, песок и снег, на асфальте чуть скользит","Goes through mud, sand and snow, slips a little on asphalt"),"info.monolith_f35b.tyre_winter":("Шипы держат на льду и снегу","The studs hold on ice and snow"),"info.monolith_f35b.tyre_army":("Со вставкой: терпит очередь и едет спущенной","With an insert: takes a burst and runs flat"),"info.monolith_f35b.tyre_use":("Держи ПКМ у колеса. С ключом быстрее, с гайковёртом совсем быстро","Hold right-click at a wheel. Faster with a wrench, faster still with an impact wrench"),
"info.monolith_f35b.wheel_wrench":("Держи ПКМ у колеса, чтобы снять его. В инвентаре ускоряет замену","Hold right-click at a wheel to take it off. In the inventory it speeds up a change"),"info.monolith_f35b.impact_wrench":("Снимает и ставит колёса за пару секунд","Wheels off and on in two seconds"),"info.monolith_f35b.tyre_kit":("Заделывает проколы и накачивает. Порванную резину не спасёт","Plugs holes and pumps up. No help for torn rubber"),"info.monolith_f35b.repair_kit":("Держи ПКМ на технике: чинит корпус, даже танк и вертолёт, и надевает сбитую гусеницу","Hold right-click on a machine: mends the hull, tanks and helicopters too, and pulls a lost track on again"),"info.monolith_f35b.car_glass":("Держи ПКМ у выбитого окна, чтобы вставить новое","Hold right-click at a broken window to put in a new one"),"info.monolith_f35b.rubber":("Для шин и жгутов","For tyres and plugs"),
**{"hud.monolith_f35b.garage_"+k:v for k,v in dict(moving=("Сначала останови машину","The machine has to stand still"),whole=("Корпус целый, чинить нечего","The hull is whole"),glass_whole=("Разбитого стекла рядом нет","No broken glass here"),same=("Такая шина уже стоит, и она целая","This tyre is fitted already, and it is whole"),bare=("Колеса на ступице нет","There is no wheel on this hub"),foreign=("Чужая машина на защищённой земле: колёса не снять","Not your machine, and this land is protected"),torn=("Резина порвана, жгуты не помогут: нужна новая шина","The rubber is torn: it takes a new tyre"),full=("Колесо целое и накачано","This wheel is fine"),
fitted=("Колесо поставлено","The wheel is on"),stripped=("Колесо снято, шина у тебя","The wheel is off, you have the tyre"),scrap=("Колесо снято, но резина порвана","The wheel is off, but its rubber is torn"),patched=("Прокол заделан, колесо накачано","The hole is plugged, the tyre is full"),glazed=("Стекло вставлено","The glass is in"),tracked=("Гусеница надета","The track is on"),cold=("Здесь ничего не горит","Nothing burns here"),doused=("Потушено. Теперь чини, пока опять не загорелось","The fire is out. Mend it before it starts again"),do_douse=("Держи %s: тушить, %s с","Hold %s: put it out, %s s"),unlocked=("Здесь не заперто","It is not locked"),guarded=("Эта земля под защитой: чужое не взломать","This land is protected"),alarm_has=("Сигнализация уже стоит","It has an alarm already"),alarm_foreign=("Это не твоя техника","This is not yours"),alarm_fitted=("Сигнализация стоит. Закрой машину: КПК, «Техника»","The alarm is in. Lock the car: computer, Vehicles"),cracked=("Замок сломан, дверь открыта","The lock is broken, the door is open"),do_crack=("Держи %s: взломать замок, %s с","Hold %s: force the lock, %s s"),do_alarm=("Держи %s: поставить сигнализацию","Hold %s: fit the alarm"),do_track=("Держи %s: надеть гусеницу, %s с","Hold %s: pull the track on, %s s"),track_off=("Гусеница сбита","Track off"),track_worn=("Гусеница %s%%","Track %s%%"),
do_fit=("Держи %s: поставить колесо, %s с","Hold %s: fit the wheel, %s s"),do_strip=("Держи %s: снять колесо, %s с","Hold %s: take the wheel off, %s s"),do_patch=("Держи %s: заделать прокол и накачать","Hold %s: plug and pump up"),do_mend=("Держи %s: чинить корпус, сейчас %s%%","Hold %s: mend the hull, now %s%%"),do_glaze=("Держи %s: вставить стекло","Hold %s: put in the glass"),
wheel=("%s: воздух %s%%, резина %s%%","%s: air %s%%, rubber %s%%"),flat=("%s спущена, резина %3$s%%","%s is flat, rubber %3$s%%"),rim=("Голый диск, нужна новая шина","Bare rim, it takes a new tyre"),none=("Ступица без колеса","No wheel on the hub"),plan=("Плохо: %s","Bad: %s"),plan_ok=("Колёса","Wheels"),tyre_1=("Дорожная шина","Road tyre"),tyre_2=("Грязевая шина","Mud tyre"),tyre_3=("Зимняя шина","Winter tyre"),tyre_4=("Армейская шина","Army tyre")).items()},
**{"hud.monolith_f35b.carlift_"+k:v for k,v in dict(room=("Подъёмнику нужно ровное место: 5 блоков в ширину и 3 в высоту","The lift needs level ground, 5 blocks wide and 3 high"),placed=("Подъёмник стоит. Заедь между стойками, выйди и нажми ПКМ по стойке","The lift stands. Drive between the posts, get out and right-click a post"),empty=("Между стойками пусто: заедь на середину","Nothing between the posts: drive to the middle"),heavy=("Такую не поднять: до 8 тонн, только колёсные","Too much for it: up to 8 tonnes, on wheels only"),aside=("Поставь машину ровнее, посередине между стойками","Park straighter, in the middle between the posts"),stop=("Сначала останови машину","The car has to stand still"),up=("Подъём","Going up"),down=("Спуск","Going down"),under=("Под машиной человек!","Somebody is under the car!")).items()},
**{"hud.monolith_f35b.lock_"+k:v for k,v in dict(foreign=("Это не твоя техника","This is not yours"),opened=("Открыто для всех: %s","Open to everybody: %s"),mine=("Закрыто, пустит только тебя: %s","Locked, for you alone: %s"),land=("Закрыто, пустит тебя и твою страну: %s","Locked, for you and your country: %s"),window=("Рука в разбитом окне: дверь открыта","A hand through the broken window: the door is open"),shut=("Закрыто. Нужен лом","Locked. It takes a crowbar"),shut_glass=("Закрыто. Разбей окно или возьми лом","Locked. Break a window or take a crowbar"),hint=("Закрыто","Locked"),hint_pda=("%s: закрыть или открыть замок","%s: lock or unlock"),hint_land=("Закрыто, пустит только своих · %s","Locked, for its country only · %s"),hint_window=("Закрыто, но окно разбито · %s: открыть изнутри","Locked, but a window is gone · %s: reach in")).items()},
"hud.monolith_f35b.burning":("Горит! Вылезай и туши, скоро рванёт","It burns! Get out and put it out, it will blow up"),"info.monolith_f35b.extinguisher":("Держи ПКМ на горящей машине. Потом чини: загорится опять, если добавят","Hold right-click on a burning machine. Then mend it: it starts again when it gets worse"),"info.monolith_f35b.crowbar":("Держи ПКМ на запертой технике: замок сдастся за 8 секунд, у брони за 15","Hold right-click on a locked machine: the lock gives in after 8 seconds, on armour after 15"),"info.monolith_f35b.car_alarm":("Держи ПКМ на своей технике. Орёт, когда бьют окна, режут колёса или ломают замок, и шлёт сигнал тебе в КПК, а если ты не в игре, на телефон","Hold right-click on your machine. It shouts when somebody breaks a window, cuts a tyre or forces the lock, and calls your computer, or your phone when you are away"),
"subtitles.monolith_f35b.car_lock":("Машина закрыта","A car locks"),"subtitles.monolith_f35b.car_unlock":("Машина открыта","A car unlocks"),"subtitles.monolith_f35b.car_alarm":("Орёт сигнализация","A car alarm shouts"),
"item.monolith_f35b.fuel_hose":("Шланг для топлива","Fuel hose"),"info.monolith_f35b.fuel_hose":("Держи ПКМ на технике с пустой канистрой в инвентаре: сольёт её полную. Из запертой не выйдет","Hold right-click on a machine with an empty canister in the inventory: it comes out full. Not from a locked one"),
**{"hud.monolith_f35b.garage_"+k:v for k,v in dict(no_tank=("Бака здесь нет","There is no tank here"),no_can=("Нужна пустая канистра","It takes an empty canister"),cap=("Бак на замке: сначала взломай дверь","The cap is locked: break the lock first"),dry=("В баке пусто","The tank is dry"),drained=("Слита канистра: %s. В баке осталось %s%%","A canister is full: %s. Left in the tank: %s%%"),do_drain=("Держи %s: слить канистру, %s с","Hold %s: draw off a canister, %s s")).items()},
"info.monolith_f35b.car_lift":("Поднимает машину до 8 тонн. На нём любая работа идёт вдвое быстрее","Lifts cars up to 8 tonnes. Every job on it takes half the time"),"subtitles.monolith_f35b.car_lift":("Гудит подъёмник","A lift hums"),
"hud.monolith_f35b.track_left":("Сбита левая гусеница! Чини ремкомплектом снаружи","The left track is off! Mend it from outside with a repair kit"),"hud.monolith_f35b.track_right":("Сбита правая гусеница! Чини ремкомплектом снаружи","The right track is off! Mend it from outside with a repair kit"),
**{"subtitles.monolith_f35b."+k:v for k,v in dict(tyre_burst=("Колесо лопнуло","A tyre bursts"),tyre_hiss=("Шипит воздух","Air hisses"),tyre_flap=("Хлопает спущенное колесо","A flat tyre flaps"),rim_grind=("Диск скребёт по дороге","A rim grinds"),wheel_ratchet=("Трещит ключ","A wrench clicks"),impact_wrench=("Гайковёрт","Impact wrench"),tyre_pump=("Насос","A pump")).items()}}
def data():
    I="minecraft:iron_ingot"; n="minecraft:iron_nugget"
    mix("rubber",4,"minecraft:slime_ball","minecraft:coal","minecraft:dried_kelp"); mix("rubber",3,"minecraft:leather","minecraft:coal","minecraft:dried_kelp",name="rubber_from_leather")
    craft("tyre_road",2,["rrr","rir","rrr"],r="rubber",i=I); mix("tyre_mud",1,"tyre_road","rubber","rubber"); mix("tyre_winter",1,"tyre_road",n,n,n,n); mix("tyre_army",1,"tyre_road","rubber",I,"minecraft:leather")
    craft("wheel_wrench",1,["i i"," i ","i i"],i=n); craft("impact_wrench",1,["ipi"," rb"," s "],i=I,p="minecraft:piston",r="minecraft:redstone",b="part_board",s="minecraft:stick"); craft("tyre_kit",1,["s i","rir","rni"],s="minecraft:string",i=I,r="rubber",n="minecraft:hopper")
    craft("repair_kit",1,["nwn","ici","iri"],n=n,w="wheel_wrench",i=I,c="minecraft:copper_ingot",r="minecraft:redstone"); craft("car_glass",3,["ppp","prp"],p="minecraft:glass_pane",r="rubber")
    craft("fuel_hose",1,["rr ","r r"," ni"],r="rubber",n=n,i=I)
    craft("extinguisher",1,["ni","iw","ii"],n=n,i=I,w="minecraft:water_bucket")
    craft("crowbar",1,["  s"," i ","s  "],s="part_steel",i=I); craft("car_alarm",1,["iri","bni","iri"],i=n,r="minecraft:redstone",b="part_board",n="minecraft:note_block")
    craft("car_lift",1,["sws","pep","bbb"],s="part_steel",w="wheel_wrench",p="minecraft:piston",e="part_engine",b="minecraft:iron_block")
    p=A.replace("assets/monolith_f35b/","data/minecraft/tags/block/mineable/")+"pickaxe.json"; raw=open(p).read(); j=json.loads(raw)
    if N+"lift_post" not in j["values"]: j["values"].append(N+"lift_post"); open(p,"w").write(json.dumps(j,separators=(",",":"))+("\n" if raw.endswith("\n") else ""))
    for i,l in enumerate(("ru_ru","en_us")): p=A+"lang/%s.json"%l; j=json.load(open(p)); j.update({k:v[i] for k,v in WORDS.items()}); open(p,"w").write(json.dumps(j,indent=2,ensure_ascii=False)+"\n")
if __name__=="__main__":
    for q in sys.argv[1:] or("icons","sounds","data"): globals()[q]()
