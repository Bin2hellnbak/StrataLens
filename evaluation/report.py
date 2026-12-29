"""Fail closed on new incorrect holds and preserve each batch's useful coverage."""
import csv
from collections import Counter,defaultdict
from pathlib import Path
import sys

def read(path):
    by_id={}
    with open(path,encoding="utf8") as f:
        for row in csv.DictReader(f,delimiter="\t"):
            key=row["batch"],int(row["row"])
            if key in by_id:
                raise ValueError(f"Duplicate result {key}")
            by_id[key]=row
    return by_id

def main():
    results=Path(sys.argv[1])
    actual=read(results)
    ref=read('evaluation/baseline.tsv')
    if actual.keys()!=ref.keys():
        raise ValueError("Case inventory changed. Inspect manifests before updating baselines.")
    variants=[s.split('\t')[2] for s in Path("evaluation/stress.tsv").read_text().splitlines()]
    groups=defaultdict(Counter)
    failures=[]
    for key,row in actual.items():
        old=ref[key]
        tier,grade=row['tier'],row['outcome']
        if row['expected']!=old['expected']:
            failures.append(f"Label drift {key}")
        if tier=='hold' and grade=='wrong' and (old['tier']!='hold' or old['outcome']!='wrong' or old['shown']!=row['shown']):
            failures.append(f"New wrong hold {key} {row['expected']} -> {row['shown']}")
        if tier=='hold' and row['shown']=='Selenite (gypsum)' and float(row['gypsumEvidence'])>=.42 and float(row['referenceSimilarity'])<.80:
            failures.append(f"Weak specialist hold {key}")
        batch=key[0]
        buckets=[batch]
        if batch=='stress':
            buckets.append('stress / '+variants[key[1]-1])
        for name in buckets:
            counts=groups[name]
            counts['n']+=1
            for prefix,item in [('',row),('old_',old)]:
                kind=item['tier']
                result=item['outcome']
                counts[prefix+kind+'_'+result]+=1
                if kind in ('hold','hint'):
                    counts[prefix+'single_'+result]+=1
                if result=='wrong':
                    counts[prefix+'errors']+=1
    print('### Offline recognition replay\n')
    print('| Batch | Rows | Correct single | Wrong single | Wrong hold | Pair includes label | Pair misses | Broader | Blank |')
    print('|---|---:|---:|---:|---:|---:|---:|---:|---:|')
    for name,c in sorted(groups.items()):
        keys=('n','single_hit','single_wrong','hold_wrong','compare_hit','compare_wrong','hold_broader','blank_blank')
        print('| '+name+' | '+' | '.join(str(c[k]) for k in keys)+' |')
        for k in ('single_hit','compare_hit'):
            if c[k]<c['old_'+k]:failures.append(f'{name} fewer {k}')
        for k in ('single_wrong','errors'):
            if c[k]>c['old_'+k]:failures.append(f'{name} more {k}')
    print('\nWrong holds are a subset of wrong singles. Stress rows reuse existing specimens. Exact archive labels are required. A hold indicates eligibility on one view, not an observed phone freeze.')
    if failures:
        for issue in failures[:30]:print('-',issue)
        raise SystemExit(f"{len(failures)} regression checks failed")
    print('\nPassed all case and batch checks.')
if __name__=='__main__':main()
