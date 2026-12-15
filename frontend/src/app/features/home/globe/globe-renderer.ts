/**
 * Rendering and spherical geometry engine for the interactive 3D World Cup 2030 globe.
 *
 * How it works:
 * 1. Paints an equirectangular world atlas texture (`atlasCanvas`) + shader mask (`maskCanvas`),
 *    filling the 48 World Cup 2030 countries with their flags.
 * 2. Renders the spinning 3D Earth sphere using a custom WebGL ray-cast fragment shader
 *    (with a 2D Canvas fallback if WebGL is unavailable).
 * 3. Renders crisp 2D overlays on a second stacked `<canvas>`: twinkling stars, orbital rings,
 *    hovered/focused country highlights, animated geodesic flight arcs, and host city beacons.
 * 4. Provides spherical math helpers so mouse hover/clicks map back to the exact country.
 */

import {
  WORLD_CUP_2030_BY_ID,
  WORLD_CUP_2030_COUNTRIES,
  WorldCup2030Country,
} from './globe-countries.data';
import { AtlasCountry, getWorldCountries } from './globe-world-atlas';

/** 3D Cartesian vector (unit sphere coordinates when normalized). */
export interface Vec3 {
  x: number;
  y: number;
  z: number;
}

/** 2D canvas pixel coordinates projected from a 3D unit-sphere vector. */
export interface ProjectedPoint {
  /** Horizontal pixel coordinate on the canvas. */
  x: number;
  /** Vertical pixel coordinate on the canvas. */
  y: number;
  /** Depth toward the camera (`> 0` means on the front hemisphere facing the viewer). */
  z: number;
  /** True when `z > 0` (visible on the front side of the globe). */
  visible: boolean;
}

/** Camera orientation around the globe center in radians. */
export interface GlobeCameraState {
  /** Center longitude in radians. */
  yaw: number;
  /** Center latitude in radians. */
  pitch: number;
}

/** Result returned when hovering or clicking a country on the globe surface. */
export interface PickedCountry {
  /** ISO 3166-1 numeric country ID. */
  id: string;
  /** Country display name (uses World Cup 2030 display name when available). */
  name: string;
  /** Matching World Cup 2030 metadata, or `null` for non-participating countries. */
  worldCupCountry: WorldCup2030Country | null;
  /** Exact longitude under the pointer in degrees. */
  lon: number;
  /** Exact latitude under the pointer in degrees. */
  lat: number;
  /** Country center `[lon, lat]` in degrees used when flying the camera to this country. */
  centerCoords: readonly [number, number];
}

/** Precomputed bounding box around one country polygon to speed up hit-testing. */
interface PolygonBounds {
  minLon: number;
  maxLon: number;
  minLat: number;
  maxLat: number;
  rings: ReadonlyArray<ReadonlyArray<readonly [number, number]>>;
}

/** Country entry enriched with World Cup metadata, bounding boxes, and fly-to center coordinates. */
export interface IndexedAtlasCountry {
  country: AtlasCountry;
  worldCup: WorldCup2030Country | null;
  bounds: ReadonlyArray<PolygonBounds>;
  centerCoords: readonly [number, number];
}

/** Background star rendered outside the globe silhouette on the overlay canvas. */
interface StarParticle {
  /** Normalized horizontal screen position (`0..1`). */
  x: number;
  /** Normalized vertical screen position (`0..1`). */
  y: number;
  /** Dot radius in CSS pixels. */
  radius: number;
  /** Initial twinkle phase offset in radians. */
  phase: number;
  /** Twinkle oscillation speed. */
  speed: number;
  /** Base opacity (`0..1`). */
  alpha: number;
}

/** Animated great-circle flight corridor linking two participating nations. */
interface FlightArc {
  from: WorldCup2030Country;
  to: WorldCup2030Country;
  color: string;
  /** Cycles per second for the moving flight pulse. */
  speed: number;
  /** Staggered starting phase (`0..1`) so arcs don't all launch simultaneously. */
  offset: number;
  /** Peak arc height above the sphere surface (fraction of globe radius). */
  altitude: number;
}

// --- Texture sizes and angle conversion constants ---
const DEFAULT_ATLAS_WIDTH = 4096;
const DEFAULT_ATLAS_HEIGHT = 2048;
const MASK_WIDTH = 1024;
const MASK_HEIGHT = 512;
const DEG_TO_RAD = Math.PI / 180;
const RAD_TO_DEG = 180 / Math.PI;

/**
 * Full-screen quad WebGL vertex shader.
 * Draws a single rectangle covering the canvas and passes normalized UV coordinates (`0..1`)
 * to the fragment shader, which ray-casts each pixel onto the 3D sphere.
 */
const VERTEX_SHADER_SRC = `
  attribute vec2 aPos;
  varying vec2 vUv;
  void main() {
    vUv = aPos * 0.5 + 0.5;
    gl_Position = vec4(aPos, 0.0, 1.0);
  }
`;

/**
 * WebGL fragment shader that renders the 3D Earth sphere per pixel:
 * - Intersects screen ray with unit sphere and inverse-rotates by `uYaw` / `uPitch`
 * - Samples the equirectangular world atlas texture with 4-tap supersampling for sharp borders
 * - Applies sunlight diffuse shading, ocean specular highlight, Fresnel rim, and host glow
 */
