package com.conectavalle.backend.publication.exception;

import com.conectavalle.backend.common.exception.ApiError;
import com.conectavalle.backend.publication.controller.PublicationController;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestControllerAdvice(assignableTypes = PublicationController.class)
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
}
