import { TestBed } from '@angular/core/testing';
import { Title } from '@angular/platform-browser';
import { ActivatedRouteSnapshot, RouterStateSnapshot } from '@angular/router';
import { TranslocoService } from '@jsverse/transloco';
import { map, Subject } from 'rxjs';
import { TranslocoTitleStrategy } from './transloco-title.strategy';

describe('TranslocoTitleStrategy', () => {
  it('updates the active route title when the language changes', () => {
    const languageChanges = new Subject<string>();
    const title = { setTitle: vi.fn() };

    TestBed.configureTestingModule({
      providers: [
        TranslocoTitleStrategy,
        { provide: Title, useValue: title },
        {
          provide: TranslocoService,
          useValue: {
            selectTranslate: (key: string) =>
              languageChanges.pipe(map(language => `${language}:${key}`)),
          },
        },
      ],
    });

    const strategy = TestBed.inject(TranslocoTitleStrategy);
    const buildTitle = vi.spyOn(strategy, 'buildTitle').mockReturnValue('titles.home');
    const snapshot = {
      root: {} as ActivatedRouteSnapshot,
      url: '',
    } as RouterStateSnapshot;

    strategy.updateTitle(snapshot);
    languageChanges.next('en');
    expect(title.setTitle).toHaveBeenLastCalledWith('en:titles.home');

    languageChanges.next('fr');
    expect(title.setTitle).toHaveBeenLastCalledWith('fr:titles.home');

    buildTitle.mockReturnValue(undefined);
    strategy.updateTitle(snapshot);
    languageChanges.next('ar');
    expect(title.setTitle).toHaveBeenLastCalledWith('fr:titles.home');
  });
});
