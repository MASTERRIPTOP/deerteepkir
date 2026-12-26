import sys; sys.path.insert(0,"/tmp/rt"); from scene import *
W,H,SPP,out=int(sys.argv[1]),int(sys.argv[2]),int(sys.argv[3]),sys.argv[4]; s=Scene(); s.view((-1.2,1.75,11.5),(0.6,2.9,-14),46)
X,Z0,Z1,Y=15,-34,16,12
s.slab((-X,-1,Z0),(X,0,Z1),"apron",f=WET,skip=("n","s","w","e","b")); s.slab((-160,-1.02,-420),(160,-.02,Z0),"slab",f=WET,skip=("n","s","w","e","b")); s.slab((-500,-3,-900),(500,-1.1,200),"grass",skip=("n","s","w","e","b"))
s.slab((X,0,Z0),(X+1,Y,Z1),"iron"); s.slab((-X-1,0,Z0),(-X,Y,Z1),"iron"); s.slab((-X-1,Y,Z0),(X+1,Y+1,Z1),"beam"); s.slab((-X,0,Z1),(X,Y,Z1+1),"iron")
for sx,x0,x1 in((-1,-X,-10),(1,10,X)): s.slab((x0,0,Z0),(x1,Y,Z0+1),"iron")
s.slab((-10,9,Z0),(10,Y,Z0+1),"iron")
for z in range(Z0+4,Z1,6):
    for x in(-X,X-1): s.slab((x,0,z),(x+1,Y,z+1),"beam")
    s.slab((-X,Y-1,z),(X,Y,z+1),"beam")
for z in range(Z0+7,Z1,6):
    for x in(-9,0,9): s.lamp((x-1.5,Y-.02,z-.2),(3,0,0),(0,0,.9),(1.,.93,.82),13)
# things along the walls
r=np.random.default_rng(5)
for x,z,h in((12,-27,3),(13,-27,2),(13,-26,2),(12,-15,2),(13,-15,3),(13,-14,1),(-14,-24,3),(-13,-24,2),(-14,-23,1),(13,-3,2),(13,-2,1),(12,-2,1),(-14,4,2),(-14,5,3),(-13,5,1)):
    for y in range(h): s.cube(x,y,z,"crate" if (x+y)%3 else "planks")
s.machine("t14",(4.5,0,-.6),yaw=180-22)
s.machine("mi28",(-8.2,0,-14),yaw=180+24); s.machine("tigr",(10.6,0,-17),yaw=180-14); s.machine("su57",(-1.0,0,-50),yaw=180+10); s.machine("tu160",(34,0,-120),yaw=180-60); s.clouds(y=110,seed=7)
s.render(out,W,H,SPP,sun=((-.13,.12,-1),(15,8.2,3.9),.010),sky=((1.5,.78,.36),(.20,.25,.42)),fog=(.0016,2,110,(1.0,.52,.25)),wet=.47,expo=.9)
