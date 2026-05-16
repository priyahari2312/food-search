package com.nutriplan.foodsearch.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
public class ApiUnreachableException extends RuntimeException{
    public ApiUnreachableException(String message) {
        super(message);
    }
    public ApiUnreachableException(String message, Throwable cause) {
        super(message, cause);
    }
}
