#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
python3 evaluation/audit.py
build=$(mktemp -d)
trap 'rm -rf "$build"' EXIT
javac -encoding UTF-8 -d "$build" src/Matcher.java src/ToothIndex.java evaluation/Benchmark.java
echo "dataset,total,first,correctStrong,wrongStrong,correctHints,wrongHints,broader,abstain"
java -cp "$build" app.stratalens.offline.Benchmark evaluation/{crabs,museum,validation,fresh}.bin.gz | tee "$build/scores"
# Preserve correct coverage and bound false suggestions separately on each split.
awk -F, '
NR==1 && ($2!=55 || $4<33 || $4+$6+$8<38 || $5+$7>0){bad=1}
NR==2 && ($2!=1197 || $4<29 || $4+$6<42 || $5>8 || $5+$7>9){bad=1}
NR==3 && ($2!=596 || $4<16 || $4+$6<27 || $5>5 || $5+$7>6){bad=1}
NR==4 && ($2!=1999 || $4<53 || $4+$6<79 || $5>22 || $5+$7>27){bad=1}
END{if(bad || NR!=4){print "Recognition regression";exit 1}}
' "$build/scores"
