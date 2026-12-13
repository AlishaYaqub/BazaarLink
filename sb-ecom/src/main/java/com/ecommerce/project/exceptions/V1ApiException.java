package com.ecommerce.project.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class V1ApiException extends RuntimeException {
    private final HttpStatus status;
    private final String code;

    public V1ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}
