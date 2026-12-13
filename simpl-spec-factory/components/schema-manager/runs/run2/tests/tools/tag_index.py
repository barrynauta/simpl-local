"""Index of scenarios per tag (used to write COVERAGE.md). Usage: python tools/tag_index.py"""
import glob, json, re, sys

def scenarios():
    out = []
    for f in sorted(glob.glob('features/**/*.feature', recursive=True)):
        lines = open(f).read().split('\n')
        feature_tags = []
        pending = []
        for i, l in enumerate(lines):
            s = l.strip()
            if s.startswith('@'):
                pending += s.split()
            elif s.startswith('Feature:'):
                feature_tags, pending = pending, []
            elif re.match(r'Scenario( Outline)?:', s):
                name = s.split(':', 1)[1].strip()
                out.append({'file': f, 'line': i + 1, 'name': name, 'tags': feature_tags + pending})
                pending = []
    return out

if __name__ == '__main__':
    sc = scenarios()
    json.dump(sc, sys.stdout, indent=1)
