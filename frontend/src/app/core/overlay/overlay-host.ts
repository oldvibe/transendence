// core/overlay/overlay-host.ts
import { Injectable, Injector, inject } from '@angular/core';
import { Overlay } from '@angular/cdk/overlay';
import { ComponentPortal, ComponentType } from '@angular/cdk/portal';
import { NavigationStart, Router } from '@angular/router';
import { filter } from 'rxjs';
import { OverlayHandle } from './overlay-handle';
import { DirectionalOverlayService } from './directional-overlay.service';
import {
  CloseReason, OVERLAY_DATA, OVERLAY_HANDLE, OverlayComponent, OverlayHandleBase, OverlayProfile, Trigger,
} from './overlay.types';

type DataOf<C extends OverlayComponent> = C['contract']['data'];
type ResultOf<C extends OverlayComponent> = C['contract']['result'];

@Injectable({ providedIn: 'root' })
export class OverlayHost {
  private readonly overlay = inject(Overlay);
  private readonly directionalOverlay = inject(DirectionalOverlayService);
  private readonly injector = inject(Injector);
  private stack: OverlayHandleBase[] = [];

  constructor() {
    inject(Router).events
      .pipe(filter(event => event instanceof NavigationStart))
      .subscribe(() => this.closeAll('navigation', h => h.profile.closeOnNavigation));
  }

  open<C extends OverlayComponent>(
    component: ComponentType<C>,
    profile: OverlayProfile,
    data: DataOf<C>,
  ): OverlayHandle<ResultOf<C>> {
    const ref = this.directionalOverlay.create(profile.config(this.overlay));
    const handle = new OverlayHandle<ResultOf<C>>(ref, profile, done => {
      this.stack = this.stack.filter(h => h !== done);
    });
    this.stack.push(handle);

    const enabled = (trigger: Trigger) => profile.dismissOn.includes(trigger);

    if (enabled('backdrop')) {
      ref.backdropClick().subscribe(() => handle.close(undefined, 'user'));
    }
    if (enabled('outside')) {
      ref.outsidePointerEvents().subscribe(() => handle.close(undefined, 'user'));
    }
    if (enabled('escape')) {
      ref.keydownEvents()
        .pipe(filter(event => event.key === 'Escape'))
        .subscribe(event => {
          event.preventDefault();
          handle.close(undefined, 'user');
        });
    }

    const injector = Injector.create({
      parent: this.injector,
      providers: [
        { provide: OVERLAY_HANDLE, useValue: handle },
        { provide: OVERLAY_DATA, useValue: data },
      ],
    });
    ref.attach(new ComponentPortal(component, null, injector));

    return handle;
  }

  closeAll(reason: CloseReason, only?: (handle: OverlayHandleBase) => boolean): void {
    [...this.stack]
      .reverse()
      .filter(handle => !only || only(handle))
      .forEach(handle => handle.close(undefined, reason));
  }
}
