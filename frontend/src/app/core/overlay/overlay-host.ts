// core/overlay/overlay-host.ts
import { Injectable, Injector, TemplateRef, ViewContainerRef, inject } from '@angular/core';
import { Overlay, OverlayRef } from '@angular/cdk/overlay';
import { ComponentPortal, ComponentType, TemplatePortal } from '@angular/cdk/portal';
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
    const { ref, handle } = this.create<ResultOf<C>>(profile);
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

  openTemplate<T>(
    template: TemplateRef<T>,
    viewContainerRef: ViewContainerRef,
    profile: OverlayProfile,
  ): OverlayHandle<void> {
    const { ref, handle } = this.create<void>(profile);
    ref.attach(new TemplatePortal(template, viewContainerRef));
    return handle;
  }

  private create<R>(profile: OverlayProfile): { ref: OverlayRef; handle: OverlayHandle<R> } {
    const ref = this.directionalOverlay.create(profile.config(this.overlay));
    const handle = new OverlayHandle<R>(ref, profile, done => {
      this.stack = this.stack.filter(h => h !== done);
    });
    this.stack.push(handle);

    const enabled = (trigger: Trigger) => profile.dismissOn.includes(trigger);

    if (enabled('backdrop')) {
      ref.backdropClick().subscribe(() => handle.close(undefined, 'user'));
    }
    if (enabled('outside')) {
      ref.outsidePointerEvents().subscribe(event => {
        if (!profile.ignoreOutsidePointer?.(event)) {
          handle.close(undefined, 'user');
        }
      });
    }
    if (enabled('escape')) {
      ref.keydownEvents()
        .pipe(filter(event => event.key === 'Escape'))
        .subscribe(event => {
          event.preventDefault();
          handle.close(undefined, 'escape');
        });
    }

    return { ref, handle };
  }

  closeAll(reason: CloseReason, only?: (handle: OverlayHandleBase) => boolean): void {
    [...this.stack]
      .reverse()
      .filter(handle => !only || only(handle))
      .forEach(handle => handle.close(undefined, reason));
  }
}
