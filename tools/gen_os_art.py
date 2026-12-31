"""Icons, wallpapers and the pocket computer's picture for the MONOLITH OS; "tv" as argument also films the clip of the television station from screenshots."""
import os,sys,math,glob,subprocess,numpy as np
from PIL import Image,ImageDraw,ImageFont,ImageFilter
RS=os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b/"); K=8; S=48
FB=[p for p in glob.glob("/usr/share/fonts/**/DejaVuSans-Bold.ttf",recursive=True)][0]
def grad(w,h,a,b): t=np.linspace(0,1,h)[:,None,None]; return Image.fromarray(np.uint8(np.broadcast_to(np.array(a)*(1-t)+np.array(b)*t,(h,w,3)))).convert("RGBA")
class Pen:
    def __init__(s,a,b):
        s.im=grad(S*K,S*K,a,b); s.d=ImageDraw.Draw(s.im); m=Image.new("L",(S*K,S*K),0); ImageDraw.Draw(m).rounded_rectangle((K,K,S*K-K-1,S*K-K-1),10*K,fill=255); s.m=m
        g=Image.new("L",s.im.size,0); ImageDraw.Draw(g).rounded_rectangle((2*K,2*K,S*K-2*K,S*K*.46),9*K,fill=26); s.im.paste((255,255,255,255),(0,0),g)
    def q(s,p): return [v*K for v in p]
    def box(s,x0,y0,x1,y1,c,r=0): s.d.rounded_rectangle(s.q((x0,y0,x1,y1)),r*K,fill=c)
    def oval(s,x,y,r,c,w=0): s.d.ellipse(s.q((x-r,y-r,x+r,y+r)),fill=None if w else c,outline=c if w else None,width=int(w*K))
    def poly(s,p,c): s.d.polygon([(x*K,y*K) for x,y in p],fill=c)
    def line(s,p,c,w): s.d.line([(x*K,y*K) for x,y in p],fill=c,width=int(w*K),joint="curve"); [s.oval(x,y,w/2,c) for x,y in p]
    def arc(s,x,y,r,a,b,c,w): s.d.arc(s.q((x-r,y-r,x+r,y+r)),a,b,fill=c,width=int(w*K))
    def word(s,t,x,y,h,c): s.d.text((x*K,y*K),t,font=ImageFont.truetype(FB,int(h*K)),fill=c,anchor="mm")
    def save(s,n):
        s.im.putalpha(s.m); p=RS+"textures/os/icon/"; os.makedirs(p,exist_ok=True); s.im.resize((S,S),Image.LANCZOS).save(p+n+".png")
