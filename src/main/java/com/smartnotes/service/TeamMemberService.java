package com.smartnotes.service;

import com.smartnotes.domain.TeamMember;
import com.smartnotes.dto.TeamMemberFormulario;
import com.smartnotes.repository.TeamMemberRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// CRUD de Team Members (HU 18)
@Service
@RequiredArgsConstructor
public class TeamMemberService {

    private final TeamMemberRepository teamMemberRepository;
    private final ActividadService actividadService;

    @Transactional(readOnly = true)
    public List<TeamMember> findAll() {
        return teamMemberRepository.findAll();
    }

    // Solo los activos: son los que se pueden elegir en una nota nueva
    @Transactional(readOnly = true)
    public List<TeamMember> findAllActive() {
        return teamMemberRepository.findByActivoTrue();
    }

    @Transactional(readOnly = true)
    public TeamMember findById(Integer id) {
        return teamMemberRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Miembro del equipo no encontrado: " + id));
    }

    @Transactional(readOnly = true)
    public TeamMemberFormulario obtenerFormulario(Integer id) {
        TeamMember miembro = findById(id);

        TeamMemberFormulario formulario = new TeamMemberFormulario();
        formulario.setIdTeamMember(miembro.getIdTeamMember());
        formulario.setNumeroEmpleado(miembro.getNumeroEmpleado());
        formulario.setNombre(miembro.getNombre());
        formulario.setPuesto(miembro.getPuesto());
        formulario.setArea(miembro.getArea());
        formulario.setActivo(miembro.isActivo());
        return formulario;
    }

    // Crea o edita. Lanza IllegalArgumentException si el número de empleado ya existe
    @Transactional
    public void guardar(TeamMemberFormulario formulario) {
        String numero = formulario.getNumeroEmpleado().trim();

        boolean repetido = formulario.getIdTeamMember() == null
                ? teamMemberRepository.existsByNumeroEmpleadoIgnoreCase(numero)
                : teamMemberRepository.existsByNumeroEmpleadoIgnoreCaseAndIdTeamMemberNot(
                        numero, formulario.getIdTeamMember());

        if (repetido) {
            throw new IllegalArgumentException(
                    "Ya existe un Team Member con el número de empleado " + numero + ".");
        }

        TeamMember miembro = formulario.getIdTeamMember() == null
                ? new TeamMember()
                : findById(formulario.getIdTeamMember());

        String accion = formulario.getIdTeamMember() == null ? "CREAR" : "EDITAR";

        miembro.setNumeroEmpleado(numero);
        miembro.setNombre(formulario.getNombre().trim());
        miembro.setPuesto(limpiar(formulario.getPuesto()));
        miembro.setArea(limpiar(formulario.getArea()));
        miembro.setActivo(formulario.isActivo());
        teamMemberRepository.save(miembro);

        // Bitácora de actividad (HU 13)
        actividadService.registrarActividad(accion, "TeamMember",
                "Team Member: " + miembro.getNumeroEmpleado() + " - " + miembro.getNombre());
    }

    @Transactional
    public void cambiarEstado(Integer id, boolean activo) {
        TeamMember miembro = findById(id);
        miembro.setActivo(activo);
        teamMemberRepository.save(miembro);

        // Bitácora de actividad (HU 13)
        actividadService.registrarActividad(
                activo ? "ACTIVAR" : "DESACTIVAR",
                "TeamMember",
                "Team Member: " + miembro.getNumeroEmpleado() + " - " + miembro.getNombre());
    }

    private String limpiar(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }
}
