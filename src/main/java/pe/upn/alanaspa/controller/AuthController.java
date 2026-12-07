package pe.upn.alanaspa.controller;
import pe.upn.alanaspa.model.Usuario;
import pe.upn.alanaspa.repository.UsuarioRepository;
import pe.upn.alanaspa.service.RegistroService;
import pe.upn.alanaspa.service.LoginAttemptService;
import pe.upn.alanaspa.service.RecuperacionService;
import jakarta.servlet.http.*;
import org.springframework.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/auth")
public class AuthController {
 private final UsuarioRepository repo; private final PasswordEncoder encoder; private final RegistroService registroService;
 private final LoginAttemptService loginAttempts; private final RecuperacionService recuperacion;
 public AuthController(UsuarioRepository repo, PasswordEncoder encoder, RegistroService registroService, LoginAttemptService loginAttempts, RecuperacionService recuperacion) {
  this.repo=repo; this.encoder=encoder; this.registroService=registroService; this.loginAttempts=loginAttempts; this.recuperacion=recuperacion;
 }
 public record Credenciales(String correo,String password) {}
 public record Perfil(String correo,String rol) {}
 public record Recuperar(String correo) {}
 public record Restablecer(String token,String password) {}
 @GetMapping("/csrf") public Map<String,String> csrf(CsrfToken token){return Map.of("token",token.getToken());}
 @GetMapping("/me") public ResponseEntity<?> me(Authentication auth){
  if(auth==null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) return ResponseEntity.status(401).body(Map.of("error","Sin sesión"));
  return ResponseEntity.ok(new Perfil(auth.getName(),auth.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMIN"))?"ADMIN":"CLIENTE"));
 }
 @PostMapping("/registro") public ResponseEntity<?> registro(@RequestBody RegistroService.Registro body){
  registroService.registrar(body);   // crea la cuenta y la ficha en "clientes" (errores -> ApiExceptionHandler)
  return ResponseEntity.status(201).body(Map.of("mensaje","Cuenta creada. Ahora inicia sesión."));
 }
 @PostMapping("/login") public ResponseEntity<?> login(@RequestBody Credenciales body,HttpServletRequest request){
  String correo=body.correo()==null?"":body.correo().trim().toLowerCase(Locale.ROOT);
  String clave=correo+"|"+request.getRemoteAddr();

  long segundos=loginAttempts.segundosBloqueados(clave);
  if(segundos>0) {
   return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
    .body(Map.of("error","Has superado los 5 intentos. Intenta nuevamente en "+segundos+" segundos."));
  }

  Optional<Usuario> encontrado=repo.findByCorreoIgnoreCase(correo);
  if(encontrado.isEmpty() || !encontrado.get().activo || body.password()==null || !encoder.matches(body.password(),encontrado.get().passwordHash)) {
   int restantes=loginAttempts.registrarFallo(clave);
   if(restantes==0) {
    return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
     .body(Map.of("error","Has superado los 5 intentos. Tu acceso fue bloqueado durante 5 minutos."));
   }
   return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
    .body(Map.of("error","Correo o contraseña incorrectos. Te quedan "+restantes+" intentos."));
  }

  loginAttempts.registrarExito(clave);
  Usuario usuario=encontrado.get();
  request.getSession(true); request.changeSessionId();
  var auth=new UsernamePasswordAuthenticationToken(usuario.correo,null,List.of(new SimpleGrantedAuthority("ROLE_"+usuario.rol)));
  SecurityContext context=SecurityContextHolder.createEmptyContext(); context.setAuthentication(auth);
  SecurityContextHolder.setContext(context);
  request.getSession(true).setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,context);
  return ResponseEntity.ok(new Perfil(usuario.correo,usuario.rol));
 }

 // Paso 1: la clienta escribe su correo y le llega un enlace. La respuesta es siempre la misma (exista o no el correo).
 @PostMapping("/recuperar") public ResponseEntity<?> recuperar(@RequestBody Recuperar body,HttpServletRequest request){
  String clave="reset|"+request.getRemoteAddr();   // mismo límite de intentos que el login (5 y bloqueo de 5 min)
  long segundos=loginAttempts.segundosBloqueados(clave);
  if(segundos>0) return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
   .body(Map.of("error","Demasiadas solicitudes. Intenta nuevamente en "+segundos+" segundos."));
  loginAttempts.registrarFallo(clave);
  recuperacion.solicitar(body==null?null:body.correo());
  return ResponseEntity.ok(Map.of("mensaje","Si el correo está registrado, te enviamos un enlace para restablecer tu contraseña."));
 }
 // Paso 2: con el token del enlace, se guarda la nueva contraseña.
 @PostMapping("/restablecer") public ResponseEntity<?> restablecer(@RequestBody Restablecer body){
  recuperacion.restablecer(body==null?null:body.token(),body==null?null:body.password());
  return ResponseEntity.ok(Map.of("mensaje","Contraseña actualizada. Ya puedes iniciar sesión."));
 }
}
