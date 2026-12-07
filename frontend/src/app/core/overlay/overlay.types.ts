// core/overlay/overlay.types.ts
import { InjectionToken, WritableSignal } from '@angular/core';
import { Overlay, OverlayConfig } from '@angular/cdk/overlay';

export type CloseReason = 'user' | 'escape' | 'programmatic' | 'navigation' | 'session';
export type Trigger = 'escape' | 'backdrop' | 'outside';

export interface OverlayProfile {
  readonly config: (overlay: Overlay) => OverlayConfig;
  readonly dismissOn: readonly Trigger[];
  readonly closeOnNavigation: boolean;
  readonly ignoreOutsidePointer?: (event: MouseEvent) => boolean;
  readonly beforeClose?: (reason: CloseReason) => boolean;
}

export interface OverlayContract<TData, TResult> {
  readonly data: TData;
  readonly result: TResult;
}

export interface OverlayComponent {
  readonly contract: OverlayContract<unknown, unknown>;
}

export interface OverlayClosed<R> {
  readonly result: R | undefined;
  readonly reason: CloseReason;
}

export interface OverlayHandleBase {
  readonly profile: OverlayProfile;
  readonly busy: WritableSignal<boolean>;
  close(result?: unknown, reason?: CloseReason): boolean;
}

export const OVERLAY_HANDLE = new InjectionToken<OverlayHandleBase>('OVERLAY_HANDLE');
export const OVERLAY_DATA = new InjectionToken<unknown>('OVERLAY_DATA');
