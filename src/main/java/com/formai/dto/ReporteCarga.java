package com.formai.dto;

import java.util.ArrayList;
import java.util.List;

public class ReporteCarga {

    private int guardadas;
    private List<String> errores = new ArrayList<>();

    public ReporteCarga() {
    }

    public int getGuardadas() {
        return guardadas;
    }

    public void setGuardadas(int guardadas) {
        this.guardadas = guardadas;
    }

    public List<String> getErrores() {
        return errores;
    }

    public void setErrores(List<String> errores) {
        this.errores = errores;
    }
}
