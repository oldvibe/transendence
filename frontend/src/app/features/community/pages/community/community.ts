import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { TranslocoDirective } from '@jsverse/transloco';
import { City } from '@/features/cities/city.model';
import { PageResponse } from '@/shared/models/page-response';
import { Channel, CommunityService, Discussion, DiscussionDetail } from '../../community.service';
import { GlobalChat } from '../../components/global-chat/global-chat';

@Component({ selector: 'app-community', templateUrl: './community.html', styleUrl: './community.scss', imports: [FormsModule, TranslocoDirective, GlobalChat] })
export class Community implements OnInit {
  private readonly api = inject(CommunityService);
  private readonly http = inject(HttpClient);
  private readonly destroyRef = inject(DestroyRef);
  readonly channels = signal<Channel[]>([]);
  readonly cities = signal<City[]>([]);
  readonly selected = signal<Channel | null>(null);
  readonly discussions = signal<Discussion[]>([]);
  readonly detail = signal<DiscussionDetail | null>(null);
  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly error = signal(false);
  readonly detailLoading = signal(false);
  channelPage = 0; channelPages = 0; discussionPage = 0; discussionPages = 0;
  channelName = ''; channelDescription = ''; cityId = ''; discussionTitle = ''; discussionBody = ''; replyBody = '';

  ngOnInit(): void {
    this.loadChannels();
    this.http.get<PageResponse<City>>('/api/v1/cities', { params: { size: 100 } }).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({ next: p => this.cities.set(p.content), error: () => this.error.set(true) });
  }
  loadChannels(page = this.channelPage): void {
    this.error.set(false); this.loading.set(true);
    this.api.channels(page).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: p => { this.channels.set(p.content); this.channelPage = p.page; this.channelPages = p.totalPages; this.loading.set(false); },
      error: () => { this.error.set(true); this.loading.set(false); },
    });
  }
  createChannel(): void {
    if (this.busy() || !this.channelName.trim()) return;
    this.busy.set(true); this.error.set(false);
    this.api.createChannel(this.channelName, this.channelDescription, this.cityId).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: channel => { this.busy.set(false); this.channelName = ''; this.channelDescription = ''; this.cityId = ''; this.loadChannels(0); this.openChannel(channel); },
      error: () => { this.busy.set(false); this.error.set(true); },
    });
  }
  membership(channel: Channel): void {
    if (this.busy()) return;
    this.busy.set(true); this.error.set(false);
    (channel.joined ? this.api.leave(channel.id) : this.api.join(channel.id)).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => { this.busy.set(false); const updated = { ...channel, joined: !channel.joined }; this.channels.update(items => items.map(item => item.id === channel.id ? updated : item)); this.openChannel(updated); },
      error: () => { this.busy.set(false); this.error.set(true); },
    });
  }
  openChannel(channel: Channel, page = 0): void {
    this.selected.set(channel); this.detail.set(null); this.discussions.set([]); this.discussionPage = page;
    if (!channel.joined) return;
    this.detailLoading.set(true); this.error.set(false);
    this.api.discussions(channel.id, page).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: p => { if (this.selected()?.id !== channel.id) return; this.discussions.set(p.content); this.discussionPage = p.page; this.discussionPages = p.totalPages; this.detailLoading.set(false); },
      error: () => { if (this.selected()?.id === channel.id) { this.error.set(true); this.detailLoading.set(false); } },
    });
  }
  createDiscussion(): void {
    const channel = this.selected(); if (!channel?.joined || this.busy() || !this.discussionTitle.trim() || !this.discussionBody.trim()) return;
    this.busy.set(true); this.error.set(false);
    this.api.createDiscussion(channel.id, this.discussionTitle, this.discussionBody).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: discussion => { this.busy.set(false); this.discussionTitle = ''; this.discussionBody = ''; if (this.selected()?.id === channel.id) { this.openChannel(channel); this.openDiscussion(discussion.id); } },
      error: () => { this.busy.set(false); this.error.set(true); },
    });
  }
  openDiscussion(id: string): void {
    const channelId = this.selected()?.id; this.detailLoading.set(true); this.error.set(false);
    this.api.discussion(id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: detail => { if (this.selected()?.id === channelId) { this.detail.set(detail); this.detailLoading.set(false); } },
      error: () => { if (this.selected()?.id === channelId) { this.error.set(true); this.detailLoading.set(false); } },
    });
  }
  reply(): void {
    const detail = this.detail(); if (!detail || this.busy() || !this.replyBody.trim()) return;
    this.busy.set(true); this.error.set(false);
    this.api.reply(detail.discussion.id, this.replyBody).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: reply => { this.busy.set(false); this.replyBody = ''; if (this.detail()?.discussion.id === detail.discussion.id) this.detail.update(current => current ? { ...current, replies: [...current.replies, reply] } : current); },
      error: () => { this.busy.set(false); this.error.set(true); },
    });
  }
}
