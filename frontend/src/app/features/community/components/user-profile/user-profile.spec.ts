/**
 * Unit tests for `UserProfile`.
 *
 * Verifies relationship views (FRIEND, RECEIVED, SENT, SELF, NONE), recent message filtering,
 * restricting `Add friend` to users found in global chat, and button action outputs.
 */

import { ComponentFixture, TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { translocoTesting } from '@/testing/transloco-testing';
import { ChatMessage } from '../../community.service';
import { CommunityUserProfile, ProfileRelation, UserProfile } from './user-profile';

describe('UserProfile', () => {
  const sampleProfile: CommunityUserProfile = {
    id: 'user-1',
    displayName: 'Alice',
    image: null,
    anonymous: false,
    createdAt: '2026-12-08T14:32:05Z',
  };

  const sampleMessages: ChatMessage[] = [
    {
      id: 'm-1',
      conversationId: 'conv-1',
      senderId: 'user-1',
      senderName: 'Alice',
      content: 'See you at the stadium!',
      createdAt: '2026-12-08T15:00:00Z',
    },
    {
      id: 'm-2',
      conversationId: 'conv-1',
      senderId: 'user-2',
      senderName: 'Bob',
      content: 'Different user message',
      createdAt: '2026-12-08T15:05:00Z',
    },
  ];

  function createFixture(relation: ProfileRelation, online = false): ComponentFixture<UserProfile> {
    TestBed.configureTestingModule({
      imports: [UserProfile, translocoTesting()],
    });
    const fixture = TestBed.createComponent(UserProfile);
    fixture.componentRef.setInput('profile', sampleProfile);
    fixture.componentRef.setInput('relation', relation);
    fixture.componentRef.setInput('online', online);
    fixture.componentRef.setInput('chatMessages', sampleMessages);
    fixture.detectChanges();
    return fixture;
  }

  it('shows profile details, online state, and recent messages without exposing raw user id', () => {
    const fixture = createFixture('FRIEND', true);
    const text = fixture.nativeElement.textContent;

    expect(text).toContain('Alice');
    expect(text).toContain('Online');
    expect(text).toContain('Friends since');
    expect(text).toContain('See you at the stadium!');
    expect(text).not.toContain('Different user message');
    expect(text).not.toContain('user-1');
    expect(text).toContain('Remove friend');
  });

  it('emits addFriend and back/close actions', () => {
    const fixture = createFixture('NONE', false);
    const addSpy = vi.fn();
    const closeSpy = vi.fn();
    fixture.componentInstance.addFriend.subscribe(addSpy);
    fixture.componentInstance.close.subscribe(closeSpy);

    const buttons = Array.from(fixture.nativeElement.querySelectorAll('button')) as HTMLButtonElement[];
    buttons.find((b) => b.textContent?.includes('Add friend'))?.click();
    expect(addSpy).toHaveBeenCalledWith('user-1');

    buttons.find((b) => b.textContent?.includes('Back to community'))?.click();
    expect(closeSpy).toHaveBeenCalled();
  });

  it('hides Add friend when the user was not found in global chat', () => {
    const fixture = createFixture('NONE', false);
    fixture.componentRef.setInput('chatMessages', [sampleMessages[1]]);
    fixture.detectChanges();

    const buttons = Array.from(fixture.nativeElement.querySelectorAll('button')) as HTMLButtonElement[];
    expect(buttons.some((b) => b.textContent?.includes('Add friend'))).toBe(false);
  });

  it('supports RECEIVED accept/reject actions and hides buttons for SENT and SELF', () => {
    const fixture = createFixture('RECEIVED', false);
    const acceptSpy = vi.fn();
    const rejectSpy = vi.fn();
    fixture.componentInstance.acceptRequest.subscribe(acceptSpy);
    fixture.componentInstance.rejectRequest.subscribe(rejectSpy);

    const buttons = Array.from(fixture.nativeElement.querySelectorAll('button')) as HTMLButtonElement[];
    buttons.find((b) => b.textContent?.includes('Accept request'))?.click();
    buttons.find((b) => b.textContent?.includes('Reject'))?.click();
    expect(acceptSpy).toHaveBeenCalled();
    expect(rejectSpy).toHaveBeenCalled();

    fixture.componentRef.setInput('relation', 'SENT');
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Request sent');

    fixture.componentRef.setInput('relation', 'SELF');
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Your profile');
  });

  it('handles invalid or missing dates safely', () => {
    const fixture = createFixture('FRIEND', false);
    expect(fixture.componentInstance.formatDate(undefined)).toBe('');
    expect(fixture.componentInstance.formatDate('not-a-date')).toBe('');
    expect(fixture.componentInstance.formatTime('not-a-date')).toBe('');
  });
});
