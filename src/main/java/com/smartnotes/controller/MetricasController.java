package com.smartnotes.controller;

import com.smartnotes.domain.Usuario;
import com.smartnotes.service.CategoriaService;
import com.smartnotes.service.MetricasService;
import com.smartnotes.service.UsuarioService;
import java.security.Principal;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

// Pantalla de métricas (HU 12). Solo ADMIN y RELEASE (ver SecurityConfig)
@Controller
public class MetricasController {

    private final MetricasService metricasService;
    private final CategoriaService categoriaService;
    private final UsuarioService usuarioService;
    private final MessageSource messageSource;

    public MetricasController(MetricasService metricasService,
            CategoriaService categoriaService,
            UsuarioService usuarioService,
            MessageSource messageSource) {
        this.metricasService = metricasService;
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

    @GetMapping("/metricas")
    public String metricas(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Integer idCategoria,
            Model model) {

        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            model.addAttribute("error", messageSource.getMessage(
                    "metricas.error.fechas", null, LocaleContextHolder.getLocale()));
            // Se muestra sin filtro de fechas para no dejar la pantalla vacía
            desde = null;
            hasta = null;
        }

        model.addAttribute("resultado", metricasService.calcular(desde, hasta, idCategoria));
        model.addAttribute("categorias", categoriaService.findAll());
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("idCategoria", idCategoria);

        return "metricas/resumen";
    }
}
