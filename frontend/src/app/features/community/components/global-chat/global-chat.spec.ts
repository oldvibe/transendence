/**
 * Unit tests for `GlobalChat`.
 *
 * Uses a fake STOMP WebSocket client (`FakeStompClient`) so tests can simulate
 * connecting, receiving chat/presence frames, sending messages, and errors offline.
 */

import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Client } from '@stomp/stompjs';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { translocoTesting } from '@/testing/transloco-testing';
import { ChatMessage, CommunityService, PresenceEvent } from '../../community.service';
import { GlobalChat } from './global-chat';

class FakeStompClient {
  connected = false;
  beforeConnect?: () => void;
  onConnect?: () => void;
  onStompError?: () => void;
  onWebSocketClose?: () => void;
  onWebSocketError?: () => void;

  readonly subscriptions = new Map<string, (frame: { body: string }) => void>();
  readonly activate = vi.fn(() => {
    this.beforeConnect?.();
  });
  readonly deactivate = vi.fn(async () => {
    this.connected = false;
  });
  readonly publish = vi.fn();

  constructor(readonly brokerURL: string) {}

  subscribe(destination: string, callback: (frame: { body: string }) => void) {
    this.subscriptions.set(destination, callback);
    return {
      id: `sub-${destination}`,
      unsubscribe: () => this.subscriptions.delete(destination),
    };
  }

  triggerConnect(): void {
    this.connected = true;
    this.onConnect?.();
  }

  triggerMessage(destination: string, payload: unknown): void {
    const handler = this.subscriptions.get(destination);
    handler?.({ body: JSON.stringify(payload) });
  }
}

