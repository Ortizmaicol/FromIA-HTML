package com.formai.controller.api;

import com.formai.dto.ReporteCarga;
import com.formai.dto.UsuarioResumen;
import com.formai.service.CargaMasivaService;
import com.formai.service.UsuarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * API REST Administrativa (Sesiones 7 y 8: protegida para rol ADMINISTRADOR).
 */
@RestController
@RequestMapping("/api/admin/usuarios")
public class AdminApiController {

    private final UsuarioService usuarioService;
    private final CargaMasivaService cargaMasivaService;

    public AdminApiController(UsuarioService usuarioService, CargaMasivaService cargaMasivaService) {
        this.usuarioService = usuarioService;
        this.cargaMasivaService = cargaMasivaService;
    }

    @GetMapping
    public List<UsuarioResumen> listar(@RequestParam(value = "q", defaultValue = "") String busqueda,
                                       @RequestParam(value = "rol", defaultValue = "") String rol,
                                       @RequestParam(value = "estado", defaultValue = "") String estado) {
        return usuarioService.obtenerTodosResumen(busqueda, rol, estado);
    }

    @PostMapping("/carga")
    public ResponseEntity<ReporteCarga> cargarCsv(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        if (archivo.isEmpty()) {
            throw new IllegalArgumentException("El archivo está vacío");
        }
        return ResponseEntity.ok(cargaMasivaService.cargarUsuariosCsv(archivo));
    }
}
