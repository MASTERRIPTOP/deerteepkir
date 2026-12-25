"""The picture on a vehicle in its small form: a JPEG with a see-through mask behind it (see guard/Skins.java). `save` writes it, `load` gives the RGBA picture back.
python3 shrink.py: turns whatever *_mesh.png is left into *_mesh.skin."""
import glob,io,os
import numpy as np
from PIL import Image
Q=88
def save(im,p,q=Q):
    a=np.array(im.convert("RGBA")); o=io.BytesIO(); Image.fromarray(a[...,:3]).save(o,"JPEG",quality=q,optimize=True,progressive=True,subsampling=0 if q>=90 else 2); b=o.getvalue(); m=b""
    if (a[...,3]<255).any():
        k=2 if a.shape[0]>=1024 else 1; o=io.BytesIO(); Image.fromarray(a[::k,::k,3]).save(o,"PNG",optimize=True); m=o.getvalue()
    open(p,"wb").write(b+m+len(m).to_bytes(4,"big")+b"MSKN")
def load(p):
    b=open(p,"rb").read()
    if b[:2]!=b"\xff\xd8": return Image.open(io.BytesIO(b)).convert("RGBA")
    n=int.from_bytes(b[-8:-4],"big") if b[-4:]==b"MSKN" else 0; im=Image.open(io.BytesIO(b)).convert("RGBA")
    if n: im.putalpha(Image.open(io.BytesIO(b[-8-n:-8])).convert("L").resize(im.size,Image.NEAREST))
    return im
if __name__=="__main__":
    from multiprocessing.pool import ThreadPool
    L=sorted(glob.glob(os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b/textures/entity/*_mesh.png")))
    def one(p):
        n=p[:-4]+".skin"; save(Image.open(p),n); r=(os.path.getsize(p),os.path.getsize(n)); os.remove(p); return r
    S=ThreadPool(2).map(one,L); print(len(S),"skins",sum(s[0] for s in S)>>20,"MB ->",sum(s[1] for s in S)>>20,"MB")
