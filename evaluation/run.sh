#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
python3 evaluation/audit.py
python3 evaluation/selftest.py
build=$(mktemp -d)
trap 'rm -rf "$build"' EXIT
javac -encoding UTF-8 -d "$build" src/Matcher.java src/CrystalReview.java src/ToothIndex.java evaluation/Benchmark.java evaluation/Controls.java
echo "dataset,total,first,correctStrong,wrongStrong,correctHints,wrongHints,broader,abstain,correctField,wrongField,comparisonIncludesLabel,comparisonMiss"
mkdir -p out/qa
java -Dcases=out/qa/cases.tsv -cp "$build" app.stratalens.offline.Benchmark evaluation/{crabs,museum,validation,fresh,natural,stress,unseen}.bin.gz | tee "$build/scores"
python3 evaluation/report.py out/qa/cases.tsv | tee out/qa/summary.md
# Keep strong and hint coverage floors. Count mistaken comparisons and
# mistaken holds together so demoting a wrong lock is allowed only if the
# total number of disagreements does not increase. report.py adds case gates.
awk -F, '
NR==1 && ($2!=55 || $4<33 || $4+$6+$8<38 || $5+$7>0){bad=1}
NR==2 && ($2!=1197 || $4<29 || $4+$6<42 || $5>8 || $5+$7>9){bad=1}
NR==3 && ($2!=596 || $4<16 || $4+$6<27 || $5>5 || $5+$7>6){bad=1}
NR==4 && ($2!=1999 || $4<53 || $4+$6<79 || $5>22 || $5+$7>27){bad=1}
NR==2 && ($10<12 || $11>2 || $12<16 || $13+$5+$7+$11>23){bad=1}
NR==3 && ($10<6 || $11>2 || $12<10 || $13+$5+$7+$11>10){bad=1}
NR==4 && ($10<24 || $11>2 || $12<29 || $13+$5+$7+$11>51){bad=1}
NR==5 && ($2!=459 || $4+$6+$10<41 || $5+$7+$11>19 || $12<37 || $13>2){bad=1}
NR==6 && ($2!=1098 || $4+$6+$10<91 || $5>12){bad=1}
NR==7 && ($2!=1049 || $4<25 || $5>4 || $4+$6+$10<39 || $12<15 || $13>12){bad=1}
NF!=13 || $4+$5+$6+$7+$8+$9+$10+$11+$12+$13!=$2 {bad=1}
END{if(bad || NR!=7){print "Recognition regression";exit 1}}
' "$build/scores"
python3 evaluation/varieties.py out/qa/cases.tsv
if [[ -n "${NEGATIVE_CONTROLS:-}" ]];then
  java -cp "$build" app.stratalens.offline.Controls "$NEGATIVE_CONTROLS"
else
  echo "Private image controls skipped (NEGATIVE_CONTROLS unset)"
fi
