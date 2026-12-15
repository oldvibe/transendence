/**
 * Unit tests for `FriendsPanel`.
 *
 * Verifies loading friends/requests, sending/accepting/rejecting/removing friendships,
 * building profile summaries, computing relationship states, error translation, and polling.
 */

import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { CommunityService } from '../../community.service';
import {
  FriendRequestResponse,
  FriendResponse,
  FriendsService,
} from '../../friends.service';
import { translocoTesting } from '@/testing/transloco-testing';
import { FriendsPanel } from './friends-panel';

describe('FriendsPanel', () => {
  let friendsMock: {
    getFriends: ReturnType<typeof vi.fn>;
    getReceivedRequests: ReturnType<typeof vi.fn>;
    getSentRequests: ReturnType<typeof vi.fn>;
    sendRequest: ReturnType<typeof vi.fn>;
    acceptRequest: ReturnType<typeof vi.fn>;
    rejectRequest: ReturnType<typeof vi.fn>;
    removeFriend: ReturnType<typeof vi.fn>;
  };
  let communityMock: { isOnline: ReturnType<typeof vi.fn> };

  const alice: FriendResponse = {
    id: 'user-alice',
    displayName: 'Alice',
    image: null,
    anonymous: false,
    createdAt: '2026-12-08T14:00:00Z',
  };

  const incomingBob: FriendRequestResponse = {
    id: 'req-bob',
    requester: { id: 'user-bob', displayName: 'Bob', image: null, anonymous: false },
    addressee: { id: 'user-me', displayName: 'Me', image: null, anonymous: false },
    status: 'PENDING',
    createdAt: '2026-12-08T14:10:00Z',
    updatedAt: '2026-12-08T14:10:00Z',
  };

  const sentCarol: FriendRequestResponse = {
    id: 'req-carol',
    requester: { id: 'user-me', displayName: 'Me', image: null, anonymous: false },
    addressee: { id: 'user-carol', displayName: 'Carol', image: null, anonymous: false },
    status: 'PENDING',
    createdAt: '2026-12-08T14:20:00Z',
    updatedAt: '2026-12-08T14:20:00Z',
  };

  async function render(): Promise<ComponentFixture<FriendsPanel>> {
    TestBed.configureTestingModule({
      imports: [FriendsPanel, translocoTesting()],
      providers: [
        { provide: FriendsService, useValue: friendsMock },
        { provide: CommunityService, useValue: communityMock },
      ],
    });

    const fixture = TestBed.createComponent(FriendsPanel);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture;
  }

  beforeEach(() => {
    friendsMock = {
      getFriends: vi.fn(() => of([alice])),
      getReceivedRequests: vi.fn(() => of([incomingBob])),
      getSentRequests: vi.fn(() => of([sentCarol])),
      sendRequest: vi.fn(),
      acceptRequest: vi.fn(),
      rejectRequest: vi.fn(),
      removeFriend: vi.fn(() => of(void 0)),
    };
    communityMock = {
      isOnline: vi.fn((id: string) => id === 'user-alice'),
    };
  });

  it('loads friends, received requests, sent requests, and live presence', async () => {
    const fixture = await render();
    const panel = fixture.componentInstance;

    expect(panel.friends()).toEqual([alice]);
    expect(panel.received()).toEqual([incomingBob]);
    expect(panel.sent()).toEqual([sentCarol]);
    expect(panel.isOnline('user-alice')).toBe(true);
    expect(fixture.nativeElement.textContent).toContain('Alice');
    expect(fixture.nativeElement.textContent).toContain('Online');

    const profileSpy = vi.fn();
    panel.openProfile.subscribe(profileSpy);
    const friendButton = fixture.nativeElement.querySelector('.friend-profile-btn') as HTMLButtonElement;
    friendButton.click();
    expect(profileSpy).toHaveBeenCalledWith({
      id: 'user-alice',
      displayName: 'Alice',
      image: null,
      anonymous: false,
      createdAt: '2026-12-08T14:00:00Z',
    });

    expect(fixture.nativeElement.querySelector('#friend-user-id')).toBeNull();
    expect(fixture.nativeElement.querySelectorAll('[role="tab"]').length).toBe(2);

    panel.activeTab.set('requests');
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Bob');
    expect(fixture.nativeElement.textContent).toContain('Carol');
  });

  it('sends a friend request and reloads sent requests', async () => {
    friendsMock.sendRequest.mockReturnValue(of(sentCarol));

    const fixture = await render();
    const panel = fixture.componentInstance;

    panel.sendRequest('user-carol');

    expect(friendsMock.sendRequest).toHaveBeenCalledWith('user-carol');
    expect(panel.statusMessage()).toContain('Carol');
    expect(friendsMock.getSentRequests).toHaveBeenCalledTimes(2);
  });

  it('accepts and rejects received requests and removes friends', async () => {
    const bobFriend: FriendResponse = {
      id: 'user-bob',
      displayName: 'Bob',
      image: null,
      anonymous: false,
      createdAt: '2026-12-08T14:10:00Z',
    };
    friendsMock.acceptRequest.mockReturnValue(of(bobFriend));
    friendsMock.rejectRequest.mockReturnValue(of({ ...incomingBob, status: 'REJECTED' }));

    const fixture = await render();
    const panel = fixture.componentInstance;

    panel.accept(incomingBob);
    expect(friendsMock.acceptRequest).toHaveBeenCalledWith('req-bob');
    expect(panel.received()).toEqual([]);
    expect(panel.friends().map((f) => f.id)).toEqual(['user-bob', 'user-alice']);

    panel.remove(bobFriend);
    expect(friendsMock.removeFriend).toHaveBeenCalledWith('user-bob');
    expect(panel.friends().map((f) => f.id)).toEqual(['user-alice']);

    panel.received.set([incomingBob]);
    panel.reject(incomingBob);
    expect(friendsMock.rejectRequest).toHaveBeenCalledWith('req-bob');
    expect(panel.received()).toEqual([]);
  });

  it('keeps pending relations when the request lists are filtered', async () => {
    friendsMock.getReceivedRequests.mockImplementation((status: string) =>
      of(status === 'PENDING' ? [incomingBob] : []),
    );
    friendsMock.getSentRequests.mockImplementation((status: string) =>
      of(status === 'PENDING' ? [sentCarol] : []),
    );
    friendsMock.acceptRequest.mockReturnValue(of({ ...alice, id: 'user-bob', displayName: 'Bob' }));
    const panel = (await render()).componentInstance;

    panel.receivedFilter = 'REJECTED';
    panel.loadReceived();
    panel.sentFilter = 'REJECTED';
    panel.loadSent();

    expect(panel.received()).toEqual([]);
    expect(panel.sent()).toEqual([]);
    expect(panel.relationFor('user-carol', 'user-me')).toBe('SENT');
    expect(panel.relationFor('user-bob', 'user-me')).toBe('RECEIVED');

    panel.acceptByUserId('user-bob');
    expect(friendsMock.acceptRequest).toHaveBeenCalledWith('req-bob');
    expect(panel.relationFor('user-bob', 'user-me')).toBe('FRIEND');
  });

  it('shows a translated message when a friend request fails', async () => {
    friendsMock.sendRequest.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 409,
            error: { message: 'userId: a friend request already exists' },
          }),
      ),
    );

    const fixture = await render();
    const panel = fixture.componentInstance;

    panel.sendRequest('user-carol');
    expect(panel.errorMessage()).toBe('You are already friends, or a request is already pending.');
  });

  it('automatically polls for new friend requests without refreshing the page', async () => {
    vi.useFakeTimers();
    try {
      const fixture = await render();
      const panel = fixture.componentInstance;
      expect(friendsMock.getReceivedRequests).toHaveBeenCalledTimes(1);

      const newRequest: FriendRequestResponse = {
        ...incomingBob,
        id: 'req-new',
        requester: { id: 'user-dave', displayName: 'Dave', image: null, anonymous: false },
      };
      friendsMock.getReceivedRequests.mockReturnValue(of([newRequest, incomingBob]));

      vi.advanceTimersByTime(5000);
      expect(friendsMock.getReceivedRequests).toHaveBeenCalledTimes(2);
      expect(panel.received().map((r) => r.id)).toEqual(['req-new', 'req-bob']);

      fixture.destroy();
      vi.advanceTimersByTime(5000);
      expect(friendsMock.getReceivedRequests).toHaveBeenCalledTimes(2);
    } finally {
      vi.useRealTimers();
    }
  });

  it('computes relationships, builds profiles, builds avatar map, and handles by-userId helpers', async () => {
    const bobFriend: FriendResponse = {
      id: 'user-bob',
      displayName: 'Bob',
      image: null,
      anonymous: false,
      createdAt: '2026-12-08T14:10:00Z',
    };
    friendsMock.acceptRequest.mockReturnValue(of(bobFriend));
    friendsMock.rejectRequest.mockReturnValue(of({ ...incomingBob, status: 'REJECTED' }));

    const fixture = await render();
    const panel = fixture.componentInstance;

    expect(panel.relationFor('user-me', 'user-me')).toBe('SELF');
    expect(panel.relationFor('user-alice', 'user-me')).toBe('FRIEND');
    expect(panel.relationFor('user-bob', 'user-me')).toBe('RECEIVED');
    expect(panel.relationFor('user-carol', 'user-me')).toBe('SENT');
    expect(panel.relationFor('user-stranger', 'user-me')).toBe('NONE');

    expect(panel.avatarMap()).toEqual({ 'user-alice': null });
    expect(panel.buildProfile('user-alice', 'Alice').createdAt).toBe('2026-12-08T14:00:00Z');
    expect(panel.buildProfile('user-bob', 'Bob').id).toBe('user-bob');
    expect(panel.buildProfile('user-carol', 'Carol').id).toBe('user-carol');
    expect(panel.buildProfile('user-stranger', 'Stranger')).toEqual({
      id: 'user-stranger',
      displayName: 'Stranger',
      image: null,
      anonymous: false,
    });

    panel.acceptByUserId('user-bob');
    expect(friendsMock.acceptRequest).toHaveBeenCalledWith('req-bob');

    panel.loadReceived();
    panel.rejectByUserId('user-bob');
    expect(friendsMock.rejectRequest).toHaveBeenCalledWith('req-bob');
  });

  it('shows translated errors for 404 and load failures', async () => {
    friendsMock.getFriends.mockReturnValueOnce(throwError(() => new Error('network')));
    const fixture = await render();
    const panel = fixture.componentInstance;

    expect(panel.errorMessage()).toBe('Friends could not be loaded.');

    friendsMock.sendRequest.mockReturnValueOnce(
      throwError(() => new HttpErrorResponse({ status: 404 })),
    );
    panel.sendRequest('missing-user');
    expect(panel.errorMessage()).toBe('This user or request no longer exists.');
  });

  it('updates relationMap from sent pending requests to FRIEND after acceptance', async () => {
    const fixture = await render();
    const panel = fixture.componentInstance;

    expect(panel.relationMap()).toEqual({
      'user-alice': 'FRIEND',
      'user-bob': 'RECEIVED',
      'user-carol': 'SENT',
    });

    // Once Carol accepts and appears in friends, relationMap updates her to FRIEND.
    friendsMock.getFriends.mockReturnValueOnce(
      of([
        alice,
        {
          id: 'user-carol',
          displayName: 'Carol',
          image: null,
          anonymous: false,
          createdAt: '2026-12-08T15:00:00Z',
        },
      ]),
    );
    friendsMock.getSentRequests.mockReturnValueOnce(of([]));
    panel.loadAll();
    expect(panel.relationMap()['user-carol']).toBe('FRIEND');
  });
});
