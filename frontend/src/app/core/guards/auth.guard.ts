import { inject } from '@angular/core';
import { CanActivateFn } from '@angular/router';
import { map } from 'rxjs';
import { AuthService } from '@/core/auth/auth.service';
import { NavigationService } from '@/core/services/navigation.service';

export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const navigation = inject(NavigationService);

  return auth.ready$.pipe(
    map((s) => {

      if (s === 'authenticated') {
        return true;
      } else if (s === 'unauthenticated') {
        return navigation.toLogin({ returnUrl: state.url, reason: 'AUTH_REQUIRED' });
      } else if (s === 'unverified') {
        return navigation.toSessionCheck(state.url);
      }
      return false;
    })
  );
};
