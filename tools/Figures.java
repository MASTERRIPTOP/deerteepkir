import com.monolith.f35b.physics.*;
import java.util.*;

/** What the tables of the machines say, for the catalogue of the menu (tools/gen_arsenal.py): javac -d /tmp/figs src/main/java/com/monolith/f35b/physics/*.java tools/Figures.java && java -cp /tmp/figs Figures > figures.json */
public class Figures {
    static final StringBuilder O = new StringBuilder("{\n");
    static double up;
    /** up: how high the middle of the machine is over the ground (over the water for ships). */
    static void put(String id, String group, double mass, double kmh, int seats, Object... arms) {
        StringBuilder a = new StringBuilder();
        for (int i = 0; i < arms.length; i += 2) if (((Number) arms[i + 1]).intValue() > 0) a.append(a.isEmpty() ? "" : ",").append("[\"").append(arms[i]).append("\",").append(arms[i + 1]).append("]");
        if (O.length() > 2) O.append(",\n");
        O.append("\"%s\":{\"group\":\"%s\",\"mass\":%d,\"kmh\":%d,\"seats\":%d,\"up\":%s,\"arms\":[%s]}".formatted(id, group, Math.round(mass), Math.round(kmh), seats, up, a));
    }
    static int crew(String id) { return Set.of("t72b3", "t80bvm", "t64bv", "leclerc", "kf51", "type99a", "type10", "type90", "oplot", "t14", "k2", "maus", "strv103", "abramsx").contains(id) ? 3 : id.equals("ft17") ? 2 : 4; }
    public static void main(String[] x) {
        for (Fleet.Kind k : Fleet.ALL) {
            double kmh = k.spec.vMax * 3.6; up = k.spec.cg;
            if (k.ifv) put(k.id, "ifv", k.spec.mass, kmh, k.seats > 0 ? k.seats : 3 + k.squad, "dart30", k.ap, "hei30", k.he, "atgm", k.rack + k.spares);
            else if (k.arty) { String c = k.caliber > 1.5 ? "203" : ""; put(k.id, "gun", k.spec.mass, kmh, crew(k.id), "arty_guided" + c, k.ap, "arty_he" + c, k.he, "smoke", k.smoke); }
            else put(k.id, k.id.equals("goliaf") ? "gun" : "tank", k.spec.mass, kmh, crew(k.id), "ap", k.ap, k.hesh ? "squash" : "he", k.he, "barrel_atgm", k.missiles, "smoke", k.smoke);
        }
        for (Pickup.Spec k : Convoy.ALL) { up = k.cg; put(k.id, "car", k.mass, k.vMax * 3.6, k.seats.length, k.weapon == Pickup.HMG ? "hmg" : "nurs", k.weapon == Pickup.HMG || k.weapon == Pickup.ROCKETS ? k.belt + k.spare : 0); }
        for (Rig.Spec k : Rig.BONUS) {
            boolean gun = k.kin.id.equals("gepard"); up = k.cg;
            put(k.id, "rocket", k.mass, k.vMax * 3.6, 1 + Math.max(1, k.mates.length), k.shots != null ? k.shots : k.kin.id.equals("pantsir") ? "sam" : "rockets300", gun ? 0 : k.rounds, k.rounds_ != null ? k.rounds_ : gun ? "belt35" : "belt", gun || k.kin.id.equals("pantsir") ? k.belt : 0);
        }
        for (HeliModel.Spec k : HeliModel.BONUS) { up = k.cg; List<Object> a = new ArrayList<>(); if (k.names != null && !k.water) for (int i = 0; i < k.names.length; i++) { a.add(k.names[i]); a.add(k.max[i]); } put(k.id, "heli", k.mass, k.vFwd * 3.6, k.id.equals("ka50") ? 1 : Math.max(2, 1 + k.seats.length), a.toArray()); }
        up = 0;
        for (Ship.Spec k : Ship.ALL) { List<Object> a = new ArrayList<>(); for (Ship.Arm i : k.arms) if (!i.key().equals("monitor")) { a.add("w_" + i.key()); a.add(i.max()); } put(k.id, "sea", k.mass, k.vMax * 3.6, k.seats.length, a.toArray()); }
        System.out.println(O.append("\n}"));
    }
}
