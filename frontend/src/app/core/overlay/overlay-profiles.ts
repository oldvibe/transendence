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

export const dropdownProfile = (origin: ElementRef<HTMLElement>): OverlayProfile => ({
  config: overlay => ({
    hasBackdrop: false,
    positionStrategy: overlay
      .position()
      .flexibleConnectedTo(origin)
      .withPositions([
        { originX: 'end', originY: 'bottom', overlayX: 'end', overlayY: 'top' },
        { originX: 'end', originY: 'top', overlayX: 'end', overlayY: 'bottom' },
      ]),
    scrollStrategy: overlay.scrollStrategies.reposition(),
  }),
  dismissOn: ['escape', 'outside'],
  closeOnNavigation: true,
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
