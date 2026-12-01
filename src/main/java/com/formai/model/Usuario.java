package com.formai.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long idUsuario;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_rol", nullable = false)
    private Rol rol;

    @Column(name = "nombre", nullable = false, length = 60)
    private String nombre;

    @Column(name = "apellido", nullable = false, length = 60)
    private String apellido;

    @Column(name = "telefono", length = 20)
    private String telefono;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @JsonIgnore
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "desc_usr", columnDefinition = "TEXT")
    private String descUsr;

    @Column(name = "email_verificado", nullable = false)
    private boolean emailVerificado;

    @Column(name = "estado_usr", nullable = false)
    private String estadoUsr = "activo";

    @Column(name = "creado_en", insertable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en")
    private LocalDateTime actualizadoEn;

    @Column(name = "ultimo_login")
    private LocalDateTime ultimoLogin;

    @Column(name = "sesion_invalida_desde")
    private LocalDateTime sesionInvalidaDesde;

    public Usuario() {
    }

    public Usuario(String nombre, String apellido, String telefono, String email, String passwordHash, Rol rol) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.telefono = telefono;
        this.email = email;
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.estadoUsr = "activo";
        this.emailVerificado = false;
        this.actualizadoEn = LocalDateTime.now();
    }

    public String getNombreCompleto() {
        return (nombre != null ? nombre : "") + " " + (apellido != null ? apellido : "");
    }

    public Long getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Long idUsuario) {
        this.idUsuario = idUsuario;
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getDescUsr() {
        return descUsr;
    }

    public void setDescUsr(String descUsr) {
        this.descUsr = descUsr;
    }

    public boolean isEmailVerificado() {
        return emailVerificado;
    }

    public void setEmailVerificado(boolean emailVerificado) {
        this.emailVerificado = emailVerificado;
    }

    public String getEstadoUsr() {
        return estadoUsr;
    }

    public void setEstadoUsr(String estadoUsr) {
        if (estadoUsr != null && (estadoUsr.equals("activo") || estadoUsr.equals("inactivo")
                || estadoUsr.equals("suspendido") || estadoUsr.equals("eliminado"))) {
            this.estadoUsr = estadoUsr;
        }
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(LocalDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }

    public LocalDateTime getActualizadoEn() {
        return actualizadoEn;
    }

    public void setActualizadoEn(LocalDateTime actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }

    public LocalDateTime getUltimoLogin() {
        return ultimoLogin;
    }

    public void setUltimoLogin(LocalDateTime ultimoLogin) {
        this.ultimoLogin = ultimoLogin;
    }

    public LocalDateTime getSesionInvalidaDesde() {
        return sesionInvalidaDesde;
    }

    public void setSesionInvalidaDesde(LocalDateTime sesionInvalidaDesde) {
        this.sesionInvalidaDesde = sesionInvalidaDesde;
    }
}
