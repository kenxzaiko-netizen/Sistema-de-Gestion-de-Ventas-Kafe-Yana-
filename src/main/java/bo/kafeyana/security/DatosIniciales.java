package bo.kafeyana.security;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DatosIniciales {
  @Bean
  CommandLineRunner inicializar(JdbcTemplate db, PasswordEncoder enc) {
    return args -> {
      if (!Boolean.parseBoolean(System.getenv().getOrDefault("KAFE_CREAR_USUARIOS_DEMO", "false")))
        return;
      if (db.queryForObject("SELECT COUNT(*) FROM usuarios", Integer.class) > 0) return;
      db.update(
          "INSERT INTO usuarios(nombre,correo,clave_hash,rol) VALUES (?,?,?,?),(?,?,?,?)",
          "Empleado demo",
          "empleado@kafeyana.local",
          enc.encode("DemoEmpleado2026!"),
          "EMPLEADO",
          "Gerente demo",
          "gerente@kafeyana.local",
          enc.encode("DemoGerente2026!"),
          "GERENTE");
    };
  }
}
