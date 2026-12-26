import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = () =>
  inject(AuthService).token() ? true : inject(Router).parseUrl('/connexion');

export const guestGuard: CanActivateFn = () =>
  inject(AuthService).token() ? inject(Router).parseUrl('/candidatures') : true;
