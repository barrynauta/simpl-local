import {
  containsRule,
  datePart,
  docErrors,
  docFromApi,
  docToApi,
  eidasMimeId,
  linkedDocumentIds,
  newEidasDoc,
  newRule,
  newUploadDoc,
  ruleErrors,
  ruleFromApi,
  ruleToApi,
  ruleTreeValid,
  toDateTime,
} from './template-model';

describe('template model', () => {
  it('maps documents both ways', () => {
    const d = docFromApi({ id: 'd1', name: 'N', description: 'D', mandatory: true, mimeType: { id: 'm1' }, type: 'EIDAS' });
    expect(d).toMatchObject({ id: 'd1', type: 'EIDAS', mimeTypeId: 'm1' });
    expect(docToApi(d)).toEqual({ id: 'd1', name: 'N', description: 'D', mandatory: true, mimeType: { id: 'm1' }, type: 'EIDAS' });
    const n = docFromApi({});
    expect(n.type).toBe('UPLOAD');
    expect(docToApi(n).id).toBeUndefined();
  });

  it('prefills the eIDAS document (SIMPL-20516)', () => {
    const mimes = [{ id: 'a', value: 'application/pdf' }, { id: 'b', value: 'application/json' }];
    expect(newEidasDoc(mimes)).toMatchObject({
      name: 'eIDAS Document',
      description: 'eIDAS Document. Upload your eID identity',
      mandatory: false,
      type: 'EIDAS',
      mimeTypeId: 'b',
    });
    expect(eidasMimeId([{ id: 'a', value: 'application/pdf' }])).toBe('a');
    expect(eidasMimeId([])).toBe('');
  });

  it('requires a document name (REG-005)', () => {
    const d = newUploadDoc();
    expect(docErrors(d)).toContain('Document Name is mandatory');
    d.name = 'x'.repeat(300);
    expect(docErrors(d)).toContain('Document Name must be at most 255 characters');
    d.name = 'Ok';
    d.description = 'Desc';
    d.mimeTypeId = 'm';
    expect(docErrors(d)).toEqual([]);
  });

  it('maps rules both ways, with composite children and eIDAS fields', () => {
    const api = {
      id: 'r1',
      ruleType: 'COMPOSITE',
      name: 'C',
      description: 'Composite',
      validSince: '2026-01-01T00:00:00Z',
      strategy: 'AT_LEAST_ONE',
      rules: [
        { id: 'r2', ruleType: 'EIDAS', name: 'E', description: 'E', validSince: '2026-01-01', documentTemplate: { id: 'd1' },
          eidasPersonType: 'LEGAL_PERSON', eidasAttribute: { id: 'a1' }, eidasAttributeCondition: 'CONTAINS', eidasAttributeValue: 'x' },
        { ruleType: 'DOCUMENT_CONTENT_CHECK', name: 'K', description: 'K', validSince: '2026-01-01', validTo: '2027-01-01',
          documentTemplate: { id: 'd2' }, validationUri: 'http://v' },
      ],
    };
    const r = ruleFromApi(api);
    expect(r.rules).toHaveLength(2);
    expect(ruleTreeValid(r)).toBe(true);
    const back = ruleToApi(r);
    expect(back).toMatchObject({ id: 'r1', ruleType: 'COMPOSITE', strategy: 'AT_LEAST_ONE', validSince: '2026-01-01T00:00:00Z' });
    expect(back.rules?.[0]).toMatchObject({ eidasAttribute: { id: 'a1' }, eidasAttributeValue: 'x', documentTemplate: { id: 'd1' } });
    expect(back.rules?.[1]).toMatchObject({ validationUri: 'http://v', validTo: '2027-01-01T00:00:00Z' });
    expect(linkedDocumentIds([r])).toEqual(new Set(['d1', 'd2']));
  });

  it('validates rules', () => {
    const r = newRule('EIDAS', [{ key: 'k', id: 'e1', name: 'e', description: '', mandatory: false, mimeTypeId: '', type: 'EIDAS' }]);
    expect(r.documentTemplateId).toBe('e1');
    r.eidasAttributeCondition = 'CONTAINS';
    const errs = ruleErrors(r);
    expect(errs).toContain('Rule Name is mandatory');
    expect(errs).toContain('eIDAS Attribute is mandatory');
    expect(errs).toContain('Value is mandatory when the condition is CONTAINS');
    const c = newRule('COMPOSITE', []);
    c.name = 'n';
    c.description = 'd'.repeat(600);
    c.validSince = '2026-02-01';
    c.validTo = '2026-01-01';
    expect(ruleErrors(c)).toEqual([
      'Rule Description must be at most 500 characters',
      'Valid To must not be before Valid From',
      'A composite rule needs at least two child rules',
    ]);
    c.rules.push(newRule('DOCUMENT_PRESENCE_CHECK', []));
    expect(ruleErrors(c)).toContain('A composite rule needs at least two child rules');
    c.rules.push(newRule('DOCUMENT_PRESENCE_CHECK', []));
    expect(ruleErrors(c)).not.toContain('A composite rule needs at least two child rules');
    expect(containsRule(c, c.rules[1].key)).toBe(true);
    expect(containsRule(c.rules[0], c.rules[1].key)).toBe(false);
    const k = newRule('DOCUMENT_CONTENT_CHECK', []);
    k.name = 'x'.repeat(256);
    k.validSince = '';
    expect(ruleErrors(k)).toEqual(
      expect.arrayContaining(['Rule Name must be at most 255 characters', 'Valid From is mandatory', 'Document is mandatory', 'Validation URI is mandatory']),
    );
  });

  it('converts dates', () => {
    expect(datePart('2026-05-06T10:00:00Z')).toBe('2026-05-06');
    expect(datePart(undefined)).toBe('');
    expect(toDateTime('')).toBeUndefined();
  });
});