W=(246,250,248); D=(24,34,38)
def icons():
    p=Pen((96,190,120),(38,120,86)); p.poly([(9,14),(19,10),(29,14),(39,10),(39,34),(29,38),(19,34),(9,38)],(214,236,200)); p.poly([(19,10),(29,14),(29,38),(19,34)],(180,214,168)); p.line([(12,31),(20,25),(27,29),(35,18)],(240,150,50),1.8); p.oval(33,16,5,(220,60,50)); p.poly([(28.6,18.4),(37.4,18.4),(33,27)],(220,60,50)); p.oval(33,16,1.9,W); p.save("map")
    p=Pen((86,170,250),(34,96,210)); p.box(9,11,39,31,W,6); p.poly([(15,29),(15,39),(25,30)],W); [p.oval(17+i*7,21,2.1,(40,110,220)) for i in range(3)]; p.save("chat")
    p=Pen((250,176,70),(222,96,36)); p.box(9,18,39,38,W,4); p.line([(14,18),(33,8)],W,2); p.oval(18,28,6,(222,96,36)); p.oval(18,28,2.4,W); p.box(28,22,36,25,(222,96,36),1); [p.oval(29.5+i*5,32,1.7,(222,96,36)) for i in range(2)]; p.save("radio")
    p=Pen((90,96,120),(36,38,58)); p.box(7,11,41,33,W,3); p.box(10,14,38,30,(30,36,60),1.5); p.poly([(20,17),(20,27),(29,22)],(250,176,70)); p.box(17,36,31,38,W,1); p.save("tv")
    p=Pen((236,96,150),(160,40,120)); p.line([(19,33),(19,13),(34,10),(34,29)],W,3); p.oval(15.6,33,4.6,W); p.oval(30.6,29.6,4.6,W); p.save("media")
    p=Pen((200,206,212),(122,130,140)); p.box(8,15,40,37,D,4); p.box(17,11,31,17,D,2); p.oval(24,26,8.4,W); p.oval(24,26,6.2,(50,80,130)); p.oval(24,26,3,(20,30,60)); p.oval(21.6,23.6,1.5,(200,226,250)); p.oval(36,19,1.4,(250,90,70)); p.save("photo")
    p=Pen((100,116,130),(44,54,64)); p.poly([(10,14),(33,20),(30,31),(7,25)],W); p.oval(12.6,21,3,(230,70,60)); p.line([(33,25),(40,25)],W,3); p.line([(40,14),(40,38)],W,3); p.save("cams")
    p=Pen((150,170,90),(78,100,44)); p.box(8,27,40,36,W,4.5); [p.oval(13+i*5.5,31.5,2.2,(78,100,44)) for i in range(5)]; p.box(12,20,34,27,W,2); p.box(17,14,29,21,W,2.5); p.box(28,16,43,18.4,W,1); p.save("fleet")
    p=Pen((240,204,96),(200,140,34)); p.box(10,9,38,39,W,2.5); p.box(10,9,15,39,(200,140,34),2); [p.box(19,14+i*6,34-(i%2)*5,16.6+i*6,(150,110,40),1) for i in range(4)]; p.save("catalog")
    p=Pen((240,110,96),(186,44,44)); p.box(8,11,40,37,W,2); p.box(11,14,37,19,(186,44,44),1); p.box(11,22,22,34,(220,150,140),1); [p.box(25,22+i*4.4,37,24.2+i*4.4,(150,90,88),.8) for i in range(3)]; p.save("news")
    p=Pen((120,200,250),(52,130,220)); p.oval(18,18,7.5,(255,214,80)); [p.line([(18+10*math.cos(a),18+10*math.sin(a)),(18+12.6*math.cos(a),18+12.6*math.sin(a))],(255,214,80),1.7) for a in [i*math.pi/4 for i in range(8)]]; [p.oval(x,y,r,W) for x,y,r in ((20,31,6.4),(28,27,8),(35,31,6))]; p.box(18,30,37,37.2,W,3.6); p.save("weather")
    p=Pen((255,226,120),(240,180,50)); p.box(12,9,36,39,W,2); [p.box(16,15+i*5.4,32-(i==3)*7,16.8+i*5.4,(170,150,110),.6) for i in range(4)]; p.line([(28,36),(39,21)],(220,80,60),3.4); p.save("notes")
    p=Pen((90,104,112),(40,48,54)); p.box(11,8,37,40,W,3); p.box(14,11,34,18,(110,190,150),1); [p.box(14+i*7.2,21+j*6,19.6+i*7.2,25+j*6,(240,150,60) if i==2 else (120,130,136),1) for i in range(3) for j in range(3)]; p.save("calc")
    p=Pen((130,140,152),(70,78,90)); [p.box(9+i*10.4,9+j*10.4,18+i*10.4,18+j*10.4,W if (i+j)%2 else (206,214,220),1.4) for i in range(3) for j in range(3)]; p.oval(24,24,5,(30,34,38)); [p.line([(24+4*math.cos(a),24+4*math.sin(a)),(24+7*math.cos(a),24+7*math.sin(a))],(30,34,38),1.6) for a in [i*math.pi/4 for i in range(8)]]; p.oval(22.4,22.4,1.4,W); p.word("1",13.5,13.6,8,(40,90,220)); p.word("2",34.3,34.4,8,(40,150,70)); p.save("mines")
    p=Pen((70,190,130),(24,110,90)); p.line([(12,34),(12,24),(23,24),(23,14),(35,14),(35,26)],(220,250,130),5.4); p.oval(35,27.5,4,(220,250,130)); p.oval(33.8,28.6,.9,D); p.oval(36.4,28.6,.9,D); p.oval(26,35,3.2,(240,80,70)); p.save("snake")
    p=Pen((240,180,110),(226,110,70)); p.box(9,9,39,39,(120,96,84),3); [p.box(11+i*13.4,11+j*13.4,23.4+i*13.4,23.4+j*13.4,c,2) for i,j,c in ((0,0,(240,228,214)),(1,0,(242,177,121)),(0,1,(246,124,95)),(1,1,(237,204,97)))]; [p.word(t,x,y,9,c) for t,x,y,c in (("2",17.2,17,(110,96,86)),("8",30.8,17,W),("32",17.2,30.6,W),("64",30.8,30.6,W))]; p.save("twos")
    p=Pen((44,54,50),(14,20,20)); p.line([(11,15),(19,22.5),(11,30)],(110,240,160),3); p.box(22,29,36,32,(110,240,160),1); p.save("term")
    p=Pen((150,160,170),(84,92,104)); [p.poly([(24+a*math.cos(t-w),24+a*math.sin(t-w)),(24+15*math.cos(t-w*.62),24+15*math.sin(t-w*.62)),(24+15*math.cos(t+w*.62),24+15*math.sin(t+w*.62)),(24+a*math.cos(t+w),24+a*math.sin(t+w))],W) for a,w in ((8,.42),) for t in [i*math.pi/4 for i in range(8)]]; p.oval(24,24,10.6,W); p.oval(24,24,5,(96,104,116)); p.save("settings")
    p=Pen((90,60,56),(44,24,26)); p.oval(24,24,14,W,2.2); p.oval(24,24,7.5,W,1.8); [p.line([(24+a*9,24+b*9),(24+a*19,24+b*19)],W,2.2) for a,b in ((1,0),(-1,0),(0,1),(0,-1))]; p.oval(24,24,3.4,(240,70,56)); p.save("strike")
    p=Pen((120,150,170),(56,78,98)); p.box(8,9,40,39,(30,42,52),2); p.box(10,11,20,37,W,1); p.box(28,11,38,37,W,1); [p.box(x,16+i*8,x+6,18+i*8,(120,150,170),.6) for x in (12,30) for i in range(3)]; p.poly([(19,24),(23,20.5),(23,27.5)],(250,180,60)); p.poly([(29,24),(25,20.5),(25,27.5)],(250,180,60)); p.save("doors")
    p=Pen((214,92,78),(120,34,36)); p.box(7,8,41,40,(238,226,196),2); [p.box(7+i*11.3,8,7.6+i*11.3,40,(190,176,140)) for i in (1,2)]; [p.box(7,8+i*10.6,41,8.6+i*10.6,(190,176,140)) for i in (1,2)]; p.box(8,9,18,29,(206,70,58)); p.box(19,9,29,18.4,(206,70,58)); p.box(30.6,19.6,40,39,(64,122,196)); p.box(19,29.8,30,39,(64,122,196)); p.line([(18.6,29.4),(18.6,18.9),(30,18.9),(30,9)],(40,40,44),2); p.poly([(20.5,20.5),(28.5,28),(27,29.5),(19,22)],(40,40,44)); p.poly([(28.5,20.5),(20.5,28),(22,29.5),(30,22)],(40,40,44)); p.save("front")
    p=Pen((94,140,210),(38,66,132)); p.box(14,8,16.6,40,W,1); p.oval(15.3,8,2.2,(240,190,80)); p.poly([(17,10),(27,13),(38,9),(38,26),(27,30),(17,27)],W); p.poly([(17,15.6),(27,18.8),(38,14.8),(38,20.4),(27,24.4),(17,21.4)],(214,64,54)); p.save("nation")
    p=Pen((92,196,140),(24,108,82)); p.line([(9,36),(17,27),(24,31),(38,13)],W,3.4); p.poly([(30.5,11),(40,10),(39,19.5)],W); [p.box(x,y,x+5,40,(12,72,54),1) for x,y in ((10,38),(18,33.6),(26,34.6),(34,25))]; p.oval(14,15,6.4,(244,196,74)); p.word("к",14,14.8,9,(150,98,20)); p.save("market")
    p=Pen((206,176,120),(140,102,56)); p.box(11,9,37,41,(250,246,234),2); p.box(18,6.4,30,12,(96,70,40),2); [p.box(21,17+i*7.4,33,19+i*7.4,(176,166,146),.6) for i in range(3)]; [p.line([(13.8,18+i*7.4),(15.6,19.8+i*7.4),(18.6,15.8+i*7.4)],(60,160,96),1.7) for i in range(2)]; p.box(14,31,18,35,(200,190,170),1); p.save("jobs")
    p=Pen((228,150,70),(166,84,28)); p.box(8,20,40,39,(96,116,70),2); p.box(8,14,40,22,(120,142,88),2); p.box(8,21,40,23,(58,72,42)); p.box(20.6,14,27.4,39,(58,72,42)); p.box(20,20,28,27,(236,196,84),1.4); p.oval(24,23.4,1.6,(120,84,20)); p.box(23.3,23.4,24.7,26,(120,84,20)); p.poly([(24,3.5),(26,8),(30.8,8.4),(27.2,11.6),(28.2,16.2),(24,13.8),(19.8,16.2),(20.8,11.6),(17.2,8.4),(22,8)],(255,222,110)); p.save("kits")
    p=Pen((120,132,146),(50,60,76)); p.oval(24,33,13.4,(74,92,60)); p.box(10,33,38,41,(74,92,60),2); p.oval(24,21,8.6,(236,200,168)); p.poly([(13,17.4),(35,17.4),(33,9.6),(24,7),(15,9.6)],(74,92,60)); p.box(13,16.4,35,19.4,(40,50,34),1); p.oval(24,12.6,2.2,(236,196,84)); p.arc(24,20,11,150,250,(30,34,40),2.2); p.box(11.4,19,15,27,(30,34,40),1.6); p.line([(13.4,26),(19,30)],(30,34,40),1.8); p.oval(20.6,22,1.1,D); p.oval(27.4,22,1.1,D); p.save("duty")
