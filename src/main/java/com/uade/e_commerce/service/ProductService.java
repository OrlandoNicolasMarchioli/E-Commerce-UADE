package com.uade.e_commerce.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;

import com.uade.e_commerce.exception.NegativePriceException;
import com.uade.e_commerce.exception.ProductHasOrdersException;
import com.uade.e_commerce.exception.ProductNotFoundException;
import com.uade.e_commerce.model.Product;
import com.uade.e_commerce.model.ProductImage;
import com.uade.e_commerce.model.ProductType;
import com.uade.e_commerce.model.User;
import com.uade.e_commerce.repository.CartItemRepository;
import com.uade.e_commerce.repository.OrderItemRepository;
import com.uade.e_commerce.repository.ProductImageRepository;
import com.uade.e_commerce.repository.ProductRepository;
import com.uade.e_commerce.repository.ReviewRepository;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final CartItemRepository cartItemRepository;
    private final ReviewRepository reviewRepository;
    private final OrderItemRepository orderItemRepository;
    private final ImageStorageService imageStorageService;

    public ProductService(
        ProductRepository productRepository,
        ProductImageRepository productImageRepository,
        CartItemRepository cartItemRepository,
        ReviewRepository reviewRepository,
        OrderItemRepository orderItemRepository,
        ImageStorageService imageStorageService
    ) {
        this.productRepository = productRepository;
        this.productImageRepository = productImageRepository;
        this.cartItemRepository = cartItemRepository;
        this.reviewRepository = reviewRepository;
        this.orderItemRepository = orderItemRepository;
        this.imageStorageService = imageStorageService;
    }

    public List<Product> getAllProducts() {
        // select * from products
        return productRepository.findAllByOrderByNameAsc();
    }

    public List<Product> getProductsByCategory(Long categoryId) {
        return productRepository.findByCategoryId(categoryId);
    }

    public Product getProductById(Long id) {
        return productRepository
            .findById(id)
            .orElseThrow(() ->
                new ProductNotFoundException(
                    "Producto no encontrado con id: " + id
                )
            );
    }

    public Product createProduct(Product product) {
        validate(product);
        return productRepository.save(product);
    }

    // Only the user who published the product (or an ADMIN) can change it.
    public Product updateProduct(Long id, Product product, User currentUser) {
        Product existing = getProductById(id);

        ProductOwnership.checkCanManage(existing, currentUser);
        validate(product);

        // We update field by field (instead of replacing the whole entity)
        // so we don't lose the id or the original publisher.
        existing.setName(product.getName());
        existing.setDescription(product.getDescription());
        existing.setPrice(product.getPrice());
        existing.setType(product.getType());
        existing.setStock(product.getStock());
        existing.setMinutesDuration(product.getMinutesDuration());
        existing.setAttendanceType(product.getAttendanceType());
        existing.setCategory(product.getCategory());

        // on purpose we do NOT touch "publisher" here. A product's owner
        // shouldn't be able to change with a simple update.
        return productRepository.save(existing);
    }

    // Deletes the product together with what depends on it (photos, reviews
    // and the carts where it was waiting). If it was already bought it's not
    // deleted: the orders still need it, so the seller should leave it
    // without stock instead.
    public boolean deleteProduct(Long id, User currentUser) {
        Product product = getProductById(id);

        ProductOwnership.checkCanManage(product, currentUser);

        if (orderItemRepository.existsByProductId(id)) {
            throw new ProductHasOrdersException(id);
        }

        List<ProductImage> images = productImageRepository.findByProductIdOrderByImageOrderAsc(id);
        images.forEach(image -> imageStorageService.deleteIfLocal(image.getUrl()));
        productImageRepository.deleteAll(images);

        cartItemRepository.deleteByProductId(id);
        reviewRepository.deleteByProductId(id);
        productRepository.delete(product);
        return true;
    }

    // Basic rules for creating and editing. IllegalArgumentException is
    // answered as 400 by GlobalExceptionHandler.
    private void validate(Product product) {
        if (product.getName() == null || product.getName().isBlank()) {
            throw new IllegalArgumentException("El nombre del producto es obligatorio");
        }
        if (product.getPrice() == null) {
            throw new IllegalArgumentException("El precio es obligatorio");
        }
        // compareTo and not equals: BigDecimal.equals also compares the
        // scale, so 0.00 wouldn't be equal to 0.
        if (product.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new NegativePriceException();
        }
        if (product.getType() == null) {
            throw new IllegalArgumentException("El tipo de producto es obligatorio");
        }
        if (product.getType() == ProductType.PHYSICAL
            && (product.getStock() == null || product.getStock() < 0)) {
            throw new IllegalArgumentException("El stock no puede ser negativo");
        }
    }
}
