import { Injectable, inject } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { RouterStateSnapshot, TitleStrategy } from '@angular/router';
import { TranslocoService } from '@jsverse/transloco';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, Subject, switchMap } from 'rxjs';

@Injectable()
export class TranslocoTitleStrategy extends TitleStrategy {
  private readonly title = inject(Title);
  private readonly transloco = inject(TranslocoService);
  private readonly titleKeys = new Subject<string | undefined>();

  constructor() {
    super();
    this.titleKeys
      .pipe(
        switchMap(key => key ? this.transloco.selectTranslate<string>(key) : EMPTY),
        takeUntilDestroyed(),
      )
      .subscribe(title => this.title.setTitle(title));
  }

  override updateTitle(snapshot: RouterStateSnapshot): void {
    this.titleKeys.next(this.buildTitle(snapshot));
  }
}
