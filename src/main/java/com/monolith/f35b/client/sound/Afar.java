package com.monolith.f35b.client.sound;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.net.Din;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** The engine of a machine that is heard and not seen, see {@link Din}: between two words of the server it flies on as it flew. When it comes into sight its own voices take over. */
public final class Afar extends Hum {
    private static final Map<Integer, Afar> KNOWN = new HashMap<>();
    private final int id, kind;
    private double ax, ay, az, vx, vy, vz; private float want, note = 1; private int silent; private double fast;

    private Afar(Din.One o) {
        super(null, event(o.kind())); id = o.id(); kind = o.kind(); ax = o.x(); ay = o.y(); az = o.z(); note = o.tone() / 127.5f; quick = 0.1f; bend = 0.2f;
        switch (kind) { case Din.JET -> { ref = 90; far = 1700; afar(50, 240); } case Din.PROPS -> { ref = 22; far = 950; } case Din.ROTOR -> { ref = 46; far = 950; afar(50, 230); } case Din.WING -> { ref = 44; far = 1700; } case Din.PISTON -> { ref = 10; far = 820; } case Din.TURBO -> { ref = 30; far = 1200; } default -> { ref = 26; far = 760; } }
    }
    private static SoundEvent event(int k) { return switch (k) { case Din.PROPS -> MonolithF35B.SND_PISTON; case Din.TURBO -> MonolithF35B.SND_TURBOPROP; case Din.ROTOR -> own("heli_far"); case Din.WING -> MonolithF35B.SND_LUN; case Din.PISTON -> MonolithF35B.SND_DRONE_PISTON; default -> own("jet_far"); }; }

    static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Din.Engines.TYPE, (p, ctx) -> {
            Minecraft mc = Minecraft.getInstance(); if (mc.level == null) return;
            for (Din.One o : p.all()) { if (mc.level.getEntity(o.id()) != null) continue; Afar a = KNOWN.get(o.id()); if (a == null || a.kind != o.kind()) { KNOWN.put(o.id(), a = new Afar(o)); start(a); } a.told(o); }
        });
    }
    private void told(Din.One o) {
        silent = 0; want = o.loud() / 255f; note = o.tone() / 127.5f; vx = o.vx(); vy = o.vy(); vz = o.vz(); fast = Math.sqrt(vx * vx + vy * vy + vz * vz);
        double dx = o.x() - ax, dy = o.y() - ay, dz = o.z() - az; double k = dx * dx + dy * dy + dz * dz > 90 * 90 ? 1 : 0.3; ax += dx * k; ay += dy * k; az += dz * k;
    }
    @Override protected int id() { return id; }
    @Override protected Vec3 place() { return new Vec3(ax, ay, az); }
    @Override protected boolean gone(Minecraft mc) { boolean g = silent > 90; if (g || mc.level == null) KNOWN.remove(id, this); return g; }
    /** A jet roars behind itself. */
    @Override protected double way(double dx, double dy, double dz) { if (kind != Din.JET && kind != Din.SMALL || fast < 0.5) return 1; double c = (vx * dx + vy * dy + vz * dz) / fast; return 0.45 + 0.55 * Math.max(0, Math.min(1, 0.5 - c)); }
    @Override protected void tick() {
        silent++; ax += vx; ay += vy; az += vz; var l = Minecraft.getInstance().level; boolean seen = l != null && l.getEntity(id) != null; if (seen && silent < 60) silent = 60;
        says(silent > 26 ? 0 : want, note);
    }
}
