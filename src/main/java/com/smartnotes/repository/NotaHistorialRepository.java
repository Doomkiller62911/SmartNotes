package com.smartnotes.repository;

import com.smartnotes.domain.NotaHistorial;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotaHistorialRepository extends JpaRepository<NotaHistorial, Integer> {

    List<NotaHistorial> findByNota_IdNotaOrderByFechaHoraAscIdHistorialAsc(Integer idNota);
}
