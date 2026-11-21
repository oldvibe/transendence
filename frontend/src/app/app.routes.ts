import { Routes } from '@angular/router';
import { Home } from './features/home/pages/home/home';
import { Login } from './features/auth/pages/login/login';
import { Register } from './features/auth/pages/register/register';
import { Cities } from './features/cities/pages/cities/cities';
import { CityDetail } from './features/cities/pages/city-detail/city-detail';
import { Trips } from './features/trips/pages/trips/trips';
import { Community } from './features/community/pages/community/community';
import { AuthLayout } from './core/layout/auth-layout/auth-layout';
import { NotFound } from  './errors/pages/not-found/not-found';
import { Places } from './features/discover/places/pages/places/places';
import { authGuard } from './core/guards/auth.guard';
// import { guestGuard } from './core/guards/guest.guard';
import { SessionCheck } from './features/auth/pages/session-check/session-check';
import { Account } from './features/account/account';
import { ROUTE_PATTERNS } from './app-routes';
import { Matches } from './features/matches/pages/matches/matches';
import { Admin } from './features/admin/pages/admin/admin';
import { Forbidden } from './errors/pages/forbidden/forbidden';
import { roleGuard } from './core/guards/role.guard';

export const routes: Routes = [
  {
    path: ROUTE_PATTERNS.home,
    component: Home,
    title: 'AtlasMatch',
  },
  {
    path: ROUTE_PATTERNS.matches,
    component: Matches,
    title: 'AtlasMatch | Matches',
    // canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.cityDetail,
    component: CityDetail,
    title: 'AtlasMatch | City',
  },
  {
    path: ROUTE_PATTERNS.cities,
    component: Cities,
    title: 'AtlasMatch | Cities',
    // canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.trips,
    component: Trips,
    title: 'AtlasMatch | Trips',
    // canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.community,
    component: Community,
    title: 'AtlasMatch | Community',
  },
  {
    path: ROUTE_PATTERNS.places,
    component: Places,
    title: 'AtlasMatch | Places',
    // canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.account,
    component: Account,
    title: 'AtlasMatch | Account',
    // canActivate: [authGuard],
  },
  {
    path: ROUTE_PATTERNS.admin,
    component: Admin,
    title: 'AtlasMatch | Admin',
    canActivate: [authGuard, roleGuard],
  },
  {
    path: ROUTE_PATTERNS.login,
    component: AuthLayout,
    children: [
      {
        path: '',
        component: Login,
        title: 'AtlasMatch | Login',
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
        title: 'AtlasMatch | Register',
      },
    ],
  },
  {
    path: ROUTE_PATTERNS.sessionCheck,
    component: SessionCheck,
    title: 'AtlasMatch | Session Check',
  },
  {
    path: ROUTE_PATTERNS.forbidden,
    component: Forbidden,
    title: 'Access Denied',
  },
  {
    path: '**',
    component: NotFound,
    title: 'Page Not Found',
  }
];
