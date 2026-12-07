import { ref } from 'vue'

/** True while an off-boarding call runs: leaving the page then asks first (U3). */
export const running = ref(false)

export function onBeforeUnload(e: BeforeUnloadEvent): void {
  if (running.value) {
    e.preventDefault()
    e.returnValue = ''
  }
}
