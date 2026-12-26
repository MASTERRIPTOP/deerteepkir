"""JET=<id> python3 preview_convoy.py out.png : an army vehicle with its wheels on."""
import os,sys,copy
from preview_mesh import *
import preview_mesh as PM
import convoy
def build(steer=0.,az=0.,el=0.,tool=1.,arm=None):
    """tool 1: down; arm: (boom, stick, bucket) in degrees, or (boom, length, cable) of a crane."""
    s=convoy.F[KEY][0]; D=s.__dict__; inst={n:PM.F.pop(n) for n in("wheel","road","idler","sprocket","roller","link") if n in PM.F}; B,BN,T0=PM.V,PM.N,PM.T; V0,N0=B.copy(),BN.copy(); vs,ns,ts=[V0],[N0],[T0]; off=[len(V0)]; new=[]
    piv=lambda n:np.array(PM.meta[n]["pivot"],float); X_=lambda a:rod((1,0,0),a); Y_=lambda a:rod((0,1,0),a)
    def turn(i,R,c): V0[i]=(V0[i]-c)@R.T+c; N0[i]=N0[i]@R.T
    tl=D.get("tool"); up=math.degrees(tl[2])*(tool if D.get("role")=="TIP" else 1-tool) if tl else 0
    for g in list(PM.F):
        i=np.unique(np.array(PM.F[g])); b=g.split("@")[0]
        if b=="gun" and "mount" in PM.meta: turn(i,X_(el),piv("gun")); turn(i,Y_(az),piv("mount"))
        elif b=="mount": turn(i,Y_(az),piv("mount"))
        elif b[:3]=="arm" and b[3:].isdigit() or b[:4]=="tele":
            a=arm or D["pose"]
            if b[:4]=="tele": V0[i]+=np.array((0,0,-(a[1]-D["arm"][3])*(.5 if b=="tele1" else 1)))
            if b=="arm2": turn(i,X_(a[2]),piv("arm2"))
            if b in("arm1","arm2"): turn(i,X_(a[1]),piv("arm1"))
            turn(i,X_(a[0]),piv("arm0")); turn(i,Y_(az),piv("mount"))
        elif b in("hook","cable"):
            a=arm or D["pose"]; k=D["arm"]; e=math.radians(a[0]); r=k[2]+a[1]*math.cos(e); q=np.array((-math.sin(math.radians(az))*r,k[1]+a[1]*math.sin(e),k[0]-math.cos(math.radians(az))*r))
            if b=="cable": V0[i]*=np.array((1,a[2],1))
            V0[i]+=q-np.array((0,a[2] if b=="hook" else 0,0))
        elif b=="tool": turn(i,X_(up),piv("tool"))
        elif b in("bucket","reel"): turn(i,X_(-up*.85 if b=="bucket" else 0),piv(b)); turn(i,X_(up),piv("tool"))
        elif b[:4]=="ski_": turn(i,Y_(steer),piv(b))
    def put(n,R,t,big=1.): q=np.array(inst[n]); vs.append(B[q].reshape(-1,3)*big@R.T+np.array(t)); ns.append(BN[q].reshape(-1,3)@R.T); ts.append(T0[q].reshape(-1,2)); new.extend((np.arange(len(q)*4).reshape(-1,4)+off[0]).tolist()); off[0]+=len(q)*4
    if D.get("tracks"):
        t=D["tracks"]; import fleet; os.environ["JET"]=KEY; import preview_tank as P
        P.WZ=list(t["roads"]); P.RW=s.R; P.SP=t["rear"]; P.ID=t["front"]; P.TX=s.tx; links=fleet.pitch_links(dict(rw=s.R,rear=t["rear"],front=t["front"],wheels=t["roads"])); Bt=P.belt((0,)*len(P.WZ)); S=np.r_[0,np.cumsum(np.hypot(*np.diff(Bt,axis=0).T))]
        for sg in(-1,1):
            X=sg*s.tx; F_=Y_(0 if sg>0 else 180)
            for z in t["roads"]: put("road",F_,(X,s.R+.045,z))
            put("idler",F_,(X,t["front"][1],t["front"][0])); put("sprocket",F_,(X,t["rear"][1],t["rear"][0])); [put("roller",F_,(X,t.get("ry",.9),z)) for z in t.get("rollers",())]
            for i in range(links):
                q=i/links*S[-1]; j=min(np.searchsorted(S,q,"right")-1,len(Bt)-2); u=(q-S[j])/max(S[j+1]-S[j],1e-9); p=Bt[j]+(Bt[j+1]-Bt[j])*u; d=(Bt[j+1]-Bt[j])/max(S[j+1]-S[j],1e-9); put("link",X_(math.degrees(math.atan2(-d[1],d[0]))),(X,p[1],p[0]))
    elif D.get("hubs"):
        if "wheel" in inst: [put("wheel",Y_((180 if h[0]<-.3 and not D.get("bike") else 0)+(steer if h[2]<s.steer else 0)),(h[0],s.R*(h[3] if len(h)>3 else 1),h[1]),h[3] if len(h)>3 else 1) for h in s.hubs]
    else:
        for i,z in enumerate(s.axles):
            for sg in(-1,1): put("wheel",Y_((0 if sg>0 else 180)+(steer*(1 if i==0 else .6) if i<s.steer else 0)),(sg*s.tx,s.R,z))
    PM.V,PM.N,PM.T=map(np.concatenate,(vs,ns,ts))
    if new: PM.F["inst"]=new; PM.meta["inst"]=PM.meta["body"]
if __name__=="__main__":
    build(16,-14,6); sheet(sys.argv[1],[[view(-145,14,760,480),view(35,18,760,480)]],1520)
