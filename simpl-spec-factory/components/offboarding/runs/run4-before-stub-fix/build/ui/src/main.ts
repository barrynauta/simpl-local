import { createApp } from 'vue'
import PrimeVue from 'primevue/config'
import App from './App.vue'
import { makeRouter } from './router'
import { loadConfig } from './config'
import { initAuth } from './auth'
import { app, setAuth } from './state'
import './style.css'

async function boot() {
  const cfg = await loadConfig()
  setAuth(await initAuth(cfg))
  window.addEventListener('beforeunload', (e) => {
    if (app.running) {
      e.preventDefault()
      e.returnValue = ''
    }
  })
  createApp(App).use(PrimeVue, { unstyled: true }).use(makeRouter()).mount('#app')
}

void boot()
