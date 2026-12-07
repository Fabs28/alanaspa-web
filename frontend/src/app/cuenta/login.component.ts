import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { mensajeError } from '../core/api.service';
@Component({selector:'app-login',standalone:true,imports:[RouterLink,FormsModule],templateUrl:'./login.component.html',styleUrl:'./login.component.css'})
export class LoginComponent {
 private auth=inject(AuthService); private router=inject(Router);
 username=''; password=''; recordarme=false;
 verPassword=signal(false); error=signal(''); cargando=signal(false);
 toggleVerPassword(){this.verPassword.update(v=>!v);}
 entrar(){
  if(this.cargando())return;
  this.error.set('');this.cargando.set(true);
  this.auth.login(this.username,this.password).subscribe({
   next:p=>{this.cargando.set(false);this.router.navigateByUrl(p.rol==='ADMIN'?'/admin/dashboard':'/mi-cuenta');},
   error:e=>{this.cargando.set(false);this.error.set(mensajeError(e));}
  });
 }
}
