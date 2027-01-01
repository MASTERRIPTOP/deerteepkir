# -*- coding: utf-8 -*-
"""What the machines are made of when somebody touches them: every mesh becomes columns of solid matter, one set for each part that moves on its own.
The game walks, shoots and points at these. Writes data/monolith_f35b/hulls.bin. python3 gen_hulls.py [id ...]"""
import os,sys,glob,json,gzip,struct
import numpy as np
from scipy import ndimage as nd
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/"); A=R+"assets/monolith_f35b/meshes/"
SKIP=("bulldog","can_","oil_probe","pumpjack","refinery","suit","part_","factory","carbine","ewgun","javelin","igla","stores","flag","terminal","bukovel","quad","agro","orlan","lis","kosa","liutyi","lucas","lancet","harop","geran2","bober","palianytsia","switchblade","tu141","tb2","mq9","mk82","geran3","geran4","geran5","filin","catapult","smd","rosa","sams","rocket","sats")
# drawn many times over from one copy, or not there at all
COPY={"prpa0","prpa1","prpa2","prpa3","prpb0","prpb1","prpb2","prpb3","rot_l","rot_r","net","netup","fan0","fan1","fan2","fan3","fan4","fan5","fan6","fan7","arm0","arm1","arm2","tele1","tele2","hook","cable","span0","span1","road","idler","sprocket","roller","link","cap","missile","thigh","shin","slamps","foot","swheel","blade","disc","tdisc","trotor","mast","hub","pusher","prop","headlight","taillight","glow","empglow","cutglow","beam","bolt","charge","lamps","hlamps","glamps","tlamps","clamps","jack","whip","ball","hook","cab","pano","rws","hatch","spark_l","spark_r","drone_0","drone_1","inside"}
TURRET={"turret","gun","barrel","barrell","barrelr","atgm","tow","cells"}
MOVE={"c17":["ramp","aftDoor"],"il76":["ramp","cargoDoor_l","cargoDoor_r"],"an124":["visor","rampf1","rampf2","rampr","petal_l","petal_r"],"an225":["visor","rampf1","rampf2"],"mi26":["ramp","cargoDoor_l","cargoDoor_r"],"ch47":["ramp"],"mi8":["slide_l","slide_r"],"uh60":["slide_l","slide_r"],"ka32":["slide_l","slide_r"],"zubr":["ramp"],"admiral":["lift0","lift1","fence0","fence1"],"m2a3":["ramp"],"merkava4":["ramp"]}
RIGS={"iskander","pantsir","tos","s400","gepard","dome","krasukha","smerch","patriot","klyatva","topol","himars"}
sys.argv,_v=["x"],sys.argv
import h_rigs,h_all
sys.argv=_v; RIGS|=set(h_rigs.R_)
for _k in h_all.D["ifv"]:
    if "ramp" in json.load(open(A+_k+"_parts.json"))["parts"]: MOVE[_k]=["ramp"]
def load(f):
    V=[];P={};g=None
    for l in open(f):
        if l[:2]=="v ": V.append([float(q) for q in l.split()[1:4]])
        elif l[:2]=="g ": g=l[2:].strip()
        elif l[:2]=="f ": P.setdefault(g,[]).append([int(q.split("/")[0])-1 for q in l.split()[1:5]])
    V=np.array(V); return {k:V[np.array(q)] for k,q in P.items() if k[-1:]!="~"}                  # not what is drawn from afar
def points(Q,s):
    """Points on every quad, no farther apart than s."""
    out=[]
    e1=np.linalg.norm(Q[:,1]-Q[:,0],axis=1); e2=np.linalg.norm(Q[:,2]-Q[:,3],axis=1); f1=np.linalg.norm(Q[:,3]-Q[:,0],axis=1); f2=np.linalg.norm(Q[:,2]-Q[:,1],axis=1)
    n=np.ceil(np.maximum(e1,e2)/s).astype(int)+1; m=np.ceil(np.maximum(f1,f2)/s).astype(int)+1
    for a,b in set(zip(n.tolist(),m.tolist())):
        q=Q[(n==a)&(m==b)]; u,v=np.meshgrid(np.linspace(0,1,a),np.linspace(0,1,b)); u=u.ravel()[None,:,None]; v=v.ravel()[None,:,None]
        out.append((q[:,None,0]*(1-u)*(1-v)+q[:,None,1]*u*(1-v)+q[:,None,2]*u*v+q[:,None,3]*(1-u)*v).reshape(-1,3))
    return np.concatenate(out)
