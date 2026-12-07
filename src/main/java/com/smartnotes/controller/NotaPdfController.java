package com.smartnotes.controller;

import com.smartnotes.service.NotaPdfService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// Descarga del PDF de una nota (HU 8)
@Controller
public class NotaPdfController {

    private final NotaPdfService notaPdfService;

    public NotaPdfController(NotaPdfService notaPdfService) {
        this.notaPdfService = notaPdfService;
    }

    @GetMapping("/notas/{id}/pdf")
    public ResponseEntity<byte[]> descargar(@PathVariable Integer id) {
        byte[] pdf;
        try {
            pdf = notaPdfService.generar(id);
        } catch (IllegalArgumentException e) {
            // La nota no existe
            return ResponseEntity.notFound().build();
        } catch (UnsupportedOperationException e) {
            // Es un borrador: se vuelve al detalle con un aviso
            return ResponseEntity.status(HttpStatus.FOUND)
                    .header(HttpHeaders.LOCATION, "/Generador_Notas/notas/" + id + "?pdf=borrador")
                    .build();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("nota-" + id + ".pdf").build());

        return ResponseEntity.ok().headers(headers).body(pdf);
    }
}
