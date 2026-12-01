package com.formai.controller;

import com.formai.dto.PatronRequest;
import com.formai.dto.PerfilRequest;
import com.formai.dto.ReporteCarga;
import com.formai.dto.ResumenSuscripcion;
import com.formai.model.Pago;
import com.formai.model.Patron;
import com.formai.model.Usuario;
import com.formai.service.CargaMasivaService;
import com.formai.service.PagoService;
import com.formai.service.PatronService;
import com.formai.service.SuscripcionService;
import com.formai.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/cliente")
public class ClienteDashboardController {

    private final UsuarioService usuarioService;
    private final PatronService patronService;
    private final SuscripcionService suscripcionService;
    private final PagoService pagoService;
    private final CargaMasivaService cargaMasivaService;

    public ClienteDashboardController(UsuarioService usuarioService,
                                      PatronService patronService,
                                      SuscripcionService suscripcionService,
                                      PagoService pagoService,
                                      CargaMasivaService cargaMasivaService) {
        this.usuarioService = usuarioService;
        this.patronService = patronService;
        this.suscripcionService = suscripcionService;
        this.pagoService = pagoService;
        this.cargaMasivaService = cargaMasivaService;
    }

    private Usuario cargarDatosComunes(Model model, Authentication auth, String titulo) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
        List<Patron> proyectos = patronService.obtenerPorUsuario(usuario.getIdUsuario());
        long totalActivos = patronService.contarActivosPorUsuario(usuario.getIdUsuario());
        ResumenSuscripcion suscripcion = suscripcionService.obtenerResumenPorUsuario(usuario.getIdUsuario());
        long diasRestantes = suscripcion != null ? suscripcion.getDiasRestantes() : 0;

