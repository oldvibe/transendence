/**
 * Unit tests for `<app-world-cup-globe>` and its spherical picking / atlas helpers.
 *
 * Verifies:
 * - All 48 World Cup 2030 countries match polygons in the decoded world atlas
 * - Screen-to-globe inverse spherical projection picks the expected country
 * - Confederation filter tabs and search input filter the nations strip
 * - Zoom controls and mouse-wheel events clamp cleanly between MIN and MAX zoom
 * - Texts, country names, and search follow the active language
 * - Clicking a country focuses it without navigating away; Explore opens Google Search
 */

import { TestBed } from '@angular/core/testing';
import { TranslocoService, TranslocoTestingModule } from '@jsverse/transloco';
import { vi } from 'vitest';
import ar from '../../../../../public/i18n/ar.json';
import en from '../../../../../public/i18n/en.json';
import fr from '../../../../../public/i18n/fr.json';
import { WORLD_CUP_2030_COUNTRIES, buildCountrySearchUrl } from './globe-countries.data';
import {
  WorldCupGlobeEngine,
  buildIndexedAtlas,
  pickCountryAtLonLat,
  screenPointToLonLat,
} from './globe-renderer';
import { MAX_GLOBE_ZOOM, MIN_GLOBE_ZOOM, WorldCupGlobe } from './world-cup-globe';

/** Creates the globe with the real translation files and the given active language. */
function createGlobe(lang = 'en') {
  TestBed.configureTestingModule({
    imports: [
      WorldCupGlobe,
      TranslocoTestingModule.forRoot({
        langs: { en, fr, ar },
        translocoConfig: {
          availableLangs: ['en', 'fr', 'ar'],
          defaultLang: 'en',
          reRenderOnLangChange: true,
        },
        preloadLangs: true,
      }),
    ],
  });
  TestBed.inject(TranslocoService).setActiveLang(lang);
  const fixture = TestBed.createComponent(WorldCupGlobe);
  fixture.detectChanges();
  return fixture;
}

