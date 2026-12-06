import { createRouter, createWebHistory } from 'vue-router'
import type { RouterHistory } from 'vue-router'
import ListView from './views/ListView.vue'
import DetailView from './views/DetailView.vue'
import { app } from './state'
import { t } from './texts'

export function makeRouter(history?: RouterHistory) {
  const router = createRouter({
    history: history ?? createWebHistory(),
    routes: [
      { path: '/', redirect: { name: 'list' } },
      { path: '/identity-provider/participants', name: 'list', component: ListView },
      { path: '/identity-provider/participants/:participantId', name: 'detail', component: DetailView },
      { path: '/:rest(.*)*', redirect: { name: 'list' } },
    ],
  })
  router.beforeEach(() => {
    if (app.running && !window.confirm(t('offb.running.leaveWarning'))) return false
    return true
  })
  return router
}
