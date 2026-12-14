
import { AuthService } from '@/core/auth/auth.service';
import { CanActivateFn } from '@angular/router';
import { inject } from '@angular/core';
import { NavigationService } from '../services/navigation.service';
import { APP_ROUTES } from '@/app-routes';
import { map } from 'rxjs/internal/operators/map';
import { Role } from '@/core/auth/auth.models';

export const roleGuard: CanActivateFn = (route) => {

  const auth = inject(AuthService);
  const navigation = inject(NavigationService);
  const requiredRoles = route.data['roles'] as Role[] | undefined;

  return auth.ready$.pipe(
    map((s) => {
      if (s === 'authenticated') {
        const roles: Role[] = auth.currentUser()?.roles ?? [];
        if (!requiredRoles || requiredRoles.length === 0) {
          return true;
        }
        for (const role of requiredRoles) {
          if (roles.includes(role)) {
            return true;
          }
        }
        return navigation.to(APP_ROUTES.forbidden);
      } else if (s === 'unauthenticated') {
        return navigation.toLogin({ returnUrl: route.url.join('/'), reason: 'AUTH_REQUIRED' });
      } else if (s === 'unverified') {
        return navigation.toSessionCheck(route.url.join('/'));
      }
      return false;
    })
  );
}