package com.formai.service;

import com.formai.dto.ReporteCarga;
import com.formai.model.Patron;
import com.formai.model.Rol;
import com.formai.model.Usuario;
import com.formai.repository.PatronRepository;
import com.formai.repository.RolRepository;
import com.formai.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class CargaMasivaService {

    private static final Set<String> TIPOS_PATRON_VALIDOS = Set.of("patronaje", "diseño", "3d", "mixto");
    private static final Set<String> ESTADOS_PATRON_VALIDOS = Set.of("activo", "archivado");

    private final PatronRepository patronRepository;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificacionService notificacionService;

    public CargaMasivaService(PatronRepository patronRepository,
                              UsuarioRepository usuarioRepository,
                              RolRepository rolRepository,
                              PasswordEncoder passwordEncoder,
                              NotificacionService notificacionService) {
        this.patronRepository = patronRepository;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificacionService = notificacionService;
    }

    /**
     * Carga masiva de patrones desde CSV (Sesión 8).
     * Encabezado esperado: nombre,descripcion,tipo,estado
     */
    @Transactional
    public ReporteCarga cargarPatronesCsv(MultipartFile archivo, Usuario autor) throws IOException {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("El archivo CSV está vacío.");
        }

        ReporteCarga reporte = new ReporteCarga();
        List<Patron> validos = new ArrayList<>();

        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {
            String linea = lector.readLine(); // encabezado
            int numeroLinea = 1;

            while ((linea = lector.readLine()) != null) {
                numeroLinea++;
                if (linea.isBlank()) {
                    continue;
                }
                String[] campos = linea.split(",", -1);
                if (campos.length < 3) {
                    reporte.getErrores().add("Línea " + numeroLinea + ": columnas insuficientes (se esperan nombre,descripcion,tipo[,estado])");
                    continue;
                }

                String nombre = campos[0].trim();
                String descripcion = campos[1].trim();
                String tipo = campos[2].trim().toLowerCase();
                String estado = campos.length >= 4 && !campos[3].isBlank() ? campos[3].trim().toLowerCase() : "activo";

                if (nombre.isBlank()) {
                    reporte.getErrores().add("Línea " + numeroLinea + ": el nombre del proyecto es obligatorio");
                    continue;
                }
                if (nombre.length() > 120) {
                    reporte.getErrores().add("Línea " + numeroLinea + ": el nombre supera 120 caracteres");
                    continue;
                }
                if (!TIPOS_PATRON_VALIDOS.contains(tipo)) {
                    reporte.getErrores().add("Línea " + numeroLinea + ": tipo inválido '" + tipo + "' (use patronaje, diseño, 3d o mixto)");
                    continue;
                }
                if (!ESTADOS_PATRON_VALIDOS.contains(estado)) {
                    estado = "activo";
                }

                Patron patron = new Patron();
                patron.setUsuario(autor);
                patron.setNombPatron(nombre);
                patron.setDescPatron(descripcion);
                patron.setTipoPatron(tipo);
                patron.setEstadoPatron(estado);
                patron.setFechaCreacion(LocalDateTime.now());
                patron.setUbicacion("");
                patron.setArchivoJson("{}");
                validos.add(patron);
            }
        }

        patronRepository.saveAll(validos);
        reporte.setGuardadas(validos.size());
        notificacionService.avisarCargaMasiva(reporte, "Patrones");
        return reporte;
    }

    /**
     * Carga masiva de usuarios desde CSV (Sesión 8 - solo Administrador).
     * Encabezado esperado: nombre,apellido,telefono,email,password,rol
     */
    @Transactional
    public ReporteCarga cargarUsuariosCsv(MultipartFile archivo) throws IOException {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("El archivo CSV está vacío.");
        }

        ReporteCarga reporte = new ReporteCarga();
        List<Usuario> validos = new ArrayList<>();
        Set<String> correosEnLote = new HashSet<>();

        Rol rolCliente = rolRepository.findByNombRolIgnoreCase("cliente")
                .orElseThrow(() -> new IllegalStateException("No existe el rol cliente"));
        Rol rolAdmin = rolRepository.findByNombRolIgnoreCase("administrador")
                .orElse(rolCliente);

        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {
            String linea = lector.readLine(); // encabezado
            int numeroLinea = 1;

            while ((linea = lector.readLine()) != null) {
                numeroLinea++;
                if (linea.isBlank()) {
                    continue;
                }
                String[] campos = linea.split(",", -1);
                if (campos.length < 5) {
                    reporte.getErrores().add("Línea " + numeroLinea + ": columnas insuficientes (se esperan nombre,apellido,telefono,email,password[,rol])");
                    continue;
                }

                String nombre = campos[0].trim();
                String apellido = campos[1].trim();
                String telefono = campos[2].trim();
                String email = campos[3].trim().toLowerCase();
                String password = campos[4].trim();
                String rolTexto = campos.length >= 6 ? campos[5].trim().toLowerCase() : "cliente";

                if (nombre.isBlank() || apellido.isBlank()) {
                    reporte.getErrores().add("Línea " + numeroLinea + ": nombre y apellido son obligatorios");
                    continue;
                }
                if (email.isBlank() || !email.contains("@") || email.length() > 150) {
                    reporte.getErrores().add("Línea " + numeroLinea + ": correo inválido '" + email + "'");
                    continue;
                }
                if (password.length() < 8) {
                    reporte.getErrores().add("Línea " + numeroLinea + ": la contraseña debe tener al menos 8 caracteres");
                    continue;
                }
                if (correosEnLote.contains(email) || usuarioRepository.findByEmailIgnoreCase(email).isPresent()) {
                    reporte.getErrores().add("Línea " + numeroLinea + ": el correo '" + email + "' ya existe");
                    continue;
                }

                correosEnLote.add(email);
                Rol rolAsignado = "administrador".equals(rolTexto) ? rolAdmin : rolCliente;

                Usuario nuevo = new Usuario(
                        nombre,
                        apellido,
                        telefono,
                        email,
                        passwordEncoder.encode(password),
                        rolAsignado
                );
                validos.add(nuevo);
            }
        }

        usuarioRepository.saveAll(validos);
        reporte.setGuardadas(validos.size());
        notificacionService.avisarCargaMasiva(reporte, "Usuarios");
        return reporte;
    }
}
