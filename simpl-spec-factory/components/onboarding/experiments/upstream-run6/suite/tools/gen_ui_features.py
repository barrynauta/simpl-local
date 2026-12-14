"""Generates features/ui/ui_<story>.feature: generic @ui scenarios for every live UI criterion.
Usage: python3 tools/gen_ui_features.py <tests/input/specs> <features/ui>"""
import json, re, os, sys
SPEC = sys.argv[1]; OUT = sys.argv[2]
ids = json.load(open(os.path.join(SPEC, '..', 'ids.json')))
decisions = json.load(open(os.path.join(SPEC, '..', 'decisions', 'decisions.json')))
decisions = decisions if isinstance(decisions, list) else decisions['decisions']
retired = set(next((d.get('retires', []) for d in decisions if d['id'] == 'D74'), []))
retired.discard('SIMPL-24286/AC3')
live = {}
for _s in ids['stories']:
    _acs = [a['id'].split('/')[1] for a in _s['acs'] if not a['struck'] and a['id'] not in retired]
    if _acs:
        live[_s['key']] = {'title': _s['title'], 'acs': _acs}
allacs = {s['key']: [a['id'].split('/')[1] for a in s['acs']] for s in ids['stories']}

def ac_items(key):
    s = open(os.path.join(SPEC, 'stories', key + '.md')).read().replace('\\\n', '\n')
    i = s.lower().rfind('acceptance criteria')
    if i < 0:
        return None
    body = s[i:]
    for m in ['\n## Technical', '\n## Comments', '\n## Links', '\n## Attachments', '\n## Sub', '\n**Technical', '\n## Mail', '\nMail content']:
        c = body.find(m)
        if c > 0:
            body = body[:c]
    body = re.sub(r'\[([^\]]+)\]\([^)]+\)', r'\1', body)
    lines = body.split('\n')[1:]
    def starts(ln, kind):
        if kind == 'hash':
            return re.match(r'^\s*#\s', ln)
        if kind == 'given':
            return re.match(r'^\s*given\b', ln.replace('*', ''), re.I) and ln.strip().startswith('*')
        return re.match(r'^\s*-\s', ln)
    kind = 'hash' if any(starts(l, 'hash') for l in lines) else ('given' if any(starts(l, 'given') for l in lines) else 'dash')
    items, cur = [], None
    for ln in lines:
        if starts(ln, kind):
            if cur is not None:
                items.append(cur)
            cur = re.sub(r'^\s*[#-]\s*', '', ln)
        elif cur is not None and ln.strip():
            cur += ' ' + ln.strip()
    if cur is not None:
        items.append(cur)
    clean = []
    for it in items:
        it = re.sub(r'[*_{}+]', '', it)
        it = re.sub(r'\s+', ' ', it).strip()
        clean.append(it)
    return clean

def user_for(text):
    t = text.lower()
    if 'without' in t and ('notary' in t or 'role' in t or 't2iaa' in t):
        return 'other1'
    if 'eidas' in t and ('applicant' in t or 'logged in using' in t or 'login' in t):
        return 'eidas1'
    if 'notary' in t or 'tier2 authorization operator' in t or 'tier 2 authorization operator' in t or 'governace authority' in t and 'request' in t:
        return 'notary1'
    if 't2iaa' in t or 'authorization manager' in t or 'authorisation manager' in t or 'template' in t:
        return 'manager1'
    if 'governance authority' in t or 'governace authority' in t or 'administration dashboard' in t:
        return 'notary1'
    return 'applicant1'

# Review fixes (SR-05, SR-06, SR-07, SR-17): readings the decisions impose on single criteria.
USER_OVERRIDE = {}
for _ac in ('AC1', 'AC2', 'AC3', 'AC4', 'AC8'):
    USER_OVERRIDE[('SIMPL-20250', _ac)] = 'manager1'
USER_OVERRIDE[('SIMPL-20516', 'AC1')] = 'manager1'
for _ac in ('AC1', 'AC2', 'AC3'):
    USER_OVERRIDE[('SIMPL-24286', _ac)] = 'applicant1'
for _ac in ('AC1', 'AC2', 'AC3', 'AC4'):
    USER_OVERRIDE[('SIMPL-5698', _ac)] = 'applicant1'
