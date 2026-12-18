package com.nvpl.smartqueue.exception;

public class QueueEntryNotFoundException extends RuntimeException {
    public QueueEntryNotFoundException(String message) {
        super(message);
    }
}
