import { Directive, inject, ElementRef, effect, input, output } from '@angular/core';

@Directive({
  selector: '[appDismissible]',
  standalone: true,
})
export class Dismissible {
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  readonly open = input(false);
  readonly dismissed = output<'outside' | 'escape'>();

  constructor() {
    effect((onCleanup) => {
      if (!this.open()) return;               // no listeners while closed

      const onPointerDown = (e: PointerEvent) => {
        if (!e.composedPath().includes(this.host.nativeElement)) this.dismissed.emit('outside');
      };
      const onKeyDown = (e: KeyboardEvent) => {
        if (e.key === 'Escape') this.dismissed.emit('escape');
      };

      document.addEventListener('pointerdown', onPointerDown, true);
      document.addEventListener('keydown', onKeyDown);
      onCleanup(() => {
        document.removeEventListener('pointerdown', onPointerDown, true);
        document.removeEventListener('keydown', onKeyDown);
      });
    });
  }
}