import { createRouter, createWebHistory } from 'vue-router'
import ParticipantList from './views/ParticipantList.vue'
import ParticipantDetail from './views/ParticipantDetail.vue'
import { running } from './guard'
import { t } from './texts'

export function createAppRouter(history = createWebHistory()) {
  const router = createRouter({
    history,
    routes: [
      { path: '/', redirect: (to) => ({ path: '/identity-provider/participants', query: to.query }) },
      { path: '/identity-provider/participants', name: 'list', component: ParticipantList },
      { path: '/identity-provider/participants/:participantId', name: 'detail', component: ParticipantDetail },
      { path: '/:rest(.*)*', redirect: '/identity-provider/participants' },
    ],
  })
  router.beforeEach((to, from) => {
    if (running.value && to.fullPath !== from.fullPath) {
      return window.confirm(t('offb.running.leaveWarning'))
    }
    return true
  })
  return router
}
