package com.monolith.f35b.life;

import java.util.ArrayList;
import java.util.List;

/**
 * One man's body: blood, wounds, breath, warmth and what training has made of him. Knows nothing of the game, so all of it can be tried
 * without one (tools/LifeTest.java). The game tells it what happened ({@link #hit}, {@link #second}, {@link #quarter}) and asks what follows.
 */
public final class Body {
    public static final int HEAD = 0, CHEST = 1, ARM_L = 2, ARM_R = 3, LEG_L = 4, LEG_R = 5, ZONES = 6;
    /** How a wound bleeds. */
    public static final int DRY = 0, LIGHT = 1, MEDIUM = 2, HEAVY = 3;
    public static final int STRENGTH = 0, STAMINA = 1, AGILITY = 2, HARDY = 3, STATS = 4, TOP = 10;
    /** What struck. */
    public static final int CUT = 0, BLUNT = 1, FALL = 2, BLAST = 3, BURN = 4, OTHER = 5;
    /** What the game is told when something changes by itself. */
    public static final int FAINTED = 1, DIED = 2, CLOSED = 3, KNIT = 4, LEVEL = 5, WINDED = 6, BREATH = 7, STRAP_HURTS = 8;
    public record Event(int kind, int a, int b) { }

    // ------------------------------------------------------------------ kept between games
    public float blood = 100, pain, wind = 100, heat, wet;
    /** What can be seen there: 0 nothing, 1 blood, 2 a bandage. It goes when the place has healed. */
    public int[] dress = new int[ZONES];
    public int[] bleed = new int[ZONES], clot = new int[ZONES], strapFor = new int[ZONES], mend = new int[ZONES];
    public float[] hurt = new float[ZONES];
    public boolean[] broken = new boolean[ZONES], splint = new boolean[ZONES], strap = new boolean[ZONES];
    public boolean down, winded;
    /** Seconds: left on the ground, of being safe from the next blow, without pain, of the rush and of what follows it, of the stimulant, of the drip, of the ringing head, of the clotting agent, of warm tea, of something cool, of a good meal. */
    public float downLeft;
    public int safe, numb, rush, crash, stim, drip, dazed, clotting, warm, cool, fed;
    public float[] xp = new float[STATS], tired = new float[STATS];

    // ------------------------------------------------------------------ what the owner of the server may change
    public static class Rules {
        public boolean wounds = true, downed = true, stamina = true, fitness = true, temperature = true, temperature_damage = true;
        public int down_seconds = 120; public double fitness_rate = 1, bleeding = 1, stamina_drain = 1;
    }

    // ------------------------------------------------------------------ what the game says once a second
    public static final class In {
        /** Food bar above 16, at 6 or below; in water to the waist or deeper; under rain or snow. */
        public boolean fedWell, hungry, inWater, rained, wetsuit;
        /** Air around him in degrees; what he wears, in points of 3 degrees each; a fire close by, 0..1; shut in a cabin. */
        public double air = 18, clothes, fire; public boolean cabin;
        /** Kilograms of what he wears and carries on the body. */
        public double load;
    }
    /** What the game says four times a second. */
    public static final class Move { public boolean sprint, swim, still, drag; public int jumps; public double metres, climbed; }

