
import { AfterViewInit, Component, ElementRef, HostListener, inject, OnDestroy } from '@angular/core';


@Component({
  selector: 'app-backdrop',
  template: `<ng-content />`,
  styleUrl: './backdrop.scss',
  standalone: true
})

export class Backdrop implements AfterViewInit, OnDestroy {
  private readonly host = inject(ElementRef<HTMLElement>);
  private documentObserver?: MutationObserver;

  ngAfterViewInit(): void {
    if (typeof document === 'undefined') {
      return;
    }

    this.updateDocumentSize();

    this.documentObserver = new MutationObserver(() => this.updateDocumentSize());
    this.documentObserver.observe(document.body, {
      attributes: true,
      childList: true,
      subtree: true
    });
  }

  ngOnDestroy(): void {
    this.documentObserver?.disconnect();
  }

  @HostListener('window:resize')
  updateDocumentSize(): void {
    if (typeof document === 'undefined') {
      return;
    }

    const root = document.documentElement;
    const body = document.body;
    const width = Math.max(
      root.scrollWidth,
      root.offsetWidth,
      body.scrollWidth,
      body.offsetWidth
    );
    const height = Math.max(
      root.scrollHeight,
      root.offsetHeight,
      body.scrollHeight,
      body.offsetHeight
    );

    const element = this.host.nativeElement;
    element.style.width = `${width}px`;
    element.style.height = `${height}px`;
  }
}