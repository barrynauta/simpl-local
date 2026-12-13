import { createApp } from 'vue'
import { createPinia } from 'pinia'
import PrimeVue from 'primevue/config'
import ToastService from 'primevue/toastservice'
import App from './App.vue'
import { createAppRouter } from './router'
import { i18n } from './i18n'
import { KeycloakAuthProvider, authProvider, loadSettings, setAuthProvider } from './auth/auth'
import { useSessionStore } from './stores/session'
import './style.css'

async function start(): Promise<void> {
  setAuthProvider(new KeycloakAuthProvider(await loadSettings()))
  const auth = authProvider()
  const authenticated = await auth.init()
  if (!authenticated) {
    await auth.login()
    return
  }
  const app = createApp(App)
  app.use(createPinia())
  app.use(PrimeVue, { unstyled: true })
  app.use(ToastService)
  app.use(i18n)
  app.use(createAppRouter())
  useSessionStore().refresh()
  app.mount('#app')
}

void start()
