/**
 * Unit tests for the Add Trip Item page (`/trips/:tripId/items/new`).
 *
 * Tests adding a personal note, loading and paginating catalog choices,
 * blocking empty notes/missing choices/out-of-range dates, and retrying load failures.
 */

import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { LanguageService } from '@/core/services/language.service';
import { translocoTesting } from '../../../../testing/transloco-testing';
import { TripItemForm } from './trip-item-form';

describe('trip item form', () => {
  let http: HttpTestingController;

  const trip = {
    id: 'trip-1',
    title: 'Rabat weekend',
    cityId: 'city-1',
    cityName: 'Rabat',
    startDate: '2030-06-14',
    endDate: '2030-06-19',
    days: [],
    updatedAt: '2030-06-01T10:00:00Z',
  };

  async function render(): Promise<ReturnType<typeof TestBed.createComponent<TripItemForm>>> {
    TestBed.configureTestingModule({
      imports: [TripItemForm, translocoTesting()],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: LanguageService,
          useValue: { locale: signal('en'), languages: [{ code: 'en', region: 'US' }] },
        },
        {
          provide: ActivatedRoute,
          useValue: {
            paramMap: of(convertToParamMap({ tripId: 'trip-1' })),
            snapshot: { paramMap: convertToParamMap({ tripId: 'trip-1' }) },
          },
        },
      ],
    });

    http = TestBed.inject(HttpTestingController);
    vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const fixture = TestBed.createComponent(TripItemForm);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture;
  }

  it('adds a personal note within the trip range', async () => {
    const fixture = await render();
    const page = fixture.componentInstance;
    http.expectOne('/api/v1/trips/trip-1').flush(trip);

    page.form.controls.note.setValue('Lunch before the fan zone');
    page.submit();

    const request = http.expectOne('/api/v1/trips/trip-1/items');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      type: 'NOTE',
      date: '2030-06-14',
      time: null,
      note: 'Lunch before the fan zone',
      refId: null,
    });
    request.flush({});
    http.verify();

    expect(TestBed.inject(Router).navigate).toHaveBeenCalledWith(['/trips/trip-1']);
  });

  it('loads catalog choices for a non-note item and blocks submission without one', async () => {
    const fixture = await render();
    const page = fixture.componentInstance;
    http.expectOne('/api/v1/trips/trip-1').flush(trip);

    page.form.controls.type.setValue('RESTAURANT');
    page.loadChoices();
    const choices = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/restaurants'));
    const params = new URLSearchParams(choices.request.urlWithParams.split('?')[1]);
    expect(params.get('cityId')).toBe('city-1');
    choices.flush({ content: [{ id: 'rest-1', name: 'Dar El Medina' }], page: 0, size: 20, totalElements: 1, totalPages: 1 });

    page.submit();
    http.expectNone('/api/v1/trips/trip-1/items');
    expect(page.choiceRequired()).toBe(true);

    page.form.controls.refId.setValue('rest-1');
    page.submit();
    const request = http.expectOne('/api/v1/trips/trip-1/items');
    expect(request.request.body).toMatchObject({ type: 'RESTAURANT', refId: 'rest-1' });
    request.flush({});
    http.verify();
  });

  it('rejects a date outside the trip range', async () => {
    const fixture = await render();
    const page = fixture.componentInstance;
    http.expectOne('/api/v1/trips/trip-1').flush(trip);

    page.form.controls.date.setValue('2030-07-01');
    page.form.controls.note.setValue('Out of range');
    page.submit();

    http.expectNone('/api/v1/trips/trip-1/items');
    expect(page.dateOutOfRange()).toBe(true);
  });

  it('requires non-empty note text for NOTE items and formats MATCH names', async () => {
    const fixture = await render();
    const page = fixture.componentInstance;
    http.expectOne('/api/v1/trips/trip-1').flush(trip);

    page.form.controls.note.setValue('   ');
    page.submit();
    http.expectNone('/api/v1/trips/trip-1/items');
    expect(page.noteRequired()).toBe(true);

    expect(
      page.choiceName({
        id: 'match-1',
        homeTeam: { name: 'Morocco' },
        awayTeam: { name: 'Brazil' },
      }),
    ).toBe('Morocco — Brazil');
    http.verify();
  });

  it('retries loading the parent trip and switches item types cleanly', async () => {
    const fixture = await render();
    const page = fixture.componentInstance;

    http.expectOne('/api/v1/trips/trip-1').flush({}, { status: 500, statusText: 'Error' });
    expect(page.loadError()).toBe(true);

    page.retryLoad();
    http.expectOne('/api/v1/trips/trip-1').flush(trip);
    expect(page.loadError()).toBe(false);

    const fakeSelect = document.createElement('select');
    const option = document.createElement('option');
    option.value = 'MATCH';
    fakeSelect.appendChild(option);
    fakeSelect.value = 'MATCH';

    page.onTypeChange({ target: fakeSelect } as unknown as Event);
    const matchReq = http.expectOne((r) => r.urlWithParams.startsWith('/api/v1/matches'));
    matchReq.flush({
      content: [{ id: 'm-1', homeTeam: { name: 'Morocco' }, awayTeam: { name: 'Spain' } }],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });
    expect(page.choices().length).toBe(1);
    http.verify();
  });
});
