import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { RoleName } from '../models/auth.models';
import { AuthService } from '../services/auth.service';

export const roleGuard: CanActivateFn = (route) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (!authService.isAuthenticated()) {
    return router.createUrlTree(['/login']);
  }

  const requiredRoles = route.data['roles'] as RoleName[] | undefined;
  if (requiredRoles && requiredRoles.length > 0 && !authService.hasRole(requiredRoles)) {
    return router.createUrlTree(['/unauthorized']);
  }

  const requiredDroits = route.data['droits'] as string[] | undefined;
  if (requiredDroits && requiredDroits.length > 0 && !authService.hasAnyDroit(requiredDroits)) {
    return router.createUrlTree(['/unauthorized']);
  }

  return true;
};
