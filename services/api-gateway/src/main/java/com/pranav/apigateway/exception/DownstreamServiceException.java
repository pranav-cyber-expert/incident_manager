package com.pranav.apigateway.exception;

public class DownstreamServiceException extends RuntimeException {

    private final String downstreamStatus;

    public DownstreamServiceException(String message, String downstreamStatus, Throwable cause) {
        super(message, cause);
        this.downstreamStatus = downstreamStatus;
    }

    public String getDownstreamStatus() {
        return downstreamStatus;
    }
}
