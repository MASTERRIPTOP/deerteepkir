#!/usr/bin/env python3
"""What a destroyed vehicle breaks into: which mesh parts fly off together, how big and how heavy they are.
Writes data/monolith_f35b/chunks.json, read by WreckEntity on both sides."""
import glob, json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fleet
R = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources')
M = R + '/assets/monolith_f35b/meshes/'

def bounds(key):
    L, g, out = open(M + key + '.obj').read().split('\n'), 'mesh', {}; v = [tuple(map(float, l.split()[1:4])) for l in L if l.startswith('v ')]
    for l in L:
        if l.startswith('g '): g = l[2:].strip()
        elif l.startswith('f '):
            b = out.setdefault(g, [1e9] * 3 + [-1e9] * 3)
            for t in l.split()[1:]:
                p = v[int(t.split('/')[0]) - 1]
                for i in range(3): b[i] = min(b[i], p[i]); b[i + 3] = max(b[i + 3], p[i])
    return {k: b for k, b in out.items() if not k.endswith('~')}                # not what is drawn from afar

TANK = {'t90m': 48, 'sprut': 18, 'fv4005': 50, 'raskol': 62, 'm2a3': 30, 'centurion': 95, 'jagdtiger': 75, 'prigovor': 56}
TANK.update({k: v['mass'] for k, v in fleet.K.items()}); TANK['btr4'] = 22
STAY = {'hull', 'road', 'roller', 'idler', 'sprocket', 'link', 'hullhatch', 'ramp', 'fort', 'beam', 'cutglow', 'bolt', 'charge', 'glow', 'empglow', 'cells', 'thigh', 'shin', 'foot', 'slamps', 'hlamps', 'wheel', 'rdoor_l', 'rdoor_r', 'spade'}
RIG = {'himars': 15, 'pantsir': 30, 'tos': 46, 's400': 44, 'gepard': 47.5, 'dome': 27, 'krasukha': 32, 'fuchs': 19, 'topol': 100, 'smerch': 43, 'iskander': 42, 'patriot': 38, 'klyatva': 56}
sys.argv, _v = ['x'], sys.argv
import h_rigs
sys.argv = _v
NEW = list(h_rigs.R_)
RIG.update({k: v[0]['mass'] / 1000 for k, v in h_rigs.R_.items()})
CAR = {'angel': 24, 'v9': 2.35, 'shakal': 2.05, 'shershen': 2.25}
import re
for a, m in re.findall(r'new Spec\("(\w+)"\)\.body\((\d+)', open(R + '/java/com/monolith/f35b/physics/Convoy.java'.replace('/java', '/../java')).read()): CAR[a] = int(m) / 1000
HELI = {'ka52': 9.8, 'mi24': 11.2, 'ah64': 8, 'rah66': 4.7, 'ec665': 6.1, 'grom': 9.4, 'mi26': 40}
import json, os
MORE = lambda f: json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), f)))
for a, m in re.findall(r'new HeliModel\.Spec\("(\w+)"\); k\.mass = (\d+)', open(R + '/../java/com/monolith/f35b/physics/HeliMore.java').read()): HELI[a] = int(m) / 1000
JET = {'f35b': 18, 'su57': 24, 'su47': 22, 'a10': 15, 'b2': 90, 'f22': 26, 'j20': 26, 'rafale': 13, 'typhoon': 14, 'su25': 13, 'tu160': 130, 'il76': 110, 'c17': 165, 'an124': 240, 'fantom': 22}
for a, m, f in re.findall(r'Airframe (\w+) = new Airframe\.Builder\("[^"]+"\)\.mass\((\d+), (\d+)\)', open(R + '/../java/com/monolith/f35b/physics/AirMore.java').read()): JET[a.lower()] = (int(m) + int(f) * .5) / 1000

out = {}
def chunk(key, b, name, parts, mass, n=1):
    parts = [p for p in parts if p in b]
    if not parts: return
    box = [min(b[p][i] for p in parts) for i in range(3)] + [max(b[p][i] for p in parts) for i in range(3, 6)]
    out.setdefault(key, {})[name] = dict(parts=parts, box=[round(x, 3) for x in box], mass=round(mass), n=n)

for k, t in TANK.items():
    b = bounds(k)
    if k not in ('jagdtiger', 'prigovor'): chunk(k, b, 'turret', [p for p in b if p not in STAY and '@' not in p], t * 230)
    chunk(k, b, 'road', ['road'], 170, 3); chunk(k, b, 'roller', ['roller'], 60, 2); chunk(k, b, 'shin', ['shin'], 1400, 3); chunk(k, b, 'thigh', ['thigh'], 1200, 2); chunk(k, b, 'wheel', ['wheel'], 110, 4); [chunk(k, b, d, [d], 120) for d in ('rdoor_l', 'rdoor_r')]; chunk(k, b, 'hullhatch', ['hullhatch'], 90)
