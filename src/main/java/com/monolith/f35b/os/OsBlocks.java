package com.monolith.f35b.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.block.Army;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Consumer;

/** The pocket computer, the desks, the radio set, the screen on the wall and the camera. */
public final class OsBlocks {
    public static Item PDA;
    public static BlockEntityType<Caster> CASTER;
    /** Set by the client: open the pocket computer, a desk, a set. */
    public static Runnable openPda = () -> { };
    public static Consumer<BlockPos> openDesk = p -> { };
    public static Consumer<Caster> openSet = c -> { }, clientTick = c -> { };
    /** Set by the client: look out of the camera that stands here. */
    public static Consumer<BlockPos> openCam = p -> { };

    public static void init() {
        PDA = Registry.register(BuiltInRegistries.ITEM, MonolithF35B.id("pda"), new Pda(new Item.Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, MonolithF35B.id("pda")))));
        CASTER = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, MonolithF35B.id("caster"), FabricBlockEntityTypeBuilder.create(Caster::new, Army.BLOCKS.values().stream().filter(b -> b instanceof SetBlock).toArray(Block[]::new)).build());
        OsServer.init();
    }

    public static class Pda extends Item {
        public Pda(Properties p) { super(p); }
        @Override public InteractionResult use(Level l, Player p, InteractionHand h) { if (l.isClientSide()) openPda.run(); return InteractionResult.SUCCESS; }
    }
    /** Anything with a keyboard. */
    public static class Desk extends Army.Turned {
        public Desk(Properties p, VoxelShape[] s) { super(p, s); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) { if (l.isClientSide()) openDesk.accept(p); return InteractionResult.SUCCESS; }
    }
    /** A radio, or one panel of a television wall. */
    public static class SetBlock extends Army.Turned implements EntityBlock {
        public final boolean tv;
        public SetBlock(Properties p, VoxelShape[] s, boolean tv) { super(p, s); this.tv = tv; }
        @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Caster(p, s); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) { if (l.isClientSide() && l.getBlockEntity(p) instanceof Caster c) openSet.accept(c); return InteractionResult.SUCCESS; }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return l.isClientSide() && t == CASTER ? (w, p, st, e) -> clientTick.accept((Caster) e) : null; }
    }
    public static class CamBlock extends Army.Turned {
        public CamBlock(Properties p, VoxelShape[] s) { super(p, s); }
        @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) { Direction d = c.getClickedFace(); return d.getAxis().isHorizontal() ? defaultBlockState().setValue(Army.FACING, d) : super.getStateForPlacement(c); }
        @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity who, ItemStack i) { if (who instanceof ServerPlayer q) OsServer.camera(q, p, s.getValue(Army.FACING).toYRot()); }
        @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos p, boolean moved) { OsServer.noCamera(l, p); super.affectNeighborsAfterRemoval(s, l, p, moved); }
    }

    /** A camera on three legs. It looks where whoever put it down was looking; a hand on it shows its picture. Photographs and films are taken out of it from the pocket computer. */
    public static class Tripod extends CamBlock {
        public Tripod(Properties p, VoxelShape[] s) { super(p, s); }
        @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) { return defaultBlockState().setValue(Army.FACING, c.getHorizontalDirection()); }
        @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity who, ItemStack i) { if (who instanceof ServerPlayer q) OsServer.camera(q, p, s.getValue(Army.FACING).toYRot(), true); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) { if (l.isClientSide()) openCam.accept(p); return InteractionResult.SUCCESS; }
    }

    /** What a set is tuned to. A wall of panels listens to the one in its lower corner. */
    public static class Caster extends BlockEntity {
        public String station = ""; public boolean on; public float volume = 0.7f;
        /** Client: the picture this panel begins, in panels; nothing for the ones it covers. */
        public int wide = 1, high = 1; public boolean corner = true;
        public Caster(BlockPos p, BlockState s) { super(CASTER, p, s); }
        public boolean tv() { return getBlockState().getBlock() instanceof SetBlock b && b.tv; }
        @Override protected void loadAdditional(ValueInput n) { super.loadAdditional(n); station = n.getStringOr("station", ""); on = n.getBooleanOr("on", false); volume = n.getFloatOr("volume", 0.7f); }
        @Override protected void saveAdditional(ValueOutput o) { super.saveAdditional(o); o.putString("station", station); o.putBoolean("on", on); o.putFloat("volume", volume); }
        @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }

        static void order(ServerPlayer p, CompoundTag t) {
            BlockPos at = BlockPos.of(t.getLongOr("pos", 0));
            if (!p.blockPosition().closerThan(at, 16) || !p.level().isLoaded(at) || !p.mayBuild() || !(p.level().getBlockEntity(at) instanceof Caster c)) return;
            String s = t.getStringOr("s", ""); if (s.length() > 120) return;
            c.station = s; c.on = t.getBooleanOr("on", false); float v = t.getFloatOr("v", 0.7f); c.volume = Float.isFinite(v) ? Math.max(0, Math.min(1, v)) : 0.7f;
            c.setChanged(); p.level().sendBlockUpdated(at, c.getBlockState(), c.getBlockState(), 3);
        }
        /** Which way along a wall is right for whoever looks at it. */
        private static Direction right(BlockState s) { return s.getValue(Army.FACING).getCounterClockWise(); }
        private boolean same(BlockPos p) { return level.isLoaded(p) && level.getBlockState(p) == getBlockState(); }
        /** The lowest left panel of this wall. */
        public BlockPos root() {
            BlockPos p = worldPosition; Direction r = right(getBlockState());
            for (int i = 0; i < 16 && same(p.below()); i++) p = p.below();
            for (int i = 0; i < 16 && same(p.relative(r.getOpposite())); i++) p = p.relative(r.getOpposite());
            return p;
        }
        public void measure() {
            BlockPos r = root(); corner = r.equals(worldPosition); if (!corner) return;
            Direction d = right(getBlockState()); int w = 1, h = 1;
            while (w < 16 && same(r.relative(d, w))) w++;
            up: while (h < 9) { for (int i = 0; i < w; i++) if (!same(r.relative(d, i).above(h))) break up; h++; }
            wide = w; high = h;
        }
    }
    private OsBlocks() { }
}
