
// auth.guard.ts
import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map } from 'rxjs';
import { AuthService } from '@/core/auth/auth.service';


export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return auth.ready$.pipe(
    map((s) => {

      if (s === 'authenticated') {
        return true;
      } else if (s === 'unauthenticated') {
        return router.createUrlTree(['/login'], {
            queryParams: {
              returnUrl: state.url
            }
          });
      }
      return false;
    })
  );
};