import { createApp } from 'vue'
import PrimeVue from 'primevue/config'
import './style.css'
import App from './App.vue'
import { router } from './router'
import { initAuth } from './auth'

// PrimeVue in unstyled mode; the look comes from Tailwind classes passed through (catalogue ui-components).
const pt = {
  dialog: {
    root: { class: 'bg-white rounded-lg shadow-xl w-full max-w-lg border border-slate-200' },
    header: { class: 'flex items-center justify-between px-4 pt-4 font-semibold text-lg' },
    content: { class: 'px-4 py-3' },
    footer: { class: 'flex justify-end gap-2 px-4 pb-4' },
    mask: { class: 'fixed inset-0 bg-black/40 flex items-center justify-center z-50' },
    pcCloseButton: { root: { class: 'btn' } },
  },
}

initAuth().then(() => {
  createApp(App).use(PrimeVue, { unstyled: true, pt }).use(router).mount('#app')
})
