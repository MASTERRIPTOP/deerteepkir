package com.monolith.f35b.client.cabin;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.FireMapScreen;
import com.monolith.f35b.entity.MonolithVehicle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws a cabin: the furniture with its moving controls, then everything that glows, live. */
public final class Cabin {
    static final Identifier TEX = MonolithF35B.id("textures/entity/cabin.png"), LAND = MonolithF35B.id("cabin_land");
    private static final int BRIGHT = 0xF000F0, GREEN = 0x5CFF8A, AMBER = 0xFFB640, WHITE = 0xF2F6F4, RED = 0xFF4A3A, CYAN = 0x66E0FF, DIM = 0x2E6E46, BLACK = 0x050B09;
    private static final Map<String, float[]> UV = new HashMap<>();
    private static String glyphs = "";

    private static float[] uv(String n) {
        if (UV.isEmpty()) try (InputStreamReader in = new InputStreamReader(Minecraft.getInstance().getResourceManager().open(MonolithF35B.id("cabins/atlas.json")), StandardCharsets.UTF_8)) {
            JsonObject j = JsonParser.parseReader(in).getAsJsonObject();
            JsonArray s = j.getAsJsonArray("size");
            float w = s.get(0).getAsFloat(), h = s.get(1).getAsFloat();
            glyphs = j.get("glyphs").getAsString();
            for (var e : j.getAsJsonObject("uv").entrySet()) { JsonArray a = e.getValue().getAsJsonArray(); UV.put(e.getKey(), new float[]{a.get(0).getAsFloat() / w, a.get(1).getAsFloat() / h, a.get(2).getAsFloat() / w, a.get(3).getAsFloat() / h}); }
        } catch (Exception e) { UV.put("solid", new float[4]); }
        return UV.getOrDefault(n, UV.get("solid"));
    }

    /** How far the eyes are from the first seat, blocks. */
    public static double away(CabinMesh m, EntityRenderState s, Quaternionf q, float cg, CameraRenderState cam) {
        if (m.crew.isEmpty()) return 1e9;
        Vector3f e = q.transform(new Vector3f(m.crew.get(0).eye()).sub(0, cg, 0));
        return Math.sqrt(cam.pos.distanceToSqr(s.x + e.x, s.y + e.y, s.z + e.z));
    }

    /** Only the shape of it, before everything else or after it, in a way of its own. */
    static void shape(CabinMesh m, PoseStack ps, SubmitNodeCollector out, Live l, RenderType type, CabinMesh.Gaze eye, int order) {
        for (CabinMesh.Part p : m.parts.values()) {
            if (p.name.endsWith("@glass") || p.name.startsWith("helmet") || p.empty() || CabinMesh.away(p.name, l)) continue;
            List<CabinMesh.Motion> mo = m.motion(p.name, l, false);
            ps.pushPose(); for (CabinMesh.Motion t : mo) t.apply(ps);
            out.order(order).submitCustomGeometry(ps, type, (po, buf) -> p.emit(po, buf, 0xF000F0, 1f, l.left, mo.isEmpty() ? eye : null));
            ps.popPose();
        }
    }

