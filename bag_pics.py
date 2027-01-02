"""
bag_pics.py: рисует инвентарь игрока картинкой. Ничего, кроме самого питона, не нужно: PNG читает и пишет сам.

Значки вещей мода лежат рядом, в give_data/icons.bin: их делает сборка мода. Значки и русские названия вещей самой игры бот берёт один раз
прямо у Mojang, с тех же адресов, что и лаунчер (так делают и карты для серверов), и хранит у себя в give_data/mc_icons.bin. Не вышло скачать:
вместо значка будет название.
    python3 bag_pics.py fetch [версия игры]      скачать значки и названия игры
"""
import json
import os
import re
import struct
import sys
import tempfile
import urllib.request
import zipfile
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
DATA = os.path.join(HERE, "give_data")
GAME = "1.21.11"
S = 72                                                   # сторона значка
MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
ASSETS = "https://resources.download.minecraft.net/"


# ---------------------------------------------------------------- PNG

def png_read(b):
    """(ширина, высота, RGBA)."""
    if b[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError("не PNG")
    at, idat, pal, trns = 8, [], None, None
    while at < len(b):
        n, t = struct.unpack(">I4s", b[at:at + 8]); d = b[at + 8:at + 8 + n]; at += 12 + n
        if t == b"IHDR":
            w, h, deep, kind, _, _, lace = struct.unpack(">IIBBBBB", d)
        elif t == b"PLTE":
            pal = d
        elif t == b"tRNS":
            trns = d
        elif t == b"IDAT":
            idat.append(d)
    if lace:
        raise ValueError("чересстрочный")
    ch = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[kind]; bpp = max(1, ch * deep // 8); row = (w * ch * deep + 7) // 8
    raw = zlib.decompress(b"".join(idat)); prev = bytearray(row); out = bytearray(w * h * 4); o = 0; top = (1 << deep) - 1
    for y in range(h):
        f = raw[y * (row + 1)]; cur = bytearray(raw[y * (row + 1) + 1:(y + 1) * (row + 1)])
        if f == 1:
            for i in range(bpp, row): cur[i] = cur[i] + cur[i - bpp] & 255
        elif f == 2:
            for i in range(row): cur[i] = cur[i] + prev[i] & 255
        elif f == 3:
            for i in range(row): cur[i] = cur[i] + ((cur[i - bpp] if i >= bpp else 0) + prev[i] >> 1) & 255
        elif f == 4:
            for i in range(row):
                a = cur[i - bpp] if i >= bpp else 0; u = prev[i]; c = prev[i - bpp] if i >= bpp else 0; p = a + u - c; pa, pb, pc = abs(p - a), abs(p - u), abs(p - c)
                cur[i] = cur[i] + (a if pa <= pb and pa <= pc else u if pb <= pc else c) & 255
        prev = cur
        for x in range(w):
            if deep < 8:
                v = cur[x * deep >> 3] >> 8 - deep - (x * deep & 7) & top
                px = (v,)
            elif deep == 16:
                px = tuple(cur[x * ch * 2 + 2 * k] for k in range(ch))
            else:
                px = tuple(cur[x * ch:x * ch + ch])
            if kind == 3:
                v = px[0]; r, g, bl = pal[3 * v:3 * v + 3]; al = trns[v] if trns and v < len(trns) else 255
            elif kind == 0:
                v = px[0]; k = struct.unpack(">H", trns)[0] if trns else -1; r = g = bl = v * 255 // top if deep < 8 else v; al = 0 if v == k else 255
            elif kind == 4:
                r = g = bl = px[0]; al = px[1]
            elif kind == 2:
                r, g, bl = px; al = 255
            else:
                r, g, bl, al = px
            out[o:o + 4] = bytes((r, g, bl, al)); o += 4
    return w, h, bytes(out)


def png_write(w, h, rgb):
    raw = bytearray()
    for y in range(h):
        raw.append(0); raw += rgb[y * w * 3:(y + 1) * w * 3]

    def part(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    return b"\x89PNG\r\n\x1a\n" + part(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 2, 0, 0, 0)) + part(b"IDAT", zlib.compress(bytes(raw), 6)) + part(b"IEND", b"")


# ---------------------------------------------------------------- значки самой игры

def _get(url, timeout=60):
    return urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "monolith-bot"}), timeout=timeout).read()


