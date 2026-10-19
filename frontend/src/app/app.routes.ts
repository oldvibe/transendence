import { Routes } from '@angular/router';
import { Home } from './features/home/pages/home/home';
import { NotFound } from  './errors/pages/not-found/not-found';

export const routes: Routes = [
  {
    path: '',
    component: Home,
    title: 'Atlas Match',
  },


  /* keep this route at the end of the routes array */
  {
    path: '**',
    component: NotFound,
    title: '404 - Not Found',
  }
];
