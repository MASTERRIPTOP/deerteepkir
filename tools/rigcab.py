"""The wide eight-wheeler of the S-400 as a donor: chassis and cab, straight from its generator."""
import os
def donor(g,cab=True,chassis=True):
    s=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),"gen_s400_mesh.py"),encoding="utf-8").read()
    a=s.index('B="body"'); b=s.index("# ----",a); c=s.index("# ----",b+60) if s.index("# ----",a)==b else b; d=s.index("equipment cabin"); d=s.rindex("# ----",0,d)
    if chassis: exec(s[a:b],g)
    if cab: exec(s[b:d],g)
