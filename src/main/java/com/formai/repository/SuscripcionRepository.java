package com.formai.repository;

import com.formai.model.Suscripcion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SuscripcionRepository extends JpaRepository<Suscripcion, Long> {
    Optional<Suscripcion> findFirstByUsuarioIdUsuarioOrderByFechaFinDescIdSuscripcionDesc(Long idUsuario);
    List<Suscripcion> findByUsuarioIdUsuario(Long idUsuario);
}
