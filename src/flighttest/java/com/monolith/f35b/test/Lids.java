package com.monolith.f35b.test;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.act.Captive;
import com.monolith.f35b.client.BootClient;
import com.monolith.f35b.client.HullClient;
import com.monolith.f35b.entity.Breakup;
import com.monolith.f35b.entity.Doors;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.Trunks;
import com.monolith.f35b.life.DragEntity;
import com.monolith.f35b.physics.Boots;
import com.monolith.f35b.physics.Convoy;
import com.monolith.f35b.physics.Pickup;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** The boots: every lid opens and shows what lies under it, the buttons of the window work, one can hide in there or be laid there; and the boxes of all the other machines. */
final class Lids {
    private Lids() { }
    private static Item ours(String id) { return BuiltInRegistries.ITEM.getValue(MonolithF35B.id(id)); }
    private static Pickup.Spec spec(String id) { return Stream.concat(Stream.of(Pickup.V9, Pickup.SHAKAL, Pickup.SHERSHEN), Arrays.stream(Convoy.ALL)).filter(q -> q.id.equals(id)).findFirst().orElseThrow(); }
    private static int car(Autopilot a, String id, double x, double z) { return a.put(id, x, -60 + spec(id).cg + .05, z, Autopilot.NORTH, V3.ZERO); }
    private static PickupEntity t(net.minecraft.world.level.Level l, int e) { return (PickupEntity) l.getEntity(e); }
    /** The lid stays up for so long, as if somebody held it. */
    private static void lift(Autopilot a, int e, int ticks) { a.srv(l -> { try { var f = PickupEntity.class.getDeclaredField("gateHold"); f.setAccessible(true); f.setInt(t(l, e), ticks); } catch (ReflectiveOperationException x) { throw new IllegalStateException(x); } return 0; }); }
    private static int lying(Autopilot a, int e) { return a.get(m -> { int n = 0; for (int i = 0; i < Trunks.SHOWN; i++) if (!t(m.level, e).goods(i).isEmpty()) n++; return n; }); }
    private static float gate(Autopilot a, int e) { return a.get(m -> t(m.level, e).vis[PickupEntity.GATE]); }
    private static String window(Autopilot a) { return a.get(m -> m.screen == null ? "none" : m.screen.getTitle().getContents() instanceof TranslatableContents c ? c.getKey().substring(c.getKey().lastIndexOf('.') + 1) : m.screen.getClass().getSimpleName()); }
    private static List<String> buttons(Autopilot a) { return a.get(m -> m.screen == null ? List.<String>of() : Screens.getButtons(m.screen).stream().filter(w -> w.getMessage().getContents() instanceof TranslatableContents).map(w -> ((TranslatableContents) w.getMessage().getContents()).getKey()).filter(k -> k.startsWith("hud.monolith_f35b.")).map(k -> k.substring(18)).toList()); }
    /** A finger on a button. */
    private static boolean push(Autopilot a, String key) {
        double[] p = a.get(m -> { if (m.screen != null) for (var w : Screens.getButtons(m.screen)) if (w.getMessage().getContents() instanceof TranslatableContents c && c.getKey().equals("hud.monolith_f35b." + key)) return new double[]{w.getX() + w.getWidth() / 2.0, w.getY() + w.getHeight() / 2.0}; return null; });
        if (p == null) { a.check(false, "there is a button " + key); return false; }
        a.tapUi(p[0], p[1]); a.waitTicks(10); return true;
    }
    /** In front of the lid, the eye on it. */
    private static void before(Autopilot a, String id, double x, double z) {
        var b = Boots.of(id); var k = spec(id); double end = b.front() ? k.nose : k.tail, y = Math.min(b.low() + (b.high() - b.low()) * .45, 1.5), out = b.out();
        a.at(x, -60, z + end + out * 1.9, x, -60 + y, z + b.edge() + out * .12); a.run(m -> m.player.getAbilities().flying = false); a.waitTicks(6);
    }
    /** The same of a car that has been driven: it stands where it stands, and not square to the world. */
    private static void behind(Autopilot a, String id, int e) {
        for (int i = 0; i < 40 && a.srv(l -> t(l, e).st.vel.len()) > .05; i++) a.waitTicks(5);
        var b = Boots.of(id); var k = spec(id); double end = b.front() ? k.nose : k.tail, y = Math.min(b.low() + (b.high() - b.low()) * .45, 1.5), out = b.out();
        V3[] w = a.srv(l -> new V3[]{t(l, e).at(0, 0, end + out * 1.9), t(l, e).at(0, y, b.edge() + out * .12)}); a.at(w[0].x, -60, w[0].z, w[1].x, w[1].y, w[1].z); a.run(m -> m.player.getAbilities().flying = false); a.waitTicks(6);
    }
    private static String where(Autopilot a, int e) { return a.get(m -> { PickupEntity c = t(m.level, e); V3 f = c.st.q.rot(new V3(0, 0, -1)); return String.format(Locale.ROOT, "car %.2f %.2f %.2f, nose to %.0f, lid %.2f; I %.2f %.2f %.2f, hand on %s", c.st.pos.x, c.st.pos.y, c.st.pos.z, Math.toDegrees(Math.atan2(f.x, -f.z)), c.vis[PickupEntity.GATE], m.player.getX(), m.player.getY(), m.player.getZ(), HullClient.act); }); }
    private static boolean open(Autopilot a) {
        for (int i = 0; i < 3 && a.get(m -> m.screen == null); i++) { a.press(o -> o.keyUse); a.waitTicks(10); }                // a slow machine loses a touch now and then
        return a.get(m -> m.screen instanceof ContainerScreen);
    }
    private static final ItemStack[] things() {
        return new ItemStack[]{new ItemStack(Items.OAK_PLANKS, 64), new ItemStack(ours("medkit"), 1), new ItemStack(Items.TNT, 16), new ItemStack(ours("javelin"), 1), new ItemStack(Items.IRON_INGOT, 40), new ItemStack(ours("can_diesel"), 1), new ItemStack(Items.BREAD, 20), new ItemStack(Items.DIAMOND_SWORD, 1), new ItemStack(Items.COBBLESTONE, 64)};
    }

