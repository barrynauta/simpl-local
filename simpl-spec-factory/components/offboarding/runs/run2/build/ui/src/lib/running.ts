import { ref } from 'vue'

/** True while an off-boarding call runs (D1.3): leaving the page asks first (U3). */
export const running = ref(false)

window.addEventListener('beforeunload', (e) => {
  if (running.value) {
    e.preventDefault()
    e.returnValue = ''
  }
})
