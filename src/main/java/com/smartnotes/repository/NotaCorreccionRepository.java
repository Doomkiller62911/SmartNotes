package com.smartnotes.repository;

import com.smartnotes.domain.EstadoNota;
import com.smartnotes.domain.NotaCorreccion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;

@Repository
public interface NotaCorreccionRepository extends JpaRepository<NotaCorreccion, Integer> {

    List<NotaCorreccion> findAllByOrderByFechaCreacionDesc();

    List<NotaCorreccion> findByEstadoOrderByFechaCreacionAsc(EstadoNota estado);
    
    List<NotaCorreccion> findByFechaCreacionGreaterThanEqualAndFechaCreacionLessThan(
        LocalDateTime desde, LocalDateTime hasta);
}