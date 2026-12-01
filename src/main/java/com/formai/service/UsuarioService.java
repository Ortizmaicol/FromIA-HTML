package com.formai.service;

import com.formai.dto.PerfilRequest;
import com.formai.dto.RegistroRequest;
import com.formai.dto.UsuarioResumen;
import com.formai.exception.CorreoDuplicadoException;
import com.formai.exception.OperacionInvalidaException;
import com.formai.exception.RecursoNoEncontradoException;
import com.formai.model.Pago;
import com.formai.model.Rol;
import com.formai.model.Sesion;
import com.formai.model.Suscripcion;
import com.formai.model.Usuario;
import com.formai.repository.PagoRepository;
import com.formai.repository.RolRepository;
import com.formai.repository.SesionRepository;
import com.formai.repository.SuscripcionRepository;
import com.formai.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final SuscripcionRepository suscripcionRepository;
    private final PagoRepository pagoRepository;
    private final SesionRepository sesionRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificacionService notificacionService;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          RolRepository rolRepository,
                          SuscripcionRepository suscripcionRepository,
                          PagoRepository pagoRepository,
                          SesionRepository sesionRepository,
                          PasswordEncoder passwordEncoder,
                          NotificacionService notificacionService) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.suscripcionRepository = suscripcionRepository;
        this.pagoRepository = pagoRepository;
        this.sesionRepository = sesionRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificacionService = notificacionService;
    }

    public Usuario buscarPorEmail(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado: " + email));
    }

    public Usuario buscarPorId(Long idUsuario) {
        return usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un usuario con id " + idUsuario));
    }

    public Usuario registrar(RegistroRequest req) {
        String emailLimpio = req.getEmail().trim().toLowerCase();
        if (usuarioRepository.findByEmailIgnoreCase(emailLimpio).isPresent()) {
            throw new CorreoDuplicadoException(emailLimpio);
        }

        Rol rolCliente = rolRepository.findByNombRolIgnoreCase("cliente")
                .orElseGet(() -> rolRepository.findById(2)
                        .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el rol cliente en la base de datos")));

        Usuario nuevo = new Usuario(
                req.getNombre().trim(),
                req.getApellido().trim(),
                req.getTelefono().trim(),
                emailLimpio,
                passwordEncoder.encode(req.getPassword()),
                rolCliente
        );
        Usuario guardado = usuarioRepository.save(nuevo);
        notificacionService.avisarBienvenida(guardado);
        return guardado;
    }

    public Usuario actualizarContacto(Long idUsuario, PerfilRequest req) {
        Usuario usuario = buscarPorId(idUsuario);
        String nuevoEmail = req.getEmail().trim().toLowerCase();
        String nuevoTelefono = req.getTelefono() != null ? req.getTelefono().trim() : "";

        if (!nuevoTelefono.isEmpty() && !nuevoTelefono.matches("^[0-9]{7,15}$")) {
            throw new OperacionInvalidaException("El teléfono debe contener entre 7 y 15 dígitos numéricos.");
        }

        if (usuarioRepository.existsByEmailIgnoreCaseAndIdUsuarioNot(nuevoEmail, idUsuario)) {
            throw new CorreoDuplicadoException(nuevoEmail);
        }

        usuario.setEmail(nuevoEmail);
        usuario.setTelefono(nuevoTelefono);
        usuario.setActualizadoEn(LocalDateTime.now());
        return usuarioRepository.save(usuario);
    }

    public long contarTotal() {
        return usuarioRepository.countByEstadoUsrNot("eliminado");
    }

    public long contarPorEstado(String estado) {
        return usuarioRepository.countByEstadoUsr(estado);
    }

    public List<UsuarioResumen> obtenerRecientesResumen(int limite) {
        List<Usuario> recientes = usuarioRepository.findTop5ByOrderByIdUsuarioDesc();
        List<UsuarioResumen> resultado = new ArrayList<>();
        for (Usuario u : recientes) {
            if (resultado.size() >= limite) {
                break;
            }
            resultado.add(construirResumen(u, null, null, null));
        }
        return resultado;
    }

    public List<UsuarioResumen> obtenerTodosResumen(String busqueda, String filtroRol, String filtroEstado) {
        List<Usuario> todos = usuarioRepository.findAllByOrderByIdUsuarioDesc();
        String q = busqueda != null ? busqueda.trim().toLowerCase() : "";
        String rolBuscado = filtroRol != null ? filtroRol.trim().toLowerCase() : "";
        String estadoBuscado = filtroEstado != null ? filtroEstado.trim().toLowerCase() : "";

        List<UsuarioResumen> filtrados = new ArrayList<>();
        for (Usuario u : todos) {
            if (!q.isEmpty()) {
                boolean coincideNombre = u.getNombre() != null && u.getNombre().toLowerCase().contains(q);
                boolean coincideApellido = u.getApellido() != null && u.getApellido().toLowerCase().contains(q);
                boolean coincideEmail = u.getEmail() != null && u.getEmail().toLowerCase().contains(q);
                if (!coincideNombre && !coincideApellido && !coincideEmail) {
                    continue;
                }
            }
            String nombRol = u.getRol() != null && u.getRol().getNombRol() != null
                    ? u.getRol().getNombRol().toLowerCase() : "cliente";
            if (!rolBuscado.isEmpty() && !nombRol.equals(rolBuscado)) {
                continue;
            }
            String estadoActual = u.getEstadoUsr() != null ? u.getEstadoUsr().toLowerCase() : "";
            if (!estadoBuscado.isEmpty() && !estadoActual.equals(estadoBuscado)) {
                continue;
            }
            filtrados.add(construirResumen(u, null, null, null));
        }
        return filtrados;
    }

    public List<UsuarioResumen> obtenerReporteCompletoUsuarios() {
        List<Usuario> todos = usuarioRepository.findAllByOrderByIdUsuarioDesc();
        List<Pago> todosPagos = pagoRepository.findAll();

        Map<Long, Integer> conteoPagos = new HashMap<>();
        Map<Long, BigDecimal> sumaPagada = new HashMap<>();
        Map<Long, LocalDateTime> ultimoPagoMap = new HashMap<>();

        for (Pago p : todosPagos) {
            if (p.getUsuario() == null) continue;
            Long uid = p.getUsuario().getIdUsuario();
            conteoPagos.put(uid, conteoPagos.getOrDefault(uid, 0) + 1);
            if ("completado".equalsIgnoreCase(p.getEstado()) && p.getMonto() != null) {
                sumaPagada.put(uid, sumaPagada.getOrDefault(uid, BigDecimal.ZERO).add(p.getMonto()));
            }
            LocalDateTime actual = ultimoPagoMap.get(uid);
            if (p.getCreadoEn() != null && (actual == null || p.getCreadoEn().isAfter(actual))) {
                ultimoPagoMap.put(uid, p.getCreadoEn());
            }
        }

        List<UsuarioResumen> reporte = new ArrayList<>();
        for (Usuario u : todos) {
            Long uid = u.getIdUsuario();
            reporte.add(construirResumen(
                    u,
                    conteoPagos.getOrDefault(uid, 0),
                    sumaPagada.getOrDefault(uid, BigDecimal.ZERO),
                    ultimoPagoMap.get(uid)
            ));
        }
        return reporte;
    }

    public List<Sesion> obtenerSesionesActivas() {
        return sesionRepository.findByRevocadaFalseAndExpiraEnAfterOrderByCreadoEnDesc(LocalDateTime.now());
    }

    public void cambiarRol(Long idUsuario, Integer nuevoIdRol, Long idAdminActual) {
        if (idUsuario.equals(idAdminActual)) {
            throw new OperacionInvalidaException("No puedes cambiar el rol de tu propia cuenta de administrador en sesión.");
        }
        Usuario usuario = buscarPorId(idUsuario);
        Rol rol = rolRepository.findById(nuevoIdRol)
                .orElseThrow(() -> new RecursoNoEncontradoException("Rol no encontrado con id " + nuevoIdRol));
        usuario.setRol(rol);
        usuario.setActualizadoEn(LocalDateTime.now());
        usuarioRepository.save(usuario);
    }

    @Transactional
    public void cambiarEstado(Long idUsuario, String nuevoEstado, Long idAdminActual) {
        if (idUsuario.equals(idAdminActual)) {
            throw new OperacionInvalidaException("No puedes modificar el estado de tu propia cuenta.");
        }
        if ("eliminado".equalsIgnoreCase(nuevoEstado)) {
            darDeBaja(idUsuario, idAdminActual);
            return;
        }
        Usuario usuario = buscarPorId(idUsuario);
        usuario.setEstadoUsr(nuevoEstado.toLowerCase());
        usuario.setActualizadoEn(LocalDateTime.now());
        usuarioRepository.save(usuario);
    }

    @Transactional
    public void darDeBaja(Long idUsuario, Long idAdminActual) {
        if (idUsuario.equals(idAdminActual)) {
            throw new OperacionInvalidaException("No puedes darte de baja a ti mismo.");
        }
        Usuario usuario = buscarPorId(idUsuario);
        LocalDateTime ahora = LocalDateTime.now();

        usuario.setEstadoUsr("eliminado");
        usuario.setSesionInvalidaDesde(ahora);
        usuario.setActualizadoEn(ahora);
        usuarioRepository.save(usuario);

        List<Sesion> sesiones = sesionRepository.findByUsuarioIdUsuario(idUsuario);
        for (Sesion s : sesiones) {
            s.setRevocada(true);
        }
        sesionRepository.saveAll(sesiones);

        List<Suscripcion> suscripciones = suscripcionRepository.findByUsuarioIdUsuario(idUsuario);
        for (Suscripcion sub : suscripciones) {
            if ("activa".equalsIgnoreCase(sub.getEstadoScrip())) {
                sub.setEstadoScrip("cancelada");
                sub.setAutoRenovar(false);
                sub.setActualizadoEn(ahora);
            }
        }
        suscripcionRepository.saveAll(suscripciones);
    }

    private UsuarioResumen construirResumen(Usuario u, Integer totalPagos, BigDecimal totalPagado, LocalDateTime ultimoPago) {
        UsuarioResumen dto = new UsuarioResumen();
        dto.setIdUsuario(u.getIdUsuario());
        dto.setNombre(u.getNombre());
        dto.setApellido(u.getApellido());
        dto.setEmail(u.getEmail());
        dto.setEstadoUsr(u.getEstadoUsr());
        dto.setNombRol(u.getRol() != null ? u.getRol().getNombRol() : "cliente");

        Optional<Suscripcion> subOpt = suscripcionRepository
                .findFirstByUsuarioIdUsuarioOrderByFechaFinDescIdSuscripcionDesc(u.getIdUsuario());
        if (subOpt.isPresent()) {
            Suscripcion sub = subOpt.get();
            if ("activa".equalsIgnoreCase(sub.getEstadoScrip())) {
                dto.setEstadoScrip(sub.getEstadoScrip());
                dto.setSuscripcionVence(sub.getFechaFin());
                if (sub.getPlan() != null) {
                    dto.setNombrePlan(sub.getPlan().getNombrePlan());
                    dto.setPrecioMensual(sub.getPlan().getPrecioMensual());
                }
            }
        }

        dto.setTotalPagos(totalPagos != null ? totalPagos : 0);
        dto.setTotalPagado(totalPagado != null ? totalPagado : BigDecimal.ZERO);
        dto.setUltimoPago(ultimoPago);
        return dto;
    }
}
