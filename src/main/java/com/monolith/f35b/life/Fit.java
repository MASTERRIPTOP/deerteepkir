package com.monolith.f35b.life;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.block.Army;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Where a body is trained: a bar to pull oneself up on, a barbell, a bag to hit. Every pull, lift and blow costs breath and builds what it works. */
public final class Fit {
    public static final int BAR = 0, BARBELL = 1, BAG = 2;
    public static final String[] ID = {"pullup_bar", "barbell", "punching_bag"};
    public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    /** One piece of the gym. The bag is also worked by hitting it. */
    public static final class Gym extends Army.Turned {
        private final int kind;
        Gym(Properties p, VoxelShape[] s, int kind) { super(p, s); this.kind = kind; }
        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player who, BlockHitResult h) {
            if (who instanceof ServerPlayer p) rep(p, kind, at);
            return InteractionResult.SUCCESS;
        }
        @Override protected void attack(BlockState s, Level l, BlockPos at, Player who) { if (kind == BAG && who instanceof ServerPlayer p) rep(p, kind, at); }
    }

    static void init() {
        VoxelShape barX = Block.box(0, 13, 7, 16, 15, 9), barZ = Block.box(7, 13, 0, 9, 15, 16), rackX = Block.box(0, 0, 4, 16, 14, 12), rackZ = Block.box(4, 0, 0, 12, 14, 16), bag = Block.box(4, 0, 4, 12, 16, 12);
        add(BAR, new VoxelShape[]{barX, barZ, barX, barZ}, SoundType.METAL, 2.5f); add(BARBELL, new VoxelShape[]{rackX, rackZ, rackX, rackZ}, SoundType.METAL, 3f); add(BAG, new VoxelShape[]{bag, bag, bag, bag}, SoundType.WOOL, 1.2f);
        DragEntity.init();
    }
    private static void add(int kind, VoxelShape[] shape, SoundType sound, float hard) {
        String id = ID[kind]; ResourceKey<Block> bk = ResourceKey.create(Registries.BLOCK, MonolithF35B.id(id)); ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, MonolithF35B.id(id));
        Block b = Registry.register(BuiltInRegistries.BLOCK, bk, new Gym(BlockBehaviour.Properties.of().strength(hard, 6f).sound(sound).noOcclusion().setId(bk), shape, kind));
        BLOCKS.put(id, b); ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM, ik, new BlockItem(b, new Item.Properties().setId(ik).useBlockDescriptionPrefix())));
    }
    public static List<Item> all() { return new ArrayList<>(ITEMS.values()); }

    /** One pull-up, one lift, one blow. Not faster than a body can do them, and not without breath. */
    static void rep(ServerPlayer p, int kind, BlockPos at) {
        if (!Life.on(p) || !Life.conf.fitness) return;
        Life.Live v = Life.live(p); Body b = v.b; int now = Life.server.getTickCount();
        if (now - v.rep < (kind == BAG ? 6 : 16)) return;
        float cost = kind == BAR ? 9 : kind == BARBELL ? 11 : 4;
        if (b.down) return;
        if (b.breaks(false) > 0 || kind == BARBELL && b.breaks(true) > 0) { Life.bar(p, "life.monolith_f35b.gym_hurt"); return; }
        if (Life.conf.stamina && (b.winded || b.wind < cost)) { Life.bar(p, "life.monolith_f35b.gym_tired"); return; }
        if (now - v.rep > 200) v.reps = 0;
        v.rep = now; v.reps++; if (Life.conf.stamina) b.wind -= cost;
        int stat = Body.STRENGTH; SoundEvent s;
        switch (kind) {
            case BAR -> { Life.gain(p, Body.STRENGTH, 3); Life.gain(p, Body.STAMINA, 1); s = SoundEvents.CHAIN_PLACE; if (p.onGround()) { p.setDeltaMovement(p.getDeltaMovement().x, .34, p.getDeltaMovement().z); p.hurtMarked = true; } }
            case BARBELL -> { Life.gain(p, Body.STRENGTH, 4); s = SoundEvents.IRON_GOLEM_STEP; }
            default -> { Life.gain(p, Body.STRENGTH, 1.5); Life.gain(p, Body.AGILITY, 1); s = SoundEvents.PLAYER_ATTACK_STRONG; }
        }
        p.swing(InteractionHand.MAIN_HAND, true); p.causeFoodExhaustion(.35f);
        p.level().playSound(null, at, s, net.minecraft.sounds.SoundSource.PLAYERS, .7f, .9f + p.getRandom().nextFloat() * .2f);
        Life.bar(p, "life.monolith_f35b.gym_rep", v.reps, b.level(stat), Math.round(b.towards(stat) * 100), Math.round(b.weary(stat) * 100));
        v.fresh = true;
    }
    private Fit() { }
}
