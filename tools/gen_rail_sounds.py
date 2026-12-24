"""Rail gun of the Prigovor and the siren of the Ark, synthesised. Needs scipy and ffmpeg."""
import gen_raskol_sounds as G, numpy as np
from gen_raskol_sounds import T,f,sweep,save,SR
r=np.random.default_rng(57)
t=T(3.0); w=r.normal(size=t.size)
x=f(w,3000)*np.exp(-t*45)*2.4+sweep(t,5200,70,16)*np.exp(-t*7)*1.5+f(w,200,2600)*np.exp(-t*7)*1.5+f(w,hi=120)*np.exp(-t*2.4)*5+sweep(t,95,26,8)*np.exp(-t*3.6)*2.4+np.sin(2*np.pi*1840*t+6*np.sin(2*np.pi*31*t))*np.exp(-t*3.2)*.16
for d,g in((.27,.26),(.55,.17),(.95,.10)): n=int(d*SR); x[n:]+=f(x[:-n],hi=1100)*g
save("rail_shot",x)
t=T(1.5); u=t/1.4; p=2*np.pi*np.cumsum(120+1500*u**2.2)/SR; save("rail_charge",(np.sin(p)+.5*np.sin(2.01*p)+.3*np.sign(np.sin(.5*p)))*np.clip(u,0,1)**.8*(1+.35*np.sin(2*np.pi*(18+40*u)*t))+f(r.normal(size=t.size),3000)*u**3*.5,.8)
t=T(6.0); h=430+190*np.sin(2*np.pi*t/3.0-np.pi/2); p=2*np.pi*np.cumsum(h)/SR; x=np.tanh(1.6*(np.sin(p)+.45*np.sin(2*p)+.25*np.sin(3*p)))*np.clip(t/.6,0,1)
for d,g in((.31,.35),(.62,.2)): n=int(d*SR); x[n:]+=f(x[:-n],hi=1500)*g
save("siren",x,.85)
