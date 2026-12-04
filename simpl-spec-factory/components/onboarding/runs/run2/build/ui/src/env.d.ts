/// <reference types="vite/client" />
declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<object, object, unknown>
  export default component
}
interface Window {
  __ONBOARDING_CONFIG__?: {
    keycloakUrl: string
    keycloakRealm: string
    keycloakClientId: string
    eidasEnabled: boolean
  }
}
