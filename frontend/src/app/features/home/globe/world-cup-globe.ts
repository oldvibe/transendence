
import {
  AfterViewInit,
  Component,
  ElementRef,
  NgZone,
  OnDestroy,
  ViewChild,
  computed,
  inject,
  signal,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import {
  Confederation,
  WORLD_CUP_2030_COUNTRIES,
  WorldCup2030Country,
  buildCountrySearchUrl,
} from './globe-countries.data';
import { countryNamer } from './globe-country-names';
import {
  GlobeCameraState,
  PickedCountry,
  WorldCupGlobeEngine,
  pickCountryAtLonLat,
  screenPointToLonLat,
} from './globe-renderer';

type FilterTab = 'ALL' | 'HOSTS' | Confederation;

export interface FocusedCountrySelection {
  readonly id: string;
  readonly name: string;
  /** World Cup 2030 data if this is one of the 48 nations, otherwise `null`. */
  readonly worldCupCountry: WorldCup2030Country | null;
}

const INITIAL_YAW = (-10 * Math.PI) / 180;
const INITIAL_PITCH = (25 * Math.PI) / 180;
const BASE_SPIN_RAD_PER_SEC = 0.14;
const HOVER_SPIN_RAD_PER_SEC = 0.025;
const CLICK_DRAG_THRESHOLD_PX = 6;
export const MIN_GLOBE_ZOOM = 0.75;
export const MAX_GLOBE_ZOOM = 2.8;
const ZOOM_STEP = 0.25;

function normalizeAngleDelta(target: number, current: number): number {
  return Math.atan2(Math.sin(target - current), Math.cos(target - current));
}

/** Clamps vertical camera tilt between -78 deg and +78 deg so the globe never flips upside-down. */
function clampPitch(pitch: number): number {
  const maxTilt = (78 * Math.PI) / 180;
  return Math.max(-maxTilt, Math.min(maxTilt, pitch));
}

function searchable(text: string): string {
  return text.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
}

function clampZoom(value: number): number {
  return Math.max(MIN_GLOBE_ZOOM, Math.min(MAX_GLOBE_ZOOM, value));
}

@Component({
  selector: 'app-world-cup-globe',
  imports: [TranslocoPipe],
  templateUrl: './world-cup-globe.html',
  styleUrl: './world-cup-globe.scss',
})
export class WorldCupGlobe implements AfterViewInit, OnDestroy {
  private readonly ngZone = inject(NgZone);
  private readonly transloco = inject(TranslocoService);
  private readonly lang = toSignal(this.transloco.langChanges$, {
    initialValue: this.transloco.getActiveLang(),
  });
  readonly countryName = computed(() => countryNamer(this.lang()));

  @ViewChild('stageEl', { static: true }) private readonly stageRef!: ElementRef<HTMLElement>;
  @ViewChild('webglCanvas', { static: true }) private readonly webglRef!: ElementRef<HTMLCanvasElement>;
  @ViewChild('overlayCanvas', { static: true }) private readonly overlayRef!: ElementRef<HTMLCanvasElement>;

  readonly allNations = WORLD_CUP_2030_COUNTRIES;
  readonly hostNations = WORLD_CUP_2030_COUNTRIES.filter((c) => c.role !== 'qualifier');
  readonly filterTabs: ReadonlyArray<{ id: FilterTab; label: string; count?: number }> = [
    { id: 'ALL', label: 'home.globe.filterAll', count: this.allNations.length },
    { id: 'HOSTS', label: 'home.globe.filterHosts', count: this.hostNations.length },
    { id: 'CAF', label: 'CAF' },
    { id: 'UEFA', label: 'UEFA' },
    { id: 'CONMEBOL', label: 'CONMEBOL' },
    { id: 'CONCACAF', label: 'CONCACAF' },
    { id: 'AFC', label: 'AFC' },
    { id: 'OFC', label: 'OFC' },
  ];

  readonly activeFilter = signal<FilterTab>('ALL');
  readonly searchQuery = signal('');
  readonly isSpinning = signal(true);
  readonly showArcs = signal(true);
  readonly zoom = signal(1);
  readonly hoveredCountry = signal<PickedCountry | null>(null);
  readonly focusedSelection = signal<FocusedCountrySelection | null>(
    this.hostNations[0] ? this.selectionFromWorldCup(this.hostNations[0]) : null,
  );
  readonly tooltipPos = signal<{ x: number; y: number }>({ x: 0, y: 0 });
  readonly isDragging = signal(false);

  readonly filteredNations = computed(() => {
    const tab = this.activeFilter();
    const query = searchable(this.searchQuery().trim());
    const countryName = this.countryName();

    return this.allNations.filter((nation) => {
      if (tab === 'HOSTS' && nation.role === 'qualifier') {
        return false;
      }
      if (tab !== 'ALL' && tab !== 'HOSTS' && nation.confederation !== tab) {
        return false;
      }
      if (!query) {
        return true;
      }
      return (
        searchable(countryName(nation)).includes(query) ||
        nation.name.toLowerCase().includes(query) ||
        nation.code.toLowerCase().includes(query) ||
        nation.confederation.toLowerCase().includes(query)
      );
    });
  });

  private engine: WorldCupGlobeEngine | null = null;
  private resizeObserver: ResizeObserver | null = null;
  private rafId: number | null = null;
  private lastFrameMs = 0;
  private stageWidth = 640;
  private stageHeight = 520;

  private readonly camera: GlobeCameraState = {
    yaw: INITIAL_YAW,
    pitch: INITIAL_PITCH,
  };
  private currentZoom = 1;
  private targetZoom = 1;
  private velocityYaw = 0;
  private velocityPitch = 0;
  private flyTarget: { yaw: number; pitch: number } | null = null;

  private pointerDownPos: { x: number; y: number } | null = null;
  private lastPointerPos: { x: number; y: number } | null = null;
  private dragMoved = false;

  ngAfterViewInit(): void {
    const stage = this.stageRef.nativeElement;
    const rect = stage.getBoundingClientRect();
    if (rect.width > 0 && rect.height > 0) {
      this.stageWidth = rect.width;
      this.stageHeight = rect.height;
    }

    // outside Angular's zone so animation frames never trigger 60Hz change-detection ticks.
    this.ngZone.runOutsideAngular(() => {
      this.engine = new WorldCupGlobeEngine(() => {
        if (this.rafId === null) {
          this.drawNow();
        }
      });
      this.engine.initWebGL(this.webglRef.nativeElement);

      if (typeof ResizeObserver !== 'undefined') {
        this.resizeObserver = new ResizeObserver((entries) => {
          for (const entry of entries) {
            if (entry.contentRect.width > 0 && entry.contentRect.height > 0) {
              this.stageWidth = entry.contentRect.width;
              this.stageHeight = entry.contentRect.height;
            }
          }
        });
        this.resizeObserver.observe(stage);
      }

      if (typeof requestAnimationFrame !== 'undefined') {
        this.lastFrameMs = performance.now();
        const tick = (now: number) => {
          this.stepAnimation(now);
          this.rafId = requestAnimationFrame(tick);
        };
        this.rafId = requestAnimationFrame(tick);
      }
    });
  }

  ngOnDestroy(): void {
    if (this.rafId !== null && typeof cancelAnimationFrame !== 'undefined') {
      cancelAnimationFrame(this.rafId);
      this.rafId = null;
    }
    this.engine?.destroy();
    this.resizeObserver?.disconnect();
    this.resizeObserver = null;
  }

  onPointerDown(event: PointerEvent): void {
    if (event.button !== 0 && event.pointerType === 'mouse') {
      return;
    }
    const stage = this.stageRef.nativeElement;
    stage.setPointerCapture?.(event.pointerId);
    this.pointerDownPos = { x: event.clientX, y: event.clientY };
    this.lastPointerPos = { x: event.clientX, y: event.clientY };
    this.dragMoved = false;
    this.isDragging.set(true);
    this.flyTarget = null;
    this.velocityYaw = 0;
    this.velocityPitch = 0;
  }

  onPointerMove(event: PointerEvent): void {
    const stage = this.stageRef.nativeElement;
    const rect = stage.getBoundingClientRect();
    const localX = event.clientX - rect.left;
    const localY = event.clientY - rect.top;

    if (this.lastPointerPos && this.pointerDownPos) {
      const dx = event.clientX - this.lastPointerPos.x;
      const dy = event.clientY - this.lastPointerPos.y;
      const totalDist = Math.hypot(event.clientX - this.pointerDownPos.x, event.clientY - this.pointerDownPos.y);
      if (totalDist >= CLICK_DRAG_THRESHOLD_PX) {
        this.dragMoved = true;
      }

      const sensitivity = 0.0055 / Math.max(0.75, this.currentZoom);
      this.camera.yaw -= dx * sensitivity;
      this.camera.pitch = clampPitch(this.camera.pitch + dy * sensitivity);
      this.velocityYaw = -dx * sensitivity * 18;
      this.velocityPitch = dy * sensitivity * 18;
      this.lastPointerPos = { x: event.clientX, y: event.clientY };
      this.hoveredCountry.set(null);
      return;
    }

    this.updateHoverAt(localX, localY);
  }

  onPointerUp(event: PointerEvent): void {
    const stage = this.stageRef.nativeElement;
    if (stage.hasPointerCapture?.(event.pointerId)) {
      stage.releasePointerCapture(event.pointerId);
    }

    const wasClick = !this.dragMoved && this.pointerDownPos !== null;
    this.pointerDownPos = null;
    this.lastPointerPos = null;
    this.isDragging.set(false);

    if (wasClick) {
      const rect = stage.getBoundingClientRect();
      const picked = this.pickCountryAt(event.clientX - rect.left, event.clientY - rect.top);
      if (picked) {
        this.focusPickedCountry(picked);
      }
    }
  }

  onPointerLeave(): void {
    if (!this.isDragging()) {
      this.hoveredCountry.set(null);
    }
  }

  onWheel(event: WheelEvent): void {
    event.preventDefault();
    const delta = -Math.sign(event.deltaY) * 0.16;
    if (delta !== 0) {
      this.setZoom(this.targetZoom + delta);
    }
  }

  zoomIn(): void {
    this.setZoom(this.targetZoom + ZOOM_STEP);
  }

  zoomOut(): void {
    this.setZoom(this.targetZoom - ZOOM_STEP);
  }

  setZoom(nextZoom: number): void {
    const clamped = clampZoom(Number(nextZoom.toFixed(2)));
    this.targetZoom = clamped;
    this.zoom.set(clamped);
    if (!this.rafId) {
      this.currentZoom = clamped;
    }
  }

  toggleSpin(): void {
    this.isSpinning.update((spinning) => !spinning);
  }

  toggleArcs(): void {
    this.showArcs.update((visible) => !visible);
  }

  resetView(): void {
    if (this.hostNations[0]) {
      this.focusedSelection.set(this.selectionFromWorldCup(this.hostNations[0]));
    }
    this.flyTarget = { yaw: INITIAL_YAW, pitch: INITIAL_PITCH };
    this.setZoom(1);
  }

  focusCountry(country: WorldCup2030Country): void {
    this.focusedSelection.set(this.selectionFromWorldCup(country));
    this.flyTarget = {
      yaw: (country.coords[0] * Math.PI) / 180,
      pitch: clampPitch((country.coords[1] * Math.PI) / 180),
    };
  }

  focusPickedCountry(picked: PickedCountry): void {
    if (picked.worldCupCountry) {
      this.focusCountry(picked.worldCupCountry);
      return;
    }
    this.focusedSelection.set({
      id: picked.id,
      name: picked.name,
      worldCupCountry: null,
    });
    this.flyTarget = {
      yaw: (picked.centerCoords[0] * Math.PI) / 180,
      pitch: clampPitch((picked.centerCoords[1] * Math.PI) / 180),
    };
  }

  openCountrySearch(countryName: string, event?: Event): void {
    event?.stopPropagation();
    const url = buildCountrySearchUrl(countryName);
    window.open(url, '_blank', 'noopener,noreferrer');
  }

  setFilter(tab: FilterTab): void {
    this.activeFilter.set(tab);
  }

  onSearchInput(event: Event): void {
    const target = event.target as HTMLInputElement | null;
    this.searchQuery.set(target?.value ?? '');
  }

  private selectionFromWorldCup(country: WorldCup2030Country): FocusedCountrySelection {
    return {
      id: country.id,
      name: country.name,
      worldCupCountry: country,
    };
  }

  private pickCountryAt(localX: number, localY: number): PickedCountry | null {
    if (!this.engine) return null;
    const { centerX, centerY, radiusPx } = this.engine.getGlobeMetrics(
      this.stageWidth,
      this.stageHeight,
      this.currentZoom,
    );
    const hit = screenPointToLonLat(localX, localY, centerX, centerY, radiusPx, this.camera);
    if (!hit) return null;
    return pickCountryAtLonLat(hit.lon, hit.lat, this.engine.getAtlas());
  }

  private updateHoverAt(localX: number, localY: number): void {
    const picked = this.pickCountryAt(localX, localY);
    this.hoveredCountry.set(picked);
    if (picked) {
      const clampedX = Math.max(16, Math.min(this.stageWidth - 230, localX + 16));
      const clampedY = Math.max(16, Math.min(this.stageHeight - 105, localY - 14));
      this.tooltipPos.set({ x: clampedX, y: clampedY });
    }
  }

  private stepAnimation(nowMs: number): void {
    const dt = Math.min(0.05, Math.max(0.001, (nowMs - this.lastFrameMs) / 1000));
    this.lastFrameMs = nowMs;

    if (Math.abs(this.targetZoom - this.currentZoom) > 0.001) {
      const zoomEase = 1 - Math.exp(-10 * dt);
      this.currentZoom += (this.targetZoom - this.currentZoom) * zoomEase;
    } else {
      this.currentZoom = this.targetZoom;
    }

    if (this.flyTarget) {
      const dYaw = normalizeAngleDelta(this.flyTarget.yaw, this.camera.yaw);
      const dPitch = this.flyTarget.pitch - this.camera.pitch;
      const ease = 1 - Math.exp(-6.5 * dt);
      this.camera.yaw += dYaw * ease;
      this.camera.pitch = clampPitch(this.camera.pitch + dPitch * ease);
      if (Math.abs(dYaw) < 0.004 && Math.abs(dPitch) < 0.004) {
        this.camera.yaw = this.flyTarget.yaw;
        this.camera.pitch = this.flyTarget.pitch;
        this.flyTarget = null;
      }
    } else if (!this.isDragging()) {
      if (Math.abs(this.velocityYaw) > 0.001 || Math.abs(this.velocityPitch) > 0.001) {
        this.camera.yaw += this.velocityYaw * dt;
        this.camera.pitch = clampPitch(this.camera.pitch + this.velocityPitch * dt);
        const damping = Math.exp(-4.5 * dt);
        this.velocityYaw *= damping;
        this.velocityPitch *= damping;
      } else if (this.isSpinning()) {
        const speed = this.hoveredCountry() ? HOVER_SPIN_RAD_PER_SEC : BASE_SPIN_RAD_PER_SEC;
        this.camera.yaw += speed * dt;
      }
    }

    this.drawNow(nowMs / 1000);
  }

  private drawNow(timeSec = performance.now() / 1000): void {
    if (!this.engine) return;
    const dpr = Math.min(typeof window !== 'undefined' ? window.devicePixelRatio || 1 : 1, 2);
    const focused = this.focusedSelection();
    this.engine.renderFrame(
      this.webglRef.nativeElement,
      this.overlayRef.nativeElement,
      this.stageWidth,
      this.stageHeight,
      dpr,
      this.camera,
      this.currentZoom,
      timeSec,
      this.hoveredCountry(),
      focused?.id ?? null,
      focused?.worldCupCountry ?? null,
      this.showArcs(),
    );
  }
}
