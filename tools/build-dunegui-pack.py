"""Add only the House GUI namespace assets to the exact existing live Java pack."""
import argparse,hashlib,json,zipfile
from pathlib import Path
p=argparse.ArgumentParser();p.add_argument('base',type=Path);p.add_argument('output',type=Path);a=p.parse_args()
if hashlib.sha1(a.base.read_bytes()).hexdigest()!='6b65da862e17c293df4015206ad2953d4d76d9e5':raise SystemExit('Unexpected base pack; inspect live server before changing it')
root=Path(__file__).resolve().parents[1]/'DuneResourcePack'
files=[root/'assets/dunerealms/font/house_selector.json',root/'assets/dunerealms/items/drgui_transparent.json',root/'assets/dunerealms/models/item/drgui_transparent.json',root/'assets/dunerealms/textures/item/drgui_transparent.png',*sorted((root/'assets/dunerealms/textures/gui/house_selector/tiles').glob('*.png'))]
a.output.parent.mkdir(parents=True,exist_ok=True)
with zipfile.ZipFile(a.base) as before,zipfile.ZipFile(a.output,'w',zipfile.ZIP_DEFLATED) as after:
 for info in before.infolist():after.writestr(info,before.read(info.filename))
 for file in files:
  name=file.relative_to(root).as_posix()
  if name in before.namelist():raise SystemExit('Refusing to replace an existing asset: '+name)
  after.writestr(name,file.read_bytes())
with zipfile.ZipFile(a.base) as before,zipfile.ZipFile(a.output) as after:
 assert all(before.read(name)==after.read(name) for name in before.namelist())
 assert len(after.namelist())==len(set(after.namelist()))
print(json.dumps({'file':str(a.output),'sha1':hashlib.sha1(a.output.read_bytes()).hexdigest(),'sha256':hashlib.sha256(a.output.read_bytes()).hexdigest(),'added':len(files),'existingEntriesPreserved':len(before.namelist())}))
