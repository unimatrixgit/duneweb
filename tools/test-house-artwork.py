from pathlib import Path
import json
from PIL import Image,ImageChops
root=Path(__file__).resolve().parents[1]/'DuneResourcePack/assets/dunerealms'
providers=json.loads((root/'font/house_selector.json').read_text())['providers']
glyphs={}
for provider in providers:
 if provider['type']!='bitmap':continue
 image=Image.open(root/'textures'/provider['file'].split(':',1)[1]).convert('RGBA')
 assert image.width<=256 and image.height<=256,'Minecraft glyph atlas limit exceeded'
 assert image.getbbox()[2]==176,'Variable glyph advance would misalign the next column'
 assert provider['height']==56 and provider['ascent']<=56
 glyphs[ord(provider['chars'][0])]=(image,provider)
assert len(glyphs)==256
for index in range(16):
 canvas=Image.new('RGBA',(704,896))
 for row in range(4):
  for column in range(4):
   tile,provider=glyphs[0xe400+index*16+row*4+column]
   assert provider['ascent']==13-row*56
   canvas.paste(tile,(column*176,row*224))
 names=[f'select-{i}.png' for i in range(6)]+[f'mentat-{house}.png' for house in ['atreides','harkonnen','corrino','ordos','fremen']]
 names += [f'travel-{house}.png' for house in ['atreides','harkonnen','corrino','ordos','fremen']]
 original=Image.open(root/'textures/gui/house_selector'/names[index]).convert('RGBA')
 assert ImageChops.difference(canvas.crop((0,0,704,888)),original).getbbox() is None,'Screen tile reconstruction differs'
print('All 16 high-resolution screens reconstruct exactly; 256 glyphs fit native texture limits and preserve click coordinates.')
