import { inject } from '@angular/core';
import { CanActivateFn } from '@angular/router';
import { filter, map, take } from 'rxjs';
import { AuthService } from '@/core/auth/auth.service';
import { safeReturnUrl, RETURN_URL_PARAM } from '@/core/utils/url.utils';
import { NavigationService } from '@/core/services/navigation.service';

export const guestGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const navigation = inject(NavigationService);

  return auth.authState$.pipe(
    filter((s) => s !== 'initializing'),
    take(1),
    map((s) => (
      s === 'authenticated'
        ? navigation.toReturnUrl(safeReturnUrl(new URL(state.url, window.location.origin).searchParams.get(RETURN_URL_PARAM)))
        : true
    ))
  );
};