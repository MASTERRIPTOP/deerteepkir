"""Tube mouths, launcher stowed: shared by the generators, the preview and (copied by hand) physics/Rig.java."""
CAPS={"pantsir":[(sg*(1.26+.235*i),3.98-.235*j,.78) for j in range(3) for sg in(-1,1) for i in range(2)],
      "tos":[((i-3.5)*.372,2.78-.372*j,-2.40) for j in range(3) for i in range(8)]}
CAPS["s400"]=[(sg*.54,3.22-1.06*j,-2.80) for j in range(2) for sg in(-1,1)]
CAPS["dome"]=[(-.56+.28*i,3.06-.28*j,.72) for j in range(4) for i in range(5)]
# twelve 300 mm tubes of the Smerch: four across, three high; four canisters of the Patriot
CAPS["smerch"]=[((i%4-1.5)*.40,2.86-.40*(i//4),-3.05) for i in range(12)]
CAPS["patriot"]=[((-.53,.53)[i%2],3.62-1.02*(i//2),-1.75) for i in range(4)]
CAPS["iskander"]=[(-.53,2.30,-2.10),(.53,2.30,-2.10)]
