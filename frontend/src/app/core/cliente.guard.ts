import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { AuthService } from './auth.service';

/** Protege /mi-cuenta: solo clientas con sesión. La administradora va a su panel. */
export const clienteGuard: CanActivateFn = () => {
 const auth=inject(AuthService), router=inject(Router);
 return auth.me().pipe(
  map(p=>p.rol==='CLIENTE'?true:router.createUrlTree([p.rol==='ADMIN'?'/admin/reservas':'/'])),
  catchError(()=>of(router.createUrlTree(['/login']))));
};
