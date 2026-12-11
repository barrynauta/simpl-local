import { HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { button, configure, settle } from '../testing/helpers';
import { App } from './app';
import { appConfig } from './app.config';
import { routes } from './app.routes';
import { AuthService } from './core/auth.service';
import { TEST_CONFIG } from '../testing/helpers';
import { StartPageComponent } from './public/start-page.component';
import { ModalComponent } from './shared/modal.component';
import { PagerComponent } from './shared/pager.component';

async function boot(url: string, roles: string[], realm: 'applicant' | 'management' = 'management') {
  const { http, auth } = configure({ routes, auth: { roles, realm } });
  const f = TestBed.createComponent(App);
  const router = TestBed.inject(Router);
  await router.navigateByUrl(url);
  await settle(f);
  return { f, el: f.nativeElement as HTMLElement, http: http as HttpTestingController, router, auth };
}

describe('App shell and routes', () => {
  it('shows Access denied to a user with neither NOTARY nor T2IAA_M (REG-010)', async () => {
    const { el, router, http } = await boot('/onboarding/administration', []);
    expect(el.textContent).toContain('Access denied');
    expect(router.url).toBe('/onboarding/administration');
    http.expectNone(() => true);
  });

  it('shows Access denied, without redirect or table, to a T2IAA_M-only user on request pages (REG-017)', async () => {
    const { el, router } = await boot('/onboarding/administration/onboarding-requests/abc', ['T2IAA_M']);
    expect(el.textContent).toContain('Access denied');
    expect(router.url).toBe('/onboarding/administration/onboarding-requests/abc');
    expect(el.querySelector('table')).toBeNull();
    expect(el.textContent).toContain('Onboarding procedure templates');
  });

  it('shows Access denied to a NOTARY-only user on the template pages', async () => {
    const { el } = await boot('/onboarding/administration/management/onboarding-procedures', ['NOTARY']);
    expect(el.textContent).toContain('Access denied');
  });

  it('opens the NOTARY list for a NOTARY', async () => {
    const { el, http } = await boot('/onboarding/administration', ['NOTARY']);
    expect(el.querySelector('h1')?.textContent).toContain('Onboarding requests');
    http.match(() => true).forEach((r) => r.flush({ content: [] }));
  });

  it('redirects the legacy applicant URLs and shows Not found for unknown pages', async () => {
    const a = await boot('/onboarding/application/request', [], 'applicant');
    expect(a.router.url).toBe('/onboarding/application/create-onboarding-request');
    a.http.match(() => true).forEach((r) => r.flush([]));
    TestBed.resetTestingModule();
    const b = await boot('/does-not-exist', [], 'applicant');
    expect(b.el.textContent?.toLowerCase()).toContain('not found');
  });

  it('logs out from the header', async () => {
    const { el, auth, http } = await boot('/onboarding/application/onboarding-requests', [], 'applicant');
    http.match(() => true).forEach((r) => r.flush({ content: [] }));
    expect(el.querySelector('[data-testid="current-user"]')?.textContent).toContain('tester');
    button(el, 'Log out')!.click();
    expect(auth.logout).toHaveBeenCalled();
  });
});

describe('StartPageComponent', () => {
  it('starts the applicant login towards the request list', async () => {
    const { auth } = configure();
    const f = TestBed.createComponent(StartPageComponent);
    f.detectChanges();
    const el = f.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Public Dataspace Onboarding Site');
    button(el, 'Access the onboarding portal')!.click();
    expect(auth.login).toHaveBeenCalledWith('applicant', expect.stringContaining('/onboarding/application/onboarding-requests'));
  });
});

describe('appConfig', () => {
  it('provides the config and the auth service', () => {
    const auth = new AuthService(TEST_CONFIG, () => ({}) as never);
    const cfg = appConfig(TEST_CONFIG, auth);
    expect(cfg.providers.length).toBeGreaterThan(3);
  });
});

describe('ModalComponent and PagerComponent', () => {
  it('closes the modal on Escape and on the backdrop', async () => {
    configure();
    const f = TestBed.createComponent(ModalComponent);
    f.componentRef.setInput('open', true);
    f.componentRef.setInput('heading', 'Title');
    const closed: number[] = [];
    f.componentInstance.closed.subscribe(() => closed.push(1));
    f.detectChanges();
    const el = f.nativeElement as HTMLElement;
    const dialog = el.querySelector('[role="dialog"]') as HTMLElement;
    expect(dialog.getAttribute('aria-modal')).toBe('true');
    expect(el.querySelector(`#${dialog.getAttribute('aria-labelledby')}`)?.textContent).toBe('Title');
    dialog.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    (el.querySelector('.app-modal__backdrop') as HTMLElement).click();
    expect(closed.length).toBeGreaterThanOrEqual(1);
  });

  it('pages', async () => {
    configure();
    const f = TestBed.createComponent(PagerComponent);
    f.componentRef.setInput('page', 0);
    f.componentRef.setInput('size', 10);
    f.componentRef.setInput('total', 35);
    const pages: number[] = [];
    const sizes: number[] = [];
    f.componentInstance.pageChange.subscribe((p) => pages.push(p));
    f.componentInstance.sizeChange.subscribe((s) => sizes.push(s));
    f.detectChanges();
    const el = f.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Page 1 of 4');
    button(el, 'Next page')!.click();
    const sel = el.querySelector('select') as HTMLSelectElement;
    sel.value = sel.options[2].value;
    sel.dispatchEvent(new Event('change'));
    expect(pages).toEqual([1]);
    expect(sizes.length).toBe(1);
  });
});
