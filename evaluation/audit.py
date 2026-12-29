"""Check the supplemental mineral records against the frozen replay manifests."""
from pathlib import Path
from struct import unpack

def require(condition, reason):
    if not condition:
        raise ValueError(reason)

def records(path):
    return [line.split("\t") for line in Path(path).read_text(encoding="utf8").splitlines()]

def folders(rows):
    result = {Path(path).parent for _, path in rows}
    require(len(result) == len(rows), "Multiple images from one specimen folder")
    return result

training = records("assets/Minerals.tsv")
natural = records("assets/Natural.tsv")
crystals = records("assets/Crystals.tsv")
reference_dirs = folders(training + natural + crystals)
seen = set()
for name in ("museum", "validation", "fresh", "natural", "unseen"):
    test_dirs = folders(records(f"evaluation/{name}.tsv"))
    require(not test_dirs & reference_dirs, f"Training specimen in {name}")
    # The first two v0.13 manifests share two folders. Keep them intact for
    # version comparisons but never count those as fresh specimens.
    if name in ("fresh","natural","unseen"):
        require(not test_dirs & seen, "Reused evaluation specimen")
    seen.update(test_dirs)

with open("assets/index.bin", "rb") as f:
    classes, _ = unpack(">ii", f.read(8))
    names = [f.read(int.from_bytes(f.read(2), "big")).decode() for _ in range(classes)]

with open("assets/minerals.dat", "rb") as f:
    n, count = unpack(">ii", f.read(8))
    require((classes, len(training)) == (n, count), "Mineral count mismatch")
    f.seek(2 * n * 768, 1)
    for name, path in training:
        index, = unpack(">i", f.read(4))
        require(0 <= index < n and names[index] == name, f"Wrong class for {path}")
    require(len(f.read()) == count * 768, "Wrong feature block size")
with open("assets/natural.dat","rb") as f:
    n, size = unpack(">ii",f.read(8))
    require(size == len(natural), "Natural record count mismatch")
    focus = set(unpack(f">{n}i", f.read(4*n)))
    require(len(focus) == n, "Duplicate focus labels")
    f.seek(2*n*768,1)
    for name, path in natural:
        index, = unpack(">i",f.read(4))
        require(index in focus and names[index] == name, f"Wrong natural class for {path}")
    f.seek(size*768,1)
    field = records("assets/Field.tsv")
    require(unpack(">i",f.read(4))[0] == len(field), "Field record count mismatch")
    for name, key, url in field:
        index, = unpack(">i",f.read(4))
        require(names[index] == name and len(f.read(3*768)) == 3*768, f"Invalid field entry {key}")
    require(not f.read(1), "Trailing field data")
with open("assets/crystals.dat","rb") as f:
    n, added = unpack(">ii", f.read(8))
    require(n == classes and added == len(crystals) == 1386, "Crystal count mismatch")
    f.seek(2*n*768,1)
    for name, path in crystals:
        index, = unpack(">i",f.read(4))
        require(0 <= index < n and names[index] == name, f"Wrong crystal label for {path}")
    require(len(f.read()) == (added + 5*4)*768, "Wrong crystal model size")
print(f"Checked {count + size + added} added mineral references against {len(seen)} evaluation folders")

# The perturbations are deliberately derived from evaluation records only.
cases=set()
for name in ("museum","validation","fresh","natural"):
    cases.update(tuple(row) for row in records(f"evaluation/{name}.tsv"))
stress=records("evaluation/stress.tsv")
require(len(stress)==1098,"Unexpected stress size")
groups=set()
for i in range(0,len(stress),6):
    key=tuple(stress[i][:2])
    require(key in cases and key not in groups,"Stress source must be a unique evaluation record")
    groups.add(key)
    for j,kind in enumerate(("original","turned","zoom","dim","warm","screen")):
        require(stress[i+j]==[*key,kind],f"Bad stress group {i}")
require(sum(label=="Smoky Quartz" for label,_ in groups)==17,"Missing smoky quartz records")
print(f"Checked {len(groups)} groups of six views")
