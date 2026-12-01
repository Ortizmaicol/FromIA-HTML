package com.formai.controller.api;

import com.formai.dto.PatronRequest;
import com.formai.dto.ReporteCarga;
import com.formai.model.Patron;
import com.formai.model.Usuario;
import com.formai.service.CargaMasivaService;
import com.formai.service.PatronService;
import com.formai.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * API REST de Patrones (Sesiones 4, 5, 6, 7 y 8: CRUD + Validaciones + Carga Masiva CSV).
 */
@RestController
@RequestMapping("/api/patrones")
public class PatronApiController {

    private final PatronService patronService;
    private final UsuarioService usuarioService;
    private final CargaMasivaService cargaMasivaService;

    public PatronApiController(PatronService patronService,
                               UsuarioService usuarioService,
                               CargaMasivaService cargaMasivaService) {
        this.patronService = patronService;
        this.usuarioService = usuarioService;
        this.cargaMasivaService = cargaMasivaService;
    }

    @GetMapping
    public List<Patron> listar(Authentication auth) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
        return patronService.obtenerPorUsuario(usuario.getIdUsuario());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Patron> obtener(@PathVariable Long id, Authentication auth) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
        return ResponseEntity.ok(patronService.buscarPorIdYUsuario(id, usuario.getIdUsuario()));
    }

    @PostMapping
    public ResponseEntity<Patron> crear(@Valid @RequestBody PatronRequest request,
                                        Authentication auth) throws IOException {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
        Patron creado = patronService.crear(usuario, request, null);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Patron> actualizar(@PathVariable Long id,
                                             @Valid @RequestBody PatronRequest request,
                                             Authentication auth) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
        return ResponseEntity.ok(patronService.actualizar(id, usuario.getIdUsuario(), request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, Authentication auth) {
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
        patronService.eliminar(id, usuario.getIdUsuario());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/carga")
    public ResponseEntity<ReporteCarga> cargarCsv(@RequestParam("archivo") MultipartFile archivo,
                                                  Authentication auth) throws IOException {
        if (archivo.isEmpty()) {
            throw new IllegalArgumentException("El archivo está vacío");
        }
        Usuario usuario = usuarioService.buscarPorEmail(auth.getName());
        return ResponseEntity.ok(cargaMasivaService.cargarPatronesCsv(archivo, usuario));
    }
}
