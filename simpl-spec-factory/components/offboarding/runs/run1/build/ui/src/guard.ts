import { reactive } from 'vue'
import { t } from './texts'

/** While D1.3 runs, leaving the page asks first (U3). */
export const running = reactive({ active: false })

window.addEventListener('beforeunload', (e) => {
  if (running.active) { e.preventDefault(); e.returnValue = '' }
})

export function mayLeave(): boolean {
  return !running.active || window.confirm(t('offb.running.leaveWarning'))
}
