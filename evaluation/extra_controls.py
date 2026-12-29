"""Extract additional local controls without distributing ImageNet content."""
import argparse, random, struct
from pathlib import Path
import numpy as np
import onnxruntime as ort
from PIL import Image

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('val',type=Path,help='Local imagenette2-160/val directory')
    parser.add_argument('exclude',type=Path,help='Names of previously used files, one per line')
    parser.add_argument('output',type=Path)
    args=parser.parse_args()
    exclude={Path(s).name for s in args.exclude.read_text().splitlines()}
    rng=random.Random(12818)
    files=[]
    for folder in sorted(args.val.iterdir()):
        if folder.is_dir():
            files.extend(rng.sample(sorted(f for f in folder.glob('*.JPEG') if f.name not in exclude),100))
    if len(files)!=1000 or len({f.name for f in files})!=1000:
        raise ValueError('Expected 100 separate files from each of ten categories')
    opt=ort.SessionOptions()
    opt.intra_op_num_threads=3
    model=ort.InferenceSession('assets/dino.onnx',opt,providers=['CPUExecutionProvider'])
    with args.output.open('xb') as out:
        for start in range(0,len(files),5):
            imgs=[]
            for path in files[start:start+5]:
                with Image.open(path) as im:
                    imgs.append(np.asarray(im.convert('RGB').resize((224,224))))
            inp=((np.stack(imgs)/255.-[.485,.456,.406])/[.229,.224,.225]).astype('f').transpose(0,3,1,2)
            res=model.run(None,{'pixel_values':inp})[0]
            for vec in np.concatenate((res[:,0],res[:,1:].mean(1)),1):
                out.write(struct.pack('>i',-1)+vec.astype('>f').tobytes())
    args.output.with_suffix('.txt').write_text('\n'.join(f.name for f in files)+'\n')
if __name__=='__main__':main()
