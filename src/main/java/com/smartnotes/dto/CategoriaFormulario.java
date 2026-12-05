package com.smartnotes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

// Datos del formulario de categorías (HU 16)
@Getter
@Setter
public class CategoriaFormulario {

    private Integer idCategoria;

    @NotBlank
    @Size(max = 50)
    private String nombre;

    @Size(max = 300)
    private String descripcion;

    private boolean activo = true;
}
