package com.uade.e_commerce.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.uade.e_commerce.dto.product.ProductImageRequestDTO;
import com.uade.e_commerce.dto.product.ProductImageResponseDTO;
import com.uade.e_commerce.model.Product;
import com.uade.e_commerce.exception.ProductAccessDeniedException;
import com.uade.e_commerce.model.ProductImage;
import com.uade.e_commerce.model.Role;
import com.uade.e_commerce.model.User;
import com.uade.e_commerce.repository.ProductImageRepository;
import com.uade.e_commerce.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductImageServiceTest {

    @Mock
    private ProductImageRepository productImageRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ImageStorageService imageStorageService;

    @InjectMocks
    private ProductImageService productImageService;

    private final User owner = new User(1L, "Ada", "Lovelace", "ada@test.com", "hash", "L1", null, true, Role.USER);
    private final User stranger = new User(7L, "Otro", "Usuario", "otro@test.com", "hash", "L7", null, true, Role.USER);

    // Product with id 1 published by "owner".
    private Product ownedProduct() {
        Product product = new Product();
        product.setId(1L);
        product.setPublisher(owner);
        return product;
    }

    @Test
    void addImageToProduct_productExists_savesAndMapsToDto() {
        Product product = ownedProduct();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        ProductImageRequestDTO request = new ProductImageRequestDTO();
        request.setUrl("http://img/1.png");
        request.setImageOrder(1);

        ProductImage saved = new ProductImage();
        saved.setId(10L);
        saved.setUrl("http://img/1.png");
        saved.setImageOrder(1);
        saved.setProduct(product);
        when(productImageRepository.save(any(ProductImage.class))).thenReturn(saved);

        ProductImageResponseDTO result = productImageService.addImageToProduct(1L, request, owner);

        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getUrl()).isEqualTo("http://img/1.png");
        assertThat(result.getProductId()).isEqualTo(1L);
    }

    @Test
    void addImageToProduct_productNotFound_throws() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productImageService.addImageToProduct(99L, new ProductImageRequestDTO(), owner))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");

        verify(productImageRepository, never()).save(any());
    }

    @Test
    void deleteProductImage_belongsToProduct_deletes() {
        Product product = ownedProduct();
        ProductImage image = new ProductImage();
        image.setId(5L);
        image.setProduct(product);
        when(productImageRepository.findById(5L)).thenReturn(Optional.of(image));

        productImageService.deleteProductImage(1L, 5L, owner);

        verify(productImageRepository).delete(image);
        verify(imageStorageService).deleteIfLocal(image.getUrl());
    }

    @Test
    void deleteProductImage_imageNotFound_throws() {
        when(productImageRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productImageService.deleteProductImage(1L, 5L, owner))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void deleteProductImage_belongsToDifferentProduct_throwsAndDoesNotDelete() {
        Product otherProduct = new Product();
        otherProduct.setId(2L);
        ProductImage image = new ProductImage();
        image.setId(5L);
        image.setProduct(otherProduct);
        when(productImageRepository.findById(5L)).thenReturn(Optional.of(image));

        assertThatThrownBy(() -> productImageService.deleteProductImage(1L, 5L, owner))
                .isInstanceOf(RuntimeException.class);

        verify(productImageRepository, never()).delete(any());
    }

    @Test
    void getImagesByProductId_productExists_returnsOrderedList() {
        Product product = new Product();
        product.setId(1L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        ProductImage image = new ProductImage();
        image.setId(1L);
        image.setUrl("http://img/1.png");
        image.setImageOrder(1);
        image.setProduct(product);
        when(productImageRepository.findByProductIdOrderByImageOrderAsc(1L)).thenReturn(List.of(image));

        List<ProductImageResponseDTO> result = productImageService.getImagesByProductId(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getProductId()).isEqualTo(1L);
    }

    @Test
    void getImagesByProductId_productNotFound_throws() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productImageService.getImagesByProductId(99L))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void addImageToProduct_byAnotherUser_throwsForbiddenAndDoesNotSave() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(ownedProduct()));

        assertThatThrownBy(() -> productImageService.addImageToProduct(1L, new ProductImageRequestDTO(), stranger))
                .isInstanceOf(ProductAccessDeniedException.class);

        verify(productImageRepository, never()).save(any());
    }

    @Test
    void uploadImages_byOwner_storesFilesAndContinuesTheOrder() {
        Product product = ownedProduct();
        ProductImage existing = new ProductImage(3L, "http://img/old.png", 1, product);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productImageRepository.findByProductIdOrderByImageOrderAsc(1L)).thenReturn(List.of(existing));
        when(imageStorageService.store(any(MultipartFile.class)))
                .thenReturn("http://localhost:8080/uploads/products/a.png", "http://localhost:8080/uploads/products/b.png");
        when(productImageRepository.save(any(ProductImage.class))).thenAnswer(invocation -> invocation.getArgument(0));

        List<MultipartFile> files = List.of(
            new MockMultipartFile("files", "a.png", "image/png", new byte[] { 1 }),
            new MockMultipartFile("files", "b.png", "image/png", new byte[] { 2 }));

        List<ProductImageResponseDTO> result = productImageService.uploadImages(1L, files, owner);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getImageOrder()).isEqualTo(2);
        assertThat(result.get(1).getImageOrder()).isEqualTo(3);
        assertThat(result.get(1).getUrl()).endsWith("/b.png");
    }

    @Test
    void uploadImages_byAnotherUser_throwsForbiddenAndStoresNothing() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(ownedProduct()));

        List<MultipartFile> files = List.of(new MockMultipartFile("files", "a.png", "image/png", new byte[] { 1 }));

        assertThatThrownBy(() -> productImageService.uploadImages(1L, files, stranger))
                .isInstanceOf(ProductAccessDeniedException.class);

        verify(imageStorageService, never()).store(any());
    }

    @Test
    void deleteProductImage_byAnotherUser_throwsForbiddenAndDoesNotDelete() {
        ProductImage image = new ProductImage(5L, "http://img/1.png", 1, ownedProduct());
        when(productImageRepository.findById(5L)).thenReturn(Optional.of(image));

        assertThatThrownBy(() -> productImageService.deleteProductImage(1L, 5L, stranger))
                .isInstanceOf(ProductAccessDeniedException.class);

        verify(productImageRepository, never()).delete(any());
    }
}
