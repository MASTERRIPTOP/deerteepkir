"""The assembly shop: arc welding with a servo and a wrench, and the signal that the order is ready."""
from soundlib import *
t=T(2.2); n=r.standard_normal(len(t))
arc=np.zeros(len(t))
for a,b in ((.05,.80),(1.05,1.95)):
    e=np.clip((t-a)*60,0,1)*np.clip((b-t)*40,0,1); crackle=(r.random(len(t))<.012)*r.standard_normal(len(t))*6
    arc+=e*(f(n,1800,9000)*(.45+.55*np.abs(np.sin(2*np.pi*50*t)))+f(crackle,900,7000)*1.6+.25*np.sign(np.sin(2*np.pi*100*t))*f(np.abs(n),None,400))
servo=.10*np.sin(2*np.pi*np.cumsum(420+260*np.sin(np.pi*np.clip((t-.80)/.25,0,1)))/SR)*np.clip((t-.78)*30,0,1)*np.clip((1.06-t)*30,0,1)
hum=.06*np.sin(2*np.pi*100*t)+.04*np.sin(2*np.pi*200*t)
clank=sum(np.where(t>q,np.exp(-(t-q)*16),0)*sum(np.sin(2*np.pi*k*(t-q)) for k in (1130,1790,2660)) for q in (.88,.97))*.10
save("factory_weld",(arc*.5+servo+hum+clank)*np.clip((2.2-t)*12,0,1)*np.clip(t*30,0,1),.7)
t=T(1.8); y=np.zeros(len(t))
for q,k in ((0,660),(.18,880),(.36,1320)): u=np.where(t>q,t-q,0); y+=np.where(t>q,np.exp(-u*4.2),0)*(np.sin(2*np.pi*k*u)+.4*np.sin(2*np.pi*k*2.01*u)+.15*np.sin(2*np.pi*k*3.02*u))
u=np.clip(t-.62,0,None); y+=np.where(t>.62,np.exp(-u*5),0)*f(r.standard_normal(len(t)),700,5000)*.7                     # the press lets its air out
save("factory_done",y,.8)
