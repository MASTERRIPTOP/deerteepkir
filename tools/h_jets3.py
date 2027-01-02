# ==================================================================== how they fly and what they carry
FIGHT=dict(limits=(9.0,-3.0,28,60),drag=(.0205,.155,.0240,.0145,.060),lift=(.05,4.2,27,1.30),pitch=(.010,-.020,1.0,-10.0),roll=(.064,-.46,-.090,290),yaw=(.104,-.35,.122,-.012,-1.12))
BOMBER=dict(limits=(3.0,-1.0,15,20),drag=(.0235,.050,.0135,.0060,0),lift=(.26,5.0,18,1.15),pitch=(.004,-.040,.46,-8.0),roll=(.034,-.48,-.035,55),yaw=(.040,-.165,.065,-.003,-.48))
PLANE=dict(limits=(6.5,-2.5,16,22),drag=(.022,.070,.0200,0,.040),lift=(.12,4.8,17,1.10),pitch=(.010,-.055,.92,-12.0),roll=(.058,-.52,-.050,130),yaw=(.090,-.30,.105,-.006,-.95))
two=lambda *q:[r for x,y,z in q for r in ((-x,y,z),(x,y,z))]
def fig(id,base,mass,wing,length,eng,nose,main,R,belly,size,core,sound,arms,seats,noz=(0,0),hold=None,ru=None,en=None,cg=None,wl=None,script=None,**k):
    """nose = station of the front wheel, main = (station, half track); noz = station and height of the nozzles."""
    if id not in Jt: Jt[id]=(dict(id=id,ru=ru,en=en,cg=cg,wl=wl),lambda:os.system(sys.executable+" "+os.path.join(ROOT,"gen_%s_mesh.py"%id)))
    Jt[id][0].update(dict(base,mass=mass,wing=wing,length=length,eng=eng,nose=nose,main=main,R=R,belly=belly,size=size,core=core,sound=sound,arms=arms,seats=seats,noz=noz,hold=hold),**k)
F,A_T,HV,LF,PI="FIGHTER","ATTACK","HEAVY","LIFT","PISTON"
T72=2.30e-5; T56=5.60e-5
fig("su35",FIGHT,(18400,9800),(62.0,14.75,5.0),21.9,(176000,284000,T72,T56),7.35,(13.25,2.15),.50,1.15,(15,4.8),(2.2,1.7,6.8),F,
    [("gsh301","GUN",180,0,1,[(1.0,.22,-5.4)]),("r77","AAM",8,0,9,two((1.27,-1.40,.2),(4.35,-.56,.4),(5.55,-.54,1.2))+[(0,-.62,-1.2),(0,-.62,2.6)]),("kab500","SMART",4,0,10,two((3.15,-.75,.6)))],[(0,1.02,-7.20)],noz=(19.6,-.18),tvc=(15,12),limits=(9.0,-3.0,30,75),lift=(.05,4.5,28,1.36))
fig("su34",FIGHT,(21000,11500),(62.0,14.70,5.0),23.3,(170000,280000,T72,T56),8.4,(14.65,2.20),.50,1.2,(15,5),(2.3,1.8,7.2),F,
    [("gsh301","GUN",180,0,1,[(1.35,.10,-6.0)]),("r73","AAM",4,0,10,two((4.35,-.6,.6),(5.55,-.54,1.4))),("kab500","SMART",8,0,8,two((3.15,-.78,.4),(1.27,-1.6,.2)))],[(-.42,1.06,-8.05),(.42,1.06,-8.05)],noz=(20.95,-.18),limits=(8.0,-3.0,26,45),roll=(.058,-.47,-.090,230))
fig("mig29",FIGHT,(10900,4100),(38.0,11.36,3.8),17.3,(106000,170000,T72,T56),5.75,(10.0,1.58),.42,1.05,(12,4.6),(1.9,1.6,5.4),F,
    [("gsh301","GUN",150,0,1,[(-.75,.16,-4.4)]),("r73","AAM",6,0,9,two((2.55,-.52,.4),(3.45,-.5,1.0),(4.35,-.48,1.6))),("s8","ROCKETS",40,0,2,two((.97,-1.32,-1.0)))],[(0,.92,-4.80)],noz=(14.7,-.18),limits=(9.0,-3.0,28,55),roll=(.066,-.46,-.090,300))
