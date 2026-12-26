"""The shine in front of a lamp that is on: sixteen pixels across, bright in the middle.  python3 gen_glare.py"""
import os
from PIL import Image
o=Image.new("RGBA",(16,16))
for y in range(16):
    for x in range(16):
        d=(((x-7.5)/8)**2+((y-7.5)/8)**2)**.5; a=next((q for r,q in((.20,255),(.34,205),(.48,120),(.64,62),(.82,28),(1.0,10)) if d<r),0)
        o.putpixel((x,y),(255,255,255,a))
o.save(os.path.join(os.path.dirname(os.path.abspath(__file__)),"../src/main/resources/assets/monolith_f35b/textures/entity/glare.png"))
