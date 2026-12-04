import { Component, inject, effect, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '@/core/services/language.service';
import { City } from '../../city.model';
import { PageResponse } from '@/shared/models/page-response';

@Component({ selector: 'app-cities', templateUrl: './cities.html', styleUrl: './cities.scss', imports: [RouterLink, TranslocoDirective] })
export class Cities {
  private http = inject(HttpClient);
  private language = inject(LanguageService);
  cities = signal<City[]>([]); loading = signal(true); error = signal(false);
  constructor() { effect(() => { const lang = this.language.locale(); this.http.get<PageResponse<City>>('/api/v1/cities', { params: { size: 100, lang } }).subscribe({ next: page => { this.cities.set(page.content); this.loading.set(false); }, error: () => { this.error.set(true); this.loading.set(false); } }); }); }
}