fig("mig31",FIGHT,(21800,14500),(61.6,13.46,5.2),22.7,(196000,335000,T72,4.4e-5),7.15,(13.95,1.95),.47,1.2,(16,5.4),(2.6,1.9,7.6),F,
    [("gsh623","GATLING",780,0,1,[(1.75,-.55,-.6)]),("r37","AAM",4,0,14,two((3.15,-.35,-.6),(4.55,-.45,.6))),("kinzhal","MAP",1,0,30,[(0,-1.4,-.5)])],[(0,.96,-7.55),(0,.99,-6.05)],noz=(20.2,.0),wave=.62,limits=(5.5,-2.0,20,30),drag=(.0178,.165,.0240,.0,.060),roll=(.050,-.48,-.080,170))
fig("f16",FIGHT,(8570,3250),(27.9,9.96,3.45),15.0,(82000,133000,T72,T56),5.55,(9.15,1.18),.33,1.1,(10.5,4.6),(1.5,1.6,4.8),F,
    [("m61","GUN",510,0,1,[(-.72,.30,-3.4)]),("aim120","AAM",6,0,9,two((4.82,.05,.2),(3.85,-.4,.2),(.66,-1.1,-.4))),("maverick","AGM",4,0,12,two((2.95,-.56,.2)))],[(0,.84,-4.80)],noz=(14.1,.0),limits=(9.0,-3.0,26,45),roll=(.070,-.45,-.085,324))
fig("f15",FIGHT,(14300,9500),(56.5,13.05,4.9),19.4,(164000,262000,T72,T56),5.05,(11.85,1.42),.44,1.15,(13.5,4.8),(2.0,1.7,6.2),F,
    [("m61","GUN",500,0,1,[(1.62,.32,-3.2)]),("aim120","AAM",8,0,8,two((3.34,-.45,.6),(2.70,-.45,.6),(2.26,-.8,-.2),(2.2,-.9,2.4))),("gbu31","SMART",8,0,8,two((1.55,-1.2,-.8),(1.5,-1.2,2.4)))],[(0,1.04,-6.95),(0,1.08,-5.45)],noz=(17.7,-.04),limits=(9.0,-3.0,28,50))
fig("gripen",FIGHT,(6800,2400),(30.0,8.40,4.3),14.1,(60000,92000,T72,T56),3.95,(8.65,1.18),.31,1.0,(9.5,4.4),(1.4,1.5,4.4),F,
    [("bk27","GUN",240,0,1,[(-.55,-.45,-3.0)]),("meteor","AAM",4,0,9,two((4.24,-.1,1.4),(3.1,-.5,1.2))),("gbu39","SMART",8,0,7,two((2.05,-.6,1.0)))],[(0,.90,-4.15)],noz=(13.5,.0),wave=.65,limits=(9.0,-3.0,28,55),roll=(.074,-.44,-.085,330))
fig("me262",PLANE,(3800,1800),(21.7,12.65,1.9),10.6,(27000,27000,3.2e-5,3.2e-5),1.75,(5.40,1.28),.42,.62,(9,3.8),(1.2,1.2,4.0),F,
    [("mk108","GUN",360,0,1,[(0,.32,-4.9)]),("r4m","ROCKETS",24,0,1,two((3.8,-.10,.3))),("sc250","BOMB",2,0,8,two((.32,-.80,-2.0)))],[(0,1.12,-.20)],noz=(7.0,-.42),slow=60)
fig("spitfire",PLANE,(2500,420),(22.5,11.23,2.0),9.47,(17500,17500,1.1e-5,1.1e-5),8.32,(2.40,.88),.30,.52,(7.5,3.4),(1.0,1.1,3.6),PI,
    [("hispano","GUN",480,0,1,[(2.25,-.05,-2.2),(-2.25,-.05,-2.2)]),("rp3","ROCKETS",8,0,5,two((3.35,-.12,-.8),(3.65,-.10,-.8))),("gp500","BOMB",2,0,8,two((1.95,-.42,-.2)))],[(0,1.20,1.34)],prop=1.32e6,slow=46,tail=-.26,limits=(8.0,-3.5,16,22),roll=(.060,-.50,-.050,160),drag=(.0215,.066,.0200,0,.040))
