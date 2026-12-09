"""Groups the failed scenarios of a behave json report by the first failing step and its message."""
import json, collections, re, sys
d = json.load(open(sys.argv[1]))
c = collections.Counter(); ex = {}
for f in d:
    for s in f.get('elements', []):
        for st in s.get('steps', []):
            r = st.get('result', {})
            if r.get('status') in ('failed', 'error'):
                m = r.get('error_message', '')
                m = ''.join(m) if isinstance(m, list) else m
                first = next((l for l in m.splitlines() if 'ASSERT' in l or 'Error' in l), m.strip()[:200])
                k = re.sub(r'[0-9a-f]{8}-[0-9a-f-]{27}|\d+', 'N', st['name'])[:90] + ' || ' + re.sub(r'[0-9a-f]{8}-[0-9a-f-]{27}|\d+', 'N', first)[:200]
                c[k] += 1; ex.setdefault(k, (s['name'], m[:700]))
                break
for k, n in c.most_common(int(sys.argv[2]) if len(sys.argv) > 2 else 12):
    print(n, k, '\n   e.g.', ex[k][0], '\n   ', ex[k][1].replace('\n', ' | ')[:600], '\n')
