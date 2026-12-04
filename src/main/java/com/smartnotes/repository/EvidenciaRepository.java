package com.smartnotes.repository;

import com.smartnotes.domain.Evidencia;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EvidenciaRepository extends JpaRepository<Evidencia, Integer> {

    List<Evidencia> findByNotaIdNotaOrderByFechaCargaAsc(Integer idNota);

}