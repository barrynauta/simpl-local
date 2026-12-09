import { createApp } from 'vue';
import PrimeVue from 'primevue/config';
import App from './App.vue';
import { router } from './router';
import { loadConfig } from './lib/config';
import { initAuth } from './lib/auth';
import './style.css';

async function boot(): Promise<void> {
  await loadConfig();
  await initAuth();
  const app = createApp(App);
  app.use(PrimeVue, {
    unstyled: true,
    pt: {
      dialog: {
        root: 'bg-white rounded-lg shadow-xl max-w-xl w-[92vw] flex flex-col max-h-[90vh]',
        mask: 'fixed inset-0 z-40 flex items-center justify-center bg-black/40',
        header: 'flex items-center justify-between px-5 pt-4 pb-2',
        title: 'text-lg font-semibold',
        headerActions: 'flex items-center',
        pcCloseButton: { root: 'p-1 rounded hover:bg-slate-100' },
        content: 'px-5 py-2 overflow-y-auto',
        footer: 'flex justify-end gap-2 px-5 pb-4 pt-2',
      },
    },
  });
  app.use(router);
  app.mount('#app');
}

boot().catch((e: unknown) => {
  const el = document.getElementById('app');
  if (el)
    el.textContent = 'The onboarding portal could not start: ' + (e instanceof Error ? e.message : String(e));
});
