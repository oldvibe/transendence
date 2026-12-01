import { Component, ElementRef, inject, input, OnDestroy, signal, TemplateRef, ViewChild, ViewContainerRef } from '@angular/core';
import { Overlay, OverlayRef } from '@angular/cdk/overlay';
import { TemplatePortal } from '@angular/cdk/portal';
import { RouterLink } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { TranslocoDirective } from '@jsverse/transloco';
import { NavLink } from '@/shared/models/nav.types';
import { DirectionalOverlayService } from '@/core/overlay/directional-overlay.service';

@Component({
  selector: 'app-dropdown',
  templateUrl: './dropdown.html',
  styleUrl: './dropdown.scss',
  imports: [MatIconModule, RouterLink, TranslocoDirective],
  standalone: true
})

export class Dropdown implements OnDestroy {
  readonly links = input<NavLink[]>([]);

  readonly target = input<string>('');

  readonly isOpen = signal(false);

  private readonly host = inject(ElementRef<HTMLElement>);
  private readonly overlay = inject(Overlay);
  private readonly directionalOverlay = inject(DirectionalOverlayService);
  private readonly viewContainerRef = inject(ViewContainerRef);
  private overlayRef: OverlayRef | null = null;

  @ViewChild('dropdownPanel', { static: true })
  private dropdownPanel!: TemplateRef<unknown>;

  toggle(): void {
    if (this.overlayRef) {
      this.close();
      return;
    }

    const positionStrategy = this.overlay.position()
      .flexibleConnectedTo(this.host.nativeElement)
      .withPositions([
        { originX: 'start', originY: 'bottom', overlayX: 'start', overlayY: 'top' },
        { originX: 'end', originY: 'bottom', overlayX: 'end', overlayY: 'top' },
        { originX: 'start', originY: 'top', overlayX: 'start', overlayY: 'bottom' },
        { originX: 'end', originY: 'top', overlayX: 'end', overlayY: 'bottom' }
      ])
      .withPush(true);

    this.overlayRef = this.directionalOverlay.create({
      hasBackdrop: true,
      backdropClass: 'cdk-overlay-transparent-backdrop',
      positionStrategy,
      scrollStrategy: this.overlay.scrollStrategies.block()
    });

    this.overlayRef.backdropClick().subscribe(() => this.close());
    this.overlayRef.attach(new TemplatePortal(this.dropdownPanel, this.viewContainerRef));
    this.isOpen.set(true);
  }

  private close(): void {
    this.overlayRef?.dispose();
    this.overlayRef = null;
    this.isOpen.set(false);
  }

  ngOnDestroy(): void {
    this.close();
  }
}

