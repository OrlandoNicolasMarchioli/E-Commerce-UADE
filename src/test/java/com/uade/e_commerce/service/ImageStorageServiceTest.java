package com.uade.e_commerce.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

// Solo se prueban los rechazos: pasan antes de escribir en disco, así que no
// hace falta una request ni una carpeta de prueba.
class ImageStorageServiceTest {

    private final ImageStorageService storage = new ImageStorageService();

    private MockMultipartFile file(String name, String contentType) {
        return new MockMultipartFile("files", name, contentType, new byte[] { 1, 2, 3 });
    }

    @Test
    void store_svg_isRejected() {
        assertThatThrownBy(() -> storage.store(file("dibujo.svg", "image/svg+xml")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("JPG, PNG, GIF o WebP");
    }

    @Test
    void store_svgDisguisedAsPng_isRejected() {
        assertThatThrownBy(() -> storage.store(file("dibujo.svg", "image/png")))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void store_pngWithoutExtension_isRejected() {
        assertThatThrownBy(() -> storage.store(file("foto", "image/png")))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void store_extensionThatDoesNotMatchTheType_isRejected() {
        assertThatThrownBy(() -> storage.store(file("foto.png", "image/jpeg")))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void store_notAnImage_isRejected() {
        assertThatThrownBy(() -> storage.store(file("pagina.html", "text/html")))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void store_emptyFile_isRejected() {
        MockMultipartFile empty = new MockMultipartFile("files", "foto.png", "image/png", new byte[0]);
        assertThatThrownBy(() -> storage.store(empty))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
