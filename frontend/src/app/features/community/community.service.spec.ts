import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { CommunityService } from './community.service';

describe('CommunityService', () => {
  let service: CommunityService;
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(CommunityService);
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('creates a channel with normalized fields and an optional city', () => {
    service.createChannel(' Fans ', ' Welcome ', '').subscribe();
    const request = http.expectOne('/api/v1/community/channels');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ name: 'Fans', description: 'Welcome', cityId: null });
    request.flush({ id: 'channel-1' });
  });
  it('joins a channel and posts a discussion and reply using their own paths', () => {
    service.join('channel-1').subscribe();
    const join = http.expectOne('/api/v1/community/channels/channel-1/members');
    expect(join.request.method).toBe('POST'); join.flush(null);
    service.createDiscussion('channel-1', ' Title ', ' Body ').subscribe();
    const discussion = http.expectOne('/api/v1/community/channels/channel-1/discussions');
    expect(discussion.request.body).toEqual({ title: 'Title', body: 'Body' }); discussion.flush({});
    service.reply('discussion-1', ' Hello ').subscribe();
    const reply = http.expectOne('/api/v1/community/discussions/discussion-1/replies');
    expect(reply.request.body).toEqual({ body: 'Hello' }); reply.flush({});
  });
  it('loads paginated global chat history', () => {
    service.history(2).subscribe();
    const request = http.expectOne(req => req.url === '/api/v1/chat/global/messages');
    expect(request.request.params.get('page')).toBe('2');
    expect(request.request.params.get('size')).toBe('50');
    request.flush({ content: [], page: 2, size: 50, totalElements: 0, totalPages: 0 });
  });
});
