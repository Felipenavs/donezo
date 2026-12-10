package com.example.donezo.exception.enums;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum DonezoError {

    // GENERAL ERROR CODES
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "One or more fields contain invalid values."),
    INVALID_REQUEST_BODY(HttpStatus.BAD_REQUEST, "Request body is missing, malformed, or contains invalid data."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred."),
    INVALID_PARAMETER(HttpStatus.BAD_REQUEST, "The path parameter is invalid." ),

    // AUTH ERROR CODES
    AUTH_USERNAME_ALREADY_TAKEN(HttpStatus.CONFLICT, "The username already exists"),
    AUTH_EMAIL_ALREADY_TAKEN(HttpStatus.CONFLICT, "The email already exists"),
    AUTH_EMAIL_OR_USERNAME_ALREADY_TAKEN(HttpStatus.CONFLICT, "The email or username already exists"),
    AUTH_INVALID_LOGIN_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Invalid username or password"),
    AUTH_USER_NOT_FOUND(HttpStatus.UNAUTHORIZED, "The user could not be found." ),

    // PLACE ERROR CODES
    PLACE_NAME_AND_USER_COMBINATION_ALREADY_IN_USE(HttpStatus.CONFLICT, "A place with this name already exists among the user's places." ),

    // MEMBERSHIP ERROR CODES
    MEMBERSHIP_INVALID_INVITE_CODE(HttpStatus.BAD_REQUEST, "The code is invalid." ),
    MEMBERSHIP_USER_IS_ALREADY_A_MEMBER(HttpStatus.CONFLICT, "The user is already a member of this place." ),
    MEMBERSHIP_FORBIDDEN_ACTION(HttpStatus.FORBIDDEN, "You can not perform this action." ),
    MEMBERSHIP_ASSIGNEE_NOT_A_MEMBER(HttpStatus.BAD_REQUEST, "The user is not a member of this place." ),

    //TASK ERROR CODES
    TASK_NOT_FOUND(HttpStatus.NOT_FOUND, "The task could not be found." ),
    TASK_ALREADY_COMPLETED(HttpStatus.CONFLICT, "Can't modify a task marked as completed." ),
    ;

    private final HttpStatus status;
    private final String message;

    DonezoError(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

}