    // ------------------------------------------------------------------ wounds
    private static final float[] LOSS = {0, .09f, .28f, .75f};
    /** After so many seconds a wound of its kind runs more slowly, and a light one closes: a heavy wound, and nothing done about it, two and a half minutes in all and half of the blood. */
    private static final int[] CLOT = {0, 45, 60, 40};
    public static boolean limb(int z) { return z >= ARM_L; }
    public static boolean leg(int z) { return z >= LEG_L; }
    public int worst() { int w = 0; for (int z = 0; z < ZONES; z++) if (!strap[z]) w = Math.max(w, bleed[z]); return w; }
    /** The zone that needs a hand first: the heaviest bleeding without a strap; -1 when nothing bleeds. */
    public int worstZone() { int at = -1; for (int z = 0; z < ZONES; z++) if (bleed[z] > 0 && !strap[z] && (at < 0 || bleed[z] > bleed[at])) at = z; if (at < 0) for (int z = 0; z < ZONES; z++) if (bleed[z] > 0 && (at < 0 || bleed[z] > bleed[at])) at = z; return at; }
    /** All that others see of it, four bits for each zone: how it bleeds, and blood or a bandage. */
    public int look() { int n = 0; for (int z = 0; z < ZONES; z++) n |= ((strap[z] ? 0 : bleed[z]) | dress[z] << 2) << z * 4; return n; }
    /** In so many seconds a wound that nobody dresses closes by itself; 0 where nothing runs or a strap holds it. */
    public int closes(int z) { if (strap[z]) return 0; int n = 0; for (int b = bleed[z]; b > DRY; b--) n += CLOT[b]; return Math.max(0, n - (bleed[z] > DRY ? clot[z] : 0)) / (clotting > 0 ? 4 : 1); }
    public int closes() { int n = 0; for (int z = 0; z < ZONES; z++) n = Math.max(n, closes(z)); return n; }
    public boolean bleeding() { for (int z = 0; z < ZONES; z++) if (bleed[z] > 0) return true; return false; }
    public int breaks(boolean legs) { int n = 0; for (int z = legs ? LEG_L : ARM_L; z < (legs ? ZONES : LEG_L); z++) if (broken[z]) n++; return n; }
    public boolean whole() { if (blood < 99.5f || pain > 1 || down) return false; for (int z = 0; z < ZONES; z++) if (bleed[z] > 0 || broken[z] || strap[z] || hurt[z] > .02f) return false; return true; }

    /**
     * A blow that took {@code dmg} points of health (after armour) in a zone. {@code luck} is a number 0..1 that the game rolls:
     * the same blow breaks a bone or not. Returns what it opened: the bleeding of that zone afterwards.
     */
    public int hit(int zone, float dmg, int kind, double luck, Rules r) {
        if (!r.wounds || dmg <= 0) return 0;
        hurt[zone] = Math.min(1, Math.max(hurt[zone], dmg / 10f) + dmg / 40f);
        pain = Math.min(100, pain + dmg * (kind == BURN ? 7 : 5));
        int open = switch (kind) {
            case CUT -> dmg >= 9 ? HEAVY : dmg >= 5 ? MEDIUM : dmg >= 2 ? LIGHT : DRY;
            case BLAST -> dmg >= 10 ? HEAVY : dmg >= 6 ? MEDIUM : dmg >= 3 ? LIGHT : DRY;
            case BLUNT, FALL -> dmg >= 12 ? MEDIUM : dmg >= 7 ? LIGHT : DRY;
            default -> DRY;
        };
        if (open > 0) {
            if (bleed[zone] >= open && bleed[zone] < HEAVY && dmg >= 4) open = bleed[zone] + 1;          // a second wound in the same place
            if (open > bleed[zone]) { bleed[zone] = open; clot[zone] = 0; } dress[zone] = 1;
        }
        if (limb(zone) && !broken[zone]) {
            double chance = switch (kind) { case FALL -> leg(zone) ? (dmg - 3) / 9.0 : 0; case BLAST -> (dmg - 6) / 14.0; case CUT -> (dmg - 7) / 16.0; case BLUNT -> (dmg - 6) / 12.0; default -> 0; };
            if (luck < chance) { broken[zone] = true; splint[zone] = false; mend[zone] = 900; pain = Math.min(100, pain + 25); }
        }
        if (zone == HEAD && dmg >= 4 && kind != BURN) dazed = Math.max(dazed, (int) Math.min(14, 3 + dmg));
        return bleed[zone];
    }

