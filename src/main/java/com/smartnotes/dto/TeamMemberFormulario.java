package com.smartnotes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TeamMemberFormulario {

    private Integer idTeamMember;

    @NotBlank
    @Size(max = 20)
    private String numeroEmpleado;

    @NotBlank
    @Size(max = 100)
    private String nombre;

    @Size(max = 50)
    private String puesto;

    @Size(max = 50)
    private String area;

    private boolean activo = true;
}
