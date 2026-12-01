package com.formai.service;

import com.formai.dto.PatronRequest;
import com.formai.exception.RecursoNoEncontradoException;
import com.formai.model.Patron;
import com.formai.model.Usuario;
import com.formai.repository.PatronRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

@Service
public class PatronService {

    private static final Set<String> EXT_PERMITIDAS = Set.of("dxf", "json", "pdf", "png", "jpg", "jpeg", "svg");

    private final PatronRepository patronRepository;
    private final NotificacionService notificacionService;

    @Value("${app.uploads.dir:uploads/patrones}")
    private String uploadsDir;

    public PatronService(PatronRepository patronRepository, NotificacionService notificacionService) {
        this.patronRepository = patronRepository;
        this.notificacionService = notificacionService;
    }

    public List<Patron> obtenerPorUsuario(Long idUsuario) {
        return patronRepository.findByUsuarioIdUsuarioAndEstadoPatronNotOrderByFechaCreacionDesc(idUsuario, "eliminado");
    }

    public Optional<Patron> obtenerPorIdYUsuario(Long idPatron, Long idUsuario) {
        return patronRepository.findByIdPatronAndUsuarioIdUsuarioAndEstadoPatronNot(idPatron, idUsuario, "eliminado");
    }

    public Patron buscarPorIdYUsuario(Long idPatron, Long idUsuario) {
        return obtenerPorIdYUsuario(idPatron, idUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un proyecto con id " + idPatron));
    }

    public Map<String, Integer> contarPorTipos(List<Patron> proyectos) {
        Map<String, Integer> conteo = new HashMap<>();
        conteo.put("todos", proyectos.size());
        conteo.put("patronaje", 0);
        conteo.put("diseño", 0);
        conteo.put("3d", 0);
        conteo.put("mixto", 0);
        conteo.put("archivado", 0);

        for (Patron p : proyectos) {
            String tipo = p.getTipoPatron() != null ? p.getTipoPatron().toLowerCase() : "patronaje";
            if (conteo.containsKey(tipo)) {
                conteo.put(tipo, conteo.get(tipo) + 1);
            }
            if ("archivado".equalsIgnoreCase(p.getEstadoPatron())) {
                conteo.put("archivado", conteo.get("archivado") + 1);
            }
        }
        return conteo;
    }

    public Patron crear(Usuario usuario, PatronRequest req, MultipartFile archivo) throws IOException {
        String ubicacion = "";
        String archivoJson = "{}";

        if (archivo != null && !archivo.isEmpty()) {
            String original = archivo.getOriginalFilename() != null ? archivo.getOriginalFilename() : "archivo";
            int punto = original.lastIndexOf('.');
            String ext = punto >= 0 ? original.substring(punto + 1).toLowerCase() : "";
            if (EXT_PERMITIDAS.contains(ext)) {
                Path targetDir = Paths.get(uploadsDir).toAbsolutePath().normalize();
                Files.createDirectories(targetDir);

                String base = punto >= 0 ? original.substring(0, punto) : original;
                String baseLimpia = base.replaceAll("[^a-zA-Z0-9_.-]", "_");
                if (baseLimpia.length() > 20) {
                    baseLimpia = baseLimpia.substring(0, 20);
                }
                String nuevoNombre = "patron_" + usuario.getIdUsuario() + "_"
                        + (System.currentTimeMillis() / 1000) + "_" + baseLimpia + "." + ext;
                Path destino = targetDir.resolve(nuevoNombre);
                archivo.transferTo(destino);
                ubicacion = "uploads/patrones/" + nuevoNombre;

                if ("json".equals(ext)) {
                    String contenido = Files.readString(destino, StandardCharsets.UTF_8);
                    if (!contenido.isBlank()) {
                        archivoJson = contenido;
                    }
                }
            }
        }

        if (ubicacion.isEmpty() && "{}".equals(archivoJson)) {
            archivoJson = construirEspecificacionJson(req.getNombPatron(), req.getTipoPatron(), req.getDescPatron());
        }

        Patron patron = new Patron();
        patron.setUsuario(usuario);
        patron.setNombPatron(req.getNombPatron().trim());
        patron.setDescPatron(req.getDescPatron() != null ? req.getDescPatron().trim() : "");
        patron.setTipoPatron(req.getTipoPatron());
        patron.setEstadoPatron("activo");
        patron.setFechaCreacion(LocalDateTime.now());
        patron.setUbicacion(ubicacion);
        patron.setArchivoJson(archivoJson);

        Patron guardado = patronRepository.save(patron);
        notificacionService.avisarPatronCreado(usuario, guardado);
        return guardado;
    }

    public Patron actualizar(Long idPatron, Long idUsuario, PatronRequest req) {
        Patron patron = buscarPorIdYUsuario(idPatron, idUsuario);
        patron.setNombPatron(req.getNombPatron().trim());
        patron.setDescPatron(req.getDescPatron() != null ? req.getDescPatron().trim() : "");
        patron.setTipoPatron(req.getTipoPatron());
        if ("archivado".equalsIgnoreCase(req.getEstadoPatron()) || "activo".equalsIgnoreCase(req.getEstadoPatron())) {
            patron.setEstadoPatron(req.getEstadoPatron().toLowerCase());
        }
        return patronRepository.save(patron);
    }

    public Patron cambiarEstado(Long idPatron, Long idUsuario, String nuevoEstado) {
        Patron patron = buscarPorIdYUsuario(idPatron, idUsuario);
        patron.setEstadoPatron(nuevoEstado);
        return patronRepository.save(patron);
    }

    public void eliminar(Long idPatron, Long idUsuario) {
        Patron patron = buscarPorIdYUsuario(idPatron, idUsuario);
        if (patron.getUbicacion() != null && !patron.getUbicacion().isBlank()) {
            try {
                Path rutaArchivo = Paths.get(patron.getUbicacion()).toAbsolutePath().normalize();
                if (Files.exists(rutaArchivo) && Files.isRegularFile(rutaArchivo)) {
                    Files.deleteIfExists(rutaArchivo);
                }
            } catch (IOException ignored) {
            }
        }
        patronRepository.delete(patron);
    }

    public Patron guardarDesdeWorkspace(Usuario usuario, Long idPatronExistente, String nombPatron,
                                        String descPatron, String tipoPatron,
                                        String imagenBase64, String archivoJson) throws IOException {
        String ubicacion = "";
        if (imagenBase64 != null && imagenBase64.startsWith("data:image")) {
            String[] partes = imagenBase64.split(",", 2);
            if (partes.length == 2) {
                byte[] bytesImg = Base64.getDecoder().decode(partes[1]);
                Path targetDir = Paths.get(uploadsDir).toAbsolutePath().normalize();
                Files.createDirectories(targetDir);
                int rand = 100 + new Random().nextInt(900);
                String nombreArchivo = "workspace_" + usuario.getIdUsuario() + "_"
                        + (System.currentTimeMillis() / 1000) + "_" + rand + ".png";
                Files.write(targetDir.resolve(nombreArchivo), bytesImg);
                ubicacion = "uploads/patrones/" + nombreArchivo;
            }
        }

        String nombreFinal = (nombPatron != null && !nombPatron.isBlank()) ? nombPatron.trim() : "Patrón de Trazo";
        String descFinal = (descPatron != null) ? descPatron.trim() : "Creado desde la Aplicación de Patronaje FormAI";

        if (idPatronExistente != null && idPatronExistente > 0) {
            Optional<Patron> existenteOpt = obtenerPorIdYUsuario(idPatronExistente, usuario.getIdUsuario());
            if (existenteOpt.isPresent()) {
                Patron existente = existenteOpt.get();
                existente.setNombPatron(nombreFinal);
                existente.setDescPatron(descFinal);
                existente.setTipoPatron(tipoPatron);
                if (!ubicacion.isEmpty()) {
                    existente.setUbicacion(ubicacion);
                }
                if (archivoJson != null && !archivoJson.isBlank() && !"{}".equals(archivoJson)) {
                    existente.setArchivoJson(archivoJson);
                }
                return patronRepository.save(existente);
            }
        }

        Patron nuevo = new Patron();
        nuevo.setUsuario(usuario);
        nuevo.setNombPatron(nombreFinal);
        nuevo.setDescPatron(descFinal);
        nuevo.setTipoPatron(tipoPatron);
        nuevo.setEstadoPatron("activo");
        nuevo.setFechaCreacion(LocalDateTime.now());
        nuevo.setUbicacion(ubicacion);
        nuevo.setArchivoJson(archivoJson);
        return patronRepository.save(nuevo);
    }

    public long contarActivosPorUsuario(Long idUsuario) {
        return patronRepository.countByUsuarioIdUsuarioAndEstadoPatron(idUsuario, "activo");
    }

    public long contarTotal() {
        return patronRepository.countByEstadoPatronNot("eliminado");
    }

    public List<Patron> obtenerReporteProyectos(LocalDate fechaInicio, LocalDate fechaFin) {
        if (fechaInicio != null && fechaFin != null) {
            LocalDateTime inicio = fechaInicio.atStartOfDay();
            LocalDateTime fin = fechaFin.plusDays(1).atStartOfDay();
            return patronRepository
                    .findByEstadoPatronNotAndFechaCreacionGreaterThanEqualAndFechaCreacionLessThanOrderByFechaCreacionDesc(
                            "eliminado", inicio, fin);
        }
        return patronRepository.findByEstadoPatronNotOrderByFechaCreacionDesc("eliminado");
    }

    public Path resolverArchivoLocal(Patron patron) {
        if (patron.getUbicacion() == null || patron.getUbicacion().isBlank()) {
            return null;
        }
        Path path = Paths.get(patron.getUbicacion()).toAbsolutePath().normalize();
        return Files.exists(path) && Files.isRegularFile(path) ? path : null;
    }

    private String construirEspecificacionJson(String nombre, String tipo, String desc) {
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        return "{\n"
                + "  \"software\": \"FormAI Pattern Studio\",\n"
                + "  \"version\": \"1.0\",\n"
                + "  \"proyecto\": \"" + escaparJson(nombre) + "\",\n"
                + "  \"tipo\": \"" + escaparJson(tipo != null ? tipo : "patronaje") + "\",\n"
                + "  \"descripcion\": \"" + escaparJson(desc != null ? desc : "") + "\",\n"
                + "  \"creado_en\": \"" + fecha + "\",\n"
                + "  \"unidades\": \"cm\",\n"
                + "  \"piezas\": []\n"
                + "}";
    }

    private String escaparJson(String texto) {
        if (texto == null) return "";
        return texto.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
