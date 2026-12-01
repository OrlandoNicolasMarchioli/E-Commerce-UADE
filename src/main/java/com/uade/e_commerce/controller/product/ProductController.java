package com.uade.e_commerce.controller.product;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.uade.e_commerce.dto.product.ProductRequestDTO;
import com.uade.e_commerce.dto.product.ProductResponseDTO;
import com.uade.e_commerce.model.Category;
import com.uade.e_commerce.model.Product;
import com.uade.e_commerce.model.User;
import com.uade.e_commerce.service.CategoryService;
import com.uade.e_commerce.service.ProductService;
import com.uade.e_commerce.security.CurrentUserService;



// http://localhost:8080/api/products
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final CurrentUserService currentUserService;

    // CategoryService: when creating/editing we validate that the category
    // exists before saving. CurrentUserService: the publisher is always the
    // logged-in user (taken from the JWT), never an id sent by the client.
    ProductController(
        ProductService productService,
        CategoryService categoryService,
        CurrentUserService currentUserService
    ) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.currentUserService = currentUserService;
    }


    // get http://localhost:8080/api/products (alphabetical order for the home page)
    @GetMapping()
    public List<ProductResponseDTO> getAllProducts() {
        return productService.getAllProducts().stream()
                .map(ProductResponseDTO::fromEntity)
                .collect(Collectors.toList());
    }

    // get http://localhost:8080/api/products/category/1
    // Filter by category, for the home page's "product types" section.
    @GetMapping("/category/{categoryId}")
    public List<ProductResponseDTO> getProductsByCategory(@PathVariable Long categoryId) {
        return productService.getProductsByCategory(categoryId).stream()
                .map(ProductResponseDTO::fromEntity)
                .collect(Collectors.toList());
    }

    // get http://localhost:8080/api/products/1
    // Detail of a specific product.
    @GetMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> getProductById(@PathVariable Long id) {
        Product product = productService.getProductById(id);
        return ResponseEntity.ok(ProductResponseDTO.fromEntity(product));

    }

    // post http://localhost:8080/api/products
    // Any logged-in user can publish. The product is saved with the current
    // user as publisher.
    @PostMapping()
    public ResponseEntity<ProductResponseDTO> createProduct(@RequestBody ProductRequestDTO dto) {
        User publisher = currentUserService.getCurrentUser();

        // We validate that the category exists BEFORE creating the product,
        // so we don't end up with an "orphan" product or an ugly
        // referential-integrity error in the database.
        Category category = categoryService.getCategoryById(dto.getCategoryId());

        Product product = dto.toEntity();
        product.setCategory(category);
        product.setPublisher(publisher);

        Product created = productService.createProduct(product);
        return ResponseEntity.ok(ProductResponseDTO.fromEntity(created));
    }

    // put http://localhost:8080/api/products/1
    // Only the publisher (or an ADMIN) can edit; otherwise 403.
    @PutMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> updateProduct(@PathVariable Long id, @RequestBody ProductRequestDTO dto) {
        User currentUser = currentUserService.getCurrentUser();
        Category category = categoryService.getCategoryById(dto.getCategoryId());
        Product product = dto.toEntity();
        product.setCategory(category);

        Product updated = productService.updateProduct(id, product, currentUser);
        return ResponseEntity.ok(ProductResponseDTO.fromEntity(updated));
    }

    // delete http://localhost:8080/api/products/1
    // Only the publisher (or an ADMIN) can delete; 409 if it was already bought.
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id, currentUserService.getCurrentUser());
        return ResponseEntity.noContent().build();
    }
}
