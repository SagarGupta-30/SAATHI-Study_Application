package com.saathi.session.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class ActiveSessionConflictException extends RuntimeException {

    public ActiveSessionConflictException(String message) {
        super(message);
    }
}
