"""Ensure the report gate actually rejects damaged or regressing replays."""
import csv, subprocess, sys, tempfile
from pathlib import Path

with open('evaluation/baseline.tsv') as source:
    data=list(csv.reader(source,delimiter='\t'))
with tempfile.TemporaryDirectory() as temp:
    path=Path(temp)/'test.tsv'
    def check(rows, expected):
        with path.open('w') as out:
            csv.writer(out,delimiter='\t').writerows(rows)
        result=subprocess.run([sys.executable,'evaluation/report.py',str(path)],capture_output=True,text=True)
        if (result.returncode==0)!=expected:
            raise AssertionError(result.stdout[-500:]+result.stderr[-500:])
    check(data,True)
    check(data[:-1],False)
    check(data+[data[1]],False)
    for key,value in [(2,'wrong label'),(3,'hold'),(4,'wrong')]:
        rows=[row.copy() for row in data]
        index=next(i for i,row in enumerate(rows) if row[3:5]==['hint','wrong' if key==3 else 'hit'])
        rows[index][key]=value
        check(rows,False)
    rows=[row.copy() for row in data]
    index=next(i for i,row in enumerate(rows) if row[3:5]==['hold','hit'])
    rows[index][5:8]=['Selenite (gypsum)','0.60','0.52']
    check(rows,False)
print('Gate self-test passed, including six deliberate failures')
