"""Does a cabin stick out of its hull? From every quad of it a look to its side, down and ahead: something of the hull has to be in the way. python3 cab_out.py [key ...]"""
import sys,os,glob
import numpy as np
from preview_cabin import obj,cabin,A
def hit(P,T,ax,sg):
    """Whether from the points P along the axis ax (sg: which way) a triangle of T is met."""
    from cab_fit import lines
    a,b=lines(P,T,ax,(-99,99)); return (b>P[:,ax]-.012) if sg>0 else (a<P[:,ax]+.012)
def look(k):
    H=[q[...,:3] for g,q in obj(k).items() if len(q) and "~" not in g]; H=np.concatenate(H); T=np.concatenate([H[:,[0,1,2]],H[:,[0,2,3]]]).astype(np.float64); C=cabin(k); Q=np.concatenate([q[...,:3] for q in C.values() if len(q)]).astype(np.float64)
    s_=np.linalg.norm(np.cross(Q[:,2]-Q[:,0],Q[:,3]-Q[:,1]),axis=1)/2; Q=Q[s_>.004]          # the small things stand on the large
    ar=np.linalg.norm(np.cross(Q[:,2]-Q[:,0],Q[:,3]-Q[:,1]),axis=1)/2; c=Q.mean(1); r={}
    for n,ax,sg,m in(("right",0,1,c[:,0]>.12),("left",0,-1,c[:,0]<-.12),("down",1,-1,np.ones(len(c),bool)),("ahead",2,-1,np.ones(len(c),bool))):
        i=np.where(m)[0]; o=~hit(c[i],T,ax,sg); r[n]=ar[i][o].sum(); r[n+"_c"]=c[i][o]
    return r,ar.sum()
if __name__=="__main__":
    K=sys.argv[1:] or sorted(os.path.basename(f)[:-4] for f in glob.glob(A+"/cabins/*.bin")); R=[]
    for k in K:
        try: r,a=look(k)
        except (FileNotFoundError,ValueError) as e: print(k,'left out:',e); continue
        R.append((max(r["right"]+r["left"],r["down"],r["ahead"]),k,r,a))
    for s,k,r,a in sorted(R,key=lambda x:-x[0])[:46]: print("%-12s sides %.2f %.2f  down %.2f  ahead %.2f  of %.1f m2"%(k,r["left"],r["right"],r["down"],r["ahead"],a))
