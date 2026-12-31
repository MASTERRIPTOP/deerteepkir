"""The breech of a great gun as those hear it who sit beside it with the hatch shut: it falls open, the case drops out, the round goes in, the wedge shuts. python3 breech.py"""
from kit import *
lay=lambda L,*p: mix(*p,n=int(L*SR))
def one(p,k=1.,L=None,f=.05): x=src(p,k); x=x[:int(L*SR)] if L else x; return fade(norm(x,1.),0,min(f,len(x)/SR*.5))
cl=lambda n_,k=1.,L_=.5,f=.12: one("mechanical-sounds/%s.wav"%n_,k,L_,f)
M="100-cc0-metal-and-wood-sfx/*/"
def steel(x,wet=.34,L=.16):
    """a small room with steel walls answers"""
    n=int(L*SR); h=rng.normal(size=n)*np.exp(-np.arange(n)/(.045*SR)); h=bp(h,260,3000,2); h/=np.sqrt((h**2).sum()); y=fftconvolve(np.r_[x,np.zeros(n)],h)[:len(x)]; return x+y*wet*np.abs(x).max()/(np.abs(y).max()+1e-9)
if __name__=="__main__":
    J={}
    J["breech_open"]=end(punch(steel(lay(.95,(cl("lightclunk1",.55),.8,0),(one(M+"metal_open_01.ogg",.72,.9,.3),.55,.03),(thump(88,52,.07,L=.4,k=12),.55,.02))),1.6),.95,.2)
    J["breech_case"]=end(punch(steel(lay(1.1,(one(M+"metal_falling_02.ogg",.80,1.,.3),.9,0),(one(M+"metal_hit_02.ogg",.9,.4,.2),.30,.24))),1.5),1.1,.25)
    J["breech_ram"]=end(punch(steel(lay(1.0,(fade(norm(bp(noise(.42),260,2400,1)*env(int(.42*SR),.10,.30)),.02,.08),.26,0),(one(M+"metal_sheet_06.ogg",.55,.5,.2),.30,.02),(one("metal-impact-sounds/thud2.wav",.52,.6,.25),1.,.36),(thump(76,44,.09,L=.5,k=11),.7,.36))),1.7),1.0,.25)
    J["breech_shut"]=end(punch(steel(lay(1.05,(one("metal-impact-sounds/thud3.wav",.50,.7,.25),1.,0),(one(M+"metal_slam_01.ogg",.66,.8,.3),.55,.01),(thump(92,50,.08,L=.45,k=12),.6,0),(cl("clank1",.62,.7,.3),.42,.24))),1.7),1.05,.25)
    for k,y in J.items(): put(k,y); print(k,"%.2f s"%(len(y)/SR),"rms %.2f"%np.sqrt((y**2).mean()))
