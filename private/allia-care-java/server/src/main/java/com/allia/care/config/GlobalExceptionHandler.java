package com.allia.care.config;

import com.allia.care.common.ApiError;
import com.allia.care.common.BadRequestException;
import com.allia.care.common.NotFoundException;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(NotFoundException ex, HttpServletRequest request) {
        log.info("NotFound on path={} message={}", request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.NOT_FOUND, List.of(ex.getMessage()), request.getRequestURI());
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiError> handleBadRequest(BadRequestException ex, HttpServletRequest request) {
        log.warn("BadRequest on path={} message={}", request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.BAD_REQUEST, List.of(ex.getMessage()), request.getRequestURI());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Object target = ex.getBindingResult().getTarget();
        Class<?> targetClass = target != null ? target.getClass() : null;
        List<String> messages = ex.getBindingResult()
            .getAllErrors()
            .stream()
            .map(err -> {
                if (err instanceof FieldError fe) {
                    String fieldName = resolveRequestFieldName(targetClass, fe.getField());
                    return fieldName + ": " + fe.getDefaultMessage();
                }
                return err.getDefaultMessage();
            })
            .collect(Collectors.toList());
        log.warn("Validation failed on path={} errors={}", request.getRequestURI(), messages);
        return build(HttpStatus.BAD_REQUEST, messages, request.getRequestURI());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraint(ConstraintViolationException ex, HttpServletRequest request) {
        List<String> messages = ex.getConstraintViolations().stream().map(v -> v.getMessage()).toList();
        log.warn("Constraint violation on path={} errors={}", request.getRequestURI(), messages);
        return build(HttpStatus.BAD_REQUEST, messages, request.getRequestURI());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String message = "Invalid value '%s' for parameter '%s'"
            .formatted(ex.getValue(), ex.getName());
        log.warn("Type mismatch on path={} param={} value={}", request.getRequestURI(), ex.getName(), ex.getValue());
        return build(HttpStatus.BAD_REQUEST, List.of(message), request.getRequestURI());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingParameter(MissingServletRequestParameterException ex, HttpServletRequest request) {
        String message = "Missing required parameter '%s'".formatted(ex.getParameterName());
        log.warn("Missing request parameter on path={} param={}", request.getRequestURI(), ex.getParameterName());
        return build(HttpStatus.BAD_REQUEST, List.of(message), request.getRequestURI());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleMalformedPayload(HttpMessageNotReadableException ex, HttpServletRequest request) {
        log.warn("Malformed payload on path={}", request.getRequestURI());
        return build(HttpStatus.BAD_REQUEST, List.of(resolveReadableMessage(ex)), request.getRequestURI());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(HttpServletRequest request) {
        log.warn("Access denied on path={}", request.getRequestURI());
        return build(HttpStatus.FORBIDDEN, List.of("Forbidden"), request.getRequestURI());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnhandled(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception on path={}", request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, List.of("Internal server error"), request.getRequestURI());
    }

    private ResponseEntity<ApiError> build(HttpStatus status, List<String> messages, String path) {
        ApiError body = new ApiError(
            status.value(),
            status.getReasonPhrase(),
            messages,
            path,
            Instant.now()
        );
        return ResponseEntity.status(status).body(body);
    }

    private String resolveReadableMessage(HttpMessageNotReadableException ex) {
        Throwable invalidFormatCause = findCause(ex, InvalidFormatException.class);
        if (invalidFormatCause instanceof InvalidFormatException invalidFormat) {
            return "Invalid value '%s' for field '%s'"
                .formatted(
                    invalidFormat.getValue(),
                    invalidFormat.getPath().stream()
                        .map(ref -> ref.getFieldName())
                        .filter(Objects::nonNull)
                        .collect(Collectors.joining("."))
                );
        }

        Throwable cause = ex.getMostSpecificCause();
        return switch (cause) {
            case InvalidFormatException invalidFormat -> "Invalid value '%s' for field '%s'"
                .formatted(
                    invalidFormat.getValue(),
                    invalidFormat.getPath().stream()
                        .map(ref -> ref.getFieldName())
                        .filter(Objects::nonNull)
                        .collect(Collectors.joining("."))
                );
            default -> "Malformed request body";
        };
    }

    private Throwable findCause(Throwable throwable, Class<? extends Throwable> type) {
        Throwable cursor = throwable;
        while (cursor != null) {
            if (type.isInstance(cursor)) {
                return cursor;
            }
            cursor = cursor.getCause();
        }
        return null;
    }

    private String resolveRequestFieldName(Class<?> targetClass, String fieldName) {
        if (targetClass == null) {
            return fieldName;
        }
        try {
            Field field = targetClass.getDeclaredField(fieldName);
            JsonProperty jsonProperty = field.getAnnotation(JsonProperty.class);
            if (jsonProperty != null && !jsonProperty.value().isBlank()) {
                return jsonProperty.value();
            }
        } catch (NoSuchFieldException ignored) {
            // Fallback to the bean field name if reflection lookup fails.
        }
        return fieldName;
    }
}
