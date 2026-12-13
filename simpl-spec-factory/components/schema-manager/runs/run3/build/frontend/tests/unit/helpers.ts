import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import PrimeVue from 'primevue/config'
import ToastService from 'primevue/toastservice'
import { createMemoryHistory, createRouter } from 'vue-router'
import { vi, type Mock } from 'vitest'
import type { Component } from 'vue'
import { i18n } from '@/i18n'
import { routes } from '@/router'
import { useSessionStore } from '@/stores/session'

export interface FakeResponse {
  status: number
  body?: unknown
  contentType?: string
}

export function jsonResponse({ status, body, contentType }: FakeResponse): Response {
  const type = contentType ?? (status >= 400 ? 'application/problem+json' : 'application/json')
  const text = typeof body === 'string' ? body : JSON.stringify(body ?? {})
  return new Response(status === 204 ? null : text, { status, headers: { 'Content-Type': type } })
}

/** Replaces fetch: each call takes the next answer, or the answer of a matcher. */
export function stubFetch(handler: (url: string, init?: RequestInit) => Response | Promise<Response>): Mock {
  const mock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => handler(String(input), init))
  vi.stubGlobal('fetch', mock)
  return mock
}

export const problem = (
  type: string,
  status: number,
  title: string,
  detail?: string,
  issues?: unknown[],
) => ({
  type,
  title,
  status,
  detail,
  issues,
  instance: 'urn:uuid:00000000-0000-0000-0000-000000000000',
})

export async function mountView(component: Component, path: string, props: Record<string, unknown> = {}) {
  const pinia = createPinia()
  setActivePinia(pinia)
  const router = createRouter({ history: createMemoryHistory(), routes })
  await router.push(path)
  await router.isReady()
  useSessionStore().refresh()
  const wrapper = mount(component, {
    props,
    attachTo: document.body,
    global: { plugins: [pinia, router, [PrimeVue, { unstyled: true }], ToastService, i18n] },
  })
  await flushPromises()
  return { wrapper, router }
}

export function turtleFile(name = 'schema.ttl'): File {
  return new File(['@prefix sh: <http://www.w3.org/ns/shacl#> .'], name, { type: 'text/turtle' })
}

export async function chooseFile(input: HTMLInputElement, file: File) {
  Object.defineProperty(input, 'files', { value: [file], configurable: true })
  input.dispatchEvent(new Event('change'))
  await flushPromises()
}

export { flushPromises }
