"""Prepare private Lobby provisioning credentials for a reviewed website release."""
import argparse
import json
import os
from pathlib import Path
import re
import secrets
import tempfile

ENV=Path('/home/dunerealms/.config/dunerealms.env')
STATE=Path('/var/lib/dunerealms-operations/lobby-account')
KEYS={'LOBBY_ACCOUNT_ENABLED','LOBBY_ACCOUNT_TOKEN','LOBBY_ACCOUNT_ENCRYPTION_KEY'}

def configured(text,token,key):
    if not re.fullmatch(r'[A-Za-z0-9_-]{43}',token) or not re.fullmatch(r'[a-f0-9]{64}',key):
        raise ValueError('Invalid private provisioning material')
    lines=[line for line in text.splitlines() if not re.match(r'^\s*(?:export\s+)?(?:'+ '|'.join(KEYS)+r')\s*=',line)]
    return '\n'.join(lines)+f'\nLOBBY_ACCOUNT_ENABLED=true\nLOBBY_ACCOUNT_TOKEN={token}\nLOBBY_ACCOUNT_ENCRYPTION_KEY={key}\n'

def atomic(path,data,uid,gid):
    fd,name=tempfile.mkstemp(prefix='.lobby-account-',dir=path.parent)
    try:
        with os.fdopen(fd,'w') as stream:
            os.fchmod(stream.fileno(),0o600);os.fchown(stream.fileno(),uid,gid)
            stream.write(data);stream.flush();os.fsync(stream.fileno())
        os.replace(name,path)
    finally:
        Path(name).unlink(missing_ok=True)

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--source',required=True);p.add_argument('--apply',action='store_true');a=p.parse_args()
    if not re.fullmatch(r'[a-f0-9]{40}',a.source) or Path(__file__).resolve().parents[1]!=Path('/home/dunerealms/apps/dunerealms/releases/ci-'+a.source):
        raise ValueError('Run the exact immutable website release helper')
    if ENV.resolve()!=ENV or not ENV.is_file() or ENV.stat().st_mode&0o077:
        raise ValueError('Existing private website environment required')
    if not a.apply:
        print(json.dumps({'applied':False,'source':a.source,'scope':'Lobby account provisioning only','secretsExposed':False}));return
    STATE.mkdir(parents=True,exist_ok=True,mode=0o700)
    if STATE.resolve()!=STATE or STATE.stat().st_mode&0o077:raise ValueError('Private canonical state directory required')
    material=STATE/'credentials.json'
    if material.exists():
        if material.is_symlink() or material.stat().st_mode&0o077:raise ValueError('Private credential file required')
        s=json.loads(material.read_text())
    else:
        s={'token':secrets.token_urlsafe(32),'key':secrets.token_hex(32)}
        fd=os.open(material,os.O_WRONLY|os.O_CREAT|os.O_EXCL,0o600)
        with os.fdopen(fd,'w') as f:json.dump(s,f)
    current=ENV.read_text();updated=configured(current,s['token'],s['key']);st=ENV.stat()
    atomic(STATE/'lobby-account.token',s['token']+'\n',0,0)
    if current!=updated:atomic(ENV,updated,st.st_uid,st.st_gid)
    print(json.dumps({'applied':True,'source':a.source,'websiteRestartRequired':True,'privateTokenFile':str(STATE/'lobby-account.token'),'secretsExposed':False}))

if __name__=='__main__':main()
