import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { filter, map, take } from 'rxjs';
import { AuthService } from '@/core/auth/auth.service';

export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return auth.authState$.pipe(
    filter((s) => s !== 'initializing'),
    take(1),
    map((s) => (s === 'authenticated' ? router.createUrlTree(['/']) : true))
  );
};