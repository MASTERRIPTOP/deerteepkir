package com.monolith.f35b.client.act;

import com.monolith.f35b.act.Captive;
import com.monolith.f35b.act.Stance;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.life.Life;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A man who goes at a wall with the jump key held takes hold of its edge and pulls himself up, if he reaches it: as high as his raised hands
 * from where he is, and never more than two blocks and a half above where he last stood, so that a wall of two is climbed and a wall of three is a wall.
 * In the air he catches an edge he is falling past, which gets him across a ditch he has jumped short of; out of the water he gets onto a bank or a deck.
 * A block he can jump onto he jumps onto as ever. There has to be room on top to stand.
 */
public final class Climb {
    /** Above where he last stood; above his feet as he is; what a jump clears by itself. */
    private static final double MOST = 2.6, REACH = 2.0, JUMP = 1.25;
    private static double ground = Double.NaN, top, lastY; private static Vec3 way = Vec3.ZERO; private static int rising, over, stuck, rest;
    /** How many edges he has taken since the game began: for whoever counts. */
    public static int taken;
    public static boolean busy() { return rising > 0 || over > 0; }

    static void init() { ClientTickEvents.END_CLIENT_TICK.register(Climb::tick); }
    private static AABB box(double x, double y0, double z, double y1, double half) { return new AABB(x - half, y0, z - half, x + half, y1, z + half); }

    private static void tick(Minecraft mc) {
        LocalPlayer p = mc.player; if (p == null || mc.level == null) { rising = over = 0; ground = Double.NaN; return; }
        if (mc.isPaused()) return;
        if (p.onGround() || p.isInWater() || p.onClimbable()) ground = p.getY();
        if (rest > 0) rest--;
        if (rising > 0) {
            rising--; double need = top + 0.04 - p.getY();
            if (need <= 0) { rising = 0; over = 4; }
            else {
                stuck = Math.abs(p.getY() - lastY) < 0.004 ? stuck + 1 : 0; lastY = p.getY();
                if (stuck > 4 || rising == 0 || p.getVehicle() != null || Life.down(p) || Captive.held(p)) { rising = 0; rest = 10; return; }      // something is in the way after all: he lets go
                p.setDeltaMovement(way.x * 0.02, Math.min(0.2, Math.max(0.06, need)), way.z * 0.02); p.resetFallDistance();
                return;
            }
        }
        if (over > 0) { over--; p.setDeltaMovement(way.x * 0.17, 0, way.z * 0.17); p.resetFallDistance(); if (over == 0) rest = 6; return; }
        if (rest > 0 || mc.screen != null || !mc.options.keyJump.isDown() || !mc.options.keyUp.isDown() || Double.isNaN(ground)) return;
        if (p.getVehicle() != null || p.isSpectator() || p.getAbilities().flying || p.isFallFlying() || p.onClimbable() || Stance.of(p) != Stance.NONE || Captive.held(p) || Life.down(p)) return;
        double feet = p.getY(), vy = p.getDeltaMovement().y; boolean air = !p.onGround(), wet = p.isInWater();
        if (air && !wet && (vy > 0.05 || vy < -0.5)) return;                              // still on his way up, or falling too fast to hold on
        float yaw = p.getYRot() * Mth.DEG_TO_RAD; Vec3 f = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        double cx = p.getX() + f.x * 0.5, cz = p.getZ() + f.z * 0.5;
        double lo = feet + (air ? 0.3 : JUMP + 0.01), hi = Math.min(feet + (wet ? 1.6 : REACH), ground + MOST);
        if (hi < lo || mc.level.noCollision(p, box(cx, lo - 0.07, cz, hi, 0.2))) return;      // nothing before him at that height
        double t = Double.NaN;
        for (double y = hi; y >= lo - 1e-6; y -= 0.0625) {
            AABB slice = box(cx, y - 0.0625, cz, y, 0.2);
            if (mc.level.noCollision(p, slice) || !mc.level.noCollision(p, box(cx, y + 0.002, cz, y + 0.6, 0.2))) continue;
            t = y; double exact = Double.NEGATIVE_INFINITY; for (VoxelShape s : mc.level.getBlockCollisions(p, slice)) if (!s.isEmpty()) exact = Math.max(exact, s.max(Direction.Axis.Y));
            if (exact > y - 0.07 && exact <= y + 0.002) t = exact;
            break;
        }
        if (Double.isNaN(t) || t - feet < (air ? 0.3 : JUMP + 0.005) || t - ground > MOST + 1e-6) return;
        if (!mc.level.noCollision(p, box(p.getX() + f.x * 0.75, t + 0.01, p.getZ() + f.z * 0.75, t + 1.8, 0.3))) return;                 // no room to stand on it
        AABB b = p.getBoundingBox(); if (!mc.level.noCollision(p, new AABB(b.minX, feet + 0.05, b.minZ, b.maxX, t + 1.82, b.maxZ))) return;  // nor to get up to it
        top = t; way = f; rising = 34; over = 0; stuck = 0; lastY = feet - 1; taken++;
        p.swing(InteractionHand.MAIN_HAND); Os.send("climb");
    }

    private Climb() { }
}
