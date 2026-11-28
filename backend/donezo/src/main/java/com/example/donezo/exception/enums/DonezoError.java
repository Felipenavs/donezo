package com.example.donezo.exception.enums;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum DonezoError {

    // GENERAL ERROR CODES

    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "One or more fields contain invalid values."),
    INVALID_REQUEST_BODY(HttpStatus.BAD_REQUEST, "Request body is missing, malformed, or contains invalid data."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred."),

    // AUTH ERROR CODES
    AUTH_USERNAME_ALREADY_TAKEN(HttpStatus.CONFLICT, "The username already exists"),
    AUTH_EMAIL_ALREADY_TAKEN(HttpStatus.CONFLICT, "The email already exists"),
    AUTH_EMAIL_OR_USERNAME_ALREADY_TAKEN(HttpStatus.CONFLICT, "The email or username already exists"),
    AUTH_INVALID_LOGIN_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Invalid username or password"),

    ;

    private final HttpStatus status;
    private final String message;

    DonezoError(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

}