fig("il2",PLANE,(4525,535),(38.5,14.60,2.85),11.65,(23500,23500,1.1e-5,1.1e-5),11.24,(2.82,1.76),.42,.62,(9,4.0),(1.2,1.2,4.3),PI,
    [("vya23","GUN",300,0,1,[(2.44,-.01,-2.1),(-2.44,-.01,-2.1)]),("rs82","ROCKETS",8,0,5,two((3.40,-.14,.1),(3.80,-.11,.1),(4.20,-.08,.1),(4.60,-.05,.1))),("fab100","BOMB",2,0,8,two((1.02,-.62,.0)))],[(0,1.10,.86)],prop=1.28e6,slow=42,tail=-.54,limits=(6.5,-2.5,16,22),roll=(.046,-.52,-.048,105),drag=(.0285,.064,.0210,0,.042))
fig("an2",PLANE,(3500,900),(71.5,18.18,2.3),12.7,(24000,24000,.9e-5,.9e-5),11.55,(4.0,1.68),.45,1.0,(8,4.4),(1.3,1.6,5.4),PI,
    [("spray","SPRAY",1200,0,1,[(0,-1.0,1.2)]),("s5","ROCKETS",32,0,2,two((3.7,-.98,-.8))),("fab100","BOMB",4,0,8,two((2.6,-1.05,-.1)))],[(-.42,1.02,-1.02),(.42,1.02,-1.02)]+[(sg*.56,.18,.35+i*.72) for i in range(5) for sg in (-1,1)],prop=.72e6,slow=30,tail=-.57,fixed=1,jump=1,limits=(3.8,-1.6,16,20),lift=(.32,4.9,19,1.40),drag=(.040,.058,.0,0,0),roll=(.040,-.55,-.045,60),pitch=(.006,-.060,.85,-13.0))
fig("sr71",FIGHT,(27500,26000),(167.0,16.94,10.5),32.7,(240000,560000,2.0e-5,2.2e-5),9.6,(20.45,2.50),.40,1.45,(15,5),(2.6,1.8,11),F,
    [("aim47","AAM",3,1,16,[(-.40,-.8,-7.0),(.40,-.8,-7.0),(0,-.8,-7.0)]),("photo","PHOTO",24,0,30,[(0,-.7,-9)]),("jam","JAM",4,0,240,[(0,0,0)])],[(0,.86,-11.95),(0,.90,-10.2)],noz=(29.2,.02),wave=.05,limits=(3.5,-1.2,15,22),drag=(.0140,.21,.0180,.0100,.030),lift=(.03,2.7,24,1.15),pitch=(.006,-.025,.55,-6.0),roll=(.040,-.42,-.050,110),yaw=(.060,-.24,.085,-.004,-.70))
fig("b52",BOMBER,(88000,62000),(371.0,56.40,7.0),48.5,(1080000,1080000,1.0e-5,1.0e-5),11.0,(26.6,4.2),.70,2.35,(20,8),(2.0,2.2,20),HV,
    [("mk82","BOMB",80,1,2,[(-.5,-2.4,-6),(.5,-2.4,-6),(-.5,-2.4,-1),(.5,-2.4,-1)]),("gbu31","SMART",16,1,7,[(0,-2.4,-4.5),(0,-2.4,-1.5)]),("agm86","MAP",12,1,9,[(0,-2.4,-5),(0,-2.4,-1)])],[(-.60,1.15,-17.6),(.60,1.15,-17.6),(-.5,1.0,-15.9),(.5,1.0,-15.9)],ru="B-52H «Стратофортресс»",en="B-52H Stratofortress",cg=22.0,wl=3.6)
fig("vulcan",BOMBER,(45000,26000),(368.0,33.80,14.0),30.5,(640000,640000,1.1e-5,1.1e-5),8.4,(18.2,4.5),.36,1.75,(20,6),(2.2,1.7,13),HV,
    [("mk13","BOMB",42,1,3,[(-.45,-1.6,-3),(.45,-1.6,-3),(-.45,-1.6,0),(.45,-1.6,0)]),("paveway","SMART",8,1,8,[(0,-1.6,-1.5)]),("stormshadow","MAP",4,1,20,[(0,-1.6,-1.5)])],[(-.42,1.75,-11.9),(.42,1.75,-11.9)],ru="«Вулкан» B.2",en="Avro Vulcan B.2",cg=17.0,wl=3.0,limits=(4.0,-1.2,17,26),drag=(.0150,.088,.0135,.0060,0),lift=(.06,3.3,24,1.15),roll=(.046,-.44,-.045,95))