const FRAGMENT_SHADER_SRC = `
  precision highp float;

  varying vec2 vUv;

  uniform sampler2D uAtlasTex;
  uniform sampler2D uMaskTex;
  uniform vec2 uResolution;
  uniform vec2 uCenter;
  uniform float uRadiusPx;
  uniform float uYaw;
  uniform float uPitch;
  uniform float uTime;
  uniform float uDpr;

  const float PI = 3.141592653589793;

  vec3 rotateGlobeInverse(vec3 p, float yaw, float pitch) {
    float cp = cos(pitch);
    float sp = sin(pitch);
    vec3 p1 = vec3(p.x, p.y * cp + p.z * sp, -p.y * sp + p.z * cp);

    float cy = cos(yaw);
    float sy = sin(yaw);
    return vec3(p1.x * cy + p1.z * sy, p1.y, -p1.x * sy + p1.z * cy);
  }

  void main() {
    vec2 fragPx = vec2(vUv.x * uResolution.x, (1.0 - vUv.y) * uResolution.y);
    vec2 delta = (fragPx - uCenter) / uRadiusPx;
    // Flip Y back to right-handed +Y up
    vec2 pos = vec2(delta.x, -delta.y);
    float r2 = dot(pos, pos);
    float dist = sqrt(r2);

    // Smooth sub-pixel boundary blending between Earth surface and atmospheric halo
    float aa = 1.65 / max(uRadiusPx * uDpr, 1.0);
    float haloDist = max(0.0, dist - 1.0);
    float halo = exp(-haloDist * 9.5);
    float outerRing = 1.0 - smoothstep(1.0, 1.16, dist);
    vec3 haloColor = mix(vec3(0.06, 0.48, 0.34), vec3(0.12, 0.85, 0.38), halo);
    float haloAlpha = halo * outerRing * 0.58;
    vec4 haloFrag = vec4(haloColor * haloAlpha, haloAlpha);

    if (dist >= 1.0 + aa) {
      gl_FragColor = haloFrag;
      return;
    }

    vec2 surfPos = pos / max(dist, 1.0);
    float z = sqrt(max(0.0, 1.0 - dot(surfPos, surfPos)));
    vec3 normalCam = normalize(vec3(surfPos.x, surfPos.y, z));
    vec3 worldPos = rotateGlobeInverse(normalCam, uYaw, uPitch);

    float lat = asin(clamp(worldPos.y, -1.0, 1.0));
    float lon = atan(worldPos.x, worldPos.z);

    float u = lon / (2.0 * PI) + 0.5;
    // Canvas Y=0 (North) sits at WebGL texture t=0 when UNPACK_FLIP_Y_WEBGL is false
    float v = 0.5 - lat / PI;

    // 4-tap rotated-grid supersampling eliminates minification aliasing & horizon shimmer
    float foreshorten = max(0.35, z);
    float cosLat = max(0.28, cos(lat));
    float du = min(0.004, 0.48 / (2.0 * PI * max(uRadiusPx, 1.0) * cosLat * foreshorten));
    float dv = min(0.008, 0.48 / (PI * max(uRadiusPx, 1.0) * foreshorten));
    vec3 albedo = (
      texture2D(uAtlasTex, vec2(u - du * 0.35, v - dv * 0.85)).rgb +
      texture2D(uAtlasTex, vec2(u + du * 0.85, v - dv * 0.35)).rgb +
      texture2D(uAtlasTex, vec2(u + du * 0.35, v + dv * 0.85)).rgb +
      texture2D(uAtlasTex, vec2(u - du * 0.85, v + dv * 0.35)).rgb
    ) * 0.25;
    vec3 mask = texture2D(uMaskTex, vec2(u, v)).rgb;
    float isLand = mask.r;
    float is2030 = mask.g;
    float isHost = mask.b;

    // Stadium/sun directional illumination
    vec3 sunDir = normalize(vec3(-0.55, 0.42, 0.72));
    float ndl = dot(normalCam, sunDir);
    float diffuse = smoothstep(-0.35, 0.85, ndl);
    float ambient = 0.34;

    // Specular glint on ocean only
    vec3 halfVec = normalize(sunDir + vec3(0.0, 0.0, 1.0));
    float spec = pow(max(dot(normalCam, halfVec), 0.0), 42.0) * (1.0 - isLand);

    // Limb Fresnel atmosphere glow
    float fresnel = pow(1.0 - z, 2.8);
    vec3 rimColor = mix(vec3(0.08, 0.72, 0.42), vec3(0.85, 0.78, 0.66), 0.25);

    // Subtle luminous boost on 2030 flags & pulsing shimmer on host countries
    float hostPulse = 0.5 + 0.5 * sin(uTime * 2.6);
    float flagBoost = mix(1.0, 1.24, is2030) + isHost * 0.14 * hostPulse;

    vec3 lit = albedo * (ambient + 0.86 * diffuse) * flagBoost;
    lit += vec3(0.28, 0.65, 0.72) * spec * 0.38;
    lit += rimColor * fresnel * 0.62;

    // Seamless anti-aliased transition directly from Earth's rim into the atmospheric halo
    float surfaceMask = 1.0 - smoothstep(1.0 - aa, 1.0 + aa, dist);
    gl_FragColor = mix(haloFrag, vec4(lit, 1.0), surfaceMask);
  }
`;

/**
 * Builds the indexed country list once from the TopoJSON atlas:
 * attaches `WorldCup2030Country` metadata and computes polygon bounding boxes
 * plus a fallback `[lon, lat]` center for countries without explicit World Cup coordinates.
 */
export function buildIndexedAtlas(): ReadonlyArray<IndexedAtlasCountry> {
  return getWorldCountries().map((country) => {
    const worldCup = WORLD_CUP_2030_BY_ID.get(country.id) ?? null;
    let largestArea = -1;
    let fallbackCenter: readonly [number, number] = [0, 0];

    const bounds: PolygonBounds[] = country.polygons.map((rings) => {
      let minLon = Infinity;
      let maxLon = -Infinity;
      let minLat = Infinity;
      let maxLat = -Infinity;
      for (const ring of rings) {
        for (const [lon, lat] of ring) {
          if (lon < minLon) minLon = lon;
          if (lon > maxLon) maxLon = lon;
          if (lat < minLat) minLat = lat;
          if (lat > maxLat) maxLat = lat;
        }
      }
      const area = Math.max(0, maxLon - minLon) * Math.max(0, maxLat - minLat);
      if (area > largestArea) {
        largestArea = area;
        fallbackCenter = [(minLon + maxLon) * 0.5, (minLat + maxLat) * 0.5];
      }
      return { minLon, maxLon, minLat, maxLat, rings };
    });
    return {
      country,
      worldCup,
      bounds,
      centerCoords: worldCup?.coords ?? fallbackCenter,
    };
  });
}

/**
 * Ray-casting point-in-polygon check on a single closed lon/lat ring.
 * Skips edges crossing the +/-180 deg antimeridian seam to avoid false horizontal spans.
 */
function pointInRing(lon: number, lat: number, ring: ReadonlyArray<readonly [number, number]>): boolean {
  let inside = false;
  for (let i = 0, j = ring.length - 1; i < ring.length; j = i++) {
    const xi = ring[i][0];
    const yi = ring[i][1];
    const xj = ring[j][0];
    const yj = ring[j][1];
    if (Math.abs(xi - xj) > 180) {
      continue;
    }
    const intersects = yi > lat !== yj > lat && lon < ((xj - xi) * (lat - yi)) / (yj - yi + 1e-12) + xi;
    if (intersects) {
      inside = !inside;
    }
  }
  return inside;
}

/**
 * Checks whether `(lon, lat)` lies inside a polygon's bounding box, inside its outer ring (`rings[0]`),
 * and outside any interior hole rings (`rings[1..]`, e.g. enclaves like Lesotho inside South Africa).
 */
function pointInPolygonBounds(lon: number, lat: number, poly: PolygonBounds): boolean {
  if (lon < poly.minLon || lon > poly.maxLon || lat < poly.minLat || lat > poly.maxLat) {
    return false;
  }
  if (poly.rings.length === 0 || !pointInRing(lon, lat, poly.rings[0])) {
    return false;
  }
  for (let i = 1; i < poly.rings.length; i++) {
    if (pointInRing(lon, lat, poly.rings[i])) {
      return false;
    }
  }
  return true;
}

/**
 * Finds which country contains `(lonDeg, latDeg)` by scanning indexed polygon bounds.
 * Skips Antarctica (`'010'`) so hovering the southern ocean cap doesn't hijack clicks.
 */
export function pickCountryAtLonLat(
  lonDeg: number,
  latDeg: number,
  atlas: ReadonlyArray<IndexedAtlasCountry>,
): PickedCountry | null {
  for (const item of atlas) {
    if (item.country.id === '010') {
      continue;
    }
    for (const poly of item.bounds) {
      if (pointInPolygonBounds(lonDeg, latDeg, poly)) {
        return {
          id: item.country.id,
          name: item.worldCup?.name ?? item.country.name,
          worldCupCountry: item.worldCup,
          lon: lonDeg,
          lat: latDeg,
          centerCoords: item.centerCoords,
        };
      }
    }
  }
  return null;
}

/** Converts geographic `(lonDeg, latDeg)` in degrees to a 3D point on the unit sphere. */
export function lonLatToUnitVec3(lonDeg: number, latDeg: number): Vec3 {
  const lon = lonDeg * DEG_TO_RAD;
  const lat = latDeg * DEG_TO_RAD;
  const cosLat = Math.cos(lat);
  return {
    x: cosLat * Math.sin(lon),
    y: Math.sin(lat),
    z: cosLat * Math.cos(lon),
  };
}

