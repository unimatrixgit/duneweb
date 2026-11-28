"""Original 16/32/64px desert fauna textures and item icons (RGBA).
No game texture pixels are reused; the UV canvas follows the native chicken model.
"""
from PIL import Image, ImageDraw
from pathlib import Path
import random
ROOT=Path(__file__).resolve().parents[1]/'network/content-assets/ecology'
FOOD=ROOT/'food-icons'; FOOD.mkdir(exist_ok=True)
TEX=ROOT/'textures'; TEX.mkdir(exist_ok=True)
def save(name,draw):
 im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im);draw(d);im.save(FOOD/(name+'.png'))
def egg(d):
 d.polygon([(12,3),(19,3),(24,8),(27,16),(25,24),(20,28),(12,28),(6,24),(4,16),(8,7)],fill='#583d29')
 d.polygon([(12,5),(19,5),(23,9),(25,16),(23,23),(19,26),(12,26),(8,23),(6,16),(9,9)],fill='#e3c88d')
 d.polygon([(12,6),(18,6),(21,9),(20,14),(16,19),(8,20),(8,14)],fill='#f4dfac')
 for x,y in [(11,11),(18,8),(21,16),(10,21),(17,23),(15,14),(21,22)]: d.rectangle((x,y,x+1,y+1),fill='#98764a')
def meat(d,cooked):
 bone='#dec59d'; edge='#5c3827' if cooked else '#67383d'; base='#ae6430' if cooked else '#d98b82'; light='#e4a254' if cooked else '#ffc2a7'
 d.polygon([(6,25),(8,21),(12,18),(14,20),(10,25),(10,29),(6,29),(4,27),(3,27),(2,24),(4,22)],fill='#5c4433')
 d.polygon([(7,24),(10,20),(12,21),(8,26),(8,28),(6,28),(5,25),(3,25),(4,24)],fill=bone)
 d.polygon([(11,17),(12,11),(18,5),(23,3),(28,7),(30,13),(27,19),(22,23),(16,24),(12,21)],fill=edge)
 d.polygon([(13,16),(14,12),(19,7),(23,5),(26,8),(28,13),(25,18),(21,21),(16,22)],fill=base)
 d.polygon([(15,12),(20,7),(24,6),(26,9),(22,12),(19,15),(15,17)],fill=light)
 if cooked:
  for y in (12,15,18):d.line((19,y,24,y-2),fill='#743d23',width=2)
def module(d):
 d.polygon([(5,22),(5,10),(9,7),(22,7),(27,11),(27,20),(23,24),(17,24),(16,28),(10,28),(10,23)],fill='#14221f')
 d.rectangle((7,11,23,21),fill='#6c5942');d.rectangle((8,9,20,11),fill='#c6a66b')
 d.rectangle((12,12,22,19),fill='#263e3a');d.rectangle((13,13,20,18),fill='#153030')
 d.rectangle((15,14,18,17),fill='#5fe7cf');d.point((16,14),fill='#e2fff0')
 d.rectangle((10,24,15,27),fill='#46473e');d.line((10,24,14,24),fill='#c6a66b')
 d.rectangle((23,11,25,19),fill='#d3a860')
save('chukka_egg',egg);save('chukka_raw_meat',lambda d:meat(d,False));save('chukka_cooked_meat',lambda d:meat(d,True));save('jerboa_egg',module)
def sponge(d,wet):
 rng=random.Random(431)
 d.polygon([(3,7),(21,3),(29,10),(28,24),(10,29),(3,22)],fill='#6a4c2b' if not wet else '#234d51')
 d.polygon([(5,8),(21,5),(27,11),(26,22),(10,26),(5,21)],fill='#c8a45b' if not wet else '#608f85')
 d.polygon([(5,8),(21,5),(27,11),(11,15)],fill='#efd18b' if not wet else '#97beb2')
 for _ in range(35):
  x,y=rng.randrange(8,25),rng.randrange(12,22)
  d.rectangle((x,y,x+1,y+1),fill='#8d713d' if not wet else '#36636c')
 if wet:
  d.polygon([(18,18),(15,24),(18,27),(21,24)],fill='#61d9f0')
def bucket(d):
 d.polygon([(4,9),(28,9),(25,27),(7,27)],fill='#34484a')
 d.polygon([(6,11),(26,11),(23,25),(9,25)],fill='#a49a78')
 d.ellipse((4,5,28,14),fill='#4b5956');d.ellipse((6,7,26,12),fill='#54b7cc')
 d.arc((7,3,24,23),5,175,fill='#e7dbac',width=2)
 d.line((10,15,12,23),fill='#e3ce9c',width=2)
def blood(d):
 d.rectangle((12,3,20,7),fill='#9e8156');d.rectangle((13,7,19,11),fill='#6f8d87')
 d.polygon([(13,10),(19,10),(24,15),(24,26),(21,29),(11,29),(8,26),(8,15)],fill='#405b58')
 d.polygon([(10,17),(22,17),(22,25),(20,27),(12,27),(10,25)],fill='#9c292f')
 d.line((11,16,11,24),fill='#e6a1a0',width=2);d.line((14,11,19,11),fill='#d8efe0',width=1)
save('dunesponge',lambda d:sponge(d,False));save('dunesponge_filled',lambda d:sponge(d,True));save('farmers_bucket',bucket);save('blood_vial',blood)
def skin(size,baby):
 w,h=size;im=Image.new('RGBA',size);pixels=im.load();rng=random.Random(2409+int(baby))
 for y in range(h):
  for x in range(w):
   # Native atlas: broad feather bands and pale crown, amber beak and dark toes.
   u=x/w;v=y/h
   if v>.74:base=(100,72,42)
   elif u<.25 and v<.37:base=(218,183,112)
   elif .44<u<.76 and .18<v<.75:base=(156,105,55)
   else:base=(187,139,74)
   band=15 if (x+y//3)%7<2 else 0
   delta=rng.randint(-8,8)+band
   pixels[x,y]=tuple(max(0,min(255,c+delta)) for c in base)+(255,)
 d=ImageDraw.Draw(im)
 if not baby:
  d.rectangle((0,0,7,5),fill='#e9cc8d');d.rectangle((3,3,4,4),fill='#172120')
  d.rectangle((14,0,19,3),fill='#d69c42')
  d.rectangle((8,0,11,2),fill='#9b5232')
 else:
  d.rectangle((0,0,2,2),fill='#ecd397');d.point((1,1),fill='#26231c')
 im.save(TEX/('chukka_baby.png' if baby else 'chukka.png'))
skin((64,32),False);skin((16,16),True)
