import { Component, inject } from '@angular/core';
import { DIALOG_DATA, DialogRef } from '@angular/cdk/dialog';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { TextFieldComponent } from '../text-field/text-field';
import { TranslocoDirective } from '@jsverse/transloco';

export interface DialogueConfig {
  prompt?: string,
  typed?: {
    prompt?: string
    typeText: string,
  },
  cancel?: string,
  confirm?: string,
}

@Component({
  selector: 'app-confirm-dialogue',
  templateUrl: './confirm-dialogue.html',
  imports: [TextFieldComponent, TranslocoDirective, ReactiveFormsModule]
})
export class ConfirmDialogue {
  readonly config = inject<DialogueConfig>(DIALOG_DATA);
  readonly typedValue = new FormControl('', { nonNullable: true });
  private readonly dialogRef = inject<DialogRef<boolean>>(DialogRef);

  canConfirm(): boolean {
    const typed = this.config.typed;
    return !typed || this.typedValue.value === typed.typeText;
  }

  confirm(): void {
    if (!this.canConfirm()) {
      return;
    }

    this.dialogRef.close(true);
  }

  cancel(): void {
    this.dialogRef.close(false);
  }
}
