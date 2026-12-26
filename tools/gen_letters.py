"""Letters for the pictures the server draws itself (the front for Discord and Telegram): DejaVu Sans Bold, its free licence is in LICENSE_dejavu.txt.
letters.bin.gz: for every size its height and the number of letters, for every letter code, width, height, shift to the right and down, advance, then the grey values."""
import glob,gzip,os,struct
from PIL import Image,ImageDraw,ImageFont
F=[p for p in glob.glob("/usr/share/fonts/**/DejaVuSans-Bold.ttf",recursive=True)][0]; OUT=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/data/monolith_f35b/letters.bin.gz")
C=[*range(32,127),*range(0xA1,0x180),*range(0x400,0x460),*range(0x490,0x4C0),0x2013,0x2014,0x2026,0x2022,0x2116,0x2605,0x25CF]; b=bytearray()
for size in (20,30):
    f=ImageFont.truetype(F,size); a,d=f.getmetrics(); L=[]
    for c in C:
        s=chr(c); x0,y0,x1,y1=f.getbbox(s); w,h=max(0,x1-x0),max(0,y1-y0)
        if w>90 or h>60: continue
        i=Image.new("L",(max(1,w),max(1,h)),0); ImageDraw.Draw(i).text((-x0,-y0),s,font=f,fill=255); L.append((c,w,h,x0,y0,round(f.getlength(s)),i.tobytes() if w*h else b""))
    b+=struct.pack(">BH",a+d,len(L))
    for c,w,h,x,y,n,g in L: b+=struct.pack(">HBBbbB",c,w,h,x,y,n)+g
os.makedirs(os.path.dirname(OUT),exist_ok=True)
with open(OUT,"wb") as o:
    with gzip.GzipFile(fileobj=o,mode="wb",mtime=0,compresslevel=9,filename="") as z: z.write(bytes(b))
print(len(C),len(b),os.path.getsize(OUT))