def more():
    """The voice, the armour, the wardrobe."""
    p=Pen((110,214,176),(30,132,112)); p.box(18.5,8,29.5,27,W,5.5); p.arc(24,22,10.5,0,180,W,2.6); p.line([(24,33),(24,38)],W,2.6); p.line([(18,38.6),(30,38.6)],W,2.6); [p.line([(21.5,13+i*4),(26.5,13+i*4)],(30,132,112),1.4) for i in range(3)]; p.save("voice")
    p=Pen((146,160,172),(66,78,92)); p.poly([(12,12),(19,9),(21,14),(27,14),(29,9),(36,12),(38,21),(33,23),(33,38),(15,38),(15,23),(10,21)],W); p.line([(24,16),(24,37)],(66,78,92),1.6); p.line([(16,27),(32,27)],(66,78,92),1.4); p.oval(24,21,3.4,(90,210,255)); p.oval(24,21,1.6,W); p.box(9,21,13,34,(255,176,74),1.6); p.box(35,21,39,34,(255,176,74),1.6); p.save("armour")
    p=Pen((250,140,120),(206,62,96)); p.poly([(13,27),(15,16),(24,11),(33,16),(35,27)],W); p.box(8,26,40,31,W,2.4); p.box(14,23,34,26.4,(206,62,96),0.6); p.oval(18,36.5,4.6,D); p.oval(30,36.5,4.6,D); p.line([(22,36),(26,36)],D,1.6); p.oval(16.6,35.2,1.2,(200,226,250)); p.oval(28.6,35.2,1.2,(200,226,250)); p.save("style")
    link(); handset(); show(); race()
