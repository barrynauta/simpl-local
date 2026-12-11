import { reactive } from 'vue'

/** Shared UI state: an off-boarding call is running (router guard, leave warning), and participants found gone (404, U14). */
export const uiState = reactive({
  running: false,
  goneIds: new Set<string>(),
  focusListHeading: false,
})
