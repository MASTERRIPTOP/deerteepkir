# -*- coding: utf-8 -*-
"""The cars for peace from the inside, one by one: what cloth, what wheel, what lies where. Parts come from carkit.py."""
from carkit import *
paints()
SAL = {}; gc = None                                     # gen_cabins puts itself here
def sal(f): SAL[f.__name__] = f; return f
PAL = dict(
    beige=dict(seat=("velb", "vinb"), dash="vinb", face="vins", low="vinb", trim="wood", door="vinb", insert="velb", cons="vinb", carpet="carpb", visor="leac", stitch="leac", ring="chrome", rim="leam", rim2="wood", light=True, pipe="vins"),
    black=dict(seat=("velg", "leam"), dash="leam", face="dark", low="dark", trim="greym", door="leam", insert="velg", cons="dark", carpet="carpd", visor="leac", stitch="strap", rim="leam"),
    red=dict(seat=("lear", "leab"), dash="leam", face="leam", low="dark", trim="carbon", door="leam", insert="lear", cons="leab", carpet="carpd", visor="dark", stitch="red", ring="chrome", rim="leab", rim2="leam", pipe="red", tag="yellow", belt="red"),
    tan=dict(seat=("leat", "leab"), dash="leab", face="leam", low="dark", trim="chrome", door="leab", insert="leat", cons="leab", carpet="carpd", visor="dark", stitch="leat", ring="chrome", rim="leam", pipe="leat", dice="white"),
    grey=dict(seat=("clotg", "leam"), dash="leam", face="dark", low="dark", trim="greym", door="greym", insert="clotg", cons="dark", carpet="ribb", visor="greym", stitch="strap", rim="leam"),
    army=dict(seat=("fabric", "leam"), dash="leam", face="dark", low="dark", trim="metal", door="olive", insert="fabric", cons="olive", carpet="ribb", visor="olive", stitch="strap", rim="leam", shelf="olive", hump="olive", grab="dark", crank=True, lid="olive"),
    desert=dict(seat=("tanseat", "leam"), dash="leam", face="dark", low="dark", trim="metal", door="sand", insert="tanseat", cons="sand", carpet="ribb", visor="sand", stitch="strap", rim="leam", shelf="sand", hump="sand", grab="dark", crank=True, lid="sand"),
    blue=dict(seat=("clotw", "vinb"), dash="leam", face="greym", low="dark", trim="metal", door="greym", insert="clotw", cons="dark", carpet="ribb", visor="greym", stitch="strap", rim="dark", light=True),
)
def start(key, W, fl, z0, z1, top, doors=(), keep=None, more=(), low=.34, dash=None, walls=()):
    """Empties the room: |x| < W, from the floor fl to top, z0..z1. more: further boxes. -> the cabin, its roof"""
    n = strip(key, [(-W - .05, fl - .26, z0 - 1.2, W + .05, top, z1)] + list(more), doors, keep, say=bool(os.environ.get("SAY")), slivers=[(-W, fl - .14, z0 - 1.2, W, fl + low, z1 + .9)], crumbs=[(-W - .02, dash[0] - .10, dash[1] - .32, W + .02, dash[0] + .085, dash[1] + .07)] if dash else (), walls=walls); m = sink(key, W, fl, z0, z1); c = Cabin(key); c.part("body"); print("   ", key, "old furniture out:", n, "pieces lowered:", m); return c, Roof(key)
def floor(c, pal, W, fl, z0, z1, toe=None, wide=.035):
    """Carpet from door to door, and up the wall before the feet."""
    c.quad("body", (-W - wide, fl + .004, z0), (W + wide, fl + .004, z0), (W + wide, fl + .004, z1), (-W - wide, fl + .004, z1), pal["carpet"], out=(0, 1, 0))
    if toe: c.quad("body", (-W, fl, z0 + .02), (W, fl, z0 + .02), (W * .95, toe, z0 + .03), (-W * .95, toe, z0 + .03), pal["carpet"], out=(0, 0, 1))
def close(c, key, E, rim, mates=(), things="civil", w=None, box=None, hang=()):
    """The driver's hands, those who ride with him, what lies on the dashboard; then the shade."""
    if things: gc.dashtop(c, key, V(*w), V(*E), things, own=True); print("   ", key, "things", c.things)
    crew(c, V(*E), "truck", ("swheel", rim(28)), ("swheel", rim(152))); [crew(c, V(*m), "truck") for m in mates]; c.finish(extra=gc.hull(key, box[0], box[1], hang) if box else None)
# ------------------------------------------------------------------ the saloon and its two brothers
def sedan(key, pal, kind="civ", lever="civ", hang="tag", cage=False, gauges="kmh", vents="box"):
    W = .80; fl = .27; p = "body"                                               # with a cage the wire between the rows stays
    c, rf = start(key, W, fl, -1.02, 1.40, 1.38, [("door_fl", .945), ("door_fr", .945), ("door_rl", .96), ("door_rr", .96)], lambda lo, hi: cage and (hi[0] - lo[0] < 1.4 and hi[1] - lo[1] > .6 and hi[2] - lo[2] < .05 or hi[0] - lo[0] > 1.2 and lo[2] > .42 and hi[2] < .46), dash=(.925, -.60))
    floor(c, pal, W, fl, -1.02, .98, .60)
    fr = board(c, .790, .925, -.60, -.37, pal, .30, .34, screen=True, vents=vents, gauges=gauges, key=key, fl=fl); r = helm(c, -.37, .895, -.395, .182, 24, kind, pal); pedals3(c, -.37, .405, -.845, kind); [mat_(c, s * .40, fl, -.80, -.22) for s in (-1, 1)]; [mat_(c, s * .40, fl, .42, .66, .22) for s in (-1, 1)]
    console(c, fl, .525, -.60, .40, pal, .095, lever, pick=len(key))
    for s in (-1, 1): bucket(c, s * .37, .42, .06, pal, fl, belt=(s * .715, .99, .40), posts="chrome")
    sofa(c, -.735, .735, .42, .84, pal, fl, .55, 5, heads=(-.36, .36), back=.195, deep=.52)
    for s, l in ((-1, "l"), (1, "r")):
        card(c, key, "door_f" + l, "door_" + l, -.60, .455, .30, lambda z: .948 + (z + .6) * .03, pal, drive=s < 0); card(c, key, "door_r" + l, "rdoor_" + l, .545, .985, .345, lambda z: .983, pal, speaker=False, pocket=False)
    mirror(c, 0, 1.300, -.035, pal, hang=hang, stem=.060, fwd=-.03)
    for s in (-1, 1): visor(c, rf, s * .33, -.060, 1.18, pal, .150, .060, .016); handle(c, rf, s, .20, 1.16, pal) if s > 0 else None; handle(c, rf, s, .84, 1.16, pal)
    dome(c, rf, 0, 1.20, .20); return c, rf, r, fr
@sal
def vega():
    c, rf, r, fr = sedan("vega", PAL["beige"], vents="box"); c.box("body", (.10, 1.013, 1.34), (.22, .008, .11), "plaid", bev=.004); c.box("body", (.12, 1.026, 1.345), (.20, .006, .095), "plaid", bev=.004); close(c, "vega", (-.37, 1.21, 0), r, [(.37, 1.21, 0)], "civil", (-.37, .895, -.40), ((-1.2, 0, -1.4), (1.2, 1.7, 2.0)))
