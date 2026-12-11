import { createRouter, createWebHistory, type Router, type RouterHistory } from 'vue-router'
import ParticipantList from './views/ParticipantList.vue'
import ParticipantDetail from './views/ParticipantDetail.vue'
import { t } from './lib/texts'
import { uiState } from './lib/state'

export const routes = [
  { path: '/', redirect: '/identity-provider/participants' },
  { path: '/identity-provider/participants', name: 'participants', component: ParticipantList },
  { path: '/identity-provider/participants/:participantId', name: 'participant', component: ParticipantDetail },
  { path: '/:pathMatch(.*)*', redirect: '/identity-provider/participants' },
]

/** While an off-boarding runs, in-app navigation (links, Back) asks first (U3, m32, OFFB-18 AC10). */
export function leaveGuard(confirmLeave: (text: string) => boolean = (text) => window.confirm(text)) {
  return () => {
    if (!uiState.running) return true
    return confirmLeave(t('offb.running.leaveWarning'))
  }
}

export function makeRouter(history: RouterHistory = createWebHistory()): Router {
  const router = createRouter({ history, routes })
  router.beforeEach(leaveGuard())
  return router
}