describe('GlobalChat', () => {
  let fakeClient: FakeStompClient;
  let historyMock: ReturnType<typeof vi.fn>;
  let onlineUsersMock: ReturnType<typeof vi.fn>;
  let setPresenceMock: ReturnType<typeof vi.fn>;
  let clearPresenceMock: ReturnType<typeof vi.fn>;
  let isOnlineMock: ReturnType<typeof vi.fn>;

  function makeMessage(id: string, createdAt: string, content = `msg-${id}`): ChatMessage {
    return {
      id,
      conversationId: 'conv-global',
      senderId: 'user-2',
      senderName: 'Bob',
      content,
      createdAt,
    };
  }

  async function render(): Promise<ComponentFixture<GlobalChat>> {
    vi.spyOn(GlobalChat.prototype as unknown as { createClient: (url: string) => Client }, 'createClient')
      .mockImplementation((url: string) => {
        fakeClient = new FakeStompClient(url);
        return fakeClient as unknown as Client;
      });

    TestBed.configureTestingModule({
      imports: [GlobalChat, translocoTesting()],
      providers: [
        {
          provide: CommunityService,
          useValue: {
            history: historyMock,
            onlineUsers: onlineUsersMock,
            setPresence: setPresenceMock,
            clearPresence: clearPresenceMock,
            isOnline: isOnlineMock,
          },
        },
      ],
    });

    const fixture = TestBed.createComponent(GlobalChat);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture;
  }

  beforeEach(() => {
    historyMock = vi.fn(() =>
      of({ content: [], page: 0, size: 50, totalElements: 0, totalPages: 0 }),
    );
    onlineUsersMock = vi.fn(() => of([]));
    setPresenceMock = vi.fn();
    clearPresenceMock = vi.fn();
    isOnlineMock = vi.fn(() => false);
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('marks users who were already online when it connects', async () => {
    const bob: PresenceEvent = { userId: 'user-2', displayName: 'Bob', status: 'ONLINE' };
    onlineUsersMock.mockReturnValue(of([bob]));
    await render();

    fakeClient.triggerConnect();

    expect(setPresenceMock).toHaveBeenCalledWith(bob);
  });

  it('connects to /ws, subscribes to chat and presence topics, and loads history', async () => {
    const fixture = await render();
    const chat = fixture.componentInstance;

    expect(fakeClient.brokerURL).toMatch(/^wss?:\/\/.*\/ws$/);
    expect(fakeClient.activate).toHaveBeenCalledTimes(1);
    expect(chat.status()).toBe('connecting');

    fakeClient.triggerConnect();
    fixture.detectChanges();

    expect(chat.status()).toBe('connected');
    expect(fakeClient.subscriptions.has('/topic/global-chat')).toBe(true);
    expect(fakeClient.subscriptions.has('/topic/global-presence')).toBe(true);
    expect(historyMock).toHaveBeenCalledWith(0);
  });

  it('forwards presence events from /topic/global-presence and clears on disconnect', async () => {
    const fixture = await render();
    fakeClient.triggerConnect();

    const onlineEvent: PresenceEvent = {
      userId: 'user-2',
      displayName: 'Bob',
      status: 'ONLINE',
    };
    fakeClient.triggerMessage('/topic/global-presence', onlineEvent);
    expect(setPresenceMock).toHaveBeenCalledWith(onlineEvent);

    fakeClient.onWebSocketClose?.();
    expect(clearPresenceMock).toHaveBeenCalled();

    fixture.destroy();
    expect(fakeClient.deactivate).toHaveBeenCalledTimes(1);
  });

  it('loads the latest page first and loads older messages when requested', async () => {
    const older = makeMessage('m-1', '2026-12-08T10:00:00Z', 'First');
    const newer = makeMessage('m-2', '2026-12-08T10:05:00Z', 'Latest');

    historyMock.mockImplementation((page: number) => {
      if (page === 0) {
        return of({ content: [older], page: 0, size: 50, totalElements: 2, totalPages: 2 });
      }
      return of({ content: [newer], page: 1, size: 50, totalElements: 2, totalPages: 2 });
    });

    const fixture = await render();
    fakeClient.triggerConnect();
    await fixture.whenStable();
    fixture.detectChanges();

    const chat = fixture.componentInstance;
    expect(chat.historyPage()).toBe(1);
    expect(chat.messages().map((m) => m.id)).toEqual(['m-2']);

    const olderButton = fixture.nativeElement.querySelector('button.secondary-button') as HTMLButtonElement;
    olderButton.click();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(chat.historyPage()).toBe(0);
    expect(chat.messages().map((m) => m.id)).toEqual(['m-1', 'm-2']);
  });

  it('adds incoming messages without duplicates and keeps them sorted', async () => {
    const first = makeMessage('m-1', '2026-12-08T10:00:00Z', 'One');
    historyMock.mockReturnValue(
      of({ content: [first], page: 0, size: 50, totalElements: 1, totalPages: 1 }),
    );

    const fixture = await render();
    fakeClient.triggerConnect();
    fixture.detectChanges();

    const third = makeMessage('m-3', '2026-12-08T10:10:00Z', 'Three');
    const second = makeMessage('m-2', '2026-12-08T10:05:00Z', 'Two');

    fakeClient.triggerMessage('/topic/global-chat', third);
    fakeClient.triggerMessage('/topic/global-chat', second);
    fakeClient.triggerMessage('/topic/global-chat', first);
    fixture.detectChanges();

    expect(fixture.componentInstance.messages().map((m) => m.id)).toEqual(['m-1', 'm-2', 'm-3']);
  });

  it('emits openProfile when clicking a sender in chat and distinguishes own messages', async () => {
    const first = makeMessage('m-1', '2026-12-08T10:00:00Z', 'Hello');
    historyMock.mockReturnValue(
      of({ content: [first], page: 0, size: 50, totalElements: 1, totalPages: 1 }),
    );

    const fixture = await render();
    fixture.componentRef.setInput('currentUserId', 'user-1');
    fakeClient.triggerConnect();
    fixture.detectChanges();

    const profileSpy = vi.fn();
    fixture.componentInstance.openProfile.subscribe(profileSpy);

    const senderButton = fixture.nativeElement.querySelector('.sender-profile-btn') as HTMLButtonElement;
    senderButton.click();

    expect(profileSpy).toHaveBeenCalledWith({ id: 'user-2', displayName: 'Bob' });
    expect(fixture.componentInstance.isOwnMessage('user-1')).toBe(true);
    expect(fixture.componentInstance.isOwnMessage('user-2')).toBe(false);
  });

  it('scrolls the chat box to the bottom when a new message arrives', async () => {
    vi.useFakeTimers();
    try {
      const fixture = await render();
      fakeClient.triggerConnect();
      fixture.detectChanges();

      const box = fixture.nativeElement.querySelector('.chat-messages') as HTMLElement;
      Object.defineProperty(box, 'scrollHeight', { value: 500, configurable: true });
      box.scrollTop = 0;

      fakeClient.triggerMessage('/topic/global-chat', makeMessage('m-9', '2026-12-08T12:00:00Z', 'Hi'));
      vi.runAllTimers();

      expect(box.scrollTop).toBe(500);
    } finally {
      vi.useRealTimers();
    }
  });

  it('validates and publishes trimmed messages to /app/chat/global', async () => {
    const fixture = await render();
    const chat = fixture.componentInstance;

    chat.message = 'Hello';
    chat.send();
    expect(fakeClient.publish).not.toHaveBeenCalled();

    fakeClient.triggerConnect();

    chat.message = '   ';
    chat.send();
    expect(fakeClient.publish).not.toHaveBeenCalled();

    chat.message = 'x'.repeat(2001);
    chat.send();
    expect(fakeClient.publish).not.toHaveBeenCalled();

    chat.message = '  Hello fans!  ';
    chat.send();
    expect(fakeClient.publish).toHaveBeenCalledWith({
      destination: '/app/chat/global',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ content: 'Hello fans!' }),
    });
    expect(chat.message).toBe('');
  });

  it('handles history errors, retry, disconnect, and reconnect', async () => {
    historyMock.mockReturnValueOnce(throwError(() => new Error('network error')));

    const fixture = await render();
    const chat = fixture.componentInstance;
    fakeClient.triggerConnect();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(chat.historyError()).toBe(true);

    const recovered = makeMessage('m-10', '2026-12-08T12:00:00Z', 'Back online');
    historyMock.mockReturnValueOnce(
      of({ content: [recovered], page: 0, size: 50, totalElements: 1, totalPages: 1 }),
    );

    chat.retryHistory();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(chat.historyError()).toBe(false);
    expect(chat.messages().map((m) => m.id)).toEqual(['m-10']);

    fakeClient.connected = false;
    fakeClient.onStompError?.();
    expect(chat.status()).toBe('disconnected');
    expect(chat.sendError()).toBe(true);

    historyMock.mockClear();
    historyMock.mockReturnValueOnce(
      of({ content: [recovered], page: 0, size: 50, totalElements: 1, totalPages: 1 }),
    );
    fakeClient.triggerConnect();
    expect(chat.status()).toBe('connected');
    expect(chat.sendError()).toBe(false);
    expect(historyMock).toHaveBeenCalledWith(0);
  });

  it('shows + Friend only for other users, emits addFriend, and handles malformed frames', async () => {
    const bobMsg = makeMessage('m-1', '2026-12-08T10:00:00Z', 'Hello');
    const ownMsg: ChatMessage = {
      id: 'm-2',
      conversationId: 'conv-global',
      senderId: 'user-1',
      senderName: 'Me',
      content: 'Hi back',
      createdAt: '2026-12-08T10:01:00Z',
    };
    historyMock.mockReturnValue(
      of({ content: [bobMsg, ownMsg], page: 0, size: 50, totalElements: 2, totalPages: 1 }),
    );

    const fixture = await render();
    fixture.componentRef.setInput('currentUserId', 'user-1');
    fixture.componentRef.setInput('avatarByUserId', { 'user-2': 'https://example.com/bob.png' });
    fakeClient.triggerConnect();
    fixture.detectChanges();

    const addSpy = vi.fn();
    fixture.componentInstance.addFriend.subscribe(addSpy);

    const addButtons = fixture.nativeElement.querySelectorAll('.link-button') as NodeListOf<HTMLButtonElement>;
    expect(addButtons.length).toBe(1);
    addButtons[0].click();
    expect(addSpy).toHaveBeenCalledWith('user-2');

    expect(fixture.componentInstance.avatarFor('user-2')).toBe('https://example.com/bob.png');
    expect(fixture.componentInstance.avatarFor('unknown')).toBeNull();
    expect(fixture.componentInstance.initialFor(' bob')).toBe('B');
    expect(fixture.componentInstance.formatTime('invalid-date')).toBe('');

    // Malformed JSON frame on /topic/global-chat sets sendError.
    const chatHandler = fakeClient.subscriptions.get('/topic/global-chat');
    chatHandler?.({ body: '{not-json' });
    expect(fixture.componentInstance.sendError()).toBe(true);
  });

  it('hides + Friend when the sender is already a friend or has a pending request', async () => {
    const bobMsg = makeMessage('m-1', '2026-12-08T10:00:00Z', 'Hello');
    const carolMsg: ChatMessage = {
      id: 'm-2',
      conversationId: 'conv-global',
      senderId: 'user-3',
      senderName: 'Carol',
      content: 'Hey there',
      createdAt: '2026-12-08T10:01:00Z',
    };
    const daveMsg: ChatMessage = {
      id: 'm-3',
      conversationId: 'conv-global',
      senderId: 'user-4',
      senderName: 'Dave',
      content: 'Nice match',
      createdAt: '2026-12-08T10:02:00Z',
    };

    historyMock.mockReturnValue(
      of({
        content: [bobMsg, carolMsg, daveMsg],
        page: 0,
        size: 50,
        totalElements: 3,
        totalPages: 1,
      }),
    );

    const fixture = await render();
    fixture.componentRef.setInput('currentUserId', 'user-1');
    fixture.componentRef.setInput('relationByUserId', {
      'user-2': 'FRIEND',
      'user-3': 'SENT',
    });
    fakeClient.triggerConnect();
    fixture.detectChanges();

    expect(fixture.componentInstance.canAddFriend('user-2')).toBe(false);
    expect(fixture.componentInstance.canAddFriend('user-3')).toBe(false);
    expect(fixture.componentInstance.canAddFriend('user-4')).toBe(true);

    const addButtons = fixture.nativeElement.querySelectorAll('.link-button') as NodeListOf<HTMLButtonElement>;
    expect(addButtons.length).toBe(1);
  });
});
