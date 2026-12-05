import { reactive } from 'vue';

/** Page-level state shared by the shell: the access denied page and short feedback messages. */
export const shell = reactive({
  deniedPath: '' as string,
  /** Open modal dialogs; while one is open the page behind it is hidden from assistive technology. */
  modals: 0,
  notices: [] as { id: number; kind: 'success' | 'error'; text: string }[],
});

let seq = 0;

export function deny(path: string): void {
  shell.deniedPath = path;
}

export function notify(text: string, kind: 'success' | 'error' = 'success'): void {
  const id = ++seq;
  shell.notices.push({ id, kind, text });
  window.setTimeout(
    () => {
      const i = shell.notices.findIndex((n) => n.id === id);
      if (i >= 0) shell.notices.splice(i, 1);
    },
    kind === 'error' ? 10000 : 6000,
  );
}

export function dismiss(id: number): void {
  const i = shell.notices.findIndex((n) => n.id === id);
  if (i >= 0) shell.notices.splice(i, 1);
}
