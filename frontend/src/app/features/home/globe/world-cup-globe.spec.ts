/**
 * Unit tests for `<app-world-cup-globe>` and its spherical picking / atlas helpers.
 *
 * Verifies:
 * - All 48 World Cup 2030 countries match polygons in the decoded world atlas
 * - Screen-to-globe inverse spherical projection picks the expected country
 * - Confederation filter tabs and search input filter the nations strip
 * - Zoom controls and mouse-wheel events clamp cleanly between MIN and MAX zoom
 * - Clicking a country focuses it without navigating away; Explore opens Google Search
 */

import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { WORLD_CUP_2030_COUNTRIES, buildCountrySearchUrl } from './globe-countries.data';
import { buildIndexedAtlas, pickCountryAtLonLat, screenPointToLonLat } from './globe-renderer';
import { MAX_GLOBE_ZOOM, MIN_GLOBE_ZOOM, WorldCupGlobe } from './world-cup-globe';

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

  it('filters 2030 nations by confederation and search query', () => {
    TestBed.configureTestingModule({ imports: [WorldCupGlobe] });
    const fixture = TestBed.createComponent(WorldCupGlobe);
    const component = fixture.componentInstance;
    fixture.detectChanges();

    component.setFilter('HOSTS');
    expect(component.filteredNations().map((n) => n.code)).toEqual(['MAR', 'ESP', 'POR', 'URU', 'ARG', 'PAR']);

    component.setFilter('ALL');
    component.onSearchInput({ target: { value: 'japan' } } as unknown as Event);
    expect(component.filteredNations().map((n) => n.name)).toEqual(['Japan']);
  });

  it('clamps zoom via controls and wheel events', () => {
    TestBed.configureTestingModule({ imports: [WorldCupGlobe] });
    const fixture = TestBed.createComponent(WorldCupGlobe);
    const component = fixture.componentInstance;
    fixture.detectChanges();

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
    TestBed.configureTestingModule({ imports: [WorldCupGlobe] });
    const fixture = TestBed.createComponent(WorldCupGlobe);
    const component = fixture.componentInstance;
    fixture.detectChanges();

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
});
