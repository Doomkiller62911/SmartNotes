package com.smartnotes.controller;

import com.smartnotes.domain.Evidencia;
import com.smartnotes.domain.NotaCorreccion;
import com.smartnotes.dto.NotaGeneradorForm;
import com.smartnotes.service.EvidenciaService;
import com.smartnotes.service.NotaCorreccionService;
import com.smartnotes.service.NotaHistorialService;
import com.smartnotes.service.PlantillaService;
import com.smartnotes.service.TeamMemberService;
import com.smartnotes.service.UsuarioService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.security.Principal;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/Generador_Notas")
public class NotaController {

    private final PlantillaService plantillaService;
    private final TeamMemberService teamMemberService;
    private final NotaCorreccionService notaCorreccionService;
    private final UsuarioService usuarioService;
    private final NotaHistorialService notaHistorialService;
    private final EvidenciaService evidenciaService;

    public NotaController(
            PlantillaService plantillaService,
            TeamMemberService teamMemberService,
            NotaCorreccionService notaCorreccionService,
            UsuarioService usuarioService,
            NotaHistorialService notaHistorialService,
            EvidenciaService evidenciaService) {

        this.plantillaService = plantillaService;
        this.teamMemberService = teamMemberService;
        this.notaCorreccionService = notaCorreccionService;
        this.usuarioService = usuarioService;
        this.notaHistorialService = notaHistorialService;
        this.evidenciaService = evidenciaService;
    }

    // Datos del usuario que aparecen en la cabecera.
    @ModelAttribute
    public void prepararUsuarioCabecera(
            Principal principal,
            Model model) {

        if (principal == null) {
            return;
        }

        usuarioService.getUsuarioPorUsername(principal.getName())
                .ifPresent(usuario -> {
                    model.addAttribute(
                            "nombreUsuarioSesion",
                            usuario.getNombre()
                            + " "
                            + usuario.getApellidoPaterno()
                    );

                    model.addAttribute(
                            "puestoUsuarioSesion",
                            usuario.getPuesto()
                    );

                    model.addAttribute(
                            "rolUsuarioSesion",
                            usuario.getRol().getNombre()
                    );
                });
    }

