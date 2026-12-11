import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { DEFAULT_ERROR_TEXTS, toUiError } from '../core/problem';
import { ErrorAlertComponent, MessageComponent } from './error-alert.component';

const TYPES: [string, number][] = [
  ['badRequest', 400],
  ['unauthorized', 401],
  ['forbidden', 403],
  ['notFound', 404],
  ['conflict', 409],
  ['payloadTooLarge', 413],
  ['unprocessableEntity', 422],
  ['mimeTypeNotSupported', 415],
  ['internalServerError', 500],
  ['serviceUnavailable', 503],
  ['gatewayTimeout', 504],
];

const BUSINESS_MESSAGES = [
  'Missing mandatory documents',
  'Operation not permitted',
  'Only users authenticated via eIDAS can upload this document',
  'This operation is allowed only on a document of type eIDAS',
  'eIDAS attributes are available only on documents of type eIDAS',
  'eIDAS Login feature disabled',
  'There can be only one document template of type eIDAS for each onboarding template',
  'The document template cannot be deleted because it is linked to validation rules',
  'Validation rule executions in FAULT status not found',
  'It is not possible to create multiple onboarding requests with the same organisation name',
  'The rule type cannot be modified',
  'Mime type not supported',
];

function render(err: unknown, prefix = '') {
  const f = TestBed.createComponent(ErrorAlertComponent);
  f.componentRef.setInput('error', toUiError(err));
  f.componentRef.setInput('prefix', prefix);
  f.detectChanges();
  return f.nativeElement as HTMLElement;
}

function httpError(status: number, body: unknown) {
  return new HttpErrorResponse({ status, error: body });
}

describe('ErrorAlertComponent', () => {
  for (const [type, status] of TYPES) {
    it(`shows the detail of a ${type} problem`, () => {
      const el = render(httpError(status, { type: `urn:problem-type:simpl:${type}`, title: 'T', detail: `Detail of ${type}` }));
      const alert = el.querySelector('[role="alert"]') as HTMLElement;
      expect(alert.getAttribute('data-problem-type')).toBe(type);
      expect(alert.textContent).toContain(`Detail of ${type}`);
    });

    it(`shows the default text of a ${type} problem without detail or title`, () => {
      const el = render(httpError(status, { type: `urn:problem-type:simpl:${type}` }));
      expect(el.textContent).toContain(DEFAULT_ERROR_TEXTS[type]);
    });
  }

  for (const [status, key] of [
    [405, 'methodNotAllowed'],
    [406, 'notAcceptable'],
    [415, 'unsupportedMediaType'],
  ] as [number, string][]) {
    it(`shows the default text of about:blank ${status}`, () => {
      const el = render(httpError(status, { type: 'about:blank' }));
      expect(el.textContent).toContain(DEFAULT_ERROR_TEXTS[key]);
    });
  }

  for (const msg of BUSINESS_MESSAGES) {
    it(`shows the business message "${msg}"`, () => {
      const el = render(httpError(422, { type: 'urn:problem-type:simpl:unprocessableEntity', detail: msg }));
      expect(el.textContent).toContain(msg);
    });
  }

  it('shows the title when there is no detail', () => {
    expect(render(httpError(400, { type: 'urn:problem-type:simpl:badRequest', title: 'Bad title' })).textContent).toContain(
      'Bad title',
    );
  });

  it('shows the gateway 401 and 403 texts for plain bodies', () => {
    expect(render(httpError(401, 'Unauthorized')).textContent).toContain(DEFAULT_ERROR_TEXTS['unauthorized']);
    expect(render(httpError(403, '<html>Forbidden</html>')).textContent).toContain(DEFAULT_ERROR_TEXTS['forbidden']);
  });

  it('shows network errors, timeouts, the prefix and the trace id', () => {
    expect(render(httpError(0, null)).textContent).toContain(DEFAULT_ERROR_TEXTS['network']);
    expect(render({ name: 'TimeoutError' }).textContent).toContain(DEFAULT_ERROR_TEXTS['timeout']);
    const el = render(httpError(500, { type: 'urn:problem-type:simpl:internalServerError', traceId: 't-1' }), 'Prefix text');
    expect(el.textContent).toContain('Prefix text');
    expect(el.textContent).toContain('Reference: t-1');
  });

  it('renders nothing without an error', () => {
    const f = TestBed.createComponent(ErrorAlertComponent);
    f.detectChanges();
    expect((f.nativeElement as HTMLElement).querySelector('[role="alert"]')).toBeNull();
  });
});

describe('MessageComponent', () => {
  it('renders a status message', () => {
    const f = TestBed.createComponent(MessageComponent);
    f.componentRef.setInput('text', 'Saved');
    f.componentRef.setInput('kind', 'info');
    f.detectChanges();
    const s = (f.nativeElement as HTMLElement).querySelector('[role="status"]') as HTMLElement;
    expect(s.textContent).toContain('Saved');
    expect(s.classList.contains('app-alert--info')).toBe(true);
  });
});
