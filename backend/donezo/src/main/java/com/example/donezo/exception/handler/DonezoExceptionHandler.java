package com.example.donezo.exception.handler;
import com.example.donezo.exception.DonezoException;
import com.example.donezo.exception.enums.DonezoError;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;


@Slf4j
@RestControllerAdvice
public class DonezoExceptionHandler extends ResponseEntityExceptionHandler {

    // Donezo specific exceptions
    @ExceptionHandler(DonezoException.class)
    public ResponseEntity<ProblemDetail> handleDonezoException(DonezoException ex) {

        var error = ex.getError();
        ProblemDetail problem = createProblem(error);

        return ResponseEntity.status(error.getStatus()).body(problem);
    }


    // Unexpected exceptions
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail>  handleCatchAllException(Exception ex) {

        log.error("Unexpected application error", ex);
        ProblemDetail problem = createProblem(DonezoError.INTERNAL_SERVER_ERROR);

        return ResponseEntity.status(DonezoError.INTERNAL_SERVER_ERROR.getStatus()).body(problem);

    }

    // @Valid request body validation
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        Map<String, String> errors = new LinkedHashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.merge(
                        error.getField(),
                        error.getDefaultMessage(),
                        (existing, next) -> existing + "; " + next
                )
        );

        ProblemDetail problem = createProblem(DonezoError.VALIDATION_FAILED);

        problem.setProperty("errors", errors);

        return ResponseEntity.status(status).headers(headers).body(problem);
    }

    // Controller method parameter validation
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        var errors = ex.getAllErrors()
                .stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .toList();

        ProblemDetail problem = createProblem(DonezoError.VALIDATION_FAILED);

        problem.setProperty("errors", errors);

        return ResponseEntity.status(status).headers(headers).body(problem);
    }


    // Invalid path parameter
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        ProblemDetail problem = createProblem(DonezoError.INVALID_REQUEST_BODY);

        return ResponseEntity.status(status).headers(headers).body(problem);
    }

    // Invalid or unreadable request body
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        ProblemDetail problem = createProblem(DonezoError.INVALID_PARAMETER);

        return ResponseEntity.status(status).headers(headers).body(problem);
    }


    private ProblemDetail createProblem(DonezoError error) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(error.getStatus(), error.getMessage());
        problem.setProperty("code", error.name());
        return problem;
    }



}