def _taxi_meter(c, x, y, z): f = tilted((x, y, z), 6, -14); c.box("body", f.at(0, 0, -.020), (.072, .034, .020), "dark", f.R, .004); c.decal("body", f.sub(0, 0, .0012), .130, .054, "taxim", 1); c.cyl("body", f.at(0, -.034, -.020), f.at(0, -.060, -.020), .010, "dark", 8)
@sal
def taxi():
    pal = dict(PAL["black"], seat=("beads", "leam"), insert="velg"); c, rf, r, fr = sedan("taxi", pal, hang="tag"); _taxi_meter(c, .205, 1.000, -.690); g = tilted((.52, .842, -.578), 5); c.box("body", g.at(0, 0, -.002), (.050, .030, .003), "dark", g.R, .002); c.decal("body", g.sub(0, 0, .0022), .092, .052, "licen", 1)
    f = F((.37, .78, .395), (1, 0, 0), (0, .97, -.24)); c.decal("body", F(f.o + V(0, 0, .012), (1, 0, 0), (0, .97, .24)), .105, .138, "tarif", 1); close(c, "taxi", (-.37, 1.21, 0), r, [(.37, 1.21, 0)], "civil", (-.37, .895, -.40), ((-1.2, 0, -1.4), (1.2, 1.7, 2.0)))
@sal
def patrol():
    pal = dict(PAL["black"], seat=("clotg", "leam"), insert="leag"); c, rf, r, fr = sedan("patrol", pal, cage=True, hang=None); p = "body"
    # the siren's box and the computer of the watch beside the driver
    f = tilted((0, .583, -.395), 62); c.box(p, f.at(0, 0, -.030), (.100, .034, .030), "dark", f.R, .005); c.decal(p, f.sub(0, 0, .0014), .190, .060, "sirenp", 1); handset(c, p, (.118, .600, -.30), rot((0, 1, 0), 90))
    b = V(.175, .30, -.36); c.cyl(p, b, b + V(0, .44, -.02), .014, "metal", 10); M = rot((0, 1, 0), -24); o = b + V(.0, .455, -.01); c.box(p, o, (.150, .009, .105), "dark", M, .006); c.box(p, o + V(0, .0102, 0) + M @ V(0, 0, -.018), (.128, .0016, .055), "gripr", M, .001); g = F(o + M @ V(0, .096, -.118), M @ V(1, 0, 0), M @ V(0, .97, -.24)); c.box(p, g.at(0, 0, -.006), (.150, .098, .006), "dark", g.R, .005); c.decal(p, g.sub(0, 0, .0012), .276, .178, "laptop", 1)
    close(c, "patrol", (-.37, 1.21, 0), r, [(.37, 1.21, 0)], "army", (-.37, .895, -.40), ((-1.2, 0, -1.4), (1.2, 1.7, 2.0)))

# ------------------------------------------------------------------ fast ones
@sal
def vihr():
    key = "vihr"; pal = PAL["red"]; W = .82; fl = .17; bel = lambda z: .731 + (z + .6) * .075; p = "body"
    c, rf = start(key, W, fl, -1.0, .66, 1.19, [("door_fl", bel), ("door_fr", bel)], None, (), .41, (.730, -.50)); floor(c, pal, W, fl, -1.0, .60, .55)
    G = [[(x * (.80 - .20 * v), fl + (1.10 - fl) * v, .588 + .095 * v) for x in np.linspace(-1, 1, 7)] for v in np.linspace(0, 1, 6)]; c.grid(p, G, "leab", out=(0, 0, -1)); [c.tube("fine", [(x * (.80 - .20 * v), fl + (1.10 - fl) * v, .5855 + .095 * v) for v in np.linspace(.30, .96, 4)], .0016, "red", 4, 1) for x in np.linspace(-.8, .8, 9)]
    board(c, .80, .730, -.50, -.38, pal, .24, .27, vents="round", key=key, fl=fl, hoodw=.190); r = helm(c, -.38, .672, -.285, .165, 20, "sport", pal); pedals3(c, -.38, .300, -.790, "sport"); [mat_(c, s * .40, fl, -.72, -.16) for s in (-1, 1)]; console(c, fl, .405, -.50, .46, pal, .112, "auto", pick=5)
    for s, l in ((-1, "l"), (1, "r")): race(c, s * .38, .26, .10, pal, fl); card(c, key, "door_f" + l, "door_" + l, -.62, .49, .24, bel, pal, drive=s < 0, pocket=False); visor(c, rf, s * .31, -.010, 1.02, pal, .135, .048, .012, pocket=False)
    mirror(c, 0, 1.122, -.118, pal, hang=None, stem=.045, fwd=-.02, w=.110); dome(c, rf, 0, 1.05, .24, .040, .030); close(c, key, (-.38, 1.05, .04), r, [(.38, 1.05, .04)], "civil", (-.38, .672, -.285), ((-1.2, 0, -1.3), (1.2, 1.5, 1.0)))
@sal
def bizon():
    key = "bizon"; pal = dict(PAL["tan"], rim="wood", visor="leat"); W = .84; fl = .22; bel = lambda z: .881 + (z + .4) * .02; p = "body"
    c, rf = start(key, W, fl, -.90, 1.50, 1.30, [("door_fl", bel), ("door_fr", bel)], None, (), .38, (.895, -.38)); floor(c, pal, W, fl, -.90, 1.16, .60)
    board(c, .83, .895, -.38, -.40, pal, .24, .32, vents="round", key=key, fl=fl); r = helm(c, -.40, .800, -.120, .185, 24, "muscle", pal); pedals3(c, -.40, .350, -.620, "sport"); [mat_(c, s * .42, fl, -.58, -.04) for s in (-1, 1)]; [mat_(c, s * .42, fl, .58, .80, .22) for s in (-1, 1)]; console(c, fl, .465, -.38, .54, pal, .105, "ball", pick=3)
    for s, l in ((-1, "l"), (1, "r")): bucket(c, s * .40, .36, .22, pal, fl, .25, .58, belt=(s * .760, .96, .66)); card(c, key, "door_f" + l, "door_" + l, -.45, .60, .28, bel, pal, drive=s < 0, crank=True); visor(c, rf, s * .33, .125, 1.12, pal, .150, .055, .014); handle(c, rf, s, .84, 1.10, pal)
    sofa(c, -.68, .68, .40, 1.0, pal, fl, .48, 7, heads=(), back=.20, deep=.50); mirror(c, 0, 1.243, .085, dict(pal, dice="red"), hang="dice", stem=.050, fwd=-.02); dome(c, rf, 0, 1.15, .42); close(c, key, (-.40, 1.15, .16), r, [(.40, 1.15, .16)], "civil", (-.40, .800, -.120), ((-1.2, 0, -1.2), (1.2, 1.6, 2.0)))