    static void look(Autopilot a, int part, int of) {
        final int X = 231000; List<String> ids = Boots.ids().stream().sorted().toList(); a.say("=== boots " + part + " of " + of + " ==="); a.russian(); a.calm(); a.cmd("gamemode creative @a");
        for (int n = part; n < ids.size(); n += of) {
            final String k = ids.get(n); final int x = X + 60 * n;
            a.each("the boot of " + k, () -> {
                var b = Boots.of(k); double ox = x + .5, oz = .5; a.cmd("tp @a " + (x + 12) + " -56 16 135 20"); a.waitTicks(50);
                int e = car(a, k, ox, oz); a.waitTicks(16);
                a.srv(l -> { Container c = t(l, e).body(); ItemStack[] w = things(); for (int i = 0; i < w.length; i++) c.setItem(i * 2, w[i]); return 0; }); a.waitTicks(12);
                int shut = lying(a, e); a.check(b.open() ? shut == 8 : shut == 0, k + ": with the lid shut " + shut + " things are told of");
                before(a, k, ox, oz);
                a.check(a.get(m -> HullClient.act != null && HullClient.act.what() == Doors.TRUNK), k + ": a hand on it means the boot: " + a.text(e)); a.shot("b_" + k + "_0_hand");
                a.check(open(a), k + ": and it opens"); a.check(window(a).equals("trunk") && buttons(a).containsAll(List.of("trunk_in", "trunk_out", "trunk_sort")) && buttons(a).contains("trunk_hide") == (b.man() != null), k + ": its window and the buttons: " + window(a) + " " + buttons(a));
                a.waitTicks(8); a.shot("b_" + k + "_1_window"); a.shut(); lift(a, e, 90); a.waitTicks(14);
                a.check(gate(a, e) > .95f && lying(a, e) == 8, k + ": open it is " + gate(a, e) + " and " + lying(a, e) + " things lie there");
                a.run(m -> m.options.hideGui = true); double end = (b.front() ? spec(k).nose : spec(k).tail), out = b.out(), h = b.load()[0][2];
                a.at(ox - 1.5, -60 + Math.max(.2, h - 1.0), oz + end + out * 1.9, ox + .1, -60 + h + .1, oz + end - out * .7); a.waitTicks(4); a.shot("b_" + k + "_2_open");
                a.at(ox + .9, -60 + h + .1, oz + end + out * .9, ox - .1, -60 + h, oz + end - out * .5); a.waitTicks(4); a.shot("b_" + k + "_3_near");
                a.run(m -> m.options.hideGui = false); a.waitTicks(90); a.check(gate(a, e) == 0 && (b.open() || lying(a, e) == 0), k + ": shut again, and nobody is told what is in it: " + gate(a, e) + ", " + lying(a, e));
            });
        }
    }