def war():
    """The black tower with its slit of light and a key before it; a soldier's helmet with a lever beside it."""
    p=Pen((74,96,128),(18,22,36)); p.poly([(17,40),(17,14),(24,8),(31,11),(31,40)],(14,16,22)); p.box(23,16,25.4,36,(120,224,255),.8); p.box(8,37,40,41,(34,40,56),1); [p.box(x,30,x+3.4,37,(34,40,56),.6) for x in (9,14,31.6,36)]
    p.oval(34.5,17,4.6,(240,190,90)); p.oval(34.5,17,2,(40,48,66)); p.box(33.4,21,35.6,33,(240,190,90),.6); p.box(35.6,27.4,39,29.4,(240,190,90),.4); p.box(35.6,31,38,33,(240,190,90),.4); p.save("season")
    p=Pen((132,146,110),(62,74,48)); p.poly([(8,25),(9.6,16.4),(17,10),(26,10),(32,16),(33.4,25)],W); p.box(6.6,24,35,27.4,W,1.2); p.box(12,27,29.6,37,(236,200,168),2.4); p.box(12,29.4,29.6,32.4,(40,48,44),.8); [p.box(37.4,13+i*8.4,42.6,15+i*8.4,(46,56,36),.6) for i in range(3)]; [p.oval(38.6+i*1.5,14+i*8.4,2.3,c) for i,c in enumerate(((120,230,150),(244,196,84),(240,100,84)))]; p.save("npc")
def link():
    """A telephone that speaks with the pocket computer."""
    p=Pen((112,150,246),(82,74,200)); p.box(8,8,25,40,W,3.6); p.box(10.6,12.4,22.4,34.4,(40,46,96),1.2); p.oval(16.5,37.2,1.3,(82,74,200)); p.box(14.4,9.6,18.6,10.8,(180,190,230),.5); p.box(12.6,15,20.4,16.8,(110,214,176),.7); p.box(12.6,19,18.4,20.8,(150,160,214),.7); p.box(12.6,23,19.6,24.8,(150,160,214),.7)
    p.box(21,13,41,27,(110,214,176),4.6); p.poly([(33,25),(39.4,25),(39.6,32.4)],(110,214,176)); [p.oval(26+i*5,20,1.8,(20,70,60)) for i in range(3)]; p.save("link")
def handset():
    """The walkie-talkie."""
    A,B=(150,196,92),(66,112,44); p=Pen(A,B); p.box(16.5,17,31.5,41,W,3); p.box(18.6,7,21.8,19,W,1.6); p.box(26.4,13.6,29.6,18,W,1.2); p.box(19,20.4,29,27,B,1.4); p.box(20.4,22,25.4,23.6,(206,240,150),.6); [p.box(20,30+i*3,28,31.4+i*3,B,.6) for i in range(3)]
    p.arc(20.2,10.5,8.4,-52,38,W,2.2); p.arc(20.2,10.5,13.2,-52,38,W,2.2); p.save("handset")
def show():
    """A machine that climbs with three coloured threads behind it."""
    p=Pen((104,186,246),(40,86,190)); import math as m
    def turn(q,a=-45,cx=29,cy=19): r=m.radians(a+90); return [(cx+x*m.cos(r)-y*m.sin(r),cy+x*m.sin(r)+y*m.cos(r)) for x,y in q]
    for k,c in ((-1,(240,64,54)),(0,W),(1,(255,214,60))):
        q=turn([(k*5.2,6+i*2.1) for i in range(15)]); n=len(q); [p.oval(x-(i*i)*.012,y+(i*i)*.004,1.5+i*.12,c) for i,(x,y) in enumerate(q)]
    p.poly(turn([(0,-13),(1.7,-8),(2.2,-3),(10.6,5.4),(10.6,7.6),(3,5.8),(2.6,8),(5.2,10.6),(5.2,12),(0,10.8),(-5.2,12),(-5.2,10.6),(-2.6,8),(-3,5.8),(-10.6,7.6),(-10.6,5.4),(-2.2,-3),(-1.7,-8)]),(22,34,60)); p.save("show")