fig("mirage4",FIGHT,(14500,9500),(78.0,11.85,8.2),23.5,(104000,185000,T72,T56),6.4,(14.5,1.6),.30,1.05,(13,5),(1.6,1.5,8),F,
    [("bl250","BOMB",16,1,3,[(-.3,-1.2,-.4),(.3,-1.2,-.4)]),("aasm","AGM",4,1,12,[(0,-1.2,.3)]),("scalp","MAP",2,1,20,[(0,-1.2,.3)])],[(0,.85,-8.4),(0,.85,-6.45)],ru="«Мираж» IV",en="Mirage IV",cg=13.0,wl=2.5,noz=(23,0),wave=.30,limits=(6.5,-2.5,22,34),lift=(.04,3.2,25,1.20),roll=(.056,-.44,-.080,200))
fig("h6",BOMBER,(40000,26000),(167.5,33.00,6.0),34.8,(420000,420000,1.1e-5,1.1e-5),5.0,(16.1,4.9),.55,2.0,(20,7),(1.9,1.9,15),HV,
    [("gb250","BOMB",36,1,3,[(-.4,-1.9,-2),(.4,-1.9,-2),(-.4,-1.9,1),(.4,-1.9,1)]),("ls6","SMART",12,1,7,[(0,-1.9,-.5)]),("cj20","MAP",6,1,12,[(0,-1.9,-.5)])],[(-.45,.95,-10.9),(.45,.95,-10.9),(-.45,.85,-9.5),(.45,.85,-9.5)],ru="H-6K",en="Xian H-6K",cg=15.5,wl=3.2)
fig("an225",BOMBER,(265000,110000),(905.0,88.40,10.5),84.0,(3100000,3100000,1.0e-5,1.0e-5),12.0,(42.6,3.55),.64,3.40,(24,11),(3.8,4.4,32),HV,
    [("fab500","BOMB",60,1,3,[(-1.2,-4.2,8),(1.2,-4.2,8)]),("fab3000","FAB",12,1,14,[(0,-4.4,9)]),("foab","FOAB",2,1,60,[(0,-4.8,9)])],[(-.72,3.42,-33.35),(.72,3.42,-33.35)]+[(sg*2.92,-1.42,-23.5+i*2.4) for i in range(11) for sg in (-1,1)],hold="AN225",ru="Ан-225 «Мрия»",en="An-225 Mriya",cg=40.5,wl=4.70,limits=(2.4,-.8,15,20),drag=(.0290,.046,.0140,.0080,0),lift=(.32,5.3,18,1.25),pitch=(.004,-.045,.48,-8.5),roll=(.030,-.50,-.045,26),yaw=(.040,-.17,.070,-.002,-.50),K=24.0)
