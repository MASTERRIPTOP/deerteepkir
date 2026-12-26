"""python3 h_merge.py id ...: solid matter and chunks of a few new machines are added to what is there; the others stay as they are."""
import sys,json,gzip,struct,subprocess,os
ids=sys.argv[1:]; sys.argv=["x"]; H=os.path.dirname(os.path.abspath(__file__)); D=os.path.join(H,"../src/main/resources/data/monolith_f35b/")
old=lambda f:subprocess.run(["git","show","HEAD:src/main/resources/data/monolith_f35b/"+f],capture_output=True,cwd=os.path.join(H,"..")).stdout
import gen_hulls as G
G.holds(); b=gzip.decompress(old("hulls.bin")); n=struct.unpack(">H",b[:2])[0]; o=[]
for k in ids:
    assert struct.pack(">B",len(k))+k.encode() not in b,k+" is there already: commit without it first"
    q,i=G.hulls(k); o.append(q); print(k,*("%s:%d"%x for x in i))
d=gzip.compress(struct.pack(">H",n+len(o))+b[2:]+b"".join(o),9,mtime=0); open(D+"hulls.bin","wb").write(d); print(n+len(o),"machines",len(d)//1024,"KB")
c=json.loads(old("chunks.json")); subprocess.run([sys.executable,"gen_chunks.py"],cwd=H,check=True,stdout=subprocess.DEVNULL); e=json.load(open(D+"chunks.json")); print("chunks differ:",[k for k in c if c[k]!=e.get(k)][:12],"new:",[k for k in e if k not in c])
c.update({k:e[k] for k in ids if k in e}); json.dump(c,open(D+"chunks.json","w"),separators=(",",":"))
p=os.path.join(H,"../src/main/resources/assets/monolith_f35b/menu/arsenal.json"); L=subprocess.run(["git","show","HEAD:src/main/resources/assets/monolith_f35b/menu/arsenal.json"],capture_output=True,cwd=os.path.join(H,"..")).stdout.decode().split("\n")
if os.environ.get("AFTER"):                                                                   # gen_arsenal.py has just run: only the new lines are taken, behind this machine
    N={l.split('"')[1]:l.rstrip(",")+"," for l in open(p,encoding="utf-8").read().split("\n") if l.count('"')>4}; i=next(i for i,l in enumerate(L) if l.startswith('"%s"'%os.environ["AFTER"])); L[i]=L[i].rstrip(",")+","; L[i+1:i+1]=[N[k] for k in ids]
    open(p,"w",encoding="utf-8").write("\n".join(L)); print(len(json.load(open(p,encoding="utf-8"))),"in the catalogue")
