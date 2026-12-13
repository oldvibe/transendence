// core/overlay/overlay-profiles.ts
import { ElementRef } from '@angular/core';
import { OverlayProfile } from './overlay.types';

export const modalProfile = (): OverlayProfile => ({
  config: overlay => ({
    hasBackdrop: true,
    backdropClass: 'cdk-overlay-dark-backdrop',
    panelClass: 'app-modal-panel',
    positionStrategy: overlay.position().global().centerHorizontally().centerVertically(),
    scrollStrategy: overlay.scrollStrategies.block(),
  }),
  dismissOn: ['escape', 'backdrop'],
  closeOnNavigation: true,
});

export const dropdownProfile = (
  origin: ElementRef<HTMLElement>,
  alignment: 'start' | 'end' = 'start',
  panelClass: string[] = [],
): OverlayProfile => ({
  config: overlay => ({
    hasBackdrop: false,
    panelClass: ['app-dropdown-overlay-pane', ...panelClass],
    positionStrategy: overlay
      .position()
      .flexibleConnectedTo(origin)
      .withPositions([
        {
          originX: alignment,
          originY: 'bottom',
          overlayX: alignment,
          overlayY: 'top',
          offsetY: 8,
        },
        {
          originX: alignment === 'start' ? 'end' : 'start',
          originY: 'bottom',
          overlayX: alignment === 'start' ? 'end' : 'start',
          overlayY: 'top',
          offsetY: 8,
        },
        {
          originX: alignment,
          originY: 'top',
          overlayX: alignment,
          overlayY: 'bottom',
          offsetY: -8,
        },
        {
          originX: alignment === 'start' ? 'end' : 'start',
          originY: 'top',
          overlayX: alignment === 'start' ? 'end' : 'start',
          overlayY: 'bottom',
          offsetY: -8,
        },
      ])
      .withPush(true)
      .withViewportMargin(8),
    scrollStrategy: overlay.scrollStrategies.reposition(),
  }),
  dismissOn: ['escape', 'outside'],
  closeOnNavigation: true,
  ignoreOutsidePointer: event => event.composedPath().includes(origin.nativeElement),
});

export const toastProfile = (): OverlayProfile => ({
  config: overlay => ({
    hasBackdrop: false,
    positionStrategy: overlay.position().global().top('16px').centerHorizontally(),
    scrollStrategy: overlay.scrollStrategies.noop(),
  }),
  dismissOn: [],
  closeOnNavigation: false,
});
