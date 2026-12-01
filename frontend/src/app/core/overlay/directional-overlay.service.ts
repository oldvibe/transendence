import { effect, inject, Injectable } from '@angular/core';
import { Overlay, OverlayConfig, OverlayRef } from '@angular/cdk/overlay';
import { LanguageService } from '@/core/services/language.service';

@Injectable({ providedIn: 'root' })
export class DirectionalOverlayService {
  private readonly overlay = inject(Overlay);
  private readonly language = inject(LanguageService);
  private readonly activeOverlays = new Set<OverlayRef>();

  constructor() {
    effect(() => {
      const direction = this.language.dir();
      for (const ref of this.activeOverlays) {
        ref.setDirection(direction);
        ref.updatePosition();
      }
    });
  }

  create(config?: OverlayConfig): OverlayRef {
    const ref = this.overlay.create({
      ...config,
      direction: this.language.dir()
    });

    ref.attachments().subscribe(() => {
      this.activeOverlays.add(ref);
      ref.setDirection(this.language.dir());
      ref.updatePosition();
    });
    ref.detachments().subscribe(() => this.activeOverlays.delete(ref));

    return ref;
  }
}
