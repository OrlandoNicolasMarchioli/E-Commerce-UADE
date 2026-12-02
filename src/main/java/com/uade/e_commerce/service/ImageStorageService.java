package com.uade.e_commerce.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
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

    // Solo formatos de imagen "planos". SVG queda afuera a propósito: es un
    // XML que puede llevar JavaScript adentro y, abierto directo en el
    // navegador, ese código se ejecutaría (un ataque XSS).
    private static final Map<String, Set<String>> ALLOWED_TYPES = Map.of(
        "image/jpeg", Set.of(".jpg", ".jpeg"),
        "image/png", Set.of(".png"),
        "image/gif", Set.of(".gif"),
        "image/webp", Set.of(".webp")
    );

    private final Path folder = Paths.get("uploads", "products").toAbsolutePath().normalize();

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("La imagen está vacía");
        }

        // El tipo y la extensión tienen que ser de la lista y coincidir entre
        // sí: así no pasa un .svg disfrazado de image/png ni al revés.
        String contentType = file.getContentType() == null
            ? ""
            : file.getContentType().toLowerCase(Locale.ROOT);
        String extension = extensionOf(file.getOriginalFilename());
        Set<String> validExtensions = ALLOWED_TYPES.get(contentType);
        if (validExtensions == null || !validExtensions.contains(extension)) {
            throw new IllegalArgumentException("Solo se pueden subir imágenes JPG, PNG, GIF o WebP");
        }

        // Random name: two users can upload "foto.jpg" without overwriting
        // each other, and nobody can choose the path on the server.
        String fileName = UUID.randomUUID() + extension;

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

    // ".jpg", ".png"... en minúsculas, o "" si el nombre no tiene extensión.
    private String extensionOf(String originalName) {
        if (originalName == null || !originalName.contains(".")) {
            return "";
        }
        return originalName
            .substring(originalName.lastIndexOf('.'))
            .toLowerCase(Locale.ROOT);
    }
}
