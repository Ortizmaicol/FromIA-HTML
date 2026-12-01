package com.formai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class PatronRequest {

    @NotBlank(message = "El nombre del proyecto es obligatorio")
    @Size(max = 120, message = "El nombre no puede superar 120 caracteres")
    private String nombPatron;

    @Size(max = 2000, message = "La descripción no puede superar 2000 caracteres")
    private String descPatron;

    private String tipoPatron = "patronaje";

    private String estadoPatron = "activo";

    public PatronRequest() {
    }

    public String getNombPatron() { return nombPatron; }
    public void setNombPatron(String nombPatron) { this.nombPatron = nombPatron; }

    public String getDescPatron() { return descPatron; }
    public void setDescPatron(String descPatron) { this.descPatron = descPatron; }

    public String getTipoPatron() { return tipoPatron; }
    public void setTipoPatron(String tipoPatron) { this.tipoPatron = tipoPatron; }

    public String getEstadoPatron() { return estadoPatron; }
    public void setEstadoPatron(String estadoPatron) { this.estadoPatron = estadoPatron; }
}