describe('WorldCupGlobe', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('includes 48 World Cup 2030 countries backed by world-atlas polygons', () => {
    const atlas = buildIndexedAtlas();
    const matchedIds = new Set(atlas.filter((c) => c.worldCup !== null).map((c) => c.country.id));

    expect(WORLD_CUP_2030_COUNTRIES).toHaveLength(48);
    expect(matchedIds.size).toBe(48);
  });

  it('accurately picks countries from screen coordinates via inverse spherical projection', () => {
    const atlas = buildIndexedAtlas();
    const moroccoCamera = {
      yaw: (-7.58 * Math.PI) / 180,
      pitch: (33.57 * Math.PI) / 180,
    };

    const hit = screenPointToLonLat(300, 250, 300, 250, 200, moroccoCamera);
    expect(hit).not.toBeNull();

    const picked = pickCountryAtLonLat(hit!.lon, hit!.lat, atlas);
    expect(picked?.name).toBe('Morocco');
    expect(picked?.worldCupCountry?.code).toBe('MAR');
  });

  it('includes Western Sahara within Morocco on the globe atlas', () => {
    const atlas = buildIndexedAtlas();
    expect(atlas.some((c) => c.country.id === '732')).toBe(false);

    for (const [lon, lat] of [
      [-13.15, 27.1],
      [-15.8, 23.7],
    ]) {
      const picked = pickCountryAtLonLat(lon, lat, atlas);
      expect(picked?.id).toBe('504');
      expect(picked?.name).toBe('Morocco');
      expect(picked?.worldCupCountry?.code).toBe('MAR');
    }
  });

  it('filters 2030 nations by confederation and search query', () => {
    const component = createGlobe().componentInstance;

    component.setFilter('HOSTS');
    expect(component.filteredNations().map((n) => n.code)).toEqual(['MAR', 'ESP', 'POR', 'URU', 'ARG', 'PAR']);

    component.setFilter('ALL');
    component.onSearchInput({ target: { value: 'japan' } } as unknown as Event);
    expect(component.filteredNations().map((n) => n.name)).toEqual(['Japan']);
  });

  it('shows its texts and country names in the active language', async () => {
    const fixture = createGlobe('fr');
    const root = fixture.nativeElement as HTMLElement;
    const search = root.querySelector<HTMLInputElement>('input[type=search]')!;

    expect(root.textContent).toContain('Glissez pour tourner');
    expect(root.querySelector('.focused-name')?.textContent).toContain('Maroc');
    expect(root.querySelector('.nations-strip')?.textContent).toContain('Allemagne');
    expect(search.placeholder).toBe(fr.home.globe.searchPlaceholder);
    expect(search.name).toBe('nation-search');

    TestBed.inject(TranslocoService).setActiveLang('ar');
    await fixture.whenStable();
    fixture.detectChanges();

    expect(root.querySelector('.focused-name')?.textContent).toContain('المغرب');
    expect(root.querySelector('.focused-sub')?.textContent).toContain('الدار البيضاء');
    expect(root.textContent).not.toContain('home.globe.');
  });

  it('finds a nation by its translated name, with or without accents, and by its English name', () => {
    const component = createGlobe('fr').componentInstance;

    for (const value of ['États-Unis', 'etats', 'united states']) {
      component.onSearchInput({ target: { value } } as unknown as Event);
      expect(component.filteredNations().map((n) => n.code)).toEqual(['USA']);
    }
  });

  it('clamps zoom via controls and wheel events', () => {
    const component = createGlobe().componentInstance;

    expect(component.zoom()).toBe(1);
    component.zoomIn();
    expect(component.zoom()).toBeGreaterThan(1);

    component.setZoom(10);
    expect(component.zoom()).toBe(MAX_GLOBE_ZOOM);

    component.setZoom(0.1);
    expect(component.zoom()).toBe(MIN_GLOBE_ZOOM);

    const preventDefault = vi.fn();
    component.onWheel({ deltaY: -100, preventDefault } as unknown as WheelEvent);
    expect(preventDefault).toHaveBeenCalled();
    expect(component.zoom()).toBeGreaterThan(MIN_GLOBE_ZOOM);
  });

  it('focuses on a clicked country without redirecting and opens Google All search from the corner button', () => {
    const openSpy = vi.spyOn(window, 'open').mockImplementation(() => null);
    const component = createGlobe().componentInstance;

    const brazil = WORLD_CUP_2030_COUNTRIES.find((c) => c.code === 'BRA')!;
    component.focusPickedCountry({
      id: brazil.id,
      name: brazil.name,
      worldCupCountry: brazil,
      lon: brazil.coords[0],
      lat: brazil.coords[1],
      centerCoords: brazil.coords,
    });

    expect(openSpy).not.toHaveBeenCalled();
    expect(component.focusedSelection()?.name).toBe('Brazil');

    component.openCountrySearch('Brazil');
    expect(openSpy).toHaveBeenCalledWith(
      buildCountrySearchUrl('Brazil'),
      '_blank',
      'noopener,noreferrer',
    );
    expect(buildCountrySearchUrl('Brazil')).toBe('https://www.google.com/search?q=Brazil');
  });

  it('never passes a negative radius to CanvasRenderingContext2D.arc at early timestamps', () => {
    const arcRadii: number[] = [];
    const mockCtx = {
      save: vi.fn(),
      restore: vi.fn(),
      scale: vi.fn(),
      translate: vi.fn(),
      rotate: vi.fn(),
      clearRect: vi.fn(),
      beginPath: vi.fn(),
      closePath: vi.fn(),
      moveTo: vi.fn(),
      lineTo: vi.fn(),
      quadraticCurveTo: vi.fn(),
      arc: vi.fn((_x: number, _y: number, radius: number) => {
        if (radius < 0) {
          throw new DOMException(`The radius provided (${radius}) is negative.`, 'IndexSizeError');
        }
        arcRadii.push(radius);
      }),
      ellipse: vi.fn(),
      clip: vi.fn(),
      fill: vi.fn(),
      stroke: vi.fn(),
      fillRect: vi.fn(),
      fillText: vi.fn(),
      measureText: vi.fn(() => ({ width: 24 })),
      drawImage: vi.fn(),
      createLinearGradient: vi.fn(() => ({ addColorStop: vi.fn() })),
      createRadialGradient: vi.fn(() => ({ addColorStop: vi.fn() })),
    } as unknown as CanvasRenderingContext2D;

    const getContextSpy = vi
      .spyOn(HTMLCanvasElement.prototype, 'getContext')
      .mockImplementation((contextId: string) => (contextId === '2d' ? mockCtx : null));

    const engine = new WorldCupGlobeEngine(vi.fn());
    const webglCanvas = document.createElement('canvas');
    const overlayCanvas = document.createElement('canvas');
    const spain = WORLD_CUP_2030_COUNTRIES.find((c) => c.code === 'ESP')!;
    const camera = {
      yaw: (-3.7 * Math.PI) / 180,
      pitch: (40.42 * Math.PI) / 180,
    };

    for (const timeSec of [0, 0.2, 0.4252, 0.53]) {
      expect(() =>
        engine.renderFrame(webglCanvas, overlayCanvas, 640, 520, 1, camera, 1, timeSec, null, spain.id, spain, true),
      ).not.toThrow();
    }

    expect(arcRadii.length).toBeGreaterThan(0);
    expect(arcRadii.every((r) => r >= 0)).toBe(true);
    getContextSpy.mockRestore();
  });
});
