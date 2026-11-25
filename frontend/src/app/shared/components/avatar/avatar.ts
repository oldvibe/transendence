
import { Component, computed, effect, input, signal } from '@angular/core';

export type AvatarLoading = 'eager' | 'lazy';


const DEFAULT_AVATAR_SIZE = 50;

@Component({
  selector: 'app-avatar',
  templateUrl: './avatar.html',
  styleUrl: './avatar.scss',
})
export class Avatar {
  readonly src = input<string | null>(null);
  readonly displayName = input.required<string>();
  readonly alt = input<string>('');
  readonly size = input<number | string>(DEFAULT_AVATAR_SIZE);
  readonly loading = input<AvatarLoading>('lazy');
  readonly eager = input(false);

  readonly imageFailed = signal(false);

  readonly effectiveSrc = computed(() => {
    const value = this.src()?.trim();
    return value && !this.imageFailed() ? value : null;
  });

  readonly sizeInPixels = computed(() => {
    const value = this.size();
    if (typeof value === 'number') {
      return Number.isFinite(value) && value > 0 ? value : DEFAULT_AVATAR_SIZE;
    }

    const parsed = Number.parseFloat(value);
    return Number.isFinite(parsed) && parsed > 0 ? parsed : DEFAULT_AVATAR_SIZE;
  });

  readonly resolvedLoading = computed<AvatarLoading>(() =>
    this.eager() ? 'eager' : this.loading()
  );

  readonly initials = computed(() => {
    const words = this.displayName()
      .trim()
      .split(/\s+/)
      .filter(Boolean);

    if (words.length === 0) {
      return 'AM';
    }

    return words
      .slice(0, 2)
      .map((word) => Array.from(word)[0]?.toUpperCase() ?? '')
      .join('');
  });

  constructor() {
    effect(() => {
      this.src();
      this.imageFailed.set(false);
    });
  }

  onImageError() {
    this.imageFailed.set(true);
  }
}
