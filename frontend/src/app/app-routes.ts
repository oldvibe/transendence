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
  places: 'places',
  account: 'account',
  admin: 'admin',
  forbidden: 'forbidden'
} as const;

// Absolute URLs: what navigation and redirects use
export const APP_ROUTES = {
  home: '/',
  login: `/${ROUTE_PATTERNS.login}`,
  register: `/${ROUTE_PATTERNS.register}`,
  sessionCheck: `/${ROUTE_PATTERNS.sessionCheck}`,
  cities: `/${ROUTE_PATTERNS.cities}`,
  matches: `/${ROUTE_PATTERNS.matches}`,
  trips: `/${ROUTE_PATTERNS.trips}`,
  community: `/${ROUTE_PATTERNS.community}`,
  places: `/${ROUTE_PATTERNS.places}`,
  account: `/${ROUTE_PATTERNS.account}`,
  admin: `/${ROUTE_PATTERNS.admin}`,
  forbidden: `/${ROUTE_PATTERNS.forbidden}`,
  cityDetail: (cityId: string) =>
    `/${ROUTE_PATTERNS.cityDetail.replace(':cityId', encodeURIComponent(cityId))}`,
} as const;
