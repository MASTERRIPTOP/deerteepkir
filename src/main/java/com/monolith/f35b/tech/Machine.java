package com.monolith.f35b.tech;

import com.monolith.f35b.block.Army;
import com.monolith.f35b.os.OsServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The three machines of the chip line: the crystal furnace grows wafers, the lithograph prints chips on them, the bench puts chips on boards.
 * The fourth is the smelter: twice the metal out of raw ore, and alloys straight into the parts the assembly shop asks for.
 * A machine is told what to make from its window: it takes the material from the pockets of whoever asked and from the chests that touch it,
 * works for its time and puts the goods into the chest below, or keeps them until somebody comes for them.
 * Told to repeat, it goes on by itself for as long as the chests beside it have what it needs: with hoppers that is a production line.
 */
public final class Machine {
    public static final int FURNACE = 0, LITHO = 1, BENCH = 2, SMELTER = 3, /** Shells, belts, missiles and bombs: what it makes stands in rounds.txt. */ PRESS = 4;
    public static final String[] ID = {"crystal_furnace", "lithograph", "chip_bench", "smelter", "shell_press"};
    /** As much as it keeps inside before it stops and waits to be emptied. */
    public static final int FULL = 256, MOST = 64;

    private Machine() { }

    public static class Stand extends Army.Turned implements EntityBlock {
        public final int kind;
        public Stand(Properties p, int kind) { super(p, null); this.kind = kind; }
        @Override protected BlockState first(BlockState s) { return s.setValue(Army.LIT, false); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> b) { b.add(Army.FACING, Army.LIT); }
        @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Works(p, s); }
        @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, net.minecraft.world.entity.LivingEntity who, ItemStack i) { if (who instanceof ServerPlayer q && l.getBlockEntity(p) instanceof Works w) { w.owner = q.getStringUUID(); w.setChanged(); } }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) { if (l.isClientSide()) Tech.openMachine.accept(p); return InteractionResult.SUCCESS; }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return !l.isClientSide() && t == Tech.WORKS ? (w, p, st, e) -> ((Works) e).tick((ServerLevel) w) : null; }
    }

    /** What a machine is doing and what lies in it. */
    public static class Works extends BlockEntity {
        /** The recipe in hand, how many more times after this one, ticks left of this one and of what it began with; the recipe to repeat. */
        public String job = "", auto = "", owner = ""; public int times, left, total;
        /** Finished goods by their names. */
        public final Map<String, Integer> out = new LinkedHashMap<>();
        private int beat;

        public Works(BlockPos p, BlockState s) { super(Tech.WORKS, p, s); }
        public int kind() { return getBlockState().getBlock() instanceof Stand b ? b.kind : 0; }
        public int inside() { int n = 0; for (int k : out.values()) n += k; return n; }

        @Override
        protected void loadAdditional(ValueInput n) {
            super.loadAdditional(n);
            owner = n.getStringOr("owner", ""); job = n.getStringOr("job", ""); auto = n.getStringOr("auto", ""); times = n.getIntOr("times", 0); left = n.getIntOr("left", 0); total = n.getIntOr("total", 0);
            out.clear();
            for (String s : n.getStringOr("out", "").split(";")) { int e = s.lastIndexOf('='); if (e > 0) try { out.put(s.substring(0, e), Integer.parseInt(s.substring(e + 1))); } catch (NumberFormatException x) { /* a line nobody can read is no goods */ } }
        }
        @Override
        protected void saveAdditional(ValueOutput o) {
            super.saveAdditional(o);
            o.putString("owner", owner); o.putString("job", job); o.putString("auto", auto); o.putInt("times", times); o.putInt("left", left); o.putInt("total", total);
            StringBuilder b = new StringBuilder(); out.forEach((k, v) -> b.append(k).append('=').append(v).append(';'));
            o.putString("out", b.toString());
        }
        @Override public void preRemoveSideEffects(BlockPos p, BlockState s) { if (level != null && !level.isClientSide()) spill(); }
        private void spill() {
            out.forEach((id, n) -> { Item i = BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElse(null); for (int k = n; i != null && k > 0; k -= 64) Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, new ItemStack(i, Math.min(64, k))); });
            out.clear();
        }

        // -------------------------------------------------------------- material
        /** The chests that touch it on the sides and on top; the one below is for what it makes. */
        private List<Container> beside() {
            List<Container> l = new ArrayList<>();
            for (Direction d : Direction.values()) { if (d == Direction.DOWN) continue; Container c = HopperBlockEntity.getContainerAt(level, worldPosition.relative(d)); if (c != null && !l.contains(c)) l.add(c); }
            return l;
        }
        private List<Container> stores(ServerPlayer p) { List<Container> l = new ArrayList<>(); if (p != null) l.add(p.getInventory()); l.addAll(beside()); return l; }
        /** Armour that is worn and the thing in the other hand are not material. */
        private static int size(Container c) { return c instanceof net.minecraft.world.entity.player.Inventory ? 36 : c.getContainerSize(); }
        static Map<Item, Integer> count(List<Container> from) {
            Map<Item, Integer> m = new LinkedHashMap<>();
            for (Container c : from) for (int i = 0, n = size(c); i < n; i++) { ItemStack s = c.getItem(i); if (!s.isEmpty()) m.merge(s.getItem(), s.getCount(), Integer::sum); }
            return m;
        }
        private static boolean enough(Map<Item, Integer> have, Tech.Recipe r, int n) { for (var e : r.cost().entrySet()) if (have.getOrDefault(e.getKey(), 0) < e.getValue() * n) return false; return true; }
        private static void take(List<Container> from, Tech.Recipe r, int n) {
            Map<Item, Integer> need = new LinkedHashMap<>(); r.cost().forEach((i, k) -> need.put(i, k * n));
            for (Container c : from) {
                boolean touched = false;
                for (int i = 0, m = size(c); i < m; i++) {
                    ItemStack s = c.getItem(i); int want = s.isEmpty() ? 0 : need.getOrDefault(s.getItem(), 0);
                    if (want <= 0) continue;
                    int k = Math.min(want, s.getCount()); need.put(s.getItem(), want - k); c.removeItem(i, k); touched = true;
                }
                if (touched) c.setChanged();
            }
        }

        // -------------------------------------------------------------- work
        /** An order from the window. @return false when the material is short or it is busy */
        boolean order(ServerPlayer p, String id, int n) {
            Tech.Recipe r = Tech.RECIPES.get(id);
            if (r == null || r.machine() != kind() || !job.isEmpty() || n < 1 || n > MOST || inside() >= FULL) return false;
            if (!p.hasInfiniteMaterials()) { List<Container> from = stores(p); if (!enough(count(from), r, n)) return false; take(from, r, n); }
            begin(r, n, p.hasInfiniteMaterials());
            level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5f, 0.8f);
            return true;
        }
        private void begin(Tech.Recipe r, int n, boolean quick) {
            job = r.id(); times = n - 1; total = left = quick ? 20 : r.seconds() * 20;
            lit(true); changed();
        }
        private void lit(boolean on) { BlockState s = getBlockState(); if (s.hasProperty(Army.LIT) && s.getValue(Army.LIT) != on) level.setBlock(worldPosition, s.setValue(Army.LIT, on), 3); }
        private void changed() { setChanged(); }

        void tick(ServerLevel l) {
            if (!job.isEmpty()) {
                Tech.Recipe r = Tech.RECIPES.get(job);
                if (r == null) { job = ""; times = 0; lit(false); changed(); return; }
                if (++beat % 30 == 0) l.playSound(null, worldPosition, kind() == FURNACE || kind() == SMELTER ? SoundEvents.BLASTFURNACE_FIRE_CRACKLE : kind() == LITHO ? SoundEvents.BEACON_AMBIENT : SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, kind() == SMELTER ? 0.7f : 0.35f, kind() == BENCH ? 1.6f : kind() == SMELTER ? 0.8f : 1.1f);
                if (kind() == SMELTER && beat % 6 == 0) {                                      // its stack smokes while it works, and now and then a spark flies
                    double x = worldPosition.getX() + 0.5, y = worldPosition.getY() + 1.95, z = worldPosition.getZ() + 0.5;
                    l.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, 1, 0.06, 0.05, 0.06, 0.012);
                    if (beat % 24 == 0) l.sendParticles(net.minecraft.core.particles.ParticleTypes.LAVA, x, y - 0.1, z, 1, 0.05, 0, 0.05, 0);
                }
                if (--left > 0) return;
                give(l, r.out(), r.count());
                if (times > 0 && inside() < FULL) { times--; left = total; changed(); return; }
                job = ""; times = 0;
                l.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.5f, 1.4f);
                if (!again(l)) lit(false);
                changed();
                return;
            }
            if (!auto.isEmpty() && ++beat % 20 == 0) again(l);
        }
        /** Told to repeat: the next one from what the chests beside it hold. */
        private boolean again(ServerLevel l) {
            Tech.Recipe r = Tech.RECIPES.get(auto);
            if (r == null || r.machine() != kind() || inside() >= FULL) return false;
            List<Container> from = beside();
            if (!enough(count(from), r, 1)) return false;
            take(from, r, 1); begin(r, 1, false);
            return true;
        }
        /** Into the chest below, and what does not go in stays here. */
        private void give(ServerLevel l, Item what, int n) {
            ItemStack s = new ItemStack(what, n);
            Container below = HopperBlockEntity.getContainerAt(l, worldPosition.below());
            if (below != null) s = HopperBlockEntity.addItem(null, below, s, Direction.UP);
            if (!s.isEmpty()) out.merge(BuiltInRegistries.ITEM.getKey(what).toString(), s.getCount(), Integer::sum);
        }
        void collect(ServerPlayer p) {
            if (out.isEmpty()) return;
            out.forEach((id, n) -> { Item i = BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElse(null); for (int k = n; i != null && k > 0; k -= 64) { ItemStack s = new ItemStack(i, Math.min(64, k)); if (!p.getInventory().add(s)) p.drop(s, false); } });
            out.clear(); changed();
            level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5f, 1f);
        }

        /** What the window shows: the work in hand, the goods inside, and how much of every material is within reach. */
        void show(ServerPlayer p) {
            CompoundTag t = new CompoundTag();
            t.putLong("pos", worldPosition.asLong()); t.putInt("kind", kind()); t.putString("job", job); t.putString("auto", auto); t.putInt("times", times); t.putInt("left", left); t.putInt("total", total);
            StringBuilder o = new StringBuilder(); out.forEach((k, v) -> o.append(k).append('=').append(v).append(';')); t.putString("out", o.toString());
            Map<Item, Integer> have = count(stores(p)); List<Integer> ids = new ArrayList<>(), n = new ArrayList<>();
            for (Tech.Recipe r : Tech.of(kind())) for (Item i : r.cost().keySet()) { int id = BuiltInRegistries.ITEM.getId(i); if (!ids.contains(id)) { ids.add(id); n.add(have.getOrDefault(i, 0)); } }
            t.putIntArray("ids", ids.stream().mapToInt(Integer::intValue).toArray()); t.putIntArray("n", n.stream().mapToInt(Integer::intValue).toArray());
            t.putBoolean("mine", Tech.may(p, owner)); t.putBoolean("free", p.hasInfiniteMaterials()); t.putBoolean("below", HopperBlockEntity.getContainerAt(level, worldPosition.below()) != null);
            OsServer.tell(p, "tech.works", t);
        }
    }

    static void hear(ServerPlayer p, String op, CompoundTag t) {
        BlockPos at = BlockPos.of(t.getLongOr("pos", 0));
        if (!p.blockPosition().closerThan(at, 8) || !p.level().isLoaded(at) || !(p.level().getBlockEntity(at) instanceof Works w)) return;
        if (!op.equals("poll") && !Tech.may(p, w.owner)) { Tech.notYours(p); w.show(p); return; }
        switch (op) {
            case "make" -> w.order(p, t.getStringOr("id", ""), t.getIntOr("n", 1));
            case "auto" -> { String id = t.getStringOr("id", ""); Tech.Recipe r = Tech.RECIPES.get(id); w.auto = r != null && r.machine() == w.kind() && !id.equals(w.auto) ? id : ""; w.setChanged(); }
            case "take" -> w.collect(p);
            default -> { }
        }
        w.show(p);
    }
}
