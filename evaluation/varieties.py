"""Preserve gains without letting a parent mineral earn variety credit."""
from collections import Counter
from report import read
import sys

rows=read(sys.argv[1])
original={'museum','validation','fresh','natural','crabs'}
smoky={'Smoky Quartz','Quartz Smoky','Quartz (Smoky)'}
count=Counter()
for (batch,num),row in rows.items():
    shown=row['shown'].split(' | ')
    tier=row['tier']
    if tier not in ('compare','blank','hint','hold'):
        raise ValueError(f"Unknown decision at {batch}/{num}")
    if tier=='compare' and (len(shown)!=2 or not all(shown) or shown[0]==shown[1]):
        raise ValueError(f"Bad comparison at {batch}/{num}")
    if (tier=='blank') != (not row['shown']):
        raise ValueError(f"Bad display at {batch}/{num}")
    if batch in original and row['outcome']=='hit':
        count['correct']+=1
        if tier!='compare':count['single']+=1
    if row['expected'] in smoky:
        key='original' if batch in original else batch
        count[key+'_cases']+=1
        if smoky.intersection(shown):
            count[key+'_variety']+=1
        if 'Selenite (gypsum)' in shown and tier=='hold':
            raise ValueError(f"Gypsum lock on smoky quartz at {batch}/{num}")
for key,value in [('correct',410),('single',287),('original_variety',10),('stress_variety',36)]:
    if count[key]<value:
        raise ValueError(f"Lost {key} coverage {count[key]} < {value}")
for key in ('original','stress','unseen'):
    print(f"Smoky quartz name present including aliases, {key} {count[key+'_variety']}/{count[key+'_cases']}")
