import { AfterViewInit, Component, inject, input, OnDestroy, output, signal, TemplateRef, ViewChild, ViewContainerRef } from '@angular/core';
import { Overlay, OverlayRef } from '@angular/cdk/overlay';
import { TemplatePortal } from '@angular/cdk/portal';

@Component({
  selector: 'app-modal',
  templateUrl: './modal.html',
  styleUrl: './modal.scss',
  standalone: true
})
export class Modal implements AfterViewInit, OnDestroy {
  readonly ariaLabel = input<string | null>(null);
  readonly isOpen = signal(false);
  readonly closed = output<void>({ alias: 'close' });

  private readonly overlay = inject<Overlay>(Overlay);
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

    this.overlayRef = this.overlay.create({
      hasBackdrop: true,
      backdropClass: 'cdk-overlay-dark-backdrop',
      positionStrategy: this.overlay.position().global().centerHorizontally().centerVertically(),
      scrollStrategy: this.overlay.scrollStrategies.block()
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
