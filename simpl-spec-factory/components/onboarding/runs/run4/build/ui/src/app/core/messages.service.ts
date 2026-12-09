import { Injectable, signal } from '@angular/core';
import { toProblem } from './problem';

export interface UiMessage {
  id: number;
  kind: 'success' | 'danger' | 'info' | 'warning';
  text: string;
}

/** Page-level feedback messages (success and error), shown as text, never as HTML. */
@Injectable({ providedIn: 'root' })
export class MessagesService {
  private seq = 0;
  private readonly list = signal<UiMessage[]>([]);
  readonly messages = this.list.asReadonly();

  success(text: string): void {
    this.push('success', text);
  }

  info(text: string): void {
    this.push('info', text);
  }

  error(text: string): void {
    this.push('danger', text);
  }

  /** Shows the decided text for any API error (problem detail or the fixed text per type). */
  problem(err: unknown, prefix?: string): string {
    const p = toProblem(err);
    const text = prefix ? `${prefix} ${p.message}` : p.message;
    this.push('danger', text);
    return text;
  }

  dismiss(id: number): void {
    this.list.update((l) => l.filter((m) => m.id !== id));
  }

  clear(): void {
    this.list.set([]);
  }

  private push(kind: UiMessage['kind'], text: string): void {
    const id = ++this.seq;
    this.list.update((l) => [...l.filter((m) => m.text !== text), { id, kind, text }].slice(-5));
  }
}
