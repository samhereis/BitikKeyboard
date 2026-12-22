#!/bin/zsh
# loop_run.sh N : apply batch-N-decisions.json through the app bridge, then rebuild the next pack
cd /Users/samhereis/Documents/_Git/BitikKeyboard/tools/WordLabeler/review/deferred
pkill -f bridge_server; sleep 1
(python3 ../../bridge_server.py batch-$1-decisions.json . >/dev/null 2>&1 &)
for i in $(seq 1 40); do sleep 3; [ -f bridge-result.json ] && break; done
head -c 300 bridge-result.json | tr -d '\n'; echo
mv bridge-export.jsonl decisions-latest.jsonl; rm -f bridge-result.json; pkill -f bridge_server
cd ../..
python3 pack_loop.py review/deferred/decisions-latest.jsonl /private/tmp/claude-501/s/011048164234/scratchpad/loop --apertium-only 2>&1 | tail -3
