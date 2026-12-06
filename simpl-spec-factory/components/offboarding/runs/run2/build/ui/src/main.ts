import { createApp } from 'vue'
import PrimeVue from 'primevue/config'
import App from './App.vue'
import { router } from './router'
import { loadTexts } from './lib/texts'
import { login, type Config } from './lib/auth'
import './style.css'

async function start() {
  const config = (await (await fetch('/config.json', { cache: 'no-store' })).json()) as Config
  await loadTexts()
  await login(config)
  createApp(App).use(router).use(PrimeVue, { unstyled: true }).mount('#app')
}

void start()
