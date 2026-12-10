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
import { Catalog } from './features/catalog/catalog';
import { Forbidden } from './errors/pages/forbidden/forbidden';
import { LegalDocument } from './features/legal/legal-document/legal-document';
import { roleGuard } from './core/guards/role.guard';
import { inject } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';

const translatedTitle = (key: string) => () =>
  inject(TranslocoService).selectTranslate(key);

export const routes: Routes = [
  {
    path: ROUTE_PATTERNS.home,
    component: Home,
    title: translatedTitle('titles.home'),
  },
  {
    path: ROUTE_PATTERNS.matches,
    component: Matches,
    title: translatedTitle('titles.matches'),
    // canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.matchDetail,
    component: MatchDetail,
    title: translatedTitle('titles.matches'),
  },
  {
    path: ROUTE_PATTERNS.cityDetail,
    component: CityDetail,
    title: translatedTitle('titles.city'),
  },
  {
    path: ROUTE_PATTERNS.cities,
    component: Cities,
    title: translatedTitle('titles.cities'),
    // canActivate: [authGuard],
  },
  { path: 'catalog', component: Catalog, title: 'AtlasMatch | Catalog' },
  { path: 'restaurants', redirectTo: ROUTE_PATTERNS.restaurants, pathMatch: 'full' },
  {
    path: ROUTE_PATTERNS.trips,
    component: Trips,
    title: 'AtlasMatch | Trips',
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.tripsNew,
    component: TripForm,
    title: translatedTitle('tripsPage.createTitle'),
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.tripDetail,
    component: TripDetail,
    title: translatedTitle('titles.trips'),
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.tripEdit,
    component: TripForm,
    data: { mode: 'edit' },
    title: translatedTitle('tripsPage.editTitle'),
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.tripItemNew,
    component: TripItemForm,
    title: translatedTitle('tripsPage.item.title'),
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.community,
    component: Community,
    title: translatedTitle('titles.community'),
    canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.places,
    component: Catalog,
    data: { category: 'places' },
    title: translatedTitle('titles.places'),
    // canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.hotels,
    component: Catalog,
    data: { category: 'hotels' },
    title: translatedTitle('nav.links.hotels'),
  },
  {
    path: ROUTE_PATTERNS.restaurants,
    component: Restaurants,
    title: translatedTitle('nav.links.restaurants'),
  },
  {
    path: ROUTE_PATTERNS.transport,
    component: Catalog,
    data: { category: 'transport' },
    title: translatedTitle('nav.links.transport'),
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
    title: translatedTitle('titles.account'),
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard].filter(a => !a),
  },
  {
    path: ROUTE_PATTERNS.accountPhoto,
    component: Account,
    data: { section: 'photo' },
    title: translatedTitle('titles.account'),
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard].filter(a => !a),
  },
  {
    path: ROUTE_PATTERNS.accountPreferences,
    component: Account,
    data: { section: 'preferences' },
    title: translatedTitle('titles.account'),
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard].filter(a => !a),
  },
  {
    path: ROUTE_PATTERNS.accountSecurity,
    component: Account,
    data: { section: 'security' },
    title: translatedTitle('titles.account'),
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard].filter(a => !a),
  },
  {
    path: ROUTE_PATTERNS.accountDelete,
    component: Account,
    data: { section: 'delete' },
    title: translatedTitle('titles.account'),
    canDeactivate: [(component: Account) => component.canDeactivate()],
    canActivate: [authGuard].filter(a => !a),
  },
  {
    path: ROUTE_PATTERNS.legalTerms,
    component: LegalDocument,
    title: translatedTitle('titles.legalTerms'),
    data: { legalDocument: 'terms' },
  },
  {
    path: ROUTE_PATTERNS.legalPrivacy,
    component: LegalDocument,
    title: translatedTitle('titles.legalPrivacy'),
    data: { legalDocument: 'privacy' },
  },
  {
    path: ROUTE_PATTERNS.admin,
    component: Admin,
    title: translatedTitle('titles.admin'),
    data: { roles: ['ADMIN'] },
    canActivate: [authGuard, roleGuard],
  },
  {
    path: ROUTE_PATTERNS.login,
    component: AuthLayout,
    children: [
      {
        path: '',
        component: Login,
        title: translatedTitle('titles.login'),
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
        title: translatedTitle('titles.register'),
      },
    ],
  },
  {
    path: ROUTE_PATTERNS.sessionCheck,
    component: SessionCheck,
    title: translatedTitle('titles.sessionCheck'),
  },
  {
    path: ROUTE_PATTERNS.forbidden,
    component: Forbidden,
    title: translatedTitle('titles.forbidden'),
  },
  {
    path: '**',
    component: NotFound,
    title: translatedTitle('titles.notFound'),
  }
];
