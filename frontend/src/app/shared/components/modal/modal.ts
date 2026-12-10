import { AfterViewInit, Component, inject, input, OnDestroy, output, signal, TemplateRef, ViewChild, ViewContainerRef } from '@angular/core';
import { CdkTrapFocus } from '@angular/cdk/a11y';
import { Overlay, OverlayRef } from '@angular/cdk/overlay';
import { Platform } from '@angular/cdk/platform';
import { TemplatePortal } from '@angular/cdk/portal';
import { DirectionalOverlayService } from '@/core/overlay/directional-overlay.service';

@Component({
  selector: 'app-modal',
  templateUrl: './modal.html',
  styleUrl: './modal.scss',
  imports: [CdkTrapFocus],
  standalone: true
})
export class Modal implements AfterViewInit, OnDestroy {
  readonly ariaLabel = input<string | null>(null);
  readonly backdrop = input<'dark' | 'transparent'>('dark');
  readonly backdropBlur = input(true);
  readonly isOpen = signal(false);
  readonly closed = output<void>({ alias: 'close' });

  private readonly overlay = inject<Overlay>(Overlay);
  private readonly platform = inject(Platform);
  private readonly directionalOverlay = inject(DirectionalOverlayService);
  private readonly viewContainerRef = inject(ViewContainerRef);
  private overlayRef: OverlayRef | null = null;

  @ViewChild('modalContent', { static: true })
  private modalContent!: TemplateRef<unknown>;

  ngAfterViewInit(): void {
    this.open();
  }

  open(): void {
    if (this.overlayRef) {
      return;
    }

    const position = this.overlay.position().global().centerHorizontally();
    const isCompact = this.platform.isBrowser && window.matchMedia('(max-width: 640px)').matches;

    this.overlayRef = this.directionalOverlay.create({
      hasBackdrop: true,
      backdropClass: [
        this.backdrop() === 'dark'
          ? 'cdk-overlay-dark-backdrop'
          : 'cdk-overlay-transparent-backdrop',
          this.backdropBlur() ? 'app-modal-backdrop-blur' : ''
      ],
      positionStrategy: isCompact ? position.bottom('12px') : position.centerVertically(),
      panelClass: 'app-modal-panel',
      scrollStrategy: this.overlay.scrollStrategies.block(),
    });

    this.overlayRef.backdropClick().subscribe(() => this.close());
    this.overlayRef.keydownEvents().subscribe((event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        event.preventDefault();
        this.close();
      }
    });
    this.overlayRef.attach(new TemplatePortal(this.modalContent, this.viewContainerRef));
    this.isOpen.set(true);
  }

  close(): void {
    const overlayRef = this.overlayRef;
    if (!overlayRef) {
      return;
    }

    this.overlayRef = null;
    this.isOpen.set(false);
    overlayRef.dispose();
    this.closed.emit();
  }

  ngOnDestroy(): void {
    this.close();
  }
}
