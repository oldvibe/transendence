import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpParams } from '@angular/common/http';
import { ActivatedRoute } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '@/core/services/language.service';
import { City } from '../cities/city.model';
import { PageResponse } from '@/shared/models/page-response';
import { Subscription } from 'rxjs';

interface Restaurant { id: string; name: string; cuisine: string; priceRange: string; ratingAvg: number | null; address: string; imageUrl: string | null; }

@Component({ selector: 'app-restaurants', imports: [FormsModule, TranslocoDirective], templateUrl: './restaurants.html' })
export class Restaurants implements OnInit {
  private http = inject(HttpClient);
  private language = inject(LanguageService);
  private route = inject(ActivatedRoute);
  private destroyRef = inject(DestroyRef);
  private searchRequest?: Subscription;
  cities = signal<City[]>([]); result = signal<PageResponse<Restaurant> | null>(null);
  loading = signal(false); error = signal(false);
  text = ''; cityId = ''; cuisine = ''; minRating = ''; sort = 'name,asc'; page = 0;
  ngOnInit(): void {
    this.cityId = this.route.snapshot.queryParamMap.get('cityId') ?? '';
    this.http.get<PageResponse<City>>('/api/v1/cities', { params: { size: 100, lang: this.language.locale() } }).subscribe({ next: p => this.cities.set(p.content), error: () => this.error.set(true) });
    this.search();
  }
  search(page = 0): void {
    this.searchRequest?.unsubscribe();
    this.page = page; this.loading.set(true); this.error.set(false);
    let params = new HttpParams().set('page', page).set('size', 6).set('sort', this.sort).set('lang', this.language.locale());
    if (this.text.trim()) params = params.set('search', this.text.trim());
    if (this.cityId) params = params.set('cityId', this.cityId);
    if (this.cuisine) params = params.set('cuisine', this.cuisine);
    if (this.minRating !== '') params = params.set('minRating', this.minRating);
    this.searchRequest = this.http.get<PageResponse<Restaurant>>('/api/v1/restaurants', { params })
      .pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: p => { this.result.set(p); this.loading.set(false); },
      error: () => { this.error.set(true); this.loading.set(false); }
    });
  }
}