    // ------------------------------------------------------------------ the hands of a medic
    /**
     * A bandage on the worst wound that is not strapped off, else on a strapped one: closes a light or a medium wound and leaves of a heavy one a light one, which closes by itself.
     * Under a strap nothing runs, so there any wound is closed at once and the strap comes off ({@link #freed}). The zone, or -1 if there was nothing to dress.
     */
    public int bandage() {
        int z = worstZone(); if (z < 0) return -1;
        if (strap[z]) { bleed[z] = DRY; strap[z] = false; strapFor[z] = 0; freed++; } else bleed[z] = bleed[z] == HEAVY ? LIGHT : DRY;
        clot[z] = 0; dress[z] = 2; return z;
    }
    /** Straps that came off since the game last looked: they go back into the pocket. */
    public transient int freed;
    /** A strap above the worst wound of an arm or a leg. The zone, or -1. */
    public int tie() { int at = -1; for (int z = ARM_L; z < ZONES; z++) if (bleed[z] > 0 && !strap[z] && (at < 0 || bleed[z] > bleed[at])) at = z; if (at >= 0) { strap[at] = true; strapFor[at] = 0; } return at; }
    /** A splint on a broken limb that has none. The zone, or -1. */
    public int set() { for (int z = LEG_L; z < ZONES; z++) if (broken[z] && !splint[z]) return set(z); for (int z = ARM_L; z < LEG_L; z++) if (broken[z] && !splint[z]) return set(z); return -1; }
    private int set(int z) { splint[z] = true; mend[z] = Math.min(mend[z], 240); pain = Math.max(0, pain - 10); return z; }
    /** The whole kit: every wound dressed, every bone set, straps off. */
    public void kit() {
        for (int z = 0; z < ZONES; z++) { if (bleed[z] > DRY || dress[z] == 1) dress[z] = 2; bleed[z] = DRY; clot[z] = 0; if (strap[z]) { strap[z] = false; strapFor[z] = 0; freed++; } if (broken[z] && !splint[z]) set(z); }
        pain = Math.max(0, pain - 40);
    }
    public void painkiller() { numb = 180; pain = Math.max(0, pain - 50); }
    public void adrenaline(Rules r) { rush = 45; crash = 0; wind = windMax(); winded = false; if (down) rise(r); }
    public void stimulant() { stim = 60; wind = windMax(); winded = false; }
    public void clotter() { clotting = 60; for (int z = 0; z < ZONES; z++) if (bleed[z] > 0) { bleed[z]--; clot[z] = 0; } }
    public void saline() { drip = 28; }
    public boolean needsBlood() { return blood < 92; }

    // ------------------------------------------------------------------ down and up again
    /** Falls instead of dying. False when he is already down, or when the server does not want it. */
    public boolean fall(Rules r) { if (down || !r.downed) return false; down = true; downLeft = r.down_seconds; safe = 2; winded = false; return true; }
    public void rise(Rules r) { down = false; downLeft = 0; safe = 3; blood = Math.max(blood, 45); pain = Math.max(pain, 30); }
    /** A blow that lands on a man who is down: takes time off what he has left. True when it ends him. */
    public boolean struck(float dmg) { if (!down || safe > 0) return false; if (dmg >= 16) return true; downLeft -= dmg * 4; return downLeft <= 0; }
    /** Back from the dead: whole again, with the body he had trained. */
    public void fresh() {
        blood = 100; pain = heat = wet = 0; wind = windMax(); down = winded = false; downLeft = 0; safe = numb = rush = crash = stim = drip = dazed = clotting = warm = cool = 0;
        for (int z = 0; z < ZONES; z++) { bleed[z] = clot[z] = strapFor[z] = mend[z] = dress[z] = 0; hurt[z] = 0; broken[z] = splint[z] = strap[z] = false; }
    }

