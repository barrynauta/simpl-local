import { formatDate, formatDateTime } from './format';
import { hasText, t } from './texts';

describe('texts and formats', () => {
  it('fills placeholders', () => {
    expect(t('offb.confirm.title', { organization: 'Acme' })).toBe('Off-board Acme?');
    expect(t('participants.pager.status', { page: 2, pageCount: 5 })).toBe('Page 2 of 5');
  });
  it('keeps a placeholder that has no value and returns an unknown key as it is', () => {
    expect(t('offb.confirm.title')).toBe('Off-board {organization}?');
    expect(t('nope.key')).toBe('nope.key');
    expect(hasText('nope.key')).toBe(false);
    expect(hasText('offb.result.close')).toBe(true);
  });
  it('formats dates and survives bad input', () => {
    expect(formatDateTime('2026-12-01T09:00:00Z')).toMatch(/2026/);
    expect(formatDate('2026-12-01T09:00:00Z')).toMatch(/Dec 2026/);
    expect(formatDateTime(undefined)).toBe('');
    expect(formatDate(null)).toBe('');
    expect(formatDateTime('garbage')).toBe('garbage');
    expect(formatDate('garbage')).toBe('garbage');
  });
});
