
// auth.guard.ts
import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { filter, map, take, tap } from 'rxjs';
import { AuthService } from '@/core/auth/auth.service';


export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return auth.authState$.pipe(
    filter((s) => s !== 'initializing'),
    take(1),
    map((s) =>
      s === 'authenticated'
        ? true
        : router.createUrlTree(['/login'], {
        
            queryParams: { returnUrl: state.url },
          })
    )
  );
};