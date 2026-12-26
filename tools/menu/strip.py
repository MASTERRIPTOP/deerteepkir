import sys; sys.path.insert(0,"/tmp/rt"); from scene import *
W,H,SPP,out=int(sys.argv[1]),int(sys.argv[2]),int(sys.argv[3]),sys.argv[4]; s=Scene(); s.view((0,2.0,13),(2.0,4.4,-14),46); r=np.random.default_rng(31)
s.slab((-200,-1,-460),(200,0,60),"asphalt",f=WET,skip=("n","s","w","e","b")); s.slab((-900,-2,-1500),(900,-.6,200),"grass",skip=("n","s","w","e","b"))
for z in range(-300,20,12): s.slab((-10.2,0,z),(-9.4,.012,z+6),"paint",skip=("b","n","s","w","e"))
for k in range(60): s.slab((-26.5,0,-300+k*5.4),(-26,.012,-300+k*5.4+5.4),"yellow",skip=("b","n","s","w","e"))
for z in range(-290,14,9):
    for x,c in((-24,(.25,.45,1.)),(-1.2 if z<-30 else 99,(.25,.45,1.))):
        if x<90: s.slab((x,0,z),(x+.3,.35,z+.3),"beam"); s.lamp((x,.36,z),(0,0,.3),(.3,0,0),c,60); s.slab((x+.02,.36,z+.02),(x+.28,.6,z+.28),s.tex(np.dstack([np.full((2,2,3),(120,170,255),np.uint8),np.full((2,2),255,np.uint8)])),e=9.)
def hall(x,z,w,d,h,open_=True,mat="iron"):
    s.slab((x,0,z),(x+1,h,z+d),mat); s.slab((x+w-1,0,z),(x+w,h,z+d),mat); s.slab((x,0,z),(x+w,h,z+1),mat); s.slab((x-.5,h,z-.5),(x+w+.5,h+1,z+d+.5),"beam"); s.slab((x,h-3,z+d-1),(x+w,h,z+d),mat); s.slab((x+1,.01,z+1),(x+w-1,.02,z+d-1),"slab",skip=("b",))
    for k in range(3): s.lamp((x+2+k*(w-6)/2,h-.1,z+d/2),(3,0,0),(0,0,2),(1.,.90,.74),34)
hall(16,-52,22,18,13); hall(41,-60,22,18,13); hall(16,-84,22,18,13)
for x,z in((36,-32),(-40,-60),(-40,-110),(12,-96)):                                          # masts with lamps
    s.slab((x,0,z),(x+1,19,z+1),"beam"); s.slab((x-1.5,19,z),(x+2.5,20,z+1),"beam"); s.lamp((x-1.4,18.97,z+.1),(3.8,0,0),(0,0,.8),(1.,.95,.86),70); s.slab((x-1.4,18.85,z+1),(x+2.4,19.7,z+1.05),"white",e=14.)
# the tower
s.slab((2.5,0,-104),(8.5,24,-98),"concrete"); s.slab((0.5,24,-106),(10.5,25,-96),"beam"); s.slab((1.2,25,-105.3),(9.8,28,-96.7),s.tex(np.dstack([np.full((4,4,3),(255,214,140),np.uint8),np.full((4,4),255,np.uint8)])),e=2.6)
for k in range(6): s.slab((1.1+k*1.7,25,-96.75),(1.4+k*1.7,28,-96.6),"beam")
s.slab((0.5,28,-106),(10.5,29,-96),"beam"); s.slab((5,29,-101.5),(5.4,35,-101),"beam"); s.slab((4.8,35,-101.7),(5.6,35.8,-100.9),s.tex(np.dstack([np.full((2,2,3),(255,60,40),np.uint8),np.full((2,2),255,np.uint8)])),e=16.)
s.machine("su57",(6.0,0,-6.0),yaw=180-26); s.machine("tu160",(-17,0,-66),yaw=180+38); s.machine("su35",(-14.5,0,-20),yaw=180+42); s.machine("an225",(-66,0,-190),yaw=180+52); s.machine("kaplya",(16.6,0,-21),yaw=180-64); s.machine("gripen",(27,0,-41),yaw=180-6)
for x,z,h in((13.4,-9,2),(14.4,-9,1),(13.4,-10,1),(33,-30,2),(34,-30,3)):
    for y in range(h): s.cube(x,y,z,"crate" if (x+y)%2>.9 else "planks")
s.clouds(y=100,seed=9,n=64)
s.render(out,W,H,SPP,sun=((-.62,.085,-1),(8.5,3.9,2.6),.014),sky=((1.05,.46,.42),(.17,.15,.34)),fog=(.0013,2,150,(.72,.33,.34)),wet=.52,expo=1.12)
