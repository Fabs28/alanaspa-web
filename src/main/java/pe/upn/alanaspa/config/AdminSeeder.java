package pe.upn.alanaspa.config;
import pe.upn.alanaspa.model.Usuario;
import pe.upn.alanaspa.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;
@Configuration public class AdminSeeder {
 @Bean CommandLineRunner crearAdmin(UsuarioRepository repo,PasswordEncoder encoder,
 @Value("${alana.admin.email:}") String email,@Value("${alana.admin.password:}") String password){
 return args->{if(!email.isBlank()&&!password.isBlank()&&repo.findByCorreoIgnoreCase(email).isEmpty())
 repo.save(new Usuario(email.toLowerCase(),encoder.encode(password),"ADMIN"));};
 }
}
