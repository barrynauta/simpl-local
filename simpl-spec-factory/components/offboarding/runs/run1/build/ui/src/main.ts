import { createApp } from 'vue'
import { createRouter, createWebHistory } from 'vue-router'
import PrimeVue from 'primevue/config'
import App from './App.vue'
import ParticipantList from './views/ParticipantList.vue'
import ParticipantDetail from './views/ParticipantDetail.vue'
import LoginCallback from './views/LoginCallback.vue'
import { loadConfig, loadUser, login } from './auth'
import { mayLeave } from './guard'
import './style.css'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/identity-provider/participants' },
    { path: '/callback', component: LoginCallback },
    { path: '/identity-provider/participants', component: ParticipantList },
    { path: '/identity-provider/participants/:participantId', component: ParticipantDetail, props: true },
    { path: '/:rest(.*)*', redirect: '/identity-provider/participants' },
  ],
})

router.beforeEach(async (to) => {
  if (!mayLeave()) return false
  if (to.path === '/callback') return true
  if (!(await loadUser())) {
    await login(to.fullPath)
    return false
  }
  return true
})

await loadConfig()
createApp(App).use(PrimeVue, { unstyled: true }).use(router).mount('#app')
