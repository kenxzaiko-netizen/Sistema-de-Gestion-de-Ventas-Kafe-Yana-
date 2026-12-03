package bo.kafeyana.controller;

import bo.kafeyana.service.PersonalService;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class PersonalController {
  private final PersonalService personal;
  private final JdbcTemplate db;

  public PersonalController(PersonalService personal, JdbcTemplate db) {
    this.personal = personal;
    this.db = db;
  }

  @GetMapping("/api/personal/activos")
  public List<Map<String, Object>> activos() {
    return personal.activos();
  }

  public record Horario(String inicio, String fin) {}

  @PutMapping("/api/gerente/empleados/{id}/horario")
  public Map<String, String> horario(@PathVariable int id, @RequestBody Horario horario) {
    if (horario == null)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Horario requerido");
    LocalTime inicio = null, fin = null;
    if (horario.inicio() != null || horario.fin() != null) {
      try {
        inicio = LocalTime.parse(horario.inicio());
        fin = LocalTime.parse(horario.fin());
      } catch (DateTimeParseException | NullPointerException e) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa ambas horas");
      }
      if (inicio.equals(fin))
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Las horas deben ser diferentes");
    }
    int n =
        db.update(
            "UPDATE empleados SET hora_inicio = ?, hora_fin = ? WHERE id = ?", inicio, fin, id);
    if (n == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Empleado no encontrado");
    return Map.of("mensaje", "Horario actualizado");
  }
}
