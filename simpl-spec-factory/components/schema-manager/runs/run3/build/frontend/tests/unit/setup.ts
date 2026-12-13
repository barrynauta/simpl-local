import { afterEach, vi } from 'vitest'
import { setAuthProvider, type AuthProvider } from '@/auth/auth'

export class FakeAuth implements AuthProvider {
  tokenValue: string | null = 'token-1'
  roleList: string[] = ['GA_SCHEMA_ADMIN']
  login = vi.fn(async () => {})
  logout = vi.fn(async () => {})
  init = vi.fn(async () => true)
  async token() {
    return this.tokenValue
  }
  roles() {
    return this.roleList
  }
  username() {
    return 'ga-admin'
  }
}

export const fakeAuth = new FakeAuth()
setAuthProvider(fakeAuth)

Object.defineProperty(URL, 'createObjectURL', { value: vi.fn(() => 'blob:fake'), writable: true })
Object.defineProperty(URL, 'revokeObjectURL', { value: vi.fn(), writable: true })

afterEach(() => {
  fakeAuth.tokenValue = 'token-1'
  fakeAuth.roleList = ['GA_SCHEMA_ADMIN']
  fakeAuth.login.mockClear()
  vi.unstubAllGlobals()
})
