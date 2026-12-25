package com.monolith.f35b.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.block.Army;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Panels that grow together: pictures of any size, and doors of any size with a picture on them. Every panel knows the settings of the whole; the lowest left one speaks for it. */
public final class Walls {
    public static BlockEntityType<Panel> PANEL;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final int WIDE = 12, HIGH = 8;
    /** Set by the client. */
    public static Consumer<Panel> openPoster = p -> { }, openGate = p -> { }, askCode = p -> { }, clientTick = p -> { };

    static void init() {
        PANEL = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, MonolithF35B.id("panel"), FabricBlockEntityTypeBuilder.create(Panel::new, Army.BLOCKS.values().stream().filter(b -> b instanceof Poster).toArray(Block[]::new)).build());
    }

    // ------------------------------------------------------------------ which panels belong together
    private static Direction right(BlockState s) { return s.getValue(Army.FACING).getCounterClockWise(); }
    private static boolean same(BlockGetter l, BlockPos p, BlockState s) { BlockState o = l.getBlockState(p); return o.is(s.getBlock()) && o.getValue(Army.FACING) == s.getValue(Army.FACING); }
    public static BlockPos root(BlockGetter l, BlockPos p, BlockState s) {
        Direction r = right(s); for (int i = 0; i < HIGH && same(l, p.below(), s); i++) p = p.below();
        for (int i = 0; i < WIDE && same(l, p.relative(r.getOpposite()), s); i++) p = p.relative(r.getOpposite());
        return p;
    }
    /** Width and height from the root on; only a whole rectangle counts. */
    public static int[] size(BlockGetter l, BlockPos root, BlockState s) {
        Direction d = right(s); int w = 1, h = 1; while (w < WIDE && same(l, root.relative(d, w), s)) w++;
        up: while (h < HIGH) { for (int i = 0; i < w; i++) if (!same(l, root.relative(d, i).above(h), s)) break up; h++; }
        return new int[]{w, h};
    }
    private static List<Panel> all(Level l, BlockPos at, BlockState s) {
        BlockPos r = root(l, at, s); int[] n = size(l, r, s); List<Panel> o = new ArrayList<>(); for (int y = 0; y < n[1]; y++) for (int x = 0; x < n[0]; x++) if (l.getBlockEntity(r.relative(right(s), x).above(y)) instanceof Panel p) o.add(p);
        if (o.stream().noneMatch(p -> p.getBlockPos().equals(at)) && l.getBlockEntity(at) instanceof Panel p) o.add(p);
        return o;
    }

    /** A picture on the wall. */
    public static class Poster extends Army.Turned implements EntityBlock {
        public Poster(Properties p, VoxelShape[] s) { super(p, s); }
        @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Panel(p, s); }
        @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) {
            // against a panel it carries on that one, otherwise it hangs on the wall that was clicked
            BlockState o = c.getLevel().getBlockState(c.getClickedPos().relative(c.getClickedFace().getOpposite())); Direction d = c.getClickedFace();
            if (o.is(this)) return defaultBlockState().setValue(Army.FACING, o.getValue(Army.FACING)); return d.getAxis().isHorizontal() && !(this instanceof Gate) ? defaultBlockState().setValue(Army.FACING, d) : super.getStateForPlacement(c);
        }
        @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity who, ItemStack i) {
            if (!(l instanceof ServerLevel) || !(l.getBlockEntity(p) instanceof Panel me)) return;
            Panel from = null; for (Direction d : new Direction[]{right(s), right(s).getOpposite(), Direction.DOWN, Direction.UP}) if (from == null && same(l, p.relative(d), s) && l.getBlockEntity(p.relative(d)) instanceof Panel q) from = q;
            if (from != null) me.set.merge(from.set); else if (who instanceof Player q) { me.set.putString("who", q.getStringUUID()); me.set.putString("whon", q.getGameProfile().name()); }
            me.send(); if (this instanceof Gate) { if (from != null && from.getBlockState().getValue(OPEN)) l.setBlock(p, l.getBlockState(p).setValue(OPEN, true), 3); OsServer.gates(l, p); }
        }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) { if (l.isClientSide() && l.getBlockEntity(root(l, p, s)) instanceof Panel c) openPoster.accept(c); return InteractionResult.SUCCESS; }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return l.isClientSide() && t == PANEL ? (w, p, st, e) -> clientTick.accept((Panel) e) : null; }
    }

    /** One plate of a sliding door. */
    public static class Gate extends Poster {
        private static final VoxelShape Z = Shapes.box(0, 0, 0.375, 1, 1, 0.625), X = Shapes.box(0.375, 0, 0, 0.625, 1, 1);
        public Gate(Properties p, VoxelShape[] s) { super(p.dynamicShape(), s); registerDefaultState(defaultBlockState().setValue(OPEN, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(OPEN); }
        @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            boolean z = s.getValue(Army.FACING).getAxis() == Direction.Axis.Z; if (!s.getValue(OPEN)) return z ? Z : X;
            // open: only the edge that peeps out of the wall can still be touched
            Direction r = right(s); boolean a = !same(l, p.relative(r.getOpposite()), s), b = !same(l, p.relative(r), s); if (!a && !b) return Shapes.empty(); Direction d = a ? r.getOpposite() : r; double e = 0.13;
            return switch (d) { case WEST -> Shapes.box(0, 0, 0.375, e, 1, 0.625); case EAST -> Shapes.box(1 - e, 0, 0.375, 1, 1, 0.625); case NORTH -> Shapes.box(0.375, 0, 0, 0.625, 1, e); default -> Shapes.box(0.375, 0, 1 - e, 0.625, 1, 1); };
        }
        @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(OPEN) ? Shapes.empty() : getShape(s, l, p, c); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) {
            if (!(l.getBlockEntity(root(l, p, s)) instanceof Panel g)) return InteractionResult.PASS;
            if (who.isSecondaryUseActive() && g.owns(who)) { if (l.isClientSide()) openGate.accept(g); return InteractionResult.SUCCESS; }
            if (who instanceof ServerPlayer sp) { if (s.getValue(OPEN) || g.opens(sp)) swing(l, p, !s.getValue(OPEN), false); else if (g.lock() == CODE) { CompoundTag t = new CompoundTag(); t.putLong("pos", g.getBlockPos().asLong()); OsServer.tell(sp, "code", t); } else { OsServer.note(sp, g.lock() == OWNER ? "Заперто. Хозяин: " + g.set.getStringOr("whon", "?") : "Заперто. Нужна частота хозяина", g.lock() == OWNER ? "Locked. Owner: " + g.set.getStringOr("whon", "?") : "Locked. You need the frequency of the owner"); l.playSound(null, p, net.minecraft.sounds.SoundEvents.VAULT_INSERT_ITEM_FAIL, SoundSource.BLOCKS, 0.8f, 0.8f); } }
            return InteractionResult.SUCCESS;
        }
        @Override protected void neighborChanged(BlockState s, Level l, BlockPos p, Block b, Orientation o, boolean moved) {
            super.neighborChanged(s, l, p, b, o, moved); if (l.isClientSide() || b == this || !(l.getBlockEntity(root(l, p, s)) instanceof Panel g)) return;
            boolean on = false; for (Panel q : all(l, p, s)) if (l.hasNeighborSignal(q.getBlockPos())) on = true;
            if (on != g.set.getBooleanOr("red", false)) { for (Panel q : all(l, p, s)) { q.set.putBoolean("red", on); q.setChanged(); } swing(l, p, on, true); }
        }
        @Override protected void tick(BlockState s, ServerLevel l, BlockPos p, net.minecraft.util.RandomSource r) {
            if (!s.getValue(OPEN)) return; if (!clear(l, p, s)) { l.scheduleTick(p, this, 20); return; } swing(l, p, false, false);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos p, boolean moved) { super.affectNeighborsAfterRemoval(s, l, p, moved); OsServer.gates(l, p); }
    }
    public static final int ALL = 0, CODE = 1, OWNER = 2, FREQ = 3;

    /** Nobody stands in the opening. */
    private static boolean clear(Level l, BlockPos p, BlockState s) { BlockPos r = root(l, p, s); int[] n = size(l, r, s); BlockPos e = r.relative(right(s), n[0] - 1).above(n[1] - 1); return l.getEntities((net.minecraft.world.entity.Entity) null, net.minecraft.world.phys.AABB.encapsulatingFullBlocks(r, e).deflate(0.1, 0, 0.1), x -> x instanceof LivingEntity || x instanceof com.monolith.f35b.entity.Heavy).isEmpty(); }
    /** Opens or shuts all plates at once. */
    static void swing(Level l, BlockPos p, boolean open, boolean wire) {
        BlockState s = l.getBlockState(p); if (!(s.getBlock() instanceof Gate) || s.getValue(OPEN) == open) return; if (!open && !clear(l, p, s)) { if (!wire) l.scheduleTick(p, s.getBlock(), 20); return; }
        BlockPos r = root(l, p, s); List<Panel> all = all(l, p, s); for (Panel q : all) l.setBlock(q.getBlockPos(), q.getBlockState().setValue(OPEN, open), 2 | 16);
        int n = all.size(); l.playSound(null, r, MonolithF35B.SND_GATE, SoundSource.BLOCKS, n > 6 ? 1.4f : 0.8f, n > 12 ? 0.75f : n > 4 ? 0.95f : 1.25f);
        if (open && !wire && l.getBlockEntity(r) instanceof Panel g && g.set.getIntOr("auto", 0) > 0) l.scheduleTick(r, s.getBlock(), g.set.getIntOr("auto", 0) * 20);
    }

    public static class Panel extends BlockEntity {
        /** Pictures "pics", "sec" for each, "fit", "frame", "glow"; a door also "style", "mode", "lock", "pin", "auto", "name"; "who" put it up. */
        public final CompoundTag set = new CompoundTag();
        // client: size of the whole when this panel is its corner; how far the door is open
        public int wide = 1, high = 1; public boolean corner = true; public float open, openOld; boolean measured;
        public Panel(BlockPos p, BlockState s) { super(PANEL, p, s); }
        public boolean gate() { return getBlockState().getBlock() instanceof Gate; }
        public int lock() { return set.getIntOr("lock", 0); }
        public String[] pics() { String s = set.getStringOr("pics", ""); return s.isEmpty() ? new String[0] : s.split(","); }
        public boolean owns(Player p) { String w = set.getStringOr("who", ""); return w.isEmpty() || w.equals(p.getStringUUID()) || (p instanceof ServerPlayer sp ? com.monolith.f35b.suit.Staff.commander(sp) : p.hasInfiniteMaterials()); }
        boolean opens(ServerPlayer p) { return switch (lock()) { case CODE -> set.getStringOr("who", "").equals(p.getStringUUID()); case OWNER -> set.getStringOr("who", "").equals(p.getStringUUID()); case FREQ -> set.getStringOr("who", "").equals(p.getStringUUID()) || OsServer.sameFreq(set.getStringOr("who", ""), p); default -> true; }; }
        private static final String[] SHOWN = {"pics", "fit", "frame", "style", "name", "who", "whon"}, NUMBERS = {"sec", "fit", "frame", "style", "mode", "lock", "auto"};
        @Override protected void loadAdditional(ValueInput n) { super.loadAdditional(n); n.read("set", CompoundTag.CODEC).ifPresent(t -> { for (String k : List.copyOf(set.keySet())) set.remove(k); set.merge(t); }); }
        @Override protected void saveAdditional(ValueOutput o) { super.saveAdditional(o); o.store("set", CompoundTag.CODEC, set); }
        @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        /** The code itself stays on the server. */
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = saveWithoutMetadata(r); t.getCompound("set").ifPresent(s -> { if (s.contains("pin")) { s.remove("pin"); s.putBoolean("haspin", true); } }); return t; }
        void send() { setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2); }
        public void measure() { BlockPos r = root(level, worldPosition, getBlockState()); corner = r.equals(worldPosition); if (corner) { int[] n = size(level, r, getBlockState()); wide = n[0]; high = n[1]; } if (!measured) { measured = true; open = openOld = gate() && getBlockState().getValue(OPEN) ? 1 : 0; } }

        /** From the screen of the owner: everything that may be set, checked. */
        static void order(ServerPlayer p, CompoundTag t) {
            BlockPos at = BlockPos.of(t.getLongOr("pos", 0)); Level l = p.level(); if (!p.blockPosition().closerThan(at, 16) || !l.isLoaded(at) || !(l.getBlockEntity(at) instanceof Panel c)) return;
            if (!c.owns(p) || !p.mayBuild()) { OsServer.note(p, "Это повесил " + c.set.getStringOr("whon", "?"), "This belongs to " + c.set.getStringOr("whon", "?")); return; }
            String pics = t.getStringOr("pics", ""); if (!Art.sane(pics)) return; CompoundTag n = new CompoundTag(); n.putString("pics", pics); for (String k : NUMBERS) n.putInt(k, Math.max(0, Math.min(k.equals("sec") || k.equals("auto") ? 60 : 15, t.getIntOr(k, 0)))); n.putBoolean("glow", t.getBooleanOr("glow", false));
            n.putString("name", OsServer.clean(t.getStringOr("name", ""), 24)); String pin = t.getStringOr("pin", ""); if (pin.matches("\\d{3,6}")) n.putString("pin", pin); if (n.getIntOr("lock", 0) == CODE && !n.contains("pin") && !c.set.contains("pin")) { OsServer.note(p, "Для замка с кодом нужен код: от 3 до 6 цифр", "A code lock needs a code of 3 to 6 digits"); n.putInt("lock", OWNER); }
            for (Panel q : all(l, at, c.getBlockState())) { q.set.merge(n); q.send(); } if (c.gate()) OsServer.gates(l, at);
        }
        /** Somebody has typed a code. */
        static void code(ServerPlayer p, CompoundTag t) {
            BlockPos at = BlockPos.of(t.getLongOr("pos", 0)); Level l = p.level(); if (!p.blockPosition().closerThan(at, 14) || !l.isLoaded(at) || !(l.getBlockEntity(at) instanceof Panel c) || !c.gate()) return;
            long now = l.getGameTime(); if (now < c.wait) return; c.wait = now + 20;
            boolean ok = c.set.getStringOr("pin", "-").equals(t.getStringOr("pin", "")); l.playSound(null, at, ok ? net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value() : net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8f, ok ? 1.6f : 0.6f);
            if (ok) swing(l, at, true, false); else OsServer.note(p, "Код не подошёл", "Wrong code");
        }
        private long wait;
    }
    private Walls() { }
}
