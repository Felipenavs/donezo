package com.example.donezo.exception;

import com.example.donezo.exception.enums.DonezoError;

public class DonezoException extends RuntimeException {

    private static final long serialVersionUID = 1L;
    private final DonezoError error;

    public DonezoException(DonezoError error) {
        super(error.getMessage());
        this.error = error;
    }

    public DonezoException(DonezoError error, Throwable cause) {
        super(error.getMessage(), cause);
        this.error = error;
    }

    public DonezoError getError() {
        return error;
    }


}
