import { createApp } from 'vue'
import PrimeVue from 'primevue/config'
import './style.css'
import App from './App.vue'
import { initAuth } from './auth'
import { router } from './router'

initAuth()
  .then(() => {
    // drop the OIDC callback parameters from the address bar
    if (window.location.hash.includes('state='))
      window.history.replaceState(null, '', window.location.pathname + window.location.search)
    createApp(App).use(PrimeVue, { unstyled: true }).use(router).mount('#app')
  })
  .catch(() => {
    const el = document.getElementById('app')
    if (el) el.textContent = 'The login service is not available. Try again later.'
  })
