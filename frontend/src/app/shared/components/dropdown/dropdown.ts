import { DOCUMENT } from '@angular/common';
import { Component, ElementRef, inject, input, OnDestroy, signal, TemplateRef, ViewChild, ViewContainerRef } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { TranslocoDirective } from '@jsverse/transloco';
import { NavLink } from '@/shared/models/nav.types';
import { OverlayHost } from '@/core/overlay/overlay-host';
import { OverlayHandle } from '@/core/overlay/overlay-handle';
import { dropdownProfile } from '@/core/overlay/overlay-profiles';

let nextDropdownId = 0;

@Component({
  selector: 'app-dropdown',
  templateUrl: './dropdown.html',
  styleUrl: './dropdown.scss',
  imports: [MatIconModule, RouterLink, TranslocoDirective],
  standalone: true
})

export class Dropdown implements OnDestroy {
  readonly links = input<NavLink[]>([]);
  readonly origin = input.required<HTMLElement>();
  readonly alignment = input<'start' | 'end'>('start');
  readonly panelClass = input('');
  readonly isOpen = signal(false);
  readonly panelId = `app-dropdown-panel-${nextDropdownId++}`;

  private readonly overlayHost = inject(OverlayHost);
  private readonly viewContainerRef = inject(ViewContainerRef);
  
  private overlayHandle: OverlayHandle<void> | null = null;

  @ViewChild('dropdownPanel', { static: true })
  private dropdownPanel!: TemplateRef<unknown>;

  toggle(event?: MouseEvent): void {
    if (this.overlayHandle) {
      this.close();
      return;
    }

    this.open(event?.detail === 0 ? 'first' : null);
  }

  onTriggerKeydown(event: KeyboardEvent): void {
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      const position = event.key === 'ArrowDown' ? 'first' : 'last';
      if (this.overlayHandle) {
        this.focusItem(position);
      } else {
        this.open(position);
      }
      return;
    }

    if (event.key === 'Escape' && this.overlayHandle) {
      event.preventDefault();
      event.stopPropagation();
      this.close('escape');
      return;
    }

    if (event.key === 'Tab' && this.overlayHandle) {
      this.closeWhenFocusLeaves();
    }
  }

  onPanelKeydown(event: KeyboardEvent): void {
    if (event.key === 'Tab') {
      this.closeWhenFocusLeaves();
      return;
    }

    if (!['ArrowDown', 'ArrowUp', 'Home', 'End'].includes(event.key)) {
      return;
    }

    const items = this.focusableItems();
    if (!items.length) {
      return;
    }

    event.preventDefault();
    const currentIndex = items.indexOf(this.document.activeElement as HTMLElement);
    let nextIndex = 0;

    if (event.key === 'ArrowDown') {
      nextIndex = currentIndex < 0 ? 0 : (currentIndex + 1) % items.length;
    } else if (event.key === 'ArrowUp') {
      nextIndex = currentIndex < 0
        ? items.length - 1
        : (currentIndex - 1 + items.length) % items.length;
    } else if (event.key === 'End') {
      nextIndex = items.length - 1;
    }

    items[nextIndex].focus();
  }

  onPanelClick(): void {
    this.close('user');
  }

  private readonly document = inject(DOCUMENT);

  private open(focusPosition: 'first' | 'last' | null): void {
    const origin = new ElementRef(this.origin());
    const handle = this.overlayHost.openTemplate(
      this.dropdownPanel,
      this.viewContainerRef,
      dropdownProfile(
        origin,
        this.alignment(),
        this.panelClass().split(/\s+/).filter(Boolean),
      ),
    );
    this.overlayHandle = handle;
    this.isOpen.set(true);
    handle.closed.subscribe(({ reason }) => {
      if (this.overlayHandle === handle) {
        this.overlayHandle = null;
      }
      this.isOpen.set(false);
      if (reason === 'escape') {
        this.focusOrigin();
      }
    });

    if (focusPosition) {
      queueMicrotask(() => this.focusItem(focusPosition));
    }
  }

  private close(reason: 'escape' | 'programmatic' | 'user' = 'programmatic'): void {
    const handle = this.overlayHandle;
    if (handle?.close(undefined, reason)) {
      if (this.overlayHandle === handle) {
        this.overlayHandle = null;
      }
      this.isOpen.set(false);
    }
  }

  private focusItem(position: 'first' | 'last'): void {
    const items = this.focusableItems();
    const target = position === 'first' ? items[0] : items[items.length - 1];
    (target ?? this.getOrigin())?.focus();
  }

  private focusableItems(): HTMLElement[] {
    const panel = this.document.getElementById(this.panelId);
    if (!panel) {
      return [];
    }

    return Array.from(panel.querySelectorAll<HTMLElement>(
      'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])',
    )).filter(element => !element.hasAttribute('hidden') && element.getAttribute('aria-hidden') !== 'true');
  }

  private closeWhenFocusLeaves(): void {
    queueMicrotask(() => {
      const panel = this.document.getElementById(this.panelId);
      if (panel && !panel.contains(this.document.activeElement)) {
        this.close('user');
      }
    });
  }

  private getOrigin(): HTMLElement | null {
    return this.origin();
  }

  private focusOrigin(): void {
    this.getOrigin()?.focus();
  }

  ngOnDestroy(): void {
    this.close();
  }
}