for k, t in RIG.items():
    b = bounds(k)
    top = [p for p in ('table', 'pod', 'radar', 'cage', 'track', 'head', 'lid', 'tlamps', 'clamps') if p in b]
    if k in ('himars', 'pantsir', 'tos', 's400', 'gepard', 'dome', 'krasukha', 'smerch', 'iskander', 'patriot', 'klyatva', *NEW):
        if k in ('himars', 'pantsir', 'dome', 'krasukha', 's400'): top = [p for p in top if p != 'cage' or b[p][2] > 0]
        if k in ('s400', 'smerch', 'iskander', 'patriot'): top = ['pod', 'cage']
        chunk(k, b, 'table', top, t * 170)
    if k == 'topol': chunk(k, b, 'pod', ['pod', 'lid'], 16000)
    chunk(k, b, 'wheel', ['wheel'], 160, 3); chunk(k, b, 'road', ['road'], 160, 3)
    for d in ('door_l', 'door_r', 'door_fl', 'door_fr'): chunk(k, b, d, [d], 70)
for k, t in CAR.items():
    b = bounds(k)
    chunk(k, b, 'wheel', ['wheel'], 32 if t < 3 else 70 if t < 9 else 140, 4); chunk(k, b, 'gun', ['gun', 'mount', 'cap'] if k == 'shakal' else ['gun', 'mount'], 120)
    for d in ('door_fl', 'door_fr', 'door_rl', 'door_rr', 'tailgate', 'gate_l', 'gate_r', 'boot'): chunk(k, b, d, [d], 35)
    chunk(k, b, 'tool', ['tool', 'bucket', 'reel'], 240 + t * 40)
for k, t in HELI.items():
    b = bounds(k)
    chunk(k, b, 'blade', ['blade'], 70, 3); chunk(k, b, 'trotor', ['trotor'], 60)
    for d in ('stores_l', 'stores_r'): chunk(k, b, d, [d], 420)
    chunk(k, b, 'pusher', ['pusher'], 90); chunk(k, b, 'ramp', ['ramp'], 500)
    for d in ('door_l', 'door_r', 'cabup_l', 'cabup_r', 'canopy', 'gun', 'rudder', 'slide_l', 'slide_r'): chunk(k, b, d, [d], 60)
    for w in ('l', 'r'): chunk(k, b, 'gear_' + w, ['gear_' + w, 'wheel_' + w], 140)
for k, t in JET.items():
    b = bounds(k)
    for s in 'lr':
        chunk(k, b, 'wing_' + s, ['%s_%s' % (p, s) for p in ('wing', 'swing', 'flap', 'aileron', 'lef', 'levcon', 'spoil')], t * 55)
        chunk(k, b, 'canard_' + s, ['canard_' + s], 160)
        chunk(k, b, 'tail_' + s, ['%s_%s' % (p, s) for p in ('finbase', 'tail', 'rudder')], t * 14)
        chunk(k, b, 'stab_' + s, ['%s_%s' % (p, s) for p in ('stab', 'tailplane', 'elevator')], t * 16)
        chunk(k, b, 'engine_' + s, ['%s_%s' % (p, s) for p in ('engine', 'fan')], t * 45)
        chunk(k, b, 'nozzle_' + s, ['nozzle_' + s], t * 18)
        chunk(k, b, 'gear_' + s, ['gear_' + s, 'wheel_' + s], 300)
        if k == 'b2':
            for p in ('elevA', 'elevB', 'beaver', 'bayOut', 'mainDoor'): chunk(k, b, p + '_' + s, [p + '_' + s], 350)
    chunk(k, b, 'canopy', ['canopy'], 110); chunk(k, b, 'tail', ['tail', 'rudder'], t * 30)
    if k == 'f35b': chunk(k, b, 'nozzle', ['nozzle1', 'nozzle2', 'nozzle3'], 900)
p = R + '/data/monolith_f35b/chunks.json'
os.makedirs(os.path.dirname(p), exist_ok=True)
json.dump(out, open(p, 'w'), separators=(',', ':'))
for k, c in out.items(): print(k, {n: (x['mass'], [round(x['box'][i + 3] - x['box'][i], 1) for i in range(3)], x['n']) for n, x in c.items()})
