import { Directive, ElementRef, HostListener, output } from '@angular/core';

export type DismissReason = 'outside-click' | 'escape';

@Directive()
export abstract class Dismissable {
  readonly dismissed = output<DismissReason>();

  protected constructor(
    private readonly elementRef: ElementRef<HTMLElement>,
  ) {}

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target;

    if (target instanceof Node && !this.elementRef.nativeElement.contains(target)) {
      this.dismiss('outside-click');
    }
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.dismiss('escape');
  }

  protected dismiss(reason: DismissReason): void {
    if (!this.shouldDismiss(reason)) {
      return;
    }

    this.onDismiss(reason);
    this.dismissed.emit(reason);
  }

  protected shouldDismiss(_reason: DismissReason): boolean {
    return true;
  }

  protected onDismiss(_reason: DismissReason): void {}
}