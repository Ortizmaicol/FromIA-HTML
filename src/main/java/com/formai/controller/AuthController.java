package com.formai.controller;

import com.formai.dto.RegistroRequest;
import com.formai.exception.CorreoDuplicadoException;
import com.formai.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/login")
    public String mostrarLogin(Model model, Authentication auth) {
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            return "redirect:/dashboard";
        }
        model.addAttribute("pageTitle", "FormAI - IniciarSesion/Registrarse");
        model.addAttribute("extraCss", "auth.css");
        model.addAttribute("isLogged", false);
        if (!model.containsAttribute("registroRequest")) {
            model.addAttribute("registroRequest", new RegistroRequest());
        }
        return "auth/login";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("registroRequest") RegistroRequest registroRequest,
                            BindingResult bindingResult,
                            RedirectAttributes flash) {
        if (bindingResult.hasErrors()) {
            String primerError = bindingResult.getFieldErrors().isEmpty()
                    ? "Por favor completa todos los campos requeridos."
                    : bindingResult.getFieldErrors().get(0).getDefaultMessage();
            flash.addFlashAttribute("error", primerError);
            flash.addFlashAttribute("mostrarRegistro", true);
            return "redirect:/login";
        }

        try {
            usuarioService.registrar(registroRequest);
            flash.addFlashAttribute("success", "¡Cuenta creada con éxito! Ahora puedes iniciar sesión.");
        } catch (CorreoDuplicadoException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
            flash.addFlashAttribute("mostrarRegistro", true);
        } catch (Exception ex) {
            flash.addFlashAttribute("error", "Hubo un error al registrar la cuenta.");
            flash.addFlashAttribute("mostrarRegistro", true);
        }
        return "redirect:/login";
    }
}
