"""The air raid siren: two tones a third apart, up and down once in eight seconds, so that it can be repeated without a seam."""
from soundlib import *
t=T(8.0); u=np.sin(np.pi*t/8.0)**.62; k=150+285*u; y=0
for m,a in ((1.,1.),(1.1892,.8)):
    p=2*np.pi*np.cumsum(k*m)/SR; y=y+a*(np.sin(p)+.55*np.sin(2*p+.4)+.34*np.sin(3*p)+.18*np.sin(5*p))
e=u**1.1*(.92+.08*np.sin(2*np.pi*6*t)); y=f(np.tanh(y*.8),140,3600)*e
d=int(.31*SR); z=y.copy(); z[d:]+=.30*y[:-d]; z[2*d:]+=.13*y[:-2*d]                     # houses answer
save("air_siren",z,.85)
