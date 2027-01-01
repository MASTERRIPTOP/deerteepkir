package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * What the guns of machines do to flesh and blood. A suit is made against bullets and splinters: nobody walks away from a shell that has hit him, and the blast of
 * one that bursts beside him goes through half of what he wears. And whoever has fired is known, so that the kill, the contract and the loot are his.
 */
public final class Blow {
    public static final ResourceKey<DamageType> SHELL = ResourceKey.create(Registries.DAMAGE_TYPE, MonolithF35B.id("shell")), ROUND = ResourceKey.create(Registries.DAMAGE_TYPE, MonolithF35B.id("bullet"));
    /** More than this at once has struck him and not burst beside him. */
    public static final float STRUCK = 300;
    /** What one round does to a body, by the kind of {@link ShellEntity}: the large ones end it, the small ones are counted. */
    private static final float[] BODY = {900, 900, 11, 34, 500, 900, 900, 900, 900, 900, 400, 40, 900, 900, 900, 900, 28, 900, 400, 900, 900, 30, 900, 900, 900, 900, 45, 900, 900, 900, 900, 900};

    public static DamageSource shell(ServerLevel l, Entity vehicle, Entity gunner) { return l.damageSources().source(SHELL, vehicle, gunner); }
    /** Fire and pressure, in the name of whoever has fired. */
    public static void burst(ServerLevel l, Entity vehicle, Entity gunner, double x, double y, double z, float power, Level.ExplosionInteraction how) { l.explode(vehicle, shell(l, vehicle, gunner), null, x, y, z, power, false, how); }
    /** A round has hit somebody who has no machine round him. */
    static void body(ServerLevel l, Entity e, Entity vehicle, Entity gunner, int kind) { boolean small = kind == ShellEntity.MG || kind == ShellEntity.HMG; e.invulnerableTime = 0; e.hurtServer(l, small ? l.damageSources().source(ROUND, vehicle, gunner) : shell(l, vehicle, gunner), BODY[Math.max(0, Math.min(BODY.length - 1, kind))]); }
    /** What of it a suit lets through. */
    public static float through(float d, float suit) { return d >= STRUCK ? d : d * Math.max(.5f, suit); }
    private Blow() { }
}
