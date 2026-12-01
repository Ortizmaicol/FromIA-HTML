package com.formai.service;

import com.formai.dto.ReporteCarga;
import com.formai.model.Pago;
import com.formai.model.Patron;
import com.formai.model.Plan;
import com.formai.model.Usuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class NotificacionService {

    private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);

    private final JavaMailSender mailSender;

    @Value("${app.correo.remitente:noreply@formai.com}")
    private String remitente;

    @Value("${app.correo.admin:admin@formai.com}")
    private String correoAdmin;

    public NotificacionService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Async
    public void avisarBienvenida(Usuario usuario) {
        enviarCorreo(
            usuario.getEmail(),
            "Bienvenido a FormAI",
            "Hola " + usuario.getNombreCompleto() + ",\n\n"
                + "Tu cuenta en FormAI ha sido creada exitosamente.\n"
                + "Ya puedes iniciar sesión y gestionar tus proyectos de patronaje digital.\n\n"
                + "Equipo FormAI"
        );
    }

    @Async
    public void avisarPagoCompletado(Usuario usuario, Plan plan, Pago pago) {
        enviarCorreo(
            usuario.getEmail(),
            "Confirmación de pago - Plan " + plan.getNombrePlan(),
            "Hola " + usuario.getNombreCompleto() + ",\n\n"
                + "Hemos registrado tu pago de $" + pago.getMonto() + " " + pago.getMoneda()
                + " mediante " + pago.getMetodo() + ".\n"
                + "Plan activado: " + plan.getNombrePlan() + "\n"
                + "N° de transacción: " + pago.getNroTransaccion() + "\n\n"
                + "Gracias por confiar en FormAI."
        );
    }

    @Async
    public void avisarPatronCreado(Usuario usuario, Patron patron) {
        enviarCorreo(
            usuario.getEmail(),
            "Nuevo proyecto creado: " + patron.getNombPatron(),
            "Hola " + usuario.getNombreCompleto() + ",\n\n"
                + "Se ha registrado el proyecto '" + patron.getNombPatron() + "' "
                + "(tipo: " + patron.getTipoPatron() + ") con ID #" + patron.getIdPatron() + ".\n\n"
                + "Equipo FormAI"
        );
    }

    @Async
    public void avisarCargaMasiva(ReporteCarga reporte, String tipoCarga) {
        enviarCorreo(
            correoAdmin,
            "Carga masiva finalizada (" + tipoCarga + ") - FormAI",
            "Proceso de carga masiva CSV completado.\n"
                + "Tipo: " + tipoCarga + "\n"
                + "Registros guardados: " + reporte.getGuardadas() + "\n"
                + "Filas con error: " + reporte.getErrores().size()
        );
    }

    private void enviarCorreo(String destinatario, String asunto, String cuerpo) {
        try {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(remitente);
            mensaje.setTo(destinatario);
            mensaje.setSubject(asunto);
            mensaje.setText(cuerpo);
            mailSender.send(mensaje);
            log.info("Correo enviado a {}: {}", destinatario, asunto);
        } catch (Exception ex) {
            log.warn("No se pudo enviar el correo a {} ({}). Verifica si el servidor SMTP/MailHog está activo: {}",
                    destinatario, asunto, ex.getMessage());
        }
    }
}
