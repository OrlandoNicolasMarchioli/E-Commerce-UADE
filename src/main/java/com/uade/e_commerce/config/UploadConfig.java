package com.uade.e_commerce.config;

import java.nio.file.Paths;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import jakarta.servlet.MultipartConfigElement;

// Configuration for the product photos that users upload.
@Configuration
public class UploadConfig implements WebMvcConfigurer {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;     // 5 MB per photo
    private static final long MAX_REQUEST_SIZE = 30L * 1024 * 1024; // 30 MB per request

    // Serves the files of the "uploads" folder at /uploads/**, for example
    // http://localhost:8080/uploads/products/abc.jpg
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Paths.get("uploads").toAbsolutePath().normalize().toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }

    // Spring's default limit is 1 MB per file, too small for a phone photo.
    // It's set here (and not in application.properties) so nobody has to
    // touch their local properties file, which holds their DB password.
    @Bean
    public MultipartConfigElement multipartConfigElement() {
        return new MultipartConfigElement("", MAX_FILE_SIZE, MAX_REQUEST_SIZE, 0);
    }
}
