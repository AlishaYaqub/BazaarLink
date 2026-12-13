package com.ecommerce.project.exceptions;

import com.ecommerce.project.security.RequestIdFilter;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class MyGlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(MyGlobalExceptionHandler.class);

    public static Map<String, Object> errorBody(String code, String message, String requestId) {
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("code", code);
        err.put("message", message);
        err.put("requestId", requestId);
        return Map.of("error", err);
    }

    @ExceptionHandler(V1ApiException.class)
    public ResponseEntity<Map<String, Object>> handleV1ApiException(V1ApiException e, HttpServletRequest request) {
        String requestId = RequestIdFilter.resolveRequestId(request);
        return ResponseEntity.status(e.getStatus()).body(errorBody(e.getCode(), e.getMessage(), requestId));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleResourceNotFound(ResourceNotFoundException e, HttpServletRequest request) {
        String requestId = RequestIdFilter.resolveRequestId(request);
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorBody("RESOURCE_NOT_FOUND", e.getMessage(), requestId));
    }

    @ExceptionHandler(APIException.class)
    public ResponseEntity<Map<String, Object>> handleAPIException(APIException e, HttpServletRequest request) {
        String requestId = RequestIdFilter.resolveRequestId(request);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(errorBody("BAD_REQUEST", e.getMessage(), requestId));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<Map<String, Object>> handleMissingHeader(MissingRequestHeaderException e, HttpServletRequest request) {
        String requestId = RequestIdFilter.resolveRequestId(request);
        if ("Idempotency-Key".equalsIgnoreCase(e.getHeaderName())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(errorBody("MISSING_IDEMPOTENCY_KEY", "Idempotency-Key header is required.", requestId));
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(errorBody("INVALID_REQUEST_BODY", "Missing required request header.", requestId));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest request) {
        String requestId = RequestIdFilter.resolveRequestId(request);
        String name = e.getName();
        String code = "INVALID_REQUEST_BODY";
        String msg = "Invalid parameter value.";
        if ("page".equals(name)) {
            code = "INVALID_PAGE";
            msg = "page must be an integer greater than or equal to 1.";
        } else if ("pageSize".equals(name)) {
            code = "INVALID_PAGE_SIZE";
            msg = "pageSize must be an integer between 1 and 100.";
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorBody(code, msg, requestId));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleNotReadable(HttpMessageNotReadableException e, HttpServletRequest request) {
        String requestId = RequestIdFilter.resolveRequestId(request);
        Throwable cause = e.getCause();
        if (cause instanceof UnrecognizedPropertyException) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(errorBody("INVALID_REQUEST_BODY", "Request contains unrecognized or disallowed fields.", requestId));
        }
        if (cause instanceof InvalidFormatException ife && !ife.getPath().isEmpty()) {
            String field = ife.getPath().get(0).getFieldName();
            if ("paymentMethod".equals(field)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(errorBody("INVALID_PAYMENT_METHOD", "paymentMethod must be COD or CARD.", requestId));
            }
            if ("fulfilmentStatus".equals(field)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(errorBody("INVALID_FULFILMENT_STATUS", "fulfilmentStatus must be PROCESSING, SHIPPED, or DELIVERED.", requestId));
            }
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(errorBody("INVALID_REQUEST_BODY", "Malformed or invalid JSON request body.", requestId));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException e, HttpServletRequest request) {
        String requestId = RequestIdFilter.resolveRequestId(request);
        FieldError first = e.getBindingResult().getFieldErrors().stream().findFirst().orElse(null);
        String field = first != null ? first.getField() : "";
        String msg = first != null && first.getDefaultMessage() != null ? first.getDefaultMessage() : "Validation failed.";
        String code = switch (field) {
            case "addressId" -> "INVALID_ADDRESS";
            case "paymentMethod" -> "INVALID_PAYMENT_METHOD";
            case "fulfilmentStatus" -> "INVALID_FULFILMENT_STATUS";
            default -> "INVALID_REQUEST_BODY";
        };
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorBody(code, msg, requestId));
    }

    @ExceptionHandler({AccessDeniedException.class, AuthorizationDeniedException.class})
    public ResponseEntity<Map<String, Object>> handleForbidden(Exception e, HttpServletRequest request) {
        String requestId = RequestIdFilter.resolveRequestId(request);
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(errorBody("FORBIDDEN", "You do not have permission to perform this operation.", requestId));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> handleAuth(AuthenticationException e, HttpServletRequest request) {
        String requestId = RequestIdFilter.resolveRequestId(request);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(errorBody("UNAUTHENTICATED", "Authentication is required.", requestId));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethodNotAllowed(HttpRequestMethodNotSupportedException e, HttpServletRequest request) {
        String requestId = RequestIdFilter.resolveRequestId(request);
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(errorBody("METHOD_NOT_ALLOWED", "HTTP method not allowed for this endpoint.", requestId));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNoResource(NoResourceFoundException e, HttpServletRequest request) {
        String requestId = RequestIdFilter.resolveRequestId(request);
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorBody("NOT_FOUND", "The requested resource was not found.", requestId));
    }

    @ExceptionHandler({DataAccessException.class, Exception.class})
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception e, HttpServletRequest request) {
        String requestId = RequestIdFilter.resolveRequestId(request);
        log.error("Unhandled failure requestId={}: {}", requestId, e.getMessage(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorBody("INTERNAL_ERROR", "An unexpected internal error occurred. Please contact support with requestId.", requestId));
    }
}
