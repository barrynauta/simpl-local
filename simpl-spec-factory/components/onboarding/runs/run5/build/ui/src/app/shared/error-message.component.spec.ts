import { TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { ErrorMessageComponent } from './error-message.component';
import { parseProblem } from '../core/problem';

describe('ErrorMessageComponent', () => {
  it('shows nothing without a problem', async () => {
    const fixture = TestBed.createComponent(ErrorMessageComponent);
    await fixture.whenStable();
    expect((fixture.nativeElement as HTMLElement).querySelector('[role="alert"]')).toBeNull();
  });

  it('shows the decided message in an alert', async () => {
    const fixture = TestBed.createComponent(ErrorMessageComponent);
    fixture.componentRef.setInput('problem', parseProblem(new HttpErrorResponse({ status: 409, error: { type: 'urn:x:conflict', detail: 'Already exists' } })));
    await fixture.whenStable();
    const alert = (fixture.nativeElement as HTMLElement).querySelector('[role="alert"]');
    expect(alert?.textContent).toContain('Already exists');
  });
});
