import { describe, expect, it, afterEach } from 'vitest'
import { mount } from '@vue/test-utils'
import DialogShell from '../src/components/DialogShell.vue'

let w: ReturnType<typeof mount> | null = null
afterEach(() => {
  w?.unmount()
  w = null
  document.body.innerHTML = ''
})

function mk() {
  w = mount(DialogShell, {
    props: { labelledby: 't' },
    slots: { default: '<h2 id="t">T</h2><button id="a">A</button><button id="b" data-autofocus>B</button>' },
    attachTo: document.body,
  })
  return w
}
const el = (id: string) => document.getElementById(id) as HTMLElement

describe('DialogShell focus handling', () => {
  it('focuses the data-autofocus element, else the dialog itself', async () => {
    const x = mk()
    ;(x.vm as any).focusInitial()
    expect(document.activeElement).toBe(el('b'))
    el('b').removeAttribute('data-autofocus')
    ;(x.vm as any).focusInitial()
    expect(document.activeElement).toBe(x.find('[role="dialog"]').element)
  })
  it('keeps Tab and Shift+Tab inside the dialog', async () => {
    const x = mk()
    el('b').focus()
    await x.find('[role="dialog"]').trigger('keydown', { key: 'Tab' })
    expect(document.activeElement).toBe(el('a'))
    await x.find('[role="dialog"]').trigger('keydown', { key: 'Tab', shiftKey: true })
    expect(document.activeElement).toBe(el('b'))
  })
  it('pulls focus back when it leaves the dialog', async () => {
    mk()
    const out = document.createElement('button')
    document.body.appendChild(out)
    out.focus()
    out.dispatchEvent(new FocusEvent('focusin', { bubbles: true }))
    expect(document.activeElement).not.toBe(out)
  })
  it('emits escape', async () => {
    const x = mk()
    await x.find('[role="dialog"]').trigger('keydown', { key: 'Escape' })
    expect(x.emitted('escape')!.length).toBe(1)
  })
})
