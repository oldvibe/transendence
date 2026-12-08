import { Component, computed, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { combineLatest, catchError, map, of, startWith, switchMap } from 'rxjs';
import { LanguageService } from '@/core/services/language.service';
import { LEGAL_DOCUMENT_METADATA } from './legal-document.metadata';

type LegalDocumentType = 'terms' | 'privacy';

type LegalDocumentState =
  | { status: 'loading' }
  | { status: 'loaded'; content: string }
  | { status: 'empty' }
  | { status: 'error' };

function isLegalDocumentType(value: unknown): value is LegalDocumentType {
  return value === 'terms' || value === 'privacy';
}

@Component({
  selector: 'app-legal-document',
  imports: [RouterLink, TranslocoDirective],
  templateUrl: './legal-document.html',
  styleUrl: './legal-document.scss'
})
export class LegalDocument {
  readonly metadata = LEGAL_DOCUMENT_METADATA;
   private readonly http = inject(HttpClient);
  private readonly route = inject(ActivatedRoute);
  private readonly language = inject(LanguageService);

  readonly documentType = toSignal(
    this.route.data.pipe(
      map((data) => isLegalDocumentType(data['legalDocument']) ? data['legalDocument'] : null)
    ),
    { initialValue: null }
  );

  readonly titleKey = computed(() =>
    this.documentType() === 'privacy' ? 'legal.privacy.title' : 'legal.terms.title'
  );

  readonly documentState = toSignal(
    combineLatest([this.route.data, toObservable(this.language.locale)]).pipe(
      switchMap(([data, language]) => {
        const documentType = data['legalDocument'];
        if (!isLegalDocumentType(documentType)) {
          return of<LegalDocumentState>({ status: 'error' });
        }

        return this.loadDocument(documentType, language);
      })
    ),
    { initialValue: { status: 'loading' } as LegalDocumentState }
  );

  private loadDocument(documentType: LegalDocumentType, language: string) {
    const fileName = documentType === 'terms' ? 'terms-of-service' : 'privacy-policy';
    const url = `/legal-content/${fileName}/${language}.html`;

    return this.http.get(url, { responseType: 'text' }).pipe(
      map((content): LegalDocumentState =>
        content.trim() ? { status: 'loaded', content } : { status: 'empty' }
      ),
      catchError((error: unknown) => {
        console.error(`Failed to load legal document: ${url}`, error);
        return of<LegalDocumentState>({ status: 'error' });
      }),
      startWith<LegalDocumentState>({ status: 'loading' })
    );
  }
}
