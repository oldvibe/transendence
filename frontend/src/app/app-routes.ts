// core/routing/app-routes.ts

import { Routes } from "@angular/router";

// Patterns: the form the route configuration uses (no leading slash)
export const ROUTE_PATTERNS = {
  home: '',
  login: 'login',
  register: 'register',
  sessionCheck: 'session-check',
  cities: 'cities',
  trips: 'trips',
  community: 'community',
  cityDetail: 'cities/:cityId',
  matches: 'matches',
  profile: 'profile',
} as const;

// Absolute URLs: what navigation and redirects use
export const APP_ROUTES = {
  home: '/',
  login: `/${ROUTE_PATTERNS.login}`,
  register: `/${ROUTE_PATTERNS.register}`,
  sessionCheck: `/${ROUTE_PATTERNS.sessionCheck}`,
  cities: `/${ROUTE_PATTERNS.cities}`,
  trips: `/${ROUTE_PATTERNS.trips}`,
  community: `/${ROUTE_PATTERNS.community}`,
  profile: `/${ROUTE_PATTERNS.profile}`,

  cityDetail: (cityId: string) =>
    `/${ROUTE_PATTERNS.cityDetail.replace(':cityId', encodeURIComponent(cityId))}`,
  matches: `/${ROUTE_PATTERNS.matches}`,
} as const;
