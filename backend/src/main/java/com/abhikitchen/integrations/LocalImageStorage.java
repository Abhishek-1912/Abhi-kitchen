package com.abhikitchen.integrations;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Keeps pictures in a folder on the server and serves them publicly under /uploads. Needs no outside
 * account. In production the folder must be on a disk that survives restarts and is backed up.
 */
@Component
class LocalImageStorage implements ImageStorage, WebMvcConfigurer {

    private final Path root;
    private final String publicBaseUrl;

    LocalImageStorage(@Value("${app.uploads.dir}") String dir,
            @Value("${app.uploads.public-base-url}") String publicBaseUrl) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
    }

    @Override
    public String store(String objectPath, byte[] content) {
        Path target = root.resolve(objectPath).normalize();
        if (!target.startsWith(root)) {
            throw new IllegalArgumentException("Path leaves the upload folder");
        }
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new UncheckedIOException("Picture could not be saved", e);
        }
        return publicBaseUrl + "/uploads/" + objectPath;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = root.toUri().toString();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(location.endsWith("/") ? location : location + "/")
                // Names are never reused, so a picture can be cached for a long time.
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic());
    }
}
