import com.monolith.f35b.physics.*;
import java.util.*;
public class HullTest {
    static int bad=0; static void ok(boolean b,String s){ if(!b)bad++; System.out.println((b?"ok ":"BAD ")+s); }
    /** walk with vanilla-like gravity against all groups; ground at y=0 */
    static V3 go(Map<Hull.Group,Hull.Pose> G,V3 p,double vx,double vz,int n,double ground,boolean[] fl){
        double vy=0; boolean on=true;
        for(int i=0;i<n;i++){ vy=on?-0.0784:(vy-0.08)*0.98; V3 m=new V3(vx,vy,vz); boolean floor=false,g0=on;
            if(p.y+m.y<=ground){ m=new V3(m.x,ground-p.y,m.z); floor=true; }
            for(int pass=0;pass<2;pass++) for(var e:G.entrySet()){ var w=Hull.walk(e.getKey(),e.getValue(),p,.3,1.8,m,g0||floor,.6,g0?.4:0); m=w.m; floor|=w.floor; }
            p=p.add(m); on=floor; }
        fl[0]=on; return p; }
    public static void main(String[] a){
        long t=System.nanoTime(); Hull.load(); System.out.println(Hull.ALL.size()+" hulls "+(System.nanoTime()-t)/1000000+" ms");
        Quat lv=Quat.fromYawPitchRoll(37,0,0);
        for(String k:new TreeSet<>(Hull.ALL.keySet())){ Hull h=Hull.ALL.get(k); var f=new Hull.Pose(new V3(100,0,50),lv); Map<Hull.Group,Hull.Pose> G=new LinkedHashMap<>(); for(var g:h.groups.values()) G.put(g,f);
            // dropped from above in the middle of the body: must land on it and stay
            var b=h.groups.get("body"); boolean[] fl={false}; V3 p=f.out(new V3(0,b.hi+3,Math.min(1,b.z1()-.5))); V3 e=go(G,p,0,0,200,0,fl); if(!fl[0]||e.y<.3) ok(false,k+" falls through to "+e.y);
            // from eight sides at the hull on the ground: never ends up inside
            int in=0; for(int i=0;i<16;i++){ double an=i*Math.PI/8; V3 s=new V3(100+Math.cos(an)*(h.reach+2),0,50+Math.sin(an)*(h.reach+2)); V3 q=go(G,s,-Math.cos(an)*.216,-Math.sin(an)*.216,(int)(h.reach*12),0,fl); for(var g:G.keySet()) if(Hull.inside(g,f,q,.29,1.79)) {in++;break;} } if(in>0) ok(false,k+" walked into "+in);
            // a tilted deck
            var f2=new Hull.Pose(new V3(100,0,50),Quat.fromYawPitchRoll(200,9,6)); Map<Hull.Group,Hull.Pose> G2=new LinkedHashMap<>(); for(var g:h.groups.values()) G2.put(g,f2); p=f2.out(new V3(0,b.hi+1.5,0)); V3 e1=go(G2,p,0,0,100,-50,fl),e2=go(G2,e1,0,0,200,-50,fl); if(fl[0]&&e2.sub(e1).len()>.02) ok(false,k+" slides on a slope "+e2.sub(e1)); 
        }
        ok(true,"all hulls stood on and walked at");
        double D=Math.PI/180;
        // up the ramp of each transport, to the far end of the hold and back out
        hold("il76",new double[]{0,20},new double[]{0,-8},.42/.42,Map.of("ramp",42.,"cargoDoor_l",105.,"cargoDoor_r",105.),2.14);
        hold("c17",new double[]{0,20},new double[]{0,-10},1,Map.of("ramp",24.,"aftDoor",35.),1.85);
        hold("an124",new double[]{0,-41},new double[]{0,8},1,Map.of("visor",90.,"rampf1",-14.7,"rampr",-33.,"petal_l",0.,"petal_r",0.),2.05);
        hold("mi26",new double[]{0,10},new double[]{0,-3},1,Map.of("ramp",.72/D,"cargoDoor_l",-2.6,"cargoDoor_r",-2.6),.82);
        hold("zubr",new double[]{0,-40},new double[]{0,18},1,Map.of("ramp",-2.426/D),3.22);
        System.out.println(bad==0?"ALL OK":"BAD "+bad); }
    static void hold(String k,double[] s,double[] e,double q,Map<String,Double> ang,double floor){ Hull h=Hull.ALL.get(k); var f=new Hull.Pose(new V3(100,0,50),Quat.fromYawPitchRoll(37,0,0)); Map<Hull.Group,Hull.Pose> G=new LinkedHashMap<>();
        for(var g:h.groups.values()){ Hull.Pose p=f; double an=Math.toRadians(ang.getOrDefault(g.name,0.)); if(ang.getOrDefault(g.name,0.)==-2.6) continue; V3 ax=g.name.startsWith("cargo")&&k.equals("mi26")?new V3(0,1,0):g.name.equals("ramp")&&k.equals("mi26")?new V3(1,0,0):g.axis;
            if(g.name.equals("ramp~")) p=f; else if(g.name.equals("rampf2")){ var r=h.groups.get("rampf1"); p=p.turned(r.pivot,r.axis,Math.toRadians(-14.7)); } else p=p.turned(g.pivot,ax,an); G.put(g,p); }
        V3 p=f.out(new V3(s[0],0,s[1])),t=f.out(new V3(e[0],0,e[1])); V3 d=t.sub(p).norm(); boolean[] fl={false}; V3 r=p; int n=0; StringBuilder tr=new StringBuilder(); while(n++<400){ r=go(G,r,d.x*.216,d.z*.216,1,0,fl); if(n%20==0){ V3 l=f.in(r); if(n==200) for(var g:G.entrySet()){ var ww=Hull.walk(g.getKey(),g.getValue(),r,.3,1.8,new V3(d.x*.216,0,d.z*.216),true,.6,.4); double[] bx={-.3,l.y+.65,l.z-.5,.3,l.y+2.4,l.z+.3}; System.out.println("  stuck "+g.getKey().name+" "+ww.wall+" "+ww.floor+" "+l+" headroom "+g.getKey().overlaps(bx)); } tr.append(String.format(" %.1f/%.2f",l.z,l.y)); } if(t.sub(r).dot(d)<0) break; }
        V3 l=f.in(r); ok(t.sub(r).dot(d)<0.3&&Math.abs(l.y-floor)<.35,k+" into the hold: z "+l.z+" y "+l.y+tr);
        V3 b=r; n=0; while(n++<400){ V3 o=b; b=go(G,b,-d.x*.216,-d.z*.216,1,0,fl); if(n==200&&k.equals("mi26")){ for(var g:G.entrySet()){ var ww=Hull.walk(g.getKey(),g.getValue(),b,.3,1.8,new V3(-d.x*.216,0,-d.z*.216),true,.6,.4); System.out.println("  stuck "+g.getKey().name+" "+ww.wall+" "+ww.floor+" "+f.in(b)+" in "+Hull.inside(g.getKey(),g.getValue(),b,.3,1.8)+" "+g.getValue().in(b)+" m "+f.q().inv(ww.m)); } break; } if(b.sub(p).dot(d)<0) break; } l=f.in(b); System.out.println("  n "+n+" x "+l.x); ok(l.y<.05&&b.sub(p).dot(d)<.3,k+" out again: z "+l.z+" y "+l.y);
        // sideways inside: the wall holds
        V3 w=go(G,r,d.z*.216,-d.x*.216,80,0,fl); l=f.in(w); ok(Math.abs(l.y-floor)<.8&&Math.abs(l.x)<8.5,k+" wall at x "+l.x+" y "+l.y); }
}