def race():
    """A ring of light and a machine that goes through it, over a chequered band."""
    p=Pen((58,66,112),(18,20,44)); G=(255,190,72)
    for i in range(12):
        for j in range(2): p.box(3+i*3.5,37.4+j*3.5,6.5+i*3.5,40.9+j*3.5,W if (i+j)%2 else (24,26,44))
    p.arc(24,20.5,14.6,0,360,(150,96,30),5.6); p.arc(24,20.5,14,200,520,G,3.4); p.arc(24,20.5,14.4,215,300,(255,236,190),1.2)
    p.poly([(24,7.6),(26,14),(26.8,18.6),(37,25.6),(37,28),(27.4,26),(26.8,29),(29.6,31.4),(29.6,32.8),(24,31.4),(18.4,32.8),(18.4,31.4),(21.2,29),(20.6,26),(11,28),(11,25.6),(21.2,18.6),(22,14)],W); p.save("race")
def auction():
    """A hammer that falls on its block."""
    import math as m
    p=Pen((236,150,70),(150,62,34))
    def turn(q,a,cx,cy): r=m.radians(a); return [(cx+x*m.cos(r)-y*m.sin(r),cy+x*m.sin(r)+y*m.cos(r)) for x,y in q]
    p.box(7,35.4,27,40.6,W,1.6); p.box(10,32.2,24,35.4,(255,226,190),1); X,Y=24.5,18.5
    p.line(turn([(3,0),(21,0)],48,X-2,Y-1),W,4); p.poly(turn([(-6.2,-9.4),(6.2,-9.4),(6.2,9.4),(-6.2,9.4)],48,X-5.6,Y-3.4),W)
    for k in (-1,1): p.poly(turn([(-7.8,k*9.4-1.6),(7.8,k*9.4-1.6),(7.8,k*9.4+1.6),(-7.8,k*9.4+1.6)],48,X-5.6,Y-3.4),(255,214,120))
    p.save("auction")
def ops():
    """A map with the way of a squad on it and the mark at its end."""
    p=Pen((74,132,120),(22,52,54)); R=(240,74,56)
    p.poly([(8,14),(18.6,10),(29.4,14),(40,10),(40,34.6),(29.4,38.6),(18.6,34.6),(8,38.6)],(226,234,206)); p.poly([(18.6,10),(29.4,14),(29.4,38.6),(18.6,34.6)],(198,212,176))
    for x,y in ((11.6,32.6),(14.6,28.6),(18.4,25.6),(22.6,24.6),(26.4,22.4)): p.oval(x,y,1.35,(40,86,160))
    p.arc(32.6,18.6,6.4,0,360,R,2.2); p.oval(32.6,18.6,1.9,R); [p.line(q,R,1.8) for q in ([(32.6,9.8),(32.6,13.2)],[(32.6,24),(32.6,27.4)],[(23.8,18.6),(27.2,18.6)],[(38,18.6),(41.4,18.6)])]; p.save("ops")
def space():
    """The programs for satellites and for the command case."""
    p=Pen((44,58,120),(12,14,38)); [p.oval(x,y,r,(230,236,255)) for x,y,r in ((8,10,.9),(17,6,.7),(40,16,.8),(11,24,.6),(36,8,.6),(42,30,.7))]; p.oval(20,40,17,(58,142,214)); p.oval(15,36,5.5,(92,190,110)); p.oval(27,45,6,(92,190,110)); p.arc(22,40,25,188,318,(150,176,255),1.2)
    import math as m
    def turn(q,a=-35,cx=31,cy=17): r=m.radians(a); return [(cx+x*m.cos(r)-y*m.sin(r),cy+x*m.sin(r)+y*m.cos(r)) for x,y in q]
    [p.poly(turn(((x0,-3.4),(x1,-3.4),(x1,3.4),(x0,3.4))),(74,124,232)) for x0,x1 in ((-14,-5.6),(5.6,14))]; [p.line(turn(((x,-3.4),(x,3.4))),(196,214,255),.7) for x in (-9.8,9.8)]; p.line(turn(((-6,0),(6,0))),(200,206,214),1.4); p.poly(turn(((-3.6,-4.6),(3.6,-4.6),(3.6,4.6),(-3.6,4.6))),(246,196,72)); p.line(turn(((0,4.6),(0,8))),(200,206,214),1.2); p.oval(*turn(((0,9.6),))[0],2.6,(240,244,248)); p.save("space")
    p=Pen((66,84,66),(24,34,28)); p.box(17,9,31,16,(24,28,30),3); p.box(19.5,11.5,28.5,17,(66,84,66),2); p.box(6,15,42,39,(112,122,78),4); p.box(6,26,42,27.4,(70,78,48)); p.box(11,19,37,35,(20,44,58),2); p.oval(20,27,5.4,(92,214,232),1.1); p.line(((20,20.6),(20,33.4)),(92,214,232),.8); p.line(((13.6,27),(26.4,27)),(92,214,232),.8); [p.line(((29,y),(35,y)),(92,214,232),1) for y in (23,26,29)]; p.oval(32,32.2,1.5,(240,90,70)); [p.box(x,13.5,x+4,18,(168,172,176),1) for x in (10,34)]; p.save("case")