    // ------------------------------------------------------------------ once a second
    public List<Event> second(In in, Rules r) {
        List<Event> ev = new ArrayList<>(2);
        if (safe > 0) safe--; if (numb > 0) numb--; if (stim > 0) stim--; if (dazed > 0) dazed--; if (clotting > 0) clotting--; if (warm > 0) warm--; if (cool > 0) cool--; if (fed > 0) fed--;
        if (rush > 0 && --rush == 0) crash = 60; else if (crash > 0) crash--;
        for (int s = 0; s < STATS; s++) tired[s] *= .9996f;
        if (r.wounds) {
            float loss = 0;
            for (int z = 0; z < ZONES; z++) {
                if (hurt[z] > 0 && bleed[z] == DRY && !broken[z]) hurt[z] = Math.max(0, hurt[z] - .004f); if (hurt[z] <= .02f && bleed[z] == DRY) dress[z] = 0;
                if (broken[z] && --mend[z] <= 0) { broken[z] = splint[z] = false; mend[z] = 0; ev.add(new Event(KNIT, z, 0)); }
                if (strap[z]) { if (++strapFor[z] == 240) ev.add(new Event(STRAP_HURTS, z, 0)); if (strapFor[z] > 240) pain = Math.min(100, pain + .6f); if (bleed[z] == DRY) { strap[z] = false; strapFor[z] = 0; } continue; }
                int b = bleed[z]; if (b == DRY) continue;
                loss += LOSS[b]; clot[z] += clotting > 0 ? 4 : 1;
                // no wound runs for ever: a heavy one slackens by itself too, and whoever is still on his feet by then lives
                if (clot[z] > CLOT[b]) { clot[z] = 0; if (--bleed[z] == DRY) ev.add(new Event(CLOSED, z, 0)); }
            }
            loss *= (float) r.bleeding * (clotting > 0 ? .4f : 1) * (down ? .5f : 1);
            if (loss > 0) blood -= loss; else blood += in.fedWell ? .06f : in.hungry ? .01f : .03f;
            if (drip > 0) { drip--; blood += 1.1f; }
            blood = Math.max(0, Math.min(100, blood));
            int w = worst(); float floor = Math.max(w >= MEDIUM ? 15 : 0, (breaks(true) + breaks(false)) > 0 ? unset() ? 28 : 10 : 0);
            pain = Math.max(Math.min(pain, 100), 0); if (pain > floor) pain = Math.max(floor, pain - (numb > 0 ? 1.6f : w >= MEDIUM ? .2f : .7f)); else if (pain < floor) pain = Math.min(floor, pain + .5f);
            if (!down && blood < 35 && r.downed) { fall(r); ev.add(new Event(FAINTED, 0, 0)); }
            if (down) {
                downLeft -= w == HEAVY ? 2.4f : w == MEDIUM ? 1.6f : w == LIGHT ? 1 : .5f;
                if (downLeft <= 0 || blood <= 10) ev.add(new Event(DIED, 0, 0));
            } else if (blood <= 6) ev.add(new Event(DIED, 0, 0));
        }
        if (r.temperature) warmth(in);
        return ev;
    }
    /** A second of somebody who has no more of a body than his wounds, a soldier: they close as they do on anybody. */
    public void idle() { for (int z = 0; z < ZONES; z++) if (bleed[z] > DRY) { if (++clot[z] > CLOT[bleed[z]]) { clot[z] = 0; bleed[z]--; } } else { hurt[z] = Math.max(0, hurt[z] - .004f); if (hurt[z] <= .02f) dress[z] = 0; } }
    private boolean unset() { for (int z = ARM_L; z < ZONES; z++) if (broken[z] && !splint[z]) return true; return false; }

