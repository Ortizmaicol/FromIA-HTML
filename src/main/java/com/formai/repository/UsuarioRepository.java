package com.formai.repository;

import com.formai.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdUsuarioNot(String email, Long idUsuario);
    long countByEstadoUsrNot(String estadoUsr);
    long countByEstadoUsr(String estadoUsr);
    List<Usuario> findAllByOrderByIdUsuarioDesc();
    List<Usuario> findTop5ByOrderByIdUsuarioDesc();
}
