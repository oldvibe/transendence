import { Component, input, output } from '@angular/core';
import { TextFieldComponent } from '../text-field/text-field';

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
  imports: [TextFieldComponent]
})

export class ConfirmDialogue {
  readonly config = input<DialogueConfig>({});
  readonly confirmed = output<void>();
  readonly cancelled = output<void>();

  confirm(): void {
    this.confirmed.emit();
  }

  cancel(): void {
    this.cancelled.emit();
  }
}
