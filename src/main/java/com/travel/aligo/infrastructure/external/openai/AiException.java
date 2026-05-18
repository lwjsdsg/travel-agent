package com.travel.aligo.infrastructure.external.openai;

public class AiException extends RuntimeException {

    private final boolean retryable;
    private final int statusCode;

    public AiException(String message, boolean retryable) {
        this(message, retryable, -1, null);
    }

    public AiException(String message, boolean retryable, int statusCode) {
        this(message, retryable, statusCode, null);
    }

    public AiException(String message, boolean retryable, int statusCode, Throwable cause) {
        super(message, cause);
        this.retryable = retryable;
        this.statusCode = statusCode;
    }

    public boolean isRetryable() {
        return retryable;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public static AiException retryable(String message, Throwable cause) {
        return new AiException(message, true, -1, cause);
    }

    public static AiException retryable(String message, int statusCode) {
        return new AiException(message, true, statusCode, null);
    }

    public static AiException nonRetryable(String message, Throwable cause) {
        return new AiException(message, false, -1, cause);
    }

    public static AiException nonRetryable(String message, int statusCode) {
        return new AiException(message, false, statusCode, null);
    }
}