# ------------------------------------------------------------------ tall ones
@sal
def taiga():
    key = "taiga"; pal = dict(PAL["grey"], trim="metal", knob="red"); W = .80; fl = .62; p = "body"
    c, rf = start(key, W, fl, -.86, 1.32, 1.84, [("door_fl", 1.158), ("door_fr", 1.158), ("door_rl", 1.158), ("door_rr", 1.158)], None, (), .28, (1.215, -.58)); floor(c, pal, W, fl, -.86, 1.20, .98)
    board(c, .79, 1.215, -.58, -.40, pal, .18, .36, flat=True, key=key, fl=fl); r = helm(c, -.40, 1.165, -.350, .188, 30, "civ", pal); pedals3(c, -.40, .76, -.775); [mat_(c, s * .42, fl, -.74, -.22) for s in (-1, 1)]; [mat_(c, s * .42, fl, .36, .62, .22) for s in (-1, 1)]; console(c, fl, .865, -.54, .36, pal, .098, "civ", pick=4); stickl(c, .052, .865, -.190, .10, "red")
    for s, l in ((-1, "l"), (1, "r")):
        bucket(c, s * .40, .82, .02, pal, fl, .245, .62, belt=(s * .735, 1.42, .47)); card(c, key, "door_f" + l, "door_" + l, -.58, .44, .58, 1.160, pal, drive=s < 0, crank=True); card(c, key, "door_r" + l, "rdoor_" + l, .55, 1.16, .64, 1.160, pal, speaker=False, pocket=False); visor(c, rf, s * .36, -.200, 1.62, pal, .165, .070, .016); handle(c, rf, s, .20, 1.60, pal); handle(c, rf, s, .88, 1.60, pal)
    g = .30; c.tube(p, [V(g - .09, 1.140, -.566), V(g - .09, 1.140, -.525), V(g + .26, 1.140, -.525), V(g + .26, 1.140, -.566)], .0105, "leam", 9, 3)             # before the passenger: something for both hands
    sofa(c, -.74, .74, .82, .84, pal, fl, .56, 12, heads=(-.38, .38)); mirror(c, 0, 1.775, -.300, pal, hang="tag", stem=.075, fwd=-.04); dome(c, rf, 0, 1.70, .20); close(c, key, (-.40, 1.61, -.04), r, [(.40, 1.61, -.04)], "army", (-.40, 1.165, -.350), ((-1.2, .2, -1.3), (1.2, 2.2, 2.2)))
def cabover(key, zs, zd, W, pal, z0, z1, kind="truck", rows=(), fl=1.02, sy=1.58, yd=1.600, zh=None, rh=.222, back=True, top=2.60, low=.42, deep=.20, dw=None, x=.62, gear=True, tilt=46, hy=-.035, screen=True, things="civil", walls=(), keep=None, more=(), hump=(.265, .33), lev=.30, air=True, sh=.68, sw=.25, lean=10, toe=None):
    """A cab over the engine: two seats on air, the hump between them, a shelf with the radio over the glass."""
    p = "body"; B = {d: span(key, d) for d in ("door_fl", "door_fr") if d in obj(key)}; bel = B["door_fl"][4] - .030 if B else 0; c, rf = start(key, W, fl, z0, z1, top, [(d, bel) for d in B] + [(d, bel) for d in ("door_rl", "door_rr") if d in obj(key)], keep, more, .30, (yd, zd), walls)
    floor(c, pal, W, fl, z0, z1, toe or yd - low + .10, .055); dw = dw or W - .06; zh = zh if zh is not None else zd + .18; fr = board(c, dw, yd, zd, -x, pal, deep, low, flat=True, key=key, fl=fl, screen=screen, hoodw=.215); r = helm(c, -x, yd + hy, zh, rh, tilt, kind, pal); pedals3(c, -x, fl + .145, zd - .165); [mat_(c, s * x, fl, zd - .10, zs - .33, .24) for s in (-1, 1)]
    hw, hh, z2 = hump[0], hump[1], zs + .30 if len(hump) < 3 else hump[2]; z3 = zd + .10; c.box(p, (0, fl + hh / 2, (z2 + z3) / 2), (hw, hh / 2, (z2 - z3) / 2), pal.get("hump", "carpd"), bev=.045); c.box(p, (0, fl + hh + .003, (z2 + z3) / 2 + .02), (hw - .030, .006, (z2 - z3) / 2 - .07), "gripr", bev=.004)
    if gear: stickl(c, -hw * .38, fl + hh + .008, z3 + .14, lev, "leam", lean=(-.02, .05), r=.0095, big=True); c.cyl(p, (.02, fl + hh + .015, z3 + .30), (-.0, fl + hh + .085, z3 + .14), .0135, "leam", 10, bev=.005); c.cyl(p, (.02, fl + hh + .015, z3 + .30), (.02, fl + hh + .015, z3 + .33), .012, "metal", 8)
    for s, l in ((-1, "l"), (1, "r")):
        bucket(c, s * x, sy, zs, pal, fl, sw, sh, lean, belt=(s * (W - .05), sy + sh - .06, zs + .42), air=air, arm=air)
        if "door_f" + l in B: a = B["door_f" + l]; card(c, key, "door_f" + l, "door_" + l, a[0] + .07, a[1] - .05, a[2] + .05, a[4] - .012, pal, drive=s < 0 and not pal.get("crank"), crank=pal.get("crank", False))
    return c, rf, r, fr, bel
def tin(c, rf, x0, x1, y, z, pal, d=.13, cb=True):
    """The shelf over the windscreen, right under the roof; y: a height to look up from."""
    p = "body"; m = (x0 + x1) / 2; w = (x1 - x0) / 2; t = [q for q in (rf.y(a, y, z + b) for a in np.linspace(x0, x1, 5) for b in (-d * .9, 0, d * .9)) if q is not None]; h = min(.090, max(.045, min(t) - y)) if t else .07; y = (min(t) if t else y + h) - h + .006; mat = pal.get("shelf", "dark")
    c.box(p, (m, y, z), (w, .007, d), mat, bev=.003); c.box(p, (m, y + .018, z + d - .005), (w, .016, .005), mat, bev=.002); [c.box(p, (x0 + (x1 - x0) * k / 3, y + h / 2, z), (.004, h / 2, d * .96), mat, bev=.002) for k in range(4)]; r_ = np.random.default_rng(len(c.key)); q = V(x0 + (x1 - x0) * .17, y + .007, z + .02)
    c.box(p, q + V(0, .014, 0), (.060, .014, .080), "leat", rot((0, 1, 0), 8), .003); c.cyl(p, V(m, y + .030, z + d * .5), V(m + .0, y + .030, z - d * .6), .024, "white", 10); cb and cbradio(c, x1 - .10, y - .034, z + d * .55, 0, -18)
