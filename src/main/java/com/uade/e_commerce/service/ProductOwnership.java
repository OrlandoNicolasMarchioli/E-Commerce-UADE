package com.uade.e_commerce.service;

import com.uade.e_commerce.exception.ProductAccessDeniedException;
import com.uade.e_commerce.model.Product;
import com.uade.e_commerce.model.Role;
import com.uade.e_commerce.model.User;

// Single rule shared by ProductService and ProductImageService: a product
// (and its photos) can only be changed by the user who published it, or by
// an ADMIN.
final class ProductOwnership {

    private ProductOwnership() {
    }

    static void checkCanManage(Product product, User user) {
        boolean isAdmin = user.getRole() == Role.ADMIN;
        boolean isOwner = product.getPublisher() != null
            && product.getPublisher().getId() != null
            && product.getPublisher().getId().equals(user.getId());

        if (!isAdmin && !isOwner) {
            throw new ProductAccessDeniedException(product.getId());
        }
    }
}
