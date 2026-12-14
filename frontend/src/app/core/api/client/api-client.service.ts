
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { computed, inject, Injectable } from '@angular/core';
import { API_CONFIG } from '../api.config';
import { Observable } from 'rxjs';
import { LanguageService } from '@/core/services/language.service';

export interface QueryParams {
  [key: string]: string | number | boolean;
}

@Injectable({
  providedIn: 'root'
})
export class ApiClient {
    private readonly baseUrl = API_CONFIG.BASE_URL;
    private readonly http = inject(HttpClient);
    private readonly language = inject(LanguageService);    
    private readonly headers = computed(() => new HttpHeaders({
        'Accept-Language': this.formatLanguageHeader(this.language.locale())
    }));

    private formatLanguageHeader(locale: string): string {
      console.log('Formatting language header for locale:', locale);
        const language = this.language.languages.find(lang => lang.code === locale);
        return language ? `${language.code}-${language.region}` : 'en-US';
    }

    private buildUrl(endpoint: string, params?: QueryParams): string {
        let url = endpoint;
        if (params) {
            const queryParams = new URLSearchParams();
            for (const key in params) {
                const value = params.hasOwnProperty(key) ? params[key] : undefined;
                if (value === undefined || value === null) {
                    continue;
                }
                if (params.hasOwnProperty(key)) {
                    queryParams.append(key, String(params[key]));
                }
            }
            url += `?${queryParams.toString()}`;
        }
        return url;
    }

    get<T>(endpoint: string, params?: QueryParams): Observable<T> {
      return this.http.get<T>(this.buildUrl(endpoint, params), { headers: this.headers() });
    }

    post<T>(endpoint: string, body: any, params?: QueryParams): Observable<T> {
      return this.http.post<T>(this.buildUrl(endpoint, params), body, { headers: this.headers() });
    }

    patch<T>(endpoint: string, body: any, params?: QueryParams): Observable<T> {
      return this.http.patch<T>(this.buildUrl(endpoint, params), body, { headers: this.headers() });
    }

    delete<T>(endpoint: string, params?: QueryParams): Observable<T> {
      return this.http.delete<T>(this.buildUrl(endpoint, params), { headers: this.headers() });
    }
}
