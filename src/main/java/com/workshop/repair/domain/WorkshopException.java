package com.workshop.repair.domain;

public class WorkshopException extends RuntimeException {

    private final ErrorCode code;

    public WorkshopException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public ErrorCode getCode() {
        return code;
    }
}
