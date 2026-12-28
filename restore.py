"""Reassemble an already signed APK from release data. No signing credentials needed."""
from pathlib import Path
from hashlib import sha256
import json, sys, shutil, zipfile, zlib
src=Path('signed')
out=Path('out')
out.mkdir(exist_ok=True)
meta=json.loads((src/'update.json').read_text())
with (src/'StrataLens.patch').open('rb') as f, (out/'StrataLens.apk').open('wb') as dest, zipfile.ZipFile(sys.argv[1]) as aar:
    def read(n):
        b=f.read(n)
        if len(b)!=n:raise ValueError("Truncated patch")
        return b
    def num(n=4):return int.from_bytes(read(n),'big')
    while True:
        dest.write(read(num()))
        key=read(num(2)).decode()
        if not key:break
        if '..' in key or not key.startswith(('assets/','lib/')):raise ValueError(key)
        data=aar.read('jni/'+key[4:]) if key.startswith('lib/') else Path(key).read_bytes()
        if len(data)!=num() or zlib.crc32(data)!=num():raise ValueError('Incompatible '+key)
        dest.write(data)
if sha256((out/'StrataLens.apk').read_bytes()).hexdigest()!=meta['sha']:raise ValueError('APK checksum mismatch')
for name in ['StrataLens.patch','update.json']:shutil.copyfile(src/name,out/name)
