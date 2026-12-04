import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { toObservable, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { skip } from 'rxjs';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '@/core/services/language.service';
import { City } from '@/features/cities/city.model';
import { PageResponse } from '@/shared/models/page-response';

interface TripSummary { id: string; title: string; cityName: string; startDate: string; endDate: string; itemCount: number; }
interface TripItem { id: string; date: string; title: string; note: string | null; position: number; time: string | null; }
interface CatalogChoice { id: string; name?: string; homeTeam?: { name: string } | null; awayTeam?: { name: string } | null; }
interface TripDetail { id: string; title: string; cityId: string; cityName: string; startDate: string; endDate: string; days: { date: string; items: TripItem[] }[]; }

@Component({ selector: 'app-trips', templateUrl: './trips.html', styleUrl: './trips.scss', imports: [FormsModule, TranslocoDirective] })
export class Trips implements OnInit {
  private http = inject(HttpClient);
  private language = inject(LanguageService);
  private destroyRef = inject(DestroyRef);
  private languageChanges = toObservable(this.language.locale);
  cities = signal<City[]>([]); trips = signal<TripSummary[]>([]); selected = signal<TripDetail | null>(null);
  error = signal(false); loading = signal(false); busy = signal(false);
  title = ''; cityId = ''; startDate = ''; endDate = ''; note = ''; noteDate = '';
  editTitle = ''; editStartDate = ''; editEndDate = '';
  itemType = 'NOTE'; refId = ''; choices = signal<CatalogChoice[]>([]); choicesLoading = signal(false);
  tripPage = 0; tripTotalPages = 0; choicePage = 0; choiceTotalPages = 0;
  ngOnInit(): void { this.http.get<PageResponse<City>>('/api/v1/cities', { params: { size: 100, lang: this.language.locale() } }).subscribe({ next: p => this.cities.set(p.content), error: () => this.error.set(true) }); this.load(); this.languageChanges.pipe(skip(1), takeUntilDestroyed(this.destroyRef)).subscribe(() => { this.load(); const trip = this.selected(); if (trip) this.open(trip.id); }); }
  load(page = this.tripPage): void { this.tripPage = page; this.loading.set(true); this.http.get<PageResponse<TripSummary>>('/api/v1/trips', { params: { page, size: 20, lang: this.language.locale() } }).subscribe({ next: p => { this.trips.set(p.content); this.tripTotalPages = p.totalPages; this.loading.set(false); }, error: () => { this.error.set(true); this.loading.set(false); } }); }
  open(id: string): void { this.error.set(false); this.http.get<TripDetail>(`/api/v1/trips/${id}`, { params: { lang: this.language.locale() } }).subscribe({ next: trip => { if (this.selected()?.id !== trip.id) { this.itemType = 'NOTE'; this.choices.set([]); this.refId = ''; } this.selected.set(trip); this.noteDate = trip.startDate; this.editTitle = trip.title; this.editStartDate = trip.startDate; this.editEndDate = trip.endDate; }, error: () => this.error.set(true) }); }
  create(): void {
    if (!this.title.trim() || !this.cityId || !this.startDate || !this.endDate || this.endDate < this.startDate) { this.error.set(true); return; }
    this.busy.set(true); this.error.set(false);
    this.http.post<TripDetail>('/api/v1/trips', { title: this.title, cityId: this.cityId, startDate: this.startDate, endDate: this.endDate }).subscribe({ next: trip => { this.busy.set(false); this.title = ''; this.open(trip.id); this.load(); }, error: () => { this.busy.set(false); this.error.set(true); } });
  }
  updateTrip(): void {
    const trip = this.selected();
    if (!trip || !this.editTitle.trim() || !this.editStartDate || !this.editEndDate || this.editEndDate < this.editStartDate) { this.error.set(true); return; }
    this.mutate(this.http.patch(`/api/v1/trips/${trip.id}`, { title: this.editTitle, startDate: this.editStartDate, endDate: this.editEndDate }), trip.id);
  }
  addNote(): void {
    const trip = this.selected(); if (!trip || !this.note.trim() || !this.noteDate) return;
    this.mutate(this.http.post(`/api/v1/trips/${trip.id}/items`, { type: 'NOTE', date: this.noteDate, note: this.note }), trip.id, () => { this.note = ''; });
  }
  loadChoices(page = 0): void {
    const trip = this.selected(); this.choicePage = page; this.refId = ''; this.choices.set([]);
    if (!trip || this.itemType === 'NOTE') return;
    const path: Record<string, string> = { MATCH: 'matches', HOTEL: 'hotels', RESTAURANT: 'restaurants', PLACE: 'places' };
    this.choicesLoading.set(true);
    this.http.get<PageResponse<CatalogChoice>>(`/api/v1/${path[this.itemType]}`, { params: { cityId: trip.cityId, page, size: 20, lang: this.language.locale() } }).subscribe({
      next: page => { this.choices.set(page.content); this.choiceTotalPages = page.totalPages; this.choicesLoading.set(false); },
      error: () => { this.error.set(true); this.choicesLoading.set(false); }
    });
  }
  choiceName(choice: CatalogChoice): string { return choice.name ?? `${choice.homeTeam?.name ?? '?'} — ${choice.awayTeam?.name ?? '?'}`; }
  addCatalogItem(): void {
    const trip = this.selected(); if (!trip || !this.refId || !this.noteDate || this.itemType === 'NOTE') return;
    this.mutate(this.http.post(`/api/v1/trips/${trip.id}/items`, { type: this.itemType, refId: this.refId, date: this.noteDate, note: this.note || null }), trip.id, () => { this.note = ''; this.refId = ''; });
  }
  saveItem(item: TripItem): void {
    const trip = this.selected(); if (!trip) return;
    this.mutate(this.http.patch(`/api/v1/trips/${trip.id}/items/${item.id}`, { date: item.date, time: item.time || null, note: item.note || null }), trip.id);
  }
  removeItem(id: string): void { const trip = this.selected(); if (trip) this.mutate(this.http.delete(`/api/v1/trips/${trip.id}/items/${id}`), trip.id); }
  moveItem(item: TripItem, position: number): void { const trip = this.selected(); if (trip && position >= 0) this.mutate(this.http.patch(`/api/v1/trips/${trip.id}/items/${item.id}`, { position }), trip.id); }
  deleteTrip(id: string, confirmation: string): void {
    if (!window.confirm(confirmation)) return;
    this.busy.set(true); this.error.set(false);
    this.http.delete(`/api/v1/trips/${id}`).subscribe({ next: () => { this.busy.set(false); this.selected.set(null); this.load(0); }, error: () => { this.busy.set(false); this.error.set(true); } });
  }
  private mutate(request: import('rxjs').Observable<unknown>, tripId: string, after?: () => void): void {
    this.busy.set(true); this.error.set(false); request.subscribe({ next: () => { this.busy.set(false); after?.(); this.open(tripId); this.load(); }, error: () => { this.busy.set(false); this.error.set(true); } });
  }
}
