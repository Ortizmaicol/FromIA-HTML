package com.formai.repository;

import com.formai.model.Pago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PagoRepository extends JpaRepository<Pago, Long> {
    List<Pago> findByUsuarioIdUsuarioOrderByCreadoEnDesc(Long idUsuario);
    List<Pago> findAllByOrderByCreadoEnDescIdPagoDesc();
    List<Pago> findByEstado(String estado);
    List<Pago> findByCreadoEnGreaterThanEqualAndCreadoEnLessThanOrderByCreadoEnDescIdPagoDesc(
            LocalDateTime inicio, LocalDateTime fin);
}