def columns(P,c,fill=True,down=None,carve=(),who=""):
    """-> x0,z0,nx,nz and for every column its spans, from the bottom up"""
    h=c*.5; lo=P.min(0)-1e-4; hi=P.max(0)+1e-4; x0,z0=np.floor(lo[0]/c)*c,np.floor(lo[2]/c)*c; y0=lo[1]-2*h
    n=(int(np.ceil((hi[0]-x0)/c)),int(np.ceil((hi[1]-y0)/h))+3,int(np.ceil((hi[2]-z0)/c)))
    i=np.floor((P-[x0,y0,z0])/[c,h,c]).astype(int); i=np.clip(i,0,np.array(n)-1); k=np.ravel_multi_index(i.T,n)
    T=np.full(np.prod(n),-1e9,np.float32); B=np.full(np.prod(n),1e9,np.float32); np.maximum.at(T,k,P[:,1]); np.minimum.at(B,k,P[:,1]); T=T.reshape(n); B=B.reshape(n); S=T>-1e8
    if fill:
        free=np.pad(~S,1,constant_values=True); lab,_=nd.label(free); S=~(lab==lab[0,0,0])[1:-1,1:-1,1:-1]
    X=x0+(np.arange(n[0])+.5)*c; Z=z0+(np.arange(n[2])+.5)*c; Y=y0+(np.arange(n[1])+.5)*h
    for (a,b,d,e,f,g) in carve:
        S[np.ix_((X>a)&(X<b),(Y>d)&(Y<e),(Z>f)&(Z<g))]=False
    cols=[]
    for ix in range(n[0]):
        for iz in range(n[2]):
            s=S[ix,:,iz]; r=[]
            if s.any():
                d=np.diff(np.concatenate([[0],s.view(np.int8),[0]])); 
                for a,b in zip(np.where(d==1)[0],np.where(d==-1)[0]):
                    t=T[ix,b-1,iz]; q=B[ix,a,iz]; t=t if t>-1e8 else y0+b*h; q=q if q<1e8 else y0+a*h
                    if t-q<.05: q=t-.05
                    if r and q-r[-1][1]<.30: r[-1][1]=max(t,r[-1][1])
                    else: r.append([q,t])
                while who=="zubr" and len(r)>1 and r[1][0]<3.3 and r[0][0]<3.0: r[0][1]=max(r[0][1],r[1][1]); del r[1]      # the air cushion is one body
                if down and r[0][0]<down and abs(X[ix])>down*0: r[0][0]=min(r[0][0],.06)
            cols.append(r)
    return x0,z0,n[0],n[2],cols
def pack(o,name,piv,axis,c,col):
    x0,z0,nx,nz,cols=col; e=name.encode(); o.append(struct.pack(">B",len(e))+e+struct.pack(">6f",*piv,*axis)+struct.pack(">3f2H",c,x0,z0,nx,nz))
    o.append(bytes(min(255,len(r)) for r in cols)); o.append(np.array([round(v*64) for r in cols for s in r for v in s],">i2").tobytes())
HOLD={}   # id: cg, half, floor, head, edge, deep end; the same numbers as Hold.java, floor above the ground
def hulls(k):
    M=load(A+k+".obj"); J=json.load(open(A+k+"_parts.json"))["parts"]; L=max(np.ptp(np.concatenate(list(M.values())).reshape(-1,3),axis=0)[[0,2]]); c=.25 if k=="admiral" else .15 if L<4.5 else .2 if L<13 else .25 if L<32 else .34 if L<120 else .5
    G={"body":[]}; piv={}; base=lambda n:n[:-6] if n.endswith("@glass") else n
    for n,Q in M.items():
        b=base(n)
        if b in COPY or b.startswith(("lit_pool","flame","hf_","st0_","st1_","st2_","rocket","msl_","troop_","pilot_","ram0","ram1","ram2","wheelsp")) or (b=="wheel") or (b[:4]=="vnoz" and "rot"+b[4:] in {q.split("@")[0] for q in M}): continue
        if "hull" in M and k not in RIGS and b in TURRET: g="turret"
        elif k in RIGS and b in("table","track","radar") and not(k in("patriot","s400") and b=="radar"): g="table"
        elif k in RIGS and b in("cage","pod","lid"): g="cage"
        elif b in MOVE.get(k,()): g=b
        else: g="body"
        G.setdefault(g,[]).append(Q); 
        if g not in piv and b in J: piv[g]=(J[b]["pivot"],J[b]["axis"])
    if "turret" in G: piv["turret"]=(J["turret"]["pivot"],(0,1,0))
    ground="hull" in M or "wheel" in M; o=[]; info=[]
    for g,Qs in G.items():
        if not Qs: continue
        P=points(np.concatenate(Qs),c*.45); carve=[]
        if g=="body" and k=="il76": P=np.concatenate([P]+[np.stack([X.ravel(),Y.ravel(),np.full(X.size,t)],1) for t in np.arange(9.95,13.0,.05) for X,Y in [np.meshgrid(np.arange(-1.8,1.81,.05),np.linspace(1.8-.60*(t-9.95),2.10-.60*(t-9.95),4))]])      # a sill between the ramp and the floor
        if g=="body" and k in HOLD:
            cg,half,fl,head,a,b=HOLD[k]; carve=[(-half,half,cg+fl+.12,cg+fl+head,min(a,b),max(a,b))]
        col=columns(P,c,True,1.45 if ground and g=="body" and k not in("goliaf","jetski") else None,carve,k if g=="body" else ""); p=piv.get(g,((0,0,0),(1,0,0)))
        if k=="zubr" and g=="ramp":                       # lies upside down when it is open: that side is kept as a second set, already turned over
            a=-2.426; ax=np.array(p[1],float); ax/=np.linalg.norm(ax); q=P-np.array(p[0]); W=q*np.cos(a)+np.cross(ax,q)*np.sin(a)+np.outer(q@ax,ax)*(1-np.cos(a))+np.array(p[0]); w=columns(W,c); pack(o,"ramp~",p[0],p[1],c,w); info.append(("ramp~",0))
        pack(o,g,p[0] if g!="body" else (0,0,0),p[1] if g!="body" else (0,1,0),c,col); info.append((g,sum(len(r) for r in col[4])))
    e=k.encode(); return struct.pack(">B",len(e))+e+struct.pack(">B",len(info))+b"".join(o),info
