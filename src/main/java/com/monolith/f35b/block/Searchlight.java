package com.monolith.f35b.block;

import com.monolith.f35b.MonolithF35B;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/** A searchlight one can turn: whoever crouches at it and presses takes it by its handles, and the beam goes where he looks until he stands up; and from the picture of a camera near by it goes where the camera looks. */
public final class Searchlight extends Army.Lamp implements EntityBlock {
    /** Its head hangs free and is drawn by itself. Those that were put up before could not be turned: they stay one piece until somebody does. */
    public static final BooleanProperty FREE = BooleanProperty.create("free");
    public static BlockEntityType<Head> HEAD; public static Consumer<Head> clientTick = h -> { };
    /** How far the eye of whoever holds it reaches, and from how far a camera leads it. */
    private static final double SIGHT = 160; public static final int NEAR = 24;
    public final boolean big;

    public Searchlight(Properties p, VoxelShape[] s, boolean big) { super(p, s); this.big = big; }
    public static void init() {
        HEAD = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, MonolithF35B.id("searchlight_head"), FabricBlockEntityTypeBuilder.create(Head::new, Army.BLOCKS.values().stream().filter(b -> b instanceof Searchlight).toArray(Block[]::new)).build());
        ServerTickEvents.END_SERVER_TICK.register(s -> held(s)); ServerLifecycleEvents.SERVER_STOPPED.register(s -> { HELD.clear(); ALL.clear(); });
    }
    @Override protected BlockState first(BlockState s) { return super.first(s).setValue(FREE, false); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(FREE); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { BlockState s = super.getStateForPlacement(c); return s == null ? null : s.setValue(FREE, true); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Head(p, s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return l.isClientSide() && t == HEAD ? (w, p, st, e) -> clientTick.accept((Head) e) : null; }
    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) {
        if (!who.isSecondaryUseActive()) return super.useWithoutItem(s, l, p, who, h);
        if (who instanceof ServerPlayer q && !Touch.held(who)) { HELD.put(q.getUUID(), p.immutable()); q.displayClientMessage(Component.translatable("hud.monolith_f35b.light_held"), true); l.playSound(null, p, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.4f, 1.4f); }
        return InteractionResult.SUCCESS;
    }

    // ------------------------------------------------------------------ who turns it
    private static final Map<UUID, BlockPos> HELD = new HashMap<>();
    /** All that stand in land that is loaded, so that a camera finds them. */
    private static final Map<Level, Set<BlockPos>> ALL = Collections.synchronizedMap(new WeakHashMap<>());

    private static void held(net.minecraft.server.MinecraftServer s) {
        for (Iterator<Map.Entry<UUID, BlockPos>> i = HELD.entrySet().iterator(); i.hasNext(); ) {
            var e = i.next(); ServerPlayer p = s.getPlayerList().getPlayer(e.getKey()); BlockPos at = e.getValue();
            if (p == null || !p.isAlive() || !(p.level() instanceof ServerLevel l) || p.isPassenger() || p.getEyePosition().distanceTo(Vec3.atCenterOf(at)) > 5.5 || !(l.getBlockState(at).getBlock() instanceof Searchlight)) { i.remove(); continue; }
            if (!p.isShiftKeyDown()) { i.remove(); p.displayClientMessage(Component.translatable("hud.monolith_f35b.light_set"), true); continue; }
            aim(l, at, sight(l, p, p.getEyePosition(), p.getLookAngle(), at));
        }
    }
    /** What lies where an eye looks; its own lamp right before it does not count. */
    private static Vec3 sight(ServerLevel l, net.minecraft.world.entity.Entity by, Vec3 eye, Vec3 look, BlockPos own) {
        BlockHitResult h = l.clip(new ClipContext(eye, eye.add(look.scale(SIGHT)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by)); Vec3 far = eye.add(look.scale(SIGHT));
        return h.getType() == HitResult.Type.MISS || h.getBlockPos().equals(own) || h.getLocation().distanceTo(eye) < 2.5 ? far : h.getLocation();
    }
    /** Turns it so that its light falls there. */
    public static boolean aim(ServerLevel l, BlockPos p, Vec3 to) {
        BlockState s = l.getBlockState(p); if (!(s.getBlock() instanceof Searchlight b)) return false; if (!s.getValue(FREE)) { s = s.setValue(FREE, true); l.setBlock(p, s, 3); }
        if (!(l.getBlockEntity(p) instanceof Head h)) return false; Vec3 d = to.subtract(h.eye()); double flat = Math.hypot(d.x, d.z); if (d.lengthSqr() < 1e-4) return false;
        float yaw = flat < 1e-3 ? h.yaw : (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = Mth.clamp((float) -Math.toDegrees(Math.atan2(d.y, flat)), -88, 62);
        if (Math.abs(Mth.wrapDegrees(yaw - h.yaw)) < .15f && Math.abs(pitch - h.pitch) < .15f) return true; h.yaw = yaw; h.pitch = pitch; h.setChanged(); l.sendBlockUpdated(p, s, s, 2); return true;
    }
    /** From the picture of a camera: every searchlight near it is switched and sent where the camera looks. How many there are. */
    public static int lead(ServerLevel l, Vec3 eye, Vec3 look, boolean on, boolean first) {
        BlockPos c = BlockPos.containing(eye); Set<BlockPos> set = new HashSet<>(ALL.getOrDefault(l, Set.of())); if (first) for (BlockPos q : BlockPos.betweenClosed(c.offset(-10, -8, -10), c.offset(10, 8, 10))) if (l.isLoaded(q) && l.getBlockState(q).getBlock() instanceof Searchlight) set.add(q.immutable());
        List<BlockPos> near = new ArrayList<>(); for (BlockPos q : set) if (q.closerThan(c, NEAR) && l.isLoaded(q) && l.getBlockState(q).getBlock() instanceof Searchlight) near.add(q); near.sort(java.util.Comparator.comparingDouble(q -> q.distSqr(c))); if (near.size() > 8) near = near.subList(0, 8);
        BlockHitResult h = l.clip(new ClipContext(eye.add(look.scale(.6)), eye.add(look.scale(SIGHT)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())); Vec3 to = h.getType() == HitResult.Type.MISS ? eye.add(look.scale(SIGHT)) : h.getLocation();
        for (BlockPos q : near) { BlockState s = l.getBlockState(q); if (s.getValue(Army.LIT) != on) l.setBlock(q, s.setValue(Army.LIT, on), 3); if (on) aim(l, q, to); } return near.size();
    }

    public static final class Head extends BlockEntity {
        /** Which way it looks, in the degrees of the game: nought is south, and down is more than nought. */
        public float yaw, pitch;
        /** On the client: where it is on its way there, now and a tick ago. */
        public float yawAt = Float.NaN, yawWas, pitchAt, pitchWas;
        public Head(BlockPos p, BlockState s) { super(HEAD, p, s); yaw = s.hasProperty(Army.FACING) ? s.getValue(Army.FACING).toYRot() : 0; }
        public boolean big() { return getBlockState().getBlock() instanceof Searchlight b && b.big; }
        public boolean lit() { return getBlockState().hasProperty(Army.LIT) && getBlockState().getValue(Army.LIT); }
        public boolean free() { return getBlockState().hasProperty(FREE) && getBlockState().getValue(FREE); }
        /** The pin on which it swings. */
        public double high() { return big() ? .98 : .54; }
        public Vec3 eye() { return Vec3.atBottomCenterOf(worldPosition).add(0, high(), 0); }
        /** The client's step towards what the server has said. */
        public void step() {
            if (Float.isNaN(yawAt)) { yawAt = yawWas = yaw; pitchAt = pitchWas = pitch; return; } yawWas = yawAt; pitchWas = pitchAt; float d = Mth.wrapDegrees(yaw - yawAt), e = pitch - pitchAt; yawAt += Mth.clamp(d * .45f, -14, 14); pitchAt += Mth.clamp(e * .45f, -14, 14);
            if (yawAt > 360 || yawAt < -360) { float q = 360 * Math.signum(yawAt); yawAt -= q; yawWas -= q; }
        }
        @Override public void setLevel(Level l) { super.setLevel(l); if (!l.isClientSide()) ALL.computeIfAbsent(l, k -> Collections.synchronizedSet(new HashSet<>())).add(worldPosition.immutable()); }
        @Override public void setRemoved() { super.setRemoved(); if (level != null && !level.isClientSide()) { Set<BlockPos> s = ALL.get(level); if (s != null) s.remove(worldPosition); } }
        @Override protected void loadAdditional(ValueInput n) { super.loadAdditional(n); yaw = n.getFloatOr("yaw", yaw); pitch = n.getFloatOr("pitch", 0); }
        @Override protected void saveAdditional(ValueOutput o) { super.saveAdditional(o); o.putFloat("yaw", yaw); o.putFloat("pitch", pitch); }
        @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
    }
}
