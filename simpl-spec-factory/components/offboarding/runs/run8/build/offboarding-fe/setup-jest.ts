import { setupZoneTestEnv } from 'jest-preset-angular/setup-env/zone';
import { toHaveNoViolations } from 'jest-axe';

setupZoneTestEnv();
expect.extend(toHaveNoViolations);

// jsdom has no canvas; axe only uses it for icon ligature checks.
Object.defineProperty(HTMLCanvasElement.prototype, 'getContext', { value: () => null });
