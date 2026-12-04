package com.smartnotes.service;

import com.smartnotes.domain.Evidencia;
import com.smartnotes.domain.NotaCorreccion;
import com.smartnotes.repository.EvidenciaRepository;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class EvidenciaService {

    private static final long TAMANO_MAXIMO = 5 * 1024 * 1024;
    private static final String[] EXTENSIONES = {"pdf", "jpg", "jpeg", "png"};

    private final EvidenciaRepository evidenciaRepository;
    private final FirebaseStorageService firebaseStorageService;
    private final ActividadService actividadService;

    @Transactional(readOnly = true)
    public List<Evidencia> getEvidencias(Integer idNota) {
        return evidenciaRepository.findByNotaIdNotaOrderByFechaCargaAsc(idNota);
    }

    public String obtenerUrl(Evidencia evidencia) {
        try {
            return firebaseStorageService.obtenerUrl(evidencia.getUbicacionArchivo());
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Transactional
    public void guardarArchivos(NotaCorreccion nota, MultipartFile[] archivos) throws IOException {
        for (MultipartFile archivo : archivos) {
            if (!archivo.isEmpty()) {
                validar(archivo);
            }
        }

        int guardados = 0;

        for (MultipartFile archivo : archivos) {
            if (archivo.isEmpty()) {
                continue;
            }
            String ruta = firebaseStorageService.subirArchivo(archivo, "nota-" + nota.getIdNota());

            Evidencia evidencia = new Evidencia();
            evidencia.setNota(nota);
            evidencia.setNombreArchivo(archivo.getOriginalFilename());
            evidencia.setUbicacionArchivo(ruta);
            evidencia.setTipoArchivo(archivo.getContentType());
            evidencia.setTamanoBytes(archivo.getSize());
            evidenciaRepository.save(evidencia);

            guardados++;
        }

        // Bitácora de actividad: una sola entrada por subida
        if (guardados > 0) {
            actividadService.registrarActividad(
                    "SUBIR",
                    "Evidencia",
                    "Nota #" + nota.getIdNota() + ": " + guardados + " archivo(s)");
        }
    }

    @Transactional
    public void eliminar(Integer idNota, Integer idEvidencia) {
        Optional<Evidencia> evidenciaOpt = evidenciaRepository.findById(idEvidencia);
        if (evidenciaOpt.isEmpty()
                || !evidenciaOpt.get().getNota().getIdNota().equals(idNota)) {
            throw new IllegalArgumentException("Evidencia no encontrada.");
        }
        Evidencia evidencia = evidenciaOpt.get();
        String nombreArchivo = evidencia.getNombreArchivo();

        firebaseStorageService.eliminarArchivo(evidencia.getUbicacionArchivo());
        evidenciaRepository.delete(evidencia);

        // Bitácora de actividad
        actividadService.registrarActividad(
                "ELIMINAR",
                "Evidencia",
                "Nota #" + idNota + ": " + nombreArchivo);
    }

    private void validar(MultipartFile archivo) {
        String nombre = archivo.getOriginalFilename();

        if (archivo.getSize() > TAMANO_MAXIMO) {
            throw new IllegalArgumentException("El archivo " + nombre + " supera los 5 MB.");
        }

        String extension = "";
        if (nombre != null && nombre.contains(".")) {
            extension = nombre.substring(nombre.lastIndexOf(".") + 1).toLowerCase();
        }

        boolean permitido = false;
        for (String valida : EXTENSIONES) {
            if (valida.equals(extension)) {
                permitido = true;
            }
        }
        if (!permitido) {
            throw new IllegalArgumentException("El archivo " + nombre
                    + " no es válido. Solo se permiten PDF, JPG o PNG.");
        }
    }
}