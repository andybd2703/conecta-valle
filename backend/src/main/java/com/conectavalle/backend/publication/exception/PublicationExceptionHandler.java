package com.conectavalle.backend.publication.exception;

import java.time.Instant;
import java.util.Map;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.conectavalle.backend.common.exception.ApiError;
import com.conectavalle.backend.publication.controller.PublicationController;
import com.conectavalle.backend.publication.controller.PublicationImageController;
import com.conectavalle.backend.storage.exception.StorageException;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice(assignableTypes = {
        PublicationController.class,
        PublicationImageController.class
})
@Order(Ordered.HIGHEST_PRECEDENCE)
public class PublicationExceptionHandler {

    @ExceptionHandler(PublicationException.class)
    public ResponseEntity<ApiError> handlePublication(
            PublicationException ex,
            HttpServletRequest request) {

        return ResponseEntity.status(ex.getStatus())
                .body(new ApiError(
                        Instant.now(),
                        ex.getStatus().value(),
                        ex.getMessage(),
                        request.getRequestURI(),
                        Map.of()));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiError> handleConflict(
            OptimisticLockingFailureException ex,
            HttpServletRequest request) {

        return ResponseEntity.status(409)
                .body(new ApiError(
                        Instant.now(),
                        409,
                        "La publicación fue modificada. Recarga e inténtalo nuevamente.",
                        request.getRequestURI(),
                        Map.of()));
    }

    @ExceptionHandler(StorageException.class)
    public ResponseEntity<ApiError> handleStorage(
            StorageException ex,
            HttpServletRequest request) {

        return ResponseEntity.status(503)
                .body(new ApiError(
                        Instant.now(),
                        503,
                        "El servicio de almacenamiento no está disponible.",
                        request.getRequestURI(),
                        Map.of()));
    }
}
