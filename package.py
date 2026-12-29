import hashlib, json, pathlib, struct, sys, zipfile
out=pathlib.Path('out')
apk=out/'StrataLens.apk'
patch=out/'StrataLens.patch'
code=int(sys.argv[1])
data=apk.read_bytes()
with zipfile.ZipFile(apk) as z,patch.open('wb') as f:
    pos=0
    for i in sorted(z.infolist(),key=lambda i:i.header_offset):
        if i.filename in ('assets/selenite.dat','assets/pairs.dat','assets/teeth.dat','assets/taxa.dat','assets/shore.dat','assets/minerals.dat','assets/natural.dat','assets/crystals.dat') or i.compress_type or i.file_size<100000 or not i.filename.startswith(('assets/','lib/')):continue
        h=i.header_offset
        start=h+30+sum(struct.unpack_from('<HH',data,h+26))
        name=i.filename.encode()
        f.write(struct.pack('>I',start-pos)+data[pos:start])
        f.write(struct.pack('>H',len(name))+name+struct.pack('>II',i.file_size,i.CRC))
        pos=start+i.file_size
    f.write(struct.pack('>I',len(data)-pos)+data[pos:]+b'\0\0')
meta=dict(code=code,tag='v0.'+str(code),notes=pathlib.Path('NOTES.md').read_text().strip()[:800],
          sha=hashlib.sha256(data).hexdigest(),size=len(data),patch=patch.stat().st_size)
(out/'update.json').write_text(json.dumps(meta))
