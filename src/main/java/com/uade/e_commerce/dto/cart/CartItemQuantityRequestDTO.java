package com.uade.e_commerce.dto.cart;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Body of the PUT that changes how many units of a product are in the cart.
// The product id travels in the URL, so only the new quantity comes here.
// It's the final quantity, not an amount to add (that's what POST does).
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartItemQuantityRequestDTO {

    private Integer quantity;
}
