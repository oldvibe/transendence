import { Routes } from '@angular/router';
import type { Account } from './features/account/account';
import { authGuard } from './core/guards/auth.guard';
import { roleGuard } from './core/guards/role.guard';
import { ROUTE_PATTERNS } from './app-routes';

const loadCatalog = () => import('./features/catalog/catalog').then((m) => m.Catalog);
const loadTripForm = () => import('./features/trips/pages/trip-form/trip-form').then((m) => m.TripForm);
const loadAccount = () => import('./features/account/account').then((m) => m.Account);
const loadLegalDocument = () =>
  import('./features/legal/legal-document/legal-document').then((m) => m.LegalDocument);

export const routes: Routes = [
  {
    path: ROUTE_PATTERNS.home,
    loadComponent: () => import('./features/home/pages/home/home').then((m) => m.Home),
    title: 'titles.home',
  },
  {
    path: ROUTE_PATTERNS.matches,
    loadComponent: () => import('./features/matches/pages/matches/matches').then((m) => m.Matches),
    title: 'titles.matches',
  },
  {
    path: ROUTE_PATTERNS.matchDetail,
    loadComponent: () =>
      import('./features/matches/pages/match-detail/match-detail').then((m) => m.MatchDetail),
  },
  {
    path: ROUTE_PATTERNS.cityDetail,
    loadComponent: () =>
      import('./features/cities/pages/city-detail/city-detail').then((m) => m.CityDetail),
    title: 'titles.cities',
  },
  {
    path: ROUTE_PATTERNS.cities,
    loadComponent: () => import('./features/cities/pages/cities/cities').then((m) => m.Cities),
    title: 'titles.cities',
  },
  { path: 'catalog', loadComponent: loadCatalog, title: 'titles.catalog' },
  { path: 'restaurants', redirectTo: ROUTE_PATTERNS.restaurants, pathMatch: 'full' },
  {
    path: ROUTE_PATTERNS.trips,
    loadComponent: () => import('./features/trips/pages/trips/trips').then((m) => m.Trips),
    title: 'titles.trips',
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.tripsNew,
    loadComponent: loadTripForm,
    title: 'titles.createTrip',
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.tripDetail,
    loadComponent: () =>
      import('./features/trips/pages/trip-detail/trip-detail').then((m) => m.TripDetail),
    title: 'titles.trips',
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.tripEdit,
    loadComponent: loadTripForm,
    data: { mode: 'edit' },
    title: 'titles.editTrip',
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.tripItemNew,
    loadComponent: () =>
      import('./features/trips/pages/trip-item-form/trip-item-form').then((m) => m.TripItemForm),
    title: 'titles.createTripItem',
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.community,
    loadComponent: () =>
      import('./features/community/pages/community/community').then((m) => m.Community),
    title: 'titles.community',
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.places,
    loadComponent: loadCatalog,
    data: { category: 'places' },
    title: 'titles.places',
  },
  {
    path: ROUTE_PATTERNS.hotels,
    loadComponent: loadCatalog,
    data: { category: 'hotels' },
    title: 'titles.hotels',
  },
  {
    path: ROUTE_PATTERNS.restaurants,
    loadComponent: () =>
      import('./features/restaurants/restaurants').then((m) => m.Restaurants),
    title: 'titles.restaurants',
  },
  {
    path: ROUTE_PATTERNS.transport,
    loadComponent: loadCatalog,
    data: { category: 'transport' },
    title: 'titles.transport',
  },
  {
    path: ROUTE_PATTERNS.account,
    pathMatch: 'full',
    redirectTo: ROUTE_PATTERNS.accountProfile,
  },
  {
    path: ROUTE_PATTERNS.accountProfile,
    loadComponent: loadAccount,
    data: { section: 'profile' },
    title: 'titles.account',
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.accountPhoto,
    loadComponent: loadAccount,
    data: { section: 'photo' },
    title: 'titles.account',
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.accountPreferences,
    loadComponent: loadAccount,
    data: { section: 'preferences' },
    title: 'titles.account',
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.accountSecurity,
    loadComponent: loadAccount,
    data: { section: 'security' },
    title: 'titles.account',
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.accountDelete,
    loadComponent: loadAccount,
    data: { section: 'delete' },
    title: 'titles.account',
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.legalTerms,
    loadComponent: loadLegalDocument,
    title: 'titles.legalTerms',
    data: { legalDocument: 'terms' },
  },
  {
    path: ROUTE_PATTERNS.legalPrivacy,
    loadComponent: loadLegalDocument,
    title: 'titles.legalPrivacy',
    data: { legalDocument: 'privacy' },
  },
  {
    path: ROUTE_PATTERNS.admin,
    loadComponent: () => import('./features/admin/pages/admin/admin').then((m) => m.Admin),
    title: 'titles.admin',
    data: { roles: ['ADMIN'] },
    canActivate: [authGuard, roleGuard],
  },
  {
    path: '',
    loadComponent: () =>
      import('./core/layout/auth-layout/auth-layout').then((m) => m.AuthLayout),
    children: [
      {
        path: ROUTE_PATTERNS.login,
        loadComponent: () => import('./features/auth/pages/login/login').then((m) => m.Login),
        title: 'titles.login',
      },
      {
        path: ROUTE_PATTERNS.register,
        loadComponent: () =>
          import('./features/auth/pages/register/register').then((m) => m.Register),
        title: 'titles.register',
      },
      {
        path: ROUTE_PATTERNS.twoFactorVerify,
        loadComponent: () =>
          import('./features/auth/pages/2fa-verify/two-factor-verify').then(
            (m) => m.TwoFactorVerify,
          ),
        title: 'titles.twoFactorVerify',
      },
    ],
  },
  {
    path: ROUTE_PATTERNS.sessionCheck,
    loadComponent: () =>
      import('./features/auth/pages/session-check/session-check').then((m) => m.SessionCheck),
    title: 'titles.sessionCheck',
  },
  {
    path: ROUTE_PATTERNS.forbidden,
    loadComponent: () => import('./errors/pages/forbidden/forbidden').then((m) => m.Forbidden),
    title: 'titles.forbidden',
  },
  {
    path: '**',
    loadComponent: () => import('./errors/pages/not-found/not-found').then((m) => m.NotFound),
    title: 'titles.notFound',
  },
];
