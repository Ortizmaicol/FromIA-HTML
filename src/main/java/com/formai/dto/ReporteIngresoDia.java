package com.formai.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ReporteIngresoDia {

    private LocalDate fecha;
    private int numPagos;
    private BigDecimal totalIngresos;
    private int porcentaje;

    public ReporteIngresoDia(LocalDate fecha, int numPagos, BigDecimal totalIngresos, int porcentaje) {
        this.fecha = fecha;
        this.numPagos = numPagos;
        this.totalIngresos = totalIngresos;
        this.porcentaje = porcentaje;
    }

    public LocalDate getFecha() { return fecha; }
    public int getNumPagos() { return numPagos; }
    public BigDecimal getTotalIngresos() { return totalIngresos; }
    public int getPorcentaje() { return porcentaje; }
    public void setPorcentaje(int porcentaje) { this.porcentaje = porcentaje; }
}
