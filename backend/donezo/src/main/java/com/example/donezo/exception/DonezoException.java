package com.example.donezo.exception;

import com.example.donezo.exception.enums.DonezoError;
import lombok.Getter;

import java.io.Serial;

@Getter
public class DonezoException extends RuntimeException {

    @Serial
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


}