WEAPONS=dict(vya23=("ВЯ-23","VYa-23"),rs82=("РС-82","RS-82"),r73=("Р-73","R-73"),gsh623=("ГШ-6-23","GSh-6-23"),mk108=("МК-108","MK 108"),r4m=("R4M","R4M"),sc250=("SC-250","SC 250"),hispano=("«Испано» 20 мм","Hispano 20 mm"),rp3=("RP-3","RP-3"),gp500=("Бомбы 500 фн","500 lb bombs"),spray=("Удобрение","Fertilizer"),s5=("С-5","S-5"),fab100=("ФАБ-100","FAB-100"),aim47=("AIM-47","AIM-47"),photo=("Фотокамера","Camera"),jam=("Помехи","Jammer"),agm86=("AGM-86","AGM-86"),mk13=("Бомбы 1000 фн","1000 lb bombs"),paveway=("Paveway II","Paveway II"),bl250=("BL-250","BL 250"),scalp=("SCALP","SCALP"),gb250=("ФАБ-250","250 kg bombs"),cj20=("CJ-20","CJ-20"),merch=None)
def java():
    f=lambda v:("%.6g"%v); v3=lambda t:"new V3(%s)"%", ".join(f(round(x,3)) for x in t); C=lambda a:", ".join(f(x) for x in a); Rz=os.path.join(ROOT,"../src/main/"); AS=Rz+"resources/assets/monolith_f35b/"
    a=["package com.monolith.f35b.physics;\n","/** Aircraft of the second hundred. Written by tools/h_jets3.py: change the table there, not here. */","public final class AirMore {"]; b=["package com.monolith.f35b.entity;\n","import com.monolith.f35b.physics.AirMore;","import com.monolith.f35b.physics.V3;\n","/** Weapons and seats of the aircraft of the second hundred. Written by tools/h_jets3.py: change the table there, not here. */","final class JetMore {","    static void add() {"]
    for id,(k,_) in Jt.items():
        m=k["mass"][0]+k["mass"][1]*.6; S,sp,mac=k["wing"]; ix=((.095 if k["roll"][3]>105 and "slow" not in k else .12)*sp)**2*m; iy=(.185*k["length"])**2*m; G=k["wl"]+.18-k["R"]; full=sum(k["mass"]); cg=k["cg"]
        zn=(-k["tail"]+.18-k["R"]) if "tail" in k else G; en=k["eng"]; noz=k["noz"]
        L=['new Airframe.Builder("%s")'%k["en"],".mass(%s).wing(%s).inertia(%s)"%(C(k["mass"]),C(k["wing"]),C((round(ix,-2),round(iy,-2),round((ix+iy)*.97,-2)))),".engine(%s)"%C(en)]+([".tvc(%s)"%C(k["tvc"])] if "tvc" in k else [])
        L+=[".%s(%s)"%(q,C(k[q])) for q in ("limits","drag","lift","pitch","roll","yaw")]+[".gear(%s, %s, %s, %s, %s).gearK(%s)"%(v3((cg-k["nose"],0,zn)),v3((cg-k["main"][0],-k["main"][1],G)),v3((cg-k["main"][0],k["main"][1],G)),f(k["R"]),f(k["belly"]),f(round(k.get("K",1.28*full/20776),3))),(".mounts(%s, %s, %s, %s).liftSystem(%s).tilt()"%(v3((-.30,0,.02)),v3((.28,0,0)),v3((0,-7.0,0)),v3((0,7.0,0)),C(k["tilt"])) if "tilt" in k else ".mounts(%s, V3.ZERO, V3.ZERO, V3.ZERO)"%(v3((cg-noz[0],0,-noz[1])) if noz[0] else "V3.ZERO"))]
        L+=[".prop(%s)"%f(k["prop"])] if "prop" in k else []; L+=[".slow(%s)"%f(k["slow"])] if "slow" in k else []; L+=[".wave(%s)"%f(k["wave"])] if "wave" in k else []; L+=[".fixed()"] if k.get("fixed") else []
        a.append("    public static final Airframe %s = %s.build();"%(id.upper(),"".join(L)))
        arms=", ".join('new JetArms.Slot("%s", JetArms.%s, %d, %s, %d, %s)'%(q[0],q[1],q[2],"true" if q[3] else "false",q[4],", ".join(map(v3,q[5]))) for q in k["arms"])
        b.append('        new JetKind("%s", AirMore.%s, %s, %s, %s, %s, JetKind.%s, %s, new JetArms.Slot[]{%s}, %s)%s;'%(id,id.upper(),f(k["wl"]),f(k["size"][0]),f(k["size"][1]),v3(k["core"]),k["sound"],"Hold."+k["hold"] if k["hold"] else "null",arms,", ".join(map(v3,k["seats"])),".jump()" if k.get("jump") else ""))
    a+=["    private AirMore() { }","}"]; b+=["    }","    private JetMore() { }","}"]; open(Rz+"java/com/monolith/f35b/physics/AirMore.java","w").write("\n".join(a)+"\n"); open(Rz+"java/com/monolith/f35b/entity/JetMore.java","w").write("\n".join(b)+"\n")
    for q,i in (("ru",0),("en",1)):
        p=AS+"lang/%s.json"%{"ru":"ru_ru","en":"en_us"}[q]; d=json.load(open(p))
        for id,(k,_) in Jt.items():
            for w in ("entity","item"): d["%s.monolith_f35b.%s"%(w,id)]=k[q]
        for w,n in WEAPONS.items():
            if n: d.setdefault("hud.monolith_f35b.w_"+w,n[i])
        json.dump(d,open(p,"w"),ensure_ascii=False,indent=2)
        miss=[w[0] for k,_ in Jt.values() for w in k["arms"] if "hud.monolith_f35b.w_"+w[0] not in d]; print(q,"weapons without a name:",miss)
    for id in Jt: json.dump({"model":{"type":"minecraft:model","model":"monolith_f35b:item/"+id}},open(AS+"items/%s.json"%id,"w"),indent=2); json.dump({"parent":"minecraft:item/generated","textures":{"layer0":"monolith_f35b:item/"+id}},open(AS+"models/item/%s.json"%id,"w"),indent=2)
    json.dump(list(Jt),open(os.path.join(ROOT,"h_jets.json"),"w")); print(len(Jt),"aircraft")
