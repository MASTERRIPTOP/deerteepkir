"""Faces of those who speak in the story, 24 by 24, and the icon of its program. python3 gen_story_art.py [preview.png]"""
import os,sys,random
from PIL import Image
HERE=os.path.dirname(os.path.abspath(__file__)); OUT=os.path.join(HERE,"..","src/main/resources/assets/monolith_f35b/textures/os")
BACK=((16,30,34),(20,38,42))
FACES={
"rip":(dict(W=(248,249,252),w=(214,219,230),g=(166,173,192),S=(238,200,172),s=(208,162,136),R=(255,52,44),r=(158,14,20),K=(30,30,36),k=(52,53,62),U=(20,20,25),u=(38,39,47),G=(246,194,78),h=(180,126,38),e=(255,170,150)),[
"........................",
"........wWWw.wWWw.......",
"......wWWWWWWWWWWWw.....",
".....wWWWWWWWWWWWWWw....",
"....wWWWWWWWWWWWWWWWw...",
"....WWWWWWWWWWWWWWWWW...",
"...wWWWwWWWWWWWwWWWWWw..",
"...WWWwgWWWwWWWgwWWWWW..",
"...WWwgSwWWgwWWSgwWWWW..",
"...WWgSSgWgSSwgSSSgWWw..",
"...wWgrrrSgSSSrrrSgWW...",
"...wWgSRRSSSSSRRSsgWw...",
"....WgSReSSSSSReSsgW....",
"....wgSSSSSSSSSSSsgw....",
"....wgKKkkSSSkkKKKg.....",
".....gKKKkkkkkKKKK......",
"......KKKkkkkkKKKK......",
"......KKKkkkkKKKK.......",
".......KKKKKKKKK........",
".....UUuKKKKKKKuUU......",
"...UUUGhuKKKKKuhGUUU....",
"..UUUUUGhuuuuuhGUUUUU...",
".UUGUUUUGhuuuhGUUUUGUU..",
".UUhGUUUUGhuhGUUUUGhUU..",
]),
"jay":(dict(H=(58,92,168),d=(38,60,122),b=(104,150,226),S=(244,208,180),s=(216,168,142),E=(70,190,220),e=(24,60,90),M=(206,104,104),K=(34,36,42),k=(74,78,88),J=(92,104,66),j=(66,76,48),B=(66,120,210),W=(240,244,246),F=(222,150,124)),[
"........................",
"........HHHHHHHH........",
"......HHHbbHHHHHHH......",
".....HHbbHHHHHHHHHH.....",
"....KKHbHHHHHHHHHHKK....",
"....KkHHHHHHHHHHHHkK....",
"...KKHHHHHdHHHHdHHHKK...",
"...KkHHHdSSdHdSSdHHkK...",
"...kkHHdSSSSdSSSSdHkk...",
"..kKkHdSSSSSSSSSSSdkKk..",
"..kKkHSeeeSSSSeeeSHkKk..",
"..kKkHSWEeSSSSWEeSHkKk..",
"..kKkHSWEeSSSSWEeSHkKk..",
"...kkHSSFSSSSSSFSsHkk...",
"....kHSSSSSsSSSSSsHd....",
"....KdsSSSSSSSSSSsdHd...",
"....KKdsSSSMMMSSsd.dHd..",
".....KKKsSSSSSSsd..dHHd.",
"......kKKKsssss.....dHd.",
"........jjSSSSjj....dd..",
".....JJJjWsssWjJJJ......",
"...JJJJJjWWWWWjJJJJJ....",
"..JJBBJJJjWWWjJJJJJJJ...",
"..JJBbJJJJjWjJJJJJJJJ...",
]),
"old":(dict(C=(86,92,70),c=(62,68,50),o=(118,126,98),O=(56,50,46),L=(236,170,60),l=(255,214,120),S=(226,170,132),s=(192,134,100),n=(208,120,92),E=(60,52,46),B=(196,196,192),b=(158,158,156),w=(224,224,220),U=(62,84,122),u=(44,62,94),R=(168,60,48)),[
"........................",
".......CCCCCCCCCC.......",
".....CCCooCCCCCCCCC.....",
"....CCooCCCCCCCCCCCC....",
"....CCCCCCCCCCCCCCCC....",
"....OOOOOOOOOOOOOOOO....",
"...cOLLLOOOOOOOLLLOOc...",
"...cOLlLLOOOOOLlLLOOc...",
"...ccOLLOOOOOOOLLOOcc...",
"..cccccccccccccccccccc..",
"....bSSSSSSSSSSSSSsb....",
"....bSwwwSSSSSwwwSsb....",
"....bSSEESSSSSSEESsb....",
"....bSSSSSSnnSSSSSsb....",
"....BbSSSSnnnnSSSsbB....",
"....BBwwwwwnnwwwwwBB....",
"....BBBwwwwwwwwwwBBB....",
"....BBBBBERRREBBBBBb....",
".....BBBBBBBBBBBBBb.....",
".....bBBBBBBBBBBBbb.....",
"...UUUbBBBBBBBBBbUUU....",
"..UUUUUbbBBBBBbbUUUUU...",
".UUuUUUUUbbbbbUUUUuUUU..",
".UUuUUUUuuUUUuuUUUuUUU..",
]),
"foe":(dict(K=(26,26,32),k=(46,47,56),l=(74,76,88),R=(255,40,34),r=(150,12,16),e=(255,190,170),D=(14,14,18),S=(140,20,24),s=(96,12,16),a=(196,36,36)),[
"........................",
".......kkkkkkkkkk.......",
".....kkllkkkkkkkkkk.....",
"....kkllkkkkrrkkkkkk....",
"....kllkkkkkRRkkkkkkk...",
"...kklkkkkkkRRkkkkkkk...",
"...kkkkkkkkkrrkkkkkkkk..",
"...kkkkkkkkkkkkkkkkkkk..",
"...KKKKKKKKKKKKKKKKKKK..",
"...KDDDDDDDDDDDDDDDDDK..",
"...KDrRRRRrDDDrRRRRrDK..",
"...KDDrRReeRDReeRRrDDK..",
"...KDDDrrRRDDDRRrrDDDK..",
"...KKDDDDDDDDDDDDDDDKK..",
"...kKKKKKKkkkkKKKKKKKk..",
"....KKkKKkkllkkKKkKKK...",
"....KKKkKKkkkkKKkKKKK...",
".....KKKKkDkDkDkKKKK....",
".....KKKKkDkDkDkKKK.....",
"......KKKKKKKKKKKK......",
"....SSSaKKKKKKKKaSSSS...",
"..SSSaaSSSSaaSSSSSaaSSS.",
".SSaaSSSsSSSSSsSSSSSaaSS",
".SssSSSssSSssSSSssSSSssS",
])}
def face(n):
    pal,rows=FACES[n]; im=Image.new("RGBA",(24,24)); rnd=random.Random(n)
    for y in range(24):
        for x in range(24):
            c=rows[y][x] if x<len(rows[y]) else "."
            if c==".": b=BACK[(y//2)%2]; v=b if n!="foe" else (34+rnd.randrange(8),14,18) if (y//2)%2 else (28,12,16)
            else: v=pal[c]; k=1+(rnd.random()-.5)*.06; v=tuple(min(255,int(q*k)) for q in v)
            im.putpixel((x,y),v+(255,))
    return im
if __name__=="__main__":
    os.makedirs(os.path.join(OUT,"story"),exist_ok=True); ims=[]
    for n in FACES: im=face(n); im.save(os.path.join(OUT,"story",n+".png")); ims.append(im)
    if len(sys.argv)>1:
        S=Image.new("RGB",(4*400,400))
        for i,m in enumerate(ims): S.paste(m.convert("RGB").resize((384,384),0),(i*400+8,8))
        S.save(sys.argv[1])
