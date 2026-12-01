package com.uade.e_commerce.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

// Saves the photos that users upload into the "uploads/products" folder
// (next to the project, ignored by git) and returns the public URL where
// UploadConfig serves them. The database only stores that URL.
@Service
public class ImageStorageService {

    public static final String PUBLIC_PATH = "/uploads/products/";

    private static final Set<String> ALLOWED_EXTENSIONS =
        Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");

    private final Path folder = Paths.get("uploads", "products").toAbsolutePath().normalize();

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("La imagen está vacía");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("Solo se pueden subir imágenes");
        }

        // Random name: two users can upload "foto.jpg" without overwriting
        // each other, and nobody can choose the path on the server.
        String fileName = UUID.randomUUID() + extensionOf(file.getOriginalFilename());

        try {
            Files.createDirectories(folder);
            file.transferTo(folder.resolve(fileName));
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la imagen", e);
        }

        // Absolute URL (http://localhost:8080/uploads/products/...) so the
        // front, which runs on another port, can show it directly.
        return ServletUriComponentsBuilder
            .fromCurrentContextPath()
            .path(PUBLIC_PATH + fileName)
            .toUriString();
    }

    // Deletes the file behind a URL created by store(). URLs from other
    // sites (for example the sample data) are left alone. Never fails: if
    // the file can't be deleted, the image is still removed from the database.
    public void deleteIfLocal(String url) {
        if (url == null || !url.contains(PUBLIC_PATH)) {
            return;
        }

        String fileName = url.substring(url.lastIndexOf('/') + 1);
        Path file = folder.resolve(fileName).normalize();

        // Protection against names like "../../algo".
        if (!file.startsWith(folder)) {
            return;
        }

        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            // Ignored on purpose: a leftover file doesn't break anything.
        }
    }

    private String extensionOf(String originalName) {
        if (originalName == null || !originalName.contains(".")) {
            return "";
        }
        String extension = originalName
            .substring(originalName.lastIndexOf('.'))
            .toLowerCase(Locale.ROOT);
        return ALLOWED_EXTENSIONS.contains(extension) ? extension : "";
    }
}
