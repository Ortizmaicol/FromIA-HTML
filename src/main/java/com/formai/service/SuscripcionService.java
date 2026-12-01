package com.formai.service;

import com.formai.dto.ResumenSuscripcion;
import com.formai.exception.RecursoNoEncontradoException;
import com.formai.model.Pago;
import com.formai.model.Plan;
import com.formai.model.Suscripcion;
import com.formai.model.Usuario;
import com.formai.repository.PagoRepository;
import com.formai.repository.PlanRepository;
import com.formai.repository.SuscripcionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

@Service
public class SuscripcionService {

    private final SuscripcionRepository suscripcionRepository;
    private final PlanRepository planRepository;
    private final PagoRepository pagoRepository;
    private final NotificacionService notificacionService;

    public SuscripcionService(SuscripcionRepository suscripcionRepository,
                              PlanRepository planRepository,
                              PagoRepository pagoRepository,
                              NotificacionService notificacionService) {
        this.suscripcionRepository = suscripcionRepository;
        this.planRepository = planRepository;
        this.pagoRepository = pagoRepository;
        this.notificacionService = notificacionService;
    }

    public List<Plan> obtenerPlanesDisponibles() {
        return planRepository.findByEstadoPlanTrueOrderByPrecioMensualAsc();
    }

    public Plan obtenerPlanPorId(Integer idPlan) {
        return planRepository.findByIdPlanAndEstadoPlanTrue(idPlan)
                .orElseThrow(() -> new RecursoNoEncontradoException("El plan seleccionado no existe o no se encuentra disponible."));
    }

    public ResumenSuscripcion obtenerResumenPorUsuario(Long idUsuario) {
        Optional<Suscripcion> subOpt = suscripcionRepository
                .findFirstByUsuarioIdUsuarioOrderByFechaFinDescIdSuscripcionDesc(idUsuario);

        if (subOpt.isEmpty()) {
            return null;
        }

        Suscripcion sub = subOpt.get();
        LocalDate hoy = LocalDate.now();
        LocalDate fechaFin = sub.getFechaFin();

        String estadoReal;
        long diasRestantes;
        long diasVencido;

        if ("cancelada".equalsIgnoreCase(sub.getEstadoScrip())) {
            estadoReal = "cancelada";
            diasRestantes = Math.max(0, ChronoUnit.DAYS.between(hoy, fechaFin));
            diasVencido = fechaFin.isBefore(hoy) ? ChronoUnit.DAYS.between(fechaFin, hoy) : 0;
        } else if (fechaFin.isBefore(hoy) || "vencida".equalsIgnoreCase(sub.getEstadoScrip())) {
            estadoReal = "vencida";
            diasRestantes = 0;
            diasVencido = Math.max(0, ChronoUnit.DAYS.between(fechaFin, hoy));

            if ("activa".equalsIgnoreCase(sub.getEstadoScrip())) {
                sub.setEstadoScrip("vencida");
                sub.setActualizadoEn(LocalDateTime.now());
                suscripcionRepository.save(sub);
            }
        } else {
            estadoReal = "activa";
            diasRestantes = Math.max(0, ChronoUnit.DAYS.between(hoy, fechaFin));
            diasVencido = 0;
        }

        return new ResumenSuscripcion(sub, estadoReal, diasRestantes, diasVencido);
    }

    @Transactional
    public Pago adquirirOMejorarPlan(Usuario usuario, Integer idPlan, String ciclo, String metodo) {
        Plan plan = obtenerPlanPorId(idPlan);
        String cicloValido = "anual".equalsIgnoreCase(ciclo) ? "anual" : "mensual";
        String metodoValido = validarMetodo(metodo);

        BigDecimal monto = "anual".equals(cicloValido) ? plan.getPrecioAnual() : plan.getPrecioMensual();

        LocalDate hoy = LocalDate.now();
        LocalDate fechaFin = "anual".equals(cicloValido) ? hoy.plusYears(1) : hoy.plusMonths(1);

        Optional<Suscripcion> subOpt = suscripcionRepository
                .findFirstByUsuarioIdUsuarioOrderByFechaFinDescIdSuscripcionDesc(usuario.getIdUsuario());

        Suscripcion suscripcion;
        if (subOpt.isPresent()) {
            suscripcion = subOpt.get();
            if ("activa".equalsIgnoreCase(suscripcion.getEstadoScrip())
                    && suscripcion.getFechaFin() != null
                    && suscripcion.getFechaFin().isAfter(hoy)) {
                fechaFin = "anual".equals(cicloValido)
                        ? suscripcion.getFechaFin().plusYears(1)
                        : suscripcion.getFechaFin().plusMonths(1);
            }
        } else {
            suscripcion = new Suscripcion();
            suscripcion.setUsuario(usuario);
        }

        suscripcion.setPlan(plan);
        suscripcion.setCiclo(cicloValido);
        suscripcion.setEstadoScrip("activa");
        suscripcion.setFechaInicio(hoy);
        suscripcion.setFechaFin(fechaFin);
        suscripcion.setAutoRenovar(true);
        suscripcion.setActualizadoEn(LocalDateTime.now());
        suscripcion = suscripcionRepository.save(suscripcion);

        int aleatorio = 1000 + new Random().nextInt(9000);
        String nroTransaccion = "TXN-FA-" + hoy.format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + aleatorio;

        Pago pago = new Pago();
        pago.setUsuario(usuario);
        pago.setSuscripcion(suscripcion);
        pago.setMonto(monto);
        pago.setMoneda("USD");
        pago.setMetodo(metodoValido);
        pago.setNroTransaccion(nroTransaccion);
        pago.setEstado("completado");
        pago.setCreadoEn(LocalDateTime.now());
        pago.setIdempotencyKey("IDEMP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24));
        pago = pagoRepository.save(pago);

        notificacionService.avisarPagoCompletado(usuario, plan, pago);
        return pago;
    }

    private String validarMetodo(String metodo) {
        if (metodo == null) {
            return "tarjeta";
        }
        String m = metodo.trim().toLowerCase();
        if (m.equals("tarjeta") || m.equals("paypal") || m.equals("transferencia") || m.equals("otro")) {
            return m;
        }
        return "tarjeta";
    }
}
