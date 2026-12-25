"""Asks a Minecraft server the way the game does: the server list, a login, and a login of a player sent over from another address (intent 3).
Stops before the player enters the world.    python3 probe.py host port"""
import io, json, socket, struct, sys, time, uuid
host, port = sys.argv[1], int(sys.argv[2]); PROTO = 774
def var(n):
    o = b""
    while True:
        b = n & 127; n >>= 7; o += bytes([b | (128 if n else 0)])
        if not n: return o
def rvar(f):
    n = 0
    for i in range(5):
        c = f.read(1)
        if not c: raise EOFError("closed")
        n |= (c[0] & 127) << 7 * i
        if c[0] < 128: return n
    raise ValueError("varint")
def pk(i, b=b""): b = var(i) + b; return var(len(b)) + b
def rd(f):
    n = rvar(f); b = f.read(n)
    if len(b) < n: raise EOFError("closed")
    return io.BytesIO(b)
def hello(intent): h = host.encode(); return pk(0, var(PROTO) + var(len(h)) + h + struct.pack(">H", port) + var(intent))
def status():
    t = time.time()
    with socket.create_connection((host, port), 8) as s, s.makefile("rb") as f:
        s.settimeout(8); s.sendall(hello(1) + pk(0)); b = rd(f); rvar(b); j = json.loads(b.read(rvar(b)))
    return "answers in %d ms: %s, players %d of %d" % ((time.time() - t) * 1000, j["version"]["name"], j["players"]["online"], j["players"]["max"])
def login(intent):
    name = b"MonolithProbe"
    with socket.create_connection((host, port), 8) as s, s.makefile("rb") as f:
        s.settimeout(12); s.sendall(hello(intent)); s.sendall(pk(0, var(len(name)) + name + uuid.uuid3(uuid.NAMESPACE_DNS, "probe").bytes)); squeezed = False
        for _ in range(4):
            b = rd(f)
            if squeezed:
                import zlib
                n = rvar(b); b = io.BytesIO(zlib.decompress(b.read()) if n else b.read())
            i = rvar(b)
            if i == 3: squeezed = True; continue
            if i == 0: return "refused by the server itself: " + b.read(400).decode("utf-8", "replace")[:300]
            return {1: "asks for a Microsoft account", 2: "lets in", 4: "asks the mods"}.get(i, "packet %d" % i)
    return "?"
ok = True
order = (("login after a transfer", lambda: login(3)), ("login", lambda: login(2)), ("list", status), ("login after a transfer", lambda: login(3)), ("login", lambda: login(2)))
for what, f in order:
    time.sleep(20)          # not in a hurry: a shield may count the knocks
    r = None
    for i in range(1):
        try: r = f(); break
        except Exception as e: r = "NO: %s %s" % (type(e).__name__, e); time.sleep(3)
    ok &= not r.startswith("NO"); print("PROBE %-24s %s" % (what, r), flush=True)
sys.exit(not ok)
