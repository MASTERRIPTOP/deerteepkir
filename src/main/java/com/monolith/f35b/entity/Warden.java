package com.monolith.f35b.entity;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.suit.Exo;
import com.monolith.f35b.suit.Look;
import com.monolith.f35b.war.Npc;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Warden of the Monolith: one man in the black armour, half as tall again as any other, and the hardest thing on the map. He walks after whoever has come,
 * fires long bursts, throws grenades in threes, leaps over walls, and calls: whoever stands in his sight when the call is over is dazed by it, so one hides
 * from it behind anything solid. At two thirds and at one third of his life a shield closes round him and the Monolith sends him men; it opens again by itself.
 * How much he stands says the level of his army and npc.json. Only a flag that is told so has him, and only once: he does not come back until the place is manned anew.
 */
public final class Warden {
    private static final class Fight {
        final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.monolith_f35b.warden"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_12);
        final Map<UUID, Float> dealt = new LinkedHashMap<>(); int phase, alone; long shield, call = -1, nextCall, nextLeap, nextThrow, fly = -1, hidden, met = -1, film = -1; float yaw;
    }
    private static final Map<UUID, Fight> FIGHTS = new HashMap<>();
    private static final double REACH = 26;

    static double health(Npc.Level k) { return Math.min(1024, (k == Npc.EASY ? 260 : k == Npc.NORMAL ? 420 : k == Npc.HARD ? 640 : 900) * Npc.now.warden_health); }
    private static double hard(SoldierEntity s) { Npc.Level k = s.drill(); return k == Npc.EASY ? 0.5 : k == Npc.NORMAL ? 0.75 : k == Npc.HARD ? 1 : 1.25; }

    static void dress(SoldierEntity s) {
        s.setCustomName(Component.translatable("entity.monolith_f35b.warden"));
        for (EquipmentSlot e : new EquipmentSlot[]{EquipmentSlot.LEGS, EquipmentSlot.FEET}) s.setItemSlot(e, ItemStack.EMPTY);
        s.wearIt(EquipmentSlot.HEAD, "suit_h_obelisk"); s.wearIt(EquipmentSlot.CHEST, "suit_obelisk");
        ItemStack c = s.getItemBySlot(EquipmentSlot.CHEST); Exo.NONE.frame("heavy", Exo.FULL).onto(c); s.setItemSlot(EquipmentSlot.CHEST, c);
        s.setAttached(Look.TYPE, new Look("mono", "", 2, 7)); s.setAttached(com.monolith.f35b.suit.Style.TYPE, "ragged.3");
    }

    private static Fight fight(SoldierEntity s) { return FIGHTS.computeIfAbsent(s.getUUID(), k -> new Fight()); }
    static boolean shielded(SoldierEntity s, ServerLevel l) {
        Fight f = FIGHTS.get(s.getUUID()); if (f == null || l.getGameTime() >= f.shield) return false;
        if (s.getRandom().nextInt(3) == 0) l.playSound(null, s.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.HOSTILE, 0.8f, 0.7f); return true;
    }
    /** For trials: no shield round him now; if there is one it is taken away. */
    public static boolean opens(SoldierEntity s) { Fight f = FIGHTS.get(s.getUUID()); if (f != null) f.shield = 0; return true; }
    static void hurt(SoldierEntity s, Entity by, float amount) { if (by instanceof ServerPlayer p) fight(s).dealt.merge(p.getUUID(), amount, Float::sum); }

    /** How long the film of his entrance lasts, see client.Scene. He stands in it like a statue in smoke, his arms go up, and the hall shakes. */
    private static final int FILM = 150;
    private static void film(SoldierEntity s, ServerLevel l, int n, float yaw) {
        s.getNavigation().stop(); s.setDeltaMovement(0, s.getDeltaMovement().y, 0); s.setYRot(yaw); s.setYBodyRot(yaw); s.setYHeadRot(yaw); s.setXRot(0); s.act(n >= 86 && n < 128 ? 3 : 0); double a = Math.toRadians(yaw), x = s.getX() + Math.sin(a) * 1.2, z = s.getZ() - Math.cos(a) * 1.2;
        if (n < 80 && n % 3 == 0) { l.sendParticles(Fx.CAMPFIRE_COSY_SMOKE, true, true, x, s.getY() + 0.4, z, 8, 1.4, 0.5, 1.4, 0.012); l.sendParticles(Fx.SOUL, x, s.getY() + 0.6, z, 4, 1.2, 0.8, 1.2, 0.01); }
        if (n % 11 == 5 && n < 60) l.playSound(null, s.blockPosition(), SoundEvents.IRON_GOLEM_STEP, SoundSource.HOSTILE, 1.6f, 0.5f); if (n == 66) l.playSound(null, s.blockPosition(), MonolithF35B.SND_RAIL_CHARGE, SoundSource.HOSTILE, 1.5f, 0.55f);
        if (n == 86) { l.playSound(null, s.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3f, 0.5f); CompoundTag t = new CompoundTag(); t.putFloat("k", 1.2f); for (ServerPlayer p : l.players()) if (p.distanceToSqr(s) < 40 * 40) com.monolith.f35b.os.OsServer.tell(p, "shake", t); }
    }

