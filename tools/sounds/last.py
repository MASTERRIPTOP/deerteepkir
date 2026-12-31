from engines import *
from heavy import boom,dull,rubble,lay
R="sidekick/gun/rifle/"; G="sidekick/gun/shotgun/"
if __name__=="__main__":
    J={}
    # the edge of the wedge goes over: two blows, the nose's and the tail's, a tenth of a second apart
    b1=boom(1.6,[(R+"mosin-nagant-near-shot3.flac",.36,1.,0),(G+"nova-near-shot1.flac",.26,.8,.002)],(44,24,.18,1.2),.35,420,3.8,.0,.6,0,201,.35,28,(.05,.20,.2)); b2=boom(1.6,[(R+"mosin-nagant-near-shot1.flac",.33,1.,0),(G+"mossberg-near-shot1.flac",.25,.8,.002)],(40,22,.2,1.2),.35,420,3.8,.0,.6,0,202,.30,28,(.06,.22,.2))
    J["sonic_boom"]=end(punch(outdoors(lay(3.6,(b1,1.,0),(b2,.92,.105)),.5,.5,3.4,28,2600)[:int(4.6*SR)],1.5),4.6,.5)
    n=int(4.2*SR); t=np.arange(n)/SR; J["ear_ring"]=(.55*np.sin(2*np.pi*4710*t)+.30*np.sin(2*np.pi*6120*t)+.18*np.sin(2*np.pi*3390*t))*np.minimum(1,t/.05)*np.exp(-t/1.15)*.62*np.clip((4.2-t)/.6,0,1)
    for k,v in J.items(): put(k,v)
    sheet(list(J.items()),"/tmp/s_made6.jpg",4,300)
