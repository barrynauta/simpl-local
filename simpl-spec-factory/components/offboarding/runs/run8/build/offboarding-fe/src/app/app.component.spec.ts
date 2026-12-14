import { TestBed } from '@angular/core/testing';
import { AppComponent } from './app.component';
import { FakeAuth, testProviders } from './testing/test-support';
import { appConfig } from './app.config';
import { DEFAULT_CONFIG } from './core/config';
import { APP_ROUTES } from './app.routes';

describe('AppComponent', () => {
  it('shows the title and the user with role', () => {
    TestBed.configureTestingModule({ providers: testProviders(new FakeAuth()) });
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Identity Provider');
    expect(text).toContain('operator1 (IATTR_M)');
  });

  it('builds the application configuration and routes', () => {
    expect(typeof appConfig).toBe('function');
    expect(DEFAULT_CONFIG.realm).toBe('simpl');
    expect(APP_ROUTES[0].redirectTo).toBe('identity-provider/participants');
  });
});