    private static void say(ServerLevel l, SoldierEntity s, String key, boolean title) {
        for (ServerPlayer p : l.players()) if (p.distanceToSqr(s) < 80 * 80) p.displayClientMessage(Component.translatable("hud.monolith_f35b.warden_" + key).withColor(0xE8605A), title);
    }

    /** @return true: this tick he does nothing a soldier does */
    static boolean tick(SoldierEntity s, ServerLevel l, GarrisonEntity g) {
        Fight f = fight(s); long t = l.getGameTime(); float left = s.getHealth() / s.getMaxHealth(); int beat = s.tickCount;
        Entity e = s.enemy(); double hard = hard(s);
        if (beat % 5 == 0) {
            f.bar.setProgress(Math.max(0, Math.min(1, left))); f.bar.setColor(t < f.shield ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.RED);
            boolean any = false; for (ServerPlayer p : l.players()) { boolean near = p.distanceToSqr(s) < (f.met < 0 ? 40 * 40 : 90 * 90) && !p.isSpectator(); if (near) { f.bar.addPlayer(p); any |= !p.isCreative(); } else f.bar.removePlayer(p); }
            for (ServerPlayer p : List.copyOf(f.bar.getPlayers())) if (p.level() != l || p.isRemoved()) f.bar.removePlayer(p);
            // nobody left to fight: he comes to himself again
            if (any) f.alone = 0; else if ((f.alone += 5) > 600 && left < 1) { s.heal(s.getMaxHealth() * 0.02f); if (s.getHealth() >= s.getMaxHealth()) { f.phase = 0; f.dealt.clear(); f.met = -1; } }
        }
        if (e instanceof ServerPlayer && f.met < 0) {
            f.yaw = (float) Math.toDegrees(Math.atan2(s.getX() - e.getX(), e.getZ() - s.getZ())); int seen = com.monolith.f35b.relic.Scenes.entrance(l, s, "warden", f.yaw, 40, FILM + 20); f.film = seen > 0 ? t : -1; long from = seen > 0 ? t + FILM : t;
            f.met = t; f.nextCall = from + 200; f.nextLeap = from + 120; f.nextThrow = from + 90; if (seen > 0) f.shield = Math.max(f.shield, from); say(l, s, "meet", false); l.playSound(null, s.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.4f, 0.6f);
        }
        if (f.film >= 0) { if (t - f.film < FILM) { film(s, l, (int) (t - f.film), f.yaw); return true; } f.film = -1; s.act(0); }

        // ---- a third of his life is gone: the shield, and men
        int phase = left > 0.66f ? 0 : left > 0.33f ? 1 : 2;
        if (phase > f.phase) {
            f.phase = phase; f.shield = t + 150; f.call = -1; f.fly = -1; f.nextCall = t + 200; say(l, s, phase == 1 ? "shield" : "last", false);
            l.playSound(null, s.blockPosition(), MonolithF35B.SND_EMP, SoundSource.HOSTILE, 2f, 0.8f); if (g != null) reinforce(s, l, g, (phase == 1 ? 3 : 4) + Math.min(6, f.bar.getPlayers().size()));
        }
        if (t < f.shield) {
            s.getNavigation().stop(); s.act(3); if (e != null) s.lookTo(e.getEyePosition());
            double a = beat * 0.35; for (int i = 0; i < 5; i++) { double b = a + i * 1.2566, h = 0.3 + (beat * 0.07 + i * 0.5) % 2.6; l.sendParticles(Fx.SOUL, s.getX() + Math.cos(b) * 1.5, s.getY() + h, s.getZ() + Math.sin(b) * 1.5, 1, 0, 0, 0, 0.005); }
            if (beat % 10 == 0) { s.heal(s.getMaxHealth() * 0.002f * (float) hard); l.sendParticles(Fx.ELECTRIC_SPARK, s.getX(), s.getY() + 1.4, s.getZ(), 14, 0.9, 1.1, 0.9, 0.12); }
            return true;
        }

        // ---- in the air, and down again
        if (f.fly >= 0) {
            if (t - f.fly > 6 && s.onGround() || t - f.fly > 60) { f.fly = -1; f.nextLeap = t + (f.phase == 2 ? 140 : 220); if (s.onGround()) land(s, l, hard); } else { s.fallDistance = 0; return true; }
        }

        // ---- the call
        if (f.call >= 0) {
            s.getNavigation().stop(); s.act(3); if (e != null) s.lookTo(e.getEyePosition()); int n = (int) (t - f.call);
            if (n % 4 == 0) { double r = REACH * (1 - n / 50.0); for (int i = 0; i < 28; i++) { double b = i * 0.2244; l.sendParticles(Fx.SOUL, s.getX() + Math.cos(b) * r, s.getY() + 0.3, s.getZ() + Math.sin(b) * r, 1, 0, 0.05, 0, 0); } }
            if (n >= 50) { f.call = -1; f.nextCall = t + (f.phase == 2 ? 300 : 440); called(s, l, hard); s.act(0); }
            return true;
        }
        s.act(0);
        if (e == null) { f.hidden++; return false; }
        double d = s.distanceTo(e); boolean seen = s.hasLineOfSight(e); f.hidden = seen ? 0 : f.hidden + 1;
        if (t > f.nextCall && d < REACH - 4 && f.met >= 0) { f.call = t; say(l, s, "call", true); l.playSound(null, s.blockPosition(), MonolithF35B.SND_RAIL_CHARGE, SoundSource.HOSTILE, 3f, 0.5f); return true; }
        if (f.phase > 0 && t > f.nextLeap && d > 9 && d < 30 && s.onGround() && (f.hidden > 30 || d > 16) && leap(s, l, e)) { f.fly = t; return true; }
        if (t > f.nextThrow && d > 10 && d < 32 && Npc.now.grenades) {
            f.nextThrow = t + (f.phase == 2 ? 170 : 280); Vec3 from = s.getEyePosition().add(0, 0.2, 0), at = e.position(), side = new Vec3(-(at.z - from.z), 0, at.x - from.x).normalize();
            for (int i = -1; i <= 1; i++) if (i == 0 || f.phase > 0) Tactics.throwAt(l, s, from, at.add(side.scale(i * 3.5)), 0.03);
        }
        if (beat % 10 == 0) {
            boolean far = g != null && e.distanceToSqr(g) > (g.radius() + 30) * (g.radius() + 30);
            if (far) s.go(g.position(), 1); else if (d > 11 || !seen) s.go(e.position(), f.phase == 2 ? 1.35 : 1.1); else s.getNavigation().stop();
        }
        return false;
    }

