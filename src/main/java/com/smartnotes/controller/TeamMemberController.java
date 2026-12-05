package com.smartnotes.controller;

import com.smartnotes.domain.Usuario;
import com.smartnotes.dto.TeamMemberFormulario;
import com.smartnotes.service.TeamMemberService;
import com.smartnotes.service.UsuarioService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.Optional;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Administración de Team Members (HU 18). Solo ADMIN (ver SecurityConfig)
@Controller
@RequestMapping("/teammembers")
public class TeamMemberController {

    private final TeamMemberService teamMemberService;
    private final UsuarioService usuarioService;
    private final MessageSource messageSource;

    public TeamMemberController(
            TeamMemberService teamMemberService,
            UsuarioService usuarioService,
            MessageSource messageSource) {
        this.teamMemberService = teamMemberService;
        this.usuarioService = usuarioService;
        this.messageSource = messageSource;
    }

    // Datos del usuario para el encabezado de la página
    @ModelAttribute
    public void prepararUsuarioCabecera(Principal principal, Model model) {
        if (principal == null) {
            return;
        }
        Optional<Usuario> usuarioOpt
                = usuarioService.getUsuarioPorUsername(principal.getName());
        if (usuarioOpt.isPresent()) {
            Usuario usuario = usuarioOpt.get();
            model.addAttribute("nombreUsuarioSesion",
                    usuario.getNombre() + " " + usuario.getApellidoPaterno());
            model.addAttribute("puestoUsuarioSesion", usuario.getPuesto());
            model.addAttribute("rolUsuarioSesion", usuario.getRol().getNombre());
        }
    }

    @GetMapping({"", "/listado"})
    public String listado(Model model) {
        var miembros = teamMemberService.findAll();
        model.addAttribute("miembros", miembros);
        model.addAttribute("totalMiembros", miembros.size());
        return "teammembers/listado";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("miembro", new TeamMemberFormulario());
        return "teammembers/formulario";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model,
            RedirectAttributes redirectAttributes) {
        try {
            model.addAttribute("miembro", teamMemberService.obtenerFormulario(id));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error",
                    mensaje("teammember.error.noEncontrado"));
            return "redirect:/teammembers/listado";
        }
        return "teammembers/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("miembro") TeamMemberFormulario formulario,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "teammembers/formulario";
        }

        try {
            teamMemberService.guardar(formulario);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "teammembers/formulario";
        }

        redirectAttributes.addFlashAttribute("todoOk", mensaje("teammember.guardado"));
        return "redirect:/teammembers/listado";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id,
            @RequestParam boolean activa,
            RedirectAttributes redirectAttributes) {
        try {
            teamMemberService.cambiarEstado(id, activa);
            redirectAttributes.addFlashAttribute("todoOk",
                    mensaje(activa ? "teammember.activado" : "teammember.desactivado"));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error",
                    mensaje("teammember.error.noEncontrado"));
        }
        return "redirect:/teammembers/listado";
    }

    private String mensaje(String clave) {
        return messageSource.getMessage(clave, null, LocaleContextHolder.getLocale());
    }
}
