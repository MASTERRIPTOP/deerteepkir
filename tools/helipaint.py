# -*- coding: utf-8 -*-
"""Paint of the newer helicopters: panel lines, camouflage and badges from jetlib on the shapes of helilib."""
from helilib import *
import helilib as L, jetlib as J
def mix(top,belly,R,seed=5,flat=None,tip=(196,164,52.),extra=None,**k):
    wave=waves(seed); q=J.painter(top,belly,flat=flat,**k); FL={**L.FLAT,**(flat or {})}
    def f(g,kd,X,Y,Z,ax,Ny,U,V,px):
        if kd in("top","belly","skin","nac","fin"): c=q(g,kd,X,Y,Z,ax,Ny,U,V,px)
        elif kd in("duct","fan","lip","metal","msl","bomb"): c=q(g,kd,X,Y,Z,ax,Ny,U,V,px)
        else: r=np.random.default_rng(int(abs(g["G"]).sum()*1000)%2**31); c=plain(kd,g,X,Y,Z,U,V,wave,r.normal(0,1,X.shape)[...,None],R,FL,tip)
        return extra(c,g,kd,X,Y,Z,ax,Ny,U,V,px) if extra else c
    return f
def ribs(p,B,S,kind="skin",den=1.1,c0="skin",c1="skin"): grid(p,[B.rib(s) for s in S],True,kind,den=den); caps(p,B.rib(S[0]),c0); caps(p,B.rib(S[-1]),c1,(0,0,1))