        model.addAttribute("pageTitle", titulo);
        model.addAttribute("extraCss", "dashboard.css");
        model.addAttribute("isLogged", true);
        model.addAttribute("usuarioActual", usuario);
        model.addAttribute("nombre", usuario.getNombre());
        model.addAttribute("proyectos", proyectos);
        model.addAttribute("totalActivos", totalActivos);
        model.addAttribute("totalProyectos", proyectos.size());
        model.addAttribute("suscripcion", suscripcion);
        model.addAttribute("diasRestantes", diasRestantes);
        return usuario;
    }

    @GetMapping
    public String inicio(Model model, Authentication auth) {
        cargarDatosComunes(model, auth, "FormAI - Mi Espacio");
        return "dashboard/cliente/index";
    }

    @GetMapping("/perfil")
    public String perfil(Model model, Authentication auth) {
        Usuario usuario = cargarDatosComunes(model, auth, "FormAI - Mi Perfil");
        model.addAttribute("historialPagos", pagoService.obtenerPorUsuario(usuario.getIdUsuario()));
        return "dashboard/cliente/perfil";
    }

    @PostMapping("/perfil")
    public String actualizarPerfil(@Valid @ModelAttribute PerfilRequest perfilRequest,
                                   BindingResult bindingResult,
                                   Authentication auth,
                                   RedirectAttributes flash) {
        if (bindingResult.hasErrors()) {
            flash.addFlashAttribute("mensajeError", bindingResult.getFieldErrors().get(0).getDefaultMessage());
            return "redirect:/cliente/perfil";
        }
        try {
            Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
            String emailAnterior = usuario.getEmail();
            usuarioService.actualizarContacto(usuario.getIdUsuario(), perfilRequest);
            if (!emailAnterior.equalsIgnoreCase(perfilRequest.getEmail().trim())) {
                flash.addFlashAttribute("mensajeExito",
                        "¡Datos actualizados! Como cambiaste tu correo electrónico, inicia sesión nuevamente con tu nuevo correo.");
                return "redirect:/login";
            }
            flash.addFlashAttribute("mensajeExito", "¡Tus datos de contacto han sido actualizados con éxito!");
        } catch (RuntimeException ex) {
            flash.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/cliente/perfil";
    }

    @GetMapping("/membresia")
    public String membresia(Model model, Authentication auth) {
        Usuario usuario = cargarDatosComunes(model, auth, "FormAI - Mi Membresía");
        model.addAttribute("historialPagos", pagoService.obtenerPorUsuario(usuario.getIdUsuario()));
        model.addAttribute("planesDisponibles", suscripcionService.obtenerPlanesDisponibles());
        return "dashboard/cliente/membresia";
    }

    @PostMapping("/membresia/pagar")
    public String pagarMembresia(@RequestParam("id_plan") Integer idPlan,
                                 @RequestParam(value = "ciclo", defaultValue = "mensual") String ciclo,
                                 @RequestParam(value = "metodo", defaultValue = "tarjeta") String metodo,
                                 Authentication auth,
                                 RedirectAttributes flash) {
        try {
            Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
            Pago pago = suscripcionService.adquirirOMejorarPlan(usuario, idPlan, ciclo, metodo);
            String nombrePlan = pago.getSuscripcion() != null && pago.getSuscripcion().getPlan() != null
                    ? pago.getSuscripcion().getPlan().getNombrePlan() : "FormAI";
            flash.addFlashAttribute("mensajeExito",
                    "¡Pago de $" + pago.getMonto() + " USD completado! Tu membresía '" + nombrePlan
                            + "' ha sido activada exitosamente. N° de comprobante: " + pago.getNroTransaccion());
        } catch (RuntimeException ex) {
            flash.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/cliente/membresia";
    }

    @GetMapping("/proyectos")
    public String proyectos(Model model, Authentication auth) {
        Usuario usuario = cargarDatosComunes(model, auth, "FormAI - Mis Proyectos");
        List<Patron> proyectos = patronService.obtenerPorUsuario(usuario.getIdUsuario());
        model.addAttribute("conteoTipos", patronService.contarPorTipos(proyectos));
        return "dashboard/cliente/proyectos";
    }

    @PostMapping("/proyectos/crear")
    public String crearProyecto(@RequestParam("nomb_patron") String nombPatron,
                                @RequestParam(value = "desc_patron", required = false) String descPatron,
                                @RequestParam(value = "tipo_patron", defaultValue = "patronaje") String tipoPatron,
                                @RequestParam(value = "archivo_patron", required = false) MultipartFile archivo,
                                Authentication auth,
                                RedirectAttributes flash) {
        if (nombPatron == null || nombPatron.isBlank()) {
            flash.addFlashAttribute("mensajeError", "El nombre del proyecto es obligatorio.");
            return "redirect:/cliente/proyectos";
        }
        try {
            Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
            PatronRequest req = new PatronRequest();
            req.setNombPatron(nombPatron);
            req.setDescPatron(descPatron);
            req.setTipoPatron(tipoPatron);
            patronService.crear(usuario, req, archivo);
            flash.addFlashAttribute("mensajeExito", "¡Proyecto '" + nombPatron.trim() + "' creado con éxito!");
        } catch (Exception ex) {
            flash.addFlashAttribute("mensajeError", "No se pudo crear el proyecto: " + ex.getMessage());
        }
        return "redirect:/cliente/proyectos";
    }

    @PostMapping("/proyectos/editar")
    public String editarProyecto(@RequestParam("id_patron") Long idPatron,
                                 @RequestParam("nomb_patron") String nombPatron,
                                 @RequestParam(value = "desc_patron", required = false) String descPatron,
                                 @RequestParam(value = "tipo_patron", defaultValue = "patronaje") String tipoPatron,
                                 @RequestParam(value = "estado_patron", defaultValue = "activo") String estadoPatron,
                                 Authentication auth,
                                 RedirectAttributes flash) {
        if (nombPatron == null || nombPatron.isBlank()) {
            flash.addFlashAttribute("mensajeError", "El nombre del proyecto no puede estar vacío.");
            return "redirect:/cliente/proyectos";
        }
        try {
            Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
            PatronRequest req = new PatronRequest();
            req.setNombPatron(nombPatron);
            req.setDescPatron(descPatron);
            req.setTipoPatron(tipoPatron);
            req.setEstadoPatron(estadoPatron);
            patronService.actualizar(idPatron, usuario.getIdUsuario(), req);
            flash.addFlashAttribute("mensajeExito", "¡Proyecto actualizado correctamente!");
        } catch (RuntimeException ex) {
            flash.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/cliente/proyectos";
    }

    @PostMapping("/proyectos/estado")
    public String cambiarEstadoProyecto(@RequestParam("id_patron") Long idPatron,
                                        @RequestParam("nuevo_estado") String nuevoEstado,
                                        Authentication auth,
                                        RedirectAttributes flash) {
        try {
            Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
            patronService.cambiarEstado(idPatron, usuario.getIdUsuario(), nuevoEstado);
            flash.addFlashAttribute("mensajeExito", "El estado del proyecto se actualizó a " + nuevoEstado + ".");
        } catch (RuntimeException ex) {
            flash.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/cliente/proyectos";
    }

    @PostMapping("/proyectos/eliminar")
    public String eliminarProyecto(@RequestParam("id_patron") Long idPatron,
                                   Authentication auth,
                                   RedirectAttributes flash) {
        try {
            Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
            patronService.eliminar(idPatron, usuario.getIdUsuario());
            flash.addFlashAttribute("mensajeExito", "El proyecto ha sido eliminado.");
        } catch (RuntimeException ex) {
            flash.addFlashAttribute("mensajeError", ex.getMessage());
        }
        return "redirect:/cliente/proyectos";
    }

    @PostMapping("/proyectos/carga-csv")
    public String cargarProyectosCsv(@RequestParam("archivo") MultipartFile archivo,
                                     Authentication auth,
                                     RedirectAttributes flash) {
        try {
            Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
            ReporteCarga reporte = cargaMasivaService.cargarPatronesCsv(archivo, usuario);
            flash.addFlashAttribute("reporteCarga", reporte);
            flash.addFlashAttribute("mensajeExito",
                    "Carga masiva completada: " + reporte.getGuardadas() + " proyecto(s) guardado(s), "
                            + reporte.getErrores().size() + " error(es).");
        } catch (Exception ex) {
            flash.addFlashAttribute("mensajeError", "Error al procesar el archivo CSV: " + ex.getMessage());
        }
        return "redirect:/cliente/proyectos";
    }

    @GetMapping("/proyectos/{id}/descargar")
    public ResponseEntity<byte[]> descargarProyecto(@PathVariable Long id, Authentication auth) throws IOException {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
        Optional<Patron> patronOpt = patronService.obtenerPorIdYUsuario(id, usuario.getIdUsuario());
        if (patronOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Patron patron = patronOpt.get();
        Path rutaLocal = patronService.resolverArchivoLocal(patron);

        if (rutaLocal != null) {
            byte[] bytes = Files.readAllBytes(rutaLocal);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDisposition(ContentDisposition.attachment().filename(rutaLocal.getFileName().toString()).build());
            return ResponseEntity.ok().headers(headers).body(bytes);
        }

        if (patron.getArchivoJson() != null && !"{}".equals(patron.getArchivoJson())) {
            String nombreLimpio = patron.getNombPatron().replaceAll("[^a-zA-Z0-9_-]", "_");
            String fileName = (nombreLimpio.isBlank() ? "patron_" + id : nombreLimpio) + ".json";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setContentDisposition(ContentDisposition.attachment().filename(fileName).build());
            return ResponseEntity.ok().headers(headers).body(patron.getArchivoJson().getBytes(StandardCharsets.UTF_8));
        }

        return ResponseEntity.notFound().build();
    }

    @GetMapping("/workspace")
    public String workspace(@RequestParam(value = "id_patron", required = false) Long idPatron,
                            Model model,
                            Authentication auth) {
        Usuario usuario = cargarDatosComunes(model, auth, "FormAI - Aplicación de Patronaje");
        Patron patronCargado = null;
        if (idPatron != null && idPatron > 0) {
            patronCargado = patronService.obtenerPorIdYUsuario(idPatron, usuario.getIdUsuario()).orElse(null);
        }

        model.addAttribute("patronCargado", patronCargado);
        model.addAttribute("nombrePatronInicial", patronCargado != null ? patronCargado.getNombPatron() : "Patrón sin título");
        model.addAttribute("idPatronInicial", patronCargado != null ? patronCargado.getIdPatron() : 0L);
        model.addAttribute("tipoPatronInicial", patronCargado != null ? patronCargado.getTipoPatron() : "patronaje");
        model.addAttribute("descPatronInicial", patronCargado != null && patronCargado.getDescPatron() != null ? patronCargado.getDescPatron() : "");
        String imgInicial = (patronCargado != null && patronCargado.getUbicacion() != null && !patronCargado.getUbicacion().isBlank())
                ? "/" + patronCargado.getUbicacion() : "";
        model.addAttribute("imagenInicial", imgInicial);
        return "dashboard/cliente/workspace";
    }

    @PostMapping("/workspace/guardar")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> guardarWorkspace(
            @RequestParam(value = "id_patron", defaultValue = "0") Long idPatron,
            @RequestParam(value = "nomb_patron", defaultValue = "Patrón de Trazo") String nombPatron,
            @RequestParam(value = "desc_patron", required = false) String descPatron,
            @RequestParam(value = "tipo_patron", defaultValue = "patronaje") String tipoPatron,
            @RequestParam(value = "imagen_base64", required = false) String imagenBase64,
            @RequestParam(value = "archivo_json", defaultValue = "{}") String archivoJson,
            Authentication auth) {
        Map<String, Object> respuesta = new HashMap<>();
        try {
            Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
            Patron guardado = patronService.guardarDesdeWorkspace(
                    usuario, idPatron, nombPatron, descPatron, tipoPatron, imagenBase64, archivoJson);
            respuesta.put("ok", true);
            respuesta.put("id_patron", guardado.getIdPatron());
            respuesta.put("mensaje", "¡Proyecto '" + guardado.getNombPatron() + "' guardado con éxito!");
            respuesta.put("ubicacion", guardado.getUbicacion());
            return ResponseEntity.ok(respuesta);
        } catch (Exception ex) {
            respuesta.put("ok", false);
            respuesta.put("mensaje", "Error al procesar el guardado: " + ex.getMessage());
            return ResponseEntity.internalServerError().body(respuesta);
        }
    }
}
