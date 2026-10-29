import { Routes } from '@angular/router';
import { Home } from './features/home/pages/home/home';
import { Login } from './features/auth/pages/login/login';
import { Register } from './features/auth/pages/register/register';
import { Cities } from './features/cities/pages/cities/cities';
import { Trips } from './features/trips/pages/trips/trips';
import { Community } from './features/community/pages/community/community';
import { AuthLayout } from './core/layout/auth-layout/auth-layout';
import { NotFound } from  './errors/pages/not-found/not-found';

export const routes: Routes = [
  {
    path: '',
    component: Home,
    title: 'Atlas Match',
  },
  {
    path: 'cities',
    component: Cities,
    title: 'Atlas Match | Cities',
  },
  {
    path: 'trip',
    component: Trips,
    title: 'Atlas Match | Trips',
  },
  {
    path: 'community',
    component: Community,
    title: 'Atlas Match | Community',
  },
  {
    path: 'login',
    component: AuthLayout,
    children: [
      {
        path: '',
        component: Login,
        title: 'Atlas Match | Login',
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
        title: 'Atlas Match | Register',
      },
    ],
  },
  {
    path: '**',
    component: NotFound,
    title: 'Page Not Found',
  }
];