def logo(d,x,y,h,c):
    """A slab with a cut corner and a slit of light: the monolith."""
    w=h*.42; d.polygon([(x-w/2,y-h/2+h*.12),(x+w*.12,y-h/2),(x+w/2,y-h/2+h*.10),(x+w/2,y+h/2),(x-w/2,y+h/2)],fill=c); d.rectangle((x-w*.10,y-h*.24,x-w*.02,y+h*.40),fill=(110,250,170))
def walls():
    p=RS+"textures/os/wall/"; os.makedirs(p,exist_ok=True); w,h=640,360; yy,xx=np.mgrid[:h,:w]; r=np.random.default_rng(5)
    # height lines
    from scipy.ndimage import gaussian_filter
    n=gaussian_filter(r.normal(size=(h,w)),34); n=(n-n.min())/(n.max()-n.min())*14; q=np.abs(n-np.round(n)); g=np.abs(np.gradient(n)[0])+np.abs(np.gradient(n)[1])+1e-6; l=np.clip(1.3-q/g,0,1); big=(np.round(n)%4==0); v=1-.45*np.hypot((xx-w/2)/w,(yy-h/2)/h)*1.3
    a=np.stack([14+n*1.2,30+n*2.4,30+n*1.9],-1)*v[...,None]; a+=l[...,None]*np.where(big[...,None],(40,120,86),(18,58,46)); im=Image.fromarray(np.uint8(np.clip(a,0,255))); im.save(p+"plain.png"); k=im.resize((w*2,h*2)); X=int(w*2*.80); d=ImageDraw.Draw(k,"RGBA"); gl=Image.new("RGB",k.size,(0,0,0)); logo(ImageDraw.Draw(gl),X,h*.86,210,(20,90,60)); k=Image.fromarray(np.uint8(np.clip(np.asarray(k,float)+np.asarray(gl.filter(ImageFilter.GaussianBlur(40)),float)*1.5,0,255))); d=ImageDraw.Draw(k); logo(d,X,h*.86,190,(12,18,20)); d.text((X,h*1.28),"М О Н О Л И Т",font=ImageFont.truetype(FB,28),fill=(214,232,222),anchor="mm"); k.resize((w,h),Image.LANCZOS).save(p+"lines.png")
    for n,f,b in (("night","/tmp/w7/army/ev/base_10_night.png",(0,.12,1,1)),("depot","/tmp/w7/army/ev/base_9_trench.png",(0,.0,1,1)),("ship","/tmp/w2/bnavy/ev/karakurt_1.png",(.02,.10,.70,.72))):
        if os.path.exists(f): i=Image.open(f).convert("RGB"); W_,H_=i.size; i=i.crop((int(b[0]*W_),int(b[1]*H_),int(b[2]*W_),int(b[3]*H_))); s=max(w/i.width,h/i.height); i=i.resize((math.ceil(i.width*s),math.ceil(i.height*s)),Image.LANCZOS); x=(i.width-w)//2; y=(i.height-h)//2; i=i.crop((x,y,x+w,y+h)); np.asarray(i); Image.fromarray(np.uint8(np.asarray(i)*.82)).quantize(200,dither=Image.FLOYDSTEINBERG).convert("RGB").save(p+n+".png",optimize=False)
