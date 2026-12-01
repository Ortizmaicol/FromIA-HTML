package com.formai.service;

import com.formai.dto.ReporteIngresoDia;
import com.formai.dto.ResumenClientePago;
import com.formai.model.Pago;
import com.formai.model.Usuario;
import com.formai.repository.PagoRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class PagoService {

    private final PagoRepository pagoRepository;

    public PagoService(PagoRepository pagoRepository) {
        this.pagoRepository = pagoRepository;
    }

    public BigDecimal obtenerTotalIngresos() {
        List<Pago> completados = pagoRepository.findByEstado("completado");
        BigDecimal total = BigDecimal.ZERO;
        for (Pago p : completados) {
            if (p.getMonto() != null) {
                total = total.add(p.getMonto());
            }
        }
        return total;
    }

    public long contarTotalPagos() {
        return pagoRepository.count();
    }

    public BigDecimal obtenerMontoPromedio() {
        List<Pago> completados = pagoRepository.findByEstado("completado");
        if (completados.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (Pago p : completados) {
            if (p.getMonto() != null) {
                total = total.add(p.getMonto());
            }
        }
        return total.divide(BigDecimal.valueOf(completados.size()), 2, RoundingMode.HALF_UP);
    }

    public List<Pago> obtenerPorUsuario(Long idUsuario) {
        return pagoRepository.findByUsuarioIdUsuarioOrderByCreadoEnDesc(idUsuario);
    }

    public List<Pago> obtenerTodos(int limite) {
        List<Pago> todos = pagoRepository.findAllByOrderByCreadoEnDescIdPagoDesc();
        if (todos.size() <= limite) {
            return todos;
        }
        return todos.subList(0, limite);
    }

    public List<Pago> obtenerPorRangoFechas(LocalDate fechaInicio, LocalDate fechaFin) {
        LocalDateTime inicio = fechaInicio.atStartOfDay();
        LocalDateTime fin = fechaFin.plusDays(1).atStartOfDay();
        return pagoRepository.findByCreadoEnGreaterThanEqualAndCreadoEnLessThanOrderByCreadoEnDescIdPagoDesc(inicio, fin);
    }

    public List<ResumenClientePago> obtenerResumenPorUsuarios() {
        List<Pago> todos = pagoRepository.findAll();
        Map<Long, Usuario> usuariosMap = new HashMap<>();
        Map<Long, Integer> conteo = new HashMap<>();
        Map<Long, BigDecimal> totalPagado = new HashMap<>();
        Map<Long, LocalDateTime> ultimoPago = new HashMap<>();

        for (Pago p : todos) {
            Usuario u = p.getUsuario();
            if (u == null) continue;
            Long uid = u.getIdUsuario();
            usuariosMap.put(uid, u);
            conteo.put(uid, conteo.getOrDefault(uid, 0) + 1);
            if ("completado".equalsIgnoreCase(p.getEstado()) && p.getMonto() != null) {
                totalPagado.put(uid, totalPagado.getOrDefault(uid, BigDecimal.ZERO).add(p.getMonto()));
            }
            LocalDateTime prev = ultimoPago.get(uid);
            if (p.getCreadoEn() != null && (prev == null || p.getCreadoEn().isAfter(prev))) {
                ultimoPago.put(uid, p.getCreadoEn());
            }
        }

        List<ResumenClientePago> resultado = new ArrayList<>();
        for (Long uid : usuariosMap.keySet()) {
            Usuario u = usuariosMap.get(uid);
            resultado.add(new ResumenClientePago(
                    uid,
                    u.getNombre(),
                    u.getApellido(),
                    conteo.getOrDefault(uid, 0),
                    totalPagado.getOrDefault(uid, BigDecimal.ZERO),
                    ultimoPago.get(uid)
            ));
        }

        resultado.sort(Comparator.comparing(ResumenClientePago::getTotalPagado).reversed());
        return resultado;
    }

    public List<ReporteIngresoDia> obtenerReporteIngresosDiario(LocalDate fechaInicio, LocalDate fechaFin) {
        List<Pago> transacciones = obtenerPorRangoFechas(fechaInicio, fechaFin);
        Map<LocalDate, Integer> numPagosDia = new TreeMap<>();
        Map<LocalDate, BigDecimal> montoDia = new TreeMap<>();

        for (Pago p : transacciones) {
            if (!"completado".equalsIgnoreCase(p.getEstado()) || p.getCreadoEn() == null) {
                continue;
            }
            LocalDate dia = p.getCreadoEn().toLocalDate();
            numPagosDia.put(dia, numPagosDia.getOrDefault(dia, 0) + 1);
            montoDia.put(dia, montoDia.getOrDefault(dia, BigDecimal.ZERO).add(p.getMonto()));
        }

        BigDecimal maxIngreso = BigDecimal.ZERO;
        for (BigDecimal monto : montoDia.values()) {
            if (monto.compareTo(maxIngreso) > 0) {
                maxIngreso = monto;
            }
        }

        List<ReporteIngresoDia> reporte = new ArrayList<>();
        for (LocalDate dia : montoDia.keySet()) {
            BigDecimal total = montoDia.get(dia);
            int porcentaje = 0;
            if (maxIngreso.compareTo(BigDecimal.ZERO) > 0) {
                porcentaje = total.multiply(BigDecimal.valueOf(100))
                        .divide(maxIngreso, 0, RoundingMode.HALF_UP)
                        .intValue();
            }
            reporte.add(new ReporteIngresoDia(dia, numPagosDia.get(dia), total, porcentaje));
        }

        reporte.sort(Comparator.comparing(ReporteIngresoDia::getFecha).reversed());
        return reporte;
    }
}