/** Rotates a world-space unit vector into camera space using yaw (longitude) then pitch (latitude). */
export function rotateVec3ToCamera(v: Vec3, yaw: number, pitch: number): Vec3 {
  const cy = Math.cos(yaw);
  const sy = Math.sin(yaw);
  const x1 = v.x * cy - v.z * sy;
  const z1 = v.x * sy + v.z * cy;

  const cp = Math.cos(pitch);
  const sp = Math.sin(pitch);
  const y2 = v.y * cp - z1 * sp;
  const z2 = v.y * sp + z1 * cp;

  return { x: x1, y: y2, z: z2 };
}

/** Inverse of `rotateVec3ToCamera`: maps a camera-space surface point back to world coordinates. */
export function inverseRotateCameraToWorld(v: Vec3, yaw: number, pitch: number): Vec3 {
  const cp = Math.cos(pitch);
  const sp = Math.sin(pitch);
  const y1 = v.y * cp + v.z * sp;
  const z1 = -v.y * sp + v.z * cp;

  const cy = Math.cos(yaw);
  const sy = Math.sin(yaw);
  return {
    x: v.x * cy + z1 * sy,
    y: y1,
    z: -v.x * sy + z1 * cy,
  };
}

/**
 * Converts a 2D pointer coordinate `(px, py)` on the stage into `[lon, lat]` degrees on the sphere.
 * Returns `null` if the pointer is outside the globe circle (`r2 > 1`).
 */
export function screenPointToLonLat(
  px: number,
  py: number,
  centerX: number,
  centerY: number,
  radiusPx: number,
  camera: GlobeCameraState,
): { lon: number; lat: number } | null {
  if (radiusPx <= 0) {
    return null;
  }
  const nx = (px - centerX) / radiusPx;
  const ny = -(py - centerY) / radiusPx;
  const r2 = nx * nx + ny * ny;
  if (r2 > 1) {
    return null;
  }
  const z = Math.sqrt(Math.max(0, 1 - r2));
  const world = inverseRotateCameraToWorld({ x: nx, y: ny, z }, camera.yaw, camera.pitch);
  const lat = Math.asin(Math.max(-1, Math.min(1, world.y))) * RAD_TO_DEG;
  const lon = Math.atan2(world.x, world.z) * RAD_TO_DEG;
  return { lon, lat };
}

/** Projects a 3D world-space unit vector onto 2D canvas pixel coordinates (`altitudeScale > 1` lifts arcs above the surface). */
export function projectUnitVec3(
  v: Vec3,
  centerX: number,
  centerY: number,
  radiusPx: number,
  camera: GlobeCameraState,
  altitudeScale = 1,
): ProjectedPoint {
  const cam = rotateVec3ToCamera(v, camera.yaw, camera.pitch);
  return {
    x: centerX + cam.x * radiusPx * altitudeScale,
    y: centerY - cam.y * radiusPx * altitudeScale,
    z: cam.z,
    visible: cam.z > 0,
  };
}

/** Unwraps consecutive longitudes across the +/-180 deg dateline so drawn canvas polygons never stretch across the map. */
function unwrapRing(ring: ReadonlyArray<readonly [number, number]>, isAntarctica: boolean): Array<[number, number]> {
  if (ring.length === 0) {
    return [];
  }
  const result: Array<[number, number]> = [[ring[0][0], ring[0][1]]];
  for (let i = 1; i < ring.length; i++) {
    let lon = ring[i][0];
    const lat = ring[i][1];
    if (!isAntarctica) {
      const prevLon = result[i - 1][0];
      while (lon - prevLon > 180) lon -= 360;
      while (lon - prevLon < -180) lon += 360;
    }
    result.push([lon, lat]);
  }
  return result;
}

/** Traces a country's polygon rings onto a 2D equirectangular canvas and returns its pixel bounding box. */
function traceEquirectangularPolygon(
  ctx: CanvasRenderingContext2D,
  rings: ReadonlyArray<ReadonlyArray<readonly [number, number]>>,
  width: number,
  height: number,
  isAntarctica: boolean,
  offsetLon = 0,
): { minX: number; maxX: number; minY: number; maxY: number } {
  let minX = Infinity;
  let maxX = -Infinity;
  let minY = Infinity;
  let maxY = -Infinity;

  ctx.beginPath();
  for (const rawRing of rings) {
    const ring = unwrapRing(rawRing, isAntarctica);
    for (let i = 0; i < ring.length; i++) {
      const x = ((ring[i][0] + offsetLon + 180) / 360) * width;
      const y = ((90 - ring[i][1]) / 180) * height;
      if (x < minX) minX = x;
      if (x > maxX) maxX = x;
      if (y < minY) minY = y;
      if (y > maxY) maxY = y;
      if (i === 0) {
        ctx.moveTo(x, y);
      } else {
        ctx.lineTo(x, y);
      }
    }
    ctx.closePath();
  }
  return { minX, maxX, minY, maxY };
}

/** Draws a 3-stripe fallback flag from the country's `palette` before SVG flag images finish loading. */
function drawPaletteFallbackFlag(
  ctx: CanvasRenderingContext2D,
  palette: readonly [string, string, string],
  minX: number,
  minY: number,
  boxW: number,
  boxH: number,
): void {
  const stripeH = boxH / 3;
  ctx.fillStyle = palette[0];
  ctx.fillRect(minX, minY, boxW, stripeH + 1);
  ctx.fillStyle = palette[1];
  ctx.fillRect(minX, minY + stripeH, boxW, stripeH + 1);
  ctx.fillStyle = palette[2];
  ctx.fillRect(minX, minY + stripeH * 2, boxW, stripeH + 1);
}

/** Wraps a number into the half-open unit interval `[0, 1)` even when `value` is negative. */
function positiveMod1(value: number): number {
  return ((value % 1) + 1) % 1;
}

/**
 * Self-contained 3D WebGL + 2D Canvas rendering engine for the World Cup 2030 globe.
 *
 * Manages:
 * - Offscreen equirectangular atlas & shader-mask canvases
 * - Asynchronous SVG flag image preloading and batched atlas repaints
 * - WebGL shader compilation, texture uploads, and 2D fallback rendering
 * - 2D overlay animations (starfield, orbital rings, country highlights, flight arcs, beacons)
 */
export class WorldCupGlobeEngine {
  private readonly atlas: ReadonlyArray<IndexedAtlasCountry>;
  private readonly atlasCanvas: HTMLCanvasElement;
  private readonly maskCanvas: HTMLCanvasElement;
  private readonly flagImages = new Map<string, HTMLImageElement>();

  private readonly atlasWidth = DEFAULT_ATLAS_WIDTH;
  private readonly atlasHeight = DEFAULT_ATLAS_HEIGHT;

  private gl: WebGLRenderingContext | null = null;
  private glProgram: WebGLProgram | null = null;
  private glAtlasTex: WebGLTexture | null = null;
  private glMaskTex: WebGLTexture | null = null;
  private texturesDirty = true;

  private readonly stars: ReadonlyArray<StarParticle>;
  private readonly arcs: ReadonlyArray<FlightArc>;
  private readonly hostCountries: ReadonlyArray<WorldCup2030Country>;

