# Draws the store icon (512 x 512) and the Google Play feature graphic (1024 x 500) from the app icon geometry.
# Run from the repo root: python3 docs/store/make_store_art.py .
import sys
from PIL import Image, ImageDraw, ImageFont
repo=sys.argv[1]; out=repo+'/docs/store/'
BG=(0x24,0x12,0x45); TOP=(0x0E,0x10,0x30)
font=repo+'/shared/src/commonMain/composeResources/font/space_grotesk.ttf'
strings=[-40.5,-13.5,13.5,40.5]
dots=[(-40.5,33,(0xF7,0xB2,0x4A)),(-13.5,0,(0x2F,0xA3,0x8A)),(13.5,-33,(0x2F,0x6A,0xB0))]
def chord(img,k,cx,cy):
    lay=Image.new('RGBA',img.size,(0,0,0,0)); d=ImageDraw.Draw(lay)
    def line(x1,y1,x2,y2,a,w):
        d.rectangle([cx+min(x1,x2)*k-w*k/2,cy+min(y1,y2)*k-w*k/2,cx+max(x1,x2)*k+w*k/2,cy+max(y1,y2)*k+w*k/2],fill=(255,255,255,int(255*a)))
    for x in strings: line(x,-50,x,50,0.6,3)
    for y in (-17,16): line(-50.5,y,50.5,y,0.35,3)
    line(-50.5,-50,50.5,-50,1.0,6)
    for x,y,c in dots:
        r=12*k; d.ellipse([cx+x*k-r,cy+y*k-r,cx+x*k+r,cy+y*k+r],fill=c+(255,))
    img.alpha_composite(lay)
def gradient(w,h):
    g=Image.new('RGBA',(w,h)); d=ImageDraw.Draw(g)
    for y in range(h):
        t=y/(h-1); d.line([(0,y),(w,y)],fill=tuple(int(TOP[i]+(BG[i]-TOP[i])*t) for i in range(3))+(255,))
    return g
# Icon: 512 x 512, drawn at 4x then scaled down.
S=2048; icon=Image.new('RGBA',(S,S),BG+(255,)); chord(icon,6.0*S/1024,S/2,S/2)
# Google Play wants a 32-bit PNG (with an alpha channel), so keep it RGBA.
icon.resize((512,512),Image.LANCZOS).save(out+'icon-512.png')
# Feature graphic: 1024 x 500.
F=2; W,H=1024*F,500*F
g=gradient(W,H)
chord(g,3.2*F,250*F,H/2)
d=ImageDraw.Draw(g)
d.text((470*F,175*F),'Pick & Pen',font=ImageFont.truetype(font,84*F),fill=(255,255,255,255))
d.text((474*F,285*F),'Learn guitar theory,',font=ImageFont.truetype(font,34*F),fill=(255,255,255,190))
d.text((474*F,330*F),'practise playing, write songs.',font=ImageFont.truetype(font,34*F),fill=(255,255,255,190))
g.convert('RGB').resize((1024,500),Image.LANCZOS).save(out+'feature-graphic.png')
