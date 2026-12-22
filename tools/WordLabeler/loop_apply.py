#!/usr/bin/env python3
"""loop_apply.py N keepfile  -> writes review/deferred/batch-N-decisions.json from the current pack (everything not kept is deleted; with a third argument "del" the file lists the deletions instead)."""
import json, sys, os
L = '/private/tmp/claude-501/s/011048164234/scratchpad/loop/'
n, kf = sys.argv[1], sys.argv[2]
pack = open(L + 'pack.txt', encoding='utf-8').read().split('\n')
keep = open(kf, encoding='utf-8').read().split()
missing = [w for w in keep if w not in set(pack)]
if len(sys.argv) > 3 and sys.argv[3] == 'del':  # the file lists deletions; everything else is kept
    keep = [w for w in pack if w not in set(keep)]
keep = [w for w in dict.fromkeys(keep) if w in set(pack)]
dele = [w for w in pack if w not in set(keep)]
D = 'review/deferred/'
json.dump({'keep': keep, 'delete': dele}, open(f'{D}batch-{n}-decisions.json', 'w'), ensure_ascii=False)
open(f'{D}batch-{n}-review.tsv', 'w').write('word\tdecision\treason\n' + ''.join(f"{w}\tdelete\tloop manual: typo, merged token, name/place or non-word\n" for w in dele) + ''.join(f"{w}\tkeep\tloop manual: valid Kyrgyz form or standard term\n" for w in keep))
print(len(pack), len(keep), len(dele), 'not in pack:', missing)
