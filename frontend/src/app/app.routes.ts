import { Routes } from '@angular/router';
import { Home } from './features/home/pages/home/home';
import { Login } from './features/auth/pages/login/login';
import { Register } from './features/auth/pages/register/register';
import { Cities } from './features/cities/pages/cities/cities';
import { Trips } from './features/trips/pages/trips/trips';
import { Community } from './features/community/pages/community/community';
import { AuthLayout } from './core/layout/auth-layout/auth-layout';
import { NotFound } from  './errors/pages/not-found/not-found';
import { authGuard } from './core/guards/auth.guard';
import { guestGuard } from './core/guards/guest.guard';
export const routes: Routes = [
  {
    path: '',
    component: Home,
    title: 'AtlasMatch',
  },
  {
    path: 'cities',
    component: Cities,
    title: 'AtlasMatch | Cities',
    // canActivate: [authGuard],
  },
  {
    path: 'trip',
    component: Trips,
    title: 'AtlasMatch | Trips',
    // canActivate: [authGuard],
  },
  {
    path: 'community',
    component: Community,
    title: 'AtlasMatch | Community',
  },
  {
    path: 'login',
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
    path: 'register',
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
    path: '**',
    component: NotFound,
    title: 'Page Not Found',
  }
];
