import type { App } from 'vue';
import { createPinia } from 'pinia';
import PrimeVue from 'primevue/config';
import Aura from '@primeuix/themes/aura';
import { i18n } from './i18n';

/** Plugins shared by the application and the component tests. */
export function installPlugins(app: App): void {
  app.use(createPinia());
  app.use(i18n);
  app.use(PrimeVue, { theme: { preset: Aura, options: { darkModeSelector: false } } });
}
