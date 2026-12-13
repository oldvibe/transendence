import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { toObservable, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Observable, skip } from 'rxjs';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '@/core/services/language.service';
import { NotificationService } from '@/core/services/notification.service';
import { Badge } from '@/shared/components/badge/badge';
import { ConfirmDialogue } from '@/shared/components/confirm-dialogue/confirm-dialogue';
import { EmptyMessage } from '@/shared/components/empty-message/empty-message';
import { ErrorMessage } from '@/shared/components/error-message/error-message';
import { PageResponse } from '@/shared/models/page-response';

/** Card in the "My trips" list (backend `TripDtos.Summary`, fields used here). */
interface TripSummary { id: string; title: string; cityName: string; startDate: string; endDate: string; itemCount: number; }

/** One saved itinerary entry (backend `TripDtos.Item`, fields used here). */
interface TripItem { id: string; date: string; title: string; note: string | null; position: number; time: string | null; }

/** Option of the "add catalog item" picker: hotels/restaurants/places have a name, matches have teams. */
interface CatalogChoice { id: string; name?: string; homeTeam?: { name: string } | null; awayTeam?: { name: string } | null; }

/** Trip page with one entry per day of the trip (backend `TripDtos.Detail`, fields used here). */
interface TripDetail { id: string; title: string; cityId: string; cityName: string; startDate: string; endDate: string; days: { date: string; items: TripItem[] }[]; }

/** Item types that point to a catalog row, mapped to their list endpoint under `/api/v1/`. */
const CATALOG_PATHS: Record<string, string> = { MATCH: 'matches', HOTEL: 'hotels', RESTAURANT: 'restaurants', PLACE: 'places' };

/** Trips and catalog choices per page. */
const PAGE_SIZE = 20;

/**
 * Trip planner page: list/create/edit/delete the user's trips, and add,
 * edit, reorder and remove notes or catalog items on each day. Every change
 * reloads the open trip and the list so positions and counts come from the API.
 * Names are requested in the current language and reloaded when it changes.
 */
@Component({ selector: 'app-trips', templateUrl: './trips.html', styleUrl: './trips.scss', imports: [FormsModule, TranslocoDirective] })
export class Trips implements OnInit {
  private http = inject(HttpClient);
  private language = inject(LanguageService);
  private destroyRef = inject(DestroyRef);
  private languageChanges = toObservable(this.language.locale);

  cities = signal<City[]>([]);
  trips = signal<TripSummary[]>([]);
  selected = signal<TripDetail | null>(null);
  error = signal(false);
  loading = signal(false);
  busy = signal(false);

  // "Create trip" form
  title = ''; cityId = ''; startDate = ''; endDate = '';
  // Item forms of the open trip (noteDate is shared by the note and catalog forms)
  note = ''; noteDate = '';
  // "Edit trip" form
  editTitle = ''; editStartDate = ''; editEndDate = '';
  // Catalog item picker
  itemType = 'NOTE'; refId = '';
  choices = signal<CatalogChoice[]>([]);
  choicesLoading = signal(false);

  tripPage = 0; tripTotalPages = 0;
  choicePage = 0; choiceTotalPages = 0;

  /** Loads the city options and the first trip page, then reloads names whenever the language changes. */
  ngOnInit(): void {
    this.http.get<PageResponse<City>>('/api/v1/cities', { params: { size: 100, lang: this.language.locale() } })
      .subscribe({ next: page => this.cities.set(page.content), error: () => this.error.set(true) });
    this.load();
    this.languageChanges.pipe(skip(1), takeUntilDestroyed(this.destroyRef)).subscribe(() => {
      this.load();
      const trip = this.selected();
      if (trip) this.open(trip.id);
    });
  }

  /** Loads one page of the user's trip summaries (defaults to the current page). */
  load(page = this.tripPage): void {
    this.tripPage = page;
    this.loading.set(true);
    this.http.get<PageResponse<TripSummary>>('/api/v1/trips', { params: { page, size: PAGE_SIZE, lang: this.language.locale() } })
      .subscribe({
        next: result => { this.trips.set(result.content); this.tripTotalPages = result.totalPages; this.loading.set(false); },
        error: () => { this.error.set(true); this.loading.set(false); },
      });
  }

  /**
   * Opens a trip and fills the edit form from it. Opening a different trip
   * also resets the catalog picker; reopening the same trip keeps it.
   */
  open(id: string): void {
    this.error.set(false);
    this.http.get<TripDetail>(`/api/v1/trips/${id}`, { params: { lang: this.language.locale() } }).subscribe({
      next: trip => {
        if (this.selected()?.id !== trip.id) {
          this.itemType = 'NOTE';
          this.choices.set([]);
          this.refId = '';
        }
        this.selected.set(trip);
        this.noteDate = trip.startDate;
        this.editTitle = trip.title;
        this.editStartDate = trip.startDate;
        this.editEndDate = trip.endDate;
      },
      error: () => this.error.set(true),
    });
  }

