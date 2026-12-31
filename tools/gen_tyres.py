"""The table of the tyres: half width and rim of every wheel, measured on the mesh, and what the works fit.
python3 gen_tyres.py [sheet.png]: writes data/monolith_f35b/tyres.txt; with a name it draws all wheels from the side with the rim it has found."""
import sys,os,glob,numpy as np
HERE=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,HERE); import shrink
RES=os.path.join(HERE,"..","src","main","resources"); A=RES+"/assets/monolith_f35b"
ROAD,MUD,WINTER,ARMY=1,2,3,4
STOCK={ROAD:"vega taxi patrol vihr bizon baton marshrut dalny ulitka kometa shmel pozharka kaplya v9 yula",
       MUD:"rys taiga kovsh pahar kolos granit zhuravl enduro komar osa bloha kabanchik motylek sarancha sverchok m72 muha lyagushka skorpion shakal shershen katyusha vol"}
# where the rim ends as a share of the radius; seen on the sheet where the colours are too much alike
RIM={k:v for v,l in {.53:"angel bobr boxer irist lav25 rosomak stryker himars topol pantsir s400 dome krasukha smerch patriot iskander tur titan kuznets fuchs tayfun uragan maxxpro humvee s500 s350 s125 nasams thaad",
      .55:"btr82 btr4 katyusha granit kovsh kolos",.56:"pozharka zhuravl",.52:"grad zu23 mamont kaban utes strazh shchuka sanitar vol rys skorpion muha bars pahar taiga tigr shakal",.535:"brdm2 shershen",.67:"komar osa sverchok",.68:"kometa"}.items() for k in l.split()}
NOT=("strela","jetski")                                    # there it is a steering wheel
def wheel(k):
    V=[];T=[];F=[];g=None
    for l in open(A+"/meshes/%s.obj"%k,encoding="utf8"):
        if l.startswith("v "): V.append([float(x) for x in l.split()[1:4]])
        elif l.startswith("vt "): p=l.split(); T.append([float(p[1]),1-float(p[2])])
        elif l.startswith("g "): g=l[2:].strip()
        elif l.startswith("f ") and g=="wheel": F.append([[int(x) for x in q.split("/")] for q in l.split()[1:5]])
    if not F: return None
    V=np.array(V);T=np.array(T);F=np.array(F)-1
    return V[F[:,:,0]],T[F[:,:,1]]
def colours(k,U):
    im=np.array(shrink.load(A+"/textures/entity/%s_mesh.skin"%k))[...,:3].astype(float); S=im.shape[0]; m=U.mean(1)
    return np.array([im[min(S-1,int(v*S)),min(S-1,int(u*S))] for u,v in m])
def rim(P,col):
    """the outermost thin ring that is not of the colour of the tyre"""
    R=np.hypot(P[...,1],P[...,2]).max(); c=P.mean(1); r=np.hypot(c[:,1],c[:,2])/R; lum=col@[.3,.59,.11]; ch=col.max(1)-col.min(1)
    ar=np.linalg.norm(np.cross(P[:,2]-P[:,0],P[:,3]-P[:,1]),axis=1)/2; q=(r>.8)&(r<.97); base=np.average(lum[q],weights=ar[q]+1e-9); best=.5
    for a in np.arange(.3,.86,.02):
        s=(r>=a)&(r<a+.03)
        if s.sum()>2 and np.average((np.abs(lum[s]-base)>22)|(ch[s]>34),weights=ar[s]+1e-9)>.35: best=a+.03
    return best
def main():
    out=[]; tiles=[]
    for f in sorted(glob.glob(A+"/meshes/*.obj")):
        k=os.path.basename(f)[:-4]
        if k.endswith("_decal") or k in NOT: continue
        q=wheel(k)
        if q is None: continue
        P,U=q; R=np.hypot(P[...,1],P[...,2]).max(); mid=[(P[...,i].min()+P[...,i].max())/2 for i in (1,2)]; assert max(map(abs,mid))<.02,(k,"is off its axle",mid)
        col=colours(k,U); b=RIM.get(k) or rim(P,col); s=next((n for n,l in STOCK.items() if k in l.split()),ARMY)
        out.append("%s %.1f %.3f %d"%(k,max(-P[...,0].min(),P[...,0].max())*100,b,s))
        if len(sys.argv)>1:
            import cv2; W=190; t=np.full((W+16,W,3),40,np.uint8); z=(W/2-6)/R
            for i in np.argsort(P[...,0].mean(1)): cv2.fillConvexPoly(t,np.stack([W/2-P[i][:,2]*z,W/2-P[i][:,1]*z],1).round().astype(np.int32),tuple(int(x) for x in col[i][::-1]))
            cv2.circle(t,(W//2,W//2),int(b*R*z),(0,0,255),1); cv2.putText(t,"%s %.2f %d"%(k,b,s),(3,W+12),0,.42,(255,255,255),1); tiles.append(t)
    open(RES+"/data/monolith_f35b/tyres.txt","w").write("# id, half width in cm, rim as a share of the radius, 1 road 2 mud 3 winter 4 army; written by tools/gen_tyres.py\n"+"\n".join(out)+"\n"); print(len(out),"wheels")
    if tiles:
        while len(tiles)%10: tiles.append(np.zeros_like(tiles[0]))
        import cv2; cv2.imwrite(sys.argv[1],np.vstack([np.hstack(tiles[i:i+10]) for i in range(0,len(tiles),10)]))
if __name__=="__main__": main()
