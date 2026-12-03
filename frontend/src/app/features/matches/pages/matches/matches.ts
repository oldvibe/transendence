import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { toObservable, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { skip } from 'rxjs';
import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { TranslocoDirective } from '@jsverse/transloco';
import { LanguageService } from '@/core/services/language.service';
import { PageResponse } from '@/shared/models/page-response';
import { Match, MatchDetails } from '../../models/match.model';

@Component({ selector: 'app-matches', templateUrl: './matches.html', styleUrl: './matches.scss', imports: [DatePipe, TranslocoDirective] })
export class Matches implements OnInit {
  private http = inject(HttpClient);
  private language = inject(LanguageService);
  private destroyRef = inject(DestroyRef);
  private languageChanges = toObservable(this.language.locale);
  detail = signal<MatchDetails | null>(null); detailError = signal(false);
  result = signal<PageResponse<Match> | null>(null); loading = signal(true); error = signal(false); page = 0;
  ngOnInit(): void { this.load(); this.languageChanges.pipe(skip(1), takeUntilDestroyed(this.destroyRef)).subscribe(() => { this.load(); this.detail.set(null); }); }
  open(id: string): void { this.detail.set(null); this.detailError.set(false); this.http.get<MatchDetails>(`/api/v1/matches/${id}`, { params: { lang: this.language.locale() } }).subscribe({ next: detail => this.detail.set(detail), error: () => this.detailError.set(true) }); }
  load(page = 0): void { this.page = page; this.loading.set(true); this.error.set(false); this.http.get<PageResponse<Match>>('/api/v1/matches', { params: { page, size: 9, sort: 'kickoffAt,asc', lang: this.language.locale() } }).subscribe({ next: data => { this.result.set(data); this.loading.set(false); }, error: () => { this.error.set(true); this.loading.set(false); } }); }
}
