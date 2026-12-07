import { createRouter, createWebHistory } from 'vue-router'
import ParticipantList from './views/ParticipantList.vue'
import ParticipantDetail from './views/ParticipantDetail.vue'
import { running } from './lib/running'
import { t } from './lib/texts'

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/identity-provider/participants' },
    { path: '/identity-provider/participants', component: ParticipantList },
    { path: '/identity-provider/participants/:participantId', component: ParticipantDetail },
    { path: '/:pathMatch(.*)*', redirect: '/identity-provider/participants' },
  ],
})

/** In-app navigation while an off-boarding runs asks first (U3, m32). */
router.beforeEach(() => (running.value ? window.confirm(t('offb.running.leaveWarning')) : true))
