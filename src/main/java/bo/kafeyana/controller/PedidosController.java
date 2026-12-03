package bo.kafeyana.controller;

import bo.kafeyana.dto.ItemSolicitud;
import bo.kafeyana.service.CompraService;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/pedidos")
public class PedidosController {
  private final JdbcTemplate db;
  private final CompraService compras;

  public PedidosController(JdbcTemplate db, CompraService compras) {
    this.db = db;
    this.compras = compras;
  }

  public record Nuevo(String modalidad, Integer mesa, List<ItemSolicitud> articulos) {}

  public record Pago(String metodo, Integer empleadoId) {}

  public record Valoracion(Integer puntuacion) {}

  private ResponseStatusException error(String t) {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, t);
  }

  private Map<String, Object> buscar(int id) {
    var filas = db.queryForList("SELECT * FROM pedidos WHERE id=? FOR UPDATE", id);
    if (filas.isEmpty())
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido no encontrado");
    return filas.get(0);
  }

  private void propietario(Map<String, Object> p, Authentication a) {
    if (!a.getName().equals(p.get("correo_cliente")))
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Este pedido no te pertenece");
  }

  private List<Map<String, Object>> detalles(int id) {
    return db.queryForList(
        "SELECT producto_id,nombre,cantidad,precio_centavos FROM pedido_articulos WHERE pedido_id=?"
            + " ORDER BY producto_id",
        id);
  }

  private List<Map<String, Object>> completar(List<Map<String, Object>> lista) {
    for (var p : lista) p.put("articulos", detalles(((Number) p.get("id")).intValue()));
    return lista;
  }

  @GetMapping("/mios")
  @PreAuthorize("hasRole('CLIENTE')")
  public List<Map<String, Object>> mios(Authentication a) {
    return completar(
        db.queryForList(
            "SELECT"
                + " id,cliente,modalidad,mesa,fecha,estimado_minutos,total_centavos,estado,metodo_pago,valorado,empleado_id"
                + " FROM pedidos WHERE correo_cliente=? ORDER BY id DESC LIMIT 50",
            a.getName()));
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('EMPLEADO','GERENTE')")
  public List<Map<String, Object>> todos() {
    return completar(
        db.queryForList(
            "SELECT"
                + " id,cliente,modalidad,mesa,fecha,estimado_minutos,total_centavos,estado,metodo_pago"
                + " FROM pedidos ORDER BY id DESC LIMIT 200"));
  }

  @PostMapping
  @Transactional
  @PreAuthorize("hasRole('CLIENTE')")
  public Map<String, Object> crear(@RequestBody Nuevo n, Authentication a) {
    if (n == null || !Set.of("MESA", "LLEVAR").contains(n.modalidad() == null ? "" : n.modalidad()))
      throw error("Elige mesa o para llevar");
    if (n.modalidad().equals("MESA") && (n.mesa() == null || n.mesa() < 1 || n.mesa() > 99))
      throw error("Indica una mesa entre 1 y 99");
    if (n.articulos() == null || n.articulos().isEmpty() || n.articulos().size() > 20)
      throw error("Agrega de 1 a 20 productos diferentes");
    Map<Integer, Integer> cantidades = new LinkedHashMap<>();
    for (var i : n.articulos()) {
      if (i == null
          || i.productoId() == null
          || i.cantidad() == null
          || i.cantidad() < 1
          || i.cantidad() > 99) throw error("Cantidad inválida");
      int c = cantidades.getOrDefault(i.productoId(), 0) + i.cantidad();
      if (c > 99) throw error("Máximo 99 unidades por producto");
      cantidades.put(i.productoId(), c);
    }
    List<Map<String, Object>> lineas = new ArrayList<>();
    int total = 0;
    for (var i : cantidades.entrySet()) {
      var rows =
          db.queryForList("SELECT id,nombre,precio_centavos FROM productos WHERE id=?", i.getKey());
      if (rows.isEmpty()) throw error("Producto no encontrado");
      var p = rows.get(0);
      try {
        total =
            Math.addExact(
                total,
                Math.multiplyExact(((Number) p.get("precio_centavos")).intValue(), i.getValue()));
      } catch (ArithmeticException e) {
        throw error("Importe demasiado alto");
      }
      p.put("cantidad", i.getValue());
      lineas.add(p);
    }
    String nombre =
        db.queryForObject("SELECT nombre FROM usuarios WHERE correo=?", String.class, a.getName());
    // Estimación orientativa, no tiempo medido de cocina.
    int espera = Math.min(60, 10 + lineas.size() * 2);
    int id =
        db.queryForObject(
            "INSERT INTO"
                + " pedidos(correo_cliente,cliente,modalidad,mesa,estimado_minutos,total_centavos)"
                + " VALUES(?,?,?,?,?,?) RETURNING id",
            Integer.class,
            a.getName(),
            nombre,
            n.modalidad(),
            n.modalidad().equals("MESA") ? n.mesa() : null,
            espera,
            total);
    for (var p : lineas)
      db.update(
          "INSERT INTO pedido_articulos(pedido_id,producto_id,nombre,cantidad,precio_centavos)"
              + " VALUES(?,?,?,?,?)",
          id,
          p.get("id"),
          p.get("nombre"),
          p.get("cantidad"),
          p.get("precio_centavos"));
    return Map.of("id", id, "estimado_minutos", espera, "total_centavos", total);
  }

  @PostMapping("/{id}/pago")
  @Transactional
  @PreAuthorize("hasAnyRole('EMPLEADO','GERENTE')")
  public Map<String, Object> pagar(@PathVariable int id, @RequestBody Pago pago) {
    var p = buscar(id);
    if (!p.get("estado").equals("PENDIENTE")) throw error("Este pedido ya fue pagado");
    if (pago == null
        || pago.metodo() == null
        || !Set.of("EFECTIVO", "QR", "TARJETA").contains(pago.metodo()))
      throw error("Método de pago inválido");
    if (pago.empleadoId() == null
        || db.queryForObject(
                "SELECT COUNT(*) FROM empleados WHERE id=?", Integer.class, pago.empleadoId())
            == 0) throw error("Selecciona el empleado que atendió");
    // Se conserva el precio aceptado al enviar el pedido.
    int compra =
        db.queryForObject(
            "INSERT INTO compras(cliente,total_centavos,metodo_pago) VALUES(?,?,?) RETURNING id",
            Integer.class,
            p.get("cliente"),
            p.get("total_centavos"),
            pago.metodo());
    for (var d : detalles(id))
      db.update(
          "INSERT INTO"
              + " detalle_compra(compra_id,producto_id,producto_nombre,cantidad,precio_unitario_centavos,subtotal_centavos)"
              + " VALUES(?,?,?,?,?,?)",
          compra,
          d.get("producto_id"),
          d.get("nombre"),
          d.get("cantidad"),
          d.get("precio_centavos"),
          ((Number) d.get("cantidad")).intValue() * ((Number) d.get("precio_centavos")).intValue());
    db.update(
        "UPDATE pedidos SET estado='PAGADO',metodo_pago=?,compra_id=?,empleado_id=? WHERE id=?",
        pago.metodo(),
        compra,
        pago.empleadoId(),
        id);
    return Map.of("mensaje", "Pago de demostración registrado", "compra_id", compra);
  }

  @PostMapping("/{id}/valoracion")
  @Transactional
  @PreAuthorize("hasRole('CLIENTE')")
  public Map<String, String> valorar(
      @PathVariable int id, @RequestBody Valoracion v, Authentication a) {
    var p = buscar(id);
    propietario(p, a);
    if (!p.get("estado").equals("PAGADO") || Boolean.TRUE.equals(p.get("valorado")))
      throw error("Solo puedes calificar una vez después del pago");
    if (v == null || v.puntuacion() == null || v.puntuacion() < 1 || v.puntuacion() > 5)
      throw error("Elige de 1 a 5 estrellas");
    db.update(
        "INSERT INTO valoraciones_anonimas(empleado_id,puntuacion) VALUES(?,?)",
        p.get("empleado_id"),
        v.puntuacion());
    db.update("UPDATE pedidos SET valorado=true WHERE id=?", id);
    return Map.of("mensaje", "Gracias por tu valoración anónima");
  }

  @GetMapping("/equipo")
  @PreAuthorize("hasAnyRole('EMPLEADO','GERENTE')")
  public List<Map<String, Object>> equipo() {
    return db.queryForList("SELECT id,nombre FROM empleados ORDER BY nombre");
  }

  @GetMapping("/valoraciones")
  @PreAuthorize("hasRole('GERENTE')")
  public List<Map<String, Object>> valoraciones() {
    return db.queryForList(
        "SELECT e.nombre,COUNT(v.id) AS cantidad,ROUND(AVG(v.puntuacion),1) AS promedio FROM"
            + " empleados e LEFT JOIN valoraciones_anonimas v ON v.empleado_id=e.id GROUP BY e.id"
            + " ORDER BY e.nombre");
  }
}
