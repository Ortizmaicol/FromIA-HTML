package com.formai.repository;

import com.formai.model.Sesion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SesionRepository extends JpaRepository<Sesion, Long> {
    List<Sesion> findByUsuarioIdUsuario(Long idUsuario);
    List<Sesion> findByRevocadaFalseAndExpiraEnAfterOrderByCreadoEnDesc(LocalDateTime ahora);
}
