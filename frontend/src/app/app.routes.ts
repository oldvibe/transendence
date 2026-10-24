import { Routes } from '@angular/router';
import { Home } from './features/home/pages/home/home';
import { Login } from './features/auth/pages/login/login';
import { Register } from './features/auth/pages/register/register';
import { AuthLayout } from './core/layout/auth-layout/auth-layout';
import { NotFound } from  './errors/pages/not-found/not-found';

export const routes: Routes = [
  {
    path: '',
    component: Home,
    title: 'Atlas Match',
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
