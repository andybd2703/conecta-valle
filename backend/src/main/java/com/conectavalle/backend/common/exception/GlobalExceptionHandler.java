package com.conectavalle.backend.common.exception;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RequestException.class)
    public ResponseEntity<ApiError> handleRequestException(
            RequestException exception,
            HttpServletRequest request) {

        HttpStatus status = exception.getStatus() != null
                ? exception.getStatus()
                : HttpStatus.BAD_REQUEST;

        String message = (exception.getMessage() != null && !exception.getMessage().isBlank())
                ? exception.getMessage()
                : "Solicitud inválida.";

        return ResponseEntity
                .status(status)
                .body(new ApiError(
                        Instant.now(),
                        status.value(),
                        message,
                        request.getRequestURI(),
                        Map.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {

        Map<String, String> errors = new LinkedHashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error -> errors.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage() != null
                                ? error.getDefaultMessage()
                                : "Valor inválido"));

        ApiError response = new ApiError(
                Instant.now(),
                HttpStatus.BAD_REQUEST.value(),
                "Error de validación",
                request.getRequestURI(),
                errors);

        return ResponseEntity
                .badRequest()
                .body(response);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableMessage(
            HttpMessageNotReadableException exception,
            HttpServletRequest request) {

        return ResponseEntity
                .badRequest()
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.BAD_REQUEST.value(),
                        "El cuerpo de la solicitud es inválido o tiene un formato incorrecto.",
                        request.getRequestURI(),
                        Map.of()));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingParam(
            MissingServletRequestParameterException exception,
            HttpServletRequest request) {

        return ResponseEntity
                .badRequest()
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.BAD_REQUEST.value(),
                        "Falta el parámetro obligatorio: " + exception.getParameterName(),
                        request.getRequestURI(),
                        Map.of()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(
            MethodArgumentTypeMismatchException exception,
            HttpServletRequest request) {

        return ResponseEntity
                .badRequest()
                .body(new ApiError(
                        Instant.now(),
                        HttpStatus.BAD_REQUEST.value(),
                        "El parámetro '" + exception.getName() + "' tiene un tipo o formato inválido.",
                        request.getRequestURI(),
                        Map.of()));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> handleResponseStatus(
            ResponseStatusException exception,
            HttpServletRequest request) {

        int status = exception.getStatusCode().value();

        String reason = exception.getReason();
        String message = (reason != null && !reason.isBlank())
                ? reason
                : switch (status) {
                    case 400 -> "Solicitud inválida";
                    case 401 -> "Credenciales inválidas";
                    case 403 -> "Acceso denegado";
                    case 404 -> "Recurso no encontrado";
                    case 409 -> "Conflicto al procesar la solicitud";
                    default -> "No fue posible procesar la solicitud";
                };

        ApiError response = new ApiError(
                Instant.now(),
                status,
                message,
                request.getRequestURI(),
                Map.of());

        return ResponseEntity
                .status(exception.getStatusCode())
                .headers(exception.getHeaders())
                .body(response);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> handleMaxUploadSize(
            MaxUploadSizeExceededException ex,
            HttpServletRequest request) {

        return ResponseEntity.status(413)
                .body(new ApiError(
                        Instant.now(),
                        413,
                        "La imagen supera el tamaño máximo permitido.",
                        request.getRequestURI(),
                        Map.of()));
    }
}