    /** The call is over: whoever was in his sight has heard it. */
    private static void called(SoldierEntity s, ServerLevel l, double hard) {
        l.playSound(null, s.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 3f, 0.7f); l.playSound(null, s.blockPosition(), MonolithF35B.SND_EMP, SoundSource.HOSTILE, 1.5f, 0.6f);
        for (int k = 1; k <= 3; k++) for (int i = 0; i < 40; i++) { double b = i * 0.157; l.sendParticles(Fx.CLOUD, s.getX() + Math.cos(b) * k * 8, s.getY() + 0.4, s.getZ() + Math.sin(b) * k * 8, 1, 0.2, 0.1, 0.2, 0.02); }
        Vec3 from = s.getEyePosition();
        for (ServerPlayer p : l.players()) {
            if (p.isCreative() || p.isSpectator() || p.distanceToSqr(s) > REACH * REACH || !Posts.sees(l, s, from, p.getEyePosition())) continue;
            p.hurtServer(l, l.damageSources().magic(), (float) (7 * hard)); p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0)); p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 160, 0)); p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 70, 1));
        }
    }
    private static boolean leap(SoldierEntity s, ServerLevel l, Entity e) {
        Vec3 d = e.position().subtract(s.position()); double r = Math.hypot(d.x, d.z), t = 16 + r * 0.55, top = 0.08 * t / 2 + d.y / t; if (d.y > 8 || d.y < -12 || r < 1) return false;
        if (!l.canSeeSky(s.blockPosition().above(2))) return false;                                        // under a roof he stays on the floor
        double k = Math.max(0, r - 1.5) / r; s.getNavigation().stop(); s.setDeltaMovement(d.x / t * 1.18 * k, Math.min(1.5, top * 1.12), d.z / t * 1.18 * k); s.hurtMarked = true; s.lookTo(e.getEyePosition());
        l.playSound(null, s.blockPosition(), MonolithF35B.SND_ROCKET, SoundSource.HOSTILE, 1f, 1.3f); l.sendParticles(Fx.CLOUD, s.getX(), s.getY() + 0.1, s.getZ(), 30, 0.6, 0.1, 0.6, 0.08); return true;
    }
    /** He comes down: the ground shakes. Nothing is broken by it. */
    private static void land(SoldierEntity s, ServerLevel l, double hard) {
        BlockState under = l.getBlockState(s.blockPosition().below()); if (under.isAir()) under = Blocks.STONE.defaultBlockState();
        l.sendParticles(new BlockParticleOption(Fx.BLOCK, under), s.getX(), s.getY() + 0.1, s.getZ(), 90, 2.2, 0.2, 2.2, 0.2); l.sendParticles(Fx.CLOUD, s.getX(), s.getY() + 0.2, s.getZ(), 40, 1.8, 0.1, 1.8, 0.1);
        l.playSound(null, s.blockPosition(), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.HOSTILE, 2f, 0.7f);
        for (ServerPlayer p : l.players()) {
            double d = p.distanceTo(s); if (d > 5.5 || p.isCreative() || p.isSpectator()) continue; p.hurtServer(l, l.damageSources().mobAttack(s), (float) (10 * hard * (1 - d / 8)));
            Vec3 v = p.position().subtract(s.position()); double r = Math.max(0.3, Math.hypot(v.x, v.z)); p.push(v.x / r * 0.7, 0.55, v.z / r * 0.7); p.hurtMarked = true;
        }
    }
    /** Men out of the corners about him. */
    private static void reinforce(SoldierEntity s, ServerLevel l, GarrisonEntity g, int n) {
        for (int i = 0, k = 0; i < n && k < 60; k++) {
            double a = s.getRandom().nextDouble() * 6.283, r = 6 + s.getRandom().nextDouble() * 12; BlockPos p = null, c = BlockPos.containing(s.getX() + Math.cos(a) * r, s.getY(), s.getZ() + Math.sin(a) * r);
            for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3}) if (Posts.stand(l, c.above(dy))) { p = c.above(dy); break; } if (p == null) continue; i++;
            SoldierEntity m = g.helper(l, p, i == 1 ? SoldierEntity.HEAVY : i == 2 ? SoldierEntity.MEDIC : SoldierEntity.RESERVE); if (m == null) continue;
            l.sendParticles(Fx.SOUL, p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, 24, 0.3, 0.8, 0.3, 0.03); l.playSound(null, p, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.7f, 0.6f); Entity e = s.enemy(); if (e != null) m.mind().hears(e.position());
        }
    }

    // ------------------------------------------------------------------ his end
    static void gone(SoldierEntity s) { Fight f = FIGHTS.remove(s.getUUID()); if (f != null) f.bar.removeAllPlayers(); }
    static void fell(SoldierEntity s, ServerLevel l) {
        Fight f = FIGHTS.remove(s.getUUID()); if (f == null) f = new Fight(); f.bar.removeAllPlayers(); say(l, s, "fell", false);
        l.playSound(null, s.blockPosition(), SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 1.5f, 0.6f); l.sendParticles(Fx.SOUL, s.getX(), s.getY() + 1.4, s.getZ(), 160, 0.8, 1.4, 0.8, 0.12); l.sendParticles(Fx.ELECTRIC_SPARK, s.getX(), s.getY() + 1.4, s.getZ(), 90, 0.8, 1.2, 0.8, 0.3);
        List<ServerPlayer> who = new java.util.ArrayList<>(); for (UUID id : f.dealt.keySet()) { ServerPlayer p = l.getServer().getPlayerList().getPlayer(id); if (p != null) who.add(p); }
        final Fight q = f; who.sort((a, b) -> Float.compare(q.dealt.get(b.getUUID()), q.dealt.get(a.getUUID())));
        // the more came, the more there is; whoever has done nothing gets nothing for it but may pick up what lies there
        var table = l.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, MonolithF35B.id("chests/warden")));
        for (int i = 0; i < Math.max(1, Math.min(4, who.size())); i++) for (ItemStack it : table.getRandomItems(new LootParams.Builder(l).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, s.position()).create(LootContextParamSets.CHEST))) {
            ItemEntity e = new ItemEntity(l, s.getX(), s.getY() + 1.2, s.getZ(), it); double a = l.random.nextDouble() * 6.283; e.setDeltaMovement(Math.cos(a) * 0.16, 0.32, Math.sin(a) * 0.16); e.setGlowingTag(true); e.setUnlimitedLifetime(); e.setInvulnerable(true); l.addFreshEntity(e);
        }
        Npc.felled(l, s, who); for (ServerPlayer p : who) com.monolith.f35b.war.Story.warden(p);
    }
    /** By the order of whoever commands the server: a flag of the Monolith with him under it. */
    public static GarrisonEntity summon(ServerLevel l, BlockPos at, float yaw, int men, String level, boolean warden) {
        GarrisonEntity g = MonolithF35B.GARRISON.create(l, EntitySpawnReason.COMMAND); if (g == null) return null; g.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5); g.setYRot(yaw); g.hold(men, level, warden); l.addFreshEntity(g); g.raise(l); return g;
    }
    private Warden() { }
}
