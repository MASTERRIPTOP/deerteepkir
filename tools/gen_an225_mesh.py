# -*- coding: utf-8 -*-
"""MONOLITH An-225 "Mriya" in full size: 84 long, 88.4 across, 18.1 high. Made like the real one: the An-124 with plugs in the hull in front of and
behind the wing, a new middle of the wing with two more engines, fourteen axles and two fins. The source of the Ruslan is rebuilt here."""
import os,re
src=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),"gen_an124_mesh.py"),encoding="utf-8").read()
def ch(a,b,n=1):
    global src
    assert src.count(a)>=1,a; src=src.replace(a,b) if n==0 else src.replace(a,b,n)
def cut(a,b,new=""):
    global src
    i=src.index(a); j=src.index(b,i); src=src[:i]+new+src[j:]
D=14.5
def shift(m,lim):                                   # stations behind the wing move back
    return re.sub(r"\((\d+\.?\d*),",lambda q:"(%g,"%(float(q[1])+(D if float(q[1])>=lim else 0)),m)
for n,lim in (("W_=",44),("T_=",44),("B_=",43)):
    i=src.index("\n"+n)+1; j=src.index("\n",i); src=src[:i]+shift(src[i:j],lim)+src[j:]
ch("S0=33.0","S0=40.5"); ch("8.6,46.0","8.6,51.6"); ch("(s-44)/12","(s-58.5)/12"); ch("(s-44)/14","(s-58.5)/14")
cut("SS=[NOSE,","# ---------------------------------------------------------------- the hold",'''SS=[NOSE,9.2,10,12,14,17,20,24,28,32,36,40,44,48,52,55,57.5,60,62.5,65,68,71,74,76.5,78.5,80,81.2,81.9]
ring("body",SS,den=1.0); caps("body",[pt(81.9,a) for a in np.linspace(0,2*math.pi,25)[:-1]],"dark",(0,0,1))
''')
ch("for s,o in ((NOSE,-1),(HOLD1,1)):","for s,o in ((NOSE,-1),):"); ch("np.arange(10,46,3.1)","np.arange(10,51,3.1)"); ch("np.arange(10,45.5,2.4)","np.arange(10,51,2.4)"); ch("for s in (14,40)]","for s in (14,48)]",0); ch("for s in (15,31):","for s in (13,24,36,47):")
cut('part("rampr"',"# ----",'part("body"); quad("body",Pt(-HW,FL_Y,HOLD1),Pt(HW,FL_Y,HOLD1),Pt(HW,CEIL,HOLD1),Pt(-HW,CEIL,HOLD1),"inner",(0,0,-1))\n')
ch("[(0,20.6),(3.6,22.6),(14,29.4),(26,37.3),(36.6,44.4)]","[(0,28.1),(3.6,30.1),(11.2,35.0),(21.6,41.8),(33.6,49.7),(44.2,56.8)]"); ch("[(0,15.4),(3.6,13.9),(14,9.0),(26,6.3),(36.6,3.7)]","[(0,16.8),(3.6,15.6),(11.2,13.6),(21.6,9.0),(33.6,6.3),(44.2,3.7)]")
ch("9.18-.052*x-.0003*x*x","9.18-.040*x-.0003*x*x"); ch("1.68-.036*(x-2)","1.68-.030*(x-2)"); ch("30,33,35.6,36.6]","30,33,36,39,41.5,43.3,44.2]")
ch("(21.5,24,28,32,36.5)","(29,32,36,41,45.5)"); ch('((4.3,13.2,"flap1_"),(13.5,23.4,"flap2_"),(23.8,33.6,"ail_"))','((4.3,17,"flap1_"),(17.3,30,"flap2_"),(30.4,41,"ail_"))'); ch("[33.8,35.0,36.6]","[41.2,42.6,44.2]"); ch("[13.24,13.46]","[17.04,17.26]"); ch("[23.45,23.75]","[30.05,30.35]"); ch("for x in (6.5,10.5,16,20.5)","for x in (6.5,10.5,16,20.5,25,28.4)")
ch("(sg*36.68,WY(36.6),46.0)","(sg*44.28,WY(44.2),58.4)"); ch("((5,8.6),(8.8,12.8),(14,18.4),(18.6,23))","((5,9),(9.4,14),(18,22),(22.4,27))")
ch("((-1,21.6),(-1,12.4),(1,12.4),(1,21.6))","((-1,29),(-1,20.8),(-1,12.4),(1,12.4),(1,20.8),(1,29))")
ch("le=lambda x:56.6+.70*(x-1); ch=lambda x:7.9-.40*(x-1)","le=lambda x:69.6+.30*(x-1); ch=lambda x:8.4-.13*(x-1)"); ch("[.6,3,6,9,11.7]","[.6,4,8,12,16.3]"); ch("q(11.6,.70,0)","q(16.1,.70,0)"); ch("[2.4,5,8,11.6]","[2.4,7,12,16.1]"); ch(".90-.05*x",".90-.025*x")
cut("FI=[","def fin(",'FI=[(5.7,73.0,79.4,.55),(8.9,71.4,80.4,.85),(13.0,74.4,81.2,.62),(18.1,78.0,83.2,.36)]; XF=0\n'); ch("Pt(u*t*foil","Pt(XF+u*t*foil",0)
cut('fin("body",0,.70,FI)',"# ----",'''for XF,d in ((-16.3,"l"),(16.3,"r")):
    part("body"); fin("body",0,.70,FI); q=lambda r:V3(Pt(XF,r[0],r[1]+(r[2]-r[1])*.70)); a,b=q(FI[0]),q(FI[-1]); part("rudder_"+d,tuple((a+b)/2),tuple(b-a)); fin("rudder_"+d,.7015,1.0,FI)
part("body")
''')
ch("ss=[27.5,28.6,30.5,33,37,41,43.5,45.2]","ss=[30.4,31.6,33.6,36.5,43,48,50.8,52.8]"); ch("for i in range(5):","for i in range(7):"); ch("s=30.6+2.75*i-.6","s=33.5+2.75*i"); ch("36.2","42",0); ch("(.80,.02,6.6)","(.80,.02,9.4)"); ch("(.85,.08,6.7)","(.85,.08,9.5)")
ch("for s in (13,17,40)]","for s in (13,17,52)]")
ch('label("Ан-124 Руслан")','label("Ан-225 Мрия")'); ch('label("МА-124")','label("МА-225")'); ch("[0,8,46,60],[4.05,3.95,3.95,8.2]","[0,8,60,74.5],[4.05,3.95,3.95,8.2]"); ch("(Z<62)","(Z<76)"); ch("np.arange(2.4,66,2.05)","np.arange(2.4,80,2.05)")
ch("(sd*(Z-49.0)+2.2)/4.4","(sd*(Z-61.0)+2.2)/4.4"); ch("(Z>46.6)&(Z<51.4)","(Z>58.6)&(Z<63.4)"); ch("np.arange(23.5,45,1.9)","np.arange(23.5,58,1.9)"); ch("(47.2,5.2,7.0)","(57.2,5.2,7.0)")
ch("np.arange(4,37,2.3)","np.arange(4,44,2.3)"); ch("[3.6,14,26,36.6],[22.6,29.4,37.3,44.4]","[3.6,11.2,21.6,33.6,44.2],[30.1,35,41.8,49.7,56.8]"); ch("[3.6,14,26,36.6],[13.9,9,6.3,3.7]","[3.6,11.2,21.6,33.6,44.2],[15.6,13.6,9,6.3,3.7]"); ch("(Z<48)","(Z<60)")
ch("Z-64.4,Y-16.2,ax_<2","Z-79.4,Y-14.6,ax_>14"); ch('pt_=="rudder"','pt_.startswith("rudder")'); ch('M.finish("an124",painter,96)','M.finish("an225",painter,96)')
exec(compile(src,"gen_an225_mesh.py","exec"))
