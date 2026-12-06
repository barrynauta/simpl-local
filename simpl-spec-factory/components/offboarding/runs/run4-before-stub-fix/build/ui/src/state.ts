import { reactive } from 'vue'
import type { Auth } from './auth'

export const app = reactive<{ auth: Auth | null; running: boolean }>({ auth: null, running: false })

export function setAuth(a: Auth | null): void {
  app.auth = a
}

export function canOffboard(): boolean {
  return !!app.auth && app.auth.user.roles.includes('IATTR_M')
}
