/**
 * Integration-style unit tests for the main `Community` page (`/community`).
 *
 * Tests channels loading/creation/joining, discussion threads and replies,
 * race-condition guarding, opening chat profiles (self vs other user), and error retries.
 */

import { HttpErrorResponse, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Client } from '@stomp/stompjs';
import { of, Subject, throwError } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '@/core/auth/auth.service';
import { translocoTesting } from '@/testing/transloco-testing';
import {
  Channel,
  CommunityService,
  Discussion,
  DiscussionDetail,
} from '../../community.service';
import { GlobalChat } from '../../components/global-chat/global-chat';
import { FriendsService } from '../../friends.service';
import { Community } from './community';

describe('Community', () => {
  let http: HttpTestingController;
  let apiMock: {
    channels: ReturnType<typeof vi.fn>;
    createChannel: ReturnType<typeof vi.fn>;
    join: ReturnType<typeof vi.fn>;
    leave: ReturnType<typeof vi.fn>;
    discussions: ReturnType<typeof vi.fn>;
    createDiscussion: ReturnType<typeof vi.fn>;
    discussion: ReturnType<typeof vi.fn>;
    reply: ReturnType<typeof vi.fn>;
    history: ReturnType<typeof vi.fn>;
    setPresence: ReturnType<typeof vi.fn>;
    clearPresence: ReturnType<typeof vi.fn>;
    isOnline: ReturnType<typeof vi.fn>;
  };

  const channelA: Channel = {
    id: 'ch-1',
    name: 'Casablanca Fans',
    description: 'Meetups in Casablanca',
    cityId: 'city-1',
    cityName: 'Casablanca',
    joined: true,
  };

  const channelB: Channel = {
    id: 'ch-2',
    name: 'Rabat Travelers',
    description: null,
    cityId: null,
    cityName: null,
    joined: false,
  };

  const discussion1: Discussion = {
    id: 'disc-1',
    channelId: 'ch-1',
    authorName: 'Alice',
    title: 'Stadium shuttle',
    body: 'Where does the bus leave from?',
    createdAt: '2026-12-10T12:00:00Z',
  };

  const detail1: DiscussionDetail = {
    discussion: discussion1,
    replies: [
      {
        id: 'rep-1',
        authorName: 'Bob',
        body: 'From Casa Port station.',
        createdAt: '2026-12-10T12:05:00Z',
      },
    ],
  };

  async function render(): Promise<ComponentFixture<Community>> {
    vi.spyOn(GlobalChat.prototype as unknown as { createClient: () => Client }, 'createClient')
      .mockReturnValue({
        connected: false,
        activate: vi.fn(),
        deactivate: vi.fn(async () => {}),
        subscribe: vi.fn(),
        publish: vi.fn(),
      } as unknown as Client);

    TestBed.configureTestingModule({
      imports: [Community, translocoTesting()],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: CommunityService, useValue: apiMock },
        {
          provide: AuthService,
          useValue: {
            currentUser: signal({
              id: 'user-me',
              email: 'me@example.com',
              displayName: 'Me',
              image: null,
              anonymous: false,
              hasPassword: true,
              googleLinked: false,
              twoFactorEnabled: false,
              roles: ['USER'],
            }).asReadonly(),
          },
        },
        {
          provide: FriendsService,
          useValue: {
            getFriends: vi.fn(() => of([])),
            getReceivedRequests: vi.fn(() => of([])),
            getSentRequests: vi.fn(() => of([])),
            sendRequest: vi.fn(),
            acceptRequest: vi.fn(),
            rejectRequest: vi.fn(),
            removeFriend: vi.fn(),
          },
        },
      ],
    });

    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(Community);
    fixture.detectChanges();

    http.expectOne('/api/v1/cities?size=100').flush({
      content: [{ id: 'city-1', name: 'Casablanca' }],
      page: 0,
      size: 100,
      totalElements: 1,
      totalPages: 1,
    });

    await fixture.whenStable();
    fixture.detectChanges();
    return fixture;
  }

  beforeEach(() => {
    apiMock = {
      channels: vi.fn(() =>
        of({ content: [channelA, channelB], page: 0, size: 20, totalElements: 2, totalPages: 1 }),
      ),
      createChannel: vi.fn(),
      join: vi.fn(() => of(void 0)),
      leave: vi.fn(() => of(void 0)),
      discussions: vi.fn(() =>
        of({ content: [discussion1], page: 0, size: 20, totalElements: 1, totalPages: 1 }),
      ),
      createDiscussion: vi.fn(),
      discussion: vi.fn(() => of(detail1)),
      reply: vi.fn(),
      history: vi.fn(() =>
        of({ content: [], page: 0, size: 50, totalElements: 0, totalPages: 0 }),
      ),
      setPresence: vi.fn(),
      clearPresence: vi.fn(),
      isOnline: vi.fn(() => false),
    };
  });

  afterEach(() => {
    http.verify();
    vi.restoreAllMocks();
  });

  it('loads channels, cities, and friends panel on init', async () => {
    const fixture = await render();
    const page = fixture.componentInstance;

    expect(apiMock.channels).toHaveBeenCalledWith(0);
    expect(page.channels()).toEqual([channelA, channelB]);
    expect(page.cities().length).toBe(1);
    expect(page.loading()).toBe(false);
    expect(fixture.nativeElement.textContent).toContain('Casablanca Fans');
    expect(fixture.nativeElement.textContent).toContain('Friends');
  });

  it('requires membership before showing discussions and loads them after joining', async () => {
    const fixture = await render();
    const page = fixture.componentInstance;

    page.openChannel(channelB);
    fixture.detectChanges();
    expect(apiMock.discussions).not.toHaveBeenCalled();

    page.membership(channelB);
    await fixture.whenStable();
    fixture.detectChanges();

    expect(apiMock.join).toHaveBeenCalledWith('ch-2');
    expect(page.selected()?.id).toBe('ch-2');
    expect(page.selected()?.joined).toBe(true);
    expect(apiMock.discussions).toHaveBeenCalledWith('ch-2', 0);
  });

  it('keeps the selected channel when leaving a different channel', async () => {
    const fixture = await render();
    const page = fixture.componentInstance;

    page.openChannel(channelB);
    page.membership(channelA);
    expect(apiMock.leave).toHaveBeenCalledWith('ch-1');
    expect(page.selected()?.id).toBe('ch-2');

    page.openChannel(channelA);
    page.membership(channelA);
    expect(page.selected()?.joined).toBe(false);
    expect(page.discussions()).toEqual([]);
    expect(page.detail()).toBeNull();
  });

  it('creates a channel and opens it', async () => {
    const created: Channel = {
      id: 'ch-3',
      name: 'Marrakech Meetups',
      description: 'Pre-match coffee',
      cityId: null,
      cityName: null,
      joined: true,
    };
    apiMock.createChannel.mockReturnValue(of(created));

    const fixture = await render();
    const page = fixture.componentInstance;

    page.channelName = 'Marrakech Meetups';
    page.channelDescription = 'Pre-match coffee';
    page.createChannel();
    await fixture.whenStable();

    expect(apiMock.createChannel).toHaveBeenCalledWith('Marrakech Meetups', 'Pre-match coffee', '');
    expect(page.selected()?.id).toBe('ch-3');
  });

  it('opens a discussion, posts a reply, and starts a new discussion', async () => {
    const newReply = {
      id: 'rep-2',
      authorName: 'Alice',
      body: 'Thanks!',
      createdAt: '2026-12-10T12:10:00Z',
    };
    const createdDiscussion: Discussion = {
      id: 'disc-2',
      channelId: 'ch-1',
      authorName: 'Alice',
      title: 'Tickets',
      body: 'Gate B opens at 17:00',
      createdAt: '2026-12-10T13:00:00Z',
    };
    apiMock.reply.mockReturnValue(of(newReply));
    apiMock.createDiscussion.mockReturnValue(of(createdDiscussion));

    const fixture = await render();
    const page = fixture.componentInstance;

    page.openChannel(channelA);
    page.openDiscussion('disc-1');
    expect(page.detail()?.replies.length).toBe(1);

    page.replyBody = 'Thanks!';
    page.reply();
    expect(page.detail()?.replies.map((r) => r.id)).toEqual(['rep-1', 'rep-2']);

    page.discussionTitle = 'Tickets';
    page.discussionBody = 'Gate B opens at 17:00';
    page.createDiscussion();
    expect(apiMock.discussion).toHaveBeenCalledWith('disc-2');
  });

  it('ignores an older discussion response when switching discussions quickly', async () => {
    const slowDiscussion$ = new Subject<DiscussionDetail>();
    const fastDiscussion$ = new Subject<DiscussionDetail>();
    apiMock.discussion.mockImplementation((id: string) =>
      id === 'disc-1' ? slowDiscussion$ : fastDiscussion$,
    );

    const fixture = await render();
    const page = fixture.componentInstance;

    page.openChannel(channelA);
    page.openDiscussion('disc-1');
    page.openDiscussion('disc-2');

    fastDiscussion$.next({
      discussion: { ...discussion1, id: 'disc-2', title: 'Fast thread' },
      replies: [],
    });
    fastDiscussion$.complete();
    expect(page.detail()?.discussion.id).toBe('disc-2');

    slowDiscussion$.next(detail1);
    slowDiscussion$.complete();
    expect(page.detail()?.discussion.id).toBe('disc-2');
  });

  it('shows an error banner on failure and retries cleanly', async () => {
    apiMock.channels.mockReturnValueOnce(throwError(() => new Error('500')));

    const fixture = await render();
    const page = fixture.componentInstance;

    expect(page.error()).toBe(true);

    apiMock.channels.mockReturnValueOnce(
      of({ content: [channelA], page: 0, size: 20, totalElements: 1, totalPages: 1 }),
    );

    page.retry();
    expect(page.error()).toBe(false);
    expect(page.channels()).toEqual([channelA]);
  });

  it('opens own profile and another chat user profile, and ignores blank submissions', async () => {
    const fixture = await render();
    const page = fixture.componentInstance;
    const friendsPanel = {
      buildProfile: vi.fn((id: string, displayName: string) => ({
        id,
        displayName,
        image: null,
        anonymous: false,
      })),
    };

    page.openChatProfile({ id: 'user-me', displayName: 'Me' }, friendsPanel as never);
    expect(page.selectedProfile()).toEqual({
      id: 'user-me',
      displayName: 'Me',
      image: null,
      anonymous: false,
    });
    expect(friendsPanel.buildProfile).not.toHaveBeenCalled();

    page.openChatProfile({ id: 'user-bob', displayName: 'Bob' }, friendsPanel as never);
    expect(friendsPanel.buildProfile).toHaveBeenCalledWith('user-bob', 'Bob');
    expect(page.selectedProfile()?.id).toBe('user-bob');

    page.channelName = '   ';
    page.createChannel();
    expect(apiMock.createChannel).not.toHaveBeenCalled();

    page.discussionTitle = '   ';
    page.discussionBody = 'Body';
    page.createDiscussion();
    expect(apiMock.createDiscussion).not.toHaveBeenCalled();

    page.replyBody = '   ';
    page.reply();
    expect(apiMock.reply).not.toHaveBeenCalled();

    expect(page.formatDate('invalid-date')).toBe('');
  });

  it('explains that a channel name is already taken', async () => {
    const fixture = await render();
    const community = fixture.componentInstance;
    apiMock.createChannel.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 409 })));

    community.channelName = 'Fans';
    community.createChannel();
    fixture.detectChanges();

    const alert = fixture.nativeElement.querySelector('[role="alert"]') as HTMLElement;
    expect(alert.textContent).toContain('A channel with this name already exists');
    expect(community.channelName).toBe('Fans');
  });
});
