package com.formai.dto;

import com.formai.model.Suscripcion;
import java.math.BigDecimal;
import java.time.LocalDate;

public class ResumenSuscripcion {

    private Suscripcion suscripcion;
    private String estadoReal;
    private long diasRestantes;
    private long diasVencido;

    public ResumenSuscripcion(Suscripcion suscripcion, String estadoReal, long diasRestantes, long diasVencido) {
        this.suscripcion = suscripcion;
        this.estadoReal = estadoReal;
        this.diasRestantes = diasRestantes;
        this.diasVencido = diasVencido;
    }

    public Suscripcion getSuscripcion() { return suscripcion; }
    public String getEstadoReal() { return estadoReal; }
    public long getDiasRestantes() { return diasRestantes; }
    public long getDiasVencido() { return diasVencido; }

    public Integer getIdPlan() {
        return suscripcion != null && suscripcion.getPlan() != null ? suscripcion.getPlan().getIdPlan() : null;
    }

    public String getNombrePlan() {
        return suscripcion != null && suscripcion.getPlan() != null ? suscripcion.getPlan().getNombrePlan() : "Gratuito";
    }

    public String getCiclo() {
        return suscripcion != null ? suscripcion.getCiclo() : "mensual";
    }

    public BigDecimal getPrecioMensual() {
        return suscripcion != null && suscripcion.getPlan() != null ? suscripcion.getPlan().getPrecioMensual() : BigDecimal.ZERO;
    }

    public BigDecimal getPrecioAnual() {
        return suscripcion != null && suscripcion.getPlan() != null ? suscripcion.getPlan().getPrecioAnual() : BigDecimal.ZERO;
    }

    public BigDecimal getPrecioActual() {
        return "anual".equals(getCiclo()) ? getPrecioAnual() : getPrecioMensual();
    }

    public LocalDate getFechaInicio() {
        return suscripcion != null ? suscripcion.getFechaInicio() : null;
    }

    public LocalDate getFechaFin() {
        return suscripcion != null ? suscripcion.getFechaFin() : null;
    }
}
