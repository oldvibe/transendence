/**
 * Unit tests for `CommunityService`.
 *
 * Uses `HttpTestingController` to verify URLs, HTTP methods, query parameters,
 * request bodies, and live online/offline presence state.
 */

import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { CommunityService } from './community.service';

describe('CommunityService', () => {
  let service: CommunityService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CommunityService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('lists channels with pagination parameters', () => {
    service.channels(1).subscribe();
    const request = http.expectOne((req) => req.url === '/api/v1/community/channels');
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('page')).toBe('1');
    expect(request.request.params.get('size')).toBe('20');
    request.flush({ content: [], page: 1, size: 20, totalElements: 0, totalPages: 0 });
  });

  it('creates a channel with normalized fields and an optional city', () => {
    service.createChannel(' Fans ', ' Welcome ', '').subscribe();
    const request = http.expectOne('/api/v1/community/channels');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      name: 'Fans',
      description: 'Welcome',
      cityId: null,
    });
    request.flush({ id: 'channel-1' });
  });

  it('creates a channel with a selected city id and blank description normalized to null', () => {
    service.createChannel('Rabat Fans', '   ', 'city-rabat').subscribe();
    const request = http.expectOne('/api/v1/community/channels');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      name: 'Rabat Fans',
      description: null,
      cityId: 'city-rabat',
    });
    request.flush({ id: 'channel-2' });
  });

  it('joins and leaves a channel and manages discussions and replies', () => {
    service.join('channel-1').subscribe();
    const join = http.expectOne('/api/v1/community/channels/channel-1/members');
    expect(join.request.method).toBe('POST');
    join.flush(null);

    service.discussions('channel-1', 2).subscribe();
    const discussions = http.expectOne(
      (req) => req.url === '/api/v1/community/channels/channel-1/discussions',
    );
    expect(discussions.request.method).toBe('GET');
    expect(discussions.request.params.get('page')).toBe('2');
    expect(discussions.request.params.get('size')).toBe('20');
    discussions.flush({ content: [], page: 2, size: 20, totalElements: 0, totalPages: 0 });

    service.createDiscussion('channel-1', ' Title ', ' Body ').subscribe();
    const createDiscussion = http.expectOne('/api/v1/community/channels/channel-1/discussions');
    expect(createDiscussion.request.method).toBe('POST');
    expect(createDiscussion.request.body).toEqual({ title: 'Title', body: 'Body' });
    createDiscussion.flush({});

    service.discussion('discussion-1').subscribe();
    const detail = http.expectOne('/api/v1/community/discussions/discussion-1');
    expect(detail.request.method).toBe('GET');
    detail.flush({ discussion: {}, replies: [] });

    service.reply('discussion-1', ' Hello ').subscribe();
    const reply = http.expectOne('/api/v1/community/discussions/discussion-1/replies');
    expect(reply.request.method).toBe('POST');
    expect(reply.request.body).toEqual({ body: 'Hello' });
    reply.flush({});

    service.leave('channel-1').subscribe();
    const leave = http.expectOne('/api/v1/community/channels/channel-1/members/me');
    expect(leave.request.method).toBe('DELETE');
    leave.flush(null);
  });

  it('tracks live presence updates by userId', () => {
    expect(service.isOnline('user-1')).toBe(false);

    service.setPresence({ userId: 'user-1', displayName: 'Alice', status: 'ONLINE' });
    expect(service.isOnline('user-1')).toBe(true);

    service.setPresence({ userId: 'user-1', displayName: 'Alice', status: 'OFFLINE' });
    expect(service.isOnline('user-1')).toBe(false);

    service.setPresence({ userId: 'user-2', displayName: 'Bob', status: 'ONLINE' });
    service.clearPresence();
    expect(service.isOnline('user-2')).toBe(false);
  });

  it('loads paginated global chat history and online users', () => {
    service.history(2).subscribe();
    const request = http.expectOne((req) => req.url === '/api/v1/chat/global/messages');
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('page')).toBe('2');
    expect(request.request.params.get('size')).toBe('50');
    request.flush({ content: [], page: 2, size: 50, totalElements: 0, totalPages: 0 });

    service.onlineUsers().subscribe();
    const onlineReq = http.expectOne('/api/v1/chat/global/online');
    expect(onlineReq.request.method).toBe('GET');
    onlineReq.flush([]);
  });
});
