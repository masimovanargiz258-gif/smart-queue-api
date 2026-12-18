package com.nvpl.smartqueue.exception;

public class InvalidQueueOperationException extends RuntimeException {
    public InvalidQueueOperationException(String message) {
        super(message);
    }
}
