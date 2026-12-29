"""Recreate the fixed visual stress set using the locally licensed MineralImage5K ZIP."""
import argparse, csv, gzip, io, json, os, random, struct, zipfile
from pathlib import Path
import numpy as np
import onnxruntime as ort
from PIL import Image, ImageEnhance

def variants(im):
    yield "original", im
    yield "turned", im.rotate(12, Image.Resampling.BILINEAR, fillcolor=(38,37,39))
    yield "zoom", im.crop((27,27,197,197)).resize((224,224))
    yield "dim", ImageEnhance.Brightness(im).enhance(.55)
    yield "warm", Image.fromarray(np.clip(np.array(im)*[1.17,1,.74],0,255).astype('uint8'))
    screen = Image.new('RGB',(224,224),(26,23,29))
    screen.paste(ImageEnhance.Color(im).enhance(1.5).resize((210,210)),(7,7))
    yield "screen", screen.rotate(3, Image.Resampling.BILINEAR, fillcolor=(26,23,29))

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('archive')
    parser.add_argument('metadata')
    parser.add_argument('--out',default='evaluation/stress')
    args=parser.parse_args()
    opt=ort.SessionOptions()
    opt.intra_op_num_threads=2
    model=ort.InferenceSession('assets/dino.onnx',opt,providers=['CPUExecutionProvider'])
    with open('assets/index.bin','rb') as f:
        n,_=struct.unpack('>ii',f.read(8))
        labels=[f.read(int.from_bytes(f.read(2),'big')).decode() for _ in range(n)]
    with open(args.metadata,encoding='utf8') as f:
        boxes={'mineral_images/'+r['path']:r['mineral_boxes'] for r in csv.DictReader(f)}
    rows=[]
    for batch in ['museum','validation','fresh','natural']:
        rows.extend(line.split('\t') for line in Path('evaluation/'+batch+'.tsv').read_text().splitlines())
    random.Random(1717).shuffle(rows)
    with zipfile.ZipFile(args.archive) as archive, gzip.open(args.out+'.bin.gz','wb') as out, open(args.out+'.tsv','w') as manifest:
        seen=set()
        for name in ['Smoky Quartz','Quartz','Calcite','Gypsum','Selenite (gypsum)','Fluorite','Amethyst','Malachite','Agate','Barite','Pyrite','Jasper']:
            count=0
            for label,path in rows:
                if name!=label or Path(path).parent in seen:continue
                seen.add(Path(path).parent)
                image=Image.open(io.BytesIO(archive.read(path)))
                image.draft('RGB',(600,600))
                w,h=image.size
                x,y,u,v=max(json.loads(boxes[path]),key=lambda b:b['confidence'])['box']
                crop=image.crop((max(0,x-.025)*w,max(0,y-.025)*h,min(1,u+.025)*w,min(1,v+.025)*h))
                kinds,ims=zip(*variants(crop.convert("RGB").resize((224,224))))
                inp=((np.stack([np.asarray(i) for i in ims])/255.-[.485,.456,.406])/[.229,.224,.225]).astype('f').transpose(0,3,1,2)
                res=model.run(None,{'pixel_values':inp})[0]
                for kind,vec in zip(kinds,np.concatenate((res[:,0],res[:,1:].mean(1)),1)):
                    idx=labels.index('Gypsum Selenite' if name=='Selenite (gypsum)' else name)
                    out.write(struct.pack('>i',idx)+vec.astype('>f').tobytes())
                    print(label,path,kind,sep='\t',file=manifest)
                count+=1
                if count==18:break
            print(name,count,flush=True)
if __name__=='__main__': main()
