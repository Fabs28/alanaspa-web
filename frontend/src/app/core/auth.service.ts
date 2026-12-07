import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { RegistroRequest } from './models';
export interface Perfil { correo: string; rol: 'ADMIN' | 'CLIENTE'; }
@Injectable({providedIn:'root'})
export class AuthService {
 private http=inject(HttpClient); private router=inject(Router);
 perfil: Perfil | null=null;
 csrf(){return this.http.get<{token:string}>('/api/auth/csrf');}
 me(){return this.http.get<Perfil>('/api/auth/me').pipe(tap(p=>this.perfil=p));}
 login(correo:string,password:string){return this.http.post<Perfil>('/api/auth/login',{correo,password}).pipe(tap(p=>this.perfil=p));}
 registro(datos:RegistroRequest){return this.http.post('/api/auth/registro',datos);}
 recuperar(correo:string){return this.http.post<{mensaje:string}>('/api/auth/recuperar',{correo});}
 restablecer(token:string,password:string){return this.http.post<{mensaje:string}>('/api/auth/restablecer',{token,password});}
 salir(){this.http.post('/api/auth/logout',{}).subscribe({next:()=>{this.perfil=null;this.router.navigateByUrl('/login');},error:()=>{this.perfil=null;this.router.navigateByUrl('/login');}});}
}
