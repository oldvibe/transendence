import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http'
import { API_CONFIG } from '../api/api.config';
import { Observable, map } from 'rxjs';

interface CsrfTokenResponse {
  token: string;
}

@Injectable({
  providedIn: 'root'
})
export class CsrfService {
  private readonly http = inject(HttpClient);

  getCsrfToken(): Observable<string> {
    return this.http.get<CsrfTokenResponse>(`${API_CONFIG.BASE_URL}${API_CONFIG.AUTH.CSRF}`)
    .pipe(map(response => response.token));
  }
}
