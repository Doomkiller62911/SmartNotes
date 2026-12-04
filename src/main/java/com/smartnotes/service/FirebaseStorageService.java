package com.smartnotes.service;

import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class FirebaseStorageService {
    
    @Value("${firebase.bucket.name}")
    private String bucketName;

    @Value("${firebase.storage.path}")
    private String storagePath;

    private final Storage storage;

    // Sube el archivo y devuelve su ruta dentro del bucket.
    public String subirArchivo(MultipartFile archivo, String carpeta) throws IOException {
        String nombreOriginal = archivo.getOriginalFilename();
        String extension = "";
        if (nombreOriginal != null && nombreOriginal.contains(".")) {
            extension = nombreOriginal.substring(nombreOriginal.lastIndexOf("."));
        }

        String ruta = storagePath + "/" + carpeta + "/" + UUID.randomUUID() + extension;

        String tipo = archivo.getContentType();
        BlobInfo blobInfo = BlobInfo.newBuilder(BlobId.of(bucketName, ruta))
                .setContentType(tipo != null ? tipo : "application/octet-stream")
                .build();

        try {
            storage.create(blobInfo, archivo.getBytes());
        } catch (RuntimeException e) {
            e.printStackTrace();
            throw new IOException("No fue posible almacenar el archivo en Firebase.", e);
        }
        return ruta;
    }

    // Genera una dirección temporal para ver el archivo.
    public String obtenerUrl(String ruta) {
        BlobInfo blobInfo = BlobInfo.newBuilder(BlobId.of(bucketName, ruta)).build();
        return storage.signUrl(blobInfo, 1, TimeUnit.DAYS).toString();
    }

    public void eliminarArchivo(String ruta) {
        storage.delete(BlobId.of(bucketName, ruta));
    }
    
}
