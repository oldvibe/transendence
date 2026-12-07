import { Component, inject, OnInit, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '@/core/services/language.service';
import { City } from '@/features/cities/city.model';
import { PageResponse } from '@/shared/models/page-response';

interface CatalogEntry { id: string; name: string; address?: string; description?: string; type?: string; mode?: string; price?: number; pricePerNight?: number; imageUrl?: string | null; }
type Category = 'hotels' | 'transport' | 'places';
@Component({ selector: 'app-catalog', imports: [FormsModule, RouterLink, TranslocoDirective], templateUrl: './catalog.html' })
export class Catalog implements OnInit {
  private http = inject(HttpClient); private route = inject(ActivatedRoute); private language = inject(LanguageService);
  cities = signal<City[]>([]); result = signal<PageResponse<CatalogEntry> | null>(null); error = signal(false); loading = signal(false);
  category: Category = 'hotels'; cityId = ''; page = 0;
  ngOnInit(): void { const category = this.route.snapshot.data['category']; if (category === 'hotels' || category === 'places' || category === 'transport') this.category = category; this.cityId = this.route.snapshot.queryParamMap.get('cityId') ?? ''; this.http.get<PageResponse<City>>('/api/v1/cities', { params: { size: 100, lang: this.language.locale() } }).subscribe({ next: page => this.cities.set(page.content), error: () => this.error.set(true) }); this.search(); }
  search(page = 0): void {
    this.page = page; this.loading.set(true); this.error.set(false);
    let params = new HttpParams().set('page', page).set('size', 9).set('sort', 'name,asc').set('lang', this.language.locale());
    if (this.cityId) params = params.set('cityId', this.cityId);
    this.http.get<PageResponse<CatalogEntry>>(`/api/v1/${this.category}`, { params }).subscribe({ next: result => { this.result.set(result); this.loading.set(false); }, error: () => { this.error.set(true); this.loading.set(false); } });
  }
}
