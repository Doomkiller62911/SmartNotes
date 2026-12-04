package com.smartnotes;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.NoCredentials;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StorageConfig {
    
    @Value("${firebase.json.ruta:}")
    private String jsonRuta;

    @Bean
    public Storage storage() throws IOException {
        if (jsonRuta == null || jsonRuta.isBlank()) {
            return StorageOptions.newBuilder()
                    .setCredentials(NoCredentials.getInstance())
                    .build().getService();
        }

        try (InputStream inputStream = new FileInputStream(jsonRuta)) {
            GoogleCredentials credentials = GoogleCredentials.fromStream(inputStream);
            return StorageOptions.newBuilder().setCredentials(credentials).build().getService();
        }
    }
    
}
