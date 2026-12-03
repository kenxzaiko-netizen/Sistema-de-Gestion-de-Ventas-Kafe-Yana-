package bo.kafeyana.controller;

import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/gerente")
@PreAuthorize("hasRole('GERENTE')")
public class GerenciaController {
  private final JdbcTemplate db;
  private final PasswordEncoder encoder;

  public GerenciaController(JdbcTemplate db, PasswordEncoder encoder) {
    this.db = db;
    this.encoder = encoder;
  }

  private LocalDate inicio(String periodo) {
    LocalDate hoy = LocalDate.now(ZoneId.of("America/La_Paz"));
    return switch (periodo) {
      case "DIA" -> hoy;
      case "SEMANA" -> hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
      case "MES" -> hoy.withDayOfMonth(1);
      default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Período inválido");
    };
  }

  @GetMapping("/indicadores")
  public Map<String, Object> indicadores(@RequestParam(defaultValue = "MES") String periodo) {
    var resultado = new LinkedHashMap<String, Object>();
    LocalDateTime fin = LocalDate.now(ZoneId.of("America/La_Paz")).plusDays(1).atStartOfDay();
    for (String p : List.of("DIA", "SEMANA", "MES")) {
      resultado.put(
          p,
          db.queryForMap(
              "SELECT COALESCE(SUM(total_centavos),0) AS ingresos, COUNT(*) AS compras FROM compras"
                  + " WHERE fecha >= ? AND fecha < ?",
              inicio(p).atStartOfDay(),
              fin));
    }
    resultado.put(
        "productos",
        db.queryForList(
            "SELECT d.producto_nombre AS nombre, SUM(d.cantidad) AS unidades,"
                + " SUM(d.subtotal_centavos) AS ingresos FROM detalle_compra d JOIN compras c ON"
                + " c.id=d.compra_id WHERE c.fecha>=? AND c.fecha<? GROUP BY d.producto_nombre"
                + " ORDER BY unidades DESC, nombre LIMIT 5",
            inicio(periodo).atStartOfDay(),
            fin));
    resultado.put("zona", "America/La_Paz");
    return resultado;
  }

  @GetMapping("/cuentas")
  public List<Map<String, Object>> cuentas() {
    return db.queryForList("SELECT id,nombre,correo,rol,activo FROM usuarios ORDER BY nombre,id");
  }

  public record NuevoEmpleado(
      String nombre, String cargo, BigDecimal salario, String correo, String clave, String rol) {}

  @PostMapping("/empleados")
  @Transactional
  public Map<String, Object> registrar(@RequestBody NuevoEmpleado n) {
    if (n == null
        || n.nombre() == null
        || n.nombre().isBlank()
        || n.nombre().trim().length() > 100
        || n.cargo() == null
        || n.cargo().isBlank()
        || n.cargo().trim().length() > 80
        || n.correo() == null
        || n.correo().length() > 150
        || !n.correo().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
        || n.clave() == null
        || n.clave().length() < 8
        || n.clave().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
        || n.rol() == null
        || !Set.of("EMPLEADO", "GERENTE").contains(n.rol())
        || n.salario() == null
        || n.salario().signum() < 0) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Revisa nombre, cargo, correo, salario y contraseña de al menos 8 caracteres");
    }
    int salario;
    try {
      salario = n.salario().movePointRight(2).intValueExact();
    } catch (ArithmeticException e) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Salario inválido: usa hasta dos decimales");
    }
    String correo = n.correo().trim().toLowerCase(Locale.ROOT);
    try {
      int usuario =
          db.queryForObject(
              "INSERT INTO usuarios(nombre,correo,clave_hash,rol) VALUES(?,?,?,?) RETURNING id",
              Integer.class,
              n.nombre().trim(),
              correo,
              encoder.encode(n.clave()),
              n.rol());
      int empleado =
          db.queryForObject(
              "INSERT INTO empleados(nombre,cargo,salario_centavos,usuario_id) VALUES(?,?,?,?)"
                  + " RETURNING id",
              Integer.class,
              n.nombre().trim(),
              n.cargo().trim(),
              salario,
              usuario);
      return Map.of("id", empleado, "mensaje", "Empleado y cuenta registrados");
    } catch (org.springframework.dao.DuplicateKeyException e) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "Ese correo ya tiene una cuenta. Asigna su rol desde Cuentas y permisos.");
    }
  }

  public record CambioRol(String rol) {}

  @PutMapping("/cuentas/{id}/rol")
  @Transactional
  public Map<String, String> rol(
      @PathVariable int id, @RequestBody CambioRol n, Authentication actual) {
    if (n == null || n.rol() == null || !Set.of("CLIENTE", "EMPLEADO", "GERENTE").contains(n.rol()))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rol inválido");
    // Serializa cambios de roles para conservar al menos un gerente activo.
    db.execute("SELECT pg_advisory_xact_lock(81701)");
    var filas = db.queryForList("SELECT correo,rol,activo FROM usuarios WHERE id=? FOR UPDATE", id);
    if (filas.isEmpty())
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cuenta no encontrada");
    var cuenta = filas.get(0);
    if (actual.getName().equals(cuenta.get("correo")) && !n.rol().equals("GERENTE"))
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "No puedes quitarte tu propio acceso de gerente");
    if (cuenta.get("rol").equals("GERENTE")
        && !n.rol().equals("GERENTE")
        && db.queryForObject(
                "SELECT COUNT(*) FROM usuarios WHERE rol='GERENTE' AND activo=true AND id<>?",
                Integer.class,
                id)
            == 0)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe quedar un gerente activo");
    db.update("UPDATE usuarios SET rol=? WHERE id=?", n.rol(), id);
    return Map.of("mensaje", "Rol actualizado. Esa cuenta debe cerrar sesión y volver a entrar.");
  }
}
