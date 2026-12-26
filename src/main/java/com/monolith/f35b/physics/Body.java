package com.monolith.f35b.physics;

/** Anything heavy that obeys the same laws: tanks, trucks, cars, helicopters, aircraft and what is left of them. */
public interface Body {
    V3 cog();
    /** World, m/s. */
    V3 speed3();
    /** Body axes, rad/s. */
    V3 spin();
    Quat pose3();
    void put(V3 at, V3 speed, V3 spin);
    Shape shape();

    /**
     * @param inertia about the body axes  @param boxes {x0, y0, z0, x1, y1, z1} from the centre of gravity
     * @param air    cubic metres it displaces with everything still dry  @param leak part of that lost per second under water
     * @param fixed  far too heavy to be moved by the others
     */
    record Shape(double mass, V3 inertia, double[][] boxes, double air, double leak, boolean fixed) {
        public static Shape of(double mass, V3 inertia, double air, double leak, double... box) {
            double[][] b = new double[box.length / 6][];
            for (int i = 0; i < b.length; i++) b[i] = java.util.Arrays.copyOfRange(box, i * 6, i * 6 + 6);
            return new Shape(mass, inertia, b, air, leak, false);
        }
        public double radius() {
            double r = 0;
            for (double[] b : boxes) r = Math.max(r, Math.sqrt(sq(b[0], b[3]) + sq(b[1], b[4]) + sq(b[2], b[5])));
            return r;
        }
        /** Area a blast from the side can push on, m2. */
        public double area() { double top = boxes[0][4]; for (double[] b : boxes) top = Math.max(top, b[4]); return (boxes[0][5] - boxes[0][2]) * (top - boxes[0][1]); }
        private static double sq(double a, double b) { double m = Math.max(Math.abs(a), Math.abs(b)); return m * m; }
    }
}
