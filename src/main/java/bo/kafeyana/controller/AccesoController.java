package bo.kafeyana.controller;

import java.util.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class AccesoController {
  private final JdbcTemplate db;
  private final PasswordEncoder encoder;

  public AccesoController(JdbcTemplate db, PasswordEncoder encoder) {
    this.db = db;
    this.encoder = encoder;
  }

  @GetMapping("/")
  public String inicio() {
    return "redirect:/ingreso.html";
  }

  @GetMapping("/destino")
  public String destino(Authentication a) {
    if (a.getAuthorities().stream().anyMatch(x -> x.getAuthority().equals("ROLE_GERENTE")))
      return "redirect:/gerente.html";
    if (a.getAuthorities().stream().anyMatch(x -> x.getAuthority().equals("ROLE_EMPLEADO")))
      return "redirect:/empleado.html";
    return "redirect:/index.html";
  }

  @PostMapping("/api/registro")
  @ResponseBody
  public Map<String, String> registrar(@RequestBody Registro x) {
    if (x.nombre() == null
        || x.correo() == null
        || x.clave() == null
        || x.nombre().isBlank()
        || x.nombre().length() > 100
        || x.correo().length() > 150
        || !x.correo().contains("@")
        || x.clave().length() < 8
        || x.clave().length() > 72)
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Nombre, correo y contraseña de al menos 8 caracteres son obligatorios");
    try {
      db.update(
          "INSERT INTO usuarios(nombre,correo,clave_hash,rol) VALUES (?,?,?,'CLIENTE')",
          x.nombre().trim(),
          x.correo().trim().toLowerCase(),
          encoder.encode(x.clave()));
    } catch (org.springframework.dao.DuplicateKeyException e) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado");
    }
    return Map.of("mensaje", "Cuenta creada. Inicia sesión.");
  }

  record Registro(String nombre, String correo, String clave) {}

  @GetMapping("/api/csrf")
  @ResponseBody
  public org.springframework.security.web.csrf.CsrfToken csrf(
      org.springframework.security.web.csrf.CsrfToken token) {
    return token;
  }

  @GetMapping("/api/gerente/resumen")
  @ResponseBody
  public Map<String, Object> gerente() {
    return Map.of(
        "empleados",
        db.queryForList(
            "SELECT e.id, e.nombre, e.cargo, e.salario_centavos, e.turno, to_char(e.hora_inicio,"
                + " 'HH24:MI') AS hora_inicio, to_char(e.hora_fin, 'HH24:MI') AS hora_fin,"
                + " COALESCE(ROUND(AVG(c.puntuacion), 1), 0) AS promedio, COUNT(c.id) AS"
                + " calificaciones FROM empleados e LEFT JOIN valoraciones_anonimas c ON"
                + " c.empleado_id=e.id GROUP BY e.id ORDER BY e.nombre"),
        "ingresosCentavos",
        db.queryForObject(
            "SELECT COALESCE(SUM(total_centavos),0) FROM compras WHERE fecha >= CURRENT_DATE AND"
                + " fecha < CURRENT_DATE + INTERVAL '1 day'",
            Long.class));
  }

  @PutMapping("/api/gerente/empleados/{id}/turno")
  @ResponseBody
  public Map<String, String> turno(@PathVariable int id, @RequestBody CambioTurno cambio) {
    if (cambio == null
        || cambio.turno() == null
        || !Set.of("DIA", "TARDE", "NOCHE").contains(cambio.turno()))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Turno inválido");
    int filas = db.update("UPDATE empleados SET turno=? WHERE id=?", cambio.turno(), id);
    if (filas == 0)
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Empleado no encontrado");
    return Map.of("mensaje", "Turno actualizado");
  }

  record CambioTurno(String turno) {}
}
