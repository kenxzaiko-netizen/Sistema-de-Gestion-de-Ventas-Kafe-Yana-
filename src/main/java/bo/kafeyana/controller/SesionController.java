package bo.kafeyana.controller;

import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class SesionController {
  private final JdbcTemplate db;

  public SesionController(JdbcTemplate db) {
    this.db = db;
  }

  @GetMapping("/api/sesion")
  public Map<String, Object> sesion(Authentication a) {
    if (a == null || a instanceof AnonymousAuthenticationToken)
      return Map.of("autenticado", false, "nombre", "Invitado", "rol", "INVITADO");
    String rol =
        a.getAuthorities().stream()
            .map(x -> x.getAuthority())
            .filter(x -> x.startsWith("ROLE_"))
            .findFirst()
            .orElse("ROLE_CLIENTE")
            .substring(5);
    String nombre =
        db.queryForObject("SELECT nombre FROM usuarios WHERE correo=?", String.class, a.getName());
    return Map.of("autenticado", true, "nombre", nombre == null ? a.getName() : nombre, "rol", rol);
  }
}
