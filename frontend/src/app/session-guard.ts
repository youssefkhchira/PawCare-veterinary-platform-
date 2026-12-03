import { CanActivateFn, Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { inject } from '@angular/core';
import { SessionService } from './core/session/session.service';

export const sessionGuard: CanActivateFn = async (_route, state) => {
  const sessions = inject(SessionService);
  const router = inject(Router);

  try {
    const session = await firstValueFrom(sessions.getCurrentSession());
    if (state.url === '/subscription' || session.role === 'ADMIN' || session.subscriptionStatus === 'ACTIVE') {
      return true;
    }
    return router.parseUrl('/subscription');
  } catch {
    return router.parseUrl('/login');
  }
};
