
package com.smartnotes.service;

import com.smartnotes.domain.EstadoNota;
import com.smartnotes.domain.NotaCorreccion;
import com.smartnotes.domain.Plantilla;
import com.smartnotes.domain.PlantillaVariable;
import com.smartnotes.domain.TeamMember;
import com.smartnotes.domain.Usuario;
import com.smartnotes.domain.Variable;
import com.smartnotes.dto.NotaGeneradorForm;
import com.smartnotes.repository.NotaCorreccionRepository;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotaCorreccionService {

    private final NotaCorreccionRepository notaCorreccionRepository;
    private final PlantillaService plantillaService;
    private final TeamMemberService teamMemberService;
    private final NotaHistorialService notaHistorialService;
    private final ActividadService actividadService;
    private final EvidenciaService evidenciaService;

    public NotaCorreccionService(
            NotaCorreccionRepository notaCorreccionRepository,
            PlantillaService plantillaService,
            TeamMemberService teamMemberService,
            NotaHistorialService notaHistorialService,
            ActividadService actividadService,
            EvidenciaService evidenciaService) {
        this.notaCorreccionRepository = notaCorreccionRepository;
        this.plantillaService = plantillaService;
        this.teamMemberService = teamMemberService;
        this.notaHistorialService = notaHistorialService;
        this.actividadService = actividadService;
        this.evidenciaService = evidenciaService;
    }

    public List<NotaCorreccion> findAll() {
        return notaCorreccionRepository.findAllByOrderByFechaCreacionDesc();
    }

    public NotaCorreccion findById(Integer id) {
        return notaCorreccionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Nota no encontrada: " + id));
    }

    public String generarVistaPrevia(NotaGeneradorForm form) {
        Plantilla plantilla = plantillaService.findById(form.getPlantillaId());
        TeamMember teamMember = teamMemberService.findById(form.getTeamMemberId());
        return construirContenido(plantilla, teamMember, form);
    }

    public List<String> validarNota(NotaGeneradorForm form) {
        List<String> errores = new ArrayList<>();

        if (form.getFechaInicio() == null) {
            errores.add("La fecha de inicio es obligatoria.");
        }
        if (form.getFechaFin() == null) {
            errores.add("La fecha final es obligatoria.");
        }
        if (form.getFechaInicio() != null
                && form.getFechaFin() != null
                && form.getFechaFin().isBefore(form.getFechaInicio())) {
            errores.add("La fecha final no puede ser anterior a la fecha de inicio.");
        }
        if (form.getDescripcion() == null || form.getDescripcion().isBlank()) {
            errores.add("La descripción no puede estar vacía.");
        }
        if (form.getCorreccion() == null || form.getCorreccion().isBlank()) {
            errores.add("La corrección no puede estar vacía.");
        }
        if (form.getEvidencia() != null && form.getEvidencia().isBlank()) {
            errores.add("La evidencia no puede quedar en blanco.");
        }

        return errores;
    }

    @Transactional
    public NotaCorreccion guardar(
            NotaGeneradorForm form,
            Usuario usuario) {

        Plantilla plantilla = plantillaService.findById(form.getPlantillaId());
        TeamMember teamMember = teamMemberService.findById(form.getTeamMemberId());

        // HU 18: no permitir seleccionar Team Members inactivos.
        exigirTeamMemberActivo(teamMember);

        // Si la plantilla exige evidencia, validar antes de enviar a revisión.
        validarEvidenciaRequerida(plantilla, form, null);

        NotaCorreccion nota = new NotaCorreccion();
        nota.setUsuario(usuario);
        nota.setCategoria(plantilla.getCategoria());

        nota.setPlantilla(plantilla);
        nota.setTeamMember(teamMember);
        aplicarFormulario(nota, form);
        nota.setContenidoGenerado(construirContenido(plantilla, teamMember, form));

        NotaCorreccion guardada = notaCorreccionRepository.save(nota);

        notaHistorialService.registrar(guardada, null, guardada.getEstado(), usuario,
                guardada.getEstado() == EstadoNota.BORRADOR
                ? "Nota guardada como borrador"
                : "Nota enviada a revisión");

        actividadService.registrarActividad(
                "CREAR",
                "Nota",
                "Nota #" + guardada.getIdNota()
                + " (" + guardada.getEstado().name() + ")");

        return guardada;
    }

    public boolean esEditable(NotaCorreccion nota) {
        return nota.getEstado() == EstadoNota.BORRADOR
                || nota.getEstado() == EstadoNota.RECHAZADA;
    }

    // Se verifica si el usuario es quien creó la nota.
    public boolean esAutor(NotaCorreccion nota, String username) {
        return nota.getUsuario() != null
                && nota.getUsuario().getUsername() != null
                && nota.getUsuario().getUsername().equals(username);
    }

    // Un borrador solo lo puede ver quien lo creó.
    public boolean puedeVer(NotaCorreccion nota, String username) {
        return nota.getEstado() != EstadoNota.BORRADOR
                || esAutor(nota, username);
    }

    // Notas que puede ver este usuario: todas, menos los borradores de otras personas.
    public List<NotaCorreccion> findVisibles(String username) {
        List<NotaCorreccion> visibles = new ArrayList<>();

        for (NotaCorreccion nota : findAll()) {
            if (puedeVer(nota, username)) {
                visibles.add(nota);
            }
        }

        return visibles;
    }

    @Transactional
    public NotaCorreccion actualizar(Integer id, NotaGeneradorForm form, Usuario usuario) {
        validarFormulario(form);

        NotaCorreccion nota = findById(id);
        if (!esEditable(nota)) {
            throw new IllegalArgumentException(
                    "Solo se pueden editar notas en borrador o rechazadas.");
        }

        EstadoNota estadoAnterior = nota.getEstado();
        boolean eraRechazada = estadoAnterior == EstadoNota.RECHAZADA;

        if (eraRechazada) {
            form.setGuardarComoBorrador(false);
        }

        Plantilla plantilla = plantillaService.findById(form.getPlantillaId());
        TeamMember teamMember = teamMemberService.findById(form.getTeamMemberId());

        // HU 18: un Team Member inactivo solo se acepta si la nota ya lo tenía.
        boolean cambioMiembro = nota.getTeamMember() == null
                || !nota.getTeamMember().getIdTeamMember().equals(teamMember.getIdTeamMember());

        if (cambioMiembro) {
            exigirTeamMemberActivo(teamMember);
        }

        // Validar evidencia requerida por la plantilla.
        validarEvidenciaRequerida(plantilla, form, id);

        nota.setPlantilla(plantilla);
        nota.setTeamMember(teamMember);
        aplicarFormulario(nota, form);
        nota.setContenidoGenerado(construirContenido(plantilla, teamMember, form));

        NotaCorreccion guardada = notaCorreccionRepository.save(nota);

        if (estadoAnterior != guardada.getEstado()) {
            notaHistorialService.registrar(guardada, estadoAnterior,
                    guardada.getEstado(), usuario,
                    eraRechazada
                            ? "Nota corregida y reenviada a revisión"
                            : "Nota enviada a revisión");
        }

        actividadService.registrarActividad(
                "EDITAR",
                "Nota",
                "Nota #" + guardada.getIdNota()
                + " (" + guardada.getEstado().name() + ")");

        return guardada;
    }

    @Transactional
    public void eliminar(Integer id) {
        NotaCorreccion nota = findById(id);
        if (nota.getEstado() != EstadoNota.BORRADOR) {
            throw new IllegalArgumentException("Solo se pueden eliminar notas en Borrador.");
        }
        notaCorreccionRepository.delete(nota);

        actividadService.registrarActividad(
                "ELIMINAR",
                "Nota",
                "Nota #" + id);
    }

    // HU 18: los Team Members inactivos no se pueden elegir en notas nuevas.
    private void exigirTeamMemberActivo(TeamMember teamMember) {
        if (!teamMember.isActivo()) {
            throw new IllegalArgumentException(
                    "El Team Member seleccionado está inactivo.");
        }
    }

    // Si la plantilla exige evidencia, no se puede enviar a revisión sin archivos.
    private void validarEvidenciaRequerida(
            Plantilla plantilla,
            NotaGeneradorForm form,
            Integer idNota) {

        if (form.isGuardarComoBorrador() || !plantilla.isRequiereEvidencia()) {
            return;
        }

        boolean tieneArchivos = idNota != null
                && !evidenciaService.getEvidencias(idNota).isEmpty();

        if (!tieneArchivos) {
            throw new IllegalArgumentException(
                    "Esta plantilla exige evidencia. Guarda la nota como borrador, "
                    + "adjunta los archivos en el detalle de la nota y luego envíala.");
        }
    }

    private void validarFormulario(NotaGeneradorForm form) {
        List<String> errores = validarNota(form);
        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(String.join("; ", errores));
        }
    }

    private void aplicarFormulario(NotaCorreccion nota, NotaGeneradorForm form) {
        nota.setFechaError(form.getFechaInicio());
        nota.setFechaEmision(form.getFechaFin());
        nota.setDescripcionError(form.getDescripcion());
        nota.setCorreccionRealizada(form.getCorreccion());
        nota.setEvidenciaObjetiva(normalizarEvidencias(form.getEvidencia()));
        nota.setEstado(form.isGuardarComoBorrador()
                ? EstadoNota.BORRADOR
                : EstadoNota.PENDIENTE_REVISION);
    }

    private String construirContenido(
            Plantilla plantilla,
            TeamMember teamMember,
            NotaGeneradorForm form) {

        Map<String, String> valores = new HashMap<>();
        valores.put("plantilla", plantilla.getNombre());
        valores.put("teamMember", teamMember.getNombre());
        valores.put("member", teamMember.getNombre());
        valores.put("cargo", teamMember.getPuesto());
        valores.put("fechaInicio", formatDate(form.getFechaInicio()));
        valores.put("fechaFin", formatDate(form.getFechaFin()));
        valores.put("descripcion", nullToEmpty(form.getDescripcion()));
        valores.put("correccion", nullToEmpty(form.getCorreccion()));
        valores.put("evidencias", normalizarEvidencias(form.getEvidencia()));
        valores.put("TM", nullToEmpty(teamMember.getNombre()));
        valores.put("FECHA ERROR", formatDate(form.getFechaInicio()));
        valores.put("FECHA DE INGRESO", formatDate(form.getFechaFin()));
        valores.put("EQUIPO", nullToEmpty(form.getEquipo()));

        for (PlantillaVariable relacion : plantilla.getVariables()) {
            Variable variable = relacion.getVariable();
            if (variable != null && variable.getNombre() != null) {
                valores.putIfAbsent(variable.getNombre(),
                        valorVariableGenerado(variable, valores));
            }
        }

        String contenido = plantilla.getContenido();
        for (Map.Entry<String, String> entrada : valores.entrySet()) {
            String valor = entrada.getValue() == null ? "" : entrada.getValue();
            contenido = contenido.replace("{{" + entrada.getKey() + "}}", valor);
            contenido = contenido.replace("[" + entrada.getKey() + "]", valor);
        }
        return contenido;
    }

    private String valorVariableGenerado(
            Variable variable,
            Map<String, String> valores) {
        return valores.getOrDefault(variable.getNombre(), "");
    }

    private String normalizarEvidencias(String evidencia) {
        if (evidencia == null || evidencia.isBlank()) {
            return "Sin evidencias adjuntas";
        }

        String[] items = evidencia.split("[\\r\\n,;]+");
        List<String> evidencias = new ArrayList<>();
        for (String item : items) {
            String valor = item.trim();
            if (!valor.isEmpty()) {
                evidencias.add(valor);
            }
        }
        return evidencias.isEmpty()
                ? "Sin evidencias adjuntas"
                : String.join("; ", evidencias);
    }

    private String formatDate(LocalDate date) {
        return date == null
                ? ""
                : date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
