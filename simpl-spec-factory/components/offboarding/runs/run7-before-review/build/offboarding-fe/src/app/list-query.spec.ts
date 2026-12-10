import { pageCount, parsePage, parseStatuses, toApiParams, toQueryParams } from './list-query';

describe('list query', () => {
  it('reads statuses given with commas', () => {
    expect(parseStatuses(['OFFBOARDING,OFFBOARDED'])).toEqual({
      statuses: ['OFFBOARDING', 'OFFBOARDED'],
      dropped: false,
    });
  });
  it('reads statuses given repeated, in the order of the life cycle, without duplicates', () => {
    expect(parseStatuses(['OFFBOARDED', 'ACTIVE', 'ACTIVE'])).toEqual({
      statuses: ['ACTIVE', 'OFFBOARDED'],
      dropped: false,
    });
  });
  it('drops unknown values and says so (U9)', () => {
    expect(parseStatuses(['SUSPENDED'])).toEqual({ statuses: [], dropped: true });
    expect(parseStatuses(['ACTIVE,SUSPENDED', 'active'])).toEqual({ statuses: ['ACTIVE'], dropped: true });
  });
  it('ignores empty values', () => {
    expect(parseStatuses([])).toEqual({ statuses: [], dropped: false });
    expect(parseStatuses([',', ' '])).toEqual({ statuses: [], dropped: false });
  });
  it('counts pages from 1 and falls back to 1', () => {
    expect(parsePage('3')).toBe(3);
    for (const bad of [null, undefined, '0', '-2', 'x', '1.5', '']) {
      expect(parsePage(bad)).toBe(1);
    }
  });
  it('computes the number of pages of 10', () => {
    expect(pageCount(0)).toBe(1);
    expect(pageCount(10)).toBe(1);
    expect(pageCount(11)).toBe(2);
    expect(pageCount(95)).toBe(10);
  });
  it('writes the address with the statuses joined and the page only above 1', () => {
    expect(toQueryParams(['ACTIVE', 'OFFBOARDING'], 1)).toEqual({ statuses: 'ACTIVE,OFFBOARDING', page: null });
    expect(toQueryParams([], 2)).toEqual({ statuses: null, page: '2' });
  });
  it('sends page minus 1, page size 10 and statuses once per value (A32, U24)', () => {
    expect(toApiParams(['ACTIVE', 'OFFBOARDED'], 3)).toEqual({
      page: '2',
      pageSize: '10',
      statuses: ['ACTIVE', 'OFFBOARDED'],
    });
    expect(toApiParams([], 1)).toEqual({ page: '0', pageSize: '10' });
  });
});
