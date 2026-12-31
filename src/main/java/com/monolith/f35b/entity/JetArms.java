package com.monolith.f35b.entity;

import com.monolith.f35b.physics.V3;

/** What an aircraft carries. Three slots each, the first one is always the main weapon. */
public final class JetArms {
    public static final int GUN = 0, GATLING = 1, AAM = 2, AGM = 3, BOMB = 4, SMART = 5, BUSTER = 6, FAB = 7, FOAB = 8, MAP = 9, ROCKETS = 10, SPRAY = 11, PHOTO = 12, JAM = 13, /* guns that look out of the left side: the aircraft flies round what they shoot at */ SIDE = 14;

    /**
     * @param key    translation key of the name
     * @param bay    carried inside: the doors have to open first
     * @param pause  ticks between two shots
     * @param from   where they leave the aircraft, model axes, from the centre of gravity; used in turn
     */
    public record Slot(String key, int type, int max, boolean bay, int pause, V3... from) {
        /** Goes on as long as the trigger is held. */
        public boolean gun() { return type <= GATLING || type == SPRAY; }
        /** Neither a gun nor anything that flies off: a camera, a jammer. */
        public boolean box() { return type == PHOTO || type == JAM; }
        public boolean bomb() { return type >= BOMB && type <= FOAB; }
        /** Goes to a point on the map. */
        public boolean map() { return type == MAP; }
        /** Unguided, fired in a stream along the nose. */
        public boolean rockets() { return type == ROCKETS; }
        /** Shoots to the left, where the gunner looks. */
        public boolean side() { return type == SIDE; }
        /** Needs a target before it goes. */
        public boolean seeker() { return type == AAM || type == AGM; }
        public int shell() { return type == SIDE ? key.equals("m102") ? ShellEntity.HE152 : key.equals("l60") ? ShellEntity.HE : ShellEntity.GAU : type == MAP ? key.equals("kinzhal") ? ShellEntity.ATACMS : ShellEntity.CRUISE
                : new int[]{ShellEntity.CANNON, ShellEntity.GAU, ShellEntity.SAM, ShellEntity.AGM, ShellEntity.MK82, ShellEntity.GBU, ShellEntity.MOP, ShellEntity.FAB, ShellEntity.FOAB, 0, ShellEntity.ROCKET, ShellEntity.MK82, 0, 0}[type]; }
    }

    private static V3 v(double x, double y, double z) { return new V3(x, y, z); }

    public static final Slot[] F35B = {
            new Slot("gau22", GUN, 220, false, 1, v(0, -1.12, -1.6)),                       // pod on the keel
            new Slot("aim120", AAM, 4, true, 12, v(-0.84, -1.15, 0.7), v(0.84, -1.15, 0.7)),
            new Slot("gbu32", SMART, 4, true, 10, v(-0.52, -1.25, 0.75), v(0.52, -1.25, 0.75))};
    public static final Slot[] SU57 = {
            new Slot("gsh301", GUN, 180, false, 1, v(0.95, 0.15, -3.8)),
            new Slot("r77", AAM, 6, false, 12, v(-0.5, -1.0, 0), v(0.5, -1.0, 0)),
            new Slot("kab500", SMART, 4, false, 10, v(-0.5, -1.1, 1), v(0.5, -1.1, 1))};
    public static final Slot[] SU47 = {
            new Slot("gsh301", GUN, 180, false, 1, v(-0.98, 0.12, -4.9)),
            new Slot("r77", AAM, 6, false, 12, v(-5.6, -0.52, 0), v(5.6, -0.52, 0), v(-4.2, -0.52, 0), v(4.2, -0.52, 0), v(-7.8, 0, -1), v(7.8, 0, -1)),
            new Slot("kab500", SMART, 2, false, 14, v(-2.75, -0.8, 1.5), v(2.75, -0.8, 1.5))};
    public static final Slot[] A10 = {
            new Slot("gau8", GATLING, 1174, false, 1, v(-0.06, -0.60, -8.4)),
            new Slot("maverick", AGM, 6, false, 14, v(-3.95, -0.7, -0.4), v(3.95, -0.7, -0.4)),
            new Slot("mk82", BOMB, 6, false, 6, v(-1.55, -1.1, 0), v(1.55, -1.1, 0), v(-5.2, -0.8, 0), v(5.2, -0.8, 0), v(-6.2, -0.7, 0), v(6.2, -0.7, 0))};
    public static final Slot[] B2 = {
            new Slot("mk82", BOMB, 80, true, 2, v(-1.04, -1.7, -2.6), v(1.04, -1.7, -2.6), v(-1.04, -1.7, 0.4), v(1.04, -1.7, 0.4)),
            new Slot("gbu31", SMART, 16, true, 6, v(-1.04, -1.7, -1.2), v(1.04, -1.7, -1.2)),
            new Slot("gbu57", BUSTER, 2, true, 30, v(-1.04, -1.8, -1.2), v(1.04, -1.8, -1.2))};