# у этих вещей в инвентаре объёмная модель: берём её лицо с развёртки, куски сверху вниз (картинка, x, y, ширина, высота, перевернуть)
FACES = {"shield": [("shield_base_nopattern", 1, 1, 12, 22, False)], "chest": [("chest/normal", 42, 14, 14, 5, True), ("chest/normal", 42, 33, 14, 10, True)], "trapped_chest": [("chest/trapped", 42, 14, 14, 5, True), ("chest/trapped", 42, 33, 14, 10, True)],
         "ender_chest": [("chest/ender", 42, 14, 14, 5, True), ("chest/ender", 42, 33, 14, 10, True)], "player_head": [("player/wide/steve", 8, 8, 8, 8, False)], "zombie_head": [("zombie/zombie", 8, 8, 8, 8, False)],
         "skeleton_skull": [("skeleton/skeleton", 8, 8, 8, 8, False)], "wither_skeleton_skull": [("skeleton/wither_skeleton", 8, 8, 8, 8, False)], "creeper_head": [("creeper/creeper", 8, 8, 8, 8, False)]}


class Look:
    """Вещи игры, как их показывает инвентарь: плоские значки и кубики блоков."""

    def __init__(self, z):
        self.z = z; self.names = set(z.namelist()); self.tex = {}

    def js(self, path):
        p = "assets/minecraft/" + path + ".json"
        return json.loads(self.z.read(p)) if p in self.names else None

    def picture(self, name):
        name = name.split(":")[-1]
        if name not in self.tex:
            p = "assets/minecraft/textures/" + name + ".png"
            try:
                w, h, px = png_read(self.z.read(p)) if p in self.names else (0, 0, b"")
                self.tex[name] = (w, px[:w * w * 4]) if w and h >= w else None              # у живых картинок берём первый кадр
            except (ValueError, KeyError, struct.error, zlib.error):
                self.tex[name] = None
        return self.tex[name]

    def first(self, o, key):
        """Первая строка с таким именем, где бы она ни лежала."""
        if isinstance(o, dict):
            if isinstance(o.get(key), str):
                return o[key]
            for k in ("fallback", "on_false", "cases", "entries", "model", "models", "on_true"):
                if k in o:
                    r = self.first(o[k], key)
                    if r:
                        return r
        if isinstance(o, list):
            for x in o:
                r = self.first(x, key)
                if r:
                    return r
        return None

    def tints(self, o):
        if isinstance(o, dict):
            if isinstance(o.get("tints"), list):
                out = []
                for t in o["tints"]:
                    k = t.get("type", "").split(":")[-1]; v = t.get("value", t.get("default"))
                    out.append((v & 0xFFFFFF) if isinstance(v, int) else 0x7CBD6B if k in ("grass", "foliage") else 0xFFFFFF)
                return out
            for v in o.values():
                r = self.tints(v)
                if r:
                    return r
        if isinstance(o, list):
            for v in o:
                r = self.tints(v)
                if r:
                    return r
        return []

    def model(self, name):
        """Картинки модели вместе с тем, что она взяла у родителей, и имена родителей."""
        tx, line = {}, []
        for _ in range(12):
            name = name.split(":")[-1]; line.append(name); m = self.js("models/" + name)
            if not m:
                break
            for k, v in (m.get("textures") or {}).items():
                tx.setdefault(k, v if isinstance(v, str) else (v or {}).get("sprite", ""))
            if not m.get("parent"):
                break
            name = m["parent"]

        def of(k, n=0):
            v = tx.get(k)
            return None if v is None or n > 8 else of(v[1:], n + 1) if v.startswith("#") else v
        return {k: of(k) for k in tx if of(k)}, line

    def face(self, parts):
        """Лицо объёмной вещи, сложенное из кусков развёртки."""
        rows = []
        for name, x, y, w, h, over in parts:
            p = "assets/minecraft/textures/entity/" + name + ".png"
            if p not in self.names:
                return None
            tw, th, px = png_read(self.z.read(p)); k = tw // 64 or 1
            part = [px[((y * k + r) * tw + x * k) * 4:((y * k + r) * tw + (x + w) * k) * 4] for r in range(h * k)]; rows += part[::-1] if over else part
        w, h = len(rows[0]) // 4, len(rows); n = max(w, h); pad = bytes((n - w) // 2 * 4); rest = bytes((n - w - (n - w) // 2) * 4); empty = bytes(n * 4); top = (n - h) // 2
        return self.flat([((n, b"".join([empty] * top + [pad + r + rest for r in rows] + [empty] * (n - h - top))), 0xFFFFFF)])

    def icon(self, item):
        if item in FACES:
            px = self.face(FACES[item])
            if px:
                return px
        d = self.js("items/" + item)
        if not d:
            return None
        m = d.get("model") or {}; kind = m.get("type", "").split(":")[-1]; name = m.get("base") if kind == "special" else self.first(m, "model") or self.first(m, "base")
        if not name:
            return None
        tx, line = self.model(name); tint = self.tints(m)
        flat = [tx[k] for k in ("layer0", "layer1", "layer2", "layer3") if k in tx]
        if flat:
            return self.flat([(self.picture(t), tint[i] if i < len(tint) else 0xFFFFFF) for i, t in enumerate(flat)])
        pick = lambda *ks: next((self.picture(tx[k]) for k in ks if k in tx and self.picture(tx[k])), None)
        side = pick("front", "south", "side", "all", "wall", "texture", "pattern", "end", "cross", "plant", "particle"); top = pick("top", "up", "end", "all", "side", "texture", "pattern", "particle"); other = pick("side", "east", "west", "all", "wall", "texture", "pattern", "particle") or side
        if "cross" in tx or "plant" in tx:
            return self.flat([(pick("cross", "plant"), tint[0] if tint else 0xFFFFFF)])
        if not side or not top:
            return None
        low = .5 if any("slab" in x for x in line) else .12 if any(x in y for y in line for x in ("carpet", "pressure_plate")) else 1
        c = tint[0] if tint else 0xFFFFFF; grass = item in ("grass_block",)
        return self.cube(top, side, other, c, 0xFFFFFF if grass else c, low)

    @staticmethod
    def flat(layers):
        out = bytearray(S * S * 4); any_ = False
        for pic, tint in layers:
            if not pic:
                continue
            w, px = pic; any_ = True; tr, tg, tb = tint >> 16, tint >> 8 & 255, tint & 255
            for y in range(S):
                sy = y * w // S
                for x in range(S):
                    i = (sy * w + x * w // S) * 4; a = px[i + 3]
                    if a:
                        o = (y * S + x) * 4; r, g, b = px[i] * tr // 255, px[i + 1] * tg // 255, px[i + 2] * tb // 255
                        if a == 255 or not out[o + 3]:
                            out[o:o + 4] = bytes((r, g, b, a))
                        else:
                            out[o] = (r * a + out[o] * (255 - a)) // 255; out[o + 1] = (g * a + out[o + 1] * (255 - a)) // 255; out[o + 2] = (b * a + out[o + 2] * (255 - a)) // 255; out[o + 3] = max(a, out[o + 3])
        return bytes(out) if any_ else None

    @staticmethod
    def cube(top, left, right, ct, cs, low):
        """Куб, как блок в инвентаре: верх светлее, правый бок темнее. low: какая часть высоты есть."""
        out = bytearray(S * S * 4); cx, hw, hh, up = S / 2, S * .44, S * .22, S * .03; tall = (S * .94 - 2 * hh) * low; y0 = up + (S * .94 - 2 * hh) * (1 - low)
        for y in range(S):
            for x in range(S):
                fx, fy = x + .5 - cx, y + .5 - y0
                a, b = fx / hw, fy / hh - 1                                       # верх: ромб
                u, v = (a + b + 1) / 2, (b - a + 1) / 2
                if 0 <= u < 1 and 0 <= v < 1:
                    pic, k, tint = top, 1.0, ct
                elif -1 <= a < 0 and tall > 0:
                    v = (fy - hh * (2 + a)) / tall; u = a + 1; pic, k, tint = left, .8, cs; v = (1 - low) + v * low if 0 <= v < 1 else v
                elif 0 <= a < 1 and tall > 0:
                    v = (fy - hh * (2 - a)) / tall; u = a; pic, k, tint = right, .6, cs; v = (1 - low) + v * low if 0 <= v < 1 else v
                else:
                    continue
                if not (0 <= u < 1 and 0 <= v < 1):
                    continue
                w, px = pic; i = (int(v * w) * w + int(u * w)) * 4
                if px[i + 3] < 20:
                    continue
                o = (y * S + x) * 4; out[o] = int(px[i] * (tint >> 16) / 255 * k); out[o + 1] = int(px[i + 1] * (tint >> 8 & 255) / 255 * k); out[o + 2] = int(px[i + 2] * (tint & 255) / 255 * k); out[o + 3] = 255
        return bytes(out)


def fetch(game=GAME, data=DATA, say=print):
    """Скачивает клиент игры у Mojang, делает из его картинок значки, берёт русские названия. Сам клиент не остаётся."""
    man = json.loads(_get(MANIFEST)); ver = next(v for v in man["versions"] if v["id"] == game); ver = json.loads(_get(ver["url"]))
    say("скачиваю картинки игры %s у Mojang, %d МБ" % (game, ver["downloads"]["client"]["size"] // 1000000))
    with tempfile.NamedTemporaryFile(suffix=".jar") as f:
        f.write(_get(ver["downloads"]["client"]["url"], 300)); f.flush()
        with zipfile.ZipFile(f.name) as z:
            look = Look(z); items = sorted(re.sub(r".*/(.*)\.json", r"\1", n) for n in look.names if n.startswith("assets/minecraft/items/") and n.endswith(".json"))
            ids, blob, lost = {}, [], []
            for it in items:
                try:
                    px = look.icon(it)
                except Exception as e:                                             # noqa: BLE001  одна вещь без значка не беда
                    px = None; say("%s: %s" % (it, e))
                if px is None:
                    lost.append(it); continue
                ids[it] = len(blob); blob.append(px)
    idx = json.loads(_get(ver["assetIndex"]["url"]))["objects"]["minecraft/lang/ru_ru.json"]["hash"]; ru = json.loads(_get(ASSETS + idx[:2] + "/" + idx))
    names = {}
    for it in items:
        n = ru.get("item.minecraft." + it) or ru.get("block.minecraft." + it)
        if n:
            names[it] = n
    store(data, "mc_icons", ids, blob, {"game": game, "names": names})
    say("значков %d, названий %d, без значка %d: %s" % (len(ids), len(names), len(lost), " ".join(lost[:40])))
    return len(ids)


def store(data, name, ids, blob, more=None):
    """Каждый значок сжат сам по себе: в памяти бота лежит только сжатое."""
    at, where, packed = 0, [], []
    for px in blob:
        z = zlib.compress(px, 9); packed.append(z); where.append([at, len(z)]); at += len(z)
    ids = {k: where[n] for k, n in ids.items()}
    with open(os.path.join(data, name + ".bin.new"), "wb") as f:
        f.write(b"".join(packed))
    with open(os.path.join(data, name + ".json.new"), "w", encoding="utf-8") as f:
        json.dump(dict({"size": S, "ids": ids}, **(more or {})), f, ensure_ascii=False)
    for e in (".bin", ".json"):
        os.replace(os.path.join(data, name + e + ".new"), os.path.join(data, name + e))


# ---------------------------------------------------------------- картинка инвентаря

class Box:
    """Значки, которые уже лежат рядом."""
    def __init__(self, data, name):
        self.ids, self.px, self.names = {}, b"", {}
        try:
            with open(os.path.join(data, name + ".json"), encoding="utf-8") as f:
                j = json.load(f)
            with open(os.path.join(data, name + ".bin"), "rb") as f:
                px = f.read()
            if j.get("size") == S and len(px) == max((a + n for a, n in j["ids"].values()), default=0):
                self.ids, self.px, self.names = j["ids"], px, j.get("names") or {}
        except (OSError, ValueError, KeyError, TypeError):
            pass

    def get(self, k):
        if k not in self.ids:
            return None
        a, n = self.ids[k]
        try:
            return zlib.decompress(self.px[a:a + n])
        except zlib.error:
            return None


BG, TILE, EMPTY, EDGE, INK, MUTED, ACCENT = (18, 22, 26), (44, 54, 63), (28, 34, 40), (72, 86, 98), (233, 229, 219), (141, 149, 156), (255, 176, 58)


class Canvas:
    def __init__(self, w, h, font):
        self.w, self.h, self.px, self.font = w, h, bytearray(bytes(BG) * (w * h)), font

    def rect(self, x, y, w, h, c):
        line = bytes(c) * w
        for q in range(y, y + h):
            o = (q * self.w + x) * 3; self.px[o:o + 3 * w] = line

    def icon(self, x, y, px):
        for r in range(S):
            o = ((y + r) * self.w + x) * 3; i = r * S * 4
            for _ in range(S):
                a = px[i + 3]
                if a == 255:
                    self.px[o:o + 3] = px[i:i + 3]
                elif a:
                    for k in range(3): self.px[o + k] = (px[i + k] * a + self.px[o + k] * (255 - a)) // 255
                o += 3; i += 4

    def wide(self, text, size):
        g = self.font[str(size)]["glyphs"]; return sum(g.get(c, g["?"])[0] for c in text)

    def text(self, x, y, text, c, size, shade=True):
        f = self.font[str(size)]; g = f["glyphs"]
        for s, col in ((1, (0, 0, 0)), (0, c)) if shade else ((0, c),):
            at = x + s
            for ch in text:
                adv, w, ox, oy, rows = g.get(ch, g["?"]); h = len(rows) // (w * 2) if w else 0
                for r in range(h):
                    yy = y + oy + r + s
                    if not 0 <= yy < self.h: continue
                    for q in range(w):
                        a = int(rows[(r * w + q) * 2:(r * w + q) * 2 + 2], 16); xx = at + ox + q
                        if a and 0 <= xx < self.w:
                            o = (yy * self.w + xx) * 3
                            for k in range(3): self.px[o + k] = (col[k] * a + self.px[o + k] * (255 - a)) // 255
                at += adv


_cache = {}


def boxes(data=DATA):
    if data not in _cache:
        with open(os.path.join(data, "font.json"), encoding="utf-8") as f:
            _cache[data] = (Box(data, "icons"), Box(data, "mc_icons"), json.load(f))
    return _cache[data]


def forget():
    """Значки игры только что скачаны: прочитать заново."""
    _cache.clear()


CELL, GAP, PAD, HEAD = 88, 6, 20, 66
MAIN = [[39, 38, 37, 36, None, None, None, None, 40], list(range(9, 18)), list(range(18, 27)), list(range(27, 36)), list(range(0, 9))]


def rows_of(kind, slots):
    """Какие ячейки рисовать: карманы как в игре, сундук Края и сумка рядами по девять."""
    if kind == "main":
        return MAIN + ([[s for s in slots if s > 40][:9]] if any(s > 40 for s in slots) else [])
    n = max(27 if kind == "ender" else 9, max(slots, default=0) + 1); return [list(range(i, min(i + 9, 54))) for i in range(0, min(n, 54), 9)]


def draw(title, right, kind, things, name_of, data=DATA):
    """things: [{'slot','id','n','left','magic','in'}]. Возвращает (PNG, [вещь по номеру])."""
    mod, game, font = boxes(data); at = {t["slot"]: t for t in things}; rows = rows_of(kind, list(at)); w = PAD * 2 + 9 * CELL + 8 * GAP; h = HEAD + PAD + len(rows) * (CELL + GAP) + (24 if kind == "main" else 0)
    c = Canvas(w, h, font); c.text(PAD, 18, title, ACCENT, 27); c.text(w - PAD - c.wide(right, 20), 25, right, MUTED, 20); order = []; y = HEAD
    for ri, row in enumerate(rows):
        if kind == "main" and ri in (1, 4):
            y += 12
        for ci, slot in enumerate(row):
            if slot is None:
                continue
            x = PAD + ci * (CELL + GAP); t = at.get(slot); c.rect(x, y, CELL, CELL, EDGE if t else EMPTY); c.rect(x + 1, y + 1, CELL - 2, CELL - 2, TILE if t else EMPTY)
            if not t:
                continue
            order.append(t); px = mod.get(t["id"][2:]) if t["id"].startswith("m:") else game.get(t["id"])
            if px:
                c.icon(x + (CELL - S) // 2, y + (CELL - S) // 2, px)
            else:
                for i, part in enumerate(wrap(c, name_of(t["id"]), CELL - 8)): c.text(x + 5, y + 21 + i * 19, part, INK, 16, False)
            c.text(x + 5, y + 2, str(len(order)), ACCENT, 16)
            if t["n"] > 1:
                q = str(t["n"]); c.text(x + CELL - 5 - c.wide(q, 22), y + CELL - (32 if t.get("left") else 27), q, (255, 255, 255), 22)
            if t.get("left"):
                k = t["left"]; c.rect(x + 8, y + CELL - 8, CELL - 16, 5, (0, 0, 0)); c.rect(x + 8, y + CELL - 8, max(1, (CELL - 16) * k // 100), 3, (int(255 * min(1, 2 - k / 50)), int(255 * min(1, k / 50)), 40))
            if t.get("magic"):
                c.rect(x + CELL - 12, y + 6, 6, 6, (200, 120, 255))
            if t.get("in"):
                c.text(x + CELL - (16 if t.get("magic") else 5) - c.wide("+" + str(t["in"]), 16), y + 2, "+" + str(t["in"]), (120, 220, 160), 16)
        y += CELL + GAP
    return png_write(w, h, bytes(c.px)), order


def wrap(c, text, wide, lines=3):
    out, cur = [], ""
    for word in text.split():
        t = (cur + " " + word).strip()
        if c.wide(t, 16) <= wide or not cur:
            cur = t
        else:
            out.append(cur); cur = word
    out.append(cur); out = out[:lines]
    for i, l in enumerate(out):
        while len(l) > 1 and c.wide(l, 16) > wide: l = l[:-1]
        out[i] = l
    return out


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "fetch":
        fetch(sys.argv[2] if len(sys.argv) > 2 else GAME, sys.argv[3] if len(sys.argv) > 3 else DATA)
