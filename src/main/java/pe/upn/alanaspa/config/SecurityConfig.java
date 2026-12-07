package pe.upn.alanaspa.config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import jakarta.servlet.http.HttpServletResponse;
@Configuration
public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
  var csrf = CookieCsrfTokenRepository.withHttpOnlyFalse(); csrf.setCookiePath("/");
  http.csrf(c->c.csrfTokenRepository(csrf).csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
    .ignoringRequestMatchers("/api/whatsapp/webhook"))
   .securityContext(c->c.securityContextRepository(new HttpSessionSecurityContextRepository()))
   .authorizeHttpRequests(a->a.requestMatchers("/api/admin/**").hasRole("ADMIN")
    .requestMatchers("/api/cliente/**").hasRole("CLIENTE")
    .requestMatchers("/api/auth/**","/api/public/**","/api/whatsapp/webhook","/error").permitAll()
    .anyRequest().permitAll())
   .formLogin(f->f.disable()).httpBasic(b->b.disable())
   .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->res.sendError(HttpStatus.UNAUTHORIZED.value())))
   .logout(l->l.logoutUrl("/api/auth/logout").logoutSuccessHandler((req,res,auth)->res.setStatus(HttpServletResponse.SC_NO_CONTENT)));
  return http.build();
 }
}
