import { describe, expect, it } from 'vitest'
import { buildListQuery, listParticipantsUrl, pageCount, parsePage, parseStatuses } from '../src/lib/filter'
import { isValidReason } from '../src/lib/validation'

describe('statuses= in the page address (U9, OFFB-20 AC11)', () => {
  it('reads repeated values', () => {
    expect(parseStatuses(['OFFBOARDING', 'OFFBOARDED'])).toEqual({ statuses: ['OFFBOARDING', 'OFFBOARDED'], dropped: false })
    expect(parseStatuses('ACTIVE')).toEqual({ statuses: ['ACTIVE'], dropped: false })
    expect(parseStatuses(undefined)).toEqual({ statuses: [], dropped: false })
  })
  it('drops unknown values and says so', () => {
    expect(parseStatuses(['SUSPENDED'])).toEqual({ statuses: [], dropped: true })
    expect(parseStatuses(['OFFBOARDED', 'SUSPENDED', null])).toEqual({ statuses: ['OFFBOARDED'], dropped: true })
  })
  it('accepts lower case, comma lists and removes duplicates', () => {
    expect(parseStatuses(['offboarded', 'ACTIVE,OFFBOARDED'])).toEqual({ statuses: ['OFFBOARDED', 'ACTIVE'], dropped: false })
  })
  it('reads the page counted from 1', () => {
    expect(parsePage('2')).toBe(2)
    expect(parsePage('0')).toBe(1)
    expect(parsePage('x')).toBe(1)
    expect(parsePage(undefined)).toBe(1)
    expect(parsePage(['3'])).toBe(3)
  })
  it('builds the address and the call (page from 0, pageSize 10, statuses repeated)', () => {
    expect(buildListQuery(['OFFBOARDING', 'OFFBOARDED'], 2)).toEqual({ statuses: ['OFFBOARDING', 'OFFBOARDED'], page: '2' })
    expect(buildListQuery([], 1)).toEqual({})
    expect(listParticipantsUrl('/tier1/v2', ['OFFBOARDING', 'OFFBOARDED'], 2)).toBe(
      '/tier1/v2/participants?page=1&pageSize=10&statuses=OFFBOARDING&statuses=OFFBOARDED',
    )
    expect(pageCount(0)).toBe(1)
    expect(pageCount(21)).toBe(3)
  })
})

describe('reason rule (OFFB-18 AC9, OFFB-27 AC2)', () => {
  it('needs 20 to 2000 characters, not only spaces', () => {
    expect(isValidReason('')).toBe(false)
    expect(isValidReason('too short reason')).toBe(false)
    expect(isValidReason(' '.repeat(30))).toBe(false)
    expect(isValidReason('a'.repeat(19))).toBe(false)
    expect(isValidReason('a'.repeat(20))).toBe(true)
    expect(isValidReason('a'.repeat(2000))).toBe(true)
    expect(isValidReason('a'.repeat(2001))).toBe(false)
    expect(isValidReason(undefined)).toBe(false)
  })
})
