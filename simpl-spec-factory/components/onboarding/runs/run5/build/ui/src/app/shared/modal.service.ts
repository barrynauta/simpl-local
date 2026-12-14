import { Dialog, type DialogRef } from '@angular/cdk/dialog';
import type { ComponentType } from '@angular/cdk/portal';
import { Injectable, type TemplateRef, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { ConfirmDialogComponent, type ConfirmDialogData } from './confirm-dialog.component';

export const DIALOG_TITLE_ID = 'app-dialog-title';

/** Opens modal dialogs through the Angular CDK (focus trap, aria-modal, background hidden). */
@Injectable({ providedIn: 'root' })
export class ModalService {
  private readonly dialog = inject(Dialog);

  async confirm(data: ConfirmDialogData): Promise<boolean> {
    const ref = this.dialog.open<boolean, ConfirmDialogData>(ConfirmDialogComponent, this.options(data));
    const result = await firstValueFrom(ref.closed);
    return result === true;
  }

  open<R, D = unknown, C = unknown>(content: ComponentType<C> | TemplateRef<C>, data?: D): DialogRef<R, C> {
    return this.dialog.open<R, D, C>(content, this.options(data));
  }

  closeAll(): void {
    this.dialog.closeAll();
  }

  private options<D>(data: D): { data: D; ariaLabelledBy: string; ariaModal: boolean; panelClass: string; hasBackdrop: boolean; autoFocus: string; restoreFocus: boolean } {
    return {
      data,
      ariaLabelledBy: DIALOG_TITLE_ID,
      ariaModal: true,
      panelClass: 'app-modal-panel',
      hasBackdrop: true,
      autoFocus: 'first-tabbable',
      restoreFocus: true,
    };
  }
}
