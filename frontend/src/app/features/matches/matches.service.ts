import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiClient, QueryParams } from '@/core/api/client/api-client.service';
import { API_CONFIG } from '@/core/api/api.config';
import { PageResponse } from '@/shared/models/page-response';
import { Match, MatchDetails } from './models/match.model';

const MATCHES_ENDPOINT = API_CONFIG.BASE_URL + API_CONFIG.MATCHES;

@Injectable({
  providedIn: 'root'
})
export class MatchesService {
  private readonly apiClient = inject(ApiClient);

  getPage(params: QueryParams): Observable<PageResponse<Match>> {
    return this.apiClient.get<PageResponse<Match>>(MATCHES_ENDPOINT, params);
  }

  getDetail(id: string) {
    return this.apiClient.get<MatchDetails>(
      `${MATCHES_ENDPOINT}/${encodeURIComponent(id)}`,
    );
  }
}
