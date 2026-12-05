// core/overlay/overlay-handle.ts
import { signal } from '@angular/core';
import { OverlayRef } from '@angular/cdk/overlay';
import { Observable, Subject } from 'rxjs';
import { CloseReason, OverlayClosed, OverlayHandleBase, OverlayProfile } from './overlay.types';

export class OverlayHandle<R> implements OverlayHandleBase {
  readonly busy = signal(false);

  private readonly closedSubject = new Subject<OverlayClosed<R>>();
  readonly closed: Observable<OverlayClosed<R>> = this.closedSubject.asObservable();
  private isClosed = false;

  constructor(
    private readonly ref: OverlayRef,
    readonly profile: OverlayProfile,
    private readonly onDispose: (handle: OverlayHandleBase) => void,
  ) {}

  close(result?: R, reason: CloseReason = 'programmatic'): boolean {
    if (this.isClosed) return false;

    const gated = reason === 'user' || reason === 'escape';
    if (gated && (this.busy() || this.profile.beforeClose?.(reason) === false)) return false;

    this.isClosed = true;
    this.ref.dispose();
    this.onDispose(this);
    this.closedSubject.next({ result, reason });
    this.closedSubject.complete();
    return true;
  }
}
