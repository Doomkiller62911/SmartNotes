package com.smartnotes.controller;

import com.smartnotes.domain.Usuario;
import com.smartnotes.dto.CategoriaFormulario;
import com.smartnotes.service.CategoriaService;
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

// Administración de categorías de corrección (HU 16). Solo ADMIN (ver SecurityConfig)
@Controller
@RequestMapping("/categorias")
public class CategoriaController {

    private final CategoriaService categoriaService;
    private final UsuarioService usuarioService;
    private final MessageSource messageSource;

    public CategoriaController(
            CategoriaService categoriaService,
            UsuarioService usuarioService,
            MessageSource messageSource) {
        this.categoriaService = categoriaService;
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
        var categorias = categoriaService.findAll();
        model.addAttribute("categorias", categorias);
        model.addAttribute("totalCategorias", categorias.size());
        return "categorias/listado";
    }

    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("categoria", new CategoriaFormulario());
        return "categorias/formulario";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model,
            RedirectAttributes redirectAttributes) {
        try {
            model.addAttribute("categoria", categoriaService.obtenerFormulario(id));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error",
                    mensaje("categoria.error.noEncontrada"));
            return "redirect:/categorias/listado";
        }
        return "categorias/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("categoria") CategoriaFormulario formulario,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "categorias/formulario";
        }

        try {
            categoriaService.guardar(formulario);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "categorias/formulario";
        }

        redirectAttributes.addFlashAttribute("todoOk", mensaje("categoria.guardada"));
        return "redirect:/categorias/listado";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id,
            @RequestParam boolean activa,
            RedirectAttributes redirectAttributes) {
        try {
            categoriaService.cambiarEstado(id, activa);
            redirectAttributes.addFlashAttribute("todoOk",
                    mensaje(activa ? "categoria.activada" : "categoria.desactivada"));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error",
                    mensaje("categoria.error.noEncontrada"));
        }
        return "redirect:/categorias/listado";
    }

    private String mensaje(String clave) {
        return messageSource.getMessage(clave, null, LocaleContextHolder.getLocale());
    }
}