    // ------------------------------------------------------------------ warmth
    /** What the air feels like under what he wears, in degrees. */
    public double feels(In in) {
        double t = in.cabin ? in.air + (20 - in.air) * .8 : in.air;
        boolean cold = t < 20; double c = in.wetsuit && in.inWater ? Math.max(in.clothes, 2) : in.clothes * (wet > .3f ? .5 : 1);      // a diver's suit is made for the water
        t += cold ? c * 3 : c * .8;
        if (in.inWater) t += in.wetsuit ? (cold ? -5 : -1) : cold ? -18 : -6; else if (wet > .05f) t += (cold ? -7 : -3) * wet;
        t += in.fire * (cold ? 22 : 6);
        if (warm > 0) t += 6; if (cool > 0) t -= 5; if (rush > 0 || stim > 0) t += 2;
        return t;
    }
    /** Where the body is heading: 0 is comfort, -100 frozen through, +100 a heat stroke. */
    public double balance(double feels) {
        double band = 1.2 * level(HARDY), lo = 12 - band, hi = 26 + band * .8;
        return feels < lo ? Math.max(-140, (feels - lo) * 3) : feels > hi ? Math.min(140, (feels - hi) * 4) : 0;
    }
    private void warmth(In in) {
        wet = in.inWater ? 1 : in.rained && in.clothes < 99 ? Math.min(1, wet + .04f) : Math.max(0, wet - (in.fire > .2 ? .05f : in.cabin ? .03f : .012f));
        double to = balance(feels(in)), rate = in.inWater ? .06 : (to > heat) == (heat < 0) ? .045 : .022;      // getting back to comfort is quicker than leaving it
        heat += (float) ((to - heat) * rate); heat = Math.max(-100, Math.min(100, heat));
    }
    /** 0 fine; 1 shivering or sweating; 2 slowed; 3 it hurts. Cold is negative. */
    public int climate() { float h = Math.abs(heat); int k = h >= 92 ? 3 : h >= 70 ? 2 : h >= 40 ? 1 : 0; return heat < 0 ? -k : k; }

    // ------------------------------------------------------------------ breath
    public float windMax() { return 100 + 12 * level(STAMINA); }
    /** Four times a second. Kilograms count against strength; an exoskeleton is told as a negative load. */
    public List<Event> quarter(Move m, double load, Rules r) {
        List<Event> ev = new ArrayList<>(1);
        if (r.fitness) {
            if (m.sprint) { gain(STAMINA, m.metres * .08, r, ev); gain(AGILITY, m.metres * .02, r, ev); }
            if (m.swim) gain(STAMINA, m.metres * .2, r, ev);
            if (m.jumps > 0) gain(AGILITY, m.jumps * .5, r, ev);
            if (m.climbed > 0) gain(AGILITY, m.climbed * .3, r, ev);
            if (m.drag && m.metres > 0) { gain(STRENGTH, .15, r, ev); gain(STAMINA, .05, r, ev); }
            if (load >= 10 && m.metres > 0 && !m.swim) gain(STRENGTH, m.metres * load / 40 * .02, r, ev);
            if (Math.abs(heat) >= 20 && Math.abs(heat) < 92) gain(HARDY, Math.abs(heat) >= 60 ? .075 : .04, r, ev);
        }
        if (!r.stamina) { wind = windMax(); winded = false; return ev; }
        float max = windMax(), before = wind; double kg = Math.max(0, load) * (1 - .05 * level(STRENGTH)), heavy = 1 + kg / 50, use = 0;
        if (m.sprint) use += 2.2 * heavy; else if (m.swim) use += 1.2 * heavy; if (m.drag && !m.still) use += 1.4 * (1 - .05 * level(STRENGTH));
        use = use * .25 + m.jumps * 1.2 * heavy;
        use *= r.stamina_drain * (stim > 0 ? 0 : rush > 0 ? .3 : 1) * (heat >= 40 ? 1.3 : 1);
        if (use > 0) { wind -= (float) use; rest = 0; }
        else if (++rest > 4) {
            double back = (m.still ? 5 : 3) * (1 + .06 * level(STAMINA)) * (crash > 0 ? .5 : 1) * (blood < 75 ? .6 : 1) * (heat <= -40 ? .7 : 1) * (pain() > 60 ? .7 : 1);
            wind = Math.min(max, wind + (float) (back * .25));
        }
        if (wind <= 0) { wind = 0; if (!winded) { winded = true; ev.add(new Event(WINDED, 0, 0)); } } else if (winded && wind >= max * .3f) { winded = false; ev.add(new Event(BREATH, 0, 0)); }
        if (wind > max) wind = max;
        windRate = (wind - before) * 4;
        return ev;
    }
    private transient int rest;
    /** How fast the breath goes or comes back just now, a second: for the bar, which moves between two messages. */
    public transient float windRate;

