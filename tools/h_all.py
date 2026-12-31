"""Prints the ids of the second hundred by family: python3 h_all.py [tanks ifv guns rigs cars helis jets ships]"""
import sys,json,os
H=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,H); a=sys.argv[1:]; sys.argv=["x"]
import fleet,convoy,h_rigs
T="t72b3 t80bvm t64bv t62m t55a type74 is3 kv2 ft17 tiger1 panther pz4 maus sherman m60a3 chieftain k2 ariete obj279 t35 kv1 ferdinand isu152 strv103 leo2a4 abramsx".split(); I="bmp2 bmp3 bmd4m t15 cv90 puma marder warrior lynx btr82 stryker lav25 boxer rosomak kurganets derivatsia m113".split(); G="msta koalitsiya akatsiya gvozdika paladin k9".split()
R=list(h_rigs.R_); C=list(convoy.F)[15:]; X={}
for q in("helis","jets","ships"):
    p=os.path.join(H,"h_%s.json"%q); X[q]=json.load(open(p)) if os.path.exists(p) else []
D=dict(tanks=T,ifv=I,guns=G,rigs=R,cars=C,**X)
def ids(a=None): return [i for k in (a or D) for i in D[k]]
if __name__=="__main__": print(*ids(a))