def holds():
    import re
    s=open(os.path.join(R,"../java/com/monolith/f35b/entity/Hold.java")).read(); cg={}
    for n in ("IL76","AN124","ZUBR","MI26","C17","CH47","AN225"):
        m=re.search(n+r" = new Hold\(([-\d.]+), ([-\d.]+), ([-\d.]+), .*?\}?,? ?(?:berths\(\)|\}), ([-\d.]+), ([-\d.]+)",s); h,f,t,e,mo=map(float,m.groups())
        z=[float(q) for q in re.findall(r"V3\([-\d.]+, [-\d.]+, ([-\d.]+)\)",re.search(n+r" = new Hold\((.*)",s).group(1))] or [-14,16.5]; out=-1 if mo<e else 1; deep=(min(z)-4.4 if out>0 else max(z)+4.4)
        m2=re.search(n+r" = new Hold\(.*, (?:true|false), [-\d.]+, ([-\d.]+), ([-\d.]+)\);",s)                 # a second ramp at the other end: hollow right up to it
        if m2: deep=float(m2.group(1))+out*-0.3
        HOLD[n.lower()]=(CG[n.lower()],h,f,t,e,deep)
CG={"c17":4.90,"il76":4.40,"an124":4.70,"zubr":0,"mi26":2.60,"ch47":2.05,"an225":4.70}
def parted(d):
    """The packed file as one piece of bytes for every machine."""
    o={}; n=struct.unpack(">H",d[:2])[0]; p=2
    for _ in range(n):
        a=p; l=d[p]; k=d[p+1:p+1+l].decode(); p+=1+l; m=d[p]; p+=1
        for _ in range(m): l=d[p]; p+=1+l+24; c,x,z,nx,nz=struct.unpack(">3f2H",d[p:p+16]); p+=16; s=sum(d[p:p+nx*nz]); p+=nx*nz+4*s
        o[k]=d[a:p]
    assert p==len(d); return o
if __name__=="__main__":
    if sys.argv[1:2]==["-only"]:                                               # these machines anew, all the others as they are
        holds(); f=R+"data/monolith_f35b/hulls.bin"; o=parted(gzip.decompress(open(f,"rb").read()))
        for k in sys.argv[2:]: b,i=hulls(k); o[k]=b; print(k,*("%s:%d"%q for q in i),len(b)//1024,"KB")
        d=gzip.compress(struct.pack(">H",len(o))+b"".join(o.values()),9,mtime=0); open(f,"wb").write(d); print(len(o),"machines",len(d)//1024,"KB"); sys.exit()
    holds(); ids=sys.argv[1:] or sorted(os.path.basename(f)[:-4] for f in glob.glob(A+"*.obj")); ids=[k for k in ids if not k.startswith(SKIP) and not k.endswith("_decal")]; o=[]
    for k in ids: b,i=hulls(k); o.append(b); print(k,*("%s:%d"%q for q in i))
    if not sys.argv[1:]:
        d=gzip.compress(struct.pack(">H",len(o))+b"".join(o),9,mtime=0); open(R+"data/monolith_f35b/hulls.bin","wb").write(d); print(len(o),"machines",len(d)//1024,"KB")
