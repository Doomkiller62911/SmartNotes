package com.smartnotes.repository;

import com.smartnotes.domain.PlantillaVersion;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PlantillaVersionRepository extends JpaRepository<PlantillaVersion, Integer> {
    
    List<PlantillaVersion> findByPlantillaIdPlantillaOrderByNumeroVersionDesc(Integer idPlantilla);

    Optional<PlantillaVersion> findByPlantillaIdPlantillaAndNumeroVersion(
            Integer idPlantilla, Integer numeroVersion);

    Optional<PlantillaVersion> findTopByPlantillaIdPlantillaOrderByNumeroVersionDesc(
            Integer idPlantilla);
    
}
