#!/usr/bin/env python3
"""Usage: verify_batch.py <batch.json> <prev_log.jsonl> <new_checkpoint_name>
Checks bridge-export.jsonl against the batch + previous log, updates remaining.txt, renames the export."""
import json, sys, os
def load(p):
    d = {}
    for l in open(p):
        if l.strip(): j = json.loads(l); d[j['word']] = j['action']
    return d
b = json.load(open(sys.argv[1])); new = load('bridge-export.jsonl'); old = load(sys.argv[2])
ok = all(new.get(w) == 'keep' for w in b.get('keep', [])) and all(new.get(w) == 'delete' for w in b.get('delete', [])) and all(new.get(w) == a for w, a in old.items())
print('verified', ok, 'keep', sum(a == 'keep' for a in new.values()), 'delete', sum(a == 'delete' for a in new.values()))
if ok:
    s = set(b.get('keep', []) + b.get('delete', []))
    rem = [w.strip() for w in open('remaining.txt') if w.strip()]
    r = [w for w in rem if w not in s]; open('remaining.txt', 'w').write('\n'.join(r) + '\n'); print('remaining', len(r))
    os.rename('bridge-export.jsonl', sys.argv[3]); os.remove('bridge-result.json')