  /** Builds the indexed atlas, offscreen canvases, starfield, flight arcs, and starts flag preloading. */
  constructor(private readonly onReadyForRepaint: () => void) {
    this.atlas = buildIndexedAtlas();
    this.atlasCanvas = document.createElement('canvas');
    this.atlasCanvas.width = this.atlasWidth;
    this.atlasCanvas.height = this.atlasHeight;

    this.maskCanvas = document.createElement('canvas');
    this.maskCanvas.width = MASK_WIDTH;
    this.maskCanvas.height = MASK_HEIGHT;

    this.hostCountries = WORLD_CUP_2030_COUNTRIES.filter((c) => c.role !== 'qualifier');
    this.stars = this.createStarfield(130);
    this.arcs = this.createFlightArcs();

    this.paintAtlasTextures();
    this.preloadFlagImages();
  }

  /** Returns the decoded & indexed country atlas used by pointer hit-testing. */
  getAtlas(): ReadonlyArray<IndexedAtlasCountry> {
    return this.atlas;
  }

  /**
   * Initializes the WebGL context, compiles shaders, creates the full-screen quad buffer,
   * and allocates GPU textures. Returns `false` so callers automatically fall back to 2D Canvas.
   */
  initWebGL(canvas: HTMLCanvasElement): boolean {
    let gl: WebGLRenderingContext | null = null;
    try {
      gl = canvas.getContext('webgl', { alpha: true, antialias: true, premultipliedAlpha: true });
    } catch {
      return false;
    }
    if (!gl) {
      return false;
    }

    const vs = this.compileShader(gl, gl.VERTEX_SHADER, VERTEX_SHADER_SRC);
    const fs = this.compileShader(gl, gl.FRAGMENT_SHADER, FRAGMENT_SHADER_SRC);
    if (!vs || !fs) {
      return false;
    }

    const program = gl.createProgram();
    if (!program) {
      return false;
    }
    gl.attachShader(program, vs);
    gl.attachShader(program, fs);
    gl.linkProgram(program);
    if (!gl.getProgramParameter(program, gl.LINK_STATUS)) {
      return false;
    }

    const quadBuffer = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, quadBuffer);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);

    const aPos = gl.getAttribLocation(program, 'aPos');
    gl.enableVertexAttribArray(aPos);
    gl.vertexAttribPointer(aPos, 2, gl.FLOAT, false, 0, 0);

    const maxTexSize = gl.getParameter(gl.MAX_TEXTURE_SIZE) as number | null;
    if (typeof maxTexSize === 'number' && maxTexSize > 0 && maxTexSize < this.atlasWidth) {
      this.atlasCanvas.width = 2048;
      this.atlasCanvas.height = 1024;
      this.paintAtlasTextures();
    }

    this.gl = gl;
    this.glProgram = program;
    this.glAtlasTex = this.createTexture(gl, gl.REPEAT);
    this.glMaskTex = this.createTexture(gl, gl.REPEAT);
    this.texturesDirty = true;
    return true;
  }

  /** Renders one full animation frame: the 3D sphere (WebGL or 2D fallback) followed by the 2D overlay. */
  renderFrame(
    webglCanvas: HTMLCanvasElement,
    overlayCanvas: HTMLCanvasElement,
    widthPx: number,
    heightPx: number,
    dpr: number,
    camera: GlobeCameraState,
    zoom: number,
    timeSec: number,
    hoveredCountry: PickedCountry | null,
    focusedCountryId: string | null,
    focusedWorldCup: WorldCup2030Country | null,
    showArcs: boolean,
  ): void {
    const { centerX, centerY, radiusPx } = this.getGlobeMetrics(widthPx, heightPx, zoom);
    if (widthPx <= 0 || heightPx <= 0 || radiusPx <= 0 || !Number.isFinite(radiusPx)) {
      return;
    }

    if (this.gl && this.glProgram) {
      this.renderWebGL(webglCanvas, widthPx, heightPx, dpr, centerX, centerY, radiusPx, camera, timeSec);
    } else {
      this.renderFallback2DGlobe(webglCanvas, widthPx, heightPx, dpr, centerX, centerY, radiusPx, camera);
    }

    this.renderOverlay(
      overlayCanvas,
      widthPx,
      heightPx,
      dpr,
      centerX,
      centerY,
      radiusPx,
      camera,
      timeSec,
      hoveredCountry,
      focusedCountryId,
      focusedWorldCup,
      showArcs,
    );
  }

  /** Computes the globe center `(centerX, centerY)` and radius in CSS pixels for the current stage size and zoom. */
  getGlobeMetrics(
    widthPx: number,
    heightPx: number,
    zoom = 1,
  ): { centerX: number; centerY: number; radiusPx: number } {
    return {
      centerX: widthPx * 0.5,
      centerY: heightPx * 0.5,
      radiusPx: Math.min(widthPx, heightPx) * 0.37 * zoom,
    };
  }

  /** Draws the WebGL ray-cast globe frame and uploads offscreen textures if flags just finished loading. */
  private renderWebGL(
    canvas: HTMLCanvasElement,
    widthPx: number,
    heightPx: number,
    dpr: number,
    centerX: number,
    centerY: number,
    radiusPx: number,
    camera: GlobeCameraState,
    timeSec: number,
  ): void {
    const gl = this.gl;
    const program = this.glProgram;
    if (!gl || !program) {
      return;
    }

    const targetW = Math.max(1, Math.round(widthPx * dpr));
    const targetH = Math.max(1, Math.round(heightPx * dpr));
    if (canvas.width !== targetW || canvas.height !== targetH) {
      canvas.width = targetW;
      canvas.height = targetH;
    }

    gl.viewport(0, 0, targetW, targetH);
    gl.clearColor(0, 0, 0, 0);
    gl.clear(gl.COLOR_BUFFER_BIT);
    gl.useProgram(program);

    if (this.texturesDirty) {
      this.uploadTexture(gl, this.glAtlasTex, this.atlasCanvas, 0);
      this.uploadTexture(gl, this.glMaskTex, this.maskCanvas, 1);
      this.texturesDirty = false;
    }

    gl.uniform1i(gl.getUniformLocation(program, 'uAtlasTex'), 0);
    gl.uniform1i(gl.getUniformLocation(program, 'uMaskTex'), 1);
    gl.uniform2f(gl.getUniformLocation(program, 'uResolution'), widthPx, heightPx);
    gl.uniform2f(gl.getUniformLocation(program, 'uCenter'), centerX, centerY);
    gl.uniform1f(gl.getUniformLocation(program, 'uRadiusPx'), radiusPx);
    gl.uniform1f(gl.getUniformLocation(program, 'uYaw'), camera.yaw);
    gl.uniform1f(gl.getUniformLocation(program, 'uPitch'), camera.pitch);
    gl.uniform1f(gl.getUniformLocation(program, 'uTime'), timeSec);
    gl.uniform1f(gl.getUniformLocation(program, 'uDpr'), dpr);

    gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
  }

  /** Software 2D Canvas fallback used in environments without WebGL (e.g. headless tests or older GPUs). */
  private renderFallback2DGlobe(
    canvas: HTMLCanvasElement,
    widthPx: number,
    heightPx: number,
    dpr: number,
    centerX: number,
    centerY: number,
    radiusPx: number,
    camera: GlobeCameraState,
  ): void {
    const ctx = canvas.getContext('2d');
    if (!ctx) {
      return;
    }
    const targetW = Math.max(1, Math.round(widthPx * dpr));
    const targetH = Math.max(1, Math.round(heightPx * dpr));
    if (canvas.width !== targetW || canvas.height !== targetH) {
      canvas.width = targetW;
      canvas.height = targetH;
    }

    ctx.save();
    ctx.scale(dpr, dpr);
    ctx.clearRect(0, 0, widthPx, heightPx);

    const oceanGrad = ctx.createRadialGradient(
      centerX - radiusPx * 0.3,
      centerY - radiusPx * 0.3,
      radiusPx * 0.1,
      centerX,
      centerY,
      radiusPx,
    );
    oceanGrad.addColorStop(0, '#0c2c44');
    oceanGrad.addColorStop(0.7, '#051526');
    oceanGrad.addColorStop(1, '#030914');

    ctx.beginPath();
    ctx.arc(centerX, centerY, radiusPx, 0, Math.PI * 2);
    ctx.fillStyle = oceanGrad;
    ctx.fill();
    ctx.clip();

    for (const item of this.atlas) {
      if (item.country.id === '010') continue;
      for (const poly of item.bounds) {
        this.drawProjectedPolygon2D(ctx, poly.rings, centerX, centerY, radiusPx, camera, item.worldCup);
      }
    }

    ctx.restore();
  }

  /** Projects and paints a single country polygon onto the 2D fallback globe canvas. */
  private drawProjectedPolygon2D(
    ctx: CanvasRenderingContext2D,
    rings: ReadonlyArray<ReadonlyArray<readonly [number, number]>>,
    centerX: number,
    centerY: number,
    radiusPx: number,
    camera: GlobeCameraState,
    worldCup: WorldCup2030Country | null,
  ): void {
    const outer = rings[0];
    if (!outer || outer.length < 3) return;

    let anyVisible = false;
    const pts: ProjectedPoint[] = [];
    for (const [lon, lat] of outer) {
      const p = projectUnitVec3(lonLatToUnitVec3(lon, lat), centerX, centerY, radiusPx, camera);
      if (p.visible) anyVisible = true;
      pts.push(p);
    }
    if (!anyVisible) return;

    ctx.beginPath();
    let started = false;
    for (const pt of pts) {
      if (!pt.visible) continue;
      if (!started) {
        ctx.moveTo(pt.x, pt.y);
        started = true;
      } else {
        ctx.lineTo(pt.x, pt.y);
      }
    }
    ctx.closePath();

    if (worldCup) {
      let minX = Infinity;
      let maxX = -Infinity;
      let minY = Infinity;
      let maxY = -Infinity;
      for (const pt of pts) {
        if (!pt.visible) continue;
        if (pt.x < minX) minX = pt.x;
        if (pt.x > maxX) maxX = pt.x;
        if (pt.y < minY) minY = pt.y;
        if (pt.y > maxY) maxY = pt.y;
      }
      const boxW = Math.max(4, maxX - minX);
      const boxH = Math.max(4, maxY - minY);
      const flagImg = this.flagImages.get(worldCup.id);

      ctx.save();
      ctx.clip();
      if (flagImg && flagImg.complete && flagImg.naturalWidth > 0) {
        ctx.drawImage(flagImg, minX, minY, boxW, boxH);
      } else {
        drawPaletteFallbackFlag(ctx, worldCup.palette, minX, minY, boxW, boxH);
      }
      ctx.restore();

      ctx.strokeStyle = worldCup.role === 'qualifier' ? 'rgba(247,245,239,0.75)' : '#facc15';
      ctx.lineWidth = 1.2;
      ctx.stroke();
    } else {
      ctx.fillStyle = '#132721';
      ctx.fill();
      ctx.strokeStyle = 'rgba(41, 74, 63, 0.7)';
      ctx.lineWidth = 0.6;
      ctx.stroke();
    }
  }

  /** Draws all animated 2D HUD layers stacked on top of the 3D globe canvas. */
  private renderOverlay(
    canvas: HTMLCanvasElement,
    widthPx: number,
    heightPx: number,
    dpr: number,
    centerX: number,
    centerY: number,
    radiusPx: number,
    camera: GlobeCameraState,
    timeSec: number,
    hoveredCountry: PickedCountry | null,
    focusedCountryId: string | null,
    focusedWorldCup: WorldCup2030Country | null,
    showArcs: boolean,
  ): void {
    const ctx = canvas.getContext('2d');
    if (!ctx) {
      return;
    }

    const targetW = Math.max(1, Math.round(widthPx * dpr));
    const targetH = Math.max(1, Math.round(heightPx * dpr));
    if (canvas.width !== targetW || canvas.height !== targetH) {
      canvas.width = targetW;
      canvas.height = targetH;
    }

    ctx.save();
    ctx.scale(dpr, dpr);
    ctx.clearRect(0, 0, widthPx, heightPx);

    // 1. Twinkling starfield outside the sphere
    for (const star of this.stars) {
      const sx = star.x * widthPx;
      const sy = star.y * heightPx;
      const dx = sx - centerX;
      const dy = sy - centerY;
      if (dx * dx + dy * dy < radiusPx * radiusPx * 1.03) {
        continue;
      }
      const twinkle = 0.45 + 0.55 * Math.sin(timeSec * star.speed + star.phase);
      ctx.fillStyle = `rgba(247, 245, 239, ${(star.alpha * twinkle).toFixed(3)})`;
      ctx.beginPath();
      ctx.arc(sx, sy, star.radius, 0, Math.PI * 2);
      ctx.fill();
    }

    // 2. Front-arc orbital championship rings
    this.drawOrbitalRing(ctx, centerX, centerY, radiusPx * 1.24, radiusPx * 0.34, -0.32, timeSec, '#d8c7a8', 0.24);
    this.drawOrbitalRing(ctx, centerX, centerY, radiusPx * 1.34, radiusPx * 0.26, 0.28, -timeSec * 0.7, '#11d915', 0.16);

    // 3. Highlight hovered or focused country polygon on the globe
    const activeHighlightId = hoveredCountry?.id ?? focusedCountryId ?? null;
    if (activeHighlightId) {
      this.drawCountryHighlight(ctx, activeHighlightId, centerX, centerY, radiusPx, camera, timeSec);
    }

    // 4. Geodesic flight arcs connecting 2030 hosts & contenders
    if (showArcs) {
      this.drawFlightArcs(ctx, centerX, centerY, radiusPx, camera, timeSec);
    }

    // 5. Pulsing beacons + crisp floating badges for 2030 hosts & focused country
    this.drawHostBeacons(ctx, centerX, centerY, radiusPx, camera, timeSec, focusedWorldCup);

    ctx.restore();
  }

  /** Draws a tilted elliptical championship ring around the globe with an orbiting golden light bead. */
  private drawOrbitalRing(
    ctx: CanvasRenderingContext2D,
    cx: number,
    cy: number,
    rx: number,
    ry: number,
    tiltRad: number,
    angleOffset: number,
    color: string,
    alpha: number,
  ): void {
    ctx.save();
    ctx.translate(cx, cy);
    ctx.rotate(tiltRad);

    // Draw only the front half (0..PI) in front of the sphere; back half subtly dashed behind
    ctx.strokeStyle = color;
    ctx.globalAlpha = alpha;
    ctx.lineWidth = 1.25;
    ctx.beginPath();
    ctx.ellipse(0, 0, rx, ry, 0, 0, Math.PI);
    ctx.stroke();

    // Orbiting golden light bead
    const t = (angleOffset * 0.45) % (Math.PI * 2);
    const sinT = Math.sin(t);
    if (sinT >= 0) {
      const bx = Math.cos(t) * rx;
      const by = sinT * ry;
      ctx.globalAlpha = 0.9;
      ctx.fillStyle = '#facc15';
      ctx.shadowColor = '#facc15';
      ctx.shadowBlur = 10;
      ctx.beginPath();
      ctx.arc(bx, by, 2.6, 0, Math.PI * 2);
      ctx.fill();
    }

    ctx.restore();
  }

  /** Outlines and softly pulses the currently hovered or focused country's borders on the sphere. */
  private drawCountryHighlight(
    ctx: CanvasRenderingContext2D,
    countryId: string,
    centerX: number,
    centerY: number,
    radiusPx: number,
    camera: GlobeCameraState,
    timeSec: number,
  ): void {
    const item = this.atlas.find((c) => c.country.id === countryId);
    if (!item) return;

    const pulse = 0.65 + 0.35 * Math.sin(timeSec * 5.0);
    ctx.save();
    ctx.beginPath();
    ctx.arc(centerX, centerY, radiusPx, 0, Math.PI * 2);
    ctx.clip();

    for (const poly of item.bounds) {
      const outer = poly.rings[0];
      if (!outer || outer.length < 3) continue;

      let visibleCount = 0;
      const projected = outer.map(([lon, lat]) => {
        const pt = projectUnitVec3(lonLatToUnitVec3(lon, lat), centerX, centerY, radiusPx, camera);
        if (pt.visible) visibleCount++;
        return pt;
      });
      if (visibleCount < 2) continue;

      ctx.beginPath();
      let started = false;
      for (const pt of projected) {
        if (!pt.visible) {
          started = false;
          continue;
        }
        if (!started) {
          ctx.moveTo(pt.x, pt.y);
          started = true;
        } else {
          ctx.lineTo(pt.x, pt.y);
        }
      }
      ctx.fillStyle = `rgba(255, 255, 255, ${(0.16 * pulse).toFixed(3)})`;
      ctx.fill();
      ctx.strokeStyle = item.worldCup ? '#facc15' : '#38bdf8';
      ctx.lineWidth = 2.2;
      ctx.shadowColor = item.worldCup ? '#facc15' : '#38bdf8';
      ctx.shadowBlur = 10;
      ctx.stroke();
    }

    ctx.restore();
  }

  /**
   * Draws great-circle (SLERP) flight arcs between participating nations, complete with
   * glowing origin/destination pins, moving flight streaks, and arrival ripples.
   */
  private drawFlightArcs(
    ctx: CanvasRenderingContext2D,
    centerX: number,
    centerY: number,
    radiusPx: number,
    camera: GlobeCameraState,
    timeSec: number,
  ): void {
    const steps = 64;
    for (const arc of this.arcs) {
      const a = lonLatToUnitVec3(arc.from.coords[0], arc.from.coords[1]);
      const b = lonLatToUnitVec3(arc.to.coords[0], arc.to.coords[1]);
      const dot = Math.max(-1, Math.min(1, a.x * b.x + a.y * b.y + a.z * b.z));
      const omega = Math.acos(dot);
      const sinOmega = Math.sin(omega);

      const pts: ProjectedPoint[] = [];
      for (let i = 0; i <= steps; i++) {
        const t = i / steps;
        let x: number;
        let y: number;
        let z: number;
        if (sinOmega < 1e-4) {
          x = a.x;
          y = a.y;
          z = a.z;
        } else {
          const s0 = Math.sin((1 - t) * omega) / sinOmega;
          const s1 = Math.sin(t * omega) / sinOmega;
          x = s0 * a.x + s1 * b.x;
          y = s0 * a.y + s1 * b.y;
          z = s0 * a.z + s1 * b.z;
        }
        const elev = 1 + Math.sin(Math.PI * t) * arc.altitude;
        pts.push(projectUnitVec3({ x, y, z }, centerX, centerY, radiusPx, camera, elev));
      }

      const startPt = pts[0];
      const endPt = pts[steps];
      const minEndpointZ = Math.min(startPt.z, endPt.z);
      const endpointVisibility = Math.max(0, Math.min(1, (minEndpointZ + 0.04) / 0.22));
      if (endpointVisibility <= 0.01) {
        continue;
      }

      ctx.save();

      // Full continuous arc touching origin surface (t=0) and destination surface (t=1)
      ctx.beginPath();
      ctx.moveTo(startPt.x, startPt.y);
      for (let i = 1; i <= steps; i++) {
        ctx.lineTo(pts[i].x, pts[i].y);
      }
      ctx.strokeStyle = arc.color;
      ctx.globalAlpha = 0.45 * endpointVisibility;
      ctx.lineWidth = 1.4;
      ctx.stroke();

      // Glowing touchdown pins directly on both origin and destination countries
      for (const anchorPt of [startPt, endPt]) {
        ctx.globalAlpha = 0.9 * endpointVisibility;
        ctx.fillStyle = arc.color;
        ctx.shadowColor = arc.color;
        ctx.shadowBlur = 7;
        ctx.beginPath();
        ctx.arc(anchorPt.x, anchorPt.y, 2.3, 0, Math.PI * 2);
        ctx.fill();
      }

      // Smooth sub-step interpolated flight pulse reaching all the way to t=1
      const head = positiveMod1(timeSec * arc.speed + arc.offset);
      const headFloat = head * steps;
      const headFloor = Math.floor(headFloat);
      const headFrac = headFloat - headFloor;
      const nextIdx = Math.min(steps, headFloor + 1);
      const headX = pts[headFloor].x + (pts[nextIdx].x - pts[headFloor].x) * headFrac;
      const headY = pts[headFloor].y + (pts[nextIdx].y - pts[headFloor].y) * headFrac;

      const tailSpan = 10;
      const tailStart = Math.max(0, headFloor - tailSpan);
      ctx.beginPath();
      ctx.moveTo(pts[tailStart].x, pts[tailStart].y);
      for (let k = tailStart + 1; k <= headFloor; k++) {
        ctx.lineTo(pts[k].x, pts[k].y);
      }
      ctx.lineTo(headX, headY);

      ctx.strokeStyle = '#ffffff';
      ctx.shadowColor = arc.color;
      ctx.shadowBlur = 9;
      ctx.globalAlpha = 0.95 * endpointVisibility;
      ctx.lineWidth = 2.2;
      ctx.stroke();

      ctx.fillStyle = '#ffffff';
      ctx.beginPath();
      ctx.arc(headX, headY, 2.7, 0, Math.PI * 2);
      ctx.fill();

      // Arrival landing ripple when the flight reaches the destination country
      if (head > 0.84) {
        const landPhase = (head - 0.84) / 0.16;
        ctx.shadowBlur = 0;
        ctx.strokeStyle = arc.color;
        ctx.globalAlpha = (1 - landPhase) * 0.9 * endpointVisibility;
        ctx.lineWidth = 1.6;
        ctx.beginPath();
        ctx.arc(endPt.x, endPt.y, 2.5 + landPhase * 11, 0, Math.PI * 2);
        ctx.stroke();
      }

      ctx.restore();
    }
  }

  /** Draws pulsing surface beacons and floating 3-letter country badges for 2030 hosts and the focused country. */
  private drawHostBeacons(
    ctx: CanvasRenderingContext2D,
    centerX: number,
    centerY: number,
    radiusPx: number,
    camera: GlobeCameraState,
    timeSec: number,
    focusedCountry: WorldCup2030Country | null,
  ): void {
    const targets = new Map<string, WorldCup2030Country>();
    for (const host of this.hostCountries) {
      targets.set(host.id, host);
    }
    if (focusedCountry) {
      targets.set(focusedCountry.id, focusedCountry);
    }

    for (const nation of targets.values()) {
      const pt = projectUnitVec3(
        lonLatToUnitVec3(nation.coords[0], nation.coords[1]),
        centerX,
        centerY,
        radiusPx,
        camera,
      );
      if (pt.z <= 0.14) {
        continue;
      }

      const limbFade = Math.min(1, (pt.z - 0.14) / 0.25);
      const isMorocco = nation.id === '504';
      const isFocused = focusedCountry?.id === nation.id;
      const ringPhase = positiveMod1(timeSec * (isMorocco ? 1.15 : 0.85) + nation.coords[0]);
      const maxRing = isMorocco || isFocused ? 20 : 13;

      ctx.save();
      ctx.globalAlpha = limbFade * (1 - ringPhase) * 0.85;
      ctx.strokeStyle = isMorocco ? '#11d915' : '#facc15';
      ctx.lineWidth = 1.6;
      ctx.beginPath();
      ctx.arc(pt.x, pt.y, 3 + ringPhase * maxRing, 0, Math.PI * 2);
      ctx.stroke();

      ctx.globalAlpha = limbFade;
      ctx.fillStyle = isMorocco ? '#11d915' : '#facc15';
      ctx.shadowColor = isMorocco ? '#11d915' : '#facc15';
      ctx.shadowBlur = 10;
      ctx.beginPath();
      ctx.arc(pt.x, pt.y, isMorocco || isFocused ? 4.2 : 3.1, 0, Math.PI * 2);
      ctx.fill();

      // Label pill
      if (pt.z > 0.34 || isFocused) {
        ctx.shadowBlur = 0;
        const label = nation.code;
        ctx.font = '600 11px "Space Grotesk", sans-serif';
        const textW = ctx.measureText(label).width;
        const pillW = textW + 14;
        const pillH = 19;
        const px = pt.x + 8;
        const py = pt.y - 22;

        ctx.fillStyle = isMorocco ? 'rgba(16, 45, 36, 0.92)' : 'rgba(4, 5, 17, 0.84)';
        ctx.strokeStyle = isMorocco ? 'rgba(17, 217, 21, 0.75)' : 'rgba(250, 204, 21, 0.65)';
        ctx.lineWidth = 1;
        this.roundRectPath(ctx, px, py, pillW, pillH, 9.5);
        ctx.fill();
        ctx.stroke();

        ctx.fillStyle = '#f7f5ef';
        ctx.textBaseline = 'middle';
        ctx.fillText(label, px + 7, py + pillH * 0.5 + 0.5);
      }

      ctx.restore();
    }
  }

  /** Traces a rounded-rectangle path on a 2D canvas context for floating country code badges. */
  private roundRectPath(
    ctx: CanvasRenderingContext2D,
    x: number,
    y: number,
    w: number,
    h: number,
    r: number,
  ): void {
    ctx.beginPath();
    ctx.moveTo(x + r, y);
    ctx.lineTo(x + w - r, y);
    ctx.quadraticCurveTo(x + w, y, x + w, y + r);
    ctx.lineTo(x + w, y + h - r);
    ctx.quadraticCurveTo(x + w, y + h, x + w - r, y + h);
    ctx.lineTo(x + r, y + h);
    ctx.quadraticCurveTo(x, y + h, x, y + h - r);
    ctx.lineTo(x, y + r);
    ctx.quadraticCurveTo(x, y, x + r, y);
    ctx.closePath();
  }

  /**
   * Paints the base equirectangular world map (`atlasCanvas`) and WebGL surface mask (`maskCanvas`):
   * ocean gradient + lat/lon grid + non-participating slate countries + all 48 World Cup countries.
   */
  private paintAtlasTextures(): void {
    const ctx = this.atlasCanvas.getContext('2d');
    const maskCtx = this.maskCanvas.getContext('2d');
    if (!ctx || !maskCtx) {
      return;
    }

    const w = this.atlasCanvas.width;
    const h = this.atlasCanvas.height;
    ctx.imageSmoothingEnabled = true;
    ctx.imageSmoothingQuality = 'high';

    // Deep midnight-sapphire ocean
    const oceanGrad = ctx.createLinearGradient(0, 0, 0, h);
    oceanGrad.addColorStop(0, '#04101d');
    oceanGrad.addColorStop(0.5, '#072136');
    oceanGrad.addColorStop(1, '#04101d');
    ctx.fillStyle = oceanGrad;
    ctx.fillRect(0, 0, w, h);

    // Subtle ocean graticule
    ctx.strokeStyle = 'rgba(120, 195, 225, 0.08)';
    ctx.lineWidth = Math.max(1, w / 2048);
    for (let lon = -165; lon <= 165; lon += 15) {
      const x = ((lon + 180) / 360) * w;
      ctx.beginPath();
      ctx.moveTo(x, 0);
      ctx.lineTo(x, h);
      ctx.stroke();
    }
    for (let lat = -75; lat <= 75; lat += 15) {
      const y = ((90 - lat) / 180) * h;
      ctx.strokeStyle = lat === 0 ? 'rgba(216, 199, 168, 0.22)' : 'rgba(120, 195, 225, 0.08)';
      ctx.beginPath();
      ctx.moveTo(0, y);
      ctx.lineTo(w, y);
      ctx.stroke();
    }

    // Mask background (black = ocean)
    maskCtx.fillStyle = '#000000';
    maskCtx.fillRect(0, 0, MASK_WIDTH, MASK_HEIGHT);

    // Paint non-participating nations first in sleek dark atlas slate
    const scaleFactor = w / 2048;
    for (const item of this.atlas) {
      if (item.worldCup) continue;
      const isAntarctica = item.country.id === '010';
      for (const poly of item.bounds) {
        const offsets = isAntarctica ? [0] : [0, -360, 360];
        for (const offset of offsets) {
          if (offset !== 0 && poly.maxLon + offset < -180 && poly.minLon + offset > 180) continue;
          traceEquirectangularPolygon(ctx, poly.rings, w, h, isAntarctica, offset);
          ctx.fillStyle = isAntarctica ? '#0e1d26' : '#12241f';
          ctx.fill();
          ctx.strokeStyle = '#284a3e';
          ctx.lineWidth = 1.15 * scaleFactor;
          ctx.stroke();

          traceEquirectangularPolygon(maskCtx, poly.rings, MASK_WIDTH, MASK_HEIGHT, isAntarctica, offset);
          maskCtx.fillStyle = '#ff0000';
          maskCtx.fill();
        }
      }
    }

    // Paint all 48 World Cup 2030 countries with their flags!
    for (const item of this.atlas) {
      if (!item.worldCup) continue;
      this.paintWorldCupCountryOnAtlas(ctx, maskCtx, item, this.flagImages.get(item.worldCup.id) ?? null);
    }

    this.texturesDirty = true;
  }

  /** Draws one participating nation's flag (or fallback stripes) and border onto the equirectangular atlas. */
  private paintWorldCupCountryOnAtlas(
    ctx: CanvasRenderingContext2D,
    maskCtx: CanvasRenderingContext2D,
    item: IndexedAtlasCountry,
    flagImg: HTMLImageElement | null,
  ): void {
    const country = item.worldCup;
    if (!country) return;

    const w = this.atlasCanvas.width;
    const h = this.atlasCanvas.height;
    const scaleFactor = w / 2048;
    ctx.imageSmoothingEnabled = true;
    ctx.imageSmoothingQuality = 'high';

    const isHost = country.role !== 'qualifier';
    for (const poly of item.bounds) {
      for (const offset of [0, -360, 360]) {
        if (offset !== 0 && poly.minLon > -170 && poly.maxLon < 170) continue;

        ctx.save();
        const box = traceEquirectangularPolygon(ctx, poly.rings, w, h, false, offset);
        const boxW = Math.max(4, box.maxX - box.minX);
        const boxH = Math.max(4, box.maxY - box.minY);
        ctx.clip();

        if (flagImg && flagImg.complete && flagImg.naturalWidth > 0) {
          ctx.drawImage(flagImg, box.minX, box.minY, boxW, boxH);
        } else {
          drawPaletteFallbackFlag(ctx, country.palette, box.minX, box.minY, boxW, boxH);
        }
        ctx.restore();

        // Crisp country border
        traceEquirectangularPolygon(ctx, poly.rings, w, h, false, offset);
        ctx.strokeStyle = isHost ? '#facc15' : 'rgba(247, 245, 239, 0.92)';
        ctx.lineWidth = (isHost ? 2.2 : 1.45) * scaleFactor;
        ctx.stroke();

        // Shader mask (R = land, G = 2030 flag glow, B = host pulse)
        traceEquirectangularPolygon(maskCtx, poly.rings, MASK_WIDTH, MASK_HEIGHT, false, offset);
        maskCtx.fillStyle = isHost ? 'rgb(255, 255, 255)' : 'rgb(255, 255, 0)';
        maskCtx.fill();
      }
    }
  }

  /**
   * Asynchronously preloads all 48 SVG flag images and repaints the atlas in batches of 8
   * (or after a short 45ms debounce) so the UI stays responsive during initial load.
   */
  private preloadFlagImages(): void {
    if (typeof Image === 'undefined') {
      return;
    }

    let pendingBatch = 0;
    let flushTimer: ReturnType<typeof setTimeout> | null = null;

    const scheduleFlush = () => {
      if (flushTimer !== null) return;
      flushTimer = setTimeout(() => {
        flushTimer = null;
        pendingBatch = 0;
        this.repaintLoadedFlags();
      }, 45);
    };

    for (const country of WORLD_CUP_2030_COUNTRIES) {
      const img = new Image();
      img.decoding = 'async';
      img.onload = () => {
        this.flagImages.set(country.id, img);
        pendingBatch++;
        if (pendingBatch >= 8) {
          if (flushTimer !== null) {
            clearTimeout(flushTimer);
            flushTimer = null;
          }
          pendingBatch = 0;
          this.repaintLoadedFlags();
        } else {
          scheduleFlush();
        }
      };
      img.src = `assets/flags/svg/${country.flagFile}`;
    }
  }

  /** Repaints loaded SVG flags onto the offscreen atlas and notifies the component to redraw. */
  private repaintLoadedFlags(): void {
    const ctx = this.atlasCanvas.getContext('2d');
    const maskCtx = this.maskCanvas.getContext('2d');
    if (!ctx || !maskCtx) return;

    for (const item of this.atlas) {
      if (!item.worldCup) continue;
      const img = this.flagImages.get(item.worldCup.id);
      if (img) {
        this.paintWorldCupCountryOnAtlas(ctx, maskCtx, item, img);
      }
    }
    this.texturesDirty = true;
    this.onReadyForRepaint();
  }

  /** Compiles a GLSL vertex or fragment shader and returns `null` if compilation fails. */
  private compileShader(gl: WebGLRenderingContext, type: number, source: string): WebGLShader | null {
    const shader = gl.createShader(type);
    if (!shader) return null;
    gl.shaderSource(shader, source);
    gl.compileShader(shader);
    if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) {
      gl.deleteShader(shader);
      return null;
    }
    return shader;
  }

  /** Creates a WebGL texture with linear filtering and horizontal wrapping (for seamless longitude wrap). */
  private createTexture(gl: WebGLRenderingContext, wrapS: number): WebGLTexture | null {
    const tex = gl.createTexture();
    gl.bindTexture(gl.TEXTURE_2D, tex);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, wrapS);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
    return tex;
  }

  /** Uploads a 2D HTMLCanvasElement into the specified WebGL texture unit (`TEXTURE0` or `TEXTURE1`). */
  private uploadTexture(
    gl: WebGLRenderingContext,
    tex: WebGLTexture | null,
    source: HTMLCanvasElement,
    unit: number,
  ): void {
    if (!tex) return;
    gl.activeTexture(gl.TEXTURE0 + unit);
    gl.bindTexture(gl.TEXTURE_2D, tex);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, source);
  }

  /** Generates a deterministic starfield so twinkling stars stay consistent across reloads. */
  private createStarfield(count: number): ReadonlyArray<StarParticle> {
    const result: StarParticle[] = [];
    // Deterministic pseudo-random stars so visual layout stays crisp and reproducible
    let seed = 4219;
    const nextRand = () => {
      seed = (seed * 16807) % 2147483647;
      return (seed - 1) / 2147483646;
    };
    for (let i = 0; i < count; i++) {
      result.push({
        x: nextRand(),
        y: nextRand(),
        radius: 0.6 + nextRand() * 1.4,
        phase: nextRand() * Math.PI * 2,
        speed: 1.1 + nextRand() * 2.4,
        alpha: 0.35 + nextRand() * 0.6,
      });
    }
    return result;
  }

  /** Builds the curated list of 18 intercontinental World Cup 2030 flight corridors between nations. */
  private createFlightArcs(): ReadonlyArray<FlightArc> {
    const byId = WORLD_CUP_2030_BY_ID;
    const pairs: Array<[string, string, string, number]> = [
      // Mediterranean & European co-host corridors
      ['504', '724', '#11d915', 0.14], // Morocco -> Spain
      ['504', '620', '#facc15', 0.14], // Morocco -> Portugal
      ['724', '250', '#38bdf8', 0.15], // Spain -> France
      ['620', '826', '#facc15', 0.16], // Portugal -> United Kingdom
      ['250', '276', '#11d915', 0.14], // France -> Germany
      // African & Middle East corridors
      ['504', '686', '#11d915', 0.18], // Morocco -> Senegal
      ['504', '818', '#facc15', 0.2],  // Morocco -> Egypt
      ['818', '682', '#38bdf8', 0.16], // Egypt -> Saudi Arabia
      ['682', '634', '#d8c7a8', 0.14], // Saudi Arabia -> Qatar
      // Transatlantic & South American centenary corridors
      ['504', '076', '#11d915', 0.25], // Morocco -> Brazil
      ['504', '858', '#38bdf8', 0.28], // Morocco -> Uruguay
      ['858', '032', '#facc15', 0.14], // Uruguay -> Argentina
      ['032', '600', '#11d915', 0.14], // Argentina -> Paraguay
      ['076', '170', '#facc15', 0.18], // Brazil -> Colombia
      // North America & Asia-Pacific corridors
      ['840', '484', '#38bdf8', 0.16], // USA -> Mexico
      ['840', '124', '#11d915', 0.14], // USA -> Canada
      ['392', '410', '#facc15', 0.14], // Japan -> South Korea
      ['392', '036', '#38bdf8', 0.26], // Japan -> Australia
    ];

    const arcs: FlightArc[] = [];
    pairs.forEach(([fromId, toId, color, altitude], idx) => {
      const from = byId.get(fromId);
      const to = byId.get(toId);
      if (from && to) {
        arcs.push({
          from,
          to,
          color,
          altitude,
          speed: 0.24 + (idx % 3) * 0.06,
          offset: (idx * 0.19) % 1,
        });
      }
    });
    return arcs;
  }
}