  /** Creates a trip from the form (client-side check: all fields set, end ≥ start), then opens it. */
  create(): void {
    if (!this.title.trim() || !this.cityId || !this.startDate || !this.endDate || this.endDate < this.startDate) {
      this.error.set(true);
      return;
    }
    this.busy.set(true);
    this.error.set(false);
    const body = { title: this.title, cityId: this.cityId, startDate: this.startDate, endDate: this.endDate };
    this.http.post<TripDetail>('/api/v1/trips', body).subscribe({
      next: trip => { this.busy.set(false); this.title = ''; this.open(trip.id); this.load(); },
      error: () => { this.busy.set(false); this.error.set(true); },
    });
  }

  /** Saves the open trip's title and dates (same client-side checks as create). */
  updateTrip(): void {
    const trip = this.selected();
    if (!trip || !this.editTitle.trim() || !this.editStartDate || !this.editEndDate || this.editEndDate < this.editStartDate) {
      this.error.set(true);
      return;
    }
    const body = { title: this.editTitle, startDate: this.editStartDate, endDate: this.editEndDate };
    this.mutate(this.http.patch(`/api/v1/trips/${trip.id}`, body), trip.id);
  }

  /** Adds a free-text note on the chosen day; ignored while the note or date is empty. */
  addNote(): void {
    const trip = this.selected();
    if (!trip || !this.note.trim() || !this.noteDate) return;
    const body = { type: 'NOTE', date: this.noteDate, note: this.note };
    this.mutate(this.http.post(`/api/v1/trips/${trip.id}/items`, body), trip.id, () => { this.note = ''; });
  }

  /**
   * Loads one page of catalog rows of the selected item type, limited to the
   * trip's city (the API rejects items from other cities). Clears the current choice.
   */
  loadChoices(page = 0): void {
    const trip = this.selected();
    this.choicePage = page;
    this.refId = '';
    this.choices.set([]);
    if (!trip || this.itemType === 'NOTE') return;
    this.choicesLoading.set(true);
    const params = { cityId: trip.cityId, page, size: PAGE_SIZE, lang: this.language.locale() };
    this.http.get<PageResponse<CatalogChoice>>(`/api/v1/${CATALOG_PATHS[this.itemType]}`, { params }).subscribe({
      next: result => { this.choices.set(result.content); this.choiceTotalPages = result.totalPages; this.choicesLoading.set(false); },
      error: () => { this.error.set(true); this.choicesLoading.set(false); },
    });
  }

  /** Label of a picker option: the catalog name, or "Home — Away" for a match. */
  choiceName(choice: CatalogChoice): string {
    return choice.name ?? `${choice.homeTeam?.name ?? '?'} — ${choice.awayTeam?.name ?? '?'}`;
  }

  /** Adds the picked catalog row on the chosen day, with the optional note. */
  addCatalogItem(): void {
    const trip = this.selected();
    if (!trip || !this.refId || !this.noteDate || this.itemType === 'NOTE') return;
    const body = { type: this.itemType, refId: this.refId, date: this.noteDate, note: this.note || null };
    this.mutate(this.http.post(`/api/v1/trips/${trip.id}/items`, body), trip.id, () => { this.note = ''; this.refId = ''; });
  }

  /** Saves an item's date, time and note; empty time/note are sent as null so the API clears them. */
  saveItem(item: TripItem): void {
    const trip = this.selected();
    if (!trip) return;
    const body = { date: item.date, time: item.time || null, note: item.note || null };
    this.mutate(this.http.patch(`/api/v1/trips/${trip.id}/items/${item.id}`, body), trip.id);
  }

  /** Removes an item from the open trip. */
  removeItem(id: string): void {
    const trip = this.selected();
    if (trip) this.mutate(this.http.delete(`/api/v1/trips/${trip.id}/items/${id}`), trip.id);
  }

  /** Moves an item to another zero-based position inside its day. */
  moveItem(item: TripItem, position: number): void {
    const trip = this.selected();
    if (trip && position >= 0) this.mutate(this.http.patch(`/api/v1/trips/${trip.id}/items/${item.id}`, { position }), trip.id);
  }

  /** Deletes a trip after a browser confirmation, then closes it and returns to the first page. */
  deleteTrip(id: string, confirmation: string): void {
    if (!window.confirm(confirmation)) return;
    this.busy.set(true);
    this.error.set(false);
    this.http.delete(`/api/v1/trips/${id}`).subscribe({
      next: () => { this.busy.set(false); this.selected.set(null); this.load(0); },
      error: () => { this.busy.set(false); this.error.set(true); },
    });
  }

  /**
   * Runs a write request with the busy/error state, then calls `after` (e.g.
   * to clear a form) and reloads the open trip and the trip list.
   */
  private mutate(request: Observable<unknown>, tripId: string, after?: () => void): void {
    this.busy.set(true);
    this.error.set(false);
    request.subscribe({
      next: () => { this.busy.set(false); after?.(); this.open(tripId); this.load(); },
      error: () => { this.busy.set(false); this.error.set(true); },
    });
  }
}
