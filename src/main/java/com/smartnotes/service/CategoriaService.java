package com.smartnotes.service;

import com.smartnotes.domain.Categoria;
import com.smartnotes.dto.CategoriaFormulario;
import com.smartnotes.repository.CategoriaRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// CRUD de categorías de corrección (HU 16)
@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ActividadService actividadService;

    @Transactional(readOnly = true)
    public List<Categoria> findAll() {
        return categoriaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Categoria> findAllActive() {
        return categoriaRepository.findByActivoTrue();
    }

    @Transactional(readOnly = true)
    public Categoria findById(Integer id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Categoría no encontrada: " + id));
    }

    @Transactional(readOnly = true)
    public CategoriaFormulario obtenerFormulario(Integer id) {
        Categoria categoria = findById(id);

        CategoriaFormulario formulario = new CategoriaFormulario();
        formulario.setIdCategoria(categoria.getIdCategoria());
        formulario.setNombre(categoria.getNombre());
        formulario.setDescripcion(categoria.getDescripcion());
        formulario.setActivo(categoria.isActivo());
        return formulario;
    }

    // Crea o edita. Lanza IllegalArgumentException si el nombre ya existe
    @Transactional
    public void guardar(CategoriaFormulario formulario) {
        String nombre = formulario.getNombre().trim();

        boolean repetido = formulario.getIdCategoria() == null
                ? categoriaRepository.existsByNombreIgnoreCase(nombre)
                : categoriaRepository.existsByNombreIgnoreCaseAndIdCategoriaNot(
                        nombre, formulario.getIdCategoria());

        if (repetido) {
            throw new IllegalArgumentException(
                    "Ya existe una categoría llamada \"" + nombre + "\".");
        }

        Categoria categoria = formulario.getIdCategoria() == null
                ? new Categoria()
                : findById(formulario.getIdCategoria());

        String accion = formulario.getIdCategoria() == null ? "CREAR" : "EDITAR";

        categoria.setNombre(nombre);
        categoria.setDescripcion(
                formulario.getDescripcion() == null || formulario.getDescripcion().isBlank()
                ? null
                : formulario.getDescripcion().trim());
        categoria.setActivo(formulario.isActivo());
        categoriaRepository.save(categoria);

        // Bitácora de actividad (HU 13)
        actividadService.registrarActividad(accion, "Categoria",
                "Categoría: " + categoria.getNombre());
    }

    @Transactional
    public void cambiarEstado(Integer id, boolean activo) {
        Categoria categoria = findById(id);
        categoria.setActivo(activo);
        categoriaRepository.save(categoria);

        // Bitácora de actividad (HU 13)
        actividadService.registrarActividad(
                activo ? "ACTIVAR" : "DESACTIVAR",
                "Categoria",
                "Categoría: " + categoria.getNombre());
    }
}