def art():
    """Pictures for walls and doors for those who have none of their own."""
    p=RS+"os/art/"; os.makedirs(p,exist_ok=True); F=lambda h:ImageFont.truetype(FB,h)
    def keep(i,n): i.convert("RGB").quantize(160,dither=Image.FLOYDSTEINBERG).save(p+n+".png")
    for n,f,b in (("night","/tmp/w7/army/ev/base_10_night.png",(0,.12,1,1)),("trench","/tmp/w7/army/ev/base_9_trench.png",(0,.02,1,1)),("base","/tmp/w7/army/ev/base_1.png",(0,.12,1,1)),("ship","/tmp/w2/bnavy/ev/karakurt_1.png",(.02,.14,.70,.76)),("c17","/tmp/w5/nato/ev/c17_1_front.png",(.18,.13,.66,.67)),("refinery","/tmp/w5/oil/ev/oil_4_refinery.png",(.12,.10,.90,.86))):
        if os.path.exists(f): i=Image.open(f).convert("RGB"); a,c=i.size; keep(i.crop((int(b[0]*a),int(b[1]*c),int(b[2]*a),int(b[3]*c))).resize((512,288),Image.LANCZOS),n)
    def sheet(w,h,c): i=Image.new("RGB",(w*2,h*2),c); return i,ImageDraw.Draw(i)
    i,d=sheet(256,384,(196,48,38)); logo(d,256,330,440,(24,18,18)); d.rectangle((16,16,495,751),outline=(246,236,214),width=8); d.text((256,632),"МОНОЛИТ",font=F(74),fill=(246,236,214),anchor="mm"); d.text((256,696),"СТОИМ ВМЕСТЕ",font=F(34),fill=(246,236,214),anchor="mm"); keep(i.resize((256,384),Image.LANCZOS),"monolith")
    i,d=sheet(256,256,(236,232,220)); d.rounded_rectangle((14,14,497,497),30,outline=(200,40,34),width=22); d.ellipse((156,60,356,260),fill=(200,40,34)); d.rectangle((186,142,326,178),fill=(255,255,255)); d.text((256,332),"СТОЙ!",font=F(92),fill=(30,28,28),anchor="mm"); d.text((256,414),"запретная зона",font=F(40),fill=(30,28,28),anchor="mm"); keep(i.resize((256,256),Image.LANCZOS),"stop")
    i,d=sheet(256,256,(28,28,28)); d.polygon([(256,30),(486,430),(26,430)],fill=(244,190,40)); d.polygon([(256,86),(438,402),(74,402)],fill=(28,28,28)); d.polygon([(256,112),(414,388),(98,388)],fill=(244,190,40)); d.ellipse((206,250,306,350),fill=(28,28,28)); [d.line((256,300,256+82*math.cos(a),300+82*math.sin(a)),fill=(28,28,28),width=16) for a in [k*math.pi/4 for k in range(8)]]; d.text((256,468),"МИНЫ",font=F(62),fill=(244,190,40),anchor="mm"); keep(i.resize((256,256),Image.LANCZOS),"mines")
    i,d=sheet(256,128,(26,120,72)); d.text((186,128),"ВЫХОД",font=F(76),fill=(240,250,244),anchor="mm"); d.polygon([(400,64),(484,128),(400,192),(400,152),(366,152),(366,104),(400,104)],fill=(240,250,244)); keep(i.resize((256,128),Image.LANCZOS),"exit")
    Image.open(RS+"textures/os/wall/plain.png").convert("RGB").resize((512,288),Image.LANCZOS).quantize(128).save(p+"lines.png"); print(sorted(os.listdir(p)))
def pda():
    a=np.zeros((32,32,4),np.uint8); 
    def b(x0,y0,x1,y1,c): a[y0:y1,x0:x1]=(*c,255)
    b(5,3,27,30,(34,40,34)); b(6,2,26,31,(74,86,58)); b(6,2,26,3,(112,126,86)); b(6,30,26,31,(44,52,36)); b(5,4,6,29,(96,108,74)); b(26,4,27,29,(48,56,40)); b(8,5,24,21,(18,22,22)); b(9,6,23,20,(20,58,46)); b(9,6,23,8,(40,130,96))
    for i,c in enumerate(((240,170,60),(90,210,140),(90,160,250),(230,90,80),(180,120,240),(240,230,200))): x=10+i%3*4; y=10+i//3*5; b(x,y,x+3,y+3,c)
    b(9,23,13,26,(120,130,96)); b(15,23,17,25,(230,80,60)); b(14,25,18,27,(52,60,44)); b(19,23,23,26,(120,130,96)); b(22,0,24,3,(30,34,30)); b(9,28,23,29,(56,64,46)); Image.fromarray(a).save(RS+"textures/item/pda.png")
    os.makedirs(RS+"models/item",exist_ok=True); open(RS+"models/item/pda.json","w").write('{"parent":"minecraft:item/generated","textures":{"layer0":"monolith_f35b:item/pda"}}\n'); os.path.exists(RS+"items/pda.json") or open(RS+"items/pda.json","w").write('{"model":{"type":"minecraft:model","model":"monolith_f35b:item/pda"}}\n')          # since then it has a shape for the hand
    open(RS+"../../data/monolith_f35b/recipe/pda.json","w").write('{"type":"minecraft:crafting_shaped","category":"equipment","pattern":["igi","ibi","iri"],"key":{"i":"minecraft:iron_ingot","g":"minecraft:glass_pane","b":"monolith_f35b:part_board","r":"minecraft:redstone"},"result":{"id":"monolith_f35b:pda","count":1}}\n')
