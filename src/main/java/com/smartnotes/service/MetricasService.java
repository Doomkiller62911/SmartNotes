package com.smartnotes.service;

import com.smartnotes.domain.EstadoNota;
import com.smartnotes.domain.NotaCorreccion;
import com.smartnotes.repository.NotaCorreccionRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Métricas de las notas de corrección (HU 12)
@Service
@RequiredArgsConstructor
public class MetricasService {

    private static final String SIN_CATEGORIA = "Sin categoría";

    private final NotaCorreccionRepository notaCorreccionRepository;

    // Conteos de un grupo de notas
    public static class Conteo {

        private int total;
        private int aprobadas;
        private int rechazadas;
        private int pendientes;
        private int borradores;

        void sumar(EstadoNota estado) {
            total++;
            switch (estado) {
                case APROBADA -> aprobadas++;
                case RECHAZADA -> rechazadas++;
                case PENDIENTE_REVISION -> pendientes++;
                case BORRADOR -> borradores++;
            }
        }

        public int getTotal() { return total; }
        public int getAprobadas() { return aprobadas; }
        public int getRechazadas() { return rechazadas; }
        public int getPendientes() { return pendientes; }
        public int getBorradores() { return borradores; }

        // Porcentaje entero respecto al total
        public int getPorcentajeAprobadas() { return porcentaje(aprobadas); }
        public int getPorcentajeRechazadas() { return porcentaje(rechazadas); }
        public int getPorcentajePendientes() { return porcentaje(pendientes); }

        private int porcentaje(int valor) {
            return total == 0 ? 0 : Math.round(valor * 100f / total);
        }
    }

    // Resultado completo: totales + desglose por categoría
    public static class Resultado {

        private final Conteo totales = new Conteo();
        private final Map<String, Conteo> porCategoria = new LinkedHashMap<>();
        private final Map<String, Conteo> porUsuario = new LinkedHashMap<>();
        private final Map<String, Conteo> porPerfil = new LinkedHashMap<>();

        public Conteo getTotales() { return totales; }
        public Map<String, Conteo> getPorCategoria() { return porCategoria; }
        public Map<String, Conteo> getPorUsuario() { return porUsuario; }
        public Map<String, Conteo> getPorPerfil() { return porPerfil; }
        public boolean isSinDatos() { return totales.getTotal() == 0; }
    }

    // Todos los filtros son opcionales (null = sin filtro)
    @Transactional(readOnly = true)
    public Resultado calcular(LocalDate desde, LocalDate hasta, Integer idCategoria) {
        LocalDateTime inicio = (desde != null ? desde : LocalDate.of(2000, 1, 1)).atStartOfDay();
        LocalDateTime fin = (hasta != null ? hasta : LocalDate.of(2100, 1, 1)).plusDays(1).atStartOfDay();

        List<NotaCorreccion> notas = notaCorreccionRepository
                .findByFechaCreacionGreaterThanEqualAndFechaCreacionLessThan(inicio, fin);

        Resultado resultado = new Resultado();
        List<NotaCorreccion> filtradas = new ArrayList<>();
        for (NotaCorreccion n : notas) {
            if (idCategoria == null
                    || (n.getCategoria() != null
                    && idCategoria.equals(n.getCategoria().getIdCategoria()))) {
                filtradas.add(n);
            }
        }

        for (NotaCorreccion n : filtradas) {
            resultado.totales.sumar(n.getEstado());

            String categoria = n.getCategoria() != null ? n.getCategoria().getNombre() : SIN_CATEGORIA;
            resultado.porCategoria
                    .computeIfAbsent(categoria, k -> new Conteo())
                    .sumar(n.getEstado());

            // Por usuario que registro la nota y por su perfil (HU 12)
            if (n.getUsuario() != null) {
                String usuario = n.getUsuario().getNombre() + " "
                        + n.getUsuario().getApellidoPaterno();
                resultado.porUsuario
                        .computeIfAbsent(usuario, k -> new Conteo())
                        .sumar(n.getEstado());

                String perfil = n.getUsuario().getRol() != null
                        ? n.getUsuario().getRol().getNombre() : "Sin perfil";
                resultado.porPerfil
                        .computeIfAbsent(perfil, k -> new Conteo())
                        .sumar(n.getEstado());
            }
        }
        return resultado;
    }
}
