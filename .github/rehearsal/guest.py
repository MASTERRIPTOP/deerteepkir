"""Заходит на указатель как игра: список серверов, вход, и куда его послали.    guest.py АДРЕС ПОРТ КУДА_ДОЛЖЕН ПОСЛАТЬ"""
import io, json, socket, struct, sys, uuid
host, port, want = sys.argv[1], int(sys.argv[2]), sys.argv[3]
def var(n):
    o = b""
    while True:
        b = n & 127; n >>= 7; o += bytes([b | (128 if n else 0)])
        if not n: return o
def rvar(f):
    n = 0
    for i in range(5):
        c = f.read(1); n |= (c[0] & 127) << 7 * i
        if c[0] < 128: return n
def pk(i, b=b""): b = var(i) + b; return var(len(b)) + b
def rd(f): return io.BytesIO(f.read(rvar(f)))
def hello(proto, intent): return pk(0, var(proto) + b"\x04host" + struct.pack(">H", port) + var(intent))
with socket.create_connection((host, port), 10) as s, s.makefile("rb") as f:
    s.sendall(hello(774, 1) + pk(0)); b = rd(f); rvar(b); j = json.loads(b.read(rvar(b))); s.sendall(pk(1, b"12345678")); b = rd(f); assert rvar(b) == 1 and b.read() == b"12345678"
    print("list:", j["version"], j["players"], str(j.get("description"))[:80]); assert j["players"]["max"] == 50, j
with socket.create_connection((host, port), 10) as s, s.makefile("rb") as f:
    u = uuid.uuid4().bytes; s.sendall(hello(774, 2) + pk(0, b"\x06Tester" + u)); b = rd(f); assert rvar(b) == 2 and b.read(16) == u; s.sendall(pk(3)); b = rd(f); assert rvar(b) == 11; h = b.read(rvar(b)).decode(); p = rvar(b)
    print("sent to", h, p); assert "%s:%d" % (h, p) == want, want
with socket.create_connection((host, port), 10) as s, s.makefile("rb") as f:
    s.sendall(hello(773, 2) + pk(0, b"\x06Tester" + u)); b = rd(f); assert rvar(b) == 0; t = json.loads(b.read(rvar(b)))["text"]; print("other version:", t); assert want.split(":")[0] in t
for junk in (b"\xfe\x01\xfa", b"GET / HTTP/1.1\r\n\r\n", b"\xff" * 64, b"\0" * 10):
    with socket.create_connection((host, port), 10) as s: s.sendall(junk)
with socket.create_connection((host, port), 10) as s, s.makefile("rb") as f: s.sendall(hello(774, 1) + pk(0)); b = rd(f); rvar(b); json.loads(b.read(rvar(b)))
print("MOVETEST ok   the old address shows the new server and sends the player there")
