import { Injectable, signal } from '@angular/core';

/** True while the off-boarding call runs: navigation and unloading ask first (U3, P4). */
@Injectable({ providedIn: 'root' })
export class RunningService {
  readonly running = signal(false);

  constructor() {
    window.addEventListener('beforeunload', (ev) => {
      if (this.running()) {
        ev.preventDefault();
        ev.returnValue = '';
      }
    });
  }
}
