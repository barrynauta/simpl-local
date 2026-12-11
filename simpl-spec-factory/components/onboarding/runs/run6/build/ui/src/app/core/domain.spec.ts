import {
  allMandatoryDocumentsUploaded,
  base64ToBlob,
  documentDescription,
  documentHasContent,
  documentMime,
  documentName,
  expirationDate,
  fileToBase64,
  fileToText,
  hasFaultExecution,
  hasMissingRequestedDocuments,
  isEidasDocument,
  isMandatory,
  isRequestedDocument,
  participantTypeLabel,
  saveBlob,
  statusLabel,
  statusValue,
} from './domain';

describe('domain helpers', () => {
  it('labels statuses and participant types', () => {
    expect(statusLabel({ value: 'IN_REVIEW', label: 'IN REVIEW' })).toBe('IN REVIEW');
    expect(statusLabel({ value: 'IN_PROGRESS' })).toBe('IN PROGRESS');
    expect(statusLabel({ value: 'OTHER' })).toBe('OTHER');
    expect(statusLabel(null)).toBe('');
    expect(statusValue(null)).toBe('');
    expect(participantTypeLabel({ value: 'DATA_PROVIDER' })).toBe('Data Provider');
    expect(participantTypeLabel({ value: 'X' })).toBe('X');
    expect(participantTypeLabel(null)).toBe('');
  });

  it('reads documents', () => {
    const tpl = { documentTemplate: { id: 't', name: 'N', description: 'D', mandatory: true, mimeType: { value: 'a/b' }, type: 'EIDAS' } };
    expect(documentName(tpl)).toBe('N');
    expect(documentDescription(tpl)).toBe('D');
    expect(documentMime(tpl)).toBe('a/b');
    expect(isMandatory(tpl)).toBe(true);
    expect(isEidasDocument(tpl)).toBe(true);
    expect(isRequestedDocument(tpl)).toBe(false);
    const extra = { description: 'Extra', mimeType: { value: 'x/y' } };
    expect(isRequestedDocument(extra)).toBe(true);
    expect(documentName(extra)).toBe('Extra');
    expect(documentName({})).toBe('Additional document');
    expect(documentName({ documentTemplate: { id: 't' } })).toBe('Document');
    expect(documentHasContent({ filesize: 3 })).toBe(true);
    expect(documentHasContent({ hasContent: false, filesize: 3 })).toBe(false);
  });

  it('detects missing requested documents (D75), mandatory uploads and FAULT executions', () => {
    const r = {
      documents: [
        { mandatory: true, hasContent: false, ruleExecutions: [{ status: 'FAULT' }] },
        { documentTemplate: { id: 't', mandatory: true }, hasContent: true },
      ],
    };
    expect(hasMissingRequestedDocuments(r)).toBe(true);
    expect(allMandatoryDocumentsUploaded(r)).toBe(false);
    expect(hasFaultExecution(r)).toBe(true);
    expect(hasFaultExecution({ documents: [] })).toBe(false);
    expect(hasFaultExecution(null)).toBe(false);
  });

  it('computes the expiration date only for IN_PROGRESS', () => {
    const base = { status: { value: 'IN_PROGRESS' }, lastStatusUpdateTimestamp: '2026-01-01T00:00:00Z', expirationTimeframe: 2 };
    expect(expirationDate({ ...base, expirationTimeframeTimeUnit: 'DAY' })?.toISOString()).toBe('2026-01-03T00:00:00.000Z');
    expect(expirationDate({ ...base, expirationTimeframeTimeUnit: 'HOUR' })?.toISOString()).toBe('2026-01-01T02:00:00.000Z');
    expect(expirationDate({ ...base, expirationTimeframeTimeUnit: 'YEAR' })).not.toBeNull();
    expect(expirationDate({ ...base, status: { value: 'IN_REVIEW' }, expirationTimeframeTimeUnit: 'DAY' })).toBeNull();
    expect(expirationDate({ ...base, expirationTimeframeTimeUnit: 'WEEK' })).toBeNull();
    expect(expirationDate({ ...base, lastStatusUpdateTimestamp: 'bad', expirationTimeframeTimeUnit: 'DAY' })).toBeNull();
    expect(expirationDate(null)).toBeNull();
  });

  it('converts files', async () => {
    const blob = new Blob(['hello'], { type: 'text/plain' });
    const b64 = await fileToBase64(blob);
    expect(b64).toBe(btoa('hello'));
    expect(await fileToText(blob)).toBe('hello');
    const back = base64ToBlob(b64, '');
    expect(back.type).toBe('application/octet-stream');
    expect(back.size).toBe(5);
  });

  it('saves a blob through an anchor', () => {
    const create = vi.fn(() => 'blob:x');
    const revoke = vi.fn();
    Object.assign(URL, { createObjectURL: create, revokeObjectURL: revoke });
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => undefined);
    saveBlob(new Blob(['x']), 'f.txt');
    expect(create).toHaveBeenCalled();
    expect(click).toHaveBeenCalled();
    click.mockRestore();
  });
});
