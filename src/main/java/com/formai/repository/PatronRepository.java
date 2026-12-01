package com.formai.repository;

import com.formai.model.Patron;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PatronRepository extends JpaRepository<Patron, Long> {
    List<Patron> findByUsuarioIdUsuarioAndEstadoPatronNotOrderByFechaCreacionDesc(Long idUsuario, String estadoExcluido);
    Optional<Patron> findByIdPatronAndUsuarioIdUsuarioAndEstadoPatronNot(Long idPatron, Long idUsuario, String estadoExcluido);
    long countByUsuarioIdUsuarioAndEstadoPatron(Long idUsuario, String estadoPatron);
    long countByEstadoPatronNot(String estadoExcluido);
    List<Patron> findByEstadoPatronNotOrderByFechaCreacionDesc(String estadoExcluido);
    List<Patron> findByEstadoPatronNotAndFechaCreacionGreaterThanEqualAndFechaCreacionLessThanOrderByFechaCreacionDesc(
            String estadoExcluido, LocalDateTime inicio, LocalDateTime fin);
}
