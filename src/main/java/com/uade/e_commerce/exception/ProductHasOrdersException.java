package com.uade.e_commerce.exception;

// A product that was already bought can't be deleted: the orders that
// include it still need to show it. The seller can set its stock to 0
// instead. Answered with 409.
public class ProductHasOrdersException extends RuntimeException {

    public ProductHasOrdersException(Long productId) {
        super(
            "No se puede eliminar el producto " + productId +
                " porque ya tiene compras. Podés dejarlo sin stock para que no se venda más"
        );
    }
}