    private static int held(Autopilot a, int from, int to) { return a.get(m -> { int n = 0; for (int i = from; i < to; i++) n += m.player.getInventory().getItem(i).getCount(); return n; }); }
    private static int inside(Autopilot a, int e, Item i) { return a.srv(l -> { Container c = t(l, e).body(); int n = 0; for (int k = 0; k < c.getContainerSize(); k++) if (i == null || c.getItem(k).is(i)) n += c.getItem(k).getCount(); return n; }); }

    static void live(Autopilot a) {
        final int X = 236000; a.say("=== what a boot is good for ==="); a.russian(); a.calm(); String me = a.get(m -> m.player.getGameProfile().name());
        a.each("the buttons of the boot", () -> {
            double ox = X + .5, oz = .5; a.cmd("gamemode survival @a"); a.cmd("clear @a"); a.cmd("tp @a " + (X + 8) + " -60 10 135 10"); a.waitTicks(50); int e = car(a, "vega", ox, oz); a.waitTicks(20);
            a.srv(l -> { var inv = a.first(l).getInventory(); inv.setItem(0, ItemStack.EMPTY); inv.setItem(1, new ItemStack(Items.IRON_SWORD)); for (int i = 9; i < 15; i++) inv.setItem(i, new ItemStack(Items.BREAD, 10)); inv.setItem(15, new ItemStack(Items.DIAMOND, 7)); inv.setItem(16, new ItemStack(Items.STONE, 64)); return 0; });
            a.run(m -> m.player.getInventory().setSelectedSlot(0)); a.waitTicks(6); before(a, "vega", ox, oz); a.check(open(a), "the boot opens");
            push(a, "trunk_in"); a.check(held(a, 9, 36) == 0 && inside(a, e, null) == 60 + 7 + 64 && held(a, 0, 9) == 1, "all in: the pockets are empty, the belt is not: " + held(a, 9, 36) + " / " + held(a, 0, 9) + ", in the boot " + inside(a, e, null));
            a.srv(l -> { Container c = t(l, e).body(); c.setItem(20, new ItemStack(Items.STONE, 3)); c.setItem(25, new ItemStack(Items.BREAD, 2)); return 0; }); a.waitTicks(4); a.shot("lid_1_mess"); push(a, "trunk_sort");
            String order = a.srv(l -> { Container c = t(l, e).body(); StringBuilder s = new StringBuilder(); for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) s.append(i).append(':').append(BuiltInRegistries.ITEM.getKey(c.getItem(i).getItem()).getPath()).append('x').append(c.getItem(i).getCount()).append(' '); return s.toString(); });
            a.check(order.equals("0:stonex64 1:stonex3 2:diamondx7 3:breadx62 "), "sorted: " + order); a.shot("lid_1_sorted");
            push(a, "trunk_out"); a.check(inside(a, e, null) == 0 && held(a, 0, 36) == 1 + 67 + 7 + 62, "all out: nothing stays, nothing is lost: " + inside(a, e, null) + " / " + held(a, 0, 36));
            // pockets full: what does not fit stays
            a.srv(l -> { var inv = a.first(l).getInventory(); for (int i = 0; i < 36; i++) if (i != 5) inv.setItem(i, new ItemStack(Items.STICK, 64)); inv.setItem(5, ItemStack.EMPTY); Container c = t(l, e).body(); c.setItem(0, new ItemStack(Items.DIAMOND, 64)); c.setItem(1, new ItemStack(Items.GOLD_INGOT, 64)); return 0; }); a.waitTicks(6);
            push(a, "trunk_out"); a.check(held(a, 0, 36) == 36 * 64 && inside(a, e, null) == 64, "with one place left one stack comes and the other stays: " + held(a, 0, 36) + " / " + inside(a, e, null)); a.shut(); a.cmd("clear @a");
        });
        a.each("somebody hides in a boot", () -> {
            double ox = X + 60.5, oz = .5; a.cmd("gamemode survival @a"); a.cmd("tp @a " + (X + 68) + " -60 10 135 10"); a.waitTicks(50);
            a.cmd("fill " + (X + 57) + " -60 9 " + (X + 59) + " -56 9 red_concrete"); a.cmd("fill " + (X + 62) + " -60 11 " + (X + 65) + " -57 11 blue_concrete"); a.cmd("place feature oak " + (X + 61) + " -60 14");
            int e = car(a, "vega", ox, oz); a.waitTicks(20); before(a, "vega", ox, oz); a.check(open(a), "the boot opens"); push(a, "trunk_hide"); a.waitTicks(8); a.shot("lid_2_falls"); a.waitTicks(30);
            a.check(a.get(m -> BootClient.in != null && m.screen == null) && a.srv(l -> t(l, e).stowed() == a.first(l) && t(l, e).seatOf(a.first(l)) == -1), "he lies in there and has no seat");
            a.check(gate(a, e) == 0, "the lid is shut"); a.shot("lid_2_dark"); double off = a.get(m -> { var c = m.gameRenderer.getMainCamera().position(); V3 w = t(m.level, e).at(0, .90, 2.02); return c.distanceTo(new net.minecraft.world.phys.Vec3(w.x, w.y, w.z)); }); a.check(off < .1, "he looks out through the gap: " + off);
            a.run(m -> m.options.setCameraType(CameraType.THIRD_PERSON_BACK)); a.waitTicks(4); a.check(a.get(m -> m.options.getCameraType().isFirstPerson()), "and sees nothing from outside");
            lift(a, e, 30); a.waitTicks(20); a.shot("lid_2_light"); a.waitTicks(40);
            // somebody else drives off with him
            ServerPlayer john = a.srv(l -> Mate.join(l, "John", ox - 2, -60, oz, 0)); a.waitTicks(4); a.srv(l -> { john.startRiding(t(l, e), true, true); return 0; }); a.waitTicks(10);
            a.check(a.srv(l -> t(l, e).seatOf(john) == 0 && t(l, e).stowed() == a.first(l)), "the driver has his seat, the man in the boot his boot"); a.srv(l -> { Mate.leave(john); return 0; }); a.waitTicks(20);
            a.hold(o -> o.keyShift); a.waitTicks(10); a.release(o -> o.keyShift); a.waitTicks(16); double z = a.get(m -> m.player.getZ()); a.check(a.get(m -> !m.player.isPassenger() && BootClient.in == null) && z > oz + 2.2 && z < oz + 4.5, "sneak, and he stands behind the car: " + String.format(Locale.ROOT, "%.2f", z - oz)); a.shot("lid_2_out");
        });
        a.each("a captive is laid in the boot", () -> {
            double ox = X + 120.5, oz = .5; a.cmd("gamemode survival @a"); a.cmd("clear @a"); a.cmd("tp @a " + (X + 123) + " -60 6 135 10"); a.waitTicks(50); int e = car(a, "vega", ox, oz); a.waitTicks(20);
            ServerPlayer john = a.srv(l -> Mate.join(l, "John", ox + 1, -60, oz + 5, 0)); a.waitTicks(6); a.srv(l -> { Captive.testBind(john, a.first(l), 1); return 0; }); a.waitTicks(6);
            a.at(ox, -60, oz + 5, ox + 1, -58.6, oz + 5); a.run(m -> m.player.getAbilities().flying = false); a.waitTicks(4); for (int i = 0; i < 3 && a.srv(l -> Captive.led(a.first(l))) != john; i++) { a.run(m -> m.gameMode.interact(m.player, m.level.getEntity(john.getId()), net.minecraft.world.InteractionHand.MAIN_HAND)); a.waitTicks(16); }
            a.check(a.srv(l -> Captive.led(a.first(l))) == john, "he goes along"); a.run(m -> { }); walk(a, ox, oz + 4.2); before(a, "vega", ox, oz); a.waitTicks(10);
            for (int i = 0; i < 3 && a.srv(l -> t(l, e).stowed()) != john; i++) { a.press(o -> o.keyUse); a.waitTicks(14); }
            a.check(a.srv(l -> t(l, e).stowed()) == john && a.srv(l -> l.getEntitiesOfClass(DragEntity.class, a.first(l).getBoundingBox().inflate(8)).isEmpty()), "a hand on the boot, and he lies in it"); a.shut();
            lift(a, e, 120); a.waitTicks(14); a.run(m -> m.options.hideGui = true); a.at(ox - 1.3, -60 + .1, oz + 3.9, ox + .1, -60 + .6, oz + 1.6); a.waitTicks(4); a.shot("lid_3_john"); a.at(ox + .7, -60 + .7, oz + 3.0, ox, -60 + .5, oz + 1.6); a.waitTicks(4); a.shot("lid_3_john_near"); a.run(m -> m.options.hideGui = false);
            a.at(ox - 2.5, -60, oz, ox, -59, oz); a.run(m -> m.player.getAbilities().flying = false); a.waitTicks(4); a.sitIn(e); a.check(a.srv(l -> t(l, e).stowed()) == john, "I drive, he lies"); a.hold(o -> o.keyUp); a.waitTicks(60); a.release(o -> o.keyUp); a.hold(o -> o.keyJump); a.waitTicks(40); a.release(o -> o.keyJump);
            double near = a.srv(l -> (double) john.distanceTo(l.getEntity(e))), way = a.srv(l -> oz - l.getEntity(e).getZ()); a.check(way > 8 && near < 4, String.format(Locale.ROOT, "after %.0f blocks he is still in there, %.1f from the middle of the car", way, near)); a.cmd("ride " + me + " dismount"); a.waitTicks(12); a.view(CameraType.FIRST_PERSON);
            behind(a, "vega", e); a.say("behind it: " + where(a, e) + "; " + a.text(e)); a.check(open(a) && buttons(a).contains("trunk_pull") && !buttons(a).contains("trunk_hide"), "the window says that somebody is in there: " + buttons(a)); a.shot("lid_3_pull"); push(a, "trunk_pull"); a.waitTicks(10);
            a.check(a.srv(l -> t(l, e).stowed() == null && john.getVehicle() != t(l, e)) && a.srv(l -> Captive.kind(john)) == 1, "pulled out, and his hands are still tied"); a.srv(l -> { Captive.testFree(john); Mate.leave(john); return 0; }); a.cmd("clear @a");
        });
        a.each("a locked car keeps its boot shut", () -> {
            double ox = X + 180.5, oz = .5; a.cmd("gamemode survival @a"); a.cmd("tp @a " + (X + 186) + " -60 8 135 10"); a.waitTicks(50); int e = car(a, "taiga", ox, oz); a.waitTicks(16);
            a.srv(l -> { var s = com.monolith.f35b.garage.Keys.of(l.getEntity(e)); return 0; }); before(a, "taiga", ox, oz); a.check(a.get(m -> HullClient.act != null && HullClient.act.what() == Doors.TRUNK), "a car that is nobody's opens to everybody: " + a.text(e));
        });
        a.each("the boxes of the other machines", () -> {
            a.cmd("gamemode survival @a"); a.cmd("clear @a"); String[] ids = {"t90m", "m2a3", "himars", "pantsir", "su57", "mi8", "ka52"}; int n = 0;
            for (String k : ids) {
                double ox = X + 260.5 + 60 * n++; a.cmd("tp @a " + (int) (ox + 14) + " -60 14 135 10"); a.waitTicks(50); var c = a.get(m -> com.monolith.f35b.client.menu.Catalog.all().stream().filter(q -> q.id.equals(k)).findFirst().orElse(null)); if (c == null) { a.say("no " + k); continue; }
                int e = a.put(k, ox, -60 - c.box[1] + .02, .5, Autopilot.NORTH, V3.ZERO); a.waitTicks(20); a.srv(l -> { a.first(l).getInventory().setItem(12, new ItemStack(Items.DIAMOND, 9)); a.first(l).getInventory().setItem(13, new ItemStack(Items.BREAD, 5)); a.first(l).startRiding(l.getEntity(e), true, true); return 0; }); a.waitTicks(24);
                a.run(m -> m.setScreen(new InventoryScreen(m.player))); a.waitTicks(6); a.check(buttons(a).contains("locker_open"), k + ": in one's own pockets there is a button for it: " + buttons(a)); if (n == 1) a.shot("lid_4_pockets");
                push(a, "locker_open"); a.waitTicks(6); a.check(window(a).equals("locker"), k + ": its box opens: " + window(a)); push(a, "trunk_in"); int in = a.srv(l -> ((Heavy) l.getEntity(e)).solid().locker().countItem(Items.DIAMOND)); a.check(in == 9 && held(a, 9, 36) == 0, k + ": what was in the pockets is in the box: " + in); if (n <= 3) a.shot("lid_4_" + k); a.shut();
                int kept = a.srv(l -> { var v = l.getEntity(e); var o = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, l.registryAccess()); v.saveWithoutId(o); var w = v.getType().create(l, net.minecraft.world.entity.EntitySpawnReason.LOAD); w.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, l.registryAccess(), o.buildResult())); int q = ((Heavy) w).solid().locker().countItem(Items.DIAMOND); w.discard(); return q; });
                a.check(kept == 9, k + ": a saved world keeps it: " + kept); a.cmd("ride @a dismount"); a.waitTicks(10);
                if (k.equals("t90m")) {                                       // from outside, crouching; and what is left of it when the tank is gone
                    a.at(ox + 3.4, -60, .5, ox, -58.6, .5); a.run(m -> m.player.getAbilities().flying = false); a.waitTicks(6); a.hold(o -> o.keyShift); a.waitTicks(8); a.shot("lid_5_hint"); for (int i = 0; i < 3 && a.get(m -> m.screen == null); i++) { a.press(o -> o.keyUse); a.waitTicks(10); } a.release(o -> o.keyShift); a.check(window(a).equals("locker"), "crouching beside it he opens the box of a tank: " + window(a)); a.shut();
                    a.cmd("tp @a " + (int) (ox + 30) + " -60 20"); a.waitTicks(10); a.srv(l -> { var v = l.getEntity(e); Breakup.of(v, null); v.discard(); return 0; }); a.waitTicks(10);
                    int lie = a.srv(l -> l.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(ox - 9, -64, -9, ox + 9, -50, 10)).stream().filter(q -> q.getItem().is(Items.DIAMOND)).mapToInt(q -> q.getItem().getCount()).sum()); a.check(lie == 9, "the tank is a wreck, its box lies about: " + lie);
                }
                a.cmd("kill @e[type=!player]"); a.waitTicks(6);
            }
            a.cmd("clear @a");
        });
    }
    /** On his own feet, so that whoever he leads keeps up. */
    private static void walk(Autopilot a, double x, double z) { for (int i = 0; i < 12; i++) { double[] p = a.get(m -> new double[]{m.player.getX(), m.player.getZ()}); double dx = x - p[0], dz = z - p[1], d = Math.hypot(dx, dz); if (d < .4) break; float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)); a.run(m -> { m.player.setYRot(yaw); m.player.setXRot(10); }); a.hold(o -> o.keyUp); a.waitTicks(4); a.release(o -> o.keyUp); } a.waitTicks(8); }
}