    /** ps: at the origin of the hull model. d: distance of the eyes. */
    public static void draw(CabinMesh m, PoseStack ps, SubmitNodeCollector out, Live l, int light, double d) { draw(m, ps, out, l, light, d, null); }
    /** eye: where it is seen from, in the frame of the mesh, by somebody who sits in it: then what turns its back to him or lies beside his picture is left out. */
    public static void draw(CabinMesh m, PoseStack ps, SubmitNodeCollector out, Live l, int light, double d, CabinMesh.Gaze eye) {
        if (d > 48) return;
        RenderType solid = RenderTypes.entityCutoutNoCull(TEX);
        int lit = l.on ? Math.max(light & 0xFFFF, 5 << 4) | light & 0xFFFF0000 : light;                 // the panels are lit from within
        for (CabinMesh.Part p : m.parts.values()) {
            boolean clear = p.name.endsWith("@glass");
            if (p.name.equals("fine") && d > 9 || p.name.startsWith("pedal") && d > 9 || p.name.startsWith("helmet") || p.empty() || CabinMesh.away(p.name, l)) continue;
            List<CabinMesh.Motion> mo = m.motion(p.name, l, false);
            if (!mo.isEmpty()) { ps.pushPose(); for (CabinMesh.Motion t : mo) t.apply(ps); }
            out.order(clear ? 1 : 0).submitCustomGeometry(ps, clear ? com.monolith.f35b.client.mesh.Clear.of(TEX) : solid, com.monolith.f35b.client.mesh.Gaze.with((po, buf) -> p.emit(po, buf, lit, 1f, l.left, mo.isEmpty() ? eye : null)));
            if (!mo.isEmpty()) ps.popPose();
        }
        if (d > 16) return;
        uv("solid");
        out.submitCustomGeometry(ps, solid, (po, buf) -> {
            Pen pen = new Pen(po, buf);
            for (CabinMesh.Plate s : m.screens) { pen.on(s, 0); page(s.kind(), pen, l, false); }
            for (CabinMesh.Plate s : m.dials) { pen.on(s, 0); dial(s.kind(), pen, l); }
            for (CabinMesh.Plate s : m.lamps) { pen.on(s, 0); pen.a = 1; pen.rect(-1, -1, 1, 1, lamp(s.kind(), l) ? s.color() : dark(s.color(), 0.22f)); }
        });
        if (l.on && m.screens.stream().anyMatch(s -> s.kind().equals("map")) && land != null) out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(LAND), (po, buf) -> {
            Pen pen = new Pen(po, buf);
            for (CabinMesh.Plate s : m.screens) if (s.kind().equals("map")) { pen.on(s, 0.0004f); country(pen, l); }
        });
    }

    // ------------------------------------------------------------------ drawing on a flat plate
    /** Coordinates on a plate: y from -1 to 1, x from -a to a; every stroke lies a hair above the one before. */
    private static final class Pen {
        final PoseStack.Pose po; final VertexConsumer buf;
        CabinMesh.Plate s; float a, z; final Vector3f n = new Vector3f();
        Pen(PoseStack.Pose po, VertexConsumer buf) { this.po = po; this.buf = buf; }
        void on(CabinMesh.Plate s, float z0) { this.s = s; a = s.u().length() / s.v().length(); z = z0; s.u().cross(s.v(), n).normalize(); }
        void corner(float x, float y, float u, float v, int c) {
            float k = x / a;
            buf.addVertex(po, s.c().x + s.u().x * k + s.v().x * y + n.x * z, s.c().y + s.u().y * k + s.v().y * y + n.y * z, s.c().z + s.u().z * k + s.v().z * y + n.z * z)
               .setColor(c >> 16 & 255, c >> 8 & 255, c & 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(BRIGHT).setNormal(0, 1, 0);
        }
        void lift() { z += 0.00012f; }
        void rect(float x0, float y0, float x1, float y1, int c) {
            float[] t = uv("solid"); float u = t[0] + t[2] / 2, v = t[1] + t[3] / 2;
            corner(x0, y1, u, v, c); corner(x1, y1, u, v, c); corner(x1, y0, u, v, c); corner(x0, y0, u, v, c); lift();
        }
        void frame(float x0, float y0, float x1, float y1, float w, int c) { rect(x0, y0, x1, y0 + w, c); z -= 0.00012f; rect(x0, y1 - w, x1, y1, c); z -= 0.00012f; rect(x0, y0, x0 + w, y1, c); z -= 0.00012f; rect(x1 - w, y0, x1, y1, c); }
        void line(float x0, float y0, float x1, float y1, float w, int c) {
            float[] t = uv("solid"); float u = t[0] + t[2] / 2, v = t[1] + t[3] / 2, dx = x1 - x0, dy = y1 - y0, k = w / 2 / Math.max(1e-4f, (float) Math.hypot(dx, dy)), nx = -dy * k, ny = dx * k;
            corner(x0 + nx, y0 + ny, u, v, c); corner(x1 + nx, y1 + ny, u, v, c); corner(x1 - nx, y1 - ny, u, v, c); corner(x0 - nx, y0 - ny, u, v, c); lift();
        }
        void picture(String name, float x0, float y0, float x1, float y1, int c) {
            float[] t = uv(name); corner(x0, y1, t[0], t[1], c); corner(x1, y1, t[0] + t[2], t[1], c); corner(x1, y0, t[0] + t[2], t[1] + t[3], c); corner(x0, y0, t[0], t[1] + t[3], c); lift();
        }
        /** Picture turned under a window: rad turns it clockwise by so much; half: share of the picture's width from the middle to the window's edge y = 1; mx, my: middle, in shares, upwards. */
        void turned(String name, float x0, float y0, float x1, float y1, float rad, float half, float mx, float my, float aspect, int c) {
            float[] t = uv(name); float cs = (float) Math.cos(rad), sn = (float) Math.sin(rad); float[][] q = {{x0, y1}, {x1, y1}, {x1, y0}, {x0, y0}};
            for (float[] p : q) { float X = p[0] * cs + p[1] * sn, Y = -p[0] * sn + p[1] * cs; corner(p[0], p[1], t[0] + t[2] * Math.clamp(mx + X * half, 0.002f, 0.998f), t[1] + t[3] * Math.clamp(1 - my - Y * half * aspect, 0.001f, 0.999f), c); }
            lift();
        }
        /** x: 0 left edge, 1 middle, 2 right edge of the word; h: height of a letter. */
        void text(float x, float y, float h, String w, int c, int align) {
            float[] t = uv("font"); float step = h * 0.62f, at = x - (align == 1 ? step * w.length() / 2 : align == 2 ? step * w.length() : 0);
            for (int i = 0; i < w.length(); i++, at += step) {
                int g = glyphs.indexOf(w.charAt(i));
                if (g < 0 || w.charAt(i) == ' ') continue;
                float u = t[0] + t[2] * (g % 32) / 32, v = t[1] + t[3] * (g / 32) / 3, gw = t[2] / 32, gh = t[3] / 3, e = h * 0.04f;
                corner(at - e, y + h / 2, u, v, c); corner(at + step + e, y + h / 2, u + gw, v, c); corner(at + step + e, y - h / 2, u + gw, v + gh, c); corner(at - e, y - h / 2, u, v + gh, c);
            }
            lift();
        }
        void box(float x, float y, float h, String w, int c, int align) { float l = h * 0.62f * w.length() / 2 + h * 0.2f, m = align == 0 ? x + l : align == 2 ? x - l : x; rect(m - l, y - h * 0.62f, m + l, y + h * 0.62f, BLACK); text(m, y, h, w, c, 1); }
    }

    private static int dark(int c, float k) { return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k); }
    private static String n3(float v) { return String.format("%03d", Math.round(v)); }

    private static boolean lamp(String k, Live l) {
        return switch (k) { case "gear" -> l.gear > 0.95f; case "on" -> l.on; case "brake" -> l.brake; case "lights" -> l.lights; case "fuel" -> l.on && l.fuel < 0.15f; default -> false; };
    }

    // ------------------------------------------------------------------ dials
    /** Angle on a face in degrees, clockwise from the right. */
    private static void needle(Pen p, float deg, float len, float w, int c) {
        float a = (float) Math.toRadians(deg), x = (float) Math.cos(a), y = -(float) Math.sin(a);
        p.line(-x * len * 0.18f, -y * len * 0.18f, x * len, y * len, w, c);
    }
    private static float arc(float t) { return -225 + 270 * Math.clamp(t, -0.02f, 1.04f); }

    private static void dial(String k, Pen p, Live l) {
        float jig = l.on ? 0.004f * (float) Math.sin(l.time * 1.9 + p.s.c().x * 90) : 0;
        switch (k) {
            case "alt" -> { needle(p, -90 + 360 * (l.alt % 10000) / 10000, 0.52f, 0.11f, WHITE); needle(p, -90 + 360 * (l.alt % 1000) / 1000, 0.82f, 0.06f, WHITE); }
            case "vs" -> needle(p, 180 + Math.clamp(l.climb, -21, 21) * 6.75f, 0.80f, 0.06f, WHITE);
            case "clock" -> { needle(p, -90 + 360 * (l.day / 12 % 1), 0.48f, 0.10f, WHITE); needle(p, -90 + 360 * (l.day % 1), 0.78f, 0.06f, WHITE); }
            case "fuel" -> needle(p, -210 + 240 * Math.clamp(l.fuel, 0, 1), 0.80f, 0.06f, WHITE);
            case "g" -> needle(p, arc((l.g + 2) / 12f * (l.g > 8 ? 1 : 1)), 0.80f, 0.06f, WHITE);
            case "spd" -> needle(p, arc(l.kmh / 400), 0.82f, 0.06f, WHITE);
            case "mach" -> needle(p, arc(l.kmh / 1225 / 2.5f), 0.82f, 0.06f, WHITE);
            case "kmh" -> needle(p, arc(l.kmh / 120), 0.82f, 0.06f, 0xFF7038);
            case "trpm" -> needle(p, arc(l.on ? 0.24f + 0.62f * l.rpm + jig : 0), 0.82f, 0.06f, 0xFF7038);
            case "rpm" -> needle(p, arc(l.rpm * 0.90f + jig), 0.80f, 0.06f, WHITE);
            case "temp" -> needle(p, arc(l.temp + jig * 0.5f), 0.80f, 0.06f, WHITE);
            case "torq" -> needle(p, arc(l.torque * 0.85f + jig), 0.80f, 0.06f, WHITE);
            case "oil" -> needle(p, arc(l.oil + jig * 0.5f), 0.80f, 0.06f, WHITE);
            case "volt" -> needle(p, arc(l.on ? 0.92f : 0), 0.80f, 0.06f, WHITE);
            case "az" -> { needle(p, -90 - (float) Math.toDegrees(l.aimAz), 0.80f, 0.09f, AMBER); needle(p, 90 - (float) Math.toDegrees(l.aimAz), 0.40f, 0.05f, WHITE); }
            case "air" -> needle(p, arc(l.on ? 0.78f - (l.brake ? 0.08f : 0) : 0.5f), 0.80f, 0.06f, WHITE);
            default -> { }
        }
        p.rect(-0.10f, -0.10f, 0.10f, 0.10f, 0x2A2C2E);
    }

    // ------------------------------------------------------------------ screens
    private static void page(String k, Pen p, Live l, boolean over) {
        float a = p.a;
        p.rect(-a, -1, a, 1, l.on ? BLACK : 0x070909);
        if (!l.on) return;
        switch (k) {
            case "pfd" -> {
                horizon(p, l); p.picture("wings", -0.75f, -0.75f, 0.75f, 0.75f, WHITE);
                float e = a - 0.04f;
                p.box(-e, 0, 0.17f, String.valueOf(Math.round(l.kmh)), WHITE, 0); p.box(e, 0, 0.17f, String.valueOf(Math.round(l.alt)), WHITE, 2); p.box(0, 0.88f, 0.17f, n3(l.heading), AMBER, 1);
                p.box(-e, -0.86f, 0.14f, "G " + String.format("%.1f", l.g).replace(',', '.'), GREEN, 0); p.box(e, -0.86f, 0.14f, (l.climb < 0 ? "-" : "+") + Math.round(Math.abs(l.climb)), GREEN, 2);
            }
            case "adi" -> { horizon(p, l); p.picture("wings", -0.8f, -0.8f, 0.8f, 0.8f, WHITE); }
            case "hsi" -> { p.turned("rose", -Math.min(a, 1), -1, Math.min(a, 1), 1, rad(l.heading), 0.49f, 0.5f, 0.5f, 1, WHITE); p.picture("plane", -0.17f, -0.17f, 0.17f, 0.17f, CYAN); p.line(0, 0.62f, 0, 0.98f, 0.035f, AMBER); }
            case "map" -> {
                p.z += 0.0010f;
                p.picture("plane", -0.13f, -0.13f, 0.13f, 0.13f, 0xFFFFFF); p.box(0, 0.88f, 0.15f, n3(l.heading), AMBER, 1);
                p.box(0, -0.88f, 0.12f, Math.round(l.x) + " : " + Math.round(l.z), GREEN, 1);
                for (float[] b : blips(l)) { float s = (l.fast ? 1f / 240 : 1f / 120), x = b[0] * s, y = b[1] * s; if (Math.abs(x) < a - 0.06f && Math.abs(y) < 0.78f) { p.rect(x - 0.045f, y - 0.045f, x + 0.045f, y + 0.045f, RED); } }
            }
            case "rad" -> {
                float w = Math.min(a, 1); p.picture("scope", -w, -1, w, 1, WHITE); p.turned("sweep", -w, -1, w, 1, -l.time * 0.09f, 0.5f, 0.5f, 0.5f, 1, 0xFFFFFF);
                for (float[] b : blips(l)) { float r = (float) Math.hypot(b[0], b[1]) / 420f; if (r < 0.92f) { float x = b[0] / 420f * w, y = b[1] / 420f, d = ((float) Math.atan2(b[0], b[1]) - l.time * 0.09f) % 6.2832f; if (d > 0) d -= 6.2832f; float f = 1 + d / 6.2832f * 0.75f; p.rect(x - 0.04f, y - 0.04f, x + 0.04f, y + 0.04f, dark(b[2] > 0 ? AMBER : 0xB8FFC8, f)); } }
                p.text(-a + 0.05f, 0.90f, 0.12f, l.ru ? "РЛС 420" : "RDR 420", GREEN, 0); p.text(a - 0.05f, -0.90f, 0.12f, blips(l).size() + "", GREEN, 2);
            }
            case "eng" -> {
                String[] t = l.ru ? new String[]{"ОБ", "Т°", "МОМ", "ТОПЛ"} : new String[]{"RPM", "T°", "TRQ", "FUEL"}; float[] v = {l.rpm, l.temp, Math.max(l.torque, l.throttle), l.fuel};
                for (int i = 0; i < 4; i++) {
                    float x = a * (-0.75f + 0.5f * i), h = Math.clamp(v[i], 0, 1.1f) / 1.1f; int c = i == 3 ? h < 0.18f ? RED : GREEN : v[i] > 1.02f ? RED : v[i] > 0.92f ? AMBER : GREEN;
                    p.rect(x - 0.11f, -0.62f, x + 0.11f, 0.62f, 0x12241A); p.rect(x - 0.09f, -0.60f, x + 0.09f, -0.60f + 1.20f * h, c); p.text(x, 0.80f, 0.16f, t[i], WHITE, 1); p.text(x, -0.80f, 0.17f, String.valueOf(Math.round(v[i] * 100)), c, 1);
                }
            }
            case "sto" -> {
                p.text(0, 0.86f, 0.15f, l.ru ? "ОРУЖИЕ" : "STORES", CYAN, 1); p.picture("plane", -0.42f, -0.55f, 0.42f, 0.29f, 0x2C5A40);
                for (int i = 0; i < l.arms.length && i < 3; i++) { float y = 0.48f - i * 0.42f; boolean on = l.weapon < 0 || i == l.weapon; int c = l.ammo[i] == 0 ? RED : on ? GREEN : DIM; if (on && l.weapon >= 0) p.frame(-a + 0.05f, y - 0.17f, a - 0.05f, y + 0.17f, 0.025f, GREEN); p.text(-a + 0.12f, y, 0.17f, l.arms[i], c, 0); p.text(a - 0.12f, y, 0.20f, String.valueOf(l.ammo[i]), c, 2); }
                p.text(0, -0.84f, 0.13f, l.damage > 0.5f ? l.ru ? "ПОВРЕЖДЕНИЯ" : "DAMAGE" : l.ru ? "ИСПРАВЕН" : "ALL OK", l.damage > 0.5f ? RED : GREEN, 1);
            }
            case "cam" -> {
                float z = 0.22f; float[] t = uv("flir"); float mx = 0.5f + (float) Math.sin(-l.aimAz + rad(l.heading) * 1.0f) * 0.24f, my = 0.5f - Math.clamp(l.aimEl, -0.5f, 0.5f) * 0.4f; 
                float u0 = t[0] + t[2] * (mx - z), u1 = t[0] + t[2] * (mx + z), v0 = t[1] + t[3] * (my - 0.28f), v1 = t[1] + t[3] * (my + 0.28f); p.corner(-a, 1, u0, v0, 0xFFFFFF); p.corner(a, 1, u1, v0, 0xFFFFFF); p.corner(a, -1, u1, v1, 0xFFFFFF); p.corner(-a, -1, u0, v1, 0xFFFFFF); p.lift();
                p.line(-0.5f, 0, -0.12f, 0, 0.03f, WHITE); p.line(0.12f, 0, 0.5f, 0, 0.03f, WHITE); p.line(0, -0.5f, 0, -0.12f, 0.03f, WHITE); p.line(0, 0.12f, 0, 0.5f, 0.03f, WHITE); p.frame(-0.12f, -0.12f, 0.12f, 0.12f, 0.02f, WHITE);
                p.text(-a + 0.06f, 0.88f, 0.13f, "FLIR", WHITE, 0); p.text(a - 0.06f, 0.88f, 0.13f, "AZ " + Math.round(-Math.toDegrees(l.aimAz)), WHITE, 2); p.text(a - 0.06f, -0.88f, 0.13f, "EL " + Math.round(Math.toDegrees(l.aimEl)), WHITE, 2);
            }
            case "spec" -> {
                p.text(-a + 0.05f, 0.86f, 0.15f, l.ru ? "СПЕКТР" : "SPECTRUM", CYAN, 0);
                for (int i = 0; i < 26; i++) { float x = a * (-0.94f + i * 0.0735f), h = 0.10f + 0.25f * hash(i, (int) (l.time / 3)) + (l.weapon > 0 ? 0.95f * (float) Math.exp(-Math.pow((i - 13 - 6 * Math.sin(l.time * 0.02)) / 3.2, 2)) : 0.35f * (float) Math.exp(-Math.pow((i - 6) / 1.1, 2)) + 0.5f * (float) Math.exp(-Math.pow((i - 19) / 0.8, 2))); p.rect(x - 0.022f * a, -0.85f, x + 0.022f * a, -0.85f + Math.min(1.45f, h * 1.3f), h > 0.8f ? RED : h > 0.45f ? AMBER : GREEN); }
            }
            case "txt" -> {
                String[] t = l.ru ? new String[]{l.name, "СКОР", "ДВИГ", "ТОПЛ", "КОРП"} : new String[]{l.name, "SPD", "ENG", "FUEL", "HULL"}; String[] v = {"", Math.round(l.kmh) + "", Math.round(l.rpm * 100) + "%", Math.round(l.fuel * 100) + "%", Math.round((1 - l.damage) * 100) + "%"};
                p.text(0, 0.80f, 0.19f, t[0], CYAN, 1); p.line(-a * 0.9f, 0.60f, a * 0.9f, 0.60f, 0.02f, DIM);
                for (int i = 1; i < 5; i++) { float y = 0.70f - i * 0.30f; int c = i == 4 && l.damage > 0.5f || i == 3 && l.fuel < 0.15f ? RED : GREEN; p.text(-a * 0.9f, y, 0.18f, t[i], DIM + 0x203020, 0); p.text(a * 0.9f, y, 0.20f, v[i], c, 2); }
                if ((int) (l.time / 10) % 2 == 0) p.rect(-a * 0.9f, -0.90f, -a * 0.9f + 0.10f, -0.76f, GREEN);
                if (l.arms.length > 0) p.text(a * 0.9f, -0.84f, 0.16f, l.arms[0] + " " + l.ammo[0], AMBER, 2);
            }
            case "bar" -> { p.text(-a * 0.96f, 0, 1.3f, "SPD " + Math.round(l.kmh), GREEN, 0); p.text(-a * 0.35f, 0, 1.3f, "ALT " + Math.round(l.alt), GREEN, 0); p.text(a * 0.12f, 0, 1.3f, "HDG " + n3(l.heading), AMBER, 0); p.text(a * 0.96f, 0, 1.3f, "FUEL " + Math.round(l.fuel * 100) + "%", l.fuel < 0.15f ? RED : GREEN, 2); }
            default -> { }
        }
    }
    private static float rad(float deg) { return (float) Math.toRadians(deg); }
    private static float hash(int a, int b) { int h = a * 374761393 + b * 668265263; h = (h ^ h >>> 13) * 1274126177; return (h >>> 16 & 1023) / 1023f; }

    /** The picture is 256 by 1024 points, 5.6 to a degree; the window shows eighteen degrees up and down. */
    private static void horizon(Pen p, Live l) {
        float half = 100f / 256, w = Math.min(p.a, 1.0f);
        if (p.a > 1.02f) { boolean up = l.pitch > 0; p.rect(-p.a, -1, p.a, 1, up ? 0x2864BE : 0x6A421C); }
        p.turned("adi", -w, -1, w, 1, rad(l.roll), half * 0.88f, 0.5f, 0.5f + Math.clamp(l.pitch, -72, 72) * 5.6f / 1024, 0.25f, 0xFFFFFF);
    }

    // ------------------------------------------------------------------ the country below, and who moves in it
    private static final int SIZE = 128, STEP = 4;
    private static DynamicTexture land;
    private static double landX, landZ;
    private static long landAt = -1000, blipsAt = -1000;
    private static List<float[]> blips = List.of();

    /** Once a tick while somebody sits in a cabin with a map: a picture of the ground, north up, one point every four blocks. */
    public static void tick(Entity vehicle) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        if (Math.abs(now - landAt) < 40) return;
        landAt = now;
        FireMapScreen.look(vehicle.getX(), vehicle.getZ(), (int) (now / 40 * 20));
        if (land == null) { land = new DynamicTexture(() -> "monolith cabin map", SIZE, SIZE, false); mc.getTextureManager().register(LAND, land); }
        NativeImage im = land.getPixels();
        if (im == null) return;
        landX = vehicle.getX(); landZ = vehicle.getZ();
        for (int j = 0; j < SIZE; j++) for (int i = 0; i < SIZE; i++) im.setPixel(i, j, FireMapScreen.colour((int) Math.floor(landX + (i - SIZE / 2) * STEP), (int) Math.floor(landZ + (j - SIZE / 2) * STEP)));
        land.upload();
    }

    private static void country(Pen p, Live l) {
        float a = p.a, s = (l.fast ? 240f : 120f) / (SIZE * STEP), cs = (float) Math.cos(rad(l.heading)), sn = (float) Math.sin(rad(l.heading)), ox = (float) (l.x - landX) / (SIZE * STEP), oz = (float) (l.z - landZ) / (SIZE * STEP);
        if (Math.abs(ox) > 0.45f || Math.abs(oz) > 0.45f) return;
        float[][] q = {{-a, 1}, {a, 1}, {a, -1}, {-a, -1}};
        for (float[] c : q) { float east = c[0] * cs + c[1] * sn, north = -c[0] * sn + c[1] * cs; p.corner(c[0], c[1], Math.clamp(0.5f + ox + east * s, 0, 1), Math.clamp(0.5f + oz - north * s, 0, 1), 0xFFFFFF); }
    }

    /** Vehicles within reach: metres to the right and ahead, and whether they fly. */
    private static List<float[]> blips(Live l) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return List.of();
        long now = mc.level.getGameTime();
        if (Math.abs(now - blipsAt) >= 5) {
            blipsAt = now;
            List<float[]> b = new ArrayList<>();
            for (Entity e : mc.level.entitiesForRendering()) if (e instanceof MonolithVehicle && b.size() < 24) b.add(new float[]{(float) e.getX(), (float) e.getZ(), e.onGround() || e.getY() - mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, e.getBlockX(), e.getBlockZ()) < 8 ? 0 : 1});
            blips = b;
        }
        List<float[]> o = new ArrayList<>();
        float cs = (float) Math.cos(rad(l.heading)), sn = (float) Math.sin(rad(l.heading));
        for (float[] b : blips) { float dx = (float) (b[0] - l.x), dn = (float) (l.z - b[1]); if (Math.hypot(dx, dn) > 6) o.add(new float[]{dx * cs - dn * sn, dx * sn + dn * cs, b[2]}); }
        return o;
    }
    private Cabin() { }
}
