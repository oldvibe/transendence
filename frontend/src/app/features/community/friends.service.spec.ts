/**
 * Unit tests for `FriendsService`.
 *
 * Verifies endpoints, query filters, and that every POST/DELETE call
 * includes the CSRF token header.
 */

import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { CSRF_HEADER_NAME } from '@/core/auth/auth.models';
import { CsrfService } from '@/core/auth/csrf.service';
import { crsfHeaderInterceptor } from '@/core/interceptors/auth.interceptor';
import { FriendsService } from './friends.service';

describe('FriendsService', () => {
  let service: FriendsService;
  let http: HttpTestingController;
  let csrfMock: { getCsrfToken: ReturnType<typeof vi.fn> };

  beforeEach(() => {
    csrfMock = { getCsrfToken: vi.fn(() => of('csrf-token-123')) };

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([crsfHeaderInterceptor])),
        provideHttpClientTesting(),
        { provide: CsrfService, useValue: csrfMock },
      ],
    });

    service = TestBed.inject(FriendsService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('lists accepted friends', () => {
    service.getFriends().subscribe();
    const req = http.expectOne('/api/v1/friends');
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('lists received and sent requests with optional status filter', () => {
    service.getReceivedRequests().subscribe();
    const recDefault = http.expectOne('/api/v1/friends/requests/received');
    expect(recDefault.request.method).toBe('GET');
    recDefault.flush([]);

    service.getReceivedRequests('ACCEPTED').subscribe();
    const recFiltered = http.expectOne(
      (r) => r.url === '/api/v1/friends/requests/received' && r.params.get('status') === 'ACCEPTED',
    );
    recFiltered.flush([]);

    service.getSentRequests('PENDING').subscribe();
    const sentFiltered = http.expectOne(
      (r) => r.url === '/api/v1/friends/requests/sent' && r.params.get('status') === 'PENDING',
    );
    sentFiltered.flush([]);
  });

  it('sends CSRF token on sendRequest, acceptRequest, rejectRequest, and removeFriend', () => {
    service.sendRequest(' user-2 ').subscribe();
    const sendReq = http.expectOne('/api/v1/friends/requests/user-2');
    expect(sendReq.request.method).toBe('POST');
    expect(sendReq.request.body).toBeNull();
    expect(sendReq.request.headers.get(CSRF_HEADER_NAME)).toBe('csrf-token-123');
    sendReq.flush({});

    service.acceptRequest('req-1').subscribe();
    const acceptReq = http.expectOne('/api/v1/friends/requests/req-1/accept');
    expect(acceptReq.request.method).toBe('POST');
    expect(acceptReq.request.headers.get(CSRF_HEADER_NAME)).toBe('csrf-token-123');
    acceptReq.flush({});

    service.rejectRequest('req-2').subscribe();
    const rejectReq = http.expectOne('/api/v1/friends/requests/req-2/reject');
    expect(rejectReq.request.method).toBe('POST');
    expect(rejectReq.request.headers.get(CSRF_HEADER_NAME)).toBe('csrf-token-123');
    rejectReq.flush({});

    service.removeFriend('user-2').subscribe();
    const delReq = http.expectOne('/api/v1/friends/user-2');
    expect(delReq.request.method).toBe('DELETE');
    expect(delReq.request.headers.get(CSRF_HEADER_NAME)).toBe('csrf-token-123');
    delReq.flush(null);
  });
});
