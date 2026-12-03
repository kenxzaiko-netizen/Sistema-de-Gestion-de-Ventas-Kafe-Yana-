package bo.kafeyana.service;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PersonalService {
  private final JdbcTemplate db;

  public PersonalService(JdbcTemplate db) {
    this.db = db;
  }

  // La hora se calcula en Bolivia independientemente de la zona del servidor.
  private static final String ACTIVO =
      " hora_inicio IS NOT NULL AND hora_fin IS NOT NULL AND ((hora_inicio < hora_fin AND"
          + " (CURRENT_TIMESTAMP AT TIME ZONE 'America/La_Paz')::time >= hora_inicio AND"
          + " (CURRENT_TIMESTAMP AT TIME ZONE 'America/La_Paz')::time < hora_fin) OR (hora_inicio >"
          + " hora_fin AND ((CURRENT_TIMESTAMP AT TIME ZONE 'America/La_Paz')::time >= hora_inicio"
          + " OR (CURRENT_TIMESTAMP AT TIME ZONE 'America/La_Paz')::time < hora_fin)))";

  public List<Map<String, Object>> activos() {
    return db.queryForList(
        "SELECT id, nombre FROM empleados WHERE " + ACTIVO + " ORDER BY nombre, id");
  }

  public void validarCalificacion(Integer empleadoId, Integer puntuacion) {
    if (empleadoId == null && puntuacion == null) return;
    if (empleadoId == null || puntuacion == null || puntuacion < 1 || puntuacion > 5)
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Selecciona un empleado y una calificación de 1 a 5.");
    Integer n =
        db.queryForObject(
            "SELECT COUNT(*) FROM empleados WHERE id = ? AND " + ACTIVO, Integer.class, empleadoId);
    if (n == null || n == 0)
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "El empleado ya no está en horario. Actualiza la página.");
  }

  public void registrarCalificacion(int compraId, Integer empleadoId, Integer puntuacion) {
    if (empleadoId != null)
      db.update(
          "INSERT INTO calificaciones_empleado (compra_id, empleado_id, puntuacion) VALUES (?, ?,"
              + " ?)",
          compraId,
          empleadoId,
          puntuacion);
  }
}
