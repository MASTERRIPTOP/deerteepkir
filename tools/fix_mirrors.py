"""Palette textures: the pale blue of the mirrors had no palette entry and was dithered into confetti. Gives it an entry of its own."""
import glob, os, sys, warnings
import numpy as np
from PIL import Image
warnings.filterwarnings("ignore")
A=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b"); SKY=(126,144,156)
def faces(path):
    v=[];t=[];F=[]
    for l in open(path):
        p=l.split()
        if not p: continue
        if p[0]=="v": v.append([float(x) for x in p[1:4]])
        elif p[0]=="vt": t.append([float(x) for x in p[1:3]])
        elif p[0]=="f": F.append([[int(x or 0) for x in q.split("/")] for q in p[1:]])
    return np.array(v),np.array(t),F
for path in sorted(glob.glob(A+"/meshes/*.obj")):
    k=os.path.basename(path)[:-4]; tex=A+"/textures/entity/%s_mesh.skin"%k
    if not os.path.exists(tex): continue
    im=Image.open(tex)
    if im.mode!="P": continue
    v,t,F=faces(path); W,H=im.size; rgb=np.asarray(im.convert("RGB")).astype(float); ix=np.array(im); reach=np.abs(v[:,0]).max(); hit=[]
    for f in F:
        P=v[[a[0]-1 for a in f]]; n=np.cross(P[1]-P[0],P[2]-P[0]); l=np.linalg.norm(n)
        if l<.02 or n[2]/l<.95 or np.abs(P[:,0]).mean()<reach*.5 or P[:,1].mean()<1.2: continue
        w,h=np.ptp(P[:,0]),np.ptp(P[:,1])
        if not (.08<w<.3 and h>w*1.2 and h<.7): continue
        U=t[[a[1]-1 for a in f]]; x0,x1=int(U[:,0].min()*W),int(np.ceil(U[:,0].max()*W)); y0,y1=int((1-U[:,1].max())*H),int(np.ceil((1-U[:,1].min())*H)); c=rgb[y0:y1,x0:x1]
        r,g,b=c.mean(axis=(0,1)) if c.size else (0,0,0)
        if g>=r and b>=r-14 and g>110 and c.std(axis=(0,1)).mean()>5: hit.append((x0,y0,x1,y1,c.mean(axis=(0,1)).round().astype(int).tolist()))
    if not hit: continue
    print(k,hit)
    if "--write" in sys.argv:
        use=np.bincount(ix.ravel(),minlength=256); pal=np.array(im.getpalette("RGB")+[0]*768)[:768].reshape(256,3); a=im.info.get("transparency"); a=np.frombuffer(a,np.uint8) if isinstance(a,bytes) else np.full(256,255,np.uint8); a=np.concatenate([a,np.full(256-len(a),255,np.uint8)])
        order=[i for i in np.argsort(use) if a[i]==255 or use[i]==0]; free=order[0]; lost=int(use[free])
        if lost: d=((pal-pal[free])**2).sum(1).astype(float); d[free]=1e9; d[a<255]=1e9; ix[ix==free]=int(d.argmin())
        pal[free]=SKY; a=a.copy(); a[free]=255
        for x0,y0,x1,y1,_ in hit: ix[max(0,y0-1):y1+1,max(0,x0-1):x1+1]=free
        out=Image.fromarray(ix.astype(np.uint8),"P"); out.putpalette(pal.astype(np.uint8).tobytes()); kw={"transparency":a.tobytes()} if (a<255).any() else {}
        out.save(tex,**kw); print("   repainted; texels moved to a neighbour colour:",lost)
