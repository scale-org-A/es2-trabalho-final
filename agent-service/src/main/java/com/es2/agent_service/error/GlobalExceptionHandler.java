package com.es2.agent_service.error;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.es2.agent_service.dto.ServiceErrorResponse;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private final String serviceName;

    public GlobalExceptionHandler(@Value("${spring.application.name:agent-service}") String serviceName) {
        this.serviceName = serviceName;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ServiceErrorResponse> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {

        Map<String, Object> details = new HashMap<>();
        details.put("fields", exception.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        fieldError -> fieldError.getDefaultMessage() == null
                                ? "Invalid value"
                                : fieldError.getDefaultMessage(),
                        (left, right) -> right)));

        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Dados da requisição são inválidos.", details, request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ServiceErrorResponse> handleIllegalArgument(
            IllegalArgumentException exception,
            HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", exception.getMessage(), Map.of(), request);
    }

    @ExceptionHandler(ServiceException.class)
    public ResponseEntity<ServiceErrorResponse> handleServiceException(
            ServiceException exception,
            HttpServletRequest request) {
        HttpStatus status = "SERVICE_UNAVAILABLE".equals(exception.getCode())
                || "LLM_UNAVAILABLE".equals(exception.getCode())
                ? HttpStatus.SERVICE_UNAVAILABLE
                : HttpStatus.BAD_REQUEST;
        return build(status, exception.getCode(), exception.getMessage(), exception.getDetails(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ServiceErrorResponse> handleGeneric(
            Exception exception,
            HttpServletRequest request) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Erro interno inesperado.", Map.of(), request);
    }

    private ResponseEntity<ServiceErrorResponse> build(
            HttpStatus status,
            String code,
            String message,
            Map<String, Object> details,
            HttpServletRequest request) {

        String correlationId = request.getHeader("X-Correlation-Id");
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        ServiceErrorResponse body = new ServiceErrorResponse(
                Instant.now().toString(),
                serviceName,
                code,
                message,
                correlationId,
                details);

        return ResponseEntity.status(status).body(body);
    }
}
