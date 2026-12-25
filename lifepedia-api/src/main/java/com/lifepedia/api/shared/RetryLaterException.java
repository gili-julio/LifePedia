package com.lifepedia.api.shared;

import org.springframework.http.HttpStatus;

/** 429 com a espera em segundos (cabeçalho {@code Retry-After} e {@code retryAfter} no ProblemDetail). */
public class RetryLaterException extends BusinessException {

    private final long retryAfterSeconds;

    public RetryLaterException(String message, long retryAfterSeconds) {
        super(HttpStatus.TOO_MANY_REQUESTS, message);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
