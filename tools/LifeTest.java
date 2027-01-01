import com.monolith.f35b.life.Almanac;
import com.monolith.f35b.life.Anatomy;
import com.monolith.f35b.life.Body;
import java.util.List;

/** The body and the year without the game: javac -d /tmp/lt src/main/java/com/monolith/f35b/life/{Body,Almanac,Anatomy}.java tools/LifeTest.java && java -cp /tmp/lt LifeTest */
public class LifeTest {
    static int bad;
    static void check(boolean ok, String what) { System.out.println((ok ? "  ok   " : "  FAIL ") + what); if (!ok) bad++; }
    static Body.In calm() { Body.In i = new Body.In(); i.fedWell = true; return i; }
    static int run(Body b, Body.In in, Body.Rules r, int seconds, int stopOn) { for (int s = 0; s < seconds; s++) for (Body.Event e : b.second(in, r)) if (e.kind() == stopOn) return s; return -1; }

    public static void main(String[] a) {
        Body.Rules r = new Body.Rules();
        System.out.println("wounds");
        { Body b = new Body(); check(b.whole(), "a new body is whole");
          check(b.hit(Body.CHEST, 1.5f, Body.CUT, .99, r) == Body.DRY && !b.bleeding(), "a scratch does not bleed");
          check(b.hit(Body.ARM_L, 3, Body.CUT, .99, r) == Body.LIGHT, "three points cut lightly");
          int t = run(b, calm(), r, 200, Body.CLOSED); check(t > 40 && t < 50 && !b.bleeding(), "a light wound closes by itself after " + t + " s, blood " + b.blood);
          check(b.blood > 90, "and costs little blood: " + b.blood); }
        { Body b = new Body(); b.hit(Body.LEG_R, 10, Body.CUT, .99, r); check(b.bleed[Body.LEG_R] == Body.HEAVY, "ten points open a heavy wound");
          float low = 100; int t = 0; for (; t < 400 && b.bleeding(); t++) { b.second(calm(), r); low = Math.min(low, b.blood); } check(t > 130 && t < 160 && !b.down && low > 45, "nothing done about it, it runs more and more slowly and closes after " + t + " s, he keeps " + low + " % of his blood and his feet");
          Body c = new Body(); c.hit(Body.LEG_R, 10, Body.CUT, .99, r); c.hit(Body.CHEST, 10, Body.CUT, .99, r); t = run(c, calm(), r, 400, Body.FAINTED); check(t > 35 && t < 80 && c.down, "with two of them untreated he faints after " + t + " s at " + c.blood + " % of blood"); }
        { Body b = new Body(); b.hit(Body.LEG_R, 10, Body.CUT, .99, r); run(b, calm(), r, 10, -1); float was = b.blood;
          check(b.tie() == Body.LEG_R && b.strap[Body.LEG_R], "a strap goes on the leg"); run(b, calm(), r, 60, -1); check(b.blood >= was - .01f, "under it nothing is lost: " + was + " -> " + b.blood);
          check(b.bandage() == Body.LEG_R && !b.bleeding() && !b.strap[Body.LEG_R] && b.freed == 1, "one bandage under the strap closes it and frees the strap");
          run(b, calm(), r, 600, -1); check(b.blood > was + 5, "blood comes back when fed: " + b.blood); }
        { Body b = new Body(); b.hit(Body.CHEST, 10, Body.CUT, .99, r); check(b.tie() == -1, "no strap for the chest");
          check(b.bandage() == Body.CHEST && b.bleed[Body.CHEST] == Body.LIGHT, "the first bandage makes a heavy wound light"); check(b.bandage() == Body.CHEST && !b.bleeding(), "the second closes it"); check(b.bandage() == -1, "a third finds nothing"); }
        { Body b = new Body(); b.hit(Body.LEG_L, 9, Body.FALL, .1, r); check(b.broken[Body.LEG_L] && b.pace() < .7 && !b.mayRun() && b.spring() < .7, "a hard fall breaks a leg: pace " + b.pace() + ", jump " + b.spring());
          check(b.set() == Body.LEG_L && b.pace() > .8, "a splint helps: " + b.pace()); int t = run(b, calm(), r, 2000, Body.KNIT); check(t > 200 && t < 260 && b.mayRun(), "the bone has knit after " + t + " s");
          Body c = new Body(); c.hit(Body.LEG_L, 9, Body.FALL, .9, r); check(!c.broken[Body.LEG_L], "the same fall with luck does not"); }
        { Body b = new Body(); b.hit(Body.HEAD, 6, Body.BLUNT, .5, r); check(b.dazed > 0 && b.shake() > .2, "a blow to the head rings: " + b.dazed + " s"); }
        { Body b = new Body(); b.hit(Body.ARM_R, 8, Body.CUT, .99, r); float p = b.pain(); b.painkiller(); check(b.pain() < p * .3 && b.numb > 0, "the painkiller: " + p + " -> " + b.pain()); }
        { Body b = new Body(); check(b.look() == 0, "nothing is to be seen of a whole body"); b.hit(Body.ARM_L, 10, Body.CUT, .99, r); check(b.look() == (Body.HEAVY | 1 << 2) << 8, "blood on the arm that was struck: " + Integer.toBinaryString(b.look())); b.bandage(); check((b.look() >> 10 & 3) == 2 && (b.look() >> 8 & 3) == Body.LIGHT, "a bandage that has gone red"); b.bandage(); check(b.look() == 2 << 10, "a clean one"); int t = 0; while (b.look() != 0 && t < 2000) { b.second(calm(), r); t++; } check(t > 60 && t < 400, "it comes off when the place has healed: " + t + " s");
          Body c = new Body(); c.hit(Body.CHEST, 4, Body.CUT, .99, r); c.kit(); check(c.look() == 2 << 6, "the kit puts one there too"); c.fresh(); check(c.look() == 0, "and the next life begins without"); }
        System.out.println("where it goes in");
        { String[] n = {"head", "chest", "left arm", "right arm", "left leg", "right leg"}; double[][] at = {{0, 1.6}, {0, 1.05}, {.28, 1.05}, {-.28, 1.05}, {.12, .35}, {-.12, .35}};
          for (double yaw = 0; yaw < 6.2; yaw += .7) for (int z = 0; z < 6; z++) for (int back = 0; back < 2; back++) {
              double c = Math.cos(yaw), s = Math.sin(yaw), x = at[z][0], f = back == 0 ? 20 : -20, ox = x * c - f * s, oz = x * s + f * c, w = back == 0 ? -1 : 1; int got = Anatomy.struck(ox, at[z][1], oz, -s * w, 0, c * w, yaw, 1.8);
              if (got != z) check(false, n[z] + " shot at from " + (back == 0 ? "before" : "behind") + " at " + yaw + ": " + n[got]); } check(true, "every part of him, from before and from behind, whichever way he looks");
          check(Anatomy.struck(9, 1.05, 0, -1, 0, 0, 0, 1.8) == Body.ARM_L && Anatomy.struck(-9, 1.05, 0, 1, 0, 0, 0, 1.8) == Body.ARM_R && Anatomy.struck(9, .3, 0, -1, 0, 0, 0, 1.8) == Body.LEG_L, "from his side the arm and the leg on that side");
          check(Anatomy.struck(0, 6.05, 5, 0, -1, -1, 0, 1.8) == Body.CHEST && Anatomy.struck(0, 9, 0, 0, -1, 0, 0, 1.8) == Body.HEAD, "from above before him the chest, from straight above the head");
          check(Anatomy.struck(0, 1.35, 9, 0, 0, -1, 0, 1.5) == Body.HEAD && Anatomy.struck(.12, .3, 9, 0, 0, -1, 0, 1.5) == Body.LEG_L, "a man who crouches");
          check(Anatomy.struck(0, .3, 9, 0, 0, -1, 0, .6) == Body.HEAD && Anatomy.struck(.1, .3, -9, 0, 0, 1, 0, .6) == Body.LEG_L && Anatomy.struck(-.1, 9, 0, 0, -1, 0, 0, .6) == Body.CHEST, "a man who lies: the head from before, the legs from behind, the chest from above");
          int[] k = new int[6]; for (int i = 0; i < 1000; i++) k[Anatomy.torn(.8, .1, 0, 0, 1.8, i / 1000.0)]++; check(k[4] + k[5] > 600 && k[4] > k[5], "a grenade at his left foot: " + java.util.Arrays.toString(k)); k = new int[6]; for (int i = 0; i < 1000; i++) k[Anatomy.torn(-1, 1.2, 0, 0, 1.8, i / 1000.0)]++; check(k[3] > k[2] * 2 && k[1] > 150, "a blast at his right shoulder: " + java.util.Arrays.toString(k)); }
        System.out.println("down");
        { Body b = new Body(); check(b.fall(r) && b.down && !b.fall(r), "falls once"); check(!b.struck(5), "safe for a moment"); run(b, calm(), r, 3, -1);
          check(!b.struck(5) && b.downLeft < 100, "a blow takes time: " + b.downLeft); check(b.struck(20), "a heavy one ends it");
          Body c = new Body(); c.fall(r); int t = run(c, calm(), r, 600, Body.DIED); check(t > 200 && t < 260, "left alone and not bleeding he lasts " + t + " s");
          Body d = new Body(); d.hit(Body.CHEST, 10, Body.CUT, .9, r); d.fall(r); t = run(d, calm(), r, 600, Body.DIED); check(t > 40 && t < 60, "bleeding heavily " + t + " s");
          Body e = new Body(); e.fall(r); e.adrenaline(r); check(!e.down && e.blood >= 45 && e.rush > 0, "adrenaline gets him up"); }
        System.out.println("breath");
        { Body b = new Body(); Body.Move m = new Body.Move(); m.sprint = true; m.metres = 1.4; int q = 0; while (!b.winded && q < 4000) { b.quarter(m, 0, r); q++; }
          check(q / 4 > 40 && q / 4 < 50, "a sprint lasts " + q / 4 + " s"); check(!b.mayRun(), "then he cannot run");
          Body.Move st = new Body.Move(); st.still = true; int back = 0; while (b.winded && back < 4000) { b.quarter(st, 0, r); back++; } check(back / 4 >= 6 && back / 4 <= 9, "breath is back after " + back / 4 + " s");
          Body h = new Body(); q = 0; while (!h.winded && q < 4000) { h.quarter(m, 25, r); q++; } check(q / 4 > 26 && q / 4 < 34, "with 25 kg on him " + q / 4 + " s");
          Body f = new Body(); f.xp[Body.STAMINA] = Body.need(10); f.wind = f.windMax(); q = 0; while (!f.winded && q < 4000) { f.quarter(m, 0, r); q++; } check(f.level(Body.STAMINA) == 10 && q / 4 > 90, "trained to the top " + q / 4 + " s"); }
        System.out.println("training");
        { Body b = new Body(); Body.Move m = new Body.Move(); m.sprint = true; m.metres = 1.4; int q = 0; Body.Rules easy = new Body.Rules(); easy.stamina = false;
          while (b.level(Body.STAMINA) < 1 && q < 40000) { b.quarter(m, 0, easy); q++; } check(q / 4 > 120 && q / 4 < 400, "the first level of stamina after " + q / 4 + " s of running, tired " + b.weary(Body.STAMINA));
          float before = b.xp[Body.STAMINA]; for (int i = 0; i < 400; i++) b.quarter(m, 0, easy); float tiredGain = b.xp[Body.STAMINA] - before; b.slept(); before = b.xp[Body.STAMINA]; for (int i = 0; i < 400; i++) b.quarter(m, 0, easy);
          check(b.xp[Body.STAMINA] - before > tiredGain * 1.3, "after sleep the same run gives more: " + tiredGain + " -> " + (b.xp[Body.STAMINA] - before));
          check(Body.need(1) == 80 && Body.need(10) == 4400, "levels: " + Body.need(1) + " .. " + Body.need(10));
          Body s = new Body(); s.xp[Body.STRENGTH] = Body.need(10); s.xp[Body.AGILITY] = Body.need(10); s.xp[Body.HARDY] = Body.need(10); check(Math.abs(s.punch() - .25) < 1e-9 && Math.abs(s.pace() - 1.1) < 1e-9 && Math.abs(s.hearts() - 4) < 1e-9, "at the top: blows +" + s.punch() + ", pace " + s.pace() + ", health +" + s.hearts()); }
        System.out.println("warmth");
        { String[] where = {"plains", "forest", "taiga", "snow", "desert"}; double[] base = {.8, .7, .25, 0, 2};
          for (int i = 0; i < where.length; i++) { StringBuilder s = new StringBuilder("  " + where[i] + ":"); for (int k = 0; k < 4; k++) { double y = k / 4.0 + .125; s.append(String.format("  %s %.0f/%.0f", Almanac.EN[k], Almanac.air(base[i], y, 0, 1, false, false, false, false), Almanac.air(base[i], y, 0, -1, false, false, false, false))); } System.out.println(s); }
          check(Almanac.air(.8, .875, 0, 1, false, false, false, false) < 0 && Almanac.air(.8, .375, 0, 1, false, false, false, false) > 20, "plains: frost at a winter noon, warm in summer");
          Body n = new Body(); Body.In in = calm(); in.air = Almanac.air(.8, .875, 0, -1, false, false, false, false); for (int s = 0; s < 600; s++) n.second(in, r); check(n.climate() <= -1 && n.climate() > -3, "a winter night in the plains without clothes: " + in.air + " deg, body " + n.heat + ", stage " + n.climate());
          Body w = new Body(); in.clothes = 6; for (int s = 0; s < 600; s++) w.second(in, r); check(w.climate() == 0, "in a full suit he is fine: " + w.heat);
          Body sn = new Body(); in.clothes = 0; in.air = Almanac.air(0, .875, 0, -1, false, false, false, false); int t = 0; while (sn.climate() > -3 && t < 2000) { sn.second(in, r); t++; } check(t > 30 && t < 400, "naked in the snow at night it hurts after " + t + " s (" + in.air + " deg)");
          Body fi = new Body(); in.fire = 1; for (int s = 0; s < 900; s++) fi.second(in, r); check(fi.climate() >= -1, "by a fire even there: " + fi.heat);
          Body de = new Body(); Body.In hot = calm(); hot.air = Almanac.air(2, .375, 0, 1, false, false, false, false); for (int s = 0; s < 900; s++) de.second(hot, r); check(de.climate() >= 1 && de.climate() < 3, "the desert at a summer noon, unclothed: " + hot.air + " deg, stage " + de.climate());
          hot.clothes = 6; Body su = new Body(); for (int s = 0; s < 900; s++) su.second(hot, r); check(su.climate() == 3, "and in a full suit: stage " + su.climate());
          Body wa = new Body(); Body.In sw = calm(); sw.air = 2; sw.inWater = true; t = 0; while (wa.climate() > -2 && t < 2000) { wa.second(sw, r); t++; } check(t < 60, "cold water slows him after " + t + " s"); }
        System.out.println("the year");
        { check(Almanac.season(Almanac.year(0, 0, 7, 0)) == Almanac.SPRING && Almanac.season(Almanac.year(7, 0, 7, 0)) == Almanac.SUMMER && Almanac.season(Almanac.year(27, .9, 7, 0)) == Almanac.WINTER && Almanac.season(Almanac.year(28, 0, 7, 0)) == Almanac.SPRING, "seven days a season, twenty-eight a year");
          check(Almanac.season(Almanac.year(0, 0, 7, 21)) == Almanac.WINTER && Almanac.dayOf(Almanac.year(9, .5, 7, 0), 7) == 3, "the owner's shift and the day of the season");
          double s = Almanac.dayShare(.25, .15), w = Almanac.dayShare(.75, .15); check(Math.abs(s - .65) < 1e-9 && Math.abs(w - .35) < 1e-9 && Math.abs(Almanac.dayShare(0, .15) - .5) < 1e-9, "light: " + Almanac.minutesOfLight(s) + " min in summer, " + Almanac.minutesOfLight(w) + " in winter");
          double clock = 0; long tick = 0; int real = 0; while (clock < 24000) { clock += Almanac.clockSpeed((long) clock % 24000, s); real++; } check(Math.abs(real - 24000) < 3, "a day still takes twenty minutes: " + real + " ticks");
          int light = 0; clock = 0; while (clock < 12000) { clock += Almanac.clockSpeed((long) clock, s); light++; } check(Math.abs(light - 15600) < 3, "of which the light half takes " + light);
          check(Almanac.tint(0x79C05A, false, .35) == 0x79C05A && Almanac.tint(0x59AE30, true, .35) == 0x59AE30, "summer leaves the colours alone");
          System.out.printf("  grass %06X -> spring %06X, autumn %06X, winter %06X; leaves %06X -> spring %06X, autumn %06X, winter %06X%n", 0x79C05A, Almanac.tint(0x79C05A, false, .1), Almanac.tint(0x79C05A, false, .65), Almanac.tint(0x79C05A, false, .85), 0x59AE30, Almanac.tint(0x59AE30, true, .1), Almanac.tint(0x59AE30, true, .65), Almanac.tint(0x59AE30, true, .85));
          int ch = 0, last = -1; for (int i = 0; i < 1000; i++) { int c = Almanac.tint(0x59AE30, true, i / 1000.0); if (c != last) { ch++; last = c; } } check(ch <= Almanac.STEPS, "the colour changes " + ch + " times a year, never between two steps");
          check(Almanac.growth("wheat", .9, .8, false) == 0 && Almanac.growth("wheat", .9, .8, true) == .7 && Almanac.growth("wheat", .9, 2, false) == 1 && Almanac.growth("cabbage", .6, .8, false) == 1 && Almanac.growth("tomato", .3, .8, false) == 1 && Almanac.growth("nobody", .6, .8, false) == .6, "wheat sleeps in winter, not under glass and not in the south; cabbage likes autumn"); }
        System.out.println(bad == 0 ? "ALL RIGHT" : bad + " WRONG"); System.exit(bad == 0 ? 0 : 1);
    }
}
