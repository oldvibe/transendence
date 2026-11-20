import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ConfirmDialogue } from '@/shared/components/confirm-dialogue/confirm-dialogue';

@Component({
  selector: 'app-home',
  imports: [/*CityCard, MatchCard,*/ TranslocoDirective, ConfirmDialogue],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})

export class Home {
  isLoading = true;
  theme = 'dark';
  showConfirmDialogue = true;

  confirmDialogue = (): void => {
    this.showConfirmDialogue = false;
  };

  cancelDialogue = (): void => {
    this.showConfirmDialogue = false;
  };

}
