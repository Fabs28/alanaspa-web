import { HttpInterceptorFn, HttpClient, HttpBackend } from '@angular/common/http';
import { inject } from '@angular/core';
import { switchMap, of } from 'rxjs';
export const csrfInterceptor: HttpInterceptorFn = (req,next) => {
 if(!req.url.startsWith('/api/') || ['GET','HEAD','OPTIONS'].includes(req.method))return next(req);
 const send=(value:string)=>next(req.clone({setHeaders:{'X-XSRF-TOKEN':value}}));
 const raw=new HttpClient(inject(HttpBackend));
 return raw.get<{token:string}>('/api/auth/csrf').pipe(switchMap(r=>{return send(r.token);}));
};
