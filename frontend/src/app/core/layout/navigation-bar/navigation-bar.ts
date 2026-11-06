import { Component, DestroyRef, inject, signal } from '@angular/core';
import {
	NavigationCancel,
	NavigationEnd,
	NavigationError,
	NavigationSkipped,
	NavigationStart,
	Router,
} from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

type NavigationBarState = 'idle' | 'running' | 'finishing';

@Component({
	selector: 'app-navigation-bar',
	templateUrl: './navigation-bar.html',
	styleUrl: './navigation-bar.scss',
})
export class NavigationBarComponent {
	private readonly router = inject(Router);
	private readonly destroyRef = inject(DestroyRef);
	private delayTimer: ReturnType<typeof setTimeout> | null = null;
	private finishTimer: ReturnType<typeof setTimeout> | null = null;
	private activeNavigationId: number | null = null;

	readonly state = signal<NavigationBarState>('running');

	constructor() {
		this.router.events
			.pipe(takeUntilDestroyed(this.destroyRef))
			.subscribe((event) => {
				if (event instanceof NavigationStart) {
					this.start(event.id);
				} else if (
					event instanceof NavigationEnd ||
					event instanceof NavigationCancel ||
					event instanceof NavigationError ||
					event instanceof NavigationSkipped
				) {
					this.finish(event.id);
				}
			});
	}

	private start(navigationId: number): void {
		this.clearTimer('delay');
		this.clearTimer('finish');
		this.activeNavigationId = navigationId;
		this.state.set('idle');

		this.delayTimer = setTimeout(() => {
			this.delayTimer = null;
			if (this.activeNavigationId === navigationId) {
				this.state.set('running');
			}
		}, 300);
	}

	private finish(navigationId: number): void {
		if (this.activeNavigationId !== navigationId) {
			return;
		}

		this.activeNavigationId = null;
		this.clearTimer('delay');

		if (this.state() === 'idle') {
			return;
		}

		this.state.set('finishing');
		this.finishTimer = setTimeout(() => {
			this.finishTimer = null;
			this.state.set('idle');
		}, 220);
	}

	private clearTimer(timer: 'delay' | 'finish'): void {
		const timerId = timer === 'delay' ? this.delayTimer : this.finishTimer;
		if (timerId !== null) {
			clearTimeout(timerId);
			if (timer === 'delay') {
				this.delayTimer = null;
			} else {
				this.finishTimer = null;
			}
		}
	}
}


