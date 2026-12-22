package com.TaskManagement.TaskManager.Exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// This exception is thrown when a request with the same idempotency key has already been processed, indicating a conflict in processing the request again.
@ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
public class IdempotencyConflictException
        extends RuntimeException {

    public IdempotencyConflictException(String message) {
        super(message);
    }
}