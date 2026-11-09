
import { AuthService } from '@/core/auth/auth.service';
import { CanActivateFn } from '@angular/router';
import { inject } from '@angular/core';
import { NavigationService } from '../services/navigation.service';
import { APP_ROUTES } from '@/app-routes';

export const roleGuard: CanActivateFn = (route) => {


    const auth = inject(AuthService);
    const navigation = inject(NavigationService);
    const requiredRoles = route.data['roles'] as string[] | undefined;

    if (!requiredRoles || requiredRoles.length === 0) {
        return true;
    }
    
    for (const role of requiredRoles) {
        if (auth.hasRole(role)) {
            return true;
        }
    }

    // forbidden
    return navigation.to(APP_ROUTES.forbidden);
}