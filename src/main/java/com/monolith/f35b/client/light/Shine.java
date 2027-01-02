package com.monolith.f35b.client.light;

import com.monolith.f35b.client.mesh.JetFire;
import com.monolith.f35b.client.mesh.Packs;
import com.monolith.f35b.client.os.Os;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Light that falls on the land: what a lamp shines on, what a shot or a blast lights up for a moment. The faces of the blocks it reaches are drawn once more, with their own
 * picture and as bright as the light is at each corner, and added to what is there. Nothing in the world is changed for it and no land has to be built anew, so it goes with
 * the lamp at every frame; and it is the same with a shader pack.
 */
public final class Shine {
    private Shine() { }
    /** Into one light go so many faces at most, and so many lamps and flashes are lit at a time: for each step of the setting. */
    private static final int[] BEAM = {0, 480, 1000}, ROUND = {0, 280, 900}, LAMPS = {0, 2, 6}, FLASHES = {0, 2, 5}; private static final float[] FAR = {0, 0.72f, 1}, SEEN_FROM = {0, 44, 110};
    private static final int Q = 27;
    private static final RenderPipeline LAND = JetFire.pipe("shine_on_land", BlendFunction.LIGHTNING, 1, false);
    private static final RenderType TYPE = RenderType.create("monolith_shine", RenderSetup.builder(LAND).withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS).useLightmap().createRenderSetup());

    private static final class Light {
        final boolean lamp; float range, wide, high, r, g, b, strong, gap, beam; int seen, left, life, made = -99, n;
        /** Now and a tick ago: x, y, z and the way it looks. */
        final double[] now = new double[6], was = new double[6], at = new double[6];
        /** The faces: four corners with their place in the picture, the way they look, their tint, how dark it is there. */
        float[] f = new float[0]; double ox, oy, oz;
        Light(boolean lamp) { this.lamp = lamp; }
    }
    private static final Map<Object, Light> ALL = new LinkedHashMap<>();
    private static int tick;
    /** For the trials: faces drawn in the last frame, and microseconds a frame takes. */
    public static int faces; public static double cost;
    public static int lamps() { int k = 0; for (Light l : ALL.values()) if (l.lamp && l.beam <= 0) k++; return k; }
    /** And searchlights, which have places of their own. */
    private static final int[] SEARCH = {0, 3, 8};
    public static int searchlights() { int k = 0; for (Light l : ALL.values()) if (l.beam > 0) k++; return k; }

    /** 0: none; 1: one's own lamps and what is close, for a telephone; 2: all of it. */
    public static int step() { return Mth.clamp(Os.set.shine, 0, 2); }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(Shine::tick);
    }
    public static void tell() { Packs.tell(AIR, "PARTICLES_TRANSLUCENT", "PARTICLES", "TEXTURED"); Packs.tell(LAND, "PARTICLES_TRANSLUCENT", "PARTICLES", "TEXTURED"); }

    /** A lamp that is on: said at every tick while it is. wide and high: half of the angle it opens to the sides and up and down, in degrees; d: the way it looks. */
    public static void lamp(Object of, float range, float wide, float high, float r, float g, float b, float strong, double x, double y, double z, double dx, double dy, double dz) {
        int s = step(); if (s == 0) return; Light l = ALL.get(of);
        if (l == null) { if (lamps() >= LAMPS[s]) return; ALL.put(of, l = new Light(true)); set(l.now, x, y, z, dx, dy, dz); }
        if (l.seen != tick) System.arraycopy(l.now, 0, l.was, 0, 6); set(l.now, x, y, z, dx, dy, dz); if (Math.abs(l.now[0] - l.was[0]) + Math.abs(l.now[1] - l.was[1]) + Math.abs(l.now[2] - l.was[2]) > 14) System.arraycopy(l.now, 0, l.was, 0, 6);
        l.range = range * FAR[s]; l.wide = (float) Math.tan(Math.toRadians(wide)); l.high = (float) Math.tan(Math.toRadians(high)); l.r = r; l.g = g; l.b = b; l.strong = strong; l.seen = tick;
    }
    /** A searchlight: far and narrow, its beam seen over so many metres. */
    public static void search(Object of, float range, float half, float r, float g, float b, float strong, float beam, double x, double y, double z, double dx, double dy, double dz) {
        int s = step(); if (s == 0) return; Light l = ALL.get(of); if (l == null) { if (searchlights() >= SEARCH[s]) return; ALL.put(of, l = new Light(true)); set(l.now, x, y, z, dx, dy, dz); }
        l.beam = beam; lamp(of, range, half, half, r, g, b, strong, x, y, z, dx, dy, dz);
    }
    /** Two of them, so far to the left and to the right of the middle: what they light up is one patch, in the air they are two. */
    static void pair(Object of, float gap) { Light l = ALL.get(of); if (l != null) l.gap = gap; }
    private static void set(double[] a, double x, double y, double z, double dx, double dy, double dz) { double n = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy + dz * dz)); a[0] = x; a[1] = y; a[2] = z; a[3] = dx / n; a[4] = dy / n; a[5] = dz / n; }
    /** What it lights up is dark again so many ticks later. A gun that goes on firing keeps its faces. */
    public static void flash(Object of, double x, double y, double z, float range, float r, float g, float b, float strong, int ticks) {
        int s = step(); Minecraft mc = Minecraft.getInstance(); if (s == 0 || mc.level == null || mc.player == null || mc.player.distanceToSqr(x, y, z) > SEEN_FROM[s] * SEEN_FROM[s]) return; Light l = ALL.get(of);
        if (l == null) { int k = 0; Object old = null; for (var e : ALL.entrySet()) if (!e.getValue().lamp) { k++; if (old == null || e.getValue().left < ALL.get(old).left) old = e.getKey(); } if (k >= FLASHES[s]) ALL.remove(old); ALL.put(of, l = new Light(false)); }
        set(l.now, x, y, z, 0, -1, 0); System.arraycopy(l.now, 0, l.was, 0, 6); l.range = range * FAR[s]; l.r = r; l.g = g; l.b = b; l.strong = strong; l.left = l.life = ticks; l.seen = tick;
        if (l.made < 0 || Math.abs(x - l.at[0]) + Math.abs(y - l.at[1]) + Math.abs(z - l.at[2]) > 1.2) { find(mc.level, l); l.made = tick; }          // at once: it lasts a tenth of a second
    }
    /** How much the sky has lost of its light, 0 to 11. */
    static int dim(ClientLevel l) { return Math.max(l.getSkyDarken(), Math.round(11 * (1 - JetFire.day()))); }

    /** How bright a lamp or a flash makes it there, 0 to 15: for whoever stands in it. */
    public static int bright(double x, double y, double z) {
        if (ALL.isEmpty()) return 0; double most = 0;
        for (Light l : ALL.values()) { if (!l.lamp && l.left <= 0) continue; double dx = x - l.now[0], dy = y - l.now[1], dz = z - l.now[2], d = Math.sqrt(dx * dx + dy * dy + dz * dz); if (d >= l.range || d < 0.4) continue; double k = l.strong * fall(d / l.range) * (l.lamp ? open(l, l.now, dx, dy, dz) : l.left / (double) l.life); most = Math.max(most, k); }
        return (int) Math.min(15, 15 * Math.sqrt(Math.min(1, most)));
    }

    private static void tick(Minecraft mc) {
        tick++; if (mc.level == null || step() == 0) { ALL.clear(); return; } if (mc.isPaused()) return;
        Lamps.tick(mc);
        ALL.values().removeIf(l -> l.lamp ? tick - l.seen > 2 : l.left <= 0 && tick - l.seen > 24);
        int found = 0; for (Light l : ALL.values()) {
            if (!l.lamp && l.left > 0) l.left--; double[] a = l.now, b = l.at; double moved = Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]) + Math.abs(a[2] - b[2]), turned = Math.abs(a[3] - b[3]) + Math.abs(a[4] - b[4]) + Math.abs(a[5] - b[5]); int age = tick - l.made;
            boolean want = l.lamp && (l.made < 0 || age >= 2 && (moved > 0.35 || turned > 0.05) || age > 22); if (!want || found >= 2 && l.made >= 0) continue; found++; find(mc.level, l); l.made = tick;
        }
    }

    // ------------------------------------------------------------------ how bright
    private static double fall(double t) { double k = 1 - t; return k <= 0 ? 0 : k * k * (1.7 - 0.7 * k); }
    /** How much of a lamp's light goes that way: all of it in the middle, none at the edge. */
    private static double open(Light l, double[] a, double dx, double dy, double dz) {
        double fx = a[3], fy = a[4], fz = a[5], ahead = dx * fx + dy * fy + dz * fz; if (ahead < 0.05) return 0; double h = Math.max(1e-6, Math.sqrt(fx * fx + fz * fz)), sx = -fz / h, sz = fx / h, ux = -fy * fx / h, uy = h, uz = -fy * fz / h;
        double s = (dx * sx + dz * sz) / (ahead * l.wide), u = (dx * ux + dy * uy + dz * uz) / (ahead * l.high), q = Math.sqrt(s * s + u * u), t = Mth.clamp((1.12 - q) / 0.74, 0, 1); return t * t * (3 - 2 * t);
    }

    // ------------------------------------------------------------------ what it falls on
    private static final LongOpenHashSet KNOWN = new LongOpenHashSet(4096); private static final Long2ObjectOpenHashMap<BlockState> STATE = new Long2ObjectOpenHashMap<>(4096); private static long[] line = new long[8192]; private static final Direction[] SIX = Direction.values();
    private static final RandomSource DICE = RandomSource.create(); private static final BlockPos.MutableBlockPos P = new BlockPos.MutableBlockPos(), N = new BlockPos.MutableBlockPos();
    private static BlockState state(ClientLevel l, int x, int y, int z) { long k = BlockPos.asLong(x, y, z); BlockState s = STATE.get(k); if (s == null) STATE.put(k, s = l.getBlockState(P.set(x, y, z))); return s; }
    private static boolean thing(BlockState s) { return !s.isAir() && s.getRenderShape() == RenderShape.MODEL; }

    /** The faces round it, from one block to the next: the ground, what stands on it, walls, all that hangs together. */
    private static void find(ClientLevel lv, Light l) {
        System.arraycopy(l.now, 0, l.at, 0, 6); double X = l.now[0], Y = l.now[1], Z = l.now[2], R = l.range + 1; l.ox = Math.floor(X); l.oy = Math.floor(Y); l.oz = Math.floor(Z); l.n = 0; KNOWN.clear(); STATE.clear(); int head = 0, tail = 0, most = l.lamp ? BEAM[step()] * (l.beam > 40 ? 2 : 1) : ROUND[step()] * (l.range > 18 && step() == 2 ? 3 : 1); if (!l.lamp) l.range = (float) Math.min(l.range, Math.sqrt(most / 3.6));      // a ring of light cut off in the middle would look like a carpet
        R = l.range + 1;
        // where it begins: under it, ahead of it on the ground, and where the middle of the beam ends
        double fx = l.now[3], fy = l.now[4], fz = l.now[5];
        for (double s : l.lamp ? l.beam > 0 ? new double[]{1, 3, 6, 10, 15, 21, 28, 38, 50, 64, 80, 98, 118} : new double[]{1, 3, 6, 10, 15, 21, 28, 38} : new double[]{0}) { if (s > R) break; int x = Mth.floor(X + fx * s), z = Mth.floor(Z + fz * s), y = Mth.floor(Y + (l.lamp ? fy * s : 0) + 0.2); for (int k = 0; k < (l.lamp ? 9 : R); k++) if (thing(state(lv, x, y - k, z))) { long p = BlockPos.asLong(x, y - k, z); if (KNOWN.add(p)) line[tail++] = p; break; } }
        if (l.lamp) for (double s = 0.8; s < R; s += 0.8) { int x = Mth.floor(X + fx * s), y = Mth.floor(Y + fy * s), z = Mth.floor(Z + fz * s); if (thing(state(lv, x, y, z))) { long p = BlockPos.asLong(x, y, z); if (KNOWN.add(p)) line[tail++] = p; break; } }
        int looked = 0; var shapes = Minecraft.getInstance().getBlockRenderer(); var tints = Minecraft.getInstance().getBlockColors(); List<BlockModelPart> parts = new ArrayList<>(); int dim = dim(lv);
        while (head < tail && l.n < most && looked++ < most * 3) {
            long p = line[head++]; int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p); double cx = x + 0.5 - X, cy = y + 0.5 - Y, cz = z + 0.5 - Z, d = Math.sqrt(cx * cx + cy * cy + cz * cz); if (d > R) continue;
            if (l.lamp && d > 2.5) { double ahead = cx * fx + cy * fy + cz * fz; if (ahead < -0.9) continue; if (d > 4) { double m = 1.3 / d, h = Math.max(1e-6, Math.sqrt(fx * fx + fz * fz)), s = Math.abs(-cx * fz + cz * fx) / h / Math.max(0.1, ahead); if (s > l.wide * 1.12 + m * 1.3) continue; } }
            BlockState s = state(lv, x, y, z); boolean open = false; parts.clear(); boolean asked = false; Vec3 off = null;
            for (Direction dir : SIX) {
                int nx = x + dir.getStepX(), ny = y + dir.getStepY(), nz = z + dir.getStepZ(); BlockState o = state(lv, nx, ny, nz); if (!Block.shouldRenderFace(s, o, dir)) continue; open = true;
                double gx = cx + dir.getStepX() * 0.5, gy = cy + dir.getStepY() * 0.5, gz = cz + dir.getStepZ() * 0.5; if (gx * dir.getStepX() + gy * dir.getStepY() + gz * dir.getStepZ() >= -0.01) continue;                       // it looks away from the lamp
                if (l.lamp && open(l, l.now, gx, gy, gz) <= 0 && open(l, l.now, gx + 0.7 * Math.signum(-cx), gy, gz + 0.7 * Math.signum(-cz)) <= 0 && d > 3 && open(l, l.now, gx, gy + 0.6, gz) <= 0) continue;
                float dark = dark(lv, nx, ny, nz, dim); if (dark < 0.05f || !free(lv, X, Y, Z, x + 0.5 + dir.getStepX() * 0.56, y + 0.5 + dir.getStepY() * 0.56, z + 0.5 + dir.getStepZ() * 0.56)) continue;
                if (!asked) { asked = true; off = s.getOffset(N.set(x, y, z)); DICE.setSeed(s.getSeed(N)); shapes.getBlockModel(s).collectParts(DICE, parts); }
                for (BlockModelPart m : parts) for (BakedQuad q : m.getQuads(dir)) add(l, lv, tints, s, q, x, y, z, off, dark, most);
            }
            if (open && !s.isSolidRender()) {                                                                    // grass, a fence, half a block: what of it looks at the lamp
                float dark = dark(lv, x, y, z, dim); if (dark >= 0.05f && free(lv, X, Y, Z, x + 0.5, y + 0.5, z + 0.5)) { if (!asked) { off = s.getOffset(N.set(x, y, z)); DICE.setSeed(s.getSeed(N)); shapes.getBlockModel(s).collectParts(DICE, parts); } for (BlockModelPart m : parts) for (BakedQuad q : m.getQuads(null)) add(l, lv, tints, s, q, x, y, z, off, dark, most); }
            }
            if (!open && head > 3) continue;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) for (int c = -1; c <= 1; c++) { if (Math.abs(a) + Math.abs(b) + Math.abs(c) > 2 || (a | b | c) == 0) continue; long k = BlockPos.asLong(x + a, y + b, z + c); if (tail < line.length && KNOWN.add(k) && thing(state(lv, x + a, y + b, z + c))) line[tail++] = k; }
        }
    }
    /** How much light is missing there: a lamp by day lights nothing up. */
    private static float dark(ClientLevel lv, int x, int y, int z, int dim) { P.set(x, y, z); float b = lv.getBrightness(LightLayer.BLOCK, P), s = lv.getBrightness(LightLayer.SKY, P) - dim, m = Math.max(b, s) / 15f; return m >= 1 ? 0 : 1 - m * m; }
    /** The same of the sky alone: a searchlight makes its own place as bright as day, and its beam is seen all the same. */
    private static float night(ClientLevel lv, int x, int y, int z, int dim) { float m = Math.max(0, lv.getBrightness(LightLayer.SKY, P.set(x, y, z)) - dim) / 15f; return m >= 1 ? 0 : 1 - m * m; }
    /** Nothing solid between: from block to block along the line. */
    private static boolean free(ClientLevel lv, double x0, double y0, double z0, double x1, double y1, double z1) {
        double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0; int x = Mth.floor(x0), y = Mth.floor(y0), z = Mth.floor(z0), ex = Mth.floor(x1), ey = Mth.floor(y1), ez = Mth.floor(z1), sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1; int bx = x, by = y, bz = z;
        double tx = Math.abs(dx) < 1e-9 ? 1e9 : ((dx > 0 ? x + 1 - x0 : x0 - x) / Math.abs(dx)), ty = Math.abs(dy) < 1e-9 ? 1e9 : ((dy > 0 ? y + 1 - y0 : y0 - y) / Math.abs(dy)), tz = Math.abs(dz) < 1e-9 ? 1e9 : ((dz > 0 ? z + 1 - z0 : z0 - z) / Math.abs(dz)), ix = Math.abs(dx) < 1e-9 ? 1e9 : 1 / Math.abs(dx), iy = Math.abs(dy) < 1e-9 ? 1e9 : 1 / Math.abs(dy), iz = Math.abs(dz) < 1e-9 ? 1e9 : 1 / Math.abs(dz);
        for (int i = 0; i < 160; i++) { if (x == ex && y == ey && z == ez) return true; if (tx < ty && tx < tz) { if (tx > 1) return true; x += sx; tx += ix; } else if (ty < tz) { if (ty > 1) return true; y += sy; ty += iy; } else { if (tz > 1) return true; z += sz; tz += iz; } if ((x != ex || y != ey || z != ez) && (x != bx || y != by || z != bz) && state(lv, x, y, z).isSolidRender()) return false; }
        return true;
    }
    private static void add(Light l, ClientLevel lv, net.minecraft.client.color.block.BlockColors tints, BlockState s, BakedQuad q, int x, int y, int z, Vec3 off, float dark, int most) {
        if (l.n >= most) return; int o = l.n * Q; if (l.f.length < o + Q) l.f = java.util.Arrays.copyOf(l.f, Math.max(o + Q, l.f.length * 2 + Q * 32)); float[] f = l.f; float bx = (float) (x - l.ox + off.x), by = (float) (y - l.oy + off.y), bz = (float) (z - l.oz + off.z);
        for (int i = 0; i < 4; i++) { Vector3fc v = q.position(i); long u = q.packedUV(i); f[o + i * 5] = bx + v.x(); f[o + i * 5 + 1] = by + v.y(); f[o + i * 5 + 2] = bz + v.z(); f[o + i * 5 + 3] = UVPair.unpackU(u); f[o + i * 5 + 4] = UVPair.unpackV(u); }
        Vector3f a = new Vector3f(f[o + 10] - f[o], f[o + 11] - f[o + 1], f[o + 12] - f[o + 2]), b = new Vector3f(f[o + 15] - f[o + 5], f[o + 16] - f[o + 6], f[o + 17] - f[o + 7]); a.cross(b); if (a.lengthSquared() < 1e-12f) return; a.normalize(); f[o + 20] = a.x; f[o + 21] = a.y; f[o + 22] = a.z;
        int c = q.tintIndex() >= 0 ? tints.getColor(s, lv, N.set(x, y, z), q.tintIndex()) : -1; f[o + 23] = (c >> 16 & 255) / 255f; f[o + 24] = (c >> 8 & 255) / 255f; f[o + 25] = (c & 255) / 255f; f[o + 26] = dark; l.n++;
    }

    // ------------------------------------------------------------------ the picture
    /** Many shader packs give a triangle the colour of one of its corners: half of a face would be lit and the other half dark. So there the face goes in small squares, each of one brightness. */
    private static void flat(VertexConsumer b, PoseStack.Pose pose, Light l, double[] a, float[] f, int o, float ox, float oy, float oz, double lx, double ly, double lz, double strong) {
        int m = step() > 1 ? 2 : 1; float nx = f[o + 20], ny = f[o + 21], nz = f[o + 22], mx = ox + f[o], my = oy + f[o + 1], mz = oz + f[o + 2], lift = 0.0025f + 0.0004f * (Math.abs(mx) + Math.abs(my) + Math.abs(mz));
        for (int i = 0; i < m; i++) for (int j = 0; j < m; j++) {
            double dx = mix(f, o, (i + 0.5f) / m, (j + 0.5f) / m) - lx, dy = mix(f, o + 1, (i + 0.5f) / m, (j + 0.5f) / m) - ly, dz = mix(f, o + 2, (i + 0.5f) / m, (j + 0.5f) / m) - lz, d = Math.sqrt(dx * dx + dy * dy + dz * dz), g = d >= l.range ? 0 : fall(d / l.range); if (g > 0 && l.lamp) g *= open(l, a, dx, dy, dz); if (g <= 0) continue;
            double face = -(dx * nx + dy * ny + dz * nz) / Math.max(0.05, d); g *= face < -0.02 ? 0 : 0.42 + 0.58 * Math.sqrt(Math.max(0, face)); float s = (float) Math.min(1.6, g * strong) * f[o + 26]; if (s < 0.012f) continue;
            for (int k = 0; k < 4; k++) { float u = (i + (k == 1 || k == 2 ? 1f : 0)) / m, v = (j + (k > 1 ? 1f : 0)) / m; b.addVertex(pose, ox + mix(f, o, u, v) + nx * lift, oy + mix(f, o + 1, u, v) + ny * lift, oz + mix(f, o + 2, u, v) + nz * lift).setUv(mix(f, o + 3, u, v), mix(f, o + 4, u, v)).setColor(Math.min(1, l.r * f[o + 23] * s), Math.min(1, l.g * f[o + 24] * s), Math.min(1, l.b * f[o + 25] * s), 1f).setLight(JetFire.FULL); }
        }
    }
    /** Between the four corners of a face. */
    private static float mix(float[] f, int o, float u, float v) { return (1 - u) * (1 - v) * f[o] + u * (1 - v) * f[o + 5] + u * v * f[o + 10] + (1 - u) * v * f[o + 15]; }
    public static void draw(WorldRenderContext c) {
        faces = 0; if (ALL.isEmpty() || c.consumers() == null) return; long t0 = System.nanoTime(); Minecraft mc = Minecraft.getInstance(); Vec3 eye = mc.gameRenderer.getMainCamera().position(); float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true); PoseStack.Pose pose = c.matrices() == null ? new PoseStack().last() : c.matrices().last(); VertexConsumer b = null; double[] a = new double[6]; float[] k = new float[4]; float most = Packs.inUse() ? 0.8f : 1;
        boolean pack = com.monolith.f35b.client.mesh.Packs.inUse();
        for (Light l : ALL.values()) {
            if (l.n == 0 || !l.lamp && l.left <= 0) continue; for (int i = 0; i < 6; i++) a[i] = l.was[i] + (l.now[i] - l.was[i]) * pt; double strong = l.strong * most; if (!l.lamp) { double e = Mth.clamp((l.left + 1 - pt) / l.life, 0, 1); strong *= e * Math.sqrt(e); }
            float ox = (float) (l.ox - eye.x), oy = (float) (l.oy - eye.y), oz = (float) (l.oz - eye.z); double lx = a[0] - l.ox, ly = a[1] - l.oy, lz = a[2] - l.oz; float[] f = l.f; if (b == null) b = c.consumers().getBuffer(TYPE);
            for (int q = 0, o = 0; q < l.n; q++, o += Q) {
                float nx = f[o + 20], ny = f[o + 21], nz = f[o + 22]; float top = 0;
                for (int i = 0; i < 4; i++) {
                    double dx = f[o + i * 5] - lx, dy = f[o + i * 5 + 1] - ly, dz = f[o + i * 5 + 2] - lz, d = Math.sqrt(dx * dx + dy * dy + dz * dz), g = d >= l.range ? 0 : fall(d / l.range); if (g > 0 && l.lamp) g *= open(l, a, dx, dy, dz);
                    if (g > 0) { double face = -(dx * nx + dy * ny + dz * nz) / Math.max(0.05, d); g *= face < -0.02 ? 0 : 0.42 + 0.58 * Math.sqrt(Math.max(0, face)); } k[i] = (float) Math.min(1.6, g * strong) * f[o + 26]; top = Math.max(top, k[i]);
                }
                if (top < 0.012f) continue; faces++; if (pack) { flat(b, pose, l, a, f, o, ox, oy, oz, lx, ly, lz, strong); continue; } float mx = ox + f[o], my = oy + f[o + 1], mz = oz + f[o + 2], lift = 0.0025f + 0.0004f * (Math.abs(mx) + Math.abs(my) + Math.abs(mz));                                       // before the face itself, or the two would fight for the place
                for (int i = 0; i < 4; i++) { float s = k[i]; b.addVertex(pose, ox + f[o + i * 5] + nx * lift, oy + f[o + i * 5 + 1] + ny * lift, oz + f[o + i * 5 + 2] + nz * lift).setUv(f[o + i * 5 + 3], f[o + i * 5 + 4]).setColor(Math.min(1, l.r * f[o + 23] * s), Math.min(1, l.g * f[o + 24] * s), Math.min(1, l.b * f[o + 25] * s), 1f).setLight(JetFire.FULL); }
            }
        }
        if (!pack) beams(c, mc, eye, pt, a, most);
        cost += ((System.nanoTime() - t0) / 1000.0 - cost) * 0.05;
    }
    private static final RenderPipeline AIR = JetFire.pipe("lamp_beam", BlendFunction.LIGHTNING, 0.6f, false);
    private static final RenderType SHEET = RenderType.create("monolith_beam", RenderSetup.builder(AIR).withTexture("Sampler0", com.monolith.f35b.MonolithF35B.id("textures/misc/beam.png")).useLightmap().createRenderSetup());
    /** The light itself, in the dust and the damp of the air: two sheets along the way of a lamp, seen from the side and hardly from behind it, and only in the dark. */
    private static void beams(WorldRenderContext c, Minecraft mc, Vec3 eye, float pt, double[] a, double most) {
        ClientLevel lv = mc.level; if (lv == null) return; VertexConsumer b = null; var pose = new PoseStack().last(); int dim = dim(lv); float damp = 1 + 0.9f * lv.getRainLevel(pt);
        for (Light l : ALL.values()) {
            if (!l.lamp || l.range < 4) continue; for (int i = 0; i < 6; i++) a[i] = l.was[i] + (l.now[i] - l.was[i]) * pt; float k = l.beam > 0 ? night(lv, Mth.floor(a[0]), Mth.floor(a[1]), Mth.floor(a[2]), dim) : dark(lv, Mth.floor(a[0]), Mth.floor(a[1]), Mth.floor(a[2]), dim); if (k < 0.15f) continue;
            Vector3f d = new Vector3f((float) a[3], (float) a[4], (float) a[5]); if (d.lengthSquared() < 1e-6f) continue; d.normalize(); float len = l.beam > 0 ? l.beam * FAR[step()] : Math.min(13, l.range * 0.42f), wide = Math.min(0.36f, l.wide * 0.55f); Vector3f right = new Vector3f(-d.z, 0, d.x); if (right.lengthSquared() < 1e-4f) right.set(1, 0, 0); right.normalize(); boolean two = l.gap > 0.3f;
            for (int h = two ? -1 : 0; h <= (two ? 1 : 0); h += 2) {
                Vector3f p = new Vector3f((float) (a[0] - eye.x), (float) (a[1] - eye.y), (float) (a[2] - eye.z)).add(new Vector3f(right).mul(l.gap * h)), s = new Vector3f(d).cross(new Vector3f(d).mul(len * 0.45f).add(p).normalize()); float side = s.length(), on = (float) Math.min(l.beam > 0 ? 0.7 : 0.42, Mth.clamp((side - 0.12f) / 0.5f, 0, 1) * k * Math.min(1.2, l.strong) * (two ? 0.24 : l.beam > 40 ? 0.60 : l.beam > 0 ? 0.42 : 0.30) * damp * Math.min(1, most)); if (side < 0.05f || on < 0.006f) continue; s.div(side); Vector3f t = new Vector3f(d).cross(s);
                if (b == null) b = c.consumers().getBuffer(SHEET); float w0 = two ? 0.16f : 0.34f, w1 = w0 + len * wide;
                for (int q = 0; q < 2; q++) { Vector3f e = q == 0 ? s : t; float al = q == 0 ? on : on * 0.5f; for (int i = 0; i < 4; i++) { float u = i == 0 || i == 3 ? -1 : 1, v = i < 2 ? 0 : 1, w = (v == 0 ? w0 : w1) * u, z = v * len + 0.1f; b.addVertex(pose, p.x + d.x * z + e.x * w, p.y + d.y * z + e.y * w, p.z + d.z * z + e.z * w).setUv((u + 1) / 2, v).setColor(l.r, l.g, l.b, al).setLight(JetFire.FULL); } }
            }
        }
    }
}