USER_OVERRIDE[('SIMPL-21599', 'AC1')] = 'notary1'
USER_OVERRIDE[('SIMPL-17750', 'AC2')] = 'applicant1'
# D78: not built.
NOT_BUILT = {('SIMPL-268', 'AC1'), ('SIMPL-268', 'AC2'), ('SIMPL-268', 'AC3'), ('SIMPL-5594', 'AC2')}
# D66 amended: the external identity provider part is tested by hand.
MANUAL_D66 = {('SIMPL-246', 'AC1'), ('SIMPL-255', 'AC1'), ('SIMPL-22684', 'AC2')}
READING = {
    ('SIMPL-21608', 'AC3'): ('@D14 @D74', 'The form asks only the organisation, the participant type and the contact e-mail (D14, D74); first and last name are not asked.'),
    ('SIMPL-274', 'AC2'): ('@D28', 'The status label is "Approved"; "accepted" is retired (D28).'),
    ('SIMPL-4637', 'AC4'): ('@D25', 'The comment is plain text stored as sent; rich text is not built (D25 amended).'),
    ('SIMPL-22684', 'AC5'): ('@D67', 'After login the applicant lands on the request list, not on the creation page (D67 build).'),
    ('SIMPL-22684', 'AC6'): ('@D67', 'After login the applicant lands on the request list, not on the creation page (D67 build).'),
    ('SIMPL-23302', 'AC1'): ('@D67', 'After login the applicant lands on the request list, not on the creation page (D67 build).'),
    ('SIMPL-246', 'AC1'): ('@D66', 'Only the Keycloak login part is checked here; the external identity provider part is @manual (D66 amended).'),
    ('SIMPL-255', 'AC1'): ('@D66', 'Only the Keycloak login part is checked here; the external identity provider part is @manual (D66 amended).'),
    ('SIMPL-22684', 'AC2'): ('@D66', 'Only the Keycloak login part is checked here; the external identity provider part is @manual (D66 amended).'),
}

def split_gwt(text):
    m_when = re.search(r'\b(when|WHEN|When)\b', text)
    m_then = re.search(r'\b(then|THEN|Then)\b', text)
    if m_when and m_then and m_when.start() < m_then.start():
        return text[:m_when.start()].strip(' ,'), text[m_when.start():m_then.start()].strip(' ,'), text[m_then.start():].strip()
    if m_then:
        return text[:m_then.start()].strip(' ,'), 'follows the criterion above', text[m_then.start():].strip()
    return text, 'follows the criterion above', 'the outcome that the criterion above describes'

def esc(s):
    return s.replace('"""', "'''").replace('\\', '/').replace('\u2014', '-').replace('\u2013', '-')

count = 0
os.makedirs(OUT, exist_ok=True)
for key, v in live.items():
    title = v['title']
    if not (title.startswith('[UI]') or title.startswith('[UI][')):
        continue
    items = ac_items(key) or []
    n_all = len(allacs[key])
    aligned = len(items) == n_all
    lines = [f"@ui @{key}", f"Feature: {key} {esc(title)}", "",
             "  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.",
             "  Not run by the API suite (tag @ui).", ""]
    for ac in v['acs']:
        idx = int(ac[2:]) - 1
        if (key, ac) in NOT_BUILT:
            continue
        text = items[idx] if idx < len(items) else f"{key} {ac}: see the story file for the criterion text."
        g, w, t = split_gwt(text)
        user = USER_OVERRIDE.get((key, ac)) or user_for(text + ' ' + title)
        dtags, note = READING.get((key, ac), ('', ''))
        then = esc(t) + (f" Decision reading: {note}" if note else '')
        lines += [f"  @AC_{key}_{ac}" + (f" {dtags}" if dtags else ''),
                  f"  Scenario: {key} {ac} {esc(text[:90]).rstrip()}",
                  f'    Given "{user}" is signed in to the UI',
                  "    And the UI situation is", '      """', f"      {esc(g)}", '      """',
                  "    When the UI user does", '      """', f"      {esc(w)}", '      """',
                  "    Then the UI shows", '      """', f"      {then}", '      """', ""]
        count += 1
        if (key, ac) in MANUAL_D66:
            lines += [f"  @AC_{key}_{ac} @D66 @manual",
                      f"  Scenario: {key} {ac} external identity provider part, tested by hand (D66 amended)",
                      f'    Given "{user}" is signed in to the UI',
                      "    And the UI situation is", '      """', "      An external identity provider is linked to the realm.", '      """',
                      "    When the UI user does", '      """', "      sign in through the external identity provider link", '      """',
                      "    Then the UI shows", '      """', f"      {esc(t)} (external identity provider part only)", '      """', ""]

            count += 1
    if not any(l.lstrip().startswith('Scenario') for l in lines):
        print("no live built criterion, skipped", key)
        continue
    open(os.path.join(OUT, f"ui_{key}.feature"), 'w').write("\n".join(lines))
    if not aligned:
        print("not aligned", key, len(items), n_all)
print("scenarios", count)
