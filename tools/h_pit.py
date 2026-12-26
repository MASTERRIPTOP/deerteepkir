# What the pit bikes weigh, how fast they are, where one sits. Shapes are in h_auto6.py. Read by convoy.py.
def pit(ru,en,mass,kw,kmh,R,wb,seats,col,big=.88,**k):
    return car(ru=ru,en=en,mass=mass,kw=kw,kmh=kmh,R=R,axles=(-wb,wb),hubs=[(0,-wb,0),(0,wb,1,big)],seats=seats,paint=one(col),dust=k.pop("dust",(140,112,72)),rim=k.pop("rim",(60,62,66)),marks=[],lugs=22,cover=(2.,3.),bike=1,box=0,trunk=27,**{**dict(cg=.50,tw=.045,tx=.36,half=.36,nose=-wb-R-.05,tail=.90,roof=1.12,soft=2.6),**k})
@pit("«Комар», питбайк","Mosquito pit bike",78,9,95,.29,.60,[(D,0,.76,.14,0,-2),(C,0,.80,.46,0,-2)],(206,34,30))
def komar(s): pass
@pit("«Оса», гоночный питбайк","Wasp race pit bike",74,14,112,.30,.62,[(D,0,.80,.14,0,-2)],(246,190,16),roof=1.18,cg=.53,soft=2.8)
def osa(s): pass
@pit("«Юла», супермото","Whirligig supermoto",92,19,138,.27,.60,[(D,0,.745,.12,0,-2),(C,0,.80,.42,0,-2)],(236,238,240),big=1.0,tw=.062,roof=1.08,cg=.47,soft=2.2,dust=(120,118,112))
def yula(s): pass
@pit("«Блоха», детский питбайк","Flea child\'s pit bike",30,3,45,.17,.40,[(D,0,.505,.09,0,-2)],(106,196,40),big=1.0,tw=.036,roof=.74,cg=.33,tail=.60,soft=2.4,half=.30,tx=.28)
def bloha(s): pass
@pit("«Кабанчик», питбайк на толстых колёсах","Piglet fat tyre pit bike",108,11,78,.27,.60,[(D,0,.735,.20,0,-2),(C,0,.745,.52,0,-2)],(92,104,62),big=1.0,tw=.098,roof=1.18,cg=.48,tail=.95,soft=1.8,half=.40,tx=.40)
def kabanchik(s): pass
@pit("«Мотылёк», электропитбайк","Moth electric pit bike",68,17,108,.30,.62,[(D,0,.785,.14,0,-2)],(34,36,42),tw=.046,roof=1.12,cg=.52,soft=2.8)
def motylek(s): pass
@pit("«Саранча», питбайк для трюков","Locust stunt pit bike",96,21,122,.27,.58,[(D,0,.755,.12,0,-2)],(96,44,168),big=1.0,tw=.056,roof=1.10,cg=.47,tail=.95,soft=2.2,dust=(120,118,112))
def sarancha(s): pass
@pit("«Сверчок», питбайк разведчика","Cricket scout pit bike",98,12,92,.30,.62,[(D,0,.775,.12,0,-2),(C,0,.80,.42,0,-2)],(84,92,62),big=.95,tw=.050,roof=1.12,cg=.52,soft=2.4)
def sverchok(s): pass
