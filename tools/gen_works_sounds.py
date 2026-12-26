"""The wail of a patrol car (one swing in 3.2 s, so that it repeats without a seam) and the water of a fire engine."""
from soundlib import *
t=T(3.2); u=np.where(t<1.35,(t/1.35)**.8,1-((t-1.35)/1.85)**.9); k=610+760*u; p=2*np.pi*np.cumsum(k)/SR
y=np.sin(p)+.42*np.sin(2*p+.5)+.30*np.sin(3*p)+.12*np.sin(5*p); y=f(np.tanh(y*1.4),320,4200); d=int(.17*SR); z=y.copy(); z[d:]+=.22*y[:-d]
save("police_wail",z,.8)
n=T(.9); r=np.random.default_rng(4); w=r.normal(size=len(n)); a=f(w,350,2600)*.9+f(w,2600,7000)*.45; a*=(.85+.15*np.sin(2*np.pi*7*n))*np.minimum(1,np.minimum(n/.12,(.9-n)/.15)); save("water_jet",a,.6)
