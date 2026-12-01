package com.formai.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "patron")
public class Patron {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_patron")
    private Long idPatron;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(name = "nomb_patron", nullable = false, length = 120)
    private String nombPatron;

    @Column(name = "desc_patron", columnDefinition = "TEXT")
    private String descPatron;

    @Column(name = "tipo_patron", nullable = false)
    private String tipoPatron = "patronaje";

    @Column(name = "estado_patron", nullable = false)
    private String estadoPatron = "activo";

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    @Column(name = "ubicacion", nullable = false, length = 255)
    private String ubicacion = "";

    @Column(name = "archivo_json", nullable = false, columnDefinition = "LONGTEXT")
    private String archivoJson = "{}";

    public Patron() {
    }

    public Long getIdPatron() {
        return idPatron;
    }

    public void setIdPatron(Long idPatron) {
        this.idPatron = idPatron;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public String getNombPatron() {
        return nombPatron;
    }

    public void setNombPatron(String nombPatron) {
        this.nombPatron = nombPatron;
    }

    public String getDescPatron() {
        return descPatron;
    }

    public void setDescPatron(String descPatron) {
        this.descPatron = descPatron;
    }

    public String getTipoPatron() {
        return tipoPatron;
    }

    public void setTipoPatron(String tipoPatron) {
        if (tipoPatron != null && (tipoPatron.equals("patronaje") || tipoPatron.equals("diseño")
                || tipoPatron.equals("3d") || tipoPatron.equals("mixto"))) {
            this.tipoPatron = tipoPatron;
        } else {
            this.tipoPatron = "patronaje";
        }
    }

    public String getEstadoPatron() {
        return estadoPatron;
    }

    public void setEstadoPatron(String estadoPatron) {
        if (estadoPatron != null && (estadoPatron.equals("activo")
                || estadoPatron.equals("archivado") || estadoPatron.equals("eliminado"))) {
            this.estadoPatron = estadoPatron;
        }
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(String ubicacion) {
        this.ubicacion = ubicacion != null ? ubicacion : "";
    }

    public String getArchivoJson() {
        return archivoJson;
    }

    public void setArchivoJson(String archivoJson) {
        this.archivoJson = (archivoJson != null && !archivoJson.isBlank()) ? archivoJson : "{}";
    }
}
