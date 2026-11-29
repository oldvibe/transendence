// core/overlay/overlay-inject.ts
import { inject } from '@angular/core';
import { OverlayHandle } from './overlay-handle';
import { OVERLAY_DATA, OVERLAY_HANDLE, OverlayContract } from './overlay.types';

// The only two narrowing casts in the system: DI cannot carry generics.
export function injectOverlayHandle<C extends OverlayContract<unknown, unknown>>(): OverlayHandle<C['result']> {
  return inject(OVERLAY_HANDLE) as OverlayHandle<C['result']>;
}

export function injectOverlayData<C extends OverlayContract<unknown, unknown>>(): C['data'] {
  return inject(OVERLAY_DATA) as C['data'];
}