    // ------------------------------------------------------------------ training
    public static int need(int level) { return 40 * level * (level + 1); }
    public int level(int stat) { int l = 0; while (l < TOP && xp[stat] >= need(l + 1)) l++; return l; }
    /** 0..1 of the way to the next level. */
    public float towards(int stat) { int l = level(stat); return l >= TOP ? 1 : (xp[stat] - need(l)) / (need(l + 1) - need(l)); }
    public void gain(int stat, double n, Rules r, List<Event> ev) {
        if (!r.fitness || n <= 0) return; int was = level(stat);
        double k = 1 / (1 + tired[stat] / 150.0) * (fed > 0 ? 1.5 : 1) * r.fitness_rate;
        xp[stat] = (float) Math.min(need(TOP), xp[stat] + n * k); tired[stat] += (float) n;
        if (level(stat) > was && ev != null) ev.add(new Event(LEVEL, stat, level(stat)));
    }
    /** A night's sleep: the muscles are rested. */
    public void slept() { for (int s = 0; s < STATS; s++) tired[s] *= .25f; }
    /** How tired the muscles of this kind are, 0..1: at 1 training gives half. */
    public float weary(int stat) { return Math.min(1, tired[stat] / 150f); }

    // ------------------------------------------------------------------ what it all does to him
    /** Pain as he feels it. */
    public float pain() { return numb > 0 ? pain * .25f : pain; }
    /** 0 fine, 1 pale, 2 barely standing. */
    public int weak() { return blood < 55 ? 2 : blood < 75 ? 1 : 0; }
    /** Walking speed, times this. */
    public double pace() {
        if (down) return .22;
        double k = 1; int legs = breaks(true);
        if (legs > 0) { boolean set = true; for (int z = LEG_L; z < ZONES; z++) if (broken[z] && !splint[z]) set = false; k *= legs == 2 ? (set ? .65 : .4) : (set ? .82 : .65); }
        k *= weak() == 2 ? .75 : weak() == 1 ? .9 : 1;
        if (pain() > 70) k *= .85; if (Math.abs(climate()) >= 2) k *= .85; if (winded) k *= .8;
        k *= 1 + .01 * level(AGILITY);
        if (rush > 0) k *= 1.15; if (stim > 0) k *= 1.2;
        return k;
    }
    public boolean mayRun() { return !down && !winded && breaks(true) == 0 && weak() < 2; }
    /** Jump height, times this. */
    public double spring() { if (down) return 0; int legs = breaks(true); return (legs == 2 ? .4 : legs == 1 ? .6 : 1) * (1 + .015 * level(AGILITY)); }
    /** Speed of the hands: blows and digging. */
    public double hands() { if (down) return .1; int arms = breaks(false); boolean set = true; for (int z = ARM_L; z < LEG_L; z++) if (broken[z] && !splint[z]) set = false; return (arms == 0 ? 1 : arms == 2 ? (set ? .7 : .45) : (set ? .85 : .7)) * (Math.abs(climate()) >= 2 ? .85 : 1); }
    /** How much the hands shake, 0..1: a broken arm, pain, cold, loss of blood. */
    public double shake() { double s = breaks(false) * .25 + Math.max(0, pain() - 35) / 130 + (heat <= -40 ? .15 : 0) + (heat <= -70 ? .15 : 0) + weak() * .12 + (dazed > 0 ? .3 : 0) + (crash > 0 ? .1 : 0); return Math.min(1, s); }
    /** Blows hit harder by this share. */
    public double punch() { return .025 * level(STRENGTH); }
    /** Hearts on top of the usual ten, in points of health. */
    public double hearts() { return .4 * level(HARDY); }
}
