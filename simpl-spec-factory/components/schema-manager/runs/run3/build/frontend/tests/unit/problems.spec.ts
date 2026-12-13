import { describe, expect, it } from 'vitest'
import { parseProblemType, problemKind, problemMessage } from '@/api/problems'
import { i18n } from '@/i18n'

const t = (key: string, values?: Record<string, unknown>) => i18n.global.t(key, values ?? {})

describe('parseProblemType', () => {
  it('splits a problem type URN on colons', () => {
    expect(parseProblemType('urn:problem-type:simpl:badRequest')).toEqual({
      namespace: 'simpl',
      name: 'badRequest',
    })
    expect(parseProblemType('urn:problem-type:iana:notFound')).toEqual({
      namespace: 'iana',
      name: 'notFound',
    })
  })

  it('rejects other forms', () => {
    expect(parseProblemType(undefined)).toBeNull()
    expect(parseProblemType('about:blank')).toBeNull()
    expect(parseProblemType('urn:problem-type:simpl')).toBeNull()
    expect(parseProblemType('urn:problem-type:simpl:a:b')).toBeNull()
    expect(parseProblemType('urn:problem-type::x')).toBeNull()
  })
})

describe('problemKind', () => {
  it('reads the kind from the type, then the status', () => {
    expect(problemKind({ type: 'urn:problem-type:simpl:conflict' })).toBe('conflict')
    expect(problemKind({ type: 'urn:problem-type:iana:notFound' })).toBe('ianaNotFound')
    expect(problemKind({ type: 'https://www.iana.org/assignments/http-problem-types#not-found' })).toBe(
      'ianaNotFound',
    )
    expect(problemKind({ type: 'urn:problem-type:simpl:somethingElse' })).toBe('unknown')
    expect(problemKind({ type: 'urn:problem-type:other:notFound' })).toBe('unknown')
    expect(problemKind({}, 503)).toBe('serviceUnavailable')
    expect(problemKind({ status: 413 })).toBe('payloadTooLarge')
    expect(problemKind({}, 418)).toBe('unknown')
    expect(problemKind({})).toBe('unknown')
  })
})

describe('problemMessage contexts', () => {
  it('uses the fixed list text whatever the problem (D32)', () => {
    const message = problemMessage(
      { type: 'urn:problem-type:simpl:serviceUnavailable', detail: 'x' },
      'list',
      t,
    )
    expect(message.title).toBe('Could not load schemas. Please try again later.')
    expect(message.lines).toEqual([])
  })

  it('uses Download Error with the detail for downloads (D35)', () => {
    const message = problemMessage({ type: 'urn:problem-type:iana:notFound', detail: 'gone' }, 'download', t)
    expect(message).toMatchObject({ title: 'Download Error', lines: ['gone'] })
  })

  it('uses the versions text for the versions list', () => {
    expect(problemMessage({ status: 404, detail: 'd' }, 'versions', t, 404).title).toBe(
      'Could not load schema versions. Please try again later.',
    )
  })

  it('keeps the unauthorized kind in every context', () => {
    for (const context of ['list', 'versions', 'download'] as const) {
      expect(problemMessage({ type: 'urn:problem-type:simpl:unauthorized' }, context, t).kind).toBe(
        'unauthorized',
      )
    }
  })

  it('maps the SEARCH conflict on a new version', () => {
    const message = problemMessage(
      {
        type: 'urn:problem-type:simpl:conflict',
        detail: 'There exists already another published search schema.',
      },
      'newVersion',
      t,
    )
    expect(message.title).toBe('There exists already a published federated search schema definition')
  })

  it('shows other conflicts with their detail', () => {
    const message = problemMessage(
      { type: 'urn:problem-type:simpl:conflict', detail: 'Schema is already in status REVOKED' },
      'revoke',
      t,
    )
    expect(message).toMatchObject({ title: 'Conflict', lines: ['Schema is already in status REVOKED'] })
  })

  it('falls back to a generic text for unknown problems', () => {
    expect(problemMessage({ type: 'urn:problem-type:x:y' }, 'revoke', t).title).toBe('Something went wrong.')
  })

  it('uses a default title for a bad request without title', () => {
    expect(problemMessage({ type: 'urn:problem-type:simpl:badRequest' }, 'newVersion', t).title).toBe(
      'Bad Request',
    )
  })
})