    // ----------------------------------------------------------- the bonus squadron
    public static final Slot[] F22 = {
            new Slot("m61", GUN, 480, false, 1, v(1.05, 0.42, -3.2)),
            new Slot("aim120", AAM, 6, true, 10, v(-0.72, -1.05, -0.4), v(0.72, -1.05, -0.4), v(-0.44, -1.05, -0.6), v(0.44, -1.05, -0.6), v(-0.18, -1.05, -0.4), v(0.18, -1.05, -0.4)),
            new Slot("gbu39", SMART, 8, true, 7, v(-0.45, -1.15, 0.3), v(0.45, -1.15, 0.3))};
    public static final Slot[] J20 = {
            new Slot("gsh301", GUN, 220, false, 1, v(-1.05, 0.30, -3.6)),
            new Slot("pl15", AAM, 8, true, 10, v(-0.74, -1.10, -1.3), v(0.74, -1.10, -1.3), v(-0.30, -1.10, -1.3), v(0.30, -1.10, -1.3)),
            new Slot("ls6", SMART, 6, true, 8, v(-0.5, -1.2, 0), v(0.5, -1.2, 0))};
    public static final Slot[] RAFALE = {
            new Slot("m791", GUN, 250, false, 1, v(0.95, -0.35, -2.2)),
            new Slot("mica", AAM, 8, false, 9, v(-5.31, -0.2, 0.5), v(5.31, -0.2, 0.5), v(-3.55, -0.7, 0.2), v(3.55, -0.7, 0.2)),
            new Slot("aasm", AGM, 6, false, 12, v(-2.55, -0.9, -0.5), v(2.55, -0.9, -0.5))};
    public static final Slot[] TYPHOON = {
            new Slot("bk27", GUN, 300, false, 1, v(1.10, 0.18, -2.4)),
            new Slot("meteor", AAM, 6, false, 9, v(-0.86, -1.4, 0), v(0.86, -1.4, 0), v(-3.75, -0.65, 0.4), v(3.75, -0.65, 0.4), v(-4.55, -0.65, 1.4), v(4.55, -0.65, 1.4)),
            new Slot("stormshadow", MAP, 2, false, 24, v(-2.75, -1.1, 0.4), v(2.75, -1.1, 0.4))};
    public static final Slot[] SU25 = {
            new Slot("gsh302", GATLING, 750, false, 1, v(-0.28, -1.0, -7.0)),
            new Slot("kh29", AGM, 4, false, 16, v(-3.75, -0.7, -1.5), v(3.75, -0.7, -1.5)),
            new Slot("s8", ROCKETS, 80, false, 2, v(-2.85, -0.65, -1.6), v(2.85, -0.65, -1.6), v(-4.65, -0.6, -1.3), v(4.65, -0.6, -1.3))};
    public static final Slot[] TU160 = {
            new Slot("fab3000", FAB, 10, true, 9, v(0, -2.3, -10.9), v(0, -2.3, -3.2)),
            new Slot("x101", MAP, 12, true, 8, v(0, -2.2, -10.9), v(0, -2.2, -3.2)),
            new Slot("fab9000", BUSTER, 2, true, 40, v(0, -2.4, -10.9), v(0, -2.4, -3.2))};
    public static final Slot[] IL76 = {
            new Slot("fab500", BOMB, 24, true, 4, v(-0.7, -3.4, 14.5), v(0.7, -3.4, 14.5)),
            new Slot("fab3000", FAB, 4, true, 16, v(0, -3.6, 14.8)),
            new Slot("foab", FOAB, 1, true, 60, v(0, -3.8, 15.5))};
    public static final Slot[] C17 = {
            new Slot("mk82", BOMB, 24, true, 4, v(-1.0, -3.7, 12.5), v(1.0, -3.7, 12.5)),
            new Slot("gbu31", SMART, 8, true, 10, v(0, -3.8, 12.8)),
            new Slot("moab", FOAB, 1, true, 60, v(0, -4.0, 13.5))};
    public static final Slot[] AN124 = {
            new Slot("fab500", BOMB, 48, true, 3, v(-1.2, -4.2, 19.5), v(1.2, -4.2, 19.5)),
            new Slot("fab3000", FAB, 10, true, 14, v(0, -4.4, 20)),
            new Slot("foab", FOAB, 2, true, 60, v(0, -4.8, 21))};
    public static final Slot[] FANTOM = {
            new Slot("gsh630", GATLING, 1500, false, 1, v(0.85, -0.15, -5.6)),
            new Slot("r37", AAM, 8, true, 8, v(-0.66, -0.95, 0.8), v(0.66, -0.95, 0.8), v(-0.24, -0.95, 0.8), v(0.24, -0.95, 0.8)),
            new Slot("kinzhal", MAP, 4, true, 20, v(0, -1.1, 0.8))};

    private JetArms() { }
}
