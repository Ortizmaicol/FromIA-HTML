package com.formai.config;

import com.formai.model.Sesion;
import com.formai.repository.SesionRepository;
import com.formai.repository.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.time.LocalDateTime;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final UsuarioRepository usuarioRepository;
    private final SesionRepository sesionRepository;

    public SecurityConfig(UsuarioRepository usuarioRepository, SesionRepository sesionRepository) {
        this.usuarioRepository = usuarioRepository;
        this.sesionRepository = sesionRepository;
    }

    /**
     * Cadena 1: API REST (/api/**) con HTTP Basic y sin CSRF (Sesión 7 y Gestión_Tareas).
     */
    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/api/**")
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/admin/**").hasRole("ADMINISTRADOR")
                .anyRequest().authenticated()
            )
            .httpBasic(Customizer.withDefaults());

        return http.build();
    }

    /**
     * Cadena 2: Aplicación Web con Thymeleaf, sesión por cookie, formLogin y CSRF activo (Gestión_Tareas).
     */
    @Bean
    @Order(2)
    public SecurityFilterChain webFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/", "/membresias", "/login", "/registro",
                    "/404", "/500", "/error",
                    "/css/**", "/img/**", "/js/**", "/uploads/**"
                ).permitAll()
                .requestMatchers("/admin/**").hasRole("ADMINISTRADOR")
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler((request, response, authentication) -> {
                    usuarioRepository.findByEmailIgnoreCase(authentication.getName()).ifPresent(u -> {
                        LocalDateTime ahora = LocalDateTime.now();
                        u.setUltimoLogin(ahora);
                        usuarioRepository.save(u);

                        Sesion sesion = new Sesion();
                        sesion.setUsuario(u);
                        sesion.setCreadoEn(ahora);
                        sesion.setExpiraEn(ahora.plusDays(1));
                        sesion.setRevocada(false);
                        sesionRepository.save(sesion);
                    });
                    response.sendRedirect("/dashboard");
                })
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .addLogoutHandler((request, response, authentication) -> {
                    if (authentication != null) {
                        usuarioRepository.findByEmailIgnoreCase(authentication.getName()).ifPresent(u -> {
                            List<Sesion> sesiones = sesionRepository.findByUsuarioIdUsuario(u.getIdUsuario());
                            for (Sesion s : sesiones) {
                                s.setRevocada(true);
                            }
                            sesionRepository.saveAll(sesiones);
                        });
                    }
                })
                .logoutSuccessUrl("/login?logout=true")
                .permitAll()
            );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
