package com.uade.e_commerce.controller.product;

import com.uade.e_commerce.dto.product.ProductImageRequestDTO;
import com.uade.e_commerce.dto.product.ProductImageResponseDTO;
import com.uade.e_commerce.security.CurrentUserService;
import com.uade.e_commerce.service.ProductImageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/products/{productId}/images")
public class ProductImageController {

    @Autowired
    private ProductImageService productImageService;

    // Only the publisher of the product (or an ADMIN) can add or delete photos.
    @Autowired
    private CurrentUserService currentUserService;

    @GetMapping
    public ResponseEntity<?> getImagesByProductId(@PathVariable Long productId) {
        return ResponseEntity.ok(productImageService.getImagesByProductId(productId));
    }

    @PostMapping
    public ResponseEntity<?> addImageToProduct(
        @PathVariable Long productId, 
        @RequestBody ProductImageRequestDTO requestDTO) {
        ProductImageResponseDTO responseDTO = productImageService.addImageToProduct(
            productId, requestDTO, currentUserService.getCurrentUser());
        return new ResponseEntity<>(responseDTO, HttpStatus.CREATED);
    }

    // POST http://localhost:8080/api/products/1/images/upload
    // multipart/form-data with one or more "files" fields (the photos).
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<ProductImageResponseDTO>> uploadImages(
        @PathVariable Long productId,
        @RequestParam("files") List<MultipartFile> files) {
        List<ProductImageResponseDTO> saved = productImageService.uploadImages(
            productId, files, currentUserService.getCurrentUser());
        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }

    @DeleteMapping("/{imageId}")
    public ResponseEntity<?> deleteProductImage(
        @PathVariable Long productId, 
        @PathVariable Long imageId) {
        productImageService.deleteProductImage(productId, imageId, currentUserService.getCurrentUser());
        return ResponseEntity.noContent().build();
    }
}
