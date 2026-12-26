"""Hulls, wings and propellers of the drones, for gen_uav_mesh.py."""
from riglib import *
def hull(p,rows,kind="paint",n=28,sq=2.0):
    """rows: z, half width, half height, centre y; sq: 2 ellipse, larger = boxier"""
    f=lambda c:abs(c)**(2/sq)*(1 if c>=0 else -1)
    grid(p,[[(f(math.cos(t))*w,cy+f(math.sin(t))*h,z) for t in np.linspace(0,2*math.pi,n+1)[:-1]] for z,w,h,cy in rows],True,kind)
def wing(p,root,tip,cr,ct,sweep,tc=.12,n=9,kind="paint",nv=(0,1,0)):
    """Straight-tapered surface from root to tip (leading edge points)."""
    a,b=V3(root),V3(tip); surface(p,[(tuple(a+(b-a)*t),cr+(ct-cr)*t,nv) for t in np.linspace(0,1,5)],0,1,n,kind,kind,tc=tc*2.6)
def prop(z,r,blades,kind="dark",hub=.05,y=0.):
    part("prop",(0,y,z),(0,0,1)); lathe("prop",[(z-.04,hub),(z+.03,hub),(z+.10,hub*.7),(z+.15,.002)],"steel",16,"z",(0,y,0)); lathe("prop",[(z-.04,hub),(z-.04,.002)],"dark",16,"z",(0,y,0),(0,0,-1))
    for k in range(blades):
        R=rot((0,0,1),360*k/blades); f=lambda u,w,t:tuple(R@V3((w*math.cos(.9-.55*u),u*r,w*math.sin(.9-.55*u)+t))+V3((0,y,z)))
        us=[.10,.3,.6,.88,1.]; ch=[.05,.085,.08,.055,.02]; ch=[c*r/.5 for c in ch]
        for s in (-1,1): grid("prop",[[f(u,-c,s*.008),f(u,0,s*.012),f(u,c*.8,s*.006)] for u,c in zip(us,ch)],out=tuple(R@V3((-.6*s,0,.8*s))),kind=kind)