@sal
def pozharka():
    pal = dict(PAL["black"], seat=("lear", "leam"), insert="lear", trim="chrome", carpet="ribb", face="dark"); key = "pozharka"; c, rf, r, fr, bel = cabover(key, -2.62, -3.18, 1.14, pal, -3.52, -1.14); p = "body"
    f = tilted((.34, 1.630, -3.235), 20, -12); c.box(p, f.at(0, 0, -.020), (.098, .032, .020), "dark", f.R, .004); c.decal(p, f.sub(0, 0, .0012), .186, .060, "sirenp", 1); handset(c, p, (.300, 1.480, -2.95), rot((0, 1, 0), 0))
    for s in (-1, 1): bucket(c, s * .62, 1.58, -1.70, pal, 1.02, .24, .60, 8, net=False); c.cyl(p, (s * .62, 2.02, -1.30), (s * .62, 2.02, -1.38), .012, "metal", 8); o = V(s * .30, 1.80, -1.36); c.pillow(p, o, (.125, .105, .145), "yellow", e=(.9, .9), n=16, m=9); c.box(p, o + V(0, -.045, 0), (.150, .008, .175), "yellow", bev=.006); c.box(p, o + V(0, -.010, -.128), (.085, .030, .020), "visor" if "visor" in UV else "black", bev=.006)          # the helmets of the crew
    extinguisher(c, p, (1.00, 1.04, -2.30), .42, .062); [visor(c, rf, s * .60, -3.00, 2.32, pal, .20, .075, .018) for s in (-1, 1)]; [handle(c, rf, s, z, 2.25, pal, .11) for s in (-1, 1) for z in (-2.55, -1.70)]; dome(c, rf, 0, 2.35, -2.50, .07, .04); tin(c, rf, -.36, .36, 2.40, -2.97, pal, .11)
    close(c, key, (-.62, 2.37, -2.68), r, [(.62, 2.37, -2.68)], "army", (-.62, 1.565, -3.00), ((-1.6, .6, -3.9), (1.6, 3.0, -.8)))
@sal
def kaplya():
    pal = dict(PAL["blue"], trim="metal", crank=True); key = "kaplya"; c, rf, r, fr, bel = cabover(key, -2.95, -3.40, 1.13, pal, -3.72, -2.06); p = "body"
    extinguisher(c, p, (1.00, 1.04, -2.62), .42, .062); [visor(c, rf, s * .60, -3.26, 2.32, pal, .20, .075, .018) for s in (-1, 1)]; [handle(c, rf, s, -2.85, 2.25, pal, .11) for s in (-1, 1)]; dome(c, rf, 0, 2.35, -2.80, .07, .04); tin(c, rf, -.36, .36, 2.40, -3.22, pal, .11); c.box(p, (0, 1.72, -2.075), (.95, .30, .010), "quilt", bev=.004)
    close(c, key, (-.62, 2.37, -3.01), r, [(.62, 2.37, -3.01)], "civil", (-.62, 1.565, -3.22), ((-1.6, .6, -4.2), (1.6, 3.0, -1.7)))
@sal
def zhuravl():
    pal = dict(PAL["grey"], trim="orange", crank=True, face="greym"); key = "zhuravl"; c, rf, r, fr, bel = cabover(key, -3.72, -4.18, 1.13, pal, -4.50, -2.80); p = "body"
    extinguisher(c, p, (1.00, 1.04, -3.38), .42, .062); [visor(c, rf, s * .60, -4.03, 2.32, pal, .20, .075, .018) for s in (-1, 1)]; [handle(c, rf, s, -3.62, 2.25, pal, .11) for s in (-1, 1)]; dome(c, rf, 0, 2.35, -3.56, .07, .04); tin(c, rf, -.36, .36, 2.40, -3.99, pal, .11); c.box(p, (0, 1.72, -2.815), (.95, .30, .010), "quilt", bev=.004)
    for s in (-1, 1): o = V(s * .52, 1.88, -2.99); c.pillow(p, o, (.125, .100, .145), "orange", e=(.9, .9), n=16, m=9); c.box(p, o + V(0, -.045, -.030), (.140, .006, .190), "orange", bev=.005)
    close(c, key, (-.62, 2.37, -3.78), r, [(.62, 2.37, -3.78)], "civil", (-.62, 1.565, -4.00), ((-1.6, .6, -5.0), (1.6, 3.0, -2.4)), ("crane", "boom", "arm0", "tele1", "tele2", "hook", "cable"))

@sal
def dalny():
    pal = dict(PAL["tan"], face="wood", trim="chrome", door="leab", insert="leat", hump="carpd", lid="wood", shelf="wood", visor="leat", dash="leam"); key = "dalny"; p = "body"
    c, rf, r, fr, bel = cabover(key, -4.0, -4.50, 1.04, pal, -4.74, -2.44, fl=1.18, sy=1.86, yd=2.150, zh=-4.285, rh=.232, top=2.90, low=.45, deep=.10, dw=1.0, x=.58, tilt=40, hy=-.088, walls=[(-1.2, 1.15, -3.47, 1.2, 3.1, -3.37)])
    [c.box(p, (s * 1.030, 1.90, -3.42), (.045, .72, .030), "leab", bev=.010) for s in (-1, 1)]; c.box(p, (0, 2.800, -3.42), (.90, .050, .030), "leab", bev=.010)
    # the bed behind: a base with a drawer, a mattress, a rug, a pillow; a curtain on either side, a lamp to read by
    c.box(p, (0, 1.50, -2.90), (1.03, .195, .44), "leam", bev=.012); [(c.box(p, (s * .50, 1.50, -3.345), (.43, .130, .006), "wood", bev=.005), c.box(p, (s * .50, 1.575, -3.355), (.075, .010, .008), "chrome", bev=.003)) for s in (-1, 1)]; c.pillow(p, (0, 1.765, -2.90), (1.02, .085, .43), "leac", e=(.18, .5), n=24, m=9); c.pillow(p, (.14, 1.800, -2.90), (.86, .066, .445), "plaid", e=(.16, .5), n=24, m=9); c.pillow(p, (-.78, 1.880, -2.90), (.215, .062, .300), "white", e=(.5, .6), n=18, m=9)
    for s in (-1, 1): curtain(c, s * 1.005, 1.60, 2.78, -3.46, -3.22, "clotw", s, 5)
    c.tube(p, [V(-.98, 2.42, -2.62), V(-.86, 2.50, -2.68), V(-.80, 2.43, -2.74)], .008, "dark", 7, 4); c.lathe(p, V(-.80, 2.44, -2.74), (.25, -1, -.2), [(0, .016), (.02, .030), (.055, .046), (.056, .040), (.030, .026)], "red", 14); g = F((1.030, 2.42, -2.90), (0, 0, 1), (0, 1, 0)); g = g if g.n[0] < 0 else F((1.030, 2.42, -2.90), (0, 0, -1), (0, 1, 0)); c.decal(p, g, .20, .15, "photo", 1)
    extinguisher(c, p, (.95, 1.20, -3.66), .42, .062); [visor(c, rf, s * .56, -4.30, 2.64, pal, .20, .075, .018) for s in (-1, 1)]; [handle(c, rf, s, -3.95, 2.52, pal, .11) for s in (-1, 1)]; dome(c, rf, 0, 2.66, -3.80, .07, .04); tin(c, rf, -.62, .62, 2.66, -4.30, pal, .12)
    close(c, key, (-.58, 2.65, -4.06), r, [(.58, 2.65, -4.06)], "civil", (-.58, 2.06, -4.30), ((-1.5, .7, -5.2), (1.5, 3.5, -2.2)))
