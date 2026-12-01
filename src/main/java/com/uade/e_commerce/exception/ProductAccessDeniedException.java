package com.uade.e_commerce.exception;

// Thrown when a user tries to edit or delete a product (or its images)
// that was published by someone else. Answered with 403.
public class ProductAccessDeniedException extends RuntimeException {

    public ProductAccessDeniedException(Long productId) {
        super("Solo quien publicó el producto " + productId + " puede modificarlo");
    }
}
