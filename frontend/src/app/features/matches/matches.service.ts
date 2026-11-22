import { inject, Injectable, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, map, merge, of, Subject, switchMap, tap } from 'rxjs';
import { ApiClient } from '@/core/api/client/api-client.service';
import { API_CONFIG } from '@/core/api/api.config';
import { LanguageService } from '@/core/services/language.service';
import { PageResponse } from '@/shared/models/page-response';
import { Match, MatchDetails } from './models/match.model';

const MATCHES_ENDPOINT = API_CONFIG.BASE_URL + API_CONFIG.MATCHES;

@Injectable({
  providedIn: 'root'
})
export class MatchesService {
  private readonly apiClient = inject(ApiClient);
  private readonly language = inject(LanguageService);
  private readonly reloadSubject = new Subject<void>();
  readonly isLoading = signal(true);
  readonly loadError = signal<unknown | null>(null);

  readonly matches = toSignal(
    merge(toObservable(this.language.locale), this.reloadSubject).pipe(
      switchMap(() => {
        this.isLoading.set(true);
        this.loadError.set(null);

        return this.apiClient.get<PageResponse<Match>>(MATCHES_ENDPOINT, { page: 0, size: 10 }).pipe(
          map((response) => response.content),
          tap(() => this.isLoading.set(false)),
          catchError((error) => {
            console.error('Error fetching matches:', error);
            this.loadError.set(error);
            this.isLoading.set(false);
            return of([] as Match[]);
          }),
        );
      }),
    ),
    { initialValue: [] as Match[] },
  );

  reload() {
    this.reloadSubject.next();
  }

  getDetail(id: string) {
    return this.apiClient.get<MatchDetails>(
      `${MATCHES_ENDPOINT}/${encodeURIComponent(id)}`,
    );
  }
}
