package com.uade.e_commerce.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

// Centralizes translating exceptions into HTTP responses, so controllers
// don't get cluttered with try/catch and every error comes out in the same
// format. To add a new exception it's enough to add another
// @ExceptionHandler method and reuse buildResponse(), which already builds
// the JSON.
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UsernameAlreadyExistsException.class)
    public ResponseEntity<Map<String, Object>> handleUsernameAlreadyExists(
        UsernameAlreadyExistsException ex
    ) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<Map<String, Object>> handleEmailAlreadyExists(
        EmailAlreadyExistsException ex
    ) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidCredentials(
        InvalidCredentialsException ex
    ) {
        return buildResponse(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    // =========================
    // 404 - NOT FOUND
    // =========================

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleProductNotFound(
        ProductNotFoundException ex
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(CategoryNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleCategoryNotFound(
        CategoryNotFoundException ex
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleUserNotFound(
        UserNotFoundException ex
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(OrderNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleOrderNotFound(
        OrderNotFoundException ex
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ReviewNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleReviewNotFound(
        ReviewNotFoundException ex
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ProductImageNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleProductImageNotFound(
        ProductImageNotFoundException ex
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // =========================
    // 400 - BAD REQUEST
    // =========================

    @ExceptionHandler(NegativePriceException.class)
    public ResponseEntity<Map<String, Object>> handleNegativePrice(
        NegativePriceException ex
    ) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(InvalidQuantityException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidQuantity(
        InvalidQuantityException ex
    ) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(InvalidOrderStateException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidOrderState(
        InvalidOrderStateException ex
    ) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    // 400 and not 409: an empty cart isn't a conflict against another
    // operation, it's a request that can't be fulfilled as it was sent.
    @ExceptionHandler(EmptyCartException.class)
    public ResponseEntity<Map<String, Object>> handleEmptyCart(
        EmptyCartException ex
    ) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidArgument(
        IllegalArgumentException ex
    ) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    // The three handlers below cover malformed requests. Spring already
    // turns these into a 400 on its own, but the catch-all at the bottom of
    // this class intercepts them first and turns them into a 500, which
    // tells the client that the server failed when what was wrong was the
    // request. They're declared explicitly so the right status comes back.

    // A parameter that can't be converted: /api/orders?userId=abc
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(
        MethodArgumentTypeMismatchException ex
    ) {
        return buildResponse(
            HttpStatus.BAD_REQUEST,
            "El parámetro '" +
                ex.getName() +
                "' tiene un valor inválido: " +
                ex.getValue()
        );
    }

    // A required parameter that never arrived: /api/orders without userId
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> handleMissingParameter(
        MissingServletRequestParameterException ex
    ) {
        return buildResponse(
            HttpStatus.BAD_REQUEST,
            "Falta el parámetro obligatorio: " + ex.getParameterName()
        );
    }

    // A body that isn't valid JSON, or that doesn't match the expected DTO.
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadableBody(
        HttpMessageNotReadableException ex
    ) {
        return buildResponse(
            HttpStatus.BAD_REQUEST,
            "El cuerpo de la petición no se pudo leer. " +
                "Verificá que sea un JSON válido"
        );
    }

    // =========================
    // 405 - METHOD NOT ALLOWED
    // =========================

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethodNotSupported(
        HttpRequestMethodNotSupportedException ex
    ) {
        return buildResponse(
            HttpStatus.METHOD_NOT_ALLOWED,
            "El método " + ex.getMethod() + " no está permitido en esta ruta"
        );
    }

    // =========================
    // 403 - FORBIDDEN
    // =========================

    // 403 and not 404: the order exists, what's missing is permission over
    // it. It's answered this way because the project has no authentication
    // yet and the message is clearer while developing; with real users it
    // would be worth evaluating a 404 so that ids of other people's orders
    // can't be probed.
    @ExceptionHandler(OrderAccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleOrderAccessDenied(
        OrderAccessDeniedException ex
    ) {
        return buildResponse(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    // Someone else's product: the product exists, what's missing is
    // permission to change it.
    @ExceptionHandler(ProductAccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleProductAccessDenied(
        ProductAccessDeniedException ex
    ) {
        return buildResponse(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    // =========================
    // 409 - CONFLICT
    // =========================

    @ExceptionHandler(ProductHasOrdersException.class)
    public ResponseEntity<Map<String, Object>> handleProductHasOrders(
        ProductHasOrdersException ex
    ) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<Map<String, Object>> handleInsufficientStock(
        InsufficientStockException ex
    ) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(DuplicateReviewException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateReview(
        DuplicateReviewException ex
    ) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    // The database rejects the operation because another record depends on
    // the one being touched: typically deleting a product that already has
    // orders, reviews or images. Without this handler it would fall into the
    // catch-all and come out as a 500, as if the server had failed, when in
    // fact the request can't be fulfilled with the data as it stands.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrityViolation(
        DataIntegrityViolationException ex
    ) {
        return buildResponse(
            HttpStatus.CONFLICT,
            "No se puede completar la operación porque existen registros " +
                "asociados que dependen de este recurso"
        );
    }

    // =========================
    // 413 - PAYLOAD TOO LARGE
    // =========================

    // An uploaded photo is bigger than the limit set in UploadConfig.
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleMaxUploadSize(
        MaxUploadSizeExceededException ex
    ) {
        return buildResponse(
            HttpStatus.valueOf(413), // Payload Too Large
            "Las imágenes no pueden pesar más de 5 MB cada una"
        );
    }

    // =========================
    // 500 - INTERNAL SERVER ERROR
    // =========================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneralErrors(Exception ex) {
        return buildResponse(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Error interno del servidor"
        );
    }

    // A Map is used instead of a DTO so Part 7 can define the final error
    // format without having to undo one of our classes. It's a LinkedHashMap
    // and not a HashMap so the keys always come out in the same order in the
    // JSON.
    private ResponseEntity<Map<String, Object>> buildResponse(
        HttpStatus status,
        String message
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}
