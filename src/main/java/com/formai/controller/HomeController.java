package com.formai.controller;

import com.formai.service.SuscripcionService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final SuscripcionService suscripcionService;

    public HomeController(SuscripcionService suscripcionService) {
        this.suscripcionService = suscripcionService;
    }

    @GetMapping("/")
    public String inicio(Model model, Authentication auth) {
        model.addAttribute("pageTitle", "FormAI - Soluciones de Creación de Patrones");
        model.addAttribute("extraCss", "home.css");
        model.addAttribute("isLogged", estaAutenticado(auth));
        return "home/index";
    }

    @GetMapping("/membresias")
    public String membresias(Model model, Authentication auth) {
        model.addAttribute("pageTitle", "Membresías - FormAI");
        model.addAttribute("extraCss", "pricing.css");
        model.addAttribute("isLogged", estaAutenticado(auth));
        model.addAttribute("planes", suscripcionService.obtenerPlanesDisponibles());
        return "home/membresias";
    }

    @GetMapping("/dashboard")
    public String redirigirDashboard(Authentication auth) {
        if (!estaAutenticado(auth)) {
            return "redirect:/login";
        }
        boolean esAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMINISTRADOR") || a.getAuthority().equals("ROLE_ADMIN"));
        return esAdmin ? "redirect:/admin" : "redirect:/cliente";
    }

    @GetMapping("/404")
    public String pagina404(Model model, Authentication auth) {
        model.addAttribute("pageTitle", "404 - Página no encontrada");
        model.addAttribute("extraCss", "error.css");
        model.addAttribute("isLogged", estaAutenticado(auth));
        return "error/404";
    }

    @GetMapping("/500")
    public String pagina500(Model model, Authentication auth) {
        model.addAttribute("pageTitle", "FormAI - 500 Internal Server Error");
        model.addAttribute("extraCss", "error.css");
        model.addAttribute("isLogged", estaAutenticado(auth));
        return "error/500";
    }

    private boolean estaAutenticado(Authentication auth) {
        return auth != null && auth.isAuthenticated()
                && !"anonymousUser".equals(auth.getPrincipal());
    }
}
