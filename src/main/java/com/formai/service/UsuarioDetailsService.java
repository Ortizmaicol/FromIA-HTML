package com.formai.service;

import com.formai.model.Usuario;
import com.formai.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Usuario u = usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + email));

        boolean activo = "activo".equalsIgnoreCase(u.getEstadoUsr());
        String rolNombre = (u.getRol() != null && u.getRol().getNombRol() != null)
                ? u.getRol().getNombRol().trim().toUpperCase()
                : "CLIENTE";

        return User.withUsername(u.getEmail())
                .password(u.getPasswordHash())
                .roles(rolNombre)
                .disabled(!activo)
                .build();
    }
}