@sal
def baton():
    pal = dict(PAL["blue"], rim="dark", crank=True, dash="greym", face="greym", lid="greym", trim="chrome"); key = "baton"; W = .88; fl = .68; p = "body"; B = {d: span(key, d) for d in ("door_fl", "door_fr")}; bel = B["door_fl"][4] - .028
    c, rf = start(key, W, fl, -1.96, -.40, 1.90, [(d, bel) for d in B], None, (), .32, (1.235, -1.66)); floor(c, pal, W, fl, -1.96, -.40, 1.05, .02)
    board(c, .84, 1.235, -1.66, -.44, pal, .16, .30, flat=True, key=key, fl=fl, screen=False, stack=True, vents=None, hoodw=.20); r = helm(c, -.44, 1.205, -1.505, .205, 46, "old", pal); pedals3(c, -.44, .82, -1.855); [mat_(c, s * .52, fl, -1.80, -1.40, .24) for s in (-1, 1)]
    c.box(p, (0, .87, -1.27), (.195, .185, .57), "greym", bev=.05); c.box(p, (0, 1.050, -1.24), (.180, .020, .50), "quilt", bev=.014); [c.box(p, (s * .197, .96, z), (.006, .028, .020), "metal", bev=.003) for s in (-1, 1) for z in (-1.60, -.95)]; stickl(c, .115, 1.045, -1.47, .26, "black", lean=(-.03, .06), r=.0085); stickl(c, -.115, 1.045, -1.40, .12, "red"); o = V(.02, 1.071, -1.10); c.cyl(p, o, o + V(0, .012, 0), .055, "metal", 16); c.cyl(p, o + V(-.012, .012, 0), o + V(-.012, .098, 0), .027, "lens" if 0 else "white", 12, .030); c.cyl(p, o + V(-.012, .0985, 0), o + V(-.012, .099, 0), .026, "leat", 12)
    for s, l in ((-1, "l"), (1, "r")): bucket(c, s * .44, .92, -1.18, pal, fl, .225, .54, 8, belt=(s * (W - .05), 1.50, -.72), net=True, posts="chrome"); a = B["door_f" + l]; card(c, key, "door_f" + l, "door_" + l, a[0] + .06, a[1] - .05, a[2] + .05, bel, pal, drive=False, crank=True, speaker=s > 0)
    [visor(c, rf, s * .42, -1.62, 1.74, pal, .18, .070, .016) for s in (-1, 1)]; mirror(c, 0, 1.800, -1.700, pal, hang="tag", stem=.060, fwd=-.04); dome(c, rf, 0, 1.80, -1.10, .05, .05); extinguisher(c, p, (.76, .70, -.62), .34, .055)
    for x0, x1 in ((-.72, -.48), (.48, .72)): curtain(c, -1.02 if 0 else -1.0, 0, 0, 0, 0) if 0 else None
    close(c, key, (-.44, 1.71, -1.24), r, [(.44, 1.71, -1.24)], "civil", (-.44, 1.205, -1.505), ((-1.4, .3, -2.4), (1.4, 2.4, .2)))
@sal
def ulitka():
    pal = dict(PAL["beige"], seat=("velr", "vinb"), insert="velr", rim2="leam", visor="leac"); key = "ulitka"; W = .96; fl = .62; p = "body"; B = {d: span(key, d) for d in ("door_fl", "door_fr")}; bel = B["door_fl"][4] - .028
    c, rf = start(key, W, fl, -2.70, -1.0, 2.12, [(d, bel) for d in B], None, (), .34, (1.300, -2.12)); floor(c, pal, W, fl, -2.70, -1.0, .98, .02)
    board(c, .91, 1.300, -2.12, -.50, pal, .24, .36, key=key, fl=fl); r = helm(c, -.50, 1.248, -1.905, .195, 34, "civ", pal); pedals3(c, -.50, .765, -2.34); [mat_(c, s * .52, fl, -2.28, -1.86) for s in (-1, 1)]; console(c, fl, .96, -2.08, -1.36, pal, .105, "civ", pick=6, rest=True)
    for s, l in ((-1, "l"), (1, "r")): bucket(c, s * .50, 1.0, -1.62, pal, fl, .25, .64, 12, belt=(s * (W - .06), 1.60, -1.16), arm=True); a = B["door_f" + l]; card(c, key, "door_f" + l, "door_" + l, a[0] + .06, a[1] - .05, a[2] + .05, bel, pal, drive=s < 0); visor(c, rf, s * .46, -1.755, 1.86, pal, .17, .060, .016)
    mirror(c, 0, 1.885, -1.845, pal, hang="tag", stem=.110, fwd=-.01); close(c, key, (-.50, 1.79, -1.68), r, [(.50, 1.79, -1.68)], "civil", (-.50, 1.248, -1.905), ((-1.5, .3, -3.1), (1.5, 2.6, -.6)))
