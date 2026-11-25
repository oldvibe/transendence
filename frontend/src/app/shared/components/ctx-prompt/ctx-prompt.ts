
import { Component, input } from '@angular/core';


@Component({
  selector: 'app-ctx-prompt',
  templateUrl: './ctx-prompt.html',
  styleUrl: './ctx-prompt.scss'
})
export class ContextualPrompt {

  readonly title = input<string>('');
}
