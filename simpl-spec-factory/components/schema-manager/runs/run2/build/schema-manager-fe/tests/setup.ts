import { afterEach, vi } from 'vitest';
import { setSession } from '../src/auth';
import { setConfig, DEFAULT_CONFIG } from '../src/config';

afterEach(() => {
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
  vi.useRealTimers();
  setSession(undefined);
  setConfig({ ...DEFAULT_CONFIG });
  document.body.innerHTML = '';
});
