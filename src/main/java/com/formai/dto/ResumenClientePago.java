package com.formai.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ResumenClientePago {

    private Long idUsuario;
    private String nombre;
    private String apellido;
    private int totalPagos;
    private BigDecimal totalPagado;
    private LocalDateTime ultimoPago;

    public ResumenClientePago(Long idUsuario, String nombre, String apellido,
                              int totalPagos, BigDecimal totalPagado, LocalDateTime ultimoPago) {
        this.idUsuario = idUsuario;
        this.nombre = nombre;
        this.apellido = apellido;
        this.totalPagos = totalPagos;
        this.totalPagado = totalPagado;
        this.ultimoPago = ultimoPago;
    }

    public Long getIdUsuario() { return idUsuario; }
    public String getNombre() { return nombre; }
    public String getApellido() { return apellido; }
    public int getTotalPagos() { return totalPagos; }
    public BigDecimal getTotalPagado() { return totalPagado; }
    public LocalDateTime getUltimoPago() { return ultimoPago; }
}
