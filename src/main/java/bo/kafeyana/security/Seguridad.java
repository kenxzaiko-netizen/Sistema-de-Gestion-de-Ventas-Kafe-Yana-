package bo.kafeyana.security;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.provisioning.JdbcUserDetailsManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import javax.sql.DataSource;

@Configuration @org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity public class Seguridad {
 @Bean PasswordEncoder encoder(){return new BCryptPasswordEncoder();}
 @Bean UserDetailsService users(DataSource db){ JdbcUserDetailsManager m=new JdbcUserDetailsManager(db);
 m.setUsersByUsernameQuery("SELECT correo, clave_hash, activo FROM usuarios WHERE correo = ?");
 m.setAuthoritiesByUsernameQuery("SELECT correo, 'ROLE_' || rol FROM usuarios WHERE correo = ?"); return m; }
 @Bean SecurityFilterChain reglas(HttpSecurity http) throws Exception { return http
 .authorizeHttpRequests(a->a.requestMatchers("/", "/ingreso.html", "/styles.css", "/assets/**", "/login-roles.js", "/api/registro", "/api/csrf", "/registro.html", "/iniciar-sesion.html", "/index.html", "/script.js", "/compras.js", "/api/productos").permitAll()
 .requestMatchers("/api/gerente/**", "/gerente.html").hasRole("GERENTE")
 .requestMatchers("/api/compras").hasAnyRole("EMPLEADO","GERENTE","CLIENTE")
 .requestMatchers("/empleado.html", "/api/ventas/**").hasAnyRole("EMPLEADO","GERENTE")
 .requestMatchers("/compras.html").hasRole("CLIENTE")
 .anyRequest().authenticated())
 .formLogin(f->f.loginPage("/ingreso.html").loginProcessingUrl("/login").defaultSuccessUrl("/destino",true).failureUrl("/ingreso.html?error").permitAll())
 .logout(l->l.logoutSuccessUrl("/ingreso.html?salio").permitAll()).build(); }
}
