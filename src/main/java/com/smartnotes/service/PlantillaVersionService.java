package com.smartnotes.service;

import com.smartnotes.domain.Plantilla;
import com.smartnotes.domain.PlantillaVariable;
import com.smartnotes.domain.PlantillaVersion;
import com.smartnotes.domain.Rol;
import com.smartnotes.domain.Usuario;
import com.smartnotes.domain.Variable;
import com.smartnotes.dto.CambioVersion;
import com.smartnotes.repository.PlantillaVersionRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PlantillaVersionService {

    private final PlantillaVersionRepository versionRepository;

    public PlantillaVersionService(PlantillaVersionRepository versionRepository) {
        this.versionRepository = versionRepository;
    }

    public List<PlantillaVersion> listar(Integer idPlantilla) {
        return versionRepository
                .findByPlantillaIdPlantillaOrderByNumeroVersionDesc(idPlantilla);
    }

    // Dice si la plantilla ya tiene al menos una versión guardada.
    public boolean tieneVersiones(Integer idPlantilla) {
        return versionRepository
                .findTopByPlantillaIdPlantillaOrderByNumeroVersionDesc(idPlantilla)
                .isPresent();
    }

    // Busca una versión por su número.
    public PlantillaVersion buscar(Integer idPlantilla, Integer numeroVersion) {
        Optional<PlantillaVersion> version = versionRepository
                .findByPlantillaIdPlantillaAndNumeroVersion(idPlantilla, numeroVersion);

        if (version.isEmpty()) {
            throw new IllegalArgumentException("La versión no existe.");
        }

        return version.get();
    }

    // Compara dos versiones campo por campo.
    public List<CambioVersion> comparar(
            PlantillaVersion anterior,
            PlantillaVersion nueva) {

        List<CambioVersion> cambios = new ArrayList<>();

        cambios.add(crearCambio("Nombre",
                anterior.getNombre(), nueva.getNombre()));

        cambios.add(crearCambio("Descripción",
                anterior.getDescripcion(), nueva.getDescripcion()));

        cambios.add(crearCambio("Tipo asociado",
                anterior.getTipoAsociado(), nueva.getTipoAsociado()));

        cambios.add(crearCambio("Categoría",
                anterior.getCategoria(), nueva.getCategoria()));

        cambios.add(crearCambio("Perfiles autorizados",
                anterior.getRoles(), nueva.getRoles()));

        cambios.add(crearCambio("Requiere evidencia",
                anterior.isRequiereEvidencia() ? "Sí" : "No",
                nueva.isRequiereEvidencia() ? "Sí" : "No"));

        cambios.add(crearCambio("Estado",
                anterior.isActivo() ? "Activa" : "Inactiva",
                nueva.isActivo() ? "Activa" : "Inactiva"));

        cambios.add(crearCambio("Contenido",
                anterior.getContenido(), nueva.getContenido()));

        cambios.add(crearCambio("Variables",
                anterior.getVariables(), nueva.getVariables()));

        return cambios;
    }

    // Arma una fila de la comparación: dice si el valor cambió o no.
    private CambioVersion crearCambio(
            String campo,
            String anterior,
            String nuevo) {

        String valorAnterior = anterior == null ? "" : anterior.trim();
        String valorNuevo = nuevo == null ? "" : nuevo.trim();

        return new CambioVersion(
                campo,
                valorAnterior,
                valorNuevo,
                !valorAnterior.equals(valorNuevo)
        );
    }

    // Guarda una copia de cómo está la plantilla en este momento.
    @Transactional
    public PlantillaVersion guardarVersion(Plantilla plantilla, Usuario usuario) {
        int numero = 1;

        Optional<PlantillaVersion> ultima = versionRepository
                .findTopByPlantillaIdPlantillaOrderByNumeroVersionDesc(
                        plantilla.getIdPlantilla());

        if (ultima.isPresent()) {
            numero = ultima.get().getNumeroVersion() + 1;
        }

        PlantillaVersion version = new PlantillaVersion();

        version.setPlantilla(plantilla);
        version.setNumeroVersion(numero);
        version.setNombre(plantilla.getNombre());
        version.setDescripcion(plantilla.getDescripcion());
        version.setTipoAsociado(plantilla.getTipoAsociado());

        if (plantilla.getCategoria() != null) {
            version.setCategoria(plantilla.getCategoria().getNombre());
        }

        version.setContenido(plantilla.getContenido());
        version.setRequiereEvidencia(plantilla.isRequiereEvidencia());
        version.setActivo(plantilla.isActivo());
        version.setRoles(textoRoles(plantilla));
        version.setVariables(textoVariables(plantilla));
        version.setUsuario(usuario);

        return versionRepository.save(version);
    }

    private String textoRoles(Plantilla plantilla) {
        List<String> nombres = new ArrayList<>();

        for (Rol rol : plantilla.getRoles()) {
            nombres.add(rol.getNombre());
        }

        Collections.sort(nombres);

        return String.join(", ", nombres);
    }

    // Las variables de la plantilla, una por línea.
    private String textoVariables(Plantilla plantilla) {
        StringBuilder texto = new StringBuilder();

        for (PlantillaVariable relacion : plantilla.getVariables()) {
            Variable variable = relacion.getVariable();

            if (variable == null) {
                continue;
            }

            if (texto.length() > 0) {
                texto.append("\n");
            }

            texto.append("[").append(variable.getNombre()).append("] - ")
                    .append(variable.getDescripcion()).append(" - ")
                    .append(relacion.isObligatoria() ? "Obligatoria" : "Opcional");
        }

        return texto.toString();
    }
}