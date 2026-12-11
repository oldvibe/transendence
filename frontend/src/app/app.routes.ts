import { Routes } from '@angular/router';
import { Home } from './features/home/pages/home/home';
import { Login } from './features/auth/pages/login/login';
import { Register } from './features/auth/pages/register/register';
import { Cities } from './features/cities/pages/cities/cities';
import { CityDetail } from './features/cities/pages/city-detail/city-detail';
import { Trips } from './features/trips/pages/trips/trips';
import { TripDetail } from './features/trips/pages/trip-detail/trip-detail';
import { TripForm } from './features/trips/pages/trip-form/trip-form';
import { TripItemForm } from './features/trips/pages/trip-item-form/trip-item-form';
import { Community } from './features/community/pages/community/community';
import { AuthLayout } from './core/layout/auth-layout/auth-layout';
import { NotFound } from  './errors/pages/not-found/not-found';
import { Restaurants } from './features/restaurants/restaurants';
import { authGuard } from './core/guards/auth.guard';
// import { guestGuard } from './core/guards/guest.guard';
import { SessionCheck } from './features/auth/pages/session-check/session-check';
import { Account } from './features/account/account';
import { ROUTE_PATTERNS } from './app-routes';
import { Matches } from './features/matches/pages/matches/matches';
import { MatchDetail } from './features/matches/pages/match-detail/match-detail';
import { Admin } from './features/admin/pages/admin/admin';
import { TwoFactorVerify } from './features/auth/pages/2fa-verify/two-factor-verify';
import { Catalog } from './features/catalog/catalog';
import { Forbidden } from './errors/pages/forbidden/forbidden';
import { LegalDocument } from './features/legal/legal-document/legal-document';
import { roleGuard } from './core/guards/role.guard';

export const routes: Routes = [
  {
    path: ROUTE_PATTERNS.home,
    component: Home,
    title: 'titles.home',
  },
  {
    path: ROUTE_PATTERNS.matches,
    component: Matches,
    title: 'titles.matches',
    // canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.matchDetail,
    component: MatchDetail,
  },
  {
    path: ROUTE_PATTERNS.cityDetail,
    component: CityDetail,
    title: 'titles.cities',
  },
  {
    path: ROUTE_PATTERNS.cities,
    component: Cities,
    title: 'titles.cities',
    // canActivate: [authGuard],
  },
  { path: 'catalog', component: Catalog, title: 'titles.catalog' },
  { path: 'restaurants', redirectTo: ROUTE_PATTERNS.restaurants, pathMatch: 'full' },
  {
    path: ROUTE_PATTERNS.trips,
    component: Trips,
    title: 'titles.trips',
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.tripsNew,
    component: TripForm,
    title: 'titles.createTrip',
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.tripDetail,
    component: TripDetail,
    title: 'titles.trips',
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.tripEdit,
    component: TripForm,
    data: { mode: 'edit' },
    title: 'titles.editTrip',
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.tripItemNew,
    component: TripItemForm,
    title: 'titles.createTripItem',
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.community,
    component: Community,
    title: 'titles.community',
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.places,
    component: Catalog,
    data: { category: 'places' },
    title: 'titles.places',
  },
  {
    path: ROUTE_PATTERNS.hotels,
    component: Catalog,
    data: { category: 'hotels' },
    title: 'titles.hotels',
  },
  {
    path: ROUTE_PATTERNS.restaurants,
    component: Restaurants,
    title: 'titles.restaurants',
  },
  {
    path: ROUTE_PATTERNS.transport,
    component: Catalog,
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
    component: Account,
    data: { section: 'profile' },
    title: 'titles.account',
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard].filter(a => !a),
  },
  {
    path: ROUTE_PATTERNS.accountPhoto,
    component: Account,
    data: { section: 'photo' },
    title: 'titles.account',
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard].filter(a => !a),
  },
  {
    path: ROUTE_PATTERNS.accountPreferences,
    component: Account,
    data: { section: 'preferences' },
    title: 'titles.account',
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard].filter(a => !a),
  },
  {
    path: ROUTE_PATTERNS.accountSecurity,
    component: Account,
    data: { section: 'security' },
    title: 'titles.account',
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard].filter(a => !a),
  },
  {
    path: ROUTE_PATTERNS.accountDelete,
    component: Account,
    data: { section: 'delete' },
    title: 'titles.account',
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard].filter(a => !a),
  },
  {
    path: ROUTE_PATTERNS.legalTerms,
    component: LegalDocument,
    title: 'titles.legalTerms',
    data: { legalDocument: 'terms' },
  },
  {
    path: ROUTE_PATTERNS.legalPrivacy,
    component: LegalDocument,
    title: 'titles.legalPrivacy',
    data: { legalDocument: 'privacy' },
  },
  {
    path: ROUTE_PATTERNS.admin,
    component: Admin,
    title: 'titles.admin',
    data: { roles: ['ADMIN'] },
    canActivate: [authGuard, roleGuard],
  },
  {
    path: ROUTE_PATTERNS.twoFactorVerify,
    component: TwoFactorVerify,
    title: 'titles.twoFactorAuth',
  },
  {
    path: ROUTE_PATTERNS.login,
    component: AuthLayout,
    children: [
      {
        path: '',
        component: Login,
        title: 'titles.login',
      },
    ],
  },
  {
    path: ROUTE_PATTERNS.register,
    component: AuthLayout,
    children: [
      {
        path: '',
        component: Register,
        title: 'titles.register',
      },
    ],
  },
  {
    path: ROUTE_PATTERNS.sessionCheck,
    component: SessionCheck,
    title: 'titles.sessionCheck',
  },
  {
    path: ROUTE_PATTERNS.forbidden,
    component: Forbidden,
    title: 'titles.forbidden',
  },
  {
    path: '**',
    component: NotFound,
    title: 'titles.notFound',
  }
];
