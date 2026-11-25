import { Component, computed, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { MatchesService } from '../../matches.service';
import { MatchCard } from '../../components/match-card/match-card';
import { GridPlaceholder } from '@/features/cities/components/grid-placeholder/grid-placeholder';

import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-matches',
  imports: [MatchCard, GridPlaceholder, ErrorMessage, TranslocoDirective],
  templateUrl: './matches.html',
  styleUrl: './matches.scss',
})

export class Matches implements OnInit, OnDestroy {
  private readonly matchesService = inject(MatchesService);
  private loadTimer: ReturnType<typeof setTimeout> | null = null;
  readonly matches = this.matchesService.matches;
  readonly hasMatches = computed(() => this.matches().length > 0);
  readonly showLoadError = signal(false);

  ngOnInit() {
    this.startLoadTimer();
  }

  private startLoadTimer() {
    if (this.loadTimer !== null) {
      clearTimeout(this.loadTimer);
    }

    this.loadTimer = setTimeout(() => {
      this.loadTimer = null;
      if (this.matchesService.isLoading() || this.matchesService.loadError()) {
        this.showLoadError.set(true);
      }
    }, 5000);
  }

  ngOnDestroy() {
    if (this.loadTimer !== null) {
      clearTimeout(this.loadTimer);
    }
  }

  retry() {
    this.showLoadError.set(false);
    this.matchesService.reload();
    this.startLoadTimer();
  }
}