def tv():
    import cv2
    w,h,fps=480,270,12; T="/tmp/tvf"; os.makedirs(T,exist_ok=True); [os.remove(x) for x in glob.glob(T+"/*")]
    L=[("w7/army/ev/base_1.png","База МОНОЛИТ",(0,.12,1,1)),("w5/nato/ev/c17_1_front.png","C-17 Globemaster III",(.18,.06,.72,.66)),("w5/oil/ev/oil_4_refinery.png","Нефтезавод",(.12,.05,.90,.86)),("w7/army/ev/base_4_bunker.png","Бункер",(0,.1,1,1)),("w2/bnavy/ev/karakurt_1.png","Корвет «Каракурт»",(.02,.04,.70,.72)),("w5/oil/ev/oil_3_pump1.png","Нефтяная качалка",(.18,.05,.86,.82)),("w7/army/ev/base_9_trench.png","Окоп",(0,.1,1,1)),("w5/iskander/ev/isk_1.png","«Искандер»",(.34,.22,.86,.74)),("w7/army/ev/base_10_night.png","Ночь на базе",(0,.12,1,1))]
    n=0
    def put(a): nonlocal_[0]+=1; cv2.imwrite(T+"/%05d.jpg"%nonlocal_[0],a[...,::-1],[1,82])
    nonlocal_=[0]; card=Image.new("RGB",(w*2,h*2),(10,20,20)); d=ImageDraw.Draw(card); logo(d,w,h*.8,240,(26,36,38)); d.text((w,h*1.5),"МОНОЛИТ ТВ",font=ImageFont.truetype(FB,64),fill=(226,240,232),anchor="mm"); card=np.asarray(card.resize((w,h),Image.LANCZOS))
    for i in range(fps*3): put(np.uint8(card*min(1,i/8.)))
    old=card
    for k,(f,t,b) in enumerate(L):
        if not os.path.exists("/tmp/"+f): print("missing",f); continue
        i=Image.open("/tmp/"+f).convert("RGB"); W_,H_=i.size; i=np.asarray(i.crop((int(b[0]*W_),int(b[1]*H_),int(b[2]*W_),int(b[3]*H_)))); s=max(w/i.shape[1],h/i.shape[0])*1.02; c=Image.new("RGBA",(w,h)); d=ImageDraw.Draw(c); ft=ImageFont.truetype(FB,18); tw=d.textlength(t,font=ft); d.rectangle((0,h-46,tw+34,h-16),fill=(12,22,22,220)); d.rectangle((0,h-46,5,h-16),fill=(110,250,170,255)); d.text((18,h-31),t,font=ft,fill=(240,246,242,255),anchor="lm"); c=np.asarray(c,float); al=c[...,3:]/255
        N=int(fps*4.6)
        for q in range(N):
            z=s*(1+.16*(q/N if k%2==0 else 1-q/N)); cx,cy=i.shape[1]*(.5+.03*math.sin(k)*(q/N-.5)),i.shape[0]*.5; M=np.float32([[z,0,w/2-cx*z],[0,z,h/2-cy*z]]); a=cv2.warpAffine(i,M,(w,h),flags=cv2.INTER_LINEAR,borderMode=cv2.BORDER_REPLICATE); u=min(1,q/6.); a=a*(1-al*u)+c[...,:3]*al*u
            if q<8: a=a*(q/8.)+old*(1-q/8.)
            a=np.uint8(np.clip(a,0,255)); put(a)
        old=a
    s=nonlocal_[0]/fps; os.makedirs(RS+"os/tv",exist_ok=True)
    subprocess.run(["ffmpeg","-y","-loglevel","error","-framerate",str(fps),"-i",T+"/%05d.jpg","-ss","16","-i",RS+"os/radio/radar_room.ogg","-t",str(s),"-c:v","mjpeg","-q:v","6","-pix_fmt","yuvj420p","-c:a","libmp3lame","-b:a","96k","-ar","44100","-af","afade=t=out:st=%f:d=1.5"%(s-1.6),RS+"os/tv/monolith.avi"],check=True); print(s,os.path.getsize(RS+"os/tv/monolith.avi"))
if "war" in sys.argv: war(); sys.exit()
def story():
    """The program of the story: the black slab, its red crack and its long shadow."""
    p=Pen((196,66,52),(44,14,26)); [p.oval(x,y,r,(255,226,206)) for x,y,r in ((9,12,.8),(38,9,.9),(41,20,.6),(12,22,.6))]; p.oval(33,16,6.2,(255,196,120)); p.oval(33,16,4.4,(255,226,170))
    p.poly([(0,33),(48,33),(48,48),(0,48)],(30,12,20)); p.poly([(17,36),(29,36),(12,48),(-8,48)],(12,6,12)); p.poly([(17,37),(17,10),(21,7),(29,7),(29,37)],(22,22,30)); p.poly([(17,37),(17,10),(21,7),(21,37)],(44,44,56)); p.line([(25.4,10),(24.2,17),(26.2,22),(24.6,28),(25.6,34)],(255,72,52),1.3); p.line([(24.2,17),(22.8,19.6)],(255,72,52),.8); p.save("story")
if "story" in sys.argv: story(); sys.exit()
if "space" in sys.argv: space(); sys.exit()
icons(); more(); war(); walls(); pda(); art(); space(); story()
if "tv" in sys.argv: tv()
