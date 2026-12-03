package bo.kafeyana.security;

import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.JdbcUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class Seguridad {
  @Bean
  PasswordEncoder encoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  UserDetailsService users(DataSource db) {
    JdbcUserDetailsManager m = new JdbcUserDetailsManager(db);
    m.setUsersByUsernameQuery("SELECT correo, clave_hash, activo FROM usuarios WHERE correo = ?");
    m.setAuthoritiesByUsernameQuery("SELECT correo, 'ROLE_' || rol FROM usuarios WHERE correo = ?");
    return m;
  }

  @Bean
  SecurityFilterChain reglas(HttpSecurity http) throws Exception {
    return http.authorizeHttpRequests(
            a ->
                a.requestMatchers(
                        "/",
                        "/error",
                        "/ingreso.html",
                        "/registro.html",
                        "/iniciar-sesion.html",
                        "/index.html",
                        "/assets/**",
                        "/*.css",
                        "/*.js",
                        "/api/registro",
                        "/api/csrf",
                        "/api/sesion",
                        "/api/productos",
                        "/api/personal/activos")
                    .permitAll()
                    .requestMatchers("/api/gerente/**", "/gerente.html")
                    .hasRole("GERENTE")
                    .requestMatchers("/empleado.html", "/api/ventas/**")
                    .hasAnyRole("EMPLEADO", "GERENTE")
                    .requestMatchers("/compras.html")
                    .hasRole("CLIENTE")
                    .anyRequest()
                    .authenticated())
        .exceptionHandling(
            e ->
                e.authenticationEntryPoint(
                        (req, res, ex) -> {
                          if (req.getRequestURI().startsWith("/api/")) {
                            res.setStatus(401);
                            res.setContentType("application/json;charset=UTF-8");
                            res.getWriter().write("{\"message\":\"Inicia sesión para continuar\"}");
                          } else {
                            res.sendRedirect("/ingreso.html");
                          }
                        })
                    .accessDeniedHandler(
                        (req, res, ex) -> {
                          if (req.getRequestURI().startsWith("/api/")
                              || !req.getMethod().equals("GET")) {
                            res.setStatus(403);
                            res.setContentType("application/json;charset=UTF-8");
                            res.getWriter()
                                .write(
                                    "{\"message\":\"Tu cuenta no tiene permiso para esta acción."
                                        + " Actualiza la página si cambiaste de sesión.\"}");
                          } else {
                            res.sendRedirect("/destino");
                          }
                        }))
        .formLogin(
            f ->
                f.loginPage("/ingreso.html")
                    .loginProcessingUrl("/login")
                    .defaultSuccessUrl("/destino", true)
                    .failureUrl("/ingreso.html?error")
                    .permitAll())
        .logout(l -> l.logoutSuccessUrl("/ingreso.html?salio").permitAll())
        .build();
  }
}
