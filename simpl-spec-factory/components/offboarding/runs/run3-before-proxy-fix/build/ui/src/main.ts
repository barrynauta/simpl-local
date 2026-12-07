import { createApp } from 'vue'
import PrimeVue from 'primevue/config'
import App from './App.vue'
import { createAppRouter } from './router'
import { initAuth, type RuntimeConfig } from './auth'
import './style.css'

async function start() {
  const res = await fetch('/config.json')
  const cfg = (await res.json()) as RuntimeConfig
  if (!(await initAuth(cfg))) return
  const app = createApp(App)
  app.use(PrimeVue, { unstyled: true })
  app.use(createAppRouter())
  app.mount('#app')
}

start()