    // Solo quien creó la nota puede modificarla.
    private void exigirAutor(NotaCorreccion nota, Principal principal) {
        if (principal == null
                || !notaCorreccionService.esAutor(nota, principal.getName())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo la persona que creó la nota puede modificarla."
            );
        }
    }

    // Un borrador solo lo puede ver quien lo creó.
    private void exigirVisible(NotaCorreccion nota, Principal principal) {
        if (principal == null
                || !notaCorreccionService.puedeVer(nota, principal.getName())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permiso para ver esta nota."
            );
        }
    }

    // Datos necesarios para mostrar el formulario.
    private void cargarDatosFormulario(Model model) {
        model.addAttribute(
                "plantillas",
                plantillaService.findAllActive()
        );

        model.addAttribute(
                "miembros",
                teamMemberService.findAllActive()
        );
    }

    // Abrir el generador.
    @GetMapping({"", "/generador"})
    public String mostrarGenerador(
            @RequestParam(required = false) Integer plantillaId,
            Authentication autenticacion,
            Model model) {

        cargarDatosFormulario(model);

        if (!model.containsAttribute("form")) {
            NotaGeneradorForm form = new NotaGeneradorForm();

            if (plantillaId != null) {
                var plantilla = plantillaService.buscarPorId(plantillaId)
                        .filter(p -> p.isActivo())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "La plantilla no existe o está inactiva."
                        ));

                boolean autorizado = autenticacion != null
                        && autenticacion.getAuthorities().stream()
                                .anyMatch(autoridad
                                        -> autoridad.getAuthority()
                                                .equals("ROLE_ADMIN")
                                        || plantilla.getRoles().stream()
                                                .anyMatch(rol
                                                        -> autoridad.getAuthority()
                                                                .equals(
                                                                        "ROLE_"
                                                                        + rol.getNombre()
                                                                )
                                                )
                                );

                if (!autorizado) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Tu perfil no está autorizado para usar esta plantilla."
                    );
                }

                form.setPlantillaId(plantilla.getIdPlantilla());
            }

            model.addAttribute("form", form);
        }

        return "Generador_Notas/generador";
    }

    // Generar vista previa.
    @PostMapping("/generador/preview")
    public String preview(
            @Valid @ModelAttribute("form") NotaGeneradorForm form,
            BindingResult bindingResult,
            @RequestParam(required = false) Integer notaId,
            Model model) {

        cargarDatosFormulario(model);
        cargarNotaEnEdicion(model, notaId);

        if (bindingResult.hasErrors()) {
            return "Generador_Notas/generador";
        }

        try {
            model.addAttribute(
                    "preview",
                    notaCorreccionService.generarVistaPrevia(form)
            );
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }

        return "Generador_Notas/generador";
    }

    // Cuando se edita una nota: guarda su id y la nota, para el aviso de rechazo
    private void cargarNotaEnEdicion(Model model, Integer notaId) {
        if (notaId != null) {
            model.addAttribute("notaId", notaId);
            model.addAttribute("notaEditada", notaCorreccionService.findById(notaId));
        }
    }

    // Guardar una nota nueva con el usuario de la sesión.
    @PostMapping("/generador/guardar")
    public String guardar(
            @Valid @ModelAttribute("form") NotaGeneradorForm form,
            BindingResult bindingResult,
            Model model,
            Principal principal) {

        cargarDatosFormulario(model);

        if (bindingResult.hasErrors()) {
            return "Generador_Notas/generador";
        }

        if (principal == null) {
            return "redirect:/login";
        }

        try {
            var usuario = usuarioService
                    .getUsuarioPorUsername(principal.getName())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "No se encontró el usuario de la sesión."
                    ));

            var nota = notaCorreccionService.guardar(form, usuario);

            return "redirect:/Generador_Notas/notas/"
                    + nota.getIdNota();

        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());

            return "Generador_Notas/generador";
        }
    }

    // Listar las notas que puede ver el usuario: los borradores solo los ve su autor.
    @GetMapping("/notas")
    public String listarNotas(
            Model model,
            Principal principal) {

        model.addAttribute(
                "notas",
                notaCorreccionService.findVisibles(principal.getName())
        );

        return "Generador_Notas/lista";
    }

    // Consultar una nota.
    @GetMapping("/notas/{id}")
    public String detalleNota(
            @PathVariable Integer id,
            Model model,
            Principal principal) {

        var nota = notaCorreccionService.findById(id);
        exigirVisible(nota, principal);

        var evidencias = evidenciaService.getEvidencias(id);

        Map<Integer, String> urlsEvidencia = new HashMap<>();
        for (Evidencia evidencia : evidencias) {
            urlsEvidencia.put(evidencia.getIdEvidencia(),
                    evidenciaService.obtenerUrl(evidencia));
        }

        model.addAttribute("nota", nota);
        model.addAttribute("historial", notaHistorialService.listarPorNota(id));
        model.addAttribute("evidencias", evidencias);
        model.addAttribute("urlsEvidencia", urlsEvidencia);
        model.addAttribute("editable", notaCorreccionService.esEditable(nota)
                && notaCorreccionService.esAutor(nota, principal.getName()));

        return "Generador_Notas/detalle";
    }

    // Subir archivos de evidencia a una nota.
    @PostMapping("/notas/{id}/evidencias")
    public String subirEvidencias(
            @PathVariable Integer id,
            @RequestParam("archivos") MultipartFile[] archivos,
            RedirectAttributes redirectAttributes,
            Principal principal) {

        try {
            var nota = notaCorreccionService.findById(id);
            exigirAutor(nota, principal);

            if (!notaCorreccionService.esEditable(nota)) {
                throw new IllegalArgumentException(
                        "Solo se pueden agregar evidencias a notas en borrador o rechazadas.");
            }

            evidenciaService.guardarArchivos(nota, archivos);
            redirectAttributes.addFlashAttribute("todoOk", "Las evidencias se guardaron.");

        } catch (IllegalArgumentException | IOException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/Generador_Notas/notas/" + id;
    }

    // Eliminar un archivo de evidencia de una nota.
    @PostMapping("/notas/{id}/evidencias/{idEvidencia}/eliminar")
    public String eliminarEvidencia(
            @PathVariable Integer id,
            @PathVariable Integer idEvidencia,
            RedirectAttributes redirectAttributes,
            Principal principal) {

        try {
            var nota = notaCorreccionService.findById(id);
            exigirAutor(nota, principal);

            if (!notaCorreccionService.esEditable(nota)) {
                throw new IllegalArgumentException(
                        "Solo se pueden eliminar evidencias de notas en borrador o rechazadas.");
            }

            evidenciaService.eliminar(id, idEvidencia);
            redirectAttributes.addFlashAttribute("todoOk", "La evidencia se eliminó.");

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/Generador_Notas/notas/" + id;
    }

    // Abrir una nota para editarla.
    @GetMapping("/notas/{id}/editar")
    public String editarNota(
            @PathVariable Integer id,
            Model model,
            Principal principal) {

        var nota = notaCorreccionService.findById(id);
        exigirAutor(nota, principal);

        if (!notaCorreccionService.esEditable(nota)) {
            return "redirect:/Generador_Notas/notas/" + id;
        }

        NotaGeneradorForm form = new NotaGeneradorForm();

        if (nota.getPlantilla() != null) {
            form.setPlantillaId(
                    nota.getPlantilla().getIdPlantilla()
            );
        }

        if (nota.getTeamMember() != null) {
            form.setTeamMemberId(
                    nota.getTeamMember().getIdTeamMember()
            );
        }

        form.setFechaInicio(nota.getFechaError());
        form.setFechaFin(nota.getFechaEmision());
        form.setDescripcion(nota.getDescripcionError());
        form.setCorreccion(nota.getCorreccionRealizada());
        form.setEvidencia(nota.getEvidenciaObjetiva());

        form.setGuardarComoBorrador(
                nota.getEstado()
                == com.smartnotes.domain.EstadoNota.BORRADOR
        );

        model.addAttribute("form", form);
        cargarNotaEnEdicion(model, id);

        cargarDatosFormulario(model);

        return "Generador_Notas/generador";
    }

    // Guardar cambios de una nota.
    @PostMapping("/notas/{id}/editar")
    public String actualizarNota(
            @PathVariable Integer id,
            @Valid @ModelAttribute("form") NotaGeneradorForm form,
            BindingResult bindingResult,
            Model model,
            Principal principal) {

        exigirAutor(notaCorreccionService.findById(id), principal);

        cargarDatosFormulario(model);
        cargarNotaEnEdicion(model, id);

        if (bindingResult.hasErrors()) {
            return "Generador_Notas/generador";
        }

        if (principal == null) {
            return "redirect:/login";
        }

        try {
            var usuario = usuarioService
                    .getUsuarioPorUsername(principal.getName())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "No se encontró el usuario de la sesión."
                    ));

            notaCorreccionService.actualizar(id, form, usuario);

            return "redirect:/Generador_Notas/notas/" + id;

        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());

            return "Generador_Notas/generador";
        }
    }

    // Eliminar una nota.
    @PostMapping("/notas/{id}/eliminar")
    public String eliminarNota(
            @PathVariable Integer id,
            Model model,
            Principal principal) {

        try {
            exigirAutor(notaCorreccionService.findById(id), principal);

            notaCorreccionService.eliminar(id);
            return "redirect:/Generador_Notas/notas";

        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute(
                    "notas",
                    notaCorreccionService.findVisibles(principal.getName())
            );

            return "Generador_Notas/lista";
        }
    }

}