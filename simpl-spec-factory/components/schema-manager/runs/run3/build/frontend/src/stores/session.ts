import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { ADMIN_ROLE, VIEWER_ROLE, authProvider } from '@/auth/auth'

/** The logged-in user and the roles of D27. */
export const useSessionStore = defineStore('session', () => {
  const username = ref('')
  const roles = ref<string[]>([])

  const isAdmin = computed(() => roles.value.includes(ADMIN_ROLE))
  const canRead = computed(() => isAdmin.value || roles.value.includes(VIEWER_ROLE))

  function refresh(): void {
    const auth = authProvider()
    username.value = auth.username()
    roles.value = auth.roles()
  }

  async function logout(): Promise<void> {
    await authProvider().logout()
  }

  return { username, roles, isAdmin, canRead, refresh, logout }
})
