package com.formai.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class UsuarioResumen {

    private Long idUsuario;
    private String nombre;
    private String apellido;
    private String email;
    private String estadoUsr;
    private String nombRol;
    private String estadoScrip;
    private LocalDate suscripcionVence;
    private String nombrePlan;
    private BigDecimal precioMensual;
    private int totalPagos;
    private BigDecimal totalPagado;
    private LocalDateTime ultimoPago;

    public UsuarioResumen() {
    }

    public String getInicial() {
        return (nombre != null && !nombre.isEmpty()) ? nombre.substring(0, 1).toUpperCase() : "U";
    }

    public Long getIdUsuario() { return idUsuario; }
    public void setIdUsuario(Long idUsuario) { this.idUsuario = idUsuario; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getEstadoUsr() { return estadoUsr; }
    public void setEstadoUsr(String estadoUsr) { this.estadoUsr = estadoUsr; }

    public String getNombRol() { return nombRol; }
    public void setNombRol(String nombRol) { this.nombRol = nombRol; }

    public String getEstadoScrip() { return estadoScrip; }
    public void setEstadoScrip(String estadoScrip) { this.estadoScrip = estadoScrip; }

    public LocalDate getSuscripcionVence() { return suscripcionVence; }
    public void setSuscripcionVence(LocalDate suscripcionVence) { this.suscripcionVence = suscripcionVence; }

    public String getNombrePlan() { return nombrePlan; }
    public void setNombrePlan(String nombrePlan) { this.nombrePlan = nombrePlan; }

    public BigDecimal getPrecioMensual() { return precioMensual; }
    public void setPrecioMensual(BigDecimal precioMensual) { this.precioMensual = precioMensual; }

    public int getTotalPagos() { return totalPagos; }
    public void setTotalPagos(int totalPagos) { this.totalPagos = totalPagos; }

    public BigDecimal getTotalPagado() { return totalPagado; }
    public void setTotalPagado(BigDecimal totalPagado) { this.totalPagado = totalPagado; }

    public LocalDateTime getUltimoPago() { return ultimoPago; }
    public void setUltimoPago(LocalDateTime ultimoPago) { this.ultimoPago = ultimoPago; }
}
