package com.monolith.f35b.space;

import com.monolith.f35b.MonolithF35B;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The launch pad: a thing in the hand that becomes a table over a trench for the fire, a tower with arms, tanks and lamps, all of real blocks, laid one after another. */
public final class Cosmodrome {
    /** Half of the square it needs, and how high the sky over it has to be free. */
    public static final int HALF = 9, HIGH = 33;
    private static Map<BlockPos, BlockState> plan;
    private Cosmodrome() { }

    private static void put(Map<BlockPos, BlockState> m, int x, int y, int z, Block b) { m.put(new BlockPos(x, y, z), b.defaultBlockState()); }
    private static void fill(Map<BlockPos, BlockState> m, int x0, int y0, int z0, int x1, int y1, int z1, Block b) { for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) put(m, x, y, z, b); }
    /** The arms between the tower and the rocket: they open when the engines light. */
    public static final int[] ARMS = {7, 14, 22};
    /** Where each block goes, from the middle of the pad; nought is the layer the rocket stands on, -1 the ground. */
    static Map<BlockPos, BlockState> plan() {
        if (plan != null) return plan; Map<BlockPos, BlockState> m = new LinkedHashMap<>();
        fill(m, -HALF, -1, -HALF, HALF, -1, HALF, Blocks.GRAY_CONCRETE); fill(m, -5, -1, -5, 5, -1, 5, Blocks.SMOOTH_STONE);
        for (int i = -HALF; i <= HALF; i++) { Block b = Math.floorMod(i, 4) < 2 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE; put(m, i, -1, -HALF, b); put(m, i, -1, HALF, b); put(m, -HALF, -1, i, b); put(m, HALF, -1, i, b); }
        // the trench for the fire: under the table and out to the south
        fill(m, -2, -4, -2, 2, -1, HALF - 1, Blocks.DEEPSLATE_BRICKS); fill(m, -1, -3, -1, 1, -1, HALF - 2, Blocks.AIR); for (int i = 0; i < 3; i++) fill(m, -1, -3, -1, 1, -3 + i, -1 + 2 - i, Blocks.DEEPSLATE_BRICKS); fill(m, -1, -3, -1, 1, -3, HALF - 2, Blocks.MAGMA_BLOCK); fill(m, -1, -2, -1, 1, -1, 1, Blocks.AIR);
        for (int z = 3; z <= HALF - 2; z++) for (int x : new int[]{-1, 0, 1}) put(m, x, -1, z, Blocks.IRON_BARS);
        // the table: four legs that hold it by the skirt
        for (int x : new int[]{-3, 3}) for (int z : new int[]{-3, 3}) { put(m, x, 0, z, Blocks.POLISHED_DEEPSLATE); put(m, x, 1, z, Blocks.YELLOW_CONCRETE); }
        // the tower: striped corners, bars between them, a floor every seven blocks, a ladder in the middle
        for (int y = 0; y <= 28; y++) {
            Block c = y / 4 % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE; for (int x : new int[]{5, 7}) for (int z : new int[]{-1, 1}) put(m, x, y, z, c);
            if (y % 7 == 0 && y > 0) { for (int x = 5; x <= 7; x++) for (int z = -1; z <= 1; z++) if (x != 6 || z != 0) if (x == 6 || z == 0) put(m, x, y, z, Blocks.SMOOTH_STONE); }
            else { put(m, 6, y, -1, Blocks.IRON_BARS); put(m, 6, y, 1, Blocks.IRON_BARS); if (y > 2) put(m, 5, y, 0, Blocks.IRON_BARS); }
            if (y % 7 != 0 || y == 0) put(m, 7, y, 0, Blocks.GRAY_CONCRETE); m.put(new BlockPos(6, y, 0), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        }
        fill(m, 5, 29, -1, 7, 29, 1, Blocks.SMOOTH_STONE); m.put(new BlockPos(6, 29, 0), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST)); put(m, 7, 28, 0, Blocks.GRAY_CONCRETE); put(m, 7, 30, 1, Blocks.SEA_LANTERN); put(m, 7, 30, -1, Blocks.LIGHTNING_ROD);
        for (int y : ARMS) for (int x = 2; x <= 4; x++) put(m, x, y, 0, x == 2 ? Blocks.YELLOW_CONCRETE : Blocks.GRAY_CONCRETE);
        // tanks of kerosene and oxygen, the bunker of the crew, floodlights
        fill(m, -8, 0, -7, -6, 3, -5, Blocks.WHITE_CONCRETE); put(m, -7, 4, -6, Blocks.IRON_BARS); fill(m, -8, 0, -3, -6, 3, -1, Blocks.LIGHT_BLUE_CONCRETE); put(m, -7, 4, -2, Blocks.IRON_BARS); fill(m, -8, 1, -7, -6, 1, -5, Blocks.ORANGE_CONCRETE); fill(m, -5, 0, -6, -4, 0, -6, Blocks.IRON_BARS); fill(m, -5, 0, -2, -4, 0, -2, Blocks.IRON_BARS);
        for (int x : new int[]{-8, 8}) for (int z : new int[]{-8, 8}) { for (int y = 0; y < 7; y++) put(m, x, y, z, Blocks.IRON_BARS); put(m, x, 7, z, Blocks.SEA_LANTERN); }
        return plan = m;
    }

    // ------------------------------------------------------------------ building
    private static final class Site { ServerLevel l; BlockPos at; Iterator<Map.Entry<BlockPos, BlockState>> left; Player by; }
    private static final List<Site> SITES = new ArrayList<>();
    static void clear() { SITES.clear(); }
    /** What is in the way of it here: a word for the hand, or null. */
    static String why(ServerLevel l, BlockPos at) {
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(); int bad = 0;
        for (int x = -HALF; x <= HALF; x++) for (int z = -HALF; z <= HALF; z++) {
            if (com.monolith.f35b.war.War.safe(l, q.set(at.getX() + x, at.getY(), at.getZ() + z))) return "pad_safe";
            BlockState g = l.getBlockState(q.set(at.getX() + x, at.getY() - 1, at.getZ() + z)); if (g.getCollisionShape(l, q).isEmpty()) bad++;
            for (int y = 0; y < HIGH; y++) { BlockState s = l.getBlockState(q.set(at.getX() + x, at.getY() + y, at.getZ() + z)); if (!s.isAir() && !s.canBeReplaced()) return "pad_tight"; }
        }
        if (bad > 40) return "pad_uneven"; for (var e : l.getEntitiesOfClass(RocketEntity.class, new AABB(at).inflate(22, 40, 22))) return "pad_near"; return null;
    }
    static void build(ServerLevel l, BlockPos at, Player by) {
        Site s = new Site(); s.l = l; s.at = at; s.by = by; List<Map.Entry<BlockPos, BlockState>> all = new ArrayList<>(plan().entrySet()); all.sort(Comparator.comparingInt(e -> e.getKey().getY())); s.left = all.iterator(); SITES.add(s);
    }
    /** Lays so many blocks a tick; when all lie, the table waits for a rocket. */
    public static void tick(MinecraftServer server) {
        for (Iterator<Site> i = SITES.iterator(); i.hasNext(); ) {
            Site s = i.next(); BlockPos last = null;
            for (int n = 0; n < 14 && s.left.hasNext(); n++) { var e = s.left.next(); BlockPos p = s.at.offset(e.getKey()); if (s.l.getBlockState(p).getDestroySpeed(s.l, p) < 0 && !s.l.getBlockState(p).isAir()) continue; s.l.setBlock(p, e.getValue(), 2 | 16); last = p; }
            if (last != null && s.l.getGameTime() % 3 == 0) { var t = s.l.getBlockState(last).getSoundType(); s.l.playSound(null, last, t.getPlaceSound(), SoundSource.BLOCKS, 0.9f, 0.9f); s.l.sendParticles(com.monolith.f35b.Fx.CLOUD, last.getX() + 0.5, last.getY() + 0.5, last.getZ() + 0.5, 4, 0.6, 0.3, 0.6, 0.02); }
            if (s.left.hasNext()) continue; i.remove(); RocketEntity r = new RocketEntity(MonolithF35B.ROCKET, s.l); r.place(s.at.getX() + 0.5, s.at.getY(), s.at.getZ() + 0.5, s.by); s.l.addFreshEntity(r); s.l.playSound(null, s.at, MonolithF35B.SND_RAMP, SoundSource.BLOCKS, 1.4f, 0.8f); if (s.by != null) RocketEntity.say(s.by, "pad_done");
        }
    }
    /** Takes down what still stands as it was built. */
    static void remove(ServerLevel l, BlockPos at) {
        for (var e : plan().entrySet()) { if (e.getKey().getY() < -1 || e.getValue().isAir()) continue; BlockPos p = at.offset(e.getKey()); if (l.getBlockState(p).is(e.getValue().getBlock())) l.setBlock(p, e.getKey().getY() == -1 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2 | 16); }
        for (var e : plan().entrySet()) if (e.getKey().getY() < -1 || e.getValue().isAir()) l.setBlock(at.offset(e.getKey()), Blocks.COARSE_DIRT.defaultBlockState(), 2 | 16);
    }
    /** The arms open before the start and close after it. */
    static void arms(ServerLevel l, BlockPos at, boolean closed) {
        for (var e : plan().entrySet()) { BlockPos k = e.getKey(); if (k.getZ() != 0 || k.getX() < 2 || k.getX() > 4) continue; boolean arm = false; for (int y : ARMS) arm |= k.getY() == y; if (!arm) continue; BlockPos p = at.offset(k); if (closed ? l.getBlockState(p).isAir() : l.getBlockState(p).is(e.getValue().getBlock())) l.setBlock(p, closed ? e.getValue() : Blocks.AIR.defaultBlockState(), 2); }
    }

    /** The pad in the hand. */
    public static class PadItem extends Item {
        public PadItem(Properties p) { super(p); }
        @Override
        public InteractionResult useOn(UseOnContext c) {
            if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS; Player p = c.getPlayer(); BlockPos at = c.getClickedPos().relative(c.getClickedFace()); String no = !com.monolith.f35b.war.Conf.main.space ? "pad_off" : c.getClickedFace() != Direction.UP ? "pad_uneven" : why(l, at);
            for (Site s : SITES) if (s.l == l && s.at.distSqr(at) < 900) no = "pad_near"; if (no != null) { if (p != null) RocketEntity.say(p, no); return InteractionResult.FAIL; }
            build(l, at, p); if (p != null) { if (!p.hasInfiniteMaterials()) c.getItemInHand().shrink(1); RocketEntity.say(p, "pad_builds"); } return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(net.minecraft.world.item.ItemStack s, TooltipContext c, net.minecraft.world.item.component.TooltipDisplay d, java.util.function.Consumer<Component> out, net.minecraft.world.item.TooltipFlag f) { out.accept(Component.translatable("item.monolith_f35b.launch_pad.tip").withStyle(net.minecraft.ChatFormatting.GRAY)); }
    }
    /** A section of the rocket, or what it carries. */
    public static class Section extends Item {
        public final int bit;
        public Section(Properties p, int bit) { super(p); this.bit = bit; }
        @Override public void appendHoverText(net.minecraft.world.item.ItemStack s, TooltipContext c, net.minecraft.world.item.component.TooltipDisplay d, java.util.function.Consumer<Component> out, net.minecraft.world.item.TooltipFlag f) { out.accept(Component.translatable("item.monolith_f35b." + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(this).getPath() + ".tip").withStyle(net.minecraft.ChatFormatting.GRAY)); }
    }
}
