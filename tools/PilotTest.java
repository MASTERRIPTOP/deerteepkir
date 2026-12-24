import com.monolith.f35b.physics.*;
/** Acceptance flights from the brief, flown on the bare flight model at Minecraft's tick rate. */
public class PilotTest {
    static final double H=.05/4; static FlightModel.Ground g=FlightModel.flat(64);
    static double maxJerk,minVs,maxVs,maxAcc; static V3 pa;
    static void run(Airframe a,FlightState s,Controls c,double t){ for(int i=0;i<t/.05;i++){V3 v0=s.vel;for(int k=0;k<4;k++)FlightModel.step(a,s,c,H,g);V3 ac=s.vel.sub(v0).mul(20);if(pa!=null)maxJerk=Math.max(maxJerk,ac.sub(pa).len());pa=ac;minVs=Math.min(minVs,s.vel.y);maxVs=Math.max(maxVs,s.vel.y);maxAcc=Math.max(maxAcc,ac.len());} }
    static void reset(){maxJerk=maxAcc=0;minVs=99;maxVs=-99;pa=null;}
    static double bank(FlightState s){return s.q.bankDeg();} static double pit(FlightState s){return Math.toDegrees(Math.asin(s.q.forward().y));}
    static void p(String n,FlightState s){System.out.printf("%-34s h %6.1f  V %6.1f  vs %5.1f  pitch %5.1f bank %5.1f noz %.2f fan %.2f n1 %.2f gnd %b dmg %.2f | dVs %.1f..%.1f jerk %.1f m/s2%n",n,s.pos.y-64,s.tas,s.vel.y,pit(s),bank(s),s.nozzle,s.fanRpm,s.n1,s.onGround,s.damage,minVs,maxVs,maxJerk);reset();}
    static FlightState park(Airframe a){FlightState s=new FlightState();s.pos=new V3(0,64+a.gearLeft.z+a.wheelR,0);s.fuel=a.fuelMax;return s;}
    static void hold(Airframe a,FlightState s,Controls c,double alt,double t){for(double x=0;x<t;x+=.05){c.pitch=Math.max(-.3,Math.min(.3,(alt+64-s.pos.y)*.01-s.vel.y*.04));run(a,s,c,.05);}c.pitch=0;}
    public static void main(String[] z){
        Airframe a=Airframe.F35B;FlightState s=park(a);Controls c=new Controls();c.brake=true;reset();
        run(a,s,c,3);p("F-35B parked",s); c.engineOn=true;run(a,s,c,8);p("engine started",s);
        c.stovlLever=1;run(a,s,c,10);p("VTOL armed on the ground",s);
        c.climb=1;run(a,s,c,6);c.climb=0;run(a,s,c,4);p("vertical takeoff, full fuel",s);
        double x0=s.pos.x,z0=s.pos.z;run(a,s,c,20);System.out.printf("   drift in 20 s hands off: %.2f m%n",Math.hypot(s.pos.x-x0,s.pos.z-z0));reset();
        c.roll=.6;run(a,s,c,5);p("slide right",s);c.roll=0;run(a,s,c,7);p("stick released",s);c.pitch=-1;run(a,s,c,6);p("forward",s);c.pitch=0;run(a,s,c,9);p("released",s);
        c.yaw=1;run(a,s,c,4);c.yaw=0;run(a,s,c,2);p("yaw turn",s);
        c.stovlLever=0;c.throttle=1;for(int i=0;i<8;i++){run(a,s,c,3);p("outbound +"+(i+1)*3+" s",s);} c.gearUp=true;run(a,s,c,6);p("clean",s);hold(a,s,c,120,15);p("accelerated",s);
        c.throttle=.5;hold(a,s,c,150,25);p("cruise",s);
        c.throttle=.12;c.gearUp=false;hold(a,s,c,150,12);p("slowing",s);
        c.stovlLever=1;for(int i=0;i<9;i++){run(a,s,c,5);p("inbound +"+(i+1)*5+" s",s);}
        c.climb=-1;double t=0;while(!s.onGround&&t<120){run(a,s,c,.05);t+=.05;}System.out.printf("   touchdown after %.0f s at %.2f m/s%n",t,s.touchVs);run(a,s,c,4);p("vertical landing",s);c.stovlLever=0;run(a,s,c,8);p("system stowed",s);
        for(Airframe b:new Airframe[]{Airframe.F35B,Airframe.SU57,Airframe.SU47,Airframe.A10,Airframe.B2}){System.out.println("---- runway: "+b.name);s=park(b);c=new Controls();c.engineOn=true;c.brake=true;run(b,s,c,9);reset();
            c.brake=false;c.throttle=.25;run(b,s,c,6);c.throttle=.0;c.yaw=.5;run(b,s,c,3);c.yaw=0;p("taxi and turn",s);
            z0=s.pos.z;x0=s.pos.x;c.throttle=1;t=0;double dbg=0;while((s.onGround||s.pos.y<67)&&t<40){c.pitch=s.tas>62&&s.q.forward().y<.17?.35:0;run(b,s,c,.05);t+=.05;if(t>dbg&&System.getenv("DBG")!=null){dbg+=2;p("   roll",s);}}System.out.printf("   lift-off %.0f m, %.1f s%n",Math.hypot(s.pos.x-x0,s.pos.z-z0),t);run(b,s,c,4);c.gearUp=true;c.pitch=0;run(b,s,c,5);p("climb out",s);
            for(double[] k:new double[][]{{1.0},{3.0},{6.0}}){s=park(b);s.engine=1;s.n1=.3;s.pos=new V3(0,64+3.2,0);s.vel=s.q.forward().mul(72).add(new V3(0,-k[0],0));s.q=Quat.axisAngle(new V3(1,0,0),Math.toRadians(6));c=new Controls();c.engineOn=true;c.throttle=.1;reset();t=0;
                while(!s.onGround&&t<30){run(b,s,c,.05);t+=.05;}c.pitch=0;c.brake=true;c.throttle=0;double tv=s.touchVs,mh=0;z0=s.pos.z;for(int i=0;i<400;i++){run(b,s,c,.05);mh=Math.max(mh,s.pos.y-64-b.gearLeft.z-b.wheelR);if(s.tas<1)break;}
                System.out.printf("   landing sink %.1f m/s: peak CG above rest %.2f m, touches %d, stop %.0f m, damage %.2f%n",tv,mh,s.touches,Math.abs(s.pos.z-z0),s.damage);}
        }
        for(Airframe b:new Airframe[]{Airframe.SU57,Airframe.SU47,Airframe.A10,Airframe.B2}){System.out.println("---- figures "+b.name);double v0=b==Airframe.A10?140:170;
        s=park(b);s.engine=1;s.n1=1;s.gear=0;s.pos=new V3(0,164,0);s.vel=s.q.forward().mul(v0);c=new Controls();c.engineOn=true;c.gearUp=true;c.throttle=1;double turn=0;c.roll=1;t=0;while(turn<360&&t<14){run(b,s,c,.05);turn+=Math.toDegrees(s.omega.x)*.05;t+=.05;}c.roll=0;run(b,s,c,1);System.out.printf("   barrel: 360 deg in %.1f s, residual roll rate %.0f%n",t,Math.toDegrees(s.omega.x));
        s=park(b);s.engine=1;s.n1=1;s.gear=0;s.pos=new V3(0,164,0);s.vel=s.q.forward().mul(v0);c.pitch=1;turn=0;t=0;double top=0;while(turn<360&&t<70){run(b,s,c,.05);turn+=Math.toDegrees(s.omega.y)*.05;top=Math.max(top,s.pos.y-164);t+=.05;}System.out.printf("   loop: %.1f s, height %.0f m, exit V %.0f%n",t,top,s.tas);
            s=park(b);s.engine=1;s.n1=1;s.gear=0;s.pos=new V3(0,164,0);s.vel=s.q.forward().mul(v0);c=new Controls();c.engineOn=true;c.gearUp=true;c.throttle=1;hold(b,s,c,100,60);p("   level, full power",s);
            c.throttle=.6;hold(b,s,c,100,60);p("   60%",s);
            s.vel=s.q.forward().mul(v0);c.roll=1;run(b,s,c,.8);c.roll=0;c.pitch=.6;double h0=s.pos.y;run(b,s,c,6);p("   banked pull",s);c.pitch=0;run(b,s,c,4);p("   hands off",s);
        }
        Airframe b=Airframe.SU57;
        s=park(b);s.engine=1;s.n1=.8;s.gear=0;s.pos=new V3(0,164,0);s.vel=s.q.forward().mul(120);c=new Controls();c.engineOn=true;c.gearUp=true;c.throttle=.8;run(b,s,c,2);double am=0,vm=999;c.highAlpha=true;c.pitch=1;for(t=0;t<8;t+=.05){if(s.alphaDeg>85||t>1.8){c.pitch=0;c.highAlpha=false;}run(b,s,c,.05);am=Math.max(am,s.alphaDeg);vm=Math.min(vm,s.tas);if(t>1&&t<1.05)System.out.printf("   (1 s: AoA %.0f)%n",s.alphaDeg);}System.out.printf("   cobra: AoA %.0f, V down to %.0f, after 8 s AoA %.0f V %.0f pitch %.0f bank %.0f height %+.0f%n",am,vm,s.alphaDeg,s.tas,pit(s),bank(s),s.pos.y-164);
        java.util.Random r=new java.util.Random(3);for(Airframe q:new Airframe[]{a,b,Airframe.SU47,Airframe.A10,Airframe.B2}){s=park(q);s.engine=1;s.pos=new V3(0,260,0);s.vel=s.q.forward().mul(120);c=new Controls();c.engineOn=true;for(int i=0;i<600;i++){c.pitch=r.nextDouble()*2-1;c.roll=r.nextDouble()*2-1;c.yaw=r.nextDouble()*2-1;c.climb=r.nextDouble()*2-1;c.throttle=r.nextDouble();c.stovlLever=r.nextInt(2);c.highAlpha=r.nextBoolean();run(q,s,c,.2);}System.out.println("   random stick "+q.name+" finite "+s.finite());}
    }
}
