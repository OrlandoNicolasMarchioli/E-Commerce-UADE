package com.uade.e_commerce.service;

import com.uade.e_commerce.dto.product.ProductImageRequestDTO;
import com.uade.e_commerce.dto.product.ProductImageResponseDTO;
import com.uade.e_commerce.exception.ProductImageNotFoundException;
import com.uade.e_commerce.exception.ProductNotFoundException;
import com.uade.e_commerce.model.Product;
import com.uade.e_commerce.model.ProductImage;
import com.uade.e_commerce.model.User;
import com.uade.e_commerce.repository.ProductImageRepository;
import com.uade.e_commerce.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductImageService {
    @Autowired
    private ProductImageRepository productImageRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ImageStorageService imageStorageService;

    @Transactional
    public ProductImageResponseDTO addImageToProduct(
        Long productId,
        ProductImageRequestDTO requestDTO,
        User currentUser
    ) {
        Product product = findProduct(productId);
        ProductOwnership.checkCanManage(product, currentUser);

        ProductImage productImage = new ProductImage();
        productImage.setUrl(requestDTO.getUrl());
        productImage.setImageOrder(requestDTO.getImageOrder());
        productImage.setProduct(product);

        ProductImage savedProductImage = productImageRepository.save(productImage);

        return mapToDTO(savedProductImage);
    }

    // Saves the uploaded photos and adds them after the ones the product
    // already has (imageOrder keeps going: 1, 2, 3...).
    @Transactional
    public List<ProductImageResponseDTO> uploadImages(
        Long productId,
        List<MultipartFile> files,
        User currentUser
    ) {
        Product product = findProduct(productId);
        ProductOwnership.checkCanManage(product, currentUser);

        if (files == null || files.isEmpty()) {
            throw new IllegalArgumentException("Elegí al menos una imagen");
        }

        int nextOrder = productImageRepository.findByProductIdOrderByImageOrderAsc(productId).size() + 1;
        List<ProductImageResponseDTO> saved = new ArrayList<>();

        for (MultipartFile file : files) {
            ProductImage productImage = new ProductImage();
            productImage.setUrl(imageStorageService.store(file));
            productImage.setImageOrder(nextOrder++);
            productImage.setProduct(product);
            saved.add(mapToDTO(productImageRepository.save(productImage)));
        }

        return saved;
    }

    @Transactional
    public void deleteProductImage(Long productId, Long imageId, User currentUser) {
        ProductImage productImage = productImageRepository
            .findById(imageId)
            .orElseThrow(() ->
                new ProductImageNotFoundException(
                    "Imagen de producto no encontrada con id: " + imageId
                )
            );

        if (!productImage.getProduct().getId().equals(productId)) {
            throw new IllegalArgumentException(
                "La imagen de producto no pertenece al producto especificado"
            );
        }

        ProductOwnership.checkCanManage(productImage.getProduct(), currentUser);

        productImageRepository.delete(productImage);
        imageStorageService.deleteIfLocal(productImage.getUrl());
    }

    @Transactional(readOnly = true)
    public List<ProductImageResponseDTO> getImagesByProductId(Long productId) {
        productRepository
            .findById(productId)
            .orElseThrow(() ->
                new ProductNotFoundException(
                    "Producto no encontrado con id: " + productId
                )
            );

        return productImageRepository.findByProductIdOrderByImageOrderAsc(productId)
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private Product findProduct(Long productId) {
        return productRepository
            .findById(productId)
            .orElseThrow(() ->
                new ProductNotFoundException(
                    "Producto no encontrado con id: " + productId
                )
            );
    }

    private ProductImageResponseDTO mapToDTO(ProductImage productImage) {
        ProductImageResponseDTO responseDTO = new ProductImageResponseDTO();
        responseDTO.setId(productImage.getId());
        responseDTO.setUrl(productImage.getUrl());
        responseDTO.setImageOrder(productImage.getImageOrder());
        responseDTO.setProductId(productImage.getProduct().getId());
        return responseDTO;
    }
}