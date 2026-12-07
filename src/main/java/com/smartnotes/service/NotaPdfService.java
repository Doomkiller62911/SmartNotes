package com.smartnotes.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.smartnotes.domain.EstadoNota;
import com.smartnotes.domain.Evidencia;
import com.smartnotes.domain.NotaCorreccion;
import com.smartnotes.domain.TeamMember;
import com.smartnotes.domain.Usuario;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Genera el PDF real de una nota de corrección (HU 8)
@Service
@RequiredArgsConstructor
public class NotaPdfService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final Font TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(13, 110, 253));
    private static final Font SUBTITULO = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.GRAY);
    private static final Font SECCION = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.BLACK);
    private static final Font ETIQUETA = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.DARK_GRAY);
    private static final Font TEXTO = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);

    private final NotaCorreccionService notaCorreccionService;
    private final EvidenciaService evidenciaService;
    private final ActividadService actividadService;

    @Transactional
    public byte[] generar(Integer idNota) {
        NotaCorreccion nota = notaCorreccionService.findById(idNota);

        // HU 8: solo se exporta una nota completa y finalizada, no un borrador
        if (nota.getEstado() == EstadoNota.BORRADOR) {
            throw new UnsupportedOperationException(
                    "Un borrador no se puede exportar. Envía la nota a revisión primero.");
        }

        List<Evidencia> evidencias = evidenciaService.getEvidencias(idNota);

        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4, 50, 50, 50, 50);

        try {
            PdfWriter.getInstance(documento, salida);
            documento.open();

            // Encabezado
            documento.add(new Paragraph("SmartNotes - Nota de corrección #" + nota.getIdNota(), TITULO));
            documento.add(new Paragraph("Generado el " + LocalDateTime.now().format(FECHA_HORA), SUBTITULO));
            documento.add(espacio());

            // Datos generales
            documento.add(new Paragraph("Datos generales", SECCION));
            PdfPTable datos = tabla();
            fila(datos, "Estado", textoEstado(nota));
            fila(datos, "Plantilla", nota.getPlantilla() != null ? nota.getPlantilla().getNombre() : "-");
            fila(datos, "Categoría", nota.getCategoria() != null ? nota.getCategoria().getNombre() : "-");
            fila(datos, "Fecha del error", fecha(nota.getFechaError()));
            fila(datos, "Fecha de emisión", fecha(nota.getFechaEmision()));
            fila(datos, "Fecha de registro", fechaHora(nota.getFechaCreacion()));
            documento.add(datos);
            documento.add(espacio());

            // Team Member
            documento.add(new Paragraph("Team Member", SECCION));
            TeamMember miembro = nota.getTeamMember();
            PdfPTable tm = tabla();
            fila(tm, "Nombre", miembro.getNombre());
            fila(tm, "N.º de empleado", miembro.getNumeroEmpleado());
            fila(tm, "Puesto", miembro.getPuesto());
            fila(tm, "Área", miembro.getArea());
            documento.add(tm);
            documento.add(espacio());

            // Contenido
            bloque(documento, "Descripción del error", nota.getDescripcionError());
            bloque(documento, "Corrección realizada", nota.getCorreccionRealizada());
            bloque(documento, "Evidencia objetiva", nota.getEvidenciaObjetiva());
            bloque(documento, "Texto de la nota", nota.getContenidoGenerado());

            // Archivos adjuntos (solo se listan los nombres)
            documento.add(new Paragraph("Archivos de evidencia", SECCION));
            if (evidencias.isEmpty()) {
                documento.add(new Paragraph("No hay archivos adjuntos.", TEXTO));
            } else {
                PdfPTable adjuntos = tabla();
                for (Evidencia e : evidencias) {
                    long kb = e.getTamanoBytes() == null ? 0 : Math.max(1, e.getTamanoBytes() / 1024);
                    fila(adjuntos, e.getNombreArchivo(), kb + " KB");
                }
                documento.add(adjuntos);
            }
            documento.add(espacio());

            // Responsable y revisión
            documento.add(new Paragraph("Elaboración y revisión", SECCION));
            PdfPTable resp = tabla();
            fila(resp, "Elaborada por", nombreUsuario(nota.getUsuario()));
            if (nota.getRevisor() != null) {
                fila(resp, "Revisada por", nombreUsuario(nota.getRevisor()));
                fila(resp, "Fecha de revisión", fechaHora(nota.getFechaRevision()));
            }
            if (nota.getMotivoRechazo() != null && !nota.getMotivoRechazo().isBlank()) {
                fila(resp, "Motivo del rechazo", nota.getMotivoRechazo());
            }
            documento.add(resp);

            documento.close();
        } catch (DocumentException e) {
            throw new IllegalStateException("No fue posible generar el PDF de la nota.", e);
        }

        // Bitácora de actividad (HU 13)
        actividadService.registrarActividad("EXPORTAR", "NotaCorreccion",
                "Exportó a PDF la nota #" + nota.getIdNota());

        return salida.toByteArray();
    }

    // ---------- Ayudas ----------

    private PdfPTable tabla() {
        PdfPTable t = new PdfPTable(new float[]{1.2f, 3f});
        t.setWidthPercentage(100);
        t.setSpacingBefore(6);
        return t;
    }

    private void fila(PdfPTable t, String etiqueta, String valor) {
        PdfPCell c1 = new PdfPCell(new Phrase(etiqueta, ETIQUETA));
        c1.setBackgroundColor(new Color(240, 242, 245));
        c1.setPadding(5);
        PdfPCell c2 = new PdfPCell(new Phrase(valor == null || valor.isBlank() ? "-" : valor, TEXTO));
        c2.setPadding(5);
        t.addCell(c1);
        t.addCell(c2);
    }

    private void bloque(Document d, String titulo, String texto) throws DocumentException {
        d.add(new Paragraph(titulo, SECCION));
        Paragraph p = new Paragraph(texto == null || texto.isBlank() ? "-" : texto, TEXTO);
        p.setSpacingBefore(4);
        p.setAlignment(Element.ALIGN_LEFT);
        d.add(p);
        d.add(espacio());
    }

    private Paragraph espacio() {
        return new Paragraph(" ", TEXTO);
    }

    private String fecha(LocalDate f) {
        return f == null ? "-" : f.format(FECHA);
    }

    private String fechaHora(LocalDateTime f) {
        return f == null ? "-" : f.format(FECHA_HORA);
    }

    private String nombreUsuario(Usuario u) {
        if (u == null) {
            return "-";
        }
        return u.getNombre() + " " + u.getApellidoPaterno()
                + (u.getPuesto() != null ? " (" + u.getPuesto() + ")" : "");
    }

    private String textoEstado(NotaCorreccion nota) {
        return switch (nota.getEstado()) {
            case BORRADOR -> "Borrador";
            case PENDIENTE_REVISION -> "Pendiente de revisión";
            case APROBADA -> "Aprobada";
            case RECHAZADA -> "Rechazada";
        };
    }
}
