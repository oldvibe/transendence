// core/routing/app-routes.ts

import { Routes } from "@angular/router";

// Patterns: the form the route configuration uses (no leading slash)
export const ROUTE_PATTERNS = {
  home: '',
  login: 'login',
  register: 'register',
  matches: 'matches',
  matchDetail: 'matches/:matchId',
  cities: 'cities',
  cityDetail: 'cities/:cityId',
  trips: 'trips',
  tripsNew: 'trips/new',
  tripDetail: 'trips/:tripId',
  tripEdit: 'trips/:tripId/edit',
  tripItemNew: 'trips/:tripId/items/new',
  community: 'community',
  places: 'explore/places',
  hotels: 'explore/hotels',
  restaurants: 'explore/restaurants',
  transport: 'explore/transport',
  account: 'account',
  accountProfile: 'account/profile',
  accountPhoto: 'account/photo',
  accountPreferences: 'account/preferences',
  accountSecurity: 'account/security',
  accountDelete: 'account/delete',
  admin: 'admin',
  twoFactorVerify: 'auth/2fa/verify',
  legalTerms: 'legal/terms',
  legalPrivacy: 'legal/privacy',
  sessionCheck: 'session-check',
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
  tripsNew: `/${ROUTE_PATTERNS.tripsNew}`,
  tripDetail: (tripId: string) =>
    `/${ROUTE_PATTERNS.tripDetail.replace(':tripId', encodeURIComponent(tripId))}`,
  tripEdit: (tripId: string) =>
    `/${ROUTE_PATTERNS.tripEdit.replace(':tripId', encodeURIComponent(tripId))}`,
  tripItemNew: (tripId: string) =>
    `/${ROUTE_PATTERNS.tripItemNew.replace(':tripId', encodeURIComponent(tripId))}`,
  community: `/${ROUTE_PATTERNS.community}`,
  places: `/${ROUTE_PATTERNS.places}`,
  hotels: `/${ROUTE_PATTERNS.hotels}`,
  restaurants: `/${ROUTE_PATTERNS.restaurants}`,
  transport: `/${ROUTE_PATTERNS.transport}`,
  account: `/${ROUTE_PATTERNS.account}`,
  accountProfile: `/${ROUTE_PATTERNS.accountProfile}`,
  accountPhoto: `/${ROUTE_PATTERNS.accountPhoto}`,
  accountPreferences: `/${ROUTE_PATTERNS.accountPreferences}`,
  accountSecurity: `/${ROUTE_PATTERNS.accountSecurity}`,
  accountDelete: `/${ROUTE_PATTERNS.accountDelete}`,
  twoFactorVerify: `/${ROUTE_PATTERNS.twoFactorVerify}`,
  admin: `/${ROUTE_PATTERNS.admin}`,
  legalTerms: `/${ROUTE_PATTERNS.legalTerms}`,
  legalPrivacy: `/${ROUTE_PATTERNS.legalPrivacy}`,
  forbidden: `/${ROUTE_PATTERNS.forbidden}`,
  matchDetail: (matchId: string) =>
    `/${ROUTE_PATTERNS.matchDetail.replace(':matchId', encodeURIComponent(matchId))}`,
  cityDetail: (cityId: string) =>
    `/${ROUTE_PATTERNS.cityDetail.replace(':cityId', encodeURIComponent(cityId))}`,
} as const;
