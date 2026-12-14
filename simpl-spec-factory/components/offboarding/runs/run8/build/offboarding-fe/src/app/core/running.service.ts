import { Injectable, inject, signal } from '@angular/core';
import { CanDeactivateFn } from '@angular/router';
import { TextsService } from './texts.service';

/** Knows whether an off-boarding call runs, and holds page leaving while it does (U3, m32). */
@Injectable({ providedIn: 'root' })
export class RunningService {
  private readonly texts = inject(TextsService);
  readonly running = signal(false);

  constructor() {
    window.addEventListener('beforeunload', (event) => this.onBeforeUnload(event));
  }

  onBeforeUnload(event: BeforeUnloadEvent): void {
    if (this.running()) {
      event.preventDefault();
      event.returnValue = '';
    }
  }

  /** True when navigation may go on. */
  confirmLeave(): boolean {
    if (!this.running()) {
      return true;
    }
    return window.confirm(this.texts.t('offb.running.leaveWarning'));
  }
}

export const leaveGuard: CanDeactivateFn<unknown> = () => inject(RunningService).confirmLeave();
