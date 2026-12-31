"""python3 h_sheet.py out.jpg kind id [id ...]: every machine from the front and from behind, small, side by side. kind: tank, car, rig, heli, jet, ship, single."""
import sys,os,subprocess
from PIL import Image,ImageDraw,ImageFont
H=os.path.dirname(os.path.abspath(__file__))
def roll(PM,axles,tx,R,steered=1,a=14):
    """Copies of the one wheel at every hub."""
    import numpy as np
    w=PM.F.pop("wheel"); B,BN,T0=PM.V,PM.N,PM.T; vs,ns,ts=[B],[BN],[T0]; off=len(B); new=[]; q=np.array(w)
    for i,z in enumerate(axles):
        for sg in(-1,1): M_=PM.rod((0,1,0),(0 if sg>0 else 180)+(a*(1-.4*i) if i<steered else 0)); vs.append(B[q].reshape(-1,3)@M_.T+np.array((sg*tx,R,z)));ns.append(BN[q].reshape(-1,3)@M_.T);ts.append(T0[q].reshape(-1,2));new+=(np.arange(len(q)*4).reshape(-1,4)+off).tolist();off+=len(q)*4
    PM.V,PM.N,PM.T=map(np.concatenate,(vs,ns,ts)); PM.F["inst"]=new; PM.meta["inst"]=next(iter(PM.meta.values()))
def pose(kind,key):
    """The machine put together, and the side it looks best from."""
    if kind=="tank":
        import preview_tank as P; import fleet
        if "road" in P.PM.F: P.instance()
        elif "wheel" in P.PM.F: roll(P.PM,fleet.K[key]["wheels"],fleet.K[key]["tx"],fleet.K[key]["rw"],2)
        return P.view,38
    if kind=="car":
        import preview_convoy as P; P.build(12,-10,4); return P.view,35
    if kind=="rig":
        import preview_hrig as P; e=P.k_["mount"]; P.build(0 if not e[3] else 28,min(28,e[6]) if e[6]<80 or P.k_["kin"]!="S400" else 40,10,0); return P.view,36
    if kind=="jet":
        import preview_mesh as P; [P.F.pop(k,None) for k in list(P.F) if k.startswith("flame")]
        if key=="v22": P.CHAIN.update(rot_l=("vnoz_l",),rot_r=("vnoz_r",)); return (lambda *a,**k:P.view(*a,pose={"vnoz_l":92,"vnoz_r":92},**k)),-142          # it stands with its propellers up
        return P.view,-142
    if kind=="heli":
        import preview_hheli as P; P.rotors(); return P.view,-142
    import preview_mesh as P; return P.view,38
if sys.argv[1:2]==["-one"]:
    kind,key,out=sys.argv[2:5]; W,Hh=int(sys.argv[5]),int(sys.argv[6]); os.environ["JET"]=key; sys.path.insert(0,H); sys.argv=["x"]; v,y=pose(kind,key)
    a,b=v(y,16,W,Hh),v(y-180,16,W,Hh); o=Image.new("RGB",(W*2,Hh)); o.paste(a,(0,0)); o.paste(b,(W,0)); ImageDraw.Draw(o).text((8,6),key,(20,24,30),font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",17)); o.save(out); sys.exit()
if __name__=="__main__":
    from multiprocessing.pool import ThreadPool
    out,kind=sys.argv[1:3]; ids=sys.argv[3:]; W,Hh=520,330
    def one(k): p="/tmp/one_%s.png"%k; r=subprocess.run([sys.executable,H+"/h_sheet.py","-one",kind,k,p,str(W),str(Hh)],capture_output=True,text=True); return p if r.returncode==0 else print(k,r.stderr[-900:])
    L=[p for p in ThreadPool(2).map(one,ids) if p]; n=2 if len(L)>1 else 1; o=Image.new("RGB",(W*2*n,Hh*((len(L)+n-1)//n)),(172,188,206))
    for i,p in enumerate(L): o.paste(Image.open(p),(W*2*(i%n),Hh*(i//n)))
    o.save(out,quality=88); print(out,o.size)
