"""An aero engine with pistons at a fast idle, two seconds that repeat without a seam: every frequency fits a whole number of times. Played faster it is at full power."""
from soundlib import *
L_=2.0; t=T(L_); r=np.random.default_rng(12); f0=11.0; y=np.zeros(len(t))
for k in range(1,150):                                     # half orders of the crank: the sixth and its multiples are the exhaust strokes
    q=k*f0; w=(1.0 if k%6==0 else .34 if k%3==0 else .16)/(1+(q/260)**1.5)*(q/(q+38)); ph=r.uniform(0,6.28); d=1+.18*np.sin(2*np.pi*.5*r.integers(1,5)*t+ph); y+=w*np.sin(2*np.pi*q*t+ph)*d
n=len(t); S=np.fft.rfft(r.normal(size=n)); F=np.fft.rfftfreq(n,1/SR); S*=np.exp(-((np.log2(np.maximum(F,1)/900))/1.3)**2); z=np.fft.irfft(S,n); z/=np.abs(z).max()
beat=.5+.5*np.abs(np.sin(np.pi*6*f0*t))**3; prop=.5+.5*np.sin(2*np.pi*44*t)
y=np.tanh(1.7*y/np.abs(y).max())+.42*z*beat+.20*z*prop+.25*np.sin(2*np.pi*44*t)
save("piston_engine",y,.85)
