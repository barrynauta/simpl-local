import { Injectable, inject, signal } from '@angular/core';
import { CanDeactivateFn } from '@angular/router';
import { t } from './texts';

/** True while an off-boarding call runs (D1.3): leaving the page is held (U3, m32). */
@Injectable({ providedIn: 'root' })
export class RunningState {
  readonly running = signal(false);

  private readonly beforeUnload = (event: BeforeUnloadEvent): void => {
    event.preventDefault();
    event.returnValue = '';
  };

  set(running: boolean): void {
    if (running === this.running()) {
      return;
    }
    this.running.set(running);
    if (running) {
      window.addEventListener('beforeunload', this.beforeUnload);
    } else {
      window.removeEventListener('beforeunload', this.beforeUnload);
    }
  }
}

/** Router guard: in-app navigation does not fire beforeunload, so it asks with offb.running.leaveWarning. */
export const runningGuard: CanDeactivateFn<unknown> = () => {
  return inject(RunningState).running() ? window.confirm(t('offb.running.leaveWarning')) : true;
};
