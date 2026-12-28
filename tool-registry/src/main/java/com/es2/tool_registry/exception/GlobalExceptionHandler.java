package com.es2.tool_registry.exception;

import java.time.Instant;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String SERVICE_NAME = "tool-registry";
    private static final String CORRELATION_HEADER = "X-Correlation-Id";

    @ExceptionHandler(ToolNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleToolNotFound(
            ToolNotFoundException exception,
            HttpServletRequest request) {

        ErrorResponse response = buildError(
                "TOOL_UNAVAILABLE",
                exception.getMessage(),
                request
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(response);
    }

    @ExceptionHandler(ToolUnavailableException.class)
    public ResponseEntity<ErrorResponse> handleToolUnavailable(
            ToolUnavailableException exception,
            HttpServletRequest request) {

        ErrorResponse response = buildError(
                "TOOL_UNAVAILABLE",
                exception.getMessage(),
                request
        );

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            IllegalArgumentException exception,
            HttpServletRequest request) {

        ErrorResponse response = buildError(
                "VALIDATION_ERROR",
                exception.getMessage(),
                request
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(response);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleInvalidJson(
            HttpMessageNotReadableException exception,
            HttpServletRequest request) {

        ErrorResponse response = buildError(
                "VALIDATION_ERROR",
                "O corpo da requisição contém um JSON inválido.",
                request
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedError(
            Exception exception,
            HttpServletRequest request) {

        ErrorResponse response = buildError(
                "INTERNAL_ERROR",
                "Ocorreu um erro interno no Tool Registry.",
                request
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(response);
    }

    private ErrorResponse buildError(
            String code,
            String message,
            HttpServletRequest request) {

        String correlationId =
                request.getHeader(CORRELATION_HEADER);

        return new ErrorResponse(
                Instant.now(),
                SERVICE_NAME,
                code,
                message,
                correlationId,
                Map.of()
        );
    }
}