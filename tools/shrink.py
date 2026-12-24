"""Vehicle textures down to 256 colours: a fraction of the download, the same picture. python3 shrink.py"""
import glob,os
import numpy as np
from PIL import Image
DITHER=Image.Dither.FLOYDSTEINBERG
def small(im):
    """Best palette for the opaque paint; see-through texels (glass) get sixteen colours of their own."""
    a=np.array(im.convert("RGBA")); g=a[...,3]<255; n=240 if g.any() else 256
    def q(px,k):
        c=px.astype(int); u=np.unique(c//4,axis=0)*4+2; c=px[c.max(1)-c.min(1)>70]                              # stencils and lights are few but must keep their colour
        if 0<len(c)<len(px)*.12: px=np.concatenate([px,np.tile(c,(int(len(px)*.12/len(c)),1))])
        if DITHER==Image.Dither.NONE: px=np.concatenate([px,np.tile(u.astype(np.uint8),(max(1,int(len(px)*.25/len(u))),1))])
        t=Image.fromarray(px.reshape(1,-1,3)).quantize(k,method=Image.Quantize.MEDIANCUT,kmeans=2); return np.array(t.getpalette()[:k*3]+[0]*(k*3-len(t.getpalette()[:k*3])),np.uint8).reshape(-1,3)
    pal=q(a[~g][:,:3],n); P=Image.new("P",(1,1)); P.putpalette(pal.tobytes()+bytes(768-n*3) if n==256 else pal.tobytes()+pal[0].tobytes()*(256-n))
    o=Image.fromarray(a[...,:3]).quantize(palette=P,dither=DITHER); i=np.array(o); i[(i>=n)]=0
    if g.any():
        gp=q(a[g][:,:3],16); d=((a[g][:,None,:3].astype(int)-gp[None].astype(int))**2).sum(-1).argmin(1); i[g]=n+d; pal=np.concatenate([pal,gp]); al=int(np.median(a[g][:,3]))
    r=Image.fromarray(i.astype(np.uint8),"P"); r.putpalette(pal.tobytes()); r.info.pop("transparency",None)
    return r,(bytes([255]*n+[al]*16) if g.any() else None)
def save(im,p):
    r,t=small(im); r.save(p,optimize=True,**({"transparency":t} if t else {}))
if __name__=="__main__":
    for p in sorted(glob.glob(os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b/textures/entity/*_mesh.png"))):
        im=Image.open(p)
        if im.mode=="P": continue
        a=os.path.getsize(p); im.load(); save(im,p); print(os.path.basename(p),a//1024,"->",os.path.getsize(p)//1024,"KB")
