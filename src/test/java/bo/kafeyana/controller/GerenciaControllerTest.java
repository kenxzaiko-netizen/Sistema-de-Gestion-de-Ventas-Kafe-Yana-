package bo.kafeyana.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class GerenciaControllerTest {
  @Test
  void rechazaEmpleadoSinNombreAntesDeEscribirDatos() {
    JdbcTemplate db = mock(JdbcTemplate.class);
    GerenciaController c = new GerenciaController(db, mock(PasswordEncoder.class));
    var datos =
        new GerenciaController.NuevoEmpleado(
            " ", "Cajero", new BigDecimal("2500"), "a@kafe.com", "Prueba123", "EMPLEADO");
    assertThrows(ResponseStatusException.class, () -> c.registrar(datos));
    verifyNoInteractions(db);
  }

  @Test
  void rechazaSalariosConFraccionesMenoresAUnCentavo() {
    JdbcTemplate db = mock(JdbcTemplate.class);
    GerenciaController c = new GerenciaController(db, mock(PasswordEncoder.class));
    var datos =
        new GerenciaController.NuevoEmpleado(
            "Ana", "Cajera", new BigDecimal("2500.001"), "a@kafe.com", "Prueba123", "EMPLEADO");
    assertThrows(ResponseStatusException.class, () -> c.registrar(datos));
    verifyNoInteractions(db);
  }

  @Test
  void impideQueElGerenteSeQuiteSuPropioAcceso() {
    JdbcTemplate db = mock(JdbcTemplate.class);
    when(db.queryForList(anyString(), eq(1)))
        .thenReturn(
            List.of(Map.of("correo", "gerente@kafe.com", "rol", "GERENTE", "activo", true)));
    GerenciaController c = new GerenciaController(db, mock(PasswordEncoder.class));
    var sesion = new UsernamePasswordAuthenticationToken("gerente@kafe.com", "irrelevante");
    assertThrows(
        ResponseStatusException.class,
        () -> c.rol(1, new GerenciaController.CambioRol("CLIENTE"), sesion));
    verify(db, never()).update(anyString(), any(Object[].class));
  }

  @Test
  void rechazaRolesFueraDeLosTresPermitidos() {
    JdbcTemplate db = mock(JdbcTemplate.class);
    GerenciaController c = new GerenciaController(db, mock(PasswordEncoder.class));
    assertThrows(
        ResponseStatusException.class,
        () ->
            c.rol(
                1,
                new GerenciaController.CambioRol("SUPERUSUARIO"),
                new UsernamePasswordAuthenticationToken("gerente@kafe.com", "")));
    verifyNoInteractions(db);
  }
}