@sal
def marshrut():
    pal = dict(PAL["beige"], seat=("velg", "vinb"), insert="velg", trim="chrome", face="leag", lid="leag", carpet="ribb"); key = "marshrut"; W = 1.19; fl = .72; p = "body"; yd, zd = 1.270, -4.62
    c, rf = start(key, W, fl, -4.80, -3.68, 2.60, [], lambda lo, hi: lo[0] > -.30 and lo[2] > -4.40, (), .30, (yd, zd)); c.quad(p, (-1.20, fl + .006, -4.80), (-.27, fl + .006, -4.80), (-.27, fl + .006, -3.68), (-1.20, fl + .006, -3.68), "ribb", out=(0, 1, 0))
    board(c, 1.11, yd, zd, -.74, pal, .16, .40, flat=True, key=key, fl=fl, hoodw=.215); r = helm(c, -.74, 1.238, -4.430, .232, 52, "truck", pal); pedals3(c, -.74, .865, -4.725); mat_(c, -.74, fl + .004, -4.64, -4.28, .25); bucket(c, -.74, 1.20, -4.15, pal, fl, .25, .68, 10, air=True, arm=True, net=False)
    # the till beside the driver: coins by size, the roll of tickets; the price list and the button for the doors
    c.box(p, (-.30, 1.02, -4.30), (.030, .30, .030), "metal", bev=.004); o = V(-.335, 1.335, -4.30); c.box(p, o, (.115, .018, .160), "greym", bev=.005); [c.cyl(p, o + V(-.070 + .047 * (k % 4), .018, -.11 + .060 * (k // 4)), o + V(-.070 + .047 * (k % 4), .022 + .006 * ((k * 7) % 4), -.11 + .060 * (k // 4)), .019, "metal" if k % 3 else "yellow", 10) for k in range(12)]; c.cyl(p, o + V(-.050, .060, .115), o + V(.050, .060, .115), .040, "white", 14); c.box(p, o + V(0, .030, .115), (.065, .014, .012), "dark", bev=.003)
    g = F((-.72, 1.42, -3.672), (-1, 0, 0), (0, 1, 0)); c.decal(p, g, .20, .26, "tarif", 1); f = tilted((-.16, 1.345, -4.66), 20); c.box(p, f.at(0, 0, -.014), (.060, .036, .014), "dark", f.R, .004); [c.cyl(p, f.at(-.030 + .030 * k, 0, 0), f.at(-.030 + .030 * k, 0, .008), .0105, m, 10) for k, m in enumerate(("red", "yellow", "turq"))]
    visor(c, rf, -.74, -4.46, 2.42, pal, .24, .085, .020); dome(c, rf, -.74, 2.50, -4.10, .06, .05); mirror(c, -.10, 2.36, -4.62, pal, yaw=-20, hang="tag", stem=.11, fwd=-.03, w=.20); extinguisher(c, p, (-1.06, .74, -3.86), .42, .060)
    close(c, key, (-.74, 1.99, -4.21), r, [], "civil", (-.74, 1.238, -4.430), ((-1.6, .3, -5.4), (1.6, 3.2, -3.2)))

# ------------------------------------------------------------------ a seat in the middle, glass all round
def operator(key, x, fl, sy, sz, W, z0, z1, top, pal, dash, wheel_, keep=None, more=(), desks=(), pedal=None, mat=None, kind="truck", eye=None, lw=.34):
    """dash: (half width, top, face, deep, low); wheel_: (y, z, r, tilt)."""
    p = "body"; n = strip(key, [(x - W, fl - .17, z0 - .3, x + W, top, z1)] + list(more), (), keep, say=bool(os.environ.get("SAY")), slivers=[(x - W, fl - .05, z0 - .3, x + W, fl + .55, z1)]); c = Cabin(key); c.part(p); rf = Roof(key); print("   ", key, "old furniture out:", n); c.quad(p, (-W, fl + .004, z0), (W, fl + .004, z0), (W, fl + .004, z1), (-W, fl + .004, z1), "ribb", out=(0, 1, 0))
    hw, yd, zd, deep, low = dash; board(c, hw, yd, zd, 0., pal, deep, low, flat=True, screen=False, stack=False, vents=None, glove=False, hoodw=min(.205, hw - .05), glass=zd - deep); c.box(p, (0, (fl + yd - low) / 2, zd - .12), (hw * .62, max(.02, (yd - low - fl) / 2), .070), pal.get("cons", "dark"), bev=.02); hy, hz, hr, ht = wheel_; r = helm(c, 0, hy, hz, hr, ht, kind, pal)
    mat_(c, 0, fl, zd + .02 if mat is None else mat[0], sz - .34 if mat is None else mat[1], .26 if mat is None or len(mat) < 3 else mat[2]); pedals3(c, 0, fl + .135, pedal if pedal is not None else zd - .02); bucket(c, 0, sy, sz, pal, fl, .25, .66, 8, air=True, arm=2, belt=None)
    for d in desks: desk(c, *d[0], pal=pal, **d[1])
    return c, rf, r
def leave(c, key, x, E, r, box, things=(), mates=()):
    """Everything moves to where the cab is; the hands on the wheel."""
    crew(c, V(0, E[1], E[2]), "truck", ("swheel", r(28)), ("swheel", r(152)))
    for m in mates: crew(c, V(m[0] - x, m[1], m[2]), "truck")
    for n, o, a, k in things: thing_(c, n, o, a, k)
    if x: shift(c, x)
    c.finish(extra=gc.hull(key, box[0], box[1], ("tool", "reel", "arm0", "arm1", "arm2")))
def thing_(c, n, o, a=0, k=0): gc.thing(c, "body", n, o, a, True, k)
@sal
def kovsh():
    pal = dict(PAL["black"], seat=("velg", "leam"), cons="greym", dash="leam", face="dark", trim="yellow"); key = "kovsh"; fl = 1.44; p = "body"
    c, rf, r = operator(key, 0, fl, 2.10, -.02, .70, -.70, 1.02, 3.22, pal, (.335, 2.235, -.430, .190, .34), (2.345, -.335, .190, 36), desks=[((1, .395, fl + .12, 2.215, -.30, .30), dict(w=.088, levers=3, names=("truck_ru", "lights_ru"))), ((-1, .395, fl + .12, 2.215, -.30, .24), dict(w=.080, joy=True, names=("elec_ru",)))], pedal=-.500)
    monitor(c, .50, 2.52, -.40, -32, .15, .11, "map", (.58, 2.22, -.36)); cbradio(c, -.30, 3.10, -.28, 12, -16); blind(c, 0, 3.17, -.52, .38, .12); dome(c, rf, 0, 3.0, .28, .07, .04); extinguisher(c, p, (-.56, fl + .01, .70), .36, .055); o = V(.50, fl, .78); c.cyl(p, o, o + V(0, .26, 0), .050, "olive", 14, bev=.006); c.cyl(p, o + V(0, .26, 0), o + V(0, .33, 0), .042, "metal", 14, bev=.006)
    leave(c, key, 0, (0, 2.89, -.08), r, ((-1.1, 1.0, -1.1), (1.1, 3.6, 1.3)), [("duck", V(.22, 2.247, -.53), 160, 0), ("phone", V(-.21, 2.247, -.52), -12, 1)])
@sal
def pahar():
    pal = dict(PAL["blue"], dash="leam", face="vinb", cons="vinb", trim="chrome", seat=("clotw", "vinb")); key = "pahar"; fl = 1.02; p = "body"
    c, rf, r = operator(key, 0, fl, 1.62, .82, .68, -.10, 1.76, 2.72, pal, (.295, 1.772, .240, .200, .34), (1.868, .385, .190, 40), desks=[((1, .385, fl + .10, 1.735, .46, 1.12), dict(w=.085, levers=4, names=("truck_ru",)))], pedal=.120, kind="old")
    c.pillow(p, (0, 1.60, 1.47), (.19, .045, .17), "clotw", e=(.5, .6)); c.pillow(p, (0, 1.80, 1.655), (.18, .135, .040), "clotw", e=(.5, .5)); c.cyl(p, (0, fl, 1.47), (0, 1.56, 1.47), .030, "metal", 10)
    f = tilted((-.36, 2.60, .30), -16, 10); c.box(p, f.at(0, 0, -.060), (.095, .032, .060), "dark", f.R, .005); c.decal(p, f.sub(0, 0, .0012), .186, .060, "cradio", 1); blind(c, 0, 2.66, .03, .34, .10, "clotw"); dome(c, rf, 0, 2.5, 1.05, .07, .04); extinguisher(c, p, (-.54, fl + .01, 1.50), .36, .055); o = V(.50, fl, 1.50); c.box(p, o + V(0, .13, 0), (.10, .13, .15), "red", bev=.01); c.cyl(p, o + V(0, .30, -.09), o + V(0, .30, .09), .010, "metal", 8)
    leave(c, key, 0, (0, 2.41, .76), r, ((-1.1, .6, -.5), (1.1, 3.1, 2.1)), [("dog", V(.20, 1.784, .135), 150, 0), ("tin", V(-.20, 1.784, .130), 0, 1)], [(0, 2.45, 1.36)])
@sal
def kolos():
    pal = dict(PAL["black"], seat=("velr", "leam"), cons="greym", dash="leam", face="dark", trim="yellow"); key = "kolos"; fl = 2.055; x = -.05; p = "body"
    c, rf, r = operator(key, x, fl, 2.62, -2.26, .84, -3.02, -1.66, 3.72, pal, (.285, 2.665, -2.690, .150, .36), (2.905, -2.655, .190, 34), desks=[((1, .430, fl + .10, 2.735, -2.56, -1.92), dict(w=.095, joy=True, names=("truck_ru", "lights_ru"))), ((-1, .400, fl + .10, 2.680, -2.42, -1.95), dict(w=.075, names=("elec_ru",)))], pedal=-2.790, mat=(-2.68, -2.56, .26))
    monitor(c, .56, 3.02, -2.66, -30, .17, .13, "map", (.60, 2.72, -2.50)); monitor(c, .60, 3.30, -2.62, -32, .15, .11, "cam", (.62, 3.10, -2.56)) if "cam" in str(UV.keys()) and 0 else None; cbradio(c, -.30, 3.64, -2.52, 12, -16); blind(c, 0, 3.71, -2.96, .50, .12); dome(c, rf, .05, 3.5, -2.10, .07, .04); extinguisher(c, p, (-.66, fl + .01, -1.84), .36, .055)
    o = V(.62, fl, -1.86); c.box(p, o + V(0, .14, 0), (.15, .14, .11), "turq", bev=.02); c.box(p, o + V(0, .29, 0), (.154, .012, .114), "white", bev=.008)                     # the cold box under the arm
    leave(c, key, x, (x, 3.43, -2.21), r, ((-1.3, 1.7, -3.5), (1.2, 4.1, -1.3)), [("cup", V(-.19, 2.677, -2.765), 0, 1), ("shades", V(.18, 2.677, -2.775), 170, 1)])
@sal
def granit():
    pal = dict(PAL["black"], seat=("clotg", "leam"), cons="greym", dash="leam", face="dark", trim="yellow"); key = "granit"; fl = 2.80; x = -1.10; p = "body"
    c, rf, r = operator(key, x, fl, 3.02, -2.55, .60, -3.62, -1.82, 4.30, pal, (.560, 3.395, -3.195, .380, .46), (3.372, -3.005, .210, 38), desks=[((1, .405, fl + .02, 3.140, -2.95, -2.28), dict(w=.090, levers=3, names=("truck_ru", "lights_ru")))], pedal=-3.380, mat=(-3.28, -2.90, .26))
    monitor(c, .36, 3.56, -3.26, -24, .17, .12, "map", (.36, 3.41, -3.30)); cbradio(c, .26, 4.25, -3.02, -10, -16); blind(c, 0, 4.24, -3.46, .44, .13); dome(c, rf, 0, 4.1, -2.45, .07, .04); extinguisher(c, p, (-.48, fl + .01, -2.02), .40, .060); o = V(.42, 3.42, -1.90); c.pillow(p, o, (.125, .100, .145), "orange", e=(.9, .9), n=16, m=9); c.box(p, o + V(0, -.045, -.030), (.140, .006, .190), "orange", bev=.005); c.cyl(p, o + V(0, -.02, .10), o + V(0, -.02, .16), .012, "metal", 8)
    leave(c, key, x, (x, 3.81, -2.61), r, ((-2.3, 2.3, -4.1), (.1, 4.8, -1.4)), [("mug", V(-.46, 3.407, -3.32), 30, 3), ("map", V(.14, 3.409, -3.42), 8, 0), ("dog", V(-.30, 3.407, -3.40), 200, 1)])

# ------------------------------------------------------------------ the army's
@sal
def tigr():
    pal = dict(PAL["army"]); key = "tigr"; p = "body"; c, rf, r, fr, bel = cabover(key, -.32, -.84, .99, pal, -1.12, 1.12, "army", fl=.76, sy=1.06, yd=1.455, zh=-.625, rh=.198, top=2.02, low=.38, deep=.16, dw=.97, x=.56, tilt=36, hy=-.05, hump=(.20, .36), lev=.24, air=False, sh=.62, sw=.245)
    stickl(c, .075, 1.125, -.52, .15, "red"); set_(c, .02, 1.125, -.145, 0, 8, ("radio_ru",), .21)
    for s, l in ((-1, "l"), (1, "r")): bucket(c, s * .56, 1.06, .62, pal, .76, .245, .60, 10, belt=(s * .94, 1.62, 1.04)); a = span(key, "door_r" + l); card(c, key, "door_r" + l, "rdoor_" + l, a[0] + .06, a[1] - .05, a[2] + .05, bel, pal, speaker=False, pocket=False, crank=True); visor(c, rf, s * .50, -.50, 1.86, pal, .19, .070, .018); handle(c, rf, s, -.15, 1.84, pal, .11); handle(c, rf, s, .70, 1.84, pal, .11)
    dome(c, rf, 0, 1.9, -.25, .07, .04); extinguisher(c, p, (.86, .78, .18), .36, .055); close(c, key, (-.56, 1.85, -.38), r, [(.56, 1.85, -.38)], "army", (-.56, 1.405, -.64), ((-1.5, .3, -1.6), (1.5, 2.5, 1.5)))
@sal
def humvee():
    pal = dict(PAL["desert"]); key = "humvee"; p = "body"; c, rf, r, fr, bel = cabover(key, -.18, -.70, .99, pal, -1.02, 1.24, "army", fl=.62, sy=.78, yd=1.245, zh=-.522, rh=.185, top=1.72, low=.30, deep=.14, dw=.97, x=.66, tilt=40, hy=-.05, hump=(.335, .47, 1.18), lev=.16, air=False, sh=.56, sw=.225, screen=False, toe=.95)
    set_(c, .02, 1.095, -.14, 0, 8, ("radio_en",), .25); stickl(c, .13, 1.098, -.44, .11, "red"); c.box(p, (.0, 1.15, .72), (.22, .055, .17), "olive", bev=.012); [c.box(p, (s * .12, 1.15, .548), (.020, .028, .006), "metal", bev=.002) for s in (-1, 1)]
    for s, l in ((-1, "l"), (1, "r")): bucket(c, s * .66, .78, .78, pal, .62, .225, .54, 10, belt=(s * .94, 1.30, 1.18)); a = span(key, "door_r" + l); card(c, key, "door_r" + l, "rdoor_" + l, a[0] + .06, a[1] - .05, a[2] + .05, bel, pal, speaker=False, pocket=False, crank=True); visor(c, rf, s * .62, -.50, 1.60, pal, .19, .065, .016)
    dome(c, rf, 0, 1.6, -.15, .07, .04); close(c, key, (-.66, 1.57, -.24), r, [(.66, 1.57, -.24)], "army", (-.66, 1.195, -.54), ((-1.5, .2, -1.5), (1.5, 2.2, 1.6)))
@sal
def tayfun():
    pal = dict(PAL["army"]); key = "tayfun"; p = "body"; c, rf, r, fr, bel = cabover(key, -2.72, -3.36, 1.13, pal, -3.94, -1.88, "army", fl=1.28, sy=1.82, yd=2.130, zh=-3.105, rh=.222, top=2.88, low=.50, deep=.26, dw=1.07, x=.64, tilt=42, hy=-.08, hump=(.255, .40), lev=.28)
    set_(c, .0, 1.695, -2.56, 0, 6, ("radio_ru", "cb_ru"), .24); stickl(c, .10, 1.69, -3.05, .14, "red"); extinguisher(c, p, (1.00, 1.30, -2.28), .42, .062)
    for s in (-1, 1): visor(c, rf, s * .60, -3.06, 2.66, pal, .22, .080, .018); handle(c, rf, s, -2.60, 2.60, pal, .12)
    dome(c, rf, 0, 2.7, -2.60, .07, .04); close(c, key, (-.64, 2.61, -2.78), r, [(.64, 2.61, -2.78)], "army", (-.64, 2.05, -3.12), ((-1.6, .8, -4.5), (1.6, 3.3, -1.5)))
@sal
def maxxpro():
    pal = dict(PAL["desert"]); key = "maxxpro"; p = "body"; c, rf, r, fr, bel = cabover(key, -.72, -1.24, 1.03, pal, -1.34, .34, "army", fl=1.46, sy=1.92, yd=2.150, zh=-1.00, rh=.222, top=2.94, low=.46, deep=.07, dw=1.01, x=.60, tilt=40, hy=-.06, hump=(.225, .36), lev=.22)
    set_(c, .0, 1.835, -.52, 0, 6, ("radio_en", "cb_en") if "cb_en" in UV else ("radio_ru",), .22); stickl(c, .09, 1.83, -.92, .13, "red"); extinguisher(c, p, (.90, 1.48, -.20), .42, .062)
    for s in (-1, 1): visor(c, rf, s * .56, -.98, 2.74, pal, .21, .075, .018); handle(c, rf, s, -.60, 2.66, pal, .12)
    dome(c, rf, 0, 2.8, -.55, .07, .04); close(c, key, (-.60, 2.71, -.78), r, [(.60, 2.71, -.78)], "army", (-.60, 2.09, -1.02), ((-1.5, 1.0, -1.8), (1.5, 3.4, .8)))
@sal
def brdm2():
    pal = dict(PAL["army"], face="oliver", lid="olive"); key = "brdm2"; W = .93; fl = .70; p = "body"; yd, zd = 1.500, -1.62
    c, rf = start(key, W, fl, -1.75, 1.05, 1.95, [], None, (), .30, (yd, zd)); c.quad(p, (-W, fl + .004, -1.72), (W, fl + .004, -1.72), (W, fl + .004, 1.05), (-W, fl + .004, 1.05), "ribb", out=(0, 1, 0))
    board(c, .85, yd, zd, -.40, pal, .10, .40, flat=True, key=key, screen=False, glove=False, vents=None, stack=False); r = helm(c, -.40, 1.50, -1.402, .190, 40, "army", pal); pedals3(c, -.40, .87, -1.705); c.panel(p, tilted((.30, 1.41, -1.598), 4), .24, "elec_ru", .17); c.panel(p, tilted((.05, 1.41, -1.598), 4), .20, "truck_ru", .075); c.panel(p, tilted((.60, 1.41, -1.598), 4), .20, "lights_ru", .15)
    for s in (-1, 1): bucket(c, s * .40, 1.24, -1.12, pal, fl, .215, .54, 8, head=False, net=False); bucket(c, s * .40, .90, .55, pal, fl, .19, .38, 6, head=False, net=False)
    c.box(p, (0, .90, -1.10), (.105, .20, .34), "olive", bev=.02); stickl(c, -.045, 1.105, -1.34, .24, "black"); stickl(c, .045, 1.105, -1.34, .20, "red"); stickl(c, .0, 1.105, -1.18, .13, "yellow"); set_(c, .74, 1.02, -.62, -90 if 0 else -62, 0, ("radio_ru", "cb_ru"), .22); extinguisher(c, p, (-.78, .72, -.55), .36, .055); dome(c, rf, 0, 1.8, -.95, .06, .035)
    zb = 1.055; Y = (fl + .003, .87, 1.03, 1.18, 1.34, 1.49, 1.64, 1.80, 1.893); X = (.896, 1.006, 1.056, 1.116, 1.156, 1.066, .996, .926, .876)                          # the wall before the engine: one looked at the axle and at the back of the hull
    for y0, y1, x0, x1 in zip(Y, Y[1:], X, X[1:]): c.quad(p, (-x1, y1, zb), (x1, y1, zb), (x0, y0, zb), (-x0, y0, zb), "oliver" if y0 > 1.0 else "greym", out=(0, 0, -1))
    b = lambda x, y, o=.0: tilted((x, y, zb - o), 0, 180); [c.box(p, (x, 1.37, zb - .012), (.014, .50, .012), "greym", bev=.003) for x in (-.44, .44)]; c.box(p, (0, 1.012, zb - .010), (.99, .016, .012), "greym", bev=.003)
    c.box(p, (0, 1.33, zb - .012), (.34, .235, .012), "olive", bev=.008); vent(c, p, b(0, 1.44, .030), .25, .075); c.decal(p, b(0, 1.235, .0255), .30, .075, "hazard"); [c.box(p, (s * .285, 1.235, zb - .034), (.012, .045, .012), "metal", bev=.004) for s in (-1, 1)]; c.panel(p, b(.66, 1.47, .004), .24, "fuel_ru"); c.decal(p, b(-.68, 1.42, .004), .30, .22, "map")
    for s in (-1, 1): c.box(p, (s * .70, .715 + .205, zb - .085), (.155, .200, .070), "oliver", bev=.014); c.box(p, (s * .70, 1.135, zb - .085), (.070, .012, .012), "metal", bev=.003); c.box(p, (s * .70, .92, zb - .158), (.157, .014, .004), "strap", bev=.001)
    g = F(V(-.952, 1.743, -1.255), V(.132, 0, -.991), V(.43, .90, .06)); c.box(p, g.at(0, 0, .010), (.158, .090, .012), "olive", g.R, .005); c.decal(p, g.sub(0, 0, .0232), .29, .155, "map")
    close(c, key, (-.40, 1.71, -1.18), r, [(.40, 1.71, -1.18)], "army", (-.40, 1.50, -1.42), ((-1.4, .3, -2.3), (1.4, 2.3, 1.5)))
@sal
def lyagushka():
    pal = dict(PAL["army"], dash="oliver", face="oliver", lid="oliver", seat=("clotg", "leam"), trim="chrome", rim="leac"); key = "lyagushka"; W = .60; fl = .475; p = "body"; yd, zd = .985, -.48
    c, rf = start(key, W, fl, -.60, 1.10, 1.35, [], lambda lo, hi: hi[0] - lo[0] > 1.05 and hi[2] - lo[2] > 1.2 or hi[1] < .48, (), .20, (yd, zd)); [mat_(c, s * .30, fl, -.44, -.16, .19) for s in (-1, 1)]
    board(c, .575, yd, zd, -.34, pal, .10, .26, flat=True, screen=False, stack=False, vents=None, glove=False, glass=zd - .17, hoodw=.19); r = helm(c, -.34, .983, -.290, .175, 34, "old", pal); pedals3(c, -.34, .57, -.505); c.decal(p, tilted((.22, .905, -.462), 5), .18, .050, "cradio", 1); c.tube(p, [V(.10, .955, -.462), V(.10, .955, -.425), V(.47, .955, -.425), V(.47, .955, -.462)], .0095, "chrome", 8, 3); stickl(c, .02, fl, -.10, .25, "black", lean=(.0, -.04)); stickl(c, .02, fl, .02, .16, "red")
    for s in (-1, 1): bucket(c, s * .34, .62, .02, pal, fl, .205, .44, 14, head=False, net=True)
    sofa(c, -.54, .54, .62, .78, pal, fl, .40, 14, heads=(), arm=False, base=True, back=.19, deep=.46)
    close(c, key, (-.34, 1.41, -.04), r, [(.34, 1.41, -.04)], "army", (-.34, .98, -.30), ((-1.1, .1, -1.2), (1.1, 1.9, 1.5)))
