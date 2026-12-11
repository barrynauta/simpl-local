import { createApp } from 'vue'
import PrimeVue from 'primevue/config'
import App from './App.vue'
import { makeRouter } from './router'
import { loadConfig } from './lib/config'
import { startKeycloak } from './lib/auth'
import './style.css'

async function boot() {
  const cfg = await loadConfig()
  try {
    await startKeycloak(cfg)
  } catch (error) {
    console.error('login failed', error)
  }
  const app = createApp(App)
  app.use(PrimeVue, { unstyled: true })
  app.use(makeRouter())
  app.mount('#app')
}

void boot()
