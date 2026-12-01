package com.formai.controller;

import com.formai.dto.ReporteCarga;
import com.formai.dto.ReporteIngresoDia;
import com.formai.dto.ResumenClientePago;
import com.formai.dto.UsuarioResumen;
import com.formai.model.Pago;
import com.formai.model.Patron;
import com.formai.model.Usuario;
import com.formai.service.CargaMasivaService;
import com.formai.service.PagoService;
import com.formai.service.PatronService;
import com.formai.service.UsuarioService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminDashboardController {

    private final UsuarioService usuarioService;
    private final PatronService patronService;
    private final PagoService pagoService;
    private final CargaMasivaService cargaMasivaService;

    public AdminDashboardController(UsuarioService usuarioService,
                                    PatronService patronService,
                                    PagoService pagoService,
                                    CargaMasivaService cargaMasivaService) {
        this.usuarioService = usuarioService;
        this.patronService = patronService;
        this.pagoService = pagoService;
        this.cargaMasivaService = cargaMasivaService;
    }

    private Usuario cargarComunAdmin(Model model, Authentication auth, String titulo) {
        Usuario admin = usuarioService.buscarPorEmail(auth.getName());
        model.addAttribute("pageTitle", titulo);
        model.addAttribute("extraCss", "dashboard.css");
        model.addAttribute("isLogged", true);
        model.addAttribute("adminActual", admin);
        model.addAttribute("nombre", admin.getNombre());
        return admin;
    }

    @GetMapping
    public String inicio(Model model, Authentication auth) {
        cargarComunAdmin(model, auth, "FormAI - Panel de Administración");
        model.addAttribute("totalUsuarios", usuarioService.contarTotal());
        model.addAttribute("totalPatrones", patronService.contarTotal());
        model.addAttribute("totalIngresos", pagoService.obtenerTotalIngresos());
        model.addAttribute("usuariosRecientes", usuarioService.obtenerRecientesResumen(5));
        model.addAttribute("sesionesActivas", usuarioService.obtenerSesionesActivas());
        return "dashboard/administrador/index";
    }

    @GetMapping("/usuarios")
    public String usuarios(@RequestParam(value = "q", defaultValue = "") String busqueda,
                           @RequestParam(value = "rol", defaultValue = "") String filtroRol,
                           @RequestParam(value = "estado", defaultValue = "") String filtroEst,
                           Model model,
                           Authentication auth) {
        cargarComunAdmin(model, auth, "FormAI - Usuarios del Sistema");
        model.addAttribute("usuarios", usuarioService.obtenerTodosResumen(busqueda, filtroRol, filtroEst));
        model.addAttribute("totalUsuarios", usuarioService.contarTotal());
        model.addAttribute("activosCount", usuarioService.contarPorEstado("activo"));
        model.addAttribute("suspendidosCount", usuarioService.contarPorEstado("suspendido"));
        model.addAttribute("eliminadosCount", usuarioService.contarPorEstado("eliminado"));
        model.addAttribute("sesionesActivas", usuarioService.obtenerSesionesActivas());
        model.addAttribute("busqueda", busqueda);
        model.addAttribute("filtroRol", filtroRol);
        model.addAttribute("filtroEst", filtroEst);
        return "dashboard/administrador/usuarios";
    }

    @PostMapping("/usuarios/rol")
    public String cambiarRol(@RequestParam("id_usuario") Long idUsuario,
                             @RequestParam("id_rol") Integer idRol,
                             Authentication auth,
                             RedirectAttributes flash) {
        try {
            Usuario admin = usuarioService.buscarPorEmail(auth.getName());
            usuarioService.cambiarRol(idUsuario, idRol, admin.getIdUsuario());
            flash.addFlashAttribute("mensajeExito", "El rol del usuario ha sido actualizado correctamente.");
        } catch (RuntimeException ex) {
            flash.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/estado")
    public String cambiarEstado(@RequestParam("id_usuario") Long idUsuario,
                                @RequestParam("nuevo_estado") String nuevoEstado,
                                Authentication auth,
                                RedirectAttributes flash) {
        try {
            Usuario admin = usuarioService.buscarPorEmail(auth.getName());
            usuarioService.cambiarEstado(idUsuario, nuevoEstado, admin.getIdUsuario());
            flash.addFlashAttribute("mensajeExito", "El estado del usuario ha sido actualizado a " + nuevoEstado + ".");
        } catch (RuntimeException ex) {
            flash.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/baja")
    public String darDeBaja(@RequestParam("id_usuario") Long idUsuario,
                            Authentication auth,
                            RedirectAttributes flash) {
        try {
            Usuario admin = usuarioService.buscarPorEmail(auth.getName());
            usuarioService.darDeBaja(idUsuario, admin.getIdUsuario());
            flash.addFlashAttribute("mensajeExito",
                    "El usuario #" + idUsuario + " ha sido dado de baja exitosamente (sesiones revocadas y suscripciones canceladas).");
        } catch (RuntimeException ex) {
            flash.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/carga-csv")
    public String cargarUsuariosCsv(@RequestParam("archivo") MultipartFile archivo,
                                    RedirectAttributes flash) {
        try {
            ReporteCarga reporte = cargaMasivaService.cargarUsuariosCsv(archivo);
            flash.addFlashAttribute("reporteCarga", reporte);
            flash.addFlashAttribute("mensajeExito",
                    "Carga masiva completada: " + reporte.getGuardadas() + " usuario(s) creado(s), "
                            + reporte.getErrores().size() + " fila(s) con error.");
        } catch (Exception ex) {
            flash.addFlashAttribute("mensajeError", "Error al procesar el CSV de usuarios: " + ex.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @GetMapping("/pagos")
    public String pagos(Model model, Authentication auth) {
        cargarComunAdmin(model, auth, "FormAI - Historial de Pagos");
        model.addAttribute("historialPagos", pagoService.obtenerTodos(150));
        model.addAttribute("resumenClientes", pagoService.obtenerResumenPorUsuarios());
        model.addAttribute("totalIngresos", pagoService.obtenerTotalIngresos());
        model.addAttribute("totalPagos", pagoService.contarTotalPagos());
        model.addAttribute("montoPromedio", pagoService.obtenerMontoPromedio());
        return "dashboard/administrador/pagos";
    }

    @GetMapping("/reportes")
    public String reportes(@RequestParam(value = "tipo_reporte", defaultValue = "ingresos") String tipoReporte,
                           @RequestParam(value = "fecha_inicio", required = false) String fechaInicioStr,
                           @RequestParam(value = "fecha_fin", required = false) String fechaFinStr,
                           Model model,
                           Authentication auth) {
        cargarComunAdmin(model, auth, "FormAI - Reportes y Estadísticas");
        poblarModeloReportes(model, tipoReporte, fechaInicioStr, fechaFinStr);
        return "dashboard/administrador/reportes";
    }

    @GetMapping("/reportes/fragmento")
    public String reportesFragmento(@RequestParam(value = "tipo_reporte", defaultValue = "ingresos") String tipoReporte,
                                    @RequestParam(value = "fecha_inicio", required = false) String fechaInicioStr,
                                    @RequestParam(value = "fecha_fin", required = false) String fechaFinStr,
                                    Model model,
                                    Authentication auth) {
        cargarComunAdmin(model, auth, "FormAI - Reportes");
        poblarModeloReportes(model, tipoReporte, fechaInicioStr, fechaFinStr);
        return "dashboard/administrador/reportes_contenido :: contenido";
    }

    @GetMapping("/reportes/exportar")
    public ResponseEntity<byte[]> exportarReporte(
            @RequestParam(value = "tipo_reporte", defaultValue = "ingresos") String tipoReporte,
            @RequestParam(value = "formato", defaultValue = "csv") String formato,
            @RequestParam(value = "fecha_inicio", required = false) String fechaInicioStr,
            @RequestParam(value = "fecha_fin", required = false) String fechaFinStr) {

        LocalDate inicio = parseFecha(fechaInicioStr, LocalDate.of(LocalDate.now().getYear(), 1, 1));
        LocalDate fin = parseFecha(fechaFinStr, LocalDate.now());
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String baseName = "reporte_" + tipoReporte + "_" + timestamp;

        if ("excel".equalsIgnoreCase(formato)) {
            String html = construirExcelHtml(tipoReporte, inicio, fin);
            byte[] bytes = ("\uFEFF" + html).getBytes(StandardCharsets.UTF_8);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.ms-excel; charset=UTF-8"));
            headers.setContentDisposition(ContentDisposition.attachment().filename(baseName + ".xls").build());
            return ResponseEntity.ok().headers(headers).body(bytes);
        }

        String csv = construirCsv(tipoReporte, inicio, fin);
        byte[] bytes = ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv; charset=UTF-8"));
        headers.setContentDisposition(ContentDisposition.attachment().filename(baseName + ".csv").build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }

    private void poblarModeloReportes(Model model, String tipoReporte, String fechaInicioStr, String fechaFinStr) {
        LocalDate inicio = parseFecha(fechaInicioStr, LocalDate.of(LocalDate.now().getYear(), 1, 1));
        LocalDate fin = parseFecha(fechaFinStr, LocalDate.now());

        model.addAttribute("tipoReporte", tipoReporte);
        model.addAttribute("fechaInicio", inicio);
        model.addAttribute("fechaFin", fin);
        model.addAttribute("fechaEmision", LocalDateTime.now());
        model.addAttribute("totalIngresos", pagoService.obtenerTotalIngresos());
        model.addAttribute("totalPagos", pagoService.contarTotalPagos());

        List<ReporteIngresoDia> reporteIngresos = Collections.emptyList();
        List<Pago> transacciones = Collections.emptyList();
        List<ResumenClientePago> topClientes = Collections.emptyList();
        List<UsuarioResumen> usuariosReporte = Collections.emptyList();
        List<Patron> proyectosReporte = Collections.emptyList();

        BigDecimal totalRango = BigDecimal.ZERO;
        int pagosRango = 0;

        if ("ingresos".equalsIgnoreCase(tipoReporte)) {
            reporteIngresos = pagoService.obtenerReporteIngresosDiario(inicio, fin);
            transacciones = pagoService.obtenerPorRangoFechas(inicio, fin);
            topClientes = pagoService.obtenerResumenPorUsuarios();
            for (ReporteIngresoDia r : reporteIngresos) {
                totalRango = totalRango.add(r.getTotalIngresos());
                pagosRango += r.getNumPagos();
            }
        } else if ("usuarios".equalsIgnoreCase(tipoReporte)) {
            usuariosReporte = usuarioService.obtenerReporteCompletoUsuarios();
        } else if ("proyectos".equalsIgnoreCase(tipoReporte)) {
            proyectosReporte = patronService.obtenerReporteProyectos(inicio, fin);
        }

        BigDecimal promedioRango = pagosRango > 0
                ? totalRango.divide(BigDecimal.valueOf(pagosRango), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        model.addAttribute("reporteIngresos", reporteIngresos);
        model.addAttribute("transacciones", transacciones);
        model.addAttribute("topClientes", topClientes);
        model.addAttribute("usuariosReporte", usuariosReporte);
        model.addAttribute("proyectosReporte", proyectosReporte);
        model.addAttribute("totalRango", totalRango);
        model.addAttribute("pagosRango", pagosRango);
        model.addAttribute("promedioRango", promedioRango);
    }

    private LocalDate parseFecha(String texto, LocalDate defecto) {
        if (texto == null || texto.isBlank()) {
            return defecto;
        }
        try {
            return LocalDate.parse(texto);
        } catch (Exception ex) {
            return defecto;
        }
    }

    private String construirCsv(String tipoReporte, LocalDate inicio, LocalDate fin) {
        StringBuilder sb = new StringBuilder();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        if ("usuarios".equalsIgnoreCase(tipoReporte)) {
            sb.append("ID;Nombre;Apellido;Email;Rol;Estado Cuenta;Plan Activo;Vencimiento;Total Pagos;Total Pagado USD;Ultimo Pago\n");
            for (UsuarioResumen u : usuarioService.obtenerReporteCompletoUsuarios()) {
                sb.append(u.getIdUsuario()).append(';')
                  .append(limpiarCsv(u.getNombre())).append(';')
                  .append(limpiarCsv(u.getApellido())).append(';')
                  .append(limpiarCsv(u.getEmail())).append(';')
                  .append(limpiarCsv(u.getNombRol())).append(';')
                  .append(limpiarCsv(u.getEstadoUsr())).append(';')
                  .append(limpiarCsv(u.getNombrePlan() != null ? u.getNombrePlan() : "Sin Plan")).append(';')
                  .append(u.getSuscripcionVence() != null ? u.getSuscripcionVence() : "N/A").append(';')
                  .append(u.getTotalPagos()).append(';')
                  .append(u.getTotalPagado()).append(';')
                  .append(u.getUltimoPago() != null ? u.getUltimoPago().format(fmt) : "Sin pagos").append('\n');
            }
        } else if ("proyectos".equalsIgnoreCase(tipoReporte)) {
            sb.append("ID;Nombre Proyecto;Tipo;Autor;Email;Estado;Fecha Creacion\n");
            for (Patron p : patronService.obtenerReporteProyectos(inicio, fin)) {
                sb.append(p.getIdPatron()).append(';')
                  .append(limpiarCsv(p.getNombPatron())).append(';')
                  .append(limpiarCsv(p.getTipoPatron())).append(';')
                  .append(limpiarCsv(p.getUsuario() != null ? p.getUsuario().getNombreCompleto() : "")).append(';')
                  .append(limpiarCsv(p.getUsuario() != null ? p.getUsuario().getEmail() : "")).append(';')
                  .append(limpiarCsv(p.getEstadoPatron())).append(';')
                  .append(p.getFechaCreacion() != null ? p.getFechaCreacion().format(fmt) : "").append('\n');
            }
        } else {
            sb.append("ID Pago;Fecha y Hora;Cliente;Email;Plan;Monto USD;Moneda;Metodo;Nro Transaccion;Estado\n");
            BigDecimal total = BigDecimal.ZERO;
            for (Pago t : pagoService.obtenerPorRangoFechas(inicio, fin)) {
                total = total.add(t.getMonto() != null ? t.getMonto() : BigDecimal.ZERO);
                String plan = (t.getSuscripcion() != null && t.getSuscripcion().getPlan() != null)
                        ? t.getSuscripcion().getPlan().getNombrePlan() : "Sin Plan";
                sb.append(t.getIdPago()).append(';')
                  .append(t.getCreadoEn() != null ? t.getCreadoEn().format(fmt) : "").append(';')
                  .append(limpiarCsv(t.getUsuario() != null ? t.getUsuario().getNombreCompleto() : "")).append(';')
                  .append(limpiarCsv(t.getUsuario() != null ? t.getUsuario().getEmail() : "")).append(';')
                  .append(limpiarCsv(plan)).append(';')
                  .append(t.getMonto()).append(';')
                  .append(t.getMoneda()).append(';')
                  .append(limpiarCsv(t.getMetodo())).append(';')
                  .append(limpiarCsv(t.getNroTransaccion() != null ? t.getNroTransaccion() : "N/D")).append(';')
                  .append(limpiarCsv(t.getEstado())).append('\n');
            }
            sb.append("TOTAL RECAUDADO;;;;;").append(total).append(";USD;;;\n");
        }
        return sb.toString();
    }

    private String construirExcelHtml(String tipoReporte, LocalDate inicio, LocalDate fin) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\"><style>")
          .append("body{font-family:Arial,sans-serif;}table{border-collapse:collapse;width:100%;margin-top:15px;}")
          .append("th{background-color:#2c1e50;color:#fff;padding:8px;border:1px solid #999;text-align:left;}")
          .append("td{border:1px solid #ccc;padding:6px;font-size:10pt;}")
          .append("</style></head><body><h2>FormAI - Reporte de ").append(tipoReporte).append("</h2>")
          .append("<p>Período: ").append(inicio).append(" al ").append(fin).append("</p><table>");

        if ("usuarios".equalsIgnoreCase(tipoReporte)) {
            sb.append("<thead><tr><th>ID</th><th>Usuario</th><th>Email</th><th>Rol</th><th>Estado</th><th>Plan</th><th>Total Pagado</th></tr></thead><tbody>");
            for (UsuarioResumen u : usuarioService.obtenerReporteCompletoUsuarios()) {
                sb.append("<tr><td>#").append(u.getIdUsuario()).append("</td><td>")
                  .append(escaparHtml(u.getNombre() + " " + u.getApellido())).append("</td><td>")
                  .append(escaparHtml(u.getEmail())).append("</td><td>")
                  .append(escaparHtml(u.getNombRol())).append("</td><td>")
                  .append(escaparHtml(u.getEstadoUsr())).append("</td><td>")
                  .append(escaparHtml(u.getNombrePlan() != null ? u.getNombrePlan() : "Sin Plan")).append("</td><td>$")
                  .append(u.getTotalPagado()).append("</td></tr>");
            }
        } else if ("proyectos".equalsIgnoreCase(tipoReporte)) {
            sb.append("<thead><tr><th>ID</th><th>Proyecto</th><th>Tipo</th><th>Autor</th><th>Estado</th><th>Fecha</th></tr></thead><tbody>");
            for (Patron p : patronService.obtenerReporteProyectos(inicio, fin)) {
                sb.append("<tr><td>#").append(p.getIdPatron()).append("</td><td>")
                  .append(escaparHtml(p.getNombPatron())).append("</td><td>")
                  .append(escaparHtml(p.getTipoPatron())).append("</td><td>")
                  .append(escaparHtml(p.getUsuario() != null ? p.getUsuario().getNombreCompleto() : "")).append("</td><td>")
                  .append(escaparHtml(p.getEstadoPatron())).append("</td><td>")
                  .append(p.getFechaCreacion()).append("</td></tr>");
            }
        } else {
            sb.append("<thead><tr><th>ID</th><th>Fecha</th><th>Cliente</th><th>Plan</th><th>Monto</th><th>Método</th><th>Estado</th></tr></thead><tbody>");
            for (Pago t : pagoService.obtenerPorRangoFechas(inicio, fin)) {
                String plan = (t.getSuscripcion() != null && t.getSuscripcion().getPlan() != null)
                        ? t.getSuscripcion().getPlan().getNombrePlan() : "Sin Plan";
                sb.append("<tr><td>#").append(t.getIdPago()).append("</td><td>")
                  .append(t.getCreadoEn()).append("</td><td>")
                  .append(escaparHtml(t.getUsuario() != null ? t.getUsuario().getNombreCompleto() : "")).append("</td><td>")
                  .append(escaparHtml(plan)).append("</td><td>$")
                  .append(t.getMonto()).append("</td><td>")
                  .append(escaparHtml(t.getMetodo())).append("</td><td>")
                  .append(escaparHtml(t.getEstado())).append("</td></tr>");
            }
        }
        sb.append("</tbody></table></body></html>");
        return sb.toString();
    }

    private String limpiarCsv(String s) {
        return s == null ? "" : s.replace(";", ",").replace("\n", " ").replace("\r", "");
    }

    private String escaparHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
